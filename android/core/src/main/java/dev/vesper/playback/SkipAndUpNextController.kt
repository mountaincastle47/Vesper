package dev.vesper.playback

import dev.vesper.Marker
import dev.vesper.MarkerType
import dev.vesper.Settings

/**
 * Shared non-UI state machine for Intro/Outro skip prompts, binge auto-skip,
 * and Up Next countdown windows across Android TV and Android Mobile.
 */
class SkipAndUpNextController(
    private val skipPromptDurationMs: Long = 6_000L,
    private val nextEpCardDurationMs: Long = 8_000L,
) {
    private var activePromptKey: String? = null
    private var promptShownActiveMs: Long = 0L
    private val dismissedKeys = mutableSetOf<String>()
    private val autoSkippedStarts = mutableSetOf<Long>()
    private var outroAutoSkipped = false

    fun resetForNewEpisode() {
        activePromptKey = null
        promptShownActiveMs = 0L
        dismissedKeys.clear()
        autoSkippedStarts.clear()
        outroAutoSkipped = false
    }

    fun onSeek() {
        activePromptKey = null
        promptShownActiveMs = 0L
        dismissedKeys.clear()
    }

    fun dismiss(key: String?) {
        if (!key.isNullOrBlank()) dismissedKeys.add(key)
        activePromptKey = null
        promptShownActiveMs = 0L
    }

    fun isDismissed(key: String): Boolean = key in dismissedKeys

    /**
     * Advances the active prompt visibility timer while playback is running (freezes when paused).
     * Returns true while the prompt should remain visible.
     */
    fun stepPrompt(key: String?, isPlaying: Boolean, deltaMs: Long, isNextEpCard: Boolean = false): Boolean {
        if (key.isNullOrBlank() || key in dismissedKeys) {
            activePromptKey = null
            promptShownActiveMs = 0L
            return false
        }
        if (activePromptKey != key) {
            activePromptKey = key
            promptShownActiveMs = 0L
        } else if (isPlaying && deltaMs > 0L) {
            promptShownActiveMs += deltaMs
        }
        val limit = if (isNextEpCard) nextEpCardDurationMs else skipPromptDurationMs
        if (promptShownActiveMs >= limit) {
            dismissedKeys.add(key)
            return false
        }
        return true
    }

    fun findActiveIntroMarker(markers: List<Marker>, positionMs: Long): Marker? =
        markers.firstOrNull { m ->
            (m.type == MarkerType.INTRO || m.type == MarkerType.RECAP) &&
                m.endMs != null &&
                positionMs >= m.timeMs &&
                positionMs < m.endMs!! - 1_000L
        }

    fun shouldTriggerAutoSkipIntro(
        marker: Marker,
        alwaysSkip: Boolean,
        bingeSkip: Boolean,
        isBinge: Boolean,
        mode: String,
    ): Boolean {
        if (marker.timeMs in autoSkippedStarts) return false
        val policy = Settings.shouldAutoSkipIntro(
            alwaysSkip = alwaysSkip,
            bingeSkip = bingeSkip,
            isBinge = isBinge,
            mode = mode,
            hasVerifiedIntro = true,
        )
        if (policy == "none") return false
        autoSkippedStarts.add(marker.timeMs)
        return true
    }

    fun shouldTriggerAutoSkipOutro(
        positionMs: Long,
        durationMs: Long,
        creditsStartMs: Long?,
        alwaysSkip: Boolean,
        bingeSkip: Boolean,
        isBinge: Boolean,
        mode: String,
        hasNextEpisode: Boolean,
    ): Boolean {
        if (outroAutoSkipped || !hasNextEpisode || durationMs <= 0L) return false
        val inVerified = creditsStartMs != null && positionMs >= creditsStartMs
        val autoWindowStart = (durationMs - upNextWindowMs(durationMs)).coerceAtLeast(0L)
        val inAutoWindow = positionMs >= autoWindowStart
        val policy = Settings.shouldAutoSkipOutro(
            alwaysSkip = alwaysSkip,
            bingeSkip = bingeSkip,
            isBinge = isBinge,
            mode = mode,
            hasVerifiedOutro = creditsStartMs != null,
            hasNextEpisode = hasNextEpisode,
        )
        val trigger = when (policy) {
            "verified" -> inVerified
            "auto" -> inVerified || inAutoWindow
            else -> false
        }
        if (trigger) outroAutoSkipped = true
        return trigger
    }

    companion object {
        fun upNextWindowMs(durationMs: Long): Long =
            minOf(25_000L, maxOf(15_000L, durationMs / 60L))
    }
}
