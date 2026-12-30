import React, { useCallback, useEffect, useRef, useState } from "react";
import { NavRail, type NavTab } from "./components/NavRail";
import { ProfilePicker } from "./components/ProfilePicker";
import { SourcesModal } from "./components/SourcesModal";
import { WindowsPlayerContainer } from "./components/WindowsPlayerContainer";
import { AddonsPage } from "./pages/AddonsPage";
import { DetailsPage } from "./pages/DetailsPage";
import { DiscoverPage } from "./pages/DiscoverPage";
import { HomePage } from "./pages/HomePage";
import { LibraryPage } from "./pages/LibraryPage";
import { SearchPage, type SearchState } from "./pages/SearchPage";
import { SettingsPage } from "./pages/SettingsPage";
import { useWindowsLibrary } from "./hooks/useWindowsLibrary";
import { useWindowsWindowBehavior } from "./hooks/useWindowsWindowBehavior";
import type {
  PlaybackSession,
  SourcesModalState,
  WindowsPlayerLaunchRequest,
} from "./hooks/windowsTypes";
import { desktopApi } from "./services/mpv";
import {
  getActiveProfileId,
  getWatchedVideoIds,
  loadProfiles,
  setActiveProfileId,
  setWatchedVideoIds,
  updateProfile,
} from "./services/profiles";
import {
  buildStremioLibraryPutItem,
  computeSafeResumeSecs,
  DEFAULT_CINEMETA_ADDON,
  fetchCatalog,
  fetchStreams,
  findMatchingRawLibraryItems,
  isSameLibraryTitle,
  saveLibraryItem,
  saveLibraryItems,
} from "./services/stremio";
import { rankStreams } from "./services/streamsResolver";
import type { MetaPreview, Profile, ProfileSettings } from "./services/types";

