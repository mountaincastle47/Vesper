package dev.vesper

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

class ParityFixturesTest {
    private fun loadFixture(name: String): JSONObject {
        val candidates = listOf(
            File("../../spec/parity-fixtures/$name"),
            File("../spec/parity-fixtures/$name"),
            File("spec/parity-fixtures/$name"),
        )
        val file = candidates.firstOrNull { it.isFile }
            ?: error("Parity fixture not found: $name (cwd=${File(".").absolutePath})")
        return JSONObject(file.readText(Charsets.UTF_8))
    }

    @Test
    fun streamRankingFixturesMatchSpec() {
        val root = loadFixture("stream-ranking.json")
        val cases = root.getJSONArray("cases")
        for (i in 0 until cases.length()) {
            val tc = cases.getJSONObject(i)
            val name = tc.getString("name")
            val videoId = tc.getString("videoId")
            val titleName = tc.getString("titleName")
            val arr = tc.getJSONArray("streams")
            for (j in 0 until arr.length()) {
                val s = arr.getJSONObject(j)
                val stream = Stream(
                    title = s.getString("title"),
                    description = s.getString("title"),
                    url = "https://example.com/${s.getString("id")}.mkv",
                    headers = emptyMap(),
                    size = 1_000_000_000L,
                    filename = s.getString("filename"),
                    bingeGroup = null,
                )
                assertEquals("$name/${s.getString("id")} epAcc", s.getInt("expectedEpisodeAccuracy"), StreamsResolver.episodeAccuracy(stream, videoId))
                assertEquals("$name/${s.getString("id")} titleAcc", s.getInt("expectedTitleAccuracy"), StreamsResolver.titleAccuracy(stream, titleName))
            }
        }
    }

    @Test
    fun subtitleScriptValidationFixturesMatchSpec() {
        val root = loadFixture("subtitle-ranking.json")
        val cases = root.getJSONArray("scriptCases")
        for (i in 0 until cases.length()) {
            val tc = cases.getJSONObject(i)
            val valid = SmartSubtitlePicker.validateTargetScript(tc.getString("sample"), tc.getString("lang"))
            assertEquals(tc.getString("name"), tc.getBoolean("expectedValid"), valid)
        }
    }

    @Test
    fun languageMatchingFixturesMatchSpec() {
        val root = loadFixture("language-matching.json")
        val cases = root.getJSONArray("languageCases")
        for (i in 0 until cases.length()) {
            val tc = cases.getJSONObject(i)
            val input = tc.getString("input")
            val expected = tc.getString("expectedCode")
            val normalized = SmartSubtitlePicker.normalizeLang(input).first
            assertEquals("normalizeLang($input)", expected, normalized)
        }
    }

    @Test
    fun addonsAndDetailsLogicHelpers() {
        assertEquals("https://example.com/manifest.json", AddonsLogic.normalizeManifestUrl("stremio://example.com"))
        assertEquals("https://example.com/manifest.json", AddonsLogic.normalizeManifestUrl("example.com/manifest.json"))
        assertEquals("S01E05", DetailsLogic.formatEpisodeCode(1, 5))
        assertEquals(true, DetailsLogic.isValidPin("1234"))
        assertEquals(false, DetailsLogic.isValidPin("12a4"))
        assertEquals("Slow Horses", DetailsLogic.normalizeSearchQuery("  Slow   Horses  "))
    }
}
