import React from "react";
import { VolumeIcon } from "../VolumeIcon";
import {
  formatVolumeHudLabel,
  getVolumeTier,
  MAX_VOLUME,
  volumeFillPercent,
} from "../../services/volume";

interface Props {
  visible: boolean;
  volume: number;
  muted: boolean;
}

export const VolumeHud: React.FC<Props> = React.memo(({ visible, volume, muted }) => (
  <div
    className={`volume-hud ${visible ? "visible" : ""}`}
    data-volume-tier={getVolumeTier(volume, muted)}
    aria-live="polite"
  >
    <VolumeIcon volume={volume} muted={muted} size={42} />
    <div className="volume-hud-bar">
      <div
        className={`volume-hud-fill ${!muted && volume > 100 ? "boost" : ""}`}
        style={{ width: `${volumeFillPercent(volume, muted, MAX_VOLUME)}%` }}
      />
      <div
        className="volume-hud-dot"
        style={{ left: `${volumeFillPercent(volume, muted, MAX_VOLUME)}%` }}
      />
    </div>
    <div className={`volume-hud-label ${!muted && volume > 100 ? "boost" : ""}`}>
      {formatVolumeHudLabel(volume, muted)}
    </div>
  </div>
));
