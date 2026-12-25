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

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import b.ai.core.cfg.app.Cfg
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController

private val AppShapes =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(14.dp),
        large = RoundedCornerShape(20.dp),
        extraLarge = RoundedCornerShape(26.dp),
    )

@Composable
fun BaiTheme(content: @Composable () -> Unit) {

    val dark =
        when (Cfg.darkTheme) {
            1 -> false
            2 -> true
            else -> isSystemInDarkTheme()
        }
    DarkColors = dark

    ThemeTint = Cfg.themeTint
    val scheme =
        if (dark) {
            darkColorScheme(
                primary = AccentBlue,
                onPrimary = DeepBackdrop,
                primaryContainer = AccentBlueSoft,
                onPrimaryContainer = AccentBlue,
                secondary = TextSecondary,
                onSecondary = DeepBackdrop,
                background = BgGray,
                onBackground = TextPrimary,
                surface = SurfaceWhite,
                onSurface = TextPrimary,
                surfaceVariant = SurfaceMuted,
                onSurfaceVariant = TextSecondary,
                outline = BorderGray,
                outlineVariant = BorderGray,
                error = DangerRed,
                onError = DeepBackdrop,
                errorContainer = DangerRedSoft,
                onErrorContainer = DangerRed,
            )
        } else {
            lightColorScheme(
                primary = AccentBlue,
                onPrimary = SurfaceWhite,
                primaryContainer = AccentBlueSoft,
                onPrimaryContainer = AccentBlue,
                secondary = TextSecondary,
                onSecondary = SurfaceWhite,
                background = BgGray,
                onBackground = TextPrimary,
                surface = SurfaceWhite,
                onSurface = TextPrimary,
                surfaceVariant = SurfaceMuted,
                onSurfaceVariant = TextSecondary,
                outline = BorderGray,
                outlineVariant = BorderGray,
                error = DangerRed,
                onError = SurfaceWhite,
                errorContainer = DangerRedSoft,
                onErrorContainer = DangerRed,
            )
        }

    val base = LocalDensity.current
    val scale = Cfg.fontScale.coerceIn(0.8f, 1.4f)

    val uiFam = FontStore.family(Cfg.uiFontFile) ?: FontFamily.Default
    val aiFam = FontStore.family(Cfg.aiFontFile) ?: uiFam
    val userFam = FontStore.family(Cfg.userFontFile) ?: uiFam
    val baseStyle = LocalTextStyle.current
    CompositionLocalProvider(
        LocalDensity provides Density(base.density, base.fontScale * scale),
        LocalTextStyle provides baseStyle.copy(fontFamily = uiFam),
        LocalAiFont provides aiFam,
        LocalUserFont provides userFam,
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = appTypography(uiFam),
            shapes = AppShapes,
        ) {
            val miuixController =
                remember(dark) {
                    ThemeController(
                        colorSchemeMode = if (dark) ColorSchemeMode.Dark else ColorSchemeMode.Light,
                        colorSpec = ThemeColorSpec.Spec2025,
                        isDark = dark,
                    )
                }

            val mxStyles = MiuixTheme.textStyles
            val mxStyled = remember(mxStyles, uiFam) { mxStyles.withFont(uiFam) }
            MiuixTheme(controller = miuixController, textStyles = mxStyled) { content() }
        }
    }
}
