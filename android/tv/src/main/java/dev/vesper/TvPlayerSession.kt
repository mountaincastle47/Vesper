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


internal fun PlayerActivity.applyLateResume() {
    val resume = lateResume ?: return
    if (!started) return
    lateResume = null
    if (abs(resume - startAt) > RESUME_SLACK && player.currentPosition < startAt + RESUME_SLACK && player.isCurrentMediaItemSeekable) {
        startAt = resume
        player.seekTo(resume)
        lastPosition = resume
    }
}

internal fun PlayerActivity.buildBackdrop(): Pair<ImageView, FrameLayout> {
    val art = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
    }
    val bg = intent.getStringExtra("background") ?: intent.getStringExtra("poster")
    if (!bg.isNullOrBlank()) {
        Images.load(bg, art, resources.displayMetrics.widthPixels)
    }
    val shade = FrameLayout(this).apply {
        addView(View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.LEFT_RIGHT,
                intArrayOf(0xEB0E0C0A.toInt(), 0x990E0C0A.toInt(), 0x330E0C0A)
            )
        }, FrameLayout.LayoutParams(-1, -1))
        addView(View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(0xF70E0C0A.toInt(), 0xB30E0C0A.toInt(), 0x000E0C0A)
            )
        }, FrameLayout.LayoutParams(-1, -1))
        addView(View(context).apply {
            background = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x8C0E0C0A.toInt(), 0x000E0C0A)
            )
        }, FrameLayout.LayoutParams(-1, dp(120), Gravity.TOP))
    }
    return art to shade
}

internal fun PlayerActivity.dismissBackdrop() {
    if (isBackdropArtInit() && backdropArt.visibility == View.VISIBLE) {
        backdropArt.exit(PAGE_MS).alpha(0f).withEndAction { backdropArt.visibility = View.GONE }
        backdropShade.exit(PAGE_MS).alpha(0f).withEndAction { backdropShade.visibility = View.GONE }
    }
}

internal fun PlayerActivity.buildLoading() = FrameLayout(this).apply {
    visibility = View.GONE
    addView(View(context).apply { setBackgroundColor(0x800E0C0A.toInt()) }, FrameLayout.LayoutParams(-1, -1))
    val center = column(Gravity.CENTER_HORIZONTAL).apply {
        addView(ring(), LinearLayout.LayoutParams(dp(40), dp(40)))
        addView(status, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(12) })
    }
    addView(center, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
}

internal fun PlayerActivity.showLoading(message: String) {
    if (started) {
        status.text = if (message == getString(R.string.player_loading) && player.bufferedPercentage in 1..99)
            getString(R.string.player_loading_percent, player.bufferedPercentage) else message
        loading.visibility = View.VISIBLE
        main.removeCallbacks(loadingTask)
        if (player.playbackState == Player.STATE_BUFFERING) main.postDelayed(loadingTask, 500)
    } else {
        pauseFacts.text = message
        pauseFacts.visibility = View.VISIBLE
        bar.isIndeterminate = true
        showControls(null)
    }
}

internal fun PlayerActivity.hideLoading() {
    main.removeCallbacks(loadingTask)
    loading.visibility = View.GONE
    status.text = ""
    bar.isIndeterminate = false
}

internal fun PlayerActivity.remember(language: String?, addonFile: Boolean, pick: String) {
    subsOn = language != ""
    viewerAddonSub = addonFile
    pickedSub = pick.ifEmpty { null }
    val code = if (language == "") "" else Languages.code(language)
    rememberedSubtitles = code
    if (!code.isNullOrEmpty()) wantSub = code
    Settings.pickedInPlayer(this, metaId, subtitles = code, video = videoId, subtitle = pick)
}

