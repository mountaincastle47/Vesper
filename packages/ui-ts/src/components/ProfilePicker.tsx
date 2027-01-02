import React, { useEffect, useRef, useState } from "react";
import QRCode from "qrcode";
import { Lock, Pencil, Plus, QrCode, RefreshCw, Shield, Sparkles, UserCheck } from "lucide-react";
import { useI18n } from "../i18n";
import { TvSelect } from "./TvSelect";
import { verifyMdblistApiKey, verifyTmdbApiKey } from "@vesper/core/metadata";
import {
  createProfile,
  hashPin,
  MAX_PROFILES,
  PROFILE_COLORS,
  updateProfile,
  verifyPin,
} from "@vesper/core/profiles";
import { createLink, loginWithPassword, readLink } from "@vesper/core/stremio";
import { focusInitialInUiScope, isUiBackKey } from "../tvNavHelpers";
import type { Profile, StreamPreference } from "@vesper/core/types";

export interface ProfilePlatformOption {
  settingKey: "rtxVsrEnabled" | "webosCodecSafe";
  title: string;
  subtitle: string;
  defaultChecked: boolean;
}

export interface ProfilePickerProps {
  profiles: Profile[];
  onSelect: (profile: Profile) => void;
  onProfilesChanged: () => void;
  platformOption?: ProfilePlatformOption;
  showLangToggle?: boolean;
  isWebOS?: boolean;
  onOpenExternalUrl?: (url: string) => void;
}

