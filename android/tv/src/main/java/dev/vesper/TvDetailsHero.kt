package dev.vesper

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


// ---------- title and watch window ----------

internal fun DetailsActivity.captureHeroFocus(): HeroFocusState? {
    val focused = currentFocus ?: return null
    if (!isHeroInit() || !isInside(focused, hero)) return null
    val castIndex = castChips.indexOfFirst { it === focused || isInside(focused, it) }
    if (castIndex >= 0) return HeroFocusState(HeroControlFocus.CAST, castIndex)
    return when {
        isPlayButtonInit() && (focused === playButton || isInside(focused, playButton)) ->
            HeroFocusState(HeroControlFocus.PLAY)
        trailerButton?.let { focused === it || isInside(focused, it) } == true ->
            HeroFocusState(HeroControlFocus.TRAILER)
        startOverButton?.let { focused === it || isInside(focused, it) } == true ->
            HeroFocusState(HeroControlFocus.START_OVER)
        isListButtonInit() && (focused === listButton || isInside(focused, listButton)) ->
            HeroFocusState(HeroControlFocus.LIST)
        isInfoButtonInit() && (focused === infoButton || isInside(focused, infoButton)) ->
            HeroFocusState(HeroControlFocus.INFO)
        else -> HeroFocusState(HeroControlFocus.PLAY)
    }
}

internal fun DetailsActivity.heroFocusView(target: HeroFocusState): View? = when (target.control) {
    HeroControlFocus.PLAY -> if (isPlayButtonInit()) playButton else null
    HeroControlFocus.TRAILER -> trailerButton ?: if (isPlayButtonInit()) playButton else null
    HeroControlFocus.START_OVER -> startOverButton ?: if (isPlayButtonInit()) playButton else null
    HeroControlFocus.LIST -> if (isListButtonInit()) listButton else null
    HeroControlFocus.INFO -> if (isInfoButtonInit()) infoButton else null
    HeroControlFocus.CAST -> castChips.getOrNull(target.castIndex) ?: if (isPlayButtonInit()) playButton else null
}

internal fun DetailsActivity.restoreHeroFocus(target: View?) {
    if (target == null || anyOverlayOpen()) return
    if (!hero.isAttachedToWindow || !target.requestFocus()) {
        target.post { if (!anyOverlayOpen() && target.isAttachedToWindow) target.requestFocus() }
    }
}

internal fun DetailsActivity.refreshHeroIfNeeded(
    preferredFocus: HeroControlFocus? = null,
    preferredCastIndex: Int = 0,
): Boolean {
    if (!shouldRefreshHeroOnOverlayClose(heroNeedsRefresh, overlays())) return false
    val currentMeta = meta ?: return false
    val focusState = preferredFocus?.let { HeroFocusState(it, preferredCastIndex) }
    showHero(currentMeta, preferredFocus = focusState)
    return true
}

internal fun DetailsActivity.revealHero(preferredFocus: HeroControlFocus) {
    if (!shouldShowHero(overlays())) return
    hero.visibility = View.VISIBLE
    if (!refreshHeroIfNeeded(preferredFocus)) {
        when (preferredFocus) {
            HeroControlFocus.INFO -> if (isInfoButtonInit()) infoButton.requestFocus()
            else -> if (isPlayButtonInit()) playButton.requestFocus()
        }
    }
}

