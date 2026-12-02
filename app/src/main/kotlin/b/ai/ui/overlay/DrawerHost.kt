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

package b.ai.ui.overlay
import b.ai.ui.widget.tap

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import b.ai.ui.glass.GlassPerf
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.ui.theme.BgGray
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

/** 抽屉宽度：屏宽的 80%，展开后正文还能露出一点，一眼读得出一前一后两层 */
private const val WIDTH_RATIO = 0.8f

/** 量出来的面板宽度经它下发给 DrawerPanel：宿主按屏宽算，面板自己只管取 */
val LocalDrawerWidth = compositionLocalOf { 261.dp }

/** 抽屉进度（0 关 / 1 开）：侧栏要拿它让自己的背景层跟着一起倾斜 */
val LocalDrawerProgress = compositionLocalOf<() -> Float> { { 0f } }

/** 抽屉动效：打开 220ms、关闭 180ms，ease-out-quint 三次贝塞尔——比 Material3 默认的 256ms + 标准曲线更快，收尾不生硬 */
private const val OPEN_MS = 220
private const val CLOSE_MS = 180
private val DrawerEase = CubicBezierEasing(0.22f, 1f, 0.36f, 1f)
/** 松手判方向的速度阈值（px/s）：超过就顺着甩的方向收，否则看进度过半没有 */
private const val FLING = 900f

/** 抽屉推开正文：右移距离（正文按同比例缩小，右边缘正好贴住屏幕不裁切） */
private val PushShift = 42.dp
/** 正文被推开后的圆角，配合倾斜读成一张退到后面的卡片 */
internal const val PUSH_TILT = 9f
/** 正文压暗上限：抽屉在前、正文退后，靠这个明暗差立住层次 */
private const val PUSH_DIM = 0.14f
/** 透视强度：数值越大透视越弱，22 相当于手机上一臂远的自然感 */
internal const val PUSH_CAMERA = 22f
/** 面板右缘投射到正文上的阴影宽度与强度 */
private val EdgeShadow = 14.dp
private const val EDGE_ALPHA = 0.18f

/** 抽屉控制器：进度 0=关 1=开。任何时刻换目标都从当前进度接着走，这本身就是打断，不需要额外的状态机 */
class DrawerCtl(
    internal val anim: Animatable<Float, AnimationVector1D>,
    private val scope: CoroutineScope
) {
    //拖拽期间的 snapTo 任务：新的拖拽帧来了就掐掉旧的，避免协程排队把手势拖慢
    private var dragJob: Job? = null
    val progress: Float get() = anim.value
    /** 关着且没有动画在排队才为 false：驱动模糊层与返回键 */
    val active: Boolean get() = anim.value > 0.001f || anim.targetValue > 0.001f

    fun open() {
        scope.launch { anim.animateTo(1f, tween(OPEN_MS, easing = DrawerEase)) }
    }

    fun close() {
        scope.launch { anim.animateTo(0f, tween(CLOSE_MS, easing = DrawerEase)) }
    }

    /** 拖拽跟手：直接改当前进度；先掐掉上一帧还在跑的 snapTo，否则每帧一个协程会排队，手感发涩 */
    internal fun drag(dx: Float, widthPx: Float) {
        dragJob?.cancel()
        dragJob = scope.launch { anim.snapTo((anim.value + dx / widthPx).coerceIn(0f, 1f)) }
    }

    /** 预测性返回手势跟手：系统给的进度直接落到抽屉上，手势自己带节奏，这里不再插动画 */
    internal fun follow(p: Float) {
        dragJob?.cancel()
        dragJob = scope.launch { anim.snapTo(p.coerceIn(0f, 1f)) }
    }

    internal fun settle(velocity: Float) {
        val goOpen = when {
            velocity > FLING -> true
            velocity < -FLING -> false
            else -> anim.value > 0.5f
        }
        if (goOpen) open() else close()
    }

} //抽屉控制器

