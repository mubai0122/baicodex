/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.kit

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.EaseOut
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredHeight
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.lens
import b.ai.ui.glass.fx.vibrancy
import b.ai.ui.glass.panel.glassFlatBlur
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextSecondary
import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberCombinedBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.highlight.Highlight
import com.kyant.backdrop.shadow.InnerShadow
import com.kyant.backdrop.shadow.Shadow
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlinx.coroutines.launch

private const val PILL_GROW = 0.387f

// Geometry of the selection pill, kept pure so the bounds clamp can be pinned by a test
internal data class FloatPill(val x: Float, val width: Float)

// Horizontal pill rect: the pill keeps the cell width plus the press growth, and the whole rect
// stays inside the bar so a pressed or rubber banded pill never paints past the capsule edge
internal fun floatPillRect(
    tabPx: Float,
    offset: Float,
    panelPx: Float,
    press: Float,
    barLeftPx: Float,
    barWidthPx: Float,
    cellPadPx: Float,
): FloatPill {
    if (tabPx <= 0f || barWidthPx <= 0f) return FloatPill(barLeftPx, 0f)
    val grow = tabPx * PILL_GROW * press.coerceIn(0f, 1f)
    val w = (tabPx + grow).coerceAtMost(barWidthPx)
    val cellLeft = barLeftPx + cellPadPx + offset * tabPx
    val raw = cellLeft - grow / 2f + panelPx
    val x = raw.coerceIn(barLeftPx, (barLeftPx + barWidthPx - w).coerceAtLeast(barLeftPx))
    return FloatPill(x, w)
}

// Vertical pill height: the press growth is capped at the bar height so the pill stays inside
internal fun floatPillHeight(basePx: Float, extraPx: Float, barHeightPx: Float, press: Float): Float =
    (basePx + extraPx * press.coerceIn(0f, 1f)).coerceAtMost(barHeightPx)

data class FloatTab(val labelRes: Int, val icon: @Composable (Color) -> Unit)

