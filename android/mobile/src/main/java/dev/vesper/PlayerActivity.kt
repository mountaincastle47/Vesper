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
import androidx.compose.foundation.gestures.detectTapGestures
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

@OptIn(UnstableApi::class)
class PlayerActivity : AppCompatActivity() {
    internal fun isPlayerInit(): Boolean = ::player.isInitialized

    internal lateinit var player: ExoPlayer
    internal var mediaSession: androidx.media3.session.MediaSession? = null
    internal lateinit var trackSelector: DefaultTrackSelector
    internal var dialogueAudioProcessor: DialogueAudioProcessor? = null
    internal var speechVadProcessor: SpeechVadAudioProcessor? = null
    internal var textRenderer: MobileOffsettableTextRenderer? = null
    internal val liveAutoSyncer = LiveSubtitleAutoSyncer()
    @Volatile
    internal var lastKnownPosMs: Long = 0L
    @Volatile internal var vadAnchorPosMs: Long = -1L
    @Volatile internal var vadLastElapsedMs: Long = -1L
    internal var activeEmbCueStartMs: Long = -1L
    internal var activeEmbCueText: String = ""
    internal val triedAnchorIds = HashSet<String>()
    internal var currentAnchorId: String? = null
    internal var anchorAttachedAtMs: Long = 0L
    internal var extShownSinceAnchor: Int = 0
    internal var lastExtShownText: String = ""
    internal var openedSource: Opened? = null
    internal var resolverCancel: Cancellable? = null
    internal val checkpoint = PlaybackCheckpoint()

    internal var authKey: String? = null
    internal var metaId: String = ""
    internal var type: String = "movie"
    internal var videoId: String = ""
    internal var titleName: String = ""
    internal var episodeLabelState by mutableStateOf<String?>(null)
    internal var isTrailer: Boolean = false
    internal var libraryItem: JSONObject? = null
    internal var videos: List<Video> = emptyList()

    internal val sourcesQueue = mutableListOf<PlaybackSource>()
    internal var sourceIndex = 0
    internal var currentStream: Stream? = null
    internal var resumePositionMs = 0L
    internal var finishedSaved = false
    internal var initialReadyHandled = false
    internal var userPaused = false
    internal var activityPaused = false
    internal var pendingPlayOnResume = false
    internal var isBingeEpisode = false
    internal var lastSkip85TapAt = 0L

    internal var isPlayingState by mutableStateOf(false)
    internal var playWhenReadyState by mutableStateOf(true)
    internal var isBufferingState by mutableStateOf(true)
    internal var introDbResolved by mutableStateOf(false)
    internal var manualSeekNonce by mutableStateOf(0)
    internal var suppressNextSeekReset = false
    internal var hardwareVolumeLevel by mutableStateOf<Float?>(null)
    internal var hardwareVolumeMuted by mutableStateOf(false)
    internal var hardwareVolumeTick by mutableStateOf(0)
    internal var durationState by mutableLongStateOf(0L)
    internal var positionState by mutableLongStateOf(0L)
    internal var statusMessageState by mutableStateOf("")
    internal var errorMessageState by mutableStateOf<String?>(null)
    internal var inPipModeState by mutableStateOf(false)
    internal var pictureFitState by mutableStateOf("fit")
    internal var timelineMarkersState by mutableStateOf<List<Marker>>(emptyList())
    internal var addonSubtitlesState by mutableStateOf<List<Subtitle>>(emptyList())
    internal var selectedAddonSubtitleState by mutableStateOf<Subtitle?>(null)
    internal var selectedSubLangCodeState by mutableStateOf<String?>(null)
    internal var subPickerStatusState by mutableStateOf("")
    internal var subPickerBusyState by mutableStateOf(false)
    internal var subDelayMsState by mutableLongStateOf(0L)
    internal var subAutoSyncStatusState by mutableStateOf("")
    internal var triedSubUrlsState by mutableStateOf<Set<String>>(emptySet())
    internal var externalSubActiveState by mutableStateOf(false)
    internal var externalSubLinesState by mutableStateOf<List<String>>(emptyList())
    internal var autoAppliedTitleSub = false
    internal val rebufferTimestamps = mutableListOf<Long>()
    internal var currentTracksState by mutableStateOf(Tracks.EMPTY)
    internal var currentMediaSourceFactory: DefaultMediaSourceFactory? = null

