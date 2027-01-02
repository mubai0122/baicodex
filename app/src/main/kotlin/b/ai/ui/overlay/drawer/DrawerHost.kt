/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/*
 * 侧边抽屉宿主：双锚点手势 + 整页一起推移的「真·推开」
 * 实现方式对齐 Eta（ConversationSidePaneScaffold）：
 *  1) 用 AnchoredDraggableState 管手势与收尾动画，Closed=0 / Open=面板宽，弹簧回落；
 *  2) 手势挂在整页容器上，子级（列表滚动、输入框选择）先消费，没被消费的横向拖动才归抽屉；
 *  3) 面板与正文在绘制层平移同一个位移量，两者边缘始终贴合，中间不会漏底色；
 *  4) 正文被推开后压一层 16% 黑，前后层次靠它，而不是靠缩放/模糊。
 */

package b.ai.ui.overlay.drawer

import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.ui.gesture.HorizontalDragGate
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.widget.base.tap
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull

val LocalDrawerWidth = compositionLocalOf { 261.dp }

val LocalDrawerProgress = compositionLocalOf<() -> Float> { { 0f } }

val LocalDrawerShift = compositionLocalOf<() -> Float> { { 0f } }

private val PaneMaxWidth = 356.dp
private const val PaneWidthFraction = 0.88f

private const val SettleDampingRatio = 1f
private const val SettleStiffness = 146f
private const val SettleVisibilityThresholdPx = 0.5f

private const val SettlePositionThresholdFraction = 0.5f

// Swipe distance in dp that marks the opening gesture as decisive
internal const val DrawerOpenSettleDp = 24f

// Fraction of the panel width a closing swipe has to travel
internal const val DrawerCloseSettleFraction = 0.35f

// Threshold in pixels: a real swipe opens the drawer, closing still needs a deliberate drag
internal fun drawerSettleThresholdPx(distancePx: Float, offsetPx: Float, density: Float): Float {
    if (!distancePx.isFinite() || distancePx <= 0f) return 0f
    if (!density.isFinite() || density <= 0f) return 0f
    val fixed = DrawerOpenSettleDp * density
    val opening = !offsetPx.isFinite() || offsetPx < distancePx * SettlePositionThresholdFraction
    return if (opening) fixed.coerceAtMost(distancePx * SettlePositionThresholdFraction)
    else (distancePx * DrawerCloseSettleFraction).coerceAtLeast(fixed)
}

private const val ButtonSettleSpeedUp = 1.8f

private const val ChatScrimAlpha = 0.16f

private enum class DrawerAnchor {
    Closed,
    Open,
}

// The close scrim only covers the page right of the drawer, so a tap on the search slot or any
// other drawer control can never fall through and close the drawer by accident
internal fun drawerScrimTapStart(panelWidth: Dp, totalWidth: Dp): Dp {
    if (!panelWidth.value.isFinite() || panelWidth <= 0.dp) return 0.dp
    val limit = if (totalWidth.value.isFinite()) totalWidth else panelWidth
    return panelWidth.coerceAtMost(limit)
}

internal fun drawerDriveNeeded(
    offset: Float,
    targetPos: Float,
    targetValueMatches: Boolean,
): Boolean {
    if (!offset.isFinite() || !targetPos.isFinite()) return true
    if (!targetValueMatches) return true
    return abs(offset - targetPos) >= 0.5f
}

internal fun drawerSelfHealNeeded(
    dragging: Boolean,
    animating: Boolean,
    offset: Float,
    wantPos: Float,
    targetValueMatches: Boolean,
): Boolean {
    if (dragging || animating) return false
    if (!targetValueMatches) return false
    if (!offset.isFinite() || !wantPos.isFinite()) return true
    return abs(offset - wantPos) >= 0.5f
}

