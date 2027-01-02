use librqbit::api::TorrentIdOrHash;
use librqbit::{AddTorrent, AddTorrentOptions, ManagedTorrent, Session, SessionOptions};
use serde::Serialize;
use std::collections::HashSet;
use std::future::Future;
use std::io::SeekFrom;
use std::path::{Path, PathBuf};
use std::sync::atomic::{AtomicBool, AtomicU64, Ordering};
use std::sync::Arc;
use std::time::Duration;
use tokio::io::{
    AsyncBufReadExt, AsyncRead, AsyncReadExt, AsyncSeek, AsyncSeekExt, AsyncWriteExt, BufReader,
};
use tokio::net::{TcpListener, TcpStream};
use tokio::sync::{Mutex, RwLock};
use tokio_util::sync::CancellationToken;

const FALLBACK_TRACKERS: &[&str] = &[
    "udp://tracker.opentrackr.org:1337/announce",
    "udp://open.stealth.si:80/announce",
    "udp://tracker.torrent.eu.org:451/announce",
    "udp://exodus.desync.com:6969/announce",
    "udp://tracker.openbittorrent.com:6969/announce",
];

const VIDEO_EXTENSIONS: &[&str] = &[
    ".mkv", ".mp4", ".m4v", ".mov", ".webm", ".avi", ".ts", ".m2ts", ".mpg", ".mpeg", ".wmv",
];

const CACHE_DIR_PREFIX: &str = "vesper-p2p-";
const METADATA_TIMEOUT: Duration = Duration::from_secs(20);
const CHUNK_READ_TIMEOUT: Duration = Duration::from_secs(25);
const STREAM_CHUNK_BYTES: usize = 64 * 1024;

#[derive(Clone, Serialize, Debug)]
pub struct StartedTorrentStream {
    pub url: String,
    pub info_hash: String,
    pub file_idx: usize,
    pub file_name: String,
    pub file_size: u64,
}

#[derive(Clone, Serialize, Debug, Default)]
pub struct TorrentStatus {
    pub active: bool,
    pub info_hash: Option<String>,
    pub file_name: Option<String>,
    pub file_size: u64,
    pub progress_bytes: u64,
    pub download_speed_mbps: f64,
    pub peers: usize,
    pub state: String,
}

#[derive(Clone, Serialize, Debug)]
pub struct P2pEngineStatus {
    pub mode: String,
    pub external_running: bool,
    pub external_url: String,
    pub embedded_ready: bool,
    pub active_torrent: Option<TorrentStatus>,
}

struct ActiveStream {
    token: String,
    torrent_id: usize,
    info_hash: String,
    file_idx: usize,
    file_name: String,
    file_size: u64,
    handle: Arc<ManagedTorrent>,
    cancel: CancellationToken,
}

struct HttpServerState {
    port: u16,
    cancel: CancellationToken,
}

pub struct TorrentEngine {
    cache_dir: PathBuf,
    session: Mutex<Option<Arc<Session>>>,
    http_server: Mutex<Option<HttpServerState>>,
    active: Arc<RwLock<Option<ActiveStream>>>,
    token_counter: AtomicU64,
    shutting_down: AtomicBool,
}

#[cfg(windows)]
fn is_process_alive(pid: u32) -> bool {
    use windows::Win32::Foundation::{CloseHandle, STILL_ACTIVE};
    use windows::Win32::System::Threading::{
        GetExitCodeProcess, OpenProcess, PROCESS_QUERY_LIMITED_INFORMATION,
    };
    unsafe {
        let Ok(handle) = OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, false, pid) else {
            return false;
        };
        let mut exit_code: u32 = 0;
        let ok = GetExitCodeProcess(handle, &mut exit_code).is_ok();
        let _ = CloseHandle(handle);
        ok && exit_code == STILL_ACTIVE.0 as u32
    }
}

#[cfg(not(windows))]
fn is_process_alive(_pid: u32) -> bool {
    false
}

/// Remove orphaned `vesper-p2p-<old_pid>` temp folders left behind by crashed processes,
/// while never touching the active PID or any currently running process's folder.
pub fn sweep_stale_cache_dirs_in<F>(base_dir: &Path, current_pid: u32, is_pid_alive: F) -> usize
where
    F: Fn(u32) -> bool,
{
    let Ok(entries) = std::fs::read_dir(base_dir) else {
        return 0;
    };
    let mut removed = 0usize;
    for entry in entries.flatten() {
        let file_name = entry.file_name();
        let Some(name) = file_name.to_str() else {
            continue;
        };
        let Some(pid_str) = name.strip_prefix(CACHE_DIR_PREFIX) else {
            continue;
        };
        let Ok(pid) = pid_str.parse::<u32>() else {
            continue;
        };
        if pid == current_pid || is_pid_alive(pid) {
            continue;
        }
        let path = entry.path();
        if path.is_dir() && std::fs::remove_dir_all(&path).is_ok() {
            removed += 1;
        }
    }
    removed
}

pub async fn wait_for_metadata_bounded<F, E>(fut: F, timeout: Duration) -> Result<(), String>
where
    F: Future<Output = Result<(), E>>,
    E: std::fmt::Display,
{
    tokio::time::timeout(timeout, fut)
        .await
        .map_err(|_| {
            format!(
                "timed out after {}s waiting for torrent metadata from peers",
                timeout.as_secs()
            )
        })?
        .map_err(|e| format!("torrent metadata initialization failed: {e}"))
}

