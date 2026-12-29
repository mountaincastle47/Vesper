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
}

export interface SourcesModalState {
  item: MetaPreview;
  videoId: string;
  label?: string;
  streams: RankedStream[];
  loading: boolean;
}

export type WindowsPlayerLaunchRequest =
  | {
      id: number;
      kind: "play_item";
      item: MetaPreview;
      videoId?: string;
      episodeLabel?: string;
      isBinge?: boolean;
    }
  | {
      id: number;
      kind: "start_stream";
      session: PlaybackSession;
      idx: number;
      resumeSecs: number;
    }
  | {
      id: number;
      kind: "local_file";
      path: string;
      title: string;
      isEp: boolean;
    };
