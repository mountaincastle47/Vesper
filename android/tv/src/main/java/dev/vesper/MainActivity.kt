package dev.vesper

import dev.vesper.tv.R

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.text.TextUtils
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewTreeObserver
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import android.widget.TextClock
import org.json.JSONObject

class MainActivity : Screen() {
    /** [label] names a page in intents and saved answers; [words] is what the top bar shows. */
    /** A page in the top bar: the five fixed ones, then one per other catalog type the add-ons list ([Page.of]). */
    internal class Page private constructor(val label: String, val words: Int, val type: String? = null) {
        companion object {
            val HOME = Page("Home", R.string.tab_home)
            val DISCOVER = Page("Discover", R.string.tab_discover)
            val SHOWS = Page("Shows", R.string.tab_shows)
            val MOVIES = Page("Movies", R.string.tab_movies)
            val LIVE = Page("Live", R.string.tab_live)
            val LIBRARY = Page("My Vesper", R.string.tab_my_list)
            val fixed = listOf(HOME, DISCOVER, SHOWS, MOVIES, LIVE, LIBRARY)
            internal val byType = mutableMapOf<String, Page>()
            // warmPages asks for pages off the main thread: one lock, so a type never gets two pages (two tabs).
            fun of(type: String) = synchronized(byType) { byType.getOrPut(type) { Page(type, 0, type) } }
            fun find(label: String?) = fixed.firstOrNull { it.label == label } ?: synchronized(byType) { byType[label] }
        }
    }
    internal enum class Mode { CINEMA, BROWSE }
    internal enum class ListFilter { ALL, MOVIES, SHOWS }
    internal enum class ListSort(val label: Int) {
        RECENT(R.string.list_sort_recent), NAME(R.string.list_sort_name), UNWATCHED(R.string.list_sort_unwatched)
    }

    internal lateinit var profile: Profile
    override val backdrop get() = art
    internal lateinit var scroller: ScrollView
    internal lateinit var content: LinearLayout
    internal lateinit var header: FrameLayout
    internal var updateDot: View? = null
    internal lateinit var genreStrip: HorizontalScrollView
    internal val genreChips = mutableMapOf<String?, TextView>()
    internal val listFilterChips = mutableMapOf<ListFilter, TextView>()
    internal lateinit var listSortChip: TextView
    internal var lastListChip: TextView? = null
    internal val navItems = mutableMapOf<Page, TextView>()
    internal var page = Page.HOME
    internal val Page.isCatalog get() = this == Page.SHOWS || this == Page.MOVIES || type != null
    internal val Page.hasGenreShortcuts get() = this == Page.SHOWS || this == Page.MOVIES
    internal val Page.polishedRail get() = this == Page.HOME || hasGenreShortcuts
    internal val held get() = rows.any { it.rail.held }
    /** One row of cards under the focused title's art: every page but My Vesper's and Discover's grids. */
    internal val Page.isBrowse get() = this == Page.HOME || isCatalog || this == Page.LIVE
    /** A grid of large posters under the focused title's art: My Vesper and Discover. */
    internal val Page.isGrid get() = this == Page.LIBRARY || this == Page.DISCOVER
    internal var discover = DiscoverQuery()
    internal var discoverLoaded = false // the profile's saved choice has been read
    internal val discoverChips = mutableListOf<TextView>()
    internal var pageWarning: View? = null
    internal lateinit var warningHost: FrameLayout
    internal var mode = Mode.BROWSE
    internal var library: List<JSONObject> = emptyList()
    // ponytail: row answers this session, including their catalogs; unbounded, but a few hundred titles per page.
    internal val answers = java.util.concurrent.ConcurrentHashMap<String, List<Pair<List<Meta>, Boolean>>>()
    internal var genre: String? = null
    internal var jumpTo: String? = null // a chip's row that wasn't made yet when OK was pressed
    internal var listFilter = ListFilter.ALL
    internal var listSort = ListSort.RECENT
    internal var listGenre: String? = null // My Vesper's Genre and Year chips; null is All
    internal var listDecade: Int? = null
    internal var listYear: Int? = null
    internal var librarySlot: FrameLayout? = null
    internal var listBuild = 0
    internal lateinit var listShade: View
    internal var listPosterWidth = 0
    internal var search: ImageView? = null
    internal val rows = mutableListOf<Row>()
    internal var focusedSomething = false
    internal val fillingListDetails = mutableSetOf<String>()
    internal val metas = mutableMapOf<String, Meta>() // full details, cached with fetch time for series TTL refresh
    internal val metaFetchedAt = mutableMapOf<String, Long>()

    internal fun cacheMeta(id: String, meta: Meta, fetchedAtMs: Long = System.currentTimeMillis()) {
        metas[id] = meta
        metaFetchedAt[id] = fetchedAtMs
    }

    // The art, at full strength and full bleed, over the previous title's art while it crossfades in.
    internal lateinit var art: ImageView
    internal lateinit var artBack: ImageView
    // Not glass: a light darkening of the art's top edge while the top bar shows. The left and bottom shades are painted
    // into the art itself ([shaded]).
    internal lateinit var topShade: View

    // A chevron in the right margin while the row the remote is in has more cards past the screen's edge.
    internal lateinit var moreHint: ImageView
    internal lateinit var nextRowHint: TextView
    internal lateinit var cardCaption: TextView
    internal lateinit var cardUnderline: View
    internal val captionAnchor = Rect()
    internal var browseRowTop = 0
    internal var browseRowH = 0

    internal var artTask = Runnable {}
    internal var heroTask: Runnable? = null
    internal val artW by lazy { resources.displayMetrics.widthPixels }

    /**
     * The art cropped to the screen with its shades painted in, once per picture: the left darkening behind the words
     * and the long one down to the cards. As views over the art they were two more layers the GPU blended every frame,
     * a third of this TV's frame time.
     */
    internal val shaded = Images.Look("shaded") { src ->
        val w = minOf(artW, 1280)
        val h = (w * resources.displayMetrics.heightPixels / artW.coerceAtLeast(1)).coerceAtLeast(1)
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val scale = maxOf(w / src.width.toFloat(), h / src.height.toFloat())
        val dw = src.width * scale
        val dh = src.height * scale
        canvas.drawBitmap(src, null, RectF((w - dw) / 2, (h - dh) / 2, (w + dw) / 2, (h + dh) / 2), Paint(Paint.FILTER_BITMAP_FLAG))
        val bright = samplePixels(src, 16, 24)?.let { brightLeft(it, 16) } ?: false
        shade(canvas, w, h, bright)
        src.recycle()
        out.toGpu()
    }

