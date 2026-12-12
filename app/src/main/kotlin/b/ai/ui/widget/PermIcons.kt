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
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Vector icons used by the permission rows.
 *
 * Every icon is drawn on a Canvas with the same stroke/side contract as Icons.kt:
 * no icon-library dependency, coordinates relative to the canvas size so a single
 * definition stays sharp at any dp.
 */

/** Folder outline: storage access / all-files access */
@Composable
fun IcFolder(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        // Folder body
        drawRoundRect(
            color,
            topLeft = Offset(u * 0.08f, u * 0.28f),
            size = Size(u * 0.84f, u * 0.56f),
            cornerRadius = CornerRadius(u * 0.14f),
            style = Stroke(w)
        )
        // Tab raised above the body's top edge, on the left half
        val tab = Path().apply {
            moveTo(u * 0.12f, u * 0.28f)
            lineTo(u * 0.12f, u * 0.16f)
            lineTo(u * 0.46f, u * 0.16f)
            lineTo(u * 0.56f, u * 0.28f)
        }
        drawPath(tab, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
} // Folder

/** Bell outline: notification permission */
@Composable
fun IcBell(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        // Dome + flared skirt as one closed outline
        val bell = Path().apply {
            moveTo(u * 0.22f, u * 0.72f)
            lineTo(u * 0.30f, u * 0.62f)
            lineTo(u * 0.30f, u * 0.40f)
            cubicTo(u * 0.30f, u * 0.15f, u * 0.70f, u * 0.15f, u * 0.70f, u * 0.40f)
            lineTo(u * 0.70f, u * 0.62f)
            lineTo(u * 0.78f, u * 0.72f)
            close()
        }
        drawPath(bell, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
        // Top handle and bottom clapper
        drawLine(color, Offset(u * 0.50f, u * 0.15f), Offset(u * 0.50f, u * 0.08f), w, StrokeCap.Round)
        drawLine(color, Offset(u * 0.43f, u * 0.82f), Offset(u * 0.57f, u * 0.82f), w, StrokeCap.Round)
    }
} // Bell

/** Battery outline: background keep-alive permission */
@Composable
fun IcBattery(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        // Cell body
        drawRoundRect(
            color,
            topLeft = Offset(u * 0.08f, u * 0.26f),
            size = Size(u * 0.72f, u * 0.48f),
            cornerRadius = CornerRadius(u * 0.12f),
            style = Stroke(w)
        )
        // Positive terminal on the right
        drawRoundRect(
            color,
            topLeft = Offset(u * 0.84f, u * 0.40f),
            size = Size(u * 0.08f, u * 0.20f),
            cornerRadius = CornerRadius(w),
            style = Stroke(w)
        )
        // Charge bars
        drawLine(
            color,
            Offset(u * 0.30f, u * 0.38f),
            Offset(u * 0.30f, u * 0.62f),
            w,
            StrokeCap.Round
        )
        drawLine(
            color,
            Offset(u * 0.50f, u * 0.38f),
            Offset(u * 0.50f, u * 0.62f),
            w,
            StrokeCap.Round
        )
    }
} // Battery

/** Overlay window outline: floating capsule permission */
@Composable
fun IcWindow(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        // Back panel
        drawRoundRect(
            color,
            topLeft = Offset(u * 0.08f, u * 0.16f),
            size = Size(u * 0.50f, u * 0.42f),
            cornerRadius = CornerRadius(u * 0.12f),
            style = Stroke(w)
        )
        // Front panel overlapping the back one
        drawRoundRect(
            color,
            topLeft = Offset(u * 0.36f, u * 0.42f),
            size = Size(u * 0.56f, u * 0.44f),
            cornerRadius = CornerRadius(u * 0.12f),
            style = Stroke(w)
        )
    }
} // Overlay window

/** Film frame with a play mark: video media permission */
@Composable
fun IcFilm(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        drawRoundRect(
            color,
            topLeft = Offset(u * 0.08f, u * 0.22f),
            size = Size(u * 0.84f, u * 0.56f),
            cornerRadius = CornerRadius(u * 0.14f),
            style = Stroke(w)
        )
        val play = Path().apply {
            moveTo(u * 0.43f, u * 0.38f)
            lineTo(u * 0.62f, u * 0.50f)
            lineTo(u * 0.43f, u * 0.62f)
            close()
        }
        drawPath(play, color, style = Stroke(w, join = StrokeJoin.Round))
    }
} // Video

/** Two joined notes: audio media permission */
@Composable
fun IcMusic(color: Color, side: Dp = 17.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        // Note heads
        drawCircle(color, u * 0.10f, Offset(u * 0.30f, u * 0.74f), style = Stroke(w))
        drawCircle(color, u * 0.10f, Offset(u * 0.68f, u * 0.64f), style = Stroke(w))
        // Stems + beam
        drawLine(color, Offset(u * 0.40f, u * 0.74f), Offset(u * 0.40f, u * 0.26f), w, StrokeCap.Round)
        drawLine(color, Offset(u * 0.78f, u * 0.64f), Offset(u * 0.78f, u * 0.16f), w, StrokeCap.Round)
        drawLine(color, Offset(u * 0.40f, u * 0.26f), Offset(u * 0.78f, u * 0.16f), w, StrokeCap.Round)
    }
} // Music

/** Circular arrow: re-check / refresh the permission state */
@Composable
fun IcRefresh(color: Color, side: Dp = 15.dp, stroke: Dp = 1.6.dp) {
    Canvas(Modifier.size(side)) {
        val w = stroke.toPx()
        val u = size.minDimension
        // Three-quarter arc, gap sits at the top right where the arrow head lands
        drawArc(
            color = color,
            startAngle = -60f,
            sweepAngle = 280f,
            useCenter = false,
            topLeft = Offset(u * 0.14f, u * 0.14f),
            size = Size(u * 0.72f, u * 0.72f),
            style = Stroke(w, cap = StrokeCap.Round)
        )
        // Arrow head closing the gap, pointing clockwise
        val head = Path().apply {
            moveTo(u * 0.62f, u * 0.06f)
            lineTo(u * 0.92f, u * 0.16f)
            lineTo(u * 0.70f, u * 0.38f)
        }
        drawPath(head, color, style = Stroke(w, cap = StrokeCap.Round, join = StrokeJoin.Round))
    }
} // Refresh

/** Solid play triangle: jump to the accessibility setup flow */
@Composable
fun IcPlay(color: Color, side: Dp = 13.dp) {
    Canvas(Modifier.size(side)) {
        val u = size.minDimension
        val tri = Path().apply {
            moveTo(u * 0.24f, u * 0.12f)
            lineTo(u * 0.84f, u * 0.50f)
            lineTo(u * 0.24f, u * 0.88f)
            close()
        }
        drawPath(tri, color)
    }
} // Play
