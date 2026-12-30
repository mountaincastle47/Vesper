import { useCallback, useEffect, useRef, useState } from "react";
import type { EmbeddedTrackInfo } from "../components/PlayerOverlay";
import { pickBestAudioTrackIndex } from "../services/audioSelector";
import { computeOpenSubtitlesHash, nativeFetchBytes } from "../services/http";
import { useI18n } from "../services/i18n";
import { inferOriginalLanguage, parseLangPrefs } from "../services/languages";
import {
  canonicalTitleKey,
  getTitleAudioLang,
  getTitleSubLang,
  setTitleSubLang,
} from "../services/profiles";
import {
  fetchSubtitles,
  groupSubtitlesByLanguage,
  normalizeSubtitleLang,
  pickAutoSubtitleGroup,
  pickBestReferenceSubtitle,
  pickConsensusReferenceCandidates,
  rankSubtitleCandidates,
} from "../services/stremio";
import {
  applyScaleToCues,
  computeSubtitleOffset,
  decodeSubtitleBytes,
  extractEmbeddedTrackCues,
  getCachedSyncEntry,
  LiveWebOsAudioVadSyncer,
  LiveWebOsCueSyncer,
  parseSubtitleText,
  rawSubtitleUrl,
  resolveConsensusReferenceCues,
  setCachedSyncEntry,
  validateTargetScript,
  type SubtitleCue,
} from "../services/subtitleSync";
import type { AddonSubtitle, Profile, StremioAddon } from "../services/types";
import type { PlaybackSession } from "./webosTypes";

