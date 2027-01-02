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


internal fun PlayerActivity.loadInitialSources() {
    val rawSources = intent.getStringExtra("sources")
    if (!rawSources.isNullOrBlank()) {
        val parsed = runCatching {
            JSONArray(rawSources).objects().mapNotNull { Stream.from(it, supportsTorrentPlayback) }
        }.getOrDefault(emptyList())
        if (parsed.isNotEmpty()) {
            sourcesQueue.clear()
            sourcesQueue.addAll(parsed.map { PlaybackSource(it) })
            sourceIndex = 0
            openCurrentSource(resumePositionMs)
            return
        }
    }

    statusMessageState = getString(R.string.finding_sources)
    isBufferingState = true
    resolverCancel = StreamsResolver.resolve(
        context = this,
        type = type,
        videoId = videoId,
        metaId = metaId,
        authKey = authKey,
        titleName = titleName,
        onPreferredReady = { list ->
            if (sourcesQueue.isEmpty() && list.isNotEmpty()) {
                sourcesQueue.addAll(list)
                sourceIndex = 0
                openCurrentSource(resumePositionMs)
            }
        },
        onReady = { list ->
            if (sourcesQueue.isEmpty() && list.isNotEmpty()) {
                sourcesQueue.addAll(list)
                sourceIndex = 0
                openCurrentSource(resumePositionMs)
            } else if (list.isNotEmpty()) {
                val existingUrls = sourcesQueue.mapNotNull { it.stream.url ?: it.stream.torrent?.toString() }.toHashSet()
                val extras = list.filter { src ->
                    val k = src.stream.url ?: src.stream.torrent?.toString()
                    k != null && existingUrls.add(k)
                }
                if (extras.isNotEmpty()) sourcesQueue.addAll(extras)
            }
        },
        onFallback = {
            isBufferingState = false
            errorMessageState = getString(R.string.streams_none_playable)
        },
    )
}

internal fun PlayerActivity.openCurrentSource(positionMs: Long) {
    val attempt = sourcesQueue.getOrNull(sourceIndex) ?: return
    liveAutoSyncer.clear()
    speechVadProcessor?.enabled = false
    externalSubActiveState = false
    externalSubLinesState = emptyList()
    currentStream = attempt.stream
    isBufferingState = true
    errorMessageState = null
    statusMessageState = getString(if (attempt.stream.torrent != null) R.string.player_starting_torrent else R.string.player_loading_stream)

    val epPair = episodeNumbers(videoId)
    Screen.pool.execute {
        val res = runCatching { attempt.stream.open(this, epPair) { isDestroyed } }
        runOnUiThread {
            if (isDestroyed) {
                res.getOrNull()?.close()
                return@runOnUiThread
            }
            res.onFailure { err ->
                if (sourceIndex + 1 < sourcesQueue.size) {
                    sourceIndex++
                    openCurrentSource(positionMs)
                } else {
                    isBufferingState = false
                    errorMessageState = err.message ?: getString(R.string.player_open_failed)
                }
            }.onSuccess { opened ->
                openedSource?.close()
                openedSource = opened

                val externalApp = Settings.externalPlayer(this)
                if (externalApp != null) {
                    checkpoint.onHandOffStarted()
                    val extIntent = ExternalPlayer.intent(
                        url = opened.url,
                        title = titleName,
                        headers = opened.headers,
                        resumeMs = positionMs,
                        subtitle = null,
                        app = externalApp,
                    )
                    runCatching { externalPlayerLauncher.launch(extIntent) }
                        .onFailure {
                            checkpoint.onHandOffCancelled()
                            Toast.makeText(this, getString(R.string.player_external_failed), Toast.LENGTH_SHORT).show()
                        }
                    return@onSuccess
                }

                val httpFactory = DefaultHttpDataSource.Factory()
                    .setUserAgent(Http.userAgent)
                    .setConnectTimeoutMs(10_000)
                    .setReadTimeoutMs(opened.readTimeoutMs)
                    .setAllowCrossProtocolRedirects(true)
                    .apply {
                        if (opened.headers.isNotEmpty()) setDefaultRequestProperties(opened.headers)
                    }
                val dsFactory = DefaultDataSource.Factory(this, httpFactory)
                val extractors = DefaultExtractorsFactory().setMp3ExtractorFlags(Mp3Extractor.FLAG_DISABLE_ID3_METADATA)
                val mediaSourceFactory = DefaultMediaSourceFactory(dsFactory, extractors)
                currentMediaSourceFactory = mediaSourceFactory

                applyMediaItem(opened, attempt.stream, positionMs, playWhenReady = true, addonSub = selectedAddonSubtitleState)
                fetchAddonSubtitles(attempt.stream)
            }
        }
    }
}

