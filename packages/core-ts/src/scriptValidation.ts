// Target-script validation for downloaded subtitle content.
// Chromium 79 safe (uses explicit Unicode ranges instead of \p{} escapes).

function getScriptRegex(baseLang: string): RegExp | null {
  switch (baseLang) {
    case "ko":
      return /[\uAC00-\uD7AF\u1100-\u11FF\u3130-\u318F]/;
    case "ja":
      return /[\u3040-\u309F\u30A0-\u30FF\u4E00-\u9FFF]/;
    case "zh":
      return /[\u4E00-\u9FFF\u3400-\u4DBF]/;
    case "ru":
    case "uk":
    case "bg":
      return /[\u0400-\u04FF]/;
    case "ar":
    case "fa":
      return /[\u0600-\u06FF]/;
    case "th":
      return /[\u0E00-\u0E7F]/;
    case "he":
      return /[\u0590-\u05FF]/;
    case "el":
      return /[\u0370-\u03FF]/;
    default:
      return null;
  }
}

const ANY_LETTER_RE =
  /[A-Za-z\u00C0-\u024F\u0370-\u03FF\u0400-\u04FF\u0590-\u05FF\u0600-\u06FF\u0E00-\u0E7F\u1100-\u11FF\u3040-\u30FF\u3130-\u318F\u3400-\u4DBF\u4E00-\u9FFF\uAC00-\uD7AF]/;

export function validateTargetScript(content: string, lang?: string | null): boolean {
  if (!lang) return true;
  const base = lang.trim().toLowerCase().split(/[-_]/)[0];
  const targetRe = getScriptRegex(base);
  if (!targetRe) return true;

  // Strip SRT/VTT cue numbers, timestamps, and HTML/ASS tags
  const textOnly = content
    .replace(/\d{1,2}:\d{2}:\d{2}[,.]\d{1,3}\s*-->\s*\d{1,2}:\d{2}:\d{2}[,.]\d{1,3}/g, " ")
    .replace(/<[^>]+>/g, " ")
    .replace(/\{[^}]*\}/g, " ")
    .replace(/^\s*\d+\s*$/gm, " ");

  let targetCount = 0;
  let totalLetters = 0;
  const sampleLen = Math.min(textOnly.length, 4000);
  for (let i = 0; i < sampleLen; i++) {
    const ch = textOnly.charAt(i);
    if (targetRe.test(ch)) {
      targetCount++;
      totalLetters++;
    } else if (ANY_LETTER_RE.test(ch)) {
      totalLetters++;
    }
  }
  if (totalLetters < 12) return true;
  return targetCount / totalLetters >= 0.2;
}
