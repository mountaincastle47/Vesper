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


internal fun PlayerActivity.fetchSegments() {
    if (!episodic || introDbAsked) return
    // A Kitsu or MAL episode id needs the show's videos for its season and number, so it waits for the meta.
    val (imdbId, season, episode) = introDbEpisode(metaId, videoId, meta?.videos) ?: return
    introDbAsked = true
    background({
        val json = JSONObject(Http.get("https://api.introdb.app/segments?imdb_id=$imdbId&season=$season&episode=$episode"))
        fun part(name: String) = json.optJSONObject(name)?.let { seg ->
            val startSec = seg.optDouble("start_sec", -1.0)
            val endSec = seg.optDouble("end_sec", -1.0)
            val confidence = seg.optDouble("confidence", 1.0)
            // Filter out low confidence segments (must be >= 0.8)
            if (confidence < 0.8 || startSec < 0 || endSec <= startSec) null
            else (startSec * 1000).toLong() to (endSec * 1000).toLong()
        }
        Triple(part("intro"), part("recap"), part("outro"))
    }) { r ->
        introDbFinished = true
        val (intro, recap, outro) = r.getOrNull() ?: return@background
        introDbSegments = listOfNotNull(
            recap?.let { IntroSegment("Skip recap", it.first, it.second) },
            intro?.let { IntroSegment("Skip intro", it.first, it.second) }
        )
        introDbOutroAt = outro?.first ?: 0L
        reconcileSegments()
    }
}

internal fun PlayerActivity.reconcileSegments() {
    val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
    val mkvIntros = MkvChapters.findIntroSegments(mkvChapters, duration)
    if (mkvIntros.isNotEmpty()) {
        segments = mkvIntros.map { IntroSegment(it.label, it.startMs, it.endMs) }
        outroAt = introDbOutroAt
    } else {
        // Reject zero-second starts from IntroDB if file has chapters indicating a later start or cold open
        val hasColdOpenChapter = mkvChapters.any { it.startMs in 1L..120_000L }
        segments = introDbSegments.filterNot { seg ->
            seg.startMs == 0L && hasColdOpenChapter
        }
        outroAt = introDbOutroAt
    }
    updateMarkers()
}

internal fun PlayerActivity.updateMarkers() {
    val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: 0L
    markers = TimelineMarkers.merge(mkvChapters, segments, outroAt, duration)
    bar.setMarkers(markers)
    if (shown) updateProgress()
}

