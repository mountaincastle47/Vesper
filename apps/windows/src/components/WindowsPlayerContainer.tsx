import React, { useCallback, useEffect, useRef, useState } from "react";
import { listen } from "@tauri-apps/api/event";
import { PlayerOverlay } from "./PlayerOverlay";
import { isTauri } from "../services/http";
import { findWorldLang, inferOriginalLanguage } from "../services/languages";
import { desktopApi, mpvApi } from "../services/mpv";
import {
  canonicalTitleKey,
  getTitleSpeed,
  getTitleSubLang,
  setTitleSpeed,
  setTitleSubLang,
} from "../services/profiles";
import {
  buildStremioLibraryPutItem,
  computeSafeResumeSecs,
  extractImdbId,
  fetchAddonManifest,
  fetchMeta,
  fetchStreams,
  fetchSubtitles,
  findMatchingRawLibraryItems,
  findNextEpisode,
  isSameLibraryTitle,
  parseVideoId,
  resolveLibraryTargetId,
  saveLibraryItems,
} from "../services/stremio";
import {
  FAILOVER_MAX_TRIES,
  FAILOVER_STALL_MS,
  findLowerQualityFallback,
  rankStreams,
  resolveWindowsPlayableUrl,
} from "../services/streamsResolver";
import {
  autoOutroWindowMs,
  fetchIntroDbSegments,
  mergeTimelineMarkers,
  shouldAutoSkipIntro,
  shouldAutoSkipOutro,
  type IntroSegment,
  type MkvChapter,
} from "../services/timelineMarkers";
import type {
  AddonSubtitle,
  MetaPreview,
  MpvTrack,
  Profile,
  ProfileSettings,
  StremioAddon,
  TimelineMarker,
} from "../services/types";
import type {
  PlaybackSession,
  SourcesModalState,
  WindowsPlayerLaunchRequest,
} from "../hooks/windowsTypes";

interface Props {
  activeProfile: Profile;
  addons: StremioAddon[];
  setAddons: React.Dispatch<React.SetStateAction<StremioAddon[]>>;
  launchRequest: WindowsPlayerLaunchRequest | null;
  rawLibraryMapRef: React.MutableRefObject<Map<string, any>>;
  setLibraryItems: React.Dispatch<React.SetStateAction<MetaPreview[]>>;
  setContinueWatching: React.Dispatch<React.SetStateAction<MetaPreview[]>>;
  setSelectedItem: React.Dispatch<React.SetStateAction<MetaPreview | null>>;
  onOpenSourcesModal: (modal: SourcesModalState) => void;
  onSessionActiveChange: (active: boolean) => void;
  onRtxVsrActiveChange: (active: boolean) => void;
  onUpdateSettings: (patch: Partial<ProfileSettings>) => void;
  isFullscreen: boolean;
  onToggleFullscreen: () => void;
  showToast: (msg: string) => void;
}

