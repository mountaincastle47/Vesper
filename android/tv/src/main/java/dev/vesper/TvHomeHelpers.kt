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


internal fun synopsisAtSentence(text: String, limit: Int): String {
    if (limit >= text.length) return text
    // A sentence ends at . ! or ? before a space, but not after "Sgt.", "Dr.", "U.S." and the like.
    val end = (limit - 1 downTo 0).firstOrNull { i ->
        text[i] in ".!?" && text.getOrNull(i + 1) == ' ' && !(text[i] == '.' && text.substring(text.lastIndexOf(' ', i) + 1, i)
            .let { word -> '.' in word || word.length <= 3 && word.firstOrNull()?.isUpperCase() == true })
    }
    if (end != null) return text.substring(0, end + 1)
    val clipped = text.take(limit).trimEnd()
    val whole = if (text.getOrNull(limit - 1)?.isLetterOrDigit() == true && text.getOrNull(limit)?.isLetterOrDigit() == true)
        clipped.substringBeforeLast(' ', clipped) else clipped
    return whole.trimEnd(' ', ',', ';', ':', '-', '.', '!', '?') + "…"
}

/** [s] up to [max] letters, cut at a whole word with "…". */
internal fun cap(s: String, max: Int): String {
    val clean = s.trim()
    if (clean.length <= max) return clean
    val cut = clean.take(max).substringBeforeLast(' ', "").trimEnd(' ', ',', ';', ':', '-', '&')
    return (if (cut.isNotEmpty()) cut else clean.take(max).trimEnd()) + "…"
}

/**
 * "Because you watched Crayon Shin-chan: Pursuit" → "More like Crayon Shin-chan". The title is whole: the row heading
 * ends it with "…" only when it is wider than the hero.
 */
internal fun homeRowName(name: String): String {
    val prefix = "Because you watched "
    if (!name.startsWith(prefix, ignoreCase = true)) return cap(name, 36)
    val title = name.substring(prefix.length).substringBefore(":").substringBefore(" (").substringBefore(" - ")
    return "More like ${title.trim()}"
}

internal fun seasons(count: Int) = if (count == 1) "1 season" else "$count seasons"

internal fun genreLabel(name: String) = when {
    name.trim().equals("Science Fiction", true) || name.trim().equals("Sci-Fi", true) -> "Sci-Fi"
    else -> name.trim()
}

internal fun genreOption(options: List<String>, label: String) =
    options.firstOrNull { genreLabel(it).equals(label, true) }

internal fun catalogGenres(names: List<String>): List<String> {
    val preferred = listOf("Drama", "Comedy", "Crime", "Sci-Fi", "Anime", "Documentary")
    return names.filterNot { it.equals("All", true) }.distinctBy { it.lowercase() }
        .sortedWith(compareBy<String> { name ->
            preferred.indexOfFirst { it.equals(name, true) }.let { if (it < 0) preferred.size else it }
        }.thenBy { it })
}

internal fun settledGenres(names: List<String>, results: Map<String, Boolean>): List<String>? =
    if (names.any { it !in results }) null else names.filter { results[it] == true }

/**
 * A row's short name: personal picks are "For you", charts "Popular", and a long themed name ("Short & Sweet
 * Adventure") keeps only the [genres] it names, so it can merge with that genre's row.
 */
internal fun shortRowName(name: String, genres: Collection<String> = emptyList()): String {
    val n = name.replace("Science Fiction", "Sci-Fi", ignoreCase = true).trim()
    return when {
        n.contains(" in India", true) && n.contains("recommend", true) -> n // a region's picks, not the viewer's
        n.contains("pick", true) || n.contains("recommend", true) -> "For you"
        n.contains("popular", true) || n.contains("trending", true) -> "Popular"
        n.length <= 18 -> n
        else -> genres.map(::genreLabel).distinct().filter { n.contains(it, true) }.take(2).joinToString(" & ").ifEmpty { cap(n, 28) }
    }
}

internal fun isAddonMessage(name: String) = name.contains("Authentication Required", ignoreCase = true)

internal data class CardVisibilityWindow(
    val loadStart: Int,
    val loadEnd: Int,
    val farLeftEnd: Int,
    val farRightStart: Int,
    val visibleFirst: Int = loadStart,
    val visibleLast: Int = loadEnd,
)

