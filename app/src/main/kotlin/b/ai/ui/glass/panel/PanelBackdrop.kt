/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Page level backdrop that lets ordinary setting cards borrow the input box glass.
 *
 * The settings widgets are shared with pages that have no backdrop, so they stay solid there.
 * A page that provides [LocalPanelBackdrop] turns its cards into the same glass panel the chat
 * input box uses without touching any of those call sites.
 */

package b.ai.ui.glass.panel

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

// Null means the page keeps the solid cards, only a page with its own backdrop sets this
val LocalPanelBackdrop = androidx.compose.runtime.staticCompositionLocalOf<Backdrop?> { null }

// Records the page background only, the content subtree stays out of the layer on purpose
//
// The captured node also holds the cards that sample this very layer. Recording drawContent would
// make the layer the parent of the glass panels reading it, hwui would then walk that cycle in
// prepareTreeImpl until the render thread stack overflows, which is the crash this class ships a
// fix for. A background only layer keeps the glass blurring the page behind it and can never
// reference a node of the subtree it is recorded from
@Composable
fun rememberPanelBackdrop(): LayerBackdrop? {
    if (!isRuntimeShaderSupported()) return null
    val density = LocalDensity.current
    return rememberLayerBackdrop {
        if (panelLayerRecordsPageBg()) drawPageBg(density)
        if (panelLayerRecordsContent()) drawContent()
    }
}

// Single source of truth for what the panel layer records, the tests pin both answers
internal fun panelLayerRecordsPageBg(): Boolean = true

// Content stays out of the layer: the capture node hosts the cards that sample it, so recording
// the subtree would make the layer its own ancestor and overflow the render thread stack
internal fun panelLayerRecordsContent(): Boolean = false

// Only a measured layer can be captured, so the null case stays a plain modifier
fun Modifier.capturePanelBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null) this else layerBackdrop(backdrop)

// One glass panel card, the same panel the chat input box paints
@Composable
fun Modifier.panelCard(backdrop: Backdrop?, radius: Dp = 20.dp): Modifier =
    fillMaxWidth().panelGlass(backdrop, radius)

// Convenience wrapper that also applies the inner padding of a card
@Composable
fun PanelCard(
    backdrop: Backdrop?,
    modifier: Modifier = Modifier,
    radius: Dp = 20.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    androidx.compose.foundation.layout.Column(
        Modifier.panelCard(backdrop, radius).then(modifier),
        content = content,
    )
}