internal fun PlayerActivity.mediaSource(item: MediaItem, dataSource: DefaultDataSource.Factory, extractors: ExtractorsFactory, hls: Boolean): MediaSource {
    val main = if (hls) HlsMediaSource.Factory(dataSource).createMediaSource(item)
        else ProgressiveMediaSource.Factory(dataSource, extractors).createMediaSource(item)
    val subs = item.localConfiguration?.subtitleConfigurations.orEmpty()
    if (subs.isEmpty()) return main
    val parserFactory = DefaultSubtitleParserFactory()
    val sources = mutableListOf(main)
    for (sub in subs) {
        val format = Format.Builder().setSampleMimeType(sub.mimeType).setLanguage(sub.language)
            .setSelectionFlags(sub.selectionFlags).setRoleFlags(sub.roleFlags)
            .setLabel(sub.label).setId(sub.id).build()
        if (!parserFactory.supportsFormat(format)) continue
        val subExtractors = ExtractorsFactory { arrayOf(SubtitleExtractor(parserFactory.create(format), format)) }
        sources += ProgressiveMediaSource.Factory(dataSource, subExtractors).createMediaSource(MediaItem.fromUri(sub.uri))
    }
    return if (sources.size == 1) main else MergingMediaSource(*sources.toTypedArray())
}

internal fun PlayerActivity.load(position: Long, message: String? = null, play: Boolean = true) {
    if (sources.isEmpty() || isFinishing || isDestroyed) return
    if (paused || stopped) {
        pendingForegroundAction = { load(position, message, play) }
        return
    }
    startAt = position
    started = false
    val attempt = sources[at]
    val s = attempt.stream
    // The source's link first (Stream.open). A link is ready at once; a torrent's engine starts on another thread,
    // then load runs again. A new source lets the last one go.
    if (openedFor !== attempt) {
        prepared = false
        if (player.playbackState != Player.STATE_IDLE) player.stop()
        retryWithPcm = false
        audioPicked = false
        audioGroups = emptyList()
        failedAudio.clear()
        // Keep audio quiet until Media3 reports a supported track in the required language.
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .clearOverridesOfType(C.TRACK_TYPE_AUDIO)
            .setPreferredAudioLanguage(attempt.language ?: wantAudio)
            .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, attempt.language != null).build()
        closeInFlightOpened()
        if (opening !== attempt) opening = null
        opened?.close()
        opened = null
        openedFor = null
        if (!s.opensAtOnce) return openSource(attempt, position, message, play)
        opened = s.open(this)
        openedFor = attempt
    }
    val src = opened!!
    startWait = src.startWait ?: START_WAIT
    val app = Settings.externalPlayer(this)
    if (!isTrailer && attempt.language == null && !handedOff && !externalUnavailable && app != null) {
        if (handOff(src, position, app)) return
        // No other video app on this TV: Vesper plays it, and says so.
        return load(position, getString(R.string.player_no_other_app), play)
    }
    // An add-on subtitle is fetched and made ready first (unpacked, UTF-8): see SubtitleFiles. Once per file.
    chosenSub?.let { sub ->
        if (sub.url !in readySubs) {
            prepared = false
            background({ SubtitleFiles.prepare(java.io.File(cacheDir, "subtitles"), sub) }) { r ->
                r.exceptionOrNull()?.let { android.util.Log.w("Vesper", "subtitle from ${sub.addon} not prepared", it) }
                readySubs[sub.url] = r.getOrNull()
                if (!isFinishing && !isDestroyed && chosenSub?.url == sub.url) {
                    if (paused || stopped) pendingForegroundAction = { load(position, message, play) }
                    else load(position, message, play)
                }
            }
            return
        }
    }
    toldUnseekable = false
    startMessage = message ?: getString(R.string.player_starting, s.label)
    bar.isIndeterminate = true
    showLoading(startMessage!!)
    subDelay = 0L
    textRenderer?.offsetUs = 0L
    mkvChapters = emptyList()
    setChapterSnapMode(false)
    updateMarkers()
    refreshBadges()
    showControls(null)
    background({
        MkvChapters.fetch(src.url, src.headers)
    }) { r ->
        val chaps = r.getOrNull()
        if (!chaps.isNullOrEmpty() && currentSource === attempt) {
            mkvChapters = chaps
            reconcileSegments()
        }
    }
    val http = DefaultHttpDataSource.Factory().setAllowCrossProtocolRedirects(true).setDefaultRequestProperties(src.headers)
        .setReadTimeoutMs(src.readTimeoutMs)
    val item = MediaItem.Builder().setUri(src.url).apply { if (asHls) setMimeType(MimeTypes.APPLICATION_M3U8) }
        .setSubtitleConfigurations(listOfNotNull(chosenSub?.let {
            val ready = readySubs[it.url] // null: not prepared, so the add-on's own link as before
            MediaItem.SubtitleConfiguration.Builder(ready?.file?.let(android.net.Uri::fromFile) ?: android.net.Uri.parse(it.url))
                .setMimeType(ready?.mimeType ?: it.mimeType)
                .setLanguage(it.lang).setLabel(it.addon).setId(ADDON_SUB).build()
        })).build()
    // Files with no index (.ts, raw audio, some .avi) seek by their bitrate instead of not at all: ExoPlayer turns
    // every seek in a file it can't seek into a jump to 0:00, so scrubbing restarted the movie.
    val dataSource = DefaultDataSource.Factory(this, http)
    val extractors = DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true).setConstantBitrateSeekingAlwaysEnabled(true)
        .setMp3ExtractorFlags(Mp3Extractor.FLAG_ENABLE_INDEX_SEEKING)
    player.setMediaSource(mediaSource(item, dataSource, extractors, asHls), position) // files too: shifted subtitles
    lastPosition = position
    prepared = true
    player.prepare()
    player.playWhenReady = play && !stopped && !paused
    main.removeCallbacks(startTimeout)
    if (!stopped && !paused) main.postDelayed(startTimeout, startWait) // else onResume starts it
    if (!isTrailer && !stopped && !paused) {
        main.removeCallbacks(tickTask)
        main.postDelayed(tickTask, TICK)
        main.removeCallbacks(skipTask)
        main.post(skipTask)
    }
}

