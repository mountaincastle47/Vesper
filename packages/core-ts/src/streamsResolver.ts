import { episodeAccuracyForText, titleAccuracyForText } from "./ranking";
import type { RankedStream, RawStream, StreamPreference, StreamSortOrder } from "./types";

export const FAILOVER_MAX_TRIES = 3;
export const FAILOVER_STALL_MS = 12_000;

export function extractResolution(text: string): { res: number; label: string } {
  const lower = text.toLowerCase();
  if (/\b(2160p|4k|uhd)\b/.test(lower)) return { res: 2160, label: "4K" };
  if (/\b1080p\b/.test(lower)) return { res: 1080, label: "1080p" };
  if (/\b720p\b/.test(lower)) return { res: 720, label: "720p" };
  if (/\b(480p|576p|sd)\b/.test(lower)) return { res: 480, label: "480p" };
  return { res: 0, label: "" };
}

export function extractHdr(text: string): string {
  const lower = text.toLowerCase();
  const hasDv = /\b(dv|dovi|dolby\.?vision)\b/.test(lower);
  const hasHdr10Plus = /\bhdr10\+|hdr10plus\b/.test(lower);
  const hasHdr = /\b(hdr|hdr10|10bit|10-bit)\b/.test(lower);
  if (hasDv && (hasHdr10Plus || hasHdr)) return "DV + HDR";
  if (hasDv) return "Dolby Vision";
  if (hasHdr10Plus) return "HDR10+";
  if (hasHdr) return "HDR10";
  return "";
}

export function extractAudio(text: string): string {
  const lower = text.toLowerCase();
  if (/\btruehd\b/.test(lower) && /\batmos\b/.test(lower)) return "TrueHD Atmos";
  if (/\btruehd\b/.test(lower)) return "TrueHD";
  if (/\bdts-?hd\.?\s?ma\b/.test(lower)) return "DTS-HD MA";
  if (/\bdts-?x\b/.test(lower)) return "DTS:X";
  if (/\bdts\b/.test(lower)) return "DTS";
  if (/\batmos\b/.test(lower)) return "Atmos";
  if (/\b(dd\+|ddp|eac3|e-ac-3)\b/.test(lower)) return "DD+";
  if (/\b(ac3|dd5\.1)\b/.test(lower)) return "DD 5.1";
  if (/\bflac\b/.test(lower)) return "FLAC";
  if (/\baac\b/.test(lower)) return "AAC";
  return "";
}

export function extractCodec(text: string): string {
  const lower = text.toLowerCase();
  if (/\bav1\b/.test(lower)) return "AV1";
  if (/\b(hevc|h\.?265|x265)\b/.test(lower)) return "HEVC";
  if (/\b(h\.?264|x264|avc)\b/.test(lower)) return "H.264";
  return "";
}

export function extractSizeGb(text: string): number | null {
  const match = text.match(/(\d+(?:[.,]\d+)?)\s*(gb|gib|mb|mib)\b/i);
  if (!match) return null;
  const num = parseFloat(match[1].replace(",", "."));
  if (Number.isNaN(num) || num <= 0) return null;
  const unit = match[2].toLowerCase();
  if (unit.startsWith("m")) return Math.max(0.01, +(num / 1024).toFixed(2));
  return +num.toFixed(2);
}

export function extractRelease(stream: RawStream): string {
  const fname = stream.behaviorHints?.filename;
  if (fname) {
    return fname.replace(/\.[a-z0-9]{2,4}$/i, "");
  }
  const raw = (stream.title || stream.description || stream.name || "Stream").trim();
  const firstLine = raw.split(/\r?\n/)[0] || raw;
  return firstLine.slice(0, 80);
}

export interface ResolvedStreamUrl {
  url: string | null;
  isP2P: boolean;
  extra?: Partial<RankedStream>;
}

/**
 * Direct HTTP/HTTPS-only stream URL resolver (zero peer-to-peer references).
 */
