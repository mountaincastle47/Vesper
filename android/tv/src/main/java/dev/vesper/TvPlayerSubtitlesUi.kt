@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package dev.vesper

import dev.vesper.PlayerActivity.Companion.SOURCES_REQUEST
import dev.vesper.PlayerActivity.Companion.TICK
import dev.vesper.PlayerActivity.Companion.RESUME_SLACK
import dev.vesper.PlayerActivity.Companion.SKIP
import dev.vesper.PlayerActivity.Companion.SEEK_SETTLE
import dev.vesper.PlayerActivity.Companion.SKIP_SHOWN
import dev.vesper.PlayerActivity.Companion.UP_NEXT_SHOWN
import dev.vesper.PlayerActivity.Companion.HIDE
import dev.vesper.PlayerActivity.Companion.START_WAIT
import dev.vesper.PlayerActivity.Companion.ADDON_SUB
import dev.vesper.PlayerActivity.Companion.SUB_WAIT
import dev.vesper.PlayerActivity.Companion.RETRIES
import dev.vesper.PlayerActivity.Companion.RETRY_WAIT
import android.content.Context.MODE_PRIVATE
import android.app.Activity.RESULT_OK

import dev.vesper.Screen.Companion.PAD
import dev.vesper.Screen.Companion.TILE_RADIUS
import dev.vesper.Screen.Companion.GLASS_INSET
import dev.vesper.Screen.Companion.FROST_W
import dev.vesper.Screen.Companion.FROST_READING
import dev.vesper.Screen.Companion.FROST_DENSE
import dev.vesper.Screen.Companion.HERO_W
import dev.vesper.Screen.Companion.BUTTON_H
import dev.vesper.Screen.Companion.ICON_BUTTON_H
import dev.vesper.Screen.Companion.CHIP_H
import dev.vesper.Screen.Companion.CARD_GROW
import dev.vesper.Screen.Companion.GRID_GROW
import dev.vesper.Screen.Companion.CHIP_GROW
import dev.vesper.Screen.Companion.CARD_LIFT
import dev.vesper.Screen.Companion.FOCUS_MS
import dev.vesper.Screen.Companion.QUICK_MS
import dev.vesper.Screen.Companion.ENTER_MS
import dev.vesper.Screen.Companion.PAGE_MS
import dev.vesper.Screen.Companion.IDLE_MS
import dev.vesper.Screen.Companion.ART_MS
import dev.vesper.Screen.Companion.LIGHTS_MS
import dev.vesper.Screen.Companion.PUSH_IN_MS
import dev.vesper.Screen.Companion.PUSH_IN
import dev.vesper.Screen.Companion.ARRIVE
import dev.vesper.Screen.Companion.EASE_OUT
import dev.vesper.Screen.Companion.EASE_IN
import dev.vesper.Screen.Companion.SETTLE
import dev.vesper.Screen.Companion.CARD_GAP
import dev.vesper.Screen.Companion.CARD_GAP_RAIL
import dev.vesper.Screen.Companion.CARD_RADIUS
import dev.vesper.Screen.Companion.POSTER_W
import dev.vesper.Screen.Companion.POSTER_H
import dev.vesper.Screen.Companion.HEADING_GAP
import dev.vesper.Screen.Companion.SECTION_GAP
import dev.vesper.Screen.Companion.ROW_H
import dev.vesper.Screen.Companion.ROW_H2
import dev.vesper.Screen.Companion.PANEL_W
import dev.vesper.Screen.Companion.DOT
import dev.vesper.Screen.Companion.WORDMARK
import dev.vesper.Screen.Companion.SERIF_HERO
import dev.vesper.Screen.Companion.SERIF_TITLE
import dev.vesper.Screen.Companion.SERIF_NAME
import dev.vesper.Screen.Companion.BODY
import dev.vesper.Screen.Companion.SMALL
import dev.vesper.Screen.Companion.CAPS
import dev.vesper.Screen.Companion.CODE
import dev.vesper.Screen.Companion.LEADING
import dev.vesper.Screen.Companion.BASE
import dev.vesper.Screen.Companion.CARD_PLACEHOLDER
import dev.vesper.Screen.Companion.CARD_DIM
import dev.vesper.Screen.Companion.GRID_DIM
import dev.vesper.Screen.Companion.CARD_CONTINUE_DIM
import dev.vesper.Screen.Companion.TEXT
import dev.vesper.Screen.Companion.TEXT_2
import dev.vesper.Screen.Companion.TEXT_3
import dev.vesper.Screen.Companion.TUNGSTEN
import dev.vesper.Screen.Companion.TUNGSTEN_RIM
import dev.vesper.Screen.Companion.TUNGSTEN_GLOW
import dev.vesper.Screen.Companion.GLASS
import dev.vesper.Screen.Companion.GLASS_FOCUSED
import dev.vesper.Screen.Companion.GLASS_EDGE
import dev.vesper.Screen.Companion.GLASS_HIGHLIGHT
import dev.vesper.Screen.Companion.VIDEO_GLASS_BASE
import dev.vesper.Screen.Companion.VIDEO_CONTROL_BASE
import dev.vesper.Screen.Companion.ROW_FOCUSED
import dev.vesper.Screen.Companion.CHIP_REST
import dev.vesper.Screen.Companion.CHIP_FOCUSED
import dev.vesper.Screen.Companion.PROGRESS_TRACK
import dev.vesper.Screen.Companion.pool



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


