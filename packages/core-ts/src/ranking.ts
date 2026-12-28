// Canonical cross-platform stream & subtitle ranking helpers.
// ES2019-safe for LG webOS Chromium 79 (no Object.hasOwn, no .at(), no \p{} escapes).

const STOP_WORDS: Record<string, boolean> = {
  the: true,
  and: true,
  for: true,
  with: true,
  from: true,
  of: true,
  in: true,
  on: true,
  at: true,
  to: true,
  a: true,
  an: true,
};

export function parseEpisodeFromVideoId(videoId?: string | null): { season: number; episode: number } | null {
  if (!videoId) return null;
  const parts = String(videoId).split(":");
  if (parts.length < 3) return null;
  const s = parseInt(parts[1], 10);
  const e = parseInt(parts[2], 10);
  if (isNaN(s) || isNaN(e) || s < 0 || e <= 0) return null;
  return { season: s, episode: e };
}

export function episodeAccuracyForText(text: string, videoId?: string | null): 0 | 1 | 2 {
  const ep = parseEpisodeFromVideoId(videoId);
  if (!ep) return 1;
  const patterns = [
    /\bs(\d{1,2})[\s._-]*e(\d{1,3})(?:[\s._-]*e?(\d{1,3}))?\b/gi,
    /\b(\d{1,2})x(\d{1,3})(?:[\s._-]*(\d{1,3}))?\b/gi,
    /\bseason[\s._-]*(\d{1,2})[\s._-]*(?:episode|ep)[\s._-]*(\d{1,3})\b/gi,
  ];
  const found: Array<[number, number, number]> = [];
  for (let i = 0; i < patterns.length; i++) {
    const re = patterns[i];
    let m: RegExpExecArray | null;
    while ((m = re.exec(text)) !== null) {
      const s = parseInt(m[1], 10);
      const e1 = parseInt(m[2], 10);
      const e2 = m[3] ? Math.max(e1, parseInt(m[3], 10)) : e1;
      if (!isNaN(s) && !isNaN(e1)) found.push([s, e1, e2]);
    }
  }
  if (found.length === 0) {
    const seasonOnly = /\b(?:season[\s._-]*(\d{1,2})|s(\d{2}))\b/gi;
    const seasons: number[] = [];
    let sm: RegExpExecArray | null;
    while ((sm = seasonOnly.exec(text)) !== null) {
      const s = parseInt(sm[1] || sm[2], 10);
      if (!isNaN(s)) seasons.push(s);
    }
    if (seasons.length > 0 && seasons.indexOf(ep.season) === -1) return 0;
    return 1;
  }
  for (let i = 0; i < found.length; i++) {
    const [s, e1, e2] = found[i];
    if (s === ep.season && ep.episode >= e1 && ep.episode <= e2) return 2;
  }
  return 0;
}

export function titleAccuracyForText(text: string, titleName?: string | null): 0 | 1 | 2 {
  if (!titleName || !titleName.trim()) return 1;
  const tokens = titleName
    .toLowerCase()
    .replace(/[^a-z0-9\s]/g, " ")
    .split(/\s+/)
    .filter((t) => t.length >= 2 && !STOP_WORDS[t]);
  // Safe for non-Latin localized titles (e.g. Korean "슬로우 호시스")
  if (tokens.length === 0) return 1;

  const releaseTokens: Record<string, boolean> = {};
  const parts = text
    .toLowerCase()
    .replace(/[^a-z0-9\s]/g, " ")
    .split(/\s+/);
  for (let i = 0; i < parts.length; i++) {
    if (parts[i].length >= 2) releaseTokens[parts[i]] = true;
  }

  let matches = 0;
  for (let i = 0; i < tokens.length; i++) {
    if (releaseTokens[tokens[i]]) matches++;
  }
  if (matches === 0) return 0;
  if (matches === tokens.length || (tokens.length >= 2 && matches >= 2)) return 2;
  return 1;
}

export interface SubtitleMatchCandidate {
  url: string;
  lang: string;
  releaseName?: string | null;
  releaseGroup?: string | null;
}

export function scoreSubtitleParity(
  sub: SubtitleMatchCandidate,
  releaseText: string,
  videoId?: string | null,
  titleName?: string | null
): number {
  let urlFile = "";
  try {
    const parts = sub.url.split("?")[0].split("/");
    urlFile = decodeURIComponent(parts[parts.length - 1] || "");
  } catch {
    urlFile = sub.url;
  }
  const subText = [sub.releaseName || "", sub.releaseGroup || "", urlFile].join(" ");
  let score = 0;

  const ep = parseEpisodeFromVideoId(videoId);
  if (ep) {
    const epAcc = episodeAccuracyForText(subText, videoId);
    if (epAcc === 2) score += 200;
    else if (epAcc === 0) score -= 10000;
  }

  if (titleName && titleName.trim()) {
    const titleAcc = titleAccuracyForText(subText, titleName);
    if (titleAcc === 0) score -= 1500;
    else if (titleAcc === 2) score += 150;
  }

  if (releaseText && releaseText.trim()) {
    const relTokens = releaseText
      .toLowerCase()
      .replace(/[^a-z0-9\s]/g, " ")
      .split(/\s+/)
      .filter((t) => t.length >= 3 && !STOP_WORDS[t]);
    const subLower = subText.toLowerCase();
    for (let i = 0; i < relTokens.length; i++) {
      if (subLower.indexOf(relTokens[i]) !== -1) score += 10;
    }
  }
  return score;
}
