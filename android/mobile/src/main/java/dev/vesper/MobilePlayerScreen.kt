@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package dev.vesper

import dev.vesper.mobile.R

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Color as AndroidColor
import android.media.AudioManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.AspectRatio
import androidx.compose.material.icons.rounded.Brightness6
import androidx.compose.material.icons.rounded.BrightnessAuto
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import dev.vesper.ui.VesperColors
import dev.vesper.ui.VesperTheme
import dev.vesper.ui.formatDurationMs
import dev.vesper.ui.initVesperNetworkAndCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs


@Composable
internal fun PlayerActivity.PlayerScreen() {
    val context = LocalContext.current
    val audioManager = remember { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val maxVolume = remember { audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1) }

    var showControls by remember { mutableStateOf(true) }
    var locked by remember { mutableStateOf(false) }
    var showTracksSheet by remember { mutableStateOf(false) }
    var seekFeedback by remember { mutableStateOf<String?>(null) }
    var gestureHud by remember { mutableStateOf<Pair<Boolean, Float>?>(null) } // true=brightness, false=volume
    var boxWidth by remember { mutableIntStateOf(1) }
    var boxHeight by remember { mutableIntStateOf(1) }
    val density = androidx.compose.ui.platform.LocalDensity.current
    val edgeDeadZone = remember(density) { with(density) { 44.dp.toPx() } }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPosition by remember { mutableLongStateOf(0L) }
    var showRemainingTime by remember { mutableStateOf(false) }
    var swipeSeekTargetMs by remember { mutableStateOf<Long?>(null) }

    androidx.activity.compose.BackHandler {
        when {
            showTracksSheet -> showTracksSheet = false
            locked -> showControls = true
            else -> finish()
        }
    }

    LaunchedEffect(isBufferingState, initialReadyHandled, playWhenReadyState, sourceIndex) {
        if (isBufferingState && initialReadyHandled && playWhenReadyState && sourceIndex + 1 < sourcesQueue.size) {
            delay(12_000L)
            if (isBufferingState && playWhenReadyState && sourceIndex + 1 < sourcesQueue.size) {
                val resumeAt = maxOf(player.currentPosition.coerceAtLeast(0L), resumePositionMs)
                sourceIndex++
                openCurrentSource(resumeAt)
            }
        }
    }
    var playbackSpeed by remember {
        val saved = Settings.titleChoice(context, metaId)?.speed ?: 1f
        mutableFloatStateOf(if (saved > 0.1f && saved <= 4f) saved else 1f)
    }
    LaunchedEffect(Unit) {
        if (isPlayerInit() && abs(playbackSpeed - 1f) > 0.01f) {
            player.setPlaybackSpeed(playbackSpeed)
        }
    }
    var clearDialogue by remember { mutableStateOf(Settings.clearDialogue(context)) }
    var subPositionPct by remember { mutableIntStateOf(Settings.subtitlePosition(context)) }
    val autoSkippedMarkers = remember(videoId) { mutableStateListOf<Long>() }
    var autoFallbackDone by remember(videoId) { mutableStateOf(false) }
    var outroAutoSkipped by remember(videoId) { mutableStateOf(false) }

    val sourcePickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        if (res.resultCode == Activity.RESULT_OK) {
            val raw = res.data?.getStringExtra("sources") ?: return@rememberLauncherForActivityResult
            val parsed = runCatching { JSONArray(raw).objects().mapNotNull { Stream.from(it, supportsTorrentPlayback) } }.getOrDefault(emptyList())
            if (parsed.isNotEmpty()) {
                sourcesQueue.clear()
                sourcesQueue.addAll(parsed.map { PlaybackSource(it) })
                sourceIndex = 0
                openCurrentSource(maxOf(player.currentPosition.coerceAtLeast(0L), resumePositionMs))
            }
        }
    }

    // Poll position while playing (150ms when live external subtitle overlay is active, 500ms otherwise)
    LaunchedEffect(isPlayingState, isScrubbing, externalSubActiveState) {
        while (true) {
            if (!isScrubbing && isPlayerInit()) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                lastKnownPosMs = pos
                positionState = pos
                val dur = player.duration
                if (dur > 0) durationState = dur
                if (externalSubActiveState) {
                    val lines = liveAutoSyncer.activeLinesAt(pos)
                    if (lines != externalSubLinesState) {
                        externalSubLinesState = lines
                    }
                    if (!liveAutoSyncer.embeddedLocked && liveAutoSyncer.observedCueCount == 0 && currentAnchorId != null) {
                        val joined = lines.joinToString("\n").trim()
                        if (joined.isNotEmpty() && joined != lastExtShownText) {
                            lastExtShownText = joined
                            extShownSinceAnchor++
                        }
                        if (extShownSinceAnchor >= 2 || (System.currentTimeMillis() - anchorAttachedAtMs) >= 6_000L) {
                            currentAnchorId?.let { triedAnchorIds.add(it) }
                            currentAnchorId = null
                            configureAutoSyncAnchor(player.currentTracks)
                        }
                    }
                }
            }
            delay(if (externalSubActiveState) 150 else 500)
        }
    }

    // Auto-hide controls
    LaunchedEffect(showControls, isPlayingState, locked, showTracksSheet) {
        if (showControls && isPlayingState && !locked && !showTracksSheet) {
            delay(4000)
            showControls = false
        }
    }

    // Clear transient feedback
    LaunchedEffect(seekFeedback) {
        if (seekFeedback != null) {
            delay(700)
            seekFeedback = null
        }
    }
    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(VolumeUi.HUD_DURATION_MS)
            gestureHud = null
        }
    }

    LaunchedEffect(hardwareVolumeTick) {
        val lvl = hardwareVolumeLevel
        if (hardwareVolumeTick > 0 && lvl != null) {
            gestureHud = false to if (hardwareVolumeMuted) 0f else lvl
        }
    }

    val activeMarker = remember(positionState, timelineMarkersState) {
        timelineMarkersState.firstOrNull { m ->
            val end = m.endMs ?: return@firstOrNull false
            when (m.type) {
                MarkerType.INTRO, MarkerType.RECAP -> positionState in m.timeMs until (end - 1_500L)
                MarkerType.CREDITS -> positionState in m.timeMs..end
                MarkerType.CHAPTER -> false
            }
        }
    }

    val dismissedMarkerStarts = remember(videoId, manualSeekNonce) { mutableStateListOf<Long>() }
    val isPlayingNow by androidx.compose.runtime.rememberUpdatedState(isPlayingState)

    LaunchedEffect(activeMarker?.timeMs, videoId, manualSeekNonce) {
        val m = activeMarker ?: return@LaunchedEffect
        if (m.timeMs in dismissedMarkerStarts) return@LaunchedEffect
        var elapsedMs = 0L
        var lastTickMs = android.os.SystemClock.elapsedRealtime()
        while (elapsedMs < TimelineMarkers.SKIP_PROMPT_DURATION_MS) {
            delay(200)
            val nowTickMs = android.os.SystemClock.elapsedRealtime()
            if (isPlayingNow && nowTickMs > lastTickMs) {
                elapsedMs += (nowTickMs - lastTickMs).coerceAtMost(1_000L)
            }
            lastTickMs = nowTickMs
            if (m.timeMs in dismissedMarkerStarts) return@LaunchedEffect
        }
        if (m.timeMs !in dismissedMarkerStarts) {
            dismissedMarkerStarts.add(m.timeMs)
        }
    }

    LaunchedEffect(activeMarker?.timeMs, isPlayingState) {
        val m = activeMarker ?: return@LaunchedEffect
        val end = m.endMs ?: return@LaunchedEffect
        val effectiveAutoSkip = Settings.autoSkipIntro(context) || (Settings.autoSkipBinge(context) && isBingeEpisode)
        if (effectiveAutoSkip &&
            (m.type == MarkerType.INTRO || m.type == MarkerType.RECAP) &&
            m.timeMs !in autoSkippedMarkers
        ) {
            autoSkippedMarkers.add(m.timeMs)
            player.seekTo(end)
            positionState = end
            seekFeedback = "Skipped ${m.title}"
        }
    }

    LaunchedEffect(introDbResolved, positionState, durationState, isPlayingState) {
        if (type == "series" && !isTrailer && introDbResolved && !autoFallbackDone &&
            durationState > 180_000L && positionState in 3_000L..20_000L
        ) {
            val hasVerified = timelineMarkersState.any { it.type == MarkerType.INTRO || it.type == MarkerType.RECAP }
            val decision = Settings.shouldAutoSkipIntro(
                alwaysSkip = Settings.autoSkipIntro(context),
                bingeSkip = Settings.autoSkipBinge(context),
                isBinge = isBingeEpisode,
                mode = Settings.autoSkipMode(context),
                hasVerifiedIntro = hasVerified,
            )
            if (decision == "auto") {
                autoFallbackDone = true
                val maxTarget = (durationState - 5_000L).coerceAtLeast(0L)
                val target = (positionState + 85_000L).coerceAtMost(maxTarget)
                player.seekTo(target)
                positionState = target
                seekFeedback = "Auto-skipped intro"
            }
        }
    }

    LaunchedEffect(introDbResolved, positionState, durationState, timelineMarkersState, isPlayingState) {
        if (type == "series" && !isTrailer && !outroAutoSkipped && durationState > 180_000L) {
            val nextEp = nextEpisode() ?: return@LaunchedEffect
            val credits = timelineMarkersState.firstOrNull { it.type == MarkerType.CREDITS && it.timeMs > 60_000L }
            val decision = Settings.shouldAutoSkipOutro(
                alwaysSkip = Settings.autoSkipOutro(context),
                bingeSkip = Settings.autoSkipOutroBinge(context),
                isBinge = isBingeEpisode,
                mode = Settings.autoSkipOutroMode(context),
                hasVerifiedOutro = credits != null,
                hasNextEpisode = true,
            )
            if ((decision == "verified" && credits != null && positionState >= credits.timeMs) ||
                (decision == "auto" && introDbResolved && durationState - positionState <= Settings.autoOutroWindowMs(durationState))
            ) {
                outroAutoSkipped = true
                saveProgress(ended = true)
                playEpisode(nextEp, binge = true)
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onSizeChanged {
                boxWidth = it.width.coerceAtLeast(1)
                boxHeight = it.height.coerceAtLeast(1)
            }
            .pointerInput(locked, inPipModeState) {
                if (inPipModeState) return@pointerInput
                detectTapGestures(
                    onTap = { showControls = !showControls },
                    onDoubleTap = { offset ->
                        if (locked) return@detectTapGestures
                        val forward = offset.x > boxWidth / 2f
                        val delta = if (forward) 10_000L else -10_000L
                        val target = (player.currentPosition + delta).coerceIn(0L, durationState.coerceAtLeast(0L))
                        player.seekTo(target)
                        positionState = target
                        seekFeedback = if (forward) "+10s" else "-10s"
                    },
                )
            }
            .pointerInput(locked, inPipModeState) {
                if (locked || inPipModeState) return@pointerInput
                var dragActive = false
                var dragIsLeft = true
                var dragLevel = 0f
                var lastAppliedVol = -1
                detectVerticalDragGestures(
                    onDragStart = { offset ->
                        if (offset.y < edgeDeadZone || offset.y > boxHeight - edgeDeadZone ||
                            offset.x < edgeDeadZone || offset.x > boxWidth - edgeDeadZone
                        ) {
                            dragActive = false
                            return@detectVerticalDragGestures
                        }
                        dragActive = true
                        dragIsLeft = offset.x < boxWidth / 2f
                        if (dragIsLeft) {
                            val current = window.attributes.screenBrightness
                            dragLevel = if (current < 0f) {
                                val sys = runCatching {
                                    android.provider.Settings.System.getInt(
                                        context.contentResolver,
                                        android.provider.Settings.System.SCREEN_BRIGHTNESS,
                                        128,
                                    )
                                }.getOrDefault(128)
                                (sys / 255f).coerceIn(0.05f, 1f)
                            } else {
                                current.coerceIn(0f, 1f)
                            }
                        } else {
                            lastAppliedVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            dragLevel = lastAppliedVol.toFloat() / maxVolume
                        }
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (!dragActive) return@detectVerticalDragGestures
                        change.consume()
                        val spanPx = (boxHeight * 0.65f).coerceAtLeast(240f)
                        val delta = -dragAmount / spanPx
                        if (dragIsLeft) {
                            dragLevel = (dragLevel + delta).coerceIn(-0.12f, 1f)
                            val lp = window.attributes
                            if (dragLevel <= -0.05f) {
                                lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
                                window.attributes = lp
                                gestureHud = true to -1f
                            } else {
                                val clamped = dragLevel.coerceIn(0.01f, 1f)
                                lp.screenBrightness = clamped
                                window.attributes = lp
                                gestureHud = true to clamped
                            }
                        } else {
                            dragLevel = (dragLevel + delta).coerceIn(0f, 1f)
                            val targetVol = kotlin.math.round(dragLevel * maxVolume).toInt().coerceIn(0, maxVolume)
                            if (targetVol != lastAppliedVol) {
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                                lastAppliedVol = targetVol
                            }
                            gestureHud = false to dragLevel
                        }
                    },
                )
            }
            .pointerInput(locked, inPipModeState, durationState) {
                if (locked || inPipModeState || durationState <= 0L) return@pointerInput
                var horizActive = false
                var startPosMs = 0L
                var accumPx = 0f
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        if (offset.x < edgeDeadZone || offset.x > boxWidth - edgeDeadZone ||
                            offset.y < edgeDeadZone || offset.y > boxHeight - edgeDeadZone
                        ) {
                            horizActive = false
                            return@detectHorizontalDragGestures
                        }
                        horizActive = true
                        startPosMs = player.currentPosition.coerceAtLeast(0L)
                        accumPx = 0f
                        swipeSeekTargetMs = startPosMs
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (!horizActive) return@detectHorizontalDragGestures
                        change.consume()
                        accumPx += dragAmount
                        val deltaSec = ((accumPx / boxWidth.toFloat()) * 120f).toLong()
                        val target = (startPosMs + deltaSec * 1_000L).coerceIn(0L, durationState)
                        swipeSeekTargetMs = target
                        val actualDeltaSec = (target - startPosMs) / 1_000L
                        val sign = if (actualDeltaSec >= 0) "+" else ""
                        seekFeedback = "${formatDurationMs(target)} ($sign${actualDeltaSec}s)"
                    },
                    onDragEnd = {
                        if (horizActive) {
                            val target = swipeSeekTargetMs
                            if (target != null) {
                                player.seekTo(target)
                                positionState = target
                            }
                        }
                        horizActive = false
                        swipeSeekTargetMs = null
                    },
                    onDragCancel = {
                        horizActive = false
                        swipeSeekTargetMs = null
                    },
                )
            }
            .pointerInput(locked, inPipModeState) {
                if (locked || inPipModeState) return@pointerInput
                detectTransformGestures { _, _, zoom, _ ->
                    if (zoom > 1.15f && pictureFitState != "zoom") {
                        pictureFitState = "zoom"
                        Settings.setPictureFit(context, "zoom")
                        seekFeedback = context.getString(R.string.player_aspect_zoom)
                    } else if (zoom < 0.85f && pictureFitState != "fit") {
                        pictureFitState = "fit"
                        Settings.setPictureFit(context, "fit")
                        seekFeedback = context.getString(R.string.player_aspect_fit)
                    }
                }
            },
    ) {
        val effectiveSubBottomFrac = if (showControls && !locked && !inPipModeState) {
            maxOf(subPositionPct / 100f, 0.26f)
        } else {
            subPositionPct / 100f
        }
        // Media3 PlayerView
        AndroidView(
            factory = { ctx ->
                PlayerView(ctx).apply {
                    useController = false
                    player = this@PlayerScreen.player
                    resizeMode = resizeModeFor(pictureFitState)
                    subtitleView?.apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        val color = Settings.subtitleColor(ctx)
                        val bg = if (Settings.subtitleBackground(ctx)) 0x99000000.toInt() else AndroidColor.TRANSPARENT
                        setStyle(
                            CaptionStyleCompat(
                                color,
                                bg,
                                AndroidColor.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                AndroidColor.BLACK,
                                null,
                            )
                        )
                        setFractionalTextSize(0.0533f * (Settings.subtitleSize(ctx) / 100f))
                        setBottomPaddingFraction(subPositionPct / 100f)
                    }
                }
            },
            update = { view ->
                view.resizeMode = resizeModeFor(pictureFitState)
                view.subtitleView?.visibility = if (externalSubActiveState) android.view.View.GONE else android.view.View.VISIBLE
                view.subtitleView?.setBottomPaddingFraction(effectiveSubBottomFrac)
            },
            modifier = Modifier.fillMaxSize(),
        )

        // Zero-reload live auto-synced external subtitle overlay
        if (externalSubActiveState) {
            AndroidView(
                factory = { ctx ->
                    androidx.media3.ui.SubtitleView(ctx).apply {
                        setApplyEmbeddedStyles(false)
                        setApplyEmbeddedFontSizes(false)
                        val color = Settings.subtitleColor(ctx)
                        val bg = if (Settings.subtitleBackground(ctx)) 0x99000000.toInt() else AndroidColor.TRANSPARENT
                        setStyle(
                            CaptionStyleCompat(
                                color,
                                bg,
                                AndroidColor.TRANSPARENT,
                                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW,
                                AndroidColor.BLACK,
                                null,
                            )
                        )
                        setFractionalTextSize(0.0533f * (Settings.subtitleSize(ctx) / 100f))
                        setBottomPaddingFraction(subPositionPct / 100f)
                    }
                },
                update = { subView ->
                    subView.setBottomPaddingFraction(effectiveSubBottomFrac)
                    subView.setCues(
                        externalSubLinesState.map { line ->
                            androidx.media3.common.text.Cue.Builder().setText(line).build()
                        }
                    )
                },
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Buffering / Loading
        if (isBufferingState && !inPipModeState && errorMessageState == null) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.align(Alignment.Center),
            ) {
                CircularProgressIndicator(color = VesperColors.Tungsten)
                if (player.playbackState == Player.STATE_IDLE) {
                    Spacer(Modifier.height(10.dp))
                    Text(statusMessageState, color = VesperColors.TextPrimary, style = MaterialTheme.typography.bodyMedium)
                }
            }
        }

        // Error overlay
        errorMessageState?.let { err ->
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .align(Alignment.Center)
                    .padding(24.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(VesperColors.Surface.copy(alpha = 0.92f))
                    .padding(20.dp),
            ) {
                Text(err, color = VesperColors.Error, style = MaterialTheme.typography.bodyLarge)
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = { openCurrentSource(positionState) },
                        colors = ButtonDefaults.buttonColors(containerColor = VesperColors.Tungsten, contentColor = VesperColors.Base),
                    ) { Text(stringResource(R.string.action_retry)) }
                    TextButton(onClick = ::finish) { Text(stringResource(R.string.action_close)) }
                }
            }
        }

        // Double-tap seek indicator
        seekFeedback?.let { label ->
            Surface(
                color = VesperColors.Base.copy(alpha = 0.72f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.align(Alignment.Center),
            ) {
                Text(
                    text = label,
                    style = MaterialTheme.typography.titleLarge,
                    color = VesperColors.Tungsten,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp),
                )
            }
        }

        // Stremio-Kai-style Centered Brightness / Volume HUD
        gestureHud?.let { (isBrightness, level) ->
            val isAuto = isBrightness && level < 0f
            val pct = VolumeUi.clampPercent(kotlin.math.round(level * 100f).toInt())
            val isMuted = !isBrightness && (level <= 0.005f || pct <= 0)
            Surface(
                color = Color(0xC60E1016),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .align(Alignment.Center)
                    .width(120.dp),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
                ) {
                    if (isBrightness) {
                        Icon(
                            imageVector = if (isAuto) Icons.Rounded.BrightnessAuto else Icons.Rounded.Brightness6,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(38.dp),
                        )
                    } else {
                        VolumeIconCanvas(
                            tier = VolumeUi.tier(pct, isMuted),
                            tint = Color.White,
                            modifier = Modifier.size(42.dp),
                        )
                    }
                    if (!isAuto) {
                        Spacer(Modifier.height(10.dp))
                        Box(
                            contentAlignment = Alignment.CenterStart,
                            modifier = Modifier.fillMaxWidth().height(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.22f)),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(if (isMuted) 0f else (pct / 100f).coerceIn(0f, 1f))
                                    .height(3.5.dp)
                                    .clip(CircleShape)
                                    .background(Color.White),
                            )
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = if (isAuto) "Auto" else if (!isBrightness) VolumeUi.formatLabel(pct, isMuted) else "$pct%",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color.White.copy(alpha = 0.94f),
                    )
                }
            }
        }

        // Skip Intro / Outro Pill (auto-hides after 6s of active playback; × dismisses immediately)
        if (activeMarker != null && activeMarker.endMs != null && activeMarker.timeMs !in dismissedMarkerStarts && !inPipModeState && !locked) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .systemBarsPadding()
                    .padding(end = 24.dp, bottom = if (showControls) 96.dp else 24.dp),
            ) {
                Button(
                    onClick = {
                        if (activeMarker.timeMs !in dismissedMarkerStarts) {
                            dismissedMarkerStarts.add(activeMarker.timeMs)
                        }
                        suppressNextSeekReset = true
                        val nextEp = nextEpisode()
                        if (activeMarker.type == MarkerType.CREDITS && nextEp != null) {
                            saveProgress(ended = true)
                            playEpisode(nextEp, binge = true)
                        } else {
                            val end = activeMarker.endMs ?: return@Button
                            player.seekTo(end)
                            positionState = end
                        }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = VesperColors.Surface.copy(alpha = 0.9f),
                        contentColor = VesperColors.Tungsten,
                    ),
                ) {
                    Text(
                        when (activeMarker.type) {
                            MarkerType.INTRO -> stringResource(R.string.player_skip_intro)
                            MarkerType.RECAP -> stringResource(R.string.player_skip_recap)
                            MarkerType.CREDITS -> stringResource(R.string.player_skip_credits)
                            MarkerType.CHAPTER -> stringResource(R.string.player_skip)
                        }
                    )
                }
                IconButton(
                    onClick = {
                        if (activeMarker.timeMs !in dismissedMarkerStarts) {
                            dismissedMarkerStarts.add(activeMarker.timeMs)
                        }
                    },
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(VesperColors.Base.copy(alpha = 0.8f)),
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_close),
                        tint = VesperColors.TextPrimary,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        // Touch Controls Overlay
        AnimatedVisibility(
            visible = showControls && !inPipModeState,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            if (locked) {
                Box(modifier = Modifier.fillMaxSize().systemBarsPadding().padding(20.dp)) {
                    Button(
                        onClick = { locked = false },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = VesperColors.Base.copy(alpha = 0.78f),
                            contentColor = VesperColors.Tungsten,
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .height(48.dp),
                    ) {
                        Icon(Icons.Rounded.Lock, contentDescription = stringResource(R.string.player_unlock), tint = VesperColors.Tungsten)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.player_unlock))
                    }
                }
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0f to VesperColors.Base.copy(alpha = 0.72f),
                                0.35f to Color.Transparent,
                                0.65f to Color.Transparent,
                                1f to VesperColors.Base.copy(alpha = 0.85f),
                            )
                        )
                        .systemBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    // Top Bar
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth(),
                    ) {
                        IconButton(onClick = ::finish) {
                            Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = stringResource(R.string.key_back), tint = VesperColors.TextPrimary)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = titleName,
                                style = MaterialTheme.typography.titleMedium,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            episodeLabelState?.takeIf { it.isNotBlank() }?.let { epText ->
                                Text(
                                    text = epText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = Color(0xFFE0DBD2),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        IconButton(
                            onClick = {
                                val next = when (pictureFitState) {
                                    "fit" -> "zoom"
                                    "zoom" -> "stretch"
                                    else -> "fit"
                                }
                                pictureFitState = next
                                Settings.setPictureFit(context, next)
                                val fitLabel = context.getString(
                                    when (next) {
                                        "zoom" -> R.string.player_aspect_zoom
                                        "stretch" -> R.string.player_aspect_stretch
                                        else -> R.string.player_aspect_fit
                                    }
                                )
                                Toast.makeText(context, context.getString(R.string.player_aspect_toast, fitLabel), Toast.LENGTH_SHORT).show()
                            },
                        ) {
                            Icon(Icons.Rounded.AspectRatio, contentDescription = null, tint = VesperColors.TextPrimary)
                        }
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                            IconButton(onClick = ::enterPip) {
                                Icon(Icons.Rounded.PictureInPictureAlt, contentDescription = stringResource(R.string.player_pip), tint = VesperColors.TextPrimary)
                            }
                        }
                        IconButton(onClick = { locked = true }) {
                            Icon(Icons.Rounded.LockOpen, contentDescription = stringResource(R.string.player_lock), tint = VesperColors.TextPrimary)
                        }
                    }

                    // Center Playback Controls
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(28.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.align(Alignment.Center),
                    ) {
                        previousEpisode()?.let { prev ->
                            IconButton(onClick = { playEpisode(prev, binge = false) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipPrevious, contentDescription = stringResource(R.string.player_prev_episode), tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                        IconButton(
                            onClick = {
                                val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                                player.seekTo(target)
                                positionState = target
                            },
                            modifier = Modifier.size(52.dp),
                        ) {
                            Icon(Icons.Rounded.Replay10, contentDescription = stringResource(R.string.player_rewind_10), tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                        Surface(
                            shape = CircleShape,
                            color = VesperColors.Tungsten,
                            modifier = Modifier
                                .size(64.dp)
                                .clip(CircleShape)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                ) {
                                    if (player.playWhenReady) {
                                        userPaused = true
                                        player.pause()
                                    } else {
                                        userPaused = false
                                        player.play()
                                    }
                                },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                if (isBufferingState && playWhenReadyState) {
                                    CircularProgressIndicator(
                                        color = VesperColors.Base,
                                        strokeWidth = 3.dp,
                                        modifier = Modifier.size(30.dp),
                                    )
                                } else {
                                    Icon(
                                        imageVector = if (playWhenReadyState) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                        contentDescription = stringResource(if (playWhenReadyState) R.string.player_cd_pause else R.string.player_cd_play),
                                        tint = VesperColors.Base,
                                        modifier = Modifier.size(38.dp),
                                    )
                                }
                            }
                        }
                        IconButton(
                            onClick = {
                                val target = (player.currentPosition + 10_000L).coerceAtMost(durationState.coerceAtLeast(0L))
                                player.seekTo(target)
                                positionState = target
                            },
                            modifier = Modifier.size(52.dp),
                        ) {
                            Icon(Icons.Rounded.Forward10, contentDescription = stringResource(R.string.player_forward_10), tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                        nextEpisode()?.let { next ->
                            IconButton(onClick = { playEpisode(next) }, modifier = Modifier.size(48.dp)) {
                                Icon(Icons.Rounded.SkipNext, contentDescription = stringResource(R.string.player_next_episode), tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                        }
                    }

                    // Bottom Scrub Bar & Track/Source Actions
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                    ) {
                        val displayPos = if (isScrubbing) scrubPosition else positionState
                        val hasDur = durationState > 0L
                        val maxDur = durationState.coerceAtLeast(1L)
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = formatDurationMs(displayPos),
                                style = MaterialTheme.typography.labelMedium,
                                color = VesperColors.TextPrimary,
                            )
                            Slider(
                                value = if (hasDur) displayPos.toFloat().coerceIn(0f, maxDur.toFloat()) else 0f,
                                enabled = hasDur,
                                onValueChange = {
                                    isScrubbing = true
                                    scrubPosition = it.toLong()
                                },
                                onValueChangeFinished = {
                                    if (hasDur) {
                                        player.seekTo(scrubPosition)
                                        positionState = scrubPosition
                                    }
                                    isScrubbing = false
                                },
                                valueRange = 0f..maxDur.toFloat(),
                                colors = SliderDefaults.colors(
                                    thumbColor = VesperColors.Tungsten,
                                    activeTrackColor = VesperColors.Tungsten,
                                    inactiveTrackColor = VesperColors.TextTertiary.copy(alpha = 0.45f),
                                ),
                                modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                            )
                            Text(
                                text = if (showRemainingTime && hasDur) {
                                    "-${formatDurationMs((durationState - displayPos).coerceAtLeast(0L))}"
                                } else {
                                    formatDurationMs(durationState)
                                },
                                style = MaterialTheme.typography.labelMedium,
                                color = VesperColors.TextSecondary,
                                modifier = Modifier.clickable { showRemainingTime = !showRemainingTime },
                            )
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            TextButton(onClick = { showTracksSheet = true }) {
                                Icon(Icons.Rounded.Subtitles, contentDescription = null, tint = VesperColors.TextPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.player_audio_subtitles), color = VesperColors.TextPrimary)
                            }
                            if (addonSubtitlesState.isNotEmpty() || currentTracksState.groups.any { it.type == C.TRACK_TYPE_TEXT }) {
                                TextButton(
                                    onClick = {
                                        val wantCsv = Settings.subtitleLanguagesCsv(this@PlayerScreen)
                                        val activeCode = selectedSubLangCodeState
                                            ?: selectedAddonSubtitleState?.lang?.let { SmartSubtitlePicker.normalizeLang(it).first }
                                            ?: currentTracksState.groups.firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSelected }?.getTrackFormat(0)?.language?.let { SmartSubtitlePicker.normalizeLang(it).first }
                                            ?: Settings.titleSubLang(this@PlayerScreen, metaId)?.takeIf { it != "off" }
                                            ?: SmartSubtitlePicker.normalizeLang(wantCsv.split(',', ';').firstOrNull().orEmpty()).first
                                        val groups = SmartSubtitlePicker.groupByLanguage(addonSubtitlesState, wantCsv)
                                        val grp = groups.firstOrNull { it.code == activeCode }
                                        if (grp != null && grp.candidates.size > 1) {
                                            val nextSkip = if (triedSubUrlsState.size >= grp.candidates.size) emptySet() else triedSubUrlsState
                                            pickBestSubtitleForLanguage(grp, nextSkip)
                                        } else {
                                            android.widget.Toast.makeText(
                                                this@PlayerScreen,
                                                getString(R.string.player_no_alt_subs),
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    },
                                ) {
                                    Text(stringResource(R.string.player_next_sub), color = VesperColors.TextPrimary)
                                }
                            }
                            TextButton(
                                onClick = {
                                    val pickIntent = Intent(this@PlayerScreen, StreamsActivity::class.java)
                                        .putExtras(intent)
                                        .putExtra("pick", true)
                                        .putExtra("forResult", true)
                                    sourcePickerLauncher.launch(pickIntent)
                                },
                            ) {
                                Icon(Icons.Rounded.Tune, contentDescription = null, tint = VesperColors.TextPrimary, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(stringResource(R.string.details_sources), color = VesperColors.TextPrimary)
                            }
                            TextButton(
                                onClick = {
                                    val speeds = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)
                                    val idx = speeds.indexOfFirst { abs(it - playbackSpeed) < 0.05f }
                                    val nextSpeed = speeds[(idx + 1) % speeds.size]
                                    playbackSpeed = nextSpeed
                                    player.setPlaybackSpeed(nextSpeed)
                                    Settings.pickedInPlayer(this@PlayerScreen, metaId, speed = nextSpeed)
                                },
                            ) {
                                Text(
                                    text = if (abs(playbackSpeed - 1f) < 0.01f) "1x" else "${"%.2f".format(java.util.Locale.US, playbackSpeed).trimEnd('0').trimEnd('.')}x",
                                    color = if (abs(playbackSpeed - 1f) > 0.01f) VesperColors.Tungsten else VesperColors.TextPrimary,
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            val barVolPct = VolumeUi.percentFromStream(
                                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC),
                                maxVolume,
                            )
                            val barMuted = hardwareVolumeMuted || barVolPct <= 0
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                VolumeIconCanvas(
                                    tier = VolumeUi.tier(barVolPct, barMuted),
                                    tint = Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = if (barMuted) "0%" else "$barVolPct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White.copy(alpha = 0.9f),
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showTracksSheet) {
        TracksAndSpeedSheet(
            tracks = currentTracksState,
            addonSubtitles = addonSubtitlesState,
            selectedAddonSubtitle = selectedAddonSubtitleState,
            preferredSubLang = Settings.subtitleLanguagesCsv(context),
            selectedSubLangCode = selectedSubLangCodeState,
            subPickerStatus = subPickerStatusState,
            subPickerBusy = subPickerBusyState,
            subDelayMs = subDelayMsState,
            subAutoSyncStatus = subAutoSyncStatusState,
            playbackSpeed = playbackSpeed,
            clearDialogue = clearDialogue,
            subPositionPct = subPositionPct,
            onSelectSubPosition = { pct ->
                subPositionPct = pct
                Settings.setSubtitlePosition(context, pct)
            },
            onSetSubDelayMs = { nextMs ->
                val clamped = nextMs.coerceIn(-360_000L, 360_000L)
                subDelayMsState = clamped
                if (liveAutoSyncer.hasExternalSub) {
                    liveAutoSyncer.setManualDelay(clamped)
                    speechVadProcessor?.enabled = false
                    externalSubLinesState = liveAutoSyncer.activeLinesAt(player.currentPosition.coerceAtLeast(0L))
                } else {
                    textRenderer?.offsetUs = clamped * 1000L
                    if (player.playbackState == Player.STATE_READY) {
                        player.seekTo(player.currentPosition)
                    }
                }
            },
            onResetSubDelay = {
                subDelayMsState = 0L
                textRenderer?.offsetUs = 0L
                if (liveAutoSyncer.hasExternalSub) {
                    liveAutoSyncer.resetToZero()
                    speechVadProcessor?.enabled = false
                    externalSubLinesState = liveAutoSyncer.activeLinesAt(player.currentPosition.coerceAtLeast(0L))
                }
            },
            onAutoSyncNow = {
                subDelayMsState = 0L
                if (liveAutoSyncer.hasExternalSub) {
                    liveAutoSyncer.forceResync()
                    configureAutoSyncAnchor(player.currentTracks)
                    externalSubLinesState = liveAutoSyncer.activeLinesAt(player.currentPosition.coerceAtLeast(0L))
                } else {
                    textRenderer?.offsetUs = 0L
                    subAutoSyncStatusState = "Embedded subtitle (in sync)"
                }
            },
            onSelectAudio = { group ->
                trackSelector.parameters = trackSelector.buildUponParameters()
                    .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                    .build()
            },
            onSelectText = { group ->
                deactivateExternalSubtitle()
                if (group == null) {
                    Settings.setTitleSubLang(this, metaId, "off")
                    trackSelector.parameters = trackSelector.buildUponParameters()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        .build()
                } else {
                    val code = group.getTrackFormat(0).language
                        ?.let { SmartSubtitlePicker.normalizeLang(it).first }
                        ?.takeIf { it != "und" }
                    if (code != null) Settings.setTitleSubLang(this, metaId, code)
                    trackSelector.parameters = trackSelector.buildUponParameters()
                        .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, 0))
                        .build()
                }
            },
            onSelectAddonSubtitle = { sub ->
                val subCode = SmartSubtitlePicker.normalizeLang(sub.lang).first.takeIf { it != "und" }
                if (subCode != null) Settings.setTitleSubLang(this, metaId, subCode)
                Screen.pool.execute {
                    val content = runCatching {
                        if (sub.url.startsWith("file://")) {
                            java.io.File(Uri.parse(sub.url).path ?: return@runCatching null).readText(Charsets.UTF_8)
                        } else {
                            val (rawUrl, sencHint) = SubtitleDecoder.rawSubtitleUrl(sub.url)
                            fun dl(u: String): ByteArray {
                                val conn = java.net.URL(u).openConnection() as java.net.HttpURLConnection
                                conn.connectTimeout = 5_000
                                conn.readTimeout = 6_000
                                conn.setRequestProperty("User-Agent", "Vesper/1.0")
                                return conn.inputStream.use { it.readBytes() }.also { conn.disconnect() }
                            }
                            val bytes = if (rawUrl != sub.url) runCatching { dl(rawUrl) }.getOrElse { dl(sub.url) } else dl(sub.url)
                            SmartSubtitlePicker.verifyAndPrepare(bytes, durationState, lang = sub.lang, sencHint = sencHint).getOrNull()?.content
                        }
                    }.getOrNull()
                    runOnUiThread {
                        if (!isDestroyed && !content.isNullOrBlank()) {
                            activateExternalSubtitle(sub, content)
                        }
                    }
                }
            },
            onPickLanguageSubtitle = { grp ->
                triedSubUrlsState = emptySet()
                pickBestSubtitleForLanguage(grp, emptySet())
            },
            onTryNextLanguageSubtitle = { grp ->
                pickBestSubtitleForLanguage(grp, triedSubUrlsState)
            },
            onPickSubtitleFile = {
                subtitleFileLauncher.launch(arrayOf("*/*"))
            },
            onSelectSpeed = { speed ->
                playbackSpeed = speed
                player.setPlaybackSpeed(speed)
                Settings.pickedInPlayer(this, metaId, speed = speed)
            },
            onToggleDialogue = { on ->
                clearDialogue = on
                Settings.setClearDialogue(context, on)
                dialogueAudioProcessor?.enabled = on
            },
            onDismiss = { showTracksSheet = false },
        )
    }
}
