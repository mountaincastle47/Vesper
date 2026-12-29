package dev.vesper

import dev.vesper.MainActivity.Companion.cacheReads
import dev.vesper.MainActivity.Companion.metaPool
import dev.vesper.MainActivity.Companion.META_REFRESH_MS
import dev.vesper.MainActivity.Companion.HEADER_H
import dev.vesper.MainActivity.Companion.WHATS_NEW_WAIT
import dev.vesper.MainActivity.Companion.CARD_W
import dev.vesper.MainActivity.Companion.CARD_H
import dev.vesper.MainActivity.Companion.WIDE_W
import dev.vesper.MainActivity.Companion.WIDE_H
import dev.vesper.MainActivity.Companion.LIST_GAP
import dev.vesper.MainActivity.Companion.LIST_COLUMNS
import dev.vesper.MainActivity.Companion.LIST_TOP_ROOM
import dev.vesper.MainActivity.Companion.GRID_HERO_TOP
import dev.vesper.MainActivity.Companion.GRID_TOP
import dev.vesper.MainActivity.Companion.GRID_ROW_BOTTOM
import dev.vesper.MainActivity.Companion.INFO_W
import dev.vesper.MainActivity.Companion.NAV_R
import dev.vesper.MainActivity.Companion.NAV_GAP
import dev.vesper.MainActivity.Companion.WARM_AFTER
import dev.vesper.MainActivity.Companion.SWITCH_WAIT
import dev.vesper.MainActivity.Companion.LOGO_W
import dev.vesper.MainActivity.Companion.LOGO_H
import dev.vesper.MainActivity.Companion.ROW_TOP_ROOM
import dev.vesper.MainActivity.Companion.ROW_BOTTOM_ROOM
import dev.vesper.MainActivity.Companion.SAFE_BOTTOM
import dev.vesper.MainActivity.Companion.CAPTION_BOTTOM
import dev.vesper.MainActivity.Companion.HOME_SYNOPSIS_W
import dev.vesper.MainActivity.Companion.HOME_HERO_WAIT
import dev.vesper.MainActivity.Companion.HOME_ART_EXIT_MS
import dev.vesper.MainActivity.Companion.HOME_ART_MS
import dev.vesper.MainActivity.Companion.QUIET
import dev.vesper.MainActivity.Companion.HERO_GAP
import dev.vesper.MainActivity.Companion.RISE
import dev.vesper.MainActivity.Companion.FOCUS_ROOM
import dev.vesper.MainActivity.Companion.START
import dev.vesper.MainActivity.Companion.ROW_LATER
import dev.vesper.MainActivity.Companion.ROW_STAGGER
import dev.vesper.MainActivity.Companion.PAGE
import dev.vesper.MainActivity.Companion.AHEAD
import dev.vesper.MainActivity.Companion.FIRST
import dev.vesper.MainActivity.Companion.CINEMA_MAX
import dev.vesper.MainActivity.Companion.IDLE
import dev.vesper.MainActivity.Companion.DIM_AFTER
import dev.vesper.MainActivity.Companion.ANIMATION
import dev.vesper.MainActivity.Companion.GENRE_ROWS
import dev.vesper.MainActivity.Companion.CATALOG_WAIT
import dev.vesper.MainActivity.Companion.ADVANCE
import dev.vesper.MainActivity.Companion.REVEAL_WAIT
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
import dev.vesper.MainActivity.Page
import dev.vesper.MainActivity.Mode
import dev.vesper.MainActivity.ListFilter
import dev.vesper.MainActivity.ListSort
import dev.vesper.MainActivity.Item
import dev.vesper.MainActivity.Shelf
import dev.vesper.MainActivity.Row
import dev.vesper.MainActivity.HomeLibrary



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


