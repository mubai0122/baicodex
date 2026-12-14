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

// Story reader palette: paper tone behind the narrative card and the muted ink for stage
// directions such as scene separators or narration asides.
val StoryPaper: Color get() = if (DarkColors) Color(0xFF22262C) else Color(0xFFFBF9F4)
val StoryInkMuted: Color get() = if (DarkColors) Color(0xFF8A94A2) else Color(0xFF8A8378)
val StorySpeaker: Color get() = if (DarkColors) Color(0xFF9DC2FF) else Color(0xFF2F5FA8)
val AccentPresetPink: Color get() = Color(0xFFE91E63)
val AccentPresetRed: Color get() = Color(0xFFEA4335)
val AccentPresetOrange: Color get() = Color(0xFFFF5722)
val AccentPresetYellow: Color get() = Color(0xFFFBBC04)
val AccentPresetGreen: Color get() = Color(0xFF34A853)
val AccentPresetTeal: Color get() = Color(0xFF00BCD4)