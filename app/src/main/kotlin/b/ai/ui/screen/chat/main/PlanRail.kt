/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Plan side rail of the chat screen.
 *
 * Collapsed it is a wide tab glued to the anchored edge carrying only the word Plan and a
 * chevron. Tapping springs the panel out of that edge with a pop, and a step that is in progress
 * spins its glyph at a constant rate. The tab and the panel header can be dragged in both axes:
 * horizontally the rail snaps to the nearer edge on release, vertically it stays where it was
 * dropped. While a drag is live a red drop zone shows up at the bottom, releasing the rail inside
 * it hides the rail for this chat session. Only the tab and the panel title row hold a pointer
 * handler, so the message list keeps taking touches while the panel is open.
 */
package b.ai.ui.screen.chat.main
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.plan.Plan
import b.ai.agent.plan.PlanNotice
import b.ai.agent.plan.PlanRailGeo
import b.ai.agent.plan.PlanStatus
import b.ai.agent.plan.Plans
import b.ai.ui.gesture.HorizontalDragGate
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.overlay.drawer.LocalDrawerShift
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlinx.coroutines.launch
import top.yukonga.miuix.kmp.blur.Backdrop
// Width of the expanded panel
private val PanelWidth = 216.dp
// Height of the collapsed tab, kept short so the tab reads as a wide slab on either edge
private val TabHeight = 30.dp
// Radius of the end that faces the screen interior
private val TabRadius = 14.dp
// Height of the red drop zone that hides the rail when the rail is released inside it
private val DropZoneHeight = 56.dp
// Flick speed in pixels per millisecond that overrides the nearest edge rule on release
internal const val PLAN_RAIL_FLICK = 0.55f
// Free horizontal travel of the rail for the current content width, zero when nothing fits
internal fun planRailTravel(containerW: Int, contentW: Int): Float =
    (containerW - contentW).toFloat().coerceAtLeast(0f)
// Horizontal offset for a normalised position, zero is the left edge and one the right edge
internal fun planRailX(pos: Float, containerW: Int, contentW: Int): Float =
    planRailTravel(containerW, contentW) * pos.coerceIn(0f, 1f)
// Position after dragging dx pixels, clamped so the rail never leaves the screen
internal fun planRailDragTo(pos: Float, dx: Float, containerW: Int, contentW: Int): Float {
    val travel = planRailTravel(containerW, contentW)
    if (travel <= 0f) return 0f
    return (pos + dx / travel).coerceIn(0f, 1f)
}
// Edge the rail settles on, one for the right edge and zero for the left edge
internal fun planRailSnap(pos: Float, vx: Float): Int =
    when {
        vx >= PLAN_RAIL_FLICK -> 1
        vx <= -PLAN_RAIL_FLICK -> 0
        else -> if (pos.coerceIn(0f, 1f) >= 0.5f) 1 else 0
    }
// Free vertical travel of the rail, zero when the content already fills the container. The
// bottom inset keeps the rail out from behind the input bar, so its lowest stop sits in the zone
internal fun planRailYTravel(containerH: Int, contentH: Int, bottomInset: Int = 0): Float =
    (containerH - bottomInset.coerceAtLeast(0) - contentH).toFloat().coerceAtLeast(0f)
// Vertical offset from the top edge for a normalised position, zero is the top edge
internal fun planRailTop(
    pos: Float,
    containerH: Int,
    contentH: Int,
    bottomInset: Int = 0,
): Float = planRailYTravel(containerH, contentH, bottomInset) * pos.coerceIn(0f, 1f)
// Vertical position after dragging dy pixels, clamped so the rail never leaves the container
internal fun planRailYDragTo(
    pos: Float,
    dy: Float,
    containerH: Int,
    contentH: Int,
    bottomInset: Int = 0,
): Float {
    val travel = planRailYTravel(containerH, contentH, bottomInset)
    if (travel <= 0f) return 0f
    return (pos + dy / travel).coerceIn(0f, 1f)
}
// Top edge of the bottom drop zone in pixels, lifted clear of the input bar below it
internal fun planRailZoneTop(containerH: Int, zoneH: Int, bottomInset: Int = 0): Int =
    (containerH - bottomInset.coerceAtLeast(0) - zoneH).coerceAtLeast(0)
