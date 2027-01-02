import React, { useEffect, useRef, useState } from "react";
import { FolderOpen, Play, X } from "lucide-react";
import { useI18n } from "../services/i18n";
import { desktopApi } from "../services/mpv";

interface Props {
  disableP2P?: boolean;
  onSubmit: (pathOrUrl: string) => void;
  onClose: () => void;
}

export const OpenMediaModal: React.FC<Props> = ({ disableP2P = false, onSubmit, onClose }) => {
  const { t } = useI18n();
  const [value, setValue] = useState("");
  const [err, setErr] = useState("");
  const inputRef = useRef<HTMLInputElement | null>(null);

  useEffect(() => {
    inputRef.current?.focus();
    const onKey = (e: KeyboardEvent) => {
      if (e.key === "Escape") {
        e.preventDefault();
        e.stopPropagation();
        onClose();
      }
    };
    window.addEventListener("keydown", onKey, true);
    return () => window.removeEventListener("keydown", onKey, true);
  }, [onClose]);

  const submitPath = (raw: string) => {
    const trimmed = raw.trim();
    if (!trimmed) return;
    const isTorrent =
      /^magnet:/i.test(trimmed) || /\.torrent$/i.test(trimmed);
    if (isTorrent && disableP2P) {
      setErr(t("open_media.p2p_disabled"));
      return;
    }
    onSubmit(trimmed);
  };

  const handleBrowse = async () => {
    setErr("");
    const picked = await desktopApi.pickMediaFile();
    if (picked) {
      setValue(picked);
      submitPath(picked);
    }
  };

  return (
    <div
      className="modal-backdrop"
      role="dialog"
      aria-modal="true"
      aria-label={t("open_media.title")}
      onClick={(e) => {
        if (e.target === e.currentTarget) onClose();
      }}
    >
      <div className="modal-card" style={{ maxWidth: 560, width: "92%" }}>
        <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", marginBottom: 8 }}>
          <h2 style={{ margin: 0, fontSize: 19 }}>{t("open_media.title")}</h2>
          <button
            type="button"
            className="nav-btn"
            aria-label={t("common.close")}
            onClick={onClose}
          >
            <X size={18} />
          </button>
        </div>
        <p style={{ margin: "0 0 16px", fontSize: 13.5, color: "var(--text-muted)" }}>
          {t("open_media.subtitle")}
        </p>
        <form
          onSubmit={(e) => {
            e.preventDefault();
            submitPath(value);
          }}
        >
          <input
            ref={inputRef}
            className="input-field"
            style={{ width: "100%", marginBottom: 12 }}
            placeholder={t("open_media.placeholder")}
            value={value}
            onChange={(e) => {
              setValue(e.target.value);
              if (err) setErr("");
            }}
          />
          {err && (
            <div style={{ color: "#f87171", fontSize: 13, marginBottom: 12 }}>{err}</div>
          )}
          <div style={{ display: "flex", justifyContent: "space-between", gap: 10 }}>
            <button type="button" className="btn-secondary" onClick={handleBrowse}>
              <FolderOpen size={15} /> {t("open_media.browse")}
            </button>
            <div style={{ display: "flex", gap: 10 }}>
              <button type="button" className="btn-secondary" onClick={onClose}>
                {t("common.cancel")}
              </button>
              <button type="submit" className="btn-primary" disabled={!value.trim()}>
                <Play size={15} /> {t("open_media.play")}
              </button>
            </div>
          </div>
        </form>
      </div>
    </div>
  );
};