internal fun PlayerActivity.openSource(attempt: PlaybackSource, position: Long, message: String?, play: Boolean) {
    val s = attempt.stream
    main.removeCallbacks(startTimeout)
    showLoading(message ?: getString(R.string.player_starting, s.label))
    if (opening === attempt) return
    opening = attempt
    val episode = if (isTrailer || type == "movie" || isLiveType(type)) null else {
        meta?.videos?.firstOrNull { it.id == videoId && it.season >= 0 && it.episode > 0 }
            ?.let { it.season to it.episode }
            ?: episodeNumbers(videoId)
            ?: intent.getStringExtra("episode")?.substringBefore("  \u00B7  ")?.let(::parseEpisodeLabel)
    }
    val stale = { destroyed || isFinishing || isDestroyed || currentSource !== attempt }
    background({
        val o = s.open(applicationContext, episode, stale)
        synchronized(openLock) {
            if (closeStaleOpen(o, stale())) null
            else o.also { inFlightOpened += it }
        }
    }) { r ->
        if (opening === attempt) opening = null
        val o = r.getOrNull()
        if (o != null) synchronized(openLock) { inFlightOpened.remove(o) }
        if (closeStaleOpen(o, stale())) return@background
        if (o == null) {
            android.util.Log.w("Vesper", "source ${at + 1}/${sources.size} didn't open", r.exceptionOrNull())
            startAt = position
            started = false
            val failure = r.exceptionOrNull()?.let(::failureOf) ?: Failure.OTHER
            if (paused || stopped) {
                pendingForegroundAction = { next(failure) }
                return@background
            }
            return@background next(failure)
        }
        opened = o
        openedFor = attempt
        if (paused || stopped) {
            pendingForegroundAction = { load(position, message, play) }
            return@background
        }
        load(position, message, play)
    }
}

internal fun PlayerActivity.handOff(s: Opened, position: Long, app: String): Boolean {
    checkpoint.onHandOffStarted()
    startAt = position
    // The chosen app, or Android's Open with list if it was uninstalled since.
    val pick = app.takeIf { a -> ExternalPlayer.installed(this).any { it.first == a } }
    val out = ExternalPlayer.intent(s.url, intent.getStringExtra("name").orEmpty(), s.headers, position, chosenSub?.url, pick)
    return try {
        startActivityForResult(out, ExternalPlayer.REQUEST)
        showLoading(getString(R.string.player_other_app))
        hideControls(force = true) // Vesper's play and seek hints mean nothing while the other app plays
        true
    } catch (e: android.content.ActivityNotFoundException) {
        android.util.Log.i("Vesper", "no other video player", e)
        checkpoint.onHandOffCancelled()
        externalUnavailable = true
        false
    }
}

internal fun PlayerActivity.position() = if (started) player.currentPosition else startAt

internal fun PlayerActivity.resetSourceState() {
    stalls.clear()
    retries = 0
    asHls = false
    audioPicked = false
    audioChosenByViewer = false
    subsPicked = false
    failedAudio.clear()
}