internal fun MainActivity.showPage(p: Page) {
    val opened = android.os.SystemClock.uptimeMillis()
    cancelBrowseHero()
    if (page.polishedRail || p.polishedRail || page.isGrid || p.isGrid) resetArt()
    dimHome(false)
    if (p != page) {
        genre = null // a genre belongs to the page it was picked on
        jumpTo = null
        genreStrip.removeAllViews()
        genreChips.clear()
    }
    page = p
    val grid = p.isGrid
    val gridTop = GRID_TOP + 40
    if (grid) listPosterWidth = libraryPosterWidth()
    scroller.layoutParams = (scroller.layoutParams as FrameLayout.LayoutParams).apply {
        topMargin = if (grid) dp(gridTop) else browseRowTop
        height = if (grid) resources.displayMetrics.heightPixels - dp(gridTop) else browseRowH
    }
    browseInfo.layoutParams = (browseInfo.layoutParams as FrameLayout.LayoutParams).apply {
        gravity = if (grid) Gravity.TOP else Gravity.BOTTOM
        topMargin = if (grid) dp(GRID_HERO_TOP + 12) else 0
        bottomMargin = if (grid) 0 else heroBottom
        width = if (grid) artW - dp(2 * (PAD - FOCUS_ROOM)) else dp(HERO_W + 2 * FOCUS_ROOM)
    }
    val titleSize = if (grid) SERIF_TITLE else SERIF_HERO
    heroName.textSize = titleSize
    val heroLeading = android.util.TypedValue.applyDimension(android.util.TypedValue.COMPLEX_UNIT_SP,
        LEADING.getValue(titleSize), resources.displayMetrics)
    heroName.setLineSpacing(heroLeading - heroName.paint.getFontMetricsInt(null), 1f)
    heroName.maxLines = 2
    heroLogo.maxHeight = dp(if (grid) 46 else 55)
    heroLogo.maxWidth = dp(if (grid) 280 else Int.MAX_VALUE)
    browseInfo.getChildAt(0).layoutParams = LinearLayout.LayoutParams(if (grid) -1 else -2, -2)
    browseInfo.getChildAt(1).marginTop(if (grid) 12 else 8)
    for (i in 1 until browseInfo.childCount) {
        browseInfo.getChildAt(i).visibility = if (!grid || i == 1) View.VISIBLE else View.GONE
    }
    heroAbout.maxWidth = if (p == Page.HOME) dp(HOME_SYNOPSIS_W) else if (p.hasGenreShortcuts) dp(HERO_W) else Int.MAX_VALUE
    wideRow = false
    librarySlot = null
    listShade.visibility = if (grid) View.VISIBLE else View.GONE
    // The focused title's art shows behind its name and details, then darkens fully before the posters start.
    listShade.background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
        intArrayOf(0x800E0C0A.toInt(), 0xD90E0C0A.toInt(), 0xF20E0C0A.toInt(), 0xF50E0C0A.toInt()))
    val g = ++generation
    loadMoreSections = null
    restoreCatalogFocus = null
    refreshAddons = null
    main.removeCallbacks(focusTop)
    main.removeCallbacks(heroTop)
    refreshLibrary = null
    touched = false
    arrangeTabs()
    styleNav()
    content.removeAllViews()
    warningHost.removeAllViews()
    pageWarning = null
    rows.forEach { r -> r.cards.forEach { it.unload() } }
    rows.clear()
    genreStrip.animate().cancel()
    genreStrip.alpha = 1f
    genreStrip.isFillViewport = grid
    genreStrip.visibility = if (p.isCatalog) View.INVISIBLE else if (grid) View.VISIBLE else View.GONE
    if (p == Page.LIBRARY) showListChips()
    else if (p == Page.DISCOVER) { genreStrip.removeAllViews(); genreChips.clear(); discoverChips.clear() }
    else if (!p.isCatalog) { genreStrip.removeAllViews(); genreChips.clear() }
    cardCaption.visibility = View.GONE
    cardUnderline.visibility = View.INVISIBLE
    nextRowHint.visibility = View.GONE
    moreHint.alpha = 0f
    lastHiddenRows = Settings.hiddenRows(this)
    if (p == Page.HOME) { lastFeaturedHome = Settings.featuredHome(this); cinema = emptyList() } // other pages keep Home's, so the screensaver works there too
    focusedSomething = false
    // The last page's title goes with it; an empty page (no library yet, no catalogs) shows none.
    heroItem = null
    browseInfo.exit(FOCUS_MS).alpha(0f).start()
    scroller.scrollTo(0, 0)
    mode = Mode.BROWSE
    main.removeCallbacks(advance)
    scroller.visibility = View.VISIBLE
    scroller.translationY = 0f
    scroller.alpha = 1f
    stage.isFocusable = false
    chrome()
    measureFirstRow(g, opened)
    val key = profile.authKey

    // Keep cached rows visible if a refresh fails.
    var failure: View? = null
    fun failedToLoad(error: Throwable) {
        forgetIfSessionGone(error)
        if (failure != null || isFinishing) return
        val view = failed(failureMessage(if (p == Page.HOME || grid) R.string.library_load_failed else R.string.home_unreachable,
            failureOf(error))) { showPage(page) }
        failure = view
        content.addView(view, 0, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(PAD) })
        view.post { if (view.isAttachedToWindow && !focusedSomething && !header.hasFocus()) view.getChildAt(1).requestFocus() }
    }
    fun clearFailure() {
        failure?.let(content::removeView)
        failure = null
    }

    if (p == Page.HOME || p == Page.LIBRARY) {
        val slot = slot()
        if (grid) librarySlot = slot
        var shown: String? = null // what's on screen, to tell whether the fresh library changed anything
        var fresh = false
        fun show(prepared: HomeLibrary, force: Boolean = false) {
            val (list, cw, metadata) = prepared
            val now = System.currentTimeMillis()
            metadata.forEach { (id, resolved) ->
                cacheMeta(id, resolved.meta, preservedMetaTimestamp(resolved.fresh, metaFetchedAt[id], now))
            }
            val what = (if (p == Page.HOME) cw else list).joinToString {
                val state = it.state
                "${it.optString("_id")}:${it.optString("_mtime")}:${it.optBoolean("removed")}:${state.optLong("timeOffset")}:${state.optLong("duration")}:${state.text("video_id")}"
            }
            // Saved copies wait once the remote is in use; Stremio's own answer always goes in (focus stays on
            // its title below), or a stale disk copy could hide a show for the whole visit.
            if (what == shown || (shown != null && touched && !force)) return
            val firstShow = shown == null
            shown = what
            // The remote was on one of these titles: it stays on that title wherever it moved (watched: to the front).
            val inSlot = currentFocus?.let { isInside(it, slot) } == true
            val was = if (inSlot) currentFocus?.tag else null
            library = list
            if (p == Page.HOME) Profiles.active(this)?.let { me ->
                val syncGeneration = WatchNext.currentGeneration()
                background({ WatchNext.sync(applicationContext, me.authKey, cw, me.pin != null, syncGeneration) }) {}
            }
            rows.filter { isInside(it.view, slot) }.forEach { r -> r.cards.forEach { it.unload() }; rows.remove(r) }
            slot.removeAllViews()
            if (p == Page.HOME) {
                val items = cw.map(::libraryItem)
                if (items.isNotEmpty()) {
                    slot.addView(row(getString(R.string.row_continue), items.take(initialRowCards(false)), later(items), continueRow = true).view)
                    android.util.Log.d("Vesper", "page ${p.label}: Continue in ${android.os.SystemClock.uptimeMillis() - opened} ms")
                    startCinema(items.take(CINEMA_MAX))
                } else if (inSlot && firstRow() == null) {
                    cancelBrowseHero()
                    heroItem = null
                    browseInfo.alpha = 0f
                    resetArt()
                }
            } else {
                showLibrary(slot, was)
            }
            if (inSlot && p == Page.HOME) {
                val target = was?.let { slot.findViewWithTag<View>(it) } ?: rows.firstOrNull { isInside(it.view, slot) }?.cards?.firstOrNull()
                if (target?.requestFocus() != true && firstRow()?.focusFirst() != true) navItems[page]?.requestFocus()
            }
            // Continue came in after a quicker row below took the first focus: the remote starts on Continue.
            else if (p == Page.HOME && firstShow && !touched && focusedSomething && scroller.hasFocus())
                rows.firstOrNull { isInside(it.view, slot) }?.focusFirst()
        }
        val remembered = library.takeIf { it.isNotEmpty() }
        if (grid && remembered != null) show(HomeLibrary(remembered))
        else {
            val known = if (grid) emptyMap() else metas.toMap()
            val knownFetchedAt = if (grid) emptyMap() else metaFetchedAt.toMap()
            background({
                (Stremio.savedLibrary(key) ?: remembered)?.let { prepareLibrary(it, known, knownFetchedAt, key, grid, offline = true) }
            }, cacheReads) { r -> if (g == generation && !fresh) r.getOrNull()?.let { show(it) } }
        }
        var libraryRequest = 0
        fun ask() {
            val request = ++libraryRequest
            val known = if (grid) emptyMap() else metas.toMap()
            val knownFetchedAt = if (grid) emptyMap() else metaFetchedAt.toMap()
            background({ prepareLibrary(Stremio.library(key), known, knownFetchedAt, key, grid) }) { result ->
                if (g != generation || request != libraryRequest) return@background
                result.fold({
                    fresh = true
                    clearFailure()
                    show(it, force = true)
                }) { failedToLoad(it) }
            }
        }
        ask()
        refreshLibrary = ::ask
    }
    if (p == Page.LIBRARY) return
    if (p == Page.DISCOVER) return showDiscover(g)

    val catalogSlots = linkedMapOf<String, FrameLayout>()
    var catalogBuild = 0
    var noCatalogs: View? = null
    var catalogWarning: View? = null
    val catalogFailures = linkedMapOf<String, Failure>()
    val failedAddons = linkedMapOf<String, String>() // row key to the add-on whose catalog failed
    var builtFrom: List<Pair<String, String>>? = null
    // The card names the add-ons that failed and what went wrong, so the viewer knows which one to fix in Stremio.
    fun catalogMessage(): String? {
        val reason = catalogFailures.values.firstOrNull() ?: return null
        val names = failedAddons.values.filter { it.isNotBlank() }.distinct().joinToString(", ")
        if (names.isEmpty()) return failureMessage(R.string.catalog_incomplete, reason)
        return "${getString(R.string.catalog_addon_failed, names)}: ${getString(reason.message)}\n" +
            getString(reason.advice)
    }
    fun catalogStatus(key: String, failure: Failure?, addon: String? = null) {
        val oldMessage = catalogMessage()
        val previous = if (failure == null) catalogFailures.remove(key) else catalogFailures.put(key, failure)
        if (failure == null || addon == null) failedAddons.remove(key) else failedAddons[key] = addon
        if (previous == failure) return
        if (failure != null) FailureLog.record(FailureLog.Operation.CATALOG, failure)
        else if (previous != null) FailureLog.record(FailureLog.Operation.CATALOG, previous, recovered = true)
        val message = catalogMessage()
        if (message == oldMessage) return
        val restoreFocus = catalogWarning?.hasFocus() == true
        catalogWarning?.let(warningHost::removeView)
        catalogWarning = message?.let {
            failed(it) { showPage(p) }.also { card ->
                warningHost.addView(card, FrameLayout.LayoutParams(dp(320), -2))
                if (restoreFocus) card.getChildAt(1).requestFocus()
            }
        }
        pageWarning = catalogWarning?.let { (it as android.view.ViewGroup).getChildAt(1) }
    }
    fun build(addons: List<Addon>) {
        if (g != generation) return
        showLiveTab(addons)
        val ids = addons.map { it.id to it.transportUrl }
        if (builtFrom == ids) return
        builtFrom = ids
        val build = ++catalogBuild
        loadMoreSections = null
        val oldSlots = catalogSlots.toMutableMap()
        val focusedRow = rows.firstOrNull { it.view.hasFocus() && it.view.parent in oldSlots.values }
        val focused = currentFocus as? MediaCardView
        val focusedTag = focused?.tag?.takeIf { focusedRow != null }
        catalogSlots.clear()
        noCatalogs?.let(content::removeView)
        noCatalogs = null
        catalogWarning?.let(warningHost::removeView)
        catalogWarning = null
        catalogFailures.clear()
        failedAddons.clear()
        val featuredHome = p == Page.HOME && Settings.featuredHome(this@showPage)
        // Each catalog on its page under a plain name, personal rows first; the sort keeps the addons' order within a rank.
        val shelves = addons.flatMap { it.catalogs }.mapNotNull { c ->
            shelf(c)?.takeIf { it.page == p || (featuredHome && (it.page == Page.MOVIES || it.page == Page.SHOWS) && it.rank <= 2) }?.let { c to it }
        }.sortedBy { it.second.rank }
        val catalogs = shelves.map { it.first }
        if (catalogs.isEmpty()) {
            val none = when (p) {
                Page.HOME -> R.string.home_no_picks
                Page.MOVIES -> R.string.page_no_movie_catalogs
                Page.LIVE -> R.string.page_no_live_catalogs
                else -> R.string.page_no_show_catalogs
            }
            // Home holds only Continue and Watchly's picks, so a new account sees nothing there without a word.
            noCatalogs = text(none, BODY, color = TEXT_2).apply {
                setPadding(dp(PAD), 0, dp(PAD), 0)
                content.addView(this)
            }
        }
        val genres = catalogGenres(catalogs.flatMap { it.genres }.map { if (p.hasGenreShortcuts) genreLabel(it) else it })
        val hiddenRows = Settings.hiddenRows(this@showPage)
        val sections = sections(p, shelves, featuredHome).filterNot { it.first in hiddenRows }
        val initialSections = maxOf(nextCatalogSection(sections.size, 0), minOf(oldSlots.size, sections.size))
        val genreNames = (if (p.isCatalog) sections.take(initialSections).map { it.first }.filter { name -> genres.any { it.equals(name, true) } }
            else emptyList()).toMutableList()
        val genreResults = mutableMapOf<String, Boolean>()
        if (p.isCatalog && !p.hasGenreShortcuts && genreNames.isEmpty()) {
            showGenreChips(emptyList())
            genreStrip.visibility = View.VISIBLE
        }
        // Keep request and view work bounded even when an account has many catalogs.
        var batchPending = 0
        fun buildSection(i: Int) {
            val section = sections[i]
            val (title, sources, picked) = section
            if (p.isCatalog && genres.any { it.equals(title, true) } && title !in genreNames) genreNames += title
            val rowCatalogs = sources.map { it.first }
            val genreFallback = p.hasGenreShortcuts && picked != null
            val key = catalogAnswerKey(p.label, title, picked, rowCatalogs.map { c ->
                "${c.addon.transportUrl}/${c.type}/${c.id}"
            })
            val reused = oldSlots.remove(key)
            val slot = (reused ?: slot()).also { catalogSlots[key] = it }
            val kept = answers[key]
            val sourceAnswers = arrayOfNulls<Pair<List<Meta>, Boolean>>(rowCatalogs.size)
            val failures = arrayOfNulls<Failure>(rowCatalogs.size)
            var completed = 0
            var reported = false
            var rowVersion = 0
            lateinit var onAnswer: (Result<List<Pair<List<Meta>, Boolean>>>) -> Unit
            onAnswer = onAnswer@{ answer ->
                if (g != generation || build != catalogBuild) return@onAnswer
                val version = ++rowVersion
                val results = answer.getOrNull() ?: emptyList()
                val items = results.flatMap { it.first }.filterNot { isAddonMessage(it.name) }.distinctBy { it.id }.map(::metaItem)
                if (p == Page.HOME && cinema.isEmpty() && items.isNotEmpty()) startCinema(items.take(CINEMA_MAX))
                if (completed == rowCatalogs.size && !reported) {
                    reported = true
                    batchPending--
                    if (batchPending == 0) main.post { loadMoreSections?.invoke() }
                }
                if (completed == rowCatalogs.size && title in genreNames) {
                    genreResults[title] = items.isNotEmpty()
                    // Resolve empty rows before showing chips; off-screen row views arrive later.
                    val readyGenres = if (p.hasGenreShortcuts) genreNames.filter { genreResults[it] == true }
                        else settledGenres(genreNames, genreResults)
                    readyGenres?.takeIf { !p.hasGenreShortcuts || it.isNotEmpty() &&
                        genreChips.keys.filterNotNull() != it }?.let { ready ->
                        val wasVisible = genreStrip.visibility == View.VISIBLE
                        showGenreChips(ready)
                        rows.firstOrNull { row -> currentFocus?.let { isInside(it, row.view) } == true }
                            ?.title?.let(::markChip)
                        genreStrip.visibility = View.VISIBLE
                        if (!wasVisible) {
                            genreStrip.alpha = 0f
                            genreStrip.enter(QUICK_MS).alpha(1f).start()
                        }
                    }
                }
                // The rest of the first page first, then the addon's next pages when it takes `skip`.
                // shortcut: genre rows use each source's first page; add genre-aware paging if those rows feel short.
                val more: ((Int) -> List<Item>)? = if (rowCatalogs.size == 1) {
                    val catalog = rowCatalogs[0]
                    if (catalog.pages && picked == null) { from ->
                        if (from < items.size) items.drop(from).take(PAGE)
                        else catalog.addon.catalog(catalog, from).filterNot { isAddonMessage(it.name) }.map(::metaItem)
                    } else later(items)
                } else {
                    val all = items.toMutableList()
                    val counts = results.map { it.first.size }.toMutableList()
                    val exhausted = BooleanArray(rowCatalogs.size)
                    val nextPage: (Int) -> List<Item> = { from ->
                        if (from >= all.size && picked == null) for (j in rowCatalogs.indices) {
                            val catalog = rowCatalogs[j]
                            if (!catalog.pages || exhausted[j]) continue
                            val next = catalog.addon.catalog(catalog, counts[j])
                            counts[j] += next.size
                            exhausted[j] = next.isEmpty()
                            val known = all.map { it.id }.toSet()
                            all += next.filter { it.id !in known && !isAddonMessage(it.name) }.distinctBy { it.id }.map(::metaItem)
                            if (all.size > from) break
                        }
                        all.drop(from).take(PAGE)
                    }
                    nextPage
                }
                // Build nearby rows first, spacing the others within this small batch across frames.
                fun add() {
                    if (g != generation || build != catalogBuild || version != rowVersion) return
                    if (items.isEmpty()) { if (completed == rowCatalogs.size) main.post { loadMoreSections?.invoke() }; return }
                    val old = rows.firstOrNull { it.view.parent === slot }
                    if (old != null && reused != null && old.pendingUpdate == null && results == kept) return
                    if (old?.view?.hasFocus() == true) { old.pendingUpdate = ::add; return }
                    old?.let { it.cards.forEach { card -> card.unload() }; rows.remove(it); slot.removeAllViews() }
                    val restoreIndex = if (focusedTag != null && title == focusedRow?.title &&
                        (focused.isAttachedToWindow || restoreCatalogFocus != null))
                        items.indexOfFirst { "card:${it.id}" == focusedTag } else -1
                    val initial = maxOf(initialRowCards(p == Page.LIVE), restoreIndex + 1)
                    val made = row(title, items.take(maxOf(initial, old?.items?.size ?: initial)), more, wide = (p == Page.LIVE))
                    slot.addView(made.view)
                    restoreCatalogFocus?.invoke()
                    updateNextRow()
                    if (jumpTo == title) { jumpTo = null; made.view.post { made.focusFirst() } }
                }
                if (i < 2) add() else main.postDelayed(::add, (i % 4) * ROW_STAGGER)
                // Nothing to continue: the cinema shows the first catalog's top titles instead.
                main.post(::updateImages)
            }
            // Answers already read this session (or warmed from disk) build the row at once: switching to a page
            // doesn't wait for the thread pool behind the last page's refreshes. A disk answer (true) refreshes
            // once; after that the row is marked done for the session.
            fun update() {
                val current = sourceAnswers.map { it ?: (emptyList<Meta>() to true) }
                val failed = failures.indexOfFirst { it != null }
                val failure = failures.getOrNull(failed)
                if (failure != null) answers.remove(key)
                else if (current.any { it.first.isNotEmpty() }) answers[key] = current
                catalogStatus(key, failure, rowCatalogs.getOrNull(failed)?.addon?.name)
                onAnswer(Result.success(current))
            }
            fun refresh(index: Int) {
                val catalog = rowCatalogs[index]
                val option = if (genreFallback) genreOption(catalog.genres, picked!!) else picked
                background({ catalog.addon.catalog(catalog, option, CATALOG_WAIT) }) { fresh ->
                    if (g != generation || build != catalogBuild) return@background
                    failures[index] = fresh.exceptionOrNull()?.let(::failureOf)
                    fresh.getOrNull()?.let { sourceAnswers[index] = it to false }
                    update()
                }
            }
            if (kept != null && kept.size == rowCatalogs.size) {
                kept.forEachIndexed { index, answer -> sourceAnswers[index] = answer }
                completed = rowCatalogs.size
                update()
                rowCatalogs.indices.filter { kept[it].second }.forEach(::refresh)
            } else if (genreFallback) {
                fun accept(answer: List<Pair<List<Meta>, Boolean>>) {
                    if (g != generation || build != catalogBuild) return
                    answer.forEachIndexed { index, result -> sourceAnswers[index] = result }
                    completed = rowCatalogs.size
                    update()
                }
                fun firstGenre(read: (Addon.Catalog, String) -> List<Meta>): Pair<List<Pair<List<Meta>, Boolean>>, Failure?> {
                    val results = MutableList(rowCatalogs.size) { emptyList<Meta>() to false }
                    var failure: Failure? = null
                    for ((index, catalog) in rowCatalogs.withIndex()) {
                        val option = genreOption(catalog.genres, picked!!) ?: continue
                        val items = runCatching { read(catalog, option) }.getOrElse {
                            if (failure == null) failure = failureOf(it)
                            emptyList()
                        }
                            .filterNot { isAddonMessage(it.name) }
                        if (items.isNotEmpty()) {
                            results[index] = items to false
                            break
                        }
                    }
                    return results to failure
                }
                background({ firstGenre { catalog, option -> catalog.addon.savedCatalog(catalog, option).orEmpty() } }, cacheReads) { answer ->
                    if (g != generation || build != catalogBuild) return@background
                    val saved = answer.getOrNull()?.first.orEmpty()
                    if (saved.any { it.first.isNotEmpty() }) accept(saved.map { it.first to it.first.isNotEmpty() })
                    background({ firstGenre { catalog, option -> catalog.addon.catalog(catalog, option, CATALOG_WAIT) } }) { result ->
                        if (g != generation || build != catalogBuild) return@background
                        val (fresh, failure) = result.getOrElse { emptyList<Pair<List<Meta>, Boolean>>() to failureOf(it) }
                        failures[0] = failure
                        if (saved.none { it.first.isNotEmpty() } || fresh.any { it.first.isNotEmpty() }) accept(fresh)
                        else update()
                    }
                }
            } else rowCatalogs.forEachIndexed { index, catalog ->
                fun accept(items: List<Meta>, cached: Boolean, failure: Failure? = null) {
                    if (g != generation || build != catalogBuild) return
                    sourceAnswers[index] = items to cached
                    failures[index] = failure
                    completed++
                    update()
                    if (cached) refresh(index)
                }
                background({ catalog.addon.savedCatalog(catalog, picked) }, cacheReads) { answer ->
                    if (g != generation || build != catalogBuild) return@background
                    val saved = answer.getOrNull()
                    if (saved != null) accept(saved, cached = true)
                    else background({ catalog.addon.catalog(catalog, picked, CATALOG_WAIT) }) { result ->
                        accept(result.getOrDefault(emptyList()), cached = false, failure = result.exceptionOrNull()?.let(::failureOf))
                    }
                }
            }
        }
        var nextSection = initialSections
        batchPending = nextSection
        for (i in 0 until nextSection) buildSection(i)
        oldSlots.values.forEach { slot ->
            rows.firstOrNull { it.view.parent === slot }?.let { row ->
                row.cards.forEach { it.unload() }
                rows.remove(row)
            }
            content.removeView(slot)
        }
        val first = content.childCount - catalogSlots.size
        catalogSlots.values.forEachIndexed { index, slot ->
            if (content.indexOfChild(slot) != first + index) {
                content.removeView(slot)
                content.addView(slot, first + index)
            }
        }
        oldSlots.clear()
        if (focusedTag != null && !(focused.isAttachedToWindow && focused.isFocused)) {
            navItems[p]?.requestFocus()
            val fallback = currentFocus
            restoreCatalogFocus = restore@{
                if (currentFocus !== fallback) {
                    restoreCatalogFocus = null
                    return@restore
                }
                val sameRow = rows.firstNotNullOfOrNull { row ->
                    row.view.takeIf { row.title == focusedRow?.title }?.findViewWithTag<View>(focusedTag)
                }
                val card = sameRow ?: rows.firstNotNullOfOrNull { it.view.findViewWithTag<View>(focusedTag) }
                if (card?.requestFocus() == true) {
                    restoreCatalogFocus = null
                    android.util.Log.d("Vesper", "page ${p.label}: restored catalog focus")
                }
            }
            restoreCatalogFocus?.invoke()
        }
        main.post { updateNextRow(); updateImages() }
        loadMoreSections = {
            val focusedSlot = rows.firstOrNull { it.view.hasFocus() }?.view?.parent as? View
            val nearFocus = focusedSlot != null && content.indexOfChild(focusedSlot) >= content.childCount - 3
            val nearEnd = batchPending == 0 && scroller.scrollY + scroller.height >= content.height - dp(350)
            if (g == generation && build == catalogBuild && nextSection < sections.size && (nearFocus || nearEnd)) {
                val end = nextCatalogSection(sections.size, nextSection)
                batchPending = end - nextSection
                for (i in nextSection until end) buildSection(i)
                nextSection = end
            }
        }
    }
    background({ Stremio.savedAddons(key) }, cacheReads) { r -> if (builtFrom == null) r.getOrNull()?.let(::build) }
    var addonRequest = 0
    fun checkAddons() {
        val request = ++addonRequest
        background({ Stremio.addons(key, refresh = true) }) { r ->
            if (g == generation && request == addonRequest) r.fold({
                catalogStatus("add-ons", null)
                build(it)
            }) {
                if (builtFrom == null && p != Page.HOME) failedToLoad(it)
                else {
                    forgetIfSessionGone(it)
                    if (!isFinishing) catalogStatus("add-ons", failureOf(it))
                }
            }
        }
    }
    checkAddons()
    refreshAddons = ::checkAddons
}