// A drawer counts as in flight while its offset sits strictly between the two anchors, that is
// the only window where its panel may drop the glass sampling passes
internal fun drawerInFlight(offset: Float, panelWidthPx: Float): Boolean {
    if (!offset.isFinite() || !panelWidthPx.isFinite() || panelWidthPx <= 0f) return false
    val off = offset.coerceIn(0f, panelWidthPx)
    return off > 0.5f && off < panelWidthPx - 0.5f
}

private data class Mirror(val progress: Float, val settled: DrawerAnchor?, val offset: Float)

class DrawerCtl {

    internal val wantOpen = mutableStateOf(false)

    internal val req = mutableIntStateOf(0)

    internal val followReq = mutableStateOf<Float?>(null)

    internal val progressState = mutableStateOf(0f)

    internal val activeState = mutableStateOf(false)

    val progress: Float
        get() = progressState.value

    val active: Boolean
        get() = activeState.value

    fun open() {
        wantOpen.value = true
        req.intValue++
    }

    fun close() {
        wantOpen.value = false
        req.intValue++
    }

    internal fun follow(p: Float) {
        followReq.value = p.coerceIn(0f, 1f)
    }
}

@Composable
fun DrawerHost(
    ctl: DrawerCtl,
    gestures: Boolean,
    width: Dp? = null,
    panel: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().background(BgGray)) {
        // The page width is captured here since the nested boxes below lose this receiver
        val pageWidth = maxWidth
        val panelWidth = width ?: minOf(pageWidth * PaneWidthFraction, PaneMaxWidth)
        val panelWidthPx = with(density) { panelWidth.toPx() }

        val anchors =
            remember(panelWidthPx) {
                DraggableAnchors {
                    DrawerAnchor.Closed at 0f
                    DrawerAnchor.Open at panelWidthPx
                }
            }
        val dragState = remember {
            AnchoredDraggableState(
                initialValue = if (ctl.wantOpen.value) DrawerAnchor.Open else DrawerAnchor.Closed,
                anchors = anchors,
            )
        }
        val settleSpec = remember {
            spring<Float>(
                dampingRatio = SettleDampingRatio,
                stiffness = SettleStiffness,
                visibilityThreshold = SettleVisibilityThresholdPx,
            )
        }
        val flingBehavior =
            AnchoredDraggableDefaults.flingBehavior(
                state = dragState,
                // Threshold reads the live offset so a short left swipe settles to Open
                positionalThreshold = { distance ->
                    drawerSettleThresholdPx(distance, dragState.offset, density.density)
                },
                animationSpec = settleSpec,
            )

        val buttonSpec = remember {
            spring<Float>(
                dampingRatio = SettleDampingRatio,
                stiffness = SettleStiffness * ButtonSettleSpeedUp * ButtonSettleSpeedUp,
                visibilityThreshold = SettleVisibilityThresholdPx,
            )
        }
        val interactions = remember { MutableInteractionSource() }

        val dragging by interactions.collectIsDraggedAsState()

        SideEffect { dragState.updateAnchors(anchors) }

        LaunchedEffect(ctl.wantOpen.value, ctl.req.intValue, panelWidthPx) {
            val target = if (ctl.wantOpen.value) DrawerAnchor.Open else DrawerAnchor.Closed
            val targetPos = anchors.positionOf(target)
            if (drawerDriveNeeded(dragState.offset, targetPos, dragState.targetValue == target)) {
                dragState.animateTo(target, buttonSpec)
            }
        }

        LaunchedEffect(panelWidthPx) {
            snapshotFlow { ctl.followReq.value }
                .filterNotNull()
                .collect { p ->
                    val target = p * panelWidthPx
                    val delta = target - dragState.offset
                    if (delta.isFinite() && abs(delta) > 0.01f) dragState.dispatchRawDelta(delta)
                    ctl.followReq.value = null
                }
        }

        LaunchedEffect(dragState, dragging, panelWidthPx) {
            snapshotFlow {
                val raw = dragState.offset
                val offset = if (raw.isFinite()) raw.coerceIn(0f, panelWidthPx) else 0f
                val settled = dragState.settledValue
                val settledPos = dragState.anchors.positionOf(settled)

                val stable =
                    !dragging && !dragState.isAnimationRunning && abs(offset - settledPos) < 0.5f
                Mirror(
                    offset / panelWidthPx.coerceAtLeast(1f),
                    if (stable) settled else null,
                    offset,
                )
            }
                .collect { m ->
                    ctl.progressState.value = m.progress
                    ctl.activeState.value =
                        m.progress > 0.0005f || dragState.targetValue == DrawerAnchor.Open
                    if (m.settled != null) ctl.wantOpen.value = m.settled == DrawerAnchor.Open

                    val want = if (ctl.wantOpen.value) DrawerAnchor.Open else DrawerAnchor.Closed
                    val wantPos = dragState.anchors.positionOf(want)

                    if (
                        drawerSelfHealNeeded(
                            dragging,
                            dragState.isAnimationRunning,
                            m.offset,
                            wantPos,
                            dragState.targetValue == want,
                        )
                    ) {
                        ctl.req.intValue++
                    }
                }
        }

        // The glass gate drops its sampling passes exactly while the panel sits between the two
        // anchors, so the spring back and the bounce read the same blurred body as the idle state.
        // The flag is only raised in extreme performance mode, the normal mode keeps its glass
        LaunchedEffect(dragState, panelWidthPx) {
            snapshotFlow { drawerInFlight(dragState.offset, panelWidthPx) && GlassPerf.flat }
                .distinctUntilChanged()
                .collect { GlassPerf.drawer = it }
        }

        DisposableEffect(Unit) { onDispose { GlassPerf.drawer = false } }

        val revealed by
            produceState(initialValue = ctl.activeState.value, ctl) {
                snapshotFlow { ctl.activeState.value }.distinctUntilChanged().collect { value = it }
            }

        var live by remember { mutableStateOf(false) }

        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(1200)
            live = true
        }
        LaunchedEffect(revealed) { if (revealed) live = true }

        val shiftNow =
            remember(panelWidthPx) {
                {
                    val raw = dragState.offset
                    if (raw.isFinite()) raw.coerceIn(0f, panelWidthPx) else 0f
                }
            }

        Box(
            Modifier.fillMaxSize()
                .clipToBounds()
                .background(BgGray)
                .anchoredDraggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = gestures && !HorizontalDragGate.blocked,
                    reverseDirection = false,
                    flingBehavior = flingBehavior,
                    interactionSource = interactions,
                ),
            contentAlignment = Alignment.TopStart,
        ) {
            Box(
                Modifier.fillMaxSize().graphicsLayer {
                    val raw = dragState.offset
                    if (raw.isFinite()) translationX = raw.coerceIn(0f, panelWidthPx)
                },
            ) {
                CompositionLocalProvider(LocalDrawerShift provides shiftNow) { content() }
            }

            Box(
                Modifier.fillMaxSize().drawWithContent {
                    val raw = dragState.offset
                    val p =
                        if (raw.isFinite()) (raw / panelWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
                        else 0f
                    val a = ChatScrimAlpha * p
                    if (a > 0.002f) drawRect(ScrimBlack, alpha = a)
                },
            )

            if (revealed) {
                // The hit area starts at the panel edge so the drawer controls stay reachable
                val tapStart = drawerScrimTapStart(panelWidth, pageWidth)
                Box(Modifier.fillMaxSize().padding(start = tapStart).tap { ctl.close() })
            }

            if (live) {
                Box(
                    Modifier.width(panelWidth).fillMaxHeight().graphicsLayer {
                        val raw = dragState.offset
                        val offset = if (raw.isFinite()) raw.coerceIn(0f, panelWidthPx) else 0f
                        translationX = offset - panelWidthPx
                    },
                ) {
                    CompositionLocalProvider(
                        LocalDrawerWidth provides panelWidth,
                        LocalDrawerProgress provides { ctl.progressState.value },
                    ) {
                        panel()
                    }
                }
            }
        }
    }
}