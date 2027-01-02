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

package b.ai.ui.widget.kit

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.baiCardBg
import b.ai.ui.glass.panel.glassFlatBlur
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import b.ai.ui.widget.base.tap

private val BTN = 28.5.dp

private val RING_GAP = 2.25.dp

private val RING_W = 1.5.dp

private val ICON = 15.dp

private val KEY_GAP = 8.dp

val ScrollUpKeySlot: Dp = BTN + (RING_GAP + RING_W) * 2 + KEY_GAP

data class ScrollJumpPill(val msgId: Long, val text: String)

@Composable
fun ScrollDownButton(
    busy: Boolean,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    jumpOn: Boolean = Cfg.scrollJumpOn,
    jumpOpen: Boolean = false,
    onJumpPanel: () -> Unit = {},
    onClick: () -> Unit,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KEY_GAP),
    ) {
        if (jumpOn)
            ScrollKey(up = true, active = jumpOpen, backdrop = backdrop, onClick = onJumpPanel)
        ScrollKey(up = false, active = false, busy = busy, backdrop = backdrop, onClick = onClick)
    }
}

@Composable
private fun ScrollKey(
    up: Boolean,
    active: Boolean,
    busy: Boolean = false,
    backdrop: Backdrop? = null,
    onClick: () -> Unit,
) {
    val style = Cfg.scrollBtnStyle

    val outer = BTN + (RING_GAP + RING_W) * 2
    val spin by
        animateFloatAsState(
            targetValue = if (up && active) 180f else 0f,
            animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
            label = "jumpKeySpin",
        )
    Box(Modifier.size(outer), contentAlignment = Alignment.Center) {
        if (!up && busy) {
            val tr = rememberInfiniteTransition(label = "scrollRing")
            val deg by
                tr.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec =
                        infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                    label = "scrollRingDeg",
                )
            Canvas(Modifier.matchParentSize().rotate(deg)) {
                val sw = RING_W.toPx()
                val inset = sw / 2f

                drawArc(
                    brush =
                        Brush.sweepGradient(
                            0.00f to AccentBlue,
                            0.16f to AccentBlue.copy(alpha = 0.45f),
                            0.42f to Color.Transparent,
                            1.00f to Color.Transparent,
                        ),
                    startAngle = 0f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - sw, size.height - sw),
                    style = Stroke(width = sw, cap = StrokeCap.Round),
                )
            }
        }

        val bg = if (style == 2) AccentBlueSoft else SurfaceWhite
        val fg = if (style == 2) AccentBlue else if (busy) AccentBlue else TextPrimary
        Box(
            Modifier.size(BTN).then(keySurface(bg = bg, backdrop = backdrop)).tap { onClick() },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                if (up) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(ICON).rotate(spin),
            )
        }
    }
}

@Composable
private fun keySurface(bg: Color, backdrop: Backdrop?): Modifier {
    val radius = BTN / 2
    val shape = remember(radius) { GlassShape(radius) }
    val glassOn = backdrop != null && isRuntimeShaderSupported() && GlassPerf.body
    if (glassOn && GlassPerf.flat) {
        // Extreme performance mode keeps the blur only, the circular button turns into a flat disc
        return Modifier.glassFlatBlur(backdrop!!, CircleShape)
    }
    if (glassOn) {
        return Modifier.glassPanel(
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
            shadow = GlassShadows.Regular,
            shading = false,
            fallback = Modifier.background(bg, CircleShape),
        )
    }

    return if (Cfg.scrollBtnStyle == 0) Modifier.background(bg, CircleShape)
    else Modifier.liquidBg(CircleShape, tint = bg, gate = 0.dp)
}

@Composable
fun ScrollJumpPanel(
    visible: Boolean,
    pills: List<ScrollJumpPill>,
    bottomPad: Dp,
    onJump: (Long) -> Unit,
    onClose: () -> Unit,
    onLoadMore: () -> Unit = {},
) {

    val step = 0.085f
    val span = 1f + step * (pills.size - 1).coerceAtLeast(0)
    val prog = remember { Animatable(0f) }
    LaunchedEffect(visible) {
        if (visible) prog.animateTo(1f, tween(380, easing = FastOutSlowInEasing))
        else prog.snapTo(0f)
    }
    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(140)),
        exit = fadeOut(tween(120)),
    ) {
        Box(Modifier.fillMaxSize()) {
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { onClose() } })
            Column(
                Modifier.align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomPad)
                    .widthIn(max = 320.dp)
                    .graphicsLayer {
                        val p = prog.value
                        alpha = (p * 2.5f).coerceAtMost(1f)
                        translationY = (1f - p) * 6.dp.toPx()
                    },
            ) {
                val listState = rememberLazyListState()
                var armed by remember { mutableStateOf(false) }
                LaunchedEffect(listState, visible) {
                    snapshotFlow {
                        listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset
                    }
                        .collect { (i, off) ->
                            if (i > 0 || off > 0) armed = true
                            else if (armed) {
                                armed = false
                                onLoadMore()
                            }
                        }
                }

                LaunchedEffect(visible, pills.size) {
                    if (visible && pills.isNotEmpty()) listState.scrollToItem(pills.lastIndex)
                }
                LazyColumn(
                    Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    itemsIndexed(pills, key = { _, p -> p.msgId }) { i, p ->
                        var slotPx by remember(p.msgId) { mutableIntStateOf(0) }
                        Box(
                            Modifier.fillMaxWidth()
                                .onSizeChanged { slotPx = it.height }
                                .graphicsLayer { clip = true },
                        ) {
                            Box(
                                Modifier.fillMaxWidth()
                                    .graphicsLayer {
                                        val q = (prog.value * span - i * step).coerceIn(0f, 1f)
                                        alpha = if (q > 0f) 1f else 0f

                                        translationY = (q - 1f) * slotPx
                                    }
                                    .baiCardBg(CircleShape, tint = SurfaceWhite)
                                    .pointerInput(p.msgId) { detectTapGestures { onJump(p.msgId) } }
                                    .padding(horizontal = 14.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    p.text,
                                    fontSize = 12.sp,
                                    color = TextPrimary,
                                    maxLines = if (Cfg.scrollJumpClip) 1 else 3,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}