internal fun PlayerActivity.checkSegments() {
    main.removeCallbacks(skipTask)
    if (!started || player.isCurrentMediaItemLive) return run { main.postDelayed(skipTask, 500) }
    val position = player.currentPosition
    val isBinge = intent.getBooleanExtra("binge", false)
    val effectiveAutoSkip = Settings.autoSkipIntro(this) || (Settings.autoSkipBinge(this) && isBinge)
    val now = segments.firstOrNull { position >= it.startMs && position < it.endMs - 1_000 && it !in skipped }
    if (now != null && effectiveAutoSkip &&
        (now.label.contains("intro", ignoreCase = true) || now.label.contains("recap", ignoreCase = true)) &&
        now.startMs !in autoSkippedStarts &&
        canSeek()
    ) {
        autoSkippedStarts += now.startMs
        skipped += now
        skip.visibility = View.GONE
        player.seekTo(now.endMs)
        main.postDelayed(skipTask, 500)
        return
    }
    val hasVerifiedIntro = segments.any { it.label.contains("intro", ignoreCase = true) || it.label.contains("recap", ignoreCase = true) }
    if (episodic && !isTrailer && introDbFinished && !autoFallbackDone &&
        player.duration > 180_000L && position in 3_000L..20_000L && canSeek() &&
        Settings.shouldAutoSkipIntro(
            alwaysSkip = Settings.autoSkipIntro(this),
            bingeSkip = Settings.autoSkipBinge(this),
            isBinge = isBinge,
            mode = Settings.autoSkipMode(this),
            hasVerifiedIntro = hasVerifiedIntro,
        ) == "auto"
    ) {
        autoFallbackDone = true
        val maxTarget = (player.duration - 5_000L).coerceAtLeast(0L)
        player.seekTo((position + 85_000L).coerceAtMost(maxTarget))
        main.postDelayed(skipTask, 500)
        return
    }
    val nowElapsed = android.os.SystemClock.elapsedRealtime()
    val anyOverlay = options.visibility == View.VISIBLE || stallPanel.visibility == View.VISIBLE ||
        upNextPanel.visibility == View.VISIBLE || stillPanel.visibility == View.VISIBLE
    if (now == null || shown || anyOverlay) {
        skip.visibility = View.GONE
        skipLastTickMs = 0L
    } else if (skip.tag !== now || skip.visibility != View.VISIBLE) {
        if (skip.tag !== now) {
            skipShownAt = System.currentTimeMillis()
            skipVisibleMs = 0L
        }
        skipLastTickMs = nowElapsed
        skip.tag = now
        // The label names the kind ("Skip recap"); the words come from the viewer's language.
        skip.text = getString(if (now.label.contains("recap", ignoreCase = true)) R.string.skip_recap else R.string.skip_intro) + "   OK"
        skip.visibility = View.VISIBLE
    } else if (player.isPlaying) {
        if (skipLastTickMs > 0L && nowElapsed > skipLastTickMs) {
            skipVisibleMs += (nowElapsed - skipLastTickMs).coerceAtMost(1_000L)
        }
        skipLastTickMs = nowElapsed
    } else {
        // Pause freezes the countdown
        skipLastTickMs = nowElapsed
    }
    if (now != null && skip.tag === now && skipVisibleMs >= SKIP_SHOWN) {
        skipped += now
        skip.visibility = View.GONE
        skipVisibleMs = 0L
        skipLastTickMs = 0L
    }
    if (episodic && !isTrailer && !outroAutoSkipped && !stopAfter && !upNextDismissed &&
        player.duration > 180_000L
    ) {
        val nextEp = nextVideo()
        val hasVerifiedOutro = outroAt > 60_000L
        val decision = Settings.shouldAutoSkipOutro(
            alwaysSkip = Settings.autoSkipOutro(this),
            bingeSkip = Settings.autoSkipOutroBinge(this),
            isBinge = isBinge,
            mode = Settings.autoSkipOutroMode(this),
            hasVerifiedOutro = hasVerifiedOutro,
            hasNextEpisode = nextEp != null,
        )
        if ((decision == "verified" && position >= outroAt) ||
            (decision == "auto" && introDbFinished && player.duration - position <= Settings.autoOutroWindowMs(player.duration))
        ) {
            outroAutoSkipped = true
            if (askStillWatching(quiet + 1)) showStillWatching(nextEp)
            else playNext(quiet + 1)
            return
        }
    }
    if (outroAt > 0 && position >= outroAt && player.duration - position < 60_000 &&
        !upNextDismissed && !upNextAutoHidden && upNextPanel.visibility != View.VISIBLE && player.duration > 0) showUpNext()
    main.postDelayed(skipTask, 500)
}

internal fun PlayerActivity.pillBackground(snapMode: Boolean) = GradientDrawable().apply {
    cornerRadius = dp(12).toFloat()
    if (snapMode) {
        setColor(0xE60E0C0A.toInt())
        setStroke(dp(1), Screen.TUNGSTEN_RIM)
    } else {
        setColor(0xCC0E0C0A.toInt())
    }
}

internal fun PlayerActivity.setChapterSnapMode(enabled: Boolean) {
    if (chapterSnapMode == enabled) return
    chapterSnapMode = enabled
    chapterPill.background = pillBackground(enabled)
    chapterPill.setTextColor(if (enabled) Screen.TUNGSTEN else Screen.TEXT_2)
    bar.invalidate()
    if (shown) updateProgress()
}

