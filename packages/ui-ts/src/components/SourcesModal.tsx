import React, { useEffect } from "react";
import { Check, Play, X } from "lucide-react";
import { useI18n } from "../i18n";
import { focusInitialInUiScope } from "../tvNavHelpers";
import type { RankedStream } from "@vesper/core/types";

export interface SourcesModalProps {
  title: string;
  streams: RankedStream[];
  loading: boolean;
  /** Optional platform header slot (e.g. Direct-Only badge or P2P toggle button). */
  headerExtra?: React.ReactNode;
  /** Optional platform empty-state hint (e.g. hint to enable P2P). */
  emptyHint?: React.ReactNode;
  /** Show a peer badge on non-HTTP streams when enabled by the host platform. */
  showPeerBadge?: boolean;
  onPick: (index: number) => void;
  onClose: () => void;
}

export const SourcesModal: React.FC<SourcesModalProps> = ({
  title,
  streams,
  loading,
  headerExtra,
  emptyHint,
  showPeerBadge = false,
  onPick,
  onClose,
}) => {
  const { t } = useI18n();

  useEffect(() => {
    const id = window.setTimeout(() => focusInitialInUiScope(), 30);
    return () => window.clearTimeout(id);
  }, [loading, streams.length]);

  const formatWarning = (s: RankedStream): string | null => {
    if (!s.codecWarningCode) return null;
    if (s.codecWarningCode === "both") {
      return `${t("sources.warn_audio", { audio: s.audio })} · ${t("sources.warn_dv")}`;
    }
    if (s.codecWarningCode === "unsupported_audio") {
      return t("sources.warn_audio", { audio: s.audio });
    }
    return t("sources.warn_dv");
  };

  return (
    <div className="modal-backdrop" onClick={onClose}>
      <div className="modal-card" onClick={(e) => e.stopPropagation()}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", flexWrap: "wrap" }}>
          <div style={{ marginRight: 16 }}>
            <h2 style={{ margin: 0, fontFamily: "var(--font-serif)", fontSize: 30, fontWeight: 400 }}>
              {t("sources.title", { title })}
            </h2>
            <p style={{ margin: "4px 0 0", fontSize: 13, color: "var(--text-muted)" }}>
              {t("sources.subtitle")}
            </p>
          </div>
          <div style={{ display: "flex", alignItems: "center" }}>
            {headerExtra}
            <button type="button" className="nav-btn" aria-label={t("common.close")} onClick={onClose}>
              <X size={20} />
            </button>
          </div>
        </div>

        {loading ? (
          <div style={{ padding: "40px 0", textAlign: "center", color: "var(--text-muted)" }}>
            {t("sources.searching")}
          </div>
        ) : streams.length === 0 ? (
          <div style={{ padding: "40px 0", textAlign: "center", color: "var(--text-muted)" }}>
            <div>{t("sources.empty")}</div>
            {emptyHint}
          </div>
        ) : (
          <table className="sources-table">
            <thead>
              <tr>
                <th>{t("sources.col_quality")}</th>
                <th>{t("sources.col_release")}</th>
                <th>{t("sources.col_size")}</th>
                <th>{t("sources.col_addon")}</th>
                <th></th>
              </tr>
            </thead>
            <tbody>
              {streams.map((s, idx) => {
                const warn = formatWarning(s);
                return (
                  <tr
                    key={idx}
                    className="source-row"
                    role="button"
                    tabIndex={0}
                    data-focusable="true"
                    data-autofocus={idx === 0 ? "true" : undefined}
                    onClick={() => onPick(idx)}
                    onKeyDown={(e) => {
                      if (e.key === "Enter") {
                        e.preventDefault();
                        onPick(idx);
                      }
                    }}
                  >
                    <td>
                      <div style={{ display: "flex", flexWrap: "wrap" }}>
                        <span className="badge-chip" style={{ marginRight: 4, marginBottom: 4 }}>{s.quality}</span>
                        {s.hdr && <span className="badge-chip" style={{ marginRight: 4, marginBottom: 4 }}>{s.hdr}</span>}
                        {s.audio && <span className="badge-chip" style={{ marginRight: 4, marginBottom: 4 }}>{s.audio}</span>}
                        {showPeerBadge && s.isP2P && (
                          <span
                            className="badge-chip"
                            style={{ marginRight: 4, marginBottom: 4, borderColor: "rgba(251,191,36,0.5)", color: "#fbbf24" }}
                          >
                            P2P
                          </span>
                        )}
                      </div>
                    </td>
                    <td style={{ maxWidth: 320, overflow: "hidden", textOverflow: "ellipsis" }}>
                      <div style={{ fontWeight: 500 }}>{s.release}</div>
                      {s.isBestMatch && (
                        <span style={{ fontSize: 11, color: "#4ade80", display: "inline-flex", alignItems: "center" }}>
                          <Check size={12} style={{ marginRight: 3 }} /> {t("sources.best_match")}
                        </span>
                      )}
                      {warn && (
                        <div style={{ fontSize: 11, color: "#fbbf24", marginTop: 2 }}>
                          ⚠ {warn}
                        </div>
                      )}
                    </td>
                    <td style={{ whiteSpace: "nowrap" }}>{s.sizeLabel}</td>
                    <td style={{ color: "var(--text-muted)", whiteSpace: "nowrap" }}>{s.addonName}</td>
                    <td>
                      <Play size={16} />
                    </td>
                  </tr>
                );
              })}
            </tbody>
          </table>
        )}
      </div>
    </div>
  );
};
