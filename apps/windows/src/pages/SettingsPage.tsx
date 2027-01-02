import React, { useEffect, useState } from "react";
import { FolderOpen, Trash2 } from "lucide-react";
import { ConfirmModal } from "@vesper/ui/components/ConfirmModal";
import { LanguageDropdown } from "../components/LanguageDropdown";
import { MetadataLanguageDropdown } from "../components/MetadataLanguageDropdown";
import { useI18n, type AppLang } from "../services/i18n";
import { verifyMdblistApiKey, verifyRpdbApiKey, verifyTmdbApiKey } from "../services/metadata";
import { desktopApi, mpvApi, type DesktopBehaviorSettings, type MpvStatus } from "../services/mpv";
import { deleteProfile, normalizeUiScale, UI_SCALE_OPTIONS } from "../services/profiles";
import { checkForUpdate, CURRENT_VERSION, type UpdateCheckResult } from "../services/updater";
import type {
  Anime4KPreset,
  AudioPreset,
  AutoSkipMode,
  Profile,
  ProfileSettings,
  RatingsDisplay,
  StreamPreference,
  StreamSortOrder,
  VisualProfile,
} from "../services/types";

interface Props {
  profile: Profile;
  rtxVsrActive: boolean;
  onUpdateSettings: (patch: Partial<ProfileSettings>) => void;
  onUpdateProfile: (next: Profile) => void;
  onProfileDeleted: () => void;
}