/**
 * The order to ask for a row's pictures: the cards just off the screen first, then the visible ones from the right.
 * Images' pool runs the newest request first, so the first card on the screen loads first.
 */
internal fun cardLoadOrder(w: CardVisibilityWindow): List<Int> =
    (w.loadStart until w.loadEnd).filter { it < w.visibleFirst || it >= w.visibleLast } +
        (w.visibleLast - 1 downTo w.visibleFirst)

internal fun cardLoadWindow(scrollX: Int, viewWidth: Int, step: Int, total: Int): CardVisibilityWindow {
    if (step <= 0 || total <= 0) return CardVisibilityWindow(0, 0, 0, total)
    val visibleFirst = (scrollX / step).coerceAtLeast(0)
    val visibleLast = ((scrollX + viewWidth + step - 1) / step).coerceAtMost(total)
    val loadStart = (visibleFirst - 4).coerceAtLeast(0)
    val loadEnd = (visibleLast + 6).coerceAtMost(total)
    val farLeftEnd = (visibleFirst - 12).coerceAtLeast(0)
    val farRightStart = (visibleLast + 12).coerceAtMost(total)
    return CardVisibilityWindow(loadStart, loadEnd, farLeftEnd, farRightStart, visibleFirst.coerceAtMost(visibleLast), visibleLast)
}

// Cards a row starts with: past the screen's width (1,280 dp at most on a TV), so the first press already slides the
// row. 9 posters (1,000 dp with the margins) barely passed 960 dp, so the remote walked across a still row and the row
// jumped when the next page came. Wide cards pass it at 9 already.
internal const val ROW_START_CARDS = 14
internal const val WIDE_ROW_START_CARDS = 9

internal fun initialRowCards(wide: Boolean): Int = if (wide) WIDE_ROW_START_CARDS else ROW_START_CARDS

// shouldSkipRepeat and rowGlideDuration live in android/core Cards.kt

internal fun artDelay(held: Boolean, cached: Boolean, ready: Boolean): Long =
    if (ready) 0L else if (held) 280L else if (cached) 0L else 120L

internal fun libraryPosterWidth(width: Int, height: Int, gap: Int, topRoom: Int, peek: Int): Int =
    minOf((width - gap * 5) / 6, (height - topRoom * 2 - gap * 2 - peek) / 3).coerceAtLeast(1)

internal fun gridScrollTarget(scrollY: Int, viewportHeight: Int, rowTop: Int, rowHeight: Int): Int = when {
    rowTop < scrollY -> rowTop
    rowTop + rowHeight > scrollY + viewportHeight -> rowTop
    else -> scrollY
}.coerceAtLeast(0)

internal fun nextCatalogSection(total: Int, loaded: Int) = minOf(total, loaded + 4)

/**
 * The card Up or Down lands on in the next row: in My List's grid, the same column; in a row of titles, the card that
 * row had last (the first, if new). Each catalog is its own list, so the place in one says nothing about another.
 */
internal fun landingCard(from: Int, nextSelected: Int, nextSize: Int, grid: Boolean) =
    if (grid) minOf(from, nextSize - 1) else nextSelected

/** Keep the same filter when a service list appears or disappears; otherwise use the active media type. */
internal fun discoverChipIndex(keys: List<String>, remembered: String?, type: String): Int? =
    keys.indexOf(remembered).takeIf { it >= 0 } ?: keys.indexOf(type).takeIf { it >= 0 } ?: keys.indices.firstOrNull()

/** A horizontal strip only mirrors D-pad edges when the manifest enables RTL layout support. */
internal fun isStripRtl(supportsRtl: Boolean, configLayoutDirection: Int): Boolean =
    supportsRtl && configLayoutDirection == View.LAYOUT_DIRECTION_RTL

private val TV_WORD_REGEX = Regex("\\btv\\b", RegexOption.IGNORE_CASE)
private val KO_MEDIA_TYPE_REGEX = Regex("영화|시리즈|드라마|애니")
private val GENERIC_CATALOG_NAMES = setOf(
    "popular", "new", "featured", "top", "trending", "for you", "top picks", "recommended"
)

