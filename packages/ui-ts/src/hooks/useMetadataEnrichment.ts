import { useEffect, useState } from "react";
import { fetchEnrichedMetadata } from "@vesper/core/metadata";
import type { EnrichedMetadata } from "@vesper/core/types";

export function useMetadataEnrichment(opts: {
  imdbId: string;
  type: string;
  title?: string;
  tmdbApiKey?: string;
  mdblistApiKey?: string;
  language?: string;
  isAnime?: boolean;
  enabled?: boolean;
}): EnrichedMetadata | null {
  const [enriched, setEnriched] = useState<EnrichedMetadata | null>(null);
  const enabled = opts.enabled !== false;

  useEffect(() => {
    if (!enabled || !opts.imdbId) {
      setEnriched(null);
      return;
    }
    let cancelled = false;
    fetchEnrichedMetadata({
      imdbId: opts.imdbId,
      type: opts.type,
      title: opts.title,
      tmdbApiKey: opts.tmdbApiKey,
      mdblistApiKey: opts.mdblistApiKey,
      language: opts.language,
      isAnime: opts.isAnime,
    })
      .then((res) => {
        if (!cancelled) setEnriched(res);
      })
      .catch(() => {
        if (!cancelled) setEnriched(null);
      });
    return () => {
      cancelled = true;
    };
  }, [
    enabled,
    opts.imdbId,
    opts.type,
    opts.title,
    opts.tmdbApiKey,
    opts.mdblistApiKey,
    opts.language,
    opts.isAnime,
  ]);

  return enriched;
}
