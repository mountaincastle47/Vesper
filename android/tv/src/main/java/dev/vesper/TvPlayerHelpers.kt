@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package dev.vesper


import dev.vesper.tv.R

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.Util
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import android.os.Looper
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.text.TextRenderer
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleExtractor
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt


internal fun lowerSourceHeight(height: Int): Int? = listOf(1080, 720, 480).firstOrNull { it < height }
internal fun upNextWindow(durationMs: Long) = minOf(25_000L, maxOf(15_000L, durationMs / 60))
internal fun plausibleEpisode(durationMs: Long) = durationMs >= 2 * 60_000L

// Fall-asleep protection: episodes that end in a row with no remote key pressed are counted, and the next one waits
// behind "Still watching?" instead of streaming all night (debrid traffic, and Stremio's watched ticks).
internal const val QUIET_EPISODES = 3
internal const val SLEEP_TIMER = 60 * 60_000L
/** [endedQuietly] episodes in a row, this one included, ended with no key pressed: ask before the next one. */
internal fun askStillWatching(endedQuietly: Int) = endedQuietly >= QUIET_EPISODES
/** The Sleep row's value in Audio & subtitles: "Off", "After this episode" or "In 42 min". The screen passes its words. */
internal fun sleepLabel(stopAfter: Boolean, sleepAt: Long, now: Long,
                        afterEpisode: String = "After this episode", inMinutes: String = "In %1\$d min", off: String = "Off") = when {
    stopAfter -> afterEpisode
    sleepAt > now -> inMinutes.format(((sleepAt - now + 59_999) / 60_000).toInt())
    else -> off
}

internal fun formatTiming(delay: Long, onTime: String = "On time",
                          earlier: String = "%1\$+.2f s  earlier", later: String = "%1\$+.2f s  later") = when {
    delay == 0L -> onTime
    delay < 0L -> earlier.format(delay / 1000f)
    else -> later.format(delay / 1000f)
}

/** Holds track data for display and smart pinning in the Audio & Subtitles overlay. */
internal data class TrackChoice(
    val id: String,
    val name: String,
    val tag: String = "",
    val langCode: String? = null,
    val isSelected: Boolean = false,
    val isOff: Boolean = false
)

/**
 * Pinned vs more tracks for fast TV D-pad access:
 * 1. Off (if present)
 * 2. Active / selected track
 * 3. Device / preferred language track (if found and not already pinned)
 * 4. Recent language tracks (in order of recency, if found and not already pinned)
 * 5. All remaining tracks stay in `more` in their original order.
 */
internal fun partitionPinnedTracks(
    tracks: List<TrackChoice>,
    preferredLang: String?,
    recentLangs: List<String>
): Pair<List<TrackChoice>, List<TrackChoice>> {
    val pinned = mutableListOf<TrackChoice>()
    val seen = mutableSetOf<String>()

    fun pin(track: TrackChoice) {
        if (seen.add(track.id)) {
            pinned.add(track)
        }
    }

    // 1. Off track first
    tracks.firstOrNull { it.isOff }?.let { pin(it) }

    // 2. Currently selected track (if not Off)
    tracks.firstOrNull { it.isSelected && !it.isOff }?.let { pin(it) }

    // 3. Preferred language track
    if (!preferredLang.isNullOrBlank()) {
        tracks.firstOrNull { !it.isOff && Languages.match(it.langCode, preferredLang) > 0 && it.id !in seen }?.let { pin(it) }
    }

    // 4. Recently used language tracks
    for (recent in recentLangs) {
        if (recent.isBlank()) continue
        tracks.firstOrNull { !it.isOff && Languages.match(it.langCode, recent) > 0 && it.id !in seen }?.let { pin(it) }
    }

    // 5. Remaining tracks
    val more = tracks.filter { it.id !in seen }
    return pinned to more
}

/** Updates recent languages with [newLang] at the front, deduplicated and capped at [maxCount]. */
internal fun updateRecentLanguages(recents: List<String>, newLang: String, maxCount: Int = 3): List<String> {
    val code = Languages.code(newLang) ?: newLang.trim().lowercase()
    if (code.isBlank() || code == "und") return recents
    val list = recents.filterNot { Languages.same(it, code) || it.equals(code, ignoreCase = true) }.toMutableList()
    list.add(0, code)
    return list.take(maxCount)
}

/** Chunks a list of tracks into rows for a multi-column grid. */
internal fun <T> chunkGrid(tracks: List<T>, columns: Int = 3): List<List<T>> {
    require(columns > 0)
    return tracks.chunked(columns)
}

internal fun playerPauseFacts(subtitle: String, endClock: String?, isTrailer: Boolean, isLive: Boolean,
                              endsAt: String = "Ends %1\$s"): String =
    listOfNotNull(
        subtitle.takeIf { it.isNotBlank() },
        endClock?.takeIf { it.isNotBlank() && !isTrailer && !isLive }?.let { endsAt.format(it) },
    ).joinToString(Screen.DOT)