/** 抽屉宿主：内容层 + 透明点击遮罩 + 可拖拽面板。遮罩不带颜色，模糊交给 BackdropHost，避免两层遮罩叠黑 */
@Composable
fun DrawerHost(
    ctl: DrawerCtl,
    gestures: Boolean,
    width: Dp? = null,
    panel: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    //面板宽度按屏宽算：不传宽度就是 80%，跑平板也不会被固定的 261dp 顶成一条缝
    BoxWithConstraints(Modifier.fillMaxSize().background(BgGray)) {
    val panelWidth = width ?: (maxWidth * WIDTH_RATIO)
    val widthPx = with(LocalDensity.current) { panelWidth.toPx() }
    //整页右滑召唤的起手区：只认屏幕左侧三分之一，中间和右边一律让给列表滚动
    val openZonePx = with(LocalDensity.current) { (maxWidth * 0.34f).toPx() }
    //左边缘热区已移除：起手容差直接用整页 34% 起手区，不再单铺一层遮挡顶栏
    val shiftPx = with(LocalDensity.current) { PushShift.toPx() }
    //顶栏那一条（系统栏 + 顶栏按钮行）不参与右滑召唤，点按钮就不会被拖拽手势抢走
    val topGuardPx = with(LocalDensity.current) { 104.dp.toPx() }
    //正文层的虚化不再自己做：BackdropHost 那一层会在抽屉停稳后把整屏模糊淡进来（一份就够），
    //这里再挂一个整屏 RenderEffect 就是两遍全屏模糊，静止态也白烧一遍 GPU
    //只订阅"开/关"这个布尔，不订阅进度值：以前在组合期读 ctl.progress，
    //抽屉每移一帧就重组整个 DrawerHost，连 content() 里的整页都跟着重组一遍，必然掉帧
    val open by produceState(initialValue = ctl.active, ctl) {
        snapshotFlow { ctl.active }.distinctUntilChanged().collect { value = it }
    }
    //面板等抽屉真开过一次再组合：冷启动首帧不该为一屏看不见的会话列表买单（它还要读会话库）
    var live by remember { mutableStateOf(false) }
    //空闲预热：进页面 1.2 秒后就把面板组起来。以前是"第一次打开时才组合"，
    //结果组合 Session 列表 + 读库全砸在动画第一帧上，手感就是"拉出来先卡一下"
    LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(1200)
        live = true
    }
    LaunchedEffect(open) { if (open) live = true }
    //抽屉在场期间整页玻璃降档成平涂：正文层在平移 + 缩放 + 3D 倾斜，页面里每张玻璃卡都要
    //按新的变换重新采样后台层，一帧几十次采样直接把这动画压到十几帧。抽屉收起后自动升回玻璃
    DisposableEffect(open) {
        GlassPerf.drawer = open
        onDispose { GlassPerf.drawer = false }
    }
        //正文层：抽屉一动就右移 + 等比缩小 + 绕左边缘内倾 + 压暗，
        //四个量全在 graphicsLayer / drawWithContent 的 lambda 里读进度，只走绘制阶段更新，不触发重组
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = ctl.anim.value
                    if (p > 0f) {
                        val w = if (size.width > 0f) size.width else 1f
                        //右移多少就缩多少：左边缘跟着推开，右边缘正好停在屏幕边上，正文不会被裁掉一角
                        val s = 1f - shiftPx / w * p
                        translationX = shiftPx * p
                        scaleX = s
                        scaleY = s
                        transformOrigin = TransformOrigin(0f, 0.5f)
                        //这里只允许 2D 变换。以前还挂了 rotationY + cameraDistance + shape/clip：
                        //那套透视会把整块正文强制渲染进离屏纹理，并且每帧按新角度重采样一次，
                        //在整屏尺寸下就是十几帧的来源。压暗与虚化由旁边的独立图层和 BackdropHost 负责
                    }
                }
                //整页右滑召唤：起手在屏幕左三分之一才认，纵向滚动和左滑都不抢
                .then(
                    if (gestures) Modifier.pointerInput(widthPx, topGuardPx, openZonePx) { dragToOpen(ctl, widthPx, topGuardPx, openZonePx) } else Modifier
                )
        ) { content() }
        //压暗独立一层：只用 graphicsLayer 的 alpha，内容层不受任何影响（不再每帧重录整页）
        Box(
            Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = PUSH_DIM * ctl.anim.value }
                .background(Color.Black)
        )
        if (open) {
            //动画走到一半也会在场，于是点一下就立刻反向收（这就是打断）
            Box(Modifier.fillMaxSize().tap { ctl.close() })
                    //面板右缘的投影：只有抽屉在场才铺，初始闭合态左边不许留一道阴影
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .fillMaxHeight()
                    .width(EdgeShadow)
                    //只改绘制层的平移，不再走布局阶段：offset{} 每帧都要重新摆放这一列
                    .graphicsLayer { translationX = ctl.anim.value * widthPx }
                    .drawWithContent {
                        val a = EDGE_ALPHA * ctl.anim.value
                        if (a > 0.002f) drawRect(
                            Brush.horizontalGradient(
                                0f to Color.Black.copy(alpha = a),
                                1f to Color.Transparent
                            )
                        )
                    }
            )
        }
        if (live) {
            Box(
                Modifier
                    .align(Alignment.CenterStart)
                    .width(panelWidth)
                    .fillMaxHeight()
                    //进度只在绘制层读：整块面板每帧只改 translationX，不触发重排/重组。
                    //以前用 offset{} 每帧都要走一遍 measure+layout，会话列表长一点就跟不上帧
                    .graphicsLayer { translationX = (ctl.anim.value - 1f) * widthPx }
                    .then(
                        if (gestures) Modifier.pointerInput(widthPx) { dragToClose(ctl, widthPx) } else Modifier
                    )
            ) {
                CompositionLocalProvider(
                    LocalDrawerWidth provides panelWidth,
                    LocalDrawerProgress provides { ctl.anim.value }
                ) { panel() }
            }
        }
        //关闭态不再单独铺左边缘热区：整页 dragToOpen 的起手区已经是屏宽左 34%，
        //这层 32dp 全高的兄弟节点会压在最上层把顶栏汉堡按钮左半也让给它，点一下只进拖拽手势、不上报点击
    }
} //抽屉宿主

