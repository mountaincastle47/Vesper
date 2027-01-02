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



internal fun DetailsActivity.buildGuide(videos: List<Video>) {
    if (isGuideInit()) root.removeView(guide)
    guideOpen = false
    val x = dp(PAD)
    val top = dp(128)
    val width = resources.displayMetrics.widthPixels - x * 2
    val height = resources.displayMetrics.heightPixels - top - dp(27)
    val largeText = resources.configuration.fontScale > 1.15f
    guide = FrameLayout(this).apply { visibility = View.GONE }
    guide.addView(View(this).apply {
        background = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
            intArrayOf(0xD90E0C0A.toInt(), 0x800E0C0A.toInt(), 0x000E0C0A))
    }, FrameLayout.LayoutParams(-1, dp(136), Gravity.TOP))
    val smallLogo = ImageView(this).apply { scaleType = ImageView.ScaleType.FIT_START }
    guide.addView(smallLogo, FrameLayout.LayoutParams(dp(150), dp(42)).apply {
        leftMargin = x; topMargin = dp(27)
    })
    val fallback = text(meta?.name ?: name, SERIF_TITLE, serif = true).onArt().apply {
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END; visibility = View.GONE
    }
    guide.addView(fallback, FrameLayout.LayoutParams(dp(250), -2).apply {
        leftMargin = x; topMargin = dp(28)
    })
    Images.load(meta?.logo ?: Images.logoFor(metaId), smallLogo, dp(300), urgent = true, failed = {
        smallLogo.visibility = View.GONE; fallback.visibility = View.VISIBLE
    })

    seasonStrip = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
    // Room around the chips for the focused one to grow into: flush with the strip, its left edge was cut flat.
    val room = dp(8)
    guide.addView(HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false
        setPadding(room, room, room, room)
        clipToPadding = false
        addView(seasonStrip)
    }, FrameLayout.LayoutParams(width + 2 * room, dp(32) + 2 * room).apply { leftMargin = x - room; topMargin = dp(88) - room })

    val pane = glassPane()
    val listWidth = minOf(dp(380), (width * 0.44f).toInt().coerceAtLeast(dp(180)))
    guideRows = column(Gravity.START)
    pane.addView(ScrollView(this).apply {
        isVerticalScrollBarEnabled = false
        // The row past the panel's foot fades out instead of running into the edge.
        isVerticalFadingEdgeEnabled = true
        setFadingEdgeLength(dp(40))
        addView(guideRows)
    }, FrameLayout.LayoutParams(listWidth, (height - dp(28)).coerceAtLeast(dp(100))).apply {
        leftMargin = dp(14); topMargin = dp(14)
    })
    val previewX = listWidth + dp(30)
    val previewWidth = (width - previewX - dp(14)).coerceAtLeast(dp(140))
    previewImage = ImageView(this).apply {
        scaleType = ImageView.ScaleType.CENTER_CROP
        background = rounded(BASE, 8)
        clipToOutline = true
    }
    pane.addView(previewImage, FrameLayout.LayoutParams(previewWidth, dp(200)).apply {
        leftMargin = previewX; topMargin = dp(14)
    })
    previewProgress = FrameLayout(this)
    pane.addView(previewProgress, FrameLayout.LayoutParams(previewWidth - dp(20), dp(3)).apply {
        leftMargin = previewX + dp(10); topMargin = dp(203)
    })
    previewTitle = text("", 22f, serif = true).onArt().apply {
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }
    pane.addView(previewTitle, FrameLayout.LayoutParams(previewWidth, -2).apply {
        leftMargin = previewX; topMargin = dp(225)
    })
    previewFacts = text("", SMALL, color = TEXT_2).onArt().apply {
        maxLines = 1; ellipsize = TextUtils.TruncateAt.END
    }
    pane.addView(previewFacts, FrameLayout.LayoutParams(previewWidth, -2).apply {
        leftMargin = previewX; topMargin = dp(if (largeText) 259 else 254)
    })
    previewAbout = text("", SMALL, color = TEXT).onArt().apply {
        maxLines = if (largeText) 3 else 5
        ellipsize = TextUtils.TruncateAt.END
    }
    pane.addView(previewAbout, FrameLayout.LayoutParams(previewWidth, -2).apply {
        leftMargin = previewX; topMargin = dp(if (largeText) 287 else 278)
    })
    guide.addView(pane, FrameLayout.LayoutParams(width, height).apply {
        leftMargin = x; topMargin = top
    })
    root.addView(guide, FrameLayout.LayoutParams(-1, -1))
    selectedSeason = playTarget(meta)?.second?.season ?: videos.first().season
    fillGuide()
}