    /**
     * A live channel with no art of its own: the dark base with a soft glow of its logo's colour (the logo itself sits
     * top left, where a film's title goes), shaded like any other art. A logo without colour leaves the plain base.
     */
    internal val washed = Images.Look("washed") { src ->
        val w = minOf(artW, 1280)
        val h = (w * resources.displayMetrics.heightPixels / artW.coerceAtLeast(1)).coerceAtLeast(1)
        val tint = samplePixels(src, 24, 24)?.let(::logoTint)
        src.recycle()
        val out = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        canvas.drawColor(BASE)
        if (tint != null) canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply {
            shader = RadialGradient(w * 0.7f, h * 0.32f, w * 0.7f, tint and 0x00FFFFFF or (0xB3 shl 24), tint and 0x00FFFFFF, Shader.TileMode.CLAMP)
        })
        shade(canvas, w, h, false)
        out.toGpu()
    }

    /** The left darkening behind the words, the long one down to the cards, and a light one under the top bar. */
    internal fun shade(canvas: Canvas, w: Int, h: Int, bright: Boolean) {
        val shade = Paint().apply {
            shader = LinearGradient(0f, 0f, w * 0.66f, 0f,
                intArrayOf(0xF70E0C0A.toInt(), if (bright) 0xBF0E0C0A.toInt() else 0x990E0C0A.toInt(), 0x000E0C0A),
                floatArrayOf(0f, 0.62f, 1f), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, w * 0.66f, h.toFloat(), shade)
        shade.shader = LinearGradient(0f, h.toFloat(), 0f, h * 0.55f, 0xF70E0C0A.toInt(), 0x000E0C0A, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, h * 0.55f, w.toFloat(), h.toFloat(), shade)
        shade.shader = LinearGradient(0f, 0f, 0f, h * 0.14f, 0x8C0E0C0A.toInt(), 0x000E0C0A, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w.toFloat(), h * 0.14f, shade)
        for (edge in listOf(GradientDrawable.Orientation.LEFT_RIGHT, GradientDrawable.Orientation.RIGHT_LEFT,
            GradientDrawable.Orientation.TOP_BOTTOM, GradientDrawable.Orientation.BOTTOM_TOP)) {
            GradientDrawable(edge, intArrayOf(0x73000000, 0x00000000, 0x00000000, 0x00000000, 0x00000000))
                .apply { setBounds(0, 0, w, h); draw(canvas) }
        }
    }

    // Browse: the focused title, top left.
    internal var heroItem: Item? = null
    internal lateinit var browseInfo: LinearLayout
    internal lateinit var heroName: TextView
    internal lateinit var heroLogo: ImageView
    internal lateinit var heroYear: TextView
    internal lateinit var heroFacts: TextView
    internal lateinit var heroRatings: LinearLayout
    internal var heroBottom = 0 // px from the screen's foot to the hero block, for a poster row
    internal var wideRow = false // the row the remote is in has wide cards (Continue Watching): the hero sits lower
    internal lateinit var heroAbout: TextView
    internal lateinit var heroActions: LinearLayout
    internal lateinit var heroResume: TextView

    // Cinema: one title, low on the left; the stage takes the remote's keys while it shows.
    internal var cinema: List<Item> = emptyList()
    internal var cinemaAt = 0
    internal lateinit var stage: FrameLayout
    internal lateinit var cinemaInfo: LinearLayout
    internal lateinit var cinemaName: TextView
    internal lateinit var cinemaLogo: ImageView
    internal lateinit var cinemaClock: TextClock // the cinema's own large clock; the top bar has the browsing one
    internal lateinit var cinemaLine: TextView
    internal lateinit var cinemaPlay: TextView
    internal lateinit var dots: LinearLayout

    /** A title in a row or the cinema. Details the catalog didn't send are filled in from the meta addon. */
    internal class Item(
        val id: String, val type: String, val name: String, val poster: String?,
        var art: String?, var logo: String?, var about: String, var facts: List<String>,
        val videoId: String?, val progress: Float,
        val resume: Boolean, // has watch progress (Continue Watching, Library): its facts come from the meta addon
        val timeLeft: String? = null,
        val resumeAt: Long = 0,
        val nextEpisodePending: Boolean = false,
        val finished: Boolean = false,
        var newEpisodeCount: Int = 0,
        val addedAt: String? = null,
    ) {
        val live get() = isLiveType(type) // a channel or event: plays from its card, no title page
        var filled = false
        var settled = false // its details are in (or failed): what it has now is all it will get
        var warming = false
        val onFill = mutableListOf<() -> Unit>()
    }

    internal var generation = 0 // which showPage answers belong to: late ones from an earlier page are dropped
    internal var rowDrawListener: ViewTreeObserver.OnPreDrawListener? = null
    internal var restoreCatalogFocus: (() -> Unit)? = null
    internal var loadMoreSections: (() -> Unit)? = null
    internal var touched = false // a key was pressed since the page opened: fresh data then waits for the next visit
    internal var cinemaReady = false // the cinema's title has its art and logo (or gave up waiting) and may show
    internal var cinemaToken = Any()
    internal var beforeCinema: View? = null // where the remote was when the cinema took over
    internal var cinemaAwake = false
    internal var cinemaWakeKey = -1
    internal val idle = Runnable { enterCinema() }
    internal val idleDim = Runnable { dimHome(true) }
    internal var homeDimmed = false
    internal val advance = Runnable { if (mode == Mode.CINEMA && cinema.size > 1) showCinema((cinemaAt + 1) % cinema.size) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        profile = Profiles.active(this) ?: return switchProfile()
        main.postDelayed({ if (!isFinishing) whatsNewOnce() }, WHATS_NEW_WAIT)
        // Last launch's first cinema title: start its art and logo now, while the library is still being read.
        getSharedPreferences("home", MODE_PRIVATE).let { prefs ->
            Images.prefetch(prefs.getString("art:${profile.id}", null), artW, urgent = true, look = shaded)
            Images.prefetch(prefs.getString("logo:${profile.id}", null), dp(LOGO_W), urgent = true)
        }

        val screenH = resources.displayMetrics.heightPixels
        // A row heading's real height: the TV's font size setting can make it taller than any fixed guess.
        val headingH = text("", BODY, bold = true).lineHeight
        val rowH = headingH + dp(ROW_TOP_ROOM + CARD_H + ROW_BOTTOM_ROOM)
        val rowTop = screenH - rowH - dp(SAFE_BOTTOM) // one row on screen; the track in the left margin says where you are
        browseRowTop = rowTop
        browseRowH = rowH
        content = column(Gravity.START)
        scroller = object : ScrollView(this) {
            override fun requestChildFocus(child: View, focused: View) {
                super.requestChildFocus(child, focused)
                last = focused
                snapTo(focused)
            }

            // Rows snap into place (below) instead of scrolling just far enough, which left them cut off.
            override fun computeScrollDeltaToGetChildRectOnScreen(rect: Rect) = 0

            override fun requestChildRectangleOnScreen(child: View, rectangle: Rect, immediate: Boolean): Boolean =
                if (page.isGrid) false else super.requestChildRectangleOnScreen(child, rectangle, immediate)

            // The remote moves focus, and focus moves the rows; this never scrolls on its own. Otherwise Down on the
            // last row scrolled it away into the empty space below.
            override fun executeKeyEvent(event: KeyEvent) = false

            // Coming down from the top bar, the remote returns to where it was.
            override fun addFocusables(views: ArrayList<View>, direction: Int, focusableMode: Int) {
                val back = last?.takeIf { it.isAttachedToWindow && !hasFocus() && direction == View.FOCUS_DOWN }
                if (back != null) views.add(back) else super.addFocusables(views, direction, focusableMode)
            }
        }.apply {
            isVerticalScrollBarEnabled = false
            // Grid rows scrolled up drew over the chips and the top bar: clip to the scroller's own box.
            outlineProvider = android.view.ViewOutlineProvider.BOUNDS
            clipToOutline = true
            addView(content)
            setOnScrollChangeListener { _, _, _, _, _ -> placeCaption(); updateImages(); loadMoreSections?.invoke() }
        }

        art = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP; alpha = 0f }
        artBack = ImageView(this).apply { scaleType = ImageView.ScaleType.CENTER_CROP }
        topShade = View(this).apply { background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(0xCC000000.toInt(), 0x66000000, 0x1A000000, 0)); alpha = 0f }

        // Black from the window alone: a black layout too would be one more full screen painted under the art.
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(BASE))
        setContentView(FrameLayout(this).apply {
            addView(artBack, FrameLayout.LayoutParams(-1, -1))
            addView(art, FrameLayout.LayoutParams(-1, -1))
            addView(topShade, FrameLayout.LayoutParams(-1, dp(HEADER_H + 180)))
            listShade = View(context).apply {
                background = GradientDrawable(GradientDrawable.Orientation.TL_BR,
                    intArrayOf(0xDC2C211B.toInt(), 0xB3171412.toInt(), 0xE60E0C0A.toInt()))
                visibility = View.GONE
            }
            addView(listShade, FrameLayout.LayoutParams(-1, -1))
            addView(scroller, FrameLayout.LayoutParams(-1, rowH).apply { topMargin = rowTop })
            moreHint = ImageView(context).apply { setImageResource(R.drawable.ic_back); scaleX = -1f; alpha = 0f }
            addView(moreHint, FrameLayout.LayoutParams(dp(32), dp(32), Gravity.END).apply {
                rightMargin = (dp(PAD) - dp(32)) / 2; topMargin = rowTop + headingH + dp(ROW_TOP_ROOM + CARD_H / 2 - 16)
            })
            cardCaption = caption("", keepPrevious = false).apply { visibility = View.GONE }
            addView(cardCaption, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply {
                leftMargin = dp(PAD); bottomMargin = dp(CAPTION_BOTTOM)
            })
            cardUnderline = View(context).apply {
                background = rounded(TUNGSTEN, 2)
                visibility = View.INVISIBLE
                importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
            }
            addView(cardUnderline, FrameLayout.LayoutParams(dp(28), dp(3)))
            nextRowHint = text("", SMALL, bold = true, color = TEXT_2).onArt().apply {
                visibility = View.GONE
                setSingleLine()
                ellipsize = TextUtils.TruncateAt.END
                maxWidth = artW / 2 - dp(PAD)
            }
            addView(nextRowHint, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
                rightMargin = dp(PAD); bottomMargin = dp(CAPTION_BOTTOM + 5)
            })
            warningHost = FrameLayout(context).apply { clipChildren = false; clipToPadding = false }
            addView(warningHost, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply {
                topMargin = dp(HEADER_H + 54); rightMargin = dp(PAD)
            })
            // Sits on the row band, so a larger font size grows it upwards into the art, never down into the rows.
            val heroWidth = minOf(dp(HERO_W + 2 * FOCUS_ROOM), maxOf(dp(180), artW - dp(PAD)))
            val heroLeft = minOf(dp(PAD - FOCUS_ROOM), maxOf(0, artW - heroWidth))
            addView(browseInfo(), FrameLayout.LayoutParams(heroWidth, -2, Gravity.BOTTOM).apply {
                heroBottom = (screenH - rowTop + dp(HERO_GAP)).coerceAtLeast(0).coerceAtMost(maxOf(0, screenH - dp(HEADER_H + 80)))
                // Room inside the block for the focused Resume to grow into (it was cut flat on the left).
                leftMargin = heroLeft; bottomMargin = heroBottom
            })
            addView(stage(), FrameLayout.LayoutParams(-1, -1))
            genreStrip = HorizontalScrollView(context).apply {
                isHorizontalScrollBarEnabled = false
                visibility = View.GONE
            }
            addView(genreStrip, FrameLayout.LayoutParams(-1, dp(44), Gravity.TOP).apply {
                topMargin = dp(HEADER_H + 6)
            })
            addView(header().apply { alpha = 0f }, FrameLayout.LayoutParams(-1, dp(HEADER_H))) // fades in if the page wants it
            val (loading, loadingText) = loadingOverlay()
            loadingView = loading
            loadingStatus = loadingText
            addView(loadingView, FrameLayout.LayoutParams(-1, -1))
        })

        window.decorView.viewTreeObserver.addOnGlobalFocusChangeListener { _, now ->
            rows.filter { it.active && (now == null || !isInside(now, it.view)) }.forEach { it.light(false) }
            if (mode == Mode.CINEMA) chrome() // the top bar shows only while the remote is on it
            // The caption names the focused card: none while the remote is up in the top bar.
            if (now !is MediaCardView) {
                cardCaption.visibility = View.GONE
                cardUnderline.visibility = View.INVISIBLE
            }
            // Rows settle after a focus move (the next heading can peek in): name it once, whichever shows.
            main.removeCallbacks(nextRowCheck); main.postDelayed(nextRowCheck, 300)
        }
        val initialPage = Page.find(intent.getStringExtra("page"))
            ?: when (Settings.startTab(this)) {
                "movies" -> if (Settings.tabShown(this, "movies")) Page.MOVIES else Page.HOME
                "shows" -> if (Settings.tabShown(this, "shows")) Page.SHOWS else Page.HOME
                "library" -> if (Settings.tabShown(this, "library")) Page.LIBRARY else Page.HOME
                "discover" -> if (Settings.tabShown(this, "discover")) Page.DISCOVER else Page.HOME
                else -> Page.HOME
            }
        showPage(initialPage)
        main.postDelayed(::warmPages, WARM_AFTER)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Page.find(intent.getStringExtra("page"))
            ?.takeIf { it != page }?.let(::showPage)
    }

    /**
     * Once Home has settled: the top rows' first posters on Shows and Movies, from last time's catalogs, so opening those
     * pages from the top bar draws them at once instead of as blank tiles.
     */
    /**
     * A page's rows: catalogs with the same purpose share a row, and Shows and Movies end with a row per main genre (the
     * first catalog that filters by it) unless a row of that name is already there; the chips jump to these rows.
     */
    internal fun sections(p: Page, shelves: List<Pair<Addon.Catalog, Shelf>>, featuredHome: Boolean = false): List<Triple<String, List<Pair<Addon.Catalog, Shelf>>, String?>> {
        if (featuredHome) {
            val homeShelves = shelves.filter { it.second.page == Page.HOME }
            val movieShelves = shelves.filter { it.second.page == Page.MOVIES }
            val showShelves = shelves.filter { it.second.page == Page.SHOWS }
            val homeSections = homeShelves.map { Triple(qualifyCatalogRowTitle(it.second.title, it.first.type), listOf(it), null as String?) }
            val genres = emptyList<String>()
            val movieMerged = movieShelves.groupBy { shortRowName(it.second.title, genres) }
                .map { (name, list) -> Triple(homeSectionTitle(name, isMovie = true), list, null as String?) }
                .take(3)
            val showMerged = showShelves.groupBy { shortRowName(it.second.title, genres) }
                .map { (name, list) -> Triple(homeSectionTitle(name, isMovie = false), list, null as String?) }
                .take(3)
            val combined = mutableListOf<Triple<String, List<Pair<Addon.Catalog, Shelf>>, String?>>()
            val maxCount = maxOf(movieMerged.size, showMerged.size)
            for (i in 0 until maxCount) {
                if (i < movieMerged.size) combined += movieMerged[i]
                if (i < showMerged.size) combined += showMerged[i]
            }
            return homeSections + combined
        }
        val genreShortcuts = p.hasGenreShortcuts
        val genres = catalogGenres(shelves.flatMap { it.first.genres }
            .map { if (genreShortcuts) genreLabel(it) else it })
        return if (!p.isCatalog) shelves.map { Triple(qualifyCatalogRowTitle(it.second.title, it.first.type), listOf(it), null as String?) } else {
            val merged = shelves.groupBy { (_, shelf) ->
                if (genreShortcuts && shelf.rank > 2) genres.firstOrNull { it.equals(genreLabel(shelf.title), true) } ?: shelf.title
                else shortRowName(shelf.title, genres)
            }.map { (name, list) ->
                val displayName = if ((p == Page.MOVIES || p == Page.SHOWS) && isGenericCatalogRowName(name)) {
                    homeSectionTitle(name, isMovie = p == Page.MOVIES)
                } else {
                    name
                }
                Triple(displayName, list, null as String?)
            }
            val genreShelves = genres.take(GENRE_ROWS).filter { g -> merged.none { it.first.equals(g, true) } }
                .mapNotNull { g ->
                    val sources = if (genreShortcuts) shelves.filter { genreOption(it.first.genres, g) != null }
                        else listOfNotNull(shelves.firstOrNull { g in it.first.genres })
                    sources.takeIf { it.isNotEmpty() }?.let { Triple(g, it, g as String?) }
                }
            if (genreShortcuts) merged else merged + genreShelves // Discover has the genres now
        }
    }

    /**
     * Shows' and Movies' rows read from disk into memory ahead, so the first switch to them builds at once too; and My
     * List's first three rows of posters fetched, so its grid doesn't open dark on the left while they download.
     */
    internal fun warmPages() = background({
        Stremio.savedLibrary(profile.authKey).orEmpty()
            .filter { !it.optBoolean("removed") && !isLiveType(it.optString("type")) }
            .sortedByDescending { it.optString("_ctime") }.take(LIST_COLUMNS * 3)
            .forEach { it.text("poster")?.let { url ->
                val resolved = Images.resolvePosterUrls(
                    it.optString("_id"), it.optString("type", "movie"), url,
                    Settings.showPosterRatings(this), Settings.rpdbKey(this),
                ).first ?: url
                Images.prefetch(resolved, (libraryPosterWidth() * CARD_GROW).toInt())
            } }
        val catalogs = Stremio.savedAddons(profile.authKey).orEmpty().flatMap { it.catalogs }
        for (p in listOf(Page.SHOWS, Page.MOVIES)) {
            val shelves = catalogs.mapNotNull { c -> shelf(c)?.takeIf { it.page == p }?.let { c to it } }.sortedBy { it.second.rank }
            sections(p, shelves).forEachIndexed { i, (title, sources, picked) ->
                if (p.hasGenreShortcuts && picked != null) return@forEachIndexed
                val key = catalogAnswerKey(p.label, title, picked, sources.map { (c, _) ->
                    "${c.addon.transportUrl}/${c.type}/${c.id}"
                })
                if (answers.containsKey(key)) return@forEachIndexed
                val kept = sources.map { (c, _) -> (c.addon.savedCatalog(c, picked) ?: return@forEachIndexed) to true }
                answers.putIfAbsent(key, kept)
                if (i < 2) kept.flatMap { it.first }.take(FIRST).forEach { Images.prefetch(it.poster ?: it.background, (dp(CARD_W) * CARD_GROW).toInt()) }
                // The first title's full-screen art too, so the page opens on its own picture, not the last page's.
                if (i == 0) kept.firstOrNull()?.first?.firstOrNull()?.background?.let { Images.prefetch(it, artW, look = shaded) }
            }
        }
    }) {}

    internal var lastFeaturedHome = false
    internal var lastHiddenRows: Set<String> = emptySet()

    // Back from a title or the player: Continue Watching may have moved on, so this asks Stremio, not the disk. Only
    // the library's rows are redrawn, so the remote stays where it was on the rest of the page.
    override fun onRestart() {
        super.onRestart()
        val featured = Settings.featuredHome(this)
        val hiddenRows = Settings.hiddenRows(this)
        val hiddenRowsChanged = hiddenRows != lastHiddenRows
        lastHiddenRows = hiddenRows
        arrangeTabs()
        if (page != Page.HOME && !Settings.tabShown(this, page.tabId)) { // its tab was hidden in Settings › Tabs
            showPage(Page.HOME)
            return
        }
        if (hiddenRowsChanged || (page == Page.HOME && featured != lastFeaturedHome)) {
            lastFeaturedHome = featured
            showPage(page)
        } else {
            refreshLibrary?.invoke()
            refreshAddons?.invoke()
        }
    }

    internal var refreshAddons: (() -> Unit)? = null // the open page's add-on check, run again on coming back to Vesper

    internal var refreshLibrary: (() -> Unit)? = null // the open page's library rows (Home, Library), asked again
    internal var last: View? = null // where the remote last was in the rows

    override fun onResume() {
        super.onResume()
        if (!::profile.isInitialized) return
        val key = profile.authKey
        background({ syncWatchProgress(key) }) {}
        // ponytail: idle dim and the cinema screensaver are off (2026-10-26, not wanted yet); post `idle` here to bring the cinema back.
        updateDot?.visibility = if (Updates.hasUpdate(this)) View.VISIBLE else View.GONE
        // Back from Settings: the hero shows the ratings picked there (Letterboxd needs a redraw to ask for its score).
        if (mode == Mode.BROWSE) heroItem?.let(::showHero)
        // Back from Settings: badges follow the rule picked there.
        val showPosters = Settings.showPosterRatings(this)
        val rpdbKey = Settings.rpdbKey(this)
        rows.forEach { row -> row.cards.forEach { card ->
            val item = card.payload as? Item ?: return@forEach
            if (item.resume) {
                val count = newEpisodeCount(item.id, metas[item.id])
                if (count != item.newEpisodeCount) { item.newEpisodeCount = count; card.setNewEpisodes(count) }
            }
            if (!item.live && !card.wide) {
                val (p, f) = Images.resolvePosterUrls(item.id, item.type, item.poster, showPosters, rpdbKey)
                if (p != card.posterUrl || f != card.fallbackPosterUrl) {
                    card.fallbackPosterUrl = f
                    card.refresh(poster = p)
                }
            }
        } }
        if (Updates.due(this)) background({ Updates.latest(applicationContext) }) { r ->
            val release = r.getOrNull()?.takeIf { newerVersion(it.version, Updates.mine(this)) } ?: return@background
            updateDot?.visibility = View.VISIBLE
            if (Updates.offerOnce(this, release.version)) choose(getString(R.string.updates_ready, release.version),
                listOf(getString(R.string.action_later), getString(R.string.action_install)),
                getString(R.string.updates_ready_desc)) { if (it == 1) installUpdate(release) }
        }
    }

    internal var resolvingStreams: Cancellable? = null
    internal lateinit var loadingView: FrameLayout
    internal lateinit var loadingStatus: TextView

    internal fun cancelStreamResolution() {
        resolvingStreams?.cancel()
        resolvingStreams = null
        if (::loadingView.isInitialized) loadingView.visibility = View.GONE
    }

    override fun onPause() {
        cancelStreamResolution()
        super.onPause()
        main.removeCallbacks(idle)
        main.removeCallbacks(idleDim)
        main.removeCallbacks(advance)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN) {
            restoreCatalogFocus = null
            if (event.keyCode == KeyEvent.KEYCODE_BACK && resolvingStreams != null) {
                cancelStreamResolution()
                return true
            }
            touched = true
            dimHome(false)
        }
        val ok = event.keyCode == KeyEvent.KEYCODE_DPAD_CENTER || event.keyCode == KeyEvent.KEYCODE_ENTER
        if (mode == Mode.CINEMA) {
            if (event.keyCode == cinemaWakeKey) {
                if (event.action == KeyEvent.ACTION_UP) cinemaWakeKey = -1
                return true
            }
            if (!cinemaAwake) {
                if (event.action == KeyEvent.ACTION_DOWN) {
                    cinemaAwake = true
                    cinemaWakeKey = event.keyCode
                    cinemaPlay.isFocusable = true
                    cinemaPlay.requestFocus()
                }
                return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_BACK) {
                if (event.action == KeyEvent.ACTION_UP) enterBrowse()
                return true
            }
            if (!ok) return true
        }
        // Back from the rows goes up, not out: to the chips on a page that has them (a genre jump left you deep in
        // the page), else to the open page's name. Back from there leaves as usual.
        if (event.keyCode == KeyEvent.KEYCODE_BACK && mode == Mode.BROWSE && scroller.hasFocus()) {
            if (event.action == KeyEvent.ACTION_UP) {
                val chip = pageChip()
                if (chip?.isShown != true || !chip.requestFocus()) navItems[page]?.requestFocus()
            }
            return true
        }
        if (event.action == KeyEvent.ACTION_DOWN && (page.isCatalog || page.isGrid) && mode == Mode.BROWSE) {
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && header.hasFocus()) {
                if (warning()?.requestFocus() == true) return true
                pageChip()?.requestFocus()?.let { if (it) return true }
                if (page.isCatalog && genreStrip.visibility != View.VISIBLE && firstRow()?.focusFirst() == true) return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && genreStrip.hasFocus()) {
                (last?.takeIf { it.isAttachedToWindow && it.isShown } ?: firstRow()?.cards?.firstOrNull()
                    ?: librarySlot?.findViewWithTag<View>("clear_filters"))
                    ?.requestFocus()?.let { if (it) return true }
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && heroResume.isFocused) {
                if (firstRow()?.focusFirst() == true) return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP && heroResume.isFocused) {
                pageChip()?.requestFocus()?.let { if (it) return true }
                if (navItems[page]?.requestFocus() == true) return true
            }
            if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP && currentFocus?.let { focused ->
                    firstRow()?.view?.let { isInside(focused, it) }
                } == true) {
                if (heroActions.visibility == View.VISIBLE && heroResume.requestFocus()) return true
                pageChip()?.requestFocus()?.let { if (it) return true }
                if (page.isCatalog && genreStrip.visibility != View.VISIBLE && navItems[page]?.requestFocus() == true) return true
            }
        }
        if (event.action == KeyEvent.ACTION_DOWN && scroller.hasFocus() && mode == Mode.BROWSE &&
            (event.keyCode == KeyEvent.KEYCODE_DPAD_UP || event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN)) {
            val ordered = rows.filter { it.view.isAttachedToWindow }.sortedBy { offsetIn(it.view) }
            val at = ordered.indexOfFirst { r -> currentFocus?.let { isInside(it, r.view) } == true }
            if (at >= 0) {
                val next = ordered.getOrNull(at + if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN) 1 else -1)
                if (next != null) {
                    next.view.visibility = View.VISIBLE
                    val to = landingCard(ordered[at].selected, next.selected, next.cards.size, next.grid)
                    if (next.cards.getOrNull(to)?.requestFocus() == true) return true
                }
            }
        }
        // Up from Home's row goes to the top bar by hand: while the row slides after fast Right presses, the focus
        // search measures the moving card and sometimes finds nothing above it.
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP && event.action == KeyEvent.ACTION_DOWN && page == Page.HOME &&
            mode == Mode.BROWSE && currentFocus?.let { f -> firstRow()?.view?.let { isInside(f, it) } } == true) {
            if (navItems[page]?.requestFocus() == true) return true
        }
        // Down from the top bar goes to the titles, past Resume (one Up from the cards), to where the remote last was.
        if (event.keyCode == KeyEvent.KEYCODE_DPAD_DOWN && event.action == KeyEvent.ACTION_DOWN && header.hasFocus()) {
            if (warning()?.requestFocus() == true) return true
            val to = last?.takeIf { it.isAttachedToWindow && it.isShown } ?: firstRow()?.let { it.cards[it.selected] }
            if (to != null) { to.requestFocus(); return true }
        }
        return super.dispatchKeyEvent(event)
    }



    // ---------- top bar ----------


    internal var lastAddons: List<Addon> = emptyList()
    internal lateinit var navBar: LinearLayout

    /** A page's name in the top bar; OK on it opens it, or goes down into it when it's already open. */


    /** The page's id in Settings › Tabs ([tabsFor]). */
    internal val Page.tabId get() = when (this) {
        Page.SHOWS -> "shows"
        Page.MOVIES -> "movies"
        Page.LIVE -> "live"
        Page.LIBRARY -> "library"
        Page.DISCOVER -> "discover"
        else -> type?.let { "type:$it" } ?: "home"
    }

    /**
     * The tabs after Home as this profile arranged them in Settings › Tabs, hidden ones gone. Live, and a page for each
     * other catalog type (Anime, Trakt…), are there only while the add-ons list such catalogs. The open page keeps its tab.
     */


    internal var pending = Page.HOME
    internal var jump = false // OK on a page's name: go down into its rows once they're in
    internal val switchPage = Runnable { if (pending != page && navItems[pending]?.isFocused == true) { jump = false; showPage(pending) } }


    /**
     * A lit pill follows the remote (as on Search); a tungsten dot marks the open page.
     */

    // ---------- the art, and what shows over it ----------

    /**
     * Shows [item]'s art across the screen, crossfading from the last title's: the old picture stays underneath until
     * the new one is in, so nothing flashes dark or soft. Art that's already here shows at once; otherwise it waits a
     * beat, so racing along a row doesn't start a download per card.
     */

    /**
     * What fills the screen behind [item]: its art; once it's certain there's none, a live channel's logo as a colour
     * wash, or else the poster (a poster cropped to the screen is blurry and half a face, so only as a last resort).
     */


    /** A live channel with no pictures at all: the plain dark base, rather than the last title's art staying on. */


    /** Gets [item]'s full-screen art ready ahead (fetching its details first if need be), so moving to it is instant. */

    /** What's on screen for the mode. */

    // ---------- cinema ----------


    /** Cinema title [index]: its art, logo, where you are (episode, its name, time left) and Resume. */


    /** Wakes from the cinema to where the remote was; the card taking focus brings its own art back. */

    // ---------- browse: the focused title, top left ----------


    /** The focused title: its art across the screen, and logo, facts (and time left) and description top left. */


    /** My Vesper's and Discover's facts line: year or run, genre, seasons, ratings (and on My Vesper, the date added). */









    /** The next row's name and the caption share one line: a long caption that reaches the name hides it. */

    /** One quiet line for a title in progress: the episode and its name (or, for a film, its facts), then the time left. */

    /** "Series · 2022 · Crime": the kind, the year and the first genre, nothing that needs reading twice. */

    /** The episode Continue Watching points at, once the title's details are in. */


    // ---------- pages ----------

    /** Opens [p] with saved answers and refreshes them in the background. */

    internal class Shelf(val page: Page, val title: String, val rank: Int)



    /** Discover's and My Vesper's Year choices: All, recent years, the 2020s back to the 1980s, then before 1980 (0). */


    /**
     * My List's titles' details for Genre and Year: from disk when Vesper has seen the title, else from the add-ons.
     * ponytail: one title at a time on one thread; the first visit to a long list takes a while, later ones read disk.
     */

    /** The open page's "Some catalogs couldn't load" Try again, while it shows: Down from the top bar goes there first. */

    /** Where Up from a page's first row, Down from the top bar and Back from the rows go: the page's chips. */

    // ---------- Discover ----------

    /** TMDB's genre, service and language lists, read once per type for this visit. */
    internal val discoverLists = java.util.concurrent.ConcurrentHashMap<String, Triple<List<Pair<Int, String>>, List<Pair<Int, String>>, List<Pair<String, String>>>>()


    /**
     * Discover: every film and show from TMDB, not only the add-ons' catalogs (Shows and Movies have those). Chips pick
     * the type, genre, decade, streaming service, language and order; the choice is kept per profile. Cards carry IMDb ids, so
     * they open, play and save like any other title.
     */



    /**
     * The chosen titles, six to a row; TMDB's next page (20 titles) comes as the remote nears the last rows. A short last
     * row waits for the next page, so rows stay full.
     */



    /** All, then one chip per genre row on the page; a chip jumps to its row, and the dot follows the row in use. */



    /**
     * Where a catalog's row goes and what it's called, like Netflix: Home is what you're watching and what it led to
     * ("Because you watched…"); everything else sits on Movies or Shows by type, without the addon's name or a type
     * suffix. Personal picks come first (rank 0–1), then what's popular (2), then themed lists (3). TV channels, sport
     * and events go to Live, one row per catalog under its own name; any other type (anime, video channels) gets a page
     * of its own, built like Shows.
     */

    /** Addon names as a person would write them: no "TV Shows:" label, no run-together keyword tags. */







    /** Hold OK on a Continue Watching title: choose a source yourself, or take the title off the row. */

    /** Hold OK on a catalog card: choose a source yourself, or take the whole row off the page. */

    // ---------- rows ----------

    /** The rest of a list already in hand, a page at a time: a row of hundreds of cards would be slow to build. */


    internal val nextRowCheck = Runnable { updateNextRow() }


    internal val focusTop = Runnable {
        if (focusedSomething || mode != Mode.BROWSE) return@Runnable
        focusedSomething = true
        if (header.hasFocus() && !jump) return@Runnable
        jump = false
        firstRow()?.focusFirst()
    }

    internal val heroTop = Runnable {
        val first = firstRow()?.takeIf { header.hasFocus() && mode == Mode.BROWSE } ?: return@Runnable
        first.items[first.selected].takeIf { it !== heroItem }?.let { fill(it); showHero(it) }
    }

    /** The row nearest the top of the page: where Up goes back to the cinema from. */


    /**
     * One row of wide art cards along the bottom of the screen; only the focused row shows, the art fills the rest.
     * Left and right are handled here rather than by Android's focus search, so the row slides in one smooth motion,
     * one card per press, and its ends stop the remote.
     */
    /**
     * A row of cards. With [more], it asks for the titles after the ones it has when the remote gets near its end (a
     * catalog's next page, or the rest of a long library), and stops once an answer brings nothing new. A [wide] row
     * (Continue Watching) shows 16:9 art with the name, time left and progress on the card, two poster columns wide, and
     * ends on the same foot line as the poster rows.
     */
    internal inner class Row(val title: String, first: List<Item>, private var more: ((Int) -> List<Item>)?, val wide: Boolean = false,
                            val grid: Boolean = false, val continueRow: Boolean = false) {
        internal val cardWidth = if (grid) listPosterWidth else dp(if (wide) WIDE_W else CARD_W)
        internal val cardHeight = if (grid) listPosterWidth * 3 / 2 else dp(if (wide) WIDE_H else CARD_H)
        internal val polishedRail = page.polishedRail
        internal val gap = if (grid) LIST_GAP else if (polishedRail) CARD_GAP_RAIL else CARD_GAP
        val cardStep = cardWidth + dp(gap)
        val items = first.toMutableList()
        internal var fetching = false
        var pendingUpdate: (() -> Unit)? = null
        var active = false
        var loaded = false

        internal val inset = if (grid) (artW - cardWidth * LIST_COLUMNS - dp(gap) * (LIST_COLUMNS - 1)) / 2 else dp(PAD)
        val rail = HorizontalCardRail(
            screen = this@MainActivity,
            cardGapPx = dp(gap),
            paddingStartPx = inset,
            paddingTopPx = dp(if (grid) LIST_TOP_ROOM else ROW_TOP_ROOM),
            paddingEndPx = inset,
            paddingBottomPx = dp(if (grid) GRID_ROW_BOTTOM else ROW_BOTTOM_ROOM),
            wideMotion = wide,
            rightFadePx = if (polishedRail) dp(30) else 0,
        ).apply {
            onScroll = {
                if (scroller.hasFocus()) placeCaption()
                loadRest(this@Row)
            }
            onHoldEnd = { sel ->
                if (!grid && !polishedRail) items.getOrNull(sel)?.let(::showArt)
            }
        }
        val cards: MutableList<MediaCardView> get() = rail.cards
        val scroller: HorizontalScrollView get() = rail.scroller
        val selected: Int get() = rail.selected

        // The row the remote is in has a bright title; the next one, peeking in below, is a quiet hint.
        // One line, always: the row band is measured for one, and a second would push the cards off the screen.
        internal val heading = text(title, BODY, bold = true).onArt().apply {
            setPadding(dp(PAD), 0, dp(PAD), 0)
            setSingleLine()
            ellipsize = TextUtils.TruncateAt.END
            maxWidth = dp(PAD + HERO_W) // a long "Because you watched…" stops at the hero's width
            alpha = QUIET
            if (grid) visibility = View.GONE
        }
        val view: View = column(Gravity.START, heading, scroller).apply { if (wide) setPadding(0, dp(CARD_H - WIDE_H), 0, 0) }

        init {
            items.forEachIndexed { i, item -> rail.appendCard(makeCard(item, i)) }
        }

        internal fun makeCard(item: Item, index: Int): MediaCardView {
            val (resolvedPoster, fallbackPoster) = if (!item.live && !wide) {
                Images.resolvePosterUrls(
                    item.id, item.type, item.poster,
                    Settings.showPosterRatings(this@MainActivity),
                    Settings.rpdbKey(this@MainActivity),
                )
            } else item.poster to null
            return MediaCardView(
            screen = this@MainActivity,
            titleName = item.name,
            posterUrl = resolvedPoster,
            artUrl = item.art,
            widthPx = cardWidth,
            heightPx = cardHeight,
            wide = wide,
            grid = grid,
            dimAlpha = if (grid) GRID_DIM else if (continueRow || page.hasGenreShortcuts) CARD_CONTINUE_DIM else CARD_DIM,
            progress = item.progress,
            finished = item.finished,
            newEpisodes = item.newEpisodeCount,
            live = item.live,
            settled = item.settled,
            liftShadow = !page.hasGenreShortcuts,
            fallbackPosterUrl = fallbackPoster,
        ).apply {
            dim(true, animate = false)
            payload = item
            tag = "card:${item.id}"
            onRequestMeta = { fill(item) }
            item.onFill += {
                setNewEpisodes(item.newEpisodeCount)
                val (p, f) = if (!item.live && !wide) {
                    Images.resolvePosterUrls(
                        item.id, item.type, item.poster,
                        Settings.showPosterRatings(this@MainActivity),
                        Settings.rpdbKey(this@MainActivity),
                    )
                } else item.poster to null
                fallbackPosterUrl = f
                refresh(p, item.art, item.settled)
            }
            setOnFocusChanged { has ->
                if (has) {
                    focus(index)
                    showHero(item)
                } else main.post { if (!view.hasFocus()) pendingUpdate?.let { pendingUpdate = null; it() } }
            }
            // A channel has no title page to show: OK plays it, and holding OK lists its sources.
            setOnClickListener { if (item.live) play(item) else openDetails(item) }
            if (grid && page == Page.LIBRARY) setOnLongClickListener { listMenu(item); true }
            else if (continueRow) setOnLongClickListener { continueMenu(item); true }
            else setOnLongClickListener { rowMenu(this@Row, item); true }
        }
        }

        fun peek(show: Boolean) { if (!grid) heading.visibility = if (show) View.VISIBLE else View.INVISIBLE } // a grid row has no name

        /** In or out of this row: its title brightens or quiets, its cards come forward or settle back. */
        fun light(on: Boolean) {
            if (active == on) return
            active = on
            if (on) peek(true) else rail.clearHeld()
            heading.animate().alpha(if (on) 1f else QUIET).setDuration(FOCUS_MS).start()
            cards.forEachIndexed { i, c -> c.dim(!on || i != selected) }
        }

        fun focusFirst() = rail.focusSelected()

        /**
         * The remote reached card [index]: slide it to the row's start, where the eye already is. Near the end the row
         * stops, so the last card rests at the right margin instead of leaving a hole. Cards that slid into the left
         * margin hide: everything lines up on the margin, with no sliver at the screen's edge. On the right, the next
         * card runs off the screen on purpose, to say there's more.
         */
        fun focus(index: Int) {
            val previous = selected
            rail.selectIndex(index)
            main.post { loadMoreSections?.invoke() }
            if (active) {
                if (previous != index) { cards[previous].dim(true); cards[index].dim(false) }
            } else light(true)
            if (page.isBrowse) updateNextRow()
            if (page.isCatalog) markChip(title)
            if (!grid) fill(items[index])
            cards[index].load()
            if (index >= items.size - AHEAD) fetchMore()
            // Racing past, the cards beside aren't where the remote will stop: fetching their art would only queue
            // full-screen downloads and decodes that compete with the row's own pictures.
            if (!held && !grid) listOf(index - 1, index + 1).mapNotNull { items.getOrNull(it) }.forEach(::warm)
            if (grid) {
                cards[index].show(true)
                moreHint.alpha = 0f
                return
            }
            val targetScroll = rail.scrollToCard(index)
            loadRest(this@Row)
            val beyond = rail.hasCardsBeyond(targetScroll, dp(PAD) / 2)
            moreHint.animate().alpha(if (beyond && mode == Mode.BROWSE && !page.isBrowse) 0.9f else 0f).setDuration(FOCUS_MS).start()
            moreHint.translationY = if (wide) dp(CARD_H - WIDE_H + WIDE_H / 2 - CARD_H / 2).toFloat() else 0f
            if (!grid && wideRow != wide) {
                wideRow = wide
                browseInfo.layoutParams = (browseInfo.layoutParams as FrameLayout.LayoutParams).apply {
                    bottomMargin = heroBottom - if (wide) dp(CARD_H - WIDE_H) else 0
                }
            }
        }

        internal fun fetchMore() {
            val more = more ?: return
            if (fetching) return
            fetching = true
            val from = items.size
            background({ more(from) }) { result ->
                fetching = false
                val known = items.map { it.id }.toSet()
                val fresh = result.getOrElse { return@background }.filter { it.id !in known } // a failed page can be asked again
                if (fresh.isEmpty()) { this.more = null; return@background }
                for (item in fresh) {
                    val card = makeCard(item, items.size)
                    items += item
                    rail.appendCard(card)
                    card.show(false) // shows once focus moves near, like the cards past the right margin
                }
                if (loaded) loadRest(this@Row)
                if (active && !grid) rail.strip.post {
                    if (active) {
                        placeCaption()
                        val beyond = rail.hasCardsBeyond(scroller.scrollX, dp(PAD) / 2)
                        moreHint.animate().alpha(if (beyond && mode == Mode.BROWSE && !page.isBrowse) 0.9f else 0f).setDuration(FOCUS_MS).start()
                    }
                }
            }
        }
    }

    // ---------- items ----------

    /** Art, logo and facts the catalog didn't send, fetched once per title from the meta addon. */


    /** [item] has all it will get: cards, the hero and the cinema waiting on it go ahead. */

    /** The hero or cinema showing [item] picks up its newest details. */


    // A channel's square or wide picture is its logo, and stands in for the title's logo above the cards.

    internal data class HomeLibrary(
        val list: List<JSONObject>,
        val continuing: List<JSONObject> = emptyList(),
        val metadata: Map<String, MetaResolution> = emptyMap(),
    )




    /** Resume: straight to the sources for the episode Continue Watching points at; with [pick] (held OK) they're all listed. */


    // ---------- vertical movement ----------

    /** Shows the focused row in the row band. */


    // ---------- memory: pictures only near the screen ----------


    /** A row scrolled sideways: its cards near the screen load, and cards far away let pictures go. */


    /**
     * "What's new" once after an update, on whichever profile opens Home first: never on a fresh install, and once per
     * version. Versions before this one kept no record, so an update is told from an install by the package's dates.
     */

    // Signed out elsewhere (or the session expired): the profile stays, with its settings, and signs in again.

    internal companion object {
        val cacheReads = java.util.concurrent.Executors.newSingleThreadExecutor()
        // Title details, newest request first, so the cards on screen get theirs before the ones scrolled past.
        val metaPool = Images.newestFirst(6)
        const val META_REFRESH_MS = 6 * 60 * 60 * 1000L // 6h: pick up new seasons/episodes for library series
        const val HEADER_H = 76 // dp
        const val WHATS_NEW_WAIT = 1_500L // ms after Home opens: its first row draws before the pop-up covers it
        // 2:3 posters, six and a bit across (56 + 7 × 120 + 6 × 16 = 992 of 960 dp): the seventh runs off the edge to
        // say there's more, like the TV apps the layout follows.
        const val CARD_W = POSTER_W
        const val CARD_H = POSTER_H
        // Continue Watching: 16:9, four across (4 × 200 + 3 × 16 = 848 dp, the row between the margins).
        const val WIDE_W = 200
        const val WIDE_H = WIDE_W * 9 / 16
        const val LIST_GAP = 12
        const val LIST_COLUMNS = 6
        const val LIST_TOP_ROOM = 8 // dp above a grid row for the focused poster's growth
        const val GRID_HERO_TOP = HEADER_H + 46
        const val GRID_TOP = GRID_HERO_TOP + 68
        const val GRID_ROW_BOTTOM = 20
        const val INFO_W = 360 // the cinema's line
        const val NAV_R = 18 // dp: the top bar's pills
        const val NAV_GAP = 4 // dp between them
        const val WARM_AFTER = 3000L // ms after launch before other pages' posters are fetched ahead
        const val SWITCH_WAIT = 300L // ms the remote rests on a page's name before it opens: passing over names opens nothing
        const val LOGO_W = 360 // the cinema's title logo
        const val LOGO_H = 100
        const val ROW_TOP_ROOM = HEADING_GAP + 8 // dp between the row title and its cards, plus the focused card's growth
        const val ROW_BOTTOM_ROOM = 40 // room for the focused caption below the poster
        const val SAFE_BOTTOM = 28
        const val CAPTION_BOTTOM = 16 // dp: low enough to leave the focused card a clear gap
        const val HOME_SYNOPSIS_W = 445
        const val HOME_HERO_WAIT = 150L
        const val HOME_ART_EXIT_MS = 100L
        const val HOME_ART_MS = 220L
        const val QUIET = 0.65f // the next row remains visible without competing with the active one
        const val HERO_GAP = SECTION_GAP // dp between the focused title's block and the row heading below it
        const val RISE = 200 // dp the rows travel when they come up from the cinema
        // Cards a row starts with (a screenful and a bit), then how many come at a time as the remote nears its end.
        // Building every row's 25 cards at once held the main thread for over a second on a page switch (about 3.6 ms
        // a card), so the first row's posters, already decoded, didn't show until every row was made.
        const val FOCUS_ROOM = 8 // dp around the title block for a focused pill to grow into
        const val START = ROW_START_CARDS
        const val ROW_LATER = 350L // ms after a page opens before its rows out of sight are made
        const val ROW_STAGGER = 60L // ms between them
        const val PAGE = 12
        const val AHEAD = 8 // cards from a row's end when the next page is asked for: early enough that a row of 9 grows before it would stop short of the margin
        const val FIRST = 10 // cards per row loaded before it's scrolled sideways (a screenful, the one past the edge, one more)
        const val CINEMA_MAX = 8
        const val IDLE = 5 * 60_000L // ms without a key before the cinema takes over (the TV's own screensaver: 10 min)
        const val DIM_AFTER = 10_000L
        const val ANIMATION = 16 // TMDB's Animation genre: every anime has it, so the anime genre list leaves it out
        const val GENRE_ROWS = 6 // genre rows (and chips) at most on Shows and Movies
        const val CATALOG_WAIT = 6_000
        const val ADVANCE = 20_000L // ms each cinema title shows
        const val REVEAL_WAIT = 1200L // ms the cinema waits for a title's art and logo before showing its words anyway
    }
}