internal fun PlayerActivity.findFirstFocusable(view: View): View? {
    if (view.visibility != View.VISIBLE) return null
    if (view.isFocusable) return view
    if (view is ViewGroup) {
        for (i in 0 until view.childCount) {
            val found = findFirstFocusable(view.getChildAt(i))
            if (found != null) return found
        }
    }
    return null
}

internal fun resolveCycleSubtitleLang(
    hasExternalSub: Boolean,
    chosenExternalLang: String?,
    activeEmbeddedLang: String?,
    selectedAddonLangCode: String?,
    wantSub: String?,
    defaultLang: String,
): String {
    if (hasExternalSub && !chosenExternalLang.isNullOrBlank()) {
        return SmartSubtitlePicker.normalizeLang(chosenExternalLang).first
    }
    if (!activeEmbeddedLang.isNullOrBlank()) {
        return SmartSubtitlePicker.normalizeLang(activeEmbeddedLang).first
    }
    if (!selectedAddonLangCode.isNullOrBlank()) {
        return SmartSubtitlePicker.normalizeLang(selectedAddonLangCode).first
    }
    if (!wantSub.isNullOrBlank()) {
        return SmartSubtitlePicker.normalizeLang(wantSub).first
    }
    return SmartSubtitlePicker.normalizeLang(defaultLang).first
}

internal fun PlayerActivity.cycleSameLangSubtitle() {
    val activeEmbeddedLang = player.currentTracks.groups
        .firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSelected && !isAddonSub(it) }
        ?.getTrackFormat(0)?.language
    val targetLang = resolveCycleSubtitleLang(
        hasExternalSub = liveAutoSyncer.hasExternalSub || chosenSub != null,
        chosenExternalLang = chosenSub?.lang,
        activeEmbeddedLang = activeEmbeddedLang,
        selectedAddonLangCode = selectedAddonLangCode,
        wantSub = wantSub,
        defaultLang = Settings.subtitleLanguage(this),
    )
    if (selectedAddonLangCode != targetLang) {
        triedAddonSubUrls.clear()
        chosenSub?.url?.let { if (it.isNotBlank()) triedAddonSubUrls += it }
    }
    val groups = SmartSubtitlePicker.groupByLanguage(addonSubs, Settings.subtitleLanguagesCsv(this))
    val grp = groups.firstOrNull { it.code == targetLang }
    if (grp != null && grp.candidates.isNotEmpty()) {
        val releaseText = listOfNotNull(currentSource?.stream?.filename, currentSource?.stream?.title, intent.getStringExtra("name")).joinToString(" ")
        val videoDurationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
        val videoFps = player.videoFormat?.frameRate?.takeIf { it > 1f }?.toDouble()
        val refSubUrl = SmartSubtitlePicker.pickBestReference(addonSubs, "", releaseText, videoId, videoFps)?.url
        if (triedAddonSubUrls.size >= grp.candidates.size) triedAddonSubUrls.clear()
        val skipSnapshot = triedAddonSubUrls.toSet()
        selectedAddonLangCode = grp.code
        background({
            SmartSubtitlePicker.pickBestVerified(
                cacheDir = cacheDir,
                candidates = grp.candidates,
                releaseText = releaseText,
                videoId = videoId,
                videoDurationMs = videoDurationMs,
                videoFps = videoFps,
                skipUrls = skipSnapshot,
                referenceUrl = refSubUrl,
                allSubsForConsensus = addonSubs,
                titleName = intent.getStringExtra("name"),
            )
        }) { r ->
            if (isFinishing || isDestroyed) return@background
            val picked = r.getOrNull() ?: return@background
            triedAddonSubUrls += picked.sourceUrl
            remember(picked.subtitle.lang, addonFile = true, pick = "addon:" + picked.sourceUrl)
            subDelay = 0L
            textRenderer?.offsetUs = 0L
            activateExternalSubtitle(picked.subtitle, picked.content)
            android.widget.Toast.makeText(
                this,
                "${grp.name} (${triedAddonSubUrls.size}/${grp.candidates.size})",
                android.widget.Toast.LENGTH_SHORT,
            ).show()
        }
        return
    }
    android.widget.Toast.makeText(this, getString(R.string.player_no_alt_subs), android.widget.Toast.LENGTH_SHORT).show()
}