internal fun DetailsActivity.showHero(
    m: Meta?,
    failure: Failure? = null,
    preferredFocus: HeroFocusState? = null,
) {
    heroNeedsRefresh = false
    val savedFocus = preferredFocus ?: captureHeroFocus() ?: HeroFocusState(HeroControlFocus.PLAY)
    castChips.clear()
    castStripSlot = null
    trailerButton = null
    startOverButton = null
    hero.removeAllViews()
    val title = text(m?.name ?: name, SERIF_HERO, serif = true).onArt().apply {
        maxLines = 2; ellipsize = TextUtils.TruncateAt.END; gravity = Gravity.BOTTOM or Gravity.START
        // The box is a fixed height: at large font sizes a two-line name shrinks to fit instead of clipping.
        // Android 8+ only; older TVs ellipsize the second line instead.
        if (android.os.Build.VERSION.SDK_INT >= 26)
            setAutoSizeTextTypeUniformWithConfiguration(20, SERIF_HERO.toInt(), 1, android.util.TypedValue.COMPLEX_UNIT_SP)
    }
    val titleArea = FrameLayout(this).apply {
        addView(title, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.START))
        if (m != null) {
            val logo = ImageView(this@showHero).apply {
                adjustViewBounds = true
                scaleType = ImageView.ScaleType.FIT_START
                maxWidth = dp(260)
                maxHeight = dp(75)
                visibility = View.GONE
            }
            addView(logo, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START))
            Images.load(m.logo ?: Images.logoFor(m.id), logo, dp(520), urgent = true, failed = {
                title.visibility = View.VISIBLE; logo.visibility = View.GONE
            }) {
                title.visibility = View.GONE; logo.visibility = View.VISIBLE
            }
        }
    }
    val stack = column(Gravity.START).apply { addView(titleArea, LinearLayout.LayoutParams(-1, -2)) }
    if (m == null) {
        val error = failed(failure?.let { failureMessage(R.string.details_load_failed, it) }
            ?: getString(R.string.details_load_failed)) { recreate() }
        stack.addView(error.marginTop(16))
        error.post { if (!anyOverlayOpen() && error.isAttachedToWindow) error.getChildAt(1).requestFocus() }
    } else {
        stack.addView(buildMetadataRow(m, detailed = false), wrap().apply { topMargin = dp(12) })
        m.description?.takeIf { it.isNotBlank() }?.let {
            stack.addView(text(it, BODY, color = TEXT).onArt().apply {
                maxLines = 3; ellipsize = TextUtils.TruncateAt.END
            }, LinearLayout.LayoutParams(dp(470), -2).apply { topMargin = dp(8) })
        }
        val initialCast = richCast.ifEmpty {
            val dirMembers = m.directors.map { CastMember(it, character = getString(R.string.cast_director), role = "director") }
            dirMembers + m.castMembers
        }
        buildCastChips(initialCast)?.let { castStrip ->
            val slot = FrameLayout(this).apply {
                clipChildren = false
                clipToPadding = false
                addView(castStrip)
            }
            castStripSlot = slot
            stack.addView(slot, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(10) })
        }
        addWatch(m, stack)
    }
    hero.addView(stack, FrameLayout.LayoutParams(dp(HERO_W), -2, Gravity.BOTTOM or Gravity.START).apply {
        leftMargin = dp(PAD); bottomMargin = dp(92)
    })
    val hasEpisodes = hasEpisodes(type, m?.videos) && m?.videos?.isNotEmpty() == true
    if (hasEpisodes || isSimilarOverlayInit()) {
        hero.addView(caps(if (hasEpisodes) R.string.details_episodes_below else R.string.details_more_below, TEXT_2).onArt().apply {
            isFocusable = true
            setOnClickListener { if (hasEpisodes) showGuide() else showSimilar() }
            rowFocus(rest = { null })
        }, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.START).apply {
            leftMargin = dp(PAD); bottomMargin = dp(28)
        })
    }
    if (m != null) {
        val resolved = resolveHeroFocusTarget(
            saved = savedFocus,
            hasTrailer = trailerButton != null,
            hasStartOver = startOverButton != null,
            castCount = castChips.size,
        )
        restoreHeroFocus(heroFocusView(resolved))
    }
}

