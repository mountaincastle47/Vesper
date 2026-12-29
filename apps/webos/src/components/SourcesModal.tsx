import React from "react";
import { SourcesModal as SharedSourcesModal } from "@vesper/ui/components/SourcesModal";
import { useI18n } from "../services/i18n";
import type { RankedStream } from "../services/types";

interface Props {
  title: string;
  streams: RankedStream[];
  loading: boolean;
  disableP2P?: boolean;
  onToggleP2P?: () => void;
  onPick: (index: number) => void;
  onClose: () => void;
}

export const SourcesModal: React.FC<Props> = (props) => {
  const { title, streams, loading, onPick, onClose } = props;
  const { t } = useI18n();
  const headerExtra = __NO_P2P__ ? (
    <span className="direct-only-badge" style={{ marginRight: 10 }}>
      <span className="status-dot" />
      {t("settings.direct_only_badge")}
    </span>
  ) : (
    <button
      type="button"
      data-autofocus={streams.length === 0 ? "true" : undefined}
      className={`p2p-toggle-btn ${props.disableP2P ? "off" : "on"}`}
      style={{ marginRight: 10 }}
      onClick={props.onToggleP2P}
    >
      <span className="status-dot" />
      {props.disableP2P ? t("p2p.off_label") : t("p2p.on_label")}
    </button>
  );

  const emptyHint =
    !__NO_P2P__ && props.disableP2P ? (
      <div style={{ marginTop: 8, fontSize: 13, color: "#fbbf24" }}>
        {t("sources.empty_p2p_hint")}
      </div>
    ) : null;

  return (
    <SharedSourcesModal
      title={title}
      streams={streams}
      loading={loading}
      headerExtra={headerExtra}
      emptyHint={emptyHint}
      showPeerBadge={!__NO_P2P__}
      onPick={onPick}
      onClose={onClose}
    />
  );
};
