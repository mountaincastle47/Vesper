package dev.vesper
import dev.vesper.tv.R
import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class SettingsActivity : Screen() {
    private class Choice(val key: String, val label: String, val hint: String, val values: List<Pair<Any, String>>, val perProfile: Boolean = false) {
        init { require(values.isNotEmpty() && values.all { it.first.javaClass == values[0].first.javaClass }) }
    }
    private enum class Group(val words: Int, val icon: Int) {
        STREAMS(R.string.group_streams, R.drawable.ic_play),
        PICTURE(R.string.group_picture, R.drawable.ic_tv),
        SUBTITLES(R.string.group_subtitles, R.drawable.ic_subtitles),
        ADDONS(R.string.group_addons, R.drawable.ic_layers),
        PROFILE(R.string.group_profile, R.drawable.ic_person),
        LANGUAGE(R.string.group_language, R.drawable.ic_language),
        STORAGE(R.string.group_storage, R.drawable.ic_storage),
        ABOUT(R.string.group_about, R.drawable.ic_info),
    }

    // Built on first use: the words come from resources, which an Activity has only once it's attached.
    private val on get() = getString(R.string.state_on)
    private val off get() = getString(R.string.state_off)
    private fun onOff() = listOf(true to on, false to off)
    private fun offOn() = listOf(false to off, true to on)

    private val streaming by lazy { listOf(
        Choice("alwaysList", getString(R.string.play_press), getString(R.string.play_press_hint),
            listOf(false to getString(R.string.play_best_source), true to getString(R.string.play_show_sources))),
        Choice("addonText", getString(R.string.source_list), getString(R.string.source_list_hint),
            listOf(false to getString(R.string.source_list_clean), true to getString(R.string.source_list_addon))),
        // Vesper, then each video app on this TV by its own name.
        Choice("videoPlayer", getString(R.string.video_player), getString(R.string.video_player_hint),
            listOf("" to getString(R.string.video_player_vesper)) + ExternalPlayer.installed(this)),
        Choice("maxHeight", getString(R.string.max_quality), getString(R.string.max_quality_hint),
            listOf(0 to getString(R.string.no_limit), 2160 to "4K", 1080 to "1080p", 720 to "720p")),
        Choice("maxSizeGb", getString(R.string.max_size), getString(R.string.max_size_hint),
            listOf(0 to getString(R.string.no_limit), 40 to "40 GB", 30 to "30 GB", 20 to "20 GB", 10 to "10 GB", 5 to "5 GB")),
        Choice("release", getString(R.string.release_type), getString(R.string.release_type_hint),
            listOf("" to getString(R.string.no_preference), "remux" to getString(R.string.release_remux),
                "encode" to getString(R.string.release_encode), "web" to getString(R.string.release_web)), true),
        Choice("disableP2P", getString(R.string.disable_p2p), getString(R.string.disable_p2p_hint), offOn()),
        Choice("streamSortOrder", getString(R.string.stream_sort_order), getString(R.string.stream_sort_order_hint),
            listOf(
                "quality_size" to getString(R.string.sort_quality_size),
                "size_quality" to getString(R.string.sort_size_quality),
                "quality_smallest" to getString(R.string.sort_quality_smallest),
                "addon_order" to getString(R.string.sort_addon_order),
            )),
        Choice("surroundPref", getString(R.string.surround_sound), getString(R.string.surround_sound_hint),
            listOf("" to off, "prefer" to getString(R.string.surround_prefer))),
    ) }
    private val pictureAndSound by lazy { listOf(
        Choice("displayHeight", getString(R.string.display_resolution), getString(R.string.display_resolution_hint),
            listOf(0 to getString(R.string.streams_auto), 1080 to "1080p", 2160 to "4K")),
        Choice("hdrPref", getString(R.string.hdr_choice), getString(R.string.hdr_choice_hint),
            listOf("" to on, "dv" to getString(R.string.hdr_dv_first), "hdr10" to getString(R.string.hdr_hdr10_first), "off" to off)),
        Choice("matchFrameRate", getString(R.string.frame_rate), getString(R.string.frame_rate_hint), onOff()),
        Choice("decodeAudio", getString(R.string.audio_output), getString(R.string.audio_output_hint),
            listOf(false to getString(R.string.streams_auto), true to "PCM")),
        Choice("clearDialogue", getString(R.string.clear_dialogue), getString(R.string.clear_dialogue_setting_hint),
            listOf(false to off, true to on)),
        Choice("autoSkipBinge", getString(R.string.auto_skip_binge), getString(R.string.auto_skip_binge_hint), onOff()),
        Choice("autoSkipIntro", getString(R.string.auto_skip_intro), getString(R.string.auto_skip_intro_hint), offOn()),
        Choice("autoSkipMode", getString(R.string.auto_skip_mode), getString(R.string.auto_skip_mode_hint),
            listOf(
                "verified_only" to getString(R.string.auto_skip_verified),
                "verified_and_auto" to getString(R.string.auto_skip_verified_and_auto),
            )),
        Choice("autoSkipOutroBinge", getString(R.string.auto_skip_outro_binge), getString(R.string.auto_skip_outro_binge_hint), onOff()),
        Choice("autoSkipOutro", getString(R.string.auto_skip_outro), getString(R.string.auto_skip_outro_hint), offOn()),
        Choice("autoSkipOutroMode", getString(R.string.auto_skip_outro_mode), getString(R.string.auto_skip_outro_mode_hint),
            listOf(
                "verified_only" to getString(R.string.auto_skip_verified),
                "verified_and_auto" to getString(R.string.auto_skip_verified_and_auto),
            )),
    ) }
    private val dubbed by lazy { listOf(
        Choice("dub", getString(R.string.dubbed), getString(R.string.dubbed_hint),
            listOf("" to getString(R.string.no_preference), "original" to getString(R.string.dubbed_original),
                "mine" to getString(R.string.dubbed_mine)), true),
    ) }
    private val subtitles by lazy { listOf(
        Choice("subPref", getString(R.string.subs_default), getString(R.string.subs_default_hint),
            listOf("on" to getString(R.string.subs_always), "foreign" to getString(R.string.subs_foreign), "off" to off), true),
    ) }
    private val subtitleLooks by lazy { listOf(
        Choice("subSize", getString(R.string.subtitle_size), getString(R.string.subtitle_size_hint),
            listOf(100 to getString(R.string.size_medium), 130 to getString(R.string.size_large),
                160 to getString(R.string.size_extra_large), 80 to getString(R.string.size_small))),
        Choice("subPos", getString(R.string.subtitle_position), getString(R.string.subtitle_position_hint),
            listOf(
                12 to "${getString(R.string.sub_pos_default)} (12%)",
                4 to "${getString(R.string.sub_pos_bottom)} (4%)",
                22 to "${getString(R.string.sub_pos_raised)} (22%)",
                45 to "${getString(R.string.sub_pos_middle)} (45%)",
                78 to "${getString(R.string.sub_pos_top)} (78%)",
            )),
        Choice("subColor", getString(R.string.subtitle_color), getString(R.string.subtitle_color_hint),
            listOf("white" to getString(R.string.color_white), "gray" to getString(R.string.color_gray),
                "yellow" to getString(R.string.color_yellow),
                "cyan" to getString(R.string.color_cyan), "cream" to getString(R.string.color_cream),
                "warm_white" to getString(R.string.color_warm_white))),
        Choice("subBackground", getString(R.string.subtitle_background), getString(R.string.subtitle_background_hint), onOff()),
    ) }

    private lateinit var groups: LinearLayout
    private lateinit var detailRows: LinearLayout
    private lateinit var rowsScroll: ScrollView
    private lateinit var detailTitle: TextView
    private lateinit var hint: TextView
    private lateinit var profileName: TextView
    private lateinit var avatar: TextView
    private val groupViews = mutableMapOf<Group, View>()
    private val groupDots = mutableMapOf<Group, TextView>()
    private val groupLabels = mutableMapOf<Group, TextView>()
    private val groupBadges = mutableMapOf<Group, View>()
    private val choiceRows = mutableSetOf<View>()
    private val refresh = mutableListOf<() -> Unit>()
    private var selectedGroup: Group? = null
    private var reopenGroup: Group? = null
    private var firstDetail: View? = null
    private var addonValue: TextView? = null
    private val prefs by lazy { getSharedPreferences("settings", MODE_PRIVATE) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        Settings.hdrPref(this) // migrate the old HDR switch before any row reads it
        Settings.subPref(this) // migrate the old subtitles switch before any row reads it
        val width = resources.displayMetrics.widthPixels / resources.displayMetrics.density
        val height = resources.displayMetrics.heightPixels / resources.displayMetrics.density
        val padX = minOf(48f, width * 0.045f)
        val headerTop = minOf(24f, height * 0.04f)
        val headerH = minOf(40f, height * 0.12f)
        val bodyTop = headerTop + headerH + minOf(20f, height * 0.04f)
        val groupW = minOf(200f, width * 0.30f)
        val gapX = minOf(28f, width * 0.03f)
        val detailLeft = padX + groupW + gapX
        val detailW = maxOf(150f, width - detailLeft - padX)
        val bodyH = maxOf(120f, height - bodyTop - minOf(20f, height * 0.03f))
        val root = FrameLayout(this).apply { setBackgroundColor(bgColor); clipChildren = false; clipToPadding = false }

        val header = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        avatar = text(Profiles.active(this)?.name?.take(1)?.uppercase() ?: "V", BODY, bold = true, color = TUNGSTEN).apply {
            gravity = Gravity.CENTER
            background = glass(15)
        }
        header.addView(avatar, LinearLayout.LayoutParams(dp(30), dp(30)))
        header.addView(text(R.string.settings_title, SERIF_TITLE, serif = true), LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(12) })
        profileName = text("", SMALL, color = TEXT_3).apply { setPadding(dp(14), dp(8), 0, 0) }
        header.addView(profileName)
        header.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        header.addView(android.widget.TextClock(this).apply {
            format12Hour = "h:mm a"
            format24Hour = "HH:mm"
            textSize = SMALL
            setTextColor(TEXT_2)
            typeface = text("", SMALL).typeface
        })
        root.addView(header, FrameLayout.LayoutParams(-1, dp(headerH.toInt()), Gravity.TOP).apply {
            leftMargin = dp(padX.toInt()); rightMargin = dp(padX.toInt()); topMargin = dp(headerTop.toInt())
        })

        groups = column(Gravity.START).apply {
            setPadding(dp(7), dp(9), dp(7), dp(9))
        }
        Group.entries.forEach { group ->
            if (group == Group.STORAGE) groups.addView(View(this).apply { setBackgroundColor(GLASS_EDGE) },
                LinearLayout.LayoutParams(-1, dp(1)).apply { setMargins(dp(6), dp(8), dp(6), dp(8)) })
            addGroup(group)
        }
        val groupsScroll = ScrollView(this).apply {
            isVerticalScrollBarEnabled = false
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS
            background = glassOver(this, 14)
            addView(groups, FrameLayout.LayoutParams(-1, -2))
        }
        root.addView(groupsScroll, FrameLayout.LayoutParams(dp(groupW.toInt()), dp(bodyH.toInt()), Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(padX.toInt()); topMargin = dp(bodyTop.toInt())
        })

        detailTitle = text("", BODY, bold = true).apply { setPadding(dp(12), 0, 0, 0) }
        detailRows = column(Gravity.START)
        // A long group (Profile) scrolls in its own space: drawn past it, rows ran over the group's title and pushed the
        // help off the screen. The padding keeps room for the focused row's glow inside that space.
        val rowsMax = dp(maxOf(80f, bodyH - minOf(76f, bodyH * 0.28f)).toInt())
        rowsScroll = object : ScrollView(this) {
            override fun onMeasure(widthSpec: Int, heightSpec: Int) =
                super.onMeasure(widthSpec, MeasureSpec.makeMeasureSpec(rowsMax, MeasureSpec.AT_MOST))
        }.apply {
            isVerticalScrollBarEnabled = false
            isFocusable = false
            isFocusableInTouchMode = false
            descendantFocusability = android.view.ViewGroup.FOCUS_AFTER_DESCENDANTS
            clipToPadding = false
            setPadding(dp(12), dp(6), dp(12), dp(12))
            // Its parent lets children draw past it (the glow), so the frame clips the rows itself.
            outlineProvider = android.view.ViewOutlineProvider.BOUNDS
            clipToOutline = true
            addView(detailRows)
        }
        hint = text("", SMALL, color = TEXT_2).onArt().apply { setPadding(dp(12), 0, dp(20), 0) }
        // The help follows the rows, so a long group (Streams has six) never runs under it.
        val detail = column(Gravity.START).apply {
            clipChildren = false
            addView(detailTitle, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(3) })
            addView(rowsScroll, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(4); marginStart = -dp(12); marginEnd = -dp(12) })
            addView(hint, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(8) })
        }
        root.addView(detail, FrameLayout.LayoutParams(dp(detailW.toInt()), dp(bodyH.toInt()), Gravity.TOP or Gravity.START).apply {
            leftMargin = dp(detailLeft.toInt()); topMargin = dp(bodyTop.toInt())
        })
        window.setBackgroundDrawable(null)
        setContentView(root)
        profileName.text = Profiles.active(this)?.name?.let { getString(R.string.settings_profile_name, it) } ?: ""
        // Rebuilt for a new Text and poster size: back on the same page, on the row that changed it.
        val reopened = savedInstanceState?.getString("group")?.let { name -> Group.entries.firstOrNull { it.name == name } }
        val start = reopened ?: Group.STREAMS
        showGroup(start)
        // Now, not posted: otherwise Android gives first focus to the Streams button, and focus on a page button opens it.
        groupViews[start]?.requestFocus()
        if (reopened != null) detailRows.post { firstDetail?.requestFocus() }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        // The page the size was changed on: focus moving during the rebuild can select another one first.
        (reopenGroup ?: selectedGroup)?.let { outState.putString("group", it.name) }
    }

    override fun onResume() {
        super.onResume()
        groupBadges[Group.ABOUT]?.visibility = if (Updates.hasUpdate(this)) View.VISIBLE else View.GONE
        if (::profileName.isInitialized) {
            val name = Profiles.active(this)?.name
            profileName.text = name?.let { getString(R.string.settings_profile_name, it) } ?: ""
            avatar.text = name?.take(1)?.uppercase() ?: "V"
            refresh.forEach { it() }
        }
        val key = authKey ?: return
        background({ Stremio.addons(key).size }) { result ->
            addonValue?.text = installed(result.getOrNull(), R.string.addons_unavailable)
        }
    }

    private fun installed(count: Int?, otherwise: Int) =
        (count?.let { getString(R.string.addons_installed, it) } ?: getString(otherwise)) + "  ›"

    override fun dispatchKeyEvent(event: android.view.KeyEvent): Boolean {
        if (event.action == android.view.KeyEvent.ACTION_DOWN) {
            if (event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_RIGHT &&
                groupViews.values.any { it.hasFocus() }) {
                if (firstDetail?.requestFocus() == true) return true
            }
            if (event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_LEFT &&
                currentFocus?.let { isInside(it, detailRows) && it !in choiceRows } == true) {
                if (selectedGroup?.let { groupViews[it]?.requestFocus() } == true) return true
            }
            // The rows end where they end: Down past the last one stays put instead of falling into the group list.
            if (event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN && detailRows.childCount > 0 &&
                currentFocus === detailRows.getChildAt(detailRows.childCount - 1)) return true
            if (event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_UP &&
                currentFocus === groupViews[Group.entries.first()]) return true
            if (event.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN &&
                currentFocus === groupViews[Group.entries.last()]) return true
            if (event.keyCode == android.view.KeyEvent.KEYCODE_BACK &&
                currentFocus?.let { isInside(it, detailRows) } == true) {
                if (selectedGroup?.let { groupViews[it]?.requestFocus() } == true) return true
            }
        }
        return super.dispatchKeyEvent(event)
    }

    private fun addGroup(group: Group) {
        val dot = text("•", SMALL, color = TUNGSTEN).apply { gravity = Gravity.CENTER; visibility = View.INVISIBLE }
        val icon = ImageView(this).apply {
            setImageResource(group.icon)
            imageTintList = ColorStateList.valueOf(TEXT_3)
        }
        val label = text(group.words, BODY, bold = true, color = TEXT_2)
        val badge = View(this).apply {
            background = rounded(TUNGSTEN, 3)
            visibility = if (group == Group.ABOUT && Updates.hasUpdate(this@SettingsActivity)) View.VISIBLE else View.GONE
        }
        val row = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(dot, LinearLayout.LayoutParams(dp(10), -1))
            addView(icon, LinearLayout.LayoutParams(dp(14), dp(14)).apply { marginStart = dp(4) })
            addView(label, LinearLayout.LayoutParams(0, -2, 1f).apply { marginStart = dp(10) })
            addView(badge, LinearLayout.LayoutParams(dp(6), dp(6)).apply { marginEnd = dp(8) })
            setPadding(dp(2), 0, dp(4), 0)
            rowFocus(8, rest = { if (selectedGroup == group) tile(8) else null }) { has ->
                if (has) showGroup(group)
            }
            setOnClickListener { showGroup(group); firstDetail?.requestFocus() }
        }
        groupViews[group] = row
        groupDots[group] = dot
        groupLabels[group] = label
        groupBadges[group] = badge
        groups.addView(row, LinearLayout.LayoutParams(-1, dp(34)).apply { bottomMargin = dp(1) })
    }

    private fun showGroup(group: Group, force: Boolean = false) {
        if (!force && selectedGroup == group && detailRows.childCount > 0) return
        selectedGroup = group
        groupViews.forEach { (item, view) ->
            groupDots[item]?.visibility = if (item == group) View.VISIBLE else View.INVISIBLE
            groupLabels[item]?.setTextColor(if (item == group) TEXT else if (item == Group.STORAGE || item == Group.ABOUT) TEXT_3 else TEXT_2)
            if (!view.hasFocus()) view.background = if (item == group) tile(8) else null
        }
        detailTitle.text = getString(group.words)
        detailRows.removeAllViews()
        rowsScroll.scrollTo(0, 0)
        choiceRows.clear()
        refresh.clear()
        firstDetail = null
        addonValue = null
        hint.text = getString(when (group) {
            Group.STREAMS -> R.string.hint_streams
            Group.PICTURE -> R.string.hint_picture
            Group.SUBTITLES -> R.string.hint_subtitles
            Group.ADDONS -> R.string.hint_addons
            Group.PROFILE -> R.string.hint_profile
            Group.LANGUAGE -> R.string.hint_language
            Group.STORAGE -> R.string.hint_storage
            Group.ABOUT -> R.string.hint_about
        })
        when (group) {
            Group.STREAMS -> {
                presetRow()
                streaming.forEach(::choiceRow)
                Profiles.active(this)?.let { me ->
                    lateinit var value: TextView
                    value = actionRow(getString(R.string.share_streams), if (Profiles.sharesStreams(this, me.id)) on else off,
                        getString(R.string.share_streams_hint)) {
                        val shares = !Profiles.sharesStreams(this, me.id)
                        Profiles.setSharesStreams(this, me.id, shares)
                        value.text = (if (shares) on else off) + "  ›"
                    }
                }
                Profiles.streamLenders(this).forEach { lender ->
                    val value = actionRow(getString(R.string.shared_by, lender.name), "…",
                        getString(R.string.shared_by_hint, lender.name)) {}
                    background({ (Stremio.savedAddons(lender.authKey) ?: Stremio.addons(lender.authKey)).filter { it.shareable } }) { result ->
                        value.text = result.getOrNull()?.map { addonShortName(it.name) }?.ifEmpty { null }?.joinToString(", ")
                            ?: getString(if (result.isSuccess) R.string.no_stream_addons else R.string.load_failed)
                    }
                }
                actionRow(getString(R.string.more_filters), "", getString(R.string.more_filters_hint)) {
                    choose(getString(R.string.more_filters), listOf(getString(R.string.action_ok)), getString(R.string.more_filters_desc)) {}
                }
            }
            Group.PICTURE -> {
                val curScale = Settings.uiScalePercent(this)
                fun uiScaleLabel(pct: Int) = if (pct == 100) getString(R.string.ui_size_normal) else "$pct%"
                actionRow(getString(R.string.ui_size), uiScaleLabel(curScale), getString(R.string.ui_size_hint)) {
                    val steps = Settings.UI_SCALE_STEPS
                    val labels = steps.map(::uiScaleLabel)
                    val checked = steps.indexOf(curScale).coerceAtLeast(0)
                    choose(getString(R.string.ui_size), labels, getString(R.string.ui_size_hint), checked = checked) { i ->
                        val picked = steps[i]
                        if (picked != curScale) {
                            Settings.setUiScalePercent(this, picked)
                            reopenGroup = selectedGroup
                            main.post { recreate() }
                        }
                    }
                }
                pictureAndSound.forEach(::choiceRow)
                languageRow("audioLang", getString(R.string.audio_language), getString(R.string.audio_language_hint))
                languageRow("audioFallback", getString(R.string.audio_fallback), getString(R.string.audio_fallback_hint), R.string.state_off)
                dubbed.forEach(::choiceRow)
            }
            Group.SUBTITLES -> {
                subtitles.forEach(::choiceRow)
                subLanguagesRow(getString(R.string.subtitle_language), getString(R.string.subtitle_language_hint))
                subtitleLooks.forEach(::choiceRow)
            }
            Group.ADDONS -> {
                actionRow(getString(R.string.my_addons), "…", getString(R.string.my_addons_hint)) {
                    if (authKey != null) startActivity(Intent(this, AddonsActivity::class.java))
                }.also { addonValue = it }
                actionRow(getString(R.string.reload_addons), "", getString(R.string.reload_addons_hint)) {
                    val key = authKey ?: return@actionRow
                    addonValue?.text = getString(R.string.reloading)
                    background({ Stremio.addons(key, refresh = true).size }) { result ->
                        addonValue?.text = installed(result.getOrNull(), R.string.reload_failed)
                    }
                }
                val key = authKey
                if (key != null) background({ Stremio.addons(key).size }) { result ->
                    addonValue?.text = installed(result.getOrNull(), R.string.addons_unavailable)
                }
            }
            Group.PROFILE -> {
                actionRow(getString(R.string.menu_switch_profile), "", getString(R.string.switch_profile_hint)) {
                    startActivity(Intent(this, ProfilesActivity::class.java).putExtra("pick", true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                }
                actionRow(getString(R.string.manage_profiles), "", getString(R.string.manage_profiles_hint)) {
                    startActivity(Intent(this, ProfilesActivity::class.java).putExtra("pick", true)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                }
                var hiddenValue: TextView? = null
                fun count() { hiddenValue?.text = "${Settings.hidden(this).length()}  ›" }
                hiddenValue = actionRow(getString(R.string.hidden_continue), "", getString(R.string.hidden_continue_hint)) {
                    unhideMenu(::count)
                }
                count()
                var hiddenRowsValue: TextView? = null
                fun countRows() { hiddenRowsValue?.text = "${Settings.hiddenRows(this).size}  ›" }
                hiddenRowsValue = actionRow(getString(R.string.hidden_rows), "", getString(R.string.hidden_rows_hint)) {
                    unhideRowsMenu(::countRows)
                }
                countRows()
                choiceRow(Choice("startTab", getString(R.string.default_tab), getString(R.string.default_tab_hint),
                    listOf("home" to getString(R.string.tab_home), "movies" to getString(R.string.tab_movies),
                        "shows" to getString(R.string.tab_shows), "library" to getString(R.string.tab_my_list)), perProfile = true))
                lateinit var tabsValue: TextView
                tabsValue = actionRow(getString(R.string.tabs), "…", getString(R.string.tabs_hint), perProfile = true) {
                    tabsMenu { tabs -> tabsValue.text = tabsSummary(tabs) + "  ›" }
                }
                withTabs { tabs -> tabsValue.text = tabsSummary(tabs) + "  ›" }
                choiceRow(Choice("featuredHome", getString(R.string.featured_home), getString(R.string.featured_home_hint),
                    listOf(false to off, true to on), perProfile = true))
                choiceRow(Choice("blurThumbnails", getString(R.string.blur_thumbnails), getString(R.string.blur_thumbnails_hint),
                    listOf(false to off, true to on), perProfile = true))
                choiceRow(Choice("oledMode", getString(R.string.oled_mode), getString(R.string.oled_mode_hint), offOn()))
                choiceRow(Choice("ratings", getString(R.string.ratings_source), getString(R.string.ratings_source_hint),
                    listOf("imdb" to "IMDb", "letterboxd" to LETTERBOXD, "both" to getString(R.string.ratings_both), "off" to off)))
                choiceRow(Choice("posterRatings", getString(dev.vesper.core.R.string.poster_ratings),
                    getString(dev.vesper.core.R.string.poster_ratings_hint), onOff()))
                choiceRow(Choice("episodeBadges", getString(R.string.episode_badges), getString(R.string.episode_badges_hint),
                    listOf("aired" to getString(R.string.episode_badges_aired), "season" to getString(R.string.episode_badges_season), "off" to off)))
                lateinit var keyValue: TextView
                fun keyState() = getString(if (Settings.mdblistKey(this).isEmpty()) R.string.key_not_set else R.string.key_set)
                keyValue = actionRow(getString(R.string.mdblist_key), keyState(), getString(R.string.mdblist_key_hint)) {
                    askOnPhone(R.string.mdblist_key, initial = Settings.mdblistKey(this)) { typed ->
                        val trimmed = typed.trim()
                        if (trimmed.isEmpty()) {
                            Settings.setMdblistKey(this, "")
                            forgetLetterboxd()
                            keyValue.text = keyState() + "  ›"
                            return@askOnPhone
                        }
                        background({
                            val raw = Http.get(
                                "https://api.mdblist.com/imdb/movie/tt0111161?apikey=${android.net.Uri.encode(trimmed)}",
                                timeoutMs = 6_000,
                            )
                            !org.json.JSONObject(raw).has("error")
                        }) { res ->
                            if (res.getOrNull() == true) {
                                Settings.setMdblistKey(this, trimmed)
                                forgetLetterboxd()
                                keyValue.text = keyState() + "  ›"
                                android.widget.Toast.makeText(this, getString(R.string.mdblist_key_verified), android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(this, getString(R.string.mdblist_key_invalid), android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
                lateinit var tmdbKeyValue: TextView
                fun tmdbKeyState() = getString(if (Settings.tmdbKey(this).isEmpty()) R.string.key_not_set else R.string.key_set)
                tmdbKeyValue = actionRow(getString(R.string.tmdb_key), tmdbKeyState(), getString(R.string.tmdb_key_hint)) {
                    askOnPhone(R.string.tmdb_key, initial = Settings.tmdbKey(this)) { typed ->
                        val trimmed = typed.trim()
                        if (trimmed.isEmpty()) {
                            Settings.setTmdbKey(this, "")
                            tmdbKeyValue.text = tmdbKeyState() + "  ›"
                            return@askOnPhone
                        }
                        background({ Tmdb.verifyApiKey(trimmed) }) { res ->
                            if (res.getOrNull() == true) {
                                Settings.setTmdbKey(this, trimmed)
                                tmdbKeyValue.text = tmdbKeyState() + "  ›"
                                android.widget.Toast.makeText(this, getString(R.string.tmdb_key_verified), android.widget.Toast.LENGTH_SHORT).show()
                            } else {
                                android.widget.Toast.makeText(this, getString(R.string.tmdb_key_invalid), android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    }
                }
            }
            Group.LANGUAGE -> {
                appLanguageRow()
                metadataLanguageRow()
            }
            Group.STORAGE -> actionRow(getString(R.string.clear_storage), "", getString(R.string.clear_storage_hint)) {
                choose(getString(R.string.clear_storage_title), listOf(getString(R.string.action_cancel), getString(R.string.action_clear)),
                    getString(R.string.clear_storage_desc)) { choice ->
                    if (choice != 1) return@choose
                    // Clearing removes every profile, so a PIN-locked one asks for its PIN first, as removing it does.
                    if (Profiles.all(this).none { it.pin != null }) clearStorage() else askPinToClear()
                }
            }
            Group.ABOUT -> {
                detailRows.addView(brand(SERIF_TITLE), LinearLayout.LayoutParams(-2, -2).apply {
                    marginStart = dp(12); bottomMargin = dp(14)
                })
                actionRow("Vesper", getString(R.string.version, Updates.mine(this)), getString(R.string.about_hint)) {
                    choose("Vesper", listOf(getString(R.string.action_ok)), getString(R.string.about_desc) + "\n\n" + getString(R.string.tmdb_notice)) {}
                }
                actionRow(getString(R.string.whats_new), getString(R.string.version, Updates.mine(this)), getString(R.string.whats_new_hint)) { whatsNew() }
                // Only while a crash waits to be sent: answered "No" on Home, or the send failed.
                if (Crashes.sendable(this)) actionRow(getString(R.string.report_send), "", getString(R.string.report_send_hint)) {
                    sendReport { showGroup(Group.ABOUT) }
                }
                var found: Updates.Release? = null
                val value = actionRow(getString(R.string.updates), getString(R.string.updates_checking), getString(R.string.updates_hint)) {
                    found?.let(::installUpdate) ?: showGroup(Group.ABOUT)
                }
                background({ Updates.latest(applicationContext) }) { r ->
                    val release = r.getOrNull()
                    found = release?.takeIf { newerVersion(it.version, Updates.mine(this)) }
                    groupBadges[Group.ABOUT]?.visibility = if (found != null) View.VISIBLE else View.GONE
                    value.text = when {
                        found != null -> getString(R.string.updates_install, found!!.version)
                        release == null -> getString(R.string.updates_check_failed)
                        else -> getString(R.string.updates_up_to_date)
                    }
                }
            }
        }
    }

    private fun settingRow(label: String, value: View, help: String, perProfile: Boolean = false,
                           focus: (Boolean) -> Unit = {}, click: () -> Unit): View {
        val line = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(text(label, BODY, bold = true), LinearLayout.LayoutParams(-2, -2))
            if (perProfile) addView(text(getString(R.string.this_profile).uppercase(), 8f, color = TUNGSTEN).apply {
                setPadding(dp(5), dp(2), dp(5), dp(2))
                background = glass(6)
            }, LinearLayout.LayoutParams(-2, -2).apply { marginStart = dp(8) })
            addView(View(this@SettingsActivity), LinearLayout.LayoutParams(0, 1, 1f))
            addView(value, LinearLayout.LayoutParams(-2, -2))
            setPadding(dp(12), 0, dp(12), 0)
        }
        val row = FrameLayout(this).apply {
            addView(line, FrameLayout.LayoutParams(-1, -1))
            rowFocus(9) { has ->
                if (has) hint.text = help
                elevation = if (has) dp(8).toFloat() else 0f
                if (has && android.os.Build.VERSION.SDK_INT >= 28) outlineSpotShadowColor = TUNGSTEN_GLOW
                focus(has)
            }
            setOnClickListener { click() }
        }
        detailRows.addView(row, LinearLayout.LayoutParams(-1, dp(42)))
        if (firstDetail == null) firstDetail = row
        return row
    }

    /** The titles hidden from Continue Watching; OK on one puts it back with its resume point, here and in Stremio. */
    private fun unhideMenu(done: () -> Unit) {
        val all = Settings.hidden(this)
        val ids = all.keys().asSequence().toList()
        if (ids.isEmpty()) return choose(getString(R.string.nothing_hidden), listOf(getString(R.string.action_ok)), getString(R.string.nothing_hidden_desc)) {}
        val key = authKey ?: return
        choose(getString(R.string.hidden_continue), ids.map { all.getJSONObject(it).optString("name", it) }, getString(R.string.unhide_title_hint)) { i ->
            val id = ids[i]
            background({
                val item = Stremio.library(key, listOf(id)).firstOrNull() ?: error("not in the library")
                Library.unhide(item, all.getJSONObject(id).optLong("timeOffset"))
                Stremio.saveLibrary(key, listOf(item))
            }) { result ->
                result.fold({
                    all.remove(id)
                    Settings.setHidden(this, all)
                    done()
                }) { choose(getString(R.string.unhide_failed), listOf(getString(R.string.action_ok)), getString(R.string.check_connection)) {} }
            }
        }
    }

    /** This profile's tabs after Home, in its order; its add-ons say whether Live and their own tabs (Trakt…) exist. */
    private fun withTabs(then: (List<String>) -> Unit) {
        val key = authKey ?: return
        background({
            val addons = runCatching { Stremio.addons(key) }.getOrElse { Stremio.savedAddons(key).orEmpty() }
            tabsFor(addons.flatMap { a -> a.catalogs.map { it.type } })
        }) { result ->
            then(orderTabs(Settings.tabOrder(this), result.getOrElse { tabsFor(emptyList()) }))
        }
    }

    private fun tabsSummary(tabs: List<String>) = getString(R.string.tabs_count, tabs.count { Settings.tabShown(this, it) }, tabs.size)

    private fun tabName(id: String) = when (id) {
        "discover" -> getString(R.string.tab_discover)
        "shows" -> getString(R.string.tab_shows)
        "movies" -> getString(R.string.tab_movies)
        "live" -> getString(R.string.tab_live)
        "library" -> getString(R.string.tab_my_list)
        else -> typeTabName(this, id.removePrefix("type:"))
    }

    /**
     * Settings › Tabs: the tabs after Home, left to right as in the top bar. OK on one shows or hides it, or moves it a
     * place; the list then opens again on that tab, so moving it several places is OK, OK, OK.
     */
    private fun tabsMenu(focus: Int = 0, done: (List<String>) -> Unit): Unit = withTabs { tabs ->
        choose(getString(R.string.tabs), tabs.map { "${tabName(it)}  ·  ${if (Settings.tabShown(this, it)) on else off}" },
            getString(R.string.tabs_desc), focus = focus.coerceIn(0, tabs.lastIndex)) { i ->
            val id = tabs[i]
            val shown = Settings.tabShown(this, id)
            fun move(to: Int) {
                val reordered = tabs.toMutableList().apply { add(to, removeAt(i)) }
                Settings.setTabOrder(this, saveTabOrder(Settings.tabOrder(this), reordered))
            }
            val actions = listOfNotNull(
                getString(if (shown) R.string.tab_hide else R.string.tab_show) to { Settings.setTabShown(this, id, !shown); i },
                if (i > 0) getString(R.string.tab_move_left) to { move(i - 1); i - 1 } else null,
                if (i < tabs.lastIndex) getString(R.string.tab_move_right) to { move(i + 1); i + 1 } else null,
            )
            choose(tabName(id), actions.map { it.first }) { a ->
                val at = actions[a].second()
                withTabs(done)
                tabsMenu(at, done)
            }
        }
    }

    /** The catalog rows hidden from home, movies or shows; OK on one puts it back. */
    private fun unhideRowsMenu(done: () -> Unit) {
        val all = Settings.hiddenRows(this).toList().sorted()
        if (all.isEmpty()) return choose(getString(R.string.no_hidden_rows), listOf(getString(R.string.action_ok)), getString(R.string.no_hidden_rows_desc)) {}
        choose(getString(R.string.hidden_rows), all, getString(R.string.unhide_row_hint)) { i ->
            Settings.unhideRow(this, all[i])
            done()
        }
    }

    private fun actionRow(label: String, value: String, help: String, perProfile: Boolean = false, click: () -> Unit): TextView {
        val display = text(if (value.isEmpty()) "›" else "$value  ›", BODY, color = TEXT_2)
        settingRow(label, display, help, perProfile, focus = { display.setTextColor(if (it) TUNGSTEN else TEXT_2) }, click = click)
        return display
    }

    private fun key(c: Choice) = if (c.perProfile) Settings.profileKey(this, c.key) else c.key
    private fun stored(c: Choice): Any = when (val default = c.values[0].first) {
        is Boolean -> prefs.getBoolean(key(c), default)
        is String -> prefs.getString(key(c), default).orEmpty()
        else -> prefs.getInt(key(c), default as Int)
    }
    private fun store(c: Choice, value: Any) = prefs.edit().apply {
        when (value) {
            is Boolean -> putBoolean(key(c), value)
            is String -> putString(key(c), value)
            else -> putInt(key(c), value as Int)
        }
    }.apply().also {
        when (c.key) {
            "uiScale" -> { reopenGroup = selectedGroup; main.post { recreate() } } // the new size shows at once
            "oledMode" -> {
                Settings.setOledMode(this, value as Boolean)
                reopenGroup = selectedGroup
                main.post { recreate() }
            }
        }
    }
    private fun choice(key: String) = (streaming + pictureAndSound).first { it.key == key }

    private fun choiceRow(c: Choice) {
        fun current() = c.values.indexOfFirst { it.first == stored(c) }.coerceAtLeast(0)
        // A switch only where the choice is On or Off; "Best source / Show sources" is a choice with words.
        val isSwitch = c.values.map { it.second }.toSet() == setOf(on, off)
        val words = text("", BODY, color = TEXT_2)
        val track = FrameLayout(this).apply { background = rounded(GLASS_EDGE, 9) }
        val knob = View(this)
        if (isSwitch) track.addView(knob)
        val value = if (isSwitch) LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL
            addView(words, LinearLayout.LayoutParams(-2, -2).apply { marginEnd = dp(8) })
            addView(track, LinearLayout.LayoutParams(dp(32), dp(17)))
        } else words
        var focused = false
        fun draw() {
            val index = current()
            val on = isSwitch && (c.values[index].first == true || c.values[index].second == this@SettingsActivity.on)
            words.setTextColor(if (focused) TEXT else TEXT_2)
            words.text = if (isSwitch) c.values[index].second
                else if (focused) "‹  " + c.values[index].second + "  ›" else c.values[index].second
            if (isSwitch) {
                track.background = rounded(if (on) TUNGSTEN else GLASS_EDGE, 9)
                knob.background = rounded(if (on) BASE else TEXT_2, 7)
                knob.layoutParams = FrameLayout.LayoutParams(dp(13), dp(13),
                    Gravity.CENTER_VERTICAL or (if (on) Gravity.END else Gravity.START)).apply {
                    leftMargin = dp(2); rightMargin = dp(2)
                }
            }
        }
        fun shift(by: Int) {
            val next = nextSettingIndex(current(), c.values.size, by)
            store(c, c.values[next].first)
            refresh.forEach { it() }
        }
        val row = settingRow(c.label, value, c.hint, c.perProfile, focus = { has -> focused = has; draw() }) { shift(1) }
        choiceRows += row
        row.setOnKeyListener { _, code, event ->
            if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT || code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT)) {
                shift(if (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                true
            } else false
        }
        refresh += ::draw
        draw()
    }

    /** A language for this profile, picked from a list (too many to step through with Left and Right). */
    private fun languageRow(key: String, label: String, help: String, emptyLabel: Int = R.string.tv_language) {
        val codes = listOf("") + Languages.all
        // Audio language was once shared by every profile: that pick stands until this profile makes its own.
        fun current() = if (key == "audioFallback") Settings.fallbackAudio(this)
            else prefs.getString(Settings.profileKey(this, key), if (key == "audioLang") prefs.getString(key, "") else "").orEmpty()
        fun name(code: String) = if (code.isEmpty()) getString(emptyLabel) else Languages.name(code)
        val value = text("", BODY, color = TEXT_2)
        fun draw() { value.text = name(current()) + "  ›" }
        settingRow(label, value, help, perProfile = true, focus = { value.setTextColor(if (it) TUNGSTEN else TEXT_2) }) {
            choose(label, codes.map(::name), checked = codes.indexOf(current()).coerceAtLeast(0)) { i ->
                prefs.edit().putString(Settings.profileKey(this, key), codes[i]).apply()
                refresh.forEach { it() }
            }
        }
        refresh += ::draw
        draw()
    }

    /** Multi-select preferred subtitle languages for this profile in priority order (keeps at least 1 selected). */
    private fun subLanguagesRow(label: String, help: String) {
        val value = text("", BODY, color = TEXT_2)
        fun current() = Settings.subtitleLanguages(this)
        fun draw() {
            value.text = current().joinToString(", ") { Languages.name(it) } + "  ›"
        }
        fun openPicker(focus: Int = 0) {
            val selected = current()
            val codes = (selected + listOf("en", "ko", "fr") + Languages.all).distinct()
            val labels = codes.map { code ->
                val selIdx = selected.indexOf(code)
                if (selIdx >= 0) "✓ ${selIdx + 1}. ${Languages.name(code)}" else "      ${Languages.name(code)}"
            }
            choose(label, labels, focus = focus.coerceIn(0, codes.lastIndex)) { i ->
                val picked = codes[i]
                val selIdx = selected.indexOf(picked)
                if (selIdx < 0) {
                    Settings.setSubtitleLanguages(this, selected + picked)
                    refresh.forEach { it() }
                    openPicker(focus = i)
                } else {
                    val actions = buildList {
                        if (selIdx > 0) {
                            add(getString(R.string.addons_move_up) to {
                                val next = selected.toMutableList()
                                next[selIdx] = next[selIdx - 1].also { next[selIdx - 1] = next[selIdx] }
                                Settings.setSubtitleLanguages(this@SettingsActivity, next)
                                selIdx - 1
                            })
                        }
                        if (selIdx < selected.lastIndex) {
                            add(getString(R.string.addons_move_down) to {
                                val next = selected.toMutableList()
                                next[selIdx] = next[selIdx + 1].also { next[selIdx + 1] = next[selIdx] }
                                Settings.setSubtitleLanguages(this@SettingsActivity, next)
                                selIdx + 1
                            })
                        }
                        if (selected.size > 1) {
                            add(getString(R.string.action_remove) to {
                                Settings.setSubtitleLanguages(this@SettingsActivity, selected.filterNot { it == picked })
                                selIdx.coerceAtLeast(0)
                            })
                        }
                    }
                    if (actions.isEmpty()) {
                        openPicker(focus = i)
                    } else {
                        choose(Languages.name(picked), actions.map { it.first }) { a ->
                            val nextFocus = actions[a].second()
                            refresh.forEach { it() }
                            openPicker(focus = nextFocus)
                        }
                    }
                }
            }
        }
        settingRow(label, value, help, perProfile = true, focus = { value.setTextColor(if (it) TUNGSTEN else TEXT_2) }) {
            openPicker(0)
        }
        refresh += ::draw
        draw()
    }

    private fun presetRow() {
        val value = text("", BODY, color = TEXT_2)
        fun current() = PRESETS.indexOfFirst { (_, rows) -> rows.all { (key, v) -> stored(choice(key)) == v } }
        var focused = false
        fun draw() { value.text = (if (focused) "‹  " else "") + getString(PRESETS.getOrNull(current())?.first ?: R.string.custom) + (if (focused) "  ›" else "") }
        fun shift(by: Int) {
            val next = nextSettingIndex(current(), PRESETS.size, by)
            PRESETS[next].second.forEach { (key, v) -> store(choice(key), v) }
            refresh.forEach { it() }
        }
        val row = settingRow(getString(R.string.source_choice), value, getString(R.string.source_choice_hint),
            focus = { has -> focused = has; draw() }) { shift(1) }
        choiceRows += row
        row.setOnKeyListener { _, code, event ->
            if (event.action == android.view.KeyEvent.ACTION_DOWN &&
                (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT || code == android.view.KeyEvent.KEYCODE_DPAD_RIGHT)) {
                shift(if (code == android.view.KeyEvent.KEYCODE_DPAD_LEFT) -1 else 1)
                true
            } else false
        }
        refresh += ::draw
        draw()
    }

    /**
     * The language Vesper shows, picked here so TVs without Android 13's per-app language page (Fire OS, Android 8–12)
     * can change it too. Each language is named in its own words, so anyone can find theirs.
     */
    private fun appLanguageRow() {
        val current = Settings.appLanguage(this)
        val system = android.content.res.Resources.getSystem().configuration
        @Suppress("DEPRECATION") val tv = if (android.os.Build.VERSION.SDK_INT >= 24) system.locales[0] else system.locale
        val names = listOf("" to getString(R.string.tv_language_named, tv.getDisplayLanguage(tv).replaceFirstChar { it.titlecase(tv) })) +
            APP_LANGUAGES.map { tag -> tag to Locale.forLanguageTag(tag).let { it.getDisplayName(it).replaceFirstChar { c -> c.titlecase(it) } } }
        // "es-MX" picked on Android's own page is Spanish here.
        val at = names.indexOfFirst { it.first == current }.takeIf { it >= 0 }
            ?: names.indexOfFirst { it.first.isNotEmpty() && it.first.substringBefore('-') == current.substringBefore('-') }.coerceAtLeast(0)
        actionRow(getString(R.string.app_language), names[at].second, getString(R.string.app_language_hint)) {
            choose(getString(R.string.app_language), names.map { it.second }, checked = at) { i ->
                val picked = names[i].first
                if (picked == current) return@choose
                Settings.setAppLanguage(this, picked)
                // Android 13 and later redraw every screen in the new language by themselves; before that, start over.
                if (android.os.Build.VERSION.SDK_INT < 33) {
                    finishAffinity()
                    packageManager.getLaunchIntentForPackage(packageName)?.let(::startActivity)
                }
            }
        }
    }

    private fun metadataLanguageRow() {
        val followLabel = getString(R.string.setting_metadata_language_follow)
        val entries = MetadataLanguages.ALL
        val labels = entries.map { e -> if (e.tag.isEmpty()) followLabel else e.label }
        lateinit var valueView: TextView
        valueView = actionRow(
            getString(R.string.setting_metadata_language),
            MetadataLanguages.labelFor(Settings.metadataLanguage(this), followLabel),
            getString(R.string.setting_metadata_language_hint),
        ) {
            val current = Settings.metadataLanguage(this)
            val at = entries.indexOfFirst { it.tag.equals(current, ignoreCase = true) }.coerceAtLeast(0)
            choose(getString(R.string.setting_metadata_language), labels, checked = at) { i ->
                val picked = entries[i].tag
                Settings.setMetadataLanguage(this, picked)
                valueView.text = MetadataLanguages.labelFor(picked, followLabel) + "  ›"
            }
        }
    }

    private companion object {
        const val UNLOCK_TO_CLEAR = 7
        /** The languages Vesper has words for, besides English; res/xml/locales_config.xml lists the same. */
        val APP_LANGUAGES = listOf("en", "es", "pt-BR", "fr", "de", "it", "hi", "ar")
        val PRESETS = listOf(
            R.string.preset_addon_order to mapOf("release" to "", "hdrPref" to "", "maxHeight" to 0, "maxSizeGb" to 0),
            R.string.preset_best_picture to mapOf("release" to "remux", "hdrPref" to "dv", "maxHeight" to 0, "maxSizeGb" to 0),
            R.string.preset_balanced to mapOf("release" to "encode", "hdrPref" to "", "maxHeight" to 0, "maxSizeGb" to 20),
            R.string.preset_fast_start to mapOf("release" to "web", "hdrPref" to "", "maxHeight" to 1080, "maxSizeGb" to 10),
        )
    }

    @Suppress("DEPRECATION")
    private fun askPinToClear() =
        startActivityForResult(Intent(this, ProfilesActivity::class.java).putExtra(ProfilesActivity.UNLOCK, true), UNLOCK_TO_CLEAR)

    private fun clearStorage() = (getSystemService(ACTIVITY_SERVICE) as ActivityManager).clearApplicationUserData()

    @Deprecated("Activity result callback")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == UNLOCK_TO_CLEAR && resultCode == RESULT_OK) clearStorage()
    }

}
