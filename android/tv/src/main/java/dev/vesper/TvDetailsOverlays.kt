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


/**
 * The whole story and complete cast, with circular portraits above actor and character names.
 * Remote navigates between the story text and cast cards, with OK on any actor revealing their filmography.
 */
internal fun DetailsActivity.showInfo(focusCast: Boolean = false) {
    val m = meta ?: return
    if (isInfoOverlayInit()) root.removeView(infoOverlay)
    infoOpen = true
    hero.visibility = View.INVISIBLE
    infoCastCards.clear()
    storyScrollView = null

    infoOverlay = FrameLayout(this)
    infoOverlay.addView(View(this).apply {
        background = GradientDrawable(GradientDrawable.Orientation.LEFT_RIGHT,
            intArrayOf(0xEB0E0C0A.toInt(), 0xD90E0C0A.toInt(), 0x990E0C0A.toInt()))
    }, FrameLayout.LayoutParams(-1, -1))

    val content = column(Gravity.START).apply {
        clipChildren = false
        clipToPadding = false
    }

    content.addView(text(m.name, SERIF_TITLE, bold = true, serif = true).onArt().apply {
        maxLines = 2; ellipsize = TextUtils.TruncateAt.END
    })
    content.addView(buildMetadataRow(m, detailed = true), wrap().apply { topMargin = dp(8) })

    m.description?.takeIf { it.isNotBlank() }?.let { desc ->
        content.addView(caps(R.string.details_the_story, TEXT_2).onArt().marginTop(14))
        val story = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isVerticalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(20))
            isFocusable = true
            setPadding(dp(8), dp(6), dp(8), dp(6))
            setOnFocusChangeListener { v, has ->
                v.background = if (has) rounded(ROW_FOCUSED, 8) else null
            }
            addView(text(desc, BODY, color = TEXT).onArt())
        }
        storyScrollView = story
        content.addView(story, LinearLayout.LayoutParams(dp(HERO_W), dp(110)).apply {
            topMargin = dp(6)
            leftMargin = -dp(8)
        })
    }

    val fullCast = richCast.ifEmpty {
        val directors = m.directors.map { CastMember(it, getString(R.string.cast_director), null, role = "director") }
        val directorNames = directors.map { it.name.lowercase() }.toSet()
        directors + m.castMembers.filter { it.name.lowercase() !in directorNames }
    }
    if (fullCast.isNotEmpty()) {
        content.addView(caps(R.string.details_cast, TEXT_2).onArt().marginTop(14))
        val castRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.TOP
            clipChildren = false
            clipToPadding = false
        }

        val avatarSize = dp(56)

        fullCast.forEachIndexed { index, actor ->
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER_HORIZONTAL
                isFocusable = true
                clipChildren = false
                clipToPadding = false
                setPadding(dp(8), dp(8), dp(8), dp(8))
            }

            val avatarContainer = FrameLayout(this).apply {
                clipChildren = false
                alpha = 0.65f
            }

            val avatarFrame = FrameLayout(this).apply {
                background = GradientDrawable().apply {
                    shape = GradientDrawable.OVAL
                    setColor(0x33F3D9B1.toInt())
                }
                clipToOutline = true
                outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: android.graphics.Outline) =
                        outline.setOval(0, 0, view.width, view.height)
                }
            }
            val initials = text(actor.initials, 15f, bold = true, color = 0xFFF3D9B1.toInt(), serif = true).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
            }
            avatarFrame.addView(initials, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))

            if (!actor.photo.isNullOrBlank()) {
                val photoView = ImageView(this@showInfo).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    visibility = View.GONE
                }
                avatarFrame.addView(photoView, FrameLayout.LayoutParams(-1, -1))
                Images.load(actor.photo, photoView, avatarSize, failed = {
                    photoView.visibility = View.GONE
                    initials.visibility = View.VISIBLE
                }) {
                    photoView.visibility = View.VISIBLE
                    initials.visibility = View.GONE
                }
            }
            avatarContainer.addView(avatarFrame, FrameLayout.LayoutParams(avatarSize, avatarSize, Gravity.CENTER))

            card.addView(avatarContainer, wrap())

            val nameView = text(actor.name, SMALL, bold = true, color = TEXT_2).apply {
                gravity = Gravity.CENTER_HORIZONTAL
                textAlignment = View.TEXT_ALIGNMENT_CENTER
                maxLines = 2
                ellipsize = TextUtils.TruncateAt.END
            }
            card.addView(nameView, LinearLayout.LayoutParams(dp(96), -2).apply { topMargin = dp(8) })

            val role = if (actor.isDirector) getString(R.string.cast_director) else actor.character
            val charView = if (!role.isNullOrBlank()) {
                text(role, 11f, color = TEXT_3).apply {
                    gravity = Gravity.CENTER_HORIZONTAL
                    textAlignment = View.TEXT_ALIGNMENT_CENTER
                    maxLines = 2
                    ellipsize = TextUtils.TruncateAt.END
                }
            } else null
            charView?.let { card.addView(it, LinearLayout.LayoutParams(dp(96), -2).apply { topMargin = dp(2) }) }

            card.setOnFocusChangeListener { v, focused ->
                v.background = if (focused) rounded(ROW_FOCUSED, 10) else null
                avatarContainer.grow(focused)
                    .translationZ(if (focused) dp(CARD_LIFT).toFloat() else 0f)
                    .alpha(if (focused) 1f else 0.65f)
                    .start()
                nameView.setTextColor(if (focused) TEXT else TEXT_2)
                charView?.setTextColor(if (focused) TEXT_2 else TEXT_3)
            }

            card.setOnClickListener {
                showFilmography(actor, card)
            }

            infoCastCards.add(card)
            castRow.addView(card, LinearLayout.LayoutParams(-2, -2).apply {
                if (index > 0) marginStart = dp(8)
            })
        }

        val room = dp(8)
        val castScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            isHorizontalFadingEdgeEnabled = true
            setFadingEdgeLength(dp(32))
            clipToPadding = false
            setPadding(room, room, room, room)
            addView(castRow)
        }
        content.addView(castScroll, LinearLayout.LayoutParams(-1, -2).apply {
            leftMargin = -room
            rightMargin = -room
            topMargin = dp(6) - room
            bottomMargin = -room
        })
    }

    infoOverlay.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM or Gravity.START).apply {
        leftMargin = dp(PAD); rightMargin = dp(PAD); bottomMargin = dp(34)
    })
    root.addView(infoOverlay, FrameLayout.LayoutParams(-1, -1))
    infoOverlay.alpha = 0f
    infoOverlay.translationY = dp(20).toFloat()
    infoOverlay.enter().alpha(1f).translationY(0f).start()

    val story = storyScrollView
    if (focusCast && infoCastCards.isNotEmpty()) {
        infoCastCards.first().requestFocus()
    } else if (story != null) {
        story.post {
            val canScroll = story.canScrollVertically(1) || story.canScrollVertically(-1)
            if (canScroll || infoCastCards.isEmpty()) {
                story.isFocusable = true
            } else {
                story.isFocusable = false
                infoCastCards.first().requestFocus()
            }
        }
        story.requestFocus()
    } else {
        infoCastCards.firstOrNull()?.requestFocus()
    }
}