internal fun DetailsActivity.fillGuide() {
    val videos = meta?.videos.orEmpty()
    val seasons = videos.map { it.season }.distinct()
    seasonStrip.removeAllViews()
    seasonButtons = seasons.associateWith { season ->
        chip(if (season == selectedSeason) seasonName(season)
            else if (season == 0) getString(R.string.season_specials) else season.toString(), season == selectedSeason).apply {
            setOnClickListener {
                selectedSeason = season
                fillGuide()
                seasonButtons[season]?.requestFocus()
            }
            setOnLongClickListener {
                seasonMenu(season)
                true
            }
            seasonStrip.addView(this, LinearLayout.LayoutParams(-2, dp(24)).apply {
                if (seasonStrip.childCount > 0) marginStart = dp(8)
            })
        }
    }
    guideRows.removeAllViews()
    val watched = Library.watched(item, videos)
    val currentId = playTarget(meta)?.first
    episodeRows = videos.filter { it.season == selectedSeason }.map { video ->
        val row = FrameLayout(this).apply { tag = video.id }
        val number = text("%02d".format(video.episode), BODY, color = TEXT_3)
        row.addView(number, FrameLayout.LayoutParams(dp(32), -2, Gravity.CENTER_VERTICAL).apply {
            leftMargin = dp(12)
        })
        val resumeAt = item?.let { Library.resumeAt(it, video.id) } ?: 0L
        val duration = item?.optJSONObject("state")?.takeIf { it.text("video_id") == video.id }
            ?.optLong("duration") ?: 0L
        val aired = isEpisodeAired(video.released)
        val status = when {
            !aired -> airDay(video.released)?.let { getString(R.string.airs_on, it) }.orEmpty()
            video.id in watched -> "✓"
            else -> timeLeft(duration, resumeAt) ?: meta?.runtime.orEmpty()
        }
        val titleColor = when {
            !aired -> TEXT_3
            video.id in watched -> TEXT_2
            else -> TEXT
        }
        row.addView(text(video.title.ifBlank { getString(R.string.episode_number, video.episode) }, BODY,
            color = titleColor).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }, FrameLayout.LayoutParams(dp(225), -2, Gravity.CENTER_VERTICAL).apply { leftMargin = dp(46) })
        if (status.isNotEmpty()) row.addView(text(status, SMALL,
            color = if (!aired) TEXT_3 else if (video.id in watched) TUNGSTEN else TEXT_2).apply { gravity = Gravity.END },
            FrameLayout.LayoutParams(dp(98), -2, Gravity.CENTER_VERTICAL or Gravity.END).apply {
                rightMargin = dp(12)
            })
        row.rowFocus(9) { focused -> if (focused) updatePreview(video) }
        if (aired) {
            row.setOnClickListener {
                val next = videos.getOrNull(videos.indexOf(video) + 1)?.id
                openSources(video.id, startOver = false, next = next, label = "S${video.season} E${video.episode}")
            }
            row.setOnLongClickListener {
                episodeMenu(video)
                true
            }
        }
        guideRows.addView(row, LinearLayout.LayoutParams(-1, dp(45)))
        row
    }
    videos.firstOrNull { it.id == currentId && it.season == selectedSeason }?.let(::updatePreview)
        ?: videos.firstOrNull { it.season == selectedSeason }?.let(::updatePreview)
}