internal fun PlayerActivity.buildControls(): FrameLayout {
    val name = intent.getStringExtra("name").orEmpty()
    playerLogo = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_START; visibility = View.GONE }
    topName = text(name, SERIF_TITLE, serif = true).onArt().apply {
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }
    val logoUrl = intent.getStringExtra("logo") ?: Images.logoFor(metaId)
    Images.load(logoUrl, playerLogo, dp(300), urgent = true, failed = {
        playerLogo.visibility = View.GONE
        topName.visibility = View.VISIBLE
    }) {
        playerLogo.visibility = View.VISIBLE
        topName.visibility = View.GONE
    }
    pauseTitle = text(intent.getStringExtra("episode")?.substringAfter("  \u00B7  ", "")?.takeIf { it.isNotBlank() }
        ?: name, SERIF_HERO, serif = true).onArt().apply {
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }
    subtitle = text(if (isTrailer) getString(R.string.action_trailer) else intent.getStringExtra("episode")?.substringBefore("  \u00B7  ").orEmpty(), SMALL, color = TEXT_2).onArt()
    pauseFacts = text(if (sources.isEmpty() && !isTrailer) getString(R.string.finding_sources) else "", SMALL, color = TEXT_2).onArt()
    pauseBadges = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    val pauseMetaRow = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(pauseFacts, wrap().apply { marginEnd = dp(10) })
        addView(pauseBadges, wrap())
    }
    pauseInfo = column(Gravity.START).apply {
        if (isTrailer) addView(caps(R.string.action_trailer, TUNGSTEN).onArt())
        addView(pauseTitle, LinearLayout.LayoutParams(dp(640), -2).apply { if (isTrailer) topMargin = dp(6) })
        addView(pauseMetaRow, LinearLayout.LayoutParams(-2, -2).apply { topMargin = dp(6) })
    }
    refreshBadges()

    trackStatus = text("", SMALL, color = TEXT_2).onArt().apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
    chapterPill = text("", SMALL, color = TEXT_2).onArt().apply {
        setPadding(dp(10), dp(3), dp(10), dp(3))
        background = pillBackground(false)
        visibility = View.INVISIBLE
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    elapsed = text("", SMALL).onArt()
    length = text("", SMALL).onArt()
    bar = SeekBar(this).apply {
        id = View.generateViewId()
        isFocusable = true
        contentDescription = getString(R.string.player_seek)
        setOnFocusChangeListener { _, focused ->
            if (!focused) setChapterSnapMode(false)
            invalidate()
        }
        setOnClickListener {
            if (chapterSnapMode) {
                if (scrubTo >= 0) { player.seekTo(scrubTo); scrubTo = -1 }
                setChapterSnapMode(false)
            } else {
                if (player.playWhenReady) player.pause() else player.play()
            }
        }
        setOnKeyListener { _, code, event ->
            val current = if (scrubTo >= 0) scrubTo else player.currentPosition
            if (chapterSnapMode) {
                if (event.action != KeyEvent.ACTION_DOWN) return@setOnKeyListener false
                when (code) {
                    KeyEvent.KEYCODE_DPAD_RIGHT -> {
                        val next = TimelineMarkers.findNext(markers, current)
                        if (next != null) {
                            scrubTo = next.timeMs
                            updateProgress()
                            main.removeCallbacks(seekTask)
                            main.postDelayed(seekTask, SEEK_SETTLE)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_LEFT -> {
                        val prev = TimelineMarkers.findPrev(markers, current)
                        if (prev != null) {
                            scrubTo = prev.timeMs
                            updateProgress()
                            main.removeCallbacks(seekTask)
                            main.postDelayed(seekTask, SEEK_SETTLE)
                        }
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        setChapterSnapMode(false)
                        true
                    }
                    KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                        if (scrubTo >= 0) { player.seekTo(scrubTo); scrubTo = -1 }
                        setChapterSnapMode(false)
                        true
                    }
                    else -> false
                }
            } else {
                val by = when (code) {
                    KeyEvent.KEYCODE_DPAD_LEFT -> -1
                    KeyEvent.KEYCODE_DPAD_RIGHT -> 1
                    KeyEvent.KEYCODE_DPAD_UP -> {
                        if (event.action == KeyEvent.ACTION_DOWN && markers.size > 1) {
                            setChapterSnapMode(true)
                            return@setOnKeyListener true
                        }
                        return@setOnKeyListener false
                    }
                    KeyEvent.KEYCODE_DPAD_DOWN -> {
                        if (scrubTo >= 0) {
                            scrubTo = -1
                            updateProgress()
                        }
                        return@setOnKeyListener false
                    }
                    else -> return@setOnKeyListener false
                }
                if (event.action == KeyEvent.ACTION_DOWN)
                    scrub(by * when { event.repeatCount < 10 -> SKIP; event.repeatCount < 30 -> 30_000L; else -> 60_000L })
                true
            }
        }
    }

    audioButton = button(getString(R.string.player_audio_subtitles), R.drawable.ic_subtitles) { openOptions() }
    val nextSubButton = button(getString(R.string.player_next_sub), R.drawable.ic_language) { cycleSameLangSubtitle() }
    val streamButton = button(getString(R.string.player_change_stream), R.drawable.ic_layers) { changeStream() }
    // Shows the speed itself rather than an icon; OK opens the list of speeds above it.
    speedButton = button(getString(R.string.player_speed), 0) { openSpeedMenu() }.apply {
        text = speedLabel(speed)
        textSize = SMALL
        typeface = text("", SMALL, bold = true).typeface // Screen.fonts is private
        setTextColor(if (speed != 1f) TUNGSTEN else TEXT)
        maxLines = 1
        includeFontPadding = false
        setPadding(dp(2), 0, dp(2), 0)
        if (android.os.Build.VERSION.SDK_INT >= 26) {
            setAutoSizeTextTypeUniformWithConfiguration(9, 13, 1, android.util.TypedValue.COMPLEX_UNIT_SP)
        }
    }
    playPause = button(getString(R.string.player_pause), R.drawable.ic_pause, primary = true) {
        if (player.playWhenReady) player.pause() else player.play()
    }
    val nextButton = button(getString(R.string.player_next_episode), R.drawable.ic_next_episode) { playNext() }
    val infoButton = button(getString(R.string.player_info), R.drawable.ic_info) {
        startActivity(Intent(this, DetailsActivity::class.java)
            .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra("type", type).putExtra("id", metaId).putExtra("libraryId", libraryId)
            .putExtra("videoId", videoId)
            .putExtra("name", intent.getStringExtra("name"))
            .putExtra("poster", intent.getStringExtra("poster"))
            .putExtra("background", intent.getStringExtra("background")))
        finish()
    }
    nextCell = buttonCell(nextButton).apply { visibility = View.GONE }
    speedCell = buttonCell(speedButton)
    val buttons = LinearLayout(this).apply {
        clipChildren = false // a focused button's label is wider than its cell
        clipToPadding = false
        gravity = Gravity.CENTER_HORIZONTAL or Gravity.TOP
        if (!isTrailer) {
            addView(LinearLayout(context).apply {
                clipChildren = false; clipToPadding = false
                gravity = Gravity.END or Gravity.TOP
                addView(buttonCell(streamButton))
                addView(buttonCell(audioButton))
                addView(buttonCell(nextSubButton))
                addView(View(context).apply { setBackgroundColor(GLASS_EDGE) },
                    LinearLayout.LayoutParams(dp(1), dp(22)).apply { topMargin = dp(14); marginEnd = dp(10) })
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
        addView(buttonCell(playPause, true))
        if (!isTrailer) {
            addView(LinearLayout(context).apply {
                clipChildren = false; clipToPadding = false
                gravity = Gravity.START or Gravity.TOP
                addView(View(context).apply { setBackgroundColor(GLASS_EDGE) },
                    LinearLayout.LayoutParams(dp(1), dp(22)).apply { topMargin = dp(14); marginStart = dp(10) })
                addView(speedCell)
                addView(nextCell)
                addView(buttonCell(infoButton))
            }, LinearLayout.LayoutParams(0, -2, 1f))
        }
    }
    for (button in listOfNotNull(streamButton, audioButton, nextSubButton, speedButton, playPause, nextButton, infoButton))
        button.nextFocusUpId = bar.id
    playPause.id = View.generateViewId()
    bar.nextFocusDownId = playPause.id
    updateSpeedAvailability()
    return FrameLayout(this).apply {
        visibility = View.GONE
        alpha = 0f
        addView(View(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(0x990E0C0A.toInt(), 0x000E0C0A))
        }, FrameLayout.LayoutParams(-1, dp(120), Gravity.TOP))
        addView(View(context).apply {
            background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
                intArrayOf(0xBF0E0C0A.toInt(), 0x590E0C0A, 0x000E0C0A))
        }, FrameLayout.LayoutParams(-1, dp(220), Gravity.BOTTOM))
        addView(playerLogo, FrameLayout.LayoutParams(dp(150), dp(50)).apply {
            leftMargin = dp(PAD); topMargin = dp(26)
        })
        addView(topName, FrameLayout.LayoutParams(dp(250), -2).apply {
            leftMargin = dp(PAD); topMargin = dp(31)
        })
        addView(TextClock(this@buildControls).apply {
            format12Hour = "h:mm a"; format24Hour = "HH:mm"
            textSize = SMALL; setTextColor(TEXT_2); typeface = text("", SMALL).typeface
        }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
            topMargin = dp(34); rightMargin = dp(PAD)
        })
        addView(pauseInfo, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(PAD); bottomMargin = dp(168)
        })
        addView(chapterPill, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(PAD); bottomMargin = dp(137)
        })
        addView(bar, FrameLayout.LayoutParams(-1, dp(24), Gravity.BOTTOM).apply {
            leftMargin = dp(PAD); rightMargin = dp(PAD); bottomMargin = dp(111)
        })
        addView(elapsed, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(PAD); bottomMargin = dp(91)
        })
        addView(length, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
            rightMargin = dp(PAD); bottomMargin = dp(91)
        })
        addView(buttons, FrameLayout.LayoutParams(-1, dp(76), Gravity.BOTTOM).apply {
            bottomMargin = dp(11)
        })
    }
}