@Composable
fun FloatTabBar(
    tabs: List<FloatTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
) {
    if (tabs.isEmpty()) return
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val offset = remember { Animatable(selected.toFloat()) }

    val press = remember { Animatable(0f) }
    var totalPx by remember { mutableFloatStateOf(0f) }
    var dragFrom by remember { mutableFloatStateOf(-1f) }
    var dragSum by remember { mutableFloatStateOf(0f) }
    val padPx = with(density) { 4.dp.toPx() }
    val tabPx = if (totalPx <= 0f) 0f else (totalPx - padPx * 2f) / tabs.size
    val tabDp = with(density) { tabPx.toDp() }

    val tabsBackdrop = rememberLayerBackdrop()
    val bd = backdrop
    val combined = if (bd == null) null else rememberCombinedBackdrop(bd, tabsBackdrop)

    val glassOn = Cfg.glassBar && bd != null

    val rubberPx = with(density) { 4.dp.toPx() }

    var panelPx by remember { mutableFloatStateOf(0f) }

    val thin = if (DarkColors) OnAccent.copy(alpha = 0.06f) else OnAccent.copy(alpha = 0.16f)

    val soft =
        glassOn && GlassPerf.device && !GlassPerf.dialog && (Cfg.glassBlur > 0 || Cfg.glassLens > 0)

    LaunchedEffect(selected) { offset.animateTo(selected.toFloat(), spring(0.75f, 400f)) }

    var pressedIdx by remember { mutableIntStateOf(-1) }
    LaunchedEffect(pressedIdx) {
        if (pressedIdx >= 0) press.animateTo(1f, spring(0.65f, 1200f))
        else press.animateTo(0f, spring(0.75f, 500f))
    }

    fun indexAt(x: Float): Int =
        if (tabPx <= 0f) 0 else ((x - padPx) / tabPx).toInt().coerceIn(0, tabs.lastIndex)

    val gap = 18.dp

    Box(modifier.fillMaxWidth()) {
        val glassMod =
            if (soft) {
                Modifier.drawBackdrop(
                    backdrop = bd,
                    shape = { CircleShape },
                    effects = {
                        if (Cfg.glassBlur > 0) {
                            padding = maxOf(padding, 40.dp.toPx())
                            vibrancy()
                            blur(Cfg.glassBlur.dp.toPx())
                        }

                        if (!GlassPerf.flat && Cfg.glassLens > 0) {
                            padding = maxOf(padding, 40.dp.toPx())
                            lens(24.dp.toPx(), 24.dp.toPx())
                        }
                    },
                    highlight = { Highlight.Default.copy(alpha = 0.75f) },
                    shadow = {
                        Shadow.Default.copy(
                            radius = 10.dp,
                            alpha = if (DarkColors) 0.20f else 0.10f,
                        )
                    },
                    layerBlock = {
                        val w = size.width.coerceAtLeast(1f)
                        val s = 1f + (16.dp.toPx() / w) * press.value
                        scaleX = s
                        scaleY = s
                    },
                    onDrawSurface = {},
                )
            } else {
                Modifier.background(SolidColor(if (glassOn) thin else SurfaceWhite), CircleShape)
            }

        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = gap)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(64.dp)
                .offset { IntOffset(panelPx.roundToInt(), 0) }
                .onGloballyPositioned { totalPx = it.size.width.toFloat() }
                .then(
                    if (soft) Modifier
                    else
                        Modifier.shadow(
                                16.dp,
                                CircleShape,
                                ambientColor = ScrimBlack.copy(alpha = 0.08f),
                                spotColor = ScrimBlack.copy(alpha = 0.14f),
                            )
                            .border(1.dp, BorderGray, CircleShape),
                )
                .then(glassMod),
        ) {}

        if (tabPx > 0f) {
            val p = press.value
            // The pill keeps the exact cell width and is clamped inside the bar, so neither the
            // press growth nor the rubber band displacement can paint past the capsule edge
            val barLeftPx = with(density) { 20.dp.toPx() }
            val barHeightPx = with(density) { 64.dp.toPx() }
            val barBoxHeightPx = with(density) { (64.dp + gap).toPx() }
            val pillHeightPx =
                floatPillHeight(
                    with(density) { 62.dp.toPx() },
                    with(density) { 24.dp.toPx() },
                    barHeightPx,
                    p,
                )
            val pillRect = floatPillRect(tabPx, offset.value, panelPx, p, barLeftPx, totalPx, padPx)
            val pillWidthDp = with(density) { pillRect.width.toDp() }
            val pillHeightDp = with(density) { pillHeightPx.toDp() }
            Box(
                Modifier.align(Alignment.BottomStart)
                    .offset {
                        // BottomStart alignment already puts the pill at barBox height minus its own
                        // height, so the delta centers it inside the 64dp bar face
                        val dy = (barHeightPx + pillHeightPx) / 2f - barBoxHeightPx
                        IntOffset(pillRect.x.roundToInt(), dy.roundToInt())
                    }
                    .requiredWidth(pillWidthDp)
                    .requiredHeight(pillHeightDp)
                    .then(
                        if (Cfg.glassBar && combined != null && soft) {
                            Modifier.drawBackdrop(
                                backdrop = combined,
                                shape = { CircleShape },
                                effects = {
                                    if (!GlassPerf.flat && Cfg.glassLens > 0) {
                                        lens(
                                            refractionHeight = 10.dp.toPx(),
                                            refractionAmount = 14.dp.toPx(),
                                            depthEffect = true,
                                            chromaticAberration = 0.5f,
                                        )
                                    }
                                },
                                highlight = { Highlight.Default.copy(alpha = 0.35f + 0.45f * p) },
                                innerShadow = {
                                    InnerShadow.Default.copy(radius = 8.dp, alpha = 0.55f)
                                },
                                onDrawSurface = {
                                    drawRect(
                                        color =
                                            if (DarkColors) OnAccent.copy(alpha = 0.10f)
                                            else ScrimBlack.copy(alpha = 0.10f),
                                        alpha = 1f - p,
                                    )
                                    drawRect(ScrimBlack.copy(alpha = 0.03f * p))
                                },
                            )
                        } else {

                            Modifier.clip(CircleShape)
                                .background(if (glassOn) thin else AccentBlueSoft)
                        },
                    ),
            )
        }

        Box(
            Modifier.align(Alignment.BottomCenter)
                .padding(bottom = gap)
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .height(64.dp)
                .pointerInput(tabs.size, tabPx) {
                    detectHorizontalDragGestures(
                        onDragStart = { pt ->
                            dragFrom = pt.x
                            dragSum = 0f

                            scope.launch { press.animateTo(1f, spring(0.7f, 900f)) }
                        },
                        onDragCancel = {
                            dragFrom = -1f
                            panelPx = 0f
                            scope.launch { press.animateTo(0f, spring(0.7f, 900f)) }
                        },
                        onDragEnd = {
                            val t = if (dragFrom >= 0f) indexAt(dragFrom + dragSum) else selected
                            onSelect(t)
                            scope.launch { offset.animateTo(t.toFloat(), spring(0.75f, 400f)) }
                            dragFrom = -1f

                            panelPx = 0f
                            scope.launch { press.animateTo(0f, spring(0.7f, 900f)) }
                        },
                        onHorizontalDrag = { change, dx ->
                            change.consume()
                            if (dragFrom < 0f) dragFrom = change.position.x
                            dragSum += dx
                            if (tabPx > 0f) {
                                val raw = (dragFrom + dragSum - padPx) / tabPx
                                val f = raw.coerceIn(0f, tabs.lastIndex.toFloat())

                                val over = raw - f
                                panelPx =
                                    rubberPx *
                                        over.sign *
                                        EaseOut.transform(abs(over).coerceIn(0f, 1f))

                                scope.launch { offset.animateTo(f, spring(0.75f, 180f)) }
                            }
                        },
                    )
                },
        ) {
            TabRow(tabs, selected, Modifier.fillMaxWidth().padding(4.dp), onSelect) { i, down ->
                pressedIdx = if (down) i else -1
            }

            if (soft && bd != null && combined != null) {
                TabRow(
                    tabs,
                    selected,
                    Modifier.fillMaxWidth()
                        .padding(4.dp)
                        .offset { IntOffset(panelPx.roundToInt(), 0) }
                        .clearAndSetSemantics {}
                        .alpha(0f)
                        .layerBackdrop(tabsBackdrop)
                        .drawBackdrop(
                            backdrop = bd,
                            shape = { CircleShape },
                            effects = {
                                if (Cfg.glassBlur > 0) {
                                    vibrancy()
                                    blur(Cfg.glassBlur.dp.toPx())
                                }
                                if (!GlassPerf.flat && Cfg.glassLens > 0) {
                                    lens(24.dp.toPx(), 24.dp.toPx())
                                }
                            },
                            onDrawSurface = {},
                        ),
                    onSelect,
                )
            }
        }
    }
}

@Composable
private fun TabRow(
    tabs: List<FloatTab>,
    selected: Int,
    modifier: Modifier,
    onSelect: (Int) -> Unit,
    onPress: (Int, Boolean) -> Unit = { _, _ -> },
) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        tabs.forEachIndexed { i, tab ->
            val on = i == selected
            val c = if (on) AccentBlue else TextSecondary

            val src = remember { MutableInteractionSource() }
            val pressed by src.collectIsPressedAsState()
            LaunchedEffect(pressed) { onPress(i, pressed) }
            Column(
                Modifier.weight(1f).height(56.dp).clickable(
                    interactionSource = src,
                    indication = null,
                ) {
                    onSelect(i)
                },
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                tab.icon(c)
                Spacer(Modifier.height(2.dp))
                Text(stringResource(tab.labelRes), fontSize = 10.sp, color = c, maxLines = 1)
            }
        }
    }
}