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


internal fun MainActivity.dimHome(on: Boolean) {
    if ((!page.isBrowse && !page.isGrid) || mode != Mode.BROWSE || homeDimmed == on) return
    homeDimmed = on
    val alpha = if (on) 0.3f else 1f
    header.animate().alpha(alpha).setDuration(IDLE_MS).start()
    scroller.animate().alpha(alpha).setDuration(IDLE_MS).start()
    browseInfo.animate().alpha(if (heroItem == null) 0f else alpha).setDuration(IDLE_MS).start()
    cardCaption.animate().alpha(alpha).setDuration(IDLE_MS).start()
    nextRowHint.animate().alpha(alpha).setDuration(IDLE_MS).start()
    genreStrip.animate().alpha(alpha).setDuration(IDLE_MS).start()
}

internal fun MainActivity.switchProfile() {
    WatchNext.invalidate()
    startActivity(Intent(this, ProfilesActivity::class.java).putExtra("pick", true)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
    finish()
}

internal fun MainActivity.header(): View {
    header = object : FrameLayout(this) {
        // Coming up from below, the remote lands on the page you're on.
        override fun addFocusables(views: ArrayList<View>, direction: Int, focusableMode: Int) {
            val current = navItems[page]
            if (hasFocus() || direction != View.FOCUS_UP || current == null) super.addFocusables(views, direction, focusableMode)
            else views.add(current)
        }
    }.apply { setPadding(dp(PAD), dp(16), dp(PAD), dp(8)) }

    // The profile: a small round avatar on the margin. OK opens a small menu (switch profile, settings).
    val avatar = text(profile.name.take(1).uppercase(), SMALL, bold = true, color = TUNGSTEN).apply {
        gravity = Gravity.CENTER
        contentDescription = getString(R.string.nav_profile)
        val rest = glassOver(this, 20)
        fun style(focused: Boolean) {
            background = if (focused) glass(20, true) else rest
            setTextColor(TUNGSTEN)
            grow(focused).start()
        }
        style(false)
        isFocusable = true
        setOnFocusChangeListener { _, has -> style(has) }
        setOnClickListener { profileMenu() }
    }
    val dot = View(this).apply {
        background = rounded(TUNGSTEN, 4)
        elevation = dp(4).toFloat()
        visibility = if (Updates.hasUpdate(this@header)) View.VISIBLE else View.GONE
    }
    updateDot = dot
    val avatarBox = FrameLayout(this).apply {
        clipChildren = false
        clipToPadding = false
        addView(avatar, FrameLayout.LayoutParams(dp(30), dp(30)))
        addView(dot, FrameLayout.LayoutParams(dp(8), dp(8), Gravity.TOP or Gravity.END).apply {
            topMargin = dp(1)
            marginEnd = dp(1)
        })
    }
    // Every destination in one dark capsule, Search first as an icon (Left from Home), like Google TV's top bar.
    val nav = LinearLayout(this).apply {
        navBar = this
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(4), dp(4), dp(4), dp(4))
    }
    // A gap between pills, so the open page's and the focused one never touch.
    fun <V : View> V.inNav(width: Int = -2, height: Int = -2) = apply {
        isFocusable = true
        nav.addView(this, LinearLayout.LayoutParams(width, height).apply { if (nav.childCount > 0) marginStart = dp(NAV_GAP) })
    }
    // As tall as the words' pills (match parent), the glyph 18 dp inside it.
    search = ImageView(this).apply {
        setImageResource(R.drawable.ic_search)
        contentDescription = getString(R.string.nav_search)
        setPadding(dp(13), dp(7), dp(13), dp(7))
        setOnFocusChangeListener { _, _ -> styleNav() }
        setOnClickListener { startActivity(Intent(this@header, SearchActivity::class.java)) }
    }.inNav(width = dp(44), height = -1)
    // A page opens as soon as the remote rests on its name. OK on Shows or Movies goes to its genres. Live shows only
    // once the profile's add-ons have a live catalog; order and hidden tabs come from Settings › Tabs ([arrangeTabs]).
    Page.fixed.forEach { p -> navItem(p).inNav() }
    arrangeTabs()
    nav.background = glassOver(nav, NAV_R + 4, shade = 0.22f, keepPrevious = false)
    header.addView(avatarBox, FrameLayout.LayoutParams(dp(30), dp(30), Gravity.START or Gravity.CENTER_VERTICAL))
    header.addView(nav, FrameLayout.LayoutParams(-2, -2, Gravity.CENTER))
    header.addView(TextClock(this).apply {
        format12Hour = "h:mm a"
        format24Hour = "HH:mm"
        typeface = text("", SMALL).typeface
        textSize = SMALL
        setTextColor(TEXT_2)
    }, FrameLayout.LayoutParams(-2, -2, Gravity.END or Gravity.CENTER_VERTICAL))
    styleNav()
    return header
}