internal fun PlayerActivity.refreshBadges(tracks: Tracks = player.currentTracks) {
    updateSpeedAvailability()
    if (!isPauseBadgesInit()) return
    if (isTrailer) {
        pauseBadges.visibility = View.GONE
        return
    }
    val audio = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_AUDIO && it.isSelected }?.getTrackFormat(0)
    val textGroup = tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSelected }
    val subLang = if (textGroup == null || C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes) null
    else (if (isAddonSub(textGroup)) chosenSub?.lang else textGroup.getTrackFormat(0).language)
        ?.let(Languages::code)?.let(Languages::name) ?: getString(R.string.state_on)
    val videoHeight = player.videoFormat?.height?.takeIf { it > 0 }
        ?: tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }?.getTrackFormat(0)?.height ?: 0
    val videoWidth = player.videoFormat?.width?.takeIf { it > 0 }
        ?: tracks.groups.firstOrNull { it.type == C.TRACK_TYPE_VIDEO && it.isSelected }?.getTrackFormat(0)?.width ?: 0
    val badges = playerBadges(
        stream = currentSource?.stream,
        videoHeight = videoHeight,
        videoWidth = videoWidth,
        audioLanguage = audio?.language,
        audioMime = audio?.sampleMimeType,
        audioLabel = audio?.label,
        audioChannels = audio?.channelCount?.takeIf { it > 0 } ?: 0,
        subtitleLanguage = subLang,
    )
    if (badges == shownBadges && pauseBadges.childCount > 0) return
    shownBadges = badges
    pauseBadges.removeAllViews()
    pauseBadges.visibility = if (badges.isEmpty()) View.GONE else View.VISIBLE
    badges.forEachIndexed { index, badge ->
        pauseBadges.addView(badgeView(badge), LinearLayout.LayoutParams(-2, dp(20)).apply {
            if (index > 0) marginStart = dp(6)
        })
    }
}