internal fun PlayerActivity.next(reason: Failure) {
    if (isFinishing || isDestroyed) return
    if (paused || stopped) {
        pendingForegroundAction = { next(reason) }
        return
    }
    main.removeCallbacks(startTimeout)
    if (at + 1 == sources.size && resolvingStreams != null) {
        if (failureWhileFindingSources != null) return
        failureWhileFindingSources = reason
        startAt = position()
        lastPosition = startAt
        started = false
        prepared = false
        player.stop()
        showLoading(getString(R.string.finding_sources))
        return
    }
    lastSourceFailure = reason
    FailureLog.record(FailureLog.Operation.PLAYBACK, reason)
    val position = position()
    if (at + 1 < sources.size) {
        at++
        resetSourceState()
        return load(position, failureMessage(R.string.player_source_failed_next, reason, advice = false))
    }
    if (isTrailer) {
        intent.getStringExtra("trailerYtId")?.takeIf { it.isNotBlank() }?.let { ytId ->
            val opened = runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("vnd.youtube:$ytId")))
            }.isSuccess
            if (!opened && runCatching {
                startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/watch?v=$ytId")))
            }.isFailure) android.widget.Toast.makeText(this, R.string.trailer_no_app, android.widget.Toast.LENGTH_LONG).show()
        }
        finish()
        return
    }
    if (intent.getBooleanExtra("picked", false)) {
        if (started) record()
        startAt = position
        started = false
        showSourceError(reason)
        player.stop()
        showLoading(failureMessage(R.string.player_source_failed_choose, reason, advice = false))
        return
    }
    startActivity(Intent(this, StreamsActivity::class.java).putExtras(intent).putExtra("pick", true)
        .putExtra("message", failureMessage(R.string.player_source_failed_choose, reason, advice = false))
        .putExtra("startOver", false)
        .putExtra("resumeAt", position))
    finish()
}

internal fun PlayerActivity.retryable(e: PlaybackException): Boolean {
    if (e.errorCode !in 2000..2999) return false
    val code = (e.cause as? HttpDataSource.InvalidResponseCodeException)?.responseCode ?: return true
    return code !in 400..499 || code == 408 || code == 429
}

internal fun PlayerActivity.bestAudio(groups: List<Tracks.Group>): Tracks.Group? {
    val supported = groups.filter { it.isTrackSupported(0) }
    if (supported.isEmpty()) return null
    val lossless = if (decodeAudio || retryWithPcm) ({ _: Format -> false }) else losslessOutput(this, player.audioAttributes)
    val required = requiredAudioLanguage
    val best = bestAudioFormat(supported.map { it.getTrackFormat(0) }, required ?: wantAudio, failedAudio, required != null, lossless)
    return supported.firstOrNull { it.getTrackFormat(0) === best }
}

internal fun PlayerActivity.retryAudio(track: Tracks.Group?, reason: String) {
    val resume = position()
    if (track != null) {
        audioPicked = true
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setOverrideForType(TrackSelectionOverride(track.mediaTrackGroup, (0 until track.length).toList())).build()
    }
    if (shouldSeekOnAudioRetry(player.isCurrentMediaItemLive, player.isCurrentMediaItemSeekable)) {
        player.seekTo(resume)
    }
    player.prepare()
    if (!started && !stopped && !paused) {
        main.removeCallbacks(startTimeout)
        main.postDelayed(startTimeout, startWait)
    }
    android.util.Log.i("Vesper", reason)
}

internal fun PlayerActivity.selectedTrackPassesAudio(): Boolean =
    !decodeAudio && !retryWithPcm && player.currentTracks.groups
        .firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }
        ?.let { passthroughOutput(this, player.audioAttributes)(it.getTrackFormat(0)) } == true

internal fun PlayerActivity.isLive() = isLiveType(type) || player.isCurrentMediaItemLive

internal fun PlayerActivity.updateSpeedAvailability() {
    val live = isLive()
    val available = isSpeedAvailable(isTrailer = isTrailer, isLive = live)
    if (isSpeedCellInit()) {
        if (!available && speedButton.isFocused) playPause.requestFocus()
        speedCell.visibility = if (available) View.VISIBLE else View.GONE
        speedButton.isEnabled = available
        speedButton.isFocusable = available
    }
    if (!available && (speed != 1f || player.playbackParameters.speed != 1f)) {
        val reopen = speed != 1f && selectedTrackPassesAudio() && player.isCurrentMediaItemSeekable && !live
        speed = 1f
        player.setPlaybackSpeed(1f)
        if (isSpeedButtonInit()) {
            speedButton.text = speedLabel(1f)
            speedButton.setTextColor(TEXT)
        }
        if (reopen) {
            player.stop()
            retryAudio(null, "Audio reopened for 1\u00D7 playback")
        }
    }
}

