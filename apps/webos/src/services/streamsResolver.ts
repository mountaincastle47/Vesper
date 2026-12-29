import {
  FAILOVER_MAX_TRIES,
  FAILOVER_STALL_MS,
  computeEpisodeAccuracy,
  computeTitleAccuracy,
  detectCacheTier as coreDetectCacheTier,
  evaluateWebosCodecSafety,
  findLowerQualityFallback,
  isSampleOrExtra,
  rankStreamsCore,
  resolveHttpStreamUrl,
} from "@vesper/core/streamsResolver";
import { resolveP2PStreamUrl } from "@vesper/core/p2pStreams";
import type { RankedStream, RawStream, StreamPreference, StreamSortOrder } from "./types";

export {
  FAILOVER_MAX_TRIES,
  FAILOVER_STALL_MS,
  computeEpisodeAccuracy,
  computeTitleAccuracy,
  evaluateWebosCodecSafety,
  findLowerQualityFallback,
  isSampleOrExtra,
};

export function resolveStreamUrl(
  stream: RawStream,
  streamingServerUrl?: string
): { url: string | null; isP2P: boolean } {
  if (__NO_P2P__) {
    const res = resolveHttpStreamUrl(stream);
    return { url: res.url, isP2P: false };
  }
  const res = resolveP2PStreamUrl(stream, streamingServerUrl);
  return { url: res.url, isP2P: res.isP2P };
}

export function detectCacheTier(text: string, isP2P = false): number {
  return coreDetectCacheTier(text, __NO_P2P__ ? false : isP2P);
}

export function rankStreams(
  items: Array<{ addonName: string; stream: RawStream }>,
  preference: StreamPreference,
  streamingServerUrl?: string,
  options?: {
    disableP2P?: boolean;
    webosCodecSafe?: boolean;
    sortOrder?: StreamSortOrder;
    videoId?: string;
    titleName?: string;
  }
): RankedStream[] {
  const webosCodecSafe = options?.webosCodecSafe ?? true;
  return rankStreamsCore(items, preference, {
    sortOrder: options?.sortOrder,
    videoId: options?.videoId,
    titleName: options?.titleName,
    webosCodecSafe,
    annotateWebosWarnings: true,
    resolveUrl: __NO_P2P__
      ? resolveHttpStreamUrl
      : (stream) => resolveP2PStreamUrl(stream, streamingServerUrl),
    blockNonHttp: __NO_P2P__ ? true : Boolean(options?.disableP2P),
  });
}