internal fun MainActivity.navItem(p: Page) = text(pageName(p), BODY).apply {
    id = View.generateViewId()
    navItems[p] = this
    gravity = Gravity.CENTER
    compoundDrawablePadding = dp(2)
    setPadding(dp(12), dp(4), dp(12), dp(2))
    setOnFocusChangeListener { _, has ->
        styleNav()
        main.removeCallbacks(switchPage)
        if (has && p != page) { pending = p; main.postDelayed(switchPage, SWITCH_WAIT) }
    }
    setOnClickListener {
        main.removeCallbacks(switchPage)
        when {
            p != page -> { jump = true; showPage(p) }
            p.isCatalog -> (genreChips[genre] ?: warning() ?: firstRow()?.cards?.firstOrNull())?.requestFocus()
            p.isGrid -> pageChip()?.requestFocus()
            else -> firstRow()?.focusFirst()
        }
    }
}

internal fun MainActivity.pageName(p: Page) = p.type?.let { typeTabName(this, it) } ?: getString(p.words)

internal fun MainActivity.arrangeTabs() {
    val types = lastAddons.flatMap { a -> a.catalogs.map { it.type } }
    val added = extraPageTypes(types).map(Page::of).filter { it !in navItems }
    added.forEach { p ->
        navBar.addView(navItem(p).apply { isFocusable = true }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(NAV_GAP) })
    }
    // A tab added once the add-ons answer gets the others' colour and empty dot too; without the dot it sat lower.
    if (added.isNotEmpty()) styleNav()
    val order = orderTabs(Settings.tabOrder(this), tabsFor(types))
    var at = navBar.indexOfChild(navItems[Page.HOME]) + 1
    order.mapNotNull { id -> navItems.entries.firstOrNull { it.key.tabId == id }?.value }.forEach { item ->
        if (navBar.indexOfChild(item) != at) {
            val focused = item.isFocused
            navBar.removeView(item)
            navBar.addView(item, at)
            if (focused) item.requestFocus()
        }
        at++
    }
    navItems.forEach { (p, item) ->
        if (p != Page.HOME) item.visibility = if ((p.tabId in order && Settings.tabShown(this, p.tabId)) || p == page) View.VISIBLE else View.GONE
    }
}

internal fun MainActivity.showLiveTab(addons: List<Addon>) {
    lastAddons = addons
    arrangeTabs()
}

internal fun MainActivity.profileMenu() {
    val update = Updates.available(this)
    val usual = listOf(getString(R.string.menu_switch_profile), getString(R.string.menu_settings))
    val options = if (update != null) listOf(getString(R.string.menu_install_update, update.version)) + usual else usual
    choose(profile.name, options) { i ->
        if (update != null) {
            when (i) {
                0 -> installUpdate(update)
                1 -> switchProfile()
                2 -> startActivity(Intent(this, SettingsActivity::class.java))
            }
        } else {
            if (i == 0) switchProfile() else startActivity(Intent(this, SettingsActivity::class.java))
        }
    }
}

internal fun MainActivity.styleNav() {
    navItems.forEach { (p, item) ->
        val focused = item.isFocused
        item.background = if (focused) glass(NAV_R, true) else null
        item.setTextColor(if (p == page || focused) TEXT else TEXT_2)
        item.text = pageName(p)
        // The open page's dot hangs under its name; the others keep an empty one, so every name sits on one line.
        item.setCompoundDrawablesRelative(null, null, null, GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(if (p == page) TUNGSTEN else Color.TRANSPARENT)
            setBounds(0, 0, dp(4), dp(4))
        })
    }
    search?.let {
        it.background = if (it.isFocused) glass(NAV_R, true) else null
        it.setColorFilter(if (it.isFocused) TEXT else TEXT_2)
    }
}

