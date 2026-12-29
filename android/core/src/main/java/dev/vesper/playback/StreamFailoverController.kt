package dev.vesper.playback

import dev.vesper.Stream

/**
 * Shared non-UI stream failover queue, stall tracking, and lower-height fallback logic.
 */
class StreamFailoverController(
    private val maxAutoTries: Int = 3,
    private val rebufferWindowMs: Long = 60_000L,
    private val rebufferThreshold: Int = 3,
) {
    private var streams: List<Stream> = emptyList()
    var currentIndex: Int = 0
        private set
    var attemptsOnCurrentSession: Int = 0
        private set
    private val recentRebuffers = ArrayDeque<Long>()

    fun reset(newStreams: List<Stream>, startIndex: Int = 0) {
        streams = newStreams
        currentIndex = startIndex.coerceIn(0, (newStreams.size - 1).coerceAtLeast(0))
        attemptsOnCurrentSession = 1
        recentRebuffers.clear()
    }

    fun selectManual(index: Int): Stream? {
        if (index !in streams.indices) return null
        currentIndex = index
        attemptsOnCurrentSession = 1
        recentRebuffers.clear()
        return streams[index]
    }

    /**
     * Advances to the next backup stream if under [maxAutoTries].
     * Returns the next stream index, or null when auto-failover is exhausted.
     */
    fun nextFailoverIndex(): Int? {
        if (attemptsOnCurrentSession >= maxAutoTries) return null
        val next = currentIndex + 1
        if (next >= streams.size) return null
        currentIndex = next
        attemptsOnCurrentSession += 1
        recentRebuffers.clear()
        return next
    }

    /**
     * Records a buffering stall timestamp and returns true when repeated stalls warrant
     * offering a lower-quality fallback stream.
     */
    fun recordRebuffer(nowMs: Long): Boolean {
        recentRebuffers.addLast(nowMs)
        while (recentRebuffers.isNotEmpty() && nowMs - recentRebuffers.first() > rebufferWindowMs) {
            recentRebuffers.removeFirst()
        }
        return recentRebuffers.size >= rebufferThreshold
    }

    companion object {
        fun lowerSourceHeight(height: Int): Int? =
            listOf(1080, 720, 480).firstOrNull { it < height }
    }
}
