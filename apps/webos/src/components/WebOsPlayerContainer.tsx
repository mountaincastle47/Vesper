import React, { useCallback, useEffect, useRef, useState } from "react";
import { PlayerOverlay } from "./PlayerOverlay";
import { pickBestAudioTrackIndex } from "../services/audioSelector";
import { useI18n } from "../services/i18n";
import { inferOriginalLanguage, parseLangPrefs } from "../services/languages";
import {
  canonicalTitleKey,
  getTitleAudioLang,
  getTitleSpeed,
  getTitleSubLang,
  setTitleAudioLang,
  setTitleSpeed,
  setTitleSubLang,
  setWatchedVideoIds,
} from "../services/profiles";
import {
  computeSafeResumeSecs,
  fetchMeta,
  fetchStreams,
  findNextEpisode,
  groupSubtitlesByLanguage,
  normalizeSubtitleLang,
  parseVideoId,
  rankSubtitleCandidates,
} from "../services/stremio";
import {
  FAILOVER_MAX_TRIES,
  FAILOVER_STALL_MS,
  findLowerQualityFallback,
  rankStreams,
} from "../services/streamsResolver";
import {
  clearCachedSyncOffset,
  findActiveCues,
} from "../services/subtitleSync";
import {
  autoOutroWindowMs,
  createSkipPromptState,
  dismissSkipPrompt,
  fetchIntroDbSegments,
  mergeTimelineMarkers,
  NEXT_EP_CARD_DURATION_MS,
  resetSkipPromptOnSeek,
  shouldAutoSkipIntro,
  shouldAutoSkipOutro,
  SKIP_PROMPT_DURATION_MS,
  stepSkipPrompt,
} from "../services/timelineMarkers";
import type {
  MetaPreview,
  Profile,
  ProfileSettings,
  RankedStream,
  StremioAddon,
  TimelineMarker,
} from "../services/types";
import type { PlaybackSession, SourcesModalState } from "../hooks/webosTypes";
import { useWebOsSubtitles } from "../hooks/useWebOsSubtitles";

export interface WebOsPlayerLaunchRequest {
  id: number;
  item: MetaPreview;
  videoId: string;
  streams: RankedStream[];
  startIdx: number;
  startSecs: number;
  subtitle?: string;
  isBinge?: boolean;
}

interface Props {
  activeProfile: Profile;
  addons: StremioAddon[];
  launchRequest: WebOsPlayerLaunchRequest | null;
  onSessionActiveChange: (active: boolean) => void;
  onOpenFailoverSources: (modal: SourcesModalState) => void;
  onUpdateSettings: (patch: Partial<ProfileSettings>) => void;
  persistProgress: (sess: PlaybackSession, offsetSec: number, durSec: number, markNextPending?: boolean) => Promise<void>;
  onWatchedTick?: () => void;
  showToast: (msg: string) => void;
}