/** 横向拖拽手势：拖的时候跟手，松手按速度收尾 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.dragToClose(ctl: DrawerCtl, widthPx: Float) {
    val vt = VelocityTracker()
    detectHorizontalDragGestures(
        onDragStart = { vt.resetTracking() },
        onDragCancel = { ctl.settle(0f) },
        onDragEnd = { ctl.settle(vt.calculateVelocity().x) },
        onHorizontalDrag = { change, dx ->
            vt.addPosition(change.uptimeMillis, change.position)
            ctl.drag(dx, widthPx)
        }
    )
} //拖拽手势

/** 整页右滑召唤：只认「向右」这一下——左滑和纵向滚动仍然交给列表和输入框；顶部按钮条不参与，免得点按钮被当成拖动 */
private suspend fun androidx.compose.ui.input.pointer.PointerInputScope.dragToOpen(
    ctl: DrawerCtl,
    widthPx: Float,
    topGuardPx: Float,
    startMaxPx: Float
) {
    val vt = VelocityTracker()
    //起手落在顶栏那一条不认（按钮区），落在起手区以外也不认（那是用户想滚列表，不是开抽屉）
    var ignore = false
    detectHorizontalDragGestures(
        onDragStart = { off -> vt.resetTracking(); ignore = off.y < topGuardPx || off.x > startMaxPx },
        onDragCancel = { if (!ignore) ctl.settle(0f) },
        onDragEnd = { if (!ignore) ctl.settle(vt.calculateVelocity().x) },
        onHorizontalDrag = { change, dx ->
            if (ignore) return@detectHorizontalDragGestures
            //关着的时候只认右滑，往左拖一律还给列表
            if (ctl.progress <= 0.001f && dx < 0f) return@detectHorizontalDragGestures
            change.consume()
            vt.addPosition(change.uptimeMillis, change.position)
            ctl.drag(dx, widthPx)
        }
    )
} //右滑召唤