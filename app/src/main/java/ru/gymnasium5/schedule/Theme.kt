package ru.gymnasium5.schedule

import android.graphics.Color

enum class BgStyle {
    MINECRAFT, GLASS, NEON, PAPER, ACADEMIA, KAWAII,
    TERMINAL, AURORA, SUNSET, MINIMAL, SAKURA, OCEAN
}

data class ThemeSpec(
    val id: String,
    val name: String,
    val tagline: String,
    val style: BgStyle,
    val dark: Boolean,
    val bgTop: Int,
    val bgBottom: Int,
    val text: Int,
    val muted: Int,
    val card: Int,
    val stroke: Int,
    val accent: Int,
    val radius: Int,
    val bodyFont: Int,
    val displayFont: Int,
    val pixel: Boolean = false,
    val glass: Boolean = false,
    val widgetBg: Int,
    val widgetLayout: Int = R.layout.widget_schedule_glass,
    val rowLayout: Int = R.layout.widget_row
)

object Themes {

    private fun c(v: Long): Int = v.toInt()

    val all: List<ThemeSpec> = listOf(
        ThemeSpec(
            id = "minecraft",
            name = "Minecraft",
            tagline = "Блоки, пиксели, трава",
            style = BgStyle.MINECRAFT,
            dark = true,
            bgTop = c(0xFF2F2F2F),
            bgBottom = c(0xFF141414),
            text = c(0xFFFFFFFF),
            muted = c(0xFFBEBEBE),
            card = c(0xF22E2E2E),
            stroke = c(0xFF101010),
            accent = c(0xFF5BBB3B),
            radius = 0,
            bodyFont = R.font.manrope,
            displayFont = R.font.pressstart2p,
            pixel = true,
            widgetBg = R.drawable.widget_bg_minecraft,
            widgetLayout = R.layout.widget_schedule_minecraft,
            rowLayout = R.layout.widget_row_pixel
        ),
        ThemeSpec(
            id = "glass",
            name = "Glassmorphism",
            tagline = "Матовое стекло и переливы",
            style = BgStyle.GLASS,
            dark = true,
            bgTop = c(0xFF22344F),
            bgBottom = c(0xFF0A0F1C),
            text = c(0xFFF4F9FF),
            muted = c(0xFFB8C8DF),
            card = c(0x2EFFFFFF),
            stroke = c(0x5CFFFFFF),
            accent = c(0xFF7CE0FF),
            radius = 26,
            bodyFont = R.font.manrope,
            displayFont = R.font.manrope,
            glass = true,
            widgetBg = R.drawable.widget_bg_glass,
            widgetLayout = R.layout.widget_schedule_glass
        ),
        ThemeSpec(
            id = "neon",
            name = "Neon Grid",
            tagline = "Киберпанк и неоновые сети",
            style = BgStyle.NEON,
            dark = true,
            bgTop = c(0xFF060614),
            bgBottom = c(0xFF16042B),
            text = c(0xFFEAFBFF),
            muted = c(0xFF8AA9C4),
            card = c(0xD90B1024),
            stroke = c(0x6600E5FF),
            accent = c(0xFF00E5FF),
            radius = 18,
            bodyFont = R.font.jetbrainsmono,
            displayFont = R.font.play,
            widgetBg = R.drawable.widget_bg_neon,
            widgetLayout = R.layout.widget_schedule_neon
        ),
        ThemeSpec(
            id = "paper",
            name = "Тетрадь",
            tagline = "Клетки, поля и чернила",
            style = BgStyle.PAPER,
            dark = false,
            bgTop = c(0xFFFFFDF4),
            bgBottom = c(0xFFF2E8D5),
            text = c(0xFF23272E),
            muted = c(0xFF6F7787),
            card = c(0xE6FFFFFF),
            stroke = c(0x332F5D8C),
            accent = c(0xFF2F5D8C),
            radius = 6,
            bodyFont = R.font.manrope,
            displayFont = R.font.caveat,
            widgetBg = R.drawable.widget_bg_paper,
            widgetLayout = R.layout.widget_schedule_paper,
            rowLayout = R.layout.widget_row
        ),
        ThemeSpec(
            id = "academia",
            name = "Dark Academia",
            tagline = "Библиотека, золото, тишина",
            style = BgStyle.ACADEMIA,
            dark = true,
            bgTop = c(0xFF12241D),
            bgBottom = c(0xFF07100C),
            text = c(0xFFF4EAD2),
            muted = c(0xFFBDAF8F),
            card = c(0xCC172C23),
            stroke = c(0x55D8B25A),
            accent = c(0xFFD8B25A),
            radius = 8,
            bodyFont = R.font.manrope,
            displayFont = R.font.playfair,
            widgetBg = R.drawable.widget_bg_academia,
            widgetLayout = R.layout.widget_schedule_academia,
            rowLayout = R.layout.widget_row
        ),
        ThemeSpec(
            id = "kawaii",
            name = "Kawaii",
            tagline = "Пастель и мягкие формы",
            style = BgStyle.KAWAII,
            dark = false,
            bgTop = c(0xFFFFE9F4),
            bgBottom = c(0xFFE3F2FF),
            text = c(0xFF432636),
            muted = c(0xFF8C6B7D),
            card = c(0xE6FFFFFF),
            stroke = c(0x44F062A0),
            accent = c(0xFFF062A0),
            radius = 26,
            bodyFont = R.font.nunito,
            displayFont = R.font.nunito,
            widgetBg = R.drawable.widget_bg_kawaii,
            widgetLayout = R.layout.widget_schedule_kawaii
        ),
        ThemeSpec(
            id = "terminal",
            name = "Терминал",
            tagline = "Зелёный курсор и код",
            style = BgStyle.TERMINAL,
            dark = true,
            bgTop = c(0xFF000000),
            bgBottom = c(0xFF03170B),
            text = c(0xFFC8FFDD),
            muted = c(0xFF5FAE7C),
            card = c(0xCC05170C),
            stroke = c(0x5538FF7A),
            accent = c(0xFF38FF7A),
            radius = 4,
            bodyFont = R.font.jetbrainsmono,
            displayFont = R.font.jetbrainsmono,
            widgetBg = R.drawable.widget_bg_terminal,
            widgetLayout = R.layout.widget_schedule_terminal
        ),
        ThemeSpec(
            id = "aurora",
            name = "Aurora",
            tagline = "Северное сияние",
            style = BgStyle.AURORA,
            dark = true,
            bgTop = c(0xFF06111F),
            bgBottom = c(0xFF0B1B2E),
            text = c(0xFFF0FBFF),
            muted = c(0xFFA9C3D6),
            card = c(0xB30F2233),
            stroke = c(0x33FFFFFF),
            accent = c(0xFF7CFFC4),
            radius = 22,
            bodyFont = R.font.manrope,
            displayFont = R.font.unbounded,
            widgetBg = R.drawable.widget_bg_aurora,
            widgetLayout = R.layout.widget_schedule_aurora
        ),
        ThemeSpec(
            id = "sunset",
            name = "Synthwave",
            tagline = "Закат, сетка, ретро",
            style = BgStyle.SUNSET,
            dark = true,
            bgTop = c(0xFF1A0836),
            bgBottom = c(0xFF5B1638),
            text = c(0xFFFFF3E6),
            muted = c(0xFFD3A9B7),
            card = c(0xCC2B1030),
            stroke = c(0x66FF8A50),
            accent = c(0xFFFFB347),
            radius = 18,
            bodyFont = R.font.rubik,
            displayFont = R.font.russoone,
            widgetBg = R.drawable.widget_bg_sunset,
            widgetLayout = R.layout.widget_schedule_sunset
        ),
        ThemeSpec(
            id = "minimal",
            name = "Minimal",
            tagline = "Только важное",
            style = BgStyle.MINIMAL,
            dark = false,
            bgTop = c(0xFFFAFAF6),
            bgBottom = c(0xFFEDEDE6),
            text = c(0xFF141414),
            muted = c(0xFF71717A),
            card = c(0xFFFFFFFF),
            stroke = c(0x1F111111),
            accent = c(0xFF111111),
            radius = 14,
            bodyFont = R.font.inter,
            displayFont = R.font.inter,
            widgetBg = R.drawable.widget_bg_minimal,
            widgetLayout = R.layout.widget_schedule_minimal
        ),
        ThemeSpec(
            id = "sakura",
            name = "Sakura",
            tagline = "Лепестки и весна",
            style = BgStyle.SAKURA,
            dark = false,
            bgTop = c(0xFFFFF3F8),
            bgBottom = c(0xFFFFDCE9),
            text = c(0xFF3F1D2B),
            muted = c(0xFF8F6473),
            card = c(0xE6FFFFFF),
            stroke = c(0x44E75A8B),
            accent = c(0xFFE75A8B),
            radius = 24,
            bodyFont = R.font.nunito,
            displayFont = R.font.comfortaa,
            widgetBg = R.drawable.widget_bg_sakura,
            widgetLayout = R.layout.widget_schedule_sakura
        ),
        ThemeSpec(
            id = "ocean",
            name = "Ocean",
            tagline = "Глубина и волны",
            style = BgStyle.OCEAN,
            dark = true,
            bgTop = c(0xFF021B33),
            bgBottom = c(0xFF053B56),
            text = c(0xFFEAFBFF),
            muted = c(0xFF9CC7DB),
            card = c(0xCC06304D),
            stroke = c(0x4D4FD1FF),
            accent = c(0xFF4FD1FF),
            radius = 22,
            bodyFont = R.font.inter,
            displayFont = R.font.rubik,
            widgetBg = R.drawable.widget_bg_ocean,
            widgetLayout = R.layout.widget_schedule_ocean
        )
    )

    private val map = all.associateBy { it.id }

    fun byId(id: String?): ThemeSpec = map[id] ?: all[1]

    /** 12 accent colours offered in the picker. */
    val accents: IntArray = intArrayOf(
        c(0xFF5BBB3B),
        c(0xFF38BDF8),
        c(0xFFA78BFA),
        c(0xFFF472B6),
        c(0xFFFB923C),
        c(0xFFF87171),
        c(0xFFFACC15),
        c(0xFF2DD4BF),
        c(0xFF818CF8),
        c(0xFFA3E635),
        c(0xFFF5F5F5),
        c(0xFF64748B)
    )

    fun accentOf(theme: ThemeSpec, override: Int?): Int = override ?: theme.accent

    fun isLight(color: Int): Boolean {
        val r = Color.red(color) / 255.0
        val g = Color.green(color) / 255.0
        val b = Color.blue(color) / 255.0
        return 0.2126 * r + 0.7152 * g + 0.0722 * b > 0.58
    }

    fun onColor(color: Int): Int = if (isLight(color)) Color.BLACK else Color.WHITE
}