    internal val subtitleFileLauncher = registerForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri == null) return@registerForActivityResult
        Screen.pool.execute {
            val loadedSub = runCatching {
                val displayName = contentResolver.query(uri, arrayOf(android.provider.OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                    if (c.moveToFirst()) c.getString(0) else null
                } ?: uri.lastPathSegment ?: "subtitle.srt"
                val bytes = contentResolver.openInputStream(uri)?.use { it.readBytes() } ?: return@runCatching null
                val outDir = java.io.File(cacheDir, "local_subs").apply { mkdirs() }
                val unpacked = runCatching { SubtitleFiles.unpack(bytes) }.getOrDefault(bytes)
                val lower = displayName.lowercase(java.util.Locale.ROOT)
                val looksLikeSmi = lower.endsWith(".smi") || lower.endsWith(".sami")
                val prefLang = Settings.subtitleLanguages(this).firstOrNull()
                val textContent = if (looksLikeSmi) {
                    SmiConverter.toSrt(SubtitleDecoder.decode(unpacked, prefLang))
                } else {
                    SubtitleDecoder.decode(unpacked, prefLang)
                }
                if (textContent.isBlank()) return@runCatching null
                val outFile = if (looksLikeSmi) {
                    java.io.File(outDir, "local_sub.srt").apply { writeText(textContent, Charsets.UTF_8) }
                } else {
                    val safeName = displayName.replace(Regex("[^A-Za-z0-9._-]"), "_")
                    java.io.File(outDir, safeName).apply { writeText(textContent, Charsets.UTF_8) }
                }
                Subtitle(Uri.fromFile(outFile).toString(), "und", displayName) to textContent
            }.getOrNull()
            runOnUiThread {
                if (isDestroyed) return@runOnUiThread
                if (loadedSub == null) {
                    Toast.makeText(this, getString(R.string.player_load_subtitle_failed), Toast.LENGTH_SHORT).show()
                } else {
                    val (subObj, subText) = loadedSub
                    if (addonSubtitlesState.none { it.url == subObj.url }) {
                        addonSubtitlesState = listOf(subObj) + addonSubtitlesState
                    }
                    activateExternalSubtitle(subObj, subText)
                }
            }
        }
    }

    internal val externalPlayerLauncher = registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { res ->
        val (pos, dur) = ExternalPlayer.result(res.data)
        val key = authKey
        if (!isTrailer && key != null && dur > 0L) {
            checkpoint.commitExternal(true) {
                val item = libraryItem ?: Library.newItem(metaId, type, titleName, intent.getStringExtra("poster"))
                val snapshot = JSONObject(item.toString())
                if (pos >= dur * 0.9) {
                    Library.record(snapshot, videoId, dur, dur, 0L)
                    Library.stopped(snapshot, nextEpisode(onlyAired = false)?.id)
                } else {
                    Library.record(snapshot, videoId, pos, dur, 0L)
                }
                libraryItem = snapshot
                Screen.pool.execute { runCatching { Stremio.saveLibrary(key, listOf(snapshot)) } }
            }
        }
        finish()
    }

    override fun onKeyDown(keyCode: Int, event: android.view.KeyEvent?): Boolean {
        if (keyCode == android.view.KeyEvent.KEYCODE_VOLUME_UP ||
            keyCode == android.view.KeyEvent.KEYCODE_VOLUME_DOWN ||
            keyCode == android.view.KeyEvent.KEYCODE_VOLUME_MUTE
        ) {
            val am = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (!am.isVolumeFixed) {
                val dir = when (keyCode) {
                    android.view.KeyEvent.KEYCODE_VOLUME_UP -> AudioManager.ADJUST_RAISE
                    android.view.KeyEvent.KEYCODE_VOLUME_DOWN -> AudioManager.ADJUST_LOWER
                    else -> AudioManager.ADJUST_TOGGLE_MUTE
                }
                am.adjustStreamVolume(AudioManager.STREAM_MUSIC, dir, 0)
                val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
                val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                val muted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                    am.isStreamMute(AudioManager.STREAM_MUSIC) || cur == 0
                } else {
                    cur == 0
                }
                hardwareVolumeLevel = cur.toFloat() / max.toFloat()
                hardwareVolumeMuted = muted
                hardwareVolumeTick++
                return true
            }
        }
        return super.onKeyDown(keyCode, event)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        initVesperNetworkAndCache(this)
        hideSystemBars()

        authKey = Profiles.active(this)?.authKey
        metaId = intent.getStringExtra("id") ?: ""
        type = intent.getStringExtra("type") ?: "movie"
        videoId = intent.getStringExtra("videoId") ?: metaId
        titleName = intent.getStringExtra("name") ?: ""
        isTrailer = intent.getBooleanExtra("trailer", false)
        isBingeEpisode = intent.getBooleanExtra("binge", false)
        resumePositionMs = intent.getLongExtra("resumeAt", 0L)
        pictureFitState = Settings.pictureFit(this)

        videos = intent.getStringExtra("videos")?.let { raw ->
            runCatching {
                JSONArray(raw).objects().map { o ->
                    Video(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        season = o.optInt("season"),
                        episode = o.optInt("episode"),
                        thumbnail = o.optString("thumbnail").ifEmpty { null },
                        overview = null,
                        released = o.optString("released").ifEmpty { null },
                    )
                }
            }.getOrDefault(emptyList())
        } ?: emptyList()
        episodeLabelState = buildEpisodeLabel(videoId, videos, intent.getStringExtra("episode"))

        setupExoPlayer()
        loadInitialSources()
        loadLibraryAndSegments()

        setContent {
            VesperTheme(maxScalePercent = 150) {
                PlayerScreen()
            }
        }
    }

    internal fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())
    }

    internal fun setupExoPlayer() {
        val rememberedSub = Settings.titleSubLang(this@PlayerActivity, metaId)
        val subsDisabled = rememberedSub == "off" || !Settings.subtitles(this@PlayerActivity)
        val prefSubList = if (subsDisabled) emptyList() else buildList {
            if (!rememberedSub.isNullOrBlank()) add(rememberedSub)
            addAll(Settings.subtitleLanguages(this@PlayerActivity))
        }.distinct()
        trackSelector = DefaultTrackSelector(this).apply {
            parameters = buildUponParameters()
                .setPreferredAudioLanguage(Settings.preferredAudio(this@PlayerActivity, metaId))
                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, subsDisabled)
                .setPreferredTextLanguages(*prefSubList.toTypedArray())
                .build()
        }

        val processor = DialogueAudioProcessor().apply {
            enabled = Settings.clearDialogue(this@PlayerActivity)
        }
        dialogueAudioProcessor = processor

        val vad = SpeechVadAudioProcessor().apply {
            onRmsWindow = { elapsedAudioMs, db ->
                val nowPos = lastKnownPosMs
                val anchor = vadAnchorPosMs
                val lastEl = vadLastElapsedMs
                val samplePos = if (anchor < 0L || elapsedAudioMs < lastEl || kotlin.math.abs((anchor + elapsedAudioMs) - (nowPos + 250L)) > 600L) {
                    val newAnchor = (nowPos + 250L) - elapsedAudioMs
                    vadAnchorPosMs = newAnchor.coerceAtLeast(0L)
                    vadAnchorPosMs + elapsedAudioMs
                } else {
                    anchor + elapsedAudioMs
                }
                vadLastElapsedMs = elapsedAudioMs
                liveAutoSyncer.onAudioRms(samplePos, db)
            }
        }
        speechVadProcessor = vad

        val syncPrefs = getSharedPreferences("vesper_sub_sync_cache", MODE_PRIVATE)
        val cachedSync = syncPrefs.getString("v2", null)
        LiveSubtitleAutoSyncer.importCacheJson(cachedSync)
        LiveSubtitleAutoSyncer.onCacheChanged = { json ->
            syncPrefs.edit().putString("v2", json).apply()
        }
        liveAutoSyncer.onSyncUpdated = { offsetMs, status ->
            if (liveAutoSyncer.embeddedLocked || liveAutoSyncer.appliedOffsetOrNull() != null) {
                speechVadProcessor?.enabled = false
            }
            runOnUiThread {
                if (!isDestroyed) {
                    subDelayMsState = offsetMs
                    subAutoSyncStatusState = status
                    if (status.isNotEmpty()) {
                        val base = subPickerStatusState.substringBefore(" · Auto-Sync:").substringBefore(" · Reset").substringBefore(" · Manual:")
                        subPickerStatusState = if (base.isNotBlank()) "$base · $status" else status
                    }
                }
            }
        }

        val renderersFactory = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink = DefaultAudioSink.Builder(context)
                .setAudioProcessors(arrayOf(processor, vad))
                .build()

            override fun buildTextRenderers(
                context: Context,
                output: androidx.media3.exoplayer.text.TextOutput,
                outputLooper: android.os.Looper,
                extensionRendererMode: Int,
                out: java.util.ArrayList<androidx.media3.exoplayer.Renderer>,
            ) {
                val list = java.util.ArrayList<androidx.media3.exoplayer.Renderer>()
                super.buildTextRenderers(context, output, outputLooper, extensionRendererMode, list)
                val wrapped = list.map { r ->
                    if (r is androidx.media3.exoplayer.text.TextRenderer) {
                        MobileOffsettableTextRenderer(r).also { textRenderer = it }
                    } else r
                }
                out.addAll(wrapped)
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON)

        val loadControlBuilder = DefaultLoadControl.Builder()
            .setBufferDurationsMs(180_000, 600_000, 1_500, 2_500)
            .setBackBuffer(180_000, true)
            .setPrioritizeTimeOverSizeThresholds(false)
        bufferBytesFor(Runtime.getRuntime().maxMemory())?.let { bytes ->
            loadControlBuilder.setTargetBufferBytes(bytes)
        }

        player = ExoPlayer.Builder(this, renderersFactory)
            .setTrackSelector(trackSelector)
            .setLoadControl(loadControlBuilder.build())
            .setAudioAttributes(
                androidx.media3.common.AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true,
            )
            .setHandleAudioBecomingNoisy(true)
            .build()
        mediaSession = runCatching { androidx.media3.session.MediaSession.Builder(this, player).build() }.getOrNull()

        player.addListener(object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                isPlayingState = isPlaying
                if (isPlaying) {
                    window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                } else {
                    window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    buildPipParams()?.let { runCatching { setPictureInPictureParams(it) } }
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                playWhenReadyState = playWhenReady
            }

            override fun onPlaybackStateChanged(playbackState: Int) {
                isBufferingState = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_BUFFERING && initialReadyHandled && positionState > 2_000L) {
                    val nowMs = System.currentTimeMillis()
                    rebufferTimestamps.add(nowMs)
                    rebufferTimestamps.removeAll { nowMs - it > 45_000L }
                    if (rebufferTimestamps.size >= 3 && sourceIndex + 1 < sourcesQueue.size) {
                        rebufferTimestamps.clear()
                        if (Settings.autoSwitchOnBuffer(this@PlayerActivity)) {
                            Toast.makeText(this@PlayerActivity, getString(R.string.player_switching_stream), Toast.LENGTH_SHORT).show()
                            val resumeAt = player.currentPosition.coerceAtLeast(0L)
                            sourceIndex++
                            openCurrentSource(resumeAt)
                        } else {
                            Toast.makeText(this@PlayerActivity, getString(R.string.player_heavy_buffering), Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                if (playbackState == Player.STATE_READY) {
                    val dur = player.duration.coerceAtLeast(0L)
                    durationState = dur
                    errorMessageState = null
                    if (!initialReadyHandled) {
                        initialReadyHandled = true
                        if (resumePositionMs > 0L && dur > 30_000L &&
                            (resumePositionMs >= dur * 0.9 || dur - resumePositionMs <= 15_000L)
                        ) {
                            resumePositionMs = 0L
                            player.seekTo(0L)
                            positionState = 0L
                        }
                        if (!userPaused && !activityPaused && !isFinishing && !player.playWhenReady) {
                            player.play()
                        }
                    }
                } else if (playbackState == Player.STATE_ENDED) {
                    saveProgress(ended = true)
                    val nextEp = nextEpisode()
                    if (nextEp != null && !isTrailer) {
                        playEpisode(nextEp)
                    } else {
                        finish()
                    }
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                currentTracksState = tracks
                if (liveAutoSyncer.hasExternalSub) {
                    configureAutoSyncAnchor(tracks)
                }
            }

            override fun onCues(cueGroup: androidx.media3.common.text.CueGroup) {
                if (!liveAutoSyncer.hasExternalSub) return
                val pos = player.currentPosition.coerceAtLeast(0L)
                val joined = cueGroup.cues.mapNotNull { cue ->
                    val txt = cue.text?.toString()?.trim()
                    if (!txt.isNullOrEmpty()) {
                        txt
                    } else {
                        cue.bitmap?.let { bmp -> "#bmp:${bmp.width}x${bmp.height}:${cue.line}:${cue.position}" }
                    }
                }.joinToString("\n")
                if (joined.isNotEmpty()) {
                    if (activeEmbCueStartMs >= 0L && joined != activeEmbCueText) {
                        liveAutoSyncer.onEmbeddedCue(activeEmbCueStartMs, pos, isProvisional = false, text = activeEmbCueText)
                        activeEmbCueStartMs = pos
                        activeEmbCueText = joined
                        // Feed provisional start immediately (marked provisional so we never lock on guessed end)
                        liveAutoSyncer.onEmbeddedCue(pos, pos + 2_000L, isProvisional = true, text = joined)
                    } else if (activeEmbCueStartMs < 0L) {
                        activeEmbCueStartMs = pos
                        activeEmbCueText = joined
                        liveAutoSyncer.onEmbeddedCue(pos, pos + 2_000L, isProvisional = true, text = joined)
                    }
                } else if (activeEmbCueStartMs >= 0L) {
                    liveAutoSyncer.onEmbeddedCue(activeEmbCueStartMs, pos, isProvisional = false, text = activeEmbCueText)
                    activeEmbCueStartMs = -1L
                    activeEmbCueText = ""
                }
            }

            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) {
                    if (suppressNextSeekReset) {
                        suppressNextSeekReset = false
                    } else {
                        manualSeekNonce++
                    }
                    liveAutoSyncer.onSeek()
                    vadAnchorPosMs = -1L
                    vadLastElapsedMs = -1L
                    activeEmbCueStartMs = -1L
                    activeEmbCueText = ""
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                if (sourceIndex + 1 < sourcesQueue.size) {
                    sourceIndex++
                    openCurrentSource(player.currentPosition.coerceAtLeast(resumePositionMs))
                } else {
                    isBufferingState = false
                    errorMessageState = error.localizedMessage ?: getString(R.string.player_playback_failed)
                }
            }
        })
    }
















    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && ::player.isInitialized && player.isPlaying) {
            enterPip()
        }
    }


    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        inPipModeState = isInPictureInPictureMode
        if (!isInPictureInPictureMode) {
            hideSystemBars()
        }
    }

    override fun onPause() {
        super.onPause()
        activityPaused = true
        val inPip = Build.VERSION.SDK_INT >= Build.VERSION_CODES.N && isInPictureInPictureMode
        if (!inPip && ::player.isInitialized) {
            if (!isFinishing && !userPaused && (player.playWhenReady || isBufferingState || sourcesQueue.isEmpty())) {
                pendingPlayOnResume = true
            }
            checkpoint.captureResumeOnPause(player.playWhenReady, isFinishing)
            saveProgress(ended = false)
            player.pause()
        }
    }

    override fun onResume() {
        super.onResume()
        activityPaused = false
        hideSystemBars()
        if (::player.isInitialized && !isFinishing && !isDestroyed) {
            val resumeCheckpoint = checkpoint.consumeResumeOnReturn(
                isFinishing,
                isDestroyed,
                player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED
            )
            if ((pendingPlayOnResume || resumeCheckpoint) && !userPaused) {
                pendingPlayOnResume = false
                player.playWhenReady = true
                player.play()
            }
        }
    }

    override fun onDestroy() {
        resolverCancel?.cancel()
        saveProgress(ended = false)
        openedSource?.close()
        val lp = window.attributes
        if (lp.screenBrightness >= 0f) {
            lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
            window.attributes = lp
        }
        mediaSession?.release()
        mediaSession = null
        if (::player.isInitialized) player.release()
        super.onDestroy()
    }

}