internal fun isGenericCatalogRowName(name: String): Boolean =
    name.trim().lowercase() in GENERIC_CATALOG_NAMES

internal fun homeSectionTitle(title: String, isMovie: Boolean): String {
    val trimmed = title.trim()
    if (trimmed.contains("movie", true) || trimmed.contains("film", true) ||
        trimmed.contains("show", true) || trimmed.contains("series", true) ||
        trimmed.contains("anime", true) || TV_WORD_REGEX.containsMatchIn(trimmed) ||
        KO_MEDIA_TYPE_REGEX.containsMatchIn(trimmed)) return trimmed
    val kind = if (isMovie) "Movies" else "Shows"
    val singular = if (isMovie) "Movie" else "Show"
    if (trimmed.isEmpty()) return kind
    return when {
        trimmed.equals("For you", true) -> if (isMovie) "Movies for you" else "Shows for you"
        trimmed.equals("Top Picks for You", true) -> "Top $singular Picks"
        trimmed.equals("Recommended for You", true) -> "Recommended $kind"
        trimmed.contains(" in ", true) -> trimmed.replace(" in ", " $kind in ", ignoreCase = true)
        trimmed.contains(" on ", true) -> trimmed.replace(" on ", " $kind on ", ignoreCase = true)
        trimmed.endsWith(" Now", true) -> trimmed.removeSuffix(" Now") + " $kind"
        else -> "$trimmed $kind"
    }
}

internal fun qualifyCatalogRowTitle(rawName: String, type: String): String {
    val cleaned = rawName.trim()
    if (cleaned.startsWith("More like ", ignoreCase = true)) return cleaned
    return when (type.trim().lowercase()) {
        "movie" -> homeSectionTitle(cleaned, isMovie = true)
        "series" -> homeSectionTitle(cleaned, isMovie = false)
        else -> if (cleaned.isNotEmpty()) cleaned else type.trim().replaceFirstChar { it.uppercase() }
    }
}

internal fun catalogAnswerKey(page: String, title: String, genre: String?, sources: List<String>) =
    (listOf(page, title, genre.orEmpty()) + sources).joinToString("\u0000")

/**
 * Catalog and title types that are live: TV channels, sport and events. Other types (anime, YouTube's video channels,
 * podcasts) get a page each ([extraPageTypes]).
 */
internal fun isLiveType(type: String) = type.lowercase() in setOf("tv", "live", "sport", "sports", "event", "events")

/**
 * A channel logo's colour, for the wash behind it when the channel has no art: the average of its colourful opaque
 * pixels, dimmed so white words still read over it. Null for a logo with no colour to speak of (white, black, grey).
 */
internal fun logoTint(pixels: IntArray): Int? {
    val opaque = pixels.filter { it ushr 24 >= 128 }
    val colourful = opaque.filter { p ->
        val r = p ushr 16 and 255; val g = p ushr 8 and 255; val b = p and 255
        val max = maxOf(r, g, b); val min = minOf(r, g, b)
        max >= 40 && (max - min) >= 0.35f * max
    }
    if (colourful.isEmpty() || colourful.size * 20 < opaque.size) return null
    val r = colourful.sumOf { it ushr 16 and 255 } / colourful.size
    val g = colourful.sumOf { it ushr 8 and 255 } / colourful.size
    val b = colourful.sumOf { it and 255 } / colourful.size
    val scale = 120f / maxOf(r, g, b, 1)
    return (0xFF shl 24) or ((r * scale).toInt().coerceAtMost(255) shl 16) or
        ((g * scale).toInt().coerceAtMost(255) shl 8) or (b * scale).toInt().coerceAtMost(255)
}

// Home for the profile in use, built to feel like a cinema rather than a catalogue. The whole screen is one title's
// art: sharp where nothing sits on it, with light shading behind text and cards.
//  - Browse (every page, Home opening on Continue Watching): one row of wide 16:9 art cards along the bottom, the
//    focused title's logo, facts and description top left. Down and up slide whole rows in.
//  - Cinema (the screensaver): after IDLE without a key, one Continue Watching title fills the screen with its logo,
//    where you are and Resume, moving on to the next every ADVANCE. OK resumes; any other key returns to where you were.
//    The TV's own screensaver takes over later (10 min on the test TV), so nothing stays still for hours.
