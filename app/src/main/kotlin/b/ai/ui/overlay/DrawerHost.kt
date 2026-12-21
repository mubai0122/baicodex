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

package b.ai.ui.overlay
import b.ai.ui.widget.tap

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
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.ui.theme.BgGray
import kotlin.math.abs
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import b.ai.ui.theme.ScrimBlack

/** 量出来的面板宽度经它下发给 DrawerPanel：宿主按屏宽算，面板自己只管取 */
val LocalDrawerWidth = compositionLocalOf { 261.dp }

/** 抽屉进度（0 关 / 1 开）：侧栏要拿它让自己的背景层跟着一起倾斜 */
val LocalDrawerProgress = compositionLocalOf<() -> Float> { { 0f } }

/**
 * 正文层当前被抽屉推开的距离（px）。
 * 用途：正文层被整体平移后，内部任何「采样自己屏幕坐标」的回调
 * （输入栏顶边、输入卡片矩形）读到的都是平移后的位置，直接采会把视口算歪。
 * 这些采样点先用它判断「我现在是不是被整体挪走了」，挪了就不采。
 */
val LocalDrawerShift = compositionLocalOf<() -> Float> { { 0f } }

/** 面板宽度：屏宽的 88%、上限 356dp（对齐 Eta 的 PaneWidthFraction / PaneMaxWidth） */
private val PaneMaxWidth = 356.dp
private const val PaneWidthFraction = 0.88f

/** 收尾弹簧：临界阻尼不来回弹，刚度 146 略硬于 M3 默认，起手跟手、落地干脆 */
private const val SettleDampingRatio = 1f
private const val SettleStiffness = 146f
private const val SettleVisibilityThresholdPx = 0.5f
/** 松手判方向：拖过面板宽度的一半就顺着走 */
private const val SettlePositionThresholdFraction = 0.5f

/** 点按钮开合时的加速倍率：手感要比手势收尾更干脆。
 *  弹簧的收敛速度 ∝ √stiffness，所以要快 n 倍，刚度得乘 n² */
private const val ButtonSettleSpeedUp = 1.8f

/** 正文被推开后压的那层黑：0.16 够分出前后，不会把聊天页压脏 */
private const val ChatScrimAlpha = 0.16f

/** 抽屉两个锚点：关=0，开=面板宽度 */
private enum class DrawerAnchor { Closed, Open } //抽屉锚点

/**
 * Pure guard for the intent driver: should the drawer animate toward the wanted anchor?
 * A drawer already sitting on the wanted anchor with a matching target needs no drive.
 * An offset stranded between anchors (a cancelled animation) or an unknown offset always
 * needs a drive, even when targetValue already claims the wanted anchor.
 */
internal fun drawerDriveNeeded(offset: Float, targetPos: Float, targetValueMatches: Boolean): Boolean {
    if (!offset.isFinite() || !targetPos.isFinite()) return true
    if (!targetValueMatches) return true
    return abs(offset - targetPos) >= 0.5f
} //驱动判定

/**
 * Pure guard for the stranded self heal.
 *
 * The heal exists to recover a drawer left between anchors by a cancelled animation while the
 * state still claims the wanted anchor. It must NOT run while a gesture settle is pending:
 * right after the finger lifts, dragging is false and no animation has started yet, while
 * targetValue already points at the anchor the fling is about to reach. Bumping the request
 * counter there makes the intent driver animate back to the stale intent and kill the fling,
 * which is exactly the "panel comes half way out then snaps back" bug. Requiring targetValue
 * to agree with the wanted anchor keeps the heal for the real stranded case only.
 */
internal fun drawerSelfHealNeeded(
    dragging: Boolean,
    animating: Boolean,
    offset: Float,
    wantPos: Float,
    targetValueMatches: Boolean
): Boolean {
    if (dragging || animating) return false
    if (!targetValueMatches) return false
    if (!offset.isFinite() || !wantPos.isFinite()) return true
    return abs(offset - wantPos) >= 0.5f
} //自愈判定

