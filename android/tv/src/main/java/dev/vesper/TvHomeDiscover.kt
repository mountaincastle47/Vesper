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


internal fun MainActivity.discoverKey() = "discover:${profile.id}"

internal fun MainActivity.showDiscover(g: Int) {
    if (g != generation) return
    if (!discoverLoaded) {
        discoverLoaded = true
        getSharedPreferences("home", MODE_PRIVATE).getString(discoverKey(), null)?.let { saved ->
            runCatching { JSONObject(saved) }.getOrNull()?.let { j ->
                discover = DiscoverQuery(j.optString("type").takeIf { it in setOf("movie", "series", "anime") } ?: "movie", j.optInt("genre").takeIf { it > 0 },
                    j.optInt("decade", -1).takeIf { it >= 0 }, j.optInt("service").takeIf { it > 0 }, j.optString("sort", "popular"),
                    j.optInt("year").takeIf { it > 0 }, j.optString("language").takeIf { it.isNotBlank() })
            }
        }
    }
    rows.forEach { r -> r.cards.forEach { it.unload() } }
    rows.clear()
    content.removeAllViews()
    val media = discover.media
    background({
        discoverLists.getOrPut(media) {
            Triple(Tmdb.genres(media), runCatching { Tmdb.services(media) }.getOrDefault(emptyList()),
                runCatching { Tmdb.languages() }.getOrDefault(emptyList()))
        }
    }) { r ->
        if (g != generation) return@background
        r.fold({ (genres, services, languages) -> discoverGrid(g, genres, services, languages) }) { e ->
            FailureLog.record(FailureLog.Operation.CATALOG, failureOf(e))
            content.removeAllViews()
            val retry = failed(failureMessage(R.string.catalog_incomplete, failureOf(e))) { showDiscover(++generation) }
            content.addView(retry, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(PAD) })
            retry.post { if (retry.isAttachedToWindow && currentFocus == null) retry.getChildAt(1).requestFocus() }
        }
    }
}

internal fun MainActivity.chooseDiscover(query: DiscoverQuery) {
    if (query == discover) return
    discover = query
    getSharedPreferences("home", MODE_PRIVATE).edit().putString(discoverKey(), JSONObject()
        .put("type", query.type).putOpt("genre", query.genre).putOpt("decade", query.decade)
        .putOpt("year", query.year).putOpt("service", query.service).put("sort", query.sort)
        .putOpt("language", query.language).toString()).apply()
    showDiscover(++generation)
}

internal fun MainActivity.showDiscoverChips(genres: List<Pair<Int, String>>, services: List<Pair<Int, String>>,
                              languages: List<Pair<String, String>>) {
    val q = discover
    val focused = lastListChip?.takeIf { it in discoverChips }?.tag as? String
    discoverChips.clear()
    buildGridChips(Page.DISCOVER, focused, q.type) { add ->
        fun addChip(key: String, label: String, selected: Boolean, margin: Int = 6, list: Boolean = false, click: () -> Unit) {
            discoverChips += add(key, label, selected, margin, list, click)
        }
        fun pick(name: Int, allLabel: Int, options: List<Pair<String, Any?>>, value: Any?, margin: Int = 6, set: (Any?) -> DiscoverQuery) {
            val current = options.firstOrNull { it.second == value }?.first
            val unset = value == null || value == (null to null) || current == null
            addChip(resources.getResourceEntryName(name), if (unset) getString(allLabel) else "${getString(name)}: $current", false, margin, list = true) {
                choose(getString(name), options.map { it.first }, checked = options.indexOfFirst { it.second == value }.coerceAtLeast(0)) { i ->
                    chooseDiscover(set(options[i].second))
                }
            }
        }
        listOf("movie" to R.string.tab_movies, "series" to R.string.tab_shows, "anime" to R.string.tab_anime).forEach { (type, words) ->
            addChip(type, getString(words), type == q.type) {
                if (type != q.type) chooseDiscover(q.copy(type = type, genre = null, service = null))
            }
        }
        val all = getString(R.string.filter_all)
        val genreOptions = listOf(all to null) + genres.filter { q.type != "anime" || it.first != ANIMATION }.map { it.second to it.first }
        pick(R.string.discover_genre, R.string.discover_all_genres, genreOptions, q.genre, margin = 24) { q.copy(genre = it as Int?) }
        pick(R.string.discover_year, R.string.discover_all_decades, decadeOptions(), q.decade to q.year) {
            val choice = it as Pair<*, *>
            q.copy(decade = choice.first as Int?, year = choice.second as Int?)
        }
        if (services.isNotEmpty()) pick(R.string.discover_on, R.string.discover_all_services, listOf(all to null) + services.map { it.second to it.first }, q.service) {
            q.copy(service = it as Int?)
        }
        if (languages.isNotEmpty()) pick(R.string.group_language, R.string.streams_all_languages, listOf(all to null) + languages.map { it.second to it.first }, q.language) {
            q.copy(language = it as String?)
        }
        val sorts = listOf(getString(R.string.discover_sort_popular) to "popular", getString(R.string.discover_sort_top) to "top",
            getString(R.string.discover_sort_new) to "new")
        addChip("sort", "${getString(R.string.list_sort)}: ${sorts.first { it.second == q.sort }.first}", false, list = true) {
            choose(getString(R.string.list_sort), sorts.map { it.first }, checked = sorts.indexOfFirst { it.second == q.sort }) { i ->
                chooseDiscover(q.copy(sort = sorts[i].second))
            }
        }
    }
}

