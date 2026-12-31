/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.glass.fx

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.ScrimBlack
import androidx.compose.ui.platform.LocalDensity
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import top.yukonga.miuix.kmp.blur.Backdrop as MiuixBackdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop as MiuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.panel.pageBg

class CardSlot {
    var rect by mutableStateOf(Rect.Zero)
}

// What a shared page layer records, the two answers are pinned by PageBgLayerTest
internal data class PageBgLayerRecipe(val pageBg: Boolean, val content: Boolean)

// Recording the content subtree turns the layer into the ancestor of the widgets that sample it,
// hwui would then walk that cycle in prepareTreeImpl until the render thread stack overflows, so
// the shared layer keeps the page background only and stays cycle free
internal fun pageBgLayerRecipe(): PageBgLayerRecipe =
    PageBgLayerRecipe(pageBg = true, content = false)

// Page background only layer for the buttons and defects that sit inside the recorded subtree
@Composable
fun rememberPageBgBackdrop(): MiuixLayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    val recipe = pageBgLayerRecipe()
    val density = LocalDensity.current
    return rememberMiuixBackdrop {
        if (recipe.pageBg) drawPageBg(density)
        if (recipe.content) drawContent()
    }
}

// Only a measured layer can be captured, so the null case stays a plain modifier
fun Modifier.capturePageBgBackdrop(backdrop: MiuixLayerBackdrop?): Modifier =
    if (backdrop == null) this else this.miuixLayerBackdrop(backdrop)

val LocalCardSlot = compositionLocalOf<CardSlot?> { null }

// Dialogs draw the same miuix blur as the input box, so they need a miuix layer backdrop that is
// captured from the page behind the modal instead of the card backdrop used inside the page
val LocalOverlayBackdrop = compositionLocalOf<MiuixBackdrop?> { null }

@Composable
fun BackdropHost(
    active: Boolean,
    scrim: Boolean = true,
    content: @Composable () -> Unit,
    overlay: @Composable () -> Unit,
) {
    val backdrop = rememberLayerBackdrop()
    val slot = remember { CardSlot() }
    val density = LocalDensity.current
    // The dialog shell copies the input box blur, which samples a miuix backdrop of the page body
    val overlayBackdrop: MiuixLayerBackdrop? =
        if (isRuntimeShaderSupported())
            rememberMiuixBackdrop {
                drawPageBg(density)
                drawContent()
            }
        else null

    val modal = active && scrim
    DisposableEffect(modal) {
        GlassPerf.dialog = modal
        onDispose { if (modal) GlassPerf.dialog = false }
    }

    val fade by
        animateFloatAsState(
            targetValue = if (active) 1f else 0f,
            animationSpec = tween(180),
            label = "backdropFade",
        )
    val scrimAlpha by
        animateFloatAsState(
            targetValue = if (active && scrim) 1f else 0f,
            animationSpec = tween(200),
            label = "backdropScrim",
        )

    Box(Modifier.fillMaxSize()) {
        Box(
            Modifier.fillMaxSize()
                .layerBackdrop(backdrop)
                .then(
                    // A null backdrop keeps the page untouched and the dialog falls back to a flat card
                    if (overlayBackdrop == null) Modifier
                    else Modifier.miuixLayerBackdrop(overlayBackdrop)
                )
        ) { content() }

        // The full screen blur is only a stand in for the old card glass, the opaque dialogs now
        // blur their own body so keeping both would blur twice and cost two passes
        if (fade > 0.01f && modal && GlassPerf.device && overlayBackdrop == null) {
            Box(
                Modifier.fillMaxSize()
                    .graphicsLayer { alpha = fade }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        effects = { blur(Cfg.glassBlur.dp.toPx()) },
                    ),
            )
        }

        if (scrimAlpha > 0f) {

            val base = if (DarkColors) 0.45f else 0.26f
            Box(Modifier.fillMaxSize().background(ScrimBlack.copy(alpha = base * scrimAlpha)))
        }

        CompositionLocalProvider(
            LocalCardSlot provides slot,
            LocalOverlayBackdrop provides overlayBackdrop,
        ) {
            if (active) overlay()
        }
    }
}