internal fun DetailsActivity.updatePreview(video: Video) {
    val blur = Settings.blurThumbnails(this) && video.id !in Library.watched(item, meta?.videos.orEmpty())
    Images.load(video.thumbnail, previewImage, dp(870), orElse = meta?.background, look = if (blur) Images.blurred else null)
    previewTitle.text = video.title.ifBlank { getString(R.string.episode_number, video.episode) }
    previewFacts.text = listOfNotNull("S${video.season} E${video.episode}", meta?.runtime,
        episodeDate(video.released)).joinToString(DOT)
    previewAbout.text = video.overview.orEmpty()
    previewAbout.visibility = if (video.overview.isNullOrBlank()) View.GONE else View.VISIBLE
    previewProgress.removeAllViews()
    val state = item?.optJSONObject("state")?.takeIf { it.text("video_id") == video.id }
    val resumeAt = item?.let { Library.resumeAt(it, video.id) } ?: 0L
    val duration = state?.optLong("duration") ?: 0L
    if (resumeAt > 0 && duration > resumeAt) {
        previewProgress.addView(progressBar(resumeAt.toFloat() / duration),
            FrameLayout.LayoutParams(-1, -1))
    }
}

internal fun DetailsActivity.showGuide() {
    if (!isGuideInit() || guideOpen) return
    guideOpen = true
    hero.visibility = View.INVISIBLE
    guide.visibility = View.VISIBLE
    guide.alpha = 0f
    guide.translationY = dp(28).toFloat()
    guide.enter().alpha(1f).translationY(0f).start()
    // The film steps back behind the guide, so the chips and panel read over a bright backdrop.
    heroArt.animate().alpha(DetailsActivity.GUIDE_ART).setDuration(ENTER_MS).withEndAction { refrost() }.start()
    leftShade(false) // the episode list sits on glass: the art can run to the left edge as it does on the right
    val currentId = playTarget(meta)?.first
    (episodeRows.firstOrNull { it.tag == currentId } ?: episodeRows.firstOrNull())?.requestFocus()
}

internal fun DetailsActivity.hideGuide() {
    guideOpen = false
    heroArt.enter().alpha(1f).withEndAction { refrost() }.start()
    leftShade(true)
    guide.exit().alpha(0f).translationY(dp(24).toFloat()).withEndAction {
        guide.visibility = View.GONE
        revealHero(HeroControlFocus.PLAY)
    }.start()
}

internal fun DetailsActivity.editLibrary(change: (JSONObject) -> Unit, title: Int = R.string.library_edit_failed,
                        previous: Failure? = null, listDates: SharedPreferences? = null, done: () -> Unit) {
    if (savingEdit) return
    savingEdit = true
    val entry = Library.newItem(libraryId, type, meta?.name ?: name, meta?.poster ?: poster)
    background({
        Stremio.editLibrary(key, libraryId, entry, listDates, change)
    }) { result ->
        savingEdit = false
        if (isFinishing) return@background
        result.onSuccess {
            previous?.let { FailureLog.record(FailureLog.Operation.LIBRARY_EDIT, it, recovered = true) }
            itemChangedHere = true
            item = it
            done()
        }.onFailure {
            val failure = failureOf(it)
            FailureLog.record(FailureLog.Operation.LIBRARY_EDIT, failure)
            choose(getString(title), listOf(getString(R.string.action_try_again), getString(R.string.action_cancel)),
                getString(failure.message)) { choice -> if (choice == 0) editLibrary(change, title, failure, listDates, done) }
        }
    }
}

internal fun DetailsActivity.refreshAfterEdit(focusEpisodeId: String? = null, focusSeason: Int? = null) {
    fillGuide()
    if (anyOverlayOpen()) heroNeedsRefresh = true else meta?.let(::showHero)
    if (focusEpisodeId != null) {
        val target = (0 until guideRows.childCount).map { guideRows.getChildAt(it) }
            .firstOrNull { it.tag == focusEpisodeId }
        target?.requestFocus()
        meta?.videos?.firstOrNull { it.id == focusEpisodeId }?.let(::updatePreview)
    } else if (focusSeason != null) {
        seasonButtons[focusSeason]?.requestFocus()
    }
}