export const SettingsPage: React.FC<Props> = ({
  profile,
  rtxVsrActive,
  onUpdateSettings,
  onUpdateProfile,
  onProfileDeleted,
}) => {
  const { t, lang, setLang } = useI18n();
  const [confirmDeleteOpen, setConfirmDeleteOpen] = useState(false);
  const [tab, setTab] = useState<"playback" | "video" | "appearance" | "desktop">("playback");
  const [desktop, setDesktop] = useState<DesktopBehaviorSettings>({
    closeOnExit: true,
    useDarkTheme: true,
    pauseOnMinimize: false,
    pauseOnLostFocus: false,
    autoFullscreen: false,
    discordRpc: true,
  });
  const [mpvStat, setMpvStat] = useState<MpvStatus | null>(null);
  const [serverOk, setServerOk] = useState<boolean | null>(null);

  const [tmdbDraft, setTmdbDraft] = useState(profile.settings.tmdbApiKey);
  const [mdblistDraft, setMdblistDraft] = useState(profile.settings.mdblistApiKey);
  const [rpdbDraft, setRpdbDraft] = useState(profile.settings.rpdbApiKey || "");
  const [tmdbMsg, setTmdbMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const [mdblistMsg, setMdblistMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const [rpdbMsg, setRpdbMsg] = useState<{ ok: boolean; text: string } | null>(null);
  const [verifyingTmdb, setVerifyingTmdb] = useState(false);
  const [verifyingMdblist, setVerifyingMdblist] = useState(false);
  const [verifyingRpdb, setVerifyingRpdb] = useState(false);

  const [nameDraft, setNameDraft] = useState(profile.name);
  const [nameSaved, setNameSaved] = useState(false);
  const [checkingUpdate, setCheckingUpdate] = useState(false);
  const [updateResult, setUpdateResult] = useState<UpdateCheckResult | null>(null);
  const [updateErr, setUpdateErr] = useState<string | null>(null);

  useEffect(() => {
    setTmdbDraft(profile.settings.tmdbApiKey);
    setMdblistDraft(profile.settings.mdblistApiKey);
    setRpdbDraft(profile.settings.rpdbApiKey || "");
    setNameDraft(profile.name);
  }, [profile.id, profile.name, profile.settings.tmdbApiKey, profile.settings.mdblistApiKey, profile.settings.rpdbApiKey]);

  useEffect(() => {
    desktopApi.getDesktopSettings().then(setDesktop);
    mpvApi.status().then(setMpvStat);
    desktopApi
      .getP2pStatus(profile.settings.streamingServerUrl, profile.settings.disableP2P)
      .then((r) => setServerOk(r.external_running))
      .catch(() => setServerOk(false));
  }, [profile.settings.streamingServerUrl, profile.settings.disableP2P]);

  const updateDesktop = (patch: Partial<DesktopBehaviorSettings>) => {
    const next = { ...desktop, ...patch };
    setDesktop(next);
    desktopApi.saveDesktopSettings(next);
    if ("discordRpc" in patch) {
      desktopApi.setDiscordEnabled(next.discordRpc);
    }
  };

  const s = profile.settings;

  return (
    <div className="page-pad">
      <h1 className="page-heading">{t("settings.title")}</h1>

      <div
        className="settings-tabs"
        role="tablist"
        onKeyDown={(e) => {
          const order: Array<"playback" | "video" | "appearance" | "desktop"> = [
            "playback",
            "video",
            "appearance",
            "desktop",
          ];
          const curIdx = order.indexOf(tab);
          let nextIdx = -1;
          if (e.key === "ArrowRight") nextIdx = (curIdx + 1) % order.length;
          else if (e.key === "ArrowLeft") nextIdx = (curIdx - 1 + order.length) % order.length;
          else if (e.key === "Home") nextIdx = 0;
          else if (e.key === "End") nextIdx = order.length - 1;
          if (nextIdx >= 0) {
            e.preventDefault();
            setTab(order[nextIdx]);
            const btns = e.currentTarget.querySelectorAll<HTMLButtonElement>('[role="tab"]');
            btns[nextIdx]?.focus();
          }
        }}
      >
        <button
          type="button"
          role="tab"
          aria-selected={tab === "playback"}
          className={`tab-btn ${tab === "playback" ? "active" : ""}`}
          onClick={() => setTab("playback")}
        >
          {t("ws.tab_playback")}
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={tab === "video"}
          className={`tab-btn ${tab === "video" ? "active" : ""}`}
          onClick={() => setTab("video")}
        >
          {t("ws.tab_video")}
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={tab === "appearance"}
          className={`tab-btn ${tab === "appearance" ? "active" : ""}`}
          onClick={() => setTab("appearance")}
        >
          {t("ws.tab_appearance")}
        </button>
        <button
          type="button"
          role="tab"
          aria-selected={tab === "desktop"}
          className={`tab-btn ${tab === "desktop" ? "active" : ""}`}
          onClick={() => setTab("desktop")}
        >
          {t("ws.tab_desktop")}
        </button>
      </div>

      {tab === "playback" && (
        <div className="settings-section">
          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.stream_pref")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.stream_pref_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.streamPreference}
              onChange={(e) => onUpdateSettings({ streamPreference: e.target.value as StreamPreference })}
            >
              <option value="best_picture">{t("ws.best_picture")}</option>
              <option value="balanced">{t("ws.balanced")}</option>
              <option value="fast_start">{t("ws.fast_start")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.stream_order")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.stream_order_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.streamSortOrder ?? "quality_size"}
              onChange={(e) => onUpdateSettings({ streamSortOrder: e.target.value as StreamSortOrder })}
            >
              <option value="quality_size">{t("ws.order_qs")}</option>
              <option value="size_quality">{t("ws.order_sq")}</option>
              <option value="quality_smallest">{t("ws.order_qsmall")}</option>
              <option value="addon_order">{t("ws.order_addon")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.autoplay")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.autoplay_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.autoPlayBest}
              onChange={(e) => onUpdateSettings({ autoPlayBest: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.auto_switch_buf")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.auto_switch_buf_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.autoSwitchOnBuffer !== false}
              onChange={(e) => onUpdateSettings({ autoSwitchOnBuffer: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.disable_p2p")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.disable_p2p_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.disableP2P}
              onChange={(e) => onUpdateSettings({ disableP2P: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.dialogue_boost")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.dialogue_boost_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.dialogueBoost}
              onChange={(e) => {
                onUpdateSettings({ dialogueBoost: e.target.checked });
                mpvApi.setDialogueBoost(e.target.checked, 2);
              }}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.audio_preset")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.audio_preset_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.audioPreset}
              onChange={(e) => {
                const v = e.target.value as AudioPreset;
                onUpdateSettings({ audioPreset: v });
                mpvApi.setAudioPreset(v);
              }}
            >
              <option value="default">{t("ws.preset_standard")}</option>
              <option value="cinema">{t("ws.preset_cinema")}</option>
              <option value="night">{t("ws.preset_night")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.audio_langs")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.audio_langs_desc")}
              </div>
            </div>
            <LanguageDropdown
              value={s.audioLangs}
              onChange={(csv) => {
                onUpdateSettings({ audioLangs: csv });
                mpvApi.setProperty("alang", csv);
                desktopApi.writeSmartTrackPrefs(
                  csv,
                  s.subLangs,
                  s.rejectSubWords,
                  (s.audioDubPreference ?? "original") === "original"
                );
              }}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.audio_dub")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.audio_dub_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.audioDubPreference ?? "original"}
              onChange={(e) => {
                const pref = e.target.value as "original" | "dub" | "none";
                onUpdateSettings({ audioDubPreference: pref });
                desktopApi.writeSmartTrackPrefs(
                  s.audioLangs,
                  s.subLangs,
                  s.rejectSubWords,
                  pref === "original"
                );
              }}
            >
              <option value="original">{t("ws.dub_original")}</option>
              <option value="dub">{t("ws.dub_preferred")}</option>
              <option value="none">{t("ws.dub_none")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.sub_langs")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.sub_langs_desc")}
              </div>
            </div>
            <LanguageDropdown
              value={s.subLangs}
              onChange={(csv) => {
                onUpdateSettings({ subLangs: csv });
                mpvApi.setProperty("slang", csv);
                desktopApi.writeSmartTrackPrefs(
                  s.audioLangs,
                  csv,
                  s.rejectSubWords,
                  (s.audioDubPreference ?? "original") === "original"
                );
              }}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.reject_subs")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.reject_subs_desc")}
              </div>
            </div>
            <input
              className="input-field"
              value={s.rejectSubWords}
              onChange={(e) => {
                onUpdateSettings({ rejectSubWords: e.target.value });
                desktopApi.writeSmartTrackPrefs(s.audioLangs, s.subLangs, e.target.value);
              }}
            />
          </div>

          <div className="setting-row" style={{ gap: 16, flexWrap: "wrap" }}>
            <div style={{ minWidth: 240 }}>
              <div style={{ fontWeight: 600 }}>{t("ws.sub_pos")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.sub_pos_desc")}
              </div>
            </div>
            <div style={{ display: "flex", alignItems: "center", gap: 10, flexWrap: "wrap" }}>
              <input
                type="range"
                min={0}
                max={100}
                step={1}
                value={s.subPos ?? 92}
                onChange={(e) => {
                  const v = Number(e.target.value);
                  onUpdateSettings({ subPos: v });
                  mpvApi.setProperty("sub-pos", String(v));
                }}
                style={{ width: 140, accentColor: "#f3f4f7", cursor: "pointer" }}
              />
              <span style={{ fontSize: 13, minWidth: 40, textAlign: "right" }}>{s.subPos ?? 92}%</span>
              {[
                { label: t("ws.pos_top"), val: 8 },
                { label: t("ws.pos_raised"), val: 85 },
                { label: t("ws.pos_default"), val: 92 },
                { label: t("ws.pos_bottom"), val: 100 },
              ].map((p) => (
                <button
                  key={p.val}
                  className={`tab-btn ${(s.subPos ?? 92) === p.val ? "active" : ""}`}
                  style={{ padding: "4px 10px", fontSize: 12 }}
                  onClick={() => {
                    onUpdateSettings({ subPos: p.val });
                    mpvApi.setProperty("sub-pos", String(p.val));
                  }}
                >
                  {p.label}
                </button>
              ))}
            </div>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.skip_binge")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.skip_binge_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.autoSkipBinge !== false}
              onChange={(e) => onUpdateSettings({ autoSkipBinge: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.skip_intro")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.skip_intro_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={Boolean(s.autoSkipIntro)}
              onChange={(e) => {
                const next = e.target.checked;
                onUpdateSettings({ autoSkipIntro: next });
                mpvApi.command([
                  "script-message",
                  "notify-skip-config",
                  JSON.stringify({
                    auto_skip: next,
                    auto_skip_mode: s.autoSkipMode ?? "verified_only",
                    show_notification: s.showSkipNotifications !== false,
                  }),
                ]);
              }}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.skip_source")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.skip_source_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.autoSkipMode ?? "verified_only"}
              onChange={(e) => {
                const mode = e.target.value as AutoSkipMode;
                onUpdateSettings({ autoSkipMode: mode });
                mpvApi.command([
                  "script-message",
                  "notify-skip-config",
                  JSON.stringify({
                    auto_skip: Boolean(s.autoSkipIntro),
                    auto_skip_mode: mode,
                    show_notification: s.showSkipNotifications !== false,
                  }),
                ]);
              }}
            >
              <option value="verified_only">{t("ws.skip_verified")}</option>
              <option value="verified_and_auto">{t("ws.skip_verified_auto")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.outro_binge")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.outro_binge_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.autoSkipOutroBinge !== false}
              onChange={(e) => onUpdateSettings({ autoSkipOutroBinge: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.outro_always")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.outro_always_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={Boolean(s.autoSkipOutro)}
              onChange={(e) => onUpdateSettings({ autoSkipOutro: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.outro_source")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.outro_source_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.autoSkipOutroMode ?? "verified_only"}
              onChange={(e) => onUpdateSettings({ autoSkipOutroMode: e.target.value as AutoSkipMode })}
            >
              <option value="verified_only">{t("ws.outro_verified")}</option>
              <option value="verified_and_auto">{t("ws.skip_verified_auto")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.skip_notifs")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.skip_notifs_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.showSkipNotifications !== false}
              onChange={(e) => {
                const next = e.target.checked;
                onUpdateSettings({ showSkipNotifications: next });
                mpvApi.command([
                  "script-message",
                  "notify-skip-config",
                  JSON.stringify({
                    auto_skip: Boolean(s.autoSkipIntro),
                    auto_skip_mode: s.autoSkipMode ?? "verified_only",
                    show_notification: next,
                  }),
                ]);
              }}
            />
          </div>
        </div>
      )}

      {tab === "video" && (
        <div className="settings-section">
          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.rtx_vsr")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.rtx_vsr_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.rtxVsrEnabled}
              onChange={(e) => {
                const next = e.target.checked;
                onUpdateSettings({ rtxVsrEnabled: next });
                desktopApi.setRtxVsrPersisted(next);
                if (next !== rtxVsrActive) {
                  mpvApi.toggleRtxVsr();
                }
              }}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.anime4k")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.anime4k_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.anime4kPreset}
              onChange={(e) => {
                const v = e.target.value as Anime4KPreset;
                onUpdateSettings({ anime4kPreset: v });
                mpvApi.setAnime4K(v);
              }}
            >
              <option value="off">{t("ws.off")}</option>
              <option value="fast">{t("ws.fast")}</option>
              <option value="hq">{t("ws.hq")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.svp")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.svp_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.svpEnabled}
              onChange={(e) => {
                onUpdateSettings({ svpEnabled: e.target.checked });
                mpvApi.setSvp(e.target.checked);
              }}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.visual_profile")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.visual_profile_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.visualProfile}
              onChange={(e) => {
                const v = e.target.value as VisualProfile;
                onUpdateSettings({ visualProfile: v });
                mpvApi.setVisualProfile(v);
              }}
            >
              <option value="kai">Kai</option>
              <option value="vivid">Vivid</option>
              <option value="original">Original</option>
            </select>
          </div>
        </div>
      )}

      {tab === "appearance" && (
        <div className="settings-section">
          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.ui_scale")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.ui_scale_desc")}
              </div>
            </div>
            <select
              className="select-field"
              aria-label={t("ws.ui_scale")}
              value={String(normalizeUiScale(s.uiScale))}
              onChange={(e) => {
                const next = normalizeUiScale(Number(e.target.value));
                onUpdateSettings({ uiScale: next });
                desktopApi.setUiScale(next).catch(() => {});
              }}
            >
              {UI_SCALE_OPTIONS.map((pct) => (
                <option key={pct} value={String(pct)}>
                  {pct === 100 ? t("ws.recommended") : `${pct}%`}
                </option>
              ))}
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.oled")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.oled_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.oledMode}
              onChange={(e) => onUpdateSettings({ oledMode: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.autohide_nav")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.autohide_nav_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.autoHideNav}
              onChange={(e) => onUpdateSettings({ autoHideNav: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.ratings_display")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.ratings_display_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.ratingsDisplay}
              onChange={(e) => onUpdateSettings({ ratingsDisplay: e.target.value as RatingsDisplay })}
            >
              <option value="both">{t("ws.ratings_both")}</option>
              <option value="imdb">{t("ws.ratings_imdb")}</option>
              <option value="letterboxd">{t("ws.ratings_lb")}</option>
              <option value="all">{t("ws.ratings_all")}</option>
              <option value="off">{t("ws.ratings_off")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("settings.app_language")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("settings.app_language_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={lang}
              onChange={(e) => setLang(e.target.value as AppLang)}
            >
              <option value="en">English</option>
              <option value="ko">한국어 (Korean)</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.meta_lang")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.meta_lang_desc")}
              </div>
            </div>
            <MetadataLanguageDropdown
              value={s.metadataLanguage}
              onChange={(tag) => onUpdateSettings({ metadataLanguage: tag })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.poster_ratings")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.poster_ratings_desc")}
              </div>
            </div>
            <input
              type="checkbox"
              checked={s.posterRatings !== false && s.ratingsDisplay !== "off"}
              disabled={s.ratingsDisplay === "off"}
              onChange={(e) => onUpdateSettings({ posterRatings: e.target.checked })}
            />
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.rpdb_key")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.rpdb_key_desc")}
              </div>
              {rpdbMsg && (
                <div style={{ fontSize: 12, color: rpdbMsg.ok ? "#4ade80" : "#f87171", marginTop: 4 }}>
                  {rpdbMsg.text}
                </div>
              )}
            </div>
            <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
              <input
                className="input-field"
                value={rpdbDraft}
                onChange={(e) => {
                  setRpdbDraft(e.target.value);
                  setRpdbMsg(null);
                }}
                placeholder={t("ws.rpdb_placeholder")}
              />
              <button
                className="btn-secondary"
                disabled={verifyingRpdb}
                onClick={async () => {
                  const trimmed = rpdbDraft.trim();
                  if (!trimmed) {
                    onUpdateSettings({ rpdbApiKey: "" });
                    setRpdbMsg({ ok: true, text: t("ws.cleared") });
                    return;
                  }
                  setVerifyingRpdb(true);
                  const res = await verifyRpdbApiKey(trimmed);
                  setVerifyingRpdb(false);
                  if (res.ok) {
                    onUpdateSettings({ rpdbApiKey: trimmed });
                    setRpdbMsg({ ok: true, text: t("ws.verified_saved") });
                  } else {
                    setRpdbMsg({ ok: false, text: res.error || "Invalid RPDB API key" });
                  }
                }}
              >
                {verifyingRpdb ? t("ws.verifying") : t("ws.verify_save")}
              </button>
            </div>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.hero_source")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.hero_source_desc")}
              </div>
            </div>
            <select
              className="select-field"
              value={s.heroSource}
              onChange={(e) =>
                onUpdateSettings({
                  heroSource: e.target.value as ProfileSettings["heroSource"],
                })
              }
            >
              <option value="cinemeta">{t("ws.hero_catalogs")}</option>
              <option value="anime_schedule">{t("ws.hero_anime")}</option>
              <option value="off">{t("ws.hero_off")}</option>
            </select>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.tmdb_key")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.tmdb_key_desc")}
              </div>
              {tmdbMsg && (
                <div style={{ fontSize: 12, color: tmdbMsg.ok ? "#4ade80" : "#f87171", marginTop: 4 }}>
                  {tmdbMsg.text}
                </div>
              )}
            </div>
            <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
              <input
                className="input-field"
                value={tmdbDraft}
                onChange={(e) => {
                  setTmdbDraft(e.target.value);
                  setTmdbMsg(null);
                }}
                placeholder={t("ws.tmdb_placeholder")}
              />
              <button
                className="btn-secondary"
                disabled={verifyingTmdb}
                onClick={async () => {
                  const trimmed = tmdbDraft.trim();
                  if (!trimmed) {
                    onUpdateSettings({ tmdbApiKey: "" });
                    setTmdbMsg({ ok: true, text: t("ws.cleared") });
                    return;
                  }
                  setVerifyingTmdb(true);
                  const res = await verifyTmdbApiKey(trimmed);
                  setVerifyingTmdb(false);
                  if (res.ok) {
                    onUpdateSettings({ tmdbApiKey: trimmed });
                    setTmdbMsg({ ok: true, text: t("ws.verified_saved") });
                  } else {
                    setTmdbMsg({ ok: false, text: res.error || "Invalid TMDB API key" });
                  }
                }}
              >
                {verifyingTmdb ? t("ws.verifying") : t("ws.verify_save")}
              </button>
            </div>
          </div>

          <div className="setting-row">
            <div>
              <div style={{ fontWeight: 600 }}>{t("ws.mdblist_key")}</div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {t("ws.mdblist_key_desc")}
              </div>
              {mdblistMsg && (
                <div style={{ fontSize: 12, color: mdblistMsg.ok ? "#4ade80" : "#f87171", marginTop: 4 }}>
                  {mdblistMsg.text}
                </div>
              )}
            </div>
            <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
              <input
                className="input-field"
                value={mdblistDraft}
                onChange={(e) => {
                  setMdblistDraft(e.target.value);
                  setMdblistMsg(null);
                }}
                placeholder={t("ws.mdblist_placeholder")}
              />
              <button
                className="btn-secondary"
                disabled={verifyingMdblist}
                onClick={async () => {
                  const trimmed = mdblistDraft.trim();
                  if (!trimmed) {
                    onUpdateSettings({ mdblistApiKey: "" });
                    setMdblistMsg({ ok: true, text: t("ws.cleared") });
                    return;
                  }
                  setVerifyingMdblist(true);
                  const res = await verifyMdblistApiKey(trimmed);
                  setVerifyingMdblist(false);
                  if (res.ok) {
                    onUpdateSettings({ mdblistApiKey: trimmed });
                    setMdblistMsg({ ok: true, text: t("ws.verified_saved") });
                  } else {
                    setMdblistMsg({ ok: false, text: res.error || "Invalid MDBList API key" });
                  }
                }}
              >
                {verifyingMdblist ? t("ws.verifying") : t("ws.verify_save")}
              </button>
            </div>
          </div>
        </div>
      )}

      {tab === "desktop" && (
        <>
          <div className="settings-section">
            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.discord")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("ws.discord_desc")}
                </div>
              </div>
              <input
                type="checkbox"
                checked={desktop.discordRpc}
                onChange={(e) => updateDesktop({ discordRpc: e.target.checked })}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.close_exit")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("ws.close_exit_desc")}
                </div>
              </div>
              <input
                type="checkbox"
                checked={desktop.closeOnExit}
                onChange={(e) => updateDesktop({ closeOnExit: e.target.checked })}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.pause_min")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("ws.pause_min_desc")}
                </div>
              </div>
              <input
                type="checkbox"
                checked={desktop.pauseOnMinimize}
                onChange={(e) => updateDesktop({ pauseOnMinimize: e.target.checked })}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.pause_blur")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("ws.pause_blur_desc")}
                </div>
              </div>
              <input
                type="checkbox"
                checked={desktop.pauseOnLostFocus}
                onChange={(e) => updateDesktop({ pauseOnLostFocus: e.target.checked })}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.start_fs")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {t("ws.start_fs_desc")}
                </div>
              </div>
              <input
                type="checkbox"
                checked={desktop.autoFullscreen}
                onChange={(e) => updateDesktop({ autoFullscreen: e.target.checked })}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ display: "flex", alignItems: "center", gap: 8, fontWeight: 600 }}>
                  <span>{t("ws.p2p_engine")}</span>
                  <span
                    title="Built-in Rust librqbit P2P engine (Beta). Windows Firewall may prompt on first torrent playback. External Stremio Service (127.0.0.1:11470) and Debrid addons work seamlessly alongside it."
                    style={{
                      fontSize: 11,
                      fontWeight: 700,
                      letterSpacing: "0.04em",
                      textTransform: "uppercase",
                      padding: "2px 7px",
                      borderRadius: 999,
                      background: "rgba(245, 197, 24, 0.16)",
                      color: "#f5c518",
                      border: "1px solid rgba(245, 197, 24, 0.35)",
                    }}
                  >
                    Beta
                  </span>
                </div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  Status:{" "}
                  {s.disableP2P
                    ? "Disabled (P2P streaming turned off)"
                    : serverOk === null
                    ? "Checking…"
                    : serverOk
                    ? "External Stremio Service connected (preferred)"
                    : "Built-in Rust P2P Engine (Beta) ready — Windows Firewall may prompt on first torrent; Stremio Service & Debrid also supported"}
                </div>
              </div>
              <input
                className="input-field"
                disabled={s.disableP2P}
                value={s.streamingServerUrl}
                onChange={(e) => onUpdateSettings({ streamingServerUrl: e.target.value })}
              />
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.diagnostics")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  {mpvStat?.loaded
                    ? `${mpvStat.version || "libmpv loaded"} · ${mpvStat.portable_config}`
                    : mpvStat?.error || "libmpv not loaded"}
                </div>
              </div>
              <button className="btn-secondary" onClick={() => desktopApi.openPortableConfig()}>
                <FolderOpen size={15} /> {t("ws.open_config")}
              </button>
            </div>

            <div className="setting-row">
              <div>
                <div style={{ fontWeight: 600 }}>{t("ws.updates")}</div>
                <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                  Current: v{CURRENT_VERSION}
                  {updateResult
                    ? updateResult.hasUpdate
                      ? ` · Update available: v${updateResult.latestVersion}`
                      : " · Up to date"
                    : updateErr
                    ? ` · ${updateErr}`
                    : ""}
                </div>
              </div>
              <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
                {updateResult?.hasUpdate && (
                  <button
                    className="btn-primary"
                    onClick={async () => {
                      const targetUrl = updateResult.downloadUrl || updateResult.releaseUrl;
                      try {
                        const { open } = await import("@tauri-apps/plugin-shell");
                        await open(targetUrl);
                      } catch {
                        window.open(targetUrl, "_blank");
                      }
                    }}
                  >
                    {t("ws.download_installer")}
                  </button>
                )}
                <button
                  className="btn-secondary"
                  disabled={checkingUpdate}
                  onClick={async () => {
                    setCheckingUpdate(true);
                    setUpdateErr(null);
                    try {
                      const res = await checkForUpdate();
                      setUpdateResult(res);
                    } catch (err: any) {
                      setUpdateErr(err?.message || "Could not check GitHub releases");
                    } finally {
                      setCheckingUpdate(false);
                    }
                  }}
                >
                  {checkingUpdate ? t("ws.checking") : t("ws.check_updates")}
                </button>
              </div>
            </div>
          </div>

          <div className="settings-section" style={{ display: "flex", justifyContent: "space-between", alignItems: "center", flexWrap: "wrap", gap: 16 }}>
            <div>
              <div style={{ fontWeight: 600, marginBottom: 6 }}>{t("ws.profile_name")}</div>
              <div style={{ display: "flex", gap: 8, alignItems: "center" }}>
                <input
                  className="input-field"
                  value={nameDraft}
                  onChange={(e) => {
                    setNameDraft(e.target.value);
                    setNameSaved(false);
                  }}
                  placeholder={t("ws.profile_name_placeholder")}
                />
                <button
                  className="btn-secondary"
                  onClick={() => {
                    const trimmed = nameDraft.trim();
                    if (!trimmed) return;
                    onUpdateProfile({ ...profile, name: trimmed });
                    setNameSaved(true);
                  }}
                >
                  {nameSaved ? t("ws.saved") : t("ws.rename")}
                </button>
              </div>
              <div style={{ fontSize: 12.5, color: "var(--text-muted)", marginTop: 6 }}>
                {profile.email || (profile.authKey ? t("ws.signed_in_stremio") : t("ws.guest_profile"))}
              </div>
            </div>
            <div style={{ display: "flex", gap: 10 }}>
              <label style={{ display: "flex", alignItems: "center", gap: 6, fontSize: 13 }}>
                <input
                  type="checkbox"
                  checked={profile.shareStreams}
                  onChange={(e) => onUpdateProfile({ ...profile, shareStreams: e.target.checked })}
                />
                {t("ws.share_addons")}
              </label>
              <button
                className="btn-secondary"
                style={{ color: "#f87171", borderColor: "rgba(248,113,113,0.35)" }}
                onClick={() => setConfirmDeleteOpen(true)}
              >
                <Trash2 size={15} /> {t("ws.remove_profile")}
              </button>
            </div>
          </div>
        </>
      )}

      {confirmDeleteOpen && (
        <ConfirmModal
          title={t("settings.delete_profile_title")}
          message={t("settings.delete_profile_msg", { name: profile.name })}
          confirmLabel={t("common.delete")}
          cancelLabel={t("common.cancel")}
          danger
          onConfirm={() => {
            setConfirmDeleteOpen(false);
            deleteProfile(profile.id);
            onProfileDeleted();
          }}
          onCancel={() => setConfirmDeleteOpen(false)}
        />
      )}
    </div>
  );
};
