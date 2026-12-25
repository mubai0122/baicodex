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

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.agent.tool.Tools
import b.ai.ui.theme.BrandAzure
import b.ai.ui.theme.BrandCoral
import b.ai.ui.theme.BrandMint
import b.ai.ui.theme.IconGradBlue
import b.ai.ui.theme.IconGradOrange
import b.ai.ui.theme.IconStrokeLight
import b.ai.ui.theme.OnAccent

@Composable
fun IcPlus(color: Color, side: Dp = 18.dp, stroke: Dp = 1.9.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val cx = size.width / 2
        val cy = size.height / 2
        drawLine(color, Offset(cx - r, cy), Offset(cx + r, cy), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r), w, StrokeCap.Round)
    }
}

@Composable
fun IcMenu(color: Color, side: Dp = 18.dp, stroke: Dp = 1.9.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val cx = size.width / 2
        val cy = size.height / 2
        listOf(-r * 0.72f, 0f, r * 0.72f).forEach { dy ->
            drawLine(color, Offset(cx - r, cy + dy), Offset(cx + r, cy + dy), w, StrokeCap.Round)
        }
    }
}

@Composable
fun IcClose(color: Color, side: Dp = 16.dp, stroke: Dp = 1.8.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val cx = size.width / 2
        val cy = size.height / 2
        drawLine(color, Offset(cx - r, cy - r), Offset(cx + r, cy + r), w, StrokeCap.Round)
        drawLine(color, Offset(cx + r, cy - r), Offset(cx - r, cy + r), w, StrokeCap.Round)
    }
}