internal fun DetailsActivity.hideInfo() {
    infoOpen = false
    if (isInfoOverlayInit()) {
        val closing = infoOverlay
        closing.exit().alpha(0f).translationY(dp(20).toFloat()).withEndAction {
            root.removeView(closing)
            revealHero(HeroControlFocus.INFO)
        }.start()
    } else {
        revealHero(HeroControlFocus.INFO)
    }
}

internal fun DetailsActivity.loadSimilar() {
    background({
        val fromAddons = Stremio.addons(key).firstNotNullOfOrNull { addon ->
            runCatching { addon.similar(type, metaId) }.getOrNull()?.takeIf { it.isNotEmpty() }
        }.orEmpty()
        fromAddons.ifEmpty { Tmdb.similar(metaId, type) }
    }) { result ->
        result.getOrNull()?.let { titles ->
            titles.asSequence().filter { it.id != metaId && it.type == type }
                .distinctBy { it.id }.take(12).toList().takeIf { it.isNotEmpty() }
                ?.let { showSimilar(getString(R.string.details_more_like_this), it) }
        }
    }
}

/** Shared poster-row overlay for "More like this" and cast filmography. */
internal fun DetailsActivity.buildPosterRowOverlay(heading: String, titles: List<Meta>, onFirstCard: (View?) -> Unit): FrameLayout {
    val overlay = FrameLayout(this).apply { visibility = View.GONE }
    overlay.addView(View(this).apply {
        background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP,
            intArrayOf(0xF70E0C0A.toInt(), 0xA60E0C0A.toInt(), 0x000E0C0A))
    }, FrameLayout.LayoutParams(-1, dp(280), Gravity.BOTTOM))
    val content = column(Gravity.START)
    val captionPill = caption("").apply {
        visibility = View.INVISIBLE
        maxWidth = dp(360)
        maxLines = 1
        ellipsize = TextUtils.TruncateAt.END
    }
    val headerRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        addView(caps(heading).onArt())
        addView(captionPill, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(14) })
    }
    content.addView(headerRow, LinearLayout.LayoutParams(-1, -2).apply {
        bottomMargin = dp(12)
    })
    onFirstCard(addPosterRail(content, titles, captionPill))
    overlay.addView(content, FrameLayout.LayoutParams(-1, -2, Gravity.BOTTOM).apply {
        leftMargin = dp(PAD); rightMargin = dp(PAD); bottomMargin = dp(38)
    })
    return overlay
}

