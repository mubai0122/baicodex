/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.app

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontFamily
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.AccentPresetBlue
import b.ai.ui.theme.AccentPresetGreen
import b.ai.ui.theme.AccentPresetOrange
import b.ai.ui.theme.AccentPresetPink
import b.ai.ui.theme.AccentPresetPurple
import b.ai.ui.theme.AccentPresetRed
import b.ai.ui.theme.AccentPresetTeal
import b.ai.ui.theme.AccentPresetYellow
import b.ai.ui.theme.FontStore
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.withFont
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.basic.Scaffold
import top.yukonga.miuix.kmp.theme.ColorSchemeMode
import top.yukonga.miuix.kmp.theme.LocalContentColor
import top.yukonga.miuix.kmp.theme.MiuixTheme
import top.yukonga.miuix.kmp.theme.ThemeColorSpec
import top.yukonga.miuix.kmp.theme.ThemeController
import top.yukonga.miuix.kmp.theme.ThemePaletteStyle
import top.yukonga.miuix.kmp.theme.platformDynamicColors
import top.yukonga.miuix.kmp.utils.MiuixPopupUtils.Companion.MiuixPopupHost
import b.ai.ui.app.theme.AppearanceAccentColor
import b.ai.ui.app.theme.AppearancePaletteStyle
import b.ai.ui.app.theme.AppearanceSettings
import b.ai.ui.app.theme.AppearanceThemeMode
import b.ai.ui.app.theme.LocalAppearanceSettings
import b.ai.ui.app.theme.LocalGlassSceneBackdrop
import b.ai.ui.app.theme.LocalTopLayer

@Composable
fun AgentAppTheme(
    appearance: AppearanceSettings,
    provideGlassHost: Boolean = false,
    onResolvedDarkModeChange: (Boolean) -> Unit = {},
    content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    val isDark =
        when (appearance.themeMode) {
            AppearanceThemeMode.SYSTEM -> systemDark
            AppearanceThemeMode.LIGHT -> false
            AppearanceThemeMode.DARK -> true
        }
    val colorSchemeMode =
        when {
            !appearance.monetEnabled && appearance.themeMode == AppearanceThemeMode.LIGHT ->
                ColorSchemeMode.Light
            !appearance.monetEnabled && appearance.themeMode == AppearanceThemeMode.DARK ->
                ColorSchemeMode.Dark
            !appearance.monetEnabled -> ColorSchemeMode.System
            appearance.themeMode == AppearanceThemeMode.LIGHT -> ColorSchemeMode.MonetLight
            appearance.themeMode == AppearanceThemeMode.DARK -> ColorSchemeMode.MonetDark
            else -> ColorSchemeMode.MonetSystem
        }
    val systemSeedColor =
        if (
            appearance.monetEnabled &&
                appearance.accentColor == AppearanceAccentColor.SYSTEM &&
                appearance.paletteStyle != AppearancePaletteStyle.TONAL_SPOT
        ) {
            platformDynamicColors(isDark).primary
        } else {
            null
        }
    val keyColor =
        when {
            !appearance.monetEnabled -> null
            appearance.accentColor == AppearanceAccentColor.SYSTEM -> systemSeedColor
            else -> appearance.accentColor.seedColor()
        }
    val controller =
        remember(appearance, colorSchemeMode, keyColor, isDark) {
            ThemeController(
                colorSchemeMode = colorSchemeMode,
                keyColor = keyColor,
                colorSpec = ThemeColorSpec.Spec2025,
                paletteStyle = appearance.paletteStyle.toMiuixPaletteStyle(),
                isDark = isDark,
            )
        }

    LaunchedEffect(isDark) { onResolvedDarkModeChange(isDark) }

    val uiFam = FontStore.family(Cfg.uiFontFile) ?: FontFamily.Default
    val mxStyles = MiuixTheme.textStyles
    val mxStyled = remember(mxStyles, uiFam) { mxStyles.withFont(uiFam) }

    MiuixTheme(controller = controller, textStyles = mxStyled) {
        val baseColors = MiuixTheme.colorScheme
        val pureBlack = appearance.monetEnabled && appearance.pureBlackEnabled && isDark
        val themedColors =
            remember(baseColors, pureBlack) {
                if (pureBlack) {
                    baseColors.copy(
                        background = ScrimBlack,
                        surface = ScrimBlack,
                    )
                } else {
                    baseColors
                }
            }

        MiuixTheme(colors = themedColors) {
            CompositionLocalProvider(
                LocalContentColor provides themedColors.onBackground,
                LocalAppearanceSettings provides appearance,
            ) {
                if (provideGlassHost) {
                    val surfaceColor = themedColors.surface
                    val delegateBackdrop = rememberGlassBackdrop(surfaceColor)
                    val sceneBackdrop =
                        remember(delegateBackdrop, surfaceColor) {
                            delegateBackdrop?.let {
                                DemandSceneBackdrop(it, fallbackColor = surfaceColor)
                            }
                        }
                    val topLayer = remember { TopLayerState() }
                    var hasActiveMiuixPopup by remember { mutableStateOf(false) }
                    var hasActiveTopLayerOverlay by remember { mutableStateOf(false) }
                    val hasActiveOverlay = hasActiveMiuixPopup || hasActiveTopLayerOverlay
                    val captureActive = hasActiveOverlay || sceneBackdrop?.isActive == true
                    if (sceneBackdrop != null) {
                        SideEffect {
                            sceneBackdrop.setDelegateAttached(captureActive)
                        }
                        LaunchedEffect(sceneBackdrop.isActive, hasActiveOverlay) {
                            if (!sceneBackdrop.isActive || hasActiveOverlay) return@LaunchedEffect
                            while (sceneBackdrop.isActive && !hasActiveOverlay) {
                                delay(250L)
                                sceneBackdrop.refreshIdleState()
                            }
                        }
                    }
                    Scaffold(
                        modifier = Modifier.fillMaxSize(),
                        containerColor = Color.Transparent,
                        contentWindowInsets = WindowInsets(0),
                        popupHost = {
                            Box(
                                modifier =
                                    Modifier.onSizeChanged { size ->
                                        hasActiveMiuixPopup = size.width > 0 && size.height > 0
                                    },
                            ) {
                                MiuixPopupHost()
                            }
                        },
                    ) {
                        CompositionLocalProvider(
                            LocalGlassSceneBackdrop provides sceneBackdrop,
                            LocalTopLayer provides topLayer,
                        ) {
                            Box(modifier = Modifier.fillMaxSize()) {
                                Box(
                                    modifier =
                                        Modifier.fillMaxSize()
                                            .captureGlassBackdrop(
                                                if (captureActive) delegateBackdrop else null,
                                            ),
                                ) {
                                    content()
                                }
                                TopLayerHost(
                                    state = topLayer,
                                    onActiveOverlayChanged = { hasActiveTopLayerOverlay = it },
                                )
                            }
                        }
                    }
                } else {
                    content()
                }
            }
        }
    }
}

