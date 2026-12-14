/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Edge swipe back gesture. On ROMs that hand the back gesture to SystemUI but never report a
 * usable progress (progress and coordinates stay frozen), the platform predictive channel is
 * useless. This modifier lets the app own the left or right edge drag instead and drive the
 * follow animation from raw touch deltas, so the page still tracks the finger.
 */

package b.ai.ui.gesture

import android.util.Log
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerInputChange
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.abs

// Probe tag: lets the log reader tell whether the down even reached the app on this ROM
private const val TAG = "BxEdge"

/**
 * 边缘侧滑返回：触摸从左右边缘 [edgeWidth] 内起步、且以横向位移为主时接管事件，
 * 逐帧回调 [onProgress]（0..1），松手按 [commitFraction] 决定提交还是回弹。
 * 在 Initial 阶段消费事件，保证一旦判定为返回就不再触发下层滚动。
 */
fun Modifier.edgeSwipeBack(
    enabled: Boolean,
    edgeWidth: Dp = 32.dp,
    commitFraction: Float = 0.35f,
    onProgress: (Float) -> Unit,
    onCommit: () -> Unit,
    onCancel: () -> Unit
): Modifier = if (!enabled) this else this.pointerInput(enabled, edgeWidth, commitFraction) {
    val edgePx = edgeWidth.toPx()
    val widthPx = size.width.toFloat().coerceAtLeast(1f)
    // Half a screen of travel maps to a full commit, matching the system gesture feel
    val travel = widthPx * 0.5f
    // Soft zone: the first fifth of the screen. On ROMs whose SystemUI owns the outer edge band,
    // a down inside that band never reaches the app, so the gesture has to be able to start deeper.
    val softPx = widthPx * 0.2f
    awaitEachGesture {
        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
        // Only gestures that start near an edge are eligible
        val fromLeft = down.position.x <= edgePx
        val fromRight = down.position.x >= widthPx - edgePx
        val softLeft = down.position.x <= softPx
        val softRight = down.position.x >= widthPx - softPx
        if (!fromLeft && !fromRight && !softLeft && !softRight) return@awaitEachGesture
        // Hard edge starts commit earlier, the soft zone needs a clearly horizontal drag
        val hard = fromLeft || fromRight
        val sign = if (fromLeft || softLeft) 1f else -1f
        Log.i(TAG, "down x=${down.position.x} w=$widthPx hard=$hard")
        var dx = 0f
        var dy = 0f
        var active = false
        var vertical = false
        while (true) {
            val ev = awaitPointerEvent(PointerEventPass.Initial)
            val ch: PointerInputChange = ev.changes.firstOrNull { it.id == down.id } ?: break
            val step = ch.positionChange()
            dx += step.x * sign
            dy += step.y
            // Decide the gesture direction once the slop is crossed: mostly vertical means a
            // scroll, so bail out and let the list have it. Soft-zone starts need a stronger
            // horizontal bias so horizontal carousels and code blocks keep working.
            if (!active) {
                val slop = viewConfiguration.touchSlop
                if (abs(dx) > slop) {
                    val bias = if (hard) 1.2f else 2.0f
                    if (abs(dx) <= abs(dy) * bias) {
                        vertical = true
                        break
                    }
                    active = true
                    Log.i(TAG, "act dx=$dx dy=$dy hard=$hard")
                } else if (abs(dy) > slop * 2f) {
                    vertical = true
                    break
                }
            }
            if (active) {
                ch.consume()
                onProgress((dx / travel).coerceIn(0f, 1f))
            }
            if (!ch.pressed) break
        }
        if (active && !vertical) {
            Log.i(TAG, "up dx=$dx ratio=${dx / travel}")
            if ((dx / travel) >= commitFraction) onCommit() else onCancel()
        } else if (active) {
            onCancel()
        }
    }
} //边缘侧滑返回

/** 侧滑进度是否已过提交阈值，供调用方在松手时判断（避免重复实现比例计算） */
fun edgeSwipeCommit(progress: Float, commitFraction: Float = 0.35f): Boolean =
    progress.coerceIn(0f, 1f) >= commitFraction