/** A catalog type's tab name: Anime in the viewer's language, any other type as the add-on writes it. */
internal fun typeTabName(c: Context, type: String) =
    if (type == "anime") c.getString(R.string.tab_anime) else type.replaceFirstChar { it.uppercase() }

/**
 * The tabs after Home, in Vesper's own order, for add-ons that list catalogs of these [types]: Discover, Shows and Movies always,
 * Live for channels, sport or events, one "type:<type>" per other type ([extraPageTypes]), then My List ("library").
 */
internal fun tabsFor(types: List<String>): List<String> =
    listOf("discover", "shows", "movies") + listOfNotNull("live".takeIf { types.any(::isLiveType) }) +
        extraPageTypes(types).map { "type:$it" } + "library"

/**
 * [available] tabs in the order the viewer [saved] in Settings › Tabs. One they never placed (a new add-on's) goes next
 * to the tab it follows in [available]; a saved one that's gone (its add-on removed) is left out.
 */
internal fun orderTabs(saved: List<String>, available: List<String>): List<String> {
    val out = saved.filter { it in available }.distinct().toMutableList()
    available.forEachIndexed { i, id ->
        if (id in out) return@forEachIndexed
        val after = available.take(i).lastOrNull { it in out }
        out.add(if (after == null) 0 else out.indexOf(after) + 1, id)
    }
    return out
}

