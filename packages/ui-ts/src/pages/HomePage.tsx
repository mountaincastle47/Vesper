import React, { useCallback, useEffect, useMemo, useState } from "react";
import { Info, ListFilter, Play, Star, X } from "lucide-react";
import { PosterCard } from "../components/PosterCard";
import { useI18n } from "../i18n";
import { formatCatalogRailTitle } from "@vesper/core/stremio";
import type { MetaPreview } from "@vesper/core/types";

export interface CatalogRail {
  title: string;
  items: MetaPreview[];
}

export type HomeCategoryFilter = "all" | "movie" | "series";

interface Props {
  heading?: string;
  showCategoryFilter?: boolean;
  showOkHint?: boolean;
  topPadding?: string;
  hero: MetaPreview | null;
  heroItems?: MetaPreview[];
  hideHero?: boolean;
  hideRatings?: boolean;
  posterRatings?: boolean;
  rpdbApiKey?: string;
  continueWatching: MetaPreview[];
  rails: CatalogRail[];
  loading: boolean;
  onRetry?: () => void;
  onOpenDetails: (item: MetaPreview) => void;
  onPlayNow: (item: MetaPreview) => void;
  onShowSources: (item: MetaPreview) => void;
  onRemoveContinue?: (item: MetaPreview) => void;
  onContinueMenu?: (item: MetaPreview) => void;
}

function resolveRailDisplayTitle(rail: CatalogRail): string {
  const hasMovie = rail.items.some((x) => x.type === "movie");
  const hasSeries = rail.items.some((x) => x.type === "series");
  const inferredType = hasMovie && !hasSeries ? "movie" : hasSeries && !hasMovie ? "series" : undefined;
  return formatCatalogRailTitle(rail.title, inferredType);
}

function inferRailTypeLabel(rail: CatalogRail, t: (k: any) => string): string {
  const titleLower = rail.title.toLowerCase();
  if (titleLower.includes("movie") || titleLower.includes("film")) return t("nav.movies");
  if (titleLower.includes("series") || titleLower.includes("show") || titleLower.includes("tv")) {
    return t("common.series");
  }
  const hasMovie = rail.items.some((x) => x.type === "movie");
  const hasSeries = rail.items.some((x) => x.type === "series");
  if (hasMovie && !hasSeries) return t("nav.movies");
  if (hasSeries && !hasMovie) return t("common.series");
  return "";
}

