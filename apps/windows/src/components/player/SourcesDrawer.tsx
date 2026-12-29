import React from "react";
import { mpvApi } from "../../services/mpv";
import type { RankedStream } from "../../services/types";

interface Props {
  streams: RankedStream[];
  currentStreamIdx: number;
  preloadEnabled: boolean;
  cacheDuration: number;
  formatTime: (sec: number) => string;
  onPreloadFull: () => void;
  onSwitchStream: (idx: number) => void;
  onClose: () => void;
}

export const SourcesDrawer: React.FC<Props> = React.memo(({
  streams,
  currentStreamIdx,
  preloadEnabled,
  cacheDuration,
  formatTime,
  onPreloadFull,
  onSwitchStream,
  onClose,
}) => (
  <div className="player-drawer" style={{ width: 440 }} onClick={(e) => e.stopPropagation()}>
    <div style={{ display: "flex", justifyContent: "space-between", alignItems: "center", marginBottom: 10 }}>
      <h4 style={{ margin: 0 }}>Switch Source</h4>
      <button
        className="btn-secondary"
        style={{ padding: "4px 10px", fontSize: 11.5 }}
        onClick={async () => {
          onPreloadFull();
          await mpvApi.setProperty("cache-secs", "14400");
          await mpvApi.setProperty("demuxer-readahead-secs", "14400");
          await mpvApi.setProperty("demuxer-max-bytes", "8GiB");
        }}
      >
        {preloadEnabled ? "Preloading Full Video…" : "Preload Full Video"}
      </button>
    </div>
    {cacheDuration > 0 && (
      <div style={{ fontSize: 11.5, color: "var(--text-muted)", marginBottom: 8 }}>
        Buffered ahead: {formatTime(cacheDuration)}
      </div>
    )}
    {streams.map((s, idx) => (
      <button
        key={idx}
        className={`tab-btn ${idx === currentStreamIdx ? "active" : ""}`}
        style={{ width: "100%", textAlign: "left", marginBottom: 6 }}
        onClick={() => {
          onClose();
          onSwitchStream(idx);
        }}
      >
        <strong>{s.quality}</strong> · {s.sizeLabel} · {s.release.slice(0, 42)}
      </button>
    ))}
  </div>
));