internal fun MainActivity.discoverGrid(g: Int, genres: List<Pair<Int, String>>, services: List<Pair<Int, String>>,
                         languages: List<Pair<String, String>>) {
    if (g != generation) return
    showDiscoverChips(genres, services, languages)
    rows.forEach { r -> r.cards.forEach { it.unload() } }
    rows.clear()
    content.removeAllViews()
    warningHost.removeAllViews()
    pageWarning = null
    scroller.scrollTo(0, 0)
    last = null
    cardUnderline.visibility = View.INVISIBLE
    cancelBrowseHero()
    heroItem = null
    browseInfo.alpha = 0f
    resetArt()
    val build = ++listBuild
    val query = discover
    val names = genres.toMap()
    val column = column(Gravity.START).apply { setPadding(0, 0, 0, dp(SAFE_BOTTOM)) }
    content.addView(column)
    val known = mutableSetOf<String>()
    val waiting = mutableListOf<Item>() // a short last row, held for the next page
    var next = 1
    var loading = false
    var done = false
    fun current() = g == generation && build == listBuild && page == Page.DISCOVER
    fun note(words: Int) = content.addView(text(words, BODY, color = TEXT_2).apply { setPadding(dp(PAD), dp(30), dp(PAD), 0) })
    fun more() {
        if (loading || done || !current()) return
        loading = true
        val at = next
        background({ Tmdb.discover(query, at, names) }) { r ->
            if (!current()) return@background
            loading = false
            r.fold({ answer ->
                next = at + 1
                done = answer.last
                val fresh = answer.titles.filter { known.add(it.id) }.map(::metaItem)
                val chunks = (waiting + fresh).chunked(LIST_COLUMNS).toMutableList()
                waiting.clear()
                if (!done && chunks.lastOrNull()?.let { it.size < LIST_COLUMNS } == true) waiting += chunks.removeAt(chunks.lastIndex)
                val first = rows.isEmpty()
                chunks.forEach { column.addView(row("", it, grid = true).view) }
                if (rows.isEmpty()) {
                    if (done) note(R.string.discover_empty) else more() // a page of titles without IMDb ids
                    return@fold
                }
                if (first) showHero(rows.first().items.first())
                main.post(::updateImages)
            }) { e ->
                val reason = failureOf(e)
                FailureLog.record(FailureLog.Operation.CATALOG, reason)
                if (rows.isEmpty()) {
                    content.removeAllViews()
                    content.addView(failed(failureMessage(R.string.catalog_incomplete, reason)) { discoverGrid(g, genres, services, languages) },
                        LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(PAD) })
                }
            }
        }
    }
    // Row.focus calls this: two rows from the end, the next page comes.
    loadMoreSections = {
        val at = rows.indexOfFirst { it.view.hasFocus() }
        if (at >= 0 && at >= rows.size - 2) more()
    }
    more()
}

internal fun MainActivity.styleListChips() {
    listFilterChips.forEach { (value, view) -> view.select(getString(when (value) {
        ListFilter.ALL -> R.string.filter_all; ListFilter.MOVIES -> R.string.tab_movies; ListFilter.SHOWS -> R.string.tab_shows
    }), value == listFilter) }
}

internal fun MainActivity.listSortLabel() = "${getString(R.string.list_sort)}: ${getString(listSort.label)}"

