import {
  FAILOVER_MAX_TRIES,
  FAILOVER_STALL_MS,
  computeEpisodeAccuracy,
  computeTitleAccuracy,
  detectCacheTier,
  findLowerQualityFallback,
  isSampleOrExtra,
  rankStreamsCore,
} from "@vesper/core/streamsResolver";
import {
  DEFAULT_STREAMING_SERVER_URL,
  resolveP2PStreamUrl,
} from "@vesper/core/p2pStreams";
import type { RankedStream, RawStream, StreamPreference, StreamSortOrder } from "./types";

export {
  FAILOVER_MAX_TRIES,
  FAILOVER_STALL_MS,
  computeEpisodeAccuracy,
  computeTitleAccuracy,
  detectCacheTier,
  findLowerQualityFallback,
  isSampleOrExtra,
};

export function resolveStreamUrl(
  stream: RawStream,
  streamingServerUrl: string = DEFAULT_STREAMING_SERVER_URL
): { url: string | null; isP2P: boolean } {
  const res = resolveP2PStreamUrl(stream, streamingServerUrl);
  return { url: res.url, isP2P: res.isP2P };
}

export function rankStreams(
  items: Array<{ addonName: string; stream: RawStream }>,
  preference: StreamPreference,
  streamingServerUrl = DEFAULT_STREAMING_SERVER_URL,
  options?: {
    disableP2P?: boolean;
    sortOrder?: StreamSortOrder;
    videoId?: string;
    titleName?: string;
  }
): RankedStream[] {
  return rankStreamsCore(items, preference, {
    sortOrder: options?.sortOrder,
    videoId: options?.videoId,
    titleName: options?.titleName,
    webosCodecSafe: false,
    annotateWebosWarnings: false,
    resolveUrl: (stream) => resolveP2PStreamUrl(stream, streamingServerUrl),
    blockNonHttp: Boolean(options?.disableP2P),
  });
}
