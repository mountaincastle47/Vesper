package dev.vesper.playback

import dev.vesper.Marker
import dev.vesper.MarkerType
import dev.vesper.Stream
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackControllersTest {
    @Test
    fun skipPromptAutoHidesAfterActiveTimeAndFreezesWhilePaused() {
        val ctrl = SkipAndUpNextController(skipPromptDurationMs = 6_000L)
        assertTrue(ctrl.stepPrompt("intro:1000", isPlaying = true, deltaMs = 0L))
        assertTrue(ctrl.stepPrompt("intro:1000", isPlaying = false, deltaMs = 10_000L))
        assertTrue(ctrl.stepPrompt("intro:1000", isPlaying = true, deltaMs = 5_000L))
        assertFalse(ctrl.stepPrompt("intro:1000", isPlaying = true, deltaMs = 1_000L))
        assertTrue(ctrl.isDismissed("intro:1000"))
    }

    @Test
    fun skipAutoIntroRespectsBingeAndOneShot() {
        val ctrl = SkipAndUpNextController()
        val intro = Marker(timeMs = 10_000L, endMs = 70_000L, title = "Intro", type = MarkerType.INTRO)
        assertFalse(ctrl.shouldTriggerAutoSkipIntro(intro, alwaysSkip = false, bingeSkip = true, isBinge = false, mode = "verified_only"))
        assertTrue(ctrl.shouldTriggerAutoSkipIntro(intro, alwaysSkip = false, bingeSkip = true, isBinge = true, mode = "verified_only"))
        assertFalse("One-shot per intro start", ctrl.shouldTriggerAutoSkipIntro(intro, alwaysSkip = true, bingeSkip = true, isBinge = true, mode = "verified_only"))
    }

    @Test
    fun streamFailoverRespectsMaxTriesAndRebufferThreshold() {
        val s1 = Stream("4K", "4K", "https://a/1.mkv", emptyMap(), 1000L, "a.mkv", null)
        val s2 = Stream("1080p", "1080p", "https://a/2.mkv", emptyMap(), 800L, "b.mkv", null)
        val s3 = Stream("720p", "720p", "https://a/3.mkv", emptyMap(), 500L, "c.mkv", null)
        val s4 = Stream("480p", "480p", "https://a/4.mkv", emptyMap(), 300L, "d.mkv", null)

        val ctrl = StreamFailoverController(maxAutoTries = 3, rebufferWindowMs = 60_000L, rebufferThreshold = 3)
        ctrl.reset(listOf(s1, s2, s3, s4), 0)
        assertEquals(1, ctrl.nextFailoverIndex())
        assertEquals(2, ctrl.nextFailoverIndex())
        assertNull("3rd attempt exhausted", ctrl.nextFailoverIndex())

        assertFalse(ctrl.recordRebuffer(1_000L))
        assertFalse(ctrl.recordRebuffer(5_000L))
        assertTrue(ctrl.recordRebuffer(10_000L))
        assertEquals(1080, StreamFailoverController.lowerSourceHeight(2160))
        assertNull(StreamFailoverController.lowerSourceHeight(480))
    }

    @Test
    fun subtitleSyncCoordinatorDisengagesContinuousSyncForEmbeddedTracks() {
        assertFalse(
            SubtitleSyncCoordinator.shouldRunContinuousAutoSync(
                isEmbeddedTrack = true,
                autoSyncEnabled = true,
                manualOverrideActive = false,
                userExplicitlyRequested = false,
            )
        )
        assertTrue(
            SubtitleSyncCoordinator.shouldRunContinuousAutoSync(
                isEmbeddedTrack = true,
                autoSyncEnabled = true,
                manualOverrideActive = false,
                userExplicitlyRequested = true,
            )
        )
        assertTrue(
            SubtitleSyncCoordinator.shouldRunContinuousAutoSync(
                isEmbeddedTrack = false,
                autoSyncEnabled = true,
                manualOverrideActive = false,
                userExplicitlyRequested = false,
            )
        )
        assertEquals(360_000L, SubtitleSyncCoordinator.clampDelayMs(999_999L))
    }
}
