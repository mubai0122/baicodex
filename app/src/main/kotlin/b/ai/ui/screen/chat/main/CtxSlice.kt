/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 05:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Slice lookup of the budget visual: which of the four token kinds sits under a tap on the ring
 * or on the gauge bar, how many tokens it holds, and the small tip that reports it.
 */
package b.ai.ui.screen.chat.main
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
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
import b.ai.ui.theme.CtxSegCache
import b.ai.ui.theme.CtxSegOutput
import b.ai.ui.theme.CtxSegWrite
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.TextPrimary
import kotlin.math.atan2
import b.ai.ui.screen.chat.main.input.CtxMix
import b.ai.ui.screen.chat.main.input.ctxInputTone
import b.ai.ui.screen.chat.main.input.fmtNum
// Gap between the anchored visual and the tip window
private const val CTX_TIP_GAP_PX = 6
// Margin the tip keeps away from the window edges
private const val CTX_TIP_EDGE_PX = 8
// Slice weights in draw order: cached input, fresh input, cache write, output
internal fun ctxSlices(mix: CtxMix): FloatArray =
    floatArrayOf(mix.cache, mix.input, mix.write, mix.output)
// Slice under a position along the fill axis; -1 once the position passes the filled part
internal fun ctxSliceAt(pos: Float, mix: CtxMix): Int {
    val slices = ctxSlices(mix)
    var acc = 0f
    for (i in slices.indices) {
        val next = acc + slices[i]
        if (slices[i] > 0.001f && pos >= acc && pos < next) return i
        acc = next
    }
    return -1
}
// Slice under a point of the ring, given the angle clockwise from the top in degrees
internal fun ctxRingHit(degFromTop: Float, mix: CtxMix): Int {
    val a = ((degFromTop % 360f) + 360f) % 360f
    return ctxSliceAt(a / 360f, mix)
}
// Degrees clockwise from the top of the ring for a tap point inside its square box
internal fun ctxTapDeg(x: Float, y: Float, size: Float): Float {
    if (size <= 0f) return 0f
    val dx = x - size / 2f
    val dy = y - size / 2f
    val deg = Math.toDegrees(atan2(dx.toDouble(), -dy.toDouble())).toFloat()
    return if (deg < 0f) deg + 360f else deg
}
// Inner edge of the drawn band as a share of the box half size, the percent sits inside it
private const val CTX_RING_INNER_RATIO = 0.70f
// Slice under a tap inside the ring box, -1 when the tap misses the band or the filled arc
internal fun ctxRingTap(x: Float, y: Float, size: Float, mix: CtxMix): Int {
    if (size <= 0f) return -1
    val half = size / 2f
    val dx = x - half
    val dy = y - half
    val radius = kotlin.math.sqrt(dx * dx + dy * dy) / half
    if (radius < CTX_RING_INNER_RATIO || radius > 1f) return -1
    return ctxRingHit(ctxTapDeg(x, y, size), mix)
}
// Slice under a horizontal fraction of the gauge bar
internal fun ctxBarHit(xFrac: Float, mix: CtxMix): Int =
    if (xFrac < 0f || xFrac > 1f) -1 else ctxSliceAt(xFrac, mix)
// Token count of one slice, clamped the same way the drawing clamps its weight
internal fun ctxSliceTokens(
    index: Int,
    prompt: Int,
    cached: Int,
    cacheWrite: Int,
    completion: Int,
): Int {
    val p = prompt.coerceAtLeast(0)
    val c = cached.coerceIn(0, p)
    val w = cacheWrite.coerceIn(0, p - c)
    return when (index) {
        0 -> c
        1 -> p - c - w
        2 -> w
        3 -> completion.coerceAtLeast(0)
        else -> 0
    }
}
// Cache hit rate in whole percent, safe against a missing prompt count
internal fun ctxCacheRate(prompt: Int, cached: Int): Int {
    if (prompt <= 0) return 0
    return (cached.coerceIn(0, prompt).toLong() * 100L / prompt).coerceIn(0L, 100L).toInt()
}
// Share of one slice out of the recorded usage, in whole percent
internal fun ctxSlicePct(tokens: Int, prompt: Int, completion: Int): Int {
    val total = prompt.coerceAtLeast(0).toLong() + completion.coerceAtLeast(0).toLong()
    if (total <= 0L) return 0
    return (tokens.coerceAtLeast(0).toLong() * 100L / total).coerceIn(0L, 100L).toInt()
}
// Caption of one slice, the same wording the legend uses
internal fun ctxSliceLabelRes(index: Int): Int =
    when (index) {
        0 -> R.string.ctx_leg_cache
        1 -> R.string.ctx_leg_input
        2 -> R.string.ctx_leg_write
        else -> R.string.ctx_leg_out
    }
// Tone of one slice, matching the color it is drawn with
internal fun ctxSliceTone(index: Int, over: Boolean): Color =
    when (index) {
        0 -> CtxSegCache
        1 -> ctxInputTone(over)
        2 -> CtxSegWrite
        else -> CtxSegOutput
    }
// Tip text of one slice: its caption, its token count and its share of the recorded usage
@Composable
internal fun ctxSliceTipText(
    index: Int,
    prompt: Int,
    cached: Int,
    cacheWrite: Int,
    completion: Int,
): String {
    val tokens = ctxSliceTokens(index, prompt, cached, cacheWrite, completion)
    return stringResource(
        R.string.ctx_slice_tip,
        stringResource(ctxSliceLabelRes(index)),
        fmtNum(tokens),
        ctxSlicePct(tokens, prompt, completion),
    )
}
// Drops the tip right under its anchor and keeps it inside the window
private object CtxTipPos : PopupPositionProvider {
    override fun calculatePosition(
        anchorBounds: IntRect,
        windowSize: IntSize,
        layoutDirection: LayoutDirection,
        popupContentSize: IntSize,
    ): IntOffset {
        val maxX =
            (windowSize.width - popupContentSize.width - CTX_TIP_EDGE_PX)
                .coerceAtLeast(CTX_TIP_EDGE_PX)
        val maxY =
            (windowSize.height - popupContentSize.height - CTX_TIP_EDGE_PX)
                .coerceAtLeast(CTX_TIP_EDGE_PX)
        val x = anchorBounds.left.coerceIn(CTX_TIP_EDGE_PX, maxX)
        val y = (anchorBounds.bottom + CTX_TIP_GAP_PX).coerceIn(CTX_TIP_EDGE_PX, maxY)
        return IntOffset(x, y)
    }
}
// Small floating pill that reports the slice the user just tapped
@Composable
internal fun CtxSliceTip(text: String, tone: Color, onDismiss: () -> Unit) {
    Popup(
        popupPositionProvider = CtxTipPos,
        onDismissRequest = onDismiss,
        properties = PopupProperties(focusable = true),
    ) {
        Row(
            Modifier.clip(RoundedCornerShape(8.dp))
                .background(SurfaceCard)
                .padding(horizontal = 8.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(6.dp)
                    .clip(RoundedCornerShape(1.5.dp))
                    .background(tone),
            )
            Spacer(Modifier.width(4.dp))
            Text(
                text,
                fontSize = 9.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                softWrap = false,
            )
        }
    }
}