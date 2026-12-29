import fs from "node:fs";
import path from "node:path";
import { describe, expect, it } from "vitest";
import { formatMessage, registerExtraTranslations, translateGenre, translateCatalogTitle } from "./i18n";
import { isUiBackKey } from "./tvNavHelpers";

const UI_SRC_DIR = path.resolve(__dirname);

const FORBIDDEN_NOP2P_PATTERNS = [
  /\binfoHash\b/i,
  /\bdisableP2P\b/i,
  /\bstreamingServerUrl\b/i,
  /127\.0\.0\.1:11470/i,
  /Torrent Enabled/i,
  /토렌트 허용/,
  /P2P ON/i,
  /P2P OFF/i,
  /P2P 꺼짐/,
  /P2P 켜짐/,
  /magnet:/i,
  /bittorrent:/i,
];

function listTsFiles(dir: string): string[] {
  const out: string[] = [];
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const full = path.join(dir, entry.name);
    if (entry.isDirectory()) out.push(...listTsFiles(full));
    else if (/\.(ts|tsx)$/.test(entry.name) && !entry.name.endsWith(".test.ts")) out.push(full);
  }
  return out;
}

describe("@vesper/ui safety invariants", () => {
  it("contains zero forbidden P2P strings across all shared UI source files", () => {
    const files = listTsFiles(UI_SRC_DIR);
    expect(files.length).toBeGreaterThan(10);
    for (const file of files) {
      const text = fs.readFileSync(file, "utf8");
      for (const re of FORBIDDEN_NOP2P_PATTERNS) {
        expect(re.test(text), `Forbidden pattern ${re} found in ${path.basename(file)}`).toBe(false);
      }
    }
  });

  it("contains zero inline flex gap properties (Chromium 79 compatibility)", () => {
    const files = listTsFiles(UI_SRC_DIR);
    for (const file of files) {
      const text = fs.readFileSync(file, "utf8");
      expect(/\bgap\s*:/.test(text), `Inline gap found in ${path.basename(file)}`).toBe(false);
    }
  });

  it("formats i18n messages, genres, catalog titles, and extra translations", () => {
    expect(formatMessage("en", "sources.title", { title: "Dune" })).toContain("Dune");
    expect(translateGenre("Action", "ko")).toBe("액션");
    expect(translateCatalogTitle("Popular Movies", "ko")).toBe("인기 영화");
    registerExtraTranslations({
      en: { "test.extra": "Hello {name}" },
      ko: { "test.extra": "안녕 {name}" },
    });
    expect(formatMessage("ko", "test.extra", { name: "Vesper" })).toBe("안녕 Vesper");
  });

  it("recognizes webOS and desktop Back keys", () => {
    expect(isUiBackKey({ key: "Escape", keyCode: 27 } as KeyboardEvent)).toBe(true);
    expect(isUiBackKey({ key: "Unidentified", keyCode: 461 } as KeyboardEvent)).toBe(true);
    expect(isUiBackKey({ key: "Enter", keyCode: 13 } as KeyboardEvent)).toBe(false);
  });
});
