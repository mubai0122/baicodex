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

package b.ai.ui.widget

/**
 * 文件作用：聊天页右侧「回到最新一条 / 历史跳转」双键与跳转胶囊面板。
 * · 下键：滚到列表末尾；尺寸 0.75X，背景改成与输入框同款的玻璃（无着色器时回落实色）
 * · 上键：样式与下键相反（实主题色 + 白图标），点击展开历史轮次胶囊，展开时图标转 180°
 * · 胶囊面板：每轮对话一条，可上下滑，点击定位，点空白关闭
 * 显隐由调用方决定（列表没滚到底才显示），本组件只负责外观与点击。
 */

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
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.GlassPerf
import b.ai.ui.glass.baiCardBg
import b.ai.ui.glass.liquidBg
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
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/** 圆钮直径：改造前的 38dp 缩到 0.75X（= 28.5dp） */
private val BTN = 28.5.dp

/** 环到圆钮之间的留白：跟着尺寸一起缩 */
private val RING_GAP = 2.25.dp

/** 环的线宽 */
private val RING_W = 1.5.dp

/** 图标边长：同比例缩小 */
private val ICON = 15.dp

/** 上下两颗键之间的间隙 */
private val KEY_GAP = 8.dp

/** 上键占用的竖直高度（含间隙），调用方用它把下键钉回原来的位置 */
val ScrollUpKeySlot: Dp = BTN + (RING_GAP + RING_W) * 2 + KEY_GAP

/** 一轮对话在跳转面板里的一条胶囊 */
data class ScrollJumpPill(val msgId: Long, val text: String)

@Composable
fun ScrollDownButton(
    busy: Boolean,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    jumpOn: Boolean = Cfg.scrollJumpOn,
    jumpOpen: Boolean = false,
    onJumpPanel: () -> Unit = {},
    onClick: () -> Unit
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(KEY_GAP)
    ) {
        // Upper key only exists when the jump feature is on
        if (jumpOn) ScrollKey(up = true, active = jumpOpen, backdrop = backdrop, onClick = onJumpPanel)
        ScrollKey(up = false, active = false, busy = busy, backdrop = backdrop, onClick = onClick)
    }
} //双键容器

/**
 * One round key. Down key: white or theme tinted glass, with a spinning accent ring while the
 * model is busy. Up key: inverted colors (solid accent plus a white glyph) and a 180 degree spin
 * once the panel is expanded.
 */
@Composable
private fun ScrollKey(
    up: Boolean,
    active: Boolean,
    busy: Boolean = false,
    backdrop: Backdrop? = null,
    onClick: () -> Unit
) {
    val style = Cfg.scrollBtnStyle
    // Outer box reserves room for the ring, otherwise drawArc lands outside the clip bounds
    val outer = BTN + (RING_GAP + RING_W) * 2
    val spin by animateFloatAsState(
        targetValue = if (up && active) 180f else 0f,
        // Spring instead of a fixed tween: the glyph settles with a slight overshoot so the
        // open and close of the panel reads as one continuous motion
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "jumpKeySpin"
    )
    Box(Modifier.size(outer), contentAlignment = Alignment.Center) {
        // Ring is built only while a round is running: idle keys add no animation frames
        if (!up && busy) {
            val tr = rememberInfiniteTransition(label = "scrollRing")
            val deg by tr.animateFloat(
                initialValue = 0f,
                targetValue = 360f,
                animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing), RepeatMode.Restart),
                label = "scrollRingDeg"
            )
            Canvas(Modifier.matchParentSize().rotate(deg)) {
                val sw = RING_W.toPx()
                val inset = sw / 2f
                // Sweep gradient: solid accent head fading to a transparent tail looks like orbiting light
                drawArc(
                    brush = Brush.sweepGradient(
                        0.00f to AccentBlue,
                        0.16f to AccentBlue.copy(alpha = 0.45f),
                        0.42f to Color.Transparent,
                        1.00f to Color.Transparent
                    ),
                    startAngle = 0f,
                    sweepAngle = 300f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = Size(size.width - sw, size.height - sw),
                    style = Stroke(width = sw, cap = StrokeCap.Round)
                )
            }
        }
        // Both keys share the exact same palette: only the arrow direction differs
        val bg = if (style == 2) AccentBlueSoft else SurfaceWhite
        val fg = if (style == 2) AccentBlue else if (busy) AccentBlue else TextPrimary
        Box(
            Modifier
                .size(BTN)
                .then(keySurface(bg = bg, backdrop = backdrop))
                .tap { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                if (up) Icons.Filled.KeyboardArrowUp else Icons.Filled.KeyboardArrowDown,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(ICON).rotate(spin)
            )
        }
    }
} //单颗圆键

