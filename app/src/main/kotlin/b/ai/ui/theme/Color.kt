/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import b.ai.core.cfg.app.Cfg

internal var DarkColors by mutableStateOf(false)

internal var ThemeTint by mutableStateOf(0)

private data class Tint(
    val light: Long,
    val dark: Long,
    val g1: Long = 0L,
    val g2: Long = 0L
)

private val Tints = listOf(
    Tint(0xFF2F6BFF, 0xFF7AA2FF),
    Tint(0xFF3E9AA8, 0xFF83D6E2, 0xFF8FE0DE, 0xFFF6C6DA),
    Tint(0xFF5AA34C, 0xFF9BD98A, 0xFFA8E5A0, 0xFFF0DE86),
    Tint(0xFF7A5AF8, 0xFFB4A2FF),
    Tint(0xFFE07A3C, 0xFFFFB27A),
    Tint(0xFF5B6672, 0xFF9EAAB8),
    Tint(0xFFD9558C, 0xFFFF9EC0),
    Tint(0xFF2FA37B, 0xFF7FDDBB)
)

private fun tintOf(seed: Int): Tint {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seed, hsv)
    val l = hsv.copyOf().apply {
        this[1] = maxOf(this[1], 0.55f)
        this[2] = 0.50f
    }
    val d = hsv.copyOf().apply {
        this[1] = this[1].coerceIn(0.40f, 0.85f)
        this[2] = 0.68f
    }
    val g1 = hsv.copyOf().apply {
        this[0] = (this[0] + 26f) % 360f
        this[1] = this[1].coerceAtLeast(0.45f)
        this[2] = 0.72f
    }
    val g2 = hsv.copyOf().apply {
        this[0] = (this[0] + 334f) % 360f
        this[1] = this[1].coerceAtLeast(0.40f)
        this[2] = 0.58f
    }
    fun argb(v: FloatArray): Long = android.graphics.Color.HSVToColor(v).toLong() and 0xFFFFFFFFL
    return Tint(argb(l), argb(d), argb(g1), argb(g2))
} //种色推导色系

//壁纸色系缓存：种色不变就不重复算，避免每帧重组都跑一遍 HSV 换算
private var seedCache = 0
private var seedTint: Tint? = null

/** 当前生效的色系：壁纸取色开着且取到了种色就用壁纸色，否则用预设的 8 套 */
private val tint: Tint
    get() {
        val seed = if (Cfg.wallTint) Cfg.wallTintSeed else 0
        if (seed != 0) {
            val c = seedTint
            if (c != null && seedCache == seed) return c
            val t = tintOf(seed)
            seedCache = seed
            seedTint = t
            return t
        }
        return Tints[ThemeTint.coerceIn(0, Tints.lastIndex)]
    } //当前色系

/** 当前色系的渐变两端；纯色色系返回 null */
val TintGradient: List<Color>?
    get() {
        val t = tint
        return if (t.g1 == 0L) null else listOf(Color(t.g1), Color(t.g2))
}

//浅色
private val LBg = Color(0xFFF4F5F7)
private val LSurface = Color(0xFFFFFFFF)
private val LSurfaceMuted = Color(0xFFEDEFF2)
private val LBorder = Color(0xFFE2E5E9)
private val LText = Color(0xFF1A1C1E)
private val LTextSub = Color(0xFF71767C)
private val LAccent = Color(0xFF2F6BFF)
private val LAccentSoft = Color(0xFFE9F0FF)
private val LDanger = Color(0xFFD0342C)
private val LDangerSoft = Color(0xFFFDECEA)
private val LWarn = Color(0xFFB57614)
private val LWarnSoft = Color(0xFFFDF4E3)
private val LOk = Color(0xFF2E7D4F)
private val DBg = Color(0xFF0F1115)
private val DSurface = Color(0xFF191C21)
private val DSurfaceMuted = Color(0xFF23272D)
private val DBorder = Color(0xFF343A42)
private val DText = Color(0xFFECEEF1)
private val DTextSub = Color(0xFF9AA1AA)
private val DAccent = Color(0xFF7AA2FF)
private val DAccentSoft = Color(0xFF1D2A47)
private val DDanger = Color(0xFFFF7066)
private val DDangerSoft = Color(0xFF3B211E)
private val DWarn = Color(0xFFE3AE55)
private val DWarnSoft = Color(0xFF352B12)
private val DOk = Color(0xFF6FC894)

