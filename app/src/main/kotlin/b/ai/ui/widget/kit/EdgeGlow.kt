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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathMeasure
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.ui.theme.EdgeGlowPink
import b.ai.ui.theme.GlowMint
import b.ai.ui.theme.TintGradient
import kotlin.math.min

private val GlowColors = listOf(GlowMint, EdgeGlowPink)

@Composable
internal fun EdgeGlow(progress: Float, modifier: Modifier = Modifier, width: Dp = 6.dp) {
    if (progress <= 0.001f) return
    val colors = TintGradient ?: GlowColors
    Canvas(modifier.fillMaxSize()) {
        val stroke = width.toPx()
        val inset = stroke / 2f
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val r = min(min(w, h) / 8f, inset + 42.dp.toPx())
        val left = inset
        val top = inset
        val right = w - inset
        val bottom = h - inset

        val outline =
            Path().apply {
                moveTo(w / 2f, top)
                lineTo(right - r, top)
                arcTo(Rect(right - 2 * r, top, right, top + 2 * r), -90f, 90f, false)
                lineTo(right, bottom - r)
                arcTo(Rect(right - 2 * r, bottom - 2 * r, right, bottom), 0f, 90f, false)
                lineTo(left + r, bottom)
                arcTo(Rect(left, bottom - 2 * r, left + 2 * r, bottom), 90f, 90f, false)
                lineTo(left, top + r)
                arcTo(Rect(left, top, left + 2 * r, top + 2 * r), 180f, 90f, false)
                lineTo(w / 2f, top)
                close()
            }
        val pm = PathMeasure().apply { setPath(outline, false) }
        val total = pm.length
        if (total <= 0f) return@Canvas

        val reach = total / 2f * progress.coerceIn(0f, 1f)
        if (reach <= 0f) return@Canvas

        val rightSide = Path().also { pm.getSegment(0f, reach, it, true) }.asAndroidPath()
        val leftSide = Path().also { pm.getSegment(total - reach, total, it, true) }.asAndroidPath()
        val lg =
            android.graphics.LinearGradient(
                left,
                top,
                right,
                bottom,
                colors.map { it.toArgb() }.toIntArray(),
                null,
                android.graphics.Shader.TileMode.CLAMP,
            )
        val nc = drawContext.canvas.nativeCanvas
        val core =
            android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = stroke
                strokeCap = android.graphics.Paint.Cap.ROUND
                shader = lg
            }
        val canBlur = android.os.Build.VERSION.SDK_INT >= 28

        listOf(3.2f to 0.32f, 7f to 0.15f).forEach { (k, a) ->
            val p =
                android.graphics.Paint(core).apply {
                    alpha = (a * 255).toInt()
                    if (canBlur)
                        maskFilter =
                            android.graphics.BlurMaskFilter(
                                stroke * k,
                                android.graphics.BlurMaskFilter.Blur.NORMAL,
                            )
                    else strokeWidth = stroke * (1f + k)
                }
            nc.drawPath(rightSide, p)
            nc.drawPath(leftSide, p)
        }

        core.alpha = 242
        nc.drawPath(rightSide, core)
        nc.drawPath(leftSide, core)
    }
}
