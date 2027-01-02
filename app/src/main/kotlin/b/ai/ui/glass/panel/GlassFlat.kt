/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-02
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Flat glass body used by the extreme performance mode.
 *
 * The mode keeps the backdrop blur the composer already pays for and drops every other glass
 * sampling pass: the refraction lens shader, the rim and edge strokes, the continuous mask and
 * the material colour blend layers. A surface rendered through this pipeline is a plain blurred
 * plane, so the per frame cost falls back to a single blur pass.
 */

package b.ai.ui.glass.panel

import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.blur
import top.yukonga.miuix.kmp.blur.drawBackdrop

// Blur radius of the flat body, it matches the thin glass material the panels normally use
internal val FlatGlassBlur: Dp = 20.dp

// Pure gate of the flat body so a test can pin it without a composition
internal fun glassFlatOn(perfSwitch: Boolean): Boolean = perfSwitch

// Blur only glass: no lens, no rim, no edge stroke and no colour blend layers
fun Modifier.glassFlatBlur(
    backdrop: Backdrop,
    shape: Shape,
    blurDp: Dp = FlatGlassBlur,
): Modifier {
    if (blurDp <= 0.dp) return this
    return this.drawBackdrop(
        backdrop = backdrop,
        shape = { shape },
        effects = {
            padding = maxOf(padding, FlatGlassPadding.toPx())
            blur(blurDp.toPx())
        },
    )
}

// Padding the blur needs so the kernel reach never clips at the silhouette
private val FlatGlassPadding = 40.dp