internal fun MainActivity.buildGridChips(
    tab: Page,
    rememberedKey: String? = null,
    fallbackKey: String? = null,
    build: (add: (key: String, label: String, selected: Boolean, margin: Int, list: Boolean, click: () -> Unit) -> TextView) -> Unit,
) {
    genreStrip.removeAllViews()
    genreChips.clear()
    val chips = mutableListOf<TextView>()
    val line = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(PAD), dp(2), dp(PAD), dp(2)) }
    fun add(key: String, label: String, selected: Boolean, margin: Int = 6, list: Boolean = false, click: () -> Unit): TextView =
        (if (list) dropdown(label) else chip(label, selected)).apply {
            tag = key
            id = View.generateViewId()
            nextFocusUpId = navItems[tab]?.id ?: View.NO_ID
            setOnFocusChangeListener { v, has ->
                v.background = listChipBackground(has)
                v.grow(has, CHIP_GROW).start()
                setTextColor(if (has || v.isSelected || list) TEXT else TEXT_2)
                if (has) lastListChip = this
            }
            background = listChipBackground(false)
            setOnClickListener { click() }
            line.addView(this, LinearLayout.LayoutParams(-2, dp(CHIP_H)).apply { if (line.childCount > 0) marginStart = dp(margin) })
            chips += this
        }
    build(::add)
    val supportsRtl = (applicationInfo.flags and android.content.pm.ApplicationInfo.FLAG_SUPPORTS_RTL) != 0
    val rtl = isStripRtl(supportsRtl, resources.configuration.layoutDirection)
    chips.firstOrNull()?.let { if (rtl) it.nextFocusRightId = it.id else it.nextFocusLeftId = it.id }
    chips.lastOrNull()?.let { if (rtl) it.nextFocusLeftId = it.id else it.nextFocusRightId = it.id }
    genreStrip.addView(line)
    genreStrip.visibility = View.VISIBLE
    if (rememberedKey != null) {
        discoverChipIndex(chips.map { it.tag as String }, rememberedKey, fallbackKey.orEmpty())?.let { index ->
            chips[index].let { lastListChip = it; it.requestFocus() }
        }
    }
}

