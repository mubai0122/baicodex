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
    val g2: Long = 0L,
)

private val Tints =
    listOf(
        Tint(0xFF2F6BFF, 0xFF7AA2FF),
        Tint(0xFF3E9AA8, 0xFF83D6E2, 0xFF8FE0DE, 0xFFF6C6DA),
        Tint(0xFF5AA34C, 0xFF9BD98A, 0xFFA8E5A0, 0xFFF0DE86),
        Tint(0xFF7A5AF8, 0xFFB4A2FF),
        Tint(0xFFE07A3C, 0xFFFFB27A),
        Tint(0xFF5B6672, 0xFF9EAAB8),
        Tint(0xFFD9558C, 0xFFFF9EC0),
        Tint(0xFF2FA37B, 0xFF7FDDBB),
    )

private fun tintOf(seed: Int): Tint {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(seed, hsv)
    val l =
        hsv.copyOf().apply {
            this[1] = maxOf(this[1], 0.55f)
            this[2] = 0.50f
        }
    val d =
        hsv.copyOf().apply {
            this[1] = this[1].coerceIn(0.40f, 0.85f)
            this[2] = 0.68f
        }
    val g1 =
        hsv.copyOf().apply {
            this[0] = (this[0] + 26f) % 360f
            this[1] = this[1].coerceAtLeast(0.45f)
            this[2] = 0.72f
        }
    val g2 =
        hsv.copyOf().apply {
            this[0] = (this[0] + 334f) % 360f
            this[1] = this[1].coerceAtLeast(0.40f)
            this[2] = 0.58f
        }
    fun argb(v: FloatArray): Long = android.graphics.Color.HSVToColor(v).toLong() and 0xFFFFFFFFL
    return Tint(argb(l), argb(d), argb(g1), argb(g2))
}

private var seedCache = 0
private var seedTint: Tint? = null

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
    }

val TintGradient: List<Color>?
    get() {
        val t = tint
        return if (t.g1 == 0L) null else listOf(Color(t.g1), Color(t.g2))
    }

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
private val LOkSoft = Color(0xFF5CC08F)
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
private val DOkSoft = Color(0xFF8FD9AC)

val BgGray: Color
    get() =
        if (DarkColors) lerp(DBg, Color(tint.dark), 0.05f) else lerp(LBg, Color(tint.light), 0.04f)
val SurfaceWhite: Color
    get() = if (DarkColors) DSurface else LSurface
val SurfaceCard: Color
    get() =
        if (DarkColors) lerp(DSurface, Color(tint.dark), 0.10f)
        else lerp(LSurface, Color(tint.light), 0.07f)
val SurfaceMuted: Color
    get() = if (DarkColors) DSurfaceMuted else LSurfaceMuted

val CardWell: Color
    get() = if (DarkColors) lerp(DSurface, Color.Black, 0.18f) else lerp(LSurface, LBorder, 0.55f)

val CardQuote: Color
    get() =
        if (DarkColors) lerp(DSurface, Color(tint.dark), 0.26f)
        else lerp(LSurface, Color(tint.light), 0.16f)

val CardDivider: Color
    get() = if (DarkColors) GlassGlow.copy(alpha = 0.07f) else BorderGray.copy(alpha = 0.45f)

fun cardAlphaK(): Float = Cfg.cardAlpha.coerceIn(0, 100) / 100f
// Pure part of the card face so an inner row can be checked without a running Cfg store
fun cardFaceAlpha(baseAlpha: Float, cardAlpha: Int): Float =
    (baseAlpha * (cardAlpha.coerceIn(0, 100) / 100f)).coerceIn(0f, 1f)
fun cardFace(base: Color = SurfaceCard): Color =
    base.copy(alpha = cardFaceAlpha(base.alpha, Cfg.cardAlpha))

val BorderGray: Color
    get() = if (DarkColors) DBorder else LBorder
val TextPrimary: Color
    get() = if (DarkColors) DText else LText
val TextSecondary: Color
    get() = if (DarkColors) DTextSub else LTextSub
val AccentBlue: Color
    get() = if (DarkColors) Color(tint.dark) else Color(tint.light)
val AccentBlueSoft: Color
    get() =
        if (DarkColors) lerp(DBg, Color(tint.dark), 0.22f)
        else lerp(LSurface, Color(tint.light), 0.12f)
val DangerRed: Color
    get() = if (DarkColors) DDanger else LDanger
val DangerRedSoft: Color
    get() = if (DarkColors) DDangerSoft else LDangerSoft
val WarnAmber: Color
    get() = if (DarkColors) DWarn else LWarn