/** Movies reveal one Home-sized poster row without moving the title off the screen. */
internal fun DetailsActivity.showSimilar(heading: String, titles: List<Meta>) {
    if (isSimilarOverlayInit()) root.removeView(similarOverlay)
    similarOverlay = buildPosterRowOverlay(heading, titles) { similarFirst = it }
    root.addView(similarOverlay, FrameLayout.LayoutParams(-1, -1))
    if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(meta)
}

internal fun DetailsActivity.addPosterRail(content: LinearLayout, titles: List<Meta>, captionPill: TextView): View? {
    val room = dp(8)
    val rail = HorizontalCardRail(
        screen = this,
        cardGapPx = dp(CARD_GAP),
        paddingStartPx = room,
        paddingTopPx = room,
        paddingEndPx = room,
        paddingBottomPx = room,
        cullLeft = false,
    )
    var firstCard: View? = null
    titles.forEachIndexed { index, title ->
        val (cardPoster, cardFallback) = Images.resolvePosterUrls(
        title.id, title.type, title.poster,
        Settings.showPosterRatings(this), Settings.rpdbKey(this),
    )
    val card = MediaCardView(this, title.name, cardPoster, title.background, fadeIn = false, fallbackPosterUrl = cardFallback).apply {
            dim(true, animate = false)
            setOnFocusChanged { has ->
                dim(!has)
                if (has) {
                    rail.scrollToCard(index)
                    val yearStr = title.year?.take(4)?.let { "  ·  $it" } ?: ""
                    captionPill.text = "${title.name}$yearStr"
                    captionPill.visibility = View.VISIBLE
                }
            }
            setOnClickListener {
                startActivity(Intent(this@addPosterRail, DetailsActivity::class.java)
                    .putExtra("type", title.type).putExtra("id", title.id).putExtra("name", title.name)
                    .putExtra("poster", title.poster).putExtra("background", title.background))
            }
            load()
        }
        if (firstCard == null) firstCard = card
        rail.appendCard(card)
    }
    content.addView(rail.scroller, LinearLayout.LayoutParams(-1, dp(POSTER_H) + 2 * room).apply {
        leftMargin = -room
        rightMargin = -room
        topMargin = -room
        bottomMargin = -room
    })
    return firstCard
}

