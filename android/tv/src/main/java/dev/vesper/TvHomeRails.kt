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


internal fun MainActivity.later(all: List<Item>): ((Int) -> List<Item>)? =
    if (all.size <= START) null else { from -> all.drop(from).take(PAGE) }

internal fun MainActivity.row(title: String, items: List<Item>, more: ((Int) -> List<Item>)? = null, wide: Boolean = false, grid: Boolean = false,
                continueRow: Boolean = false): Row = Row(title, items, more, wide, grid, continueRow).also {
    rows += it
    main.post(::updateImages)
    if (!focusedSomething && mode == Mode.BROWSE) {
        // Rows answer in any order: give slower ones above a moment, then start at the top row, not the quickest.
        main.removeCallbacks(focusTop)
        main.postDelayed(focusTop, 400)
    }
    // A page opened by resting on its name: the remote stays in the top bar and the top row's first title shows
    // above as soon as the top rows are in (they answer within a few tens of ms of each other).
    if (header.hasFocus()) { main.removeCallbacks(heroTop); main.postDelayed(heroTop, 150) }
    main.post(::updateNextRow)
}

internal fun MainActivity.updateNextRow() {
    if (!page.isBrowse) return
    val visible = rows.filter { it.view.isAttachedToWindow }.sortedBy { offsetIn(it.view) }
    // No row in use (the remote is on the chips or the top bar): the row sitting in the band counts.
    val active = visible.indexOfFirst { it.active }.takeIf { it >= 0 }
        ?: visible.indexOfFirst { offsetIn(it.view) >= scroller.scrollY - dp(2) }.coerceAtLeast(0)
    // Rows below the active one keep their names hidden: one peeking in at the bottom sat under the caption.
    // The hint on the right names the next row instead.
    visible.forEachIndexed { i, row -> row.peek(i <= active) }
    val next = visible.getOrNull(active + 1)
    nextRowHint.text = next?.let { "⌄  ${it.title}" } ?: ""
    if (page.polishedRail) next?.let { it.items.getOrNull(it.selected)?.let(::warm) }
    nextRowHint.visibility = if (nextRowHint.text.isEmpty()) View.GONE else View.VISIBLE
    nextRowHint.post(::clearHint)
}

internal fun MainActivity.firstRow(): Row? = rows.filter { it.view.isAttachedToWindow }.minByOrNull { offsetIn(it.view) }

internal fun MainActivity.measureFirstRow(g: Int, opened: Long) {
    val decor = window.decorView
    val observer = decor.viewTreeObserver
    rowDrawListener?.let(observer::removeOnPreDrawListener)
    val label = page.label
    val bounds = Rect()
    val listener = object : ViewTreeObserver.OnPreDrawListener {
        override fun onPreDraw(): Boolean {
            if (scroller.alpha <= 0f || !rows.any { row ->
                    row.view.isShown && row.view.alpha > 0f &&
                        row.cards.firstOrNull()?.getGlobalVisibleRect(bounds) == true
                }) return true
            decor.viewTreeObserver.removeOnPreDrawListener(this)
            rowDrawListener = null
            decor.postOnAnimation {
                if (g == generation && !isDestroyed) {
                    android.util.Log.d("Vesper", "page $label: first row visible in ${android.os.SystemClock.uptimeMillis() - opened} ms")
                    if (g == 1) reportFullyDrawn()
                }
            }
            return true
        }
    }
    rowDrawListener = listener
    observer.addOnPreDrawListener(listener)
}