export const WebOsPlayerContainer: React.FC<Props> = React.memo(({
  activeProfile,
  addons,
  launchRequest,
  onSessionActiveChange,
  onOpenFailoverSources,
  onUpdateSettings: handleUpdateSettings,
  persistProgress,
  onWatchedTick,
  showToast,
}) => {
  const { t } = useI18n();
  const [session, setSession] = useState<PlaybackSession | null>(null);
  const [timePos, setTimePos] = useState(0);
  const [duration, setDuration] = useState(0);
  const [bufferedEnd, setBufferedEnd] = useState(0);
  const [paused, setPaused] = useState(false);
  const [buffering, setBuffering] = useState(false);
  const [muted, setMuted] = useState(false);
  const [volume, setVolume] = useState(100);
  const [playbackError, setPlaybackError] = useState<string | null>(null);
  const [markers, setMarkers] = useState<TimelineMarker[]>([]);
  const [notifySkipText, setNotifySkipText] = useState("");
  const [showNextEpCard, setShowNextEpCard] = useState(false);
  const [failoverBanner, setFailoverBanner] = useState<string | null>(null);
  const [lowerQualityOfferIdx, setLowerQualityOfferIdx] = useState<number | null>(null);
  const [playbackSpeed, setPlaybackSpeed] = useState(1.0);
  const [nextEpPreview, setNextEpPreview] = useState<{ videoId: string; label: string } | null>(null);


  const videoRef = useRef<HTMLVideoElement | null>(null);
  const sessionRef = useRef<PlaybackSession | null>(null);
  const toastTimerRef = useRef<number | undefined>(undefined);
  const timeUpdateUiRef = useRef(0);
  const progressSavedAtRef = useRef(0);
  const eofHandledRef = useRef(false);
  const introDbResolvedRef = useRef(false);
  const introAutoFallbackDoneRef = useRef(false);
  const outroAutoSkippedRef = useRef(false);
  const introAutoSkippedRef = useRef<Set<number>>(new Set());
  const skipPromptStateRef = useRef(createSkipPromptState());
  const activeSkipPromptKeyRef = useRef<string | null>(null);
  const startSeekAppliedRef = useRef(false);
  const bufferTimestampsRef = useRef<number[]>([]);
  const hudVisibleRef = useRef(true);
  const activeMarkerRef = useRef<TimelineMarker | null>(null);
  const hasRenderedVideoRef = useRef(false);
  const noVideoTimerRef = useRef<number | undefined>(undefined);

  const {
    addonSubtitles,
    setAddonSubtitles,
    addonSubsLoading,
    activeSubCues,
    setActiveSubCues,
    activeCueLines,
    setActiveCueLines,
    activeSubLang,
    setActiveSubLang,
    activeSubLabel,
    setActiveSubLabel,
    activeSubSource,
    setActiveSubSource,
    setTriedSubUrls,
    subDelaySec,
    setSubDelaySec,
    subAutoSyncStatus,
    setSubAutoSyncStatus,
    embeddedAudioTracks,
    embeddedTextTracks,
    activeSubAutoSyncedRef,
    subManualOverrideRef,
    activeSubUrlRef,
    activeSubRef,
    activeSubRawCuesRef,
    liveSyncerRef,
    vadSyncerRef,
    activeSubCuesRef,
    subDelaySecRef,
    lastCueKeyRef,
    streamSubGenRef,
    cleanupLiveSync,
    attachEmbeddedCueSync,
    buildSyncCacheKey,
    refreshEmbeddedTracks,
    runAutoSyncAgainstRef,
    loadAddonSubtitle,
    loadBestAddonSubtitleFromCandidates,
    fetchSubtitlesForSession,
  } = useWebOsSubtitles({ activeProfile, addons, videoRef, sessionRef, setSession, showToast });

  const teardownVideoElement = useCallback((vid: HTMLVideoElement | null) => {
    if (noVideoTimerRef.current) {
      window.clearTimeout(noVideoTimerRef.current);
      noVideoTimerRef.current = undefined;
    }
    if (!vid) return;
    try {
      vid.pause();
      vid.removeAttribute("src");
      vid.load();
    } catch {
      // ignore
    }
  }, []);

  const setSourcesModal = onOpenFailoverSources;

  useEffect(() => {
    onSessionActiveChange(Boolean(session));
  }, [Boolean(session), onSessionActiveChange]);

  const startPlayback = useCallback(
    async (
      item: MetaPreview,
      videoId: string,
      streams: RankedStream[],
      startIdx: number,
      startSecs = 0,
      subtitle?: string,
      isBinge = false
    ) => {
      if (!activeProfile || streams.length === 0) {
        showToast(t("player.no_streams"));
        return;
      }

      const safeStart = computeSafeResumeSecs(
        startSecs > 0
          ? { timeOffset: startSecs, duration: item._progress?.duration || 0, videoId }
          : item._progress,
        videoId
      );
      const sess: PlaybackSession = {
        item,
        videoId,
        title: item.name,
        subtitle,
        streams,
        currentIdx: startIdx,
        attempts: 1,
        startSecs: safeStart,
        isBinge,
      };
      setSession(sess);
      sessionRef.current = sess;
      setTimePos(safeStart);
      setDuration(0);
      setBufferedEnd(0);
      setPaused(false);
      setBuffering(true);
      setPlaybackError(null);
      setFailoverBanner(null);
      setLowerQualityOfferIdx(null);
      setPlaybackSpeed(getTitleSpeed(activeProfile.id, canonicalTitleKey(item.id, videoId)));
      setAddonSubtitles([]);
      setActiveSubCues([]);
      setActiveSubLang(null);
      setActiveSubLabel(undefined);
      setActiveSubSource("none");
      setTriedSubUrls([]);
      setSubDelaySec(0);
      setSubAutoSyncStatus("");
      setMarkers([]);
      setNotifySkipText("");
      setShowNextEpCard(false);
      setNextEpPreview(null);
      resetSkipPromptOnSeek(skipPromptStateRef.current);
      activeSkipPromptKeyRef.current = null;
      eofHandledRef.current = false;
      introDbResolvedRef.current = false;
      introAutoFallbackDoneRef.current = false;
      outroAutoSkippedRef.current = false;
      introAutoSkippedRef.current = new Set();
      startSeekAppliedRef.current = false;
      bufferTimestampsRef.current = [];
      activeSubAutoSyncedRef.current = false;
      activeSubRawCuesRef.current = [];
      cleanupLiveSync();

      // Load IntroDB markers & next episode in parallel
      const parsed = parseVideoId(videoId);
      fetchIntroDbSegments(item.id, parsed.season, parsed.episode)
        .then((res) => {
          if (sessionRef.current?.videoId !== videoId) return;
          setMarkers(mergeTimelineMarkers([], res.segments, res.outroAtMs, 0));
        })
        .catch(() => {})
        .finally(() => {
          if (sessionRef.current?.videoId === videoId) {
            introDbResolvedRef.current = true;
          }
        });

      if (item.type === "series") {
        fetchMeta(addons, item.type, item.id)
          .then((meta) => {
            if (!meta || !meta.videos) return;
            const next = findNextEpisode(meta.videos, videoId);
            if (next) {
              const pNext = parseVideoId(next.id);
              const lbl = pNext.season && pNext.episode
                ? `S${pNext.season} E${pNext.episode}${next.title ? ` · ${next.title}` : ""}`
                : next.title || "Next Episode";
              setNextEpPreview({ videoId: next.id, label: lbl });
            }
          })
          .catch(() => {});
      }

      // Compute OpenSubtitles hash + fetch subtitles across installed addons + OpenSubtitles v3 fallback
      void fetchSubtitlesForSession(sess);

      // Avoid mutating <video crossOrigin> after playback starts (which flushes the HTML5 video buffer).
    },
    [activeProfile, addons, cleanupLiveSync, fetchSubtitlesForSession, showToast, t]
  );

  const handlePlayNextEpisode = useCallback(async () => {
    const sess = sessionRef.current;
    if (!sess || !activeProfile || !nextEpPreview) return;
    setFailoverBanner(t("player.loading_next", { label: nextEpPreview.label }));
    try {
      const raw = await fetchStreams(addons, sess.item.type, nextEpPreview.videoId);
      const ranked = rankStreams(
        raw,
        activeProfile.settings.streamPreference,
        __NO_P2P__ ? undefined : activeProfile.settings.streamingServerUrl,
        {
          ...(__NO_P2P__ ? {} : { disableP2P: activeProfile.settings.disableP2P !== false }),
          webosCodecSafe: activeProfile.settings.webosCodecSafe !== false,
          sortOrder: activeProfile.settings.streamSortOrder,
          videoId: nextEpPreview.videoId,
          titleName: sess.item.name,
        }
      );
      if (ranked.length === 0) {
        showToast(t("player.next_no_streams"));
        setFailoverBanner(null);
        return;
      }
      void startPlayback(sess.item, nextEpPreview.videoId, ranked, 0, 0, nextEpPreview.label, true);
    } catch {
      showToast(t("player.next_load_fail"));
      setFailoverBanner(null);
    }
  }, [activeProfile, addons, nextEpPreview, showToast, startPlayback]);

  const handleSwitchStream = useCallback(
    (idx: number, reason?: string) => {
      const sess = sessionRef.current;
      if (!sess || idx < 0 || idx >= sess.streams.length) return;
      const curT = videoRef.current?.currentTime || timePos;
      const resumeAt = curT > 2 ? curT : sess.startSecs;
      const prevSubLang = activeSubLang;
      cleanupLiveSync();
      activeSubAutoSyncedRef.current = false;
      setSubDelaySec(0);
      setSubAutoSyncStatus("");
      teardownVideoElement(videoRef.current);
      hasRenderedVideoRef.current = false;
      const nextSess: PlaybackSession = {
        ...sess,
        currentIdx: idx,
        attempts: sess.attempts + 1,
        startSecs: resumeAt,
        videoHash: undefined,
        videoSize: undefined,
        streamCorsAllowed: undefined,
      };
      setSession(nextSess);
      sessionRef.current = nextSess;
      setPlaybackError(null);
      setBuffering(true);
      startSeekAppliedRef.current = false;
      bufferTimestampsRef.current = [];
      if (reason) {
        setFailoverBanner(reason);
        window.setTimeout(() => setFailoverBanner(null), 4000);
      }
      void fetchSubtitlesForSession(nextSess, prevSubLang);
    },
    [activeSubLang, cleanupLiveSync, fetchSubtitlesForSession, teardownVideoElement, timePos]
  );

  const triggerFailover = useCallback(
    (silentReason?: string) => {
      const sess = sessionRef.current;
      if (!sess) return;
      if (sess.attempts < FAILOVER_MAX_TRIES && sess.currentIdx + 1 < sess.streams.length) {
        // Silent failover to next best stream at the exact same timestamp
        handleSwitchStream(sess.currentIdx + 1, silentReason);
        return;
      }
      // After 3 consecutive failures (or no backups left), tear down cleanly and open SourcesModal
      teardownVideoElement(videoRef.current);
      setSession(null);
      sessionRef.current = null;
      setBuffering(false);
      setPlaybackError(null);
      setSourcesModal({
        item: sess.item,
        videoId: sess.videoId,
        label: sess.subtitle,
        rawStreams: sess.streams.map((s) => ({ addonName: s.addonName, stream: s.raw })),
        streams: sess.streams,
        loading: false,
      });
      showToast(t("player.failover_3_picker"));
    },
    [handleSwitchStream, showToast, t, teardownVideoElement]
  );

  const handleSwitchNextStream = useCallback(() => {
    const sess = sessionRef.current;
    if (!sess || sess.streams.length <= 1) return;
    const nextIdx = (sess.currentIdx + 1) % sess.streams.length;
    handleSwitchStream(
      nextIdx,
      t("player.switched_to", {
        quality: sess.streams[nextIdx].quality,
        addon: sess.streams[nextIdx].addonName,
      })
    );
  }, [handleSwitchStream]);

  // Attach HTML5 <video> events for active session
  useEffect(() => {
    const vid = videoRef.current;
    if (!vid || !session) return;

    const onLoadedMetadata = () => {
      const dur = Number.isFinite(vid.duration) ? vid.duration : 0;
      setDuration(dur);
      setPlaybackError(null);
      if (!startSeekAppliedRef.current && session.startSecs > 2 && (dur === 0 || session.startSecs < dur * 0.92)) {
        try {
          vid.currentTime = session.startSecs;
        } catch {
          // ignore
        }
        startSeekAppliedRef.current = true;
      }
      refreshEmbeddedTracks();
      if (
        activeSubRawCuesRef.current.length >= 5 &&
        activeSubRef.current &&
        !activeSubAutoSyncedRef.current &&
        !subManualOverrideRef.current
      ) {
        const ck = buildSyncCacheKey(sessionRef.current, activeSubRef.current.url);
        attachEmbeddedCueSync(activeSubRawCuesRef.current, activeSubRef.current, ck);
      }
      // Auto-select smart audio track on multi-track streams
      const vAny = vid as any;
      if (activeProfile && vAny.audioTracks && vAny.audioTracks.length > 1) {
        const candidates = [];
        for (let i = 0; i < vAny.audioTracks.length; i++) {
          candidates.push({
            id: i,
            lang: vAny.audioTracks[i].language || "",
            label: vAny.audioTracks[i].label || "",
          });
        }
        const origLang = inferOriginalLanguage(session.item as any);
        const bestIdx = pickBestAudioTrackIndex(candidates, {
          audioLangs: activeProfile.settings.audioLangs,
          dubPreference: activeProfile.settings.audioDubPreference,
          originalLang: origLang,
          rememberedAudioLang: getTitleAudioLang(activeProfile.id, session.item.id),
        });
        if (bestIdx !== null) {
          for (let i = 0; i < vAny.audioTracks.length; i++) {
            vAny.audioTracks[i].enabled = i === bestIdx;
          }
          refreshEmbeddedTracks();
        }
      }
      vid.playbackRate = playbackSpeed;
      vid.play().catch(() => {});
    };

    const onCanPlay = () => {
      setBuffering(false);
      if (vid.paused && !paused) {
        vid.play().catch(() => {});
      }
    };

    const onPlay = () => {
      setPaused(false);
      setBuffering(false);
    };

    const onPlaying = () => {
      hasRenderedVideoRef.current = true;
      if (noVideoTimerRef.current) {
        window.clearTimeout(noVideoTimerRef.current);
        noVideoTimerRef.current = undefined;
      }
      setPaused(false);
      setBuffering(false);
    };

    const onPause = () => {
      setPaused(true);
    };

    const onWaiting = () => {
      setBuffering(true);
      const now = Date.now();
      bufferTimestampsRef.current = bufferTimestampsRef.current.filter((t) => now - t <= 45000);
      bufferTimestampsRef.current.push(now);
      const sess = sessionRef.current;
      if (sess && bufferTimestampsRef.current.length >= 2) {
        const fallbackIdx = findLowerQualityFallback(sess.streams, sess.currentIdx);
        if (fallbackIdx !== null) setLowerQualityOfferIdx(fallbackIdx);
      }
      if (activeProfile?.settings.autoSwitchOnBuffer !== false) {
        if (
          bufferTimestampsRef.current.length >= 3 &&
          sess &&
          sess.attempts < FAILOVER_MAX_TRIES &&
          sess.currentIdx + 1 < sess.streams.length
        ) {
          handleSwitchStream(sess.currentIdx + 1, t("player.failover_buffer"));
        }
      }
    };

    const onTimeUpdate = () => {
      const cur = vid.currentTime || 0;
      const dur = Number.isFinite(vid.duration) ? vid.duration : 0;
      if (!hasRenderedVideoRef.current && cur > 0 && (vid.videoWidth > 0 || vid.readyState >= 2)) {
        hasRenderedVideoRef.current = true;
        if (noVideoTimerRef.current) {
          window.clearTimeout(noVideoTimerRef.current);
          noVideoTimerRef.current = undefined;
        }
      }
      const nowTick = Date.now();
      // Compute active subtitle cue directly without forcing full-App re-renders between lines
      const curCues = activeSubCuesRef.current;
      if (curCues.length > 0) {
        const lines = findActiveCues(curCues, cur - subDelaySecRef.current);
        const key = lines.join("\n");
        if (key !== lastCueKeyRef.current) {
          lastCueKeyRef.current = key;
          setActiveCueLines(lines);
        }
      } else if (lastCueKeyRef.current !== "") {
        lastCueKeyRef.current = "";
        setActiveCueLines([]);
      }
      // Only update time/duration/buffered React state while HUD is visible (0 periodic renders when hidden!)
      if (hudVisibleRef.current && (nowTick - timeUpdateUiRef.current >= 600 || Math.abs(cur - timePos) >= 2.0)) {
        timeUpdateUiRef.current = nowTick;
        setTimePos(cur);
        setDuration(dur);
        if (vid.buffered && vid.buffered.length > 0) {
          setBufferedEnd(vid.buffered.end(vid.buffered.length - 1));
        }
      }

      // Check intro / outro markers with pause-aware auto-hide (6s skip / 8s next-ep) and zero overlap
      const curMs = cur * 1000;
      const durMs = dur * 1000;
      const s = activeProfile?.settings;
      const curMarker = markers.find((m) => {
        if (m.type === "intro" || m.type === "recap") {
          const endMs = m.endMs || m.timeMs + 90000;
          return curMs >= m.timeMs && curMs < endMs - 1500;
        }
        if (m.type === "credits") {
          const endMs = m.endMs || durMs || m.timeMs + 90000;
          return curMs >= m.timeMs && curMs < endMs;
        }
        return false;
      });
      const hasVerifiedIntro = markers.some((m) => (m.type === "intro" || m.type === "recap") && m.endMs);
      const introDecision = shouldAutoSkipIntro({
        alwaysSkip: Boolean(s?.autoSkipIntro),
        bingeSkip: s?.autoSkipBinge !== false,
        isBinge: Boolean(sessionRef.current?.isBinge),
        mode: s?.autoSkipMode ?? "verified_only",
        hasVerifiedIntro,
      });

      if (
        curMarker &&
        introDecision === "verified" &&
        (curMarker.type === "intro" || curMarker.type === "recap") &&
        curMarker.endMs &&
        !introAutoSkippedRef.current.has(curMarker.timeMs)
      ) {
        introAutoSkippedRef.current.add(curMarker.timeMs);
        vid.currentTime = curMarker.endMs / 1000;
      } else if (
        introDecision === "auto" &&
        introDbResolvedRef.current &&
        !introAutoFallbackDoneRef.current &&
        dur > 180 &&
        cur >= 3 &&
        cur <= 20
      ) {
        introAutoFallbackDoneRef.current = true;
        vid.currentTime = Math.min(cur + 85, Math.max(0, dur - 5));
      }

      // Auto-skip outro if enabled
      const verifiedOutro = markers.find((m) => m.type === "credits");
      const autoOutroDurMs = autoOutroWindowMs(durMs);
      const outroDecision =
        !outroAutoSkippedRef.current && nextEpPreview && durMs > 180000 && s
          ? shouldAutoSkipOutro({
              alwaysSkip: Boolean(s.autoSkipOutro),
              bingeSkip: s.autoSkipOutroBinge !== false,
              isBinge: Boolean(sessionRef.current?.isBinge),
              mode: s.autoSkipOutroMode ?? "verified_only",
              hasVerifiedOutro: Boolean(verifiedOutro),
              hasNextEpisode: Boolean(nextEpPreview),
            })
          : "none";

      if (
        (outroDecision === "verified" && verifiedOutro && curMs >= verifiedOutro.timeMs) ||
        (outroDecision === "auto" && introDbResolvedRef.current && autoOutroDurMs > 0 && curMs >= durMs - autoOutroDurMs)
      ) {
        outroAutoSkippedRef.current = true;
        void handlePlayNextEpisode();
      } else {
        let candidateKey: string | null = null;
        let candidateKind: "none" | "skip" | "next_ep" = "none";
        let candidateLabel = "";
        let candidateDurationMs = SKIP_PROMPT_DURATION_MS;

        if (curMarker && (curMarker.type === "intro" || curMarker.type === "recap")) {
          activeMarkerRef.current = curMarker;
          candidateKey = `${curMarker.type}:${curMarker.timeMs}`;
          candidateKind = "skip";
          candidateLabel = curMarker.type === "recap" ? t("player.skip_recap") : t("player.skip_intro");
          candidateDurationMs = SKIP_PROMPT_DURATION_MS;
        } else if (
          (curMarker && curMarker.type === "credits") ||
          (durMs > 120000 &&
            ((verifiedOutro && curMs >= verifiedOutro.timeMs) ||
              (autoOutroDurMs > 0 && curMs >= durMs - autoOutroDurMs)))
        ) {
          activeMarkerRef.current = curMarker || verifiedOutro || null;
          if (nextEpPreview) {
            candidateKey = `next_ep:${sessionRef.current?.videoId || ""}`;
            candidateKind = "next_ep";
            candidateDurationMs = NEXT_EP_CARD_DURATION_MS;
          } else {
            candidateKey = `credits:${(curMarker || verifiedOutro)?.timeMs || Math.round(durMs - autoOutroDurMs)}`;
            candidateKind = "skip";
            candidateLabel = t("player.skip_credits");
            candidateDurationMs = SKIP_PROMPT_DURATION_MS;
          }
        } else {
          activeMarkerRef.current = null;
        }

        activeSkipPromptKeyRef.current = candidateKey;
        const visible = stepSkipPrompt(
          skipPromptStateRef.current,
          candidateKey,
          !vid.paused,
          Date.now(),
          candidateDurationMs
        );
        setNotifySkipText(candidateKind === "skip" && visible ? candidateLabel : "");
        setShowNextEpCard(candidateKind === "next_ep" && visible);
      }

      // Save progress every 10s
      const now = Date.now();
      if (dur > 20 && cur > 5 && now - progressSavedAtRef.current > 10000 && sessionRef.current) {
        progressSavedAtRef.current = now;
        void persistProgress(sessionRef.current, cur, dur, false);
      }
    };

    const onEnded = () => {
      if (eofHandledRef.current) return;
      eofHandledRef.current = true;
      const sess = sessionRef.current;
      const dur = Number.isFinite(vid.duration) ? vid.duration : duration;
      if (sess && activeProfile) {
        setWatchedVideoIds(activeProfile.id, sess.item.id, [sess.videoId], true);
        if (onWatchedTick) onWatchedTick();
        void persistProgress(sess, dur, dur, Boolean(nextEpPreview));
      }
      if (nextEpPreview) {
        void handlePlayNextEpisode();
      }
    };

    const onError = () => {
      const curSess = sessionRef.current;
      if (curSess && curSess.streamCorsAllowed && !hasRenderedVideoRef.current) {
        // Retry immediately without crossOrigin attribute so non-CORS servers still play
        const nextSess = { ...curSess, streamCorsAllowed: false };
        sessionRef.current = nextSess;
        setSession(nextSess);
        return;
      }
      triggerFailover();
    };

    // 12-second no-video watchdog: silently failover at exact timestamp if no frames render
    hasRenderedVideoRef.current = false;
    if (noVideoTimerRef.current) window.clearTimeout(noVideoTimerRef.current);
    noVideoTimerRef.current = window.setTimeout(() => {
      if (!hasRenderedVideoRef.current && sessionRef.current && !vid.paused) {
        triggerFailover();
      }
    }, FAILOVER_STALL_MS);

    const onLoadedData = () => {
      refreshEmbeddedTracks();
      if (
        activeSubRawCuesRef.current.length >= 5 &&
        activeSubRef.current &&
        !activeSubAutoSyncedRef.current &&
        !subManualOverrideRef.current
      ) {
        const ck = buildSyncCacheKey(sessionRef.current, activeSubRef.current.url);
        attachEmbeddedCueSync(activeSubRawCuesRef.current, activeSubRef.current, ck);
      }
    };

    vid.addEventListener("loadedmetadata", onLoadedMetadata);
    vid.addEventListener("loadeddata", onLoadedData);
    vid.addEventListener("canplay", onCanPlay);
    vid.addEventListener("play", onPlay);
    vid.addEventListener("playing", onPlaying);
    vid.addEventListener("pause", onPause);
    vid.addEventListener("waiting", onWaiting);
    vid.addEventListener("timeupdate", onTimeUpdate);
    vid.addEventListener("ended", onEnded);
    vid.addEventListener("error", onError);

    return () => {
      if (noVideoTimerRef.current) {
        window.clearTimeout(noVideoTimerRef.current);
        noVideoTimerRef.current = undefined;
      }
      vid.removeEventListener("loadedmetadata", onLoadedMetadata);
      vid.removeEventListener("loadeddata", onLoadedData);
      vid.removeEventListener("canplay", onCanPlay);
      vid.removeEventListener("play", onPlay);
      vid.removeEventListener("playing", onPlaying);
      vid.removeEventListener("pause", onPause);
      vid.removeEventListener("waiting", onWaiting);
      vid.removeEventListener("timeupdate", onTimeUpdate);
      vid.removeEventListener("ended", onEnded);
      vid.removeEventListener("error", onError);
    };
  }, [session, activeProfile, markers, nextEpPreview, paused, duration, handlePlayNextEpisode, handleSwitchStream, triggerFailover, persistProgress, refreshEmbeddedTracks]);

  const handleClosePlayer = useCallback(() => {
    const sess = sessionRef.current;
    const vid = videoRef.current;
    if (sess && vid && vid.currentTime > 5 && Number.isFinite(vid.duration) && vid.duration > 0) {
      void persistProgress(sess, vid.currentTime, vid.duration, false);
    }
    streamSubGenRef.current++;
    cleanupLiveSync();
    activeSubRawCuesRef.current = [];
    teardownVideoElement(vid);
    hasRenderedVideoRef.current = false;
    setSession(null);
    sessionRef.current = null;
  }, [cleanupLiveSync, persistProgress, teardownVideoElement]);

  const lastLaunchIdRef = useRef<number>(0);
  useEffect(() => {
    if (!launchRequest || launchRequest.id === lastLaunchIdRef.current) return;
    lastLaunchIdRef.current = launchRequest.id;
    void startPlayback(
      launchRequest.item,
      launchRequest.videoId,
      launchRequest.streams,
      launchRequest.startIdx,
      launchRequest.startSecs,
      launchRequest.subtitle,
      Boolean(launchRequest.isBinge)
    );
  }, [launchRequest, startPlayback]);

  const activeStream = session ? session.streams[session.currentIdx] : null;
  if (!session || !activeStream || !activeStream.url) return null;

  return (
    <>
      {session && activeStream && activeStream.url && (
        <PlayerOverlay
          videoId={session.videoId}
          title={session.title}
          subtitle={session.subtitle}
          videoRef={videoRef}
          streamUrl={activeStream.url}
          crossOrigin={session.streamCorsAllowed ? "anonymous" : undefined}
          activeCueLinesOverride={activeCueLines}
          onHudVisibleChange={(v) => {
            hudVisibleRef.current = v;
            if (v && videoRef.current) {
              const cur = videoRef.current.currentTime || 0;
              const dur = Number.isFinite(videoRef.current.duration) ? videoRef.current.duration : 0;
              setTimePos(cur);
              setDuration(dur);
            }
          }}
          timePos={timePos}
          duration={duration}
          bufferedEnd={bufferedEnd}
          paused={paused}
          buffering={buffering}
          muted={muted}
          volume={volume}
          streams={session.streams}
          currentStreamIdx={session.currentIdx}
          addonSubtitles={addonSubtitles}
          addonSubsLoading={addonSubsLoading}
          preferredSubLangs={activeProfile.settings.subLangs}
          rememberedSubLang={getTitleSubLang(activeProfile.id, canonicalTitleKey(session.item.id, session.videoId))}
          activeSubLang={activeSubLang}
          activeSubSource={activeSubSource}
          activeSubCues={activeSubCues}
          activeSubLabel={activeSubLabel}
          onCycleSameLangSub={() => {
            const langCode =
              (activeSubLang ? activeSubLang.toLowerCase().split(/[-_]/)[0] : null) ||
              (getTitleSubLang(activeProfile.id, canonicalTitleKey(session.item.id, session.videoId)) || "").toLowerCase().split(/[-_]/)[0] ||
              parseLangPrefs(activeProfile.settings.subLangs)[0] ||
              "en";
            const groups = groupSubtitlesByLanguage(addonSubtitles, activeProfile.settings.subLangs);
            const grp = groups.find((g) => g.code.toLowerCase().startsWith(langCode));
            if (grp && grp.candidates.length > 0) {
              const ranked = rankSubtitleCandidates(grp.candidates, {
                releaseText: session.streams[session.currentIdx]?.release || "",
                videoId: session.videoId,
                titleName: session.item.name,
              });
              const pool = ranked.length > 0 ? ranked : grp.candidates;
              const curIdx = activeSubUrlRef.current ? pool.findIndex((c) => c.url === activeSubUrlRef.current) : -1;
              const nextIdx = (curIdx + 1) % pool.length;
              const nextSub = pool[nextIdx];
              setTriedSubUrls((prev) => (prev.includes(nextSub.url) ? prev : [...prev, nextSub.url]));
              void loadAddonSubtitle(nextSub, addonSubtitles, true);
              showToast(`${grp.name} (${nextIdx + 1}/${pool.length})`);
              return;
            }
            const vid = videoRef.current;
            if (vid && vid.textTracks && vid.textTracks.length > 1) {
              const sameEmb: number[] = [];
              for (let i = 0; i < vid.textTracks.length; i++) {
                if ((vid.textTracks[i].language || "").toLowerCase().startsWith(langCode)) {
                  sameEmb.push(i);
                }
              }
              if (sameEmb.length > 1) {
                const cur = sameEmb.findIndex((idx) => vid.textTracks[idx].mode === "showing");
                const nextTrackIdx = sameEmb[(cur + 1) % sameEmb.length];
                for (let i = 0; i < vid.textTracks.length; i++) {
                  vid.textTracks[i].mode = i === nextTrackIdx ? "showing" : "disabled";
                }
                setActiveSubSource("embedded");
                setActiveSubCues([]);
                setActiveSubLang(vid.textTracks[nextTrackIdx].language || langCode);
                setActiveSubLabel(vid.textTracks[nextTrackIdx].label || undefined);
                refreshEmbeddedTracks();
                showToast(`${vid.textTracks[nextTrackIdx].label || langCode.toUpperCase()} (${((cur + 1) % sameEmb.length) + 1}/${sameEmb.length})`);
                return;
              }
            }
            showToast(t("player.no_alt_subs"));
          }}
          subDelaySec={subDelaySec}
          subPos={activeProfile.settings.subPos ?? 90}
          subScale={activeProfile.settings.subScale ?? 1.0}
          subColor={activeProfile.settings.subColor || "#FFFFFF"}
          subAutoSyncStatus={subAutoSyncStatus}
          playbackSpeed={playbackSpeed}
          lowerQualityOfferLabel={
            lowerQualityOfferIdx !== null && session.streams[lowerQualityOfferIdx]
              ? session.streams[lowerQualityOfferIdx].quality
              : null
          }
          embeddedAudioTracks={embeddedAudioTracks}
          embeddedTextTracks={embeddedTextTracks}
          markers={markers}
          notifySkipText={notifySkipText}
          showNextEpCard={showNextEpCard}
          failoverBanner={failoverBanner}
          nextEpisodeTitle={nextEpPreview?.label}
          playbackError={playbackError}
          onBack={handleClosePlayer}
          onTogglePause={() => {
            const vid = videoRef.current;
            if (!vid) return;
            if (vid.paused) vid.play().catch(() => {});
            else vid.pause();
          }}
          onSeek={(sec) => {
            const vid = videoRef.current;
            if (!vid) return;
            resetSkipPromptOnSeek(skipPromptStateRef.current);
            liveSyncerRef.current?.onSeek();
            vadSyncerRef.current?.onSeek();
            vid.currentTime = Math.max(0, sec);
            setTimePos(vid.currentTime);
          }}
          onDismissSkipPrompt={() => {
            dismissSkipPrompt(skipPromptStateRef.current, activeSkipPromptKeyRef.current);
            setNotifySkipText("");
            setShowNextEpCard(false);
          }}
          onToggleMute={() => {
            const vid = videoRef.current;
            if (!vid) return;
            vid.muted = !vid.muted;
            setMuted(vid.muted);
          }}
          onVolumeChange={(nextVol) => {
            const clamped = Math.max(0, Math.min(100, Math.round(nextVol)));
            setVolume(clamped);
            const vid = videoRef.current;
            if (vid) {
              vid.volume = clamped / 100;
              if (clamped > 0 && vid.muted) {
                vid.muted = false;
                setMuted(false);
              } else if (clamped === 0 && !vid.muted) {
                vid.muted = true;
                setMuted(true);
              }
            }
          }}
          onSelectStream={(idx) => handleSwitchStream(idx)}
          onSwitchNextStream={handleSwitchNextStream}
          onAcceptLowerQuality={() => {
            if (lowerQualityOfferIdx !== null) {
              const target = lowerQualityOfferIdx;
              setLowerQualityOfferIdx(null);
              handleSwitchStream(
                target,
                t("player.switched_quality", { quality: session.streams[target].quality })
              );
            }
          }}
          onSelectAudioTrack={(idx) => {
            const vid = videoRef.current as any;
            if (!vid || !vid.audioTracks) return;
            for (let i = 0; i < vid.audioTracks.length; i++) {
              vid.audioTracks[i].enabled = i === idx;
            }
            const chosenLang = vid.audioTracks[idx]?.language;
            if (chosenLang) {
              setTitleAudioLang(activeProfile.id, session.item.id, chosenLang);
            }
            refreshEmbeddedTracks();
          }}
          onSelectEmbeddedSub={(idx) => {
            const vid = videoRef.current;
            cleanupLiveSync();
            activeSubRawCuesRef.current = [];
            activeSubUrlRef.current = null;
            activeSubRef.current = null;
            setActiveSubCues([]);
            setActiveSubLabel(undefined);
            setActiveSubSource(idx !== null ? "embedded" : "none");
            setSubAutoSyncStatus("");
            if (vid && vid.textTracks) {
              for (let i = 0; i < vid.textTracks.length; i++) {
                vid.textTracks[i].mode = idx === i ? "showing" : "disabled";
              }
              if (idx !== null && vid.textTracks[idx]) {
                const lang = vid.textTracks[idx].language || "";
                setActiveSubLang(lang || null);
                setTitleSubLang(activeProfile.id, canonicalTitleKey(session.item.id, session.videoId), lang || null);
              }
            }
            refreshEmbeddedTracks();
          }}
          onSelectAddonSubtitle={(sub) => {
            activeSubAutoSyncedRef.current = false;
            activeSubRawCuesRef.current = [];
            cleanupLiveSync();
            const grpCode = normalizeSubtitleLang(sub.lang).code;
            const grpCands = rankSubtitleCandidates(
              addonSubtitles.filter((c) => normalizeSubtitleLang(c.lang).code === grpCode),
              {
                releaseText: session.streams[session.currentIdx]?.release || "",
                videoId: session.videoId,
                titleName: session.item.name,
              }
            );
            const ordered = [sub, ...grpCands.filter((c) => c.url !== sub.url)];
            void loadBestAddonSubtitleFromCandidates(ordered, addonSubtitles, true);
          }}
          onSelectSubOff={() => {
            cleanupLiveSync();
            activeSubRawCuesRef.current = [];
            activeSubUrlRef.current = null;
            activeSubRef.current = null;
            const vid = videoRef.current;
            if (vid && vid.textTracks) {
              for (let i = 0; i < vid.textTracks.length; i++) {
                vid.textTracks[i].mode = "disabled";
              }
            }
            setActiveSubCues([]);
            setActiveSubLang(null);
            setActiveSubLabel(undefined);
            setActiveSubSource("none");
            setSubAutoSyncStatus("");
            setTitleSubLang(activeProfile.id, canonicalTitleKey(session.item.id, session.videoId), "off");
            refreshEmbeddedTracks();
          }}
          onSubDelayChange={(delta) => {
            subManualOverrideRef.current = true;
            setSubDelaySec((d) => {
              const next = Math.max(-360, Math.min(360, Math.round((d + delta) * 100) / 100));
              setSubAutoSyncStatus(t("player.delay_manual", { offset: `${next >= 0 ? "+" : ""}${next.toFixed(2)}` }));
              return next;
            });
          }}
          onSubDelaySet={(exact) => {
            const clamped = Math.max(-360, Math.min(360, Math.round(exact * 100) / 100));
            subManualOverrideRef.current = true;
            cleanupLiveSync();
            setSubDelaySec(clamped);
            const curSess = sessionRef.current;
            const ck = buildSyncCacheKey(curSess, activeSubUrlRef.current);
            if (clamped === 0 && ck) {
              clearCachedSyncOffset(ck);
            }
            setSubAutoSyncStatus(t("player.delay_manual", { offset: `${clamped >= 0 ? "+" : ""}${clamped.toFixed(2)}` }));
          }}
          onSubDelayReset={() => {
            subManualOverrideRef.current = true;
            cleanupLiveSync();
            const curSess = sessionRef.current;
            const ck = buildSyncCacheKey(curSess, activeSubUrlRef.current);
            if (ck) {
              clearCachedSyncOffset(ck);
            }
            setSubDelaySec(0);
            setSubAutoSyncStatus(t("player.delay_reset_done"));
          }}
          onAutoSyncNow={() => {
            subManualOverrideRef.current = false;
            activeSubAutoSyncedRef.current = false;
            cleanupLiveSync();
            const curSess = sessionRef.current;
            const ck = buildSyncCacheKey(curSess, activeSubUrlRef.current);
            if (ck) {
              clearCachedSyncOffset(ck);
            }
            setSubDelaySec(0);
            const rawCues = activeSubRawCuesRef.current.length > 0 ? activeSubRawCuesRef.current : activeSubCues;
            if (rawCues.length > 0) {
              setActiveSubCues(rawCues);
              void runAutoSyncAgainstRef(rawCues, activeSubRef.current, addonSubtitles, curSess);
            } else {
              setSubAutoSyncStatus(t("player.sync_no_ref"));
            }
          }}
          onSubPosChange={(pos) => handleUpdateSettings({ subPos: pos })}
          onSubScaleChange={(scale) => handleUpdateSettings({ subScale: scale })}
          onSubColorChange={(color) => handleUpdateSettings({ subColor: color })}
          onSpeedChange={(sp) => {
            setPlaybackSpeed(sp);
            setTitleSpeed(activeProfile.id, canonicalTitleKey(session.item.id, session.videoId), sp);
            if (videoRef.current) videoRef.current.playbackRate = sp;
          }}
          onSkipActiveMarker={() => {
            const vid = videoRef.current;
            const mk = activeMarkerRef.current;
            dismissSkipPrompt(skipPromptStateRef.current, activeSkipPromptKeyRef.current);
            setNotifySkipText("");
            setShowNextEpCard(false);
            if (mk && mk.endMs && vid) {
              vid.currentTime = mk.endMs / 1000;
            } else if (nextEpPreview) {
              void handlePlayNextEpisode();
            }
          }}
          onPlayNextEpisode={nextEpPreview ? () => void handlePlayNextEpisode() : undefined}
        />
      )}

    </>
  );
});

