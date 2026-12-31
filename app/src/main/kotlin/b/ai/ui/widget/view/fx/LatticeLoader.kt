/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Lattice loader ported from the React Bits component.
 *
 * A lattice of small tiles runs one loop with a delay per tile, so the bright window walks through
 * the grid. When the work settles the wave freezes and the tiles dissolve into a check or a cross
 * while the stopwatch stops. The whole animation lives on the frame clock and is read only inside
 * the draw pass, so the loader never recomposes per frame and holds the display refresh rate.
 */

package b.ai.ui.widget.view.fx

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.HiRefresh
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextSecondary

// The loader clock, the wave time is read inside the draw pass so no frame recomposes the row
@Stable
private class LatticeClock {

    // Wave time in milliseconds, only the cell drawing reads it
    var tMs by mutableLongStateOf(0L)

    // Tenths of a second of the stopwatch, written ten times a second at most
    var tenths by mutableLongStateOf(0L)

    // Sub millisecond carry, a plain truncation would drop a third of a millisecond per frame
    private var carryNanos = 0L

    fun advance(dtNanos: Long) {
        carryNanos += dtNanos
        val ms = carryNanos / 1_000_000L
        if (ms <= 0L) return
        carryNanos -= ms * 1_000_000L
        tMs += ms
        tenths = latticeTenths(tMs)
    }
}

// Lattice loader: a tile wave while working and a check or a cross once it settles
@Composable
internal fun LatticeLoader(
    label: String,
    modifier: Modifier = Modifier,
    doneLabel: String = label,
    errorLabel: String = label,
    status: String = LatticeStatusWorking,
    pattern: String = "orbit",
    grid: Int = 3,
    round: Boolean = true,
    color: Color = TextSecondary,
    doneColor: Color = OkGreen,
    errorColor: Color = DangerRed,
    cellSize: Dp = 4.dp,
    gap: Dp = 1.5.dp,
    fontSize: TextUnit = 11.sp,
    stepMs: Int = 90,
    idleOpacity: Float = LatticeIdleDefault,
    glow: Boolean? = null,
    glowColor: Color = color,
    showTimer: Boolean = false,
    elapsedMs: Long? = null,
) {
    val n = latticeGrid(grid)
    val pat = remember(pattern, n) { latticePattern(pattern, n) }
    val cycle = remember(pat, stepMs) { latticeCycleMs(pat, stepMs) }
    val delays = remember(pat, stepMs) { pat.cells.map { latticeDelayMs(pat, it, stepMs) } }
    val working = status == LatticeStatusWorking
    // The settings switch owns the default glow, an explicit argument still wins
    val halo = glow ?: Cfg.latticeGlow
    val mark = if (status == LatticeStatusError) LatticeStatusError else LatticeStatusDone
    // A finished thought fills every tile of the grid, a failed one keeps the cross of the reference
    val markCells = remember(n, mark) { latticeSettledCells(n, mark).toSet() }
    val markColor = if (mark == LatticeStatusError) errorColor else doneColor
    val clock = remember { LatticeClock() }

    // The wave runs on the frame clock while the work is live, a settled loader holds its last frame
    LaunchedEffect(working, elapsedMs) {
        if (!working || elapsedMs != null) return@LaunchedEffect
        // A running wave wants the fastest panel mode so the tile window never stutters
        val tag = HiRefresh.tag("lattice")
        HiRefresh.hold(tag, true)
        try {
            var last = 0L
            while (true) {
                withFrameNanos { now ->
                    if (last != 0L) clock.advance(now - last)
                    last = now
                }
            }
        } finally {
            HiRefresh.hold(tag, false)
        }
    }

    // Cross fade between the running wave and the settled mark
    val settled by
        animateFloatAsState(
            targetValue = if (working) 0f else 1f,
            animationSpec = tween(200, easing = LatticeEaseOut),
            label = "latticeSettled",
        )
    val texts = listOf(LatticeStatusWorking to label, LatticeStatusDone to doneLabel, LatticeStatusError to errorLabel)
    // The seam only sits between tiles, so n tiles carry n minus one seams
    val seams = gap * (n - 1)

    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy((fontSize.value * 0.625f).dp),
    ) {
        val side = cellSize * n + seams
        Canvas(Modifier.size(side)) {
            val cell = cellSize.toPx()
            val seam = gap.toPx()
            val t = elapsedMs ?: clock.tMs
            for (i in pat.cells.indices) {
                val cx = (i % n) * (cell + seam) + cell / 2f
                val cy = (i / n) * (cell + seam) + cell / 2f
                val unit = pat.cells[i]
                // A hole holds a faint static silhouette and never joins the wave
                if (unit == null) {
                    val id = idleOpacity * LatticeHoleScale
                    drawCell(Offset(cx, cy), cell * LatticeScaleMin, color.copy(alpha = id), round)
                    continue
                }
                if (settled < 1f) {
                    val level = latticeLevel(latticePhase(t, delays[i], cycle), pat.lit)
                    val alpha = latticeAlpha(level, idleOpacity) * (1f - settled)
                    if (halo && level > 0f) {
                        val radius = cell * 1.2f
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    0f to glowColor.copy(alpha = 0.5f * level),
                                    1f to Color.Transparent,
                                    center = Offset(cx, cy),
                                    radius = radius,
                                ),
                            radius = radius,
                            center = Offset(cx, cy),
                        )
                    }
                    drawCell(
                        Offset(cx, cy),
                        cell * latticeScale(level),
                        color.copy(alpha = alpha),
                        round,
                    )
                }
                if (settled > 0f) {
                    val on = i in markCells
                    val a = if (on) 1f else idleOpacity
                    val ink = if (on) markColor else color
                    if (halo && on) {
                        val radius = cell * 1.2f
                        drawCircle(
                            brush =
                                Brush.radialGradient(
                                    0f to markColor.copy(alpha = 0.5f * settled),
                                    1f to Color.Transparent,
                                    center = Offset(cx, cy),
                                    radius = radius,
                                ),
                            radius = radius,
                            center = Offset(cx, cy),
                        )
                    }
                    drawCell(
                        Offset(cx, cy),
                        cell * (LatticeScaleMin + (1f - LatticeScaleMin) * settled) *
                            if (on) 1f else LatticeScaleMin,
                        ink.copy(alpha = a * settled),
                        round,
                    )
                }
            }
        }
        Box(contentAlignment = Alignment.CenterStart) {
            texts.forEach { (state, text) ->
                val active by
                    animateFloatAsState(
                        targetValue = if (status == state) 1f else 0f,
                        animationSpec = tween(200, easing = LatticeEaseOut),
                        label = "latticeText",
                    )
                Text(
                    text = text,
                    fontSize = fontSize,
                    color = color,
                    fontWeight = FontWeight.Medium,
                    maxLines = 1,
                    softWrap = false,
                    modifier =
                        Modifier.graphicsLayer {
                            alpha = active
                            translationY = (1f - active) * 3.dp.toPx()
                        },
                )
            }
        }
        if (showTimer) LatticeTimer(clock, elapsedMs, fontSize, color)
    }
}