internal fun MainActivity.showListChips(focusKey: String? = null) {
    val focused = focusKey ?: lastListChip?.takeIf { it.isAttachedToWindow && it.hasFocus() }?.tag as? String
    listFilterChips.clear()
    lastListChip = null
    buildGridChips(Page.LIBRARY, focused) { add ->
        listOf(
            Triple("all", ListFilter.ALL, getString(R.string.filter_all)),
            Triple("movie", ListFilter.MOVIES, getString(R.string.tab_movies)),
            Triple("series", ListFilter.SHOWS, getString(R.string.tab_shows)),
        ).forEach { (key, value, label) ->
            listFilterChips[value] = add(key, label, value == listFilter, 6, false) {
                if (listFilter != value) { listFilter = value; styleListChips(); redrawLibrary() }
            }
        }
        // Genre and Year come from each title's details (on disk after the first visit), read in the background.
        fun pick(key: String, name: Int, allLabel: Int, value: Any?, options: () -> List<Pair<String, Any?>>, margin: Int, set: (Any?) -> Unit) {
            val current = options().firstOrNull { it.second == value }?.first
            val unset = value == null || value == (null to null) || current == null
            add(key, if (unset) getString(allLabel) else "${getString(name)}: $current", false, margin, true) {
                val shown = options()
                choose(getString(name), shown.map { it.first }, checked = shown.indexOfFirst { it.second == value }.coerceAtLeast(0)) { i ->
                    if (shown[i].second != value) {
                        set(shown[i].second)
                        showListChips(key)
                        redrawLibrary()
                    }
                }
            }
        }
        val all = getString(R.string.filter_all)
        pick("genre", R.string.discover_genre, R.string.discover_all_genres, listGenre, {
            listOf(all to null) + listTitles().flatMap { metas[it.optString("_id")]?.genres.orEmpty() }
                .groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.map { it.key to it.key }
        }, margin = 24) { listGenre = it as String? }
        pick("decade", R.string.discover_year, R.string.discover_all_decades, listDecade to listYear, ::decadeOptions, margin = 6) {
            val choice = it as Pair<*, *>
            listDecade = choice.first as Int?; listYear = choice.second as Int?
        }
        fillListDetails()
        listSortChip = add("sort", listSortLabel(), false, 6, true) {
            val options = ListSort.entries
            choose(getString(R.string.list_sort), options.map { getString(it.label) }, checked = listSort.ordinal) { index ->
                val value = options[index]
                if (listSort != value) {
                    listSort = value
                    listSortChip.text = listSortLabel()
                    redrawLibrary()
                }
            }
        }
    }
}