internal fun DetailsActivity.showSimilar() {
    if (!isSimilarOverlayInit() || similarOpen) return
    similarOpen = true
    hero.visibility = View.INVISIBLE
    similarOverlay.visibility = View.VISIBLE
    similarOverlay.alpha = 0f
    similarOverlay.translationY = dp(20).toFloat()
    similarOverlay.enter().alpha(1f).translationY(0f).start()
    similarFirst?.requestFocus()
}

internal fun DetailsActivity.hideSimilar() {
    similarOpen = false
    similarOverlay.exit().alpha(0f).translationY(dp(20).toFloat()).withEndAction {
        similarOverlay.visibility = View.GONE
        revealHero(HeroControlFocus.PLAY)
    }.start()
}

internal fun DetailsActivity.loadRichCast() {
    background({
        Tmdb.cast(metaId, type)
    }) { result ->
        val enhanced = result.getOrNull().orEmpty()
        if (enhanced.isNotEmpty()) {
            richCast = enhanced
            val focused = currentFocus
            val focusedCastIndex = if (!anyOverlayOpen()) {
                focused?.let { v -> castChips.indexOfFirst { it === v || isInside(v, it) } } ?: -1
            } else -1
            val slot = castStripSlot
            if (slot != null) {
                slot.removeAllViews()
                buildCastChips(richCast)?.let { slot.addView(it) }
            } else if (meta != null) {
                if (anyOverlayOpen()) heroNeedsRefresh = true else showHero(meta)
            }
            if (focusedCastIndex >= 0 && !anyOverlayOpen()) {
                val resolved = resolveHeroFocusTarget(
                    saved = HeroFocusState(HeroControlFocus.CAST, focusedCastIndex),
                    hasTrailer = trailerButton != null,
                    hasStartOver = startOverButton != null,
                    castCount = castChips.size,
                )
                restoreHeroFocus(heroFocusView(resolved))
            }
            if (shouldRefreshInfoOnCastLoad(infoOpen, filmographyOpen)) {
                showInfo(focusCast = currentFocus?.let { v -> infoCastCards.any { it === v || isInside(v, it) } } == true)
            }
        }
    }
}

internal fun DetailsActivity.buildCastChips(allMembers: List<CastMember>): View? {
    castChips.clear()
    val members = heroCastPreview(
        allMembers,
        maxCount = if (allMembers.size <= 4 && allMembers.sumOf { it.name.length } <= 52) 4 else 3
    )
    if (members.isEmpty()) return null
    val container = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        clipChildren = false
        clipToPadding = false
    }

    members.forEachIndexed { index, actor ->
        val chip = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            minimumHeight = dp(28)
            setPadding(dp(4), dp(4), dp(11), dp(4))
            val rest = glassOver(this, 14, shade = FROST_DENSE)
            background = rest

            val avatarSize = dp(20)
            val avatarFrame = FrameLayout(context).apply {
                background = rounded(0x33F3D9B1.toInt(), 10)
                clipToOutline = true
                outlineProvider = object : android.view.ViewOutlineProvider() {
                    override fun getOutline(view: View, outline: android.graphics.Outline) =
                        outline.setRoundRect(0, 0, view.width, view.height, dp(10).toFloat())
                }
            }
            val initialsText = text(actor.initials, 9f, bold = true, color = TUNGSTEN, serif = true).apply {
                gravity = Gravity.CENTER
                includeFontPadding = false
            }
            avatarFrame.addView(initialsText, FrameLayout.LayoutParams(-1, -1, Gravity.CENTER))

            if (!actor.photo.isNullOrBlank()) {
                val photoView = ImageView(this@buildCastChips).apply {
                    scaleType = ImageView.ScaleType.CENTER_CROP
                    visibility = View.GONE
                }
                avatarFrame.addView(photoView, FrameLayout.LayoutParams(-1, -1))
                Images.load(actor.photo, photoView, avatarSize, failed = {
                    photoView.visibility = View.GONE
                    initialsText.visibility = View.VISIBLE
                }) {
                    photoView.visibility = View.VISIBLE
                    initialsText.visibility = View.GONE
                }
            }
            addView(avatarFrame, LinearLayout.LayoutParams(avatarSize, avatarSize).apply { marginEnd = dp(7) })

            val nameView = text(castChipLabel(actor), SMALL, color = TEXT_2).apply {
                includeFontPadding = false
                maxLines = 1
            }
            addView(nameView, wrap())

            setOnFocusChangeListener { v, has ->
                v.background = if (has) glass(14, true) else rest
                v.grow(has, CHIP_GROW).start()
                nameView.setTextColor(if (has) TEXT else TEXT_2)
            }
            setOnClickListener { showFilmography(actor, this) }
        }
        castChips.add(chip)
        container.addView(chip, LinearLayout.LayoutParams(-2, -2).apply {
            if (index > 0) marginStart = dp(8)
        })
    }

    val totalCastCount = (richCast.ifEmpty { allMembers }).size
    val remainingCount = totalCastCount - members.size
    if (remainingCount > 0) {
        val moreChip = text(getString(R.string.cast_more, remainingCount), SMALL, color = TEXT_2).apply {
            gravity = Gravity.CENTER
            setSingleLine()
            includeFontPadding = false
            minHeight = dp(28)
            setPadding(dp(12), dp(4), dp(12), dp(4))
            val rest = glassOver(this, 14, shade = FROST_DENSE)
            background = rest
            isFocusable = true
            setOnFocusChangeListener { v, has ->
                v.background = if (has) glass(14, true) else rest
                setTextColor(if (has) TEXT else TEXT_2)
                v.grow(has, CHIP_GROW).start()
            }
            setOnClickListener { showInfo(focusCast = true) }
        }
        castChips.add(moreChip)
        container.addView(moreChip, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
    }

    val room = dp(4)
    return HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        overScrollMode = View.OVER_SCROLL_NEVER
        clipToPadding = false
        clipChildren = false
        setPadding(room, room, room, room)
        addView(container)
        layoutParams = FrameLayout.LayoutParams(-1, -2).apply {
            leftMargin = -room
            rightMargin = -room
            topMargin = -room
            bottomMargin = -room
        }
    }
}

