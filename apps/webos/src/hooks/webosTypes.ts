import type { MetaPreview, RankedStream } from "../services/types";

export interface PlaybackSession {
  item: MetaPreview;
  videoId: string;
  title: string;
  subtitle?: string;
  streams: RankedStream[];
  currentIdx: number;
  attempts: number;
  startSecs: number;
  isBinge?: boolean;
  videoHash?: string;
  videoSize?: number;
  streamCorsAllowed?: boolean;
}

export interface SourcesModalState {
  item: MetaPreview;
  videoId: string;
  label?: string;
  rawStreams: Array<{ addonName: string; stream: any }>;
  streams: RankedStream[];
  loading: boolean;
}