internal fun PlayerActivity.closeOptions() {
    refreshOptionsSubtitles = null
    options.visibility = View.GONE
    showControls(audioButton)
}

internal fun PlayerActivity.trackStatus(tracks: Tracks): String {
    fun name(language: String?) = Languages.code(language)?.let(Languages::name)
    val audio = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }?.getTrackFormat(0)?.language
    val text = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSelected }
    val subtitles = when {
        text == null || C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes -> getString(R.string.subtitles_off)
        else -> name(if (isAddonSub(text)) chosenSub?.lang else text.getTrackFormat(0).language)
            ?.let { getString(R.string.subtitles_in, it) } ?: getString(R.string.subtitles_on)
    }
    return listOfNotNull(name(audio), subtitles).joinToString(DOT)
}

internal fun PlayerActivity.setSubtitleDelay(newDelay: Long) {
    val oldDelay = subDelay
    val clamped = newDelay.coerceIn(-360_000L, 360_000L)
    subDelay = clamped
    if (liveAutoSyncer.hasExternalSub) {
        liveAutoSyncer.setManualDelay(clamped)
        speechVadProcessor.enabled = false
        val pos = player.currentPosition.coerceAtLeast(0L)
        val lines = liveAutoSyncer.activeLinesAt(pos)
        lastExternalSubLines = lines
        externalSubView.setCues(lines.map { androidx.media3.common.text.Cue.Builder().setText(it).build() })
        return
    }
    textRenderer?.offsetUs = subDelay * 1000L
    // A seek to the same second drops cues already queued for the old timing. Only where the file can seek: ExoPlayer
    // takes any seek in a file it can't seek as a seek to 0:00, so Right (subtitle later) restarted the film, which
    // the 1.2 fix (canSeek) had stopped for scrubbing.
    if (subDelay > oldDelay && player.isCurrentMediaItemSeekable) {
        player.seekTo(player.currentPosition)
    }
}

internal fun PlayerActivity.activateExternalSubtitle(sub: Subtitle, content: String, preSynced: Boolean = false) {
    chosenSub = sub
    activeEmbCueStartMs = -1L
    activeEmbCueText = ""
    triedAnchorIds.clear()
    currentAnchorId = null
    anchorAttachedAtMs = 0L
    extShownSinceAnchor = 0
    lastExtShownText = ""
    val pos = if (isPlayerInit()) player.currentPosition.coerceAtLeast(0L) else 0L
    vadAnchorPosMs = -1L
    vadLastElapsedMs = -1L
    val cacheKey = "${currentSource?.stream?.url ?: videoId}|${sub.url}"
    val isHashMatched = sub.matchType.equals("h", ignoreCase = true)
    liveAutoSyncer.loadExternal(content, cacheKey = cacheKey, curPosMs = pos, preSynced = preSynced || isHashMatched)
    if (!liveAutoSyncer.hasExternalSub) return
    view.subtitleView?.visibility = View.GONE
    externalSubView.setStyle(CaptionStyleCompat(Settings.subtitleColor(this),
        if (Settings.subtitleBackground(this)) 0xB3000000.toInt() else Color.TRANSPARENT, Color.TRANSPARENT,
        CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, Color.BLACK, null))
    externalSubView.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * (Settings.subtitleSize(this) / 100f))
    externalSubView.setBottomPaddingFraction(Settings.subtitlePosition(this) / 100f)
    externalSubView.visibility = View.VISIBLE
    lastExternalSubLines = emptyList()
    main.removeCallbacks(extSubTask)
    main.post(extSubTask)
    if (isPlayerInit()) {
        configureAutoSyncAnchor(player.currentTracks)
    }
}

internal fun PlayerActivity.deactivateExternalSubtitle() {
    liveAutoSyncer.clear()
    speechVadProcessor.enabled = false
    main.removeCallbacks(extSubTask)
    activeEmbCueStartMs = -1L
    activeEmbCueText = ""
    triedAnchorIds.clear()
    currentAnchorId = null
    extShownSinceAnchor = 0
    lastExtShownText = ""
    lastExternalSubLines = emptyList()
    if (isExternalSubViewInit()) {
        externalSubView.setCues(emptyList())
        externalSubView.visibility = View.GONE
    }
    view.subtitleView?.visibility = View.VISIBLE
}

