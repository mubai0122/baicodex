/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 16:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Glass body for the plain buttons and the policy chips.
 *
 * A page that owns a miuix layer backdrop provides it here, then every ghost button and chip on
 * that page switches to the same thin glass the chat input box paints. Without a backdrop, or with
 * the switch off, the widget keeps the old flat fill, so a page that never set a backdrop is
 * untouched.
 */
package b.ai.ui.glass.panel

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.SurfaceWhite
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.liquidBg

// Null keeps the flat look, a page with its own miuix layer hands its backdrop down here
val LocalGlassBtnBackdrop = staticCompositionLocalOf<Backdrop?> { null }

// Single decision point so the switch can be pinned by a test without a composition
internal fun btnGlassOn(
    switchOn: Boolean,
    hasBackdrop: Boolean,
    shaderOk: Boolean,
    heavy: Boolean,
): Boolean = switchOn && hasBackdrop && shaderOk && heavy

// Radius of the two button faces, kept apart from the card corner so they stay distinguishable
internal val GhostBtnRadius = 12.dp

internal val ChipBtnRadius = 8.dp

// Ghost button and chip shell: the glass wins, the flat fallback keeps the previous look
@Composable
fun Modifier.btnGlass(
    radius: Dp,
    veil: Float = 0.22f,
    tint: Color = SurfaceWhite,
    flatBorder: Boolean = true,
): Modifier {
    val backdrop = LocalGlassBtnBackdrop.current
    val shape = remember(radius) { RoundedCornerShape(radius) }
    val on =
        btnGlassOn(
            switchOn = Cfg.seNewBtn,
            hasBackdrop = backdrop != null,
            shaderOk = isRuntimeShaderSupported(),
            heavy = GlassPerf.heavy,
        )
    if (on) {
        // The tint sits under the glass so a selected chip keeps its colour through the blur
        var m = this
        if (tint != SurfaceWhite) m = m.background(tint, shape)
        return m.panelGlass(backdrop, radius)
    }
    val flat = liquidBg(shape, tint = tint, veil = veil, gate = 0.dp)
    return if (flatBorder) flat.border(1.dp, BorderGray, shape) else flat
}