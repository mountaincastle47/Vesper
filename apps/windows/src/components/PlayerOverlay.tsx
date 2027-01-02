import React, { useEffect, useMemo, useRef, useState } from "react";
import {
  ArrowLeft,
  Check,
  FastForward,
  FilePlus,
  Maximize2,
  Minimize2,
  Pause,
  PictureInPicture2,
  Play,
  RotateCcw,
  RotateCw,
  SlidersHorizontal,
  Sparkles,
  Subtitles,
  X,
} from "lucide-react";
import { VolumeIcon } from "./VolumeIcon";
import { VolumeHud } from "./player/VolumeHud";
import { PlayerTopBar } from "./player/PlayerTopBar";
import { VideoRtxDrawer } from "./player/VideoRtxDrawer";
import { SourcesDrawer } from "./player/SourcesDrawer";
import { SpeedPopover } from "./player/SpeedPopover";
import { AudioSubsDrawer } from "./player/AudioSubsDrawer";
import {
  clampVolume,
  formatVolumeBarLabel,
  formatVolumeHudLabel,
  getVolumeTier,
  MAX_VOLUME,
  VOLUME_HUD_DURATION_MS,
  VOLUME_STEP,
  volumeFillPercent,
} from "../services/volume";
import { parseLangPrefs } from "../services/languages";
import { useI18n } from "../services/i18n";
import { desktopApi, mpvApi } from "../services/mpv";
import {
  filterLanguageGroupsToPreferred,
  groupSubtitlesByLanguage,
  normalizeSubtitleLang,
  pickAutoSubtitleGroup,
  pickBestReferenceSubtitle,
  pickConsensusReferenceCandidates,
  rankSubtitleCandidates,
} from "../services/stremio";
import {
  createSkipPromptState,
  dismissSkipPrompt,
  findActiveSkippableMarker,
  NEXT_EP_PROMPT_DURATION_MS,
  resetSkipPromptOnSeek,
  SKIP_PROMPT_DURATION_MS,
  stepSkipPrompt,
} from "../services/timelineMarkers";
import type {
  AddonSubtitle,
  Anime4KPreset,
  AudioPreset,
  MpvTrack,
  ProfileSettings,
  RankedStream,
  TimelineMarker,
  VisualProfile,
} from "../services/types";

interface Props {
  videoId?: string;
  title: string;
  subtitle?: string;
  timePos: number;
  duration: number;
  paused: boolean;
  buffering: boolean;
  volume: number;
  muted: boolean;
  speed: number;
  onSpeedChange?: (nextSpeed: number) => void;
  activeSid?: string;
  originalLang?: string | null;
  onShowToast?: (msg: string) => void;
  tracks: MpvTrack[];
  addonSubtitles?: AddonSubtitle[];
  addonSubsLoading?: boolean;
  cacheDuration?: number;
  rememberedSubLang?: string | null;
  onRememberSubLang?: (langCode: string | null) => void;
  markers: TimelineMarker[];
  rtxVsrActive: boolean;
  rtxVsrPersisted?: boolean;
  rtxVsrReason?: string;
  notifySkipText?: string;
  notifySkipHint?: string;
  mpvSubDelay?: number;
  subAutoSyncStatus?: string;
  settings: ProfileSettings;
  streams: RankedStream[];
  currentStreamIdx: number;
  failoverBanner: string | null;
  lowerQualityOffer: number | null;
  onSwitchStream: (idx: number) => void;
  onUpdateSettings: (patch: Partial<ProfileSettings>) => void;
  onBack: () => void;
  onNextEpisode?: () => void;
  isFullscreen: boolean;
  onToggleFullscreen: () => void;
}

function fmtTime(sec: number): string {
  if (!Number.isFinite(sec) || sec < 0) return "0:00";
  const s = Math.floor(sec);
  const h = Math.floor(s / 3600);
  const m = Math.floor((s % 3600) / 60);
  const rem = s % 60;
  if (h > 0) return `${h}:${String(m).padStart(2, "0")}:${String(rem).padStart(2, "0")}`;
  return `${m}:${String(rem).padStart(2, "0")}`;
}