/** Keep the saved places of add-on tabs that are unavailable in the current menu. */
internal fun saveTabOrder(saved: List<String>, reordered: List<String>): List<String> {
    val remaining = reordered.iterator()
    return saved.distinct().map { if (it in reordered) remaining.next() else it } + remaining.asSequence().toList()
}

/**
 * The catalog types that get a page of their own, in the add-ons' order: all but movie and series (Movies and Shows)
 * and the live ones (Live). A type is a word an add-on picks, so a new one gets a page without a code change.
 */
internal fun extraPageTypes(types: List<String>): List<String> =
    types.map { it.trim().lowercase() }.filter { it.isNotEmpty() && it != "movie" && it != "series" && !isLiveType(it) }.distinct()

internal fun inYear(titleYear: String?, year: Int): Boolean =
    titleYear?.take(4)?.toIntOrNull() == year

/** A title's [year] ("1999", "2019–2023") in [decade]: 2010 is 2010–2019, 0 is before 1980. No year is in none. */
internal fun inDecade(year: String?, decade: Int): Boolean {
    val y = year?.take(4)?.toIntOrNull() ?: return false
    return if (decade == 0) y < 1980 else y in decade..decade + 9
}

internal fun nextHeroMaxLines(top: Int, minTop: Int, maxLines: Int): Int? =
    (maxLines - 1).takeIf { top < minTop && maxLines > 1 }

