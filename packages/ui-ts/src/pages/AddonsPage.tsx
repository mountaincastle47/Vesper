import React, { useRef, useState } from "react";
import { ArrowDown, ArrowUp, ExternalLink, Plus, Trash2 } from "lucide-react";
import { ConfirmModal } from "../components/ConfirmModal";
import { useI18n } from "../i18n";
import { setGuestAddons } from "@vesper/core/profiles";
import { clearStremioCaches, fetchAddonManifest, setAddons } from "@vesper/core/stremio";
import type { Profile, StremioAddon } from "@vesper/core/types";

interface Props {
  profile: Profile;
  addons: StremioAddon[];
  isWebOS?: boolean;
  onOpenExternalUrl?: (url: string) => void;
  onNotify?: (msg: string) => void;
  onAddonsUpdated: (next: StremioAddon[]) => void;
}

export const AddonsPage: React.FC<Props> = ({
  profile,
  addons,
  isWebOS = false,
  onOpenExternalUrl,
  onNotify,
  onAddonsUpdated,
}) => {
  const { t } = useI18n();
  const [urlInput, setUrlInput] = useState("");
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [confirmRemoveIdx, setConfirmRemoveIdx] = useState<number | null>(null);
  const inputRef = useRef<HTMLInputElement>(null);

  const persist = async (next: StremioAddon[]) => {
    const prev = addons;
    setError("");
    try {
      if (profile.authKey) {
        await setAddons(profile.authKey, next);
      } else {
        setGuestAddons(profile.id, next);
      }
      clearStremioCaches();
      onAddonsUpdated(next);
      return true;
    } catch (err: any) {
      onAddonsUpdated(prev);
      setError(err?.message || t("addons.save_error"));
      return false;
    }
  };

  const handleInstall = async (e: React.FormEvent) => {
    e.preventDefault();
    const raw = urlInput.trim();
    if (!raw) {
      setError(t("addons.url_required"));
      return;
    }
    setError("");
    setBusy(true);
    try {
      const addon = await fetchAddonManifest(raw);
      const filtered = addons.filter((a) => a.transportUrl !== addon.transportUrl);
      const ok = await persist([...filtered, addon]);
      if (ok) {
        setUrlInput("");
        onNotify?.(t("addons.added_toast", { name: addon.manifest.name }));
      }
    } catch (err: any) {
      setError(err?.message || t("addons.load_error"));
    } finally {
      setBusy(false);
    }
  };

  const move = async (idx: number, dir: -1 | 1) => {
    const target = idx + dir;
    if (target < 0 || target >= addons.length) return;
    const copy = [...addons];
    [copy[idx], copy[target]] = [copy[target], copy[idx]];
    await persist(copy);
  };

  const confirmRemove = async () => {
    if (confirmRemoveIdx === null) return;
    const idx = confirmRemoveIdx;
    setConfirmRemoveIdx(null);
    const copy = addons.filter((_, i) => i !== idx);
    const ok = await persist(copy);
    if (ok) {
      onNotify?.(t("addons.removed_toast"));
      window.setTimeout(() => inputRef.current?.focus(), 20);
    }
  };

  const pendingRemoveAddon = confirmRemoveIdx !== null ? addons[confirmRemoveIdx] : null;

  return (
    <div className="page-pad">
      <h1 className="page-heading">{t("addons.title")}</h1>
      <p style={{ color: "var(--text-muted)", marginTop: -10, marginBottom: 22, fontSize: 14 }}>
        {profile.authKey ? t("addons.desc") : t("addons.desc_guest")}
      </p>

      <form onSubmit={handleInstall} style={{ display: "flex", maxWidth: 680, marginBottom: 22 }}>
        <input
          ref={inputRef}
          className="input-field"
          style={{ flex: 1, marginRight: 10 }}
          placeholder={t("addons.placeholder")}
          value={urlInput}
          onChange={(e) => {
            setUrlInput(e.target.value);
            if (error) setError("");
          }}
        />
        <button className="btn-primary" type="submit" disabled={busy}>
          <Plus size={16} /> {busy ? t("addons.installing") : t("addons.install")}
        </button>
      </form>
      {error && <div style={{ color: "#f87171", marginBottom: 14 }}>{error}</div>}

      <div style={{ display: "flex", flexDirection: "column", maxWidth: 880 }}>
        {addons.map((a, idx) => {
          const configurable = a.manifest.behaviorHints?.configurable;
          const configUrl = a.transportUrl.replace(/\/manifest\.json$/i, "/configure");
          return (
            <div
              key={a.transportUrl}
              className="settings-section"
              style={{ marginBottom: 10, display: "flex", alignItems: "center", justifyContent: "space-between" }}
            >
              <div style={{ marginRight: 16, minWidth: 0 }}>
                <div style={{ fontWeight: 600, fontSize: 15 }}>
                  {a.manifest.name}{" "}
                  <span style={{ fontSize: 12, color: "var(--text-dim)" }}>v{a.manifest.version || "1.0"}</span>
                </div>
                {a.manifest.description && (
                  <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 2 }}>
                    {a.manifest.description}
                  </div>
                )}
              </div>

              <div style={{ display: "flex", alignItems: "center", flexShrink: 0 }}>
                {configurable && !isWebOS && (
                  onOpenExternalUrl ? (
                    <button
                      type="button"
                      className="btn-secondary"
                      style={{ padding: "6px 12px", fontSize: 12.5, marginRight: 6 }}
                      onClick={() => onOpenExternalUrl(configUrl)}
                    >
                      <ExternalLink size={13} style={{ marginRight: 4 }} /> {t("addons.configure")}
                    </button>
                  ) : (
                    <a
                      href={configUrl}
                      target="_blank"
                      rel="noreferrer"
                      className="btn-secondary"
                      style={{ padding: "6px 12px", fontSize: 12.5, textDecoration: "none", marginRight: 6 }}
                    >
                      <ExternalLink size={13} style={{ marginRight: 4 }} /> {t("addons.configure")}
                    </a>
                  )
                )}
                <button
                  type="button"
                  className="nav-btn"
                  title={t("common.move_up")}
                  aria-label={t("common.move_up")}
                  disabled={idx === 0}
                  style={{ marginRight: 6, opacity: idx === 0 ? 0.3 : 1 }}
                  onClick={() => move(idx, -1)}
                >
                  <ArrowUp size={16} />
                </button>
                <button
                  type="button"
                  className="nav-btn"
                  title={t("common.move_down")}
                  aria-label={t("common.move_down")}
                  disabled={idx === addons.length - 1}
                  style={{ marginRight: 6, opacity: idx === addons.length - 1 ? 0.3 : 1 }}
                  onClick={() => move(idx, 1)}
                >
                  <ArrowDown size={16} />
                </button>
                {!a.flags?.protected && (
                  <button
                    type="button"
                    className="nav-btn"
                    title={t("addons.uninstall")}
                    aria-label={t("addons.uninstall")}
                    onClick={() => setConfirmRemoveIdx(idx)}
                  >
                    <Trash2 size={16} />
                  </button>
                )}
              </div>
            </div>
          );
        })}
      </div>

      {pendingRemoveAddon && (
        <ConfirmModal
          title={t("addons.uninstall_confirm_title")}
          message={t("addons.uninstall_confirm_msg", { name: pendingRemoveAddon.manifest.name })}
          confirmLabel={t("addons.uninstall")}
          danger={true}
          onConfirm={confirmRemove}
          onCancel={() => setConfirmRemoveIdx(null)}
        />
      )}
    </div>
  );
};
