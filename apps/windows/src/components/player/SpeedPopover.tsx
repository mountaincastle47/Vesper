import React from "react";
import { Check } from "lucide-react";
import { mpvApi } from "../../services/mpv";

interface Props {
  speed: number;
  open: boolean;
  onToggleOpen: () => void;
  onClose: () => void;
  onSpeedChange?: (nextSpeed: number) => void;
}

const SPEED_PRESETS = [0.25, 0.5, 0.75, 1, 1.25, 1.5, 1.75, 2] as const;

export const SpeedPopover: React.FC<Props> = React.memo(({
  speed,
  open,
  onToggleOpen,
  onClose,
  onSpeedChange,
}) => (
  <div className="speed-popover-wrap">
    {open && (
      <div className="speed-popover" onClick={(e) => e.stopPropagation()}>
        <div className="speed-popover-custom">
          <div style={{ display: "flex", justifyContent: "space-between", fontSize: 12, color: "var(--text-muted)", marginBottom: 6 }}>
            <span>Custom</span>
            <span style={{ color: "var(--text)", fontWeight: 600 }}>
              {speed.toFixed(2).replace(/\.?0+$/, "")}x
            </span>
          </div>
          <input
            type="range"
            min={0.25}
            max={2.0}
            step={0.05}
            value={speed}
            aria-label="Custom playback speed"
            style={{ width: "100%", accentColor: "#f3f4f7", cursor: "pointer" }}
            onChange={(e) => {
              const val = Number(e.target.value);
              if (onSpeedChange) onSpeedChange(val);
              else mpvApi.setProperty("speed", String(val));
            }}
          />
        </div>
        {SPEED_PRESETS.map((sp) => {
          const isActive = Math.abs(speed - sp) < 0.01;
          return (
            <button
              key={sp}
              type="button"
              className={`speed-popover-item ${isActive ? "active" : ""}`}
              onClick={() => {
                if (onSpeedChange) onSpeedChange(sp);
                else mpvApi.setProperty("speed", String(sp));
                onClose();
              }}
            >
              <span>{sp === 1 ? "Normal" : `${sp}x`}</span>
              {isActive && <Check size={14} />}
            </button>
          );
        })}
      </div>
    )}
    <button
      type="button"
      className="btn-secondary"
      style={{ padding: "6px 12px", fontSize: 12.5 }}
      title="Playback speed"
      onClick={(e) => {
        e.stopPropagation();
        onToggleOpen();
      }}
    >
      {speed === 1 ? "1x" : `${speed.toFixed(2).replace(/\.?0+$/, "")}x`}
    </button>
  </div>
));