// The rail counts as dropped once its far edge has sunk halfway into the zone, so a tall panel
// that cannot travel further down still reaches the zone with its bottom edge
internal fun planRailInZone(
    topPx: Float,
    contentH: Int,
    containerH: Int,
    zoneH: Int,
    bottomInset: Int = 0,
): Boolean {
    if (contentH <= 0 || containerH <= 0) return false
    val trigger = planRailZoneTop(containerH, zoneH, bottomInset) + zoneH / 2
    return topPx + contentH >= trigger
}
// Holds the horizontal drag gate for the whole press so the drawer edge swipe never wins the rail
private fun Modifier.railPressGate(tag: Any): Modifier =
    pointerInput(tag) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false)
            HorizontalDragGate.claim(tag)
            try {
                var pressed: Boolean
                do {
                    pressed = awaitPointerEvent().changes.any { it.pressed }
                } while (pressed)
            } finally {
                HorizontalDragGate.release(tag)
            }
        }
    }
// Spin angle of a running step, the transition always exists so a status flip never restarts it
@Composable
private fun rememberPlanSpin(spinning: Boolean): Float {
    val t = rememberInfiniteTransition(label = "planSpin")
    val angle by
        t.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(1200, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "planSpinAngle",
        )
    return if (spinning) angle else 0f
}
// One status glyph: shape comes from the drawable, colour from the status token
@Composable
private fun PlanGlyph(status: String, color: Color) {
    val res =
        when (status) {
            PlanStatus.DONE -> R.drawable.ic_plan_done
            PlanStatus.DOING -> R.drawable.ic_plan_doing
            else -> R.drawable.ic_plan_pending
        }
    // A status flip replays a short pop so the row never changes silently
    val pop by
        animateFloatAsState(
            targetValue = if (status == PlanStatus.DONE) 1f else 0.92f,
            animationSpec = spring(dampingRatio = 0.55f, stiffness = 620f),
            label = "planGlyph",
        )
    // A running step spins at a constant rate so the row reads as live work
    val spin = rememberPlanSpin(status == PlanStatus.DOING)
    Icon(
        painter = painterResource(res),
        contentDescription = PlanStatus.name(status),
        tint = color,
        modifier = Modifier.size(15.dp).scale(pop).rotate(spin),
    )
}
// Accent per status token, the one colour language the rail shares with the rest of the app
@Composable
private fun planColor(status: String): Color =
    when (status) {
        PlanStatus.DONE -> OkGreen
        PlanStatus.DOING -> AccentBlue
        else -> TextSecondary
    }
