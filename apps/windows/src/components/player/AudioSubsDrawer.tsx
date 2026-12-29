import React from "react";
import { FilePlus } from "lucide-react";
import { desktopApi, mpvApi } from "../../services/mpv";
import { parseLangPrefs } from "../../services/languages";
import {
  normalizeSubtitleLang,
  pickBestReferenceSubtitle,
  pickConsensusReferenceCandidates,
  rankSubtitleCandidates,
  type LanguageSubtitleGroup,
} from "../../services/stremio";
import type {
  AddonSubtitle,
  AudioPreset,
  MpvTrack,
  ProfileSettings,
  RankedStream,
} from "../../services/types";

export interface AudioSubsDrawerProps {
  settings: ProfileSettings;
  videoId: string;
  title: string;
  duration: number;
  activeSid: string;
  originalLang: string | null;
  tracks: MpvTrack[];
  audioTracks: MpvTrack[];
  visibleSubTracks: MpvTrack[];
  activeSubTrack?: MpvTrack | null;
  addonSubtitles: AddonSubtitle[];
  addonSubsLoading: boolean;
  addonSubError: string;
  setAddonSubError: (s: string) => void;
  langGroups: LanguageSubtitleGroup[];
  filteredLangGroups: LanguageSubtitleGroup[];
  activeAddonSubUrl: string | null;
  setActiveAddonSubUrl: (url: string | null) => void;
  activeSubLangCode: string | null;
  setActiveSubLangCode: (code: string | null) => void;
  subPickerStatus: string;
  setSubPickerStatus: (s: string) => void;
  subPickerBusy: boolean;
  setSubPickerBusy: (b: boolean) => void;
  subLangQuery: string;
  setSubLangQuery: (q: string) => void;
  showSubFiles: boolean;
  setShowSubFiles: React.Dispatch<React.SetStateAction<boolean>>;
  triedSubUrls: string[];
  setTriedSubUrls: React.Dispatch<React.SetStateAction<string[]>>;
  subDelay: number;
  setSubDelay: (v: number) => void;
  editingDelay: boolean;
  setEditingDelay: (b: boolean) => void;
  delayDraft: string;
  setDelayDraft: (s: string) => void;
  subAutoSyncStatus: string;
  subScale: number;
  subPos: number;
  subColor: string;
  activeStream?: RankedStream;
  streamReleaseText: string;
  onUpdateSettings: (patch: Partial<ProfileSettings>) => void;
  onRememberSubLang?: (lang: string | null) => void;
  pickBestForLanguage: (
    group: LanguageSubtitleGroup,
    skipUrls?: string[],
    persistRemember?: boolean
  ) => Promise<{ candidate: AddonSubtitle; idx: number; total: number } | undefined>;
  applyManualDelay: (valSec: number) => void;
  resetDelay: () => void;
  setSubtitlePos: (val: number) => void;
}