internal fun MainActivity.showArt(item: Item, ready: (() -> Unit)? = null) {
    main.removeCallbacks(artTask)
    val settledBrowse = page.polishedRail && mode == Mode.BROWSE
    val libraryGrid = page.isGrid
    if (item.live && item.art == null && item.poster == null) return run { if (item.settled) clearArt(); ready?.invoke() }
    val (url, look) = backdropOf(item) ?: run { if (settledBrowse) resetArt(); return }
    if (url == art.tag) return run { ready?.invoke() }
    val cached = Images.cached(url, artW, look)
    if (settledBrowse && !cached) resetArt()
    artTask = Runnable {
        art.animate().cancel()
        // Racing along a row cancels fades midway: only a picture that's mostly in replaces the one behind,
        // otherwise the back keeps the last full picture and nothing flashes black.
        if (art.drawable != null && art.alpha > 0.5f) {
            artBack.setImageDrawable(art.drawable)
            artBack.scaleX = art.scaleX
            artBack.scaleY = art.scaleY
        }
        art.scaleX = 1f
        art.scaleY = 1f
        art.alpha = 0f
        Images.load(url, art, artW, urgent = true, look = look, failed = ready) {
            // Once the new art covers it, the old one lets go: otherwise the GPU paints a hidden full screen every frame.
            art.enter(if (settledBrowse) HOME_ART_MS else if (artBack.drawable == null) LIGHTS_MS else ART_MS).alpha(1f).withEndAction {
                artBack.setImageDrawable(null)
            }.start()
            refrost()
            ready?.invoke()
        }
    }
    val delay = if (settledBrowse || libraryGrid) 0L else artDelay(held, cached, ready != null)
    if (delay == 0L) artTask.run() else main.postDelayed(artTask, delay)
}

internal fun MainActivity.backdropOf(item: Item): Pair<String, Images.Look>? = item.art?.let { it to shaded }

internal fun MainActivity.clearArt() {
    art.animate().cancel()
    art.tag = null
    artBack.setImageDrawable(null)
    art.exit(PAGE_MS).alpha(0f).withEndAction { if (art.tag == null) art.setImageDrawable(null) }.start()
}

internal fun MainActivity.resetArt() {
    main.removeCallbacks(artTask)
    art.animate().cancel()
    art.tag = null
    art.alpha = 0f
    art.setImageDrawable(null)
    artBack.setImageDrawable(null)
    refrost()
}

internal fun MainActivity.warm(item: Item) {
    if (item.warming) return
    item.warming = true
    item.logo?.let { Images.prefetch(it, dp(LOGO_W)) }
    if (item.art != null) return Images.prefetch(item.art, artW, look = shaded)
    item.onFill += { backdropOf(item)?.let { (url, look) -> Images.prefetch(url, artW, look = look) }; item.logo?.let { Images.prefetch(it, dp(LOGO_W)) } }
    fill(item)
}

internal fun MainActivity.chrome() {
    val cinemaOn = mode == Mode.CINEMA
    val headerOn = !cinemaOn || header.hasFocus()
    header.animate().alpha(if (headerOn) 1f else 0f).setDuration(ENTER_MS).start()
    topShade.animate().alpha(if (headerOn) 1f else 0f).setDuration(ENTER_MS).start()
    // Lighter in the cinema (only its few words sit low on the left), full while browsing under the cards.
    browseInfo.animate().alpha(if (cinemaOn || heroItem == null) 0f else 1f).setDuration(ENTER_MS).start()
    cardCaption.alpha = if (cinemaOn || page.isGrid) 0f else 1f
    nextRowHint.alpha = if (cinemaOn || page.isGrid) 0f else 1f
    genreStrip.alpha = if (cinemaOn) 0f else 1f
    if (cinemaOn) {
        moreHint.exit(ENTER_MS).alpha(0f).start()
    }
    cinemaInfo.animate().alpha(if (cinemaOn && cinemaReady) 1f else 0f).setDuration(ENTER_MS).start()
    cinemaClock.animate().alpha(if (cinemaOn && !headerOn) 1f else 0f).setDuration(ENTER_MS).start()
    dots.animate().alpha(if (cinemaOn && cinemaReady && cinema.size > 1) 1f else 0f).setDuration(ENTER_MS).start()
}