internal fun PlayerActivity.openSpeedMenu() {
    if (!isSpeedAvailable(isTrailer = isTrailer, isLive = isLive())) return
    val note = if (passthroughOut || (speed != 1f && selectedTrackPassesAudio()))
        getString(R.string.player_speed_passthrough_note) else null
    choose(getString(R.string.player_speed), SPEEDS.map(::speedLabel), message = note,
        checked = SPEEDS.indexOf(speed), widthDp = 260) { i ->
        applySpeed(SPEEDS[i])
        showControls(speedButton) // focus back on the button, and the controls' hide timer starts again
    }
}

internal fun PlayerActivity.applySpeed(to: Float) {
    when (resolveSpeedChange(
        isTrailer = isTrailer,
        isLive = isLive(),
        seekable = player.isCurrentMediaItemSeekable,
        currentSpeed = speed,
        targetSpeed = to,
        passthroughOut = passthroughOut,
        trackPassesAudio = selectedTrackPassesAudio(),
    )) {
        SpeedChangeAction.UNAVAILABLE -> {
            updateSpeedAvailability()
            return
        }
        SpeedChangeAction.BLOCKED_UNSEEKABLE_PASSTHROUGH -> {
            canSeek()
            speedButton.text = speedLabel(speed)
            speedButton.setTextColor(if (speed != 1f) TUNGSTEN else TEXT)
            return
        }
        SpeedChangeAction.APPLY_IN_PLACE -> {
            speedButton.text = speedLabel(to)
            speedButton.setTextColor(if (to != 1f) TUNGSTEN else TEXT)
            if (to == speed) return
            speed = to
            Settings.pickedInPlayer(this, metaId, speed = to)
            player.setPlaybackSpeed(speed)
        }
        SpeedChangeAction.REOPEN_AUDIO_AND_APPLY -> {
            speedButton.text = speedLabel(to)
            speedButton.setTextColor(if (to != 1f) TUNGSTEN else TEXT)
            speed = to
            Settings.pickedInPlayer(this, metaId, speed = to)
            player.stop()
            retryAudio(null, "Audio reopened for ${speedLabel(speed)} playback")
            player.setPlaybackSpeed(speed)
        }
    }
}

internal fun PlayerActivity.tick() {
    if (sleepAt in 1..System.currentTimeMillis() && stillPanel.visibility != View.VISIBLE) {
        setSleepAt(0)
        showStillWatching(null)
    }
    record()
    if (++ticks % 6 == 0) push()
    main.postDelayed(tickTask, TICK)
}

internal fun PlayerActivity.record(): JSONObject? {
    // Nothing is saved until a picture shows: a source that never starts would otherwise reset the resume point.
    // Live TV has no progress to keep, nor does a channel or event whose stream doesn't say it's live.
    if (isTrailer || !started || player.isCurrentMediaItemLive || isLiveType(type)) return null
    if (episodic && !plausibleEpisode(player.duration)) return null
    val item = item ?: return null
    val position = player.currentPosition
    val duration = player.duration.takeIf { it > 0 } ?: return null
    // Only real viewing counts as watched time: a seek moves the position by more than a tick allows.
    val played = (position - lastPosition).takeIf { it in 1..TICK * 2 } ?: 0
    lastPosition = position
    Library.record(item, videoId, position, duration, played)
    val videos = meta?.videos
    if (!tickedWatched && videos != null && item.optJSONObject("state")?.optInt("flaggedWatched") == 1) {
        tickedWatched = true
        Library.markWatched(item, videos, videoId)
    }
    // Keep the current episode full screen; offer the next one only near its actual end.
    // If credits timing (outroAt) is known, wait until outroAt before showing Up next.
    val shouldShowUpNext = if (outroAt > 0) position >= outroAt else duration - position < upNextWindow(duration)
    if (!upNextDismissed && !upNextAutoHidden && upNextPanel.visibility != View.VISIBLE && shouldShowUpNext) showUpNext()
    return item
}

