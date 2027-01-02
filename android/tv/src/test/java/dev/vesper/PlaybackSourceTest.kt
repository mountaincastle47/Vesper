package dev.vesper

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Media3's DefaultMediaSourceFactory reflects into the DASH module, which Vesper does not ship (#191). */
class PlaybackSourceTest {
    private val dir = File("src/main/java/dev/vesper")
        .takeIf { it.exists() } ?: File("app/src/main/java/dev/vesper")

    @Test fun playbackBuildsSourcesWithoutDefaultMediaSourceFactory() {
        val code = dir.listFiles()
            ?.filter { it.name == "PlayerActivity.kt" || it.name.startsWith("TvPlayer") }
            ?.joinToString("\n") { it.readText() }
            .orEmpty()
        assertFalse(code.contains("DefaultMediaSourceFactory("))
        assertTrue(code.contains("ProgressiveMediaSource.Factory"))
        assertTrue(code.contains("HlsMediaSource.Factory"))
        assertTrue(code.contains("SubtitleExtractor"))
    }
}