/** Returns true when cached in-memory metadata should be refreshed against [ttlMs]. */
internal fun isMetaExpired(
    type: String,
    fetchedAtMs: Long?,
    ttlMs: Long,
    nowMs: Long = System.currentTimeMillis(),
): Boolean = type != "movie" && (fetchedAtMs == null || nowMs - fetchedAtMs >= ttlMs)

internal data class MetaResolution(val meta: Meta, val fresh: Boolean)

/** Returns [nowMs] for freshly loaded metadata, or preserves [previousFetchedAtMs] (defaulting to 0L) for expired offline fallback. */
internal fun preservedMetaTimestamp(
    fresh: Boolean,
    previousFetchedAtMs: Long?,
    nowMs: Long = System.currentTimeMillis(),
): Long = if (fresh) nowMs else previousFetchedAtMs ?: 0L

/**
 * Reads fresh saved meta within [ttl], refreshes online if needed, and falls back to expired cache offline. A null
 * [fetchRemote] never touches the network: a screen's first draw from disk must not wait on it (a series last
 * fetched over 6 h ago held Continue on the network at every morning start); the refresh that follows fetches.
 */
internal fun resolveMetaWithOfflineFallback(
    ttl: Long?,
    readSaved: (Long?) -> Meta?,
    fetchRemote: (() -> Meta?)?,
): MetaResolution? =
    readSaved(ttl)?.let { MetaResolution(it, fresh = true) }
        ?: fetchRemote?.let { runCatching { it() }.getOrNull() }?.let { MetaResolution(it, fresh = true) }
        ?: if (ttl != null) readSaved(null)?.let { MetaResolution(it, fresh = false) } else null