internal fun PlayerActivity.nextVideo(onlyAired: Boolean = true): Video? {
    val videos = meta?.videos ?: return null
    val epNums = episodeNumbers(videoId)
    val current = videos.firstOrNull { it.id == videoId }
        ?: epNums?.let { (s, e) -> videos.firstOrNull { it.season == s && it.episode == e } }
        ?: return null
    val next = Library.nextEpisode(videos, current) ?: return null
    return if (onlyAired && !isEpisodeAired(next.released)) null else next
}

internal fun PlayerActivity.stalled() {
    val now = System.currentTimeMillis()
    stalls.addLast(now)
    while (stalls.first() < now - 60_000) stalls.removeFirst()
    // Download speed against the file's bitrate tells a slow link (speed below bitrate) from a short buffer.
    val size = currentSource?.stream?.size ?: 0L
    val fileKbps = if (size > 0 && player.duration > 0) size * 8 / player.duration else -1
    android.util.Log.i("Vesper", "stall: download ${DefaultBandwidthMeter.getSingletonInstance(this).bitrateEstimate / 1000} kbps, " +
        "file $fileKbps kbps, buffered ${player.totalBufferedDuration} ms, heap ${Runtime.getRuntime().maxMemory() shr 20} MB")
    val height = sources[at].stream.height
    if (stalls.size != 3 || offeringLower || upNextPanel.visibility == View.VISIBLE || lowerSourceHeight(height) == null) return
    showStall(height)
}

internal fun PlayerActivity.showStall(height: Int) {
    val lower = lowerSourceHeight(height) ?: return
    offeringLower = true
    stallPanel.removeAllViews()
    val card = column(Gravity.START).apply {
        setPadding(dp(16), dp(15), dp(16), dp(14))
        background = videoGlass(14)
        addView(text(getString(R.string.player_switch_prompt, lower), SERIF_TITLE, serif = true))
        addView(text(getString(R.string.player_switch_desc, height, clock(position())),
            SMALL, color = TEXT_2), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        val actions = LinearLayout(this@showStall).apply { gravity = Gravity.CENTER_VERTICAL }
        val lowerButton = pill(getString(R.string.player_switch_to, lower)).apply { setOnClickListener { lowerQuality() } }
        actions.addView(lowerButton, wrap())
        actions.addView(chip(getString(R.string.player_keep, height)).apply { setOnClickListener { dismissStall() } },
            wrap().apply { marginStart = dp(6) })
        actions.addView(chip(R.string.player_other_sources).apply { setOnClickListener { changeStream() } },
            wrap().apply { marginStart = dp(6) })
        addView(actions, wrap().apply { topMargin = dp(12) })
        lowerButton.post { lowerButton.requestFocus() }
    }
    stallPanel.addView(card, FrameLayout.LayoutParams(dp(460), -2, Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD); bottomMargin = dp(48)
    })
    stallPanel.visibility = View.VISIBLE
}

internal fun PlayerActivity.dismissStall() {
    offeringLower = false
    stallPanel.visibility = View.GONE
    stallPanel.removeAllViews()
}

internal fun PlayerActivity.showSourceError(reason: Failure) {
    prepared = false
    stallPanel.removeAllViews()
    val card = column(Gravity.START,
        caps(R.string.player_source_failed, TUNGSTEN),
        text(failureMessage(R.string.player_try_another, reason), SERIF_TITLE, serif = true).marginTop(6),
        pill(R.string.player_other_sources).apply { setOnClickListener { changeStream() } }.marginTop(12)
    ).apply {
        setPadding(dp(18), dp(18), dp(18), dp(18))
        background = videoGlass(14)
    }
    stallPanel.addView(card, FrameLayout.LayoutParams(dp(310), -2, Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD); bottomMargin = dp(48)
    })
    stallPanel.visibility = View.VISIBLE
    card.getChildAt(2).requestFocus()
}

internal fun PlayerActivity.lowerQuality() {
    val height = sources[at].stream.height
    val lower = lowerSourceHeight(height) ?: return
    startActivity(Intent(this, StreamsActivity::class.java).putExtras(intent).apply {
        removeExtra("picked"); removeExtra("pick")
    }.putExtra("maxHeight", lower).putExtra("startOver", false).putExtra("resumeAt", player.currentPosition))
    finish()
}