internal fun MainActivity.stage(): View {
    cinemaName = text("", SERIF_HERO, serif = true).onArt().apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(520) }
    cinemaLogo = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_START; maxHeight = dp(LOGO_H); maxWidth = dp(LOGO_W) }
    cinemaLine = text("", SMALL, color = TEXT).onArt().apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END; maxWidth = dp(INFO_W) }
    cinemaPlay = pill(R.string.action_resume, R.drawable.ic_play).apply {
        isFocusable = false
        setOnClickListener { cinema.getOrNull(cinemaAt)?.let(::play) }
    }
    cinemaInfo = column(Gravity.START,
        FrameLayout(this).apply { addView(cinemaName); addView(cinemaLogo) },
        cinemaLine.marginTop(12),
        cinemaPlay.marginTop(24),
    ).apply { alpha = 0f }
    // Page dots as tvOS draws them: small and quiet, the current one a short pill.
    dots = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; alpha = 0f }
    stage = FrameLayout(this).apply {
        addView(cinemaInfo, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply { leftMargin = dp(PAD); bottomMargin = dp(64) })
        addView(dots, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL).apply { bottomMargin = dp(30) })
        cinemaClock = TextClock(context).apply {
            alpha = 0f
            format12Hour = "h:mm a"; format24Hour = "HH:mm"
            typeface = text("", SERIF_TITLE, serif = true).typeface
            textSize = SERIF_TITLE
            setTextColor(TEXT)
        }
        addView(cinemaClock, FrameLayout.LayoutParams(-2, -2, Gravity.TOP or Gravity.END).apply { topMargin = dp(27); rightMargin = dp(PAD) })
        isFocusable = false
    }
    return stage
}

internal fun MainActivity.showCinema(index: Int) {
    val item = cinema.getOrNull(index) ?: return
    val same = cinemaAt == index && cinemaReady && cinemaName.text.toString() == item.name
    cinemaAt = index
    fill(item)
    // A new title's words come in with its picture, once both its art and logo are here (or after a moment
    // without them), instead of the name, then the logo, then the art popping in one after another.
    val token = Any().also { cinemaToken = it }
    if (!same) { cinemaReady = false; chrome() }
    var waiting = 2
    fun part() {
        if (cinemaToken !== token || --waiting > 0 || cinemaReady) return
        cinemaReady = true
        chrome()
    }
    main.postDelayed({ if (cinemaToken === token && !cinemaReady && item.settled) { waiting = 1; part() } }, REVEAL_WAIT)
    cinemaName.text = item.name
    cinemaName.visibility = View.INVISIBLE
    if (!same) { cinemaLogo.setImageDrawable(null); cinemaLogo.tag = null }
    val logoUrl = item.logo
    if (logoUrl == null) { cinemaName.visibility = View.VISIBLE; part() }
    else Images.load(logoUrl, cinemaLogo, dp(LOGO_W), urgent = true, failed = { cinemaName.visibility = View.VISIBLE; part() }) { part() }
    cinemaLine.text = where(item)
    cinemaPlay.text = getString(if (item.resume) R.string.action_resume else R.string.action_play)
    dots.removeAllViews()
    cinema.indices.forEach { i ->
        dots.addView(View(this).apply { background = rounded(if (i == index) TUNGSTEN else TEXT_3, 3) },
            LinearLayout.LayoutParams(dp(if (i == index) 18 else 6), dp(6)).apply { marginStart = dp(if (i > 0) 8 else 0) })
    }
    if (item.art != null || item.settled) showArt(item) { part() } // else its details call this again
    cinema.getOrNull((index + 1) % cinema.size)?.let(::warm)
    main.removeCallbacks(advance)
    if (mode == Mode.CINEMA) main.postDelayed(advance, ADVANCE)
}

