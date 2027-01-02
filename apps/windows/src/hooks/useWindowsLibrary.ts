import { useCallback, useEffect, useRef, useState } from "react";
import type { CatalogRail } from "../pages/HomePage";
import { desktopApi } from "../services/mpv";
import { fetchAnimeAiringSeason, fetchAnimeScheduleToday } from "../services/metadata";
import {
  buildStremioLibraryPutItem,
  dedupeContinueWatching,
  DEFAULT_CINEMETA_ADDON,
  extractImdbId,
  fetchCatalog,
  findMatchingRawLibraryItems,
  formatCatalogRailTitle,
  getAddons,
  getLibrary,
  isNextEpisodePendingRaw,
  isSameLibraryTitle,
  normalizeLibraryTimeSec,
  parseVideoId,
  saveLibraryItems,
} from "../services/stremio";
import type { MetaPreview, Profile, StremioAddon } from "../services/types";

export function useWindowsLibrary(opts: {
  profiles: Profile[];
  activeProfile: Profile | null;
  showToast: (msg: string) => void;
  setSelectedItem: React.Dispatch<React.SetStateAction<MetaPreview | null>>;
}) {
  const { profiles, activeProfile, showToast, setSelectedItem } = opts;
  const [addons, setAddons] = useState<StremioAddon[]>([DEFAULT_CINEMETA_ADDON]);
  const [rails, setRails] = useState<CatalogRail[]>([]);
  const [animeRails, setAnimeRails] = useState<CatalogRail[]>([]);
  const [libraryItems, setLibraryItems] = useState<MetaPreview[]>([]);
  const [continueWatching, setContinueWatching] = useState<MetaPreview[]>([]);
  const [loadingCatalogs, setLoadingCatalogs] = useState(false);
  const rawLibraryMapRef = useRef<Map<string, any>>(new Map());

  useEffect(() => {
    if (!activeProfile) return;
    let cancelled = false;
    setLoadingCatalogs(true);
    desktopApi.setDiscordActivity("Browsing Vesper", activeProfile.name);

    const loadLibraryTask = (async () => {
      try {
        if (activeProfile.authKey) {
          const libRaw = await getLibrary(activeProfile.authKey);
          if (cancelled) return;

          const rawMap = new Map<string, any>();
          for (const x of libRaw) {
            if (x?._id) rawMap.set(x._id, x);
          }
          rawLibraryMapRef.current = rawMap;

          const toPreview = (x: any): MetaPreview => {
            const parsed = parseVideoId(x.state?.video_id);
            const rawOffset = Number(x.state?.timeOffset || 0);
            const rawDur = Number(x.state?.duration || 0);
            const { timeOffsetSec, durationSec } = normalizeLibraryTimeSec(rawOffset, rawDur);
            const pendingNext = isNextEpisodePendingRaw(x);
            return {
              id: x._id,
              imdb_id: extractImdbId(x._id, x.imdb_id, x.state?.video_id),
              type: x.type || "movie",
              name: x.name,
              poster: x.poster,
              background: x.background,
              releaseInfo: x.year ? String(x.year) : undefined,
              _progress: pendingNext
                ? {
                    timeOffset: 0,
                    duration: durationSec,
                    videoId: x.state?.video_id,
                    season: parsed.season,
                    episode: parsed.episode,
                    nextEpisodePending: true,
                  }
                : timeOffsetSec >= 5 && durationSec > 0
                ? {
                    timeOffset: timeOffsetSec,
                    duration: durationSec,
                    videoId: x.state?.video_id,
                    season: parsed.season,
                    episode: parsed.episode,
                  }
                : undefined,
            };
          };

          const myLibrary = libRaw.filter((x) => !x.removed && x._id && x.name).map(toPreview);
          const cwList = dedupeContinueWatching(
            libRaw
              .filter((x) => x.type !== "other" && (!x.removed || x.temp) && x._id && x.name)
              .sort((a, b) => {
                const cmp = String(b.state?.lastWatched || "").localeCompare(
                  String(a.state?.lastWatched || "")
                );
                if (cmp !== 0) return cmp;
                const aImdb = /^tt\d+$/i.test(String(a._id || "")) ? 1 : 0;
                const bImdb = /^tt\d+$/i.test(String(b._id || "")) ? 1 : 0;
                return bImdb - aImdb;
              })
              .map(toPreview)
              .filter(
                (m) =>
                  m._progress &&
                  (m._progress.nextEpisodePending ||
                    (m._progress.duration > 0 && m._progress.timeOffset / m._progress.duration < 0.9))
              )
          );

          if (!cancelled) {
            setLibraryItems(myLibrary);
            setContinueWatching(cwList);
          }
        } else {
          const rawGuest = localStorage.getItem(`vesper_guest_lib_${activeProfile.id}`);
          const guestItems: MetaPreview[] = rawGuest ? JSON.parse(rawGuest) : [];
          if (!cancelled) {
            setLibraryItems(guestItems);
            setContinueWatching(
              dedupeContinueWatching(
                guestItems.filter(
                  (m) =>
                    m._progress &&
                    (m._progress.nextEpisodePending ||
                      (m._progress.duration > 0 && m._progress.timeOffset / m._progress.duration < 0.9))
                )
              )
            );
          }
        }
      } catch {
        // ignore startup library error
      }
    })();

    const loadCatalogsTask = (async () => {
      try {
        const otherSharers = profiles.filter(
          (p) => p.id !== activeProfile.id && p.shareStreams && p.authKey
        );
        const [primaryAddons, sharedResults] = await Promise.all([
          getAddons(activeProfile.authKey),
          Promise.allSettled(otherSharers.map((sharer) => getAddons(sharer.authKey))),
        ]);

        const userAddons = primaryAddons.length > 0 ? [...primaryAddons] : [DEFAULT_CINEMETA_ADDON];
        for (const res of sharedResults) {
          if (res.status !== "fulfilled") continue;
          for (const a of res.value) {
            if (!a.flags?.official && !userAddons.some((u) => u.transportUrl === a.transportUrl)) {
              userAddons.push(a);
            }
          }
        }
        if (cancelled) return;
        setAddons(userAddons);

        const catTargets = userAddons
          .flatMap((addon) =>
            (addon.manifest.catalogs || [])
              .filter((c) => !c.extra?.some((e) => e.isRequired))
              .map((c) => ({ addon, c }))
          )
          .slice(0, 6);

        const loadedRails = await Promise.all(
          catTargets.map(async ({ addon, c }) => {
            try {
              const items = await fetchCatalog(addon, c.type, c.id);
              return {
                title: formatCatalogRailTitle(c.name, c.type, addon.manifest.name),
                items: items.slice(0, 14),
              };
            } catch {
              return { title: formatCatalogRailTitle(c.name, c.type, addon.manifest.name), items: [] };
            }
          })
        );
        if (!cancelled) {
          setRails(loadedRails.filter((r) => r.items.length > 0));
        }
      } catch {
        // ignore
      } finally {
        if (!cancelled) setLoadingCatalogs(false);
      }
    })();

    const loadAnimeTask = (async () => {
      try {
        const [sched, season] = await Promise.all([
          fetchAnimeScheduleToday(),
          fetchAnimeAiringSeason(),
        ]);
        if (!cancelled) {
          const nextAnimeRails: CatalogRail[] = [];
          if (sched.length > 0) nextAnimeRails.push({ title: "Airing Today", items: sched });
          if (season.length > 0) nextAnimeRails.push({ title: "Popular Airing This Season", items: season });
          setAnimeRails(nextAnimeRails);
        }
      } catch {
        // ignore
      }
    })();

    void Promise.allSettled([loadLibraryTask, loadCatalogsTask, loadAnimeTask]);
    return () => {
      cancelled = true;
    };
  }, [activeProfile?.id]);

  const handleRemoveFromContinueWatching = useCallback(
    async (item: MetaPreview) => {
      if (!activeProfile) return;
      const matchingRaw = findMatchingRawLibraryItems(rawLibraryMapRef.current, item);
      const putItems =
        matchingRaw.length > 0
          ? matchingRaw.map((raw) => {
              const rewound = buildStremioLibraryPutItem(raw, {
                id: String(raw._id),
                type: raw.type || item.type,
                name: raw.name || item.name,
                poster: raw.poster || item.poster,
                background: raw.background || item.background,
                clearProgress: true,
              });
              rawLibraryMapRef.current.set(String(raw._id), rewound);
              return rewound;
            })
          : [
              buildStremioLibraryPutItem(undefined, {
                id: item.id,
                type: item.type,
                name: item.name,
                poster: item.poster,
                background: item.background,
                clearProgress: true,
              }),
            ];

      setContinueWatching((prev) => prev.filter((x) => !isSameLibraryTitle(x, item)));
      setLibraryItems((prev) => {
        const next = prev.map((x) =>
          isSameLibraryTitle(x, item) ? { ...x, _progress: undefined } : x
        );
        if (!activeProfile.authKey) {
          localStorage.setItem(`vesper_guest_lib_${activeProfile.id}`, JSON.stringify(next));
        }
        return next;
      });
      setSelectedItem((prev) =>
        prev && isSameLibraryTitle(prev, item) ? { ...prev, _progress: undefined } : prev
      );

      if (activeProfile.authKey) {
        try {
          await saveLibraryItems(activeProfile.authKey, putItems);
        } catch {
          showToast("Could not sync Continue Watching removal");
          return;
        }
      }
      showToast(`Removed "${item.name}" from Continue Watching`);
    },
    [activeProfile, setSelectedItem, showToast]
  );

  return {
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
  };
}