val WarnAmberSoft: Color
    get() = if (DarkColors) DWarnSoft else LWarnSoft
val OkGreen: Color
    get() = if (DarkColors) DOk else LOk
val OkGreenSoft: Color
    get() = if (DarkColors) DOkSoft else LOkSoft

// Rewrite style diff inks and tints, derived from the semantic ok and danger families
val DiffAddedInk: Color
    get() = OkGreen
val DiffRemovedInk: Color
    get() = DangerRed
// The capsule behind a changed run sits deeper than the reference draft so the chip still reads on
// the small listing type, additions at 24 percent and removals at 22 percent
val DiffAddedTint: Color
    get() = OkGreen.copy(alpha = 0.24f)
val DiffRemovedTint: Color
    get() = DangerRed.copy(alpha = 0.22f)
// Outer surface of the rewrite panel, opaque so the two corner radii stay readable
val DiffSurface: Color
    get() = if (DarkColors) lerp(DSurface, Color(tint.dark), 0.10f) else lerp(LSurface, LSurfaceMuted, 0.55f)
// Inner well that holds the paragraph, deeper than the outer surface in the dark theme
val DiffSurfaceWell: Color
    get() = if (DarkColors) lerp(DSurface, Color.Black, 0.34f) else LSurface
// Hairline of the panel, the dark theme leaves it transparent like the reference does
val DiffHairline: Color
    get() = if (DarkColors) Color.Transparent else BorderGray.copy(alpha = 0.55f)
val DiffWellHairline: Color
    get() = if (DarkColors) Color.Transparent else Color(0x0A000000)

val OnAccent: Color
    get() = Color.White
val CtxSegCache: Color
    get() = if (DarkColors) Color(0xFF6E9BB5) else Color(0xFF8FBFD4)
val CtxSegOutput: Color
    get() = if (DarkColors) Color(0xFFB4A2FF) else Color(0xFF8A79E0)
val CtxSegWrite: Color
    get() = if (DarkColors) Color(0xFF8FBF8F) else Color(0xFF6FA86F)

val GlassGlow: Color
    get() = Color.White

val ScrimBlack: Color
    get() = Color.Black

val GlassEdgeWhite: Color
    get() = Color(0x4DFFFFFF)
val GlassTintIce: Color
    get() = Color(0xFFE9F1FF)
val GlassTintRose: Color
    get() = Color(0xFFFDEEF4)
val HairLineWhite: Color
    get() = Color(0x22FFFFFF)
val HairLineBlack: Color
    get() = Color(0x16000000)
val PetBubbleDark: Color
    get() = Color(0xF21B1F26)
val StatBarBlue: Color
    get() = Color(0xFF9FC3FF)
val StatBarPink: Color
    get() = Color(0xFFFFB3CC)
val CodeBlockBg: Color
    get() = Color(0xFFF3F4F6)
val CodeBlockBgArgb: Int
    get() = 0xFFF3F4F6.toInt()
val MdPreviewBg: Color
    get() = Color(0xFFF7F8FA)
val MdPreviewBgArgb: Int
    get() = 0xFFF7F8FA.toInt()
val MdScrim: Color
    get() = Color(0x14000000)
val MdInk: Color
    get() = Color(0xFF1A1B1E)
val MathWatermark: Color
    get() = Color(0x112B2B2B)
val IconStrokeLight: Color
    get() = Color(0xFFEEF2F9)
val BrandMint: Color
    get() = Color(0xFF79DCCF)
val BrandCoral: Color
    get() = Color(0xFFFF6A6A)
val BrandAzure: Color
    get() = Color(0xFF3B82F6)
val EdgeGlowPink: Color
    get() = Color(0xFFF7C9DD)
val SheetFlash: Color
    get() = Color(0xF2FFFFFF)
val DeepBackdrop: Color
    get() = Color(0xFF0B0E13)

val ArtCardBg: Color
    get() = Color(0xFFF7F8FA)
val ArtLine: Color
    get() = Color(0xFFE2E5EA)
val ArtLineSoft: Color
    get() = Color(0xFFE9ECF1)
val ArtShadow: Color
    get() = Color(0xFF2B2F36)

val ChargeStart: Color
    get() = Color(0xFF4D93F8)
val ChargeMid: Color
    get() = Color(0xFF9333EA)
val ChargeEnd: Color
    get() = Color(0xFF4C1D95)
val ChargeInk: Color
    get() = Color(0xFF8B5CF6)

val ChargeAuroraStart: Color
    get() = Color(0xFF34D399)
val ChargeAuroraMid: Color
    get() = Color(0xFF0EA5E9)