export const PlayerOverlay: React.FC<Props> = ({
  videoId = "",
  title,
  subtitle,
  timePos,
  duration,
  paused,
  buffering,
  volume,
  muted,
  speed,
  onSpeedChange,
  activeSid = "no",
  originalLang = null,
  onShowToast,
  tracks,
  addonSubtitles = [],
  addonSubsLoading = false,
  cacheDuration = 0,
  rememberedSubLang = null,
  onRememberSubLang,
  markers,
  rtxVsrActive,
  rtxVsrPersisted = false,
  rtxVsrReason = "",
  notifySkipText = "",
  notifySkipHint = "",
  mpvSubDelay = 0,
  subAutoSyncStatus = "",
  settings,
  streams,
  currentStreamIdx,
  failoverBanner,
  lowerQualityOffer,
  onSwitchStream,
  onUpdateSettings,
  onBack,
  onNextEpisode,
  isFullscreen,
  onToggleFullscreen,
}) => {
  const { t } = useI18n();
  const [hudVisible, setHudVisible] = useState(true);
  const [drawer, setDrawer] = useState<"none" | "audio" | "video" | "sources">("none");
  const [speedMenuOpen, setSpeedMenuOpen] = useState(false);
  const [aspectMode, setAspectMode] = useState<"fit" | "fill" | "stretch">("fit");
  const [hoverTime, setHoverTime] = useState<{ x: number; sec: number; marker?: string } | null>(null);
  const [scrubbing, setScrubbing] = useState(false);
  const pointerOverControlsRef = useRef(false);
  const clickTimerRef = useRef<number | undefined>(undefined);
  const timelineRef = useRef<HTMLDivElement | null>(null);
  const [subDelay, setSubDelay] = useState(0);
  const [editingDelay, setEditingDelay] = useState(false);
  const [delayDraft, setDelayDraft] = useState("");
  useEffect(() => {
    if (!editingDelay) {
      setSubDelay(Number(mpvSubDelay.toFixed(2)));
    }
  }, [mpvSubDelay, editingDelay]);
  const applyManualDelay = (valSec: number) => {
    const clamped = Math.max(-360, Math.min(360, Math.round(valSec * 100) / 100));
    setSubDelay(clamped);
    mpvApi.command(["script-message-to", "sub_autosync", "set-manual", String(clamped)]);
  };
  const resetDelay = () => {
    setEditingDelay(false);
    setSubDelay(0);
    mpvApi.command(["script-message-to", "sub_autosync", "reset"]);
  };
  const [activeAddonSubUrl, setActiveAddonSubUrl] = useState<string | null>(null);
  const [activeSubLangCode, setActiveSubLangCode] = useState<string | null>(null);
  const [subPickerStatus, setSubPickerStatus] = useState<string>("");
  const [subPickerBusy, setSubPickerBusy] = useState(false);
  const [subLangQuery, setSubLangQuery] = useState("");
  const [showSubFiles, setShowSubFiles] = useState(false);
  const [triedSubUrls, setTriedSubUrls] = useState<string[]>([]);
  const [addonSubError, setAddonSubError] = useState("");
  const [preloadEnabled, setPreloadEnabled] = useState(false);
  const autoAppliedSubRef = useRef(false);
  const subPos = settings.subPos ?? 92;
  const subScale = settings.subScale ?? 1.0;
  const subColor = settings.subColor ?? "#FFFFFF";
  const setSubtitlePos = (val: number) => {
    const clamped = Math.max(0, Math.min(100, Math.round(val)));
    onUpdateSettings({ subPos: clamped });
    mpvApi.setProperty("sub-pos", String(clamped));
  };
  const [now, setNow] = useState(() => new Date());
  const hideTimer = useRef<number | undefined>(undefined);
  const volumeHudTimerRef = useRef<number | undefined>(undefined);
  const [volumeHud, setVolumeHud] = useState<{ volume: number; muted: boolean; visible: boolean }>({
    volume: 100,
    muted: false,
    visible: false,
  });
  const lastThumbRef = useRef(0);

  const showVolumeHud = (nextVol: number, nextMuted: boolean) => {
    setVolumeHud({
      volume: clampVolume(nextVol, MAX_VOLUME),
      muted: nextMuted,
      visible: true,
    });
    if (volumeHudTimerRef.current) window.clearTimeout(volumeHudTimerRef.current);
    volumeHudTimerRef.current = window.setTimeout(() => {
      setVolumeHud((prev) => ({ ...prev, visible: false }));
    }, VOLUME_HUD_DURATION_MS);
  };

  useEffect(() => {
    return () => {
      if (volumeHudTimerRef.current) window.clearTimeout(volumeHudTimerRef.current);
    };
  }, []);

  const changeVolumeBy = (delta: number) => {
    const next = clampVolume(volume + delta, MAX_VOLUME);
    if (muted && delta > 0) {
      mpvApi.setProperty("mute", "no");
      mpvApi.setProperty("volume", String(next));
      showVolumeHud(next, false);
    } else {
      mpvApi.setProperty("volume", String(next));
      showVolumeHud(next, next === 0 ? true : muted);
    }
  };

  const toggleMuteWithHud = () => {
    const nextMuted = !muted;
    mpvApi.command(["cycle", "mute"]);
    showVolumeHud(volume, nextMuted);
  };

  const langGroups = useMemo(
    () => groupSubtitlesByLanguage(addonSubtitles, settings.subLangs),
    [addonSubtitles, settings.subLangs]
  );

  const preferredLangGroups = useMemo(
    () => filterLanguageGroupsToPreferred(langGroups, settings.subLangs, activeSubLangCode),
    [langGroups, settings.subLangs, activeSubLangCode]
  );

  const filteredLangGroups = useMemo(() => {
    const q = subLangQuery.trim().toLowerCase();
    if (!q) return preferredLangGroups;
    return langGroups.filter(
      (g) => g.name.toLowerCase().includes(q) || g.code.toLowerCase().includes(q)
    );
  }, [langGroups, preferredLangGroups, subLangQuery]);

  const activeStream = streams[currentStreamIdx];
  const streamReleaseText = activeStream
    ? `${activeStream.release || ""} ${activeStream.raw?.behaviorHints?.filename || ""}`.trim()
    : title;

  const pickBestForLanguage = async (
    group: ReturnType<typeof groupSubtitlesByLanguage>[number],
    skipUrls: string[] = [],
    persistRemember = true
  ) => {
    setAddonSubError("");
    setSubPickerBusy(true);
    setActiveSubLangCode(group.code);
    setSubPickerStatus(`Verifying best ${group.name} subtitle…`);
    try {
      const fpsStr = await Promise.race([
        mpvApi.getProperty("container-fps").catch(() => null),
        new Promise<null>((res) => window.setTimeout(() => res(null), 250)),
      ]);
      const videoFps = fpsStr ? parseFloat(fpsStr) : undefined;
      const ranked = rankSubtitleCandidates(group.candidates, {
        releaseText: streamReleaseText,
        videoId,
        titleName: title,
        videoFps: Number.isFinite(videoFps) ? videoFps : undefined,
      }).filter((c) => !skipUrls.includes(c.url));

      const pool = ranked.length > 0 ? ranked : rankSubtitleCandidates(group.candidates, {
        releaseText: streamReleaseText,
        videoId,
        titleName: title,
        videoFps: Number.isFinite(videoFps) ? videoFps : undefined,
      });

      const failedUrls: string[] = [];
      for (const candidate of pool.slice(0, 6)) {
        try {
          // Only pre-sync against an exact Tier 1A/1B reference (hash/Stream/exact release); never a single unverified addon file!
          const refSub = pickBestReferenceSubtitle(addonSubtitles, candidate.url, {
            releaseText: streamReleaseText,
            videoId,
            videoFps: Number.isFinite(videoFps) ? videoFps : undefined,
          });
          const isHashMatched = candidate.matchType?.toLowerCase() === "h";
          const verified = await desktopApi.fetchAndVerifySubtitle(
            candidate.url,
            duration > 0 ? duration : undefined,
            Number.isFinite(videoFps) ? videoFps : undefined,
            candidate.fpsMilli,
            isHashMatched ? undefined : refSub?.url,
            group.code
          );
          // Remove previously added external tracks so we never stack duplicates (--sid=9, --sid=10...)
          const prevExternal = tracks.filter((t) => t.type === "sub" && t.external);
          for (const ext of prevExternal) {
            await mpvApi.command(["sub-remove", String(ext.id)]).catch(() => {});
          }
          await mpvApi.setProperty("sub-delay", "0");
          setSubDelay(0);
          await mpvApi.command(["script-message", "user-sub-override", "external"]).catch(() => {});
          await mpvApi.command([
            "sub-add",
            verified.path,
            "select",
            `${group.name} (${candidate.addonName})`,
            group.code,
          ]);
          if (isHashMatched || Boolean(verified.resync_note)) {
            await mpvApi.command(["script-message-to", "sub_autosync", "mark-presynced"]).catch(() => {});
          }
          setActiveAddonSubUrl(candidate.url);
          if (persistRemember) onRememberSubLang?.(group.code);
          const nextTried = [...skipUrls, ...failedUrls, candidate.url];
          setTriedSubUrls(nextTried);
          const syncTag = verified.resync_note ? ` · ${verified.resync_note}` : "";
          setSubPickerStatus(
            `${group.name} · Verified (${candidate.addonName} · ${verified.cue_count} cues)${syncTag}`
          );
          setSubPickerBusy(false);
          return { candidate, idx: pool.indexOf(candidate) + 1, total: pool.length };
        } catch {
          failedUrls.push(candidate.url);
        }
      }
      setAddonSubError(`No working ${group.name} subtitle passed verification`);
      setSubPickerStatus("");
    } catch (err: any) {
      setAddonSubError(err?.message || "Failed to verify subtitle");
      setSubPickerStatus("");
    } finally {
      setSubPickerBusy(false);
    }
  };

  useEffect(() => {
    setActiveAddonSubUrl(null);
    setActiveSubLangCode(null);
    setSubPickerStatus("");
    setAddonSubError("");
    setSubDelay(0);
    setEditingDelay(false);
    setTriedSubUrls([]);
    setShowSubFiles(false);
    setPreloadEnabled(false);
    autoAppliedSubRef.current = false;
  }, [videoId, currentStreamIdx, title]);

  // Auto-apply remembered per-title subtitle language or Settings priority order (embedded-first!)
  useEffect(() => {
    if (autoAppliedSubRef.current || subPickerBusy) return;
    if (rememberedSubLang === "off") {
      autoAppliedSubRef.current = true;
      mpvApi.command(["script-message", "user-sub-override", "no"]).catch(() => {});
      mpvApi.setProperty("sid", "no");
      return;
    }

    const priority: string[] = [];
    if (rememberedSubLang) {
      const remCode = normalizeSubtitleLang(rememberedSubLang).code;
      if (remCode && remCode !== "und") priority.push(remCode);
    }
    for (const code of parseLangPrefs(settings.subLangs || "eng,en")) {
      if (code && code !== "und" && !priority.includes(code)) priority.push(code);
    }

    // Embedded-first: if a non-forced embedded subtitle matches a target priority language,
    // use it immediately and do NOT auto-download external subs or trigger auto-sync!
    const embeddedSubs = tracks.filter(
      (t) => t.type === "sub" && !t.external && !(t.title && /forced|signs|songs/i.test(t.title))
    );
    for (const prefCode of priority) {
      const embMatch = embeddedSubs.find(
        (t) => t.lang && normalizeSubtitleLang(t.lang).code === prefCode
      );
      if (embMatch) {
        autoAppliedSubRef.current = true;
        setActiveAddonSubUrl(null);
        setActiveSubLangCode(null);
        setSubPickerStatus("");
        mpvApi.command(["script-message", "user-sub-override", String(embMatch.id)]).catch(() => {});
        mpvApi.setProperty("sid", String(embMatch.id));
        return;
      }
      // If addon subtitles are loaded and match this higher-priority language, load them
      if (addonSubtitles.length > 0) {
        const grp = langGroups.find((g) => g.code === prefCode);
        if (grp) {
          autoAppliedSubRef.current = true;
          void pickBestForLanguage(grp, [], false);
          return;
        }
      }
    }

    if (addonSubtitles.length === 0) return;
    const selEmb = rememberedSubLang
      ? null
      : tracks.find((t) => t.type === "sub" && !t.external && String(t.id) === activeSid);
    const grp = pickAutoSubtitleGroup({
      langGroups,
      preferredLangs: settings.subLangs,
      rememberedSubLang,
      activeEmbeddedLang: selEmb?.lang ?? null,
    });
    autoAppliedSubRef.current = true;
    if (grp) {
      void pickBestForLanguage(grp, [], false);
    }
  }, [videoId, rememberedSubLang, addonSubtitles.length, langGroups, settings.subLangs, tracks, activeSid, subPickerBusy]);

  useEffect(() => {
    return () => {
      mpvApi.command(["script-message-to", "thumbfast", "clear"]);
    };
  }, []);

  // Exact minute-boundary live system clock
  useEffect(() => {
    let timer: number | undefined;
    const scheduleNext = () => {
      const msToNextMin = 60_000 - (Date.now() % 60_000) + 50;
      timer = window.setTimeout(() => {
        setNow(new Date());
        scheduleNext();
      }, msToNextMin);
    };
    setNow(new Date());
    scheduleNext();
    return () => {
      if (timer) window.clearTimeout(timer);
    };
  }, []);

  const bumpHud = () => {
    setHudVisible(true);
    if (hideTimer.current) window.clearTimeout(hideTimer.current);
    if (drawer === "none" && !speedMenuOpen && !pointerOverControlsRef.current && !scrubbing) {
      hideTimer.current = window.setTimeout(() => {
        if (!pointerOverControlsRef.current && !scrubbing) {
          setHudVisible(false);
        }
      }, 3200);
    }
  };

  useEffect(() => {
    bumpHud();
    return () => {
      if (hideTimer.current) window.clearTimeout(hideTimer.current);
      if (clickTimerRef.current) window.clearTimeout(clickTimerRef.current);
    };
  }, [drawer, speedMenuOpen, scrubbing]);

  // Dynamically lift subtitles above the bottom HUD when controls are visible
  useEffect(() => {
    const targetPos = hudVisible && subPos > 78 ? 78 : subPos;
    mpvApi.setProperty("sub-pos", String(targetPos)).catch(() => {});
  }, [hudVisible, subPos]);

  const cycleAspectMode = () => {
    const next = aspectMode === "fit" ? "fill" : aspectMode === "fill" ? "stretch" : "fit";
    setAspectMode(next);
    if (next === "fit") {
      mpvApi.setProperty("panscan", "0");
      mpvApi.setProperty("keepaspect", "yes");
      onShowToast?.(t("player.aspect_fit"));
    } else if (next === "fill") {
      mpvApi.setProperty("keepaspect", "yes");
      mpvApi.setProperty("panscan", "1");
      onShowToast?.(t("player.aspect_fill"));
    } else {
      mpvApi.setProperty("panscan", "0");
      mpvApi.setProperty("keepaspect", "no");
      onShowToast?.(t("player.aspect_stretch"));
    }
  };

  // Auto-hide mouse cursor (both WebView2 and Win32 window cursor) when HUD hides during playback
  const shouldHideCursor = !hudVisible && !paused && drawer === "none" && !speedMenuOpen && !scrubbing;
  useEffect(() => {
    document.documentElement.classList.toggle("cursor-hidden", shouldHideCursor);
    void desktopApi.setCursorVisible(!shouldHideCursor);
  }, [shouldHideCursor]);
  useEffect(() => {
    return () => {
      document.documentElement.classList.remove("cursor-hidden");
      void desktopApi.setCursorVisible(true);
    };
  }, []);

  const activeSkip = useMemo(
    () => findActiveSkippableMarker(markers, timePos * 1000),
    [markers, timePos]
  );

  const skipPromptStateRef = useRef(createSkipPromptState());
  const prevTimePosRef = useRef(timePos);
  const [showActiveSkipPill, setShowActiveSkipPill] = useState(false);
  const [showNextEpPill, setShowNextEpPill] = useState(false);

  const activeSkipKey = activeSkip ? `${activeSkip.type}:${activeSkip.timeMs}` : null;
  const nextEpCandidate =
    !activeSkip && !notifySkipText && Boolean(onNextEpisode) && duration > 60 && duration - timePos < 45;
  const nextEpKey = nextEpCandidate ? `next_ep:${videoId || title}` : null;

  useEffect(() => {
    resetSkipPromptOnSeek(skipPromptStateRef.current);
    setShowActiveSkipPill(false);
    setShowNextEpPill(false);
    prevTimePosRef.current = timePos;
  }, [videoId, title]);

  useEffect(() => {
    if (Math.abs(timePos - prevTimePosRef.current) > 2.5) {
      resetSkipPromptOnSeek(skipPromptStateRef.current);
    }
    prevTimePosRef.current = timePos;
  }, [timePos]);

  useEffect(() => {
    const state = skipPromptStateRef.current;
    const targetKey = activeSkipKey || nextEpKey;
    const targetDuration = activeSkipKey ? SKIP_PROMPT_DURATION_MS : NEXT_EP_PROMPT_DURATION_MS;
    const targetKind = activeSkipKey ? "skip" : nextEpKey ? "next_ep" : "none";

    const update = () => {
      const visible = stepSkipPrompt(state, targetKey, !paused, Date.now(), targetDuration);
      setShowActiveSkipPill(targetKind === "skip" && visible);
      setShowNextEpPill(targetKind === "next_ep" && visible);
      if (targetKind === "skip" && !visible && activeSkipKey && state.dismissedKeys.has(activeSkipKey)) {
        mpvApi.command(["script-message", "dismiss-skip-overlay"]).catch(() => {});
      }
    };

    update();
    if (!targetKey || state.dismissedKeys.has(targetKey)) return;
    const id = window.setInterval(update, 250);
    return () => window.clearInterval(id);
  }, [activeSkipKey, nextEpKey, paused]);

  const handleDismissSkipPrompt = () => {
    const key = activeSkipKey || nextEpKey;
    if (key) dismissSkipPrompt(skipPromptStateRef.current, key);
    setShowActiveSkipPill(false);
    setShowNextEpPill(false);
    if (notifySkipText || activeSkipKey) {
      mpvApi.command(["script-message", "dismiss-skip-overlay"]).catch(() => {});
    }
  };

  const rtxUi = useMemo(() => {
    if (rtxVsrActive) {
      return {
        cls: "rtx-on",
        label: "RTX VSR ON",
        detail: rtxVsrReason ? `Active (${rtxVsrReason})` : "Active — upscaling stream",
      };
    }
    if (rtxVsrPersisted) {
      const r = rtxVsrReason || "";
      if (/Native|Scale ~1\.0x/i.test(r)) {
        return {
          cls: "rtx-standby",
          label: "RTX VSR N/A (≥ Display)",
          detail: `Upscaling not needed — stream resolution meets or exceeds your display (${r}).`,
        };
      }
      if (/Dolby Vision/i.test(r)) {
        return {
          cls: "rtx-standby",
          label: "RTX VSR N/A (Dolby Vision)",
          detail: "Bypassed to preserve Dolby Vision colors.",
        };
      }
      if (/Anime4K/i.test(r)) {
        return {
          cls: "rtx-standby",
          label: "RTX VSR N/A (Anime4K)",
          detail: "Yielding to active Anime4K shaders.",
        };
      }
      if (/gpu-api/i.test(r)) {
        return {
          cls: "rtx-standby",
          label: "RTX VSR N/A (Non-D3D11)",
          detail: `Requires D3D11 GPU API (${r}).`,
        };
      }
      return {
        cls: "rtx-standby",
        label: "RTX VSR Standby",
        detail: r || "Enabled — waiting for eligible lower-resolution stream.",
      };
    }
    return {
      cls: "",
      label: "RTX VSR OFF",
      detail: "Click or press Shift+R to enable NVIDIA RTX Video Super Resolution.",
    };
  }, [rtxVsrActive, rtxVsrPersisted, rtxVsrReason]);

  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      const tag = (e.target as HTMLElement | null)?.tagName;
      const key = e.key.toLowerCase();
      if (
        (tag === "INPUT" || tag === "TEXTAREA" || tag === "SELECT") &&
        e.code !== "Escape" &&
        e.key !== "Escape" &&
        e.code !== "Tab" &&
        e.key !== "Tab"
      ) {
        return;
      }
      if (e.ctrlKey || e.metaKey) return;
      if (e.altKey && (e.code === "Enter" || e.key === "Enter")) {
        e.preventDefault();
        onToggleFullscreen();
        return;
      }
      // Volume & Mute update the centered Volume HUD without waking the full player controls
      if (!e.shiftKey && (e.code === "ArrowUp" || e.key === "ArrowUp")) {
        e.preventDefault();
        changeVolumeBy(VOLUME_STEP);
        return;
      }
      if (!e.shiftKey && (e.code === "ArrowDown" || e.key === "ArrowDown")) {
        e.preventDefault();
        changeVolumeBy(-VOLUME_STEP);
        return;
      }
      if (e.code === "KeyM" || key === "m") {
        if (e.repeat) {
          e.preventDefault();
          return;
        }
        e.preventDefault();
        toggleMuteWithHud();
        return;
      }
      bumpHud();
      if (e.repeat && (e.code === "Tab" || e.key === "Tab" || e.code === "Enter" || e.key === "Enter" || e.code === "Space" || e.key === " " || e.code === "KeyF" || key === "f" || e.code === "Escape" || key === "Escape")) {
        e.preventDefault();
        return;
      }
      if (e.code === "Space" || e.key === " " || e.code === "KeyK" || key === "k") {
        e.preventDefault();
        mpvApi.command(["cycle", "pause"]);
      } else if (e.code === "ArrowLeft" || e.key === "ArrowLeft" || e.code === "KeyJ" || key === "j") {
        mpvApi.command(["seek", e.shiftKey ? "-30" : "-10", "relative"]);
      } else if (e.code === "ArrowRight" || e.key === "ArrowRight" || e.code === "KeyL" || key === "l") {
        mpvApi.command(["seek", e.shiftKey ? "30" : "10", "relative"]);
      } else if (e.shiftKey && (e.code === "ArrowUp" || e.key === "ArrowUp")) {
        e.preventDefault();
        setSubtitlePos(subPos - 2);
      } else if (e.shiftKey && (e.code === "ArrowDown" || e.key === "ArrowDown")) {
        e.preventDefault();
        setSubtitlePos(subPos + 2);
      } else if (e.code === "KeyF" || key === "f" || e.key === "F11") {
        e.preventDefault();
        onToggleFullscreen();
      } else if (e.altKey && (e.code === "KeyP" || key === "p")) {
        mpvApi.togglePip();
      } else if (e.code === "KeyI" || key === "i") {
        mpvApi.command(["script-binding", "stats/display-stats-toggle"]);
      } else if (e.code === "KeyA" || key === "a") {
        setDrawer((d) => (d === "audio" ? "none" : "audio"));
      } else if (e.code === "KeyV" || key === "v") {
        setDrawer((d) => (d === "video" ? "none" : "video"));
      } else if ((e.code === "KeyS" || key === "s") && streams.length > 0) {
        setDrawer((d) => (d === "sources" ? "none" : "sources"));
      } else if (e.code === "KeyC" || key === "c") {
        cycleAspectMode();
      } else if (e.key === "[") {
        onSpeedChange?.(Math.max(0.25, Math.round((speed - 0.1) * 100) / 100));
      } else if (e.key === "]") {
        onSpeedChange?.(Math.min(2.0, Math.round((speed + 0.1) * 100) / 100));
      } else if (e.code === "Backspace") {
        onSpeedChange?.(1.0);
      } else if (e.key === "," || e.key === ".") {
        mpvApi.command([e.key === "." ? "frame-step" : "frame-back-step"]);
      } else if (e.code === "KeyG" || key === "g") {
        applyManualDelay(subDelay - 0.1);
      } else if (e.code === "KeyH" || key === "h") {
        applyManualDelay(subDelay + 0.1);
      } else if ((e.code === "KeyN" || key === "n") && onNextEpisode) {
        onNextEpisode();
      } else if (/^[0-9]$/.test(e.key) && duration > 0) {
        mpvApi.command(["seek", String((Number(e.key) / 10) * duration), "absolute"]);
      } else if (e.code === "Tab" || e.key === "Tab") {
        e.preventDefault();
        if (activeSkip?.endMs) {
          mpvApi.command(["seek", String(activeSkip.endMs / 1000), "absolute"]);
        } else {
          mpvApi.command(["script-message", "perform-skip"]);
        }
      } else if ((e.code === "Enter" || e.key === "Enter") && activeSkip?.endMs) {
        e.preventDefault();
        mpvApi.command(["seek", String(activeSkip.endMs / 1000), "absolute"]);
      } else if (e.code === "Escape" || e.key === "Escape") {
        if (speedMenuOpen) setSpeedMenuOpen(false);
        else if (drawer !== "none") setDrawer("none");
        else if (showActiveSkipPill || Boolean(!activeSkip && notifySkipText) || showNextEpPill) {
          handleDismissSkipPrompt();
        } else if (isFullscreen) onToggleFullscreen();
        else onBack();
      } else if (e.shiftKey && (e.code === "KeyR" || key === "r")) {
        mpvApi.toggleRtxVsr();
      }
    };
    window.addEventListener("keydown", onKey);
    return () => window.removeEventListener("keydown", onKey);
  }, [drawer, speedMenuOpen, isFullscreen, volume, muted, subPos, streams.length, activeSkip, showActiveSkipPill, notifySkipText, showNextEpPill, onToggleFullscreen]);

  const etaStr = useMemo(() => {
    if (!duration || duration <= timePos) return "";
    const remainingMs = ((duration - timePos) / Math.max(speed, 0.25)) * 1000;
    const end = new Date(now.getTime() + remainingMs);
    return end.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });
  }, [duration, timePos, speed, now]);

  const clockStr = now.toLocaleTimeString([], { hour: "2-digit", minute: "2-digit" });

  const audioTracks = tracks.filter((t) => t.type === "audio");
  const subTracks = tracks.filter((t) => t.type === "sub");
  const activeSubTrack = useMemo(
    () => (activeSid && activeSid !== "no" ? subTracks.find((t) => String(t.id) === activeSid) ?? null : null),
    [subTracks, activeSid]
  );
  const visibleSubTracks = useMemo(() => {
    const prefSet = new Set(parseLangPrefs(settings.subLangs));
    const matched = subTracks.filter(
      (t) =>
        String(t.id) === activeSid ||
        t.external ||
        !t.lang ||
        prefSet.has(normalizeSubtitleLang(t.lang).code)
    );
    return matched.length > 0 ? matched : subTracks;
  }, [subTracks, settings.subLangs, activeSid]);

  // Quick cycle to next subtitle in the currently active language (HUD button)
  const handleCycleSameLangSub = async () => {
    const langCode =
      activeSubLangCode ||
      (activeSubTrack?.lang ? normalizeSubtitleLang(activeSubTrack.lang).code : null) ||
      (rememberedSubLang && rememberedSubLang !== "off" ? normalizeSubtitleLang(rememberedSubLang).code : null) ||
      parseLangPrefs(settings.subLangs || "eng,en")[0] ||
      "en";
    const grp = langGroups.find((g) => g.code === langCode);
    const embSameLang = subTracks.filter(
      (t) => !t.external && t.lang && normalizeSubtitleLang(t.lang).code === langCode
    );
    if (grp && grp.candidates.length > 0) {
      const nextSkip =
        triedSubUrls.length >= grp.candidates.length ? [] : triedSubUrls;
      const res = await pickBestForLanguage(grp, nextSkip, true);
      if (res) {
        onShowToast?.(`${grp.name} (${res.idx}/${res.total})`);
      }
      return;
    }
    if (embSameLang.length > 1) {
      const curIdx = embSameLang.findIndex((t) => String(t.id) === activeSid);
      const nextTrack = embSameLang[(curIdx + 1) % embSameLang.length];
      setActiveAddonSubUrl(null);
      setActiveSubLangCode(null);
      setSubPickerStatus("");
      await mpvApi.command(["script-message", "user-sub-override", String(nextTrack.id)]).catch(() => {});
      await mpvApi.setProperty("sid", String(nextTrack.id));
      onShowToast?.(
        `${nextTrack.title || nextTrack.lang?.toUpperCase() || "Subtitle"} (${((curIdx + 1) % embSameLang.length) + 1}/${embSameLang.length})`
      );
      return;
    }
    onShowToast?.("No alternate subtitles in this language");
  };
  const pct = duration > 0 ? Math.min(100, Math.max(0, (timePos / duration) * 100)) : 0;

  return (
    <div
      className={`player-overlay ${shouldHideCursor ? "hud-hidden" : ""}`}
      onMouseMove={bumpHud}
      onMouseLeave={() => {
        document.documentElement.classList.remove("cursor-hidden");
        void desktopApi.setCursorVisible(true);
      }}
      onWheel={(e) => {
        if (drawer !== "none" || speedMenuOpen) return;
        const target = e.target as HTMLElement | null;
        if (target?.closest(".player-drawer") || target?.closest(".speed-popover")) return;
        e.preventDefault();
        changeVolumeBy(e.deltaY < 0 ? VOLUME_STEP : -VOLUME_STEP);
      }}
      onDoubleClick={(e) => {
        if (e.target === e.currentTarget) {
          if (clickTimerRef.current) {
            window.clearTimeout(clickTimerRef.current);
            clickTimerRef.current = undefined;
          }
          onToggleFullscreen();
        }
      }}
      onClick={(e) => {
        if (e.target === e.currentTarget) {
          if (speedMenuOpen) setSpeedMenuOpen(false);
          else if (drawer !== "none") setDrawer("none");
          else {
            if (clickTimerRef.current) window.clearTimeout(clickTimerRef.current);
            clickTimerRef.current = window.setTimeout(() => {
              clickTimerRef.current = undefined;
              mpvApi.command(["cycle", "pause"]);
            }, 220);
          }
        }
      }}
    >
      <PlayerTopBar
        title={title}
        subtitle={subtitle}
        rtxUi={rtxUi}
        clockStr={clockStr}
        etaStr={etaStr}
        isFullscreen={isFullscreen}
        onBack={onBack}
        onToggleFullscreen={onToggleFullscreen}
      />

      <VolumeHud visible={volumeHud.visible} volume={volumeHud.volume} muted={volumeHud.muted} />

      {/* Failover / Buffering Banners */}
      {(failoverBanner || buffering || lowerQualityOffer !== null) && (
        <div
          style={{
            position: "fixed",
            top: 84,
            left: "50%",
            transform: "translateX(-50%)",
            display: "flex",
            alignItems: "center",
            gap: 12,
            background: "rgba(14,16,21,0.92)",
            border: "1px solid var(--border-strong)",
            padding: "9px 18px",
            borderRadius: 999,
            fontSize: 13,
            zIndex: 120,
          }}
        >
          <span>{failoverBanner || (buffering ? "Buffering stream…" : "Stream is buffering repeatedly")}</span>
          {lowerQualityOffer !== null && (
            <button
              className="btn-primary"
              style={{ padding: "5px 12px", fontSize: 12 }}
              onClick={() => onSwitchStream(lowerQualityOffer)}
            >
              Switch Stream ({streams[lowerQualityOffer]?.quality || "Next"})
            </button>
          )}
        </div>
      )}

      {/* Skip Intro / Recap Pill */}
      {showActiveSkipPill && activeSkip && activeSkip.endMs && (
        <div className="skip-pill-wrap">
          <button
            className="skip-pill"
            onClick={() => {
              handleDismissSkipPrompt();
              mpvApi.command(["seek", String(activeSkip.endMs! / 1000), "absolute"]);
            }}
          >
            <FastForward size={16} />
            Skip {activeSkip.title}
          </button>
          <button
            className="skip-pill-dismiss"
            aria-label="Dismiss skip prompt"
            title="Dismiss (Esc)"
            onClick={(e) => {
              e.stopPropagation();
              handleDismissSkipPrompt();
            }}
          >
            <X size={14} />
          </button>
        </div>
      )}

      {!activeSkip && notifySkipText && (
        <div className="skip-pill-wrap">
          <button
            className="skip-pill"
            onClick={() => {
              handleDismissSkipPrompt();
              mpvApi.command(["script-message", "perform-skip"]);
            }}
            title="Press Tab to skip (works for unregistered intros/outros too)"
          >
            <FastForward size={16} />
            <span>{notifySkipText}</span>
            {notifySkipHint && (
              <span style={{ fontSize: 11.5, opacity: 0.72, fontWeight: 500 }}>
                · {notifySkipHint}
              </span>
            )}
          </button>
          <button
            className="skip-pill-dismiss"
            aria-label="Dismiss skip prompt"
            title="Dismiss (Esc)"
            onClick={(e) => {
              e.stopPropagation();
              handleDismissSkipPrompt();
            }}
          >
            <X size={14} />
          </button>
        </div>
      )}

      {showNextEpPill && onNextEpisode && (
        <div className="skip-pill-wrap">
          <button
            className="skip-pill"
            onClick={() => {
              handleDismissSkipPrompt();
              onNextEpisode();
            }}
          >
            <FastForward size={16} />
            Next Episode
          </button>
          <button
            className="skip-pill-dismiss"
            aria-label="Dismiss next episode prompt"
            title="Dismiss (Esc)"
            onClick={(e) => {
              e.stopPropagation();
              handleDismissSkipPrompt();
            }}
          >
            <X size={14} />
          </button>
        </div>
      )}

      {drawer === "audio" && (
        <AudioSubsDrawer
          settings={settings}
          videoId={videoId}
          title={title}
          duration={duration}
          activeSid={activeSid}
          originalLang={originalLang}
          tracks={tracks}
          audioTracks={audioTracks}
          visibleSubTracks={visibleSubTracks}
          activeSubTrack={activeSubTrack}
          addonSubtitles={addonSubtitles}
          addonSubsLoading={addonSubsLoading}
          addonSubError={addonSubError}
          setAddonSubError={setAddonSubError}
          langGroups={langGroups}
          filteredLangGroups={filteredLangGroups}
          activeAddonSubUrl={activeAddonSubUrl}
          setActiveAddonSubUrl={setActiveAddonSubUrl}
          activeSubLangCode={activeSubLangCode}
          setActiveSubLangCode={setActiveSubLangCode}
          subPickerStatus={subPickerStatus}
          setSubPickerStatus={setSubPickerStatus}
          subPickerBusy={subPickerBusy}
          setSubPickerBusy={setSubPickerBusy}
          subLangQuery={subLangQuery}
          setSubLangQuery={setSubLangQuery}
          showSubFiles={showSubFiles}
          setShowSubFiles={setShowSubFiles}
          triedSubUrls={triedSubUrls}
          setTriedSubUrls={setTriedSubUrls}
          subDelay={subDelay}
          setSubDelay={setSubDelay}
          editingDelay={editingDelay}
          setEditingDelay={setEditingDelay}
          delayDraft={delayDraft}
          setDelayDraft={setDelayDraft}
          subAutoSyncStatus={subAutoSyncStatus}
          subScale={subScale}
          subPos={subPos}
          subColor={subColor}
          activeStream={activeStream}
          streamReleaseText={streamReleaseText}
          onUpdateSettings={onUpdateSettings}
          onRememberSubLang={onRememberSubLang}
          pickBestForLanguage={pickBestForLanguage}
          applyManualDelay={applyManualDelay}
          resetDelay={resetDelay}
          setSubtitlePos={setSubtitlePos}
        />
      )}

      {drawer === "video" && (
        <VideoRtxDrawer
          settings={settings}
          rtxUi={rtxUi}
          rtxVsrActive={rtxVsrActive}
          rtxVsrPersisted={rtxVsrPersisted}
          onUpdateSettings={onUpdateSettings}
        />
      )}

      {drawer === "sources" && (
        <SourcesDrawer
          streams={streams}
          currentStreamIdx={currentStreamIdx}
          preloadEnabled={preloadEnabled}
          cacheDuration={cacheDuration}
          formatTime={fmtTime}
          onPreloadFull={() => setPreloadEnabled(true)}
          onSwitchStream={onSwitchStream}
          onClose={() => setDrawer("none")}
        />
      )}

      {/* Bottom Controls */}
      <div
        className="player-bottom"
        onMouseEnter={() => {
          pointerOverControlsRef.current = true;
          if (hideTimer.current) window.clearTimeout(hideTimer.current);
        }}
        onMouseLeave={() => {
          pointerOverControlsRef.current = false;
          bumpHud();
        }}
      >
        {hoverTime && (
          <div
            style={{
              position: "fixed",
              left: Math.max(56, Math.min(window.innerWidth - 56, hoverTime.x)),
              bottom: 92,
              transform: "translateX(-50%)",
              background: "rgba(12,14,18,0.95)",
              border: "1px solid var(--border-strong)",
              padding: "4px 9px",
              borderRadius: 6,
              fontSize: 12,
              pointerEvents: "none",
              whiteSpace: "nowrap",
            }}
          >
            {hoverTime.marker ? `${fmtTime(hoverTime.sec)} · ${hoverTime.marker}` : fmtTime(hoverTime.sec)}
          </div>
        )}

        <div
          ref={timelineRef}
          className="timeline-track"
          onPointerDown={(e) => {
            if (!duration) return;
            e.currentTarget.setPointerCapture(e.pointerId);
            setScrubbing(true);
            const rect = e.currentTarget.getBoundingClientRect();
            const ratio = Math.min(1, Math.max(0, (e.clientX - rect.left) / rect.width));
            mpvApi.command(["seek", String(ratio * duration), "absolute"]);
          }}
          onPointerMove={(e) => {
            if (!duration) return;
            const rect = e.currentTarget.getBoundingClientRect();
            const ratio = Math.min(1, Math.max(0, (e.clientX - rect.left) / rect.width));
            const sec = ratio * duration;
            const ms = sec * 1000;
            const currentMarker = markers.filter((m) => ms >= m.timeMs).pop();
            setHoverTime({ x: e.clientX, sec, marker: currentMarker?.title });
            if (scrubbing) {
              mpvApi.command(["seek", String(sec), "absolute"]);
            }

            const nowMs = Date.now();
            if (nowMs - lastThumbRef.current >= 120) {
              lastThumbRef.current = nowMs;
              const dpr = window.devicePixelRatio || 1;
              const tx = Math.max(20, Math.min(window.innerWidth - 220, e.clientX - 100));
              const ty = Math.max(20, rect.top - 140);
              mpvApi.command([
                "script-message-to",
                "thumbfast",
                "thumb",
                String(Math.floor(sec)),
                String(Math.round(tx * dpr)),
                String(Math.round(ty * dpr)),
              ]);
            }
          }}
          onPointerUp={(e) => {
            if (scrubbing) {
              setScrubbing(false);
              try {
                e.currentTarget.releasePointerCapture(e.pointerId);
              } catch {
                // ignore
              }
            }
          }}
          onPointerCancel={() => setScrubbing(false)}
          onMouseLeave={() => {
            setHoverTime(null);
            mpvApi.command(["script-message-to", "thumbfast", "clear"]);
          }}
        >
          {duration > 0 && cacheDuration > 0 && (
            <div
              className="timeline-buffered"
              style={{ width: `${Math.min(100, ((timePos + cacheDuration) / duration) * 100)}%` }}
            />
          )}
          <div className="timeline-fill" style={{ width: `${pct}%` }} />
          {duration > 0 &&
            markers.map((m, i) => {
              const left = Math.min(100, (m.timeMs / 1000 / duration) * 100);
              const color =
                m.type === "intro" || m.type === "recap"
                  ? "#fbbf24"
                  : m.type === "credits"
                  ? "#6b8aff"
                  : "rgba(255,255,255,0.6)";
              const spanWidth =
                m.endMs && m.endMs > m.timeMs
                  ? Math.min(100 - left, ((m.endMs - m.timeMs) / 1000 / duration) * 100)
                  : 0;
              return (
                <React.Fragment key={i}>
                  {spanWidth > 0 && (
                    <div
                      className="timeline-span"
                      style={{ left: `${left}%`, width: `${spanWidth}%`, background: color }}
                    />
                  )}
                  <div
                    className="timeline-marker-tick"
                    style={{ left: `${left}%`, background: color }}
                    title={m.title}
                  />
                </React.Fragment>
              );
            })}
        </div>

        <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", justifyContent: "space-between", gap: "8px 16px" }}>
          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <button className="nav-btn" onClick={() => mpvApi.command(["cycle", "pause"])}>
              {paused ? <Play size={20} /> : <Pause size={20} />}
            </button>
            <button className="nav-btn" onClick={() => mpvApi.command(["seek", "-10", "relative"])}>
              <RotateCcw size={18} />
            </button>
            <button className="nav-btn" onClick={() => mpvApi.command(["seek", "10", "relative"])}>
              <RotateCw size={18} />
            </button>
            <span style={{ fontSize: 13.5, fontVariantNumeric: "tabular-nums", marginLeft: 4 }}>
              {fmtTime(timePos)} / {fmtTime(duration)}
              {duration > timePos ? `  (-${fmtTime(duration - timePos)})` : ""}
            </span>
          </div>

          <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
            <div className="volume-control">
              <button
                className="nav-btn"
                onClick={toggleMuteWithHud}
                title={`Volume: ${formatVolumeHudLabel(volume, muted)} (M to mute)`}
                aria-label={`Volume: ${formatVolumeHudLabel(volume, muted)}`}
              >
                <VolumeIcon volume={volume} muted={muted} size={19} />
              </button>
              <div className="volume-slider-wrap">
                <span className="volume-unity-tick" title="100%" />
                <input
                  type="range"
                  className={`volume-slider ${!muted && volume > 100 ? "boost" : ""}`}
                  min={0}
                  max={MAX_VOLUME}
                  value={muted ? 0 : clampVolume(volume, MAX_VOLUME)}
                  aria-label="Volume"
                  style={
                    {
                      "--vol-pct": `${volumeFillPercent(volume, muted, MAX_VOLUME)}%`,
                    } as React.CSSProperties
                  }
                  onChange={(e) => {
                    const next = clampVolume(Number(e.target.value), MAX_VOLUME);
                    if (muted && next > 0) {
                      mpvApi.setProperty("mute", "no");
                    }
                    mpvApi.setProperty("volume", String(next));
                  }}
                />
              </div>
              <span className={`volume-pct ${!muted && volume > 100 ? "boost" : ""}`}>
                {formatVolumeBarLabel(volume, muted)}
              </span>
            </div>
            <SpeedPopover
              speed={speed}
              open={speedMenuOpen}
              onToggleOpen={() => {
                setDrawer("none");
                setSpeedMenuOpen((v) => !v);
              }}
              onClose={() => setSpeedMenuOpen(false)}
              onSpeedChange={onSpeedChange}
            />
            <button
              type="button"
              className="btn-secondary"
              style={{ padding: "6px 12px", fontSize: 12.5 }}
              disabled={subPickerBusy}
              title="Switch to next subtitle in the current language"
              onClick={() => {
                void handleCycleSameLangSub();
              }}
            >
              <Subtitles size={14} /> Switch Sub
            </button>
            {streams.length > 1 && (
              <button
                className="btn-secondary"
                style={{ padding: "6px 12px", fontSize: 12.5 }}
                title="Switch to next stream immediately"
                onClick={() => onSwitchStream((currentStreamIdx + 1) % streams.length)}
              >
                Switch Stream
              </button>
            )}
            {streams.length > 0 && (
              <button
                className="btn-secondary"
                style={{ padding: "6px 12px", fontSize: 12.5 }}
                onClick={() => setDrawer(drawer === "sources" ? "none" : "sources")}
              >
                Sources
              </button>
            )}
            <button
              className="btn-secondary"
              style={{ padding: "6px 12px", fontSize: 12.5 }}
              onClick={() => setDrawer(drawer === "video" ? "none" : "video")}
            >
              <Sparkles size={14} /> Video / RTX
            </button>
            <button
              className="btn-secondary"
              style={{ padding: "6px 12px", fontSize: 12.5 }}
              onClick={() => setDrawer(drawer === "audio" ? "none" : "audio")}
            >
              <SlidersHorizontal size={14} /> Audio &amp; Subs
            </button>
          </div>
        </div>
      </div>
    </div>
  );
};
