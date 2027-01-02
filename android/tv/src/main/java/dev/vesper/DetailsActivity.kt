package dev.vesper

import dev.vesper.tv.R

import android.content.Intent
import android.content.SharedPreferences
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone



// A title stays in place over its art; episodes and related titles open over the same scene.
class DetailsActivity : Screen() {
    internal val type by lazy { intent.getStringExtra("type") ?: "movie" }
    internal val libraryId by lazy { intent.getStringExtra("libraryId") ?: intent.getStringExtra("id")!! }
    internal val metaId by lazy { metadataId(intent.getStringExtra("id")!!, intent.getStringExtra("videoId")) }
    internal val name by lazy { intent.getStringExtra("name") ?: "" }
    internal val poster by lazy { intent.getStringExtra("poster") }
    internal val initialArt by lazy { intent.getStringExtra("background") }

    internal lateinit var key: String
    override val backdrop get() = heroArt
    internal lateinit var root: FrameLayout
    internal lateinit var hero: FrameLayout
    internal lateinit var heroArt: ImageView
    internal lateinit var guide: FrameLayout
    internal lateinit var guideRows: LinearLayout
    internal lateinit var seasonStrip: LinearLayout
    internal var seasonButtons = emptyMap<Int, TextView>()
    internal lateinit var previewImage: ImageView
    internal lateinit var previewTitle: TextView
    internal lateinit var previewFacts: TextView
    internal lateinit var previewAbout: TextView
    internal lateinit var previewProgress: FrameLayout
    internal lateinit var similarOverlay: FrameLayout
    internal var similarFirst: View? = null
    internal lateinit var buttonRow: LinearLayout
    internal val castChips = mutableListOf<View>()
    internal lateinit var filmographyOverlay: FrameLayout
    internal var filmographyOpen = false
    internal var filmographyFirst: View? = null
    internal var lastFocusedActor: View? = null
    internal lateinit var listButton: TextView
    internal lateinit var playButton: TextView
    internal lateinit var infoButton: TextView
    internal var trailerButton: TextView? = null
    internal var startOverButton: TextView? = null
    internal lateinit var infoOverlay: FrameLayout
    internal var guideOpen = false
    internal var similarOpen = false
    internal var infoOpen = false
    internal var heroNeedsRefresh = false

    internal fun overlays() = DetailsOverlayState(guideOpen, infoOpen, similarOpen, filmographyOpen)