val BgGray: Color
    get() = if (DarkColors) lerp(DBg, Color(tint.dark), 0.05f) else lerp(LBg, Color(tint.light), 0.04f)
val SurfaceWhite: Color get() = if (DarkColors) DSurface else LSurface
val SurfaceCard: Color
    get() = if (DarkColors) lerp(DSurface, Color(tint.dark), 0.10f)
    else lerp(LSurface, Color(tint.light), 0.07f)
val SurfaceMuted: Color get() = if (DarkColors) DSurfaceMuted else LSurfaceMuted

/**
 * Depth ladder for the whole-round card.
 *
 * Inside one card the body, the reasoning block, the tool row and the user quote used to share a
 * single fill, so the whole card read as one flat wall of text. These three names give the card an
 * explicit hierarchy: the card face is the ground floor, [CardWell] sinks reasoning and tool rows
 * into it, and [CardQuote] lifts the user quote above it. All three are derived from the live theme
 * tint, so a tint change or dark mode switch moves them together.
 */

/** Recessed well inside a whole-round card: reasoning blocks and tool rows sit here */
val CardWell: Color
    get() = if (DarkColors) lerp(DSurface, Color.Black, 0.18f)
    else lerp(LSurface, LBorder, 0.55f)

/** Lifted quote inside a whole-round card: the user message keeps the accent family but lighter */
val CardQuote: Color
    get() = if (DarkColors) lerp(DSurface, Color(tint.dark), 0.26f)
    else lerp(LSurface, Color(tint.light), 0.16f)

/** Hairline between two stacked body messages inside the same card */
val CardDivider: Color
    get() = if (DarkColors) GlassGlow.copy(alpha = 0.07f) else BorderGray.copy(alpha = 0.45f)

/**
 * Opacity factor of the "card opacity" setting, 0f..1f.
 *
 * This is the ONLY place that divides the 0..100 slider by 100. Card faces must call
 * [cardFace] instead of building the colour themselves: the slider used to be divided by
 * hand at every container, and any container that forgot it silently stopped following the
 * setting, which is exactly how the settings page cards ended up always opaque.
 */
fun cardAlphaK(): Float = Cfg.cardAlpha.coerceIn(0, 100) / 100f

/**
 * Card face colour with the "card opacity" setting applied.
 *
 * Keeps the RGB channels of [base] untouched so the theme tint still comes through, only the
 * alpha is scaled. Passing [Color.Transparent] stays transparent.
 */
fun cardFace(base: Color = SurfaceCard): Color = base.copy(alpha = base.alpha * cardAlphaK())

val BorderGray: Color get() = if (DarkColors) DBorder else LBorder
val TextPrimary: Color get() = if (DarkColors) DText else LText
val TextSecondary: Color get() = if (DarkColors) DTextSub else LTextSub
val AccentBlue: Color get() = if (DarkColors) Color(tint.dark) else Color(tint.light)
val AccentBlueSoft: Color
    get() = if (DarkColors) lerp(DBg, Color(tint.dark), 0.22f) else lerp(LSurface, Color(tint.light), 0.12f)
val DangerRed: Color get() = if (DarkColors) DDanger else LDanger
val DangerRedSoft: Color get() = if (DarkColors) DDangerSoft else LDangerSoft
val WarnAmber: Color get() = if (DarkColors) DWarn else LWarn
val WarnAmberSoft: Color get() = if (DarkColors) DWarnSoft else LWarnSoft
val OkGreen: Color get() = if (DarkColors) DOk else LOk

// Everything below is the ONLY place where a raw color literal is allowed.
// UI code must reference these names instead of Color.White / Color.Black / Color(0x...).

// Foreground white drawn on top of accent fills (button labels, icons, check marks).
val OnAccent: Color get() = Color.White
// Physical glass highlights: edge strokes, press bloom, soft light gradients.
val GlassGlow: Color get() = Color.White
// Scrims, drop shadows and full-screen black backdrops.
val ScrimBlack: Color get() = Color.Black