internal fun PlayerActivity.badgeView(b: PlayerBadge): View {
    val rim = if (b.accent) 0x80F3D9B1.toInt() else 0x66FFF0DC
    val frame = GradientDrawable().apply {
        setColor(0xEB0E0C0A.toInt())
        cornerRadius = dp(4).toFloat()
        setStroke(dp(1), rim)
    }
    return when (b.brand) {
        BadgeBrand.DOLBY -> LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = frame
            setPadding(dp(6), 0, dp(6), 0)
            addView(dolbyIcon(if (b.accent) TUNGSTEN else TEXT), LinearLayout.LayoutParams(dp(13), dp(9)).apply { marginEnd = dp(5) })
            addView(text("DOLBY ${b.label}", 9.5f, bold = true, color = if (b.accent) TUNGSTEN else TEXT).apply {
                includeFontPadding = false
                letterSpacing = 0.06f
            }, wrap())
        }
        BadgeBrand.DTS -> LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = frame
            setPadding(dp(6), 0, dp(6), 0)
            addView(dtsIcon(if (b.accent) TUNGSTEN else TEXT), LinearLayout.LayoutParams(dp(9), dp(9)).apply { marginEnd = dp(4) })
            val suffix = when (b.label) { "HD" -> "-HD"; "X" -> ":X"; else -> "" }
            addView(text("DTS$suffix", 9.5f, bold = true, color = if (b.accent) TUNGSTEN else TEXT).apply {
                includeFontPadding = false
                letterSpacing = 0.06f
            }, wrap())
        }
        BadgeBrand.SUBTITLES -> LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            background = frame
            setPadding(dp(5), 0, dp(6), 0)
            addView(ImageView(context).apply {
                setImageDrawable(getDrawable(R.drawable.ic_subtitles)?.mutate()?.apply { setTint(TEXT_2) })
            }, LinearLayout.LayoutParams(dp(12), dp(12)).apply { marginEnd = dp(4) })
            addView(text(b.label, 9.5f, bold = true, color = TEXT_2).apply {
                includeFontPadding = false
                letterSpacing = 0.05f
            }, wrap())
        }
        BadgeBrand.DEBRID -> if (b.label == "TB") {
            FrameLayout(this).apply {
                background = frame
                setPadding(dp(5), 0, dp(5), 0)
                addView(torboxIcon(TUNGSTEN), FrameLayout.LayoutParams(dp(12), dp(12), Gravity.CENTER))
            }
        } else {
            text(b.code ?: b.label, 9.5f, bold = true, color = TUNGSTEN).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
                letterSpacing = 0.04f
                background = frame
                setPadding(dp(6), 0, dp(6), 0)
            }
        }
        BadgeBrand.NONE -> text(b.label, 9.5f, bold = true, color = if (b.accent) TUNGSTEN else TEXT_2).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            letterSpacing = 0.05f
            background = frame
            setPadding(dp(6), 0, dp(6), 0)
        }
    }
}