internal fun PlayerActivity.applyMediaItem(opened: Opened, stream: Stream?, positionMs: Long, playWhenReady: Boolean, addonSub: Subtitle?) {
    val mediaSourceFactory = currentMediaSourceFactory ?: return
    val mediaItemBuilder = MediaItem.Builder().setUri(opened.url)
    if (stream?.url?.contains(".m3u8", ignoreCase = true) == true) {
        mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
    }
    if (addonSub != null) {
        val subConfig = MediaItem.SubtitleConfiguration.Builder(Uri.parse(addonSub.url))
            .setMimeType(addonSub.mimeType)
            .setLanguage(addonSub.lang)
            .setSelectionFlags(C.SELECTION_FLAG_DEFAULT)
            .build()
        mediaItemBuilder.setSubtitleConfigurations(listOf(subConfig))
    }
    initialReadyHandled = false
    finishedSaved = false
    userPaused = false
    playWhenReadyState = playWhenReady
    player.setMediaSource(mediaSourceFactory.createMediaSource(mediaItemBuilder.build()), positionMs.coerceAtLeast(0L))
    player.prepare()
    if (activityPaused) {
        pendingPlayOnResume = playWhenReady
        player.playWhenReady = false
    } else {
        pendingPlayOnResume = false
        player.playWhenReady = playWhenReady
        if (playWhenReady) player.play()
    }
}

internal fun PlayerActivity.pickBestSubtitleForLanguage(
    group: SmartSubtitlePicker.LanguageGroup,
    skipUrls: Set<String> = emptySet(),
    persistRemember: Boolean = true,
) {
    selectedSubLangCodeState = group.code
    subPickerBusyState = true
    subPickerStatusState = getString(R.string.player_sub_verifying)
    val releaseText = listOfNotNull(currentStream?.filename, currentStream?.title, titleName).joinToString(" ")
    val videoDurationMs = durationState
    val videoFps = player.videoFormat?.frameRate?.takeIf { it > 1f }?.toDouble()
    val refSubUrl = SmartSubtitlePicker.pickBestReference(
        allSubs = addonSubtitlesState,
        targetUrl = "",
        releaseText = releaseText,
        videoId = videoId,
        videoFps = videoFps,
    )?.url
    if (persistRemember) Settings.setTitleSubLang(this, metaId, group.code)
    Screen.pool.execute {
        val picked = SmartSubtitlePicker.pickBestVerified(
            cacheDir = cacheDir,
            candidates = group.candidates,
            releaseText = releaseText,
            videoId = videoId,
            videoDurationMs = videoDurationMs,
            videoFps = videoFps,
            skipUrls = skipUrls,
            referenceUrl = refSubUrl,
            allSubsForConsensus = addonSubtitlesState,
            titleName = titleName,
        )
        runOnUiThread {
            if (isDestroyed) return@runOnUiThread
            subPickerBusyState = false
            if (picked == null) {
                subPickerStatusState = getString(R.string.player_sub_none_verified)
            } else {
                triedSubUrlsState = skipUrls + picked.sourceUrl
                val syncTag = picked.resyncNote?.let { " \u00B7 $it" }.orEmpty()
                subPickerStatusState = "${group.name} \u00B7 ${picked.subtitle.addon} (${picked.cueCount})$syncTag"
                val preSynced = picked.resyncNote != null || picked.subtitle.matchType == "h"
                activateExternalSubtitle(picked.subtitle, picked.content, preSynced = preSynced)
            }
        }
    }
}

internal fun PlayerActivity.activateExternalSubtitle(sub: Subtitle, content: String, preSynced: Boolean = false) {
    selectedAddonSubtitleState = sub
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
    val cacheKey = "${currentStream?.url ?: videoId}|${sub.url}"
    liveAutoSyncer.loadExternal(content, cacheKey = cacheKey, curPosMs = pos, preSynced = preSynced)
    externalSubActiveState = liveAutoSyncer.hasExternalSub
    if (isPlayerInit()) {
        externalSubLinesState = liveAutoSyncer.activeLinesAt(pos)
        configureAutoSyncAnchor(player.currentTracks)
    }
}

