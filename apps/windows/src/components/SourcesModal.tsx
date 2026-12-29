import React from "react";
import { SourcesModal as SharedSourcesModal } from "@vesper/ui/components/SourcesModal";
import type { RankedStream } from "../services/types";

interface Props {
  title: string;
  streams: RankedStream[];
  loading: boolean;
  onPick: (index: number) => void;
  onClose: () => void;
}

export const SourcesModal: React.FC<Props> = (props) => (
  <SharedSourcesModal {...props} showPeerBadge />
);