val ChargeAuroraEnd: Color
    get() = Color(0xFF0C4A6E)
val ChargeAuroraInk: Color
    get() = Color(0xFF0EA5E9)
val ChargeSunsetStart: Color
    get() = Color(0xFFFBBF24)
val ChargeSunsetMid: Color
    get() = Color(0xFFF97316)
val ChargeSunsetEnd: Color
    get() = Color(0xFF7C2D12)
val ChargeSunsetInk: Color
    get() = Color(0xFFEA580C)

const val HairLineWhiteArgb: Int = 0x22FFFFFF
const val HairLineBlackArgb: Int = 0x16000000

val SheetGlassDark: Color
    get() = Color(0xF21B1F26)
val GlassFaceDarkIce: Color
    get() = Color(0xFF18223A)
val GlassFaceDarkRose: Color
    get() = Color(0xFF2B1E33)
val GlassVertexScrim: Color
    get() = Color(0x66000000)
val GlowMint: Color
    get() = Color(0xFF9AE6E0)
val IconGradBlue: Color
    get() = Color(0xFF8FB4FF)
val IconGradOrange: Color
    get() = Color(0xFFFF9A62)
val CodeBgDark: Color
    get() = Color(0xFF23272F)
val CodeBgDarkArgb: Int
    get() = 0xFF23272F.toInt()
val MdPreviewBgDark: Color
    get() = Color(0xFF141518)
val MdPreviewBgDarkArgb: Int
    get() = 0xFF141518.toInt()
val GlbStageBgArgb: Int
    get() = 0xFF10131A.toInt()

val GlbBgPresets: List<Int>
    get() =
        listOf(
            0xFF10131A.toInt(),
            0xFF000000.toInt(),
            0xFF1B1F26.toInt(),
            0xFF23272F.toInt(),
            0xFF101B2D.toInt(),
        )
val MdScrimDark: Color
    get() = Color(0x33FFFFFF)

val AccentPresetBlue: Color
    get() = Color(0xFF4285F4)
val AccentPresetPurple: Color
    get() = Color(0xFF7C4DFF)

val MmLink: Color
    get() = if (DarkColors) Color(0xFF5A6472) else Color(0xFFB9C0CC)
val MmNodeBg: Color
    get() = if (DarkColors) Color(0xFF232930) else Color(0xFFFFFFFF)
val MmNodeBorder: Color
    get() = if (DarkColors) Color(0xFF39424F) else Color(0xFFD8DEE7)
val MmRootBg: Color
    get() = if (DarkColors) Color(0xFF2C3A52) else Color(0xFFEAF1FF)
val MmRootInk: Color
    get() = if (DarkColors) Color(0xFFCBDCFF) else Color(0xFF2C4C82)
val MmCanvasBg: Color
    get() = if (DarkColors) Color(0xFF181C22) else Color(0xFFF7F8FA)

val ChartAxis: Color
    get() = if (DarkColors) Color(0xFF4A5464) else Color(0xFFC6CEDA)
val ChartGrid: Color
    get() = if (DarkColors) Color(0xFF2A313B) else Color(0xFFEDF0F4)
val ChartInk: Color
    get() = if (DarkColors) Color(0xFFD5DCE6) else Color(0xFF33404F)
val ChartSeries1: Color
    get() = Color(0xFF4285F4)
val ChartSeries2: Color
    get() = Color(0xFF34A853)
val ChartSeries3: Color
    get() = Color(0xFFFBBC04)
val ChartSeries4: Color
    get() = Color(0xFFEA4335)
val ChartSeries5: Color
    get() = Color(0xFF7C4DFF)
val ChartSeries6: Color
    get() = Color(0xFF00ACC1)
val ChartSeries7: Color
    get() = Color(0xFFF06292)
val ChartSeries8: Color
    get() = Color(0xFF8D6E63)

private val FixedSeries =
    listOf(
        ChartSeries1,
        ChartSeries2,
        ChartSeries3,
        ChartSeries4,
        ChartSeries5,
        ChartSeries6,
        ChartSeries7,
        ChartSeries8,
    )

private var chartSeriesKey = Long.MIN_VALUE
private var chartSeriesCache: List<Color> = FixedSeries