impl TorrentEngine {
    pub fn new() -> Self {
        let pid = std::process::id();
        let temp_dir = std::env::temp_dir();
        let _ = sweep_stale_cache_dirs_in(&temp_dir, pid, is_process_alive);
        let cache_dir = temp_dir.join(format!("{CACHE_DIR_PREFIX}{pid}"));
        Self {
            cache_dir,
            session: Mutex::new(None),
            http_server: Mutex::new(None),
            active: Arc::new(RwLock::new(None)),
            token_counter: AtomicU64::new(1),
            shutting_down: AtomicBool::new(false),
        }
    }

    #[cfg(test)]
    pub fn with_cache_dir(cache_dir: PathBuf) -> Self {
        Self {
            cache_dir,
            session: Mutex::new(None),
            http_server: Mutex::new(None),
            active: Arc::new(RwLock::new(None)),
            token_counter: AtomicU64::new(1),
            shutting_down: AtomicBool::new(false),
        }
    }

    #[cfg(test)]
    pub fn cache_dir(&self) -> &PathBuf {
        &self.cache_dir
    }

    async fn ensure_session(&self) -> Result<Arc<Session>, String> {
        let mut guard = self.session.lock().await;
        if let Some(ref s) = *guard {
            return Ok(s.clone());
        }
        std::fs::create_dir_all(&self.cache_dir)
            .map_err(|e| format!("failed to create P2P cache directory: {e}"))?;

        let opts = SessionOptions {
            disable_dht: false,
            disable_dht_persistence: true,
            persistence: None,
            fastresume: false,
            enable_upnp_port_forwarding: false,
            ..Default::default()
        };
        let session = Session::new_with_opts(self.cache_dir.clone(), opts)
            .await
            .map_err(|e| format!("failed to initialize embedded P2P session: {e}"))?;
        *guard = Some(session.clone());
        Ok(session)
    }

    async fn ensure_http_server(&self) -> Result<u16, String> {
        let mut guard = self.http_server.lock().await;
        if let Some(ref srv) = *guard {
            return Ok(srv.port);
        }
        let listener = TcpListener::bind("127.0.0.1:0")
            .await
            .map_err(|e| format!("failed to bind localhost P2P HTTP server: {e}"))?;
        let port = listener
            .local_addr()
            .map_err(|e| format!("failed to read P2P HTTP port: {e}"))?
            .port();
        let cancel = CancellationToken::new();
        let cancel_child = cancel.clone();
        let active_ref = self.active.clone();

        tokio::spawn(async move {
            loop {
                tokio::select! {
                    _ = cancel_child.cancelled() => break,
                    accept_res = listener.accept() => {
                        match accept_res {
                            Ok((stream, _)) => {
                                let _ = stream.set_nodelay(true);
                                let active_clone = active_ref.clone();
                                let srv_cancel = cancel_child.clone();
                                tokio::spawn(async move {
                                    let _ = handle_active_stream_connection(stream, active_clone, srv_cancel).await;
                                });
                            }
                            Err(_) => break,
                        }
                    }
                }
            }
        });

        *guard = Some(HttpServerState { port, cancel });
        Ok(port)
    }

    pub async fn start_stream(
        &self,
        info_hash_or_magnet: &str,
        file_idx: Option<usize>,
        trackers: &[String],
        disable_p2p: bool,
    ) -> Result<StartedTorrentStream, String> {
        self.start_stream_with_timeout(
            info_hash_or_magnet,
            file_idx,
            trackers,
            disable_p2p,
            METADATA_TIMEOUT,
        )
        .await
    }

    pub async fn start_stream_with_timeout(
        &self,
        info_hash_or_magnet: &str,
        file_idx: Option<usize>,
        trackers: &[String],
        disable_p2p: bool,
        metadata_timeout: Duration,
    ) -> Result<StartedTorrentStream, String> {
        if disable_p2p {
            return Err("P2P streaming is disabled in Vesper settings".to_string());
        }
        if self.shutting_down.load(Ordering::SeqCst) {
            return Err("Vesper is shutting down".to_string());
        }

        let magnet = build_magnet_uri(info_hash_or_magnet, trackers)?;

        // Stop any previous torrent before starting a new one so only one stream consumes disk/bandwidth
        self.stop_active().await;

        let session = self.ensure_session().await?;
        let port = self.ensure_http_server().await?;

        let opts = AddTorrentOptions {
            overwrite: true,
            ..Default::default()
        };
        let add_resp = tokio::time::timeout(
            metadata_timeout,
            session.add_torrent(AddTorrent::from_url(&magnet), Some(opts)),
        )
        .await
        .map_err(|_| {
            format!(
                "timed out after {}s resolving torrent magnet metadata from peers",
                metadata_timeout.as_secs()
            )
        })?
        .map_err(|e| format!("failed to add torrent: {e}"))?;

        let (torrent_id, handle) = match add_resp {
            librqbit::AddTorrentResponse::Added(id, h)
            | librqbit::AddTorrentResponse::AlreadyManaged(id, h) => (id, h),
            librqbit::AddTorrentResponse::ListOnly(_) => {
                return Err("torrent opened in list-only mode unexpectedly".to_string());
            }
        };

        if let Err(err) =
            wait_for_metadata_bounded(handle.wait_until_initialized(), metadata_timeout).await
        {
            // Purge dead/0-seed torrent immediately so failover starts clean
            let _ = session.delete(TorrentIdOrHash::Id(torrent_id), true).await;
            return Err(err);
        }

        let files: Vec<(String, u64)> = match handle.with_metadata(|meta| {
            meta.file_infos
                .iter()
                .map(|fi| (fi.relative_filename.to_string_lossy().into_owned(), fi.len))
                .collect()
        }) {
            Ok(f) => f,
            Err(e) => {
                let _ = session.delete(TorrentIdOrHash::Id(torrent_id), true).await;
                return Err(format!("failed to inspect torrent file list: {e}"));
            }
        };

        let Some(chosen_idx) = select_video_file_idx(&files, file_idx) else {
            let _ = session.delete(TorrentIdOrHash::Id(torrent_id), true).await;
            return Err("torrent contains no playable files".to_string());
        };
        let (file_name, file_size) = files[chosen_idx].clone();

        let mut only_files = HashSet::new();
        only_files.insert(chosen_idx);
        let _ = session.update_only_files(&handle, &only_files).await;

        let token = format!("t{}", self.token_counter.fetch_add(1, Ordering::SeqCst));
        let info_hash_hex = handle.info_hash().as_string();
        let url = format!("http://127.0.0.1:{port}/stream/{token}");
        let stream_cancel = CancellationToken::new();

        {
            let mut active_guard = self.active.write().await;
            *active_guard = Some(ActiveStream {
                token,
                torrent_id,
                info_hash: info_hash_hex.clone(),
                file_idx: chosen_idx,
                file_name: file_name.clone(),
                file_size,
                handle,
                cancel: stream_cancel,
            });
        }

        Ok(StartedTorrentStream {
            url,
            info_hash: info_hash_hex,
            file_idx: chosen_idx,
            file_name,
            file_size,
        })
    }