@kotlin.OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun TracksAndSpeedSheet(
    tracks: Tracks,
    addonSubtitles: List<Subtitle>,
    selectedAddonSubtitle: Subtitle?,
    preferredSubLang: String?,
    selectedSubLangCode: String?,
    subPickerStatus: String,
    subPickerBusy: Boolean,
    subDelayMs: Long,
    subAutoSyncStatus: String,
    playbackSpeed: Float,
    clearDialogue: Boolean,
    subPositionPct: Int,
    onSelectSubPosition: (Int) -> Unit,
    onSetSubDelayMs: (Long) -> Unit,
    onResetSubDelay: () -> Unit,
    onAutoSyncNow: () -> Unit,
    onSelectAudio: (Tracks.Group) -> Unit,
    onSelectText: (Tracks.Group?) -> Unit,
    onSelectAddonSubtitle: (Subtitle) -> Unit,
    onPickLanguageSubtitle: (SmartSubtitlePicker.LanguageGroup) -> Unit,
    onTryNextLanguageSubtitle: (SmartSubtitlePicker.LanguageGroup) -> Unit,
    onPickSubtitleFile: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleDialogue: (Boolean) -> Unit,
    onDismiss: () -> Unit,
) {
    val audioGroups = remember(tracks) { tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO } }
    val textGroups = remember(tracks) { tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT } }
    val prefSubCodes = remember(preferredSubLang) {
        preferredSubLang
            ?.split(',', ';')
            ?.map { SmartSubtitlePicker.normalizeLang(it.trim()).first }
            ?.filter { it.isNotEmpty() && it != "und" }
            ?.toSet()
            .orEmpty()
    }
    val visibleTextGroups = remember(textGroups, prefSubCodes) {
        if (prefSubCodes.isEmpty()) textGroups
        else {
            val matched = textGroups.filter { g ->
                val lang = g.getTrackFormat(0).language
                g.isSelected || lang.isNullOrBlank() || SmartSubtitlePicker.normalizeLang(lang).first in prefSubCodes
            }
            matched.ifEmpty { textGroups }
        }
    }
    val langGroups = remember(addonSubtitles, preferredSubLang) {
        SmartSubtitlePicker.groupByLanguage(addonSubtitles, preferredSubLang)
    }
    val preferredLangGroups = remember(langGroups, preferredSubLang, selectedSubLangCode) {
        SmartSubtitlePicker.filterGroupsToPreferred(langGroups, preferredSubLang, selectedSubLangCode)
    }
    var subLangQuery by remember { mutableStateOf("") }
    val filteredLangGroups = remember(langGroups, preferredLangGroups, subLangQuery) {
        val q = subLangQuery.trim().lowercase(java.util.Locale.US)
        if (q.isEmpty()) preferredLangGroups
        else langGroups.filter { it.name.lowercase(java.util.Locale.US).contains(q) || it.code.lowercase(java.util.Locale.US).contains(q) }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = VesperColors.Surface,
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Text(stringResource(R.string.player_playback_tracks), style = MaterialTheme.typography.headlineSmall)
                Spacer(Modifier.height(6.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.player_clear_dialogue), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Switch(
                        checked = clearDialogue,
                        onCheckedChange = onToggleDialogue,
                        colors = SwitchDefaults.colors(checkedThumbColor = VesperColors.Base, checkedTrackColor = VesperColors.Tungsten),
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.player_speed), style = MaterialTheme.typography.labelLarge, color = VesperColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                        FilterChip(
                            selected = abs(playbackSpeed - spd) < 0.01f,
                            onClick = { onSelectSpeed(spd) },
                            label = { Text("${spd}x") },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VesperColors.Tungsten,
                                selectedLabelColor = VesperColors.Base,
                            ),
                        )
                    }
                }
            }

            if (audioGroups.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.player_audio), style = MaterialTheme.typography.labelLarge, color = VesperColors.TextSecondary)
                }
                items(audioGroups) { g ->
                    val fmt = g.getTrackFormat(0)
                    val label = listOfNotNull(
                        fmt.language?.let { Languages.name(it) },
                        fmt.label?.takeIf { it.isNotBlank() },
                    ).distinct().joinToString(" · ").ifEmpty { stringResource(R.string.player_track_default) }
                    TrackOptionRow(label = label, selected = g.isSelected, onClick = { onSelectAudio(g) })
                }
            }

            item {
                Spacer(Modifier.height(8.dp))
                Text(stringResource(R.string.player_subtitles), style = MaterialTheme.typography.labelLarge, color = VesperColors.TextSecondary)
            }
            item {
                val noneSelected = selectedAddonSubtitle == null && textGroups.none { it.isSelected }
                TrackOptionRow(label = stringResource(R.string.player_subtitles_off), selected = noneSelected, onClick = { onSelectText(null) })
            }
            items(visibleTextGroups) { g ->
                val fmt = g.getTrackFormat(0)
                val label = listOfNotNull(
                    fmt.language?.let { Languages.name(it) },
                    fmt.label?.takeIf { it.isNotBlank() },
                ).distinct().joinToString(" · ").ifEmpty { stringResource(R.string.player_subtitles) }
                TrackOptionRow(label = label, selected = selectedAddonSubtitle == null && g.isSelected, onClick = { onSelectText(g) })
            }
            if (langGroups.isNotEmpty()) {
                item {
                    Spacer(Modifier.height(8.dp))
                    Text(stringResource(R.string.player_addon_subtitles), style = MaterialTheme.typography.labelLarge, color = VesperColors.TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    androidx.compose.material3.OutlinedTextField(
                        value = subLangQuery,
                        onValueChange = { subLangQuery = it },
                        placeholder = { Text(stringResource(R.string.player_sub_lang_filter)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (subPickerStatus.isNotEmpty()) {
                        Spacer(Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                subPickerStatus,
                                style = MaterialTheme.typography.bodySmall,
                                color = VesperColors.Tungsten,
                                modifier = Modifier.weight(1f),
                            )
                            val activeGroup = langGroups.firstOrNull { it.code == selectedSubLangCode }
                            if (activeGroup != null && !subPickerBusy) {
                                TextButton(onClick = { onTryNextLanguageSubtitle(activeGroup) }) {
                                    Text(stringResource(R.string.player_sub_try_next))
                                }
                            }
                        }
                    }
                }
                items(filteredLangGroups) { grp ->
                    TrackOptionRow(
                        label = "${grp.name} (${grp.count})",
                        selected = selectedSubLangCode == grp.code,
                        onClick = { if (!subPickerBusy) onPickLanguageSubtitle(grp) },
                    )
                }
            }
            item {
                Spacer(Modifier.height(6.dp))
                androidx.compose.material3.OutlinedButton(
                    onClick = onPickSubtitleFile,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.player_load_subtitle_file))
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                var showDelayDialog by remember { mutableStateOf(false) }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(stringResource(R.string.player_sub_delay), style = MaterialTheme.typography.labelLarge, color = VesperColors.TextSecondary)
                        if (subAutoSyncStatus.isNotEmpty()) {
                            Text(subAutoSyncStatus, style = MaterialTheme.typography.bodySmall, color = VesperColors.Tungsten)
                        }
                    }
                    TextButton(onClick = onAutoSyncNow) {
                        Text(stringResource(R.string.player_sub_auto_sync))
                    }
                    TextButton(onClick = onResetSubDelay) {
                        Text(
                            stringResource(R.string.player_sub_reset),
                            color = if (subDelayMs != 0L) VesperColors.Tungsten else VesperColors.TextSecondary,
                        )
                    }
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onSetSubDelayMs(subDelayMs - 500L) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    ) { Text("-0.5s") }
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onSetSubDelayMs(subDelayMs - 100L) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    ) { Text("-0.1s") }
                    androidx.compose.material3.OutlinedButton(
                        onClick = { showDelayDialog = true },
                        modifier = Modifier.weight(1.25f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    ) {
                        Text(
                            "%+.2fs".format(java.util.Locale.US, subDelayMs / 1000.0),
                            color = if (subDelayMs != 0L) VesperColors.Tungsten else VesperColors.TextPrimary,
                        )
                    }
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onSetSubDelayMs(subDelayMs + 100L) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    ) { Text("+0.1s") }
                    androidx.compose.material3.OutlinedButton(
                        onClick = { onSetSubDelayMs(subDelayMs + 500L) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                    ) { Text("+0.5s") }
                }
                if (showDelayDialog) {
                    var draft by remember(showDelayDialog) {
                        mutableStateOf(if (subDelayMs == 0L) "0" else "%.2f".format(java.util.Locale.US, subDelayMs / 1000.0))
                    }
                    androidx.compose.material3.AlertDialog(
                        onDismissRequest = { showDelayDialog = false },
                        title = { Text(stringResource(R.string.player_sub_delay_type_title)) },
                        text = {
                            androidx.compose.material3.OutlinedTextField(
                                value = draft,
                                onValueChange = { draft = it },
                                placeholder = { Text(stringResource(R.string.player_sub_delay_type_hint)) },
                                singleLine = true,
                            )
                        },
                        confirmButton = {
                            TextButton(onClick = {
                                val parsed = draft.replace(',', '.').toDoubleOrNull()
                                if (parsed != null) onSetSubDelayMs((parsed * 1000.0).toLong())
                                showDelayDialog = false
                            }) { Text(stringResource(R.string.player_sub_delay_apply)) }
                        },
                        dismissButton = {
                            TextButton(onClick = { showDelayDialog = false }) { Text(stringResource(R.string.action_cancel)) }
                        },
                    )
                }
                Spacer(Modifier.height(8.dp))
                Text("Subtitle Position", style = MaterialTheme.typography.labelLarge, color = VesperColors.TextSecondary)
                Spacer(Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(
                        listOf(
                            4 to "Bottom",
                            12 to "Default",
                            22 to "Raised",
                            45 to "Middle",
                            78 to "Top",
                        )
                    ) { (pct, label) ->
                        FilterChip(
                            selected = subPositionPct == pct,
                            onClick = { onSelectSubPosition(pct) },
                            label = { Text(label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = VesperColors.Tungsten,
                                selectedLabelColor = VesperColors.Base,
                            ),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun TrackOptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) VesperColors.SurfaceHighlight else VesperColors.SurfaceElevated)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = if (selected) VesperColors.Tungsten else VesperColors.TextPrimary,
            modifier = Modifier.weight(1f),
        )
        if (selected) {
            Icon(Icons.Rounded.Check, contentDescription = null, tint = VesperColors.Tungsten, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
internal fun VolumeIconCanvas(
    tier: VolumeUi.VolumeTier,
    tint: Color,
    modifier: Modifier = Modifier,
) {
    androidx.compose.foundation.Canvas(modifier = modifier) {
        val s = minOf(size.width, size.height) / 24f
        val stroke = androidx.compose.ui.graphics.drawscope.Stroke(
            width = 1.9f * s,
            cap = androidx.compose.ui.graphics.StrokeCap.Round,
            join = androidx.compose.ui.graphics.StrokeJoin.Round,
        )
        val body = androidx.compose.ui.graphics.Path().apply {
            moveTo(11f * s, 5f * s)
            lineTo(6f * s, 9f * s)
            lineTo(2f * s, 9f * s)
            lineTo(2f * s, 15f * s)
            lineTo(6f * s, 15f * s)
            lineTo(11f * s, 19f * s)
            close()
        }
        drawPath(body, color = tint, style = stroke)

        if (tier == VolumeUi.VolumeTier.MUTED) {
            drawLine(
                color = tint,
                start = androidx.compose.ui.geometry.Offset(16f * s, 9f * s),
                end = androidx.compose.ui.geometry.Offset(22f * s, 15f * s),
                strokeWidth = 1.9f * s,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
            drawLine(
                color = tint,
                start = androidx.compose.ui.geometry.Offset(22f * s, 9f * s),
                end = androidx.compose.ui.geometry.Offset(16f * s, 15f * s),
                strokeWidth = 1.9f * s,
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            )
        } else {
            drawArc(
                color = tint,
                startAngle = -45f,
                sweepAngle = 90f,
                useCenter = false,
                topLeft = androidx.compose.ui.geometry.Offset(10.5f * s, 8.3f * s),
                size = androidx.compose.ui.geometry.Size(5.3f * s, 7.4f * s),
                style = stroke,
            )
            if (tier == VolumeUi.VolumeTier.MEDIUM || tier == VolumeUi.VolumeTier.HIGH) {
                drawArc(
                    color = tint,
                    startAngle = -48f,
                    sweepAngle = 96f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(11.5f * s, 5.8f * s),
                    size = androidx.compose.ui.geometry.Size(7.3f * s, 12.4f * s),
                    style = stroke,
                )
            }
            if (tier == VolumeUi.VolumeTier.HIGH) {
                drawArc(
                    color = tint,
                    startAngle = -50f,
                    sweepAngle = 100f,
                    useCenter = false,
                    topLeft = androidx.compose.ui.geometry.Offset(12.5f * s, 3.3f * s),
                    size = androidx.compose.ui.geometry.Size(9.3f * s, 17.4f * s),
                    style = stroke,
                )
            }
        }
    }
}
