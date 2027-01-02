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

@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
class PlayerActivity : Screen() {
    internal fun isBackdropArtInit(): Boolean = ::backdropArt.isInitialized
    internal fun isExternalSubViewInit(): Boolean = ::externalSubView.isInitialized
    internal fun isPauseBadgesInit(): Boolean = ::pauseBadges.isInitialized
    internal fun isPlayerInit(): Boolean = ::player.isInitialized
    internal fun isSpeedButtonInit(): Boolean = ::speedButton.isInitialized
    internal fun isSpeedCellInit(): Boolean = ::speedCell.isInitialized
    internal fun isVolumeHudInit(): Boolean = ::volumeHud.isInitialized

    internal lateinit var player: ExoPlayer
    internal lateinit var view: PlayerView
    internal val type by lazy { intent.getStringExtra("type") ?: "movie" }
    internal val videoId by lazy { intent.getStringExtra("videoId")!! }
    internal val metaId by lazy { metadataId(intent.getStringExtra("id")!!, videoId) }
    internal val libraryId by lazy { intent.getStringExtra("libraryId") ?: intent.getStringExtra("id")!! }
    internal val isTrailer by lazy { intent.getBooleanExtra("isTrailer", false) }

    internal var item: JSONObject? = null
    internal var provisionalProgress = false
    internal var lastSourceFailure: Failure? = null
    internal var lastPosition = 0L
    internal var ticks = 0

