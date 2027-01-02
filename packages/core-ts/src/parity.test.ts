import { describe, expect, it } from "vitest";
import streamFixtures from "../../../spec/parity-fixtures/stream-ranking.json";
import subtitleFixtures from "../../../spec/parity-fixtures/subtitle-ranking.json";
import languageFixtures from "../../../spec/parity-fixtures/language-matching.json";
import { findWorldLang } from "./languages";
import {
  episodeAccuracyForText,
  titleAccuracyForText,
  scoreSubtitleParity,
} from "./ranking";
import { validateTargetScript } from "./scriptValidation";
import { compareSemver } from "./updater";
import { isCamRelease, isSampleOrExtra } from "./streamsResolver";
import { formatCatalogRailTitle } from "./stremio";

describe("@vesper/core cross-platform parity fixtures", () => {
  for (const tc of streamFixtures.cases) {
    it(`stream: ${tc.name}`, () => {
      for (const s of tc.streams) {
        const text = `${s.filename} ${s.title}`;
        expect(episodeAccuracyForText(text, tc.videoId)).toBe(s.expectedEpisodeAccuracy);
        expect(titleAccuracyForText(text, tc.titleName)).toBe(s.expectedTitleAccuracy);
      }
      const ranked = [...tc.streams].sort((a, b) => {
        const at = `${a.filename} ${a.title}`;
        const bt = `${b.filename} ${b.title}`;
        const epDiff = episodeAccuracyForText(bt, tc.videoId) - episodeAccuracyForText(at, tc.videoId);
        if (epDiff !== 0) return epDiff;
        return titleAccuracyForText(bt, tc.titleName) - titleAccuracyForText(at, tc.titleName);
      });
      expect(ranked[0].id).toBe(tc.expectedTopId);
      if ("expectedBottomId" in tc && tc.expectedBottomId) {
        expect(ranked[ranked.length - 1].id).toBe(tc.expectedBottomId);
      }
    });
  }

  for (const sc of subtitleFixtures.scriptCases) {
    it(`script: ${sc.name}`, () => {
      expect(validateTargetScript(sc.sample, sc.lang)).toBe(sc.expectedValid);
    });
  }

  for (const rc of subtitleFixtures.rankingCases) {
    it(`subtitle: ${rc.name}`, () => {
      const ranked = [...rc.candidates].sort(
        (a, b) =>
          scoreSubtitleParity(b, rc.releaseText, rc.videoId, rc.titleName) -
          scoreSubtitleParity(a, rc.releaseText, rc.videoId, rc.titleName)
      );
      expect(ranked[0].id).toBe(rc.expectedTopId);
      expect(ranked[ranked.length - 1].id).toBe(rc.expectedBottomId);
    });
  }

  for (const lc of languageFixtures.languageCases) {
    it(`lang: ${lc.input} -> ${lc.expectedCode}`, () => {
      const found = findWorldLang(lc.input);
      expect(found?.code).toBe(lc.expectedCode);
    });
  }

  it("rejects pure Chinese text mislabeled as Korean", () => {
    expect(
      validateTargetScript(
        "1\n00:00:01,000 --> 00:00:03,000\n你好世界，今天天气非常好，我们去看电影吧。\n",
        "ko"
      )
    ).toBe(false);
    expect(
      validateTargetScript(
        "1\n00:00:01,000 --> 00:00:03,000\n안녕하세요 반갑습니다 오늘 날씨가 정말 좋네요.\n",
        "ko"
      )
    ).toBe(true);
  });

  it("compareSemver handles v prefix and multi-digit segments", () => {
    expect(compareSemver("v1.0.10", "1.0.2")).toBe(1);
    expect(compareSemver("1.0.0", "v1.0.0")).toBe(0);
    expect(compareSemver("0.9.9", "1.0.0")).toBe(-1);
  });

  it("does not misclassify .ts extension or movie titled Cam as CAM release", () => {
    expect(isCamRelease("Slow.Horses.S01E01.1080p.WEB-DL.ts", "Slow Horses")).toBe(false);
    expect(isCamRelease("Cam.2018.1080p.NF.WEB-DL.mkv", "Cam")).toBe(false);
    expect(isCamRelease("Movie.2025.HDCAM.x264.mkv", "Some Movie")).toBe(true);
    expect(isSampleOrExtra("Trailer.Park.Boys.S01E01.1080p.mkv", "Trailer Park Boys")).toBe(false);
  });

  it("formatCatalogRailTitle qualifies ambiguous catalog headings with media type", () => {
    expect(formatCatalogRailTitle("New", "movie")).toBe("New Movies");
    expect(formatCatalogRailTitle("New", "series")).toBe("New Series");
    expect(formatCatalogRailTitle("Featured", "movie")).toBe("Featured Movies");
    expect(formatCatalogRailTitle("Featured", "series")).toBe("Featured Series");
    expect(formatCatalogRailTitle("Popular", "series")).toBe("Popular Series");
    expect(formatCatalogRailTitle("Popular Movies", "movie")).toBe("Popular Movies");
    expect(formatCatalogRailTitle("Trending Now", "movie")).toBe("Trending Movies");
    expect(formatCatalogRailTitle("Popular on Netflix", "series")).toBe("Popular Series on Netflix");
    expect(formatCatalogRailTitle("Because you watched Dune", "movie")).toBe("More like Dune");
    expect(formatCatalogRailTitle("", "movie", "Cinemeta")).toBe("Cinemeta Movies");
    expect(formatCatalogRailTitle("", "series")).toBe("Series");
    expect(formatCatalogRailTitle("Creative", "movie")).toBe("Creative Movies");
  });
});