export const WindowsPlayerContainer: React.FC<Props> = React.memo(({
  activeProfile,
  addons,
  setAddons,
  launchRequest,
  rawLibraryMapRef,
  setLibraryItems,
  setContinueWatching,
  setSelectedItem,
  onOpenSourcesModal,
  onSessionActiveChange,
  onRtxVsrActiveChange,
  onUpdateSettings: handleUpdateSettings,
  isFullscreen,
  onToggleFullscreen,
  showToast,
}) => {
  const [session, setSession] = useState<PlaybackSession | null>(null);
  const [timePos, setTimePos] = useState(0);
  const [duration, setDuration] = useState(0);
  const [paused, setPaused] = useState(false);
  const [buffering, setBuffering] = useState(false);
  const [cacheDuration, setCacheDuration] = useState(0);
  const [volume, setVolume] = useState(100);
  const [muted, setMuted] = useState(false);
  const [speed, setSpeed] = useState(1);
  const [activeSid, setActiveSid] = useState<string>("no");
  const [originalLang, setOriginalLang] = useState<string | null>(null);
  const [tracks, setTracks] = useState<MpvTrack[]>([]);
  const [addonSubtitles, setAddonSubtitles] = useState<AddonSubtitle[]>([]);
  const [addonSubsLoading, setAddonSubsLoading] = useState(false);
  const [mkvChapters, setMkvChapters] = useState<MkvChapter[]>([]);
  const [markers, setMarkers] = useState<TimelineMarker[]>([]);
  const [rtxVsrActive, setRtxVsrActive] = useState(false);
  const [rtxVsrPersisted, setRtxVsrPersisted] = useState(false);
  const [rtxVsrReason, setRtxVsrReason] = useState("");
  const [notifySkipText, setNotifySkipText] = useState("");
  const [notifySkipHint, setNotifySkipHint] = useState("");
  const [mpvSubDelay, setMpvSubDelay] = useState(0);
  const [subAutoSyncStatus, setSubAutoSyncStatus] = useState("");
  const [failoverBanner, setFailoverBanner] = useState<string | null>(null);
  const [lowerQualityOffer, setLowerQualityOffer] = useState<number | null>(null);

  const sessionRef = useRef<PlaybackSession | null>(null);
  const timePosRef = useRef(0);
  const durationRef = useRef(0);
  const eofHandledRef = useRef(false);
  const introDbResolvedRef = useRef(false);
  const introDbDataRef = useRef<{ segments: IntroSegment[]; outroAtMs: number }>({
    segments: [],
    outroAtMs: 0,
  });
  const introAutoSkippedStartsRef = useRef<Set<number>>(new Set());
  const introAutoFallbackDoneRef = useRef(false);
  const outroAutoSkippedRef = useRef(false);
  const hasNextEpisodeRef = useRef<boolean | null>(null);
  const stallTimerRef = useRef<number | undefined>(undefined);
  const streamStartGenRef = useRef(0);
  const bufferCountRef = useRef(0);
  const bufferTimestampsRef = useRef<number[]>([]);
  const lastHandledLaunchIdRef = useRef<number>(0);

  useEffect(() => {
    sessionRef.current = session;
    const isPlaying = Boolean(session);
    document.documentElement.classList.toggle("playing-video", isPlaying);
    document.body.classList.toggle("playing-video", isPlaying);
    onSessionActiveChange(isPlaying);
  }, [session, onSessionActiveChange]);

  useEffect(() => {
    onRtxVsrActiveChange(rtxVsrActive);
  }, [rtxVsrActive, onRtxVsrActiveChange]);

  const applySettingsToMpv = useCallback(
    (s: ProfileSettings, isBinge = false, rememberedSubLang?: string | null) => {
      mpvApi.setProperty("alang", s.audioLangs);
      if (rememberedSubLang === "off") {
        mpvApi.setProperty("sid", "no");
      } else if (rememberedSubLang) {
        const found = findWorldLang(rememberedSubLang);
        const slangPrefix = found ? `${found.iso3},${found.code}` : rememberedSubLang;
        mpvApi.setProperty("slang", `${slangPrefix},${s.subLangs}`);
      } else {
        mpvApi.setProperty("slang", s.subLangs);
      }
      mpvApi.setProperty("sub-pos", String(s.subPos ?? 92));
      mpvApi.setProperty("sub-scale", String(s.subScale ?? 1.0));
      mpvApi.setProperty("sub-color", s.subColor || "#FFFFFF");
      desktopApi.writeSmartTrackPrefs(
        s.audioLangs,
        rememberedSubLang && rememberedSubLang !== "off"
          ? `${rememberedSubLang},${s.subLangs}`
          : s.subLangs,
        s.rejectSubWords,
        (s.audioDubPreference ?? "original") === "original"
      );
      const effectiveAutoSkip = Boolean(s.autoSkipIntro) || (s.autoSkipBinge !== false && isBinge);
      mpvApi.command([
        "script-message",
        "notify-skip-config",
        JSON.stringify({
          auto_skip: effectiveAutoSkip,
          auto_skip_mode: s.autoSkipMode ?? "verified_only",
          show_notification: s.showSkipNotifications !== false,
        }),
      ]);
      mpvApi.setAnime4K(s.anime4kPreset ?? "off");
      mpvApi.setVisualProfile(s.visualProfile ?? "kai");
      mpvApi.setAudioPreset(s.audioPreset ?? "default");
      mpvApi.setDialogueBoost(Boolean(s.dialogueBoost), 2);
      mpvApi.setSvp(Boolean(s.svpEnabled));
    },
    []
  );

  // Start playing a RankedStream at index
  const startStreamAt = useCallback(
    async (sess: PlaybackSession, idx: number, resumeSecs: number, banner?: string) => {
      const target = sess.streams[idx];
      if (!target || !target.url) return;

      const gen = ++streamStartGenRef.current;
      if (stallTimerRef.current) window.clearTimeout(stallTimerRef.current);
      setFailoverBanner(banner || (target.isP2P ? "Connecting to P2P swarm…" : null));
      setLowerQualityOffer(null);
      setNotifySkipText("");
      setNotifySkipHint("");
      bufferCountRef.current = 0;
      bufferTimestampsRef.current = [];

      const updated: PlaybackSession = {
        ...sess,
        currentIdx: idx,
        startSecs: resumeSecs,
      };
      timePosRef.current = resumeSecs;
      durationRef.current = 0;
      eofHandledRef.current = false;
      introDbResolvedRef.current = false;
      introDbDataRef.current = { segments: [], outroAtMs: 0 };
      introAutoSkippedStartsRef.current = new Set();
      introAutoFallbackDoneRef.current = false;
      outroAutoSkippedRef.current = false;
      hasNextEpisodeRef.current = updated.item.type === "movie" ? false : null;
      setMarkers([]);
      setPaused(false);
      setSession(updated);
      setTimePos(resumeSecs);
      setDuration(0);

      let playable: { url: string; source: "direct" | "external" | "embedded" };
      try {
        playable = await resolveWindowsPlayableUrl(target, {
          disableP2P: Boolean(activeProfile.settings.disableP2P),
          streamingServerUrl: activeProfile.settings.streamingServerUrl || "http://127.0.0.1:11470",
          checkExternalServer: (u) => desktopApi.checkStreamingServer(u),
          startEmbeddedTorrent: (h, fi, tr) =>
            desktopApi.startTorrentStream(h, fi, tr, Boolean(activeProfile.settings.disableP2P)),
          stopEmbeddedTorrent: () => desktopApi.stopTorrentStream(),
        });
      } catch (err) {
        if (streamStartGenRef.current !== gen) return;
        const msg = err instanceof Error ? err.message : String(err);
        if (updated.attempts + 1 < FAILOVER_MAX_TRIES && idx + 1 < updated.streams.length) {
          const nextIdx = idx + 1;
          const nextSess = { ...updated, attempts: updated.attempts + 1 };
          startStreamAt(
            nextSess,
            nextIdx,
            Math.max(timePosRef.current, updated.startSecs),
            `P2P failed (${msg}) — switching to source ${nextIdx + 1}…`
          );
        } else {
          setFailoverBanner(`Stream failed to start: ${msg}`);
        }
        return;
      }

      if (streamStartGenRef.current !== gen) return;
      if (playable.source === "embedded" && !banner) {
        setFailoverBanner(null);
      }

      const stallTimeoutMs = playable.source === "embedded" ? 30_000 : FAILOVER_STALL_MS;
      stallTimerRef.current = window.setTimeout(() => {
        const cur = sessionRef.current;
        if (!cur) return;
        if (cur.attempts + 1 < FAILOVER_MAX_TRIES && cur.currentIdx + 1 < cur.streams.length) {
          const nextIdx = cur.currentIdx + 1;
          const nextSess = { ...cur, attempts: cur.attempts + 1 };
          startStreamAt(
            nextSess,
            nextIdx,
            Math.max(timePosRef.current, cur.startSecs),
            `Stream timed out — switching to source ${nextIdx + 1}…`
          );
        } else {
          setFailoverBanner("Stream failed to start — click Sources to pick another.");
        }
      }, stallTimeoutMs);

      const remSub = getTitleSubLang(
        activeProfile.id,
        canonicalTitleKey(updated.item.id, updated.videoId)
      );
      const remSpeed = getTitleSpeed(
        activeProfile.id,
        canonicalTitleKey(updated.item.id, updated.videoId)
      );
      setSpeed(remSpeed);
      setOriginalLang(null);
      if (remSub === "off") {
        await mpvApi.setProperty("sid", "no");
      } else if (remSub) {
        const found = findWorldLang(remSub);
        const slangPrefix = found ? `${found.iso3},${found.code}` : remSub;
        await mpvApi.setProperty("slang", `${slangPrefix},${activeProfile.settings.subLangs}`);
      } else {
        await mpvApi.setProperty("slang", activeProfile.settings.subLangs);
      }
      await mpvApi.load(playable.url, resumeSecs, updated.title, target.headers);
      if (Math.abs(remSpeed - 1.0) >= 0.01) {
        await mpvApi.setProperty("speed", String(remSpeed));
      }
      setAddonSubtitles([]);
      setAddonSubsLoading(true);

      const parsedMeta = parseVideoId(updated.videoId);
      fetchIntroDbSegments(updated.item.id, parsedMeta.season, parsedMeta.episode)
        .then(({ segments, outroAtMs }) => {
          if (sessionRef.current?.videoId !== updated.videoId) return;
          introDbDataRef.current = { segments, outroAtMs };
          setMarkers(mergeTimelineMarkers(mkvChapters, segments, outroAtMs, durationRef.current * 1000));
          const introSeg = segments.find((s) => /intro|op/i.test(s.label));
          const recapSeg = segments.find((s) => /recap/i.test(s.label));
          const outroSeg = segments.find((s) => /outro|ed|credits/i.test(s.label));
          const payload: Record<string, { start_sec: number; end_sec: number }> = {};
          if (introSeg) payload.intro = { start_sec: introSeg.startMs / 1000, end_sec: introSeg.endMs / 1000 };
          if (recapSeg) payload.recap = { start_sec: recapSeg.startMs / 1000, end_sec: recapSeg.endMs / 1000 };
          if (outroSeg) {
            payload.outro = { start_sec: outroSeg.startMs / 1000, end_sec: outroSeg.endMs / 1000 };
          } else if (outroAtMs && durationRef.current > 0) {
            payload.outro = {
              start_sec: outroAtMs / 1000,
              end_sec: Math.max(outroAtMs / 1000 + 5, durationRef.current - 1),
            };
          }
          if (Object.keys(payload).length > 0) {
            mpvApi.command(["script-message", "introdb-segments", JSON.stringify(payload)]);
          }
        })
        .finally(() => {
          if (sessionRef.current?.videoId === updated.videoId) {
            introDbResolvedRef.current = true;
          }
        });

      const hashTask = Promise.race([
        desktopApi.computeOpenSubtitlesHash(playable.url, target.headers).catch(() => null),
        new Promise<null>((res) => window.setTimeout(() => res(null), 1800)),
      ]);
      hashTask
        .then((osHash) =>
          fetchSubtitles(addons, updated.item.type, updated.videoId, {
            filename: target.raw.behaviorHints?.filename,
            videoHash: osHash?.hash,
            videoSize: osHash?.size,
            inlineSubtitles: target.raw.subtitles,
            preferredLangs: activeProfile.settings.subLangs,
          })
        )
        .then((subs) => {
          if (sessionRef.current?.videoId === updated.videoId) {
            setAddonSubtitles(subs);
          }
        })
        .catch(() => {})
        .finally(() => {
          if (sessionRef.current?.videoId === updated.videoId) {
            setAddonSubsLoading(false);
          }
        });
      applySettingsToMpv(activeProfile.settings, Boolean(updated.isBinge), remSub);
      fetchMeta(addons, updated.item.type, updated.item.id)
        .then((meta) => {
          if (sessionRef.current?.videoId !== updated.videoId) return;
          if (updated.item.type !== "movie") {
            hasNextEpisodeRef.current = Boolean(
              meta?.videos && findNextEpisode(meta.videos, updated.videoId, true)
            );
          }
          const origLang = inferOriginalLanguage(meta);
          if (origLang) setOriginalLang(origLang);
          if (origLang && (activeProfile.settings.audioDubPreference ?? "original") === "original") {
            mpvApi.setProperty("alang", `${origLang},${activeProfile.settings.audioLangs}`);
          }
          mpvApi.command([
            "script-message",
            "content-metadata",
            JSON.stringify({
              content_type: updated.item.type === "series" ? "series" : "movie",
              imdb_id: updated.item.id,
              season: parsedMeta.season,
              episode: parsedMeta.episode,
              original_language: origLang ?? undefined,
            }),
          ]);
        })
        .catch(() => {
          mpvApi.command([
            "script-message",
            "content-metadata",
            JSON.stringify({
              content_type: updated.item.type === "series" ? "series" : "movie",
              imdb_id: updated.item.id,
              season: parsedMeta.season,
              episode: parsedMeta.episode,
            }),
          ]);
        });
      desktopApi.setDiscordActivity(
        updated.title,
        updated.subtitle || `${target.quality} · Vesper`
      );
    },
    [activeProfile, addons, applySettingsToMpv, mkvChapters]
  );

  // Press Play, It Plays (Vesper)
  const playItem = useCallback(
    async (item: MetaPreview, videoId?: string, episodeLabel?: string, isBinge = false) => {
      const targetId = videoId || item._progress?.videoId || item.id;
      const resumeSecs = computeSafeResumeSecs(item._progress, targetId);
      const parsedEp = parseVideoId(targetId);
      const fallbackSub =
        episodeLabel ||
        (parsedEp.season !== undefined && parsedEp.episode !== undefined
          ? `S${parsedEp.season} · E${parsedEp.episode}`
          : undefined);

      setFailoverBanner("Finding best source…");
      if (activeProfile.settings.autoPlayBest) {
        setSession({
          item,
          videoId: targetId,
          title: item.name,
          subtitle: fallbackSub,
          streams: [],
          currentIdx: 0,
          attempts: 0,
          startSecs: resumeSecs,
          isBinge,
        });
      }
      const raw = await fetchStreams(addons, item.type, targetId);
      const ranked = rankStreams(
        raw,
        activeProfile.settings.streamPreference,
        activeProfile.settings.streamingServerUrl,
        {
          disableP2P: activeProfile.settings.disableP2P,
          sortOrder: activeProfile.settings.streamSortOrder ?? "quality_size",
          videoId: targetId,
          titleName: item.name,
        }
      );

      if (ranked.length === 0) {
        setSession(null);
        setFailoverBanner(null);
        onOpenSourcesModal({ item, videoId: targetId, label: episodeLabel, streams: [], loading: false });
        return;
      }

      if (!activeProfile.settings.autoPlayBest) {
        setSession(null);
        setFailoverBanner(null);
        onOpenSourcesModal({ item, videoId: targetId, label: episodeLabel, streams: ranked, loading: false });
        return;
      }

      const newSess: PlaybackSession = {
        item,
        videoId: targetId,
        title: item.name,
        subtitle: fallbackSub,
        streams: ranked,
        currentIdx: 0,
        attempts: 0,
        startSecs: resumeSecs,
        isBinge,
      };
      await startStreamAt(newSess, 0, resumeSecs);

      if (item.type === "series" && parsedEp.season !== undefined && parsedEp.episode !== undefined) {
        fetchMeta(addons, item.type, item.id)
          .then((meta) => {
            const ep = meta?.videos?.find((v) => v.id === targetId);
            const epName = ep?.title || ep?.name;
            if (!epName) return;
            const richSub = `S${parsedEp.season} · E${parsedEp.episode} — ${epName}`;
            setSession((prev) =>
              prev && prev.videoId === targetId ? { ...prev, subtitle: richSub } : prev
            );
            desktopApi.setDiscordActivity(item.name, richSub);
          })
          .catch(() => {});
      }
    },
    [activeProfile, addons, onOpenSourcesModal, startStreamAt]
  );

  // React to launch requests dispatched from App.tsx
  useEffect(() => {
    if (!launchRequest || launchRequest.id === lastHandledLaunchIdRef.current) return;
    lastHandledLaunchIdRef.current = launchRequest.id;
    if (launchRequest.kind === "play_item") {
      void playItem(
        launchRequest.item,
        launchRequest.videoId,
        launchRequest.episodeLabel,
        Boolean(launchRequest.isBinge)
      );
    } else if (launchRequest.kind === "start_stream") {
      void startStreamAt(launchRequest.session, launchRequest.idx, launchRequest.resumeSecs);
    } else if (launchRequest.kind === "local_file") {
      const targetPath = launchRequest.path;
      const isMagnet = /^magnet:/i.test(targetPath);
      const isTorrentFile = /\.torrent$/i.test(targetPath);
      setSession({
        item: {
          id: targetPath,
          type: launchRequest.isEp ? "series" : "movie",
          name: launchRequest.title,
        },
        videoId: targetPath,
        title: launchRequest.title,
        streams: [],
        currentIdx: 0,
        attempts: 0,
        startSecs: 0,
      });
      if (isMagnet || isTorrentFile) {
        setFailoverBanner("Connecting to P2P swarm…");
        const startPromise = isTorrentFile
          ? desktopApi.startTorrentFile(targetPath, undefined, Boolean(activeProfile.settings.disableP2P))
          : desktopApi.startTorrentStream(targetPath, undefined, undefined, Boolean(activeProfile.settings.disableP2P));
        void startPromise
          .then((started) => {
            setFailoverBanner(null);
            return mpvApi.load(started.url, 0, started.file_name || launchRequest.title);
          })
          .catch((err) => {
            setFailoverBanner(err instanceof Error ? err.message : String(err));
          });
      } else {
        void mpvApi.load(targetPath, 0, launchRequest.title).then(() => {
          mpvApi.command([
            "script-message",
            "content-metadata",
            JSON.stringify({ content_type: launchRequest.isEp ? "series" : "movie" }),
          ]);
        });
      }
    }
  }, [launchRequest, playItem, startStreamAt]);

  const persistPlaybackProgress = useCallback(
    async (ended = false) => {
      const cur = sessionRef.current;
      if (!cur || durationRef.current <= 30) return;
      const effectiveOffset = ended ? Math.floor(durationRef.current) : Math.floor(timePosRef.current);
      if (!ended && effectiveOffset < 5) return;

      const durSec = Math.floor(durationRef.current);
      const ratio = durSec > 0 ? effectiveOffset / durSec : 0;
      const isFinished = ended || ratio >= 0.9;

      let nextEp: ReturnType<typeof findNextEpisode> = null;
      if (isFinished && cur.item.type !== "movie") {
        try {
          const meta = await fetchMeta(addons, cur.item.type, cur.item.id);
          if (meta?.videos) {
            nextEp = findNextEpisode(meta.videos, cur.videoId, false);
          }
        } catch {
          // ignore meta lookup failure
        }
      }

      const parsed = parseVideoId(nextEp ? nextEp.id : cur.videoId);
      const updatedProgress = nextEp
        ? {
            timeOffset: 0,
            duration: durSec,
            videoId: nextEp.id,
            season: nextEp.season ?? parsed.season,
            episode: nextEp.episode ?? nextEp.number ?? parsed.episode,
            nextEpisodePending: true,
          }
        : {
            timeOffset: isFinished ? 0 : effectiveOffset,
            duration: durSec,
            videoId: cur.videoId,
            season: parsed.season,
            episode: parsed.episode,
          };
      const targetId = resolveLibraryTargetId(rawLibraryMapRef.current, cur.item, cur.videoId);
      const updatedItem: MetaPreview = {
        ...cur.item,
        id: targetId,
        imdb_id: extractImdbId(targetId, cur.item.imdb_id, cur.videoId),
        _progress: isFinished && !nextEp ? undefined : updatedProgress,
      };

      const existingRaw = rawLibraryMapRef.current.get(targetId);
      const putObj = buildStremioLibraryPutItem(existingRaw, {
        id: targetId,
        type: cur.item.type,
        name: cur.item.name,
        poster: cur.item.poster,
        background: cur.item.background,
        timeOffsetSec: isFinished ? 0 : effectiveOffset,
        durationSec: durSec,
        videoId: nextEp ? nextEp.id : cur.videoId,
        nextEpisodePending: Boolean(nextEp),
        finished: isFinished && !nextEp,
      });
      rawLibraryMapRef.current.set(targetId, putObj);

      const staleAliases = findMatchingRawLibraryItems(rawLibraryMapRef.current, updatedItem).filter(
        (raw) => String(raw._id) !== targetId && Number(raw.state?.timeOffset || 0) > 0
      );
      const clearedAliases = staleAliases.map((raw) => {
        const rewound = buildStremioLibraryPutItem(raw, {
          id: String(raw._id),
          type: raw.type || cur.item.type,
          name: raw.name || cur.item.name,
          poster: raw.poster,
          background: raw.background,
          clearProgress: true,
        });
        rawLibraryMapRef.current.set(String(raw._id), rewound);
        return rewound;
      });

      setLibraryItems((prev) => {
        const inLib = !putObj.removed;
        const next = inLib
          ? [updatedItem, ...prev.filter((x) => !isSameLibraryTitle(x, updatedItem))]
          : prev.map((x) =>
              isSameLibraryTitle(x, updatedItem) ? { ...x, _progress: updatedItem._progress } : x
            );
        if (!activeProfile.authKey) {
          localStorage.setItem(`vesper_guest_lib_${activeProfile.id}`, JSON.stringify(next));
        }
        return next;
      });
      setContinueWatching((prev) => {
        const filtered = prev.filter((x) => !isSameLibraryTitle(x, updatedItem));
        if (nextEp || (!isFinished && ratio < 0.9)) {
          return [updatedItem, ...filtered];
        }
        return filtered;
      });
      setSelectedItem((prev) =>
        prev && isSameLibraryTitle(prev, updatedItem)
          ? { ...prev, _progress: updatedItem._progress }
          : prev
      );

      if (activeProfile.authKey) {
        await saveLibraryItems(activeProfile.authKey, [putObj, ...clearedAliases]).catch(() => {});
      }
    },
    [activeProfile, addons, rawLibraryMapRef, setContinueWatching, setLibraryItems, setSelectedItem]
  );

  const stopPlayback = useCallback(
    async (skipSave = false) => {
      streamStartGenRef.current += 1;
      if (stallTimerRef.current) window.clearTimeout(stallTimerRef.current);
      const savePromise = skipSave ? Promise.resolve() : persistPlaybackProgress(false);
      timePosRef.current = 0;
      durationRef.current = 0;
      setSession(null);
      setFailoverBanner(null);
      setLowerQualityOffer(null);
      setNotifySkipText("");
      setNotifySkipHint("");
      desktopApi.setDiscordActivity("Browsing Vesper", activeProfile.name);
      void desktopApi.setWakeLock(false);
      void mpvApi.exitPip();
      await Promise.allSettled([
        savePromise,
        mpvApi.stop(),
        desktopApi.stopTorrentStream().catch(() => {}),
      ]);
    },
    [activeProfile.name, persistPlaybackProgress]
  );

  const handleEndOfFile = useCallback(async () => {
    const cur = sessionRef.current;
    if (!cur || eofHandledRef.current || durationRef.current <= 30) return;
    eofHandledRef.current = true;
    await persistPlaybackProgress(true);
    if (cur.item.type !== "movie") {
      try {
        const meta = await fetchMeta(addons, cur.item.type, cur.item.id);
        const nextEp = meta?.videos ? findNextEpisode(meta.videos, cur.videoId, true) : null;
        if (nextEp) {
          const label = `S${nextEp.season ?? 1} · E${nextEp.episode ?? nextEp.number ?? 1}${
            nextEp.title || nextEp.name ? ` — ${nextEp.title || nextEp.name}` : ""
          }`;
          await playItem({ ...cur.item, _progress: undefined }, nextEp.id, label, true);
          return;
        }
      } catch {
        // fall through to stopPlayback
      }
    }
    await stopPlayback(true);
  }, [addons, persistPlaybackProgress, playItem, stopPlayback]);

  // Keep screen awake during active playback and sync Windows SMTC metadata
  useEffect(() => {
    const active = Boolean(session) && !paused;
    void desktopApi.setWakeLock(active);
    if (session) {
      void desktopApi.updateMediaMetadata(session.title, session.subtitle || null, !paused);
    }
    return () => {
      void desktopApi.setWakeLock(false);
    };
  }, [session?.title, session?.subtitle, Boolean(session), paused]);

  // Listen to Windows hardware media keys & close-time progress flush
  useEffect(() => {
    if (!isTauri()) return;
    let unlistenMedia: (() => void) | undefined;
    let unlistenFlush: (() => void) | undefined;
    listen<string>("app:media-key", (e) => {
      if (e.payload === "stop") {
        void stopPlayback(false);
      } else if (e.payload === "next") {
        void handleEndOfFile();
      }
    }).then((fn) => {
      unlistenMedia = fn;
    });
    listen("app:flush-progress", () => {
      void persistPlaybackProgress(false);
    }).then((fn) => {
      unlistenFlush = fn;
    });
    return () => {
      unlistenMedia?.();
      unlistenFlush?.();
    };
  }, [stopPlayback, handleEndOfFile, persistPlaybackProgress]);

  // Re-merge timeline markers when duration or MKV chapters arrive after IntroDB
  useEffect(() => {
    if (!session) return;
    const { segments, outroAtMs } = introDbDataRef.current;
    if (segments.length === 0 && outroAtMs <= 0 && mkvChapters.length === 0) return;
    setMarkers(mergeTimelineMarkers(mkvChapters, segments, outroAtMs, duration * 1000));
  }, [session?.videoId, mkvChapters, duration]);

  // Auto-skip intros/recaps on series
  useEffect(() => {
    if (!session || session.item.type === "movie") return;
    if (duration <= 180) return;

    const introMarkers = markers.filter(
      (m) => (m.type === "intro" || m.type === "recap") && m.endMs && m.endMs > m.timeMs
    );
    const hasVerifiedIntro = introMarkers.length > 0;
    const decision = shouldAutoSkipIntro({
      alwaysSkip: activeProfile.settings.autoSkipIntro,
      bingeSkip: activeProfile.settings.autoSkipBinge !== false,
      isBinge: Boolean(session.isBinge),
      mode: activeProfile.settings.autoSkipMode ?? "verified_only",
      hasVerifiedIntro,
    });

    if (decision === "verified") {
      const nowMs = timePos * 1000;
      const active = introMarkers.find(
        (m) =>
          m.endMs &&
          nowMs >= m.timeMs &&
          nowMs < m.endMs - 1000 &&
          !introAutoSkippedStartsRef.current.has(m.timeMs)
      );
      if (active?.endMs) {
        introAutoSkippedStartsRef.current.add(active.timeMs);
        void mpvApi.command(["seek", String(active.endMs / 1000), "absolute"]);
      }
    } else if (
      decision === "auto" &&
      introDbResolvedRef.current &&
      !introAutoFallbackDoneRef.current &&
      timePos >= 3 &&
      timePos <= 20
    ) {
      introAutoFallbackDoneRef.current = true;
      const targetSec = Math.min(timePos + 85, Math.max(0, duration - 5));
      void mpvApi.command(["seek", String(targetSec), "absolute"]);
    }
  }, [session?.videoId, session?.isBinge, session?.item.type, timePos, duration, markers, activeProfile.settings]);

  // Auto-skip outros/credits on series
  useEffect(() => {
    if (!session || session.item.type === "movie") return;
    if (outroAutoSkippedRef.current || eofHandledRef.current || duration <= 180) return;

    const credits = markers.find((m) => m.type === "credits" && m.timeMs > 60_000);
    const decision = shouldAutoSkipOutro({
      alwaysSkip: activeProfile.settings.autoSkipOutro,
      bingeSkip: activeProfile.settings.autoSkipOutroBinge !== false,
      isBinge: Boolean(session.isBinge),
      mode: activeProfile.settings.autoSkipOutroMode ?? "verified_only",
      hasVerifiedOutro: Boolean(credits),
      hasNextEpisode: hasNextEpisodeRef.current !== false,
    });

    if (decision === "verified" && credits && timePos * 1000 >= credits.timeMs) {
      outroAutoSkippedRef.current = true;
      void handleEndOfFile();
    } else if (
      decision === "auto" &&
      introDbResolvedRef.current &&
      (duration - timePos) * 1000 <= autoOutroWindowMs(duration * 1000)
    ) {
      outroAutoSkippedRef.current = true;
      void handleEndOfFile();
    }
  }, [
    session?.videoId,
    session?.isBinge,
    session?.item.type,
    timePos,
    duration,
    markers,
    activeProfile.settings,
    handleEndOfFile,
  ]);

  // Subscribe to mpv events, properties, and drag-and-drop files
  useEffect(() => {
    let unlistenProp: (() => void) | undefined;
    let unlistenEv: (() => void) | undefined;
    let unlistenDrop: (() => void) | undefined;

    const syncRtxState = async () => {
      try {
        const [persisted, active, reason] = await Promise.all([
          mpvApi.getProperty("user-data/rtx-vsr-persisted-enabled"),
          mpvApi.getProperty("user-data/rtx-vsr-active"),
          mpvApi.getProperty("user-data/rtx-vsr-reason"),
        ]);
        if (persisted !== null) setRtxVsrPersisted(persisted === "yes" || persisted === "true");
        if (active !== null) setRtxVsrActive(active === "yes" || active === "true");
        if (reason !== null) setRtxVsrReason(reason);
      } catch {
        // ignore
      }
    };

    syncRtxState();

    mpvApi
      .onProperty((name, value) => {
        if (name === "time-pos" && typeof value === "number") {
          timePosRef.current = value;
          setTimePos(value);
          if (value > 0.5 && stallTimerRef.current) {
            window.clearTimeout(stallTimerRef.current);
            stallTimerRef.current = undefined;
            setFailoverBanner(null);
          }
        } else if (name === "duration" && typeof value === "number") {
          durationRef.current = value;
          setDuration(value);
          const cur = sessionRef.current;
          if (
            cur &&
            cur.startSecs === 0 &&
            value > 60 &&
            timePosRef.current > 30 &&
            (timePosRef.current / value >= 0.9 || value - timePosRef.current <= 15)
          ) {
            timePosRef.current = 0;
            setTimePos(0);
            mpvApi.command(["seek", "0", "absolute"]);
          }
        } else if (name === "eof-reached" && Boolean(value)) {
          void handleEndOfFile();
        } else if (name === "pause") {
          setPaused(Boolean(value));
        } else if (name === "demuxer-cache-duration" && typeof value === "number") {
          setCacheDuration(value);
        } else if (name === "paused-for-cache") {
          const isBuf = Boolean(value);
          setBuffering(isBuf);
          if (isBuf && sessionRef.current && timePosRef.current > 2) {
            const nowMs = Date.now();
            bufferTimestampsRef.current = bufferTimestampsRef.current
              .filter((t) => nowMs - t <= 45_000)
              .concat(nowMs);
            bufferCountRef.current = bufferTimestampsRef.current.length;
            if (bufferTimestampsRef.current.length >= 3) {
              const cur = sessionRef.current;
              const nextIdx =
                cur.currentIdx + 1 < cur.streams.length
                  ? cur.currentIdx + 1
                  : findLowerQualityFallback(cur.streams, cur.currentIdx);
              if (nextIdx !== null && nextIdx !== cur.currentIdx) {
                const autoSwitch = activeProfile.settings.autoSwitchOnBuffer !== false;
                if (autoSwitch && cur.attempts < FAILOVER_MAX_TRIES + 2) {
                  bufferTimestampsRef.current = [];
                  startStreamAt(
                    { ...cur, attempts: cur.attempts + 1 },
                    nextIdx,
                    Math.floor(timePosRef.current),
                    "Heavy buffering — switched to next stream…"
                  );
                } else {
                  setLowerQualityOffer(nextIdx);
                }
              }
            }
          }
        } else if (name === "volume" && typeof value === "number") {
          setVolume(value);
        } else if (name === "mute") {
          setMuted(Boolean(value));
        } else if (name === "speed" && typeof value === "number") {
          setSpeed(value);
        } else if (name === "sid") {
          if (value === false || value === null || value === undefined || value === "no") {
            setActiveSid("no");
          } else {
            setActiveSid(String(value));
          }
        } else if (name === "track-list" && Array.isArray(value)) {
          setTracks(value);
        } else if (name === "chapter-list" && Array.isArray(value)) {
          setMkvChapters(
            value.map((c: any) => ({
              title: c.title || "Chapter",
              startMs: Math.round((c.time || 0) * 1000),
            }))
          );
        } else if (name === "user-data/rtx-vsr-active") {
          setRtxVsrActive(Boolean(value));
        } else if (name === "user-data/rtx-vsr-persisted-enabled") {
          setRtxVsrPersisted(Boolean(value));
        } else if (name === "user-data/rtx-vsr-reason" && typeof value === "string") {
          setRtxVsrReason(value);
        } else if (name === "user-data/notify-skip-text") {
          setNotifySkipText(typeof value === "string" ? value : "");
        } else if (name === "user-data/notify-skip-hint") {
          setNotifySkipHint(typeof value === "string" ? value : "");
        } else if (name === "user-data/sub-autosync-status") {
          setSubAutoSyncStatus(typeof value === "string" ? value : "");
        } else if (name === "sub-delay" && typeof value === "number") {
          setMpvSubDelay(Number(value.toFixed(2)));
        }
      })
      .then((fn) => {
        unlistenProp = fn;
      });

    mpvApi
      .onEvent((ev) => {
        if (ev.event === "start-file" || ev.event === "file-loaded") {
          syncRtxState();
          if (ev.event === "file-loaded" && sessionRef.current) {
            const remSpeed = getTitleSpeed(
              activeProfile.id,
              canonicalTitleKey(sessionRef.current.item.id, sessionRef.current.videoId)
            );
            if (Math.abs(remSpeed - 1.0) >= 0.01) {
              mpvApi.setProperty("speed", String(remSpeed));
              setSpeed(remSpeed);
            }
          }
        } else if (ev.event === "playback-restart") {
          if (stallTimerRef.current) {
            window.clearTimeout(stallTimerRef.current);
            stallTimerRef.current = undefined;
          }
          setFailoverBanner(null);
          syncRtxState();
        } else if (ev.event === "end-file" && ev.reason === 0) {
          void handleEndOfFile();
        } else if (ev.event === "end-file" && ev.reason === 4) {
          const cur = sessionRef.current;
          if (
            cur &&
            cur.attempts + 1 < FAILOVER_MAX_TRIES &&
            cur.currentIdx + 1 < cur.streams.length
          ) {
            const nextIdx = cur.currentIdx + 1;
            startStreamAt(
              { ...cur, attempts: cur.attempts + 1 },
              nextIdx,
              Math.max(timePosRef.current, cur.startSecs),
              `Source failed (${ev.error || "error"}) — trying next source…`
            );
          } else {
            setFailoverBanner("Playback failed across 3 sources — choose another in Sources.");
          }
        }
      })
      .then((fn) => {
        unlistenEv = fn;
      });

    if (isTauri()) {
      listen<string[]>("app:drop-files", (e) => {
        const files = e.payload || [];
        for (const f of files) {
          const lower = f.toLowerCase();
          if (/\.(srt|ass|ssa|vtt|sub|smi|sami)$/.test(lower)) {
            desktopApi
              .prepareSubtitleFile(f)
              .then((prepared) => mpvApi.command(["sub-add", prepared, "select"]))
              .catch(() => mpvApi.command(["sub-add", f, "select"]));
          } else if (/\.(mp4|mkv|avi|mov|webm|m4v|ts|mp3|flac)$/.test(lower)) {
            const name = f.split(/[\\/]/).pop() || "Local File";
            const isEp = /(?:s\d{1,2}e\d{1,2}|\d{1,2}x\d{2}|episode|ep\.?\s*\d+)/i.test(name);
            setSession({
              item: { id: f, type: isEp ? "series" : "movie", name },
              videoId: f,
              title: name,
              streams: [],
              currentIdx: 0,
              attempts: 0,
              startSecs: 0,
            });
            mpvApi.load(f, 0, name).then(() => {
              mpvApi.command([
                "script-message",
                "content-metadata",
                JSON.stringify({ content_type: isEp ? "series" : "movie" }),
              ]);
            });
          }
        }
      }).then((fn) => {
        unlistenDrop = fn;
      });
    }

    return () => {
      unlistenProp?.();
      unlistenEv?.();
      unlistenDrop?.();
    };
  }, [activeProfile.id, activeProfile.settings.autoSwitchOnBuffer, startStreamAt, handleEndOfFile]);

  // Handle CLI launch arguments (local video file or stremio:// addon link)
  useEffect(() => {
    desktopApi.getLaunchArgs().then(async (args) => {
      const arg = args.find((a) => a.trim().length > 0);
      if (!arg) return;
      if (/^stremio:\/\//i.test(arg)) {
        try {
          const addon = await fetchAddonManifest(arg.replace(/^stremio:\/\//i, "https://"));
          setAddons((prev) => [...prev.filter((x) => x.transportUrl !== addon.transportUrl), addon]);
          showToast(`Installed addon: ${addon.manifest.name}`);
        } catch {
          showToast("Could not install addon from stremio:// link");
        }
      } else if (/\.(mp4|mkv|avi|mov|webm|m4v|ts|mp3|flac)$/i.test(arg)) {
        const title = arg.split(/[\\/]/).pop() || "Local File";
        setSession({
          item: { id: arg, type: "movie", name: title },
          videoId: arg,
          title,
          streams: [],
          currentIdx: 0,
          attempts: 0,
          startSecs: 0,
        });
        await mpvApi.load(arg, 0, title);
      }
    });
  }, [activeProfile.id, setAddons, showToast]);

  if (!session) return null;

  return (
    <PlayerOverlay
      videoId={session.videoId}
      title={session.title}
      subtitle={session.subtitle}
      timePos={timePos}
      duration={duration}
      paused={paused}
      buffering={buffering}
      volume={volume}
      muted={muted}
      speed={speed}
      onSpeedChange={(nextSpeed) => {
        const clamped = Math.min(2.0, Math.max(0.25, Math.round(nextSpeed * 20) / 20));
        setSpeed(clamped);
        mpvApi.setProperty("speed", String(clamped));
        setTitleSpeed(
          activeProfile.id,
          canonicalTitleKey(session.item.id, session.videoId),
          clamped
        );
      }}
      activeSid={activeSid}
      originalLang={originalLang}
      onShowToast={showToast}
      tracks={tracks}
      addonSubtitles={addonSubtitles}
      addonSubsLoading={addonSubsLoading}
      cacheDuration={cacheDuration}
      rememberedSubLang={getTitleSubLang(
        activeProfile.id,
        canonicalTitleKey(session.item.id, session.videoId)
      )}
      onRememberSubLang={(code) =>
        setTitleSubLang(activeProfile.id, canonicalTitleKey(session.item.id, session.videoId), code)
      }
      markers={markers}
      rtxVsrActive={rtxVsrActive}
      rtxVsrPersisted={rtxVsrPersisted}
      rtxVsrReason={rtxVsrReason}
      notifySkipText={notifySkipText}
      notifySkipHint={notifySkipHint}
      mpvSubDelay={mpvSubDelay}
      subAutoSyncStatus={subAutoSyncStatus}
      settings={activeProfile.settings}
      streams={session.streams}
      currentStreamIdx={session.currentIdx}
      failoverBanner={failoverBanner}
      lowerQualityOffer={lowerQualityOffer}
      onSwitchStream={(idx) => {
        startStreamAt(session, idx, Math.floor(timePosRef.current));
      }}
      onUpdateSettings={handleUpdateSettings}
      onBack={() => stopPlayback(false)}
      isFullscreen={isFullscreen}
      onToggleFullscreen={onToggleFullscreen}
      onNextEpisode={
        session.item.type === "series"
          ? async () => {
              const meta = await fetchMeta(addons, session.item.type, session.item.id);
              if (!meta?.videos) return;
              const nextEp = findNextEpisode(meta.videos, session.videoId);
              if (!nextEp) {
                showToast("No next episode available");
                return;
              }
              const label = `S${nextEp.season ?? 1}E${nextEp.episode ?? nextEp.number ?? 1} · ${
                nextEp.title || nextEp.name || ""
              }`;
              await playItem({ ...session.item, _progress: undefined }, nextEp.id, label, true);
            }
          : undefined
      }
    />
  );
});
