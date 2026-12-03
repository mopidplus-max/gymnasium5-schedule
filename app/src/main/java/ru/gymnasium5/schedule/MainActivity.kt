package ru.gymnasium5.schedule

import android.app.Activity
import android.app.Dialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.text.InputType
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager
import android.widget.EditText
import android.widget.FrameLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class MainActivity : Activity() {

    private lateinit var store: ScheduleStore
    private lateinit var theme: ThemeSpec
    private var accentOverride: Int? = null
    private var accent: Int = Color.WHITE
    private var selectedDay = 0
    private var lastToday = -1

    private lateinit var background: ThemedBackgroundView
    private lateinit var contentColumn: LinearLayout
    private lateinit var content: LinearLayout
    private lateinit var dateText: TextView
    private val chipHolders = mutableListOf<ChipHolder>()
    private var statusViews: StatusViews? = null
    private var bannerKey = ""

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            refreshBanner()
            handler.postDelayed(this, 30_000L)
        }
    }

    private data class ChipHolder(
        val container: FrameLayout,
        val day: TextView,
        val date: TextView
    )

    private data class StatusViews(
        val label: TextView,
        val title: TextView,
        val detail: TextView,
        val progress: ProgressBar?
    )

    private data class Banner(
        val label: String,
        val title: String,
        val detail: String,
        val progress: Int?,
        val progressMax: Int,
        val key: String
    )

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        store = ScheduleStore(this)
        theme = Themes.byId(store.themeId)
        accentOverride = store.accent
        accent = accentOverride ?: theme.accent
        lastToday = Calendar.getInstance().dayIndex()
        selectedDay = savedInstanceState?.getInt(KEY_DAY, -1)
            ?.takeIf { it in 0..4 }
            ?: lastToday.coerceAtLeast(0)

        setupWindow()
        buildUi()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(KEY_DAY, selectedDay)
        super.onSaveInstanceState(outState)
    }

    override fun onResume() {
        super.onResume()
        val today = Calendar.getInstance().dayIndex()
        if (today >= 0 && today != lastToday && selectedDay == lastToday.coerceAtLeast(0)) {
            selectedDay = today
        }
        lastToday = today
        store.reload()
        dateText.text = headerDate()
        updateChips()
        renderContent()
        handler.removeCallbacks(tick)
        handler.postDelayed(tick, 30_000L)
        ScheduleWidget.scheduleMidnight(this)
    }

    override fun onPause() {
        handler.removeCallbacks(tick)
        super.onPause()
    }

    // ------------------------------------------------------------- window / shell

    private fun setupWindow() {
        window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
        window.statusBarColor = Color.TRANSPARENT
        window.navigationBarColor = Color.TRANSPARENT
        if (Build.VERSION.SDK_INT >= 29) {
            window.isNavigationBarContrastEnforced = false
        }
        if (Build.VERSION.SDK_INT >= 30) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.setSystemBarsAppearance(
                if (theme.dark) 0 else (
                    WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                        WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
                    ),
                WindowInsetsController.APPEARANCE_LIGHT_STATUS_BARS or
                    WindowInsetsController.APPEARANCE_LIGHT_NAVIGATION_BARS
            )
        } else {
            var flags = View.SYSTEM_UI_FLAG_LAYOUT_STABLE or
                View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
                View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            if (!theme.dark) {
                flags = flags or View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
            }
            window.decorView.systemUiVisibility = flags
        }
    }

    private fun buildUi() {
        val root = FrameLayout(this)
        background = ThemedBackgroundView(this)
        background.apply(theme, accent)
        root.addView(
            background,
            FrameLayout.LayoutParams(MATCH, MATCH)
        )

        contentColumn = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        root.addView(
            contentColumn,
            FrameLayout.LayoutParams(MATCH, MATCH)
        )

        contentColumn.addView(buildTopBar(), lp(MATCH, WRAP))
        contentColumn.addView(buildDayRow(), lp(MATCH, WRAP).apply { topMargin = dp(14) })

        val scroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(14), 0, dp(6))
        }
        scroll.addView(content, ViewGroup.LayoutParams(MATCH, WRAP))
        contentColumn.addView(scroll, lp(MATCH, 0, 1f))

        contentColumn.addView(buildBottomBar(), lp(MATCH, WRAP).apply { topMargin = dp(8) })

        contentColumn.setOnApplyWindowInsetsListener { view, insets ->
            val top: Int
            val bottom: Int
            if (Build.VERSION.SDK_INT >= 30) {
                val bars = insets.getInsets(WindowInsets.Type.systemBars())
                top = bars.top
                bottom = bars.bottom
            } else {
                @Suppress("DEPRECATION")
                top = insets.systemWindowInsetTop
                @Suppress("DEPRECATION")
                bottom = insets.systemWindowInsetBottom
            }
            view.setPadding(dp(16), top + dp(10), dp(16), bottom + dp(6))
            insets
        }
        contentColumn.requestApplyInsets()

        setContentView(root)
        renderContent()
    }

    private fun buildTopBar(): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val school = textView("МАОУ «Гимназия №5» · 2026/27", 10.5f, theme.muted, theme.bodyFont)
        school.letterSpacing = 0.06f
        val title = textView("Расписание", theme.displaySize(27f), theme.text, theme.displayFont, true)
        title.letterSpacing = 0f
        dateText = textView(headerDate(), 12.5f, theme.muted, theme.bodyFont)
        col.addView(school)
        col.addView(title, lp(WRAP, WRAP).apply { topMargin = dp(1) })
        col.addView(dateText, lp(WRAP, WRAP).apply { topMargin = dp(2) })
        row.addView(col, lp(0, WRAP, 1f))
        row.addView(iconButton(R.drawable.ic_palette, theme.muted, "Оформление") { showThemes() })
        return row
    }

    private fun buildDayRow(): View {
        val scroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_NEVER
        }
        val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val dates = weekDates()
        chipHolders.clear()

        for (i in 0..4) {
            val container = FrameLayout(this).apply {
                isClickable = true
                isFocusable = true
                background = chipDrawable(theme, accent, i == selectedDay, i == lastToday)
                foreground = ripple(accent, if (theme.pixel) 0 else minOf(theme.radius, 20))
                contentDescription = "${Days.full[i]}, ${dates[i].get(Calendar.DAY_OF_MONTH)}"
            }
            val inner = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
            }
            val day = textView(
                Days.short[i],
                if (theme.pixel) 8.5f else 12f,
                theme.text,
                theme.displayFont,
                true
            )
            val date = textView(
                dates[i].get(Calendar.DAY_OF_MONTH).toString(),
                if (theme.pixel) 8f else 11f,
                theme.muted,
                theme.bodyFont
            )
            inner.addView(day)
            inner.addView(date, lp(WRAP, WRAP).apply { topMargin = dp(2) })
            container.addView(inner, FrameLayout.LayoutParams(MATCH, MATCH))
            container.setOnClickListener {
                selectedDay = i
                updateChips()
                renderContent()
            }
            val params = lp(dp(62), dp(60))
            if (i > 0) params.leftMargin = dp(8)
            row.addView(container, params)
            chipHolders.add(ChipHolder(container, day, date))
        }
        scroll.addView(row)
        return scroll
    }

    private fun buildBottomBar(): View {
        val bar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            background = GradientDrawable().apply {
                setColor(blendOver(theme.card, theme.bgBottom).withAlpha(238))
                cornerRadius = dp(minOf(theme.radius + 2, 24)).toFloat()
                setStroke(dp(1), theme.stroke)
            }
            setPadding(dp(4), dp(4), dp(4), dp(4))
        }
        bar.addView(bottomAction(R.drawable.ic_schedule, "Звонки") { showBells() }, lp(0, dp(56), 1f))
        bar.addView(bottomAction(R.drawable.ic_palette, "Темы") { showThemes() }, lp(0, dp(56), 1f))
        bar.addView(bottomAction(R.drawable.ic_widgets, "Виджет") { showWidget() }, lp(0, dp(56), 1f))
        return bar
    }

    private fun bottomAction(iconRes: Int, label: String, onClick: () -> Unit): View {
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            isClickable = true
            isFocusable = true
            background = ripple(accent, 16)
        }
        val icon = ImageView(this).apply {
            setImageResource(iconRes)
            setColorFilter(theme.text)
        }
        col.addView(icon, lp(dp(21), dp(21)))
        val text = textView(label, 10f, theme.muted, theme.bodyFont)
        col.addView(text, lp(WRAP, WRAP).apply { topMargin = dp(2) })
        col.setOnClickListener { onClick() }
        return col
    }

    // ------------------------------------------------------------- main content

    private fun renderContent() {
        content.removeAllViews()
        val state = bannerState()
        bannerKey = state.key
        content.addView(buildBanner(state), lp(MATCH, WRAP))

        val lessons = store.lessons(selectedDay)
        content.addView(buildSectionHeader(lessons.size), lp(MATCH, WRAP).apply { topMargin = dp(16) })

        if (lessons.isEmpty()) {
            content.addView(buildEmpty(), lp(MATCH, WRAP).apply { topMargin = dp(10) })
        } else {
            val now = Calendar.getInstance()
            val today = now.dayIndex()
            val minutes = now.minutesOfDay()
            lessons.forEach { lesson ->
                val start = lesson.startMinutes()
                val end = lesson.endMinutes()
                val isNow = today == selectedDay && start != null && end != null &&
                    minutes >= start && minutes < end
                content.addView(
                    buildLessonCard(lesson, isNow),
                    lp(MATCH, WRAP).apply { bottomMargin = dp(10) }
                )
            }
        }
    }

    private fun buildSectionHeader(count: Int): View {
        val row = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val title = textView("Уроки", theme.displaySize(19f), theme.text, theme.displayFont, true)
        row.addView(title, lp(WRAP, WRAP))
        val countText = textView(
            if (count == 0) "" else "$count",
            11f,
            theme.muted,
            theme.bodyFont
        )
        row.addView(countText, lp(WRAP, WRAP).apply { leftMargin = dp(8) })
        row.addView(View(this), lp(0, 1, 1f))
        val add = TextView(this).apply {
            text = "+ Урок"
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            setTextColor(if (theme.dark) accent else accent.mix(theme.text, 0.25f))
            typeface = font(theme.bodyFont)
            setTypeface(typeface, Typeface.BOLD)
            setPadding(dp(12), dp(8), dp(12), dp(8))
            background = ripple(accent, 16)
            isClickable = true
        }
        add.setOnClickListener { showLessonEditor(null) }
        row.addView(add, lp(WRAP, WRAP))
        return row
    }

    private fun buildBanner(state: Banner): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(14), dp(13), dp(14), dp(13))
        }
        card.background = bannerDrawable()

        val top = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val label = textView(
            state.label,
            9.5f,
            bannerAccent(),
            theme.bodyFont,
            true
        ).apply { letterSpacing = 0.12f }
        val detail = textView(state.detail, 11f, theme.muted, theme.bodyFont)
        detail.gravity = Gravity.END
        top.addView(label, lp(0, WRAP, 1f))
        top.addView(detail)
        card.addView(top)

        val title = textView(
            state.title,
            theme.displaySize(19f),
            theme.text,
            theme.displayFont,
            true
        ).apply {
            maxLines = 2
            setLineSpacing(dp(2).toFloat(), 1f)
        }
        card.addView(title, lp(MATCH, WRAP).apply { topMargin = dp(4) })

        val progress = if (state.progress != null) {
            ProgressBar(this, null, android.R.attr.progressBarStyleHorizontal).apply {
                max = state.progressMax
                this.progress = state.progress
                progressTintList = ColorStateList.valueOf(accent)
                progressBackgroundTintList =
                    ColorStateList.valueOf(accent.withAlpha(45))
                minimumHeight = 0
                setPadding(0, 0, 0, 0)
            }
        } else null
        if (progress != null) {
            card.addView(progress, lp(MATCH, dp(4)).apply { topMargin = dp(10) })
        }

        statusViews = StatusViews(label, title, detail, progress)
        return card
    }

    private fun bannerDrawable(): Drawable {
        val topColor = accent.withAlpha(if (theme.dark) 52 else 38)
        val bottomColor = accent.withAlpha(if (theme.dark) 14 else 10)
        if (theme.pixel) {
            val inner = GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM, intArrayOf(topColor, bottomColor)).apply {
                setStroke(dp(1), accent.withAlpha(140))
            }
            val outer = GradientDrawable().apply {
                setColor(0xFF0B0B0B.toInt())
                setStroke(dp(2), accent.withAlpha(210))
            }
            return LayerDrawable(arrayOf(outer, inner)).apply {
                setLayerInset(1, dp(3), dp(3), dp(3), dp(3))
            }
        }
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(topColor, bottomColor)
        ).apply {
            cornerRadius = dp(minOf(theme.radius, 22)).toFloat()
            setStroke(dp(1), accent.withAlpha(70))
        }
    }

    private fun bannerAccent(): Int =
        if (theme.dark) accent else accent.mix(theme.text, 0.3f)

    private fun buildLessonCard(lesson: Lesson, isNow: Boolean): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            setPadding(dp(12), dp(12), dp(12), dp(12))
            background = cardDrawable(theme, accent, isNow)
            if (!theme.pixel) elevation = dp(2).toFloat()
            isClickable = true
            isLongClickable = true
            foreground = ripple(accent, if (theme.pixel) 0 else theme.radius)
        }

        val badge = TextView(this).apply {
            text = lesson.num.toString()
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, if (theme.pixel) 11f else 14f)
            typeface = font(theme.displayFont)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (isNow) Themes.onColor(accent) else accent)
            background = badgeDrawable(theme, accent, isNow)
        }
        card.addView(badge, lp(dp(40), dp(40)).apply { rightMargin = dp(12) })

        val middle = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val subject = textView(
            lesson.subject,
            theme.subjectSize(),
            theme.text,
            theme.subjectFont(),
            theme.style != BgStyle.MINECRAFT
        )
        subject.maxLines = if (theme.pixel) 3 else 2
        subject.ellipsize = android.text.TextUtils.TruncateAt.END
        subject.setLineSpacing(dp(1).toFloat(), 1f)
        middle.addView(subject, lp(MATCH, WRAP))

        val metaParts = mutableListOf<String>()
        if (lesson.room.isNotBlank()) {
            metaParts.add(if (lesson.room.any { it.isDigit() }) "каб. ${lesson.room}" else lesson.room)
        }
        metaParts.add("${lesson.start}–${lesson.end}")
        if (isNow) metaParts.add("сейчас")
        val meta = textView(
            metaParts.joinToString("  ·  "),
            10.5f,
            if (isNow) bannerAccent() else theme.muted,
            theme.bodyFont
        )
        meta.maxLines = 2
        middle.addView(meta, lp(MATCH, WRAP).apply { topMargin = dp(4) })
        card.addView(middle, lp(0, WRAP, 1f))

        val time = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.END
        }
        val start = textView(lesson.start, if (theme.pixel) 8f else 12.5f, theme.text, theme.bodyFont, true)
        val end = textView(lesson.end, if (theme.pixel) 7.5f else 10.5f, theme.muted, theme.bodyFont)
        time.addView(start)
        time.addView(end, lp(WRAP, WRAP).apply { topMargin = dp(2) })
        card.addView(time, lp(WRAP, WRAP).apply { leftMargin = dp(10) })

        card.setOnClickListener { showLessonEditor(lesson) }
        card.setOnLongClickListener {
            showLessonEditor(lesson)
            true
        }
        return card
    }

    private fun buildEmpty(): View {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(18), dp(26), dp(18), dp(26))
            background = cardDrawable(theme, accent, false)
        }
        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_school)
            setColorFilter(theme.muted)
        }
        card.addView(icon, lp(dp(42), dp(42)))
        val title = textView("Уроков нет", theme.displaySize(19f), theme.text, theme.displayFont, true)
        card.addView(title, lp(WRAP, WRAP).apply { topMargin = dp(8) })
        val hint = textView(
            "Нажмите «+ Урок», чтобы добавить занятие",
            12f,
            theme.muted,
            theme.bodyFont
        )
        card.addView(hint, lp(WRAP, WRAP).apply { topMargin = dp(4) })
        return card
    }

    // ------------------------------------------------------------- status banner

    private fun bannerState(): Banner {
        val lessons = store.lessons(selectedDay)
        val now = Calendar.getInstance()
        val today = now.dayIndex()
        val minutes = now.minutesOfDay()

        if (today == -1 && selectedDay == 0) {
            val count = lessons.size
            return Banner(
                label = "ВЫХОДНОЙ",
                title = "Отдыхаем",
                detail = if (count == 0) "уроков на понедельник нет" else "в понедельник $count ${plural(count)}",
                progress = null,
                progressMax = 100,
                key = "weekend"
            )
        }

        if (selectedDay != today) {
            val first = lessons.minByOrNull { it.startMinutes() ?: Int.MAX_VALUE }
            val count = lessons.size
            return Banner(
                label = "РАСПИСАНИЕ НА ДЕНЬ",
                title = if (count == 0) "Свободный день" else "$count ${plural(count)}",
                detail = if (first?.startMinutes() != null) "начало в ${first.start}" else "уроков нет",
                progress = null,
                progressMax = 100,
                key = "day$selectedDay"
            )
        }

        val current = lessons.firstOrNull {
            val s = it.startMinutes()
            val e = it.endMinutes()
            s != null && e != null && minutes >= s && minutes < e
        }
        if (current != null) {
            val s = current.startMinutes()!!
            val e = current.endMinutes()!!
            val pct = (((minutes - s).toFloat() / (e - s)) * 100f).toInt().coerceIn(0, 100)
            return Banner(
                label = "СЕЙЧАС ИДЁТ",
                title = current.subject + roomSuffix(current),
                detail = "до конца ${e - minutes} мин",
                progress = pct,
                progressMax = 100,
                key = "now${current.num}"
            )
        }

        val next = lessons
            .filter { (it.startMinutes() ?: 0) > minutes }
            .minByOrNull { it.startMinutes() ?: Int.MAX_VALUE }
        if (next != null) {
            val s = next.startMinutes()!!
            val wasLesson = lessons.any {
                val e = it.endMinutes()
                e != null && e <= minutes
            }
            return Banner(
                label = if (wasLesson) "ПЕРЕМЕНА" else "СЛЕДУЮЩИЙ УРОК",
                title = next.subject + roomSuffix(next),
                detail = gapLabel(s - minutes),
                progress = null,
                progressMax = 100,
                key = "next${next.num}"
            )
        }

        return Banner(
            label = if (lessons.isEmpty()) "СВОБОДНО" else "УРОКИ ЗАКОНЧИЛИСЬ",
            title = if (lessons.isEmpty()) "Уроков нет" else "Хорошего дня!",
            detail = if (lessons.isEmpty()) "отдыхайте" else "на сегодня всё",
            progress = null,
            progressMax = 100,
            key = "done"
        )
    }

    private fun refreshBanner() {
        val state = bannerState()
        if (state.key != bannerKey) {
            renderContent()
            return
        }
        val views = statusViews ?: return
        views.label.text = state.label
        views.title.text = state.title
        views.detail.text = state.detail
        if (views.progress != null && state.progress != null) {
            views.progress.progress = state.progress
        }
    }

    private fun roomSuffix(lesson: Lesson): String = when {
        lesson.room.isBlank() -> ""
        lesson.room.any { it.isDigit() } -> " · каб. ${lesson.room}"
        else -> " · ${lesson.room}"
    }

    private fun plural(count: Int): String = when {
        count % 10 == 1 && count % 100 != 11 -> "урок"
        count % 10 in 2..4 && count % 100 !in 12..14 -> "урока"
        else -> "уроков"
    }

    // ------------------------------------------------------------- day chips

    private fun updateChips() {
        chipHolders.forEachIndexed { i, holder ->
            val selected = i == selectedDay
            val today = i == lastToday
            holder.container.background = chipDrawable(theme, accent, selected, today)
            holder.day.setTextColor(if (selected) Themes.onColor(accent) else theme.text)
            holder.date.setTextColor(
                when {
                    selected -> Themes.onColor(accent).withAlpha(200)
                    today -> if (theme.dark) accent else accent.mix(theme.text, 0.25f)
                    else -> theme.muted
                }
            )
        }
    }

    private fun weekDates(): List<Calendar> {
        val cal = mondayOfWeek()
        return (0..4).map { i ->
            (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_MONTH, i) }
        }
    }

    private fun headerDate(): String {
        val cal = Calendar.getInstance()
        val day = cal.dayIndex()
        return if (day >= 0) {
            "${Days.full[day]}, ${dateLabel(cal)}"
        } else {
            "Выходной · ${dateLabel(cal)}"
        }
    }

    // ------------------------------------------------------------- theme picker

    private fun showThemes() {
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        val rows = Themes.all.chunked(2)
        rows.forEachIndexed { index, pair ->
            val row = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
            pair.forEach { spec ->
                row.addView(makePreview(spec), lp(0, dp(88), 1f).apply {
                    rightMargin = dp(8)
                })
            }
            if (pair.size == 1) {
                row.addView(View(this), lp(0, dp(88), 1f))
            }
            body.addView(row, lp(MATCH, WRAP).apply { bottomMargin = dp(8) })
            if (index == rows.lastIndex) {
                // no-op, keeps index referenced
            }
        }

        val accentLabel = textView(
            "АКЦЕНТНЫЙ ЦВЕТ",
            9.5f,
            theme.muted,
            theme.bodyFont,
            true
        ).apply { letterSpacing = 0.12f }
        body.addView(accentLabel, lp(MATCH, WRAP).apply { topMargin = dp(10) })

        val colorScroll = HorizontalScrollView(this).apply {
            isHorizontalScrollBarEnabled = false
            clipToPadding = false
        }
        val colors = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        colors.addView(makeAutoColor(), lp(dp(52), dp(40)).apply { rightMargin = dp(8) })
        Themes.accents.forEach { color ->
            colors.addView(makeColorDot(color), lp(dp(40), dp(40)).apply { rightMargin = dp(8) })
        }
        colorScroll.addView(colors)
        body.addView(colorScroll, lp(MATCH, WRAP).apply { topMargin = dp(8) })

        val hint = textView(
            "Акцент применяется ко всем темам. Сейчас: ${if (accentOverride == null) "цвет темы" else "свой цвет"}",
            10.5f,
            theme.muted,
            theme.bodyFont
        )
        body.addView(hint, lp(MATCH, WRAP).apply { topMargin = dp(6) })

        showPanel(
            title = "Оформление",
            subtitle = "12 стилей, шрифты и акцент",
            body = body,
            heightRatio = 0.58f
        )
    }

    private fun makePreview(spec: ThemeSpec): View {
        val selected = spec.id == theme.id
        val frame = FrameLayout(this).apply {
            isClickable = true
            isFocusable = true
            background = previewDrawable(spec, selected)
            foreground = ripple(accent, minOf(spec.radius, 16))
        }
        val col = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM
            setPadding(dp(10), dp(9), dp(10), dp(9))
        }
        val name = textView(
            spec.name,
            if (spec.pixel) 7.5f else 12f,
            spec.text,
            spec.displayFont,
            true
        )
        name.maxLines = 1
        name.ellipsize = android.text.TextUtils.TruncateAt.END
        val sample = textView("Пн · 8:00", 9.5f, spec.muted, spec.bodyFont)
        val line = View(this).apply {
            background = GradientDrawable().apply {
                setColor(Themes.accentOf(spec, accentOverride))
                cornerRadius = dp(2).toFloat()
            }
        }
        col.addView(name)
        col.addView(sample, lp(WRAP, WRAP).apply { topMargin = dp(2) })
        col.addView(line, lp(dp(26), dp(3)).apply { topMargin = dp(6) })
        frame.addView(col, FrameLayout.LayoutParams(MATCH, MATCH))

        if (selected) {
            val check = ImageView(this).apply {
                setImageResource(R.drawable.ic_done)
                setColorFilter(Themes.onColor(accent))
                background = GradientDrawable().apply {
                    setColor(accent)
                    cornerRadius = dp(10).toFloat()
                }
                setPadding(dp(3), dp(3), dp(3), dp(3))
            }
            val params = FrameLayout.LayoutParams(dp(20), dp(20), Gravity.TOP or Gravity.END)
            params.topMargin = dp(7)
            params.rightMargin = dp(7)
            frame.addView(check, params)
        }

        frame.setOnClickListener {
            store.setTheme(spec.id)
            store.setAccent(accentOverride)
            refreshWidget()
            recreate()
        }
        return frame
    }

    private fun previewDrawable(spec: ThemeSpec, selected: Boolean): Drawable {
        val border = if (selected) accent else spec.stroke
        if (spec.pixel) {
            val inner = GradientDrawable(
                GradientDrawable.Orientation.TOP_BOTTOM,
                intArrayOf(spec.bgTop, spec.bgBottom)
            ).apply { setStroke(dp(1), if (selected) accent else 0xFF3A3A3A.toInt()) }
            val outer = GradientDrawable().apply {
                setColor(0xFF0B0B0B.toInt())
                setStroke(dp(2), if (selected) accent else 0xFF1A1A1A.toInt())
            }
            return LayerDrawable(arrayOf(outer, inner)).apply {
                setLayerInset(1, dp(3), dp(3), dp(3), dp(3))
            }
        }
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(spec.bgTop, spec.bgBottom)
        ).apply {
            cornerRadius = dp(minOf(spec.radius, 18)).toFloat()
            setStroke(dp(if (selected) 2 else 1), border)
        }
    }

    private fun makeAutoColor(): View {
        val selected = accentOverride == null
        val tv = TextView(this).apply {
            text = "Авто"
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
            typeface = font(theme.bodyFont)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(if (selected) Themes.onColor(theme.accent) else theme.text)
            background = GradientDrawable().apply {
                setColor(if (selected) theme.accent else blendOver(theme.card, theme.bgBottom))
                cornerRadius = dp(20).toFloat()
                setStroke(dp(if (selected) 2 else 1), if (selected) theme.text else theme.stroke)
            }
            isClickable = true
        }
        tv.setOnClickListener {
            accentOverride = null
            accent = theme.accent
            store.setAccent(null)
            refreshWidget()
            recreate()
        }
        return tv
    }

    private fun makeColorDot(color: Int): View {
        val selected = accentOverride == color
        val dot = View(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(color)
                setStroke(dp(if (selected) 3 else 1), if (selected) theme.text else theme.stroke)
            }
            isClickable = true
        }
        dot.setOnClickListener {
            accentOverride = color
            accent = color
            store.setAccent(color)
            refreshWidget()
            recreate()
        }
        return dot
    }

    // ------------------------------------------------------------- bells

    private fun showBells() {
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        addBellsSection(body, "Понедельник", 0)
        addBellsSection(body, "Вторник – Пятница", 1)
        val note = textView(
            "После 7-го урока — домой. Вторник–пятница начинаются с 8:00.",
            10.5f,
            theme.muted,
            theme.bodyFont
        )
        body.addView(note, lp(MATCH, WRAP).apply { topMargin = dp(8) })

        showPanel(
            title = "Звонки",
            subtitle = "2026/27 · МАОУ «Гимназия №5»",
            body = body,
            heightRatio = 0.62f
        )
    }

    private fun addBellsSection(parent: LinearLayout, title: String, day: Int) {
        val header = textView(title, theme.displaySize(17f), bannerAccent(), theme.displayFont, true)
        parent.addView(header, lp(MATCH, WRAP).apply {
            topMargin = if (parent.childCount == 0) 0 else dp(16)
            bottomMargin = dp(6)
        })
        Bells.forDay(day).forEachIndexed { index, pair ->
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(0, dp(7), 0, dp(7))
            }
            val num = textView(
                (index + 1).toString(),
                if (theme.pixel) 9f else 12f,
                accent,
                theme.bodyFont,
                true
            )
            num.gravity = Gravity.CENTER
            num.width = dp(22)
            val time = textView(
                "${pair.first} – ${pair.second}",
                if (theme.pixel) 9f else 13f,
                theme.text,
                if (theme.pixel) theme.bodyFont else theme.bodyFont,
                true
            )
            val br = Bells.breakAfter(day, index + 1)
            val note = textView(
                if (br != null) "перемена $br мин" else "конец занятий",
                10f,
                theme.muted,
                theme.bodyFont
            )
            note.gravity = Gravity.END
            row.addView(num, lp(dp(22), WRAP))
            row.addView(time, lp(0, WRAP, 1f).apply { leftMargin = dp(8) })
            row.addView(note)
            parent.addView(row, lp(MATCH, WRAP))
            val divider = View(this).apply { setBackgroundColor(theme.stroke.withAlpha(60)) }
            parent.addView(divider, lp(MATCH, dp(1)))
        }
    }

    // ------------------------------------------------------------- widget info

    private fun showWidget() {
        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val icon = ImageView(this).apply {
            setImageResource(R.drawable.ic_widgets)
            setColorFilter(accent)
        }
        body.addView(icon, lp(dp(38), dp(38)))

        val text = textView(
            "Виджет показывает расписание на сегодня и сам переключается в полночь.\n\n" +
                "1. Долгое нажатие на свободном месте рабочего стола\n" +
                "2. «Виджеты» → «Расписание»\n" +
                "3. Поставьте на стол и растяните под размер",
            13f,
            theme.text,
            theme.bodyFont
        )
        text.setLineSpacing(dp(3).toFloat(), 1f)
        body.addView(text, lp(MATCH, WRAP).apply { topMargin = dp(12) })

        val themeNote = textView(
            "Оформление виджета повторяет выбранную тему: ${theme.name}",
            11f,
            theme.muted,
            theme.bodyFont
        )
        body.addView(themeNote, lp(MATCH, WRAP).apply { topMargin = dp(8) })

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        buttons.addView(actionButton("Обновить", false) {
            ScheduleWidget.updateAll(this)
            toast("Виджет обновлён")
        }, lp(0, WRAP, 1f).apply { rightMargin = dp(8) })
        buttons.addView(actionButton("На рабочий стол", true) { pinWidget() }, lp(0, WRAP, 1f))
        body.addView(buttons, lp(MATCH, WRAP).apply { topMargin = dp(16) })

        showPanel(
            title = "Виджет",
            subtitle = "Расписание на сегодня · 4×4",
            body = body,
            heightRatio = 0.0f
        )
    }

    private fun pinWidget() {
        val manager = AppWidgetManager.getInstance(this)
        val supported = manager.isRequestPinAppWidgetSupported
        if (supported) {
            manager.requestPinAppWidget(
                ComponentName(this, ScheduleWidget::class.java),
                null,
                null
            )
            toast("Подтвердите добавление виджета")
        } else {
            toast("Добавьте виджет через меню рабочего стола")
        }
    }

    // ------------------------------------------------------------- lesson editor

    private fun showLessonEditor(existing: Lesson?) {
        val day = selectedDay
        val lessons = store.lessons(day)
        val defaultNum = existing?.num ?: ((lessons.maxOfOrNull { it.num } ?: 0) + 1)
        val bell = Bells.forDay(day).getOrNull(defaultNum - 1)
        val startDefault = existing?.start ?: bell?.first ?: "8:00"
        val endDefault = existing?.end ?: bell?.second ?: "8:45"

        val body = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }

        val subjectInput = input(existing?.subject.orEmpty(), "Например, Математика")
        body.addView(fieldLabel("ПРЕДМЕТ"))
        body.addView(subjectInput, lp(MATCH, WRAP).apply { topMargin = dp(4) })

        val row1 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val roomCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        roomCol.addView(fieldLabel("КАБИНЕТ"))
        val roomInput = input(existing?.room.orEmpty(), "8")
        roomCol.addView(roomInput, lp(MATCH, WRAP).apply { topMargin = dp(4) })
        row1.addView(roomCol, lp(0, WRAP, 1f).apply { rightMargin = dp(8) })

        val numCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        numCol.addView(fieldLabel("№ УРОКА"))
        val numInput = input(defaultNum.toString(), "1", numeric = true)
        numCol.addView(numInput, lp(MATCH, WRAP).apply { topMargin = dp(4) })
        row1.addView(numCol, lp(dp(88), WRAP))
        body.addView(row1, lp(MATCH, WRAP).apply { topMargin = dp(12) })

        val row2 = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val startCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        startCol.addView(fieldLabel("НАЧАЛО"))
        val startInput = input(startDefault, "8:00")
        startCol.addView(startInput, lp(MATCH, WRAP).apply { topMargin = dp(4) })
        row2.addView(startCol, lp(0, WRAP, 1f).apply { rightMargin = dp(8) })

        val endCol = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        endCol.addView(fieldLabel("КОНЕЦ"))
        val endInput = input(endDefault, "8:45")
        endCol.addView(endInput, lp(MATCH, WRAP).apply { topMargin = dp(4) })
        row2.addView(endCol, lp(0, WRAP, 1f))
        body.addView(row2, lp(MATCH, WRAP).apply { topMargin = dp(12) })

        val hint = textView(
            if (existing == null) "Новый урок: ${Days.full[day]}" else "Измените поля и сохраните",
            10.5f,
            theme.muted,
            theme.bodyFont
        )
        body.addView(hint, lp(MATCH, WRAP).apply { topMargin = dp(10) })

        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        if (existing != null) {
            buttons.addView(actionButton("Удалить", false, danger = true) {
                store.delete(day, existing.num)
                refreshWidget()
                renderContent()
                toast("Урок удалён")
                dismissCurrentDialog()
            }, lp(WRAP, WRAP))
            buttons.addView(View(this), lp(0, 1, 1f))
        } else {
            buttons.addView(View(this), lp(0, 1, 1f))
        }
        val cancel = actionButton("Отмена", false) { dismissCurrentDialog() }
        buttons.addView(cancel, lp(WRAP, WRAP).apply { rightMargin = dp(8) })
        val save = actionButton("Сохранить", true) {
            val subject = subjectInput.text.toString().trim()
            val number = numInput.text.toString().trim().toIntOrNull()
            val start = parseTime(startInput.text.toString())
            val end = parseTime(endInput.text.toString())
            when {
                subject.isEmpty() -> {
                    toast("Введите название предмета")
                    subjectInput.requestFocus()
                }
                number == null || number !in 1..12 -> {
                    toast("Номер урока: от 1 до 12")
                    numInput.requestFocus()
                }
                start == null || end == null -> {
                    toast("Время в формате 8:00")
                    startInput.requestFocus()
                }
                end <= start -> {
                    toast("Конец должен быть позже начала")
                    endInput.requestFocus()
                }
                else -> {
                    store.upsert(
                        day,
                        Lesson(
                            num = number,
                            subject = subject,
                            room = roomInput.text.toString().trim(),
                            start = formatMinutes(start),
                            end = formatMinutes(end)
                        ),
                        existing?.num
                    )
                    refreshWidget()
                    renderContent()
                    toast("Сохранено")
                    dismissCurrentDialog()
                }
            }
        }
        buttons.addView(save, lp(WRAP, WRAP))
        body.addView(buttons, lp(MATCH, WRAP).apply { topMargin = dp(16) })

        showPanel(
            title = if (existing == null) "Новый урок" else "Урок ${existing.num}",
            subtitle = Days.full[day] + " · " + if (existing == null) "добавление" else "редактирование",
            body = body,
            heightRatio = 0.0f
        )
    }

    private fun fieldLabel(value: String): TextView =
        textView(value, 9f, theme.muted, theme.bodyFont, true).apply {
            letterSpacing = 0.1f
        }

    private fun input(initial: String, hint: String, numeric: Boolean = false): EditText {
        val base = blendOver(theme.card, theme.bgBottom)
        return EditText(this).apply {
            setText(initial)
            this.hint = hint
            setTextColor(theme.text)
            setHintTextColor(theme.muted.withAlpha(170))
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = font(theme.bodyFont)
            background = GradientDrawable().apply {
                setColor(base.mix(theme.text, 0.06f))
                cornerRadius = dp(minOf(theme.radius.coerceAtLeast(8), 16)).toFloat()
                setStroke(dp(1), theme.stroke)
            }
            setPadding(dp(12), dp(10), dp(12), dp(10))
            isSingleLine = true
            inputType = if (numeric) InputType.TYPE_CLASS_NUMBER else InputType.TYPE_CLASS_TEXT
        }
    }

    // ------------------------------------------------------------- dialogs

    private var currentDialog: Dialog? = null

    private fun showPanel(
        title: String,
        subtitle: String?,
        body: View,
        heightRatio: Float
    ): Dialog {
        val dialog = Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)
        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = dialogPanel(theme)
            setPadding(dp(18), dp(16), dp(18), dp(16))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleView = textView(
            title,
            theme.displaySize(23f),
            theme.text,
            theme.displayFont,
            true
        )
        header.addView(titleView, lp(0, WRAP, 1f))
        header.addView(iconButton(R.drawable.ic_close, theme.muted, "Закрыть") {
            dialog.dismiss()
        })
        panel.addView(header)

        if (!subtitle.isNullOrBlank()) {
            val sub = textView(subtitle, 11f, theme.muted, theme.bodyFont)
            panel.addView(sub, lp(MATCH, WRAP).apply { topMargin = dp(2) })
        }

        val scrollable = heightRatio > 0f
        val screenHeight = resources.displayMetrics.heightPixels
        val contentWrapper: View = if (scrollable) {
            ScrollView(this).apply {
                isFillViewport = false
                clipToPadding = false
                addView(body)
            }
        } else {
            body
        }
        panel.addView(
            contentWrapper,
            lp(
                MATCH,
                if (scrollable) minOf((screenHeight * heightRatio).toInt(), dp(520)) else WRAP
            ).apply { topMargin = dp(14) }
        )

        dialog.setContentView(panel)
        dialog.window?.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
        dialog.window?.setDimAmount(0.65f)
        dialog.window?.setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        dialog.show()

        val screenWidth = resources.displayMetrics.widthPixels
        val width = minOf(screenWidth - dp(24), dp(560))
        dialog.window?.setLayout(width, WRAP)

        currentDialog = dialog
        dialog.setOnDismissListener {
            if (currentDialog === dialog) currentDialog = null
        }
        return dialog
    }

    private fun dismissCurrentDialog() {
        currentDialog?.dismiss()
        currentDialog = null
    }

    private fun actionButton(
        label: String,
        filled: Boolean,
        danger: Boolean = false,
        onClick: () -> Unit
    ): TextView {
        val textColor = when {
            filled -> Themes.onColor(accent)
            danger -> 0xFFFF7B7B.toInt()
            else -> theme.text
        }
        return TextView(this).apply {
            text = label
            gravity = Gravity.CENTER
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = font(theme.bodyFont)
            setTypeface(typeface, Typeface.BOLD)
            setTextColor(textColor)
            setPadding(dp(14), dp(11), dp(14), dp(11))
            background = if (filled) {
                GradientDrawable().apply {
                    setColor(accent)
                    cornerRadius = dp(if (theme.pixel) 0 else 14).toFloat()
                }
            } else {
                GradientDrawable().apply {
                    setColor(blendOver(theme.card, theme.bgBottom))
                    cornerRadius = dp(if (theme.pixel) 0 else 14).toFloat()
                    setStroke(dp(1), if (danger) textColor.withAlpha(120) else theme.stroke)
                }
            }
            foreground = ripple(accent, if (theme.pixel) 0 else 14)
            isClickable = true
            isFocusable = true
        }.apply { setOnClickListener { onClick() } }
    }

    private fun iconButton(
        iconRes: Int,
        tint: Int,
        description: String,
        onClick: () -> Unit
    ): ImageView = ImageView(this).apply {
        setImageResource(iconRes)
        setColorFilter(tint)
        setPadding(dp(10), dp(10), dp(10), dp(10))
        background = ripple(tint, 22)
        contentDescription = description
        isClickable = true
        isFocusable = true
        setOnClickListener { onClick() }
    }

    private fun refreshWidget() {
        ScheduleWidget.updateAll(this)
    }

    private fun toast(text: String) {
        Toast.makeText(this, text, Toast.LENGTH_SHORT).show()
    }

    companion object {
        private const val KEY_DAY = "selected_day"
        private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}

private fun MainActivity.lp(
    width: Int,
    height: Int,
    weight: Float = 0f
): LinearLayout.LayoutParams = LinearLayout.LayoutParams(width, height, weight).apply {
    // dp() is resolved through the receiver
}
