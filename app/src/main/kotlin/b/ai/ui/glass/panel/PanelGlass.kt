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

package b.ai.ui.glass.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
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
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import b.ai.ui.glass.fx.GlassPerf

// A page can drop the drop shadow of every panel it hosts without touching any card call site
val LocalPanelShadow = staticCompositionLocalOf { true }

// Dialogs pass ignorePerfGate because opening a modal sets GlassPerf.dialog and would otherwise
// drop every panel back to the flat fallback exactly when the dialog is on screen
@Composable
fun Modifier.panelGlass(
    backdrop: Backdrop?,
    radius: Dp = 20.dp,
    ignorePerfGate: Boolean = false,
): Modifier {
    val shape = remember(radius) { GlassShape(radius) }
    val perfOk = ignorePerfGate || GlassPerf.body
    val glassOn = backdrop != null && isRuntimeShaderSupported() && perfOk
    if (glassOn && GlassPerf.flat) {
        // Extreme performance mode keeps the backdrop blur and drops every glass sampling pass,
        // so the panel stays a flat blurred plane instead of a refracting glass body
        val flatShape = remember(radius) { RoundedCornerShape(radius) }
        return this.glassFlatBlur(backdrop!!, flatShape)
    }
    if (glassOn) {
        return this.glassPanel(
            backdrop = backdrop!!,
            shape = shape,
            style = GlassDefaults.style(DarkColors),
            material = GlassMaterials.puredThinGlass(DarkColors),
            stroke =
                GlassEdgeStrokes.forTheme(
                    isDark = DarkColors,
                    light = GlassEdgeStrokes.SmallLight,
                    dark = GlassEdgeStrokes.SmallDark,
                ),
            // A null shadow makes glassPanel skip its shadow node entirely
            shadow = panelShadowOf(LocalPanelShadow.current),
            shading = false,
            fallback = flatCard(radius),
        )
    }
    return flatCard(radius)
}

// Single decision point so the shadow toggle stays testable without a composition
internal fun panelShadowOf(enabled: Boolean) = if (enabled) GlassShadows.Regular else null

internal fun flatCard(radius: Dp): Modifier {
    val shape = RoundedCornerShape(radius)
    return Modifier.clip(shape).background(SurfaceCard).border(1.dp, BorderGray, shape)
}