internal fun DetailsActivity.episodeMenu(video: Video) {
    val videos = meta?.videos.orEmpty()
    val watched = Library.watched(item, videos)
    val isWatched = video.id in watched
    val prior = Library.priorEpisodes(videos, video)

    val options = mutableListOf(R.string.action_choose_source, if (isWatched) R.string.action_mark_unwatched else R.string.action_mark_watched)
    if (prior.isNotEmpty()) {
        options.add(R.string.action_mark_previous_watched)
    }

    val epNumber = if (video.season > 0) "S${video.season} E${video.episode}" else "E${video.episode}"
    val title = video.title.ifBlank { epNumber }
    val message = if (video.title.isNotBlank()) epNumber else null

    choose(title, options.map(::getString), message = message) { selected ->
        when (options[selected]) {
            R.string.action_choose_source -> {
                val next = videos.getOrNull(videos.indexOf(video) + 1)?.id
                openSources(video.id, startOver = false, next = next,
                    label = "S${video.season} E${video.episode}", pick = true)
            }
            R.string.action_mark_watched -> markEpisodeWatched(video, true)
            R.string.action_mark_unwatched -> markEpisodeWatched(video, false)
            R.string.action_mark_previous_watched -> markPreviousEpisodesWatched(video, prior)
        }
    }
}

internal fun DetailsActivity.markEpisodeWatched(video: Video, watched: Boolean) {
    val videos = meta?.videos.orEmpty()
    editLibrary({ entry ->
        val s = entry.state
        if (watched) {
            Library.markWatched(entry, videos, video.id)
            s.put("timesWatched", maxOf(1, s.optInt("timesWatched")))
            val nextEp = Library.nextEpisode(videos, video)
            if (nextEp != null) {
                s.put("video_id", nextEp.id)
                s.put("timeOffset", 0L)
                s.put("flaggedWatched", 0)
            } else {
                s.put("video_id", video.id)
                s.put("timeOffset", 0L)
                s.put("flaggedWatched", 1)
            }
        } else {
            Library.markUnwatched(entry, videos, video.id)
            s.put("video_id", video.id)
            s.put("timeOffset", 0L)
            s.put("flaggedWatched", 0)
        }
        entry.put("_mtime", Library.now())
    }) { refreshAfterEdit(focusEpisodeId = video.id) }
}

internal fun DetailsActivity.markPreviousEpisodesWatched(video: Video, prior: List<Video>) {
    val videos = meta?.videos.orEmpty()
    editLibrary({ entry ->
        val s = entry.state
        Library.markEpisodesWatched(entry, videos, prior.map { it.id })
        s.put("timesWatched", maxOf(1, s.optInt("timesWatched")))
        s.put("video_id", video.id)
        s.put("timeOffset", 0L)
        s.put("flaggedWatched", 0)
        entry.put("_mtime", Library.now())
    }) { refreshAfterEdit(focusEpisodeId = video.id) }
}

internal fun DetailsActivity.seasonMenu(season: Int) {
    val videos = meta?.videos.orEmpty()
    val seasonVideos = videos.filter { it.season == season }
    if (seasonVideos.isEmpty()) return
    val watched = Library.watched(item, videos)
    val allWatched = seasonVideos.all { it.id in watched }
    val title = seasonName(season)
    val option = getString(if (allWatched) R.string.mark_season_unwatched else R.string.mark_season_watched, title)
    choose(title, listOf(option)) { selected ->
        if (selected == 0) {
            markSeasonWatched(season, !allWatched)
        }
    }
}

internal fun DetailsActivity.markSeasonWatched(season: Int, watched: Boolean) {
    val videos = meta?.videos.orEmpty()
    val seasonVideos = videos.filter { it.season == season }
    val seasonIds = seasonVideos.map { it.id }.toSet()
    editLibrary({ entry ->
        val s = entry.state

        if (watched) {
            Library.markEpisodesWatched(entry, videos, seasonIds)
            s.put("timesWatched", maxOf(1, s.optInt("timesWatched")))
            val nextEp = Library.nextEpisodeAfterSeason(videos, season)
            if (nextEp != null) {
                s.put("video_id", nextEp.id)
                s.put("timeOffset", 0L)
                s.put("flaggedWatched", 0)
            } else {
                seasonVideos.lastOrNull()?.let { s.put("video_id", it.id) }
                s.put("timeOffset", 0L)
                s.put("flaggedWatched", 1)
            }
        } else {
            Library.unmarkEpisodesWatched(entry, videos, seasonIds)
            seasonVideos.firstOrNull()?.let { firstEp ->
                s.put("video_id", firstEp.id)
                s.put("timeOffset", 0L)
                s.put("flaggedWatched", 0)
            }
        }
        entry.put("_mtime", Library.now())
    }) { refreshAfterEdit(focusSeason = season) }
}