internal fun MainActivity.showGenreChips(names: List<String>) {
    val hadFocus = genreStrip.hasFocus()
    val focusedGenre = genreChips.entries.firstOrNull { it.value.hasFocus() }?.key
    genreStrip.removeAllViews()
    genreChips.clear()
    val line = LinearLayout(this).apply {
        clipChildren = false
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(PAD), dp(2), dp(PAD), dp(2))
    }
    (listOf<String?>(null) + names).forEach { value ->
        val control = chip(value ?: genreStartLabel(), value == null).apply {
            setOnClickListener {
                val target = if (value == null) firstRow() else rows.firstOrNull { it.title == value && it.view.isAttachedToWindow }
                // Rows far down the page are still being made: the remote goes there as soon as it's in.
                if (target != null) target.focusFirst() else jumpTo = value
            }
        }
        genreChips[value] = control
        line.addView(control, LinearLayout.LayoutParams(-2, dp(CHIP_H)).apply { if (line.childCount > 0) marginStart = dp(6) })
    }
    genreStrip.addView(line)
    if (hadFocus) (genreChips[focusedGenre] ?: genreChips[null])?.requestFocus()
}

internal fun MainActivity.genreStartLabel() = getString(R.string.filter_all)

internal fun MainActivity.markChip(rowTitle: String) {
    val open = rowTitle.takeIf { it in genreChips }
    genre = open // Back and Down from the top bar return to this chip
    genreChips.forEach { (value, chip) ->
        val selected = if (page.hasGenreShortcuts && value == null) rowTitle == firstRow()?.title else value == open
        chip.select(value ?: genreStartLabel(), selected)
    }
}

internal fun MainActivity.shelf(c: Addon.Catalog): Shelf? {
    val typePage = when {
        c.type == "movie" -> Page.MOVIES
        c.type == "series" -> Page.SHOWS
        isLiveType(c.type) -> return Shelf(Page.LIVE, tidy(c.name), 3)
        else -> Page.of(c.type.trim().lowercase())
    }
    val india = mapOf(
        "trendingmovies" to "Trending in India", "trendingtv" to "Trending in India",
        "popmov" to "Popular in India",
        "nfxprm" to "Popular on Netflix & Prime", "nfxprmtv" to "Popular on Netflix & Prime",
        "hstzee" to "Popular on Hotstar, SonyLIV & Zee5", "hstzeetv" to "Popular on Hotstar, SonyLIV & Zee5",
        "recmov" to "Recommended in India", "atpmub" to "Recommended in India",
    )
    val lowerId = c.id.lowercase()
    return when {
        c.addon.id.contains("watchly") && c.id.startsWith("watchly.item") -> Shelf(Page.HOME, homeRowName(c.name), 0)
        c.addon.id.contains("watchly") && c.id == "watchly.rec" -> Shelf(typePage, "Top Picks for You", 0)
        c.addon.id.startsWith("trakt.addon") && c.id.startsWith("recommendations") -> Shelf(typePage, "Recommended for You", 1)
        c.addon.id.startsWith("trakt.addon") && c.id.startsWith("trending") -> Shelf(typePage, "Trending Now", 2)
        c.addon.id == "in.rdata.indiastreams" -> Shelf(typePage, india[c.id] ?: c.name, 2)
        lowerId in setOf("top", "popular", "trending") || c.name.equals("Top", true) || c.name.equals("Popular", true) || c.name.equals("Trending", true) -> Shelf(typePage, tidy(c.name), 2)
        else -> Shelf(typePage, tidy(c.name), 3)
    }
}

internal fun MainActivity.tidy(name: String) = name.removePrefix("TV Shows: ").removePrefix("MyTrakt - ")
    // ponytail: Watchly glues TMDB keyword tags onto theme names ("Comedy Aftercreditsstinger"); a word this long is one.
    .split(" ").filter { it.length < 16 }.joinToString(" ")

internal fun MainActivity.startCinema(items: List<Item>) {
    cinema = items
    cinemaAt = 0
    if (mode != Mode.CINEMA) return
    showCinema(0)
    stage.requestFocus()
    chrome()
}

internal fun MainActivity.slot() = FrameLayout(this).also { content.addView(it, LinearLayout.LayoutParams(-1, -2)) }