/** Frame sample pushed through the progress mirror: clamped progress, settled anchor (or null), raw offset. */
private data class Mirror(val progress: Float, val settled: DrawerAnchor?, val offset: Float)

/**
 * 抽屉控制器：外部只表达「我想开/想关」，真实位移由宿主里的 AnchoredDraggableState 持有。
 * 手势、弹簧收尾、预测性返回全部走同一个状态，所以不会出现「外部动画和手势打架」。
 */
class DrawerCtl {
    /** 外部意图：open()/close() 只改这个值，宿主用 LaunchedEffect 把它翻译成锚点动画 */
    internal val wantOpen = mutableStateOf(false)
    /** Request counter bumped on every open()/close(): the host keys its driver on it, so a
     *  repeated close() (same wantOpen value) still restarts the animation and pulls a
     *  stranded drawer back to the wanted anchor. */
    internal val req = mutableIntStateOf(0)
    /** 预测性返回手势塞进来的进度（0..1），宿主消费一次就置回 null */
    internal val followReq = mutableStateOf<Float?>(null)
    /** 宿主回写的进度镜像：给 LocalDrawerProgress / LocalDrawerShift 的消费者读 */
    internal val progressState = mutableStateOf(0f)
    /** 宿主回写的「在场」镜像：驱动玻璃降档、点击遮罩、返回键 */
    internal val activeState = mutableStateOf(false)

    /** 当前进度 0=关 1=开 */
    val progress: Float get() = progressState.value
    /** 抽屉在场（含动画中）才为 true */
    val active: Boolean get() = activeState.value

    fun open() {
        wantOpen.value = true
        req.intValue++
    } //开

    fun close() {
        wantOpen.value = false
        req.intValue++
    } //关

    /** 预测性返回跟手：系统给多少进度就落多少，手势自己带节奏，这里不再插动画 */
    internal fun follow(p: Float) {
        followReq.value = p.coerceIn(0f, 1f)
    } //跟手

} //抽屉控制器

/**
 * 抽屉宿主：面板与正文并排，同一位移一起推移。
 * 面板初始在屏幕左侧之外（x = 位移 - 面板宽），正文在 x = 位移；
 * 于是 p=1 时面板正好占满 0..面板宽，正文从面板宽开始，两者边缘严丝合缝。
 */