private fun AppearancePaletteStyle.toMiuixPaletteStyle(): ThemePaletteStyle =
    when (this) {
        AppearancePaletteStyle.TONAL_SPOT -> ThemePaletteStyle.TonalSpot
        AppearancePaletteStyle.NEUTRAL -> ThemePaletteStyle.Neutral
        AppearancePaletteStyle.VIBRANT -> ThemePaletteStyle.Vibrant
        AppearancePaletteStyle.EXPRESSIVE -> ThemePaletteStyle.Expressive
        AppearancePaletteStyle.RAINBOW -> ThemePaletteStyle.Rainbow
        AppearancePaletteStyle.FRUIT_SALAD -> ThemePaletteStyle.FruitSalad
        AppearancePaletteStyle.MONOCHROME -> ThemePaletteStyle.Monochrome
        AppearancePaletteStyle.FIDELITY -> ThemePaletteStyle.Fidelity
        AppearancePaletteStyle.CONTENT -> ThemePaletteStyle.Content
        AppearancePaletteStyle.CMF -> ThemePaletteStyle.Cmf
    }

private fun AppearanceAccentColor.seedColor(): Color =
    when (this) {
        AppearanceAccentColor.SYSTEM,
        AppearanceAccentColor.BLUE -> AccentPresetBlue
        AppearanceAccentColor.PURPLE -> AccentPresetPurple
        AppearanceAccentColor.PINK -> AccentPresetPink
        AppearanceAccentColor.RED -> AccentPresetRed
        AppearanceAccentColor.ORANGE -> AccentPresetOrange
        AppearanceAccentColor.YELLOW -> AccentPresetYellow
        AppearanceAccentColor.GREEN -> AccentPresetGreen
        AppearanceAccentColor.TEAL -> AccentPresetTeal
    }