internal fun DetailsActivity.showFilmography(actor: CastMember, originView: View) {
    if (resolvingStreams != null) return
    lastFocusedActor = originView
    var canceled = false
    resolvingStreams = object : Cancellable { override fun cancel() { canceled = true } }
    loadingStatus.text = getString(R.string.filmography_loading)
    loadingView.visibility = View.VISIBLE
    loadingView.bringToFront()
    background({
        val creditedTitles = runCatching {
            Tmdb.personCredits(actor.tmdbId, actor.name, actor.isDirector)
        }.getOrDefault(emptySet())

        val searches = Stremio.addons(key).map { addon -> runCatching { addon.search(actor.name) } }
        // Every add-on failed: the viewer hears why, not an empty list.
        searches.takeIf { it.isNotEmpty() && it.all { r -> r.isFailure } }?.let { throw it.first().exceptionOrNull()!! }
        val allMetas = searches.flatMap { it.getOrNull().orEmpty() }.distinctBy { it.id }.filter { it.id != metaId }

        val actorLower = actor.name.lowercase().trim()

        allMetas.sortedWith(compareByDescending<Meta> { meta ->
            val metaTitleLower = meta.name.lowercase().trim()
            var score = 0
            if (metaTitleLower in creditedTitles || creditedTitles.any { it.contains(metaTitleLower) || metaTitleLower.contains(it) }) {
                score += 100
            }
            if (actor.isDirector) {
                if (meta.directors.any { it.lowercase().contains(actorLower) || actorLower.contains(it.lowercase()) }) {
                    score += 80
                }
            } else {
                if (meta.cast.any { it.lowercase().contains(actorLower) || actorLower.contains(it.lowercase()) }) {
                    score += 80
                }
            }
            if (score == 0 && metaTitleLower.contains(actorLower)) {
                score -= 50
            }
            score
        }.thenByDescending { it.year ?: "" }).filter { meta ->
            val metaTitleLower = meta.name.lowercase().trim()
            val isCredited = metaTitleLower in creditedTitles || creditedTitles.any { it.contains(metaTitleLower) || metaTitleLower.contains(it) }
                || (if (actor.isDirector) meta.directors.any { it.lowercase().contains(actorLower) } else meta.cast.any { it.lowercase().contains(actorLower) })
            isCredited || allMetas.size <= 4 || !metaTitleLower.contains(actorLower)
        }.take(16)
    }) { result ->
        if (canceled) return@background
        cancelStreamResolution()
        result.exceptionOrNull()?.let { error ->
            val reason = failureOf(error)
            FailureLog.record(FailureLog.Operation.SEARCH, reason)
            choose(actor.name, listOf(getString(R.string.action_ok)),
                failureMessage(R.string.filmography_failed, reason, advice = false)) {
                val fallback = if (infoOpen) infoOverlay else if (isPlayButtonInit()) playButton else null
                (originView.takeIf { it.isAttachedToWindow } ?: fallback)?.requestFocus()
            }
            return@background
        }
        val titles = result.getOrNull().orEmpty()
        if (titles.isEmpty()) {
            choose(actor.name, listOf(getString(R.string.action_ok)),
                getString(R.string.filmography_empty)) {
                val fallback = if (infoOpen) infoOverlay else if (isPlayButtonInit()) playButton else null
                (originView.takeIf { it.isAttachedToWindow } ?: fallback)?.requestFocus()
            }
            return@background
        }
        val heading = if (actor.isDirector) getString(R.string.directed_by, actor.name) else actor.name
        buildFilmographyOverlay(heading, titles)
        openFilmography()
    }
}