export const ProfilePicker: React.FC<ProfilePickerProps> = ({
  profiles,
  onSelect,
  onProfilesChanged,
  platformOption,
  showLangToggle = true,
  isWebOS = false,
  onOpenExternalUrl,
}) => {
  const { lang, setLang, t } = useI18n();

  const [pinTarget, setPinTarget] = useState<Profile | null>(null);
  const [pinPurpose, setPinPurpose] = useState<"select" | "rename">("select");
  const [pinInput, setPinInput] = useState("");
  const [pinError, setPinError] = useState("");

  const [renameTarget, setRenameTarget] = useState<Profile | null>(null);
  const [renameValue, setRenameValue] = useState("");

  const [adding, setAdding] = useState(false);
  const [authMode, setAuthMode] = useState<"qr" | "email" | "guest">("qr");
  const [name, setName] = useState("");
  const [color, setColor] = useState(PROFILE_COLORS[profiles.length % PROFILE_COLORS.length]);
  const [pin, setPin] = useState("");
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [shareStreams, setShareStreams] = useState(false);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);

  const [linkCode, setLinkCode] = useState("");
  const [linkUrl, setLinkUrl] = useState("");
  const [qrDataUrl, setQrDataUrl] = useState("");
  const [qrExpired, setQrExpired] = useState(false);
  const [qrRefreshSeq, setQrRefreshSeq] = useState(0);

  const formRef = useRef({ name, pin, color, shareStreams, lang });
  formRef.current = { name, pin, color, shareStreams, lang };

  const openAddModal = () => {
    setName("");
    setPin("");
    setEmail("");
    setPassword("");
    setShareStreams(false);
    setColor(PROFILE_COLORS[profiles.length % PROFILE_COLORS.length]);
    setError("");
    setLinkCode("");
    setLinkUrl("");
    setQrDataUrl("");
    setQrExpired(false);
    setAuthMode("qr");
    setAdding(true);
  };

  const [wizardProfile, setWizardProfile] = useState<Profile | null>(null);
  const [pref, setPref] = useState<StreamPreference>("best_picture");
  const [platformToggle, setPlatformToggle] = useState(platformOption?.defaultChecked ?? true);
  const [oled, setOled] = useState(false);
  const [tmdbKey, setTmdbKey] = useState("");
  const [mdblistKey, setMdblistKey] = useState("");
  const [tmdbError, setTmdbError] = useState("");
  const [mdblistError, setMdblistError] = useState("");
  const [verifyingKeys, setVerifyingKeys] = useState(false);

  // Auto-focus first control whenever picker or any sub-modal opens
  useEffect(() => {
    const id = window.setTimeout(() => focusInitialInUiScope(), 40);
    return () => window.clearTimeout(id);
  }, [adding, wizardProfile?.id, pinTarget?.id, renameTarget?.id, profiles.length]);

  // Back button closes sub-modals cleanly in capture phase (prevents webOS App exit)
  useEffect(() => {
    const onKey = (e: KeyboardEvent) => {
      if (!isUiBackKey(e)) return;
      if (renameTarget) {
        setRenameTarget(null);
        e.preventDefault();
        e.stopPropagation();
      } else if (pinTarget) {
        setPinTarget(null);
        e.preventDefault();
        e.stopPropagation();
      } else if (adding) {
        setAdding(false);
        e.preventDefault();
        e.stopPropagation();
      }
    };
    window.addEventListener("keydown", onKey, true);
    return () => window.removeEventListener("keydown", onKey, true);
  }, [adding, pinTarget, renameTarget]);

  useEffect(() => {
    if (!adding || authMode !== "qr") return;
    let cancelled = false;
    let timer: number | undefined;
    let failCount = 0;
    const startedAt = Date.now();
    setError("");
    setQrExpired(false);
    setLinkCode("");
    setLinkUrl("");
    setQrDataUrl("");

    (async () => {
      try {
        const res = await createLink();
        if (cancelled) return;
        setLinkCode(res.code);
        setLinkUrl(res.link);
        const qr = await QRCode.toDataURL(res.link, { width: 190, margin: 1 });
        if (!cancelled) setQrDataUrl(qr);

        timer = window.setInterval(async () => {
          if (cancelled) return;
          if (Date.now() - startedAt > 5 * 60_000) {
            if (timer) window.clearInterval(timer);
            setQrExpired(true);
            return;
          }
          try {
            const authKey = await readLink(res.code);
            failCount = 0;
            if (authKey && !cancelled) {
              if (timer) window.clearInterval(timer);
              const cur = formRef.current;
              const cleanPin = cur.pin.replace(/\D/g, "").slice(0, 4);
              const pinHash = cleanPin.length === 4 ? await hashPin(cleanPin) : undefined;
              const p = createProfile({
                name: cur.name.trim() || t("profile.default_name"),
                authKey,
                color: cur.color,
                pinHash,
                shareStreams: cur.shareStreams,
              });
              onProfilesChanged();
              setAdding(false);
              if (!p.settings.firstRunDone) setWizardProfile(p);
              else onSelect(p);
            }
          } catch (pollErr: any) {
            failCount++;
            const msg = String(pollErr?.message || "");
            if (/expir|not found|invalid/i.test(msg) || failCount >= 6) {
              if (timer) window.clearInterval(timer);
              if (!cancelled) {
                setQrExpired(true);
                setError(t("profile.qr_expired"));
              }
            }
          }
        }, 2500);
      } catch (e: any) {
        if (!cancelled) setError(e?.message || t("addons.load_error"));
      }
    })();

    return () => {
      cancelled = true;
      if (timer) window.clearInterval(timer);
    };
  }, [adding, authMode, qrRefreshSeq]);

  const handleTileClick = (p: Profile) => {
    if (p.pinHash) {
      setPinTarget(p);
      setPinPurpose("select");
      setPinInput("");
      setPinError("");
    } else {
      onSelect(p);
    }
  };

  const handleRenameClick = (p: Profile) => {
    if (p.pinHash) {
      setPinTarget(p);
      setPinPurpose("rename");
      setPinInput("");
      setPinError("");
    } else {
      setRenameTarget(p);
      setRenameValue(p.name);
    }
  };

  const handlePinSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!pinTarget) return;
    const ok = await verifyPin(pinInput, pinTarget.pinHash);
    if (ok) {
      const target = pinTarget;
      const purpose = pinPurpose;
      setPinTarget(null);
      if (purpose === "rename") {
        setRenameTarget(target);
        setRenameValue(target.name);
      } else {
        onSelect(target);
      }
    } else {
      setPinError(t("profile.pin_wrong"));
      setPinInput("");
    }
  };

  const handleRenameSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!renameTarget) return;
    const trimmed = renameValue.trim();
    if (!trimmed) return;
    updateProfile({ ...renameTarget, name: trimmed });
    onProfilesChanged();
    setRenameTarget(null);
  };

  const handleCreateManual = async (e: React.FormEvent) => {
    e.preventDefault();
    setError("");
    const cleanPin = pin.replace(/\D/g, "");
    if (pin.trim() && cleanPin.length !== 4) {
      setError(t("profile.pin_invalid_4"));
      return;
    }
    setBusy(true);
    try {
      let authKey = "";
      let userEmail: string | undefined;
      if (authMode === "email") {
        const res = await loginWithPassword(email.trim(), password);
        authKey = res.authKey;
        userEmail = res.email;
      }
      const pinHash = cleanPin.length === 4 ? await hashPin(cleanPin) : undefined;
      const p = createProfile({
        name: name.trim() || (authMode === "guest" ? t("profile.guest_name") : "Vesper"),
        authKey,
        email: userEmail,
        color,
        pinHash,
        shareStreams,
      });
      onProfilesChanged();
      setAdding(false);
      setWizardProfile(p);
    } catch (err: any) {
      setError(err.message || t("common.error_unexpected"));
    } finally {
      setBusy(false);
    }
  };

  const finishWizard = async () => {
    if (!wizardProfile) return;
    const trimmedTmdb = tmdbKey.trim();
    const trimmedMdblist = mdblistKey.trim();
    setTmdbError("");
    setMdblistError("");

    if (trimmedTmdb || trimmedMdblist) {
      setVerifyingKeys(true);
      try {
        if (trimmedTmdb) {
          const res = await verifyTmdbApiKey(trimmedTmdb);
          if (!res.ok) {
            setTmdbError(res.error || t("common.invalid_key"));
            return;
          }
        }
        if (trimmedMdblist) {
          const res = await verifyMdblistApiKey(trimmedMdblist);
          if (!res.ok) {
            setMdblistError(res.error || t("common.invalid_key"));
            return;
          }
        }
      } finally {
        setVerifyingKeys(false);
      }
    }

    const updated: Profile = {
      ...wizardProfile,
      settings: {
        ...wizardProfile.settings,
        appLanguage: lang,
        metadataLanguage: lang === "ko" ? "ko-KR" : "en-US",
        subLangs: lang === "ko" ? "kor,ko,eng,en" : wizardProfile.settings.subLangs,
        audioLangs: lang === "ko" ? "kor,ko,eng,en,jpn,ja,und" : wizardProfile.settings.audioLangs,
        streamPreference: pref,
        ...(platformOption
          ? { [platformOption.settingKey]: platformToggle }
          : { webosCodecSafe: platformToggle }),
        oledMode: oled,
        tmdbApiKey: trimmedTmdb,
        mdblistApiKey: trimmedMdblist,
        firstRunDone: true,
      },
    };
    updateProfile(updated);
    onProfilesChanged();
    setWizardProfile(null);
    onSelect(updated);
  };

  const langToggle = showLangToggle ? (
    <div style={{ position: "fixed", top: 24, right: 32, zIndex: 50 }}>
      <div className="lang-switcher">
        <button type="button" className={lang === "ko" ? "active" : ""} onClick={() => setLang("ko")}>
          한국어
        </button>
        <button type="button" className={lang === "en" ? "active" : ""} onClick={() => setLang("en")}>
          English
        </button>
      </div>
    </div>
  ) : null;

  if (wizardProfile) {
    return (
      <div className="picker-screen">
        {langToggle}
        <div className="modal-card" style={{ maxWidth: 620 }}>
          <div style={{ display: "flex", alignItems: "center", marginBottom: 8 }}>
            <Sparkles size={20} style={{ marginRight: 10 }} />
            <span style={{ fontSize: 12, textTransform: "uppercase", letterSpacing: "0.08em", color: "var(--text-muted)" }}>
              {t("profile.wizard_badge")}
            </span>
          </div>
          <h2 className="page-heading" style={{ marginBottom: 6 }}>
            {t("profile.wizard_welcome", { name: wizardProfile.name })}
          </h2>
          <p style={{ color: "var(--text-muted)", fontSize: 14, marginTop: 0 }}>
            {t("profile.wizard_desc")}
          </p>

          <div className="settings-section">
            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("settings.stream_pref_title")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("settings.stream_pref_desc")}
                </div>
              </div>
              <TvSelect
                value={pref}
                ariaLabel={t("settings.stream_pref_title")}
                options={[
                  { value: "best_picture", label: t("profile.pref_best") },
                  { value: "balanced", label: t("profile.pref_balanced") },
                  { value: "fast_start", label: t("profile.pref_fast") },
                ]}
                onChange={(val) => setPref(val as StreamPreference)}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>
                  {platformOption ? platformOption.title : t("settings.codec_safe_title")}
                </div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {platformOption ? platformOption.subtitle : t("settings.codec_safe_desc")}
                </div>
              </div>
              <button
                type="button"
                className={`tv-switch ${platformToggle ? "on" : "off"}`}
                onClick={() => setPlatformToggle(!platformToggle)}
              >
                <span className="sw-dot" />
                {platformToggle ? (lang === "ko" ? "켜짐" : "ON") : (lang === "ko" ? "꺼짐" : "OFF")}
              </button>
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("settings.oled_title")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("settings.oled_desc")}
                </div>
              </div>
              <button
                type="button"
                className={`tv-switch ${oled ? "on" : "off"}`}
                onClick={() => setOled(!oled)}
              >
                <span className="sw-dot" />
                {oled ? (lang === "ko" ? "켜짐" : "ON") : (lang === "ko" ? "꺼짐" : "OFF")}
              </button>
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("settings.tmdb_title")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("settings.tmdb_desc")}
                </div>
                {tmdbError && (
                  <div style={{ fontSize: 12, color: "#f87171", marginTop: 4 }}>{tmdbError}</div>
                )}
              </div>
              <input
                className="input-field"
                placeholder={t("settings.tmdb_placeholder")}
                value={tmdbKey}
                onChange={(e) => {
                  setTmdbKey(e.target.value);
                  setTmdbError("");
                }}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("settings.mdblist_title")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("settings.mdblist_desc")}
                </div>
                {mdblistError && (
                  <div style={{ fontSize: 12, color: "#f87171", marginTop: 4 }}>{mdblistError}</div>
                )}
              </div>
              <input
                className="input-field"
                placeholder={t("settings.mdblist_placeholder")}
                value={mdblistKey}
                onChange={(e) => {
                  setMdblistKey(e.target.value);
                  setMdblistError("");
                }}
              />
            </div>
          </div>

          <div style={{ display: "flex", justifyContent: "flex-end" }}>
            <button className="btn-primary" data-autofocus="true" onClick={finishWizard} disabled={verifyingKeys}>
              {verifyingKeys ? t("profile.wizard_verifying") : t("profile.wizard_finish")}
            </button>
          </div>
        </div>
      </div>
    );
  }

  return (
    <div className="picker-screen">
      {langToggle}
      <div style={{ fontFamily: "var(--font-serif)", fontSize: 22, opacity: 0.7, marginBottom: 8 }}>
        Vesper
      </div>
      <h1 className="picker-title">{t("profile.heading")}</h1>
      <p style={{ color: "var(--text-muted)", margin: 0, fontSize: 14 }}>
        {t("profile.subtitle")}
      </p>

      <div className="profiles-grid">
        {profiles.map((p, idx) => (
          <div key={p.id} style={{ display: "flex", flexDirection: "column", alignItems: "center" }}>
            <button className="profile-tile" data-autofocus={idx === 0 ? "true" : undefined} onClick={() => handleTileClick(p)}>
              <div className="profile-avatar-lg" style={{ background: p.color }}>
                {p.name.slice(0, 1).toUpperCase()}
              </div>
              <div style={{ display: "flex", alignItems: "center", fontSize: 15, fontWeight: 500 }}>
                {p.pinHash && <Lock size={13} opacity={0.7} style={{ marginRight: 6 }} />}
                <span>{p.name}</span>
              </div>
            </button>
            <button
              type="button"
              onClick={() => handleRenameClick(p)}
              style={{
                background: "transparent",
                border: "none",
                color: "var(--text-dim)",
                fontSize: 12,
                cursor: "pointer",
                display: "inline-flex",
                alignItems: "center",
                marginTop: 6,
              }}
              title={t("profile.rename")}
            >
              <Pencil size={11} style={{ marginRight: 4 }} /> {t("profile.rename_btn")}
            </button>
          </div>
        ))}

        {profiles.length < MAX_PROFILES && (
          <button
            className="profile-tile"
            data-autofocus={profiles.length === 0 ? "true" : undefined}
            onClick={openAddModal}
          >
            <div
              className="profile-avatar-lg"
              style={{
                background: "rgba(255,255,255,0.06)",
                color: "#fff",
                border: "1px dashed var(--border-strong)",
              }}
            >
              <Plus size={32} />
            </div>
            <span style={{ fontSize: 15, color: "var(--text-muted)" }}>{t("profile.add")}</span>
          </button>
        )}
      </div>

      {renameTarget && (
        <div className="modal-backdrop" onClick={() => setRenameTarget(null)}>
          <form className="modal-card" style={{ maxWidth: 380 }} onClick={(e) => e.stopPropagation()} onSubmit={handleRenameSubmit}>
            <h3 style={{ marginTop: 0, display: "flex", alignItems: "center" }}>
              <Pencil size={17} style={{ marginRight: 8 }} /> {t("profile.rename")}
            </h3>
            <input
              className="input-field"
              autoFocus
              required
              placeholder={t("profile.name_placeholder")}
              value={renameValue}
              onChange={(e) => setRenameValue(e.target.value)}
              style={{ width: "100%", marginBottom: 14 }}
            />
            <div className="btn-row" style={{ justifyContent: "flex-end" }}>
              <button type="button" className="btn-secondary" onClick={() => setRenameTarget(null)}>
                {t("common.cancel")}
              </button>
              <button type="submit" className="btn-primary">
                {t("common.save")}
              </button>
            </div>
          </form>
        </div>
      )}

      {pinTarget && (
        <div className="modal-backdrop" onClick={() => setPinTarget(null)}>
          <form className="modal-card" style={{ maxWidth: 380 }} onClick={(e) => e.stopPropagation()} onSubmit={handlePinSubmit}>
            <h3 style={{ marginTop: 0, display: "flex", alignItems: "center" }}>
              <Shield size={18} style={{ marginRight: 8 }} /> {t("profile.enter_pin")}
            </h3>
            <p style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 0 }}>
              {t("profile.pin_desc", { name: pinTarget.name })}
            </p>
            <input
              className="input-field"
              type="password"
              inputMode="numeric"
              maxLength={4}
              autoFocus
              placeholder="0000"
              value={pinInput}
              onChange={(e) => {
                setPinInput(e.target.value.replace(/\D/g, "").slice(0, 4));
                if (pinError) setPinError("");
              }}
              style={{ width: "100%", marginBottom: 10 }}
            />
            {pinError && <div style={{ color: "#f87171", fontSize: 13, marginBottom: 10 }}>{pinError}</div>}
            <div className="btn-row" style={{ justifyContent: "flex-end" }}>
              <button type="button" className="btn-secondary" onClick={() => setPinTarget(null)}>
                {t("common.cancel")}
              </button>
              <button type="submit" className="btn-primary">
                {t("common.verify")}
              </button>
            </div>
          </form>
        </div>
      )}

      {adding && (
        <div className="modal-backdrop" onClick={() => setAdding(false)}>
          <div className="modal-card" style={{ maxWidth: 560 }} onClick={(e) => e.stopPropagation()}>
            <h2 style={{ marginTop: 0, fontFamily: "var(--font-serif)", fontSize: 32, fontWeight: 400 }}>
              {t("profile.create_title")}
            </h2>

            <div className="settings-tabs" role="tablist">
              <button
                type="button"
                role="tab"
                aria-selected={authMode === "qr"}
                data-autofocus={authMode === "qr" ? "true" : undefined}
                className={`tab-btn ${authMode === "qr" ? "active" : ""}`}
                onClick={() => setAuthMode("qr")}
              >
                <QrCode size={14} style={{ marginRight: 6, verticalAlign: "middle" }} />
                {t("profile.tab_qr")}
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={authMode === "email"}
                className={`tab-btn ${authMode === "email" ? "active" : ""}`}
                onClick={() => setAuthMode("email")}
              >
                {t("profile.tab_password")}
              </button>
              <button
                type="button"
                role="tab"
                aria-selected={authMode === "guest"}
                className={`tab-btn ${authMode === "guest" ? "active" : ""}`}
                onClick={() => setAuthMode("guest")}
              >
                <UserCheck size={14} style={{ marginRight: 6, verticalAlign: "middle" }} />
                {t("profile.tab_guest")}
              </button>
            </div>

            <div style={{ display: "grid", gridTemplateColumns: "1fr 1fr", gridGap: 12, marginBottom: 14 }}>
              <div>
                <div style={{ fontSize: 12, color: "var(--text-muted)", marginBottom: 4 }}>
                  {t("profile.name_label")}
                </div>
                <input
                  className="input-field"
                  style={{ width: "100%" }}
                  placeholder={t("profile.name_placeholder")}
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                />
              </div>
              <div>
                <div style={{ fontSize: 12, color: "var(--text-muted)", marginBottom: 4 }}>
                  {t("profile.pin_optional")}
                </div>
                <input
                  className="input-field"
                  style={{ width: "100%" }}
                  type="password"
                  inputMode="numeric"
                  maxLength={4}
                  placeholder="0000"
                  value={pin}
                  onChange={(e) => setPin(e.target.value.replace(/\D/g, "").slice(0, 4))}
                />
              </div>
            </div>

            <div style={{ display: "flex", alignItems: "center", marginBottom: 16 }}>
              <span style={{ fontSize: 12, color: "var(--text-muted)", marginRight: 8 }}>
                {t("profile.color_label")}:
              </span>
              {PROFILE_COLORS.map((c) => (
                <button
                  key={c}
                  type="button"
                  onClick={() => setColor(c)}
                  style={{
                    width: 24,
                    height: 24,
                    marginRight: 8,
                    borderRadius: "50%",
                    background: c,
                    border: color === c ? "2px solid #fff" : "2px solid transparent",
                    cursor: "pointer",
                  }}
                />
              ))}
              <label style={{ marginLeft: "auto", fontSize: 12.5, color: "var(--text-muted)", display: "flex", alignItems: "center" }}>
                <input
                  type="checkbox"
                  checked={shareStreams}
                  onChange={(e) => setShareStreams(e.target.checked)}
                  style={{ marginRight: 6 }}
                />
                {t("profile.share_addons")}
              </label>
            </div>

            {authMode === "qr" ? (
              <div>
                <div style={{ display: "flex", alignItems: "center", background: "rgba(255,255,255,0.04)", padding: 16, borderRadius: 14 }}>
                  {qrDataUrl && (
                    <img
                      src={qrDataUrl}
                      alt="Stremio QR"
                      style={{ width: 140, height: 140, borderRadius: 10, background: "#fff", marginRight: 20, opacity: qrExpired ? 0.35 : 1 }}
                    />
                  )}
                  <div>
                    <div style={{ fontSize: 13, color: "var(--text-muted)", marginBottom: 6 }}>
                      {t("profile.qr_desc")}{" "}
                      {isWebOS ? (
                        <span style={{ color: "var(--accent-blue)", fontWeight: 500 }}>link.stremio.com</span>
                      ) : onOpenExternalUrl ? (
                        <button
                          type="button"
                          onClick={() => linkUrl && onOpenExternalUrl(linkUrl)}
                          style={{ background: "none", border: "none", padding: 0, color: "var(--accent-blue)", cursor: "pointer", textDecoration: "underline", fontSize: "inherit" }}
                        >
                          link.stremio.com
                        </button>
                      ) : (
                        <a href={linkUrl} target="_blank" rel="noreferrer" style={{ color: "var(--accent-blue)" }}>
                          link.stremio.com
                        </a>
                      )}
                    </div>
                    <div style={{ fontSize: 28, fontWeight: 700, letterSpacing: "0.14em", marginBottom: 8 }}>
                      {linkCode || "······"}
                    </div>
                    <div style={{ fontSize: 12, color: qrExpired ? "#fbbf24" : "var(--text-dim)" }}>
                      {qrExpired ? t("profile.qr_expired") : t("profile.qr_waiting")}
                    </div>
                  </div>
                </div>
                {error && <div style={{ color: "#f87171", fontSize: 13, marginTop: 10 }}>{error}</div>}
                <div className="btn-row" style={{ justifyContent: "flex-end", marginTop: 14 }}>
                  {(qrExpired || error) && (
                    <button
                      type="button"
                      className="btn-secondary"
                      onClick={() => setQrRefreshSeq((n) => n + 1)}
                    >
                      <RefreshCw size={14} style={{ marginRight: 6 }} />
                      {t("profile.qr_refresh")}
                    </button>
                  )}
                  <button type="button" className="btn-secondary" onClick={() => setAdding(false)}>
                    {t("common.cancel")}
                  </button>
                </div>
              </div>
            ) : (
              <form onSubmit={handleCreateManual}>
                {authMode === "email" && (
                  <div style={{ display: "flex", flexDirection: "column", marginBottom: 14 }}>
                    <input
                      className="input-field"
                      type="email"
                      required
                      placeholder={t("profile.email_placeholder")}
                      value={email}
                      onChange={(e) => setEmail(e.target.value)}
                      style={{ marginBottom: 10 }}
                    />
                    <input
                      className="input-field"
                      type="password"
                      required
                      placeholder={t("profile.password_placeholder")}
                      value={password}
                      onChange={(e) => setPassword(e.target.value)}
                    />
                  </div>
                )}
                {authMode === "guest" && (
                  <p style={{ fontSize: 13, color: "var(--text-muted)", marginTop: 0, marginBottom: 14 }}>
                    {t("profile.guest_desc")}
                  </p>
                )}
                {error && <div style={{ color: "#f87171", fontSize: 13, marginBottom: 10 }}>{error}</div>}
                <div className="btn-row" style={{ justifyContent: "flex-end" }}>
                  <button type="button" className="btn-secondary" onClick={() => setAdding(false)}>
                    {t("common.cancel")}
                  </button>
                  <button type="submit" className="btn-primary" disabled={busy}>
                    {busy ? t("profile.connecting") : t("profile.connect")}
                  </button>
                </div>
              </form>
            )}
          </div>
        </div>
      )}
    </div>
  );
};