internal fun MainActivity.enterCinema() {
    if (cinema.isEmpty() || mode == Mode.CINEMA) return
    cancelBrowseHero()
    beforeCinema = currentFocus
    cinemaAt = 0
    cinemaAwake = false
    cinemaWakeKey = -1
    cinemaPlay.isFocusable = false
    mode = Mode.CINEMA
    stage.isFocusable = true
    stage.requestFocus()
    scroller.exit(PAGE_MS).translationY(dp(RISE).toFloat()).alpha(0f).withEndAction {
        if (mode == Mode.CINEMA) scroller.visibility = View.INVISIBLE
    }.start()
    chrome()
    showCinema(cinemaAt)
}

internal fun MainActivity.enterBrowse() {
    mode = Mode.BROWSE
    dimHome(false)
    main.removeCallbacks(advance)
    scroller.visibility = View.VISIBLE
    scroller.enter(PAGE_MS).translationY(0f).alpha(1f).start()
    chrome()
    val back = beforeCinema?.takeIf { it.isAttachedToWindow && it.isShown } ?: firstRow()?.let { it.cards[it.selected] }
    stage.isFocusable = false
    back?.requestFocus()
    heroItem?.let(::showHero) // a card taking focus does this itself; the top bar doesn't
}

internal fun MainActivity.browseInfo(): View {
    heroName = text("", SERIF_HERO, serif = true).onArt().apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    // adjustViewBounds resets the scale type to FIT_CENTER, so FIT_START comes after it (logo on the margin).
    heroLogo = ImageView(this).apply { adjustViewBounds = true; scaleType = ImageView.ScaleType.FIT_START; maxHeight = dp(55) }
    heroYear = text("", SERIF_TITLE * 0.65f, serif = true, color = TEXT_2).onArt().apply { visibility = View.GONE }
    heroFacts = text("", SMALL, color = TEXT_2).onArt().apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }
    // Small tags, as tall as the letters: SMALL's leading and font padding made them blocks twice the mock's.
    heroRatings = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    heroAbout = text("", BODY, color = TEXT).onArt().apply { maxLines = 2; ellipsize = TextUtils.TruncateAt.END }
    heroResume = pill(R.string.action_resume, R.drawable.ic_play).apply {
        setOnClickListener { heroItem?.let(::play) }
        setOnLongClickListener { heroItem?.let { play(it, pick = true) }; true }
    }
    // Only Resume: OK on any card already opens its title page. It shows only for a title in progress, which lives in
    // the first row, so Up from any other row goes straight to the row above.
    heroActions = LinearLayout(this).apply { clipChildren = false; visibility = View.GONE; addView(heroResume) }
    // No progress line here: the focused card already shows it, right below.
    browseInfo = column(Gravity.START,
        FrameLayout(this).apply {
            addView(heroName, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
            addView(LinearLayout(this@browseInfo).apply {
                gravity = Gravity.CENTER_VERTICAL
                addView(heroLogo, LinearLayout.LayoutParams(-2, -2))
                addView(heroYear, LinearLayout.LayoutParams(-2, -2))
            }, FrameLayout.LayoutParams(-1, -2, Gravity.CENTER_VERTICAL))
        },
        LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(heroFacts)
            addView(heroRatings)
        }.marginTop(8),
        heroAbout.marginTop(8),
        heroActions.marginTop(16),
    ).apply {
        alpha = 0f
        setPadding(dp(FOCUS_ROOM), 0, dp(FOCUS_ROOM), 0)
        // Too tall for the art above the rows (a large font size, a two-line name): the description gives up lines
        // until the block clears the top bar's words (they end well above its 76 dp). showHero gives them back for
        // the next title.
        addOnLayoutChangeListener { _, _, top, _, _, _, _, _, _ ->
            if (page.isGrid) return@addOnLayoutChangeListener
            val minTop = if (genreStrip.visibility == View.VISIBLE) dp(HEADER_H + 44) else dp(HEADER_H - 12)
            nextHeroMaxLines(top, minTop, heroAbout.maxLines)?.let { next -> heroAbout.post { heroAbout.maxLines = next } }
        }
    }
    return browseInfo
}

