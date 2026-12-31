/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.base

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import b.ai.R
import b.ai.ui.dialog.PickCard
import b.ai.ui.glass.fx.LocalOverlayBackdrop
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal class PickItem(val label: String, val selected: Boolean, val onPick: () -> Unit)

// Picker entry point passed down so tabs do not each carry an extra callback parameter
internal val LocalPicker =
    staticCompositionLocalOf<(String, List<PickItem>) -> Unit> { { _, _ -> } }

@Composable
internal fun SelectRow(
    label: String,
    value: String,
    desc: String? = null,
    onClick: () -> Unit,
    open: Boolean = false,
    enabled: Boolean = true,
    menu: @Composable BoxScope.(DpSize) -> Unit = {},
) {
    Row(
        Modifier.fillMaxWidth()
            .alpha(if (enabled) 1f else 0.38f)
            .heightIn(min = 44.dp)
            .tap(enabled) { onClick() }
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 13.5.sp, color = TextPrimary)
            if (desc != null) Text(desc, fontSize = 10.5.sp, color = TextSecondary)
        }
        Spacer(Modifier.width(10.dp))
        val den = LocalDensity.current
        var pill by remember { mutableStateOf(DpSize.Zero) }

        val arrow by
            animateFloatAsState(
                targetValue = if (open) 180f else 0f,
                animationSpec = tween(durationMillis = 180),
                label = "selectArrow",
            )
        Box(
            Modifier.onSizeChanged {
                pill = with(den) { DpSize(it.width.toDp(), it.height.toDp()) }
            },
        ) {
            Row(
                Modifier.background(AccentBlueSoft, RoundedCornerShape(9.dp))
                    .padding(start = 9.dp, end = 5.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(value, fontSize = 12.sp, color = AccentBlue, maxLines = 1)
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = AccentBlue,
                    modifier = Modifier.size(15.dp).rotate(arrow),
                )
            }
            menu(pill)
        }
    }
}

// Menu width follows the screen so a dropdown never spans the whole width
internal fun selectMenuWidth(screenWidth: Dp): Dp =
    (screenWidth * 0.5f).coerceAtMost(300.dp).coerceAtLeast(140.dp).coerceAtMost(screenWidth - 24.dp)

@Composable
internal fun <T> SelectField(
    label: String,
    value: String,
    options: List<T>,
    desc: String? = null,
    optionLabel: @Composable (T) -> String,
    isSelected: (T) -> Boolean,
    enabled: Boolean = true,
    onSelect: (T) -> Unit,
) {
    var open by remember { mutableStateOf(false) }

    var shown by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val labels = ArrayList<String>(options.size)
    for (o in options) labels.add(optionLabel(o))

    // The menu keeps a fixed share of the screen instead of a hard coded width
    val cfg = LocalConfiguration.current
    val menuW = selectMenuWidth(cfg.screenWidthDp.dp)
    val den = LocalDensity.current
    val gapPx = with(den) { 4.dp.roundToPx() }
    val padPx = with(den) { 8.dp.roundToPx() }
    val pos = remember(gapPx, padPx) { MenuPos(gapPx, padPx) }

    val close: (() -> Unit) -> Unit = { after ->
        shown = false
        scope.launch {
            delay(110)
            open = false
            after()
        }
    }
    SelectRow(
        label,
        value,
        desc,
        onClick = {
            if (!enabled) return@SelectRow
            if (open) close {}
            else {
                shown = false
                open = true
            }
        },
        open = open,
        enabled = enabled,
    ) { _ ->
        if (open) {
            Popup(
                popupPositionProvider = pos,
                onDismissRequest = { close {} },
                properties = PopupProperties(focusable = true),
            ) {
                LaunchedEffect(Unit) { shown = true }
                AnimatedVisibility(
                    visible = shown,
                    enter =
                        fadeIn(tween(140)) +
                            scaleIn(
                                animationSpec = tween(160),
                                initialScale = 0.92f,
                                transformOrigin = TransformOrigin(1f, 0f),
                            ),
                    exit =
                        fadeOut(tween(100)) +
                            scaleOut(
                                animationSpec = tween(120),
                                targetScale = 0.96f,
                                transformOrigin = TransformOrigin(1f, 0f),
                            ),
                ) {
                    // The dropdown floats over the page, so it blurs against the overlay backdrop.
                    // The width lives on an outer Box because panelGlass brings a layout node whose
                    // own measure ends up spanning the whole popup window, overriding any width that
                    // is chained after it
                    Box(Modifier.requiredWidth(menuW)) {
                        Column(
                            Modifier.fillMaxWidth()
                                .panelGlass(LocalOverlayBackdrop.current, 12.dp, ignorePerfGate = true)
                                .heightIn(max = 320.dp)
                                .verticalScroll(glassScrollState())
                                .padding(vertical = 4.dp),
                        ) {
                            options.forEachIndexed { i, o ->
                                Row(
                                    Modifier.fillMaxWidth()
                                        .tap { close { onSelect(o) } }
                                        .padding(horizontal = 12.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        labels[i],
                                        fontSize = 12.5.sp,
                                        color = if (isSelected(o)) AccentBlue else TextPrimary,
                                        modifier = Modifier.weight(1f),
                                    )
                                    if (isSelected(o)) {
                                        Icon(
                                            Icons.Filled.Check,
                                            contentDescription = null,
                                            tint = AccentBlue,
                                            modifier = Modifier.size(14.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun PickSheet(title: String, items: List<PickItem>, onClose: () -> Unit) {
    // Picker cards use the narrow shell so the list never touches the screen edges
    PickCard(onDismiss = onClose) {
        Text(title, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Column(
            Modifier.heightIn(max = 380.dp).verticalScroll(glassScrollState()),
        ) {
            items.forEach { o ->
                Row(
                    Modifier.fillMaxWidth()
                        .heightIn(min = 46.dp)
                        .tap {
                            onClose()
                            o.onPick()
                        }
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        o.label,
                        fontSize = 13.5.sp,
                        color = if (o.selected) AccentBlue else TextPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    if (o.selected) {
                        Icon(
                            Icons.Filled.Check,
                            contentDescription = null,
                            tint = AccentBlue,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(
                stringResource(R.string.se_142),
                modifier = Modifier.height(36.dp),
                onClick = onClose,
            )
        }
    }
}

private class MenuPos(private val gap: Int, private val pad: Int) : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val w = popupContentSize.width
        val h = popupContentSize.height
        val maxX = (windowSize.width - w - pad).coerceAtLeast(pad)
        val maxY = (windowSize.height - h - pad).coerceAtLeast(pad)
        val x = (anchorBounds.right - w).coerceIn(pad, maxX)
        val below = windowSize.height - anchorBounds.bottom - gap
        val above = anchorBounds.top - gap
        val y =
            if (h > below && above > below) anchorBounds.top - h - gap
            else anchorBounds.bottom + gap
        return IntOffset(x, y.coerceIn(pad, maxY))
    }
}