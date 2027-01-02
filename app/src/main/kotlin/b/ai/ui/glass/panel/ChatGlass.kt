/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.glass.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.DarkColors
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import b.ai.ui.glass.fx.GlassPerf

val LocalChatGlassBackdrop = staticCompositionLocalOf<Backdrop?> { null }

fun chatGlassActive(
    seNewRender: Boolean,
    hasBackdrop: Boolean,
    shaderSupported: Boolean,
    heavy: Boolean,
): Boolean = seNewRender && hasBackdrop && shaderSupported && heavy

@Composable
fun chatGlassOn(): Boolean =
    chatGlassActive(
        seNewRender = Cfg.seNewRender,
        hasBackdrop = LocalChatGlassBackdrop.current != null,
        shaderSupported = isRuntimeShaderSupported(),
        heavy = GlassPerf.body,
    )

@Composable
fun Modifier.chatGlassSurface(radius: Dp, tint: Color): Modifier {
    val backdrop = LocalChatGlassBackdrop.current
    val on =
        chatGlassActive(
            seNewRender = Cfg.seNewRender,
            hasBackdrop = backdrop != null,
            shaderSupported = isRuntimeShaderSupported(),
            heavy = GlassPerf.body,
        )
    if (!on) return flatSurface(radius, tint)
    if (GlassPerf.flat) {
        // Extreme performance mode keeps the blur only, the surface turns into a flat plane
        return this.glassFlatBlur(backdrop!!, RoundedCornerShape(radius))
    }
    return this.glassPanel(
        backdrop = backdrop!!,
        shape = remember(radius) { GlassShape(radius) },
        style = GlassDefaults.style(DarkColors),
        material = GlassMaterials.puredThinGlass(DarkColors),
        stroke =
            GlassEdgeStrokes.forTheme(
                isDark = DarkColors,
                light = GlassEdgeStrokes.SmallLight,
                dark = GlassEdgeStrokes.SmallDark,
            ),
        shadow = GlassShadows.Regular,
        shading = false,
        fallback = flatSurface(radius, tint),
    )
}

private fun flatSurface(radius: Dp, tint: Color): Modifier {
    val shape = RoundedCornerShape(radius)
    return Modifier.clip(shape).background(tint)
}

@Composable
fun inlineCodeTint(base: Color, glassOn: Boolean = chatGlassOn()): Color =
    if (glassOn) base.copy(alpha = INLINE_CODE_GLASS_ALPHA) else base

private const val INLINE_CODE_GLASS_ALPHA = 0.55f