import { invoke } from "@tauri-apps/api/core";
import { listen, type UnlistenFn } from "@tauri-apps/api/event";
import { isTauri } from "./http";
import type { Anime4KPreset, AudioPreset, VisualProfile } from "./types";

export interface MpvStatus {
  loaded: boolean;
  dll_path: string | null;
  portable_config: string;
  version: string | null;
  error: string | null;
}

export interface DesktopBehaviorSettings {
  closeOnExit: boolean;
  useDarkTheme: boolean;
  pauseOnMinimize: boolean;
  pauseOnLostFocus: boolean;
  autoFullscreen: boolean;
  discordRpc: boolean;
}

export interface StartedTorrentStream {
  url: string;
  info_hash: string;
  file_idx: number;
  file_name: string;
  file_size: number;
}

export interface TorrentStatus {
  active: boolean;
  info_hash: string | null;
  file_name: string | null;
  file_size: number;
  progress_bytes: number;
  download_speed_mbps: number;
  peers: number;
  state: string;
}

export interface P2pEngineStatus {
  mode: "disabled" | "external" | "embedded";
  external_running: boolean;
  external_url: string;
  embedded_ready: boolean;
  active_torrent: TorrentStatus | null;
}

export const mpvApi = {
  async status(): Promise<MpvStatus> {
    if (!isTauri()) {
      return {
        loaded: false,
        dll_path: null,
        portable_config: "portable_config",
        version: null,
        error: "Browser preview mode",
      };
    }
    return invoke<MpvStatus>("mpv_status");
  },

  async load(url: string, startSecs?: number, title?: string, headers?: string[]): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_load", {
      url,
      startSecs: startSecs ?? null,
      title: title ?? null,
      headers: headers ?? null,
    });
  },

  async stop(): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_stop");
  },

  async command(args: string[]): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_command", { args });
  },

  async setProperty(name: string, value: string): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_set_property", { name, value });
  },

  async getProperty(name: string): Promise<string | null> {
    if (!isTauri()) return null;
    return invoke<string | null>("mpv_get_property", { name });
  },

  async toggleRtxVsr(): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_toggle_rtx_vsr");
  },

  async setDialogueBoost(enabled: boolean, channels?: number): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_set_dialogue_boost", { enabled, channels: channels ?? 2 });
  },

  async setAnime4K(preset: Anime4KPreset): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_set_anime4k", { preset });
  },

  async setVisualProfile(profile: VisualProfile): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_set_visual_profile", { profile });
  },

  async setAudioPreset(preset: AudioPreset): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_set_audio_preset", { preset });
  },

  async setSvp(enabled: boolean): Promise<void> {
    if (!isTauri()) return;
    await invoke("mpv_set_svp", { enabled });
  },

  async togglePip(): Promise<boolean> {
    if (!isTauri()) return false;
    return invoke<boolean>("toggle_pip");
  },

  async exitPip(): Promise<void> {
    if (!isTauri()) return;
    await invoke("exit_pip").catch(() => {});
  },

  onProperty(cb: (name: string, value: any) => void): Promise<UnlistenFn> {
    if (!isTauri()) return Promise.resolve(() => {});
    return listen<{ name: string; value: any }>("mpv:property", (e) =>
      cb(e.payload.name, e.payload.value)
    );
  },

  onEvent(cb: (payload: { event: string; reason?: number; error?: string }) => void): Promise<UnlistenFn> {
    if (!isTauri()) return Promise.resolve(() => {});
    return listen<{ event: string; reason?: number; error?: string }>("mpv:event", (e) =>
      cb(e.payload)
    );
  },
};