    pub async fn start_file(
        &self,
        file_path: &str,
        file_idx: Option<usize>,
        disable_p2p: bool,
    ) -> Result<StartedTorrentStream, String> {
        if disable_p2p {
            return Err("P2P streaming is disabled in Vesper settings".to_string());
        }
        if self.shutting_down.load(Ordering::SeqCst) {
            return Err("Vesper is shutting down".to_string());
        }
        let bytes = tokio::fs::read(file_path)
            .await
            .map_err(|e| format!("failed to read .torrent file: {e}"))?;

        self.stop_active().await;
        let session = self.ensure_session().await?;
        let port = self.ensure_http_server().await?;
        let opts = AddTorrentOptions {
            overwrite: true,
            ..Default::default()
        };
        let add_resp = tokio::time::timeout(
            METADATA_TIMEOUT,
            session.add_torrent(AddTorrent::from_bytes(bytes), Some(opts)),
        )
        .await
        .map_err(|_| "timed out loading .torrent file".to_string())?
        .map_err(|e| format!("failed to add .torrent file: {e}"))?;

        let (torrent_id, handle) = match add_resp {
            librqbit::AddTorrentResponse::Added(id, h)
            | librqbit::AddTorrentResponse::AlreadyManaged(id, h) => (id, h),
            librqbit::AddTorrentResponse::ListOnly(_) => {
                return Err("torrent opened in list-only mode unexpectedly".to_string());
            }
        };

        if let Err(err) =
            wait_for_metadata_bounded(handle.wait_until_initialized(), METADATA_TIMEOUT).await
        {
            let _ = session.delete(TorrentIdOrHash::Id(torrent_id), true).await;
            return Err(err);
        }

        let files: Vec<(String, u64)> = match handle.with_metadata(|meta| {
            meta.file_infos
                .iter()
                .map(|fi| (fi.relative_filename.to_string_lossy().into_owned(), fi.len))
                .collect()
        }) {
            Ok(f) => f,
            Err(e) => {
                let _ = session.delete(TorrentIdOrHash::Id(torrent_id), true).await;
                return Err(format!("failed to inspect torrent file list: {e}"));
            }
        };

        let Some(chosen_idx) = select_video_file_idx(&files, file_idx) else {
            let _ = session.delete(TorrentIdOrHash::Id(torrent_id), true).await;
            return Err("torrent contains no playable files".to_string());
        };
        let (file_name, file_size) = files[chosen_idx].clone();

        let mut only_files = HashSet::new();
        only_files.insert(chosen_idx);
        let _ = session.update_only_files(&handle, &only_files).await;

        let token = format!("t{}", self.token_counter.fetch_add(1, Ordering::SeqCst));
        let info_hash_hex = handle.info_hash().as_string();
        let url = format!("http://127.0.0.1:{port}/stream/{token}");
        let stream_cancel = CancellationToken::new();

        {
            let mut active_guard = self.active.write().await;
            *active_guard = Some(ActiveStream {
                token,
                torrent_id,
                info_hash: info_hash_hex.clone(),
                file_idx: chosen_idx,
                file_name: file_name.clone(),
                file_size,
                handle,
                cancel: stream_cancel,
            });
        }

        Ok(StartedTorrentStream {
            url,
            info_hash: info_hash_hex,
            file_idx: chosen_idx,
            file_name,
            file_size,
        })
    }

    pub async fn stop_active(&self) {
        let prev = {
            let mut guard = self.active.write().await;
            guard.take()
        };
        if let Some(active) = prev {
            // Immediately cancel all active HTTP readers so FileStream drops and releases pieces
            active.cancel.cancel();
            if let Some(session) = self.session.lock().await.as_ref().cloned() {
                let _ = session.delete(TorrentIdOrHash::Id(active.torrent_id), true).await;
            }
        }
    }

