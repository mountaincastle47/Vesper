import React, { useEffect, useMemo, useState } from "react";
import { ArrowLeft, Bookmark, Check, ListFilter, Play, Search, Star, X } from "lucide-react";
import { extractFilmGlow } from "@vesper/core/ambientGlow";
import { useI18n } from "../i18n";
import { fetchEnrichedMetadata, filterShownRatings } from "@vesper/core/metadata";
import { computeSafeResumeSecs, fetchMeta, parseVideoId, resolveCanonicalMetaDetail } from "@vesper/core/stremio";
import type {
  EnrichedMetadata,
  MetaDetail,
  MetaPreview,
  ProfileSettings,
  StremioAddon,
  VideoEpisode,
} from "@vesper/core/types";

interface Props {
  preview: MetaPreview;
  addons: StremioAddon[];
  settings: ProfileSettings;
  inLibrary: boolean;
  watchedVideoIds?: Set<string>;
  backButtonTop?: number;
  onToggleLibrary: (item: MetaDetail | MetaPreview) => void;
  onMarkWatched?: (item: MetaDetail | MetaPreview, videoIds: string[], watched: boolean) => void;
  onRemoveContinue?: (item: MetaDetail | MetaPreview) => void;
  onPlay: (item: MetaPreview, videoId?: string, episodeLabel?: string) => void;
  onShowSources: (item: MetaPreview, videoId?: string, episodeLabel?: string) => void;
  onBack: () => void;
}