internal fun PlayerActivity.deactivateExternalSubtitle() {
    selectedAddonSubtitleState = null
    liveAutoSyncer.clear()
    speechVadProcessor?.enabled = false
    externalSubActiveState = false
    externalSubLinesState = emptyList()
    activeEmbCueStartMs = -1L
    activeEmbCueText = ""
    triedAnchorIds.clear()
    currentAnchorId = null
    extShownSinceAnchor = 0
    lastExtShownText = ""
}

internal fun PlayerActivity.configureAutoSyncAnchor(tracks: Tracks) {
    if (!liveAutoSyncer.hasExternalSub || liveAutoSyncer.embeddedLocked) {
        speechVadProcessor?.enabled = false
        return
    }
    val textGroups = tracks.groups.filter { grp ->
        grp.type == C.TRACK_TYPE_TEXT &&
            (grp.getTrackFormat(0).id ?: grp.mediaTrackGroup.id) !in triedAnchorIds
    }
    val bestGroup = textGroups.maxByOrNull { grp ->
        val fmt = grp.getTrackFormat(0)
        val label = (fmt.label ?: "").lowercase(java.util.Locale.US)
        val lang = (fmt.language ?: "").lowercase(java.util.Locale.US)
        val mime = (fmt.sampleMimeType ?: "").lowercase(java.util.Locale.US)
        var score = 0
        if (mime.contains("pgs") || mime.contains("vobsub") || mime.contains("dvb")) score -= 500
        if ((fmt.selectionFlags and C.SELECTION_FLAG_FORCED) != 0 || "forced" in label || "signs" in label) score -= 200
        if ("sdh" in label || "hearing" in label) score -= 30
        if ("full" in label) score += 30
        if (lang == "en" || lang == "eng") score += 50
        score
    }
    // Enable speech-band Audio-VAD in parallel until Tier 1 locks or cache restored!
    speechVadProcessor?.enabled = liveAutoSyncer.appliedOffsetOrNull() == null
    if (bestGroup != null) {
        currentAnchorId = bestGroup.getTrackFormat(0).id ?: bestGroup.mediaTrackGroup.id
        anchorAttachedAtMs = System.currentTimeMillis()
        extShownSinceAnchor = 0
        lastExtShownText = ""
        trackSelector.parameters = trackSelector.buildUponParameters()
            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            .setOverrideForType(TrackSelectionOverride(bestGroup.mediaTrackGroup, 0))
            .build()
    } else {
        currentAnchorId = null
    }
}