internal enum class BadgeBrand { NONE, DOLBY, DTS, SUBTITLES, DEBRID }

internal data class PlayerBadge(val brand: BadgeBrand, val label: String, val code: String? = null, val accent: Boolean = false)

internal fun playerBadges(
    stream: Stream?,
    videoHeight: Int = 0,
    videoWidth: Int = 0,
    audioLanguage: String? = null,
    audioMime: String? = null,
    audioLabel: String? = null,
    audioChannels: Int = 0,
    subtitleLanguage: String? = null,
): List<PlayerBadge> {
    if (stream == null && videoHeight <= 0 && audioMime == null && audioLanguage == null && subtitleLanguage == null) return emptyList()
    val out = mutableListOf<PlayerBadge>()
    // Widescreen films are stored without black bars (4K scope is 3840 x 1608), so the width's 16:9 height counts too.
    val height = maxOf(videoHeight.takeIf { it > 0 } ?: stream?.height ?: 0, videoWidth * 9 / 16)
    // Midway between sizes: a file cropped a few pixels (3836 or 1916 wide) keeps its class.
    when {
        height >= 1800 -> out += PlayerBadge(BadgeBrand.NONE, "4K", accent = true)
        height >= 1260 -> out += PlayerBadge(BadgeBrand.NONE, "1440p")
        height >= 900 -> out += PlayerBadge(BadgeBrand.NONE, "1080p")
        height >= 600 -> out += PlayerBadge(BadgeBrand.NONE, "720p")
        height >= 480 -> out += PlayerBadge(BadgeBrand.NONE, "${height}p")
    }
    if (stream?.dolbyVision == true) out += PlayerBadge(BadgeBrand.DOLBY, "VISION", accent = true)
    if (stream?.hdr == true && !stream.dolbyVision) out += PlayerBadge(BadgeBrand.NONE, "HDR", accent = true)

    val words = "${stream?.filename.orEmpty()} ${stream?.title.orEmpty()} ${stream?.description.orEmpty()} ${audioLabel.orEmpty()}".lowercase()
    // The file name describes the main audio track. Once the playing track is known, the name only refines its own
    // codec family (Matroska reports Atmos as plain E-AC-3, DTS-HD MA as DTS), so an AAC commentary is not "ATMOS".
    val unknown = audioMime == null
    val dolbyTrack = unknown || audioMime == MimeTypes.AUDIO_E_AC3 || audioMime == MimeTypes.AUDIO_E_AC3_JOC ||
        audioMime == MimeTypes.AUDIO_TRUEHD
    val dtsTrack = audioMime?.startsWith("audio/vnd.dts") == true
    val atmos = audioMime == MimeTypes.AUDIO_E_AC3_JOC || (dolbyTrack && "atmos" in words)
    val trueHd = audioMime == MimeTypes.AUDIO_TRUEHD || (unknown && "truehd" in words)
    val dolbyDigital = audioMime == MimeTypes.AUDIO_E_AC3 || audioMime == MimeTypes.AUDIO_AC3 ||
        (unknown && Regex("\\b(ddp?|e-?ac-?3|ac-?3|dolby.?digital)(\\b|\\d)").containsMatchIn(words))
    val dtsX = (unknown || dtsTrack) && Regex("dts[-_.: ]?x\\b").containsMatchIn(words)
    val dtsHd = audioMime == MimeTypes.AUDIO_DTS_HD || ((unknown || dtsTrack) && Regex("dts[-_.: ]?hd").containsMatchIn(words))
    val dts = dtsTrack || (unknown && Regex("\\bdts\\b").containsMatchIn(words))

    when {
        atmos -> out += PlayerBadge(BadgeBrand.DOLBY, "ATMOS", accent = true)
        trueHd -> out += PlayerBadge(BadgeBrand.DOLBY, "TRUEHD")
        dtsX -> out += PlayerBadge(BadgeBrand.DTS, "X", accent = true)
        dtsHd -> out += PlayerBadge(BadgeBrand.DTS, "HD")
        dts -> out += PlayerBadge(BadgeBrand.DTS, "")
        dolbyDigital -> out += PlayerBadge(BadgeBrand.DOLBY, "AUDIO")
    }

    val langName = audioLanguage?.let { Languages.code(it)?.let(Languages::name) ?: it }
        ?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.ROOT)
    val channels = when {
        audioChannels == 8 -> "7.1"
        audioChannels == 6 -> "5.1"
        audioChannels == 2 -> "2.0"
        audioChannels == 1 -> "1.0"
        audioChannels > 0 -> null
        Regex("(?<!\\d)7[ ._-]?1\\b").containsMatchIn(words) -> "7.1"
        Regex("(?<!\\d)5[ ._-]?1\\b").containsMatchIn(words) -> "5.1"
        else -> null
    }
    val audioTag = listOfNotNull(langName, channels.takeIf { langName != null || (!atmos && !dtsX) })
        .joinToString(" ").ifEmpty { null }
    if (audioTag != null) out += PlayerBadge(BadgeBrand.NONE, audioTag)

    val subName = subtitleLanguage?.let { Languages.code(it)?.let(Languages::name) ?: it }
        ?.trim()?.takeIf { it.isNotEmpty() }?.uppercase(Locale.ROOT)
    if (subName != null) out += PlayerBadge(BadgeBrand.SUBTITLES, subName)

    if (stream?.remux == true) out += PlayerBadge(BadgeBrand.NONE, "REMUX")
    stream?.debrid?.let { d ->
        out += PlayerBadge(BadgeBrand.DEBRID, d.short, code = d.tag, accent = true)
    }
    return out
}