    pub async fn status(&self) -> TorrentStatus {
        let guard = self.active.read().await;
        let Some(ref active) = *guard else {
            return TorrentStatus {
                active: false,
                state: "idle".to_string(),
                ..Default::default()
            };
        };
        let stats = active.handle.stats();
        let (download_speed_mbps, peers) = match stats.live {
            Some(ref live) => (live.download_speed.mbps, live.snapshot.peer_stats.live),
            None => (0.0, 0),
        };
        TorrentStatus {
            active: true,
            info_hash: Some(active.info_hash.clone()),
            file_name: Some(active.file_name.clone()),
            file_size: active.file_size,
            progress_bytes: stats.progress_bytes,
            download_speed_mbps,
            peers,
            state: stats.state.to_string(),
        }
    }

    /// Synchronous best-effort cleanup invoked when Vesper exits.
    pub fn shutdown_and_cleanup(&self) {
        self.shutting_down.store(true, Ordering::SeqCst);
        if let Ok(mut guard) = self.http_server.try_lock() {
            if let Some(srv) = guard.take() {
                srv.cancel.cancel();
            }
        }
        if let Ok(mut active) = self.active.try_write() {
            if let Some(a) = active.take() {
                a.cancel.cancel();
            }
        }
        if let Ok(mut sess_guard) = self.session.try_lock() {
            if let Some(session) = sess_guard.take() {
                session.cancellation_token().cancel();
            }
        }
        if self.cache_dir.exists() {
            let _ = std::fs::remove_dir_all(&self.cache_dir);
        }
    }
}

impl Drop for TorrentEngine {
    fn drop(&mut self) {
        self.shutdown_and_cleanup();
    }
}

pub fn build_magnet_uri(info_hash_or_magnet: &str, trackers: &[String]) -> Result<String, String> {
    let trimmed = info_hash_or_magnet.trim();
    if trimmed.is_empty() {
        return Err("empty infoHash / magnet URI".to_string());
    }
    if trimmed.to_ascii_lowercase().starts_with("magnet:?") {
        let mut uri = trimmed.to_string();
        for tr in trackers {
            let tr_clean = tr.trim();
            if !tr_clean.is_empty() && !uri.contains(tr_clean) {
                uri.push_str("&tr=");
                uri.push_str(&percent_encode_tracker(tr_clean));
            }
        }
        return Ok(uri);
    }

    let hash = trimmed.to_ascii_lowercase();
    let is_hex40 = hash.len() == 40 && hash.bytes().all(|b| b.is_ascii_hexdigit());
    let is_b32 = hash.len() == 32 && hash.bytes().all(|b| matches!(b, b'a'..=b'z' | b'2'..=b'7'));
    if !is_hex40 && !is_b32 {
        return Err(format!("invalid torrent infoHash: {trimmed}"));
    }

    let mut uri = format!("magnet:?xt=urn:btih:{hash}");
    let mut seen: HashSet<String> = HashSet::new();
    for tr in trackers.iter().map(|s| s.as_str()).chain(FALLBACK_TRACKERS.iter().copied()) {
        let tr_clean = tr.trim();
        if tr_clean.is_empty() {
            continue;
        }
        let cleaned = tr_clean.strip_prefix("tracker:").unwrap_or(tr_clean);
        if seen.insert(cleaned.to_string()) {
            uri.push_str("&tr=");
            uri.push_str(&percent_encode_tracker(cleaned));
        }
    }
    Ok(uri)
}

fn percent_encode_tracker(input: &str) -> String {
    let mut out = String::with_capacity(input.len() + 16);
    for b in input.bytes() {
        if b.is_ascii_alphanumeric() || matches!(b, b'-' | b'_' | b'.' | b'~') {
            out.push(b as char);
        } else {
            out.push_str(&format!("%{:02X}", b));
        }
    }
    out
}

pub fn select_video_file_idx(files: &[(String, u64)], requested_idx: Option<usize>) -> Option<usize> {
    if files.is_empty() {
        return None;
    }
    if let Some(idx) = requested_idx {
        if idx < files.len() && files[idx].1 > 0 {
            return Some(idx);
        }
    }

    let is_video = |name: &str| {
        let lower = name.to_ascii_lowercase();
        VIDEO_EXTENSIONS.iter().any(|ext| lower.ends_with(ext))
    };
    let is_sample = |name: &str| {
        let lower = name.to_ascii_lowercase();
        lower.contains("sample") || lower.contains("trailer") || lower.contains("extras/")
    };

    if let Some((idx, _)) = files
        .iter()
        .enumerate()
        .filter(|(_, (name, len))| *len > 0 && is_video(name) && !is_sample(name))
        .max_by_key(|(_, (_, len))| *len)
    {
        return Some(idx);
    }

    if let Some((idx, _)) = files
        .iter()
        .enumerate()
        .filter(|(_, (name, len))| *len > 0 && is_video(name))
        .max_by_key(|(_, (_, len))| *len)
    {
        return Some(idx);
    }

    files
        .iter()
        .enumerate()
        .filter(|(_, (_, len))| *len > 0)
        .max_by_key(|(_, (_, len))| *len)
        .map(|(idx, _)| idx)
}

pub fn mime_type_for_filename(name: &str) -> &'static str {
    let lower = name.to_ascii_lowercase();
    if lower.ends_with(".mkv") {
        "video/x-matroska"
    } else if lower.ends_with(".mp4") || lower.ends_with(".m4v") {
        "video/mp4"
    } else if lower.ends_with(".webm") {
        "video/webm"
    } else if lower.ends_with(".avi") {
        "video/x-msvideo"
    } else if lower.ends_with(".mov") {
        "video/quicktime"
    } else if lower.ends_with(".ts") || lower.ends_with(".m2ts") {
        "video/mp2t"
    } else {
        "application/octet-stream"
    }
}

