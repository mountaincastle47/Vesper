import {
  baseDefaultSettings,
  configureProfiles,
} from "@vesper/core/profiles";
import type { ProfileSettings } from "./types";

export function defaultSettings(): ProfileSettings {
  return {
    ...baseDefaultSettings(),
    disableP2P: false,
    rtxVsrEnabled: false,
    anime4kPreset: "off",
    svpEnabled: false,
    visualProfile: "kai",
    audioPreset: "default",
    dialogueBoost: false,
    subPos: 92,
    streamingServerUrl: "http://127.0.0.1:11470",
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