export function resolveHttpStreamUrl(stream: RawStream): ResolvedStreamUrl {
  if (typeof stream.url !== "string") return { url: null, isP2P: false };
  const trimmed = stream.url.trim();
  if (!/^https?:\/\//i.test(trimmed)) return { url: null, isP2P: false };
  return { url: trimmed, isP2P: false };
}

export function detectCacheTier(text: string, isP2P = false): number {
  if (isP2P) return 0;
  const lower = text.toLowerCase();
  if (
    /\b(rd|ad|pm|tb|ed|dl|oc)\s*(download|uncached)\b|\b(uncached|not\s*cached)\b|⏳/.test(lower)
  ) {
    return 1;
  }
  if (
    /\[(rd|ad|pm|tb|ed|dl|oc)\+\]|\b(rd\+|ad\+|pm\+|tb\+|cached|instant)\b|⚡/.test(lower)
  ) {
    return 3;
  }
  return 2;
}

export function isCamRelease(text: string, titleName?: string): boolean {
  const cleaned = text.replace(/\.(?:ts|mkv|mp4|avi|mov|wmv|webm|m4v)\b/gi, " ");
  const titleLower = (titleName || "").toLowerCase();
  const tokens = ["cam", "camrip", "hdcam", "ts", "telesync", "hdts", "screener", "r5"];
  for (const tok of tokens) {
    if (titleLower && new RegExp(`\\b${tok}\\b`, "i").test(titleLower)) continue;
    if (new RegExp(`\\b${tok}\\b`, "i").test(cleaned)) return true;
  }
  return false;
}

export function isSampleOrExtra(text: string, titleName?: string): boolean {
  const lower = text.toLowerCase();
  const titleLower = (titleName || "").toLowerCase();
  const words = ["sample", "trailer", "featurette", "behind the scenes", "behind_the_scenes", "bonus"];
  for (const w of words) {
    if (!titleLower.includes(w) && new RegExp(`\\b${w.replace(/ /g, "[\\s._-]+")}\\b`, "i").test(lower)) {
      return true;
    }
  }
  if (!titleLower.includes("extra") && /\bextras?\b/i.test(lower) && !/\bextraordinary\b/i.test(lower)) {
    return true;
  }
  return false;
}

export function computeEpisodeAccuracy(text: string, targetVideoId?: string): number {
  return episodeAccuracyForText(text, targetVideoId);
}

export function computeTitleAccuracy(text: string, titleName?: string): number {
  return titleAccuracyForText(text, titleName);
}

/**
 * Evaluates LG webOS hardware codec compatibility (DTS/TrueHD/DV-only).
 */
export function evaluateWebosCodecSafety(
  audio: string,
  hdr: string,
  codec: string
): {
  tier: number;
  bonus: number;
  warning?: string;
  warningCode?: "unsupported_audio" | "dv_only" | "both";
} {
  const warnings: string[] = [];
  let badAudio = false;
  let badDv = false;
  let tier = 2;
  let bonus = 0;

  if (
    audio === "DTS" ||
    audio === "DTS-HD MA" ||
    audio === "DTS:X" ||
    audio === "TrueHD" ||
    audio === "TrueHD Atmos"
  ) {
    tier = 0;
    bonus -= 600;
    badAudio = true;
    warnings.push(`${audio} unsupported on webOS`);
  } else if (audio === "DD+" || audio === "DD 5.1" || audio === "AAC") {
    bonus += 180;
  }

  if (hdr === "Dolby Vision") {
    tier = Math.min(tier, 1);
    bonus -= 350;
    badDv = true;
    warnings.push("Dolby Vision only");
  } else if (hdr === "HDR10" || hdr === "HDR10+") {
    bonus += 100;
  }

  if (codec === "H.264" || codec === "HEVC") {
    bonus += 120;
  } else if (codec === "AV1") {
    bonus -= 80;
  }

  const warningCode: "unsupported_audio" | "dv_only" | "both" | undefined =
    badAudio && badDv ? "both" : badAudio ? "unsupported_audio" : badDv ? "dv_only" : undefined;

  return {
    tier,
    bonus,
    warning: warnings.length > 0 ? warnings.join(" · ") : undefined,
    warningCode,
  };
}

export interface CoreRankStreamsOptions {
  sortOrder?: StreamSortOrder;
  videoId?: string;
  titleName?: string;
  /** Enable LG webOS hardware codec-safety tiering and warnings. */
  webosCodecSafe?: boolean;
  /** Include webOS codec warning metadata on ranked streams even if sorting ignores codec tier. */
  annotateWebosWarnings?: boolean;
  /** Custom URL resolver (defaults to strict HTTP/HTTPS-only). */
  resolveUrl?: (stream: RawStream) => ResolvedStreamUrl;
  /** When true, skip streams flagged as non-HTTP by resolveUrl. */
  blockNonHttp?: boolean;
}

export function rankStreamsCore(
  items: Array<{ addonName: string; stream: RawStream }>,
  preference: StreamPreference,
  options?: CoreRankStreamsOptions
): RankedStream[] {
  const sortOrder = options?.sortOrder ?? "quality_size";
  const webosCodecSafe = options?.webosCodecSafe ?? false;
  const annotateWarnings = options?.annotateWebosWarnings ?? webosCodecSafe;
  const resolver = options?.resolveUrl ?? resolveHttpStreamUrl;

  const ranked: Array<{
    item: RankedStream;
    epAcc: number;
    titleAcc: number;
    badFile: boolean;
    cacheTier: number;
    codecTier: number;
    qualityScore: number;
    origIdx: number;
  }> = [];

  items.forEach(({ addonName, stream }, origIdx) => {
    const resolved = resolver(stream);
    if (!resolved.url) return;
    if (options?.blockNonHttp && resolved.isP2P) return;

    const combined = [
      stream.name || "",
      stream.title || "",
      stream.description || "",
      stream.behaviorHints?.filename || "",
    ].join(" ");
    const releaseText =
      stream.behaviorHints?.filename || stream.title || stream.description || stream.name || "";

    const { res, label } = extractResolution(combined);
    const hdr = extractHdr(combined);
    const audio = extractAudio(combined);
    const codec = extractCodec(combined);
    const sizeGb = extractSizeGb(combined);
    const release = extractRelease(stream);

    const cacheTier = detectCacheTier(combined, resolved.isP2P);
    const epAcc = computeEpisodeAccuracy(releaseText, options?.videoId);
    const titleAcc = computeTitleAccuracy(releaseText, options?.titleName);
    const isCam = isCamRelease(combined, options?.titleName);
    const badFile = isCam || isSampleOrExtra(releaseText, options?.titleName);

    const codecCheck = annotateWarnings ? evaluateWebosCodecSafety(audio, hdr, codec) : null;
    const codecTier = webosCodecSafe && codecCheck ? codecCheck.tier : 2;

    let qualityScore = 0;
    if (/\bremux\b/i.test(combined)) {
      if (webosCodecSafe) {
        qualityScore += preference === "best_picture" ? 250 : preference === "balanced" ? 100 : -200;
      } else {
        qualityScore += preference === "best_picture" ? 300 : preference === "balanced" ? 120 : -200;
      }
    }
    if (preference === "best_picture") {
      qualityScore += res === 2160 ? 2000 : res === 1080 ? 1200 : res === 720 ? 500 : 100;
      if (webosCodecSafe) {
        if (hdr === "HDR10" || hdr === "HDR10+") qualityScore += 250;
        else if (hdr === "DV + HDR") qualityScore += 180;
      } else {
        if (hdr) qualityScore += 250;
        if (audio.includes("TrueHD") || audio.includes("DTS-HD") || audio.includes("Atmos")) {
          qualityScore += 180;
        }
      }
    } else if (preference === "balanced") {
      qualityScore += res === 1080 ? 1800 : res === 2160 ? 1500 : res === 720 ? 800 : 100;
      if (webosCodecSafe) {
        if (hdr === "HDR10" || hdr === "HDR10+") qualityScore += 120;
        if (codec === "HEVC" || codec === "H.264") qualityScore += 100;
      } else {
        if (hdr) qualityScore += 120;
        if (codec === "HEVC" || codec === "AV1") qualityScore += 100;
      }
    } else {
      qualityScore += res === 1080 ? 1800 : res === 720 ? 1500 : res === 2160 ? 900 : 200;
    }

    if (webosCodecSafe && codecCheck) {
      qualityScore += codecCheck.bonus;
    }

    const totalScore =
      epAcc * 100_000 +
      titleAcc * 50_000 +
      (badFile ? -40_000 : 0) +
      cacheTier * 10_000 +
      (webosCodecSafe ? codecTier * 4_000 : 0) +
      qualityScore +
      (sizeGb ? Math.round(sizeGb * 10) : 0);

    const reqHeaders = stream.behaviorHints?.proxyHeaders?.request;
    const headers: string[] = [];
    if (reqHeaders) {
      for (const [k, v] of Object.entries(reqHeaders)) {
        headers.push(`${k}: ${v}`);
      }
    }

    const item: RankedStream = {
      raw: stream,
      addonName,
      url: resolved.url,
      ...(resolved.extra || {}),
      isP2P: resolved.isP2P,
      quality: label,
      resolution: res,
      hdr,
      audio,
      codec,
      release,
      sizeGb,
      sizeLabel: sizeGb !== null ? `${sizeGb} GB` : "—",
      score: totalScore,
      isBestMatch: false,
      ...(codecCheck ? { codecWarning: codecCheck.warning, codecWarningCode: codecCheck.warningCode } : {}),
      headers,
    };

    ranked.push({
      item,
      epAcc,
      titleAcc,
      badFile,
      cacheTier,
      codecTier,
      qualityScore,
      origIdx,
    });
  });

  ranked.sort((a, b) => {
    if (b.epAcc !== a.epAcc) return b.epAcc - a.epAcc;
    if (b.titleAcc !== a.titleAcc) return b.titleAcc - a.titleAcc;
    if (a.badFile !== b.badFile) return a.badFile ? 1 : -1;
    if (b.cacheTier !== a.cacheTier) return b.cacheTier - a.cacheTier;
    if (webosCodecSafe && b.codecTier !== a.codecTier) return b.codecTier - a.codecTier;

    const aSize = a.item.sizeGb ?? -1;
    const bSize = b.item.sizeGb ?? -1;

    if (sortOrder === "addon_order") {
      return a.origIdx - b.origIdx;
    }
    if (sortOrder === "size_quality") {
      if (bSize !== aSize) return bSize - aSize;
      if (b.qualityScore !== a.qualityScore) return b.qualityScore - a.qualityScore;
      return a.origIdx - b.origIdx;
    }
    if (sortOrder === "quality_smallest") {
      if (b.qualityScore !== a.qualityScore) return b.qualityScore - a.qualityScore;
      const aMin = a.item.sizeGb ?? Number.MAX_SAFE_INTEGER;
      const bMin = b.item.sizeGb ?? Number.MAX_SAFE_INTEGER;
      if (aMin !== bMin) return aMin - bMin;
      return a.origIdx - b.origIdx;
    }
    if (b.qualityScore !== a.qualityScore) return b.qualityScore - a.qualityScore;
    if (bSize !== aSize) return bSize - aSize;
    return a.origIdx - b.origIdx;
  });

  const result = ranked.map((r) => r.item);
  if (result.length > 0) {
    result[0].isBestMatch = true;
  }
  return result;
}

export function findLowerQualityFallback(
  streams: RankedStream[],
  currentIndex: number
): number | null {
  const current = streams[currentIndex];
  if (!current) return null;
  for (let i = 0; i < streams.length; i++) {
    if (i === currentIndex) continue;
    const candidate = streams[i];
    if (candidate.resolution > 0 && current.resolution > 0 && candidate.resolution < current.resolution) {
      return i;
    }
    if (candidate.sizeGb && current.sizeGb && candidate.sizeGb < current.sizeGb * 0.65) {
      return i;
    }
  }
  return currentIndex + 1 < streams.length ? currentIndex + 1 : null;
}