#[derive(Debug, PartialEq, Eq)]
pub enum ByteRangeResult {
    Full,
    Partial { start: u64, end: u64 },
    Unsatisfiable,
}

pub fn parse_byte_range(header: Option<&str>, total_len: u64) -> ByteRangeResult {
    let Some(raw) = header else {
        return ByteRangeResult::Full;
    };
    if total_len == 0 {
        return ByteRangeResult::Unsatisfiable;
    }
    let trimmed = raw.trim();
    let Some(spec) = trimmed.strip_prefix("bytes=").or_else(|| trimmed.strip_prefix("BYTES=")) else {
        return ByteRangeResult::Full;
    };
    let first_range = spec.split(',').next().unwrap_or("").trim();
    let Some((start_str, end_str)) = first_range.split_once('-') else {
        return ByteRangeResult::Unsatisfiable;
    };

    if start_str.is_empty() {
        let Ok(suffix) = end_str.trim().parse::<u64>() else {
            return ByteRangeResult::Unsatisfiable;
        };
        if suffix == 0 {
            return ByteRangeResult::Unsatisfiable;
        }
        let start = total_len.saturating_sub(suffix);
        return ByteRangeResult::Partial {
            start,
            end: total_len - 1,
        };
    }

    let Ok(start) = start_str.trim().parse::<u64>() else {
        return ByteRangeResult::Unsatisfiable;
    };
    if start >= total_len {
        return ByteRangeResult::Unsatisfiable;
    }

    let end = if end_str.trim().is_empty() {
        total_len - 1
    } else {
        let Ok(parsed_end) = end_str.trim().parse::<u64>() else {
            return ByteRangeResult::Unsatisfiable;
        };
        if parsed_end < start {
            return ByteRangeResult::Unsatisfiable;
        }
        parsed_end.min(total_len - 1)
    };

    ByteRangeResult::Partial { start, end }
}