export const DetailsPage: React.FC<Props> = ({
  preview,
  addons,
  settings,
  inLibrary,
  watchedVideoIds,
  backButtonTop = 90,
  onToggleLibrary,
  onMarkWatched,
  onRemoveContinue,
  onPlay,
  onShowSources,
  onBack,
}) => {
  const { lang, t } = useI18n();
  const fmtRuntime = (rt?: string) => (rt && lang === "ko" ? rt.replace(/\s*min(?:utes?|s)?\b/gi, "분") : rt);
  const [detail, setDetail] = useState<MetaDetail>(preview);
  const [enriched, setEnriched] = useState<EnrichedMetadata | null>(null);
  const [glow, setGlow] = useState("rgba(107, 138, 255, 0.24)");
  const [selectedSeason, setSelectedSeason] = useState<number>(1);
  const [episodeQuery, setEpisodeQuery] = useState("");
  const [logoFailed, setLogoFailed] = useState(false);
  const [explicitUnwatched, setExplicitUnwatched] = useState<Set<string>>(() => new Set());

  const progress = preview._progress;
  const resumeVideoId = progress?.videoId;
  const parsedResume = useMemo(() => parseVideoId(resumeVideoId), [resumeVideoId]);
  const resumeSeason = progress?.season ?? parsedResume.season;
  const resumeEpisode = progress?.episode ?? parsedResume.episode;
  const safeResumeSecs = computeSafeResumeSecs(progress, resumeVideoId);
  const resumePct =
    progress && !progress.nextEpisodePending && progress.duration > 0
      ? Math.min(100, Math.round((progress.timeOffset / progress.duration) * 100))
      : 0;

  const fmtShortTime = (sec: number) => {
    const s = Math.max(0, Math.floor(sec));
    const h = Math.floor(s / 3600);
    const m = Math.floor((s % 3600) / 60);
    const rem = s % 60;
    return h > 0
      ? `${h}:${String(m).padStart(2, "0")}:${String(rem).padStart(2, "0")}`
      : `${m}:${String(rem).padStart(2, "0")}`;
  };

  useEffect(() => {
    setDetail(preview);
    setEnriched(null);
    setEpisodeQuery("");
    setLogoFailed(false);
    setExplicitUnwatched(new Set());
  }, [preview.id]);

  useEffect(() => {
    setDetail((prev) => ({ ...prev, _progress: preview._progress }));
  }, [preview._progress]);

  useEffect(() => {
    let cancelled = false;
    fetchMeta(addons, preview.type, preview.id).then((m) => {
      if (!cancelled && m) {
        setDetail(resolveCanonicalMetaDetail(preview, m));
        const hasResumeSeason =
          resumeSeason !== undefined && m.videos?.some((v) => v.season === resumeSeason);
        const firstSeason = m.videos?.find((v) => (v.season ?? 0) > 0)?.season ?? m.videos?.[0]?.season ?? 1;
        setSelectedSeason(hasResumeSeason ? resumeSeason! : firstSeason);
      }
    });
    return () => {
      cancelled = true;
    };
  }, [preview.id, preview.type, addons, resumeSeason]);

  useEffect(() => {
    let cancelled = false;
    const isAnime =
      preview.genres?.some((g) => g.toLowerCase() === "anime") ||
      preview.id.startsWith("kitsu:") ||
      preview.id.startsWith("mal:");

    fetchEnrichedMetadata({
      imdbId: detail.imdb_id || detail.id,
      type: preview.type,
      title: detail.name,
      tmdbApiKey: settings.tmdbApiKey,
      mdblistApiKey: settings.mdblistApiKey,
      language: settings.metadataLanguage,
      isAnime,
    }).then((e) => {
      if (!cancelled) setEnriched(e);
    });

    extractFilmGlow(detail.background || detail.poster).then((g) => {
      if (!cancelled) setGlow(g);
    });
    return () => {
      cancelled = true;
    };
  }, [detail.id, detail.imdb_id, detail.background, settings.tmdbApiKey, settings.mdblistApiKey, settings.metadataLanguage]);

  const seasons = useMemo(() => {
    const set = new Set<number>();
    for (const v of detail.videos || []) {
      if (typeof v.season === "number") set.add(v.season);
    }
    return Array.from(set).sort((a, b) => a - b);
  }, [detail.videos]);

  const seasonEpisodes = useMemo(() => {
    return (detail.videos || [])
      .filter((v) => (v.season ?? 1) === selectedSeason)
      .sort((a, b) => (a.episode ?? a.number ?? 0) - (b.episode ?? b.number ?? 0));
  }, [detail.videos, selectedSeason]);

  const displayTitle = enriched?.localizedTitle || detail.name;
  const displayDesc = enriched?.localizedOverview || detail.description;
  const shownRatings = useMemo(
    () => filterShownRatings(settings.ratingsDisplay, detail.imdbRating, enriched?.ratings),
    [settings.ratingsDisplay, detail.imdbRating, enriched?.ratings]
  );

  const resolvePrimaryTargetEpisode = (): VideoEpisode | undefined => {
    if (detail.videos?.length) {
      if (resumeVideoId) {
        const byId = detail.videos.find((v) => v.id === resumeVideoId);
        if (byId) return byId;
      }
      if (resumeSeason !== undefined && resumeEpisode !== undefined) {
        const byNum = detail.videos.find(
          (v) => (v.season ?? 1) === resumeSeason && (v.episode ?? v.number) === resumeEpisode
        );
        if (byNum) return byNum;
      }
      if (seasonEpisodes.length > 0) return seasonEpisodes[0];
      return detail.videos.find((v) => (v.season ?? 1) >= 1) || detail.videos[0];
    }
    return undefined;
  };

  const playTargetEpisode = (ep?: VideoEpisode) => {
    const target = ep || resolvePrimaryTargetEpisode();
    if (target) {
      const epNum = target.episode ?? target.number ?? 1;
      const epName = target.title || target.name || "";
      onPlay(
        detail,
        target.id,
        `S${target.season ?? 1} · E${epNum}${epName ? ` — ${epName}` : ""}`
      );
    } else if (resumeVideoId) {
      onPlay(detail, resumeVideoId);
    } else {
      onPlay(detail);
    }
  };

  const displayedEpisodes = useMemo(() => {
    const q = episodeQuery.trim().toLowerCase();
    if (!q) return seasonEpisodes;
    return (detail.videos || []).filter((ep) => {
      const s = ep.season ?? 1;
      const n = ep.episode ?? ep.number ?? 1;
      const code = `s${s}e${n}`;
      const codePad = `s${String(s).padStart(2, "0")}e${String(n).padStart(2, "0")}`;
      const text = [
        ep.title || "",
        ep.name || "",
        ep.overview || "",
        code,
        codePad,
        `e${n}`,
      ]
        .join(" ")
        .toLowerCase();
      return text.includes(q);
    });
  }, [episodeQuery, seasonEpisodes, detail.videos]);

  return (
    <div style={{ "--glow": glow } as React.CSSProperties}>
      <section className="hero-stage" style={{ minHeight: 540 }}>
        {(detail.background || detail.poster) && (
          <img
            className="hero-backdrop"
            src={detail.background || detail.poster}
            alt={displayTitle}
          />
        )}
        <div className="hero-glow" />

        <button
          type="button"
          className="btn-secondary"
          style={{ position: "absolute", top: backButtonTop, left: 56, zIndex: 5, padding: "8px 16px" }}
          onClick={onBack}
        >
          <ArrowLeft size={16} /> {t("common.back")}
        </button>

        <div className="hero-info" style={{ maxWidth: 680 }}>
          {detail.logo && !logoFailed ? (
            <img
              className="hero-logo"
              src={detail.logo}
              alt={displayTitle}
              onError={() => setLogoFailed(true)}
            />
          ) : (
            <h1 className="hero-title">{displayTitle}</h1>
          )}

          <div className="hero-meta">
            {detail.releaseInfo && <span>{detail.releaseInfo}</span>}
            {detail.runtime && <span>· {fmtRuntime(detail.runtime)}</span>}
            {shownRatings.map((r) => (
              <span key={r.label} className="rating-pill">
                <Star size={12} fill="#fbbf24" color="#fbbf24" /> {r.label} {r.value}
              </span>
            ))}
          </div>

          {displayDesc && <p className="hero-desc" style={{ WebkitLineClamp: 4 }}>{displayDesc}</p>}

          <div className="btn-row">
            <button type="button" className="btn-primary" data-autofocus="true" onClick={() => playTargetEpisode()}>
              <Play size={16} fill="currentColor" />
              {progress && !progress.nextEpisodePending && safeResumeSecs > 0
                ? resumeSeason !== undefined && resumeEpisode !== undefined
                  ? t("details.resume_ep", { s: resumeSeason, e: resumeEpisode, time: fmtShortTime(safeResumeSecs) })
                  : t("details.resume_time", { time: fmtShortTime(safeResumeSecs) })
                : progress?.nextEpisodePending && resumeSeason !== undefined && resumeEpisode !== undefined
                ? t("details.play_ep", { s: resumeSeason, e: resumeEpisode })
                : t("common.play")}
            </button>
            <button
              type="button"
              className="btn-secondary"
              onClick={() => {
                const targetEp = resolvePrimaryTargetEpisode();
                const epLabel = targetEp
                  ? `S${targetEp.season ?? 1} · E${targetEp.episode ?? targetEp.number ?? 1}`
                  : undefined;
                onShowSources(detail, targetEp?.id || resumeVideoId, epLabel);
              }}
            >
              <ListFilter size={16} /> {t("common.sources")}
            </button>
            <button className="btn-secondary" onClick={() => onToggleLibrary(detail)}>
              {inLibrary ? <Check size={16} /> : <Bookmark size={16} />}
              {inLibrary ? t("details.in_library") : t("details.add_library")}
            </button>
            {progress && onRemoveContinue && (
              <button
                type="button"
                className="btn-secondary"
                onClick={() => onRemoveContinue(detail)}
              >
                <X size={16} /> {t("cw.remove")}
              </button>
            )}
            {onMarkWatched && detail.type === "movie" && (() => {
              const movieWatched = Boolean(watchedVideoIds?.has(detail.id));
              return (
                <button
                  className="btn-secondary"
                  onClick={() => onMarkWatched(detail, [detail.id], !movieWatched)}
                >
                  <Check size={16} />
                  {movieWatched ? t("details.watched") : t("details.mark_watched")}
                </button>
              );
            })()}
          </div>
        </div>
      </section>

      <div className="rails-container">
        {(enriched?.networks.length || enriched?.studios.length) ? (
          <div style={{ display: "flex", flexWrap: "wrap" }}>
            {enriched.networks.map((n) => (
              <span key={n} className="badge-chip" style={{ marginRight: 8, marginBottom: 6 }}>
                {t("details.network", { name: n })}
              </span>
            ))}
            {enriched.studios.map((s) => (
              <span key={s} className="badge-chip" style={{ marginRight: 8, marginBottom: 6 }}>
                {t("details.studio", { name: s })}
              </span>
            ))}
          </div>
        ) : null}

        {/* Episodes */}
        {seasons.length > 0 && (
          <div>
            <div className="rail-header" style={{ justifyContent: "space-between", flexWrap: "wrap" }}>
              <div style={{ display: "flex", alignItems: "center", flexWrap: "wrap", flex: 1 }}>
                <h2 className="rail-title" style={{ marginRight: 16 }}>{t("details.episodes")}</h2>
                <div style={{ display: "flex", flexWrap: "wrap" }}>
                  {seasons.map((s) => {
                    const isResumeSeason = resumeSeason === s;
                    const isSelected = selectedSeason === s && !episodeQuery.trim();
                    return (
                      <button
                        key={s}
                        className={`tab-btn ${isSelected ? "active" : ""}`}
                        style={{
                          padding: "5px 12px",
                          fontSize: 12.5,
                          display: "inline-flex",
                          alignItems: "center",
                          marginRight: 6,
                          marginBottom: 6,
                          borderColor: isResumeSeason && !isSelected ? "rgba(243, 244, 247, 0.72)" : undefined,
                          color: isResumeSeason && !isSelected ? "#f3f4f7" : undefined,
                        }}
                        onClick={() => {
                          setEpisodeQuery("");
                          setSelectedSeason(s);
                        }}
                      >
                        <span>{s === 0 ? t("details.specials") : t("details.season_n", { n: s })}</span>
                        {isResumeSeason && (
                          <span
                            style={{
                              fontSize: 10.5,
                              fontWeight: 700,
                              padding: "1px 6px",
                              borderRadius: 999,
                              background: isSelected ? "#0b0c0f" : "#f3f4f7",
                              color: isSelected ? "#f3f4f7" : "#0b0c0f",
                            }}
                          >
                            {resumeEpisode !== undefined ? `E${resumeEpisode}` : t("details.stopped_here")}
                          </span>
                        )}
                      </button>
                    );
                  })}
                </div>
                {onMarkWatched && seasonEpisodes.length > 0 && (() => {
                  const seasonIds = seasonEpisodes.map((e) => e.id);
                  const allWatched = seasonIds.every((id) => watchedVideoIds?.has(id));
                  return (
                    <button
                      className="btn-secondary"
                      style={{ padding: "5px 12px", fontSize: 12 }}
                      onClick={() => onMarkWatched(detail, seasonIds, !allWatched)}
                    >
                      <Check size={13} style={{ marginRight: 4 }} />
                      {allWatched ? t("details.mark_season_unwatched") : t("details.mark_season_watched")}
                    </button>
                  );
                })()}
              </div>

              <div style={{ position: "relative", minWidth: 250 }}>
                <Search
                  size={15}
                  style={{ position: "absolute", left: 11, top: "50%", transform: "translateY(-50%)", opacity: 0.55 }}
                />
                <input
                  className="input-field"
                  style={{ width: "100%", paddingLeft: 32, paddingRight: 28, paddingTop: 7, paddingBottom: 7, fontSize: 13 }}
                  placeholder={t("details.search_episodes")}
                  value={episodeQuery}
                  onChange={(e) => setEpisodeQuery(e.target.value)}
                />
                {episodeQuery && (
                  <button
                    type="button"
                    aria-label={t("common.clear_search")}
                    title={t("common.clear_search")}
                    onClick={() => setEpisodeQuery("")}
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
            </div>

            {episodeQuery.trim() && displayedEpisodes.length === 0 && (
              <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginBottom: 12 }}>
                {t("details.no_episodes_match", { query: episodeQuery })}
              </div>
            )}

            <div style={{ display: "grid", gridTemplateColumns: "repeat(auto-fill, minmax(300px, 1fr))", gridGap: 14 }}>
              {displayedEpisodes.map((ep) => {
                const epSeason = ep.season ?? 1;
                const epNum = ep.episode ?? ep.number ?? 1;
                const isCurrent =
                  ep.id === resumeVideoId ||
                  (resumeSeason === epSeason && resumeEpisode === epNum);
                const isWatched =
                  !explicitUnwatched.has(ep.id) &&
                  (Boolean(watchedVideoIds?.has(ep.id)) ||
                    (resumeSeason !== undefined &&
                      resumeEpisode !== undefined &&
                      (epSeason < resumeSeason ||
                        (epSeason === resumeSeason && epNum < resumeEpisode))));

                return (
                  <div
                    key={ep.id}
                    className="episode-card"
                    role="button"
                    tabIndex={0}
                    data-focusable="true"
                    style={{
                      background: isCurrent ? "rgba(255, 255, 255, 0.08)" : "var(--bg-card)",
                      border: isCurrent
                        ? "1.5px solid rgba(243, 244, 247, 0.85)"
                        : "1px solid var(--border)",
                      borderRadius: 14,
                      padding: 14,
                      cursor: "pointer",
                      display: "flex",
                      flexDirection: "column",
                      position: "relative",
                      overflow: "hidden",
                    }}
                    onClick={() => playTargetEpisode(ep)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter" || e.keyCode === 13) {
                        e.preventDefault();
                        playTargetEpisode(ep);
                      }
                    }}
                  >
                    {ep.thumbnail && (
                      <div style={{ position: "relative", marginBottom: 8 }}>
                        <img
                          src={ep.thumbnail}
                          alt={ep.title || ep.name}
                          loading="lazy"
                          decoding="async"
                          style={{
                            width: "100%",
                            height: 150,
                            objectFit: "cover",
                            borderRadius: 8,
                            display: "block",
                          }}
                        />
                        {isCurrent && resumePct > 0 && (
                          <div
                            style={{
                              position: "absolute",
                              left: 0,
                              right: 0,
                              bottom: 0,
                              height: 4,
                              background: "rgba(0,0,0,0.65)",
                              borderBottomLeftRadius: 8,
                              borderBottomRightRadius: 8,
                              overflow: "hidden",
                            }}
                          >
                            <div style={{ width: `${resumePct}%`, height: "100%", background: "#f3f4f7" }} />
                          </div>
                        )}
                      </div>
                    )}
                    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: ep.overview ? 8 : 0 }}>
                      <span
                        style={{
                          fontWeight: 600,
                          fontSize: 14,
                          marginRight: 8,
                          minWidth: 0,
                          overflow: "hidden",
                          textOverflow: "ellipsis",
                          whiteSpace: "nowrap",
                        }}
                      >
                        {episodeQuery.trim() ? `S${epSeason} · ` : ""}E{epNum} · {ep.title || ep.name}
                      </span>
                      <div style={{ display: "flex", alignItems: "center", flexShrink: 0 }}>
                        {isCurrent && progress && (
                          <span
                            className="badge-chip"
                            style={{
                              background: "#f3f4f7",
                              color: "#0b0c0f",
                              borderColor: "#f3f4f7",
                              marginRight: 6,
                            }}
                          >
                            {progress.nextEpisodePending || safeResumeSecs <= 0
                              ? t("details.next_up")
                              : `${t("details.stopped_here")} · ${fmtShortTime(safeResumeSecs)}`}
                          </span>
                        )}
                        {onMarkWatched && (
                          <span
                            role="button"
                            tabIndex={0}
                            className="btn-secondary"
                            style={{
                              padding: "4px 9px",
                              fontSize: 11.5,
                              opacity: isWatched ? 1 : 0.85,
                              marginRight: 6,
                            }}
                            title={isWatched ? t("details.toast_unwatched") : t("details.mark_watched")}
                            onClick={(e) => {
                              e.stopPropagation();
                              const nextWatched = !isWatched;
                              setExplicitUnwatched((prev) => {
                                const copy = new Set(prev);
                                if (nextWatched) copy.delete(ep.id);
                                else copy.add(ep.id);
                                return copy;
                              });
                              onMarkWatched(detail, [ep.id], nextWatched);
                            }}
                            onKeyDown={(e) => {
                              if (e.key === "Enter" || e.key === " ") {
                                e.preventDefault();
                                e.stopPropagation();
                                const nextWatched = !isWatched;
                                setExplicitUnwatched((prev) => {
                                  const copy = new Set(prev);
                                  if (nextWatched) copy.delete(ep.id);
                                  else copy.add(ep.id);
                                  return copy;
                                });
                                onMarkWatched(detail, [ep.id], nextWatched);
                              }
                            }}
                          >
                            <Check size={11} style={{ marginRight: 3 }} /> {isWatched ? t("details.watched") : t("details.mark_watched")}
                          </span>
                        )}
                        <span
                          role="button"
                          tabIndex={0}
                          className="btn-secondary"
                          style={{ padding: "4px 9px", fontSize: 11.5 }}
                          onClick={(e) => {
                            e.stopPropagation();
                            onShowSources(detail, ep.id, `S${epSeason} · E${epNum}`);
                          }}
                          onKeyDown={(e) => {
                            if (e.key === "Enter" || e.key === " ") {
                              e.preventDefault();
                              e.stopPropagation();
                              onShowSources(detail, ep.id, `S${epSeason} · E${epNum}`);
                            }
                          }}
                        >
                          {t("common.sources")}
                        </span>
                      </div>
                    </div>
                    {ep.overview && (
                      <div style={{ fontSize: 12.5, color: "var(--text-muted)", lineHeight: 1.45 }}>
                        {ep.overview}
                      </div>
                    )}
                  </div>
                );
              })}
            </div>
          </div>
        )}

        {/* Cast & Crew */}
        {(enriched?.cast.length || detail.cast?.length) ? (
          <div>
            <h2 className="rail-title" style={{ marginBottom: 12 }}>
              {t("details.cast")}
            </h2>
            <div className="rail-scroll">
              {enriched?.cast.length
                ? enriched.cast.map((c, idx) => (
                    <div
                      key={idx}
                      tabIndex={0}
                      data-focusable="true"
                      style={{ width: 120, flexShrink: 0, marginRight: 14 }}
                    >
                      <div
                        style={{
                          width: 120,
                          height: 150,
                          borderRadius: 12,
                          overflow: "hidden",
                          background: "var(--bg-card)",
                          border: "1px solid var(--border)",
                          marginBottom: 6,
                        }}
                      >
                        {c.photo && (
                          <img src={c.photo} alt={c.name} loading="lazy" decoding="async" style={{ width: "100%", height: "100%", objectFit: "cover" }} />
                        )}
                      </div>
                      <div style={{ fontSize: 13, fontWeight: 500 }}>{c.name}</div>
                      {c.character && <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>{c.character}</div>}
                    </div>
                  ))
                : detail.cast?.map((name) => (
                    <span key={name} className="badge-chip">
                      {name}
                    </span>
                  ))}
            </div>
          </div>
        ) : null}
      </div>
    </div>
  );
};