    @Volatile internal var sources: List<PlaybackSource> = emptyList()
    internal val currentSource get() = sources.getOrNull(at)
    internal var resolvingStreams: Cancellable? = null
    internal var failureWhileFindingSources: Failure? = null
    internal lateinit var backdropArt: ImageView
    internal lateinit var backdropShade: FrameLayout
    @Volatile internal var at = 0 // the source playing
    internal var retries = 0 // network retries on this source
    internal var asHls = false // tried as HLS: live and IPTV links often hide the playlist behind a plain URL
    internal var started = false // a picture has shown
    internal var startMessage: String? = null
    internal var watched = false // any source showed a picture this time: only then is progress saved
    internal val checkpoint = PlaybackCheckpoint()
    internal val handedOff get() = checkpoint.handedOff // this source went to another video app (Settings › Video player)
    internal var externalUnavailable = false
    internal var startAt = 0L
    internal var prepared = false
    internal var paused = false
    internal var stopped = false // Vesper is behind another app: a late load must not start the sound
    internal var pendingForegroundAction: (() -> Unit)? = null
    // The current source's link (Stream.open), the source it belongs to, and the one still opening (a torrent's engine).
    internal var opened: Opened? = null
    internal var openedFor: PlaybackSource? = null
    internal var opening: PlaybackSource? = null
    internal val openLock = Any()
    @Volatile internal var destroyed = false
    internal val inFlightOpened = mutableListOf<Opened>()
    internal var startWait = START_WAIT
    // Stremio's resume point when it differs from the TV's copy; used once the picture shows and the file can seek.
    internal var lateResume: Long? = null
    internal lateinit var status: android.widget.TextView
    internal lateinit var loading: FrameLayout
    internal lateinit var stallPanel: FrameLayout
    internal lateinit var screen: FrameLayout
    internal lateinit var pausedShade: View
    // Subtitles from addons (OpenSubtitles): offered in Playback options after the file's own. Picking one reloads the
    // source from the same second with that file attached, then selects it once its track shows up.
    internal var addonSubs: List<Subtitle> = emptyList()
    internal var refreshOptionsSubtitles: (() -> Unit)? = null
    internal var selectedAddonLangCode: String? = null
    internal val triedAddonSubUrls = mutableSetOf<String>()
    internal var chosenSub: Subtitle? = null
    internal val readySubs = mutableMapOf<String, SubtitleFiles.Ready?>() // add-on subtitle link -> local UTF-8 file
    internal var selectAddonSub = false
    // The languages to start with: what was picked in Audio & subtitles for this title before (the next episode, a
    // resume), else the profile's Settings. Picks in the menu change them, are kept for the title, and hold when the
    // player moves to another source.
    internal var wantAudio = ""
    internal var audioChosenByViewer = false
    internal val requiredAudioLanguage get() = currentSource?.language?.takeUnless { audioChosenByViewer }
    internal var wantSub = ""
    internal var subsOn = true
    internal var viewerAddonSub = false // the viewer chose the addon file, over the file's own in the same language
    internal val dialogueProcessor = DialogueAudioProcessor()
    internal val speechVadProcessor = SpeechVadAudioProcessor()
    internal val liveAutoSyncer = LiveSubtitleAutoSyncer()
    @Volatile internal var lastKnownPosMs = 0L
    @Volatile internal var vadAnchorPosMs = -1L
    @Volatile internal var vadLastElapsedMs = -1L
    internal var activeEmbCueStartMs = -1L
    internal var activeEmbCueText = ""
    internal val triedAnchorIds = HashSet<String>()
    internal var currentAnchorId: String? = null
    internal var anchorAttachedAtMs = 0L
    internal var extShownSinceAnchor = 0
    internal var lastExtShownText = ""
    internal lateinit var externalSubView: SubtitleView
    internal var lastExternalSubLines: List<String> = emptyList()
    internal val extSubTask = object : Runnable {
        override fun run() {
            if (isFinishing || isDestroyed) return
            if (liveAutoSyncer.hasExternalSub && ::player.isInitialized) {
                val pos = player.currentPosition.coerceAtLeast(0L)
                lastKnownPosMs = pos
                val lines = liveAutoSyncer.activeLinesAt(pos)
                if (lines != lastExternalSubLines) {
                    lastExternalSubLines = lines
                    externalSubView.setCues(
                        lines.map { androidx.media3.common.text.Cue.Builder().setText(it).build() }
                    )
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
                main.postDelayed(this, 150L)
            }
        }
    }
    @Volatile internal var decodeAudio = false
    @Volatile internal var retryWithPcm = false
    @Volatile internal var speed = 1f // playback speed: the audio sink decodes to PCM for any but 1x
    @Volatile internal var passthroughOut = false // the audio track takes the stream as it is, not decoded PCM
    internal var pickedSub: String? = null // the exact subtitle picked for this video before: "addon:<url>" or "file:<track id>"
    // Timing for subtitles (in the file or from add-ons): offset is applied directly to the TextRenderer live.
    internal var subDelay = 0L
    internal var textRenderer: OffsettableTextRenderer? = null
    internal var subPref = "on"
    internal var rememberedSubtitles: String? = null

    // A series' episodes (for the next one and Stremio's watched ticks), from the meta addon's saved answer when there is one.
    internal var meta: Meta? = null
    internal val episodic get() = hasEpisodes(type, meta?.videos)
    internal var tickedWatched = false
    // "Up next": offered during credits; the current episode keeps playing until the viewer chooses the next one.
    internal lateinit var upNextPanel: FrameLayout
    internal var upNextDismissed = false
    internal var upNextAutoHidden = false
    internal val hideUpNextTask = Runnable { autoHideUpNext() }
    // "Still watching?": episodes before this one that ended with no key pressed (carried in the intent from one
    // episode to the next, and to another source), and the sleep choices: stop when this one ends, or pause at sleepAt.
    internal lateinit var stillPanel: FrameLayout
    internal var quiet = 0
    internal var stopAfter = false
    internal var sleepAt = 0L
    // The pill's other use: a source that keeps stalling (three times in a minute) is offered a lower quality once.
    internal var offeringLower = false
    internal val stalls = ArrayDeque<Long>()
    internal var seekedAt = 0L
    internal val loadingTask = object : Runnable {
        override fun run() {
            if (loading.visibility != View.VISIBLE || player.playbackState != Player.STATE_BUFFERING) return
            showLoading(if (started) getString(R.string.player_loading) else startMessage
                ?: getString(R.string.player_starting, currentSource?.stream?.label.orEmpty()))
        }
    }
    internal val startTimeout = Runnable {
        if (started) return@Runnable
        android.util.Log.w("Vesper", "source ${at + 1}/${sources.size} timed out, state ${player.playbackState}")
        next(Failure.TIMEOUT)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val key = authKey ?: return finish()
        val sourcesJson = intent.getStringExtra("sources")
        if (!sourcesJson.isNullOrBlank()) {
            sources = JSONArray(sourcesJson).objects().map { PlaybackSource(Stream.read(it)) }
        }
        if (sources.isEmpty() && isTrailer) return finish()
        decodeAudio = Settings.decodeAudio(this)
        speed = if (isTrailer || isLiveType(type)) 1f else Settings.titleChoice(this, metaId)?.speed?.takeIf { it in SPEEDS } ?: 1f // kept per title, like audio and subtitles
        dialogueProcessor.enabled = Settings.clearDialogue(this)
        val syncPrefs = getSharedPreferences("vesper_sub_sync_cache", MODE_PRIVATE)
        val cachedSync = syncPrefs.getString("v2", null)
        LiveSubtitleAutoSyncer.importCacheJson(cachedSync)
        LiveSubtitleAutoSyncer.onCacheChanged = { json ->
            syncPrefs.edit().putString("v2", json).apply()
        }
        liveAutoSyncer.onSyncUpdated = { _, _ ->
            if (liveAutoSyncer.embeddedLocked || liveAutoSyncer.appliedOffsetOrNull() != null) {
                speechVadProcessor.enabled = false
            }
        }
        speechVadProcessor.onRmsWindow = { elapsedAudioMs, db ->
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
        val renderers = object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(context: Context, enableFloatOutput: Boolean, enableAudioTrackPlaybackParams: Boolean): AudioSink =
                playbackAudioSink(context, dialogueProcessor, speechVadProcessor) { decodeAudio || retryWithPcm || speed != 1f }

            override fun buildTextRenderers(
                context: Context,
                output: TextOutput,
                outputLooper: Looper,
                extensionRendererMode: Int,
                out: java.util.ArrayList<Renderer>
            ) {
                val list = java.util.ArrayList<Renderer>()
                super.buildTextRenderers(context, output, outputLooper, extensionRendererMode, list)
                val wrapped = list.map { r ->
                    if (r is TextRenderer) {
                        OffsettableTextRenderer(r).also { textRenderer = it }
                    } else r
                }
                out.addAll(wrapped)
            }
        }.setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON) // ffmpeg after the TV's own decoders
        // Start after 2 s of video and 4 s after a stall, not 1 s and 2 s: big files stall again at once on 2 s.
        val load = DefaultLoadControl.Builder()
            .setBufferDurationsMs(180_000, 600_000, 1_500, 2_500)
            .setBackBuffer(180_000, true)
            .setPrioritizeTimeOverSizeThresholds(false)
            .apply { bufferBytesFor(Runtime.getRuntime().maxMemory())?.let(::setTargetBufferBytes) }
            .build()
        val selector = DefaultTrackSelector(this).apply {
            setParameters(buildUponParameters().setAllowInvalidateSelectionsOnRendererCapabilitiesChange(true))
        }
        player = ExoPlayer.Builder(this, renderers)
            .setLoadControl(load)
            .setTrackSelector(selector)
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
        player.setPlaybackSpeed(speed)
        player.addAnalyticsListener(object : AnalyticsListener {
            override fun onAudioTrackInitialized(eventTime: AnalyticsListener.EventTime, audioTrackConfig: AudioSink.AudioTrackConfig) {
                passthroughOut = !Util.isEncodingLinearPcm(audioTrackConfig.encoding)
                android.util.Log.i("Vesper", "Audio output: encoding=${audioTrackConfig.encoding}, sample rate=${audioTrackConfig.sampleRate}, channel mask=${audioTrackConfig.channelConfig}")
            }
        })
        val remembered = Settings.titleChoice(this, metaId)
        wantAudio = remembered?.audio ?: Settings.audioLanguage(this)
        subPref = Settings.subPref(this)
        rememberedSubtitles = remembered?.subtitles
        subsOn = remembered?.subtitles?.isNotEmpty() ?: (subPref != "off")
        wantSub = remembered?.subtitles?.ifEmpty { null } ?: Settings.subtitleLanguage(this)
        pickedSub = remembered?.takeIf { it.subtitleVideo == videoId }?.subtitle
        if (pickedSub != null) { subsOn = true; viewerAddonSub = pickedSub!!.startsWith("addon:") }
        // Release files carry many dubs; start in the chosen language (the TV's unless Settings says) instead of the first.
        val prefSubList = buildList {
            if (wantSub.isNotBlank()) add(wantSub)
            addAll(Settings.subtitleLanguages(this@PlayerActivity))
        }.distinct()
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setPreferredAudioLanguage(wantAudio).setPreferredTextLanguages(*prefSubList.toTypedArray()).build()
        view = PlayerView(this).apply {
            player = this@PlayerActivity.player
            keepScreenOn = true
            useController = false
            setShowBuffering(PlayerView.SHOW_BUFFERING_NEVER)
            // Settings' size, color and background, with a shadow so text holds up on bright scenes either way.
            subtitleView?.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * Settings.subtitleSize(context) / 100f)
            subtitleView?.setBottomPaddingFraction(Settings.subtitlePosition(context) / 100f)
            subtitleView?.setStyle(CaptionStyleCompat(Settings.subtitleColor(context),
                if (Settings.subtitleBackground(context)) 0xB3000000.toInt() else Color.TRANSPARENT, Color.TRANSPARENT,
                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, Color.BLACK, null))
            setBackgroundColor(Color.BLACK)
        }
        applyPictureFit()
        status = text("", BODY).onArt().apply {
            gravity = Gravity.CENTER
            maxWidth = dp(440)
            maxLines = 2
            ellipsize = TextUtils.TruncateAt.END
        }
        pausedShade = View(this).apply { setBackgroundColor(0x4D000000); visibility = View.GONE }
        upNextPanel = FrameLayout(this).apply { visibility = View.GONE }
        stillPanel = FrameLayout(this).apply { visibility = View.GONE }
        quiet = intent.getIntExtra("quiet", 0)
        sleepAt = intent.getLongExtra("sleepAt", 0L)
        stopAfter = intent.getBooleanExtra("stopAfter", false) // another source of this video; the next episode gets a fresh intent
        controls = buildControls()
        loading = buildLoading()
        stallPanel = FrameLayout(this).apply { visibility = View.GONE }
        skip = text("", BODY, bold = true).onArt().apply {
            setPadding(dp(22), dp(12), dp(22), dp(12))
            background = glass(10)
            visibility = View.GONE
        }
        volumeHud = VolumeHudView(this).apply { visibility = View.GONE }
        if (!isTrailer) fetchSegments()
        options = FrameLayout(this).apply { visibility = View.GONE }
        val (bArt, bShade) = buildBackdrop()
        backdropArt = bArt
        backdropShade = bShade
        externalSubView = SubtitleView(this).apply {
            setApplyEmbeddedStyles(false)
            setApplyEmbeddedFontSizes(false)
            setStyle(CaptionStyleCompat(Settings.subtitleColor(this@PlayerActivity),
                if (Settings.subtitleBackground(this@PlayerActivity)) 0xB3000000.toInt() else Color.TRANSPARENT, Color.TRANSPARENT,
                CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, Color.BLACK, null))
            setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * (Settings.subtitleSize(this@PlayerActivity) / 100f))
            setBottomPaddingFraction(Settings.subtitlePosition(this@PlayerActivity) / 100f)
            visibility = View.GONE
        }
        screen = FrameLayout(this).apply {
            addView(view, FrameLayout.LayoutParams(-1, -1))
            addView(externalSubView, FrameLayout.LayoutParams(-1, -1))
            addView(backdropArt, FrameLayout.LayoutParams(-1, -1))
            addView(backdropShade, FrameLayout.LayoutParams(-1, -1))
            addView(pausedShade, FrameLayout.LayoutParams(-1, -1))
            addView(controls, FrameLayout.LayoutParams(-1, -1))
            addView(options, FrameLayout.LayoutParams(-1, -1))
            addView(loading, FrameLayout.LayoutParams(-1, -1))
            addView(stallPanel, FrameLayout.LayoutParams(-1, -1))
            addView(upNextPanel, FrameLayout.LayoutParams(-1, -1))
            addView(stillPanel, FrameLayout.LayoutParams(-1, -1))
            addView(skip, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply { setMargins(0, 0, dp(PAD), dp(PAD + 40)) })
            addView(volumeHud, FrameLayout.LayoutParams(dp(120), -2, Gravity.CENTER))
        }
        setContentView(screen)
        background({
            Stremio.addons(key).let { it.savedMeta(type, metaId) ?: it.meta(type, metaId) }
        }) { r ->
            meta = r.getOrNull()
            val m = meta ?: return@background
            if (!isTrailer) fetchSegments() // anime episode ids get their IntroDB season and number from the meta
            val episode = if (isTrailer) null else m.videos.firstOrNull { it.id == videoId }
            pauseTitle.text = episode?.title?.takeIf { it.isNotBlank() } ?: m.name
            subtitle.text = if (isTrailer) getString(R.string.action_trailer) else episode?.let { "S${it.season} E${it.episode}" } ?: m.year.orEmpty()
            Images.load(m.logo ?: Images.logoFor(m.id), playerLogo, dp(300), urgent = true, failed = {
                playerLogo.visibility = View.GONE; topName.visibility = View.VISIBLE
            }) {
                playerLogo.visibility = View.VISIBLE; topName.visibility = View.GONE
            }
            nextCell.visibility = if (isTrailer || nextVideo() == null) View.GONE else View.VISIBLE
        }

        player.addListener(object : Player.Listener {
            override fun onPlayerError(e: PlaybackException) {
                val format = (e as? ExoPlaybackException)?.rendererFormat
                val sinkFormat = when (val cause = e.cause) {
                    is AudioSink.ConfigurationException -> cause.format
                    is AudioSink.InitializationException -> cause.format
                    is AudioSink.WriteException -> cause.format
                    else -> null
                }
                val outputFailed = audioOutputFailure(e.errorCode)
                val selected = audioGroups.firstOrNull { it.isSelected }
                val failed = audioGroups.firstOrNull { it.getTrackFormat(0) == format || it.getTrackFormat(0) == sinkFormat } ?: selected
                if (shouldRetryWithPcm(decodeAudio || retryWithPcm, outputFailed, sinkFormat?.sampleMimeType)) {
                    retryWithPcm = true
                    retryAudio(failed, "Retrying the audio track as PCM after ${e.errorCodeName}")
                    return
                }
                if ((outputFailed || format?.sampleMimeType?.let(MimeTypes::isAudio) == true) &&
                    failed != null && failedAudio.add(failed.getTrackFormat(0))) {
                    bestAudio(audioGroups)?.let {
                        retryAudio(it, "Audio track changed after ${e.errorCodeName}")
                        return
                    }
                }
                // A link that isn't a file ExoPlayer knows may be an HLS playlist without .m3u8 in its name.
                if (!asHls && e.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED) {
                    asHls = true
                    return load(position())
                }
                val failure = playbackFailure(e.errorCode, e.cause)
                if (retryable(e) && retries < RETRIES) {
                    lastSourceFailure = failure
                    FailureLog.record(FailureLog.Operation.PLAYBACK, failure)
                    retries++
                    // ExoPlayer's own retries already took about 6 s: each of ours gets a fresh START_WAIT, or the
                    // start timeout would move on to the next source before the second retry ran.
                    main.removeCallbacks(startTimeout)
                    if (!paused && !stopped) main.postDelayed(startTimeout, RETRY_WAIT + startWait)
                    main.postDelayed({ if (!isFinishing && !isDestroyed && !paused && !stopped) player.prepare() }, RETRY_WAIT)
                    return
                }
                android.util.Log.w("Vesper", "source ${at + 1}/${sources.size} failed: ${e.errorCodeName}", e)
                next(failure)
            }

            override fun onRenderedFirstFrame() {
                lastSourceFailure?.let { FailureLog.record(FailureLog.Operation.PLAYBACK, it, recovered = true) }
                lastSourceFailure = null
                if (started) return
                started = true
                applyLateResume()
                watched = true
                retries = 0
                hideLoading()
                dismissBackdrop()
                main.removeCallbacks(startTimeout)
                player.videoFormat?.frameRate?.let(::matchFrameRate)
                refreshBadges()
                // Next time: the same release for this video, and the same group (release and quality) for the next episode.
                if (!isTrailer && sources.isNotEmpty()) {
                    val s = sources[at].stream
                    getSharedPreferences("sources", MODE_PRIVATE).edit()
                        .putString("file:$videoId", s.filename).putString("binge:$metaId", s.bingeGroup).apply()
                }
                main.postDelayed({ if (player.playWhenReady) hideControls() }, 2000)
            }

            override fun onPlaybackStateChanged(state: Int) {
                // At the real end the next episode starts, unless the viewer chose to watch the credits or to stop after
                // this one, or this is the third episode in a row with no key pressed: then "Still watching?" waits.
                if (state == Player.STATE_ENDED) {
                    if (isTrailer) {
                        finish()
                        return
                    }
                    val upcoming = nextVideo()
                    // shortcut: sub-two-minute series streams are treated as addon placeholders; revisit for short-form shows.
                    if (episodic && !plausibleEpisode(player.duration)) {
                        started = false // retry from the original resume point, not the placeholder's short ending
                        next(Failure.MISSING)
                    } else if (upcoming == null || upNextDismissed || stopAfter) finish()
                    else if (askStillWatching(quiet + 1)) showStillWatching(upcoming)
                    else playNext(quiet + 1)
                }
                if (state == Player.STATE_BUFFERING) showLoading(if (started) getString(R.string.player_loading) else startMessage
                    ?: getString(R.string.player_starting, currentSource?.stream?.label.orEmpty()))
                if (state == Player.STATE_READY) {
                    main.removeCallbacks(midStallTimeout)
                    updateSpeedAvailability()
                    val dur = player.duration
                    if (!started && startAt > 0L && dur > 30_000L &&
                        (startAt >= dur * 0.9 || dur - startAt <= 15_000L)
                    ) {
                        startAt = 0L
                        lastPosition = 0L
                        player.seekTo(0L)
                    }
                    if (started) {
                        retries = 0 // the source recovered: the next network drop gets its own two retries
                        hideLoading()
                        updateMarkers()
                    }
                }
                // A seek buffers too; only stalls in plain playback count.
                if (state == Player.STATE_BUFFERING && started && player.playWhenReady) {
                    main.removeCallbacks(midStallTimeout)
                    main.postDelayed(midStallTimeout, START_WAIT)
                    if (System.currentTimeMillis() - seekedAt > 2_000) stalled()
                } else if (state != Player.STATE_BUFFERING) {
                    main.removeCallbacks(midStallTimeout)
                }
            }

            override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
                playPause.foreground = centred(if (playWhenReady) R.drawable.ic_pause else R.drawable.ic_play, 25, BASE)
                buttonLabels[playPause]?.text = getString(if (playWhenReady) R.string.player_pause else R.string.action_play)
                pausedShade.visibility = if (playWhenReady) View.GONE else View.VISIBLE
                main.removeCallbacks(pauseScreenOffTask)
                if (playWhenReady) {
                    view.keepScreenOn = true
                    if (shown) showControls(null)
                } else {
                    main.removeCallbacks(midStallTimeout)
                    main.postDelayed(pauseScreenOffTask, 30_000L)
                    if (options.visibility != View.VISIBLE && upNextPanel.visibility != View.VISIBLE &&
                        stallPanel.visibility != View.VISIBLE && stillPanel.visibility != View.VISIBLE) showControls(playPause)
                }
            }

            override fun onPositionDiscontinuity(old: Player.PositionInfo, new: Player.PositionInfo, reason: Int) {
                if (reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT) {
                    seekedAt = System.currentTimeMillis()
                    lastPosition = new.positionMs // a jump is not watched time
                    skipped.clear() // back into an intro: offer it again
                    skip.tag = null // with a new 6 s window, not the old one
                    skipVisibleMs = 0L
                    skipLastTickMs = 0L
                    val outsideCredits = outroAt <= 0L || new.positionMs < outroAt
                    if (outsideCredits && (upNextAutoHidden || upNextPanel.visibility == View.VISIBLE)) {
                        upNextAutoHidden = false
                        main.removeCallbacks(hideUpNextTask)
                        upNextPanel.visibility = View.GONE
                    }
                    liveAutoSyncer.onSeek()
                    vadAnchorPosMs = -1L
                    vadLastElapsedMs = -1L
                    activeEmbCueStartMs = -1L
                    activeEmbCueText = ""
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

            override fun onTracksChanged(tracks: Tracks) {
                updateSpeedAvailability()
                trackStatus.text = trackStatus(tracks)
                refreshBadges(tracks)
                if (liveAutoSyncer.hasExternalSub) {
                    configureAutoSyncAnchor(tracks)
                }
                if (selectAddonSub) tracks.groups.firstOrNull(::isAddonSub)?.let { g ->
                    selectAddonSub = false
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                        .setOverrideForType(TrackSelectionOverride(g.mediaTrackGroup, 0)).build()
                    refreshOptionsSubtitles?.invoke()
                }
                val audio = tracks.groups.filter { it.type == C.TRACK_TYPE_AUDIO }
                if (audio.isNotEmpty()) audioGroups = audio
                val lostAudioSupport = audio.any { it.isSelected && !it.isTrackSupported(0) }
                val best = bestAudio(audio)
                val required = requiredAudioLanguage
                if (prepared && required != null && best == null &&
                    tracks.groups.any { it.type == C.TRACK_TYPE_AUDIO || it.type == C.TRACK_TYPE_VIDEO }) {
                    prepared = false
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                        .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, true).build()
                    return next(Failure.PREFERRED_AUDIO)
                }
                // Releases flag foreign subtitles as forced or default (Lanterns came up with Russian "Forced" under
                // English audio): start with subtitles only in the profile's subtitle language, whatever the sound, else
                // none. The file's own come first, then the addon file attached at the start, then the file's own from
                // another country (Portugal's for Brazil's). Once per video, like audio.
                if (!subsPicked && best != null) {
                    subsPicked = true
                    val texts = tracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isTrackSupported(0) }
                    fun inFile(score: Int) = texts.filterNot(::isAddonSub).filter { Languages.match(it.getTrackFormat(0).language, wantSub) == score }
                        .maxByOrNull { it.getTrackFormat(0).selectionFlags and C.SELECTION_FLAG_FORCED == 0 } // full, not forced-only
                    val addon = texts.firstOrNull { isAddonSub(it) && Languages.same(chosenSub?.lang, wantSub) }
                    // The same track of the file as last time, while its language still matches (another source's file
                    // numbers its tracks its own way).
                    val exact = pickedSub?.takeIf { it.startsWith("file:") }?.removePrefix("file:")?.let { id ->
                        texts.firstOrNull { g -> !isAddonSub(g) && g.getTrackFormat(0).let { it.id == id &&
                            (it.language == null || Languages.same(it.language, wantSub)) } }
                    }
                    val audioLang = best.getTrackFormat(0).language
                    val foreignAudio = !Languages.same(audioLang, wantSub)
                    val forcedTrack = texts.filterNot(::isAddonSub).firstOrNull {
                        Languages.match(it.getTrackFormat(0).language, wantSub) >= 1 &&
                            (it.getTrackFormat(0).selectionFlags and C.SELECTION_FLAG_FORCED != 0)
                    }
                    val pick = when {
                        !subsOn -> null
                        exact != null -> exact
                        subPref == "foreign" && !foreignAudio && rememberedSubtitles == null -> forcedTrack
                        else -> (if (viewerAddonSub) addon else null) ?: inFile(2) ?: addon ?: inFile(1)
                    }
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().apply {
                        if (pick == null) setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                        else setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).setOverrideForType(TrackSelectionOverride(pick.mediaTrackGroup, 0))
                    }.build()
                }
                if (lostAudioSupport && best == null) {
                    player.trackSelectionParameters = player.trackSelectionParameters.buildUpon().clearOverridesOfType(C.TRACK_TYPE_AUDIO).build()
                    return
                }
                val matchingTrackSelected = required == null || audio.any {
                    it.isSelected && Languages.match(it.getTrackFormat(0).language, required) > 0
                }
                if ((audioPicked && !lostAudioSupport && matchingTrackSelected) || best == null) return
                audioPicked = true // once per video; picks made later in the settings menu stand
                player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                    .setTrackTypeDisabled(C.TRACK_TYPE_AUDIO, false)
                    .setOverrideForType(TrackSelectionOverride(best.mediaTrackGroup, (0 until best.length).toList())).build()
            }
        })

        // "Start Over" plays from the beginning; a switch to a lower quality carries its own second.
        val known = if (isTrailer || intent.getBooleanExtra("startOver", false)) 0L else intent.getLongExtra("resumeAt", -1L).takeIf { it >= 0 }
        // The addon's subtitles are waited for (SUB_WAIT at most) so a file in the profile's language is attached from
        // the start: attaching one later means loading the source again. The latest resume point asked for wins.
        var subsAnswered = isTrailer || !subsOn
        var waiting: Long? = null
        var pendingResume: Long? = null
        var beginStarted = false
        fun begin(resume: Long) {
            if (prepared || beginStarted) return
            if (sources.isEmpty()) {
                pendingResume = resume
                return
            }
            if (!subsAnswered) { waiting = resume; return }
            if (isFinishing || isDestroyed) return
            if (paused || stopped) {
                pendingForegroundAction = { begin(resume) }
                return
            }
            beginStarted = true
            lastPosition = resume
            load(resume)
        }
        if (isTrailer) {
            begin(0L)
            return
        }
        val waitMs = if (pickedSub?.startsWith("addon:") == true) 3_500L else SUB_WAIT
        val stopWaiting = Runnable { if (!isDestroyed) { subsAnswered = true; waiting?.let(::begin) } } // left during the wait: no start
        main.postDelayed(stopWaiting, waitMs)
        // Asked with the stream's file name and size when they're known, so the addon puts files for that release
        // first. A stream found here (Continue Watching) asks again once it's known; an older answer never replaces a newer one.
        var subsAsked = 0
        var subsShown = 0
        fun askSubs(stream: Stream?) = (++subsAsked).let { round -> background({
            // Every language: the profile's subtitle language and English first, three files from each add-on in its order,
            // then one file for each other language by name, so the list stays short enough for a remote.
            val prefSubs = buildList {
                if (wantSub.isNotBlank()) add(wantSub)
                addAll(Settings.subtitleLanguages(this@PlayerActivity))
            }.distinct()
            val prefSubsCsv = prefSubs.joinToString(",")
            val osHash = stream?.url?.takeIf { it.startsWith("http") }?.let { u ->
                SmartSubtitlePicker.computeOpenSubtitlesHash(u, stream.headers)
            }
            val subAddons = Stremio.addons(key).subtitleAddonsFor(type, videoId)
            val subPool = java.util.concurrent.Executors.newCachedThreadPool()
            val completion = java.util.concurrent.ExecutorCompletionService<List<Subtitle>>(subPool)
            val futures = subAddons.map { a ->
                completion.submit {
                    runCatching { a.subtitles(type, videoId, stream, osHash?.first, osHash?.second ?: 0L, prefSubs) }
                        .onFailure { android.util.Log.w("Vesper", "subtitles from ${a.name} failed", it) }
                        .getOrDefault(emptyList())
                }
            }
            val collected = mutableListOf<Subtitle>()
            if (stream != null) collected += stream.subtitles
            val deadline = System.currentTimeMillis() + 10_000L
            try {
                repeat(futures.size) {
                    val rem = (deadline - System.currentTimeMillis()).coerceAtLeast(0L)
                    val done = completion.poll(rem, java.util.concurrent.TimeUnit.MILLISECONDS) ?: return@repeat
                    collected += runCatching { done.get() }.getOrDefault(emptyList())
                }
            } finally {
                futures.forEach { it.cancel(true) }
                subPool.shutdownNow()
            }
            val all = collected.distinctBy { it.url }
            SmartSubtitlePicker.groupByLanguage(all, prefSubsCsv).flatMap { it.candidates }
        }) { r ->
            if (round < subsShown || isFinishing || isDestroyed) return@background
            subsShown = round
            addonSubs = subtitleListForRound(addonSubs, r)
            android.util.Log.i("Vesper", "addon subtitles: ${addonSubs.size}", r.exceptionOrNull())
            if (options.visibility == View.VISIBLE) {
                refreshOptionsSubtitles?.invoke()
            }
            val exact = addonSubs.firstOrNull { "addon:" + it.url == pickedSub }
            if (subsAnswered) { // too late for the start: offered in the list, and activate best verified match if no embedded track satisfies target language
                if (exact != null && chosenSub == null) {
                    chosenSub = exact
                    if (prepared) {
                        selectAddonSub = true
                        val pos = position()
                        val play = if (paused || stopped) checkpoint.resumeOnReturn else player.playWhenReady
                        if (paused || stopped) pendingForegroundAction = { load(pos, play = play) }
                        else load(pos, play = play)
                    } else if (beginStarted) {
                        selectAddonSub = true
                    }
                } else if (prepared && subsOn && !liveAutoSyncer.hasExternalSub && chosenSub == null) {
                    // Embedded-first check: only auto-load external if no non-forced embedded track matches target priority
                    val texts = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isTrackSupported(0) && !isAddonSub(it) }
                    val prio = (listOf(wantSub) + Settings.subtitleLanguages(this@PlayerActivity)).filter { it.isNotBlank() }.distinct()
                    val hasEmbedded = prio.any { pref ->
                        texts.any { g ->
                            val f = g.getTrackFormat(0)
                            (f.selectionFlags and C.SELECTION_FLAG_FORCED) == 0 && Languages.match(f.language, pref) > 0
                        }
                    }
                    if (!hasEmbedded) {
                        val groups = SmartSubtitlePicker.groupByLanguage(addonSubs, prio.joinToString(","))
                        val autoGrp = SmartSubtitlePicker.pickAutoSubtitleGroup(
                            langGroups = groups,
                            preferredLangsCsv = prio.joinToString(","),
                            rememberedSubLang = rememberedSubtitles,
                            activeEmbeddedLang = null,
                        )
                        if (autoGrp != null) {
                            selectedAddonLangCode = autoGrp.code
                            val releaseText = listOfNotNull(currentSource?.stream?.filename, currentSource?.stream?.title, intent.getStringExtra("name")).joinToString(" ")
                            val videoDurationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                            val videoFps = player.videoFormat?.frameRate?.takeIf { it > 1f }?.toDouble()
                            val refSubUrl = SmartSubtitlePicker.pickBestReference(addonSubs, "", releaseText, videoId, videoFps)?.url
                            background({
                                SmartSubtitlePicker.pickBestVerified(
                                    cacheDir = cacheDir,
                                    candidates = autoGrp.candidates,
                                    releaseText = releaseText,
                                    videoId = videoId,
                                    videoDurationMs = videoDurationMs,
                                    videoFps = videoFps,
                                    referenceUrl = refSubUrl,
                                    allSubsForConsensus = addonSubs,
                                    titleName = intent.getStringExtra("name"),
                                )
                            }) { pr ->
                                if (isFinishing || isDestroyed) return@background
                                val picked = pr.getOrNull() ?: return@background
                                triedAddonSubUrls += picked.sourceUrl
                                activateExternalSubtitle(picked.subtitle, picked.content)
                            }
                        }
                    }
                }
                return@background
            }
            main.removeCallbacks(stopWaiting)
            if (chosenSub == null) chosenSub = exact ?: run {
                val releaseText = listOfNotNull(currentSource?.stream?.filename, currentSource?.stream?.title, intent.getStringExtra("name")).joinToString(" ")
                Settings.subtitleLanguages(this@PlayerActivity).let { prefs ->
                    (listOf(wantSub) + prefs).filter { it.isNotBlank() }.distinct()
                        .firstNotNullOfOrNull { lang ->
                            val same = addonSubs.filter { Languages.same(it.lang, lang) }
                            if (same.isEmpty()) null
                            else SmartSubtitlePicker.rankCandidates(same, releaseText, videoId, titleName = intent.getStringExtra("name")).firstOrNull()
                        }
                }
            } // attached, picked above
            stopWaiting.run()
        } }
        askSubs(sources.firstOrNull()?.stream)
        if (sources.isEmpty()) {
            fun acceptSources(best: List<PlaybackSource>) {
                if (isFinishing || isDestroyed) return
                if (sources.isNotEmpty()) {
                    sources = sources + best.filterNot(sources::contains)
                    failureWhileFindingSources?.let { reason ->
                        failureWhileFindingSources = null
                        next(reason)
                    }
                    return
                }
                sources = best
                best.firstOrNull()?.stream?.takeIf { subtitleExtras(it.filename, it.size).isNotEmpty() }?.let(::askSubs)
                refreshBadges()
                pauseFacts.text = getString(R.string.player_starting_stream)
                begin(pendingResume ?: known ?: 0L)
            }
            pauseFacts.text = getString(R.string.finding_sources)
            pauseFacts.visibility = View.VISIBLE
            bar.isIndeterminate = true
            showControls(null)
            resolvingStreams = StreamsResolver.resolve(
                context = this,
                type = type,
                videoId = videoId,
                metaId = metaId,
                authKey = key,
                maxHeight = intent.getIntExtra("maxHeight", 0),
                titleName = intent.getStringExtra("name"),
                onPreferredReady = ::acceptSources,
                onReady = { best ->
                    resolvingStreams = null
                    acceptSources(best)
                },
                onFallback = {
                    resolvingStreams = null
                    if (isFinishing || isDestroyed) return@resolve
                    val showSources = Intent(this, StreamsActivity::class.java).putExtras(intent).apply {
                        if (Settings.dub(this@PlayerActivity) == "mine") putExtra("pick", true)
                    }
                    if (paused || stopped) {
                        pendingForegroundAction = {
                            startActivity(showSources)
                            finish()
                        }
                        return@resolve
                    }
                    startActivity(showSources)
                    finish()
                }
            )
        }
        // The stream starts at once from what's known here (the intent, or the library saved on the TV) instead of
        // waiting a round trip to Stremio for the resume point; Stremio's answer corrects it if it moved elsewhere.
        if (known != null) begin(known)
        background({ Stremio.savedLibrary(key)?.firstOrNull { it.optString("_id") == libraryId } }) { r ->
            val cached = r.getOrNull()
            if (cached != null && (item == null || provisionalProgress)) {
                item = cached
                provisionalProgress = false
                if (known == null) begin(Library.resumeAt(cached, videoId))
            }
        }
        background({ Stremio.library(key, listOf(libraryId)).firstOrNull() }) { result ->
            val fresh = result.getOrNull()
            if (fresh != null && newerProgress(fresh, item)) item = fresh
            if (item == null) {
                provisionalProgress = result.isFailure
                item = Library.newItem(libraryId, type, intent.getStringExtra("name") ?: "", intent.getStringExtra("poster"))
            }
            val resume = known ?: item?.let { Library.resumeAt(it, videoId) } ?: 0L
            if (!prepared && !beginStarted) begin(resume)
            else if (known == null && fresh != null) { lateResume = resume; applyLateResume() }
        }
    }

    /** Moves to [lateResume] unless the viewer has already moved on. Waits for the first picture: before it, a subtitle
     *  may still be getting ready (no file loaded) and the file doesn't yet say if it can seek (if not, a seek lands on 0:00). */






    /** A subtitle pick in the menu: the language ("" for Off) for this title's next episode and resume, and for the
     *  next source if this one fails, and [pick] itself for this video. A track with no language turns subtitles on
     *  without naming one. */

    /** Progressive or HLS only: DefaultMediaSourceFactory reflects into the DASH module, which Vesper does not ship. */

    /** Plays the current source from [position], with its own request headers (debrid proxies need them). */

    /** Opens [s] off the main thread (a torrent finds peers and its file), then plays it; a failure moves on. */

    /**
     * Settings › Video player › a video app: Vesper still picks the source, the resume point and the subtitle, then the
     * other app plays it. False when no app on the TV opens video. Its answer comes back in [onActivityResult].
     */

    // ponytail: VLC gives no duration for network streams; the title's last known duration stands in, else nothing is saved.
    @Deprecated("Activity result API")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == SOURCES_REQUEST) return sourcesClosed(resultCode, data)
        if (requestCode != ExternalPlayer.REQUEST) return
        val (position, told) = ExternalPlayer.result(data)
        val item = item
        val duration = told.takeIf { it > 0 } ?: item?.optJSONObject("state")?.optLong("duration") ?: 0L
        android.util.Log.i("Vesper", "other player stopped at $position of $duration")
        val canCommit = item != null && position > 0 && duration > 0 && !isLiveType(type) && !(episodic && !plausibleEpisode(duration))
        checkpoint.commitExternal(canCommit) {
            val current = item!!
            val nextId = nextVideo(onlyAired = false)?.id ?: intent.getStringExtra("nextVideoId")
            commitStopCheckpoint(
                record = {
                    Library.record(current, videoId, position, duration, (position - startAt).coerceAtLeast(0))
                    val videos = meta?.videos
                    if (videos != null && current.optJSONObject("state")?.optInt("flaggedWatched") == 1) Library.markWatched(current, videos, videoId)
                    current
                },
                nextVideoId = nextId,
                push = { snapshot ->
                    watched = true
                    push(snapshot)
                },
            )
        }
        finish()
    }


    /** What one source learned about itself; a new source starts clean. */

    /** This source failed: the next one from the same second or, with none left, the list to choose from. */

    /** Worth trying the same link again: a network or server hiccup, not a link that's gone (4xx) or a bad file. */

    internal var audioPicked = false
    internal var subsPicked = false
    internal var audioGroups: List<Tracks.Group> = emptyList()
    internal val failedAudio = mutableSetOf<Format>()






    /** The speeds in the shared glass list, the one in use ticked and focused; picking one plays at it. */

    /**
     * Plays at [to]. Away from 1x a passthrough stream is reopened as PCM, since the sink can only time-stretch PCM;
     * back at 1x a stream the route can pass is reopened as it is again.
     */

    internal val tickTask = Runnable { tick() }

    // Progress every 10 s, pushed to Stremio every minute (Stremio's own apps push every 3 minutes).

    override fun onStart() {
        super.onStart()
        stopped = false
    }

    override fun onResume() {
        super.onResume()
        paused = false
        stopped = false
        val shouldResume = checkpoint.consumeResumeOnReturn(isFinishing, isDestroyed, prepared)
        if (!::status.isInitialized || isFinishing || isDestroyed || handedOff) return
        checkpoint.onResume(isFinishing)
        pendingForegroundAction?.let { action ->
            pendingForegroundAction = null
            action()
            return
        }
        if (prepared) {
            lastPosition = position()
            if (shouldResume) {
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
                // Left before the picture showed: nothing was seen, so it gets a fresh START_WAIT.
                if (!started && !isTrailer) {
                    main.removeCallbacks(startTimeout)
                    main.postDelayed(startTimeout, startWait)
                }
            }
            if (!isTrailer) {
                main.removeCallbacks(tickTask)
                main.postDelayed(tickTask, TICK)
                main.removeCallbacks(skipTask)
                main.post(skipTask)
            }
            if (loading.visibility == View.VISIBLE && player.playbackState == Player.STATE_BUFFERING) {
                main.removeCallbacks(loadingTask)
                main.post(loadingTask)
            }
        }
    }


    /** The episode after this one, or null for a film, the last episode, or before the episode list is in. */





    /** Continue at the same second with one quality step lower. */




    /** Hands the next episode to the sources page, which starts it (preferring this release's group) and finishes here.
     *  [quietly]: episodes in a row that ended with no key pressed (0 when the viewer chose it). */

    /**
     * "Still watching?", in the Up next place: before the next episode once [QUIET_EPISODES] ended with no key pressed
     * ([next]), or when the sleep timer runs out (null: Resume). Playback stops, and the screen may sleep.
     */

    /** Back or Resume on "Still watching?": at the end the player closes; mid-episode it stays paused with the controls. */


    /** OK on the Sleep row: Off → After this episode (series) → In 60 min → Off. */

    /**
     * Switches the TV to a refresh rate the film divides into (24 Hz for 24 fps, 50 Hz for 25), as Just Player does, so
     * pans don't judder. Same resolution only; the window gives the mode back when the player closes.
     */



    internal lateinit var volumeHud: VolumeHudView
    internal val hideVolumeHudTask = Runnable { if (::volumeHud.isInitialized) volumeHud.visibility = View.GONE }
    internal var mediaSession: androidx.media3.session.MediaSession? = null
    internal val pauseScreenOffTask = Runnable {
        if (::view.isInitialized && ::player.isInitialized && !player.playWhenReady) view.keepScreenOn = false
    }
    internal val midStallTimeout = Runnable {
        if (!isFinishing && !isDestroyed && started && ::player.isInitialized &&
            player.playWhenReady && player.playbackState == Player.STATE_BUFFERING &&
            at + 1 < sources.size
        ) {
            android.util.Log.w("Vesper", "mid-playback stall >12s on source ${at + 1}/${sources.size}; failing over")
            next(Failure.TIMEOUT)
        }
    }


    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        // Intercept hardware volume keys for the centered Stremio-Kai Volume HUD
        // only when volume is not fixed (never break HDMI-CEC / soundbar passthrough).
        if (event.keyCode == KeyEvent.KEYCODE_VOLUME_UP ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN ||
            event.keyCode == KeyEvent.KEYCODE_VOLUME_MUTE
        ) {
            val am = getSystemService(Context.AUDIO_SERVICE) as android.media.AudioManager
            if (!am.isVolumeFixed) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    val dir = when (event.keyCode) {
                        KeyEvent.KEYCODE_VOLUME_UP -> android.media.AudioManager.ADJUST_RAISE
                        KeyEvent.KEYCODE_VOLUME_DOWN -> android.media.AudioManager.ADJUST_LOWER
                        else -> android.media.AudioManager.ADJUST_TOGGLE_MUTE
                    }
                    am.adjustStreamVolume(android.media.AudioManager.STREAM_MUSIC, dir, 0)
                    val cur = am.getStreamVolume(android.media.AudioManager.STREAM_MUSIC)
                    val max = am.getStreamMaxVolume(android.media.AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                    val muted = if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
                        am.isStreamMute(android.media.AudioManager.STREAM_MUSIC) || cur == 0
                    } else {
                        cur == 0
                    }
                    showVolumeHud(VolumeUi.percentFromStream(cur, max), muted)
                }
                return true
            }
        }
        // Someone is awake: the count of episodes with no key pressed starts again (also for another source of this one).
        if (event.action == KeyEvent.ACTION_DOWN && quiet != 0) { quiet = 0; intent.removeExtra("quiet") }
        if (stillPanel.visibility == View.VISIBLE) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) leaveStillWatching(resume = false)
                return true
            }
            return super.dispatchKeyEvent(event)
        }
        if (upNextPanel.visibility == View.VISIBLE) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    wakeKey = KeyEvent.KEYCODE_BACK
                    dismissUpNext()
                }
                return true
            }
            return super.dispatchKeyEvent(event)
        }
        if (stallPanel.visibility == View.VISIBLE) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) dismissStall()
                return true
            }
            return super.dispatchKeyEvent(event)
        }
        val down = event.action == KeyEvent.ACTION_DOWN
        if (!started) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (down) {
                    resolvingStreams?.cancel()
                    resolvingStreams = null
                    finish()
                }
                return true
            }
            return true
        }
        when (event.keyCode) {
            KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE -> { if (down) { if (player.playWhenReady) player.pause() else player.play() }; return true }
            KeyEvent.KEYCODE_MEDIA_PLAY -> { if (down) player.play(); return true }
            KeyEvent.KEYCODE_MEDIA_PAUSE -> { if (down) player.pause(); return true }
            KeyEvent.KEYCODE_MEDIA_FAST_FORWARD -> { if (down) { showControls(bar); scrub(SKIP) }; return true }
            KeyEvent.KEYCODE_MEDIA_REWIND -> { if (down) { showControls(bar); scrub(-SKIP) }; return true }
        }
        if (options.visibility == View.VISIBLE) {
            if (event.keyCode != KeyEvent.KEYCODE_BACK) return super.dispatchKeyEvent(event)
            if (!down) closeOptions()
            return true
        }
        // The OK that woke the controls: its repeats and release would otherwise press the button it focused.
        // Skip intro: OK jumps past it while the pill shows over the picture (the controls down).
        if (skip.visibility == View.VISIBLE && !shown && down && event.keyCode in listOf(KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER)) {
            (skip.tag as? IntroSegment)?.takeIf { canSeek() }?.let { player.seekTo(it.endMs) }
            skip.visibility = View.GONE
            wakeKey = event.keyCode
            return true
        }
        // Back dismisses the visible Skip pill without leaving the player.
        if (skip.visibility == View.VISIBLE && !shown && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (down) {
                (skip.tag as? IntroSegment)?.let { skipped += it }
                skip.visibility = View.GONE
                skipVisibleMs = 0L
                skipLastTickMs = 0L
                wakeKey = KeyEvent.KEYCODE_BACK
            }
            return true
        }
        if (wakeKey != 0 && event.keyCode == wakeKey) {
            if (!down) wakeKey = 0
            return true
        }
        // Back with the controls up closes them; the next Back leaves the player.
        if (shown && event.keyCode == KeyEvent.KEYCODE_BACK) {
            if (chapterSnapMode) {
                if (!down) setChapterSnapMode(false)
                return true
            }
            if (!down) hideControls(force = true)
            return true
        }
        if (!shown && down) when (event.keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> { showControls(bar); return true }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER -> {
                wakeKey = event.keyCode
                if (player.playWhenReady) player.pause() else player.play()
                showControls(playPause)
                return true
            }
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_DPAD_DOWN -> { showControls(); return true }
        }
        if (shown) showControls(null) // any key keeps them up a while longer
        return super.dispatchKeyEvent(event)
    }

    // ---------- skip intro, as NuvioTV does it ----------
    // IntroDB (api.introdb.app, community timings by IMDb id, season and episode; no key, nothing personal sent) says where
    // an episode's intro, recap and credits are. Inside an intro or recap a "Skip intro" pill shows for 10 s, and OK
    // jumps to its end. The credits start, when known, is when Up next appears, rather than the last 4% guess.
    // ponytail: shows with IMDb ids only (anime episode ids under an IMDb show count); anime with no IMDb id
    // (AniSkip by MAL id) and films' credits aren't asked for.
    internal lateinit var skip: TextView
    internal var segments = emptyList<IntroSegment>()
    internal var introDbSegments = emptyList<IntroSegment>()
    internal var outroAt = 0L
    internal var introDbOutroAt = 0L
    internal var skipShownAt = 0L
    internal var skipVisibleMs = 0L
    internal var skipLastTickMs = 0L
    internal val skipped = mutableSetOf<IntroSegment>() // shown once and left alone, or skipped: not offered again this time
    internal val autoSkippedStarts = mutableSetOf<Long>() // prevents keyframe seekback from re-triggering auto-skip
    internal val skipTask = Runnable { checkSegments() }

    internal var introDbAsked = false
    internal var introDbFinished = false
    internal var autoFallbackDone = false
    internal var outroAutoSkipped = false





    // ---------- player controls ----------
    internal lateinit var controls: FrameLayout
    internal lateinit var bar: SeekBar
    internal lateinit var chapterPill: TextView
    internal lateinit var elapsed: TextView
    internal lateinit var length: TextView
    internal lateinit var playPause: TextView
    internal lateinit var audioButton: TextView
    internal lateinit var speedButton: TextView
    internal lateinit var speedCell: FrameLayout
    internal lateinit var trackStatus: TextView // "English  ·  Spanish subtitles", under the bar whenever the controls are up
    internal lateinit var nextCell: FrameLayout
    internal lateinit var playerLogo: ImageView
    internal lateinit var topName: TextView
    internal lateinit var pauseTitle: TextView
    internal lateinit var pauseInfo: LinearLayout
    internal lateinit var pauseFacts: TextView
    internal lateinit var pauseBadges: LinearLayout
    internal lateinit var subtitle: TextView // the year or S5 E2
    internal val buttonLabels = mutableMapOf<View, TextView>()
    internal var shown = false
    internal var wakeKey = 0
    internal var scrubTo = -1L
    internal var chapterSnapMode = false
    internal var markers = emptyList<Marker>()
    internal var mkvChapters = emptyList<MkvChapter>()
    internal var shownBadges = emptyList<PlayerBadge>()
    internal val hideTask = Runnable { hideControls() }
    internal val progressTask = Runnable { updateProgress() }
    internal val seekTask = Runnable { if (scrubTo >= 0) { player.seekTo(scrubTo); scrubTo = -1 } }





    /** Monochrome House Lights brand badge: custom vector marks for Dolby / DTS / Subtitles / Debrid, or crisp typographic lockups. */

    /** TorBox isometric 3D cube mark, drawn in [color]. */

    /** The Dolby double-D mark (two opposing D shapes), drawn in [color]. */

    /** A stylized three-bar DTS acoustic slash mark, drawn in [color]. */

    /** An icon of [size] dp in the middle of whatever it's drawn over (a button's circle). */



    /** Brings the controls up with [focus] focused (null: leaves focus where it is) and restarts the time to hide. */




    /** Moves the playing point by [by] ms; the seek itself waits until the presses stop (SEEK_SETTLE). */

    /** Whether this file can jump to another second. A seek in one that can't (no index, even by bitrate) lands on
     *  0:00, so it's refused with a word instead; once per source. */
    internal var toldUnseekable = false

    /** The source list for this video, from this second; the player closes, and a pick starts a new one. */
    /**
     * The source list over a paused player, not in its place: Back comes back to the same picture at once, with no
     * reload (a debrid link can expire meanwhile, and a file that can't seek would restart at 0:00). A source picked
     * there comes back in [onActivityResult] and plays from the same second.
     */
    internal var playAfterSources = false

    /** Back from the source list: the picked source at the same second, or the paused one as it was. */

    // ---------- playback options, after design/player-options-cinematic-minimal-glass.png ----------
    // A panel down the left over a darkening: the audio tracks, the subtitles (Off first), and Change stream with the
    // source playing, then the Sleep row. The chosen track has a tick; OK on another switches to it there and then. Back closes it.
    internal lateinit var options: FrameLayout
    internal lateinit var optionsBar: SeekBar
    internal lateinit var optionsElapsed: TextView
    internal lateinit var optionsLeft: TextView





    /** What's playing, in a few words: "English  ·  Spanish subtitles", or "English  ·  Subtitles off". */

    /** "English · Dolby Digital 5.1": the language, then the release's own name for the track or, for audio, its format. */
    /** Sets subtitle delay in milliseconds live on the renderer without reloading playback. */







    /** One choice as a row of pills (subtitle size, background box, picture fit); the picked one is in tungsten. */
    internal fun <T> pillRow(options: List<Pair<T, String>>, current: T, gap: Int = 5, pick: (T) -> Unit): LinearLayout {
        var chosen = current
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        val pills = options.mapIndexed { i, (value, label) ->
            text(label, SMALL, bold = true).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                rowFocus(8, rest = { if (chosen == value) rounded(0x3DF3D9B1.toInt(), 8) else glass(8) }) { has ->
                    setTextColor(if (has || chosen == value) TEXT else TEXT_2)
                }
                row.addView(this, LinearLayout.LayoutParams(0, dp(30), 1f).apply { if (i < options.lastIndex) marginEnd = dp(gap) })
            }
        }
        fun paint() = pills.forEachIndexed { i, pill ->
            val on = options[i].first == chosen
            pill.background = if (on) rounded(0x3DF3D9B1.toInt(), 8) else glass(8)
            pill.setTextColor(if (on) TUNGSTEN else TEXT_2)
        }
        pills.forEachIndexed { i, pill -> pill.setOnClickListener { chosen = options[i].first; pick(chosen); paint() } }
        paint()
        return row
    }

    /**
     * Fit, Zoom or Stretch. Media3 keeps the subtitles inside the video's frame, which Zoom makes larger than the screen,
     * so under Zoom they move onto the screen itself and stay readable; Fit and Stretch put them back.
     */


    override fun onPause() {
        paused = true
        if (::status.isInitialized) {
            main.removeCallbacks(tickTask)
            main.removeCallbacks(progressTask)
            main.removeCallbacks(skipTask)
            main.removeCallbacks(loadingTask)
            main.removeCallbacks(startTimeout)
            main.removeCallbacks(midStallTimeout)
            main.removeCallbacks(pauseScreenOffTask)
            main.removeCallbacks(seekTask)
            checkpoint.captureResumeOnPause(player.playWhenReady, isFinishing)
            player.pause()
            val durationMs = player.duration.takeIf { it > 0 } ?: item?.optJSONObject("state")?.optLong("duration") ?: 0L
            val canCommit = !isTrailer && watched && !player.isCurrentMediaItemLive && !isLiveType(type) &&
                !(episodic && !plausibleEpisode(durationMs))
            checkpoint.commitOnPause(canCommit, ::commitPauseCheckpoint)
        } else {
            checkpoint.captureResumeOnPause(playWhenReady = false, finishing = isFinishing)
        }
        super.onPause()
    }

    override fun onStop() {
        super.onStop()
        stopped = true
        if (!::status.isInitialized) return
        main.removeCallbacks(tickTask)
        main.removeCallbacks(progressTask)
        main.removeCallbacks(skipTask)
        main.removeCallbacks(loadingTask)
        // A paused source in the background shows no picture: timing it out would skip a good source.
        main.removeCallbacks(startTimeout)
        main.removeCallbacks(midStallTimeout)
        main.removeCallbacks(pauseScreenOffTask)
        main.removeCallbacks(seekTask)
        main.removeCallbacks(hideVolumeHudTask)
        player.pause()
    }


    override fun onDestroy() {
        resolvingStreams?.cancel()
        resolvingStreams = null
        closeInFlightOpened(markDestroyed = true)
        main.removeCallbacks(startTimeout)
        main.removeCallbacks(midStallTimeout)
        main.removeCallbacks(pauseScreenOffTask)
        opened?.close()
        opened = null
        main.removeCallbacks(loadingTask)
        main.removeCallbacks(extSubTask)
        main.removeCallbacks(hideUpNextTask)
        main.removeCallbacks(hideVolumeHudTask)
        speechVadProcessor.enabled = false
        mediaSession?.release()
        mediaSession = null
        if (::status.isInitialized) player.release()
        super.onDestroy()
    }

    internal companion object {
        const val SOURCES_REQUEST = 42
        const val TICK = 10_000L
        const val RESUME_SLACK = 10_000L // how far apart the saved and fresh resume points may be before it jumps
        const val SKIP = 10_000L // ms a Left/Right press on the bar moves
        const val SEEK_SETTLE = 600L // ms after the last skip before seeking
        const val SKIP_SHOWN = TimelineMarkers.SKIP_PROMPT_DURATION_MS // 6 s pause-aware auto-hide
        const val UP_NEXT_SHOWN = TimelineMarkers.UP_NEXT_PROMPT_DURATION_MS // 8 s auto-hide (EOF autoplay preserved)
        const val HIDE = 5_000L // ms the controls stay up while playing
        const val START_WAIT = 12_000L // ms for a source to show a picture before the next is tried (4K DV from debrid took 6 s)
        const val ADDON_SUB = "addon-subtitle" // the id an addon subtitle file is attached under
        const val SUB_WAIT = 2_000L // ms the start waits for the addon's subtitles
        const val RETRIES = 2
        const val RETRY_WAIT = 1_500L
    }
}