internal fun MainActivity.redrawLibrary(removedIndex: Int? = null) {
    val slot = librarySlot ?: return
    val was = currentFocus?.takeIf { isInside(it, slot) }?.tag
    rows.filter { isInside(it.view, slot) }.forEach { row -> row.cards.forEach { it.unload() }; rows.remove(row) }
    slot.removeAllViews()
    scroller.scrollTo(0, 0)
    last = null
    showLibrary(slot, was, removedIndex)
}

internal fun MainActivity.showLibrary(slot: FrameLayout, focusTag: Any? = null, removedIndex: Int? = null) {
    fillListDetails()
    val dates = Library.listDates(this, profile.id)
    fun sortDate(title: JSONObject): String = dates.getString(title.optString("_id"), null) ?: title.optString("_ctime")
    val all = listTitles()
        .filter { listFilter == ListFilter.ALL || (it.optString("type") == "movie") == (listFilter == ListFilter.MOVIES) }
        .filter { t -> listGenre == null || metas[t.optString("_id")]?.genres?.contains(listGenre) == true }
        .filter { t ->
            val y = metas[t.optString("_id")]?.year
            (listYear == null || inYear(y, listYear!!)) && (listDecade == null || inDecade(y, listDecade!!))
        }
    val ordered = when (listSort) {
        ListSort.RECENT -> all.sortedByDescending(::sortDate)
        ListSort.NAME -> all.sortedBy { it.optString("name").lowercase() }
        ListSort.UNWATCHED -> all.sortedWith(compareBy<JSONObject> { libraryFinished(it) }.thenByDescending(::sortDate))
    }
    val items = ordered.map { libraryItem(it, dates.getString(it.optString("_id"), null)) }
    val build = ++listBuild
    if (items.isEmpty()) {
        cancelBrowseHero()
        heroItem = null
        browseInfo.alpha = 0f
        cardUnderline.visibility = View.INVISIBLE
        resetArt()
        val message = when {
            listGenre != null || listDecade != null || listYear != null -> R.string.discover_empty
            all.isEmpty() && listFilter == ListFilter.ALL -> R.string.list_empty
            listFilter == ListFilter.MOVIES -> R.string.list_empty_movies
            listFilter == ListFilter.SHOWS -> R.string.list_empty_shows
            else -> R.string.list_empty_unwatched
        }
        val emptyBox = column(Gravity.START).apply { setPadding(dp(PAD), dp(30), dp(PAD), 0) }
        emptyBox.addView(text(message, BODY, color = TEXT_2))
        if (listFilter != ListFilter.ALL || listGenre != null || listDecade != null || listYear != null) {
            val clear = chip(getString(R.string.list_clear_filters), false).apply {
                tag = "clear_filters"
                background = listChipBackground(false)
                setTextColor(TEXT)
                nextFocusUpId = pageChip()?.id ?: View.NO_ID
                setOnFocusChangeListener { v, has ->
                    v.background = listChipBackground(has)
                    v.grow(has, CHIP_GROW).start()
                }
                setOnClickListener {
                    listFilter = ListFilter.ALL
                    listGenre = null
                    listDecade = null
                    listYear = null
                    showListChips("all")
                    redrawLibrary()
                }
            }
            emptyBox.addView(clear, LinearLayout.LayoutParams(-2, dp(CHIP_H)).apply { topMargin = dp(16) })
            if (focusTag == "clear_filters") clear.requestFocus()
        }
        slot.addView(emptyBox)
        if ((focusTag != null && focusTag != "clear_filters") || removedIndex != null) listFilterChips[listFilter]?.requestFocus()
        return
    }
    val column = column(Gravity.START).apply { setPadding(0, 0, 0, dp(SAFE_BOTTOM)) }
    slot.addView(column)
    val restore = items.indexOfFirst { "card:${it.id}" == focusTag }.takeIf { it >= 0 }
        ?: removedIndex?.coerceIn(items.indices) ?: 0.takeIf { focusTag != null }
    if (restore == null) showHero(items.first())
    val previousFocus = currentFocus
    items.chunked(LIST_COLUMNS).forEachIndexed { index, cards ->
        if (page != Page.LIBRARY || slot !== librarySlot || build != listBuild) return
        val row = row("", cards, grid = true)
        column.addView(row.view)
        if (restore != null && index == restore / LIST_COLUMNS &&
            (currentFocus == null || currentFocus === previousFocus)) {
            row.cards[restore % LIST_COLUMNS].requestFocus()
        }
    }
    main.post(::updateImages)
}

