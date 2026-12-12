/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-08 22:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.glass

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.SurfaceCard
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/**
 * Panel surface for the chat @ and / candidate panels: the very same glass material as the
 * composer (thin glass + small edge stroke + regular shadow), so the panel reads as one surface
 * that grew out of the input box. Falls back to a flat card when no backdrop is wired or the
 * device has no runtime shader support.
 */
@Composable
fun Modifier.panelGlass(backdrop: Backdrop?, radius: Dp = 20.dp): Modifier {
    val shape = remember(radius) { GlassShape(radius) }
    val glassOn = backdrop != null && isRuntimeShaderSupported() && GlassPerf.heavy
    if (glassOn) {
        return this.glassPanel(
            backdrop = backdrop!!,
            shape = shape,
            style = GlassDefaults.style(DarkColors),
            material = GlassMaterials.puredThinGlass(DarkColors),
            stroke = GlassEdgeStrokes.forTheme(
                isDark = DarkColors,
                light = GlassEdgeStrokes.SmallLight,
                dark = GlassEdgeStrokes.SmallDark
            ),
            shadow = GlassShadows.Regular,
            shading = false,
            fallback = flatCard(radius)
        )
    }
    return flatCard(radius)
} //panel glass surface

/** Flat fallback used when glass is unavailable */
private fun flatCard(radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return Modifier.clip(shape).background(SurfaceCard).border(1.dp, BorderGray, shape)
} //flat fallback