/** Tungsten playback progress over a dark track, with a warm-white knob on focus. */
internal class SeekBar(context: Context) : View(context) {
    internal var position = 0L
    internal var buffered = 0L
    internal var duration = 0L
    internal var markers = emptyList<Marker>()
    internal val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    internal val d = context.resources.displayMetrics.density

    var isIndeterminate = false
        set(value) {
            if (field == value) return
            field = value
            if (value) startPulse() else stopPulse()
            invalidate()
        }
    internal var pulseFraction = 0.5f
    internal var pulseAnimator: android.animation.ValueAnimator? = null

    init {
        if (android.os.Build.VERSION.SDK_INT < 28) {
            setLayerType(LAYER_TYPE_SOFTWARE, null)
        }
    }

    internal fun startPulse() {
        if (pulseAnimator?.isRunning == true) return
        pulseAnimator = android.animation.ValueAnimator.ofFloat(0.15f, 0.85f).apply {
            duration = 1100
            repeatMode = android.animation.ValueAnimator.REVERSE
            repeatCount = android.animation.ValueAnimator.INFINITE
            addUpdateListener {
                pulseFraction = it.animatedValue as Float
                invalidate()
            }
            start()
        }
    }

    internal fun stopPulse() {
        pulseAnimator?.cancel()
        pulseAnimator = null
        pulseFraction = 0.5f
    }

