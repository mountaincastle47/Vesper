import React, { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { clearMetadataCaches } from "@vesper/core/metadata";
import { clearStremioCaches } from "@vesper/core/stremio";
import { ConfirmModal } from "@vesper/ui/components/ConfirmModal";
import { TopBar, type NavTab } from "./components/TopBar";
import { ProfilePicker } from "./components/ProfilePicker";
import { SourcesModal } from "./components/SourcesModal";
import { WebOsPlayerContainer, type WebOsPlayerLaunchRequest } from "./components/WebOsPlayerContainer";
import { useWebOsLibrary } from "./hooks/useWebOsLibrary";
import type { SourcesModalState } from "./hooks/webosTypes";
import { AddonsPage } from "./pages/AddonsPage";
import { DetailsPage } from "./pages/DetailsPage";
import { DiscoverPage, type DiscoverState } from "./pages/DiscoverPage";
import { HomePage } from "./pages/HomePage";
import { LibraryPage, type LibraryState } from "./pages/LibraryPage";
import { SearchPage, type SearchState } from "./pages/SearchPage";
import { SettingsPage } from "./pages/SettingsPage";
import { platformBack } from "./services/http";
import { useI18n } from "./services/i18n";
import {
  getActiveProfileId,
  getWatchedVideoIds,
  loadProfiles,
  normalizeUiScale,
  setActiveProfileId,
  updateProfile,
} from "./services/profiles";
import { fetchStreams } from "./services/stremio";
import { rankStreams } from "./services/streamsResolver";
import { checkForUpdate } from "./services/updater";
import { clearFocusMemory, focusInitialInScope, installGlobalTvNav } from "./services/tvNav";
import type { MetaPreview, Profile, ProfileSettings, RankedStream } from "./services/types";

export const App: React.FC = () => {
  const { setLang, t } = useI18n();
  const [profiles, setProfiles] = useState<Profile[]>(() => loadProfiles());
  const [activeProfile, setActiveProfile] = useState<Profile | null>(() => {
    const list = loadProfiles();
    const savedId = getActiveProfileId();
    const saved = list.find((p) => p.id === savedId);
    if (saved && !saved.pinHash) return saved;
    if (list.length === 1 && !list[0].pinHash) return list[0];
    return null;
  });

  const [tab, setTab] = useState<NavTab>("home");
  const [selectedItem, setSelectedItem] = useState<MetaPreview | null>(null);
  const [continueMenuItem, setContinueMenuItem] = useState<MetaPreview | null>(null);
  const [exitConfirmOpen, setExitConfirmOpen] = useState(false);
  const [searchState, setSearchState] = useState<SearchState>({
    query: "",
    results: [],
    typeFilter: "all",
  });
  const [discoverState, setDiscoverState] = useState<DiscoverState>({
    mediaType: "movie",
    selectedKey: "",
    genre: "",
    items: [],
    skip: 0,
    hasMore: false,
  });
  const [libraryState, setLibraryState] = useState<LibraryState>({
    typeFilter: "all",
    genreFilter: "all",
    decadeFilter: "all",
    sortBy: "recent",
    query: "",
  });
  const [sourcesModal, setSourcesModal] = useState<SourcesModalState | null>(null);
  const [playerActive, setPlayerActive] = useState(false);
  const [launchRequest, setLaunchRequest] = useState<WebOsPlayerLaunchRequest | null>(null);
  const [toast, setToast] = useState<string | null>(null);

  const playerActiveRef = useRef(false);
  const launchSeqRef = useRef(0);
  const toastTimerRef = useRef<number | undefined>(undefined);

  const showToast = useCallback((msg: string) => {
    setToast(msg);
    if (toastTimerRef.current) window.clearTimeout(toastTimerRef.current);
    toastTimerRef.current = window.setTimeout(() => setToast(null), 3200);
  }, []);

  const handleSessionActiveChange = useCallback((active: boolean) => {
    playerActiveRef.current = active;
    setPlayerActive(active);
  }, []);

  const {
    addons,
    setAddons,
    rails,
    animeRails,
    libraryItems,
    continueWatching,
    loadingCatalogs,
    bumpWatchedTick,
    persistProgress,
    handleRemoveFromContinueWatching,
    handleToggleLibrary,
    handleToggleWatched,
  } = useWebOsLibrary({
    profiles,
    activeProfile,
    showToast,
    setSelectedItem,
    setContinueMenuItem,
  });

  useEffect(() => {
    document.body.classList.toggle("oled-mode", Boolean(activeProfile?.settings.oledMode));
  }, [activeProfile?.settings.oledMode]);

  useEffect(() => {
    const pct = normalizeUiScale(activeProfile?.settings.uiScale);
    const scale = pct / 100;
    const hudScale = Math.min(scale, 1.5);
    const root = document.documentElement;
    root.style.setProperty("--ui-scale", String(scale));
    root.style.setProperty("--ui-hud-scale", String(hudScale));
    root.style.setProperty("--ui-inv-scale", String(1 / scale));
    root.setAttribute("data-ui-scale", String(pct));
  }, [activeProfile?.settings.uiScale]);

  useEffect(() => {
    setSearchState({ query: "", results: [], typeFilter: "all" });
    setSelectedItem(null);
    clearStremioCaches();
    clearMetadataCaches();
  }, [activeProfile?.id]);

  useEffect(() => {
    if (!activeProfile || playerActive || sourcesModal) return;
    clearFocusMemory();
    const main = document.querySelector(".main-content") as HTMLElement | null;
    if (main) main.scrollTop = 0;
    const id = window.setTimeout(() => focusInitialInScope(), 60);
    return () => window.clearTimeout(id);
  }, [activeProfile?.id, tab, selectedItem?.id, playerActive, Boolean(sourcesModal)]);

  useEffect(() => {
    checkForUpdate()
      .then((res) => {
        if (res.hasUpdate) {
          showToast(t("settings.update_toast", { version: res.latestVersion }));
        }
      })
      .catch(() => {});
  }, [showToast, t]);

  useEffect(() => {
    return installGlobalTvNav(() => {
      if (!activeProfile) return false;
      if (playerActiveRef.current) return false;
      if (exitConfirmOpen) {
        setExitConfirmOpen(false);
        return true;
      }
      if (sourcesModal) {
        setSourcesModal(null);
        return true;
      }
      if (continueMenuItem) {
        setContinueMenuItem(null);
        return true;
      }
      if (selectedItem) {
        setSelectedItem(null);
        return true;
      }
      if (tab !== "home") {
        const activeEl = document.activeElement as HTMLElement | null;
        const inTopBar = Boolean(activeEl && activeEl.closest(".top-bar"));
        if (!inTopBar && ["movies", "shows", "discover", "library", "anime"].includes(tab)) {
          const topActive = document.querySelector(".top-bar .top-bar-tab.active") as HTMLElement | null;
          if (topActive) {
            topActive.focus();
            return true;
          }
        }
        setTab("home");
        return true;
      }
      const activeEl = document.activeElement as HTMLElement | null;
      if (activeEl && activeEl.closest(".main-content")) {
        const topActive = document.querySelector(".top-bar .top-bar-tab.active") as HTMLElement | null;
        if (topActive) {
          topActive.focus();
          return true;
        }
      }
      setExitConfirmOpen(true);
      return true;
    });
  }, [activeProfile, exitConfirmOpen, sourcesModal, continueMenuItem, selectedItem, tab]);

  const handleUpdateSettings = useCallback(
    (patch: Partial<ProfileSettings>) => {
      if (!activeProfile) return;
      const updated: Profile = {
        ...activeProfile,
        settings: { ...activeProfile.settings, ...patch },
      };
      updateProfile(updated);
      setActiveProfile(updated);
      setProfiles(loadProfiles());
    },
    [activeProfile]
  );

  const handleUpdateProfile = useCallback((next: Profile) => {
    updateProfile(next);
    setActiveProfile(next);
    setProfiles(loadProfiles());
  }, []);

  const launchPlayer = useCallback(
    (item: MetaPreview, videoId: string, streams: RankedStream[], startIdx: number, startSecs = 0, subtitle?: string) => {
      if (streams.length === 0) {
        showToast(t("player.no_streams"));
        return;
      }
      launchSeqRef.current += 1;
      setLaunchRequest({
        id: launchSeqRef.current,
        item,
        videoId,
        streams,
        startIdx,
        startSecs,
        subtitle,
        isBinge: false,
      });
    },
    [showToast, t]
  );

  const openPlayOrSources = useCallback(
    async (item: MetaPreview, videoId: string, forceSources = false, label?: string, startSecs = 0) => {
      if (!activeProfile) return;
      setSourcesModal({ item, videoId, label, rawStreams: [], streams: [], loading: true });
      try {
        const raw = await fetchStreams(addons, item.type, videoId);
        const ranked = rankStreams(
          raw,
          activeProfile.settings.streamPreference,
          __NO_P2P__ ? undefined : activeProfile.settings.streamingServerUrl,
          {
            ...(__NO_P2P__ ? {} : { disableP2P: activeProfile.settings.disableP2P !== false }),
            webosCodecSafe: activeProfile.settings.webosCodecSafe !== false,
            sortOrder: activeProfile.settings.streamSortOrder,
            videoId,
            titleName: item.name,
          }
        );

        if (!forceSources && activeProfile.settings.autoPlayBest && ranked.length > 0) {
          setSourcesModal(null);
          launchPlayer(item, videoId, ranked, 0, startSecs, label);
          return;
        }
        setSourcesModal({ item, videoId, label, rawStreams: raw, streams: ranked, loading: false });
      } catch {
        setSourcesModal({ item, videoId, label, rawStreams: [], streams: [], loading: false });
        showToast(t("player.streams_load_fail"));
      }
    },
    [activeProfile, addons, launchPlayer, showToast, t]
  );

  const movieCw = useMemo(() => continueWatching.filter((x) => x.type === "movie"), [continueWatching]);
  const showCw = useMemo(() => continueWatching.filter((x) => x.type === "series"), [continueWatching]);
  const movieRails = useMemo(
    () => rails.map((r) => ({ title: r.title, items: r.items.filter((x) => x.type === "movie") })).filter((r) => r.items.length > 0),
    [rails]
  );
  const showRails = useMemo(
    () => rails.map((r) => ({ title: r.title, items: r.items.filter((x) => x.type === "series") })).filter((r) => r.items.length > 0),
    [rails]
  );

  const handleSelectTab = useCallback((next: NavTab) => {
    setSelectedItem(null);
    setTab(next);
  }, []);

  const handleSwitchProfile = useCallback(() => {
    setActiveProfile(null);
    setActiveProfileId(null);
  }, []);

  const handlePlayNowFromCard = useCallback(
    (item: MetaPreview) => {
      const vid = item._progress?.videoId || item.id;
      const start = item._progress?.nextEpisodePending ? 0 : (item._progress?.timeOffset || 0);
      void openPlayOrSources(item, vid, false, undefined, start);
    },
    [openPlayOrSources]
  );

  const handleShowSourcesFromCard = useCallback(
    (item: MetaPreview) => {
      const vid = item._progress?.videoId || item.id;
      void openPlayOrSources(item, vid, true, undefined, 0);
    },
    [openPlayOrSources]
  );

  if (!activeProfile) {
    return (
      <ProfilePicker
        profiles={profiles}
        onSelect={(p) => {
          setActiveProfile(p);
          setActiveProfileId(p.id);
          if (p.settings.appLanguage === "ko" || p.settings.appLanguage === "en") {
            setLang(p.settings.appLanguage);
          }
          setProfiles(loadProfiles());
        }}
        onProfilesChanged={() => setProfiles(loadProfiles())}
      />
    );
  }

  const heroSource = activeProfile.settings.heroSource;
  const heroPool = heroSource === "anime_schedule" ? (animeRails[0]?.items || []) : (rails[0]?.items || []);
  const hideRatings = activeProfile.settings.ratingsDisplay === "off";
  const inLibrary = selectedItem ? libraryItems.some((l) => l.id === selectedItem.id) : false;

  return (
    <>
      <div className="app-shell">
        {!playerActive && (
          <>
            <TopBar
              activeTab={tab}
              profile={activeProfile}
              autoHide={activeProfile.settings.autoHideNav}
              onSelectTab={handleSelectTab}
              onSwitchProfile={handleSwitchProfile}
            />

            <main className="main-content">
              {selectedItem ? (
                <DetailsPage
                  preview={selectedItem}
                  addons={addons}
                  settings={activeProfile.settings}
                  inLibrary={inLibrary}
                  watchedVideoIds={getWatchedVideoIds(activeProfile.id, selectedItem.id)}
                  onBack={() => setSelectedItem(null)}
                  onToggleLibrary={handleToggleLibrary}
                  onMarkWatched={handleToggleWatched}
                  onRemoveContinue={handleRemoveFromContinueWatching}
                  onPlay={(it, videoId, episodeLabel) =>
                    openPlayOrSources(it, videoId || it.id, false, episodeLabel, 0)
                  }
                  onShowSources={(it, videoId, episodeLabel) =>
                    openPlayOrSources(it, videoId || it.id, true, episodeLabel, 0)
                  }
                />
              ) : tab === "home" ? (
                <HomePage
                  hero={heroPool[0] || null}
                  heroItems={heroPool.slice(0, 6)}
                  hideHero={heroSource === "off"}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  continueWatching={continueWatching}
                  rails={rails}
                  loading={loadingCatalogs}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={handlePlayNowFromCard}
                  onShowSources={handleShowSourcesFromCard}
                  onRemoveContinue={handleRemoveFromContinueWatching}
                  onContinueMenu={setContinueMenuItem}
                />
              ) : tab === "movies" ? (
                <HomePage
                  heading={t("nav.movies")}
                  hero={(movieRails[0] && movieRails[0].items[0]) || null}
                  hideHero={heroSource === "off"}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  continueWatching={movieCw}
                  rails={movieRails}
                  loading={loadingCatalogs}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={handlePlayNowFromCard}
                  onShowSources={handleShowSourcesFromCard}
                  onRemoveContinue={handleRemoveFromContinueWatching}
                  onContinueMenu={setContinueMenuItem}
                />
              ) : tab === "shows" ? (
                <HomePage
                  heading={t("nav.shows")}
                  hero={(showRails[0] && showRails[0].items[0]) || null}
                  hideHero={heroSource === "off"}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  continueWatching={showCw}
                  rails={showRails}
                  loading={loadingCatalogs}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={handlePlayNowFromCard}
                  onShowSources={handleShowSourcesFromCard}
                  onRemoveContinue={handleRemoveFromContinueWatching}
                  onContinueMenu={setContinueMenuItem}
                />
              ) : tab === "anime" ? (
                <HomePage
                  heading={t("nav.anime")}
                  hero={animeRails[0]?.items[0] || null}
                  heroItems={(animeRails[0]?.items || []).slice(0, 6)}
                  hideHero={heroSource === "off"}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  continueWatching={[]}
                  rails={animeRails}
                  loading={loadingCatalogs}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={(item) => void openPlayOrSources(item, item.id, false, undefined, 0)}
                  onShowSources={(item) => void openPlayOrSources(item, item.id, true, undefined, 0)}
                />
              ) : tab === "discover" ? (
                <DiscoverPage
                  addons={addons}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  state={discoverState}
                  onChangeState={setDiscoverState}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={(item) => void openPlayOrSources(item, item.id, false, undefined, 0)}
                />
              ) : tab === "search" ? (
                <SearchPage
                  profileId={activeProfile.id}
                  addons={addons}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  state={searchState}
                  onChangeState={setSearchState}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={(item) => void openPlayOrSources(item, item.id, false, undefined, 0)}
                />
              ) : tab === "library" ? (
                <LibraryPage
                  items={libraryItems}
                  hideRatings={hideRatings}
                  posterRatings={activeProfile.settings.posterRatings !== false}
                  rpdbApiKey={activeProfile.settings.rpdbApiKey}
                  state={libraryState}
                  onChangeState={setLibraryState}
                  onOpenDetails={setSelectedItem}
                  onPlayNow={(item) => void openPlayOrSources(item, item.id, false, undefined, 0)}
                />
              ) : tab === "addons" ? (
                <AddonsPage
                  profile={activeProfile}
                  addons={addons}
                  isWebOS={true}
                  onNotify={showToast}
                  onAddonsUpdated={setAddons}
                />
              ) : (
                <SettingsPage
                  profile={activeProfile}
                  onUpdateSettings={handleUpdateSettings}
                  onUpdateProfile={handleUpdateProfile}
                  onProfileDeleted={() => {
                    setProfiles(loadProfiles());
                    setActiveProfile(null);
                    setActiveProfileId(null);
                  }}
                />
              )}
            </main>
          </>
        )}

        {continueMenuItem && (
          <div className="modal-backdrop" onClick={() => setContinueMenuItem(null)}>
            <div className="modal-card" style={{ maxWidth: 460 }} onClick={(e) => e.stopPropagation()}>
              <h2 style={{ fontSize: 20, marginBottom: 16 }}>{continueMenuItem.name}</h2>
              <div style={{ display: "flex", flexDirection: "column" }}>
                <button
                  type="button"
                  className="btn-primary"
                  style={{ marginBottom: 10 }}
                  data-autofocus="true"
                  onClick={() => {
                    const target = continueMenuItem;
                    setContinueMenuItem(null);
                    handlePlayNowFromCard(target);
                  }}
                >
                  {t("common.resume")}
                </button>
                <button
                  type="button"
                  className="btn-secondary"
                  style={{ marginBottom: 10 }}
                  onClick={() => {
                    const target = continueMenuItem;
                    setContinueMenuItem(null);
                    handleShowSourcesFromCard(target);
                  }}
                >
                  {t("details.choose_source")}
                </button>
                <button
                  type="button"
                  className="btn-secondary"
                  style={{ marginBottom: 10 }}
                  onClick={() => {
                    const target = continueMenuItem;
                    setContinueMenuItem(null);
                    setSelectedItem(target);
                  }}
                >
                  {t("common.details")}
                </button>
                <button
                  type="button"
                  className="btn-secondary"
                  style={{ marginBottom: 10, color: "#f87171", borderColor: "rgba(248, 113, 113, 0.45)" }}
                  onClick={() => void handleRemoveFromContinueWatching(continueMenuItem)}
                >
                  {t("cw.remove")}
                </button>
                <button
                  type="button"
                  className="btn-secondary"
                  onClick={() => setContinueMenuItem(null)}
                >
                  {t("common.cancel")}
                </button>
              </div>
            </div>
          </div>
        )}

        {sourcesModal && (
          <SourcesModal
            title={sourcesModal.item.name}
            streams={sourcesModal.streams}
            loading={sourcesModal.loading}
            {...(__NO_P2P__
              ? {}
              : {
                  disableP2P: activeProfile.settings.disableP2P !== false,
                  onToggleP2P: () => {
                    const nextDisable = !(activeProfile.settings.disableP2P !== false);
                    handleUpdateSettings({ disableP2P: nextDisable });
                    const reRanked = rankStreams(
                      sourcesModal.rawStreams,
                      activeProfile.settings.streamPreference,
                      activeProfile.settings.streamingServerUrl,
                      {
                        disableP2P: nextDisable,
                        webosCodecSafe: activeProfile.settings.webosCodecSafe !== false,
                        sortOrder: activeProfile.settings.streamSortOrder,
                        videoId: sourcesModal.videoId,
                        titleName: sourcesModal.item.name,
                      }
                    );
                    setSourcesModal({ ...sourcesModal, streams: reRanked });
                  },
                })}
            onClose={() => setSourcesModal(null)}
            onPick={(idx) => {
              const m = sourcesModal;
              setSourcesModal(null);
              launchPlayer(m.item, m.videoId, m.streams, idx, 0, m.label);
            }}
          />
        )}
      </div>

      <WebOsPlayerContainer
        activeProfile={activeProfile}
        addons={addons}
        launchRequest={launchRequest}
        onSessionActiveChange={handleSessionActiveChange}
        onOpenFailoverSources={setSourcesModal}
        onUpdateSettings={handleUpdateSettings}
        persistProgress={persistProgress}
        onWatchedTick={bumpWatchedTick}
        showToast={showToast}
      />

      {exitConfirmOpen && (
        <ConfirmModal
          title={t("common.exit")}
          message={t("common.exit_confirm")}
          confirmLabel={t("common.exit")}
          cancelLabel={t("common.cancel")}
          onConfirm={() => {
            setExitConfirmOpen(false);
            platformBack();
          }}
          onCancel={() => setExitConfirmOpen(false)}
        />
      )}

      {toast && <div className="toast-banner">{toast}</div>}
    </>
  );
};