export const HomePage: React.FC<Props> = ({
  heading,
  showCategoryFilter,
  showOkHint = true,
  topPadding = "96px 56px 12px",
  hero,
  hideHero,
  hideRatings,
  posterRatings,
  rpdbApiKey,
  continueWatching,
  rails,
  loading,
  onRetry,
  onOpenDetails,
  onPlayNow,
  onShowSources,
  onRemoveContinue,
  onContinueMenu,
}) => {
  const { lang, t, tGenre, tCatalogTitle } = useI18n();
  const fmtRuntime = (rt?: string) => (rt && lang === "ko" ? rt.replace(/\s*min(?:utes?|s)?\b/gi, "분") : rt);

  const [categoryFilter, setCategoryFilter] = useState<HomeCategoryFilter>("all");
  const [logoFailed, setLogoFailed] = useState(false);

  const filteredCw = useMemo(
    () =>
      categoryFilter === "all"
        ? continueWatching
        : continueWatching.filter((item) => item.type === categoryFilter),
    [continueWatching, categoryFilter]
  );

  const filteredRails = useMemo(() => {
    if (categoryFilter === "all") return rails;
    return rails
      .map((rail) => ({
        ...rail,
        items: rail.items.filter((item) => item.type === categoryFilter),
      }))
      .filter((rail) => rail.items.length > 0);
  }, [rails, categoryFilter]);

  const firstItem =
    filteredCw[0] || (filteredRails[0] && filteredRails[0].items[0]) || (categoryFilter === "all" ? hero : null) || null;
  const [focusedItem, setFocusedItem] = useState<MetaPreview | null>(firstItem);
  const [backdropUrl, setBackdropUrl] = useState<string | undefined>(
    firstItem ? firstItem.background || firstItem.poster : undefined
  );

  useEffect(() => {
    setFocusedItem((prev) => {
      if (prev) {
        const freshCw = filteredCw.find((x) => x.id === prev.id);
        if (freshCw) return freshCw;
        for (const r of filteredRails) {
          const freshRailItem = r.items.find((x) => x.id === prev.id);
          if (freshRailItem) return freshRailItem;
        }
      }
      return firstItem;
    });
  }, [heading, categoryFilter, firstItem, filteredCw, filteredRails]);

  const activeHero = hideHero ? null : focusedItem || firstItem;
  const desiredBackdrop = activeHero ? activeHero.background || activeHero.poster : undefined;

  useEffect(() => {
    setLogoFailed(false);
  }, [activeHero?.id, activeHero?.logo]);

  useEffect(() => {
    if (!desiredBackdrop) {
      setBackdropUrl(undefined);
      return;
    }
    const id = window.setTimeout(() => {
      setBackdropUrl(desiredBackdrop);
    }, 120);
    return () => window.clearTimeout(id);
  }, [desiredBackdrop]);

  const handleFocusItem = useCallback((item: MetaPreview) => {
    setFocusedItem(item);
  }, []);

  const handleRemoveContinueSafe = useCallback(
    (item: MetaPreview) => {
      if (!onRemoveContinue) return;
      const cwIdx = filteredCw.findIndex((x) => x.id === item.id);
      const nextTargetId =
        cwIdx >= 0
          ? filteredCw[cwIdx + 1]?.id || filteredCw[cwIdx - 1]?.id || filteredRails[0]?.items[0]?.id
          : undefined;
      onRemoveContinue(item);
      window.setTimeout(() => {
        if (nextTargetId) {
          const el = document.querySelector<HTMLElement>(`.poster-card[data-item-id="${CSS.escape ? CSS.escape(nextTargetId) : nextTargetId}"]`);
          if (el) {
            el.focus();
            return;
          }
        }
        const fallback = document.querySelector<HTMLElement>(".browse-hero .btn-primary, .poster-card");
        fallback?.focus();
      }, 40);
    },
    [onRemoveContinue, filteredCw, filteredRails]
  );

  const hasAnyCards = filteredCw.length > 0 || filteredRails.some((r) => r.items.length > 0);

  const heroKickerText = useMemo(() => {
    if (!activeHero) return "";
    if (activeHero._progress) {
      const hasEp =
        activeHero._progress.season !== undefined && activeHero._progress.episode !== undefined;
      const ep = hasEp
        ? ` · S${activeHero._progress.season} E${activeHero._progress.episode}`
        : activeHero.type === "movie"
        ? ` · ${t("common.movie")}`
        : ` · ${t("common.series")}`;
      return `${t("home.continue_watching")}${ep}`;
    }
    if (heading) return heading;
    const kind = activeHero.type === "movie" ? t("common.movie") : t("common.series");
    return `${t("common.featured")} · ${kind}`;
  }, [activeHero, heading, t]);

  return (
    <div className="browse-stage-root">
      {!hideHero && (
        <div className="browse-backdrop" aria-hidden="true">
          {backdropUrl && (
            <img className="browse-backdrop-img" src={backdropUrl} alt="" decoding="async" />
          )}
          <div className="browse-backdrop-shade" />
        </div>
      )}

      {showCategoryFilter && (
        <div className="home-filter-bar" role="tablist" aria-label={t("common.category_filter")}>
          {(
            [
              { id: "all", label: t("common.all") },
              { id: "movie", label: t("nav.movies") },
              { id: "series", label: t("common.series") },
            ] as Array<{ id: HomeCategoryFilter; label: string }>
          ).map((pill) => (
            <button
              key={pill.id}
              type="button"
              role="tab"
              aria-selected={categoryFilter === pill.id}
              className={`home-filter-pill ${categoryFilter === pill.id ? "active" : ""}`}
              onClick={() => setCategoryFilter(pill.id)}
            >
              {pill.label}
            </button>
          ))}
        </div>
      )}

      {activeHero ? (
        <section className={`browse-hero ${showCategoryFilter ? "with-filter-bar" : ""}`}>
          <div className="hero-info">
            {heroKickerText && (
              <div className="hero-kicker hero-kicker-badge">
                <span className="hero-kicker-dot" />
                <span>{heroKickerText}</span>
              </div>
            )}
            <div className="hero-brand-slot">
              {activeHero.logo && !logoFailed ? (
                <img
                  className="hero-logo"
                  src={activeHero.logo}
                  alt={activeHero.name}
                  decoding="async"
                  onError={() => setLogoFailed(true)}
                />
              ) : (
                <h1 className="hero-title">{activeHero.name}</h1>
              )}
            </div>
            <div className="hero-meta">
              {activeHero.releaseInfo && <span>{activeHero.releaseInfo}</span>}
              {activeHero.runtime && <span>· {fmtRuntime(activeHero.runtime)}</span>}
              {!hideRatings && activeHero.imdbRating && (
                <span className="rating-pill">
                  <Star size={12} fill="#F3D9B1" color="#F3D9B1" /> IMDb {activeHero.imdbRating}
                </span>
              )}
              {activeHero.genres &&
                activeHero.genres.slice(0, 3).map((g) => (
                  <span key={g} className="badge-chip">
                    {tGenre(g)}
                  </span>
                ))}
            </div>
            <p className="hero-desc">
              {activeHero.description
                ? activeHero.description.replace(/<br\s*\/?>/gi, " ").replace(/<[^>]+>/g, "")
                : "\u00A0"}
            </p>
            <div className="btn-row">
              <button type="button" className="btn-primary" onClick={() => onPlayNow(activeHero)}>
                <Play size={15} fill="currentColor" />
                {activeHero._progress ? t("common.resume") : t("common.play")}
              </button>
              <button type="button" className="btn-secondary" onClick={() => onShowSources(activeHero)}>
                <ListFilter size={15} /> {t("common.sources")}
              </button>
              <button type="button" className="btn-secondary" onClick={() => onOpenDetails(activeHero)}>
                <Info size={15} /> {t("common.details")}
              </button>
              {activeHero._progress && onRemoveContinue && (
                <button
                  type="button"
                  className="btn-secondary"
                  aria-label={t("cw.remove")}
                  title={t("cw.remove")}
                  onClick={() => handleRemoveContinueSafe(activeHero)}
                >
                  <X size={15} /> {t("common.remove")}
                </button>
              )}
              {showOkHint && <span className="browse-hero-hint">{t("home.ok_to_open")}</span>}
            </div>
          </div>
        </section>
      ) : (
        <div style={{ padding: topPadding, position: "relative", zIndex: 2 }}>
          <h1 className="page-heading">{heading || t("nav.home")}</h1>
        </div>
      )}

      <CatalogRailsSection
        continueWatching={filteredCw}
        rails={filteredRails}
        loading={loading}
        hasAnyCards={hasAnyCards}
        categoryFilter={categoryFilter}
        hideRatings={hideRatings}
        posterRatings={posterRatings}
        rpdbApiKey={rpdbApiKey}
        onFocusItem={handleFocusItem}
        onOpenDetails={onOpenDetails}
        onPlayNow={onPlayNow}
        onShowSources={onShowSources}
        onRemoveContinue={onRemoveContinue ? handleRemoveContinueSafe : undefined}
        onContinueMenu={onContinueMenu}
        onRetry={onRetry}
        t={t}
        tCatalogTitle={tCatalogTitle}
      />
    </div>
  );
};