    override fun onDetachedFromWindow() {
        stopPulse()
        super.onDetachedFromWindow()
    }

    fun set(position: Long, buffered: Long, duration: Long) {
        this.position = position
        this.buffered = buffered
        this.duration = duration
        invalidate()
    }

    fun setMarkers(markers: List<Marker>) {
        this.markers = markers
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val knob = (if (isFocused) 9 else 6) * d
        val line = (if (isFocused) 4 else 3) * d
        val y = height / 2f
        fun x(t: Long) = knob + (width - 2 * knob) * (if (duration > 0) t.coerceIn(0, duration) / duration.toFloat() else 0f)
        fun stretch(to: Float, color: Int) {
            paint.color = color
            canvas.drawRoundRect(knob, y - line / 2, to, y + line / 2, line / 2, line / 2, paint)
        }
        if (isIndeterminate) {
            stretch(width - knob, 0x33F3EEE6)
            val trackW = width - 2 * knob
            val centerX = knob + trackW * pulseFraction
            val halfSpan = trackW * 0.22f
            paint.color = Screen.TUNGSTEN
            paint.setShadowLayer(6 * d, 0f, 0f, Screen.TUNGSTEN_GLOW)
            canvas.drawRoundRect((centerX - halfSpan).coerceAtLeast(knob), y - line / 2,
                (centerX + halfSpan).coerceAtMost(width - knob), y + line / 2, line / 2, line / 2, paint)
            paint.clearShadowLayer()
            return
        }
        // A light track: the dark one vanished over a dark picture.
        stretch(width - knob, 0x40F3EEE6)

        // Tint spans for Intro / Recap if present
        if (duration > 0) {
            paint.color = 0x33F3D9B1.toInt()
            for (m in markers) {
                val endMs = m.endMs
                if (endMs != null && endMs > m.timeMs) {
                    val x1 = x(m.timeMs)
                    val x2 = x(endMs)
                    if (x2 > x1) canvas.drawRect(x1, y - line / 2, x2, y + line / 2, paint)
                }
            }
        }

        stretch(x(buffered), 0x73F3EEE6)
        paint.setShadowLayer(4 * d, 0f, 0f, Screen.TUNGSTEN_GLOW)
        stretch(x(position), Screen.TUNGSTEN)
        paint.clearShadowLayer()

        // Marker ticks along the bar
        if (duration > 0 && markers.size > 1) {
            val gapHalf = 1.5f * d
            val tickHalf = 0.8f * d
            val tickExtra = if (isFocused) 2.5f * d else 1f * d
            for (m in markers) {
                if (m.timeMs > 0 && m.timeMs < duration) {
                    val mx = x(m.timeMs)
                    paint.color = 0xFF0E0C0A.toInt()
                    canvas.drawRect(mx - gapHalf, y - line / 2 - 1f, mx + gapHalf, y + line / 2 + 1f, paint)
                    paint.color = if (m.type != MarkerType.CHAPTER) Screen.TUNGSTEN else 0xCCF3EEE6.toInt()
                    canvas.drawRect(mx - tickHalf, y - line / 2 - tickExtra, mx + tickHalf, y + line / 2 + tickExtra, paint)
                }
            }
        }

        paint.color = Screen.TEXT
        if (duration > 0) canvas.drawCircle(x(position), y, knob, paint)
    }
}