internal fun MainActivity.decadeOptions(): List<Pair<String, Any?>> {
    val currentYear = java.util.Calendar.getInstance().get(java.util.Calendar.YEAR)
    return listOf(getString(R.string.filter_all) to (null to null)) +
        (currentYear downTo 2020).map { "$it" to (null to it) } +
        listOf(2020, 2010, 2000, 1990, 1980).map { "${it}s" to (it to null) } +
        (getString(R.string.discover_before_1980) to (0 to null))
}

internal fun MainActivity.listTitles() = library.filter { !it.optBoolean("removed") && !isLiveType(it.optString("type")) }

internal fun MainActivity.fillListDetails() {
    val missing = listTitles().filter {
        val id = it.optString("_id")
        val type = it.optString("type")
        (id !in metas || isMetaExpired(type, metaFetchedAt[id], META_REFRESH_MS)) && id !in fillingListDetails
    }
    if (missing.isEmpty()) return
    val ids = missing.map { it.optString("_id") }
    fillingListDetails += ids
    val key = profile.authKey
    background({
        val saved by lazy { Stremio.savedAddons(key).orEmpty() }
        val remote by lazy { runCatching { Stremio.addons(key) } }
        missing.mapNotNull { t ->
            val id = t.optString("_id"); val type = t.optString("type")
            val ttl = if (type != "movie") META_REFRESH_MS else null
            resolveMetaWithOfflineFallback(
                ttl = ttl,
                readSaved = { age -> saved.savedMeta(type, id, age) },
                fetchRemote = { remote.getOrThrow().meta(type, id) },
            )?.let { id to it }
        }
    }, metaPool) { r ->
        fillingListDetails -= ids
        val now = System.currentTimeMillis()
        r.getOrNull()?.forEach { (id, resolved) ->
            cacheMeta(id, resolved.meta, preservedMetaTimestamp(resolved.fresh, metaFetchedAt[id], now))
            heroItem?.takeIf { page == Page.LIBRARY && mode == Mode.BROWSE && it.id == id }?.let(::showHero)
            val count = newEpisodeCount(id, resolved.meta)
            rows.forEach { row ->
                row.cards.forEach { card ->
                    val item = card.payload as? Item
                    if (item?.id == id) {
                        item.newEpisodeCount = count
                        card.setNewEpisodes(count)
                    }
                }
            }
        }
    }
}

internal fun MainActivity.warning() = pageWarning?.takeIf { it.isAttachedToWindow && it.isShown }

internal fun MainActivity.pageChip(): View? = when (page) {
    Page.LIBRARY -> lastListChip ?: listFilterChips[listFilter]
    Page.DISCOVER -> discoverChipIndex(discoverChips.map { it.tag as String },
        lastListChip?.takeIf { it in discoverChips }?.tag as? String, discover.type)?.let(discoverChips::get)
    else -> genreChips[genre]
}