internal fun PlayerActivity.torboxIcon(color: Int) = object : View(this) {
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        style = Paint.Style.STROKE
        strokeWidth = resources.displayMetrics.density * 1.25f
        strokeJoin = Paint.Join.ROUND
        strokeCap = Paint.Cap.ROUND
    }
    private val path = android.graphics.Path()
    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val topY = h * 0.08f
        val midY = h * 0.32f
        val botMidY = h * 0.68f
        val botY = h * 0.92f
        val leftX = w * 0.10f
        val rightX = w * 0.90f
        path.reset()
        // Outer hexagon of the cube
        path.moveTo(cx, topY)
        path.lineTo(rightX, midY)
        path.lineTo(rightX, botMidY)
        path.lineTo(cx, botY)
        path.lineTo(leftX, botMidY)
        path.lineTo(leftX, midY)
        path.close()
        // Inner Y edges of the cube
        path.moveTo(leftX, midY)
        path.lineTo(cx, h * 0.52f)
        path.lineTo(rightX, midY)
        path.moveTo(cx, h * 0.52f)
        path.lineTo(cx, botY)
        canvas.drawPath(path, stroke)
    }
}

internal fun PlayerActivity.dolbyIcon(color: Int) = object : View(this) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    private val path = android.graphics.Path()
    private val rect = android.graphics.RectF()
    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val r = h / 2f
        path.reset()
        rect.set(0f, 0f, w * 0.44f, h)
        path.addRoundRect(rect, floatArrayOf(0f, 0f, r, r, r, r, 0f, 0f), android.graphics.Path.Direction.CW)
        rect.set(w * 0.56f, 0f, w, h)
        path.addRoundRect(rect, floatArrayOf(r, r, 0f, 0f, 0f, 0f, r, r), android.graphics.Path.Direction.CW)
        canvas.drawPath(path, paint)
    }
}

internal fun PlayerActivity.dtsIcon(color: Int) = object : View(this) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val h = height.toFloat()
        val barW = w * 0.22f
        val r = barW / 2f
        canvas.drawRoundRect(0f, h * 0.30f, barW, h * 0.70f, r, r, paint)
        canvas.drawRoundRect(w * 0.39f, h * 0.14f, w * 0.39f + barW, h * 0.86f, r, r, paint)
        canvas.drawRoundRect(w - barW, 0f, w, h, r, r, paint)
    }
}

internal fun PlayerActivity.centred(res: Int, size: Int, tint: Int) = getDrawable(res)?.mutate()?.let { d ->
    d.setTint(tint)
    android.graphics.drawable.LayerDrawable(arrayOf(d)).apply {
        setLayerSize(0, dp(size), dp(size)); setLayerGravity(0, Gravity.CENTER)
    }
}