    internal fun anyOverlayOpen() = overlays().anyOpen
    internal val infoCastCards = mutableListOf<View>()
    internal var storyScrollView: ScrollView? = null
    internal var richCast: List<CastMember> = emptyList()
    internal var castStripSlot: FrameLayout? = null
    internal var selectedSeason = 1
    internal var episodeRows = emptyList<View>()
    internal var meta: Meta? = null
    internal val episodic get() = hasEpisodes(type, meta?.videos)
    internal var item: JSONObject? = null // the title's library item: progress and whether it's in My List
    internal var itemChangedHere = false
    internal var savingEdit = false
    internal var similarRequested = false
    internal var imdbTrailers: List<Stream> = emptyList()
    internal var trailerRequested = false
    internal var certificate: String? = null
    internal var certificateRequested = false
    internal var letterboxdScore: String? = null
    internal var letterboxdRequested = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        key = authKey ?: return finish()
        val artWidth = resources.displayMetrics.widthPixels
        heroArt = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; alpha = 0f }
        hero = FrameLayout(this).apply { clipChildren = false }
        root = FrameLayout(this).apply {
            clipChildren = false
            addView(hero, FrameLayout.LayoutParams(-1, -1))
            addView(TextClock(this@DetailsActivity).apply {
                format12Hour = "h:mm a"
                format24Hour = "HH:mm"
                textSize = SMALL
                setTextColor(TEXT_2)
                typeface = text("", SMALL).typeface
            }, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(36); rightMargin = dp(PAD)
            })
            val (loading, loadingText) = loadingOverlay()
            loadingView = loading
            loadingStatus = loadingText
            addView(loadingView, FrameLayout.LayoutParams(-1, -1))
        }
        setWindowed(root, heroArt)

        // The art arrives: a touch close, settling back as the page opens (a transform only, no redraw of the art).
        (initialArt ?: poster)?.let { Images.load(it, heroArt, artWidth, urgent = true) {
            heroArt.alpha = 1f; heroArt.scaleX = ARRIVE; heroArt.scaleY = ARRIVE
            heroArt.enter(ART_MS).scaleX(1f).scaleY(1f).start()
            refrost()
        } }

        fun show(m: Meta) {
            meta = m
            val art = m.background ?: initialArt ?: poster
            if (heroArt.tag != art) Images.load(art, heroArt, artWidth, urgent = true) {
                heroArt.enter().alpha(1f).start()
                refrost()
            }
            richCast = m.castMembers
            certificate = m.certification ?: certificate
            val wasGuide = guideOpen // fresh details can land while the guide is open: rebuild it open, as onRestart does
            if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(m)
            if (hasEpisodes(type, m.videos) && m.videos.isNotEmpty()) { buildGuide(m.videos); if (wasGuide) showGuide() }
            if (!hasEpisodes(type, m.videos) && !similarRequested) { similarRequested = true; loadSimilar() }
            loadRichCast()
            if (!certificateRequested && certificate == null && m.id.startsWith("tt")) {
                certificateRequested = true
                background<String?>({ imdbCertificate(m.id) }) { r ->
                    val resolved = r.getOrNull()
                    if (resolved != null && resolved != certificate) {
                        certificate = resolved
                        if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(meta)
                    }
                }
            }
            if (!letterboxdRequested && Settings.wantsLetterboxd(this, type, m.id)) {
                letterboxdRequested = true
                letterboxdScore = knownLetterboxd(m.id)
                val key = Settings.mdblistKey(this)
                background({ letterboxd(m.id, key, fresh = true) }) { r ->
                    val score = r.getOrNull()
                    if (score != null && score != letterboxdScore) {
                        letterboxdScore = score
                        if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(meta)
                    }
                }
            }
            if (!trailerRequested && m.id.startsWith("tt")) {
                trailerRequested = true
                background({ imdbTrailerStreams(m.id) }) { r ->
                    val resolved = r.getOrDefault(emptyList())
                    if (resolved.isNotEmpty()) {
                        val hadTrailer = m.trailerStreams.isNotEmpty() || m.trailerYtId != null || imdbTrailers.isNotEmpty()
                        imdbTrailers = resolved
                        if (!hadTrailer) {
                            if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(meta)
                        }
                    }
                }
            }
        }
        background({
            (Stremio.savedAddons(key) ?: Stremio.addons(key)).savedMeta(type, metaId, episodes = true) to Stremio.savedLibrary(key)?.firstOrNull { it.optString("_id") == libraryId }
        }) { result ->
            result.getOrNull()?.let { (saved, libraryItem) ->
                if (!itemChangedHere && item == null && libraryItem != null) {
                    item = libraryItem
                    if (meta != null) {
                        if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(meta)
                    }
                }
                if (meta == null) saved?.let(::show)
            }
        }
        background({ Stremio.addons(key).meta(type, metaId, together = true, reportFailure = true, episodes = true) }) { result ->
            val fresh = result.getOrNull()
            if (fresh != null) show(fresh)
            else if (meta == null) {
                val failure = result.exceptionOrNull()?.let(::failureOf) ?: Failure.MISSING
                FailureLog.record(FailureLog.Operation.DETAILS, failure)
                showHero(null, failure)
            }
        }
        background({ Stremio.library(key, listOf(libraryId)).firstOrNull() }) { result ->
            if (!itemChangedHere && !savingEdit) {
                val loaded = result.getOrNull()
                if (loaded != null) item = loaded
                if (meta != null) {
                    if (anyOverlayOpen()) {
                        if (loaded != null) heroNeedsRefresh = true
                    } else {
                        showHero(meta)
                    }
                }
            }
        }
    }


    internal fun isHeroInit() = ::hero.isInitialized
    internal fun isGuideInit() = ::guide.isInitialized
    internal fun isGuideRowsInit() = ::guideRows.isInitialized
    internal fun isSeasonStripInit() = ::seasonStrip.isInitialized
    internal fun isPreviewImageInit() = ::previewImage.isInitialized
    internal fun isPreviewTitleInit() = ::previewTitle.isInitialized
    internal fun isPreviewFactsInit() = ::previewFacts.isInitialized
    internal fun isPreviewAboutInit() = ::previewAbout.isInitialized
    internal fun isPreviewProgressInit() = ::previewProgress.isInitialized
    internal fun isSimilarOverlayInit() = ::similarOverlay.isInitialized
    internal fun isButtonRowInit() = ::buttonRow.isInitialized
    internal fun isFilmographyOverlayInit() = ::filmographyOverlay.isInitialized
    internal fun isListButtonInit() = ::listButton.isInitialized
    internal fun isPlayButtonInit() = ::playButton.isInitialized
    internal fun isInfoButtonInit() = ::infoButton.isInitialized
    internal fun isInfoOverlayInit() = ::infoOverlay.isInitialized
    internal fun isLoadingViewInit() = ::loadingView.isInitialized

    // ---------- shared ----------

    internal var resolvingStreams: Cancellable? = null
    internal lateinit var loadingView: FrameLayout
    internal lateinit var loadingStatus: TextView

    internal fun cancelStreamResolution() {
        resolvingStreams?.cancel()
        resolvingStreams = null
        if (::loadingView.isInitialized) loadingView.visibility = View.GONE
    }

    internal fun playTrailer(m: Meta) {
        if (resolvingStreams != null) return
        val ready = m.trailerStreams + imdbTrailers
        if (ready.isNotEmpty()) {
            startTrailerPlayer(m, ready)
            return
        }
        if (!m.id.startsWith("tt")) {
            openExternalTrailer(m.trailerYtId)
            return
        }
        var canceled = false
        resolvingStreams = object : Cancellable { override fun cancel() { canceled = true } }
        loadingStatus.text = getString(R.string.loading_trailer)
        loadingView.visibility = View.VISIBLE
        loadingView.isFocusable = true
        loadingView.bringToFront()
        loadingView.requestFocus()
        background({ imdbTrailerStreams(m.id) }) { result ->
            if (canceled) return@background
            cancelStreamResolution()
            val streams = result.getOrDefault(emptyList())
            if (streams.isNotEmpty()) {
                imdbTrailers = streams
                startTrailerPlayer(m, streams)
            } else {
                openExternalTrailer(m.trailerYtId)
            }
        }
    }

    internal fun startTrailerPlayer(m: Meta, streams: List<Stream>) {
        startActivity(Intent(this, PlayerActivity::class.java)
            .putExtra("type", type)
            .putExtra("id", metaId)
            .putExtra("libraryId", libraryId)
            .putExtra("videoId", "$metaId:trailer")
            .putExtra("name", m.name.ifBlank { name })
            .putExtra("poster", m.poster ?: poster)
            .putExtra("background", m.background)
            .putExtra("logo", m.logo)
            .putExtra("isTrailer", true)
            .putExtra("trailerYtId", m.trailerYtId)
            .putExtra("sources", org.json.JSONArray(streams.map { it.toJson() }).toString()))
    }

    internal fun openExternalTrailer(ytId: String?) {
        val id = ytId?.takeIf { it.isNotBlank() } ?: return
        val opened = runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("vnd.youtube:$id")))
        }.isSuccess
        if (!opened && runCatching {
            startActivity(Intent(Intent.ACTION_VIEW, android.net.Uri.parse("https://www.youtube.com/watch?v=$id")))
        }.isFailure) choose(getString(R.string.action_trailer), listOf(getString(R.string.action_ok)), getString(R.string.trailer_no_app)) {}
    }

    internal fun openSources(videoId: String, startOver: Boolean, next: String? = null, label: String? = null, pick: Boolean = false) {
        if (resolvingStreams != null) return
        val m = meta
        val video = m?.videos?.firstOrNull { it.id == videoId }
        val nextId = next ?: if (m != null && video != null) Library.nextEpisode(m.videos, video)?.id else null
        val short = label ?: video?.let { "S${it.season} E${it.episode}" }
        val resumeAt = if (startOver) 0L else item?.let { Library.resumeAt(it, videoId) } ?: 0L
        val intent = Intent(this, StreamsActivity::class.java)
            .putExtra("type", type).putExtra("id", metaId).putExtra("libraryId", libraryId).putExtra("name", m?.name ?: name).putExtra("poster", m?.poster ?: poster)
            .putExtra("videoId", videoId).putExtra("nextVideoId", nextId).putExtra("startOver", startOver).putExtra("pick", pick)
            .putExtra("background", m?.background)
            .putExtra("label", listOfNotNull(m?.name ?: name, short).joinToString("  ·  "))
            // For the sources page: the title's logo, the episode's still and "S1 E3 · OutKast".
            .putExtra("logo", m?.logo).putExtra("still", video?.thumbnail).putExtra("runtime", m?.runtime)
            .putExtra("blurStill", Settings.blurThumbnails(this) && video != null && video.id !in Library.watched(item, m?.videos.orEmpty()))
            .putExtra("episode", video?.let { v -> listOfNotNull("S${v.season} E${v.episode}", v.title.takeIf { it.isNotBlank() }).joinToString("  ·  ") })
            .apply { if (shouldIncludeResumeAtExtra(resumeAt, startOver)) putExtra("resumeAt", resumeAt) }

        if (pick || Settings.alwaysList(this)) {
            startActivity(intent)
            return
        }

        startActivity(Intent(this, PlayerActivity::class.java).putExtras(intent))
    }

    override fun onPause() {
        cancelStreamResolution()
        super.onPause()
    }

    // Back from the player: progress, the resume point and My List may have changed.
    override fun onRestart() {
        super.onRestart()
        background({ runCatching { Stremio.library(key, listOf(libraryId)).firstOrNull() }.getOrNull()
            ?: Stremio.savedLibrary(key)?.firstOrNull { it.optString("_id") == libraryId } }) { result ->
            item = result.getOrNull() ?: item
            val wasGuide = guideOpen
            if (shouldCloseInfoOnRestart(infoOpen, filmographyOpen)) {
                root.removeView(infoOverlay)
                infoOpen = false
                storyScrollView = null
            }
            hero.visibility = if (shouldShowHero(overlays())) View.VISIBLE else View.INVISIBLE
            if (anyOverlayOpen()) {
                heroNeedsRefresh = true
            } else {
                showHero(meta)
            }
            meta?.videos?.takeIf { episodic && it.isNotEmpty() }?.let(::buildGuide)
            if (wasGuide) showGuide()
        }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            if (event.keyCode == KeyEvent.KEYCODE_BACK && resolvingStreams != null) {
                cancelStreamResolution()
                return true
            }
            if (guideOpen) {
                val focused = currentFocus
                if (focused in seasonButtons.values) when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> { episodeRows.firstOrNull()?.requestFocus(); return true }
                    KeyEvent.KEYCODE_DPAD_UP -> return true
                }
                val at = episodeRows.indexOf(focused)
                if (at >= 0) when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_DPAD_RIGHT -> return true
                    KeyEvent.KEYCODE_DPAD_UP -> if (at == 0) { seasonButtons[selectedSeason]?.requestFocus(); return true }
                    KeyEvent.KEYCODE_DPAD_DOWN -> if (at == episodeRows.lastIndex) return true
                }
            } else if (filmographyOpen && event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                hideFilmography()
                return true
            } else if (similarOpen && event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                hideSimilar()
                return true
            } else if (infoOpen && !filmographyOpen) {
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                    if (currentFocus === storyScrollView && infoCastCards.isNotEmpty()) {
                        val sv = storyScrollView
                        if (sv != null && sv.canScrollVertically(1)) {
                            sv.smoothScrollBy(0, dp(96))
                            return true
                        }
                        infoCastCards.first().requestFocus()
                        return true
                    }
                } else if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    if (currentFocus?.let { v -> infoCastCards.any { it === v || isInside(v, it) } } == true &&
                        storyScrollView?.isFocusable == true) {
                        storyScrollView?.requestFocus()
                        return true
                    }
                }
            } else if (!infoOpen && !similarOpen && !filmographyOpen && currentFocus?.let { v -> castChips.any { it === v || isInside(v, it) } } == true) {
                val chipIndex = castChips.indexOfFirst { it === currentFocus || isInside(currentFocus!!, it) }
                when (event.keyCode) {
                    KeyEvent.KEYCODE_DPAD_DOWN -> { playButton.requestFocus(); return true }
                    KeyEvent.KEYCODE_DPAD_UP -> return true
                    KeyEvent.KEYCODE_DPAD_LEFT -> if (chipIndex == 0) return true
                    KeyEvent.KEYCODE_DPAD_RIGHT -> if (chipIndex == castChips.lastIndex) return true
                }
            } else if (!infoOpen && !similarOpen && !filmographyOpen &&
                currentFocus?.let { (::playButton.isInitialized && it === playButton) || (::buttonRow.isInitialized && isInside(it, buttonRow)) } == true) {
                if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    castChips.firstOrNull()?.requestFocus()
                    return true
                } else if (event.keyCode == KeyEvent.KEYCODE_DPAD_LEFT && ::playButton.isInitialized && currentFocus === playButton) {
                    return true
                } else if (event.keyCode == KeyEvent.KEYCODE_DPAD_RIGHT && ::buttonRow.isInitialized &&
                    currentFocus === (0 until buttonRow.childCount).map { buttonRow.getChildAt(it) }.lastOrNull { it.visibility == View.VISIBLE && it.isFocusable }) {
                    return true
                }
            }
            if (!infoOpen && !similarOpen && !filmographyOpen && event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN &&
                currentFocus?.let { isInside(it, hero) } == true &&
                (if (episodic) ::guide.isInitialized else ::similarOverlay.isInitialized)) {
                if (episodic) showGuide() else showSimilar()
                return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onBackPressed() {
        when {
            filmographyOpen -> hideFilmography()
            infoOpen -> hideInfo()
            guideOpen -> hideGuide()
            similarOpen -> hideSimilar()
            else -> super.onBackPressed()
        }
    }

    internal companion object {
        const val GUIDE_ART = 0.45f // the film's brightness behind the episode guide
    }
}