internal fun PlayerActivity.showUpNext() {
    if (upNextDismissed || upNextAutoHidden) return
    if (episodic && !plausibleEpisode(player.duration)) return
    if (stopAfter || stillPanel.visibility == View.VISIBLE) return // Sleep: After this episode
    val next = nextVideo() ?: return
    if (offeringLower) dismissStall()
    if (shown) hideControls(force = true)
    options.visibility = View.GONE
    hideLoading()
    upNextPanel.removeAllViews()
    val playNext = pill(R.string.player_next_episode, R.drawable.ic_play).apply { setOnClickListener { playNext() } }
    val content = column(Gravity.START).apply {
        setPadding(dp(18), dp(14), dp(18), dp(14))
        // Video can't be frosted: a dark base under the glass keeps it readable over white end cards.
        background = videoGlass(14)
        addView(text(next.title.ifBlank { getString(R.string.episode_number, next.episode) }, SERIF_TITLE, serif = true).onArt())
        addView(text("S${next.season} E${next.episode}", SMALL, color = TEXT_2).onArt(), wrap().apply { topMargin = dp(5) })
        addView(playNext, wrap().apply { topMargin = dp(16) })
    }
    upNextPanel.addView(content, FrameLayout.LayoutParams(dp(360), -2, Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD); bottomMargin = dp(68)
    })
    main.removeCallbacks(hideUpNextTask)
    upNextPanel.visibility = View.VISIBLE
    playNext.requestFocus()
    main.postDelayed(hideUpNextTask, UP_NEXT_SHOWN)
}

internal fun PlayerActivity.autoHideUpNext() {
    upNextAutoHidden = true
    upNextPanel.visibility = View.GONE
}

internal fun PlayerActivity.dismissUpNext() {
    upNextDismissed = true
    main.removeCallbacks(hideUpNextTask)
    upNextPanel.visibility = View.GONE
}

internal fun PlayerActivity.playNext(quietly: Int = 0) {
    val next = nextVideo() ?: return finish()
    val videos = meta!!.videos
    val after = Library.nextEpisode(videos, next)
    val name = intent.getStringExtra("name") ?: ""
    startActivity(Intent(this, StreamsActivity::class.java)
        .putExtra("type", type).putExtra("id", metaId).putExtra("libraryId", libraryId).putExtra("name", name)
        .putExtra("poster", intent.getStringExtra("poster")).putExtra("background", intent.getStringExtra("background"))
        .putExtra("videoId", next.id).putExtra("nextVideoId", after?.id)
        .putExtra("label", "$name  \u00B7  S${next.season} E${next.episode}")
        .putExtra("logo", meta?.logo).putExtra("still", next.thumbnail).putExtra("runtime", meta?.runtime)
        .putExtra("episode", "S${next.season} E${next.episode}  \u00B7  ${next.title}")
        .putExtra("binge", true)
        .putExtra("quiet", quietly).putExtra("sleepAt", sleepAt))
    finish()
}

internal fun PlayerActivity.showStillWatching(next: Video?) {
    if (offeringLower) dismissStall()
    if (shown) hideControls(force = true)
    options.visibility = View.GONE
    upNextPanel.visibility = View.GONE
    hideLoading()
    stillPanel.removeAllViews()
    stillPanel.visibility = View.VISIBLE
    player.pause()
    pausedShade.visibility = View.VISIBLE
    view.keepScreenOn = false // nobody may be watching: let the TV's own screen saver and sleep take over
    val play = pill(if (next != null) getString(R.string.player_play_episode, next.season, next.episode)
        else getString(R.string.action_resume), R.drawable.ic_play).apply {
        setOnClickListener { if (next != null) playNext() else leaveStillWatching() }
    }
    val actions = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    actions.addView(play, wrap())
    actions.addView(chip(R.string.player_exit_home).apply {
        setOnClickListener {
            startActivity(Intent(this@showStillWatching, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP))
            finish()
        }
    }, wrap().apply { marginStart = dp(8) })
    val title = next?.let { it.title.ifBlank { getString(R.string.episode_number, it.episode) } } ?: pauseTitle.text.toString()
    val why = if (next != null) getString(R.string.player_quiet_episodes, QUIET_EPISODES) else getString(R.string.player_sleep_paused)
    val content = column(Gravity.START).apply {
        setPadding(dp(18), dp(14), dp(18), dp(14))
        background = videoGlass(14)
        addView(caps(R.string.player_still_watching, TUNGSTEN).onArt())
        addView(text(title, SERIF_HERO, serif = true).onArt().apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END },
            LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(6) })
        addView(text(why, SMALL, color = TEXT_2).onArt(), LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(5) })
        addView(actions, wrap().apply { topMargin = dp(16) })
    }
    stillPanel.addView(content, FrameLayout.LayoutParams(dp(500), -2, Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD); bottomMargin = dp(68)
    })
    play.requestFocus()
}