internal fun PlayerActivity.fetchAddonSubtitles(stream: Stream) {
    val key = authKey ?: return
    val wantSubs = Settings.subtitleLanguages(this)
    val wantSubsCsv = wantSubs.joinToString(",")
    val openedSnap = openedSource
    Screen.pool.execute {
        val osHash = openedSnap?.let { SmartSubtitlePicker.computeOpenSubtitlesHash(it.url, it.headers) }
        val subAddons = runCatching {
            Stremio.addons(key).subtitleAddonsFor(type, videoId)
        }.getOrDefault(listOf(DEFAULT_OPENSUBTITLES_V3_ADDON).filter { it.serves("subtitles", type, videoId) })
        val completion = java.util.concurrent.ExecutorCompletionService<List<Subtitle>>(Screen.pool)
        val futures = subAddons.map { addon ->
            completion.submit {
                runCatching {
                    addon.subtitles(type, videoId, stream, osHash?.first, osHash?.second ?: 0L, wantSubs)
                }.getOrDefault(emptyList())
            }
        }
        val collected = mutableListOf<Subtitle>()
        collected += stream.subtitles
        val deadline = System.currentTimeMillis() + 12_000L
        repeat(futures.size) {
            val rem = (deadline - System.currentTimeMillis()).coerceAtLeast(0L)
            val done = completion.poll(rem, java.util.concurrent.TimeUnit.MILLISECONDS) ?: return@repeat
            collected += runCatching { done.get() }.getOrDefault(emptyList())
        }
        futures.forEach { it.cancel(true) }
        val subs = SmartSubtitlePicker.groupByLanguage(
            collected.distinctBy { it.url },
            wantSubsCsv,
        ).flatMap { it.candidates }
        runOnUiThread {
            if (!isDestroyed) {
                addonSubtitlesState = subs
                if (!autoAppliedTitleSub && selectedAddonSubtitleState == null) {
                    val remembered = Settings.titleSubLang(this@fetchAddonSubtitles, metaId)
                    if (remembered == "off" || !Settings.subtitles(this@fetchAddonSubtitles)) {
                        autoAppliedTitleSub = true
                    } else {
                        val prefCodes = if (remembered != null) {
                            listOf(SmartSubtitlePicker.normalizeLang(remembered).first)
                        } else {
                            wantSubsCsv.split(',', ';')
                                .map { SmartSubtitlePicker.normalizeLang(it.trim()).first }
                                .filter { it.isNotEmpty() && it != "und" }
                        }
                        val embeddedMatch = currentTracksState.groups.firstOrNull { g ->
                            g.type == C.TRACK_TYPE_TEXT && g.getTrackFormat(0).language?.let { lang ->
                                SmartSubtitlePicker.normalizeLang(lang).first in prefCodes
                            } == true
                        }
                        if (embeddedMatch != null) {
                            autoAppliedTitleSub = true
                            trackSelector.parameters = trackSelector.buildUponParameters()
                                .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                                .setOverrideForType(TrackSelectionOverride(embeddedMatch.mediaTrackGroup, 0))
                                .build()
                        } else {
                            val activeEmbLang = if (remembered != null) {
                                null
                            } else {
                                currentTracksState.groups
                                    .firstOrNull { it.type == C.TRACK_TYPE_TEXT && it.isSelected }
                                    ?.getTrackFormat(0)
                                    ?.language
                            }
                            val grp = SmartSubtitlePicker.pickAutoSubtitleGroup(
                                langGroups = SmartSubtitlePicker.groupByLanguage(subs, wantSubsCsv),
                                preferredLangsCsv = wantSubsCsv,
                                rememberedSubLang = remembered,
                                activeEmbeddedLang = activeEmbLang,
                            )
                            autoAppliedTitleSub = true
                            if (grp != null) {
                                pickBestSubtitleForLanguage(grp, emptySet(), persistRemember = false)
                            }
                        }
                    }
                }
            }
        }
    }
}

internal fun PlayerActivity.loadLibraryAndSegments() {
    val key = authKey ?: return
    Screen.pool.execute {
        val lib = runCatching {
            Stremio.library(key, listOf(metaId)).firstOrNull()
                ?: Stremio.savedLibrary(key)?.firstOrNull { it.optString("_id") == metaId }
        }.getOrNull()
        runOnUiThread { libraryItem = lib }

        if (type != "movie" && videos.isEmpty()) {
            val loadedMeta = runCatching {
                Stremio.addons(key).meta(type, metaId)
            }.getOrNull()
            if (loadedMeta != null && loadedMeta.videos.isNotEmpty()) {
                runOnUiThread {
                    if (!isDestroyed) {
                        videos = loadedMeta.videos
                        episodeLabelState = buildEpisodeLabel(videoId, loadedMeta.videos, episodeLabelState)
                    }
                }
            }
        }

        val ep = introDbEpisode(metaId, videoId, videos)
        if (ep != null) {
            val url = "https://api.introdb.app/segments?imdb_id=${ep.first}&season=${ep.second}&episode=${ep.third}"
            val raw = Http.savedAnswer(url) ?: runCatching { Http.get(url, keep = true, timeoutMs = 4_000) }.getOrNull()
            if (raw != null) {
                val markers = parseIntroDbMarkers(raw)
                runOnUiThread { timelineMarkersState = markers }
            }
        }
        runOnUiThread { introDbResolved = true }
    }
}

internal fun PlayerActivity.parseIntroDbMarkers(raw: String): List<Marker> = runCatching {
    val json = JSONObject(raw)
    val out = mutableListOf<Marker>()
    fun add(key: String, title: String, type: MarkerType) {
        json.optJSONObject(key)?.let { seg ->
            val start = seg.optLong("start_ms", -1L).takeIf { it >= 0L }
                ?: seg.optDouble("start_sec", -1.0).takeIf { it >= 0.0 }?.let { (it * 1000.0).toLong() }
                ?: -1L
            val end = seg.optLong("end_ms", -1L).takeIf { it >= 0L }
                ?: seg.optDouble("end_sec", -1.0).takeIf { it >= 0.0 }?.let { (it * 1000.0).toLong() }
                ?: -1L
            if (start >= 0L && end > start) out += Marker(start, title, type, end)
        }
    }
    add("intro", "Intro", MarkerType.INTRO)
    add("recap", "Recap", MarkerType.RECAP)
    add("outro", "Credits", MarkerType.CREDITS)
    out
}.getOrDefault(emptyList())