async fn handle_active_stream_connection(
    stream: TcpStream,
    active_lock: Arc<RwLock<Option<ActiveStream>>>,
    server_cancel: CancellationToken,
) -> std::io::Result<()> {
    let (read_half, mut write_half) = stream.into_split();
    let mut reader = BufReader::new(read_half);

    let mut request_line = String::new();
    if reader.read_line(&mut request_line).await? == 0 {
        return Ok(());
    }
    let mut parts = request_line.split_whitespace();
    let method = parts.next().unwrap_or("");
    let path = parts.next().unwrap_or("");

    let mut range_header: Option<String> = None;
    loop {
        let mut line = String::new();
        let n = reader.read_line(&mut line).await?;
        if n == 0 || line == "\r\n" || line == "\n" {
            break;
        }
        if let Some((k, v)) = line.split_once(':') {
            if k.trim().eq_ignore_ascii_case("range") {
                range_header = Some(v.trim().to_string());
            }
        }
    }

    let token = path.strip_prefix("/stream/").unwrap_or("");
    let matched = {
        let guard = active_lock.read().await;
        guard.as_ref().and_then(|a| {
            if !token.is_empty() && a.token == token {
                Some((
                    a.handle.clone(),
                    a.file_idx,
                    a.file_name.clone(),
                    a.file_size,
                    a.cancel.clone(),
                ))
            } else {
                None
            }
        })
    };

    let Some((handle, file_idx, file_name, file_size, stream_cancel)) = matched else {
        write_half
            .write_all(b"HTTP/1.1 404 Not Found\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
            .await?;
        return Ok(());
    };

    let file_stream = match handle.stream(file_idx) {
        Ok(fs) => fs,
        Err(_) => {
            write_half
                .write_all(
                    b"HTTP/1.1 503 Service Unavailable\r\nContent-Length: 0\r\nConnection: close\r\n\r\n",
                )
                .await?;
            return Ok(());
        }
    };

    // Per-connection cancellation token triggered immediately if client disconnects (e.g., rapid libmpv seek),
    // stream stops, or server shuts down — dropping FileStream promptly so old seek offsets never starve playback.
    let conn_cancel = CancellationToken::new();
    let disconnect_cancel = conn_cancel.clone();
    let mut raw_read = reader.into_inner();
    let watcher = tokio::spawn(async move {
        let mut probe = [0u8; 16];
        loop {
            tokio::select! {
                _ = disconnect_cancel.cancelled() => break,
                res = raw_read.read(&mut probe) => {
                    match res {
                        Ok(0) | Err(_) => {
                            disconnect_cancel.cancel();
                            break;
                        }
                        Ok(_) => {}
                    }
                }
            }
        }
    });

    let combined_cancel = CancellationToken::new();
    let c1 = combined_cancel.clone();
    let c_conn = conn_cancel.clone();
    let c_stream = stream_cancel.clone();
    let c_srv = server_cancel.clone();
    let combiner = tokio::spawn(async move {
        tokio::select! {
            _ = c_conn.cancelled() => {}
            _ = c_stream.cancelled() => {}
            _ = c_srv.cancelled() => {}
            _ = c1.cancelled() => {}
        }
        c1.cancel();
    });

    let res = serve_seekable_http(
        method,
        range_header.as_deref(),
        file_stream,
        file_size,
        mime_type_for_filename(&file_name),
        &mut write_half,
        combined_cancel.clone(),
        CHUNK_READ_TIMEOUT,
    )
    .await;

    combined_cancel.cancel();
    conn_cancel.cancel();
    watcher.abort();
    combiner.abort();
    res
}

pub async fn serve_seekable_http<R, W>(
    method: &str,
    range_header: Option<&str>,
    mut source: R,
    total_len: u64,
    content_type: &str,
    writer: &mut W,
    cancel: CancellationToken,
    read_timeout: Duration,
) -> std::io::Result<()>
where
    R: AsyncRead + AsyncSeek + Unpin,
    W: AsyncWriteExt + Unpin,
{
    if method != "GET" && method != "HEAD" {
        writer
            .write_all(b"HTTP/1.1 405 Method Not Allowed\r\nContent-Length: 0\r\nConnection: close\r\n\r\n")
            .await?;
        return Ok(());
    }

    let (start, to_send) = match parse_byte_range(range_header, total_len) {
        ByteRangeResult::Unsatisfiable => {
            let resp = format!(
                "HTTP/1.1 416 Range Not Satisfiable\r\nContent-Range: bytes */{total_len}\r\nContent-Length: 0\r\nConnection: close\r\n\r\n"
            );
            writer.write_all(resp.as_bytes()).await?;
            return Ok(());
        }
        ByteRangeResult::Partial { start, end } => {
            let content_len = end - start + 1;
            let header = format!(
                "HTTP/1.1 206 Partial Content\r\nContent-Type: {content_type}\r\nAccept-Ranges: bytes\r\nContent-Range: bytes {start}-{end}/{total_len}\r\nContent-Length: {content_len}\r\nConnection: close\r\n\r\n"
            );
            writer.write_all(header.as_bytes()).await?;
            (start, content_len)
        }
        ByteRangeResult::Full => {
            let header = format!(
                "HTTP/1.1 200 OK\r\nContent-Type: {content_type}\r\nAccept-Ranges: bytes\r\nContent-Length: {total_len}\r\nConnection: close\r\n\r\n"
            );
            writer.write_all(header.as_bytes()).await?;
            (0u64, total_len)
        }
    };

    if method == "GET" && to_send > 0 {
        if start > 0 {
            source.seek(SeekFrom::Start(start)).await?;
        }
        let mut remaining = to_send;
        let mut buf = vec![0u8; STREAM_CHUNK_BYTES];
        while remaining > 0 {
            let want = (remaining as usize).min(buf.len());
            let read_res = tokio::select! {
                biased;
                _ = cancel.cancelled() => return Ok(()),
                r = tokio::time::timeout(read_timeout, source.read(&mut buf[..want])) => r,
            };
            let n = match read_res {
                Ok(Ok(0)) => break,
                Ok(Ok(n)) => n,
                Ok(Err(_)) | Err(_) => break,
            };
            let write_res = tokio::select! {
                biased;
                _ = cancel.cancelled() => return Ok(()),
                w = writer.write_all(&buf[..n]) => w,
            };
            if write_res.is_err() {
                break;
            }
            remaining -= n as u64;
        }
    }

    let _ = writer.flush().await;
    Ok(())
}

#[tauri::command]
pub async fn start_torrent_stream(
    info_hash: String,
    file_idx: Option<usize>,
    trackers: Option<Vec<String>>,
    disable_p2p: bool,
    engine: tauri::State<'_, Arc<TorrentEngine>>,
) -> Result<StartedTorrentStream, String> {
    engine
        .start_stream(&info_hash, file_idx, trackers.as_deref().unwrap_or(&[]), disable_p2p)
        .await
}

#[tauri::command]
pub async fn start_torrent_file(
    file_path: String,
    file_idx: Option<usize>,
    disable_p2p: bool,
    engine: tauri::State<'_, Arc<TorrentEngine>>,
) -> Result<StartedTorrentStream, String> {
    engine.start_file(&file_path, file_idx, disable_p2p).await
}

#[tauri::command]
pub async fn stop_torrent_stream(
    engine: tauri::State<'_, Arc<TorrentEngine>>,
) -> Result<(), String> {
    engine.stop_active().await;
    Ok(())
}

#[tauri::command]
pub async fn get_torrent_status(
    engine: tauri::State<'_, Arc<TorrentEngine>>,
) -> Result<TorrentStatus, String> {
    Ok(engine.status().await)
}

#[tauri::command]
pub async fn get_p2p_status(
    base_url: Option<String>,
    disable_p2p: bool,
    engine: tauri::State<'_, Arc<TorrentEngine>>,
) -> Result<P2pEngineStatus, String> {
    let external = crate::stremio_proxy::check_streaming_server(base_url).await;
    if disable_p2p {
        return Ok(P2pEngineStatus {
            mode: "disabled".to_string(),
            external_running: external.running,
            external_url: external.base_url,
            embedded_ready: false,
            active_torrent: None,
        });
    }
    let status = engine.status().await;
    let mode = if external.running {
        "external".to_string()
    } else {
        "embedded".to_string()
    };
    Ok(P2pEngineStatus {
        mode,
        external_running: external.running,
        external_url: external.base_url,
        embedded_ready: true,
        active_torrent: if status.active { Some(status) } else { None },
    })
}

#[cfg(test)]
mod tests {
    use super::*;
    use std::io::Cursor;
    use std::pin::Pin;
    use std::task::{Context, Poll};

    struct StalledSeekableReader {
        dropped: Arc<AtomicBool>,
    }

    impl Drop for StalledSeekableReader {
        fn drop(&mut self) {
            self.dropped.store(true, Ordering::SeqCst);
        }
    }

    impl AsyncRead for StalledSeekableReader {
        fn poll_read(
            self: Pin<&mut Self>,
            _cx: &mut Context<'_>,
            _buf: &mut tokio::io::ReadBuf<'_>,
        ) -> Poll<std::io::Result<()>> {
            Poll::Pending
        }
    }

    impl AsyncSeek for StalledSeekableReader {
        fn start_seek(self: Pin<&mut Self>, _position: SeekFrom) -> std::io::Result<()> {
            Ok(())
        }
        fn poll_complete(self: Pin<&mut Self>, _cx: &mut Context<'_>) -> Poll<std::io::Result<u64>> {
            Poll::Ready(Ok(0))
        }
    }

    #[test]
    fn selects_requested_file_or_largest_non_sample_video() {
        let files = vec![
            ("Movie.2025.Sample.mkv".to_string(), 90_000_000),
            ("Movie.2025.2160p.mkv".to_string(), 4_000_000_000),
            ("README.txt".to_string(), 1024),
        ];
        assert_eq!(select_video_file_idx(&files, None), Some(1));
        assert_eq!(select_video_file_idx(&files, Some(0)), Some(0));
        assert_eq!(select_video_file_idx(&files, Some(99)), Some(1));
        assert_eq!(select_video_file_idx(&[], None), None);
    }

    #[test]
    fn builds_valid_magnet_uri_and_rejects_bad_hash() {
        let hash = "0123456789abcdef0123456789abcdef01234567";
        let uri = build_magnet_uri(hash, &["tracker:udp://custom.example:80".to_string()]).unwrap();
        assert!(uri.starts_with(&format!("magnet:?xt=urn:btih:{hash}")));
        assert!(uri.contains("custom.example"));
        assert!(uri.contains("opentrackr.org"));

        let existing = "magnet:?xt=urn:btih:0123456789abcdef0123456789abcdef01234567&dn=Demo";
        assert!(build_magnet_uri(existing, &[]).unwrap().starts_with(existing));

        assert!(build_magnet_uri("not-a-valid-hash", &[]).is_err());
    }

    #[test]
    fn parses_http_byte_ranges_accurately() {
        assert_eq!(parse_byte_range(None, 100), ByteRangeResult::Full);
        assert_eq!(
            parse_byte_range(Some("bytes=0-9"), 100),
            ByteRangeResult::Partial { start: 0, end: 9 }
        );
        assert_eq!(
            parse_byte_range(Some("bytes=50-"), 100),
            ByteRangeResult::Partial { start: 50, end: 99 }
        );
        assert_eq!(
            parse_byte_range(Some("bytes=-10"), 100),
            ByteRangeResult::Partial { start: 90, end: 99 }
        );
        assert_eq!(
            parse_byte_range(Some("bytes=50-9999"), 100),
            ByteRangeResult::Partial { start: 50, end: 99 }
        );
        assert_eq!(parse_byte_range(Some("bytes=100-120"), 100), ByteRangeResult::Unsatisfiable);
        assert_eq!(parse_byte_range(Some("bytes=20-10"), 100), ByteRangeResult::Unsatisfiable);
    }

    #[test]
    fn sweeps_only_dead_pid_cache_dirs_and_preserves_live_and_unrelated_dirs() {
        let base = std::env::temp_dir().join(format!("vesper-sweep-test-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&base);
        std::fs::create_dir_all(base.join("vesper-p2p-1111")).unwrap();
        std::fs::create_dir_all(base.join("vesper-p2p-2222")).unwrap();
        std::fs::create_dir_all(base.join("vesper-p2p-3333")).unwrap();
        std::fs::create_dir_all(base.join("unrelated-folder")).unwrap();

        let removed = sweep_stale_cache_dirs_in(&base, 2222, |pid| pid == 3333);
        assert_eq!(removed, 1);
        assert!(!base.join("vesper-p2p-1111").exists());
        assert!(base.join("vesper-p2p-2222").exists());
        assert!(base.join("vesper-p2p-3333").exists());
        assert!(base.join("unrelated-folder").exists());

        let _ = std::fs::remove_dir_all(&base);
    }

    #[tokio::test]
    async fn enforces_disable_p2p_without_creating_cache_dir() {
        let dir = std::env::temp_dir().join(format!("vesper-p2p-disable-test-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        let engine = TorrentEngine::with_cache_dir(dir);
        let res = engine
            .start_stream("0123456789abcdef0123456789abcdef01234567", Some(0), &[], true)
            .await;
        assert!(res.is_err());
        assert!(!engine.cache_dir().exists());
    }

    #[tokio::test]
    async fn cold_swarm_metadata_timeout_propagates_clean_error() {
        let err = wait_for_metadata_bounded(
            std::future::pending::<Result<(), String>>(),
            Duration::from_millis(40),
        )
        .await
        .unwrap_err();
        assert!(err.contains("timed out"), "unexpected error: {err}");
    }

    #[tokio::test]
    async fn shutdown_and_cleanup_removes_cache_dir() {
        let dir = std::env::temp_dir().join(format!("vesper-p2p-cleanup-test-{}", std::process::id()));
        let _ = std::fs::remove_dir_all(&dir);
        let engine = TorrentEngine::with_cache_dir(dir);
        std::fs::create_dir_all(engine.cache_dir()).unwrap();
        assert!(engine.cache_dir().exists());
        engine.shutdown_and_cleanup();
        assert!(!engine.cache_dir().exists());
    }

    #[tokio::test]
    async fn stalled_reader_cancels_and_drops_immediately_on_abort() {
        let dropped = Arc::new(AtomicBool::new(false));
        let reader = StalledSeekableReader {
            dropped: dropped.clone(),
        };
        let cancel = CancellationToken::new();
        let cancel_trigger = cancel.clone();
        let mut sink = Vec::new();

        let trigger = tokio::spawn(async move {
            tokio::time::sleep(Duration::from_millis(25)).await;
            cancel_trigger.cancel();
        });

        let started = std::time::Instant::now();
        serve_seekable_http(
            "GET",
            Some("bytes=0-1023"),
            reader,
            10_000,
            "video/x-matroska",
            &mut sink,
            cancel,
            Duration::from_secs(10),
        )
        .await
        .unwrap();
        let _ = trigger.await;

        assert!(started.elapsed() < Duration::from_secs(1));
        assert!(dropped.load(Ordering::SeqCst));
    }

    #[tokio::test]
    async fn localhost_http_range_server_serves_concurrent_start_mid_end_seeks_and_416() {
        let payload = Arc::new((0u8..=255).cycle().take(4096).collect::<Vec<u8>>());
        let listener = TcpListener::bind("127.0.0.1:0").await.unwrap();
        let addr = listener.local_addr().unwrap();
        let cancel = CancellationToken::new();
        let cancel_srv = cancel.clone();
        let data_srv = payload.clone();

        let srv_task = tokio::spawn(async move {
            loop {
                tokio::select! {
                    _ = cancel_srv.cancelled() => break,
                    Ok((stream, _)) = listener.accept() => {
                        let data = data_srv.clone();
                        let req_cancel = cancel_srv.clone();
                        tokio::spawn(async move {
                            let (read_half, mut write_half) = stream.into_split();
                            let mut reader = BufReader::new(read_half);
                            let mut req = String::new();
                            let _ = reader.read_line(&mut req).await;
                            let mut parts = req.split_whitespace();
                            let method = parts.next().unwrap_or("");
                            let mut range = None;
                            loop {
                                let mut line = String::new();
                                let n = reader.read_line(&mut line).await.unwrap_or(0);
                                if n == 0 || line == "\r\n" || line == "\n" { break; }
                                if let Some((k, v)) = line.split_once(':') {
                                    if k.trim().eq_ignore_ascii_case("range") {
                                        range = Some(v.trim().to_string());
                                    }
                                }
                            }
                            let cursor = Cursor::new((*data).clone());
                            let _ = serve_seekable_http(
                                method,
                                range.as_deref(),
                                cursor,
                                data.len() as u64,
                                "video/x-matroska",
                                &mut write_half,
                                req_cancel,
                                Duration::from_secs(5),
                            ).await;
                        });
                    }
                }
            }
        });

        let client = reqwest::Client::new();
        let base = format!("http://{addr}/stream/test");

        // Concurrent MKV-style seeks: header (start), Cues (suffix end), mid-file, full GET, HEAD, 416
        let (r_head, r_start, r_end, r_mid, r_full, r_416) = tokio::join!(
            client.head(&base).send(),
            client.get(&base).header("Range", "bytes=0-63").send(),
            client.get(&base).header("Range", "bytes=-64").send(),
            client.get(&base).header("Range", "bytes=1500-1755").send(),
            client.get(&base).send(),
            client.get(&base).header("Range", "bytes=99999-100000").send(),
        );

        let r_head = r_head.unwrap();
        assert_eq!(r_head.status().as_u16(), 200);
        assert_eq!(
            r_head.headers().get("accept-ranges").and_then(|v| v.to_str().ok()),
            Some("bytes")
        );

        let r_start = r_start.unwrap();
        assert_eq!(r_start.status().as_u16(), 206);
        assert_eq!(r_start.bytes().await.unwrap().as_ref(), &payload[0..64]);

        let r_end = r_end.unwrap();
        assert_eq!(r_end.status().as_u16(), 206);
        assert_eq!(r_end.bytes().await.unwrap().as_ref(), &payload[4096 - 64..4096]);

        let r_mid = r_mid.unwrap();
        assert_eq!(r_mid.status().as_u16(), 206);
        assert_eq!(r_mid.bytes().await.unwrap().as_ref(), &payload[1500..1756]);

        let r_full = r_full.unwrap();
        assert_eq!(r_full.status().as_u16(), 200);
        assert_eq!(r_full.bytes().await.unwrap().as_ref(), payload.as_slice());

        let r_416 = r_416.unwrap();
        assert_eq!(r_416.status().as_u16(), 416);

        cancel.cancel();
        let _ = srv_task.await;
    }

    #[tokio::test]
    #[ignore = "Requires live BitTorrent DHT/UDP peers; run explicitly for soak testing"]
    async fn live_public_domain_torrent_smoke() {
        // Sintel (Blender Foundation open movie, CC-BY)
        let sintel_hash = "08ada5a7a6183aae1e09d831df6748d566095a10";
        let engine = TorrentEngine::new();
        let res = engine
            .start_stream_with_timeout(sintel_hash, None, &[], false, Duration::from_secs(15))
            .await;
        match res {
            Ok(started) => {
                println!(
                    "LIVE_P2P_METADATA_OK: {} ({} bytes) -> {}",
                    started.file_name, started.file_size, started.url
                );
                let client = reqwest::Client::builder()
                    .timeout(Duration::from_secs(10))
                    .build()
                    .unwrap();
                let head = client.head(&started.url).send().await.unwrap();
                assert_eq!(head.status().as_u16(), 200);
                println!("LIVE_P2P_HEAD_OK: status=200");
            }
            Err(e) => {
                println!("LIVE_P2P_TIMEOUT_OR_BLOCKED: {e}");
            }
        }
        engine.stop_active().await;
        engine.shutdown_and_cleanup();
        assert!(!engine.cache_dir().exists());
    }
}