/** Media3's resize mode for Settings' picture fit: Zoom fills the screen and crops, Stretch fills it and changes the shape. */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun resizeModeFor(fit: String) = when (fit) {
    "zoom" -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_ZOOM
    "stretch" -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FILL
    else -> androidx.media3.ui.AspectRatioFrameLayout.RESIZE_MODE_FIT
}

/**
 * The buffer's size limit for the memory Android gives Vesper ([maxHeap], bytes), or null for Media3's own (about 131 MB:
 * 10 to 17 s of a 4K remux). With the large heap (512 MB on most TV boxes) the buffer can use up to 200 MB, and
 * 250 MB stays free for decoders, pictures and screens. As NuvioTV does it.
 */
@androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
internal fun bufferBytesFor(maxHeap: Long): Int? {
    val mb = 1024L * 1024
    return (maxHeap - 160 * mb).coerceAtMost(350 * mb).takeIf { it > DefaultLoadControl.DEFAULT_VIDEO_BUFFER_SIZE }?.toInt()
}

/**
 * Centered frosted Stremio-Kai-style Volume HUD with 4-state speaker icon
 * (muted slash / 1-wave / 2-wave / 3-wave), white dot-progress bar, and % label.
 */
internal class VolumeHudView(context: Context) : LinearLayout(context) {
    internal val iconView = VolumeSpeakerView(context)
    internal val barView = VolumeDotBarView(context)
    internal val labelView = TextView(context).apply {
        setTextColor(0xF0FFFFFF.toInt())
        textSize = 13f
        typeface = android.graphics.Typeface.create(android.graphics.Typeface.DEFAULT, android.graphics.Typeface.BOLD)
        gravity = Gravity.CENTER
    }
    internal val d = context.resources.displayMetrics.density

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        val padH = (16 * d).toInt()
        val padV = (14 * d).toInt()
        setPadding(padH, padV, padH, padV)
        background = android.graphics.drawable.GradientDrawable().apply {
            setColor(0xC60E1016.toInt())
            cornerRadius = 16 * d
            setStroke((1 * d).toInt().coerceAtLeast(1), 0x1FFFFFFF)
        }
        elevation = 16 * d
        addView(iconView, LayoutParams((44 * d).toInt(), (44 * d).toInt()))
        addView(barView, LayoutParams(LayoutParams.MATCH_PARENT, (10 * d).toInt()).apply { topMargin = (10 * d).toInt() })
        addView(labelView, LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT).apply { topMargin = (6 * d).toInt() })
    }

    fun update(percent: Int, muted: Boolean) {
        val clamped = VolumeUi.clampPercent(percent)
        val tier = VolumeUi.tier(clamped, muted)
        iconView.tier = tier
        barView.fraction = if (muted || clamped <= 0) 0f else clamped / 100f
        labelView.text = VolumeUi.formatLabel(clamped, muted)
    }
}

