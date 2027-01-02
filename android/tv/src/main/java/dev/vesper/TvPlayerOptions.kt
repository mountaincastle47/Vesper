@file:androidx.annotation.OptIn(androidx.media3.common.util.UnstableApi::class)
package dev.vesper

import dev.vesper.PlayerActivity.Companion.SOURCES_REQUEST
import dev.vesper.PlayerActivity.Companion.TICK
import dev.vesper.PlayerActivity.Companion.RESUME_SLACK
import dev.vesper.PlayerActivity.Companion.SKIP
import dev.vesper.PlayerActivity.Companion.SEEK_SETTLE
import dev.vesper.PlayerActivity.Companion.SKIP_SHOWN
import dev.vesper.PlayerActivity.Companion.UP_NEXT_SHOWN
import dev.vesper.PlayerActivity.Companion.HIDE
import dev.vesper.PlayerActivity.Companion.START_WAIT
import dev.vesper.PlayerActivity.Companion.ADDON_SUB
import dev.vesper.PlayerActivity.Companion.SUB_WAIT
import dev.vesper.PlayerActivity.Companion.RETRIES
import dev.vesper.PlayerActivity.Companion.RETRY_WAIT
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



import dev.vesper.tv.R

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.os.Bundle
import android.view.Display
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewGroup
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.text.TextUtils
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.TextView
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.util.Util
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.datasource.HttpDataSource
import android.os.Looper
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.Renderer
import androidx.media3.exoplayer.RendererCapabilities
import androidx.media3.exoplayer.text.TextOutput
import androidx.media3.exoplayer.text.TextRenderer
import androidx.media3.exoplayer.ExoPlaybackException
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.common.Format
import androidx.media3.common.MimeTypes
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.extractor.ExtractorsFactory
import androidx.media3.extractor.mp3.Mp3Extractor
import androidx.media3.extractor.text.DefaultSubtitleParserFactory
import androidx.media3.extractor.text.SubtitleExtractor
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.PlayerView
import androidx.media3.ui.SubtitleView
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.text.SimpleDateFormat
import java.util.Date
import kotlin.math.abs
import kotlin.math.roundToInt


