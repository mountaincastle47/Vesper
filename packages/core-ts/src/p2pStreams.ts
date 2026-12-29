import type { RawStream } from "./types";
import type { ResolvedStreamUrl } from "./streamsResolver";

export const DEFAULT_STREAMING_SERVER_URL = "http://127.0.0.1:11470";

/**
 * Resolves either a direct URL or a P2P infoHash stream via the local streaming server.
 * Kept in a separate entrypoint so No-P2P builds tree-shake it completely out of the bundle.
 */
export function resolveP2PStreamUrl(
  stream: RawStream,
  streamingServerUrl: string = DEFAULT_STREAMING_SERVER_URL
): ResolvedStreamUrl {
  if (stream.url) {
    return {
      url: stream.url,
      isP2P: false,
      extra: { infoHash: stream.infoHash, fileIdx: stream.fileIdx },
    };
  }
  if (stream.infoHash) {
    const base = (streamingServerUrl || DEFAULT_STREAMING_SERVER_URL).replace(/\/+$/, "");
    const idx = stream.fileIdx ?? 0;
    return {
      url: `${base}/${stream.infoHash}/${idx}`,
      isP2P: true,
      extra: { infoHash: stream.infoHash, fileIdx: stream.fileIdx },
    };
  }
  return { url: null, isP2P: false };
}