internal fun PlayerActivity.leaveStillWatching(resume: Boolean = true) {
    if (player.playbackState == Player.STATE_ENDED) return finish()
    stillPanel.visibility = View.GONE
    stillPanel.removeAllViews()
    view.keepScreenOn = true
    if (resume) player.play()
    showControls(playPause)
}

internal fun PlayerActivity.setSleepAt(at: Long) {
    sleepAt = at
    intent.putExtra("sleepAt", at) // so another source of this video keeps the timer
}

internal fun PlayerActivity.cycleSleep() {
    when {
        stopAfter -> { stopAfter = false; setSleepAt(System.currentTimeMillis() + SLEEP_TIMER) }
        sleepAt > 0 -> setSleepAt(0)
        episodic -> stopAfter = true
        else -> setSleepAt(System.currentTimeMillis() + SLEEP_TIMER)
    }
    intent.putExtra("stopAfter", stopAfter)
}

internal fun PlayerActivity.matchFrameRate(fps: Float) {
    if (fps <= 0f || !Settings.matchFrameRate(this)) return
    val display = window.decorView.display ?: return
    val now = display.mode
    fun fits(m: Display.Mode) = (m.refreshRate / fps).let { r -> r.roundToInt() >= 1 && abs(r - r.roundToInt()) < 0.0005f }
    if (fits(now)) return
    val best = display.supportedModes
        .filter { it.physicalWidth == now.physicalWidth && it.physicalHeight == now.physicalHeight && fits(it) }
        .minByOrNull { it.refreshRate } ?: return
    window.attributes = window.attributes.apply { preferredDisplayModeId = best.modeId }
}

internal fun PlayerActivity.commitPauseCheckpoint() {
    val nextId = nextVideo(onlyAired = false)?.id ?: intent.getStringExtra("nextVideoId")
    val committed = commitStopCheckpoint(
        record = { (if (started) record() else null) ?: item },
        nextVideoId = nextId,
        push = ::push,
    )
    if (!committed) return
    val key = authKey ?: return
    val generation = WatchNext.currentGeneration()
    // Home button leaves the player in the background: update the launcher's row without returning to Vesper.
    background({
        val context = applicationContext
        val locked = Profiles.active(context)?.pin != null
        val items = if (locked) emptyList() else WatchNext.continueItems(Stremio.savedLibrary(key)) { Stremio.library(key) } ?: return@background
        WatchNext.sync(context, key, items, locked, generation)
    }) {}
}

internal fun PlayerActivity.push(snapshot: JSONObject? = item?.let { JSONObject(it.toString()) }) {
    if (isTrailer || !watched || player.isCurrentMediaItemLive || isLiveType(type)) return
    val key = authKey ?: return
    val copy = snapshot ?: return
    ProgressSaves.keep(key, copy, provisionalProgress)
    background({
        val dupes = Library.staleDuplicatesToClear(Stremio.savedLibrary(key).orEmpty(), copy)
        if (dupes.isNotEmpty()) {
            runCatching { Stremio.saveLibrary(key, dupes) }
        }
        syncWatchProgress(key)
    }) { result ->
        result.getOrNull()?.let { failure ->
            android.widget.Toast.makeText(this, failureMessage(R.string.progress_saved_on_tv, failure, source = "Stremio", advice = false),
                android.widget.Toast.LENGTH_LONG).show()
        }
    }
}

internal fun PlayerActivity.showVolumeHud(percent: Int, muted: Boolean) {
    if (!isVolumeHudInit()) return
    volumeHud.update(percent, muted)
    volumeHud.visibility = View.VISIBLE
    main.removeCallbacks(hideVolumeHudTask)
    main.postDelayed(hideVolumeHudTask, VolumeUi.HUD_DURATION_MS)
}