// One-off art colors used by individual screens (kept named, never inlined).
val GlassEdgeWhite: Color get() = Color(0x4DFFFFFF)      // hairline stroke on glass edges
val GlassTintIce: Color get() = Color(0xFFE9F1FF)        // cold tint for glass faces
val GlassTintRose: Color get() = Color(0xFFFDEEF4)       // warm tint for glass faces
val HairLineWhite: Color get() = Color(0x22FFFFFF)       // dividers on dark glass
val HairLineBlack: Color get() = Color(0x16000000)       // dividers on light glass
val PetBubbleDark: Color get() = Color(0xF21B1F26)       // pet speech bubble, dark mode
val StatBarBlue: Color get() = Color(0xFF9FC3FF)         // statistics bar, cool
val StatBarPink: Color get() = Color(0xFFFFB3CC)         // statistics bar, warm
val CodeBlockBg: Color get() = Color(0xFFF3F4F6)         // markdown code block, light
val MdPreviewBg: Color get() = Color(0xFFF7F8FA)         // markdown preview page
val MdScrim: Color get() = Color(0x14000000)             // markdown preview dim
val MdInk: Color get() = Color(0xFF1A1B1E)               // markdown preview ink
val MathWatermark: Color get() = Color(0x112B2B2B)       // math block watermark
val IconStrokeLight: Color get() = Color(0xFFEEF2F9)     // thin icon stroke, light
val BrandMint: Color get() = Color(0xFF79DCCF)           // brand accent, mint
val BrandCoral: Color get() = Color(0xFFFF6A6A)          // brand accent, coral
val BrandAzure: Color get() = Color(0xFF3B82F6)          // brand accent, azure
val EdgeGlowPink: Color get() = Color(0xFFF7C9DD)        // edge glow, pink
val SheetFlash: Color get() = Color(0xF2FFFFFF)          // sheet flash background
val DeepBackdrop: Color get() = Color(0xFF0B0E13)        // window backdrop, deepest

// Illustration palette for the accessibility guide (a fake settings page drawing).
val ArtCardBg: Color get() = Color(0xFFF7F8FA)
val ArtLine: Color get() = Color(0xFFE2E5EA)
val ArtLineSoft: Color get() = Color(0xFFE9ECF1)
val ArtShadow: Color get() = Color(0xFF2B2F36)

// ARGB ints for the same hairlines, needed where the API takes an Int (android.graphics.Paint).
const val HairLineWhiteArgb: Int = 0x22FFFFFF
const val HairLineBlackArgb: Int = 0x16000000

// Additional named art colors, referenced by screens instead of inline literals.
val SheetGlassDark: Color get() = Color(0xF21B1F26)      // sheet glass face, dark
val GlassFaceDarkIce: Color get() = Color(0xFF18223A)    // glass face gradient, dark cold
val GlassFaceDarkRose: Color get() = Color(0xFF2B1E33)   // glass face gradient, dark warm
val GlassVertexScrim: Color get() = Color(0x66000000)    // glass vertex dim
val GlowMint: Color get() = Color(0xFF9AE6E0)            // edge glow mint
val IconGradBlue: Color get() = Color(0xFF8FB4FF)        // icon gradient start, blue
val IconGradOrange: Color get() = Color(0xFFFF9A62)      // icon gradient start, orange
val CodeBgDark: Color get() = Color(0xFF23272F)          // markdown code block, dark
val MdPreviewBgDark: Color get() = Color(0xFF141518)     // markdown preview page, dark
val MdScrimDark: Color get() = Color(0x33FFFFFF)         // markdown preview dim, dark

// User-selectable accent presets (miuix appearance color options).
val AccentPresetBlue: Color get() = Color(0xFF4285F4)
val AccentPresetPurple: Color get() = Color(0xFF7C4DFF)

// Mind map palette: node faces, borders and connector lines. Dark mode gets lifted faces
// so nodes stay distinguishable from the chat backdrop instead of melting into it.
val MmLink: Color get() = if (DarkColors) Color(0xFF5A6472) else Color(0xFFB9C0CC)        // connector line
val MmNodeBg: Color get() = if (DarkColors) Color(0xFF232930) else Color(0xFFFFFFFF)      // node face
val MmNodeBorder: Color get() = if (DarkColors) Color(0xFF39424F) else Color(0xFFD8DEE7)  // node hairline
val MmRootBg: Color get() = if (DarkColors) Color(0xFF2C3A52) else Color(0xFFEAF1FF)      // root node face
val MmRootInk: Color get() = if (DarkColors) Color(0xFFCBDCFF) else Color(0xFF2C4C82)     // root node text
val MmCanvasBg: Color get() = if (DarkColors) Color(0xFF181C22) else Color(0xFFF7F8FA)    // canvas backdrop