@Composable
fun DrawerHost(
    ctl: DrawerCtl,
    gestures: Boolean,
    width: Dp? = null,
    panel: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize().background(BgGray)) {
        //面板宽度：优先用调用方给的，否则按 Eta 的比例与上限算
        val panelWidth = width ?: minOf(maxWidth * PaneWidthFraction, PaneMaxWidth)
        val panelWidthPx = with(density) { panelWidth.toPx() }
        //锚点跟着面板宽度走：旋转屏/折叠屏改变宽度后重新落锚
        val anchors = remember(panelWidthPx) {
            DraggableAnchors {
                DrawerAnchor.Closed at 0f
                DrawerAnchor.Open at panelWidthPx
            } //锚点表
        }
        val dragState = remember {
            AnchoredDraggableState(
                initialValue = if (ctl.wantOpen.value) DrawerAnchor.Open else DrawerAnchor.Closed,
                anchors = anchors
            ) //双锚点拖拽状态
        }
        val settleSpec = remember {
            spring<Float>(
                dampingRatio = SettleDampingRatio,
                stiffness = SettleStiffness,
                visibilityThreshold = SettleVisibilityThresholdPx
            ) //收尾弹簧
        }
        val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
            state = dragState,
            positionalThreshold = { distance -> distance * SettlePositionThresholdFraction },
            animationSpec = settleSpec
        )
        //按钮驱动的那一档更快：同一条弹簧，刚度乘 1.8² → 收敛速度正好快 1.8 倍
        val buttonSpec = remember {
            spring<Float>(
                dampingRatio = SettleDampingRatio,
                stiffness = SettleStiffness * ButtonSettleSpeedUp * ButtonSettleSpeedUp,
                visibilityThreshold = SettleVisibilityThresholdPx
            ) //按钮开合用的弹簧
        }
        val interactions = remember { MutableInteractionSource() }
        //是否正在被手指拖：收尾判定与「稳定值回写」都要用
        val dragging by interactions.collectIsDraggedAsState()

        //anchors 随宽度变化后要重新登记，否则 Open 锚点还停在旧屏宽上
        SideEffect { dragState.updateAnchors(anchors) }

        // Intent to anchor animation: driven by open()/close() (hamburger, in-panel navigation, back).
        // Uses buttonSpec (1.8x faster than the gesture settle): a button press is a command.
        // The guard is position based, NOT settledValue/targetValue based: cancelling an in-flight
        // animation leaves the drawer stranded between anchors while targetValue already reads as
        // the wanted anchor, so the old guard skipped the drive and the drawer stayed half open.
        LaunchedEffect(ctl.wantOpen.value, ctl.req.intValue, panelWidthPx) {
            val target = if (ctl.wantOpen.value) DrawerAnchor.Open else DrawerAnchor.Closed
            val targetPos = anchors.positionOf(target)
            if (drawerDriveNeeded(dragState.offset, targetPos, dragState.targetValue == target)) {
                dragState.animateTo(target, buttonSpec)
            } //停在目标锚上就不重启动画，免得和手势抢
        }

        //预测性返回跟手：把系统给的 0..1 进度直接落到位移上，松手后由 open()/close() 接管收尾
        LaunchedEffect(panelWidthPx) {
            snapshotFlow { ctl.followReq.value }.filterNotNull().collect { p ->
                //AnchoredDraggableState 只接受「锚点」做 snapTo，任意位置用 dispatchRawDelta 挪过去
                val target = p * panelWidthPx
                val delta = target - dragState.offset
                if (delta.isFinite() && abs(delta) > 0.01f) dragState.dispatchRawDelta(delta)
                ctl.followReq.value = null
            } //跟手
        }

        //进度镜像 + 稳定值回写：手势开关也要把意图同步回 wantOpen，否则下次 open() 不会触发动画
        LaunchedEffect(dragState, dragging, panelWidthPx) {
            snapshotFlow {
                val raw = dragState.offset
                val offset = if (raw.isFinite()) raw.coerceIn(0f, panelWidthPx) else 0f
                val settled = dragState.settledValue
                val settledPos = dragState.anchors.positionOf(settled)
                //真的停稳了（没在拖、没有动画在跑、离锚点不到半个像素）才算数
                val stable = !dragging && !dragState.isAnimationRunning && abs(offset - settledPos) < 0.5f
                Mirror(offset / panelWidthPx.coerceAtLeast(1f), if (stable) settled else null, offset)
            }.collect { m ->
                ctl.progressState.value = m.progress
                ctl.activeState.value = m.progress > 0.0005f || dragState.targetValue == DrawerAnchor.Open
                if (m.settled != null) ctl.wantOpen.value = m.settled == DrawerAnchor.Open
                // Self heal: a cancelled animation can leave the drawer between anchors with the
                // state claiming it already rests on the wanted anchor. Ask the driver for one
                // more run so the drawer never stays stranded (half open and unable to close).
                val want = if (ctl.wantOpen.value) DrawerAnchor.Open else DrawerAnchor.Closed
                val wantPos = dragState.anchors.positionOf(want)
                //The heal only fires when targetValue agrees with the intent, so a pending gesture
                //settle (dragging false, no animation yet, targetValue already on the other anchor)
                //is never overridden by the stale intent.
                if (drawerSelfHealNeeded(dragging, dragState.isAnimationRunning, m.offset, wantPos, dragState.targetValue == want)) {
                    ctl.req.intValue++
                }
            } //进度镜像
        }

        //抽屉在场才为 true：只订阅布尔，避免每帧重组整个宿主
        val revealed by produceState(initialValue = ctl.activeState.value, ctl) {
            snapshotFlow { ctl.activeState.value }.distinctUntilChanged().collect { value = it }
        }
        // The drag state deliberately does NOT drive glass degradation any more.
        // Opening/closing must keep the glass exactly as it is: switching to a flat fill mid-animation
        // and rebuilding the offscreen nodes afterwards reads as a 0.7s "lag" once the drawer is back.
        // A pure translation only changes the composition offset, so full-page resampling is affordable.
        //面板等抽屉真开过一次再组合：冷启动首帧不该为一屏看不见的会话列表买单（它还要读会话库）
        var live by remember { mutableStateOf(false) }
        //空闲预热：进页面 1.2 秒后就把面板组起来，别把「组合列表 + 读库」砸在动画第一帧上
        LaunchedEffect(Unit) {
            kotlinx.coroutines.delay(1200)
            live = true
        }
        LaunchedEffect(revealed) { if (revealed) live = true }

        //位移读取器：给正文内部的坐标采样回调判断用，本身不订阅动画（只在回调里被调用）
        val shiftNow = remember(panelWidthPx) {
            {
                val raw = dragState.offset
                if (raw.isFinite()) raw.coerceIn(0f, panelWidthPx) else 0f
            } //位移
        }

        //手势挂在整页容器上（Eta 做法）：子级先处理滚动与点选，没被子级消费的横向拖动才归抽屉
        Box(
            Modifier
                .fillMaxSize()
                .clipToBounds()
                .background(BgGray)
                .anchoredDraggable(
                    state = dragState,
                    orientation = Orientation.Horizontal,
                    enabled = gestures,
                    reverseDirection = false,
                    flingBehavior = flingBehavior,
                    interactionSource = interactions
                ),
            contentAlignment = Alignment.TopStart
        ) {
            // Body layer: moves right together with the panel; the right side gets clipped by the screen edge.
            // Only layer properties (translationX) may read the drag offset here. NEVER read it inside
            // drawWithContent of the same node: that repaints the whole body every frame and stalls the animation.
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val raw = dragState.offset
                        if (raw.isFinite()) translationX = raw.coerceIn(0f, panelWidthPx)
                    }
            ) {
                CompositionLocalProvider(LocalDrawerShift provides shiftNow) { content() }
            } //正文层

            // Scrim layer: an independent sibling node. Reading the drag offset in ITS draw only
            // repaints one solid rectangle, so no glass card in the body is touched.
            Box(
                Modifier
                    .fillMaxSize()
                    .drawWithContent {
                        val raw = dragState.offset
                        val p = if (raw.isFinite()) (raw / panelWidthPx.coerceAtLeast(1f)).coerceIn(0f, 1f) else 0f
                        val a = ChatScrimAlpha * p
                        if (a > 0.002f) drawRect(ScrimBlack, alpha = a)
                    }
            ) //压暗层

            //点空白处收起：只在抽屉在场时铺（面板在它之上，面板里的点击不受影响）
            if (revealed) {
                Box(Modifier.fillMaxSize().tap { ctl.close() })
            } //点击遮罩

            //面板层：初始停在屏幕左外侧，位移到面板宽时正好填满 0..面板宽
            if (live) {
                Box(
                    Modifier
                        .width(panelWidth)
                        .fillMaxHeight()
                        .graphicsLayer {
                            val raw = dragState.offset
                            val offset = if (raw.isFinite()) raw.coerceIn(0f, panelWidthPx) else 0f
                            translationX = offset - panelWidthPx
                        }
                ) {
                    CompositionLocalProvider(
                        LocalDrawerWidth provides panelWidth,
                        LocalDrawerProgress provides { ctl.progressState.value }
                    ) { panel() }
                } //面板层
            }
        } //手势容器：正文 + 遮罩 + 面板
    } //BoxWithConstraints
} //抽屉宿主