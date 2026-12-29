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

export async function resolveWindowsPlayableUrl(
  stream: RankedStream,
  opts: {
    disableP2P: boolean;
    streamingServerUrl: string;
    checkExternalServer: (baseUrl: string) => Promise<{ running: boolean }>;
    startEmbeddedTorrent: (
      infoHashOrMagnet: string,
      fileIdx?: number,
      trackers?: string[]
    ) => Promise<{ url: string }>;
    stopEmbeddedTorrent?: () => Promise<void>;
  }
): Promise<{ url: string; source: "direct" | "external" | "embedded" }> {
  if (!stream.isP2P) {
    if (!stream.url) throw new Error("Stream has no playable URL");
    if (opts.stopEmbeddedTorrent) {
      await opts.stopEmbeddedTorrent().catch(() => {});
    }
    return { url: stream.url, source: "direct" };
  }

  if (opts.disableP2P) {
    throw new Error("P2P streaming is disabled in Vesper settings");
  }

  const external = await opts
    .checkExternalServer(opts.streamingServerUrl)
    .catch(() => ({ running: false }));
  if (external.running && stream.url) {
    return { url: stream.url, source: "external" };
  }

  const infoHashOrMagnet =
    stream.raw.infoHash?.trim() ||
    (stream.raw.url && stream.raw.url.trim().toLowerCase().startsWith("magnet:")
      ? stream.raw.url.trim()
      : "");
  if (!infoHashOrMagnet) {
    throw new Error("Torrent stream is missing infoHash / magnet URI");
  }

  const trackers = Array.isArray(stream.raw.sources)
    ? stream.raw.sources.filter(
        (s) =>
          typeof s === "string" &&
          (s.startsWith("tracker:") ||
            s.startsWith("udp://") ||
            s.startsWith("http://") ||
            s.startsWith("https://"))
      )
    : [];

  const started = await opts.startEmbeddedTorrent(
    infoHashOrMagnet,
    typeof stream.raw.fileIdx === "number" ? stream.raw.fileIdx : undefined,
    trackers
  );
  return { url: started.url, source: "embedded" };
}