internal fun PlayerActivity.button(label: String, res: Int, primary: Boolean = false, onClick: () -> Unit): TextView {
    val words = text(label, SMALL, color = TEXT_2).onArt().apply {
        gravity = Gravity.CENTER; visibility = View.INVISIBLE
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }
    val radius = if (primary) 25 else 20
    val control = text("", BODY).apply {
        gravity = Gravity.CENTER
        contentDescription = label
        isFocusable = true
        if (res != 0) foreground = centred(res, if (primary) 25 else 20, if (primary) BASE else TEXT)
        if (primary) {
            fun face(focused: Boolean) = GradientDrawable().apply {
                setColor(TEXT); cornerRadius = dp(radius).toFloat()
            }
            background = face(false)
            setOnFocusChangeListener { view, focused ->
                view.background = face(focused)
                view.grow(focused).start()
                words.visibility = if (focused) View.VISIBLE else View.INVISIBLE
            }
        } else {
            fun face(focused: Boolean) = android.graphics.drawable.LayerDrawable(arrayOf(
                rounded(VIDEO_CONTROL_BASE, radius), glass(radius, focused)))
            background = face(false)
            setOnFocusChangeListener { view, focused ->
                view.background = face(focused)
                words.visibility = if (focused) View.VISIBLE else View.INVISIBLE
            }
        }
        setOnClickListener { onClick() }
    }
    buttonLabels[control] = words
    return control
}

internal fun PlayerActivity.buttonCell(control: TextView, primary: Boolean = false) = FrameLayout(this).apply {
    clipChildren = false
    clipToPadding = false
    addView(control, FrameLayout.LayoutParams(dp(if (primary) 50 else 40), dp(if (primary) 50 else 40),
        Gravity.TOP or Gravity.CENTER_HORIZONTAL))
    addView(buttonLabels.getValue(control), FrameLayout.LayoutParams(dp(160), dp(18),
        Gravity.TOP or Gravity.CENTER_HORIZONTAL).apply { topMargin = dp(if (primary) 53 else 48) })
    layoutParams = LinearLayout.LayoutParams(dp(if (primary) 70 else 62), dp(76))
}

internal fun PlayerActivity.showControls(focus: View? = playPause) {
    main.removeCallbacks(hideTask)
    if (!shown) {
        shown = true
        val userPad = Settings.subtitlePosition(this) / 100f
        val liftedPad = maxOf(userPad, 0.28f)
        view.subtitleView?.setBottomPaddingFraction(liftedPad) // keep captions above the seek bar and buttons
        if (isExternalSubViewInit()) externalSubView.setBottomPaddingFraction(liftedPad)
        controls.visibility = View.VISIBLE
        controls.enter(FOCUS_MS).alpha(1f).start()
        updateProgress()
        (focus ?: playPause).requestFocus()
    } else focus?.requestFocus()
    if (player.playWhenReady) main.postDelayed(hideTask, HIDE)
}

internal fun PlayerActivity.hideControls(force: Boolean = false) {
    if (!force && !player.playWhenReady) return
    setChapterSnapMode(false)
    chapterPill.visibility = View.INVISIBLE
    shown = false
    main.removeCallbacks(hideTask)
    main.removeCallbacks(progressTask)
    controls.exit(ENTER_MS).alpha(0f).withEndAction {
        if (!shown) {
            controls.visibility = View.GONE
            val userPad = Settings.subtitlePosition(this) / 100f
            view.subtitleView?.setBottomPaddingFraction(userPad)
            if (isExternalSubViewInit()) externalSubView.setBottomPaddingFraction(userPad)
        }
    }.start()
}

