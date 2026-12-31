/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 14:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Draggable capsule switch: a pill track whose thumb can be dragged across the cells and snaps to
 * the nearest one on release. A plain tap jumps straight to the tapped cell.
 */
package b.ai.ui.widget.base.set
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.ui.gesture.HorizontalDragGate
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.TextSecondary
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

/** Track height of the switch, kept compact so it fits inside a card title row */
private val CapsuleHeight = 22.dp
/** Inner gap between the track edge and the thumb */
private val CapsulePad = 2.dp
/** Fixed width of one cell, equal for every label so the thumb always lands on the text */
private val CapsuleCell = 46.dp

/**
 * Cell index under an absolute x position on the capsule track.
 *
 * @param x pointer x in pixels relative to the track start
 * @param padPx inner padding of the track in pixels
 * @param cellPx width of one cell in pixels
 * @param last index of the last cell
 */
internal fun capsuleIndexAt(x: Float, padPx: Float, cellPx: Float, last: Int): Int {
    if (cellPx <= 0f || last < 0) return 0
    return ((x - padPx) / cellPx).toInt().coerceIn(0, last)
}

/**
 * Thumb position in cell units while dragging, clamped to the track.
 *
 * @param dragFrom pointer x where the drag started, in pixels
 * @param dragSum accumulated horizontal drag distance in pixels
 * @param padPx inner padding of the track in pixels
 * @param cellPx width of one cell in pixels
 * @param last index of the last cell
 */
internal fun capsuleThumbPos(
    dragFrom: Float,
    dragSum: Float,
    padPx: Float,
    cellPx: Float,
    last: Int,
): Float {
    if (cellPx <= 0f || last <= 0) return 0f
    return ((dragFrom + dragSum - padPx) / cellPx).coerceIn(0f, last.toFloat())
}

/**
 * Capsule switch over a fixed label list.
 *
 * @param labels text of every cell, drawn inside the track
 * @param index currently selected cell, mirrored into the thumb position
 * @param onSelect called once the drag settles or a cell is tapped
 */
@Composable
fun CapsuleSwitch(
    labels: List<String>,
    index: Int,
    modifier: Modifier = Modifier,
    onSelect: (Int) -> Unit,
) {
    if (labels.isEmpty()) return
    val d = LocalDensity.current
    val scope = rememberCoroutineScope()
    val dragTag = remember { Any() }
    val padPx = with(d) { CapsulePad.toPx() }
    val cellPx = with(d) { CapsuleCell.toPx() }
    val last = labels.lastIndex
    val pos = remember { Animatable(index.coerceIn(0, last).toFloat()) }
    var dragFrom by remember { mutableFloatStateOf(-1f) }
    var dragSum by remember { mutableFloatStateOf(0f) }
    // Gesture lambdas live inside pointerInput blocks that are not keyed on the selection, so they
    // must read the latest index and callback instead of the values captured at first composition
    val cur by rememberUpdatedState(index)
    val pick by rememberUpdatedState(onSelect)

    // The thumb follows the selected index whenever the selection changes from outside
    LaunchedEffect(index) { pos.animateTo(index.coerceIn(0, last).toFloat(), spring(0.75f, 400f)) }

    Box(
        modifier
            .width(CapsuleCell * labels.size + CapsulePad * 2)
            .height(CapsuleHeight)
            .clip(CircleShape)
            .background(TextSecondary.copy(alpha = 0.16f))
            .pointerInput(last, cellPx) {
                detectHorizontalDragGestures(
                    onDragStart = { pt ->
                        // Claim the drag so the drawer edge swipe does not steal this gesture
                        HorizontalDragGate.claim(dragTag)
                        dragFrom = pt.x
                        dragSum = 0f
                    },
                    onDragEnd = {
                        HorizontalDragGate.release(dragTag)
                        val t =
                            if (dragFrom >= 0f) capsuleIndexAt(dragFrom + dragSum, padPx, cellPx, last)
                            else cur
                        dragFrom = -1f
                        dragSum = 0f
                        if (t != cur) pick(t)
                        scope.launch { pos.animateTo(t.toFloat(), spring(0.75f, 400f)) }
                    },
                    onDragCancel = {
                        HorizontalDragGate.release(dragTag)
                        dragFrom = -1f
                        dragSum = 0f
                        scope.launch { pos.animateTo(cur.toFloat(), spring(0.75f, 400f)) }
                    },
                    onHorizontalDrag = { change, dx ->
                        change.consume()
                        if (dragFrom < 0f) dragFrom = change.position.x
                        dragSum += dx
                        val raw = capsuleThumbPos(dragFrom, dragSum, padPx, cellPx, last)
                        scope.launch { pos.animateTo(raw, spring(0.75f, 180f)) }
                    },
                )
            }
            .pointerInput(last, cellPx) {
                detectTapGestures { off ->
                    val t = capsuleIndexAt(off.x, padPx, cellPx, last)
                    if (t != cur) pick(t)
                    scope.launch { pos.animateTo(t.toFloat(), spring(0.75f, 400f)) }
                }
            },
    ) {
        // The thumb is inset by the inner pad on both axes so it sits dead centre in the track
        Box(
            Modifier.offset {
                    IntOffset(
                        (padPx + pos.value * cellPx).roundToInt(),
                        padPx.roundToInt(),
                    )
                }
                .width(CapsuleCell)
                .height(CapsuleHeight - CapsulePad * 2)
                .clip(CircleShape)
                .background(AccentBlue),
        )
        labels.forEachIndexed { i, label ->
            val on = i == index
            // Label tone and weight fade across so the selection does not flip abruptly
            val tone by
                animateColorAsState(
                    targetValue = if (on) OnAccent else TextSecondary,
                    animationSpec = tween(180),
                    label = "capsuleTone$i",
                )
            val weight by
                animateFloatAsState(
                    targetValue = if (on) 600f else 400f,
                    animationSpec = tween(180),
                    label = "capsuleWeight$i",
                )
            Box(
                Modifier.offset { IntOffset((padPx + i * cellPx).roundToInt(), 0) }
                    .width(CapsuleCell)
                    .height(CapsuleHeight),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    label,
                    fontSize = 9.sp,
                    fontWeight = FontWeight(weight.roundToInt()),
                    color = tone,
                    maxLines = 1,
                    softWrap = false,
                )
            }
        }
    }
}