import React, { useEffect, useMemo, useState } from "react";
import { Search, X } from "lucide-react";
import { PosterCard } from "../components/PosterCard";
import { TvSelect } from "../components/TvSelect";
import { useI18n } from "../i18n";
import type { MetaPreview } from "@vesper/core/types";

export type LibrarySortBy = "recent" | "title" | "year" | "rating";

export interface LibraryState {
  query: string;
  typeFilter: "all" | "movie" | "series";
  genreFilter: string;
  decadeFilter: string;
  sortBy: LibrarySortBy;
}

interface Props {
  items: MetaPreview[];
  hideRatings?: boolean;
  posterRatings?: boolean;
  rpdbApiKey?: string;
  state?: LibraryState;
  onChangeState?: (next: LibraryState) => void;
  onOpenDetails: (item: MetaPreview) => void;
  onPlayNow: (item: MetaPreview) => void;
}

export const LibraryPage: React.FC<Props> = ({
  items,
  hideRatings,
  posterRatings,
  rpdbApiKey,
  state: liftedState,
  onChangeState,
  onOpenDetails,
  onPlayNow,
}) => {
  const { lang, t, tGenre } = useI18n();
  const [query, setQuery] = useState(liftedState?.query ?? "");
  const [typeFilter, setTypeFilter] = useState<"all" | "movie" | "series">(liftedState?.typeFilter ?? "all");
  const [genreFilter, setGenreFilter] = useState<string>(liftedState?.genreFilter ?? "All");
  const [decadeFilter, setDecadeFilter] = useState<string>(liftedState?.decadeFilter ?? "All");
  const [sortBy, setSortBy] = useState<LibrarySortBy>(liftedState?.sortBy ?? "recent");

  useEffect(() => {
    onChangeState?.({ query, typeFilter, genreFilter, decadeFilter, sortBy });
  }, [query, typeFilter, genreFilter, decadeFilter, sortBy, onChangeState]);

  const genres = useMemo(() => {
    const s = new Set<string>();
    items.forEach((it) => it.genres?.forEach((g) => s.add(g)));
    return ["All", ...Array.from(s).sort()];
  }, [items]);

  const decades = useMemo(() => {
    const s = new Set<string>();
    items.forEach((it) => {
      const m = (it.releaseInfo || String(it.year || "")).match(/\d{4}/);
      if (m) {
        const dec = `${Math.floor(parseInt(m[0], 10) / 10) * 10}s`;
        s.add(dec);
      }
    });
    return ["All", ...Array.from(s).sort().reverse()];
  }, [items]);

  useEffect(() => {
    if (genreFilter !== "All" && !genres.includes(genreFilter)) setGenreFilter("All");
  }, [genres, genreFilter]);

  useEffect(() => {
    if (decadeFilter !== "All" && !decades.includes(decadeFilter)) setDecadeFilter("All");
  }, [decades, decadeFilter]);

  const formatDecade = (d: string) => {
    if (d === "All") return t("common.all");
    return lang === "ko" ? `${d.replace(/s$/i, "")}년대` : d;
  };

  const filtered = useMemo(() => {
    const q = query.trim().toLowerCase();
    const list = items.filter((it) => {
      if (typeFilter !== "all" && it.type !== typeFilter) return false;
      if (genreFilter !== "All" && !it.genres?.includes(genreFilter)) return false;
      if (decadeFilter !== "All") {
        const m = (it.releaseInfo || String(it.year || "")).match(/\d{4}/);
        if (!m) return false;
        const dec = `${Math.floor(parseInt(m[0], 10) / 10) * 10}s`;
        if (dec !== decadeFilter) return false;
      }
      if (q) {
        const hay = [it.name, it.releaseInfo || "", String(it.year || ""), ...(it.genres || [])]
          .join(" ")
          .toLowerCase();
        if (!hay.includes(q)) return false;
      }
      return true;
    });
    if (sortBy === "title") {
      return [...list].sort((a, b) => a.name.localeCompare(b.name));
    }
    if (sortBy === "year") {
      const yr = (it: MetaPreview) => parseInt((it.releaseInfo || String(it.year || "")).match(/\d{4}/)?.[0] || "0", 10);
      return [...list].sort((a, b) => yr(b) - yr(a));
    }
    if (sortBy === "rating") {
      const rt = (it: MetaPreview) => parseFloat(it.imdbRating || "0") || 0;
      return [...list].sort((a, b) => rt(b) - rt(a));
    }
    return list;
  }, [items, query, typeFilter, genreFilter, decadeFilter, sortBy]);

  const hasFilters = Boolean(query.trim() || typeFilter !== "all" || genreFilter !== "All" || decadeFilter !== "All");

  return (
    <div className="page-pad">
      <h1 className="page-heading">{t("library.title")}</h1>

      <div style={{ display: "flex", flexWrap: "wrap", alignItems: "center", marginBottom: 28 }}>
        <div style={{ position: "relative", minWidth: 240, marginRight: 12 }}>
          <Search
            size={15}
            style={{ position: "absolute", left: 11, top: "50%", transform: "translateY(-50%)", opacity: 0.55 }}
          />
          <input
            className="input-field"
            style={{ width: "100%", paddingLeft: 32, paddingRight: 28, fontSize: 13.5 }}
            placeholder={t("library.placeholder")}
            value={query}
            onChange={(e) => setQuery(e.target.value)}
          />
          {query && (
            <button
              type="button"
              onClick={() => setQuery("")}
              title={t("common.clear_search")}
              style={{
                position: "absolute",
                right: 8,
                top: "50%",
                transform: "translateY(-50%)",
                background: "transparent",
                border: "none",
                color: "var(--text-muted)",
                cursor: "pointer",
                padding: 2,
              }}
            >
              <X size={14} />
            </button>
          )}
        </div>

        <div className="settings-tabs" style={{ marginBottom: 0, marginRight: 12 }}>
          {(["all", "movie", "series"] as const).map((tKey) => (
            <button
              key={tKey}
              type="button"
              className={`tab-btn ${typeFilter === tKey ? "active" : ""}`}
              onClick={() => setTypeFilter(tKey)}
            >
              {tKey === "all" ? t("common.all") : tKey === "movie" ? t("nav.movies") : t("common.series")}
            </button>
          ))}
        </div>

        <TvSelect
          style={{ marginRight: 12, minWidth: 200 }}
          value={genreFilter}
          options={genres.map((g) => ({
            value: g,
            label: t("library.genre_prefix", { genre: g === "All" ? t("common.all") : tGenre(g) }),
          }))}
          onChange={(val) => setGenreFilter(val)}
        />

        <TvSelect
          style={{ marginRight: 12, minWidth: 185 }}
          value={decadeFilter}
          options={decades.map((d) => ({
            value: d,
            label: t("library.decade_prefix", { decade: formatDecade(d) }),
          }))}
          onChange={(val) => setDecadeFilter(val)}
        />

        <TvSelect
          style={{ minWidth: 200 }}
          value={sortBy}
          options={[
            { value: "recent", label: t("library.sort_recent") },
            { value: "title", label: t("library.sort_title") },
            { value: "year", label: t("library.sort_year") },
            { value: "rating", label: t("library.sort_rating") },
          ]}
          onChange={(val) => setSortBy(val as LibrarySortBy)}
        />
      </div>

      {filtered.length === 0 ? (
        <div style={{ color: "var(--text-muted)", padding: "40px 0" }}>
          {items.length === 0 && !hasFilters ? t("library.empty_all") : t("library.empty")}
        </div>
      ) : (
        <div style={{ display: "flex", flexWrap: "wrap" }}>
          {filtered.map((item) => (
            <div key={item.id} style={{ marginRight: 20, marginBottom: 20 }}>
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
      )}
    </div>
  );
};