internal fun PlayerActivity.updateProgress() {
    main.removeCallbacks(progressTask)
    if (!shown && options.visibility != View.VISIBLE) return
    val live = player.isCurrentMediaItemLive
    val duration = player.duration.takeIf { it != C.TIME_UNSET } ?: 0L
    val position = if (scrubTo >= 0) scrubTo else player.currentPosition
    if (shown) {
        if (!bar.isIndeterminate) {
            bar.set(position, player.bufferedPosition, if (live) 0L else duration)
            elapsed.text = if (live) getString(R.string.player_live) else clock(position)
            length.text = if (live || duration <= 0) "" else "\u2212${clock((duration - position).coerceAtLeast(0))}"
        }
        val active = if (markers.size > 1) TimelineMarkers.findCurrent(markers, position) else null
        if ((bar.isFocused || scrubTo >= 0 || chapterSnapMode) && active != null && !live) {
            chapterPill.text = when {
                chapterSnapMode -> "\u2039  ${active.title}  \u203A"
                bar.isFocused && scrubTo < 0 -> getString(R.string.player_chapters, active.title)
                else -> active.title
            }
            chapterPill.visibility = View.VISIBLE
            val knob = dp(if (bar.isFocused) 9 else 6).toFloat()
            val barWidth = bar.width.takeIf { it > 0 } ?: (controls.width - 2 * dp(PAD))
            val knobX = knob + (barWidth - 2 * knob) * (if (duration > 0) position.coerceIn(0, duration) / duration.toFloat() else 0f)
            chapterPill.post {
                val pillWidth = chapterPill.width
                val targetX = (knobX - pillWidth / 2f).coerceIn(0f, (barWidth - pillWidth).toFloat().coerceAtLeast(0f))
                chapterPill.translationX = targetX
            }
        } else {
            chapterPill.visibility = View.INVISIBLE
        }
    }
    if (options.visibility == View.VISIBLE) {
        optionsBar.set(position, player.bufferedPosition, if (live) 0L else duration)
        optionsElapsed.text = if (live) getString(R.string.player_live) else clock(position)
        optionsLeft.text = if (live || duration <= 0) "" else "\u2212${clock((duration - position).coerceAtLeast(0))}"
    }
    val remaining = (duration - position).coerceAtLeast(0)
    val end = if (duration > 0) android.text.format.DateFormat.getTimeFormat(this).format(Date(System.currentTimeMillis() + (remaining / player.playbackParameters.speed).toLong())) else null
    if (started) {
        pauseFacts.text = playerPauseFacts(subtitle.text.toString(), end, isTrailer, live, getString(R.string.player_ends_at))
        pauseFacts.visibility = if (pauseFacts.text.isEmpty()) View.GONE else View.VISIBLE
    }
    main.postDelayed(progressTask, 500)
}

internal fun PlayerActivity.clock(ms: Long): String {
    val s = ms / 1000
    return if (s >= 3600) "%d:%02d:%02d".format(s / 3600, s / 60 % 60, s % 60) else "%d:%02d".format(s / 60, s % 60)
}

internal fun PlayerActivity.scrub(by: Long) {
    val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 } ?: return
    if (player.isCurrentMediaItemLive || !canSeek()) return
    scrubTo = ((if (scrubTo >= 0) scrubTo else player.currentPosition) + by).coerceIn(0, maxOf(0, duration - 1_000))
    updateProgress()
    main.removeCallbacks(seekTask)
    main.postDelayed(seekTask, SEEK_SETTLE)
}

internal fun PlayerActivity.canSeek(): Boolean {
    if (player.isCurrentMediaItemSeekable) return true
    if (!toldUnseekable) {
        toldUnseekable = true
        android.widget.Toast.makeText(this, getString(R.string.player_cannot_seek), android.widget.Toast.LENGTH_LONG).show()
    }
    return false
}

internal fun PlayerActivity.changeStream() {
    if (options.visibility == View.VISIBLE) {
        options.visibility = View.GONE
        options.removeAllViews()
    }
    liveAutoSyncer.clear()
    speechVadProcessor.enabled = false
    playAfterSources = player.playWhenReady
    player.pause()
    startActivityForResult(Intent(this, StreamsActivity::class.java).putExtras(intent).apply {
        removeExtra("picked"); removeExtra("maxHeight")
        putExtra("pick", true); putExtra("fromPlayer", true)
        if (!player.isCurrentMediaItemLive) putExtra("resumeAt", position())
    }, SOURCES_REQUEST)
}

internal fun PlayerActivity.sourcesClosed(resultCode: Int, data: Intent?) {
    val picked = data?.getStringExtra("sources")?.takeIf { resultCode == RESULT_OK }
    if (picked == null) {
        // The list is see-through (Vesper.Over), so this screen was only paused and its picture is still there.
        if (playAfterSources) player.play()
        return
    }
    resolvingStreams?.cancel()
    resolvingStreams = null
    failureWhileFindingSources = null
    sources = JSONArray(picked).objects().map { PlaybackSource(Stream.read(it)) }
    at = 0
    resetSourceState()
    intent.putExtra("picked", true) // as before: if it fails, say so and offer the list again
    dismissStall()
    load(if (player.isCurrentMediaItemLive) 0L else position())
}