// Chart palette: shared by timeline, bar, line and flow diagrams. Series colours cycle so a
// diagram with more series than colours still gets distinguishable strokes.
val ChartAxis: Color get() = if (DarkColors) Color(0xFF4A5464) else Color(0xFFC6CEDA)      // axis and grid lines
val ChartGrid: Color get() = if (DarkColors) Color(0xFF2A313B) else Color(0xFFEDF0F4)      // faint grid lines
val ChartInk: Color get() = if (DarkColors) Color(0xFFD5DCE6) else Color(0xFF33404F)       // value labels
val ChartSeries1: Color get() = Color(0xFF4285F4)
val ChartSeries2: Color get() = Color(0xFF34A853)
val ChartSeries3: Color get() = Color(0xFFFBBC04)
val ChartSeries4: Color get() = Color(0xFFEA4335)
val ChartSeries5: Color get() = Color(0xFF7C4DFF)
val ChartSeries6: Color get() = Color(0xFF00ACC1)
val ChartSeries7: Color get() = Color(0xFFF06292)
val ChartSeries8: Color get() = Color(0xFF8D6E63)

// Fixed eight colour wheel, kept as a named list so the themed palette can fall back to it.
private val FixedSeries = listOf(
    ChartSeries1, ChartSeries2, ChartSeries3, ChartSeries4,
    ChartSeries5, ChartSeries6, ChartSeries7, ChartSeries8
)

// Themed palette cache: hue rotation is only redone when the accent colour or the dark flag flips,
// because series colours are read inside the draw loop on every frame.
private var chartSeriesKey = Long.MIN_VALUE
private var chartSeriesCache: List<Color> = FixedSeries

/**
 * Series colours used by the chart renderers.
 *
 * With [Cfg.mdChartTint] off the fixed wheel is returned unchanged, so existing diagrams keep their
 * exact colours. With it on the live accent hue is rotated in eight steps: one series sits exactly on
 * the appearance colour and the rest spread around the wheel, which keeps every series
 * distinguishable while the whole diagram follows the theme.
 */
fun chartSeriesColors(): List<Color> {
    if (!Cfg.mdChartTint) return FixedSeries
    val base = AccentBlue.toArgb()
    val key = (base.toLong() shl 1) or if (DarkColors) 1L else 0L
    if (key == chartSeriesKey && chartSeriesCache.isNotEmpty()) return chartSeriesCache
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(base, hsv)
    // Keep the accent hue but clamp saturation and value so every derived colour stays readable on
    // the current backdrop: dark mode lifts value, light mode keeps mid value with stronger saturation.
    val sat = if (DarkColors) hsv[1].coerceIn(0.30f, 0.75f) else hsv[1].coerceIn(0.45f, 0.90f)
    val value = if (DarkColors) 0.88f else 0.76f
    val steps = listOf(0f, 38f, 78f, 138f, 192f, 252f, 300f, 332f)
    val out = steps.map { deg ->
        val c = hsv.copyOf().apply {
            this[0] = (hsv[0] + deg) % 360f
            this[1] = sat
            this[2] = value
        }
        Color(android.graphics.Color.HSVToColor(c))
    }
    chartSeriesKey = key
    chartSeriesCache = out
    return out
} //图表配色：固定色轮或跟随主题

// Story reader palette: paper tone behind the narrative card and the muted ink for stage
// directions such as scene separators or narration asides.
val StoryPaper: Color get() = if (DarkColors) Color(0xFF22262C) else Color(0xFFFBF9F4)
val StoryInkMuted: Color get() = if (DarkColors) Color(0xFF8A94A2) else Color(0xFF8A8378)
val StorySpeaker: Color get() = if (DarkColors) Color(0xFF9DC2FF) else Color(0xFF2F5FA8)
/**
 * Selectable ink presets for AI reply text, ordered the way the settings picker lists them.
 *
 * Every preset carries a light and a dark variant: the same hex on both backdrops would either
 * glare in dark mode or turn into mud in light mode. [inkOf] picks the live one.
 */
private data class Ink(val light: Long, val dark: Long)

private val Inks = listOf(
    Ink(0xFF5B6672, 0xFF9EAAB8), // grey
    Ink(0xFF2F5FA8, 0xFF9DC2FF), // blue
    Ink(0xFF1F7A75, 0xFF7FD9D2), // teal
    Ink(0xFF2E7D4F, 0xFF8FD9AC), // green
    Ink(0xFF9A5B12, 0xFFE3AE55), // amber
    Ink(0xFFB02A22, 0xFFF09A93), // red
    Ink(0xFF5B3FB0, 0xFFB4A2FF), // purple
    Ink(0xFFA83C68, 0xFFF0A0BE)  // pink
)