internal fun MainActivity.fill(item: Item) {
    if (item.filled) return
    item.filled = true
    if (!item.resume || !isMetaExpired(item.type, metaFetchedAt[item.id], META_REFRESH_MS)) {
        metas[item.id]?.let { applyMeta(item, it); return }
    }
    // A library series past its 6 h: last time's details show now, so its art doesn't wait on the network.
    val stale = metas[item.id]?.also { applyMeta(item, it) }
    val key = profile.authKey
    metaPool.execute {
        // Last time's details from disk when fresh; the network for unseen titles or library series past TTL.
        val ttl = if (item.resume && item.type != "movie") META_REFRESH_MS else null
        val saved by lazy { Stremio.savedAddons(key).orEmpty() }
        val remote by lazy { runCatching { Stremio.addons(key) } }
        val resolved = resolveMetaWithOfflineFallback(
            ttl = ttl,
            readSaved = { age -> saved.savedMeta(item.type, item.id, age) },
            fetchRemote = { remote.getOrThrow().meta(item.type, item.id) },
        )
        main.post {
            if (isDestroyed) return@post
            if (resolved == null) return@post if (stale != null) Unit else metas[item.id]?.let { applyMeta(item, it) } ?: settle(item)
            cacheMeta(item.id, resolved.meta, preservedMetaTimestamp(resolved.fresh, metaFetchedAt[item.id]))
            if (stale == null) return@post applyMeta(item, resolved.meta)
            // Already showing: only what a newer copy changes (new episodes), without settling the card again.
            val count = newEpisodeCount(item.id, resolved.meta)
            item.facts = facts(resolved.meta)
            if (item.art == null) item.art = resolved.meta.background
            if (count != item.newEpisodeCount) { item.newEpisodeCount = count; item.onFill.forEach { it() } }
            redrawIfShowing(item)
        }
    }
}

internal fun MainActivity.applyMeta(item: Item, m: Meta) {
    if (item.art == null) item.art = m.background
    if (item.logo == null) item.logo = m.logo
    if (item.about.isEmpty()) item.about = m.description ?: ""
    if (item.facts.isEmpty() || item.resume) item.facts = facts(m)
    if (item.resume) item.newEpisodeCount = newEpisodeCount(item.id, m)
    // Home's first title (the first card the remote lands on): next launch starts on its art and logo.
    if (cinema.firstOrNull() === item && item.art != null) getSharedPreferences("home", MODE_PRIVATE).edit()
        .putString("art:${profile.id}", item.art).putString("logo:${profile.id}", item.logo).apply()
    settle(item)
}

internal fun MainActivity.settle(item: Item) {
    item.settled = true
    item.onFill.forEach { it() }
    redrawIfShowing(item)
}

internal fun MainActivity.redrawIfShowing(item: Item) {
    if (heroItem === item && mode == Mode.BROWSE) showHero(item)
    if (mode == Mode.CINEMA && cinema.getOrNull(cinemaAt) === item) showCinema(cinemaAt)
}

internal fun MainActivity.facts(m: Meta) = listOfNotNull(
    m.genres.take(2).joinToString(", ").ifEmpty { null }, m.year, m.rating?.let { "IMDb $it" },
)

internal fun MainActivity.metaItem(m: Meta) = Item(
    m.id, m.type, m.name, m.poster, m.background,
    m.logo ?: Images.logoFor(m.id) ?: m.poster?.takeIf { isLiveType(m.type) && m.posterShape in listOf("square", "landscape") },
    m.description ?: "", facts(m),
    null, 0f, resume = false,
)

internal fun MainActivity.prepareLibrary(
    list: List<JSONObject>,
    known: Map<String, Meta>,
    knownFetchedAt: Map<String, Long>,
    key: String,
    grid: Boolean,
    offline: Boolean = false,
): HomeLibrary {
    if (grid) return HomeLibrary(list)
    val addons by lazy { Stremio.savedAddons(key).orEmpty() }
    val remote by lazy { runCatching { Stremio.addons(key) } }
    val fetch: ((String, String) -> Meta?)? = if (offline) null else { type, id -> remote.getOrThrow().meta(type, id) }
    val found = mutableMapOf<String, MetaResolution>()
    val continuing = Library.continueWatching(list) { item, videoId ->
        val id = item.optString("_id")
        val type = item.optString("type")
        val ttl = if (type != "movie") META_REFRESH_MS else null
        val freshKnown = known[id]?.takeIf { !isMetaExpired(type, knownFetchedAt[id], META_REFRESH_MS) }
        val meta = freshKnown ?: found[id]?.meta ?: resolveMetaWithOfflineFallback(
            ttl = ttl,
            readSaved = { age -> addons.savedMeta(type, id, age) },
            fetchRemote = fetch?.let { f -> { f(type, id) } },
        )?.also { found[id] = it }?.meta ?: known[id]
        val video = meta?.videos?.firstOrNull { it.id == videoId }
        video != null && !isEpisodeAired(video.released)
    }
    return HomeLibrary(list, continuing, found)
}