fun chartSeriesColors(): List<Color> {
    if (!Cfg.mdChartTint) return FixedSeries
    val base = AccentBlue.toArgb()
    val key = (base.toLong() shl 1) or if (DarkColors) 1L else 0L
    if (key == chartSeriesKey && chartSeriesCache.isNotEmpty()) return chartSeriesCache
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(base, hsv)

    val sat = if (DarkColors) hsv[1].coerceIn(0.30f, 0.75f) else hsv[1].coerceIn(0.45f, 0.90f)
    val value = if (DarkColors) 0.88f else 0.76f
    val steps = listOf(0f, 38f, 78f, 138f, 192f, 252f, 300f, 332f)
    val out = steps.map { deg ->
        val c =
            hsv.copyOf().apply {
                this[0] = (hsv[0] + deg) % 360f
                this[1] = sat
                this[2] = value
            }
        Color(android.graphics.Color.HSVToColor(c))
    }
    chartSeriesKey = key
    chartSeriesCache = out
    return out
}

val StoryPaper: Color
    get() = if (DarkColors) Color(0xFF22262C) else Color(0xFFFBF9F4)
val StoryInkMuted: Color
    get() = if (DarkColors) Color(0xFF8A94A2) else Color(0xFF8A8378)
val StorySpeaker: Color
    get() = if (DarkColors) Color(0xFF9DC2FF) else Color(0xFF2F5FA8)

private data class Ink(val light: Long, val dark: Long)

private val Inks =
    listOf(
        Ink(0xFF5B6672, 0xFF9EAAB8),
        Ink(0xFF2F5FA8, 0xFF9DC2FF),
        Ink(0xFF1F7A75, 0xFF7FD9D2),
        Ink(0xFF2E7D4F, 0xFF8FD9AC),
        Ink(0xFF9A5B12, 0xFFE3AE55),
        Ink(0xFFB02A22, 0xFFF09A93),
        Ink(0xFF5B3FB0, 0xFFB4A2FF),
        Ink(0xFFA83C68, 0xFFF0A0BE),
    )

const val MD_INK_PRESETS: Int = 8

fun inkPreset(index: Int): Color {
    val p = Inks.getOrNull(index - 1) ?: return TextPrimary
    return Color(if (DarkColors) p.dark else p.light)
}

fun inkPresetSwatches(): List<Color> = (1..MD_INK_PRESETS).map { inkPreset(it) }

fun parseInk(raw: String): Color? {
    val s = raw.trim()
    if (s.isEmpty()) return null

    if (s.contains(',')) {
        val parts = s.split(',').map { it.trim().toIntOrNull() ?: return null }
        if (parts.size != 3 && parts.size != 4) return null
        if (parts.any { it !in 0..255 }) return null
        val a = if (parts.size == 4) parts[3] else 255

        return Color((a shl 24) or (parts[0] shl 16) or (parts[1] shl 8) or parts[2])
    }

    val hex =
        when {
            s.startsWith("0x", true) -> s.substring(2)
            s.startsWith("#") -> s.substring(1)
            else -> s
        }
    if (hex.isEmpty() || hex.any { it.digitToIntOrNull(16) == null }) return null
    return when (hex.length) {
        3 -> {

            val r = hex[0].digitToInt(16) * 17
            val g = hex[1].digitToInt(16) * 17
            val b = hex[2].digitToInt(16) * 17
            Color(android.graphics.Color.rgb(r, g, b))
        }
        6 -> Color(0xFF000000.toInt() or hex.toLong(16).toInt())
        8 -> Color(hex.toLong(16).toInt())
        else -> null
    }
}

fun inkOf(): Color {
    val i = Cfg.mdInk
    return when {
        i in 1..MD_INK_PRESETS -> inkPreset(i)
        i == 9 -> parseInk(Cfg.mdInkCustom) ?: TextPrimary
        else -> TextPrimary
    }
}

fun inkWeight(): FontWeight =
    when (Cfg.mdWeight) {
        1 -> FontWeight.Medium
        2 -> FontWeight.SemiBold
        3 -> FontWeight.Bold
        else -> FontWeight.Normal
    }

fun strongWeight(): FontWeight =
    when (Cfg.mdWeight) {
        0,
        1 -> FontWeight.SemiBold
        else -> FontWeight.Bold
    }

fun headWeight(): FontWeight =
    when (Cfg.mdWeight) {
        3 -> FontWeight.Bold
        else -> FontWeight.SemiBold
    }

val AccentPresetPink: Color
    get() = Color(0xFFE91E63)
val AccentPresetRed: Color
    get() = Color(0xFFEA4335)
val AccentPresetOrange: Color
    get() = Color(0xFFFF5722)
val AccentPresetYellow: Color
    get() = Color(0xFFFBBC04)
val AccentPresetGreen: Color
    get() = Color(0xFF34A853)
val AccentPresetTeal: Color
    get() = Color(0xFF00BCD4)