// Collapsed tab: a wide slab glued to the anchored edge, Plan plus the chevron and nothing else
@Composable
private fun PlanHandle(
    side: Int,
    grab: Modifier,
    modifier: Modifier = Modifier,
    onOpen: () -> Unit,
) {
    val left = side == 0
    val shape =
        if (left) RoundedCornerShape(topEnd = TabRadius, bottomEnd = TabRadius)
        else RoundedCornerShape(topStart = TabRadius, bottomStart = TabRadius)
    val inter = remember { MutableInteractionSource() }
    val down by inter.collectIsPressedAsState()
    // The press squeezes the tab and the spring throws it back out, which is the tap feel
    val pop by
        animateFloatAsState(
            targetValue = if (down) 0.9f else 1f,
            animationSpec = spring(dampingRatio = 0.42f, stiffness = 900f),
            label = "planTabPop",
        )
    Row(
        modifier =
            modifier
                .height(TabHeight)
                .graphicsLayer {
                    scaleX = pop
                    scaleY = pop
                }
                .clip(shape)
                .background(AccentBlue)
                .border(1.dp, BorderGray, shape)
                .then(grab)
                .clickable(interactionSource = inter, indication = null, onClick = onOpen)
                .padding(horizontal = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(
            text = "Plan",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
        )
        Spacer(Modifier.width(5.dp))
        Icon(
            painter = painterResource(R.drawable.ic_plan_chevron),
            contentDescription = stringResource(R.string.plan_rail_title),
            tint = Color.White,
            modifier = Modifier.size(14.dp).rotate(if (left) 0f else 180f),
        )
    }
}
// One first level row: title plus the aggregate status glyph
@Composable
private fun PlanRow(plan: Plan, open: Boolean, onToggle: () -> Unit) {
    val tint = planColor(plan.status)
    Row(
        modifier =
            Modifier.fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .clickable(onClick = onToggle)
                .padding(horizontal = 8.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlanGlyph(plan.status, tint)
        Spacer(Modifier.width(7.dp))
        Text(
            text = plan.title,
            color = TextPrimary,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Text(
            text = plan.doneCount.toString() + "/" + plan.total,
            color = TextSecondary,
            fontSize = 10.sp,
            maxLines = 1,
        )
    }
    // The second level only shows while its plan is expanded
    AnimatedVisibility(visible = open, enter = fadeIn(tween(160)), exit = fadeOut(tween(120))) {
        Column(Modifier.fillMaxWidth().padding(start = 14.dp)) {
            plan.steps.forEach { s ->
                val st = planColor(s.status)
                Row(
                    modifier =
                        Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .padding(horizontal = 6.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    PlanGlyph(s.status, st)
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = s.title,
                        color = if (s.status == PlanStatus.DONE) TextSecondary else TextPrimary,
                        fontSize = 11.sp,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}
// Expanded panel: header with the close chevron and the two level list
@Composable
private fun PlanPanel(
    list: List<Plan>,
    backdrop: Backdrop?,
    side: Int,
    grab: Modifier,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val left = side == 0
    val shape =
        if (left) RoundedCornerShape(topEnd = 18.dp, bottomEnd = 18.dp)
        else RoundedCornerShape(topStart = 18.dp, bottomStart = 18.dp)
    var expanded by remember { mutableStateOf(HashSet<String>()) }
    Column(
        modifier =
            modifier
                .width(PanelWidth)
                .heightIn(max = 420.dp)
                .panelGlass(backdrop, 18.dp)
                .clip(shape)
                .padding(vertical = 10.dp),
    ) {
        // Only the title row grabs the pointer so the list body keeps taking its own touches
        Row(
            modifier = Modifier.fillMaxWidth().then(grab).padding(start = 12.dp, end = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "Plan",
                color = TextPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier =
                    Modifier.size(24.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(onClick = onClose),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.ic_plan_chevron),
                    contentDescription = stringResource(R.string.plan_rail_title),
                    tint = TextSecondary,
                    modifier = Modifier.size(15.dp).rotate(if (left) 180f else 0f),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            list.forEach { p ->
                val open = p.id in expanded
                PlanRow(p, open) {
                    expanded =
                        if (open) {
                            HashSet(expanded).apply { remove(p.id) }
                        } else {
                            HashSet(expanded).apply { add(p.id) }
                        }
                }
            }
        }
    }
}
// Entry point used by the chat screen: no plan or a hidden session renders nothing at all
@Composable
internal fun PlanRail(
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    enabled: Boolean = true,
    // Height of the input bar at the bottom of the screen, the drop zone floats above it
    bottomInset: Dp = 0.dp,
) {
    // The rail belongs to the chat on screen, so switching chats reloads its own anchor
    val sess = Plans.curSess()
    val open = Plans.active(sess)
    if (open.isEmpty()) return
    // A session whose rail was dragged away keeps it hidden until /plan true or a new plan
    if (Plans.hidden(sess)) return
    // The drawer owns the left edge while it is out, so the rail steps aside
    val drawerShift = LocalDrawerShift.current
    if (!enabled || drawerShift() > 0.5f) return
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val dragTag = remember { Any() }
    val zoneH = with(LocalDensity.current) { DropZoneHeight.roundToPx() }
    // Input bar height in pixels, the zone and its trigger both sit above that bar
    val insetPx = with(LocalDensity.current) { bottomInset.roundToPx() }
    // Edge and vertical stop this chat left the rail at, the default when it never moved
    val anchor = remember(sess) { PlanRailGeo.get(sess) }
    var side by remember(sess) { mutableIntStateOf(anchor.side.coerceIn(0, 1)) }
    val dock = remember(sess) { Animatable(side.toFloat()) }
    val yCur = remember(sess) { Animatable(anchor.y.coerceIn(0f, 1f)) }
    val pop = remember { Animatable(0f) }
    var expanded by remember { mutableStateOf(false) }
    var containerW by remember { mutableIntStateOf(0) }
    var containerH by remember { mutableIntStateOf(0) }
    var tabW by remember { mutableIntStateOf(0) }
    var panelW by remember { mutableIntStateOf(0) }
    var tabH by remember { mutableIntStateOf(0) }
    var panelH by remember { mutableIntStateOf(0) }
    // Finger positions while a drag is live, negative when nothing is being dragged
    var dragX by remember { mutableFloatStateOf(-1f) }
    var dragY by remember { mutableFloatStateOf(-1f) }
    // Only a drag that began outside the zone may drop the rail, so a rail parked at the bottom
    // never hides on a careless sideways drag
    var zoneArmed by remember { mutableStateOf(false) }
    // The panel stays composed until its collapse spring has fully folded it back into the edge
    val alive by remember { derivedStateOf { expanded || pop.value > 0.01f } }
    // The tab only comes back once the panel has fully folded away, so the two never overlap
    val tabShown by remember { derivedStateOf { !expanded && pop.value <= 0.01f } }
    // Visually the rail belongs to whichever edge it is nearer to right now, drag included
    val visSide by
        remember {
            derivedStateOf {
                val p = if (dragX >= 0f) dragX else dock.value
                if (p >= 0.5f) 1 else 0
            }
        }
    // Width of the body actually on screen, the panel while it is still folding and the tab after
    val bodyW by
        remember {
            derivedStateOf {
                when {
                    alive && panelW > 0 -> panelW
                    tabW > 0 -> tabW
                    else -> 0
                }
            }
        }
    // Height of the same body, which is what the vertical travel is measured against
    val bodyH by
        remember {
            derivedStateOf {
                when {
                    alive && panelH > 0 -> panelH
                    tabH > 0 -> tabH
                    else -> 0
                }
            }
        }
    val settle = remember { spring<Float>(dampingRatio = 0.82f, stiffness = 420f) }
    // Current vertical offset from the top edge and whether the rail sits inside the drop zone
    val topY by
        remember {
            derivedStateOf {
                val p = if (dragY >= 0f) dragY else yCur.value
                planRailTop(p, containerH, bodyH, insetPx)
            }
        }
    val inZone by
        remember {
            derivedStateOf {
                dragY >= 0f && zoneArmed && planRailInZone(topY, bodyH, containerH, zoneH, insetPx)
            }
        }

    // One spring drives both directions so the panel pops out of the edge and folds back into it
    LaunchedEffect(expanded) {
        pop.animateTo(if (expanded) 1f else 0f, spring(dampingRatio = 0.62f, stiffness = 380f))
    }

    // Hands both finger positions to the springs, then settles, so the rail never jumps back
    fun release(curX: Float, curY: Float, target: Int) {
        val x = curX.coerceIn(0f, 1f)
        val y = curY.coerceIn(0f, 1f)
        side = target
        // Remember both positions for this chat only, other chats keep their own anchor
        PlanRailGeo.put(sess, target, y)
        scope.launch {
            dock.snapTo(x)
            yCur.snapTo(y)
            dragX = -1f
            dragY = -1f
            dock.animateTo(target.toFloat(), settle)
        }
    }

    // Dropped inside the red zone, so this chat keeps the rail hidden until told otherwise
    fun dropHide(curY: Float) {
        val y = curY.coerceIn(0f, 1f)
        PlanRailGeo.put(sess, side, y)
        dragX = -1f
        dragY = -1f
        Plans.hide(sess)
        PlanNotice.afterHide(ctx)
    }

    val grab =
        Modifier.railPressGate(dragTag)
            .pointerInput(dragTag) {
                var flick = 0f
                var lastAt = 0L
                detectDragGestures(
                    onDragStart = {
                        scope.launch { dock.stop() }
                        dragX = dock.value
                        dragY = yCur.value
                        // A rail that rests inside the zone must be dragged out first, so arming
                        // only happens when the finger starts outside the drop area
                        zoneArmed =
                            !planRailInZone(
                                planRailTop(dragY, containerH, bodyH, insetPx),
                                bodyH,
                                containerH,
                                zoneH,
                                insetPx,
                            )
                        flick = 0f
                        lastAt = 0L
                    },
                    onDragEnd = {
                        val curX = (if (dragX >= 0f) dragX else dock.value).coerceIn(0f, 1f)
                        val curY = (if (dragY >= 0f) dragY else yCur.value).coerceIn(0f, 1f)
                        val top = planRailTop(curY, containerH, bodyH, insetPx)
                        if (zoneArmed && planRailInZone(top, bodyH, containerH, zoneH, insetPx)) {
                            dropHide(curY)
                        } else {
                            zoneArmed = false
                            release(curX, curY, planRailSnap(curX, flick))
                        }
                    },
                    onDragCancel = {
                        val curX = (if (dragX >= 0f) dragX else dock.value).coerceIn(0f, 1f)
                        val curY = (if (dragY >= 0f) dragY else yCur.value).coerceIn(0f, 1f)
                        zoneArmed = false
                        release(curX, curY, if (curX >= 0.5f) 1 else 0)
                    },
                    onDrag = { change, amount ->
                        change.consume()
                        val cx = if (dragX >= 0f) dragX else dock.value
                        dragX = planRailDragTo(cx, amount.x, containerW, bodyW)
                        val cy = if (dragY >= 0f) dragY else yCur.value
                        dragY = planRailYDragTo(cy, amount.y, containerH, bodyH, insetPx)
                        // Leaving the zone arms the drop, so a rail parked at the bottom has to be pulled out and
                        // taken back in before it hides
                        if (
                            !planRailInZone(
                                planRailTop(dragY, containerH, bodyH, insetPx),
                                bodyH,
                                containerH,
                                zoneH,
                                insetPx,
                            )
                        ) {
                            zoneArmed = true
                        }
                        // Smoothed pixels per millisecond, a flick decides the edge on release
                        if (lastAt > 0L) {
                            val dt = change.uptimeMillis - lastAt
                            if (dt > 0) flick = flick * 0.6f + (amount.x / dt) * 0.4f
                        }
                        lastAt = change.uptimeMillis
                    },
                )
            }

    Box(
        modifier =
            modifier.onSizeChanged {
                containerW = it.width
                containerH = it.height
            },
        contentAlignment = Alignment.TopStart,
    ) {
        // The drop zone only exists while a drag is live, so it never blocks anything at rest
        AnimatedVisibility(
            visible = dragY >= 0f,
            enter = fadeIn(tween(120)),
            exit = fadeOut(tween(160)),
            modifier =
                Modifier.align(Alignment.BottomCenter).padding(bottom = bottomInset),
        ) {
            Box(
                modifier =
                    Modifier.fillMaxWidth()
                        .height(DropZoneHeight)
                        .clip(RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
                        .background(DangerRed.copy(alpha = if (inZone) 0.92f else 0.28f)),
                contentAlignment = Alignment.Center,
            ) {
                // The hint only appears once the rail actually reached the zone
                if (inZone) {
                    Text(
                        text = stringResource(R.string.plan_rail_drop_hint),
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                    )
                }
            }
        }
        Box(
            Modifier.offset {
                    val p = if (dragX >= 0f) dragX else dock.value
                    val v = if (dragY >= 0f) dragY else yCur.value
                    IntOffset(
                        planRailX(p, containerW, bodyW).roundToInt(),
                        planRailTop(v, containerH, bodyH, insetPx).roundToInt(),
                    )
                },
            contentAlignment = if (visSide == 0) Alignment.CenterStart else Alignment.CenterEnd,
        ) {
            if (tabShown) {
                // The tab mirrors mid drag, so its glued end always faces the nearer edge
                PlanHandle(
                    side = visSide,
                    grab = grab,
                    modifier =
                        Modifier.onSizeChanged {
                            tabW = it.width
                            tabH = it.height
                        },
                ) { expanded = true }
            }
            if (alive) {
                PlanPanel(
                    list = open,
                    backdrop = backdrop,
                    side = visSide,
                    grab = grab,
                    onClose = { expanded = false },
                    modifier =
                        Modifier.onSizeChanged {
                                panelW = it.width
                                panelH = it.height
                            }
                            .graphicsLayer {
                                val v = pop.value
                                alpha = v.coerceIn(0f, 1f)
                                scaleX = 0.74f + 0.26f * v
                                scaleY = 0.90f + 0.10f * v
                                transformOrigin = TransformOrigin(if (visSide == 0) 0f else 1f, 0.5f)
                            },
                )
            }
        }
    }
}