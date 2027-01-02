/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.miuix

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.panel.glassFlatBlur
import b.ai.ui.theme.BgGray
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
internal fun rememberChatBackdrop(): LayerBackdrop? {

    if (!isRuntimeShaderSupported()) return null

    val d = LocalDensity.current
    return rememberLayerBackdrop {
        drawPageBg(d)
        drawContent()
    }
}

internal fun Modifier.captureChatBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null) this else layerBackdrop(backdrop)

@Composable
internal fun ChatTopBarBackdrop(
    backdrop: Backdrop?,
    backgroundColor: Color,
    overhang: Dp = 20.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {

    val progressive =
        backdrop != null && isRuntimeShaderSupported() && GlassPerf.body && Cfg.gradBlur
    val background =
        if (progressive) {
            val tint =
                remember(backgroundColor) {
                    listOf(BlendColorEntry(backgroundColor.copy(alpha = 0.06f)))
                }

            val scrim =
                remember(backgroundColor) {
                    Brush.verticalGradient(
                        0f to backgroundColor.copy(alpha = 0.18f),
                        0.3f to backgroundColor.copy(alpha = 0.12f),
                        0.55f to backgroundColor.copy(alpha = 0.08f),
                        0.78f to backgroundColor.copy(alpha = 0.04f),
                        0.92f to backgroundColor.copy(alpha = 0.01f),
                        1f to Color.Transparent,
                    )
                }
            Modifier.progressiveTextureBlur(
                    backdrop = backdrop,
                    shape = RectangleShape,
                    gradient = ProgressiveBlur.Top.copy(curve = 0.25f),
                    blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                    colors = BlurDefaults.blurColors(blendColors = tint),
                )
                .drawWithContent {
                    drawContent()
                    drawRect(brush = scrim)
                }
        } else {

            Modifier.background(
                remember(backgroundColor) { GlassTopAppBarDefaults.bandBrush(backgroundColor) },
            )
        }
    ChatBackdropLayout(
        modifier = modifier,
        backgroundHeight = { h -> h + overhang.roundToPx() },
        backgroundModifier = background,
        content = content,
    )
}

@Composable
private fun ChatBackdropLayout(
    backgroundHeight: Density.(Int) -> Int,
    modifier: Modifier,
    backgroundModifier: Modifier,
    content: @Composable () -> Unit,
) {
    Layout(
        modifier = modifier,
        content = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {}
            Box(modifier = backgroundModifier)
            Box { content() }
        },
    ) { measurables, constraints ->
        val foreground = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(foreground.width)
        val height = constraints.constrainHeight(foreground.height)
        val backdropHeight = backgroundHeight(height)
        val background = measurables[1].measure(Constraints.fixed(width, backdropHeight))
        layout(width, height) {
            background.placeRelative(0, 0)
            foreground.placeRelative(0, 0)
        }
    }
}

@Composable
internal fun ChatTopBar(
    backdrop: Backdrop?,
    onOpenDrawer: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.surface.luminanceOf() < 0.5f

    ChatTopBarBackdrop(backdrop = backdrop, backgroundColor = BgGray, modifier = modifier) {
        Row(
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            GlassCircleButton(
                size = 40.dp,
                hitSize = 52.dp,
                backdrop = backdrop,
                isDark = isDark,
                onClick = { onOpenDrawer() },
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.b4_open_drawer),
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp),
                )
            }
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            actions()
        }
    }
}

@Composable
internal fun GlassCircleButton(
    size: Dp,
    backdrop: Backdrop?,
    isDark: Boolean,
    onClick: () -> Unit,
    hitSize: Dp = size,
    content: @Composable () -> Unit,
) {
    val shape = remember(size) { GlassShape(size / 2) }
    val fallbackColor = GlassTopAppBarDefaults.buttonFill()
    Box(
        Modifier.size(hitSize)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        val fallback =
            Modifier.clip(androidx.compose.foundation.shape.CircleShape)
                .squircleSurface(color = fallbackColor, cornerRadius = size / 2)
        Box(
            Modifier.size(size).then(
                if (backdrop != null && isRuntimeShaderSupported() && GlassPerf.flat) {
                    // Extreme performance mode keeps the blur and drops the glass sampling passes
                    Modifier.glassFlatBlur(backdrop, androidx.compose.foundation.shape.CircleShape)
                } else {
                    Modifier.glassPanel(
                        backdrop = backdrop,
                        shape = shape,
                        style = GlassDefaults.style(isDark),
                        material = GlassTopAppBarDefaults.buttonMaterial(),
                        stroke = GlassTopAppBarDefaults.buttonStroke(),
                        shadow = GlassShadows.Regular,
                        shading = false,
                        fallback = fallback,
                    )
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

private fun Modifier.miuixTap(onClick: () -> Unit): Modifier = this.clickable(onClick = onClick)

private fun Color.luminanceOf(): Float = (0.299f * red + 0.587f * green + 0.114f * blue)