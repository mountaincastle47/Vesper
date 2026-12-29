import React from "react";
import { mpvApi } from "../../services/mpv";
import type { Anime4KPreset, ProfileSettings, VisualProfile } from "../../services/types";

interface Props {
  settings: ProfileSettings;
  rtxUi: { cls: string; detail: string };
  rtxVsrActive: boolean;
  rtxVsrPersisted: boolean;
  onUpdateSettings: (patch: Partial<ProfileSettings>) => void;
}

export const VideoRtxDrawer: React.FC<Props> = React.memo(({
  settings,
  rtxUi,
  rtxVsrActive,
  rtxVsrPersisted,
  onUpdateSettings,
}) => (
  <div className="player-drawer" onClick={(e) => e.stopPropagation()}>
    <h4 style={{ margin: "0 0 10px" }}>Video, RTX VSR &amp; Kai</h4>

    <div className="setting-row">
      <div>
        <div>NVIDIA RTX VSR</div>
        <div
          style={{
            fontSize: 11.5,
            color: rtxUi.cls === "rtx-standby" ? "#fcd34d" : "var(--text-muted)",
            marginTop: 2,
          }}
        >
          {rtxUi.detail}
        </div>
      </div>
      <input
        type="checkbox"
        checked={rtxVsrActive || rtxVsrPersisted}
        onChange={() => mpvApi.toggleRtxVsr()}
      />
    </div>

    <div className="setting-row">
      <span>Anime4K Shaders</span>
      <select
        className="select-field"
        value={settings.anime4kPreset ?? "off"}
        onChange={(e) => {
          const p = e.target.value as Anime4KPreset;
          onUpdateSettings({ anime4kPreset: p });
          mpvApi.setAnime4K(p);
        }}
      >
        <option value="off">Off</option>
        <option value="fast">Fast</option>
        <option value="hq">High Quality</option>
      </select>
    </div>

    <div className="setting-row">
      <span>SVP Interpolation</span>
      <input
        type="checkbox"
        checked={Boolean(settings.svpEnabled)}
        onChange={(e) => {
          const v = e.target.checked;
          onUpdateSettings({ svpEnabled: v });
          mpvApi.setSvp(v);
        }}
      />
    </div>

    <div className="setting-row">
      <span>Visual Profile</span>
      <select
        className="select-field"
        value={settings.visualProfile ?? "kai"}
        onChange={(e) => {
          const v = e.target.value as VisualProfile;
          onUpdateSettings({ visualProfile: v });
          mpvApi.setVisualProfile(v);
        }}
      >
        <option value="kai">Kai (Cinematic)</option>
        <option value="vivid">Vivid</option>
        <option value="original">Original</option>
      </select>
    </div>
  </div>
));