internal fun MainActivity.libraryFinished(item: JSONObject): Boolean {
    val state = item.optJSONObject("state") ?: return false
    return state.optInt("timesWatched") > 0 && state.optLong("timeOffset") == 0L
}

internal fun MainActivity.listMenu(item: Item) {
    val original = library.firstOrNull { it.optString("_id") == item.id } ?: return
    val index = rows.firstOrNull { it.view.hasFocus() }?.let { rows.indexOf(it) * LIST_COLUMNS + it.selected }
    val removeLabel = getString(R.string.action_remove_from_list)
    val options = (if (item.finished) emptyList() else listOf(getString(R.string.action_mark_watched))) + removeLabel
    fun save(remove: Boolean, previous: Failure? = null) {
        val key = profile.authKey
        val known = metas[item.id]
        background({
            // A show's episodes are needed to mark it watched; without them only the title would be, so say why.
            val videos = if (remove) emptyList() else (known ?: runCatching {
                    Stremio.addons(key).let { it.savedMeta(item.type, item.id) ?: it.meta(item.type, item.id) }
                }.getOrElse { if (item.type == "movie") null else throw it })?.videos.orEmpty()
            val dates = if (remove) Library.listDates(this, profile.id) else null
            Stremio.editLibrary(key, item.id, JSONObject(original.toString()), dates) { updated ->
                if (remove) Library.setInList(updated, false) else Library.markTitleWatched(updated, videos)
            }
        }) { result ->
            result.fold({ updated ->
                previous?.let { FailureLog.record(FailureLog.Operation.LIBRARY_EDIT, it, recovered = true) }
                library = library.map { if (it.optString("_id") == item.id) updated else it }
                if (page == Page.LIBRARY) {
                    val stillOnTitle = ((currentFocus as? MediaCardView)?.payload as? Item)?.id == item.id || currentFocus == null
                    redrawLibrary(index.takeIf { remove && stillOnTitle })
                }
            }) { error ->
                forgetIfSessionGone(error)
                val reason = failureOf(error)
                FailureLog.record(FailureLog.Operation.LIBRARY_EDIT, reason)
                if (page == Page.LIBRARY && !isFinishing) {
                    choose(getString(if (remove) R.string.list_update_failed else R.string.library_edit_failed),
                        listOf(getString(R.string.action_try_again), getString(R.string.action_cancel)),
                        "${getString(reason.message)}\n${getString(reason.advice)}") {
                        if (it == 0) save(remove, reason)
                    }
                }
            }
        }
    }
    choose(item.name, options) { selected ->
        if (selected != options.lastIndex) save(false)
        else choose(removeLabel, listOf(getString(R.string.action_cancel), removeLabel), item.name) {
            if (it == 1) save(true)
        }
    }
}

internal fun MainActivity.continueMenu(item: Item) {
    choose(item.name, listOf(getString(R.string.action_choose_source), getString(R.string.action_remove_from_continue))) { selected ->
        if (selected == 0) return@choose play(item, pick = true)
        val original = library.firstOrNull { it.optString("_id") == item.id } ?: return@choose
        val hiddenPairs = Library.hideMatchingFromContinueWatching(library, original)
        val updatedItems = hiddenPairs.map { it.first }
        val updatedById = updatedItems.associateBy { it.optString("_id") }
        val offset = hiddenPairs.firstOrNull { it.first.optString("_id") == item.id }?.second
            ?: hiddenPairs.firstOrNull()?.second ?: 0L
        background({ Stremio.saveLibrary(profile.authKey, updatedItems) }) { result ->
            result.fold({
                Settings.setHidden(this, Settings.hidden(this)
                    .put(item.id, JSONObject().put("name", item.name).put("timeOffset", offset)))
                library = library.map { updatedById[it.optString("_id")] ?: it }
                refreshLibrary?.invoke() // the row (and Google TV's) is drawn again without it
            }) { error ->
                forgetIfSessionGone(error)
                if (!isFinishing) choose(getString(R.string.remove_failed), listOf(getString(R.string.action_ok)), getString(R.string.check_connection)) { }
            }
        }
    }
}

internal fun MainActivity.rowMenu(row: Row, item: Item) {
    val options = listOf(getString(R.string.action_choose_source)) +
        (if (row.title.isNotEmpty()) listOf(getString(R.string.action_hide_row, row.title)) else emptyList())
    choose(item.name, options) { selected ->
        if (selected == 0) play(item, pick = true)
        else {
            Settings.hideRow(this, row.title)
            showPage(page)
        }
    }
}
