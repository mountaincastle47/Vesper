import React, { useEffect, useMemo, useRef, useState } from "react";
import { PosterCard } from "../components/PosterCard";
import { TvSelect } from "../components/TvSelect";
import { useI18n } from "../i18n";
import { fetchCatalog } from "@vesper/core/stremio";
import type { MetaPreview, StremioAddon } from "@vesper/core/types";

export interface DiscoverState {
  mediaType: "movie" | "series";
  selectedKey: string;
  genre: string;
  items: MetaPreview[];
  skip: number;
  hasMore: boolean;
}

interface Props {
  addons: StremioAddon[];
  hideRatings?: boolean;
  posterRatings?: boolean;
  rpdbApiKey?: string;
  state?: DiscoverState;
  onChangeState?: (next: DiscoverState) => void;
  onOpenDetails: (item: MetaPreview) => void;
  onPlayNow: (item: MetaPreview) => void;
}

const DEFAULT_GENRES = [
  "Action",
  "Adventure",
  "Animation",
  "Comedy",
  "Crime",
  "Documentary",
  "Drama",
  "Fantasy",
  "Horror",
  "Mystery",
  "Romance",
  "Sci-Fi",
  "Thriller",
];

export const DiscoverPage: React.FC<Props> = ({
  addons,
  hideRatings,
  posterRatings,
  rpdbApiKey,
  state: liftedState,
  onChangeState,
  onOpenDetails,
  onPlayNow,
}) => {
  const { t, tGenre, tCatalogTitle } = useI18n();
  const [mediaType, setMediaType] = useState<"movie" | "series">(liftedState?.mediaType ?? "movie");
  const [selectedKey, setSelectedKey] = useState<string>(liftedState?.selectedKey ?? "");
  const [genre, setGenre] = useState<string>(liftedState?.genre ?? "All");
  const [items, setItems] = useState<MetaPreview[]>(liftedState?.items ?? []);
  const [skip, setSkip] = useState(liftedState?.skip ?? 0);
  const [hasMore, setHasMore] = useState(liftedState?.hasMore ?? false);
  const [loading, setLoading] = useState(false);
  const [error, setError] = useState(false);
  const reqIdRef = useRef(0);
  const skipInitialFetchRef = useRef(Boolean(liftedState && liftedState.items.length > 0));

  useEffect(() => {
    onChangeState?.({ mediaType, selectedKey, genre, items, skip, hasMore });
  }, [mediaType, selectedKey, genre, items, skip, hasMore, onChangeState]);

  const catalogs = useMemo(() => {
    const out: Array<{
      key: string;
      label: string;
      addon: StremioAddon;
      id: string;
      type: string;
      hasGenreExtra: boolean;
      supportsSkip: boolean;
      genres: string[];
    }> = [];
    for (const addon of addons) {
      for (const c of addon.manifest.catalogs || []) {
        if (c.type !== mediaType) continue;
        const genreExtra = c.extra?.find((e) => e.name === "genre");
        const skipExtra = c.extra?.find((e) => e.name === "skip");
        out.push({
          key: `${addon.transportUrl}::${c.type}::${c.id}`,
          label: `${tCatalogTitle(c.name || c.id)} (${addon.manifest.name})`,
          addon,
          id: c.id,
          type: c.type,
          hasGenreExtra: Boolean(genreExtra),
          supportsSkip: Boolean(skipExtra),
          genres: genreExtra?.options?.length ? genreExtra.options : DEFAULT_GENRES,
        });
      }
    }
    return out;
  }, [addons, mediaType, tCatalogTitle]);

  const activeCatalog = useMemo(() => {
    return catalogs.find((c) => c.key === selectedKey) || catalogs[0] || null;
  }, [catalogs, selectedKey]);

  useEffect(() => {
    if (catalogs.length > 0 && !catalogs.some((c) => c.key === selectedKey)) {
      setSelectedKey(catalogs[0].key);
      setGenre("All");
    }
  }, [catalogs, selectedKey]);

  const loadPage = async (reset: boolean) => {
    if (!activeCatalog) return;
    const reqId = ++reqIdRef.current;
    const nextSkip = reset ? 0 : skip;
    setLoading(true);
    setError(false);
    try {
      const extra: Record<string, string> = {};
      if (activeCatalog.hasGenreExtra && genre !== "All") extra.genre = genre;
      if (nextSkip > 0) extra.skip = String(nextSkip);
      const fetched = await fetchCatalog(
        activeCatalog.addon,
        activeCatalog.type,
        activeCatalog.id,
        extra
      );
      if (reqId !== reqIdRef.current) return;
      setItems((prev) => (reset ? fetched : [...prev, ...fetched]));
      setSkip(nextSkip + fetched.length);
      setHasMore(activeCatalog.supportsSkip && fetched.length >= 10);
    } catch {
      if (reqId !== reqIdRef.current) return;
      setError(true);
      if (reset) {
        setItems([]);
        setHasMore(false);
      }
    } finally {
      if (reqId === reqIdRef.current) setLoading(false);
    }
  };

  useEffect(() => {
    if (skipInitialFetchRef.current) {
      skipInitialFetchRef.current = false;
      return;
    }
    loadPage(true);
  }, [activeCatalog?.key, genre]);

  return (
    <div className="page-pad">
      <h1 className="page-heading">{t("discover.title")}</h1>

      <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", marginBottom: 28 }}>
        <div className="settings-tabs" style={{ marginBottom: 0, marginRight: 12 }}>
          <button
            type="button"
            className={`tab-btn ${mediaType === "movie" ? "active" : ""}`}
            onClick={() => {
              setMediaType("movie");
              setGenre("All");
            }}
          >
            {t("nav.movies")}
          </button>
          <button
            type="button"
            className={`tab-btn ${mediaType === "series" ? "active" : ""}`}
            onClick={() => {
              setMediaType("series");
              setGenre("All");
            }}
          >
            {t("common.series")}
          </button>
        </div>

        {catalogs.length > 0 && (
          <TvSelect
            style={{ marginRight: 12, minWidth: 260 }}
            value={activeCatalog?.key || ""}
            options={catalogs.map((c) => ({ value: c.key, label: c.label }))}
            onChange={(val) => {
              setSelectedKey(val);
              setGenre("All");
            }}
          />
        )}

        {activeCatalog?.hasGenreExtra && (
          <TvSelect
            style={{ minWidth: 220 }}
            value={genre}
            options={[
              { value: "All", label: t("discover.genre_all") },
              ...(activeCatalog?.genres || DEFAULT_GENRES).map((g) => ({ value: g, label: tGenre(g) })),
            ]}
            onChange={(val) => setGenre(val)}
          />
        )}
      </div>

      {loading && items.length === 0 ? (
        <div style={{ color: "var(--text-muted)", padding: "40px 0" }}>
          {t("discover.loading")}
        </div>
      ) : error && items.length === 0 ? (
        <div style={{ color: "var(--text-muted)", padding: "40px 0" }}>
          <div style={{ marginBottom: 14 }}>{t("discover.error")}</div>
          <button type="button" className="btn-secondary" onClick={() => loadPage(true)}>
            {t("common.retry")}
          </button>
        </div>
      ) : items.length === 0 ? (
        <div style={{ color: "var(--text-muted)", padding: "40px 0" }}>
          {t("discover.empty")}
        </div>
      ) : (
        <>
          <div style={{ display: "flex", flexWrap: "wrap" }}>
            {items.map((item, i) => (
              <div key={`${item.id}-${i}`} style={{ marginRight: 20, marginBottom: 20 }}>
                <PosterCard
                  item={item}
                  hideRatings={hideRatings}
                  posterRatings={posterRatings}
                  rpdbApiKey={rpdbApiKey}
                  onOpen={onOpenDetails}
                  onPlay={onPlayNow}
                />
              </div>
            ))}
          </div>
          {hasMore && (
            <div style={{ textAlign: "center", marginTop: 28 }}>
              <button
                type="button"
                className="btn-secondary"
                disabled={loading}
                onClick={() => loadPage(false)}
              >
                {loading ? t("common.loading") : t("discover.load_more")}
              </button>
            </div>
          )}
        </>
      )}
    </div>
  );
};