internal fun PlayerActivity.buildEpisodeLabel(videoId: String, videos: List<Video>, fallback: String?): String? {
    val ep = videos.firstOrNull { it.id == videoId }
    if (ep != null) {
        return if (ep.title.isNotBlank()) "S${ep.season} \u00B7 E${ep.episode} \u2014 ${ep.title}"
        else "S${ep.season} \u00B7 E${ep.episode}"
    }
    if (!fallback.isNullOrBlank()) return fallback
    val nums = episodeNumbers(videoId) ?: return null
    return "S${nums.first} \u00B7 E${nums.second}"
}

internal fun PlayerActivity.nextEpisode(onlyAired: Boolean = true): Video? {
    if (videos.isEmpty()) return null
    val epNums = episodeNumbers(videoId)
    val current = videos.firstOrNull { it.id == videoId }
        ?: epNums?.let { (s, e) -> videos.firstOrNull { it.season == s && it.episode == e } }
        ?: return null
    val next = Library.nextEpisode(videos, current) ?: return null
    return if (onlyAired && !isEpisodeAired(next.released)) null else next
}

internal fun PlayerActivity.previousEpisode(): Video? {
    val idx = videos.indexOfFirst { it.id == videoId }
    return if (idx > 0) videos[idx - 1] else null
}

internal fun PlayerActivity.playEpisode(ep: Video, binge: Boolean = true) {
    if (!finishedSaved) saveProgress(ended = false)
    val epLabel = listOfNotNull(episodeNumber(ep.season, ep.episode), ep.title.takeIf { it.isNotBlank() }).joinToString(" \u00B7 ")
    startActivity(
        Intent(this, PlayerActivity::class.java)
            .putExtras(intent)
            .putExtra("videoId", ep.id)
            .putExtra("episode", epLabel)
            .putExtra("binge", binge)
            .apply {
                removeExtra("sources")
                removeExtra("resumeAt")
            }
    )
    finish()
}

internal fun PlayerActivity.saveProgress(ended: Boolean) {
    if (isTrailer || isLiveType(type)) return
    if (!ended && finishedSaved) return
    val key = authKey ?: return
    val dur = if (isPlayerInit()) player.duration.coerceAtLeast(0L) else 0L
    val pos = if (isPlayerInit()) player.currentPosition.coerceAtLeast(0L) else resumePositionMs
    if (dur <= 0L) return

    val item = libraryItem ?: Library.newItem(metaId, type, titleName, intent.getStringExtra("poster"))
    val snapshot = JSONObject(item.toString())
    val effectivePos = if (ended) dur else pos
    Library.record(snapshot, videoId, effectivePos, dur, 0L)
    if (ended || pos >= dur * 0.9) {
        Library.stopped(snapshot, nextEpisode(onlyAired = false)?.id)
        finishedSaved = true
    }
    libraryItem = snapshot
    Screen.pool.execute {
        runCatching {
            val dupes = Library.staleDuplicatesToClear(Stremio.savedLibrary(key).orEmpty(), snapshot)
            Stremio.saveLibrary(key, listOf(snapshot) + dupes)
        }
    }
}

internal fun PlayerActivity.buildPipParams(): PictureInPictureParams? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return null
    val fmt = if (isPlayerInit()) player.videoFormat else null
    val ratio = if (fmt != null && fmt.width > 0 && fmt.height > 0) {
        val raw = fmt.width.toFloat() / fmt.height.toFloat()
        val clamped = raw.coerceIn(0.42f, 2.39f)
        Rational((clamped * 1000f).toInt(), 1000)
    } else {
        Rational(16, 9)
    }
    val builder = PictureInPictureParams.Builder().setAspectRatio(ratio)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setAutoEnterEnabled(isPlayerInit() && player.isPlaying)
    }
    return builder.build()
}

internal fun PlayerActivity.enterPip() {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
    val params = buildPipParams() ?: return
    val lp = window.attributes
    if (lp.screenBrightness >= 0f) {
        lp.screenBrightness = WindowManager.LayoutParams.BRIGHTNESS_OVERRIDE_NONE
        window.attributes = lp
    }
    runCatching { enterPictureInPictureMode(params) }
}