/** Where you are, then the main action and three small glass controls. */
internal fun DetailsActivity.addWatch(m: Meta, stack: LinearLayout) {
    val target = playTarget(m)
    val episode = target?.second
    val resumeAt = item?.let { Library.resumeAt(it, target?.first ?: metaId) } ?: 0L
    val videos = m.videos
    val watched = Library.watched(item, videos)
    val airedVideos = videos.filter { it.season > 0 && isEpisodeAired(it.released) }
    val currentVideoId = item?.optJSONObject("state")?.text("video_id")
    val currentVideo = videos.firstOrNull { it.id == currentVideoId }
    val unairedNext = when {
        // Unfinished playback always resumes
        resumeAt > 0 -> null
        // Unpremiered show: first target episode is unaired
        episode != null && !isEpisodeAired(episode.released) -> episode
        // Caught up pointer is unaired
        currentVideo != null && !isEpisodeAired(currentVideo.released) -> currentVideo
        // All aired episodes watched: next in line is unaired
        airedVideos.isNotEmpty() && airedVideos.all { it.id in watched } ->
            videos.firstOrNull { it.season > 0 && !isEpisodeAired(it.released) && it.id !in watched }
        else -> null
    }

    val hasTrailer = m.trailerStreams.isNotEmpty() || m.trailerYtId != null || imdbTrailers.isNotEmpty()

    if (episodic && unairedNext != null) {
        val airDate = airDay(unairedNext.released) ?: getString(R.string.details_airs_soon)
        val caughtUp = getString(if (airedVideos.isEmpty()) R.string.details_premiere else R.string.details_up_to_date,
            unairedNext.season, unairedNext.episode, airDate)
        stack.addView(text(caughtUp, SMALL, bold = true).onArt().apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }.marginTop(16))

        playButton = pill(R.string.action_episodes).apply {
            setOnClickListener { showGuide() }
        }
        val trailer = if (hasTrailer) iconButton("", getString(R.string.action_trailer), iconRes = R.drawable.ic_trailer) { playTrailer(m) } else null
        trailerButton = trailer
        startOverButton = null
        infoButton = iconButton("ⓘ", getString(R.string.action_more_info)) { showInfo() }
        listButton = buildListButton()
        buttonRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            clipChildren = false
            clipToPadding = false
            addView(playButton, wrap().apply { marginEnd = dp(14) })
            trailer?.let { addView(it, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)).apply { marginEnd = dp(8) }) }
            addView(listButton, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)).apply { marginEnd = dp(8) })
            addView(infoButton, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)))
        }
        stack.addView(buttonRow, wrap().apply { topMargin = dp(16) })
        return
    }
    val duration = item?.optJSONObject("state")?.optLong("duration") ?: 0L
    val remaining = timeLeft(duration, resumeAt)
    if (resumeAt > 0) {
        val stopped = getString(R.string.stopped_at, android.text.format.DateUtils.formatElapsedTime(resumeAt / 1000))
        val where = listOfNotNull(episode?.let { "S${it.season} E${it.episode}" }, episode?.title?.takeIf { it.isNotBlank() }, remaining, stopped)
        stack.addView(text(where.joinToString(DOT), SMALL, bold = true).onArt().apply {
            maxLines = 2; ellipsize = TextUtils.TruncateAt.END
        }.marginTop(16))
    }
    if (remaining != null) stack.addView(progressBar(resumeAt.toFloat() / duration), LinearLayout.LayoutParams(dp(240), dp(3)).apply { topMargin = dp(8) })

    playButton = pill(if (resumeAt > 0) R.string.action_resume else R.string.action_play, R.drawable.ic_play).apply {
        setOnClickListener { openSources(target?.first ?: metaId, startOver = false) }
        // Held OK: every source, to choose one by hand.
        setOnLongClickListener { openSources(target?.first ?: metaId, startOver = false, pick = true); true }
    }
    val trailer = if (hasTrailer) iconButton("", getString(R.string.action_trailer), iconRes = R.drawable.ic_trailer) { playTrailer(m) } else null
    val startOver = if (resumeAt > 0) iconButton("↺", getString(R.string.action_start_over)) {
        openSources(target?.first ?: metaId, startOver = true)
    } else null
    val canRemoveContinue = resumeAt > 0 || (item != null && Library.nextEpisodePending(item!!))
    val removeContinue = if (canRemoveContinue) iconButton("✕", getString(R.string.action_remove_from_continue)) {
        val current = item ?: return@iconButton
        val libraryId = current.optString("_id").ifBlank { metaId }
        background({
            val all = Stremio.savedLibrary(key).orEmpty()
            val updated = Library.hideMatchingFromContinueWatching(all, current).map { it.first }
            Stremio.saveLibrary(key, updated)
            val hid = Settings.hidden(this@addWatch)
            hid.put(libraryId, JSONObject().put("name", m.name).put("timeOffset", resumeAt))
            Settings.setHidden(this@addWatch, hid)
            WatchNext.invalidate()
            updated.firstOrNull { it.optString("_id") == libraryId } ?: current
        }) { result ->
            result.onSuccess { rewound ->
                if (!isFinishing) {
                    itemChangedHere = true
                    item = rewound
                    showHero(m, preferredFocus = HeroFocusState(HeroControlFocus.PLAY))
                }
            }
        }
    } else null
    trailerButton = trailer
    startOverButton = startOver
    infoButton = iconButton("ⓘ", getString(R.string.action_more_info)) { showInfo(focusCast = false) }
    listButton = buildListButton()
    buttonRow = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        clipChildren = false
        clipToPadding = false
        addView(playButton, wrap().apply { marginEnd = dp(14) })
        trailer?.let { addView(it, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)).apply { marginEnd = dp(8) }) }
        startOver?.let { addView(it, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)).apply { marginEnd = dp(8) }) }
        removeContinue?.let { addView(it, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)).apply { marginEnd = dp(8) }) }
        addView(listButton, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)).apply { marginEnd = dp(8) })
        addView(infoButton, LinearLayout.LayoutParams(dp(ICON_BUTTON_H), dp(ICON_BUTTON_H)))
    }
    stack.addView(buttonRow, wrap().apply { topMargin = dp(16) })
}

