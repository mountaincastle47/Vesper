import {
  baseDefaultSettings,
  configureProfiles,
} from "@vesper/core/profiles";
import type { ProfileSettings } from "./types";

export function defaultSettings(): ProfileSettings {
  return {
    ...baseDefaultSettings(),
    appLanguage:
      typeof navigator !== "undefined" && (navigator.language || "").toLowerCase().startsWith("ko")
        ? "ko"
        : "en",
    ...(__NO_P2P__ ? {} : { disableP2P: true }),
    webosCodecSafe: true,
    autoSyncSubs: true,
    subPos: 90,
    ...(__NO_P2P__ ? {} : { streamingServerUrl: "http://127.0.0.1:11470" }),
  };
}

configureProfiles({ defaultSettings });

export {
  MAX_PROFILES,
  UI_SCALE_OPTIONS,
  PROFILE_COLORS,
  normalizeUiScale,
  loadProfiles,
  saveProfiles,
  getActiveProfileId,
  setActiveProfileId,
  sha256HexFallback,
  hashPin,
  verifyPin,
  createProfile,
  updateProfile,
  deleteProfile,
  canonicalTitleKey,
  getTitleAudioLang,
  setTitleAudioLang,
  getTitleSubLang,
  setTitleSubLang,
  getTitleSpeed,
  setTitleSpeed,
  getWatchedVideoIds,
  setWatchedVideoIds,
  getRecentSearches,
  addRecentSearch,
} from "@vesper/core/profiles";