export const App: React.FC = () => {
  const [profiles, setProfiles] = useState<Profile[]>(() => loadProfiles());
  const [activeProfile, setActiveProfile] = useState<Profile | null>(() => {
    const list = loadProfiles();
    const savedId = getActiveProfileId();
    return (
      list.find((p) => p.id === savedId) ??
      (list.length === 1 && !list[0].pinHash ? list[0] : null)
    );
  });

  const [tab, setTab] = useState<NavTab>("home");
  const [selectedItem, setSelectedItem] = useState<MetaPreview | null>(null);
  const [searchState, setSearchState] = useState<SearchState>({
    query: "",
    results: [],
    typeFilter: "all",
  });
  const [sourcesModal, setSourcesModal] = useState<SourcesModalState | null>(null);
  const [watchedTick, setWatchedTick] = useState(0);
  const [playerActive, setPlayerActive] = useState(false);
  const [rtxVsrActive, setRtxVsrActive] = useState(false);
  const [launchRequest, setLaunchRequest] = useState<WindowsPlayerLaunchRequest | null>(null);
  const launchIdRef = useRef(1);

  const [toast, setToast] = useState<string | null>(null);
  const toastTimerRef = useRef<number | undefined>(undefined);
  const showToast = useCallback((msg: string) => {
    setToast(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToast(null), 3200);
  }, []);

  const { isFullscreen, toggleFullscreen } = useWindowsWindowBehavior({
    activeProfile,
    showToast,
  });

  const {
    addons,
    setAddons,
    rails,
    animeRails,
    libraryItems,
    setLibraryItems,
    continueWatching,
    setContinueWatching,
    loadingCatalogs,
    rawLibraryMapRef,
    handleRemoveFromContinueWatching,
  } = useWindowsLibrary({
    profiles,
    activeProfile,
    showToast,
    setSelectedItem,
  });

  useEffect(() => {
    setSearchState({ query: "", results: [], typeFilter: "all" });
  }, [activeProfile?.id]);

  const handleUpdateSettings = useCallback(
    (patch: Partial<ProfileSettings>) => {
      if (!activeProfile) return;
      const next: Profile = {
        ...activeProfile,
        settings: { ...activeProfile.settings, ...patch },
      };
      setActiveProfile(next);
      updateProfile(next);
      setProfiles(loadProfiles());
      if (patch.disableP2P === true) {
        desktopApi.stopTorrentStream().catch(() => {});
      }
    },
    [activeProfile]
  );

  const playItem = useCallback(
    (item: MetaPreview, videoId?: string, episodeLabel?: string, isBinge = false) => {
      setLaunchRequest({
        id: ++launchIdRef.current,
        kind: "play_item",
        item,
        videoId,
        episodeLabel,
        isBinge,
      });
    },
    []
  );

  const openSources = useCallback(
    async (item: MetaPreview, videoId?: string, label?: string) => {
      if (!activeProfile) return;
      const targetId = videoId || item.id;
      setSourcesModal({ item, videoId: targetId, label, streams: [], loading: true });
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
      setSourcesModal({ item, videoId: targetId, label, streams: ranked, loading: false });
    },
    [activeProfile, addons]
  );

  const handleOpenLocalFilePrompt = useCallback(async () => {
    const picked = await desktopApi.pickMediaFile();
    const path = picked || window.prompt("Enter local video path, magnet:, or stream URL:");
    if (!path?.trim()) return;
    const trimmed = path.trim();
    const title = trimmed.split(/[\\/]/).pop() || "Stream";
    const isEp = /(?:s\d{1,2}e\d{1,2}|\d{1,2}x\d{2}|episode|ep\.?\s*\d+)/i.test(title);
    setLaunchRequest({
      id: ++launchIdRef.current,
      kind: "local_file",
      path: trimmed,
      title,
      isEp,
    });
  }, []);

  if (!activeProfile) {
    return (
      <ProfilePicker
        profiles={profiles}
        onSelect={(p) => {
          setActiveProfileId(p.id);
          setActiveProfile(p);
        }}
        onProfilesChanged={() => setProfiles(loadProfiles())}
      />
    );
  }

  return (
    <>
      {!playerActive && (
        <div className="app-shell">
          <NavRail
            activeTab={tab}
            onSelectTab={(t) => {
              setSelectedItem(null);
              setTab(t);
            }}
            profile={activeProfile}
            onSwitchProfile={() => {
              setActiveProfileId(null);
              setActiveProfile(null);
            }}
            onOpenLocalFile={handleOpenLocalFilePrompt}
            isFullscreen={isFullscreen}
            onToggleFullscreen={toggleFullscreen}
            autoHide={activeProfile.settings.autoHideNav}
          />

          <main className="main-content">
            {selectedItem ? (
              <DetailsPage
                preview={selectedItem}
                addons={addons}
                settings={activeProfile.settings}
                inLibrary={libraryItems.some((l) => l.id === selectedItem.id)}
                watchedVideoIds={
                  watchedTick >= 0
                    ? getWatchedVideoIds(activeProfile.id, selectedItem.id)
                    : undefined
                }
                onMarkWatched={async (item, videoIds, watched) => {
                  setWatchedVideoIds(activeProfile.id, item.id, videoIds, watched);
                  setWatchedTick((t) => t + 1);
                  if (activeProfile.authKey) {
                    const lastId = videoIds[videoIds.length - 1];
                    const putObj = buildStremioLibraryPutItem(
                      rawLibraryMapRef.current.get(item.id),
                      {
                        id: item.id,
                        type: item.type,
                        name: item.name,
                        poster: item.poster,
                        background: item.background,
                        videoId: lastId,
                        finished: watched,
                        timeOffsetSec: watched ? 100 : 0,
                        durationSec: 100,
                      }
                    );
                    rawLibraryMapRef.current.set(item.id, putObj);
                    saveLibraryItem(activeProfile.authKey, putObj).catch(() => {});
                  }
                  if (watched && item.type === "movie") {
                    setContinueWatching((prev) => prev.filter((c) => !isSameLibraryTitle(c, item)));
                    if (activeProfile.authKey) {
                      const dupes = findMatchingRawLibraryItems(rawLibraryMapRef.current, item)
                        .filter(
                          (raw) =>
                            String(raw._id) !== item.id && Number(raw.state?.timeOffset || 0) > 0
                        )
                        .map((raw) => {
                          const rewound = buildStremioLibraryPutItem(raw, {
                            id: String(raw._id),
                            type: raw.type || item.type,
                            name: raw.name || item.name,
                            clearProgress: true,
                          });
                          rawLibraryMapRef.current.set(String(raw._id), rewound);
                          return rewound;
                        });
                      if (dupes.length > 0) {
                        saveLibraryItems(activeProfile.authKey, dupes).catch(() => {});
                      }
                    }
                  }
                  showToast(
                    watched
                      ? videoIds.length > 1
                        ? `Marked ${videoIds.length} episodes as watched`
                        : "Marked as watched"
                      : "Marked as unwatched"
                  );
                }}
                onToggleLibrary={async (item) => {
                  const exists = libraryItems.some((l) => l.id === item.id);
                  const nextLib = exists
                    ? libraryItems.filter((x) => x.id !== item.id)
                    : [item, ...libraryItems];
                  setLibraryItems(nextLib);
                  if (activeProfile.authKey) {
                    const putObj = buildStremioLibraryPutItem(
                      rawLibraryMapRef.current.get(item.id),
                      {
                        id: item.id,
                        type: item.type,
                        name: item.name,
                        poster: item.poster,
                        background: item.background,
                        inLibrary: !exists,
                      }
                    );
                    rawLibraryMapRef.current.set(item.id, putObj);
                    await saveLibraryItem(activeProfile.authKey, putObj);
                  } else {
                    localStorage.setItem(
                      `vesper_guest_lib_${activeProfile.id}`,
                      JSON.stringify(nextLib)
                    );
                  }
                  showToast(exists ? "Removed from My Vesper" : "Added to My Vesper");
                }}
                onRemoveContinue={handleRemoveFromContinueWatching}
                onPlay={playItem}
                onShowSources={openSources}
                onBack={() => setSelectedItem(null)}
              />
            ) : tab === "home" ? (
              <HomePage
                showCategoryFilter={true}
                hero={
                  activeProfile.settings.heroSource === "off"
                    ? null
                    : continueWatching[0] || rails[0]?.items[0] || null
                }
                heroItems={
                  activeProfile.settings.heroSource === "off"
                    ? []
                    : activeProfile.settings.heroSource === "anime_schedule"
                    ? (animeRails[0]?.items || []).slice(0, 6)
                    : (rails[0]?.items || []).slice(0, 6)
                }
                hideHero={activeProfile.settings.heroSource === "off"}
                hideRatings={activeProfile.settings.ratingsDisplay === "off"}
                posterRatings={activeProfile.settings.posterRatings !== false}
                rpdbApiKey={activeProfile.settings.rpdbApiKey}
                continueWatching={continueWatching}
                rails={rails}
                loading={loadingCatalogs}
                onOpenDetails={setSelectedItem}
                onPlayNow={(it) => playItem(it)}
                onShowSources={(it) => openSources(it)}
                onRemoveContinue={handleRemoveFromContinueWatching}
              />
            ) : tab === "discover" ? (
              <DiscoverPage
                addons={addons}
                hideRatings={activeProfile.settings.ratingsDisplay === "off"}
                posterRatings={activeProfile.settings.posterRatings !== false}
                rpdbApiKey={activeProfile.settings.rpdbApiKey}
                onOpenDetails={setSelectedItem}
                onPlayNow={(it) => playItem(it)}
              />
            ) : tab === "anime" ? (
              <HomePage
                heading="Anime Daily Schedule"
                hero={
                  activeProfile.settings.heroSource === "off"
                    ? null
                    : animeRails[0]?.items[0] || null
                }
                heroItems={
                  activeProfile.settings.heroSource === "off"
                    ? []
                    : (animeRails[0]?.items || []).slice(0, 6)
                }
                hideHero={activeProfile.settings.heroSource === "off"}
                hideRatings={activeProfile.settings.ratingsDisplay === "off"}
                posterRatings={activeProfile.settings.posterRatings !== false}
                rpdbApiKey={activeProfile.settings.rpdbApiKey}
                continueWatching={[]}
                rails={animeRails}
                loading={loadingCatalogs}
                onOpenDetails={async (it) => {
                  if (it.id.startsWith("anilist:") || it.id.startsWith("mal:")) {
                    try {
                      const matches = await fetchCatalog(DEFAULT_CINEMETA_ADDON, "series", "top", {
                        search: it.name,
                      });
                      if (matches[0]) {
                        setSelectedItem({
                          ...matches[0],
                          poster: matches[0].poster || it.poster,
                          background: matches[0].background || it.background,
                          description: matches[0].description || it.description,
                        });
                        return;
                      }
                    } catch {
                      // fallback to opening item as-is
                    }
                  }
                  setSelectedItem(it);
                }}
                onPlayNow={(it) => playItem(it)}
                onShowSources={(it) => openSources(it)}
              />
            ) : tab === "library" ? (
              <LibraryPage
                items={libraryItems}
                hideRatings={activeProfile.settings.ratingsDisplay === "off"}
                posterRatings={activeProfile.settings.posterRatings !== false}
                rpdbApiKey={activeProfile.settings.rpdbApiKey}
                onOpenDetails={setSelectedItem}
                onPlayNow={(it) => playItem(it)}
              />
            ) : tab === "search" ? (
              <SearchPage
                profileId={activeProfile.id}
                addons={addons}
                hideRatings={activeProfile.settings.ratingsDisplay === "off"}
                posterRatings={activeProfile.settings.posterRatings !== false}
                rpdbApiKey={activeProfile.settings.rpdbApiKey}
                state={searchState}
                onChangeState={setSearchState}
                onOpenDetails={setSelectedItem}
                onPlayNow={(it) => playItem(it)}
              />
            ) : tab === "addons" ? (
              <AddonsPage
                profile={activeProfile}
                addons={addons}
                onAddonsUpdated={setAddons}
              />
            ) : (
              <SettingsPage
                profile={activeProfile}
                rtxVsrActive={rtxVsrActive}
                onUpdateSettings={handleUpdateSettings}
                onUpdateProfile={(next) => {
                  setActiveProfile(next);
                  updateProfile(next);
                  setProfiles(loadProfiles());
                }}
                onProfileDeleted={() => {
                  setProfiles(loadProfiles());
                  setActiveProfile(null);
                }}
              />
            )}
          </main>
        </div>
      )}

      {sourcesModal && (
        <SourcesModal
          title={
            sourcesModal.label
              ? `${sourcesModal.item.name} · ${sourcesModal.label}`
              : sourcesModal.item.name
          }
          streams={sourcesModal.streams}
          loading={sourcesModal.loading}
          onPick={(idx) => {
            const modal = sourcesModal;
            setSourcesModal(null);
            const resumeSecs = computeSafeResumeSecs(modal.item._progress, modal.videoId);
            const sess: PlaybackSession = {
              item: modal.item,
              videoId: modal.videoId,
              title: modal.item.name,
              subtitle: modal.label,
              streams: modal.streams,
              currentIdx: idx,
              attempts: 0,
              startSecs: resumeSecs,
            };
            setLaunchRequest({
              id: ++launchIdRef.current,
              kind: "start_stream",
              session: sess,
              idx,
              resumeSecs,
            });
          }}
          onClose={() => setSourcesModal(null)}
        />
      )}

      <WindowsPlayerContainer
        activeProfile={activeProfile}
        addons={addons}
        setAddons={setAddons}
        launchRequest={launchRequest}
        rawLibraryMapRef={rawLibraryMapRef}
        setLibraryItems={setLibraryItems}
        setContinueWatching={setContinueWatching}
        setSelectedItem={setSelectedItem}
        onOpenSourcesModal={setSourcesModal}
        onSessionActiveChange={setPlayerActive}
        onRtxVsrActiveChange={setRtxVsrActive}
        onUpdateSettings={handleUpdateSettings}
        isFullscreen={isFullscreen}
        onToggleFullscreen={toggleFullscreen}
        showToast={showToast}
      />

      {toast && (
        <div
          style={{
            position: "fixed",
            left: 28,
            bottom: 24,
            zIndex: 200,
            background: "rgba(18, 20, 26, 0.94)",
            border: "1px solid var(--border-strong)",
            padding: "10px 18px",
            borderRadius: 12,
            fontSize: 13.5,
            boxShadow: "0 12px 32px rgba(0,0,0,0.5)",
          }}
        >
          {toast}
        </div>
      )}
    </>
  );
};