internal fun MainActivity.libraryItem(item: JSONObject, addedAt: String? = null): Item {
    val s = item.optJSONObject("state") ?: JSONObject()
    val videoId = Library.savedVideoId(item)
    val duration = s.optLong("duration")
    val offset = Library.resumeAt(item, videoId)
    val pending = Library.nextEpisodePending(item)
    val progress = if (duration > 0) offset.toFloat() / duration else 0f
    val id = item.getString("_id")
    val type = item.optString("type")
    return Item(
        id, type, item.text("name")?.takeIf { it.isNotBlank() } ?: getString(R.string.addons_unavailable), item.text("poster"),
        null, Images.logoFor(id), "", emptyList(), videoId, progress,
        resume = offset > 0 || library.any { it.optString("_id") == id },
        timeLeft = timeLeft(duration, offset), resumeAt = offset, nextEpisodePending = pending,
        finished = libraryFinished(item),
        newEpisodeCount = newEpisodeCount(id, metas[id], item),
        addedAt = addedAt,
    )
}

internal fun MainActivity.newEpisodeCount(id: String, meta: Meta?, entry: JSONObject? = library.firstOrNull { it.optString("_id") == id }): Int {
    if (meta == null || entry == null) return 0
    return Library.newEpisodeCount(entry, meta.videos, Settings.episodeBadges(this), ::isEpisodeAired)
}

internal fun MainActivity.play(item: Item, pick: Boolean = false) {
    if (resolvingStreams != null) return
    val videoId = item.videoId ?: item.id
    val videos = metas[item.id]?.videos.orEmpty()
    val next = videos.getOrNull(videos.indexOfFirst { it.id == videoId } + 1)?.takeIf { videos.any { it.id == videoId } }
    val episode = episodeLabel(item)
    val intent = Intent(this, StreamsActivity::class.java)
        .putExtra("type", item.type).putExtra("id", item.id).putExtra("libraryId", item.id).putExtra("name", item.name).putExtra("poster", item.poster)
        .putExtra("videoId", videoId).putExtra("nextVideoId", next?.id).putExtra("pick", pick)
        .putExtra("background", metas[item.id]?.background ?: item.art)
        .putExtra("logo", metas[item.id]?.logo ?: item.logo)
        .putExtra("still", videos.firstOrNull { it.id == videoId }?.thumbnail)
        .putExtra("runtime", metas[item.id]?.runtime)
        .putExtra("episode", listOfNotNull(episode, episode(item)?.title?.takeIf { it.isNotBlank() }).joinToString(DOT).ifEmpty { null })
        .putExtra("label", listOfNotNull(item.name, episode).joinToString("  ·  "))
        .apply { if (item.resumeAt > 0L) putExtra("resumeAt", item.resumeAt) }

    if (pick || Settings.alwaysList(this)) {
        startActivity(intent)
        return
    }

    startActivity(Intent(this, PlayerActivity::class.java).putExtras(intent))
}

internal fun MainActivity.openDetails(item: Item) {
    startActivity(Intent(this, DetailsActivity::class.java)
        .putExtra("type", item.type).putExtra("id", item.id).putExtra("libraryId", item.id).putExtra("name", item.name)
        .putExtra("poster", item.poster).putExtra("background", item.art).putExtra("videoId", item.videoId))
}

