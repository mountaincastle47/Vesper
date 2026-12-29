import React from "react";
import { ArrowLeft, Maximize2, Minimize2, PictureInPicture2, Sparkles } from "lucide-react";
import { mpvApi } from "../../services/mpv";

interface Props {
  title: string;
  subtitle?: string;
  rtxUi: { cls: string; label: string; detail: string };
  clockStr: string;
  etaStr: string;
  isFullscreen: boolean;
  onBack: () => void;
  onToggleFullscreen: () => void;
}

export const PlayerTopBar: React.FC<Props> = React.memo(({
  title,
  subtitle,
  rtxUi,
  clockStr,
  etaStr,
  isFullscreen,
  onBack,
  onToggleFullscreen,
}) => (
  <div className="player-top">
    <div style={{ display: "flex", alignItems: "center", gap: 14 }}>
      <button className="btn-secondary" style={{ padding: "8px 14px" }} onClick={onBack}>
        <ArrowLeft size={16} /> Back
      </button>
      <div>
        <div style={{ fontFamily: "var(--font-serif)", fontSize: 24, lineHeight: 1.1 }}>{title}</div>
        {subtitle && <div style={{ fontSize: 12.5, color: "var(--text-muted)" }}>{subtitle}</div>}
      </div>
    </div>

    <div style={{ display: "flex", alignItems: "center", gap: 10 }}>
      <button
        className={`badge-chip ${rtxUi.cls}`}
        style={{ cursor: "pointer", padding: "6px 12px" }}
        onClick={() => mpvApi.toggleRtxVsr()}
        title={`${rtxUi.detail} (Shift+R)`}
      >
        <Sparkles size={13} />
        {rtxUi.label}
      </button>

      <div className="badge-chip" style={{ padding: "6px 12px" }}>
        {clockStr}
        {etaStr ? ` · Ends ${etaStr}` : ""}
      </div>

      <button
        className="nav-btn"
        data-tooltip="Picture-in-Picture"
        aria-label="Picture-in-Picture"
        onClick={() => mpvApi.togglePip()}
      >
        <PictureInPicture2 size={18} />
      </button>
      <button
        className="nav-btn"
        data-tooltip="Fullscreen (F)"
        aria-label="Fullscreen (F)"
        onClick={onToggleFullscreen}
      >
        {isFullscreen ? <Minimize2 size={18} /> : <Maximize2 size={18} />}
      </button>
    </div>
  </div>
));