internal fun MainActivity.showHero(item: Item) {
    val changed = heroItem !== item
    heroItem = item
    if (page.isGrid) {
        // The year sits in the facts line below the title, with the genre, seasons and ratings.
        showHeroTitle(item, item.name, null)
        renderGridMetadata(item, requestLetterboxd = !changed && heroTask == null)
        browseInfo.animate().alpha(1f).setDuration(FOCUS_MS).start()
        main.post(::placeCaption)
        if (changed) {
            cancelBrowseHero()
            if (art.drawable == null) art.tag = null
            heroTask = Runnable {
                heroTask = null
                if (page.isGrid && heroItem === item && !isDestroyed) {
                    if (item.settled) renderGridMetadata(item, requestLetterboxd = true)
                    fill(item)
                    if (item.settled) showLibraryArt(item)
                }
            }.also { main.postDelayed(it, HOME_HERO_WAIT) }
        } else if (heroTask == null) showLibraryArt(item)
        return
    }
    if (page.isBrowse) showCaption(item)
    if (page.polishedRail && changed) {
        main.removeCallbacks(artTask)
        // Keep the last complete hero visible until the new focus settles.
        if (art.drawable == null) art.tag = null
        queueBrowseHero(item)
    } else if (heroTask == null) {
        renderHero(item)
    }
}

internal fun MainActivity.showLibraryArt(item: Item) {
    if (backdropOf(item) != null) showArt(item)
    else if (item.settled) clearArt()
}

internal fun MainActivity.renderGridMetadata(item: Item, requestLetterboxd: Boolean) {
    val meta = metas[item.id]
    // Before its details arrive, a Discover title shows what the catalog sent (year, genres, IMDb).
    val year = meta?.year ?: item.facts.firstOrNull { it.firstOrNull()?.isDigit() == true }
    val genre = meta?.genres?.firstOrNull()
        ?: item.facts.firstOrNull { it.firstOrNull()?.isDigit() == false && !it.startsWith("IMDb") }?.substringBefore(",")
    heroFacts.text = listOfNotNull(year, genre, seasonCount(item, meta)).joinToString(DOT)
    renderHeroRatings(item, meta?.rating ?: item.facts.firstOrNull { it.startsWith("IMDb") }?.removePrefix("IMDb "), requestLetterboxd)
    episodeDate(item.addedAt)?.let { date ->
        val gap = if (heroFacts.text.isNotEmpty() || heroRatings.childCount > 0) DOT else ""
        heroRatings.addView(text(gap + getString(R.string.list_added_on, date), SMALL, color = TEXT_2).onArt().apply {
            maxLines = 1
            ellipsize = TextUtils.TruncateAt.END
        })
    }
}

internal fun MainActivity.seasonCount(item: Item, meta: Meta?): String? =
    meta?.videos?.takeIf { hasEpisodes(item.type, it) }?.map { it.season }
        ?.filter { it > 0 }?.distinct()?.size?.takeIf { it > 0 }?.let { plural(R.plurals.seasons, it) }

internal fun MainActivity.cancelBrowseHero() {
    heroTask?.let(main::removeCallbacks)
    heroTask = null
    if (page.polishedRail && mode == Mode.BROWSE) browseInfo.animate().cancel()
}

internal fun MainActivity.queueBrowseHero(item: Item) {
    cancelBrowseHero()
    heroTask = Runnable {
        if (heroItem === item && page.polishedRail && mode == Mode.BROWSE && !isDestroyed) {
            val cachedArt = backdropOf(item)?.let { (url, look) -> Images.cached(url, artW, look) } == true
            if (browseInfo.alpha == 0f || cachedArt || (art.drawable != null && backdropOf(item)?.first == art.tag)) {
                heroTask = null
                if (cachedArt && backdropOf(item)?.first != art.tag) browseInfo.alpha = 0f
                renderHero(item)
            } else {
                // Fade through the dark base so the new title never appears over the previous picture.
                art.exit(HOME_ART_EXIT_MS).alpha(0f).start()
                browseInfo.exit(HOME_ART_EXIT_MS).alpha(0f).withEndAction {
                    if (heroItem === item && page.polishedRail && mode == Mode.BROWSE && !isDestroyed) {
                        heroTask = null
                        renderHero(item)
                    }
                }.start()
            }
        }
    }.also { main.postDelayed(it, HOME_HERO_WAIT) }
}

