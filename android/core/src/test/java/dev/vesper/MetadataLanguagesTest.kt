package dev.vesper

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MetadataLanguagesTest {
    @Test
    fun resolvesFollowAndExactBcp47Labels() {
        assertEquals("Follow app language", MetadataLanguages.labelFor("", "Follow app language"))
        assertEquals("한국어 (Korean) · ko-KR", MetadataLanguages.labelFor("ko-KR", "Follow app language"))
        assertEquals("日本語 (Japanese) · ja-JP", MetadataLanguages.labelFor("ja-jp", "Follow app language"))
        assertEquals("xx-YY", MetadataLanguages.labelFor("xx-YY", "Follow app language"))
    }

    @Test
    fun filtersByTagOrName() {
        val hits = MetadataLanguages.filter("korean")
        assertTrue(hits.any { it.tag == "ko-KR" })
        val jp = MetadataLanguages.filter("ja-JP")
        assertTrue(jp.any { it.tag == "ja-JP" })
    }

    @Test
    fun tmdbOverrideSwitchesLanguageAndTranslatesFlag() {
        try {
            Tmdb.setApiKey("")
            Tmdb.setMetadataLanguage("ko-KR")
            assertEquals("ko-KR", Tmdb.language)
            assertFalse("Without TMDB key, translates degrades gracefully to false", Tmdb.translates)

            Tmdb.setApiKey("test-tmdb-key")
            assertTrue(Tmdb.translates)

            Tmdb.setMetadataLanguage("en-US")
            assertEquals("en-US", Tmdb.language)
            assertFalse(Tmdb.translates)
        } finally {
            Tmdb.setMetadataLanguage("")
            Tmdb.setApiKey("")
        }
    }
}