internal fun MainActivity.snapTo(focused: View) {
    val rowView = rows.firstOrNull { isInside(focused, it.view) }?.view ?: return
    val top = offsetIn(rowView)
    val viewportHeight = scroller.height - if (page.isGrid) dp(SAFE_BOTTOM) else 0
    val target = if (page.isGrid) gridScrollTarget(scroller.scrollY, viewportHeight, top, rowView.height) else top.coerceAtLeast(0)
    scroller.smoothScrollTo(0, target)
}

internal fun MainActivity.libraryPosterWidth() = (artW - dp(2 * PAD + LIST_GAP * (LIST_COLUMNS - 1))) / LIST_COLUMNS

internal fun MainActivity.updateImages() {
    val top = scroller.scrollY
    val height = scroller.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
    // Requests run newest first, so the bottom rows are asked for first and the top row last: it loads first.
    for (r in rows.filter { it.view.isAttachedToWindow }.sortedByDescending { offsetIn(it.view) }) {
        val y = offsetIn(r.view)
        val near = r.view.hasFocus() || y < top + height * 3 && y + r.view.height > top - height
        val far = !r.view.hasFocus() && (y > top + height * 5 || y + r.view.height < top - height * 3)
        // Only the row on screen and its neighbours (where the remote can go next) stay in the drawing. The rest,
        // hundreds of cards, were walked by the RenderThread every frame though none of them shows.
        r.view.visibility = if (r.view.hasFocus() || y < top + height * (if (page.isGrid) 3 else 2) && y + r.view.height > top - height) View.VISIBLE else View.INVISIBLE
        // An old row stays out of the title area after a genre jump; the focused row remains visible while it slides in.
        r.view.alpha = if (!r.view.hasFocus() && !page.isGrid && y + r.view.height <= top + dp(2)) 0f else 1f
        if (near && !r.loaded) {
            r.loaded = true
            loadRest(r)
        } else if (far && r.loaded) {
            r.loaded = false
            r.cards.forEach { it.unload() }
        }
    }
}

internal fun MainActivity.loadRest(r: Row) {
    if (!r.loaded) return
    val step = r.cardStep
    val w = if (r.scroller.width > 0) r.scroller.width else resources.displayMetrics.widthPixels
    val window = cardLoadWindow(r.scroller.scrollX, w, step, r.cards.size)
    for (i in 0 until window.farLeftEnd) {
        if (i != r.selected) r.cards[i].unload()
    }
    cardLoadOrder(window).forEach { r.cards[it].load() }
    for (i in window.farRightStart until r.cards.size) {
        if (i != r.selected) r.cards[i].unload()
    }
}

internal fun MainActivity.offsetIn(v: View): Int {
    var y = 0
    var cur: View? = v
    while (cur != null && cur !== content) {
        y += cur.top
        cur = cur.parent as? View
    }
    return y
}

internal fun MainActivity.whatsNewOnce() {
    // Vesper stopped since the last Home visit: ask once to send the report, before any "What's new".
    if (Crashes.unseen(this)) return choose(getString(R.string.report_crashed_title),
        listOf(getString(R.string.report_send), getString(R.string.report_no)), getString(R.string.report_crashed_desc)) {
        if (it == 0) sendReport()
    }
    val prefs = getSharedPreferences("app", MODE_PRIVATE)
    val version = Updates.mine(this)
    val seen = prefs.getString("seenVersion", null)
    if (seen == version) return
    prefs.edit().putString("seenVersion", version).apply()
    val info = packageManager.getPackageInfo(packageName, 0)
    if (seen == null && info.firstInstallTime == info.lastUpdateTime) return // installed, not updated
    whatsNew(version, quiet = true)
}

internal fun MainActivity.forgetIfSessionGone(error: Throwable) {
    if ((error as? Stremio.ApiException)?.code != Stremio.NO_SESSION || isFinishing) return
    Profiles.markSignedOut(this, profile.id)
    startActivity(Intent(this, ProfilesActivity::class.java).putExtra("signIn", profile.id)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    finish()
}