@Composable
fun IcBack(color: Color, side: Dp = 18.dp, stroke: Dp = 1.9.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val cx = size.width / 2
        val cy = size.height / 2
        drawLine(color, Offset(cx - r * 0.6f, cy), Offset(cx + r, cy), w, StrokeCap.Round)
        drawLine(
            color,
            Offset(cx - r * 0.6f, cy),
            Offset(cx + r * 0.3f, cy - r * 0.62f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(cx - r * 0.6f, cy),
            Offset(cx + r * 0.3f, cy + r * 0.62f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcArrowRight(color: Color, side: Dp = 20.dp, stroke: Dp = 2.1.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val cx = size.width / 2
        val cy = size.height / 2
        drawLine(color, Offset(cx - r, cy), Offset(cx + r * 0.72f, cy), w, StrokeCap.Round)
        drawLine(
            color,
            Offset(cx + r * 0.72f, cy),
            Offset(cx + r * 0.1f, cy - r * 0.62f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(cx + r * 0.72f, cy),
            Offset(cx + r * 0.1f, cy + r * 0.62f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcExpand(color: Color, side: Dp = 14.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val s = size.minDimension
        val p = w / 2
        val l = s * 0.34f

        drawLine(color, Offset(p, p + l), Offset(p, p), w, StrokeCap.Round)
        drawLine(color, Offset(p, p), Offset(p + l, p), w, StrokeCap.Round)
        drawLine(color, Offset(s - p - l, p), Offset(s - p, p), w, StrokeCap.Round)
        drawLine(color, Offset(s - p, p), Offset(s - p, p + l), w, StrokeCap.Round)
        drawLine(color, Offset(p, s - p - l), Offset(p, s - p), w, StrokeCap.Round)
        drawLine(color, Offset(p, s - p), Offset(p + l, s - p), w, StrokeCap.Round)
        drawLine(color, Offset(s - p - l, s - p), Offset(s - p, s - p), w, StrokeCap.Round)
        drawLine(color, Offset(s - p, s - p), Offset(s - p, s - p - l), w, StrokeCap.Round)
    }
}

@Composable
fun IcSend(color: Color, side: Dp = 17.dp) {
    Canvas(Modifier.size(side)) {
        val s = size.minDimension

        val p =
            androidx.compose.ui.graphics.Path().apply {
                moveTo(s * 0.084f, s * 0.875f)
                lineTo(s * 0.958f, s * 0.5f)
                lineTo(s * 0.084f, s * 0.125f)
                lineTo(s * 0.083f, s * 0.417f)
                lineTo(s * 0.708f, s * 0.5f)
                lineTo(s * 0.083f, s * 0.583f)
                close()
            }
        drawPath(p, color)
    }
}

@Composable
fun IcStop4(color: Color, side: Dp = 13.dp) {
    Canvas(Modifier.size(side)) {
        val s = size.minDimension
        val gap = s * 0.14f
        val cell = (s - gap) / 2f
        val r = androidx.compose.ui.geometry.CornerRadius(cell * 0.22f)
        for (row in 0..1) {
            for (col in 0..1) {
                val x = col * (cell + gap)
                val y = row * (cell + gap)
                drawRoundRect(
                    color = color,
                    topLeft = Offset(x, y),
                    size = androidx.compose.ui.geometry.Size(cell, cell),
                    cornerRadius = r,
                )
            }
        }
    }
}

@Composable
fun IcStopSquare(color: Color, side: Dp = 13.dp) {
    Canvas(Modifier.size(side)) {
        val s = size.minDimension
        drawRoundRect(
            color = color,
            size = androidx.compose.ui.geometry.Size(s, s),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(s * 0.16f),
        )
    }
}

@Composable
fun IcPencil(color: Color, side: Dp = 14.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val s = size.minDimension

        drawLine(
            color,
            Offset(s * 0.24f, s * 0.90f),
            Offset(s * 0.90f, s * 0.24f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(s * 0.10f, s * 0.76f),
            Offset(s * 0.76f, s * 0.10f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(s * 0.10f, s * 0.76f),
            Offset(s * 0.09f, s * 0.91f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(s * 0.24f, s * 0.90f),
            Offset(s * 0.09f, s * 0.91f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(s * 0.76f, s * 0.10f),
            Offset(s * 0.90f, s * 0.24f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcSpark(color: Color, side: Dp = 14.dp) {
    Canvas(Modifier.size(side)) {
        val w = size.minDimension
        drawCircle(color, radius = w * 0.26f, center = Offset(w / 2, w * 0.36f))
        drawLine(
            color,
            Offset(w * 0.36f, w * 0.72f),
            Offset(w * 0.64f, w * 0.72f),
            w * 0.12f,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(w * 0.42f, w * 0.86f),
            Offset(w * 0.58f, w * 0.86f),
            w * 0.1f,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcGear(color: Color, side: Dp = 18.dp, stroke: Dp = 1.9.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val c = Offset(size.width / 2, size.height / 2)
        val r = size.minDimension / 2 - w
        drawCircle(color, radius = r * 0.5f, center = c, style = Stroke(w))
        for (i in 0 until 8) {
            val a = Math.toRadians(i * 45.0)
            val cs = kotlin.math.cos(a).toFloat()
            val sn = kotlin.math.sin(a).toFloat()
            drawLine(
                color,
                Offset(c.x + cs * r * 0.7f, c.y + sn * r * 0.7f),
                Offset(c.x + cs * r, c.y + sn * r),
                w,
                StrokeCap.Round,
            )
        }
    }
}

@Composable
fun IcSearch(color: Color, side: Dp = 15.dp, stroke: Dp = 1.8.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val c = Offset(size.width / 2 - r * 0.12f, size.height / 2 - r * 0.12f)
        drawCircle(color, radius = r * 0.62f, center = c, style = Stroke(w))
        drawLine(
            color,
            Offset(c.x + r * 0.45f, c.y + r * 0.45f),
            Offset(c.x + r * 0.95f, c.y + r * 0.95f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcExport(color: Color, side: Dp = 18.dp, stroke: Dp = 1.9.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val cx = size.width / 2
        val cy = size.height / 2
        drawLine(color, Offset(cx, cy - r), Offset(cx, cy + r * 0.45f), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy + r * 0.45f), Offset(cx - r * 0.42f, cy), w, StrokeCap.Round)
        drawLine(color, Offset(cx, cy + r * 0.45f), Offset(cx + r * 0.42f, cy), w, StrokeCap.Round)
        drawLine(color, Offset(cx - r, cy + r), Offset(cx + r, cy + r), w, StrokeCap.Round)
    }
}

@Composable
fun IcImage(color: Color, side: Dp = 15.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val pad = w
        drawRoundRect(
            color,
            topLeft = Offset(pad, pad),
            size = androidx.compose.ui.geometry.Size(size.width - pad * 2, size.height - pad * 2),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.18f),
            style = Stroke(w),
        )
        drawCircle(
            color,
            radius = size.width * 0.09f,
            center = Offset(size.width * 0.66f, size.height * 0.34f),
        )
        drawLine(
            color,
            Offset(size.width * 0.18f, size.height * 0.74f),
            Offset(size.width * 0.44f, size.height * 0.48f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.44f, size.height * 0.48f),
            Offset(size.width * 0.78f, size.height * 0.74f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcMic(color: Color, side: Dp = 15.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width / 2
        drawRoundRect(
            color,
            topLeft = Offset(cx - size.width * 0.16f, size.height * 0.12f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.32f, size.height * 0.44f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.16f),
            style = Stroke(w),
        )
        drawLine(
            color,
            Offset(cx, size.height * 0.56f),
            Offset(cx, size.height * 0.84f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.32f, size.height * 0.86f),
            Offset(size.width * 0.68f, size.height * 0.86f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcKeyboard(color: Color, side: Dp = 15.dp, stroke: Dp = 1.4.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = androidx.compose.ui.geometry.CornerRadius(size.width * 0.14f)
        drawRoundRect(
            color,
            topLeft = Offset(size.width * 0.06f, size.height * 0.26f),
            size = androidx.compose.ui.geometry.Size(size.width * 0.88f, size.height * 0.48f),
            cornerRadius = r,
            style = Stroke(w),
        )

        val dot = size.width * 0.07f
        listOf(0.24f, 0.5f, 0.76f).forEach { fx ->
            drawCircle(
                color,
                dot,
                Offset(size.width * fx, size.height * 0.42f),
                style = Stroke(w * 0.9f),
            )
        }
        drawLine(
            color,
            Offset(size.width * 0.32f, size.height * 0.6f),
            Offset(size.width * 0.68f, size.height * 0.6f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcFile(color: Color, side: Dp = 15.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val p = w
        val r = size.width * 0.22f
        drawLine(
            color,
            Offset(size.width * 0.28f, size.height * 0.14f),
            Offset(size.width * 0.62f, size.height * 0.14f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.62f, size.height * 0.14f),
            Offset(size.width * 0.62f + r, size.height * 0.14f + r),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.62f + r, size.height * 0.14f + r),
            Offset(size.width * 0.62f + r, size.height * 0.86f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.62f + r, size.height * 0.86f),
            Offset(size.width * 0.28f, size.height * 0.86f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.28f, size.height * 0.86f),
            Offset(size.width * 0.28f, size.height * 0.14f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.36f, size.height * 0.52f),
            Offset(size.width * 0.62f, size.height * 0.52f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.36f, size.height * 0.66f),
            Offset(size.width * 0.62f, size.height * 0.66f),
            w,
            StrokeCap.Round,
        )
        if (p > 0) Unit
    }
}

@Composable
fun IcSliders(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val x0 = size.width * 0.14f
        val x1 = size.width * 0.86f
        listOf(0.26f to 0.62f, 0.5f to 0.36f, 0.74f to 0.56f).forEach { (y, kx) ->
            drawLine(
                color,
                Offset(x0, size.height * y),
                Offset(x1, size.height * y),
                w,
                StrokeCap.Round,
            )
            drawCircle(
                color,
                radius = size.width * 0.11f,
                center = Offset(size.width * kx, size.height * y),
            )
        }
    }
}

@Composable
fun IcBubble(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        drawRoundRect(
            color,
            topLeft = Offset(w, size.height * 0.14f),
            size = androidx.compose.ui.geometry.Size(size.width - w * 2, size.height * 0.56f),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.24f),
            style = Stroke(w),
        )
        drawLine(
            color,
            Offset(size.width * 0.34f, size.height * 0.7f),
            Offset(size.width * 0.28f, size.height * 0.88f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.28f, size.height * 0.88f),
            Offset(size.width * 0.52f, size.height * 0.7f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcShield(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val p =
            androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.5f, size.height * 0.1f)
                lineTo(size.width * 0.86f, size.height * 0.26f)
                lineTo(size.width * 0.86f, size.height * 0.52f)
                quadraticTo(
                    size.width * 0.86f,
                    size.height * 0.82f,
                    size.width * 0.5f,
                    size.height * 0.92f,
                )
                quadraticTo(
                    size.width * 0.14f,
                    size.height * 0.82f,
                    size.width * 0.14f,
                    size.height * 0.52f,
                )
                lineTo(size.width * 0.14f, size.height * 0.26f)
                close()
            }
        drawPath(p, color, style = Stroke(w))
    }
}

@Composable
fun IcGrid(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val gap = size.width * 0.1f
        val cell = (size.width - w * 2 - gap) / 2
        listOf(0f to 0f, 1f to 0f, 0f to 1f, 1f to 1f).forEach { (ix, iy) ->
            drawRoundRect(
                color,
                topLeft = Offset(w + ix * (cell + gap), w + iy * (cell + gap)),
                size = androidx.compose.ui.geometry.Size(cell, cell),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(cell * 0.3f),
                style = Stroke(w),
            )
        }
    }
}

@Composable
fun IcCode(color: Color, side: Dp = 18.dp, stroke: Dp = 1.8.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val h = size.height
        val left = size.width * 0.18f
        val right = size.width * 0.82f
        val midY = h / 2
        drawLine(
            color,
            Offset(left + size.width * 0.18f, h * 0.22f),
            Offset(left, midY),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(left, midY),
            Offset(left + size.width * 0.18f, h * 0.78f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(right - size.width * 0.18f, h * 0.22f),
            Offset(right, midY),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(right, midY),
            Offset(right - size.width * 0.18f, h * 0.78f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.58f, h * 0.18f),
            Offset(size.width * 0.42f, h * 0.82f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcCube(color: Color, side: Dp = 20.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width / 2
        val top = size.height * 0.12f
        val bottom = size.height * 0.86f
        val leftX = size.width * 0.12f
        val rightX = size.width * 0.88f
        val upY = size.height * 0.36f
        val lowY = size.height * 0.62f
        drawLine(color, Offset(cx, top), Offset(rightX, upY), w, StrokeCap.Round)
        drawLine(color, Offset(rightX, upY), Offset(rightX, lowY), w, StrokeCap.Round)
        drawLine(color, Offset(rightX, lowY), Offset(cx, bottom), w, StrokeCap.Round)
        drawLine(color, Offset(cx, bottom), Offset(leftX, lowY), w, StrokeCap.Round)
        drawLine(color, Offset(leftX, lowY), Offset(leftX, upY), w, StrokeCap.Round)
        drawLine(color, Offset(leftX, upY), Offset(cx, top), w, StrokeCap.Round)
        drawLine(color, Offset(cx, top), Offset(cx, size.height * 0.46f), w, StrokeCap.Round)
        drawLine(color, Offset(cx, size.height * 0.46f), Offset(rightX, lowY), w, StrokeCap.Round)
        drawLine(color, Offset(cx, size.height * 0.46f), Offset(leftX, lowY), w, StrokeCap.Round)
    }
}

@Composable
fun IcLayers(color: Color, side: Dp = 20.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width / 2
        listOf(0.24f, 0.48f, 0.72f).forEach { fy ->
            val y = size.height * fy
            drawLine(
                color,
                Offset(size.width * 0.1f, y),
                Offset(cx, y - size.height * 0.12f),
                w,
                StrokeCap.Round,
            )
            drawLine(
                color,
                Offset(cx, y - size.height * 0.12f),
                Offset(size.width * 0.9f, y),
                w,
                StrokeCap.Round,
            )
            drawLine(
                color,
                Offset(size.width * 0.9f, y),
                Offset(cx, y + size.height * 0.12f),
                w,
                StrokeCap.Round,
            )
            drawLine(
                color,
                Offset(cx, y + size.height * 0.12f),
                Offset(size.width * 0.1f, y),
                w,
                StrokeCap.Round,
            )
        }
    }
}

@Composable
fun IcTrain(color: Color, side: Dp = 20.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val l = size.width * 0.22f
        val r = size.width * 0.78f
        val t = size.height * 0.12f
        val b = size.height * 0.68f
        drawRoundRect(
            color,
            topLeft = Offset(l, t),
            size = androidx.compose.ui.geometry.Size(r - l, b - t),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.14f),
            style = Stroke(w),
        )
        drawLine(
            color,
            Offset(l + (r - l) * 0.3f, size.height * 0.42f),
            Offset(r - (r - l) * 0.3f, size.height * 0.42f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(l + (r - l) * 0.2f, b),
            Offset(l, size.height * 0.9f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(r - (r - l) * 0.2f, b),
            Offset(r, size.height * 0.9f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcTap(color: Color, side: Dp = 20.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width * 0.44f
        val cy = size.height * 0.34f
        val r = size.width * 0.16f
        drawCircle(color, r, Offset(cx, cy), style = Stroke(w))
        listOf(-1f to 0f, 1f to 0f, 0f to -1f, 0f to 1f).forEach { (dx, dy) ->
            drawLine(
                color,
                Offset(cx + dx * r * 1.6f, cy + dy * r * 1.6f),
                Offset(cx + dx * r * 2.3f, cy + dy * r * 2.3f),
                w,
                StrokeCap.Round,
            )
        }
        drawLine(
            color,
            Offset(cx, cy + r * 1.8f),
            Offset(cx, size.height * 0.9f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcClock(color: Color, side: Dp = 20.dp, stroke: Dp = 1.7.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val r = size.minDimension / 2 - w
        val c = Offset(size.width / 2, size.height / 2)
        drawCircle(color, r, c, style = Stroke(w))
        drawLine(color, c, Offset(c.x, c.y - r * 0.55f), w, StrokeCap.Round)
        drawLine(color, c, Offset(c.x + r * 0.45f, c.y), w, StrokeCap.Round)
    }
}

@Composable
fun IcPersona(color: Color, side: Dp = 18.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width / 2
        val hr = size.width * 0.2f
        drawCircle(color, hr, Offset(cx, size.height * 0.34f), style = Stroke(w))
        val path =
            androidx.compose.ui.graphics.Path().apply {
                moveTo(size.width * 0.16f, size.height * 0.9f)
                cubicTo(
                    size.width * 0.2f,
                    size.height * 0.62f,
                    size.width * 0.8f,
                    size.height * 0.62f,
                    size.width * 0.84f,
                    size.height * 0.9f,
                )
            }
        drawPath(path, color, style = Stroke(w, cap = StrokeCap.Round))
    }
}

@Composable
fun IcFont(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val top = size.height * 0.12f
        val bottom = size.height * 0.78f
        val half = size.width * 0.3f
        val cx = size.width / 2
        drawLine(color, Offset(cx - half, bottom), Offset(cx, top), w, StrokeCap.Round)
        drawLine(color, Offset(cx + half, bottom), Offset(cx, top), w, StrokeCap.Round)
        drawLine(
            color,
            Offset(cx - half * 0.55f, bottom - (bottom - top) * 0.34f),
            Offset(cx + half * 0.55f, bottom - (bottom - top) * 0.34f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.14f, size.height * 0.9f),
            Offset(size.width * 0.86f, size.height * 0.9f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcCopy(color: Color, side: Dp = 13.dp, stroke: Dp = 1.5.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val back = androidx.compose.ui.geometry.Size(size.width * 0.56f, size.height * 0.56f)
        drawRoundRect(
            color,
            topLeft = Offset(size.width * 0.1f, size.height * 0.1f),
            size = back,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.16f),
            style = Stroke(w),
        )
        drawRoundRect(
            color,
            topLeft = Offset(size.width * 0.34f, size.height * 0.34f),
            size = back,
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.16f),
            style = Stroke(w),
        )
    }
}

@Composable
fun IcTick(color: Color, side: Dp = 10.dp, stroke: Dp = 1.7.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        drawLine(
            color,
            Offset(size.width * 0.16f, size.height * 0.54f),
            Offset(size.width * 0.42f, size.height * 0.8f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.42f, size.height * 0.8f),
            Offset(size.width * 0.86f, size.height * 0.22f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun ToolIcon(name: String?, color: Color, side: Dp = 13.dp) {
    when (name) {
        Tools.READ -> IcFile(color, side = side)
        Tools.WRITE -> Icon(Icons.Filled.Create, null, tint = color, modifier = Modifier.size(side))
        Tools.EDIT -> Icon(Icons.Filled.Edit, null, tint = color, modifier = Modifier.size(side))
        Tools.MAKE_DIR -> Icon(Icons.Filled.Add, null, tint = color, modifier = Modifier.size(side))
        Tools.DELETE ->
            Icon(Icons.Filled.Delete, null, tint = color, modifier = Modifier.size(side))
        Tools.WEB_SEARCH -> IcSearch(color, side = side)

        Tools.SHELL,
        Tools.SSH_EXEC -> IcTerminal(color, side = side)
        Tools.SSH_LS -> IcFile(color, side = side)
        Tools.SSH_READ -> IcFile(color, side = side)
        Tools.SSH_GET -> IcFile(color, side = side)
        else -> IcCode(color, side = side)
    }
}

@Composable
fun IcTerminal(color: Color, side: Dp = 13.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension

        drawLine(
            color,
            Offset(u * 0.16f, u * 0.28f),
            Offset(u * 0.46f, u * 0.5f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(u * 0.46f, u * 0.5f),
            Offset(u * 0.16f, u * 0.72f),
            w,
            StrokeCap.Round,
        )

        drawLine(
            color,
            Offset(u * 0.56f, u * 0.72f),
            Offset(u * 0.86f, u * 0.72f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcTrash(color: Color, side: Dp = 14.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val l = size.width * 0.26f
        val r = size.width * 0.74f
        val top = size.height * 0.28f
        val bot = size.height * 0.86f

        drawLine(
            color,
            Offset(size.width * 0.16f, top),
            Offset(size.width * 0.84f, top),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.38f, top),
            Offset(size.width * 0.38f, size.height * 0.17f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.62f, top),
            Offset(size.width * 0.62f, size.height * 0.17f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.38f, size.height * 0.17f),
            Offset(size.width * 0.62f, size.height * 0.17f),
            w,
            StrokeCap.Round,
        )

        drawLine(color, Offset(l, top), Offset(l + size.width * 0.05f, bot), w, StrokeCap.Round)
        drawLine(color, Offset(r, top), Offset(r - size.width * 0.05f, bot), w, StrokeCap.Round)
        drawLine(
            color,
            Offset(l + size.width * 0.05f, bot),
            Offset(r - size.width * 0.05f, bot),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcChevron(color: Color, down: Boolean, side: Dp = 12.dp, stroke: Dp = 1.7.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width / 2

        val half = size.width * 0.20f
        val h = size.height * 0.24f
        val cy = size.height * 0.5f
        val (ya, yb) = if (down) (cy - h) to (cy + h) else (cy + h) to (cy - h)
        drawLine(color, Offset(cx - half, ya), Offset(cx, yb), w, StrokeCap.Round)
        drawLine(color, Offset(cx, yb), Offset(cx + half, ya), w, StrokeCap.Round)
    }
}

@Composable
fun IcFourStar(color: Color, side: Dp = 19.dp, stroke: Dp = 2.2.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rad = size.minDimension * 0.44f

        val tips =
            listOf(
                Offset(cx, cy - rad),
                Offset(cx + rad * 0.86f, cy),
                Offset(cx, cy + rad),
                Offset(cx - rad * 0.86f, cy),
            )
        tips.forEach { drawLine(color, Offset(cx, cy), it, w, StrokeCap.Round) }
    }
}

@Composable
fun IcSparklePlus(color: Color, side: Dp = 14.dp, stroke: Dp = 1.5.dp) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val w = stroke.toPx()

        val cx = u * 0.42f
        val cy = u * 0.55f
        val r = u * 0.37f

        val inn = r * 0.30f
        val star =
            Path().apply {
                moveTo(cx, cy - r)
                quadraticBezierTo(cx + inn, cy - inn, cx + r, cy)
                quadraticBezierTo(cx + inn, cy + inn, cx, cy + r)
                quadraticBezierTo(cx - inn, cy + inn, cx - r, cy)
                quadraticBezierTo(cx - inn, cy - inn, cx, cy - r)
                close()
            }

        drawPath(star, color, style = Stroke(width = w, join = StrokeJoin.Round))

        val px = u * 0.82f
        val py = u * 0.20f
        val arm = u * 0.11f
        drawLine(color, Offset(px - arm, py), Offset(px + arm, py), w, StrokeCap.Round)
        drawLine(color, Offset(px, py - arm), Offset(px, py + arm), w, StrokeCap.Round)
    }
}

@Composable
fun IcStarToCheck(color: Color, side: Dp = 20.dp, stroke: Dp = 2.6.dp) {
    val p = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        p.animateTo(
            1f,
            androidx.compose.animation.core.tween(
                460,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
        )
    }
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val k = p.value
        val cx = size.width / 2f
        val cy = size.height / 2f
        val rad = size.minDimension * 0.44f

        val tip =
            listOf(
                Offset(cx, cy - rad),
                Offset(cx + rad, cy),
                Offset(cx, cy + rad),
                Offset(cx - rad, cy),
            )

        val a = Offset(size.width * 0.16f, size.height * 0.52f)
        val b = Offset(size.width * 0.40f, size.height * 0.76f)
        val c = Offset(size.width * 0.86f, size.height * 0.24f)

        val ends = listOf(b, c, b, c)
        val starts = listOf(a, b, b, c)
        for (i in 0 until 4) {
            val sx = cx + (starts[i].x - cx) * k
            val sy = cy + (starts[i].y - cy) * k
            val ex = tip[i].x + (ends[i].x - tip[i].x) * k
            val ey = tip[i].y + (ends[i].y - tip[i].y) * k
            val dx = ex - sx
            val dy = ey - sy
            if (dx * dx + dy * dy > 1f)
                drawLine(color, Offset(sx, sy), Offset(ex, ey), w, StrokeCap.Round)
        }
    }
}

@Composable
fun IcWand(color: Color, side: Dp = 21.dp, stroke: Dp = 2.0.dp) {

    val phase = remember { mutableFloatStateOf(0f) }
    LaunchedEffect(Unit) {
        var start = 0L
        var last = 0L
        while (true) {
            val now = withFrameNanos { it }
            if (start == 0L) start = now
            if (now - last >= 33_000_000L) {
                last = now

                phase.floatValue = ((now - start) / 1_600_000_000f) % 1f
            }
        }
    }
    Canvas(Modifier.size(side)) {
        val u = size.minDimension

        val p = phase.floatValue

        val tw =
            FloatArray(2) { i ->
                val s = kotlin.math.sin(((p + i * 0.5f) % 1f) * 2f * Math.PI.toFloat())
                0.62f + 0.38f * s
            }

        drawCircle(OnAccent, radius = u * 0.5f)
        drawCircle(
            IconStrokeLight,
            radius = u * 0.5f - u * 0.004f,
            style = Stroke(width = u * 0.012f),
        )

        val brush =
            Brush.linearGradient(
                colors = listOf(IconGradBlue, BrandMint),
                start = Offset(0f, u),
                end = Offset(u, 0f),
            )

        rotate(degrees = 45f, pivot = Offset(u * 0.5f, u * 0.5f)) {
            val pen =
                Path().apply {
                    moveTo(u * 29f / 64f, u * 12f / 64f)
                    lineTo(u * 35f / 64f, u * 12f / 64f)
                    lineTo(u * 35f / 64f, u * 38f / 64f)
                    lineTo(u * 32f / 64f, u * 44f / 64f)
                    lineTo(u * 29f / 64f, u * 38f / 64f)
                    close()
                }
            drawPath(
                path = pen,
                brush = brush,
                style = Stroke(width = u * 0.039f, cap = StrokeCap.Round, join = StrokeJoin.Round),
            )

            drawLine(
                brush = brush,
                start = Offset(u * 29f / 64f, u * 30f / 64f),
                end = Offset(u * 35f / 64f, u * 30f / 64f),
                strokeWidth = u * 0.039f,
                cap = StrokeCap.Round,
            )
        }

        drawSparkle(
            brush =
                Brush.linearGradient(
                    listOf(IconGradOrange, BrandCoral),
                    start = Offset(u * 0.6f, u * 0.15f),
                    end = Offset(u * 0.85f, u * 0.45f),
                ),
            cx = u * 46f / 64f,
            cy = u * 16f / 64f,
            r = u * 0.072f,
            alpha = tw[0],
        )

        drawSparkle(
            brush =
                Brush.linearGradient(
                    listOf(BrandMint, BrandAzure),
                    start = Offset(u * 0.1f, u * 0.6f),
                    end = Offset(u * 0.4f, u * 0.95f),
                ),
            cx = u * 18f / 64f,
            cy = u * 44.5f / 64f,
            r = u * 0.086f,
            alpha = tw[1],
        )
    }
}

private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawSparkle(
    brush: Brush,
    cx: Float,
    cy: Float,
    r: Float,
    alpha: Float,
) {
    if (alpha <= 0.02f || r < 0.35f) return
    val star =
        Path().apply {
            moveTo(cx, cy - r)
            quadraticBezierTo(cx, cy, cx + r, cy)
            quadraticBezierTo(cx, cy, cx, cy + r)
            quadraticBezierTo(cx, cy, cx - r, cy)
            quadraticBezierTo(cx, cy, cx, cy - r)
            close()
        }
    drawPath(star, brush = brush, alpha = alpha)
}

@Composable
fun IcWandToCheck(color: Color, side: Dp = 21.dp, stroke: Dp = 2.6.dp) {
    val p = androidx.compose.runtime.remember { androidx.compose.animation.core.Animatable(0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        p.animateTo(
            1f,
            androidx.compose.animation.core.tween(
                420,
                easing = androidx.compose.animation.core.FastOutSlowInEasing,
            ),
        )
    }
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val w = stroke.toPx()
        val k = p.value.coerceIn(0f, 1f)

        val raw = ((k - 0.15f) / 0.85f).coerceIn(0f, 1f)
        val g = raw * raw * (3f - 2f * raw)

        val a = Offset(u * 0.16f, u * 0.54f)
        val b = Offset(u * 0.41f, u * 0.78f)
        val c = Offset(u * 0.86f, u * 0.24f)

        val s0 = Offset(u * 0.37f, u * 0.63f)
        val e0 = Offset(u * 0.72f, u * 0.28f)
        drawLine(
            color,
            Offset(s0.x + (a.x - s0.x) * g, s0.y + (a.y - s0.y) * g),
            Offset(e0.x + (b.x - e0.x) * g, e0.y + (b.y - e0.y) * g),
            w,
            StrokeCap.Round,
        )

        if (g > 0.02f) {
            drawLine(
                color,
                b,
                Offset(b.x + (c.x - b.x) * g, b.y + (c.y - b.y) * g),
                w,
                StrokeCap.Round,
            )
        }

        val fade = (1f - k / 0.4f).coerceIn(0f, 1f)
        if (fade > 0.01f) {
            val solid = SolidColor(color)
            drawSparkle(solid, u * 46f / 64f, u * 16f / 64f, u * 0.072f, fade)
            drawSparkle(solid, u * 18f / 64f, u * 44.5f / 64f, u * 0.086f, fade)
        }
    }
}

@Composable
fun IcLink(color: Color, side: Dp = 12.dp, stroke: Dp = 1.5.dp) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val w = stroke.toPx()
        val r = CornerRadius(u * 0.11f, u * 0.11f)

        rotate(-45f) {
            drawRoundRect(
                color = color,
                topLeft = Offset(u * 0.06f, u * 0.37f),
                size = Size(u * 0.46f, u * 0.26f),
                cornerRadius = r,
                style = Stroke(w, cap = StrokeCap.Round),
            )
            drawRoundRect(
                color = color,
                topLeft = Offset(u * 0.48f, u * 0.37f),
                size = Size(u * 0.46f, u * 0.26f),
                cornerRadius = r,
                style = Stroke(w, cap = StrokeCap.Round),
            )
        }
    }
}

@Composable
fun IcCheckRound(color: Color, side: Dp = 18.dp, stroke: Dp = 2.0.dp) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val w = stroke.toPx()
        drawCircle(color = color.copy(alpha = 0.16f), radius = u * 0.5f)
        drawLine(
            color,
            Offset(u * 0.29f, u * 0.52f),
            Offset(u * 0.44f, u * 0.67f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(u * 0.44f, u * 0.67f),
            Offset(u * 0.72f, u * 0.34f),
            w,
            StrokeCap.Round,
        )
    }
}

@Composable
fun IcInfo(color: Color, side: Dp = 16.dp, stroke: Dp = 1.3.dp) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val w = stroke.toPx()
        drawCircle(color = color, radius = u * 0.47f, style = Stroke(w))
        drawLine(
            color,
            Offset(u * 0.5f, u * 0.26f),
            Offset(u * 0.5f, u * 0.55f),
            w,
            StrokeCap.Round,
        )
        drawCircle(color = color, radius = w * 0.62f, center = Offset(u * 0.5f, u * 0.72f))
    }
}

@Composable
fun IcMoreDots(color: Color, side: Dp = 18.dp, dot: Dp = 2.2.dp) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val r = dot.toPx()
        val cy = u * 0.5f
        listOf(0.26f, 0.5f, 0.74f).forEach { fx ->
            drawCircle(color = color, radius = r, center = Offset(u * fx, cy))
        }
    }
}

@Composable
fun IcSms(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val bodyH = size.height * 0.56f
        drawRoundRect(
            color,
            topLeft = Offset(w, size.height * 0.14f),
            size = androidx.compose.ui.geometry.Size(size.width - w * 2, bodyH),
            cornerRadius = androidx.compose.ui.geometry.CornerRadius(size.width * 0.22f),
            style = Stroke(w),
        )
        drawLine(
            color,
            Offset(size.width * 0.34f, size.height * 0.7f),
            Offset(size.width * 0.26f, size.height * 0.88f),
            w,
            StrokeCap.Round,
        )
        drawLine(
            color,
            Offset(size.width * 0.26f, size.height * 0.88f),
            Offset(size.width * 0.5f, size.height * 0.7f),
            w,
            StrokeCap.Round,
        )
        listOf(0.42f, 0.6f).forEach { y ->
            drawLine(
                color,
                Offset(size.width * 0.26f, size.height * y),
                Offset(size.width * 0.74f, size.height * y),
                w,
                StrokeCap.Round,
            )
        }
    }
} // message bubble with text lines