export const desktopApi = {
  async setDiscordActivity(details: string, state: string, startTs?: number, endTs?: number) {
    if (!isTauri()) return;
    await invoke("discord_set_activity", {
      details,
      state,
      startTs: startTs ?? null,
      endTs: endTs ?? null,
    });
  },
  async clearDiscord() {
    if (!isTauri()) return;
    await invoke("discord_clear");
  },
  async setDiscordEnabled(enabled: boolean) {
    if (!isTauri()) return;
    await invoke("discord_set_enabled", { enabled });
  },
  async getDesktopSettings(): Promise<DesktopBehaviorSettings> {
    if (!isTauri()) {
      return {
        closeOnExit: true,
        useDarkTheme: true,
        pauseOnMinimize: false,
        pauseOnLostFocus: false,
        autoFullscreen: false,
        discordRpc: true,
      };
    }
    return invoke<DesktopBehaviorSettings>("get_desktop_settings");
  },
  async saveDesktopSettings(settings: DesktopBehaviorSettings): Promise<void> {
    if (!isTauri()) return;
    await invoke("save_desktop_settings", { settings });
  },
  async openPortableConfig(): Promise<void> {
    if (!isTauri()) return;
    await invoke("open_portable_config");
  },
  async writeSmartTrackPrefs(
    audioLangs: string,
    subLangs: string,
    rejectSubWords: string,
    preferOriginalAudio?: boolean
  ) {
    if (!isTauri()) return;
    await invoke("write_smart_track_prefs", {
      audioLangs,
      subLangs,
      rejectSubWords,
      preferOriginalAudio: preferOriginalAudio ?? null,
    });
  },
  async checkStreamingServer(baseUrl?: string) {
    if (!isTauri()) return { running: false, base_url: baseUrl || "http://127.0.0.1:11470" };
    return invoke<{ running: boolean; base_url: string }>("check_streaming_server", {
      baseUrl: baseUrl ?? null,
    });
  },
  async startTorrentStream(
    infoHash: string,
    fileIdx?: number,
    trackers?: string[],
    disableP2P = false
  ): Promise<StartedTorrentStream> {
    if (!isTauri()) {
      throw new Error("Embedded P2P engine is only available in the Windows desktop app");
    }
    return invoke<StartedTorrentStream>("start_torrent_stream", {
      infoHash,
      fileIdx: typeof fileIdx === "number" ? fileIdx : null,
      trackers: trackers && trackers.length > 0 ? trackers : null,
      disableP2p: disableP2P,
    });
  },
  async startTorrentFile(
    filePath: string,
    fileIdx?: number,
    disableP2P = false
  ): Promise<StartedTorrentStream> {
    if (!isTauri()) {
      throw new Error("Embedded P2P engine is only available in the Windows desktop app");
    }
    return invoke<StartedTorrentStream>("start_torrent_file", {
      filePath,
      fileIdx: typeof fileIdx === "number" ? fileIdx : null,
      disableP2p: disableP2P,
    });
  },
  async stopTorrentStream(): Promise<void> {
    if (!isTauri()) return;
    await invoke("stop_torrent_stream");
  },
  async getTorrentStatus(): Promise<TorrentStatus> {
    if (!isTauri()) {
      return {
        active: false,
        info_hash: null,
        file_name: null,
        file_size: 0,
        progress_bytes: 0,
        download_speed_mbps: 0,
        peers: 0,
        state: "idle",
      };
    }
    return invoke<TorrentStatus>("get_torrent_status");
  },
  async getP2pStatus(baseUrl?: string, disableP2P = false): Promise<P2pEngineStatus> {
    if (!isTauri()) {
      return {
        mode: disableP2P ? "disabled" : "embedded",
        external_running: false,
        external_url: baseUrl || "http://127.0.0.1:11470",
        embedded_ready: !disableP2P,
        active_torrent: null,
      };
    }
    return invoke<P2pEngineStatus>("get_p2p_status", {
      baseUrl: baseUrl ?? null,
      disableP2p: disableP2P,
    });
  },
  async pickMediaFile(): Promise<string | null> {
    if (!isTauri()) return null;
    return invoke<string | null>("pick_media_file");
  },
  async pickSubtitleFile(): Promise<string | null> {
    if (!isTauri()) return null;
    return invoke<string | null>("pick_subtitle_file");
  },
  async prepareSubtitleFile(path: string, lang?: string): Promise<string> {
    if (!isTauri()) return path;
    return invoke<string>("prepare_subtitle_file", { path, lang: lang ?? null });
  },
  async fetchAndVerifySubtitle(
    url: string,
    videoDurationSec?: number,
    videoFps?: number,
    subFpsMilli?: number,
    referenceUrl?: string,
    lang?: string
  ): Promise<{ path: string; cue_count: number; resync_note?: string | null }> {
    return invoke("fetch_and_verify_subtitle", {
      url,
      videoDurationSec: videoDurationSec ?? null,
      videoFps: videoFps ?? null,
      subFpsMilli: subFpsMilli ?? null,
      referenceUrl: referenceUrl ?? null,
      lang: lang ?? null,
    });
  },
  async computeOpenSubtitlesHash(
    url: string,
    headers?: string[]
  ): Promise<{ hash: string; size: number } | null> {
    if (!isTauri()) return null;
    return invoke<{ hash: string; size: number } | null>("compute_opensubtitles_hash", {
      url,
      headers: headers ?? null,
    });
  },
  async setRtxVsrPersisted(enabled: boolean): Promise<void> {
    if (!isTauri()) return;
    await invoke("set_rtx_vsr_persisted", { enabled });
  },
  async setUiScale(percent: number): Promise<void> {
    const clamped = Number.isFinite(percent)
      ? Math.min(225, Math.max(75, Math.round(percent)))
      : 100;
    const scale = clamped / 100;
    if (isTauri()) {
      await invoke("set_ui_scale", { scale });
    } else if (typeof document !== "undefined") {
      (document.documentElement.style as unknown as { zoom: string }).zoom = String(scale);
    }
  },
  async setCursorVisible(visible: boolean): Promise<void> {
    if (!isTauri()) return;
    await invoke("set_cursor_visible", { visible }).catch(() => {});
  },
  async setWakeLock(active: boolean): Promise<void> {
    if (!isTauri()) return;
    await invoke("set_wake_lock", { active }).catch(() => {});
  },
  async updateMediaMetadata(title: string, subtitle: string | null, playing: boolean): Promise<void> {
    if (!isTauri()) return;
    await invoke("update_media_metadata", { title, subtitle, playing }).catch(() => {});
  },
  async getLaunchArgs(): Promise<string[]> {
    if (!isTauri()) return [];
    return invoke<string[]>("get_launch_args");
  },
};