interface RailsSectionProps {
  continueWatching: MetaPreview[];
  rails: CatalogRail[];
  loading: boolean;
  hasAnyCards: boolean;
  categoryFilter: HomeCategoryFilter;
  hideRatings?: boolean;
  posterRatings?: boolean;
  rpdbApiKey?: string;
  onFocusItem: (item: MetaPreview) => void;
  onOpenDetails: (item: MetaPreview) => void;
  onPlayNow: (item: MetaPreview) => void;
  onShowSources: (item: MetaPreview) => void;
  onRemoveContinue?: (item: MetaPreview) => void;
  onContinueMenu?: (item: MetaPreview) => void;
  onRetry?: () => void;
  t: (k: any, v?: any) => string;
  tCatalogTitle: (title: string) => string;
}

const CatalogRailsSection: React.FC<RailsSectionProps> = React.memo(
  ({
    continueWatching,
    rails,
    loading,
    hasAnyCards,
    categoryFilter,
    hideRatings,
    posterRatings,
    rpdbApiKey,
    onFocusItem,
    onOpenDetails,
    onPlayNow,
    onShowSources,
    onRemoveContinue,
    onContinueMenu,
    onRetry,
    t,
    tCatalogTitle,
  }) => (
    <div className="rails-container">
      {loading && !hasAnyCards && (
        <div style={{ color: "var(--text-muted)", padding: "24px 0" }}>
          {t("home.loading_catalogs")}
        </div>
      )}

      {!loading && !hasAnyCards && (
        <div style={{ color: "var(--text-muted)", padding: "36px 0" }}>
          <div style={{ marginBottom: 14 }}>
            {categoryFilter !== "all" ? t("home.empty_filter") : t("home.empty_offline")}
          </div>
          {onRetry && categoryFilter === "all" && (
            <button type="button" className="btn-secondary" onClick={onRetry}>
              {t("common.retry")}
            </button>
          )}
        </div>
      )}

      {continueWatching.length > 0 && (
        <section className="rail-section">
          <div className="rail-header">
            <div className="rail-header-left">
              <h2 className="rail-title">{t("home.continue_watching")}</h2>
              <span className="rail-meta-pill">{Math.min(continueWatching.length, 20)}</span>
            </div>
          </div>
          <div className="rail-scroll">
            {continueWatching.slice(0, 20).map((item, idx) => (
              <PosterCard
                key={`cw-${item.id}`}
                item={item}
                wide={true}
                autoFocus={idx === 0}
                hideRatings={hideRatings}
                posterRatings={posterRatings}
                rpdbApiKey={rpdbApiKey}
                onFocusItem={onFocusItem}
                onOpen={onOpenDetails}
                onPlay={onPlayNow}
                onLongPress={onContinueMenu || onShowSources}
                onRemoveContinue={onRemoveContinue}
              />
            ))}
          </div>
        </section>
      )}

      {rails.map((rail, rIdx) => {
        const displayTitle = resolveRailDisplayTitle(rail);
        const typeLabel = inferRailTypeLabel(rail, t);
        const visibleCount = Math.min(rail.items.length, 20);
        return (
          <section key={`${rail.title}-${rIdx}`} className="rail-section">
            <div className="rail-header">
              <div className="rail-header-left">
                <h2 className="rail-title">{tCatalogTitle(displayTitle)}</h2>
                {typeLabel && <span className="rail-type-pill">{typeLabel}</span>}
                <span className="rail-meta-pill">{visibleCount}</span>
              </div>
            </div>
            <div className="rail-scroll">
              {rail.items.slice(0, 20).map((item, cIdx) => (
                <PosterCard
                  key={`${rIdx}-${item.id}`}
                  item={item}
                  autoFocus={continueWatching.length === 0 && rIdx === 0 && cIdx === 0}
                  hideRatings={hideRatings}
                  posterRatings={posterRatings}
                  rpdbApiKey={rpdbApiKey}
                  onFocusItem={onFocusItem}
                  onOpen={onOpenDetails}
                  onPlay={onPlayNow}
                  onLongPress={onShowSources}
                />
              ))}
            </div>
          </section>
        );
      })}
    </div>
  )
);