// The stopwatch is the only part that reads the clock during composition, so only this tiny
// scope ticks at ten hertz while the wave keeps running on the draw clock
@Composable
private fun LatticeTimer(clock: LatticeClock, elapsedMs: Long?, fontSize: TextUnit, color: Color) {
    // A settled loader holds the stopwatch, a live one follows the shared wave clock
    val tenths = elapsedMs?.let { latticeTenths(it) } ?: clock.tenths
    Text(
        text = latticeClock(tenths),
        fontSize = (fontSize.value * 0.84f).sp,
        fontFamily = FontFamily.Monospace,
        color = color.copy(alpha = 0.75f),
        maxLines = 1,
        softWrap = false,
        style = TextStyle(fontFeatureSettings = "tnum"),
        modifier =
            Modifier.background(color.copy(alpha = 0.07f), RoundedCornerShape(6.dp))
                .padding(
                    horizontal = (fontSize.value * 0.5f).dp,
                    vertical = (fontSize.value * 0.32f).dp,
                ),
    )
}

// One tile of the lattice, round tiles are dots and square tiles keep a quarter corner
private fun androidx.compose.ui.graphics.drawscope.DrawScope.drawCell(
    center: Offset,
    side: Float,
    ink: Color,
    round: Boolean,
) {
    val half = side / 2f
    val corner = if (round) CornerRadius(half) else CornerRadius(maxOf(1f, side * 0.25f))
    drawRoundRect(
        color = ink,
        topLeft = Offset(center.x - half, center.y - half),
        size = Size(side, side),
        cornerRadius = corner,
    )
}