internal fun MainActivity.showHeroTitle(item: Item, title: CharSequence, logoYear: String? = null) {
    val logoChanged = heroLogo.tag != item.logo
    heroName.text = title
    heroYear.text = logoYear.orEmpty()
    if (logoChanged || heroLogo.drawable == null) {
        heroName.visibility = View.VISIBLE
        heroLogo.visibility = View.GONE
        heroYear.visibility = View.GONE
        Images.load(item.logo, heroLogo, dp(LOGO_W)) {
            heroLogo.visibility = View.VISIBLE
            heroYear.visibility = if (logoYear != null) View.VISIBLE else View.GONE
            heroName.visibility = View.INVISIBLE
        }
    } else {
        heroYear.visibility = if (heroLogo.visibility == View.VISIBLE && logoYear != null) View.VISIBLE else View.GONE
    }
}

internal fun MainActivity.renderHero(item: Item) {
    showArt(item)
    showHeroTitle(item, item.name)
    val meta = metas[item.id]
    val year = meta?.year ?: item.facts.firstOrNull { it.firstOrNull()?.isDigit() == true }
    val genre = meta?.genres?.firstOrNull() ?: item.facts.firstOrNull { it.firstOrNull()?.isDigit() == false && !it.startsWith("IMDb") }?.substringBefore(",")
    val length = if (hasEpisodes(item.type, meta?.videos)) seasonCount(item, meta) else meta?.runtime
    // A show in progress describes its next episode, so the line names that episode rather than the show.
    val code = episodeLabel(item)
    val factsList = mutableListOf<String>()
    if (code != null) factsList += listOfNotNull(code, episode(item)?.title?.takeIf { it.isNotEmpty() })
    else if (page.hasGenreShortcuts) factsList += listOfNotNull(year, genre)
    else factsList += listOfNotNull(year, genre, length)
    heroFacts.text = factsList.joinToString(DOT)
    val rating = meta?.rating ?: item.facts.firstOrNull { it.startsWith("IMDb") }?.removePrefix("IMDb ")
    renderHeroRatings(item, rating)
    val showResume = page != Page.HOME && !page.isGrid && item.resume
    val synopsisLines = if (page.hasGenreShortcuts && !showResume) 3 else 2
    heroAbout.maxLines = synopsisLines
    val description = episode(item)?.overview?.takeIf { it.isNotBlank() } ?: item.about
    heroAbout.text = description
    heroAbout.post {
        if (heroItem !== item || heroAbout.text.toString() != description) return@post
        val layout = heroAbout.layout ?: return@post
        val lastLine = (heroAbout.maxLines - 1).coerceAtLeast(0)
        if (layout.lineCount > lastLine && layout.getEllipsisCount(lastLine) > 0) {
            val end = layout.getLineStart(lastLine) + layout.getEllipsisStart(lastLine)
            heroAbout.text = synopsisAtSentence(description, end)
        }
    }
    heroActions.visibility = if (showResume) View.VISIBLE else View.GONE
    if (mode == Mode.BROWSE) browseInfo.enter(if (page.polishedRail) HOME_ART_MS else FOCUS_MS)
        .alpha(if (homeDimmed && (page.isBrowse || page.isGrid)) 0.3f else 1f).start()
}

internal fun MainActivity.renderHeroRatings(item: Item, imdb: String?, requestLetterboxd: Boolean = true) {
    val wantsLetterboxd = Settings.wantsLetterboxd(this, item.type, item.id)
    val score = if (wantsLetterboxd) knownLetterboxd(item.id) else null
    if (requestLetterboxd && wantsLetterboxd && score == null) {
        val key = Settings.mdblistKey(this)
        background({ letterboxd(item.id, key) }) { r ->
            if (r.getOrNull() != null && heroItem === item && mode == Mode.BROWSE) showHero(item)
        }
    }
    val gridPage = page.isGrid
    val ratings = shownRatings(if (gridPage) "both" else Settings.ratings(this), imdb, score)
    heroRatings.removeAllViews()
    addRatings(
        heroRatings, ratings,
        tagSp = if (gridPage) 9.5f else SMALL,
        firstGap = if (gridPage && heroFacts.text.isEmpty()) 0 else 10,
    )
}