internal class PlaybackCheckpoint {
    var handedOff: Boolean = false
        private set
    var resumeOnReturn: Boolean = false
        private set
    private var pauseCommitted = false
    private var externalCommitted = false

    fun onHandOffStarted() {
        handedOff = true
        resumeOnReturn = false
    }

    fun onHandOffCancelled() {
        handedOff = false
    }

    fun captureResumeOnPause(playWhenReady: Boolean, finishing: Boolean) {
        resumeOnReturn = playWhenReady && !finishing && !handedOff
    }

    fun consumeResumeOnReturn(finishing: Boolean, destroyed: Boolean, prepared: Boolean): Boolean {
        val shouldResume = resumeOnReturn && !finishing && !destroyed && !handedOff && prepared
        resumeOnReturn = false
        return shouldResume
    }

    fun onResume(finishing: Boolean) {
        if (!handedOff && !externalCommitted && !finishing) {
            pauseCommitted = false
        }
    }

    fun commitOnPause(eligible: Boolean, action: () -> Unit): Boolean {
        if (!eligible || handedOff || pauseCommitted || externalCommitted) return false
        pauseCommitted = true
        action()
        return true
    }

    fun commitExternal(eligible: Boolean, action: () -> Unit): Boolean {
        if (!eligible || externalCommitted) return false
        externalCommitted = true
        pauseCommitted = true
        action()
        return true
    }
}

internal fun commitStopCheckpoint(
    record: () -> JSONObject?,
    nextVideoId: String?,
    push: (JSONObject) -> Unit,
    stop: (JSONObject, String?) -> Unit = Library::stopped,
): Boolean {
    val recorded = record() ?: return false
    val snapshot = JSONObject(recorded.toString())
    stop(snapshot, nextVideoId)
    push(snapshot)
    return true
}

internal fun selectedSubtitleTrackIndex(
    disabled: Boolean,
    addonSelected: Boolean,
    embeddedCount: Int,
    embeddedSelectedIndex: Int,
    addonSubUrls: List<String>,
    chosenSubUrl: String?,
): Int = when {
    disabled -> 0
    addonSelected -> {
        val idx = if (chosenSubUrl == null) -1 else addonSubUrls.indexOfFirst { it == chosenSubUrl }
        if (idx >= 0) 1 + embeddedCount + idx else -1
    }
    embeddedSelectedIndex >= 0 -> 1 + embeddedSelectedIndex
    else -> 0
}

/** A later subtitle round never clears files that an earlier successful round found when this round fails or is empty. */
internal fun subtitleListForRound(previous: List<Subtitle>, result: Result<List<Subtitle>>): List<Subtitle> {
    val incoming = result.getOrNull() ?: return previous
    return incoming.ifEmpty { previous }
}

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal class OffsettableTextRenderer(
    private val delegate: TextRenderer
) : Renderer by delegate, RendererCapabilities by delegate {
    @Volatile
    var offsetUs: Long = 0L

    override fun getName(): String = delegate.name
    override fun getTrackType(): Int = delegate.trackType
    override fun getCapabilities(): RendererCapabilities = this

    override fun render(positionUs: Long, elapsedRealtimeUs: Long) {
        delegate.render(maxOf(0L, positionUs - offsetUs), elapsedRealtimeUs)
    }

    override fun resetPosition(positionUs: Long, join: Boolean) {
        delegate.resetPosition(maxOf(0L, positionUs - offsetUs), join)
    }
}

// ExoPlayer with our own controls (buildControls) and audio/subtitle panel (openOptions). Resumes where Stremio says you stopped and
// writes progress back to the account, so Continue Watching matches on every device.
// It gets a short list of sources: one that fails, or hasn't shown a picture after START_WAIT, gives way to the next
// at the same second, and when the list runs out the sources page opens. Network blips are retried first, twice
// after 1.5 s (NuvioTV's rule), so a dropped connection doesn't cost the source.