internal fun DetailsActivity.buildFilmographyOverlay(heading: String, titles: List<Meta>) {
    if (isFilmographyOverlayInit()) root.removeView(filmographyOverlay)
    filmographyOverlay = buildPosterRowOverlay(heading, titles) { filmographyFirst = it }
    root.addView(filmographyOverlay, FrameLayout.LayoutParams(-1, -1))
}

internal fun DetailsActivity.openFilmography() {
    if (!isFilmographyOverlayInit() || filmographyOpen) return
    filmographyOpen = true
    if (infoOpen) {
        infoOverlay.visibility = View.INVISIBLE
    } else {
        hero.visibility = View.INVISIBLE
    }
    filmographyOverlay.visibility = View.VISIBLE
    filmographyOverlay.alpha = 0f
    filmographyOverlay.translationY = dp(20).toFloat()
    filmographyOverlay.enter().alpha(1f).translationY(0f).start()
    filmographyFirst?.requestFocus()
}

internal fun DetailsActivity.focusFilmographyReturnTarget(actorAttached: Boolean) {
    val target = when (resolveFilmographyReturnTarget(actorAttached, infoOpen)) {
        FilmographyReturnTarget.LAST_FOCUSED_ACTOR -> lastFocusedActor
        FilmographyReturnTarget.INFO_OVERLAY -> infoOverlay
        FilmographyReturnTarget.PLAY_BUTTON -> if (isPlayButtonInit()) playButton else null
    }
    target?.requestFocus()
}

internal fun DetailsActivity.hideFilmography() {
    if (!filmographyOpen) return
    filmographyOpen = false
    filmographyOverlay.exit().alpha(0f).translationY(dp(20).toFloat()).withEndAction {
        filmographyOverlay.visibility = View.GONE
        if (infoOpen) {
            infoOverlay.visibility = View.VISIBLE
            focusFilmographyReturnTarget(lastFocusedActor?.isAttachedToWindow == true)
        } else if (shouldShowHero(overlays())) {
            hero.visibility = View.VISIBLE
            val actorAttached = lastFocusedActor?.isAttachedToWindow == true
            val castIndex = if (actorAttached) castChips.indexOf(lastFocusedActor) else -1
            val heroFocus = resolveFilmographyHeroFocus(actorAttached, castIndex)
            if (!refreshHeroIfNeeded(heroFocus.control, heroFocus.castIndex)) {
                focusFilmographyReturnTarget(actorAttached)
            }
        }
    }.start()
}