/** Number of selectable ink presets; indices start at 1 in [Cfg.mdInk], 0 means follow theme. */
const val MD_INK_PRESETS: Int = 8

/** Resolved colour of one preset index (1..8). Out of range falls back to the theme ink. */
fun inkPreset(index: Int): Color {
    val p = Inks.getOrNull(index - 1) ?: return TextPrimary
    return Color(if (DarkColors) p.dark else p.light)
}

/** Snapshots of the eight preset colours for the settings picker's swatch row. */
fun inkPresetSwatches(): List<Color> = (1..MD_INK_PRESETS).map { inkPreset(it) }

/**
 * Parse an ink string. Accepted notations, all case insensitive:
 *
 * `#RGB`, `#RRGGBB`, `#RRGGBBAA`, `0xRRGGBB`, `0xAARRGGBB`, `r,g,b`, `r,g,b,a`.
 *
 * Returns null when nothing matches, so callers can fall back to the theme instead of painting
 * an invisible (fully transparent) body.
 */
fun parseInk(raw: String): Color? {
    val s = raw.trim()
    if (s.isEmpty()) return null
    // Comma separated decimal channels: 255,0,0 or 255,0,0,128
    if (s.contains(',')) {
        val parts = s.split(',').map { it.trim().toIntOrNull() ?: return null }
        if (parts.size != 3 && parts.size != 4) return null
        if (parts.any { it !in 0..255 }) return null
        val a = if (parts.size == 4) parts[3] else 255
        // rgb() already stamps a 0xFF alpha, so the channels are assembled by hand instead of
        // OR-ing into its result: that would keep alpha at 255 and silently drop the user value
        return Color((a shl 24) or (parts[0] shl 16) or (parts[1] shl 8) or parts[2])
    }
    // 0xRRGGBB / 0xAARRGGBB / bare hex digits
    val hex = when {
        s.startsWith("0x", true) -> s.substring(2)
        s.startsWith("#") -> s.substring(1)
        else -> s
    }
    if (hex.isEmpty() || hex.any { it.digitToIntOrNull(16) == null }) return null
    return when (hex.length) {
        3 -> {
            // #RGB: every nibble doubles, so #F0A is #FF00AA
            val r = hex[0].digitToInt(16) * 17
            val g = hex[1].digitToInt(16) * 17
            val b = hex[2].digitToInt(16) * 17
            Color(android.graphics.Color.rgb(r, g, b))
        }
        6 -> Color(0xFF000000.toInt() or hex.toLong(16).toInt())
        8 -> Color(hex.toLong(16).toInt())
        else -> null
    }
} //parse ink string

/** Live body ink for AI replies: theme ink, one of the presets, or the custom string. */
fun inkOf(): Color {
    val i = Cfg.mdInk
    return when {
        i in 1..MD_INK_PRESETS -> inkPreset(i)
        i == 9 -> parseInk(Cfg.mdInkCustom) ?: TextPrimary
        else -> TextPrimary
    }
} //body ink

/** Live body font weight for AI replies, mapped from the four option setting. */
fun inkWeight(): FontWeight = when (Cfg.mdWeight) {
    1 -> FontWeight.Medium
    2 -> FontWeight.SemiBold
    3 -> FontWeight.Bold
    else -> FontWeight.Normal
} //body weight

/** Weight of `**strong**` runs: always one notch above the body so emphasis never collapses. */
fun strongWeight(): FontWeight = when (Cfg.mdWeight) {
    0, 1 -> FontWeight.SemiBold
    else -> FontWeight.Bold
} //strong weight

/** Weight of headings: at least semi bold, and bold once the body already sits there. */
fun headWeight(): FontWeight = when (Cfg.mdWeight) {
    3 -> FontWeight.Bold
    else -> FontWeight.SemiBold
} //heading weight

val AccentPresetPink: Color get() = Color(0xFFE91E63)
val AccentPresetRed: Color get() = Color(0xFFEA4335)
val AccentPresetOrange: Color get() = Color(0xFFFF5722)
val AccentPresetYellow: Color get() = Color(0xFFFBBC04)
val AccentPresetGreen: Color get() = Color(0xFF34A853)
val AccentPresetTeal: Color get() = Color(0xFF00BCD4)