internal fun PlayerActivity.openOptions() {
    hideControls(force = true)
    controls.visibility = View.GONE
    options.removeAllViews()

    val sheet = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(dp(22), dp(20), dp(22), dp(22))
        clipToPadding = true
        clipChildren = true
        background = videoGlass(14)
    }
    val sheetWidth = minOf(dp(460), (resources.displayMetrics.widthPixels * 0.48f).toInt())
    options.addView(sheet, FrameLayout.LayoutParams(sheetWidth, resources.displayMetrics.heightPixels - dp(54)).apply {
        leftMargin = dp(27); topMargin = dp(27)
    })

    sheet.addView(text(R.string.player_audio_subtitles, SERIF_TITLE, serif = true), wrap())
    sheet.addView(text(listOfNotNull(pauseTitle.text.toString().takeIf { it.isNotBlank() },
        subtitle.text.toString().takeIf { it.isNotBlank() }).joinToString(DOT),
        SMALL, color = TEXT_2).apply { maxLines = 1; ellipsize = TextUtils.TruncateAt.END }, wrap().apply { topMargin = dp(4) })

    val tabsRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(3), dp(3), dp(3), dp(3))
        background = glass(18)
    }
    sheet.addView(tabsRow, LinearLayout.LayoutParams(-1, dp(36)).apply {
        topMargin = dp(14); bottomMargin = dp(12)
    })

    val tabPills = mutableListOf<TextView>()
    val tabNames = listOf(R.string.tab_subtitles, R.string.tab_audio, R.string.tab_sync_style).map(::getString)
    var currentTab = 0

    val panelsContainer = FrameLayout(this).apply {
        clipChildren = true
        clipToPadding = true
        setPadding(0, 0, 0, dp(48))
    }
    val contentScroll = object : ScrollView(this) {
        override fun computeScrollDeltaToGetChildRectOnScreen(rect: Rect): Int {
            if (childCount == 0) return 0
            val screenTop = scrollY
            val screenBottom = screenTop + height
            val margin = dp(44)
            return when {
                rect.top < screenTop + margin -> rect.top - (screenTop + margin)
                rect.bottom > screenBottom - margin -> rect.bottom - (screenBottom - margin)
                else -> 0
            }
        }
    }.apply {
        isVerticalScrollBarEnabled = false
        clipToPadding = true
        clipChildren = true
        isFillViewport = true
        isSmoothScrollingEnabled = true
        addView(panelsContainer, FrameLayout.LayoutParams(-1, -2))
    }
    sheet.addView(contentScroll, LinearLayout.LayoutParams(-1, 0, 1f))

    val subtitlesPanel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = true
        clipToPadding = true
    }
    val audioPanel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = true
        clipToPadding = true
    }
    val syncPanel = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        clipChildren = true
        clipToPadding = true
    }

    fun styleTabPill(index: Int) {
        val pill = tabPills[index]
        val isSelected = index == currentTab
        val isFocused = pill.isFocused
        pill.background = when {
            isFocused -> GradientDrawable().apply {
                setColor(ROW_FOCUSED)
                cornerRadius = dp(13).toFloat()
                setStroke(dp(1), TUNGSTEN_RIM)
            }
            isSelected -> GradientDrawable().apply {
                setColor(0x3DF3D9B1.toInt())
                cornerRadius = dp(13).toFloat()
            }
            else -> GradientDrawable().apply {
                setColor(Color.TRANSPARENT)
                cornerRadius = dp(13).toFloat()
            }
        }
        pill.setTextColor(when {
            isFocused -> TEXT
            isSelected -> TUNGSTEN
            else -> TEXT_2
        })
    }

    fun switchTab(newTab: Int) {
        if (currentTab == newTab) return
        currentTab = newTab
        tabPills.indices.forEach { styleTabPill(it) }
        subtitlesPanel.visibility = if (currentTab == 0) View.VISIBLE else View.GONE
        audioPanel.visibility = if (currentTab == 1) View.VISIBLE else View.GONE
        syncPanel.visibility = if (currentTab == 2) View.VISIBLE else View.GONE
        contentScroll.scrollTo(0, 0)
    }

    tabNames.forEachIndexed { i, title ->
        val pill = text(title, SMALL, bold = true).apply {
            id = View.generateViewId()
            isFocusable = true
            gravity = Gravity.CENTER
            setPadding(dp(12), dp(4), dp(12), dp(4))
            setOnFocusChangeListener { v, hasFocus ->
                if (hasFocus) {
                    switchTab(i)
                    contentScroll.scrollTo(0, 0)
                }
                styleTabPill(i)
            }
            setOnClickListener {
                switchTab(i)
            }
        }
        tabPills.add(pill)
        tabsRow.addView(pill, LinearLayout.LayoutParams(0, -1, 1f))
    }

    tabPills[0].nextFocusRightId = tabPills[1].id
    tabPills[0].nextFocusLeftId = tabPills[0].id
    tabPills[1].nextFocusLeftId = tabPills[0].id
    tabPills[1].nextFocusRightId = tabPills[2].id
    tabPills[2].nextFocusLeftId = tabPills[1].id
    tabPills[2].nextFocusRightId = tabPills[2].id

    tabPills.forEachIndexed { index, pill ->
        pill.setOnKeyListener { _, keyCode, event ->
            if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_DOWN) {
                val activePanel = when (index) {
                    0 -> subtitlesPanel
                    1 -> audioPanel
                    else -> syncPanel
                }
                val target = findFirstFocusable(activePanel)
                if (target != null) {
                    target.requestFocus()
                    return@setOnKeyListener true
                }
            }
            false
        }
    }

    var syncTimingHeader: TextView? = null
    var quickTimingValue: TextView? = null
    val timingResetPills = mutableListOf<TextView>()

    fun effectiveDelay(): Long = if (liveAutoSyncer.hasExternalSub) liveAutoSyncer.totalDelayMs else subDelay

    fun updateAllTimingHeaders() {
        val eff = effectiveDelay()
        val label = timing(eff)
        val statusSuffix = if (liveAutoSyncer.hasExternalSub && liveAutoSyncer.statusText.isNotBlank()) " \u00B7 ${liveAutoSyncer.statusText}" else ""
        syncTimingHeader?.text = (getString(R.string.subtitle_timing_heading, label) + statusSuffix).uppercase()
        quickTimingValue?.text = label
        timingResetPills.forEach { it.setTextColor(if (eff != 0L) TUNGSTEN else TEXT_3) }
    }

    fun adjustTiming(delta: Long) {
        setSubtitleDelay((effectiveDelay() + delta).coerceIn(-360_000L, 360_000L))
        updateAllTimingHeaders()
    }

    fun resetTiming() {
        subDelay = 0L
        if (liveAutoSyncer.hasExternalSub) {
            liveAutoSyncer.resetToZero()
            speechVadProcessor.enabled = false
            val pos = player.currentPosition.coerceAtLeast(0L)
            val lines = liveAutoSyncer.activeLinesAt(pos)
            lastExternalSubLines = lines
            externalSubView.setCues(lines.map { androidx.media3.common.text.Cue.Builder().setText(it).build() })
        }
        textRenderer?.offsetUs = 0L
        updateAllTimingHeaders()
    }

    fun promptManualDelay() {
        val cur = effectiveDelay()
        val input = android.widget.EditText(this@openOptions).apply {
            inputType = android.text.InputType.TYPE_CLASS_NUMBER or
                android.text.InputType.TYPE_NUMBER_FLAG_SIGNED or
                android.text.InputType.TYPE_NUMBER_FLAG_DECIMAL
            hint = getString(R.string.timing_type_hint)
            setText(if (cur == 0L) "0" else "%.2f".format(java.util.Locale.US, cur / 1000.0))
            setSelection(text.length)
            setTextColor(TEXT)
            setHintTextColor(TEXT_3)
        }
        android.app.AlertDialog.Builder(this@openOptions, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.timing_type_title)
            .setView(input)
            .setPositiveButton(R.string.timing_type_apply) { _, _ ->
                val parsed = input.text.toString().trim().replace(',', '.').toDoubleOrNull()
                if (parsed != null) {
                    setSubtitleDelay((parsed * 1000.0).toLong().coerceIn(-360_000L, 360_000L))
                    updateAllTimingHeaders()
                }
            }
            .setNegativeButton(R.string.action_cancel, null)
            .show()
    }

    var currentBg = Settings.subtitleBackground(this)
    fun applySubtitleStyle() {
        val style = CaptionStyleCompat(Settings.subtitleColor(this@openOptions),
            if (currentBg) 0xB3000000.toInt() else Color.TRANSPARENT, Color.TRANSPARENT,
            CaptionStyleCompat.EDGE_TYPE_DROP_SHADOW, Color.BLACK, null)
        view.subtitleView?.setStyle(style)
        externalSubView.setStyle(style)
        externalSubView.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * (Settings.subtitleSize(this@openOptions) / 100f))
        externalSubView.setBottomPaddingFraction(Settings.subtitlePosition(this@openOptions) / 100f)
    }

    val colors = listOf(
        "white" to getString(R.string.color_white),
        "gray" to getString(R.string.color_gray),
        "yellow" to getString(R.string.color_yellow),
        "cyan" to getString(R.string.color_cyan),
        "cream" to getString(R.string.color_cream),
        "warm_white" to getString(R.string.color_warm_white)
    )
    var currentSubColor = Settings.subtitleColorName(this)
    val colorPillUpdaters = mutableMapOf<String, () -> Unit>()

    fun selectColor(colorValue: String) {
        currentSubColor = colorValue
        Settings.setSubtitleColor(this@openOptions, colorValue)
        applySubtitleStyle()
        colorPillUpdaters.values.forEach { it() }
    }

    fun createColorRow(slot: String): LinearLayout {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val pills = mutableListOf<TextView>()
        colors.forEachIndexed { idx, (colorValue, colorLabel) ->
            val isCur = currentSubColor == colorValue
            val p = text(colorLabel, SMALL, bold = true, color = if (isCur) TUNGSTEN else TEXT_2).apply {
                gravity = Gravity.CENTER
                maxLines = 1
                background = if (isCur) rounded(0x3DF3D9B1.toInt(), 8) else glass(8)
                rowFocus(8, rest = { if (currentSubColor == colorValue) rounded(0x3DF3D9B1.toInt(), 8) else glass(8) }) { has ->
                    setTextColor(if (has || currentSubColor == colorValue) TEXT else TEXT_2)
                }
                setOnClickListener { selectColor(colorValue) }
            }
            pills.add(p)
            row.addView(p, LinearLayout.LayoutParams(0, dp(30), 1f).apply {
                if (idx < colors.lastIndex) marginEnd = dp(5)
            })
        }
        colorPillUpdaters[slot] = {
            pills.forEachIndexed { i, pill ->
                val active = colors[i].first == currentSubColor
                pill.background = if (active) rounded(0x3DF3D9B1.toInt(), 8) else glass(8)
                pill.setTextColor(if (active) TUNGSTEN else TEXT_2)
            }
        }
        return row
    }

    fun timingPill(label: String, isReset: Boolean = false, onClick: () -> Unit) = text(label, SMALL, bold = true,
        color = if (isReset && effectiveDelay() == 0L) TEXT_3 else TEXT_2).apply {
        if (isReset) timingResetPills.add(this)
        gravity = Gravity.CENTER
        maxLines = 1
        background = glass(8)
        rowFocus(8, rest = { glass(8) }) { has ->
            val curDelay = effectiveDelay()
            setTextColor(when {
                has -> TEXT
                isReset && curDelay != 0L -> TUNGSTEN
                isReset -> TEXT_3
                else -> TEXT_2
            })
        }
        setOnClickListener { onClick() }
    }

    fun trackRowRest(selected: Boolean) = if (selected) GradientDrawable().apply {
        setColor(0x24F3D9B1.toInt())
        cornerRadius = dp(8).toFloat()
        setStroke(dp(1), 0x4DF3D9B1.toInt())
    } else null

    class TrackRowHolder(
        val track: TrackChoice,
        val row: LinearLayout,
        val check: View,
        val name: TextView,
        val tagText: TextView,
        val badge: TextView,
        var isSelected: Boolean,
    )

    fun createTrackRow(
        track: TrackChoice,
        isSelected: Boolean,
        isPreferred: Boolean,
        isRecent: Boolean,
        onUpToTabs: (() -> Unit)? = null,
        onClick: () -> Unit
    ): Pair<LinearLayout, TrackRowHolder> {
        val check = View(this).apply {
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(TUNGSTEN) }
            visibility = if (isSelected) View.VISIBLE else View.INVISIBLE
        }
        val name = text(track.name, BODY, color = if (isSelected) TEXT else TEXT_2).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
        }
        val tagText = text(track.tag, SMALL, color = TEXT_3).apply {
            maxLines = 1; ellipsize = TextUtils.TruncateAt.END
            visibility = if (track.tag.isNotEmpty()) View.VISIBLE else View.GONE
        }
        val badgeText = when {
            isSelected && !track.isOff -> getString(R.string.track_active)
            isPreferred -> getString(R.string.track_preferred)
            isRecent -> getString(R.string.track_recent)
            else -> ""
        }
        val badge = text(badgeText, 10f, bold = true, color = if (isSelected) TUNGSTEN else TEXT_2).apply {
            setPadding(dp(5), dp(1), dp(5), dp(1))
            background = rounded(if (isSelected) 0x3DF3D9B1.toInt() else 0x22FFFFFF.toInt(), 4)
            visibility = if (badgeText.isNotEmpty()) View.VISIBLE else View.GONE
        }

        lateinit var holder: TrackRowHolder
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            setPadding(dp(10), 0, dp(10), 0)
            background = trackRowRest(isSelected)

            addView(check, LinearLayout.LayoutParams(dp(6), dp(6)).apply { marginEnd = dp(9) })
            addView(name, LinearLayout.LayoutParams(0, -2, 1f))
            addView(badge, wrap().apply { marginStart = dp(6) })
            addView(tagText, wrap().apply { marginStart = dp(6) })

            setOnFocusChangeListener { v, hasFocus ->
                v.background = if (hasFocus) GradientDrawable().apply {
                    setColor(ROW_FOCUSED)
                    cornerRadius = dp(8).toFloat()
                    setStroke(dp(1), TUNGSTEN_RIM)
                } else trackRowRest(holder.isSelected)
                name.setTextColor(if (hasFocus || holder.isSelected) TEXT else TEXT_2)
            }

            setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN) {
                    if (keyCode == KeyEvent.KEYCODE_DPAD_UP && onUpToTabs != null) {
                        onUpToTabs()
                        return@setOnKeyListener true
                    }
                    if (keyCode == KeyEvent.KEYCODE_DPAD_LEFT || keyCode == KeyEvent.KEYCODE_DPAD_RIGHT) {
                        return@setOnKeyListener true
                    }
                }
                false
            }

            setOnClickListener { onClick() }
        }

        holder = TrackRowHolder(track, row, check, name, tagText, badge, isSelected)
        return row to holder
    }

    // Subtitles tab setup
    val subHolders = mutableListOf<TrackRowHolder>()
    var quickTimingCard: LinearLayout? = null
    var quickTimingDivider: View? = null

    fun populateSubtitles() {
        val focusedTrackId = subHolders.firstOrNull { it.row.isFocused }?.track?.id
        val wasTimingFocused = quickTimingCard?.hasFocus() == true
        subtitlesPanel.removeAllViews()
        subHolders.clear()

        val texts = player.currentTracks.groups.filter { it.type == C.TRACK_TYPE_TEXT && it.isTrackSupported(0) }
        val subs = texts.filterNot(::isAddonSub)
        val loaded = texts.firstOrNull(::isAddonSub)
        var chosenSubIndex = selectedSubtitleTrackIndex(
            disabled = C.TRACK_TYPE_TEXT in player.trackSelectionParameters.disabledTrackTypes,
            addonSelected = loaded?.isSelected == true,
            embeddedCount = subs.size,
            embeddedSelectedIndex = subs.indexOfFirst { it.isSelected },
            addonSubUrls = addonSubs.map { it.url },
            chosenSubUrl = chosenSub?.url,
        )

        val prefSubList = Settings.subtitleLanguages(this)
        val prefSubCodes = prefSubList.map { SmartSubtitlePicker.normalizeLang(it).first }.toSet()
        val prefSubCsv = Settings.subtitleLanguagesCsv(this)
        val allLangGroups = SmartSubtitlePicker.groupByLanguage(addonSubs, prefSubCsv)
        val activeLangCode = selectedAddonLangCode ?: if (liveAutoSyncer.hasExternalSub) chosenSub?.let { SmartSubtitlePicker.normalizeLang(it.lang).first } else null
        val langGroups = SmartSubtitlePicker.filterGroupsToPreferred(allLangGroups, prefSubCsv, activeLangCode)
        val extActive = liveAutoSyncer.hasExternalSub && activeLangCode != null
        val visibleSubs = subs.withIndex().filter { (_, group) ->
            val lang = group.getTrackFormat(0).language
            (!extActive && group.isSelected) || lang.isNullOrBlank() || SmartSubtitlePicker.normalizeLang(lang).first in prefSubCodes
        }.ifEmpty { subs.withIndex().toList() }
        val subChoices = mutableListOf<TrackChoice>()
        subChoices.add(TrackChoice("sub:0", getString(R.string.state_off), isSelected = !extActive && chosenSubIndex == 0 && activeLangCode == null, isOff = true))
        visibleSubs.forEach { (i, group) ->
            val format = group.getTrackFormat(0)
            subChoices.add(TrackChoice("sub:${1 + i}", trackName(format, false), getString(R.string.track_in_file),
                Languages.code(format.language), isSelected = !extActive && chosenSubIndex == 1 + i && activeLangCode == null))
        }
        langGroups.forEach { grp ->
            subChoices.add(
                TrackChoice(
                    id = "lang:${grp.code}",
                    name = grp.name,
                    tag = "${grp.count}",
                    langCode = grp.code,
                    isSelected = (extActive || loaded?.isSelected == true) && activeLangCode == grp.code,
                ),
            )
        }

        val (pinnedSubs, moreSubs) = partitionPinnedTracks(subChoices, Settings.subtitleLanguage(this), Settings.recentSubtitles(this))
        val initialChosenSub = subChoices.firstOrNull { it.isSelected } ?: subChoices.firstOrNull()
        var currentSelectedSubId = initialChosenSub?.id ?: "sub:0"

        val timingCard = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(10), dp(8), dp(10), dp(8))
            background = glass(8)
            visibility = if (currentSelectedSubId == "sub:0") View.GONE else View.VISIBLE
        }
        quickTimingCard = timingCard
        timingCard.addView(caps(R.string.quick_timing, TEXT_3), wrap().apply { bottomMargin = dp(6) })
        val timingCardButtons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            val minus = timingPill("\u2212 0.25s") { adjustTiming(-250L) }
            val reset = timingPill(timing(effectiveDelay()), isReset = true) { resetTiming() }.also { quickTimingValue = it }
            val plus = timingPill("+ 0.25s") { adjustTiming(+250L) }
            val onUpToLastTrack = View.OnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    subHolders.lastOrNull()?.row?.requestFocus()
                    return@OnKeyListener true
                }
                false
            }
            minus.setOnKeyListener(onUpToLastTrack)
            reset.setOnKeyListener(onUpToLastTrack)
            plus.setOnKeyListener(onUpToLastTrack)
            addView(minus, LinearLayout.LayoutParams(0, dp(30), 1f).apply { marginEnd = dp(6) })
            addView(reset, LinearLayout.LayoutParams(0, dp(30), 1.2f).apply { marginEnd = dp(6) })
            addView(plus, LinearLayout.LayoutParams(0, dp(30), 1f))
        }
        timingCard.addView(timingCardButtons, LinearLayout.LayoutParams(-1, dp(30)))
        timingCard.addView(caps(R.string.color, TEXT_3), wrap().apply { topMargin = dp(8); bottomMargin = dp(4) })
        timingCard.addView(createColorRow("subtitles"), LinearLayout.LayoutParams(-1, dp(30)))

        val timingDivider = divider().apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(12), 0, dp(8)) }
            visibility = if (currentSelectedSubId == "sub:0") View.GONE else View.VISIBLE
        }
        quickTimingDivider = timingDivider

        fun updateSubSelection(selectedId: String) {
            val selChoice = subChoices.firstOrNull { it.id == selectedId }
            val timingVisible = selChoice?.isOff == false
            timingCard.visibility = if (timingVisible) View.VISIBLE else View.GONE
            timingDivider.visibility = if (timingVisible) View.VISIBLE else View.GONE

            subHolders.forEach { holder ->
                val track = holder.track
                val isSel = track.id == selectedId
                holder.isSelected = isSel
                holder.check.visibility = if (isSel) View.VISIBLE else View.INVISIBLE
                holder.name.setTextColor(if (isSel || holder.row.isFocused) TEXT else TEXT_2)

                val isPref = !track.isOff && Settings.subtitleLanguages(this@openOptions).any { Languages.match(track.langCode, it) > 0 }
                val isRec = !track.isOff && Settings.recentSubtitles(this@openOptions).any { Languages.match(track.langCode, it) > 0 }

                val badgeLabel = when {
                    isSel && !track.isOff -> getString(R.string.track_active)
                    isPref -> getString(R.string.track_preferred)
                    isRec -> getString(R.string.track_recent)
                    else -> ""
                }
                holder.badge.text = badgeLabel
                holder.badge.setTextColor(if (isSel) TUNGSTEN else TEXT_2)
                holder.badge.background = rounded(if (isSel) 0x3DF3D9B1.toInt() else 0x22FFFFFF.toInt(), 4)
                holder.badge.visibility = if (badgeLabel.isNotEmpty()) View.VISIBLE else View.GONE

                if (!holder.row.isFocused) {
                    holder.row.background = trackRowRest(isSel)
                }
            }
        }

        fun selectSubtitleTrack(track: TrackChoice) {
            if (track.id.startsWith("lang:")) {
                val code = track.id.removePrefix("lang:")
                val grp = langGroups.firstOrNull { it.code == code } ?: return
                if (selectedAddonLangCode != code) {
                    triedAddonSubUrls.clear()
                }
                selectedAddonLangCode = code
                Settings.addRecentSubtitle(this@openOptions, code)
                val releaseText = listOfNotNull(currentSource?.stream?.filename, currentSource?.stream?.title, title).joinToString(" ")
                val videoDurationMs = player.duration.takeIf { it != C.TIME_UNSET && it > 0L } ?: 0L
                val videoFps = player.videoFormat?.frameRate?.takeIf { it > 1f }?.toDouble()
                val skipSnapshot = triedAddonSubUrls.toSet()
                val refSubUrl = SmartSubtitlePicker.pickBestReference(
                    allSubs = addonSubs,
                    targetUrl = "",
                    releaseText = releaseText,
                    videoId = videoId,
                    videoFps = videoFps,
                )?.url
                background({
                    SmartSubtitlePicker.pickBestVerified(
                        cacheDir = cacheDir,
                        candidates = grp.candidates,
                        releaseText = releaseText,
                        videoId = videoId,
                        videoDurationMs = videoDurationMs,
                        videoFps = videoFps,
                        skipUrls = skipSnapshot,
                        referenceUrl = refSubUrl,
                        allSubsForConsensus = addonSubs,
                        titleName = intent.getStringExtra("name"),
                    )
                }) { r ->
                    if (isFinishing || isDestroyed) return@background
                    val picked = r.getOrNull() ?: return@background
                    triedAddonSubUrls += picked.sourceUrl
                    remember(picked.subtitle.lang, addonFile = true, pick = "addon:" + picked.sourceUrl)
                    chosenSub = picked.subtitle
                    subDelay = 0L
                    textRenderer?.offsetUs = 0L
                    activateExternalSubtitle(picked.subtitle, picked.content)
                    updateSubSelection(track.id)
                }
                return
            }

            val rawIdx = track.id.removePrefix("sub:").toIntOrNull() ?: return
            if (rawIdx > 0 && rawIdx - 1 !in subs.indices) return
            deactivateExternalSubtitle()
            val p = player.trackSelectionParameters.buildUpon()
            val lang = if (rawIdx == 0) "" else subs[rawIdx - 1].getTrackFormat(0).language
            if (rawIdx == 0) {
                selectedAddonLangCode = null
                triedAddonSubUrls.clear()
            } else {
                val norm = lang?.takeIf { it.isNotBlank() }?.let { SmartSubtitlePicker.normalizeLang(it).first }
                if (norm != selectedAddonLangCode) triedAddonSubUrls.clear()
                selectedAddonLangCode = norm
            }
            remember(lang, addonFile = false,
                pick = if (rawIdx == 0) "" else "file:" + subs[rawIdx - 1].getTrackFormat(0).id.orEmpty())
            if (rawIdx != 0) {
                track.langCode?.let { Settings.addRecentSubtitle(this@openOptions, it) }
            }
            player.trackSelectionParameters = if (rawIdx == 0) {
                p.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true).build()
            } else {
                p.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
                    .setOverrideForType(TrackSelectionOverride(subs[rawIdx - 1].mediaTrackGroup, 0)).build()
            }
            chosenSubIndex = rawIdx
            currentSelectedSubId = track.id
            updateSubSelection(track.id)
        }

        if (pinnedSubs.isNotEmpty()) {
            subtitlesPanel.addView(caps(R.string.tracks_pinned, TEXT_3), wrap().apply {
                topMargin = dp(6); bottomMargin = dp(4)
            })

            pinnedSubs.forEachIndexed { idx, track ->
                val (row, holder) = createTrackRow(
                    track = track,
                    isSelected = track.id == currentSelectedSubId,
                    isPreferred = !track.isOff && Settings.subtitleLanguages(this).any { Languages.match(track.langCode, it) > 0 },
                    isRecent = !track.isOff && Settings.recentSubtitles(this).any { Languages.match(track.langCode, it) > 0 },
                    onUpToTabs = if (idx == 0) { { tabPills[0].requestFocus() } } else null,
                    onClick = { selectSubtitleTrack(track) }
                )
                subHolders.add(holder)
                subtitlesPanel.addView(row, LinearLayout.LayoutParams(-1, dp(36)))
            }
        }

        if (moreSubs.isNotEmpty()) {
            subtitlesPanel.addView(divider().apply {
                layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(10), 0, dp(8)) }
            })
            subtitlesPanel.addView(caps(getString(R.string.all_languages, moreSubs.size), TEXT_3), wrap().apply {
                bottomMargin = dp(4)
            })
            moreSubs.forEachIndexed { idx, track ->
                val (row, holder) = createTrackRow(
                    track = track,
                    isSelected = track.id == currentSelectedSubId,
                    isPreferred = Settings.subtitleLanguages(this).any { Languages.match(track.langCode, it) > 0 },
                    isRecent = Settings.recentSubtitles(this).any { Languages.match(track.langCode, it) > 0 },
                    onUpToTabs = if (pinnedSubs.isEmpty() && idx == 0) { { tabPills[0].requestFocus() } } else null,
                    onClick = { selectSubtitleTrack(track) }
                )
                subHolders.add(holder)
                subtitlesPanel.addView(row, LinearLayout.LayoutParams(-1, dp(36)))
            }
        }

        subtitlesPanel.addView(timingDivider)
        subtitlesPanel.addView(timingCard, LinearLayout.LayoutParams(-1, -2).apply {
            bottomMargin = dp(4)
        })

        if (focusedTrackId != null) {
            subHolders.firstOrNull { it.track.id == focusedTrackId }?.row?.requestFocus()
        } else if (wasTimingFocused) {
            timingCardButtons.getChildAt(1)?.requestFocus()
        }
    }

    populateSubtitles()
    refreshOptionsSubtitles = {
        if (options.visibility == View.VISIBLE && currentTab == 0) {
            populateSubtitles()
        }
    }

    // Audio tab setup
    val audio = audioGroups.filter { it.isTrackSupported(0) }
    var chosenAudioIndex = audio.indexOfFirst { it.isSelected }

    val audioChoices = audio.mapIndexed { i, group ->
        val format = group.getTrackFormat(0)
        TrackChoice(
            id = "audio:$i",
            name = trackName(format, true),
            langCode = Languages.code(format.language),
            isSelected = i == chosenAudioIndex
        )
    }
    val (pinnedAudio, moreAudio) = partitionPinnedTracks(audioChoices, Settings.audioLanguage(this), Settings.recentAudio(this))
    val initialChosenAudio = audioChoices.getOrNull(chosenAudioIndex)
    var currentSelectedAudioId = initialChosenAudio?.id.orEmpty()

    val audioHolders = mutableListOf<TrackRowHolder>()

    fun updateAudioSelection(selectedId: String) {
        audioHolders.forEach { holder ->
            val track = holder.track
            val isSel = track.id == selectedId
            holder.isSelected = isSel
            holder.check.visibility = if (isSel) View.VISIBLE else View.INVISIBLE
            holder.name.setTextColor(if (isSel || holder.row.isFocused) TEXT else TEXT_2)

            val isPref = Languages.match(track.langCode, Settings.audioLanguage(this@openOptions)) > 0
            val isRec = Settings.recentAudio(this@openOptions).any { Languages.match(track.langCode, it) > 0 }

            val badgeLabel = when {
                isSel -> getString(R.string.track_active)
                isPref -> getString(R.string.track_preferred)
                isRec -> getString(R.string.track_recent)
                else -> ""
            }
            holder.badge.text = badgeLabel
            holder.badge.setTextColor(if (isSel) TUNGSTEN else TEXT_2)
            holder.badge.background = rounded(if (isSel) 0x3DF3D9B1.toInt() else 0x22FFFFFF.toInt(), 4)
            holder.badge.visibility = if (badgeLabel.isNotEmpty()) View.VISIBLE else View.GONE

            if (!holder.row.isFocused) {
                holder.row.background = trackRowRest(isSel)
            }
        }
    }

    fun selectAudioTrack(track: TrackChoice) {
        val i = audioChoices.indexOfFirst { it.id == track.id }
        if (i >= 0) {
            audioPicked = true
            audioChosenByViewer = true
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setOverrideForType(TrackSelectionOverride(audio[i].mediaTrackGroup, (0 until audio[i].length).toList())).build()
            track.langCode?.let {
                wantAudio = it
                Settings.pickedInPlayer(this@openOptions, metaId, audio = it)
                Settings.addRecentAudio(this@openOptions, it)
            }
            chosenAudioIndex = i
            currentSelectedAudioId = track.id
            updateAudioSelection(track.id)
        }
    }

    audioPanel.addView(caps(R.string.tracks_pinned, TEXT_3), wrap().apply {
        topMargin = dp(6); bottomMargin = dp(4)
    })

    pinnedAudio.forEachIndexed { idx, track ->
        val (row, holder) = createTrackRow(
            track = track,
            isSelected = track.id == currentSelectedAudioId,
            isPreferred = Languages.match(track.langCode, Settings.audioLanguage(this)) > 0,
            isRecent = Settings.recentAudio(this).any { Languages.match(track.langCode, it) > 0 },
            onUpToTabs = if (idx == 0) { { tabPills[1].requestFocus() } } else null,
            onClick = { selectAudioTrack(track) }
        )
        audioHolders.add(holder)
        audioPanel.addView(row, LinearLayout.LayoutParams(-1, dp(36)))
    }

    if (moreAudio.isNotEmpty()) {
        audioPanel.addView(divider().apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(10), 0, dp(8)) }
        })
        audioPanel.addView(caps(getString(R.string.all_audio_tracks, moreAudio.size), TEXT_3), wrap().apply {
            bottomMargin = dp(4)
        })
        moreAudio.forEach { track ->
            val (row, holder) = createTrackRow(
                track = track,
                isSelected = track.id == currentSelectedAudioId,
                isPreferred = Languages.match(track.langCode, Settings.audioLanguage(this)) > 0,
                isRecent = Settings.recentAudio(this).any { Languages.match(track.langCode, it) > 0 },
                onClick = { selectAudioTrack(track) }
            )
            audioHolders.add(holder)
            audioPanel.addView(row, LinearLayout.LayoutParams(-1, dp(36)))
        }
    }

    run {
        audioPanel.addView(divider().apply {
            layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(12), 0, dp(8)) }
        })
        var clearOn = dialogueProcessor.enabled
        val clearStatus = text(if (clearOn) R.string.state_on else R.string.state_off, 10f, bold = true, color = if (clearOn) TUNGSTEN else TEXT_3).apply {
            setPadding(dp(7), dp(2), dp(7), dp(2))
            background = rounded(if (clearOn) 0x3DF3D9B1.toInt() else 0x1AFFFFFF.toInt(), 4)
        }
        val clearRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            isFocusable = true
            setPadding(dp(10), 0, dp(10), 0)
            val label = text(R.string.clear_dialogue, BODY, color = TEXT_2).apply { maxLines = 1 }
            val sub = text(R.string.clear_dialogue_hint, SMALL, color = TEXT_3).apply { maxLines = 1 }
            val left = LinearLayout(context).apply {
                orientation = LinearLayout.VERTICAL
                addView(label)
                addView(sub)
            }
            addView(left, LinearLayout.LayoutParams(0, -2, 1f))
            addView(clearStatus, wrap())
            rowFocus(8)
            setOnClickListener {
                clearOn = !dialogueProcessor.enabled
                dialogueProcessor.enabled = clearOn
                Settings.setClearDialogue(this@openOptions, clearOn)
                clearStatus.text = getString(if (clearOn) R.string.state_on else R.string.state_off)
                clearStatus.setTextColor(if (clearOn) TUNGSTEN else TEXT_3)
                clearStatus.background = rounded(if (clearOn) 0x3DF3D9B1.toInt() else 0x1AFFFFFF.toInt(), 4)
            }
        }
        audioPanel.addView(clearRow, LinearLayout.LayoutParams(-1, dp(42)))
    }

    // Sync & Style tab setup
    fun timingHeading(delay: Long) = getString(R.string.subtitle_timing_heading, timing(delay))
    val timingHeader = caps(timingHeading(effectiveDelay()), TUNGSTEN)
    syncTimingHeader = timingHeader
    syncPanel.addView(timingHeader, wrap().apply { topMargin = dp(4); bottomMargin = dp(8) })

    syncPanel.addView(caps(R.string.timing_earlier_heading, TEXT_3), wrap().apply { bottomMargin = dp(4) })
    val earlierRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val pills = listOf(
            timingPill("\u2212 0.5s") { adjustTiming(-500L) },
            timingPill("\u2212 0.25s") { adjustTiming(-250L) },
            timingPill("\u2212 0.1s") { adjustTiming(-100L) }
        )
        pills.forEachIndexed { idx, pill ->
            pill.setOnKeyListener { _, keyCode, event ->
                if (event.action == KeyEvent.ACTION_DOWN && keyCode == KeyEvent.KEYCODE_DPAD_UP) {
                    tabPills[2].requestFocus()
                    return@setOnKeyListener true
                }
                false
            }
            addView(pill, LinearLayout.LayoutParams(0, dp(32), 1f).apply {
                if (idx < pills.lastIndex) marginEnd = dp(6)
            })
        }
    }
    syncPanel.addView(earlierRow, LinearLayout.LayoutParams(-1, dp(32)).apply { bottomMargin = dp(8) })

    syncPanel.addView(caps(R.string.timing_later_heading, TEXT_3), wrap().apply { bottomMargin = dp(4) })
    val laterRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val pills = listOf(
            timingPill("+ 0.1s") { adjustTiming(+100L) },
            timingPill("+ 0.25s") { adjustTiming(+250L) },
            timingPill("+ 0.5s") { adjustTiming(+500L) }
        )
        pills.forEachIndexed { idx, pill ->
            addView(pill, LinearLayout.LayoutParams(0, dp(32), 1f).apply {
                if (idx < pills.lastIndex) marginEnd = dp(6)
            })
        }
    }
    syncPanel.addView(laterRow, LinearLayout.LayoutParams(-1, dp(32)).apply { bottomMargin = dp(8) })

    val resetPill = timingPill(getString(R.string.timing_reset), isReset = true) { resetTiming() }
    syncPanel.addView(resetPill, LinearLayout.LayoutParams(-1, dp(32)).apply { bottomMargin = dp(8) })

    val extraSyncRow = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        gravity = Gravity.CENTER_VERTICAL
        val autoBtn = timingPill(getString(R.string.timing_auto_sync)) {
            subDelay = 0L
            if (liveAutoSyncer.hasExternalSub) {
                liveAutoSyncer.forceResync()
                configureAutoSyncAnchor(player.currentTracks)
            }
            updateAllTimingHeaders()
        }
        val typeBtn = timingPill(getString(R.string.timing_type_delay)) { promptManualDelay() }
        addView(autoBtn, LinearLayout.LayoutParams(0, dp(32), 1f).apply { marginEnd = dp(6) })
        addView(typeBtn, LinearLayout.LayoutParams(0, dp(32), 1f))
    }
    syncPanel.addView(extraSyncRow, LinearLayout.LayoutParams(-1, dp(32)).apply { bottomMargin = dp(14) })

    syncPanel.addView(divider().apply {
        layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(4), 0, dp(10)) }
    })
    syncPanel.addView(caps(R.string.subtitle_appearance, TUNGSTEN), wrap().apply { bottomMargin = dp(8) })

    syncPanel.addView(caps(R.string.subtitle_size, TEXT_3), wrap().apply { bottomMargin = dp(4) })
    val sizes = listOf(80 to R.string.size_small, 100 to R.string.size_medium, 130 to R.string.size_large,
        160 to R.string.size_extra_large).map { (size, words) -> size to getString(words) }
    val sizeRow = pillRow(sizes, Settings.subtitleSize(this)) { sizeValue ->
        Settings.setSubtitleSize(this@openOptions, sizeValue)
        view.subtitleView?.setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * sizeValue / 100f)
    }
    syncPanel.addView(sizeRow, LinearLayout.LayoutParams(-1, dp(30)).apply { bottomMargin = dp(10) })

    syncPanel.addView(caps(R.string.subtitle_position, TEXT_3), wrap().apply { bottomMargin = dp(4) })
    val posOptions = listOf(
        4 to getString(R.string.sub_pos_bottom),
        12 to getString(R.string.sub_pos_default),
        22 to getString(R.string.sub_pos_raised),
        45 to getString(R.string.sub_pos_middle),
        78 to getString(R.string.sub_pos_top),
    )
    val posRow = pillRow(posOptions, Settings.subtitlePosition(this)) { posValue ->
        Settings.setSubtitlePosition(this@openOptions, posValue)
        view.subtitleView?.setBottomPaddingFraction(posValue / 100f)
    }
    syncPanel.addView(posRow, LinearLayout.LayoutParams(-1, dp(30)).apply { bottomMargin = dp(10) })

    syncPanel.addView(caps(R.string.color, TEXT_3), wrap().apply { bottomMargin = dp(4) })
    syncPanel.addView(createColorRow("sync"), LinearLayout.LayoutParams(-1, dp(30)).apply { bottomMargin = dp(10) })

    syncPanel.addView(caps(R.string.background_box, TEXT_3), wrap().apply { bottomMargin = dp(4) })
    val bgOptions = listOf(true to getString(R.string.state_on), false to getString(R.string.state_off))
    val bgRow = pillRow(bgOptions, currentBg, gap = 6) { bgValue ->
        currentBg = bgValue
        Settings.setSubtitleBackground(this@openOptions, bgValue)
        applySubtitleStyle()
    }
    syncPanel.addView(bgRow, LinearLayout.LayoutParams(-1, dp(30)).apply { bottomMargin = dp(14) })

    syncPanel.addView(divider().apply {
        layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(4), 0, dp(10)) }
    })
    syncPanel.addView(caps(R.string.picture_fit, TUNGSTEN), wrap().apply { bottomMargin = dp(6) })
    val fits = listOf("fit" to getString(R.string.picture_fit_fit), "zoom" to getString(R.string.picture_fit_zoom),
        "stretch" to getString(R.string.picture_fit_stretch))
    syncPanel.addView(pillRow(fits, Settings.pictureFit(this)) { fit ->
        Settings.setPictureFit(this@openOptions, fit)
        applyPictureFit()
    }, LinearLayout.LayoutParams(-1, dp(30)).apply { bottomMargin = dp(14) })

    syncPanel.addView(divider().apply {
        layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(0, dp(4), 0, dp(10)) }
    })

    val sleepValue = text(sleep(), SMALL, color = TEXT_3)
    val sleepRow = LinearLayout(this).apply {
        gravity = Gravity.CENTER_VERTICAL
        setPadding(dp(10), 0, dp(10), 0)
        addView(text(R.string.sleep_timer, BODY, color = TEXT_2), wrap())
        addView(View(context), LinearLayout.LayoutParams(0, 1, 1f))
        addView(sleepValue, wrap())
        rowFocus(8)
        setOnClickListener {
            cycleSleep()
            sleepValue.text = sleep()
        }
    }
    syncPanel.addView(sleepRow, LinearLayout.LayoutParams(-1, dp(36)))

    val changeStreamRow = LinearLayout(this).apply {
        orientation = LinearLayout.VERTICAL
        val head = text(R.string.player_change_stream_arrow, BODY, bold = true).apply { setPadding(dp(10), dp(5), dp(10), dp(3)) }
        addView(head, wrap())
        val label = sources.getOrNull(at)?.stream?.label.orEmpty().split(DOT.trim()).map { it.trim() }.filter { it.isNotEmpty() }
        addView(text((label.drop(1) + label.take(1)).joinToString(DOT), SMALL, color = TEXT_3).apply {
            setPadding(dp(10), 0, dp(10), 0)
        }, wrap())
        setPadding(0, 0, 0, dp(4))
        rowFocus(8)
        setOnClickListener { changeStream() }
    }
    syncPanel.addView(changeStreamRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4) })

    audioPanel.visibility = View.GONE
    syncPanel.visibility = View.GONE
    panelsContainer.addView(subtitlesPanel, FrameLayout.LayoutParams(-1, -2))
    panelsContainer.addView(audioPanel, FrameLayout.LayoutParams(-1, -2))
    panelsContainer.addView(syncPanel, FrameLayout.LayoutParams(-1, -2))

    optionsBar = SeekBar(this).apply { isFocusable = false }
    optionsElapsed = text("", SMALL, color = TEXT_2).onArt()
    optionsLeft = text("", SMALL, color = TEXT_2).onArt()
    options.addView(optionsBar, FrameLayout.LayoutParams(dp(280), dp(12), Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD); bottomMargin = dp(48)
    })
    options.addView(optionsElapsed, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD + 246); bottomMargin = dp(27)
    })
    options.addView(optionsLeft, FrameLayout.LayoutParams(-2, -2, Gravity.BOTTOM or Gravity.END).apply {
        rightMargin = dp(PAD); bottomMargin = dp(27)
    })
    options.visibility = View.VISIBLE
    updateProgress()
    tabPills[0].requestFocus()
}