internal class VolumeSpeakerView(context: Context) : View(context) {
    var tier: VolumeUi.VolumeTier = VolumeUi.VolumeTier.HIGH
        set(value) { field = value; invalidate() }

    internal val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    internal val bodyPath = android.graphics.Path()
    internal val arcRect = android.graphics.RectF()

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val s = minOf(width, height).toFloat() / 24f
        stroke.strokeWidth = 1.9f * s
        bodyPath.reset()
        bodyPath.moveTo(11f * s, 5f * s)
        bodyPath.lineTo(6f * s, 9f * s)
        bodyPath.lineTo(2f * s, 9f * s)
        bodyPath.lineTo(2f * s, 15f * s)
        bodyPath.lineTo(6f * s, 15f * s)
        bodyPath.lineTo(11f * s, 19f * s)
        bodyPath.close()
        canvas.drawPath(bodyPath, stroke)

        if (tier == VolumeUi.VolumeTier.MUTED) {
            canvas.drawLine(16f * s, 9f * s, 22f * s, 15f * s, stroke)
            canvas.drawLine(22f * s, 9f * s, 16f * s, 15f * s, stroke)
        } else {
            arcRect.set(10.5f * s, 8.3f * s, 15.8f * s, 15.7f * s)
            canvas.drawArc(arcRect, -45f, 90f, false, stroke)
            if (tier == VolumeUi.VolumeTier.MEDIUM || tier == VolumeUi.VolumeTier.HIGH) {
                arcRect.set(11.5f * s, 5.8f * s, 18.8f * s, 18.2f * s)
                canvas.drawArc(arcRect, -48f, 96f, false, stroke)
            }
            if (tier == VolumeUi.VolumeTier.HIGH) {
                arcRect.set(12.5f * s, 3.3f * s, 21.8f * s, 20.7f * s)
                canvas.drawArc(arcRect, -50f, 100f, false, stroke)
            }
        }
    }
}

internal class VolumeDotBarView(context: Context) : View(context) {
    var fraction: Float = 1f
        set(value) { field = value.coerceIn(0f, 1f); invalidate() }

    internal val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x38FFFFFF
        style = Paint.Style.FILL
    }
    internal val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }
    internal val d = context.resources.displayMetrics.density

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val cy = height / 2f
        val barH = 3.5f * d
        val r = barH / 2f
        val pad = 4f * d
        val left = pad
        val right = (width - pad).coerceAtLeast(left + 1f)
        val fillX = left + (right - left) * fraction
        canvas.drawRoundRect(left, cy - r, right, cy + r, r, r, trackPaint)
        if (fraction > 0f) {
            canvas.drawRoundRect(left, cy - r, fillX, cy + r, r, r, fillPaint)
        }
        canvas.drawCircle(fillX, cy, 4f * d, fillPaint)
    }
}