export const AudioSubsDrawer: React.FC<AudioSubsDrawerProps> = ({
  settings,
  videoId,
  title,
  duration,
  activeSid,
  originalLang,
  tracks,
  audioTracks,
  visibleSubTracks,
  activeSubTrack,
  addonSubtitles,
  addonSubsLoading,
  addonSubError,
  setAddonSubError,
  langGroups,
  filteredLangGroups,
  activeAddonSubUrl,
  setActiveAddonSubUrl,
  activeSubLangCode,
  setActiveSubLangCode,
  subPickerStatus,
  setSubPickerStatus,
  subPickerBusy,
  setSubPickerBusy,
  subLangQuery,
  setSubLangQuery,
  showSubFiles,
  setShowSubFiles,
  triedSubUrls,
  setTriedSubUrls,
  subDelay,
  setSubDelay,
  editingDelay,
  setEditingDelay,
  delayDraft,
  setDelayDraft,
  subAutoSyncStatus,
  subScale,
  subPos,
  subColor,
  activeStream,
  streamReleaseText,
  onUpdateSettings,
  onRememberSubLang,
  pickBestForLanguage,
  applyManualDelay,
  resetDelay,
  setSubtitlePos,
}) => {
  return (
<div className="player-drawer" onClick={(e) => e.stopPropagation()}>
          <h4 style={{ margin: "0 0 10px" }}>Audio &amp; Subtitles</h4>

          <div className="setting-row" style={{ paddingTop: 4 }}>
            <div>
              <div style={{ fontSize: 13.5, fontWeight: 600 }}>Dialogue Boost</div>
              <div style={{ fontSize: 11.5, color: "var(--text-muted)" }}>
                Lifts center speech above music &amp; effects
              </div>
            </div>
            <input
              type="checkbox"
              checked={settings.dialogueBoost}
              onChange={(e) => {
                const enabled = e.target.checked;
                onUpdateSettings({ dialogueBoost: enabled });
                const ch = audioTracks.find((t) => t.selected)?.["demux-channel-count"] ?? 2;
                mpvApi.setDialogueBoost(enabled, ch);
              }}
            />
          </div>

          <div className="setting-row">
            <span style={{ fontSize: 13.5 }}>Audio Preset</span>
            <select
              className="select-field"
              value={settings.audioPreset}
              onChange={(e) => {
                const preset = e.target.value as AudioPreset;
                onUpdateSettings({ audioPreset: preset });
                mpvApi.setAudioPreset(preset);
              }}
            >
              <option value="default">Standard</option>
              <option value="cinema">Cinema (Bass)</option>
              <option value="night">Night Mode</option>
            </select>
          </div>

          <div style={{ fontSize: 12, color: "var(--text-dim)", margin: "12px 0 6px" }}>AUDIO TRACKS</div>
          {audioTracks.map((t) => (
            <button
              key={t.id}
              className={`tab-btn ${t.selected ? "active" : ""}`}
              style={{ width: "100%", textAlign: "left", marginBottom: 6 }}
              onClick={() => mpvApi.setProperty("aid", String(t.id))}
            >
              {t.lang ? `[${t.lang.toUpperCase()}] ` : ""}
              {t.title || `Track ${t.id}`} {t.codec ? `(${t.codec})` : ""}
            </button>
          ))}

          <div style={{ fontSize: 12, color: "var(--text-dim)", margin: "12px 0 6px", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span>SUBTITLES</span>
            <button
              className="btn-secondary"
              style={{ padding: "3px 9px", fontSize: 11.5 }}
              onClick={async () => {
                setAddonSubError("");
                const path = await desktopApi.pickSubtitleFile();
                if (path) {
                  try {
                    const prefLang = parseLangPrefs(settings.subLangs)[0];
                    const prepared = await desktopApi.prepareSubtitleFile(path, prefLang);
                    await mpvApi.command(["sub-add", prepared, "select"]);
                    setActiveAddonSubUrl(null);
                  } catch (err: any) {
                    setAddonSubError(err?.message || "Failed to load subtitle file");
                  }
                }
              }}
            >
              <FilePlus size={12} /> Load File…
            </button>
          </div>
          {addonSubError && (
            <div style={{ fontSize: 11.5, color: "#f87171", marginBottom: 6 }}>{addonSubError}</div>
          )}
          <button
            className={`tab-btn ${activeSid === "no" && !activeSubLangCode ? "active" : ""}`}
            style={{ width: "100%", textAlign: "left", marginBottom: 6 }}
            onClick={() => {
              setActiveAddonSubUrl(null);
              setActiveSubLangCode(null);
              setSubPickerStatus("");
              onRememberSubLang?.("off");
              mpvApi.command(["script-message", "user-sub-override", "no"]).catch(() => {});
              mpvApi.setProperty("sid", "no");
            }}
          >
            Off
          </button>
          {visibleSubTracks.map((t) => {
            const isTrackActive = String(t.id) === activeSid;
            return (
              <button
                key={t.id}
                className={`tab-btn ${isTrackActive ? "active" : ""}`}
                style={{ width: "100%", textAlign: "left", marginBottom: 6 }}
                onClick={() => {
                  setActiveAddonSubUrl(null);
                  setActiveSubLangCode(null);
                  setSubPickerStatus("");
                  onRememberSubLang?.(t.lang ? normalizeSubtitleLang(t.lang).code : null);
                  mpvApi.command(["script-message", "user-sub-override", String(t.id)]).catch(() => {});
                  mpvApi.setProperty("sid", String(t.id));
                }}
              >
                {t.lang ? `[${t.lang.toUpperCase()}] ` : ""}
                {t.title || `Subtitle ${t.id}`}
              </button>
            );
          })}

          <div style={{ fontSize: 12, color: "var(--text-dim)", margin: "12px 0 6px", display: "flex", justifyContent: "space-between", alignItems: "center" }}>
            <span>SUBTITLE LANGUAGE (AUTO-MATCH)</span>
            {filteredLangGroups.length > 0 && (
              <span style={{ fontSize: 11, color: "var(--text-muted)" }}>
                {filteredLangGroups.length}{" "}
                {filteredLangGroups.length === 1 ? "language" : "languages"} ·{" "}
                {filteredLangGroups.reduce((sum, g) => sum + g.count, 0)} files
              </span>
            )}
          </div>
          {subPickerStatus && (
            <div
              style={{
                fontSize: 11.5,
                color: "var(--accent, #e5a00d)",
                background: "rgba(255,255,255,0.05)",
                borderRadius: 6,
                padding: "6px 8px",
                marginBottom: 8,
                display: "flex",
                justifyContent: "space-between",
                alignItems: "center",
                gap: 8,
              }}
            >
              <span>{subPickerStatus}</span>
              {activeSubLangCode && !subPickerBusy && (
                <button
                  className="btn-secondary"
                  style={{ padding: "2px 8px", fontSize: 11, whiteSpace: "nowrap" }}
                  onClick={() => {
                    const grp = langGroups.find((g) => g.code === activeSubLangCode);
                    if (grp) pickBestForLanguage(grp, triedSubUrls);
                  }}
                >
                  Try Next
                </button>
              )}
            </div>
          )}
          {addonSubsLoading && addonSubtitles.length === 0 ? (
            <div style={{ fontSize: 12, color: "var(--text-muted)", marginBottom: 8 }}>
              Searching subtitle addons…
            </div>
          ) : addonSubtitles.length === 0 ? (
            <div style={{ fontSize: 12, color: "var(--text-muted)", marginBottom: 8 }}>
              No addon subtitles found
            </div>
          ) : (
            <>
              <input
                className="input-field"
                style={{ width: "100%", padding: "6px 10px", fontSize: 12.5, marginBottom: 8 }}
                placeholder="Filter language (e.g. Korean, English)…"
                value={subLangQuery}
                onChange={(e) => setSubLangQuery(e.target.value)}
              />
              <div style={{ maxHeight: 190, overflowY: "auto", marginBottom: 6 }}>
                {filteredLangGroups.map((grp) => (
                  <button
                    key={grp.code}
                    className={`tab-btn ${Boolean(activeSubTrack?.external && activeSubLangCode === grp.code) ? "active" : ""}`}
                    disabled={subPickerBusy}
                    style={{
                      width: "100%",
                      textAlign: "left",
                      marginBottom: 6,
                      display: "flex",
                      justifyContent: "space-between",
                      alignItems: "center",
                    }}
                    onClick={() => pickBestForLanguage(grp, [])}
                  >
                    <span>{grp.name}</span>
                    <span style={{ fontSize: 11, color: "var(--text-muted)" }}>
                      {grp.count} {grp.count === 1 ? "file" : "files"}
                    </span>
                  </button>
                ))}
              </div>
              {activeSubLangCode && (
                <div style={{ marginBottom: 6 }}>
                  <button
                    className="btn-secondary"
                    style={{ width: "100%", fontSize: 11.5, padding: "4px 8px" }}
                    onClick={() => setShowSubFiles((v) => !v)}
                  >
                    {showSubFiles ? "Hide individual files" : "Browse individual files"}
                  </button>
                  {showSubFiles && (
                    <div style={{ maxHeight: 140, overflowY: "auto", marginTop: 6 }}>
                      {rankSubtitleCandidates(
                        langGroups.find((g) => g.code === activeSubLangCode)?.candidates || [],
                        { releaseText: streamReleaseText, videoId, titleName: title }
                      ).map((sub) => (
                        <button
                          key={`${sub.addonName}-${sub.url}`}
                          className={`tab-btn ${activeAddonSubUrl === sub.url ? "active" : ""}`}
                          style={{ width: "100%", textAlign: "left", marginBottom: 4, fontSize: 11.5 }}
                          onClick={async () => {
                            setAddonSubError("");
                            setSubPickerBusy(true);
                            try {
                              const fpsStr = await Promise.race([
                                mpvApi.getProperty("container-fps").catch(() => null),
                                new Promise<null>((res) => window.setTimeout(() => res(null), 250)),
                              ]);
                              const videoFps = fpsStr ? parseFloat(fpsStr) : undefined;
                              const refSub =
                                pickBestReferenceSubtitle(addonSubtitles, sub.url, {
                                  releaseText: streamReleaseText,
                                  videoId,
                                  videoFps: Number.isFinite(videoFps) ? videoFps : undefined,
                                }) ||
                                pickConsensusReferenceCandidates(
                                  addonSubtitles,
                                  sub.url,
                                  originalLang ?? undefined,
                                  {
                                    releaseText: streamReleaseText,
                                    videoId,
                                    videoFps: Number.isFinite(videoFps) ? videoFps : undefined,
                                  },
                                  1
                                )[0];
                              const verified = await desktopApi.fetchAndVerifySubtitle(
                                sub.url,
                                duration > 0 ? duration : undefined,
                                Number.isFinite(videoFps) ? videoFps : undefined,
                                sub.fpsMilli,
                                sub.matchType?.toLowerCase() === "h" ? undefined : refSub?.url,
                                sub.lang
                              );
                              const prevExternal = tracks.filter((t) => t.type === "sub" && t.external);
                              for (const ext of prevExternal) {
                                await mpvApi.command(["sub-remove", String(ext.id)]).catch(() => {});
                              }
                              await mpvApi.setProperty("sub-delay", "0");
                              setSubDelay(0);
                              await mpvApi.command(["script-message", "user-sub-override", "external"]).catch(() => {});
                              await mpvApi.command([
                                "sub-add",
                                verified.path,
                                "select",
                                `${sub.lang.toUpperCase()} (${sub.addonName})`,
                                sub.lang,
                              ]);
                              setActiveAddonSubUrl(sub.url);
                              onRememberSubLang?.(activeSubLangCode);
                              setSubPickerStatus(
                                `${sub.addonName} · ${verified.cue_count} cues${verified.resync_note ? ` · ${verified.resync_note}` : ""}`
                              );
                            } catch (err: any) {
                              setAddonSubError(err?.message || "Failed to load subtitle");
                            } finally {
                              setSubPickerBusy(false);
                            }
                          }}
                        >
                          <div>{sub.addonName}</div>
                          {sub.label && (
                            <div style={{ fontSize: 10.5, color: "var(--text-muted)", overflow: "hidden", textOverflow: "ellipsis", whiteSpace: "nowrap" }}>
                              {sub.label}
                            </div>
                          )}
                        </button>
                      ))}
                    </div>
                  )}
                </div>
              )}
            </>
          )}

          <div className="setting-row" style={{ flexDirection: "column", alignItems: "stretch", gap: 8 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", gap: 8 }}>
              <div style={{ display: "flex", flexDirection: "column", gap: 2 }}>
                <span style={{ fontSize: 13 }}>Subtitle Delay</span>
                {subAutoSyncStatus && (
                  <span style={{ fontSize: 11, color: "var(--accent, #e8c99b)" }}>
                    {subAutoSyncStatus}
                  </span>
                )}
              </div>
              <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
                <button
                  className="btn-secondary"
                  style={{ padding: "4px 8px", fontSize: 11.5 }}
                  title="Re-run live subtitle auto-sync"
                  onClick={() => {
                    setEditingDelay(false);
                    setSubDelay(0);
                    mpvApi.command(["script-message-to", "sub_autosync", "resync"]);
                  }}
                >
                  Auto
                </button>
                <button
                  className="btn-secondary"
                  style={{
                    padding: "4px 8px",
                    fontSize: 11.5,
                    color: Math.abs(subDelay) >= 0.01 ? "#f3d9b1" : undefined,
                    borderColor: Math.abs(subDelay) >= 0.01 ? "rgba(243,217,177,0.45)" : undefined,
                  }}
                  title="Reset subtitle delay to 0.0s and stop auto-sync"
                  onClick={resetDelay}
                >
                  Reset
                </button>
              </div>
            </div>
            <div style={{ display: "flex", alignItems: "center", justifyContent: "space-between", gap: 4 }}>
              <button
                className="btn-secondary"
                style={{ padding: "4px 8px", fontSize: 12 }}
                onClick={() => applyManualDelay(subDelay - 0.5)}
              >
                -0.5s
              </button>
              <button
                className="btn-secondary"
                style={{ padding: "4px 8px", fontSize: 12 }}
                onClick={() => applyManualDelay(subDelay - 0.1)}
              >
                -0.1s
              </button>
              {editingDelay ? (
                <input
                  autoFocus
                  className="input-field"
                  style={{ width: 78, padding: "4px 6px", fontSize: 12.5, textAlign: "center" }}
                  value={delayDraft}
                  placeholder="0.0"
                  onChange={(e) => setDelayDraft(e.target.value)}
                  onKeyDown={(e) => {
                    if (e.key === "Enter") {
                      const parsed = parseFloat(delayDraft.replace(",", "."));
                      if (Number.isFinite(parsed)) applyManualDelay(parsed);
                      setEditingDelay(false);
                    } else if (e.key === "Escape") {
                      e.stopPropagation();
                      setEditingDelay(false);
                    }
                  }}
                  onBlur={() => {
                    const parsed = parseFloat(delayDraft.replace(",", "."));
                    if (Number.isFinite(parsed)) applyManualDelay(parsed);
                    setEditingDelay(false);
                  }}
                />
              ) : (
                <button
                  className="btn-secondary"
                  style={{
                    padding: "4px 8px",
                    fontSize: 12.5,
                    minWidth: 72,
                    textAlign: "center",
                    fontVariantNumeric: "tabular-nums",
                  }}
                  title="Click to type exact delay in seconds (e.g. -2.5 or 10.3)"
                  onClick={() => {
                    setDelayDraft(subDelay === 0 ? "0" : subDelay.toFixed(2));
                    setEditingDelay(true);
                  }}
                >
                  {subDelay >= 0 ? `+${subDelay.toFixed(2)}` : subDelay.toFixed(2)}s
                </button>
              )}
              <button
                className="btn-secondary"
                style={{ padding: "4px 8px", fontSize: 12 }}
                onClick={() => applyManualDelay(subDelay + 0.1)}
              >
                +0.1s
              </button>
              <button
                className="btn-secondary"
                style={{ padding: "4px 8px", fontSize: 12 }}
                onClick={() => applyManualDelay(subDelay + 0.5)}
              >
                +0.5s
              </button>
            </div>
          </div>

          <div className="setting-row">
            <span style={{ fontSize: 13 }}>Subtitle Size</span>
            <div style={{ display: "flex", alignItems: "center", gap: 6 }}>
              <button
                className="btn-secondary"
                style={{ padding: "4px 10px" }}
                onClick={() => {
                  const next = Math.max(0.5, +(subScale - 0.1).toFixed(1));
                  onUpdateSettings({ subScale: next });
                  mpvApi.setProperty("sub-scale", String(next));
                }}
              >
                -
              </button>
              <span style={{ fontSize: 12.5, minWidth: 42, textAlign: "center" }}>{subScale.toFixed(1)}x</span>
              <button
                className="btn-secondary"
                style={{ padding: "4px 10px" }}
                onClick={() => {
                  const next = Math.min(2.0, +(subScale + 0.1).toFixed(1));
                  onUpdateSettings({ subScale: next });
                  mpvApi.setProperty("sub-scale", String(next));
                }}
              >
                +
              </button>
            </div>
          </div>

          <div className="setting-row" style={{ flexDirection: "column", alignItems: "stretch", gap: 8 }}>
            <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center" }}>
              <span style={{ fontSize: 13 }}>Subtitle Position (Top → Bottom)</span>
              <span style={{ fontSize: 12.5, color: "var(--text-muted)" }}>
                {subPos <= 20 ? "Top" : subPos <= 60 ? "Middle" : subPos <= 94 ? "Raised" : "Bottom"} · {subPos}%
              </span>
            </div>
            <input
              type="range"
              min={0}
              max={100}
              step={1}
              value={subPos}
              onChange={(e) => setSubtitlePos(Number(e.target.value))}
              style={{ width: "100%", accentColor: "#f3f4f7", cursor: "pointer" }}
            />
            <div style={{ display: "flex", gap: 6, flexWrap: "wrap" }}>
              {[
                { label: "Top", val: 8 },
                { label: "Upper", val: 25 },
                { label: "Raised", val: 85 },
                { label: "Default", val: 92 },
                { label: "Bottom", val: 100 },
              ].map((p) => (
                <button
                  key={p.label}
                  className={`tab-btn ${subPos === p.val ? "active" : ""}`}
                  style={{ padding: "3px 9px", fontSize: 11.5 }}
                  onClick={() => setSubtitlePos(p.val)}
                >
                  {p.label}
                </button>
              ))}
            </div>
          </div>

          <div className="setting-row">
            <span style={{ fontSize: 13 }}>Subtitle Color</span>
            <select
              className="select-field"
              value={subColor}
              onChange={(e) => {
                onUpdateSettings({ subColor: e.target.value });
                mpvApi.setProperty("sub-color", e.target.value);
              }}
            >
              <option value="#FFFFFF">White</option>
              <option value="#FDE047">Yellow</option>
              <option value="#67E8F9">Cyan</option>
              <option value="#E5E7EB">Soft Gray</option>
            </select>
          </div>
        </div>
  );
};
