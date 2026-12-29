package dev.vesper.playback

/**
 * Shared non-UI policy and cache-key helpers for live subtitle auto-sync across Android TV & Mobile.
 */
object SubtitleSyncCoordinator {
    const val SYNC_CACHE_PREFS = "vesper_sub_sync_cache"
    const val LEGACY_SYNC_CACHE_PREFS = "alder_sub_sync_cache"
    const val MAX_MANUAL_DELAY_MS = 360_000L

    fun clampDelayMs(delayMs: Long): Long =
        delayMs.coerceIn(-MAX_MANUAL_DELAY_MS, MAX_MANUAL_DELAY_MS)

    /**
     * Embedded subtitles muxed into the container are already timed to the video stream:
     * continuous automatic sync should stay disengaged unless the user explicitly invokes manual auto-sync.
     */
    fun shouldRunContinuousAutoSync(
        isEmbeddedTrack: Boolean,
        autoSyncEnabled: Boolean,
        manualOverrideActive: Boolean,
        userExplicitlyRequested: Boolean,
    ): Boolean {
        if (userExplicitlyRequested) return true
        if (isEmbeddedTrack) return false
        return autoSyncEnabled && !manualOverrideActive
    }

    fun buildCacheKey(videoId: String, streamUrl: String?, subtitleUrl: String?): String {
        val cleanVid = videoId.trim().lowercase()
        val streamSig = (streamUrl ?: "").substringBefore('?').hashCode().toUInt().toString(16)
        val subSig = (subtitleUrl ?: "").substringBefore('?').hashCode().toUInt().toString(16)
        return "$cleanVid:$streamSig:$subSig"
    }
}