internal fun DetailsActivity.buildMetadataRow(m: Meta, detailed: Boolean): LinearLayout {
    val seasonCount = if (hasEpisodes(type, m.videos)) {
        m.videos.map { it.season }.filter { it > 0 }.distinct().size.takeIf { it > 0 }?.let(::seasons)
    } else null
    val genreText = if (detailed) {
        m.genres.take(3).joinToString(" / ").ifEmpty { null }
    } else {
        m.genres.firstOrNull()
    }
    val lengthParts = if (detailed) {
        listOfNotNull(seasonCount, m.runtime)
    } else {
        listOfNotNull(seasonCount ?: m.runtime)
    }
    val cleanYear = m.year?.let { yr ->
        val parts = yr.split('–', '-').map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.size == 2 && parts[0] == parts[1]) parts[0] else yr
    }
    val facts = (listOfNotNull(cleanYear, genreText) + lengthParts).joinToString(DOT)
    return LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        certificate?.let { cert ->
            addView(text(cert, 9.5f, bold = true, color = TEXT_2).apply {
                includeFontPadding = false
                setLineSpacing(0f, 1f)
                setPadding(dp(5), dp(2), dp(5), dp(2))
                background = GradientDrawable().apply {
                    cornerRadius = dp(3).toFloat()
                    setStroke(dp(1), GLASS_EDGE)
                }
            })
            if (facts.isNotBlank()) addView(text(DOT, SMALL, color = TEXT_2).onArt())
        }
        if (facts.isNotBlank()) {
            addView(text(facts, SMALL, color = TEXT_2).onArt().apply {
                maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            })
        }
        val ratings = shownRatings(Settings.ratings(this@buildMetadataRow), m.rating, letterboxdScore)
        if (ratings.isNotEmpty()) {
            if (facts.isNotBlank() || certificate != null) addView(text(DOT, SMALL, color = TEXT_2).onArt())
            addRatings(this, ratings, tagSp = 9.5f, firstGap = 0)
        }
    }
}

internal fun DetailsActivity.seasonName(season: Int) = if (season == 0) getString(R.string.season_specials) else getString(R.string.season_number, season)

/** What Play opens: the episode Continue Watching points at, or the first episode, or the movie itself. */
internal fun DetailsActivity.playTarget(m: Meta?): Pair<String, Video?>? {
    val videos = m?.videos.orEmpty()
    item?.let { entry ->
        val saved = Library.savedVideoId(entry)
        if (Library.resumeAt(entry, saved) > 0 || Library.nextEpisodePending(entry)) {
            return saved to videos.firstOrNull { it.id == saved }
        }
    }
    if (videos.isEmpty()) return metaId to null
    val current = item?.optJSONObject("state")?.text("video_id")
    val video = videos.firstOrNull { it.id == current } ?: videos.firstOrNull { it.season > 0 } ?: videos.first()
    return video.id to video
}

internal fun DetailsActivity.buildListButton(): TextView {
    val inList = Library.inList(item)
    val desc = getString(if (inList) R.string.action_remove_from_list else R.string.action_add_to_list)
    return iconButton(if (inList) "✓" else "+", desc, action = ::toggleList)
}

internal fun DetailsActivity.toggleList() {
    val profile = Profiles.active(this)?.takeIf { it.authKey == key } ?: return
    val dates = Library.listDates(this, profile.id)
    val add = !Library.inList(item)
    editLibrary({ Library.setInList(it, add) }, R.string.list_update_failed, listDates = dates) {
        listButton.text = if (add) "✓" else "+"
        val desc = getString(if (add) R.string.action_remove_from_list else R.string.action_add_to_list)
        listButton.contentDescription = desc
    }
}

// ---------- glass and episode guide ----------

internal fun DetailsActivity.glassPane() = FrameLayout(this).apply {
    background = glassOver(this, 14, shade = FROST_DENSE)
    clipToOutline = true
    outlineProvider = object : android.view.ViewOutlineProvider() {
        override fun getOutline(view: View, outline: android.graphics.Outline) =
            outline.setRoundRect(0, 0, view.width, view.height, dp(14).toFloat())
    }
}