internal fun PlayerActivity.configureAutoSyncAnchor(tracks: Tracks) {
    if (!liveAutoSyncer.hasExternalSub || liveAutoSyncer.embeddedLocked) {
        speechVadProcessor.enabled = false
        return
    }
    val textGroups = tracks.groups.filter { grp ->
        grp.type == C.TRACK_TYPE_TEXT && !isAddonSub(grp) &&
            (grp.getTrackFormat(0).id ?: grp.mediaTrackGroup.id) !in triedAnchorIds
    }
    val bestGroup = textGroups.maxByOrNull { grp ->
        val fmt = grp.getTrackFormat(0)
        val label = (fmt.label ?: "").lowercase(Locale.US)
        val lang = (fmt.language ?: "").lowercase(Locale.US)
        val mime = (fmt.sampleMimeType ?: "").lowercase(Locale.US)
        var score = 0
        if ((fmt.selectionFlags and C.SELECTION_FLAG_FORCED) != 0 || "forced" in label || "signs" in label) score -= 200
        if ("sdh" in label || "hearing" in label) score -= 30
        if ("full" in label) score += 30
        if (lang == "en" || lang == "eng") score += 50
        if (mime.contains("pgs") || mime.contains("vobsub") || mime.contains("dvb")) score -= 120
        score
    }
    // Enable speech-band Audio-VAD in parallel until Tier 1 locks or cache restored!
    speechVadProcessor.enabled = liveAutoSyncer.appliedOffsetOrNull() == null
    if (bestGroup != null) {
        currentAnchorId = bestGroup.getTrackFormat(0).id ?: bestGroup.mediaTrackGroup.id
        anchorAttachedAtMs = System.currentTimeMillis()
        extShownSinceAnchor = 0
        lastExtShownText = ""
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(bestGroup.mediaTrackGroup, 0))
            .build()
    } else {
        currentAnchorId = null
    }
}

internal fun PlayerActivity.isAddonSub(g: Tracks.Group) = g.type == C.TRACK_TYPE_TEXT && g.getTrackFormat(0).id?.contains(ADDON_SUB) == true

internal fun PlayerActivity.trackName(f: Format, audio: Boolean): String {
    val language = f.language?.takeIf { it != "und" }?.let { Locale.forLanguageTag(it).getDisplayLanguage(Locale.getDefault()) }?.ifBlank { null }
    val format = if (!audio) null else listOfNotNull(when (f.sampleMimeType) {
        MimeTypes.AUDIO_AC3 -> "Dolby Digital"
        MimeTypes.AUDIO_E_AC3 -> "Dolby Digital Plus"
        MimeTypes.AUDIO_E_AC3_JOC -> "Dolby Atmos"
        MimeTypes.AUDIO_TRUEHD -> "Dolby TrueHD"
        MimeTypes.AUDIO_DTS -> "DTS"
        MimeTypes.AUDIO_DTS_HD -> "DTS-HD"
        MimeTypes.AUDIO_AAC -> "AAC"
        MimeTypes.AUDIO_OPUS -> "Opus"
        MimeTypes.AUDIO_FLAC -> "FLAC"
        else -> null
    }, when (f.channelCount) {
        1 -> getString(R.string.audio_mono); 2 -> getString(R.string.audio_stereo); 6 -> "5.1"; 8 -> "7.1"
        Format.NO_VALUE -> null; else -> getString(R.string.audio_channels, f.channelCount)
    })
        .joinToString(" ").ifEmpty { null }
    val label = f.label?.takeIf { it.isNotBlank() && !it.equals(language, ignoreCase = true) }
    return listOfNotNull(language, label ?: format).joinToString("  \u00B7  ").ifEmpty { getString(R.string.track_number, f.id.orEmpty()).trim() }
}

internal fun PlayerActivity.timing(delay: Long) = formatTiming(delay, getString(R.string.timing_on_time),
    getString(R.string.timing_earlier), getString(R.string.timing_later))

internal fun PlayerActivity.applyPictureFit() {
    val fit = Settings.pictureFit(this)
    view.resizeMode = resizeModeFor(fit)
    val subs = view.subtitleView ?: return
    val frame = view.findViewById<ViewGroup>(androidx.media3.ui.R.id.exo_content_frame) ?: return
    val home: ViewGroup = if (fit == "zoom") view else frame
    if (subs.parent === home) return
    (subs.parent as? ViewGroup)?.removeView(subs)
    val at = if (home === view) view.indexOfChild(frame) + 1
        else frame.indexOfChild(frame.findViewById(androidx.media3.ui.R.id.exo_buffering)).takeIf { it >= 0 } ?: frame.childCount
    home.addView(subs, at, FrameLayout.LayoutParams(-1, -1))
}

internal fun PlayerActivity.sleep() = sleepLabel(stopAfter, sleepAt, System.currentTimeMillis(), getString(R.string.sleep_after_episode),
    getString(R.string.sleep_in_minutes), getString(R.string.state_off))

internal fun PlayerActivity.closeInFlightOpened(markDestroyed: Boolean = false) {
    val leftover = synchronized(openLock) {
        if (markDestroyed) destroyed = true
        inFlightOpened.toList().also { inFlightOpened.clear() }
    }
    leftover.forEach { it.close() }
}