/**
 * Surface of one key: same glass material as the composer when the device supports runtime
 * shaders, otherwise the legacy flat fill (liquid tint on tiers 1 and 2).
 */
@Composable
private fun keySurface(bg: Color, backdrop: Backdrop?): Modifier {
    val radius = BTN / 2
    val shape = remember(radius) { GlassShape(radius) }
    val glassOn = backdrop != null && isRuntimeShaderSupported() && GlassPerf.heavy
    if (glassOn) {
        return Modifier.glassPanel(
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
            fallback = Modifier.background(bg, CircleShape)
        )
    }
    // No backdrop or no shader support: keep the old look, tier 0 flat white, tiers 1 and 2 liquid tint
    return if (Cfg.scrollBtnStyle == 0) Modifier.background(bg, CircleShape)
    else Modifier.liquidBg(CircleShape, tint = bg, gate = 0.dp)
} //圆键底

/**
 * History jump panel: a full screen tap to dismiss layer plus a scrollable pill column pinned to
 * the bottom end. Each pill jumps to the message id it carries. Every time the panel is opened the
 * container rises and fades in while the pills cascade one after another, so the reveal feels
 * continuous instead of popping in.
 */
@Composable
fun ScrollJumpPanel(
    visible: Boolean,
    pills: List<ScrollJumpPill>,
    bottomPad: Dp,
    onJump: (Long) -> Unit,
    onClose: () -> Unit,
    onLoadMore: () -> Unit = {}
) {
    // Reveal progress drives the curtain: 0 hidden, 1 fully settled.
    // The stagger step is normalised by the pill count so the last line still finishes inside the
    // same tween, no matter how many rounds are listed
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
        exit = fadeOut(tween(120))
    ) {
        Box(Modifier.fillMaxSize()) {
            // Empty area closes the panel; the pill column is a later sibling so taps there win
            Box(Modifier.matchParentSize().pointerInput(Unit) { detectTapGestures { onClose() } })
            Column(
                Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 14.dp, bottom = bottomPad)
                    .widthIn(max = 320.dp)
                    // The block itself only fades in quickly; the visible motion comes from
                    // the pills unrolling below the top edge
                    .graphicsLayer {
                        val p = prog.value
                        alpha = (p * 2.5f).coerceAtMost(1f)
                        translationY = (1f - p) * 6.dp.toPx()
                    }
            ) {
                // 面板自己的滚动状态：往上翻到顶就再要一批更早的轮次
                val listState = rememberLazyListState()
                var armed by remember { mutableStateOf(false) }
                LaunchedEffect(listState, visible) {
                    snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                        .collect { (i, off) ->
                            // 先离开顶部才武装，避免打开面板的瞬间就连发好几次
                            if (i > 0 || off > 0) armed = true
                            else if (armed) {
                                armed = false
                                onLoadMore()
                            }
                        }
                }
                // 打开（或条目变多）时落到最底部：先看到的是紧贴当前屏的那几轮，
                // 想更早的继续往上滑，历史多长都能翻到
                LaunchedEffect(visible, pills.size) {
                    if (visible && pills.isNotEmpty()) listState.scrollToItem(pills.lastIndex)
                }
                LazyColumn(
                    // Shrink wraps its pills and scrolls once the stack gets taller than the cap
                    Modifier.fillMaxWidth().heightIn(max = 360.dp),
                    state = listState,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    itemsIndexed(pills, key = { _, p -> p.msgId }) { i, p ->
                        // Each line is revealed inside its own clipped slot: the pill slides down
                        // from behind the top edge of the slot, so the stack unrolls like a curtain
                        // being pulled down, first line first, second line next
                        var slotPx by remember(p.msgId) { mutableIntStateOf(0) }
                        Box(
                            Modifier
                                .fillMaxWidth()
                                .onSizeChanged { slotPx = it.height }
                                .graphicsLayer { clip = true }
                        ) {
                            Box(
                                Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        val q = (prog.value * span - i * step).coerceIn(0f, 1f)
                                        alpha = if (q > 0f) 1f else 0f
                                        // Start fully above the slot edge, then drop into place
                                        translationY = (q - 1f) * slotPx
                                    }
                                    .baiCardBg(CircleShape, tint = SurfaceWhite)
                                    .pointerInput(p.msgId) { detectTapGestures { onJump(p.msgId) } }
                                    .padding(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Text(
                                    p.text,
                                    fontSize = 12.sp,
                                    color = TextPrimary,
                                    maxLines = if (Cfg.scrollJumpClip) 1 else 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }
    }
} //历史跳转面板