internal fun MainActivity.showCaption(item: Item) {
    if (((currentFocus as? MediaCardView)?.payload as? Item) !== item) {
        cardCaption.visibility = View.GONE
        cardUnderline.visibility = View.INVISIBLE
        return
    }
    val meta = metas[item.id]
    val detail = if (page == Page.HOME) meta?.year ?: item.facts.firstOrNull { it.firstOrNull()?.isDigit() == true }
        else if (hasEpisodes(item.type, meta?.videos)) meta?.videos?.map { it.season }?.filter { it > 0 }?.distinct()?.size?.takeIf { it > 0 }
            ?.let { plural(R.plurals.seasons, it) }
        else meta?.runtime
    val captionText = item.timeLeft
        ?: getString(R.string.player_next_episode).takeIf { item.nextEpisodePending }
        ?: if (page == Page.HOME) null else listOfNotNull(item.name, detail).joinToString(DOT)
    if (captionText == null) {
        cardCaption.visibility = View.GONE
        placeCaption()
        return
    }
    cardCaption.text = captionText
    cardCaption.setCompoundDrawablesRelative(null, null, null, null)
    cardCaption.visibility = View.VISIBLE
    placeCaption()
    cardCaption.post(::placeCaption)
}

internal fun MainActivity.placeCaption() {
    val card = currentFocus as? MediaCardView ?: return
    val parent = cardCaption.parent as FrameLayout
    if (!card.isAttachedToWindow || !isInside(card, parent)) return
    captionAnchor.set(0, 0, card.width, card.height)
    parent.offsetDescendantRectToMyCoords(card, captionAnchor)
    cardUnderline.visibility = View.INVISIBLE
    if (page.isGrid && mode == Mode.BROWSE) {
        cardUnderline.translationX = captionAnchor.exactCenterX() - cardUnderline.width / 2f
        cardUnderline.translationY = captionAnchor.bottom + dp(6).toFloat()
        cardUnderline.visibility = View.VISIBLE
    }
    if (cardCaption.visibility != View.VISIBLE) return
    cardCaption.translationX = (captionAnchor.left - cardCaption.left)
        .coerceIn(0, (parent.width - 2 * dp(PAD) - cardCaption.width).coerceAtLeast(0)).toFloat()
    cardCaption.translationY = (captionAnchor.bottom + dp(12) - cardCaption.top).toFloat()
    clearHint()
}

internal fun MainActivity.clearHint() {
    if (nextRowHint.text.isEmpty() || cardCaption.visibility != View.VISIBLE) return
    val captionEnd = cardCaption.x + cardCaption.width
    val sameLine = cardCaption.y < nextRowHint.bottom && cardCaption.y + cardCaption.height > nextRowHint.top
    nextRowHint.visibility = if (sameLine && captionEnd + dp(SECTION_GAP) > nextRowHint.left) View.INVISIBLE else View.VISIBLE
}

internal fun MainActivity.where(item: Item): String {
    val code = episodeLabel(item)
    val about = if (code != null) listOfNotNull(code, episode(item)?.title?.takeIf { it.isNotEmpty() }) else item.facts
    return (about + listOfNotNull(item.timeLeft)).joinToString(DOT)
}

internal fun MainActivity.facts(item: Item): String {
    val year = item.facts.firstOrNull { it.firstOrNull()?.isDigit() == true }
    val genre = item.facts.firstOrNull { it.firstOrNull()?.isDigit() == false && !it.startsWith("IMDb") }?.substringBefore(",")
    val kind = when (item.type) { "series" -> "Series"; "movie" -> "Movie"; else -> item.type.replaceFirstChar { it.uppercase() } }
    return listOfNotNull(kind, year, genre).joinToString(DOT)
}

internal fun MainActivity.episode(item: Item) = item.videoId?.let { v -> metas[item.id]?.videos?.firstOrNull { it.id == v } }

internal fun MainActivity.episodeLabel(item: Item): String? {
    if (item.type == "movie" || item.live) return null
    return episode(item)?.let { episodeNumber(it.season, it.episode) }
        ?: episodeNumbers(item.videoId)?.let { (season, episode) -> episodeNumber(season, episode) }
}