export function useWebOsSubtitles(opts: {
  activeProfile: Profile;
  addons: StremioAddon[];
  videoRef: React.MutableRefObject<HTMLVideoElement | null>;
  sessionRef: React.MutableRefObject<PlaybackSession | null>;
  setSession: React.Dispatch<React.SetStateAction<PlaybackSession | null>>;
  showToast: (msg: string) => void;
}) {
  const { activeProfile, addons, videoRef, sessionRef, setSession, showToast } = opts;
  const { t } = useI18n();

  const [addonSubtitles, setAddonSubtitles] = useState<AddonSubtitle[]>([]);
  const [addonSubsLoading, setAddonSubsLoading] = useState(false);
  const [activeSubCues, setActiveSubCues] = useState<SubtitleCue[]>([]);
  const [activeCueLines, setActiveCueLines] = useState<string[]>([]);
  const [activeSubLang, setActiveSubLang] = useState<string | null>(null);
  const [activeSubLabel, setActiveSubLabel] = useState<string | undefined>(undefined);
  const [activeSubSource, setActiveSubSource] = useState<"none" | "embedded" | "addon">("none");
  const [triedSubUrls, setTriedSubUrls] = useState<string[]>([]);
  const [subDelaySec, setSubDelaySec] = useState(0);
  const [subAutoSyncStatus, setSubAutoSyncStatus] = useState("");
  const [embeddedAudioTracks, setEmbeddedAudioTracks] = useState<EmbeddedTrackInfo[]>([]);
  const [embeddedTextTracks, setEmbeddedTextTracks] = useState<EmbeddedTrackInfo[]>([]);

  const activeSubAutoSyncedRef = useRef(false);
  const subManualOverrideRef = useRef(false);
  const activeSubUrlRef = useRef<string | null>(null);
  const activeSubRef = useRef<AddonSubtitle | null>(null);
  const activeSubRawCuesRef = useRef<SubtitleCue[]>([]);
  const liveSyncerRef = useRef<LiveWebOsCueSyncer | null>(null);
  const liveTrackCleanupRef = useRef<(() => void) | null>(null);
  const vadSyncerRef = useRef<LiveWebOsAudioVadSyncer | null>(null);
  const vadTimerRef = useRef<number | undefined>(undefined);
  const audioGraphMapRef = useRef<WeakMap<HTMLVideoElement, { ctx: AudioContext; source: MediaElementAudioSourceNode; analyser: AnalyserNode }>>(new WeakMap());
  const activeSubCuesRef = useRef<SubtitleCue[]>([]);
  const subDelaySecRef = useRef(0);
  const lastCueKeyRef = useRef("");
  const streamSubGenRef = useRef(0);

  useEffect(() => {
    activeSubCuesRef.current = activeSubCues;
  }, [activeSubCues]);

  useEffect(() => {
    subDelaySecRef.current = subDelaySec;
  }, [subDelaySec]);

  const cleanupLiveSync = useCallback(() => {
    if (vadTimerRef.current !== undefined) {
      window.clearInterval(vadTimerRef.current);
      vadTimerRef.current = undefined;
    }
    vadSyncerRef.current = null;
    if (liveTrackCleanupRef.current) {
      try {
        liveTrackCleanupRef.current();
      } catch {
        // ignore
      }
      liveTrackCleanupRef.current = null;
    }
    liveSyncerRef.current = null;
  }, []);

  const startAudioVadSync = useCallback(
    (rawCues: SubtitleCue[], targetSub: AddonSubtitle | null, cacheKey: string): boolean => {
      if (vadTimerRef.current !== undefined) {
        window.clearInterval(vadTimerRef.current);
        vadTimerRef.current = undefined;
      }
      if (!activeProfile || activeProfile.settings.autoSyncSubs === false) return false;
      if (subManualOverrideRef.current || rawCues.length < 10) return false;
      const vid = videoRef.current;
      const sess = sessionRef.current;
      if (!vid || !sess) return false;
      const streamUrl = sess.streams[sess.currentIdx]?.url || "";
      let sameOrigin = false;
      try {
        sameOrigin = new URL(streamUrl, window.location.href).origin === window.location.origin;
      } catch {
        sameOrigin = false;
      }
      if (!sameOrigin && !sess.streamCorsAllowed) return false;

      const AudioCtx = (window as any).AudioContext || (window as any).webkitAudioContext;
      if (!AudioCtx) return false;

      try {
        let graph = audioGraphMapRef.current.get(vid);
        if (!graph) {
          const ctx: AudioContext = new AudioCtx();
          const source = ctx.createMediaElementSource(vid);
          source.connect(ctx.destination);
          const filter = ctx.createBiquadFilter();
          filter.type = "bandpass";
          filter.frequency.value = 1200;
          filter.Q.value = 0.7;
          const analyser = ctx.createAnalyser();
          analyser.fftSize = 1024;
          source.connect(filter);
          filter.connect(analyser);
          graph = { ctx, source, analyser };
          audioGraphMapRef.current.set(vid, graph);
        }
        if (graph.ctx.state === "suspended") {
          graph.ctx.resume().catch(() => {});
        }
        const syncer = new LiveWebOsAudioVadSyncer();
        syncer.loadExternal(rawCues);
        vadSyncerRef.current = syncer;
        const buf = new Float32Array(graph.analyser.fftSize);
        const analyser = graph.analyser;

        vadTimerRef.current = window.setInterval(() => {
          if (
            subManualOverrideRef.current ||
            (targetSub && activeSubUrlRef.current !== targetSub.url) ||
            syncer.locked
          ) {
            if (vadTimerRef.current !== undefined) {
              window.clearInterval(vadTimerRef.current);
              vadTimerRef.current = undefined;
            }
            return;
          }
          if (!vid || vid.paused || vid.readyState < 2) return;
          analyser.getFloatTimeDomainData(buf);
          let sumSq = 0;
          for (let i = 0; i < buf.length; i++) sumSq += buf[i] * buf[i];
          const rms = Math.sqrt(sumSq / buf.length);
          const rmsDb = rms > 1e-5 ? 20 * Math.log10(rms) : -80;
          const hit = syncer.onAudioRms(vid.currentTime || 0, rmsDb);
          if (hit) {
            setSubDelaySec(hit.offsetSec);
            subDelaySecRef.current = hit.offsetSec;
            if (cacheKey) setCachedSyncEntry(cacheKey, hit.offsetSec, 1.0);
            activeSubAutoSyncedRef.current = true;
            setSubAutoSyncStatus(
              Math.abs(hit.offsetSec) < 0.08
                ? t("player.synced_in_sync")
                : t("player.synced_audio", { offset: `${hit.offsetSec >= 0 ? "+" : ""}${hit.offsetSec.toFixed(1)}` })
            );
            if (syncer.locked && vadTimerRef.current !== undefined) {
              window.clearInterval(vadTimerRef.current);
              vadTimerRef.current = undefined;
            }
          }
        }, 50);
        return true;
      } catch {
        return false;
      }
    },
    [activeProfile, t]
  );

  const buildSyncCacheKey = useCallback((sess: PlaybackSession | null, subUrl: string | null | undefined): string => {
    if (!sess || !subUrl) return "";
    const st = sess.streams[sess.currentIdx];
    const streamId = sess.videoHash || st?.release || st?.url || String(sess.currentIdx);
    return `${sess.videoId}:${streamId}:${subUrl}`;
  }, []);

  const refreshEmbeddedTracks = useCallback(() => {
    const vid = videoRef.current as any;
    if (!vid) return;

    const aTracks: EmbeddedTrackInfo[] = [];
    if (vid.audioTracks && vid.audioTracks.length > 0) {
      for (let i = 0; i < vid.audioTracks.length; i++) {
        const tr = vid.audioTracks[i];
        aTracks.push({
          id: i,
          label: tr.label || tr.language || `Track ${i + 1}`,
          lang: tr.language || "",
          selected: Boolean(tr.enabled),
        });
      }
    }
    setEmbeddedAudioTracks(aTracks);

    const tTracks: EmbeddedTrackInfo[] = [];
    if (vid.textTracks && vid.textTracks.length > 0) {
      for (let i = 0; i < vid.textTracks.length; i++) {
        const tr = vid.textTracks[i];
        tTracks.push({
          id: i,
          label: tr.label || tr.language || `Sub ${i + 1}`,
          lang: tr.language || "",
          selected: tr.mode === "showing",
        });
      }
    }
    setEmbeddedTextTracks(tTracks);
  }, []);

  const attachEmbeddedCueSync = useCallback(
    (rawCues: SubtitleCue[], targetSub: AddonSubtitle | null, cacheKey: string): boolean => {
      cleanupLiveSync();
      if (!activeProfile || activeProfile.settings.autoSyncSubs === false) return false;
      if (subManualOverrideRef.current || rawCues.length < 5) return false;
      const vid = videoRef.current;
      if (!vid || !vid.textTracks) return false;

      const list = vid.textTracks;
      const syncer = new LiveWebOsCueSyncer();
      syncer.loadExternal(rawCues);
      liveSyncerRef.current = syncer;

      let immediateMatched = false;
      const boundTracks: Array<{ tr: TextTrack; handler: () => void }> = [];

      const bindTrack = (tr: TextTrack): boolean => {
        if (tr.kind === "metadata" || tr.kind === "chapters") return false;
        if (boundTracks.some((b) => b.tr === tr)) return true;

        // If full cues are already buffered, run full-timeline correlation immediately
        const existingCues = extractEmbeddedTrackCues(tr);
        if (existingCues.length >= 8 && !immediateMatched && !subManualOverrideRef.current) {
          const fullRes = computeSubtitleOffset(rawCues, existingCues, 360);
          if (fullRes.applied) {
            immediateMatched = true;
            setActiveSubCues(
              Math.abs(fullRes.scale - 1.0) > 0.005
                ? applyScaleToCues(rawCues, fullRes.scale)
                : rawCues
            );
            setSubDelaySec(fullRes.offsetSec);
            if (cacheKey) setCachedSyncEntry(cacheKey, fullRes.offsetSec, fullRes.scale);
            activeSubAutoSyncedRef.current = true;
            setSubAutoSyncStatus(
              Math.abs(fullRes.offsetSec) < 0.08 && Math.abs(fullRes.scale - 1.0) <= 0.005
                ? t("player.synced_in_sync")
                : t("player.synced", { offset: `${fullRes.offsetSec >= 0 ? "+" : ""}${fullRes.offsetSec.toFixed(1)}` })
            );
            return true;
          }
        }

        if (tr.mode === "disabled") {
          tr.mode = "hidden";
        }
        const handler = () => {
          if (
            subManualOverrideRef.current ||
            (targetSub && activeSubUrlRef.current !== targetSub.url) ||
            syncer.locked
          ) {
            tr.removeEventListener("cuechange", handler);
            return;
          }
          const active = tr.activeCues;
          if (!active || active.length === 0) return;
          for (let ci = 0; ci < active.length; ci++) {
            const c = active[ci] as any;
            const hit = syncer.onEmbeddedCue(Number(c.startTime), Number(c.endTime));
            if (hit) {
              if (Math.abs(hit.scale - 1.0) > 0.005) {
                setActiveSubCues(applyScaleToCues(rawCues, hit.scale));
              }
              setSubDelaySec(hit.offsetSec);
              if (cacheKey) setCachedSyncEntry(cacheKey, hit.offsetSec, hit.scale);
              activeSubAutoSyncedRef.current = true;
              setSubAutoSyncStatus(
                Math.abs(hit.offsetSec) < 0.08 && Math.abs(hit.scale - 1.0) <= 0.005
                  ? t("player.synced_in_sync")
                  : t("player.synced", { offset: `${hit.offsetSec >= 0 ? "+" : ""}${hit.offsetSec.toFixed(1)}` })
              );
              if (syncer.locked) {
                cleanupLiveSync();
              }
              break;
            }
          }
        };
        tr.addEventListener("cuechange", handler);
        boundTracks.push({ tr, handler });
        return true;
      };

      // Prioritize non-forced tracks first
      const candidates: TextTrack[] = [];
      for (let i = 0; i < list.length; i++) candidates.push(list[i]);
      candidates.sort((a, b) => {
        const aForced = /forced|signs|songs/i.test(a.label || "") ? 1 : 0;
        const bForced = /forced|signs|songs/i.test(b.label || "") ? 1 : 0;
        return aForced - bForced;
      });
      for (let i = 0; i < candidates.length; i++) {
        bindTrack(candidates[i]);
        if (immediateMatched) {
          cleanupLiveSync();
          return true;
        }
      }

      const onAddTrack = (ev: Event) => {
        const tr = (ev as TrackEvent).track;
        if (tr) {
          if (bindTrack(tr) && !immediateMatched && !subManualOverrideRef.current) {
            setSubAutoSyncStatus(t("player.syncing"));
          }
          if (immediateMatched) cleanupLiveSync();
        }
      };
      if (typeof list.addEventListener === "function") {
        list.addEventListener("addtrack", onAddTrack);
      }

      liveTrackCleanupRef.current = () => {
        if (typeof list.removeEventListener === "function") {
          list.removeEventListener("addtrack", onAddTrack);
        }
        for (let i = 0; i < boundTracks.length; i++) {
          boundTracks[i].tr.removeEventListener("cuechange", boundTracks[i].handler);
        }
      };
      return boundTracks.length > 0;
    },
    [activeProfile, cleanupLiveSync, t]
  );

  const runAutoSyncAgainstRef = useCallback(
    async (
      rawCues: SubtitleCue[],
      targetSub: AddonSubtitle | null,
      allSubs: AddonSubtitle[],
      sessOverride?: PlaybackSession | null
    ): Promise<boolean> => {
      if (!activeProfile || activeProfile.settings.autoSyncSubs === false) return false;
      if (subManualOverrideRef.current) return false;
      if (rawCues.length < 8) return false;

      const curSess = sessOverride || sessionRef.current;
      const effSub = targetSub || activeSubRef.current;
      const cacheKey = buildSyncCacheKey(curSess, effSub?.url);
      if (cacheKey) {
        const cached = getCachedSyncEntry(cacheKey);
        if (cached !== null) {
          setActiveSubCues(
            Math.abs(cached.scale - 1.0) > 0.005
              ? applyScaleToCues(rawCues, cached.scale)
              : rawCues
          );
          setSubDelaySec(cached.offsetSec);
          activeSubAutoSyncedRef.current = true;
          setSubAutoSyncStatus(
            Math.abs(cached.offsetSec) < 0.08 && Math.abs(cached.scale - 1.0) <= 0.005
              ? t("player.synced_in_sync")
              : t("player.synced_cached", { offset: `${cached.offsetSec >= 0 ? "+" : ""}${cached.offsetSec.toFixed(1)}` })
          );
          return true;
        }
      }

      // If target subtitle itself is an exact hash match, avoid shifting against weaker refs
      if (effSub?.matchType?.toLowerCase() === "h") {
        const hasLive = attachEmbeddedCueSync(rawCues, effSub, cacheKey);
        if (!activeSubAutoSyncedRef.current) {
          setSubAutoSyncStatus(hasLive ? t("player.syncing") : t("player.synced_hash"));
        }
        return true;
      }

      const curRelease = curSess?.streams[curSess.currentIdx]?.release || "";
      const refSub = pickBestReferenceSubtitle(allSubs, effSub?.url || "", {
        releaseText: curRelease,
        videoId: curSess?.videoId,
      });

      setSubAutoSyncStatus(t("player.syncing"));
      try {
        let refCues: SubtitleCue[] = [];
        if (refSub && (!effSub || refSub.url !== effSub.url)) {
          const { url: refRaw, sencHint: refHint } = rawSubtitleUrl(refSub.url);
          const refRes = refRaw !== refSub.url
            ? await nativeFetchBytes(refRaw, { timeoutMs: 8000, unpackSubtitle: true }).catch(() =>
                nativeFetchBytes(refSub.url, { timeoutMs: 8000, unpackSubtitle: true })
              )
            : await nativeFetchBytes(refSub.url, { timeoutMs: 8000, unpackSubtitle: true });
          if (refRes.status >= 200 && refRes.status < 300) {
            refCues = parseSubtitleText(decodeSubtitleBytes(refRes.bytes, refSub.lang, refHint));
          }
        }
        // Fallback: correlate against any loaded embedded video.textTracks cues
        if (refCues.length < 8 && videoRef.current?.textTracks) {
          for (let i = 0; i < videoRef.current.textTracks.length; i++) {
            const c = extractEmbeddedTrackCues(videoRef.current.textTracks[i]);
            if (c.length >= 8) {
              refCues = c;
              break;
            }
          }
        }
        if (subManualOverrideRef.current) return false;
        if (refCues.length >= 8) {
          const res = computeSubtitleOffset(rawCues, refCues, 360);
          if (res.applied && !subManualOverrideRef.current) {
            cleanupLiveSync();
            setActiveSubCues(
              Math.abs(res.scale - 1.0) > 0.005
                ? applyScaleToCues(rawCues, res.scale)
                : rawCues
            );
            setSubDelaySec(res.offsetSec);
            if (cacheKey) setCachedSyncEntry(cacheKey, res.offsetSec, res.scale);
            activeSubAutoSyncedRef.current = true;
            setSubAutoSyncStatus(
              t("player.synced", { offset: `${res.offsetSec >= 0 ? "+" : ""}${res.offsetSec.toFixed(1)}` })
            );
            return true;
          }
          // Reference matched strongly at ~0s delay
          if (res.confidence >= 0.48 && !subManualOverrideRef.current) {
            cleanupLiveSync();
            setActiveSubCues(rawCues);
            setSubDelaySec(0);
            if (cacheKey) setCachedSyncEntry(cacheKey, 0, 1.0);
            activeSubAutoSyncedRef.current = true;
            setSubAutoSyncStatus(t("player.synced_in_sync"));
            return true;
          }
        }
        // Tier 1C: Multi-reference original-language consensus (e.g., Slow Horses Korean subs with no embedded track)
        const origLang = curSess ? inferOriginalLanguage(curSess.item as any) : "en";
        const consensusCands = pickConsensusReferenceCandidates(
          allSubs,
          effSub?.url || "",
          origLang ?? undefined,
          { releaseText: curRelease, videoId: curSess?.videoId }
        );
        if (consensusCands.length > 0 && !subManualOverrideRef.current) {
          const fetchedLists = await Promise.all(
            consensusCands.map(async (cSub) => {
              try {
                const { url: cRaw, sencHint: cHint } = rawSubtitleUrl(cSub.url);
                const r = cRaw !== cSub.url
                  ? await nativeFetchBytes(cRaw, { timeoutMs: 4500, unpackSubtitle: true }).catch(() =>
                      nativeFetchBytes(cSub.url, { timeoutMs: 4500, unpackSubtitle: true })
                    )
                  : await nativeFetchBytes(cSub.url, { timeoutMs: 4500, unpackSubtitle: true });
                return r.status >= 200 && r.status < 300
                  ? parseSubtitleText(decodeSubtitleBytes(r.bytes, cSub.lang, cHint))
                  : [];
              } catch {
                return [] as SubtitleCue[];
              }
            })
          );
          const resolved = resolveConsensusReferenceCues(fetchedLists);
          if (resolved && !subManualOverrideRef.current) {
            const minConf = resolved.consensus ? 0.45 : 0.52;
            const cRes = computeSubtitleOffset(rawCues, resolved.cues, 360);
            if (cRes.applied && cRes.confidence >= minConf) {
              cleanupLiveSync();
              setActiveSubCues(
                Math.abs(cRes.scale - 1.0) > 0.005
                  ? applyScaleToCues(rawCues, cRes.scale)
                  : rawCues
              );
              setSubDelaySec(cRes.offsetSec);
              if (cacheKey) setCachedSyncEntry(cacheKey, cRes.offsetSec, cRes.scale);
              activeSubAutoSyncedRef.current = true;
              setSubAutoSyncStatus(
                t("player.synced", { offset: `${cRes.offsetSec >= 0 ? "+" : ""}${cRes.offsetSec.toFixed(1)}` })
              );
              return true;
            }
            if (cRes.confidence >= minConf) {
              cleanupLiveSync();
              setActiveSubCues(rawCues);
              setSubDelaySec(0);
              if (cacheKey) setCachedSyncEntry(cacheKey, 0, 1.0);
              activeSubAutoSyncedRef.current = true;
              setSubAutoSyncStatus(t("player.synced_in_sync"));
              return true;
            }
          }
        }

        // Fall back to live embedded track cuechange + Tier 2 Audio-VAD speech sync
        const attached = attachEmbeddedCueSync(rawCues, effSub, cacheKey);
        const vadStarted = startAudioVadSync(rawCues, effSub, cacheKey);
        if (!activeSubAutoSyncedRef.current) {
          setSubAutoSyncStatus(
            vadStarted
              ? t("player.syncing_audio")
              : attached
              ? t("player.syncing")
              : t("player.sync_no_ref")
          );
        }
        return attached || vadStarted;
      } catch {
        const attached = attachEmbeddedCueSync(rawCues, effSub, cacheKey);
        const vadStarted = startAudioVadSync(rawCues, effSub, cacheKey);
        if (!activeSubAutoSyncedRef.current) {
          setSubAutoSyncStatus(
            vadStarted
              ? t("player.syncing_audio")
              : attached
              ? t("player.syncing")
              : t("player.sync_no_ref")
          );
        }
        return attached || vadStarted;
      }
    },
    [activeProfile, attachEmbeddedCueSync, buildSyncCacheKey, cleanupLiveSync, startAudioVadSync, t]
  );

  const loadAddonSubtitle = useCallback(
    async (
      sub: AddonSubtitle,
      allSubs?: AddonSubtitle[],
      persistLang = true,
      sessOverride?: PlaybackSession | null
    ) => {
      try {
        cleanupLiveSync();
        setSubAutoSyncStatus(t("player.loading_sub"));
        const pool = allSubs || addonSubtitles;
        const curSess = sessOverride || sessionRef.current;
        const cacheKey = buildSyncCacheKey(curSess, sub.url);
        const cached = cacheKey ? getCachedSyncEntry(cacheKey) : null;
        const isHashTarget = sub.matchType?.toLowerCase() === "h";
        const shouldPreSync =
          activeProfile?.settings.autoSyncSubs !== false &&
          cached === null &&
          !isHashTarget &&
          !activeSubAutoSyncedRef.current &&
          pool.length > 0;
        const refSub = shouldPreSync
          ? pickBestReferenceSubtitle(pool, sub.url, {
              releaseText: curSess?.streams[curSess.currentIdx]?.release || "",
              videoId: curSess?.videoId,
            })
          : undefined;

        const { url: rawUrl, sencHint } = rawSubtitleUrl(sub.url);
        const fetchTarget = rawUrl !== sub.url
          ? nativeFetchBytes(rawUrl, { timeoutMs: 8000, unpackSubtitle: true }).catch(() =>
              nativeFetchBytes(sub.url, { timeoutMs: 8000, unpackSubtitle: true })
            )
          : nativeFetchBytes(sub.url, { timeoutMs: 8000, unpackSubtitle: true });
        const fetchRef =
          refSub && refSub.url !== sub.url
            ? (() => {
                const { url: refRaw, sencHint: refHint } = rawSubtitleUrl(refSub.url);
                const p = refRaw !== refSub.url
                  ? nativeFetchBytes(refRaw, { timeoutMs: 4000, unpackSubtitle: true }).catch(() =>
                      nativeFetchBytes(refSub.url, { timeoutMs: 4000, unpackSubtitle: true })
                    )
                  : nativeFetchBytes(refSub.url, { timeoutMs: 4000, unpackSubtitle: true });
                return p
                  .then((r) =>
                    r.status >= 200 && r.status < 300
                      ? parseSubtitleText(decodeSubtitleBytes(r.bytes, refSub.lang, refHint))
                      : []
                  )
                  .catch(() => [] as SubtitleCue[]);
              })()
            : Promise.resolve([] as SubtitleCue[]);

        const [res, prefetchedRefCues] = await Promise.all([fetchTarget, fetchRef]);
        if (res.status < 200 || res.status >= 300) {
          return false;
        }
        const text = decodeSubtitleBytes(res.bytes, sub.lang, sencHint);
        if (!validateTargetScript(text, sub.lang)) {
          return false;
        }
        const rawCues = parseSubtitleText(text);
        if (rawCues.length === 0) {
          return false;
        }

        subManualOverrideRef.current = false;
        activeSubUrlRef.current = sub.url;
        activeSubRef.current = sub;
        activeSubRawCuesRef.current = rawCues;

        let finalCues = rawCues;
        let preSynced = false;

        if (cached !== null) {
          if (Math.abs(cached.scale - 1.0) > 0.005) {
            finalCues = applyScaleToCues(rawCues, cached.scale);
          }
          setSubDelaySec(cached.offsetSec);
          setSubAutoSyncStatus(
            Math.abs(cached.offsetSec) < 0.08 && Math.abs(cached.scale - 1.0) <= 0.005
              ? t("player.synced_in_sync")
              : t("player.synced_cached", { offset: `${cached.offsetSec >= 0 ? "+" : ""}${cached.offsetSec.toFixed(1)}` })
          );
          preSynced = true;
          activeSubAutoSyncedRef.current = true;
        } else if (prefetchedRefCues.length >= 8 && activeProfile?.settings.autoSyncSubs !== false) {
          const syncRes = computeSubtitleOffset(rawCues, prefetchedRefCues, 360);
          if (syncRes.applied) {
            if (Math.abs(syncRes.scale - 1.0) > 0.005) {
              finalCues = applyScaleToCues(rawCues, syncRes.scale);
            }
            setSubDelaySec(syncRes.offsetSec);
            if (cacheKey) setCachedSyncEntry(cacheKey, syncRes.offsetSec, syncRes.scale);
            setSubAutoSyncStatus(
              t("player.synced", { offset: `${syncRes.offsetSec >= 0 ? "+" : ""}${syncRes.offsetSec.toFixed(1)}` })
            );
            preSynced = true;
            activeSubAutoSyncedRef.current = true;
          } else if (syncRes.confidence >= 0.48) {
            setSubDelaySec(0);
            if (cacheKey) setCachedSyncEntry(cacheKey, 0, 1.0);
            setSubAutoSyncStatus(t("player.synced_in_sync"));
            preSynced = true;
            activeSubAutoSyncedRef.current = true;
          }
        }

        setActiveSubCues(finalCues);
        setActiveSubLang(sub.lang);
        setActiveSubLabel(sub.label || sub.addonName);
        setActiveSubSource("addon");
        if (!preSynced) setSubDelaySec(0);
        if (videoRef.current?.textTracks) {
          for (let i = 0; i < videoRef.current.textTracks.length; i++) {
            if (videoRef.current.textTracks[i].mode === "showing") {
              videoRef.current.textTracks[i].mode = "hidden";
            }
          }
        }
        refreshEmbeddedTracks();

        if (persistLang && activeProfile && curSess) {
          setTitleSubLang(activeProfile.id, canonicalTitleKey(curSess.item.id, curSess.videoId), sub.lang);
        }

        if (!preSynced && activeProfile?.settings.autoSyncSubs !== false) {
          if (isHashTarget) {
            const hasLive = attachEmbeddedCueSync(rawCues, sub, cacheKey);
            if (!activeSubAutoSyncedRef.current) {
              setSubAutoSyncStatus(hasLive ? t("player.syncing") : t("player.synced_hash"));
            }
          } else {
            void runAutoSyncAgainstRef(rawCues, sub, pool, curSess);
          }
        } else if (!preSynced) {
          setSubAutoSyncStatus("");
        }
        return true;
      } catch {
        return false;
      }
    },
    [activeProfile, addonSubtitles, attachEmbeddedCueSync, buildSyncCacheKey, cleanupLiveSync, refreshEmbeddedTracks, runAutoSyncAgainstRef, showToast, t]
  );

  const loadBestAddonSubtitleFromCandidates = useCallback(
    async (
      candidates: AddonSubtitle[],
      allSubs: AddonSubtitle[],
      persistLang = true,
      sessOverride?: PlaybackSession | null,
      maxTries = 6
    ): Promise<AddonSubtitle | null> => {
      const limit = Math.min(candidates.length, maxTries);
      for (let i = 0; i < limit; i++) {
        const cand = candidates[i];
        const ok = await loadAddonSubtitle(cand, allSubs, persistLang, sessOverride);
        if (ok) {
          setTriedSubUrls((prev) => (prev.includes(cand.url) ? prev : [...prev, cand.url]));
          return cand;
        }
      }
      showToast(t("player.sub_dl_fail"));
      setSubAutoSyncStatus("");
      return null;
    },
    [loadAddonSubtitle, showToast, t]
  );

  const fetchSubtitlesForSession = useCallback(
    async (sess: PlaybackSession, preferredLangOverride?: string | null) => {
      if (!activeProfile) return;
      const gen = ++streamSubGenRef.current;
      const stream = sess.streams[sess.currentIdx];
      setAddonSubsLoading(true);
      try {
        const reqHeaders: Record<string, string> | undefined =
          stream?.raw?.behaviorHints?.proxyHeaders?.request;
        const osHash = stream?.url
          ? await Promise.race([
              computeOpenSubtitlesHash(stream.url, { headers: reqHeaders, timeoutMs: 2500 }).catch(() => null),
              new Promise<null>((res) => window.setTimeout(() => res(null), 2600)),
            ])
          : null;
        if (gen !== streamSubGenRef.current) return;

        if (osHash && sessionRef.current?.videoId === sess.videoId && sessionRef.current?.currentIdx === sess.currentIdx) {
          const withHash: PlaybackSession = {
            ...sessionRef.current,
            videoHash: osHash.hash,
            videoSize: osHash.size,
            streamCorsAllowed: osHash.corsAllowed,
          };
          sessionRef.current = withHash;
          setSession(withHash);
          sess = withHash;
        }

        const preferredCsv = activeProfile.settings.subLangs;
        const remembered = preferredLangOverride ?? getTitleSubLang(activeProfile.id, canonicalTitleKey(sess.item.id, sess.videoId));
        const preferredCodes =
          remembered && remembered !== "off"
            ? [remembered, ...parseLangPrefs(preferredCsv)].join(",")
            : preferredCsv;

        const subs = await fetchSubtitles(addons, sess.item.type, sess.videoId, {
          preferredLangs: preferredCodes,
          filename: stream?.raw?.behaviorHints?.filename || stream?.release,
          videoHash: osHash?.hash,
          videoSize: osHash?.size,
          inlineSubtitles: stream?.raw?.subtitles,
        });
        if (gen !== streamSubGenRef.current) return;

        setAddonSubsLoading(false);
        setAddonSubtitles(subs);
        if (remembered === "off" || subs.length === 0) return;

        // Embedded-first rule: if the stream has a non-forced embedded subtitle matching a
        // preferred/remembered language, use it and do NOT auto-download or auto-sync external subs!
        const vidEl = videoRef.current;
        if (vidEl && vidEl.textTracks && vidEl.textTracks.length > 0) {
          const prio = parseLangPrefs(preferredCodes);
          for (const prefCode of prio) {
            for (let i = 0; i < vidEl.textTracks.length; i++) {
              const tr = vidEl.textTracks[i];
              if (tr.kind === "metadata" || tr.kind === "chapters") continue;
              if (/forced|signs|songs/i.test(tr.label || "")) continue;
              const trLang = tr.language || "";
              if (trLang && normalizeSubtitleLang(trLang).code === normalizeSubtitleLang(prefCode).code) {
                for (let j = 0; j < vidEl.textTracks.length; j++) {
                  vidEl.textTracks[j].mode = j === i ? "showing" : "disabled";
                }
                setActiveSubCues([]);
                setActiveSubLang(tr.language || prefCode);
                setActiveSubLabel(tr.label || tr.language || undefined);
                setActiveSubSource("embedded");
                setSubAutoSyncStatus("");
                refreshEmbeddedTracks();
                return;
              }
            }
          }
        }

        const groups = groupSubtitlesByLanguage(subs, preferredCodes);
        const autoGroup = pickAutoSubtitleGroup({
          langGroups: groups,
          preferredLangs: preferredCodes,
          rememberedSubLang: remembered || undefined,
        });
        if (autoGroup) {
          const ranked = rankSubtitleCandidates(autoGroup.candidates, {
            releaseText: stream?.release || "",
            videoId: sess.videoId,
            titleName: sess.item.name,
          });
          if (ranked.length > 0) {
            void loadBestAddonSubtitleFromCandidates(ranked, subs, false, sess);
          }
        }
      } catch {
        if (gen === streamSubGenRef.current) setAddonSubsLoading(false);
      }
    },
    [activeProfile, addons, loadBestAddonSubtitleFromCandidates]
  );


  return {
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
    triedSubUrls,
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
  };
}
