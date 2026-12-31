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
 * Pure logic of the lattice loader ported from the React Bits component.
 *
 * The loader is a small grid of tiles, every tile runs the same bright window of one loop with its
 * own delay, and the whole wave freezes into a check or a cross once the work settles. Everything
 * that decides a tile state is a pure function here so the animation itself only has to read them
 * in the draw pass, which is what keeps the loader on the frame clock instead of recomposing.
 */

package b.ai.ui.widget.view.fx

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import java.util.Locale
import kotlin.math.floor

// Easing pair of the reference stylesheet, reused by the thinking roll so the whole area matches
internal val LatticeEaseOut: Easing = CubicBezierEasing(0.23f, 1f, 0.32f, 1f)
internal val LatticeEaseInOut: Easing = CubicBezierEasing(0.4f, 0f, 0.3f, 1f)

// Default share of the loop a tile stays bright, the reference keeps this for plain patterns
internal const val LatticeLitDefault = 0.62f

// How visible the dark silhouette of every tile is
internal const val LatticeIdleDefault = 0.15f

// Tiles shrink to this factor while they sit outside their bright window
internal const val LatticeScaleMin = 0.78f

// Share of the bright window used for the fade in and the fade out of one tile
internal const val LatticeRiseShare = 0.29f
internal const val LatticeFallShare = 0.68f

// A tile that only holds a hole keeps a quarter of the idle opacity and never animates
internal const val LatticeHoleScale = 0.47f

internal const val LatticeStatusWorking = "working"
internal const val LatticeStatusDone = "done"
internal const val LatticeStatusError = "error"

// One named geometry: the delay of every tile in step units, null for a hole, the loop length in
// steps, the delay scale and the share of the loop a tile stays bright
internal data class LatticePattern(
    val cells: List<Int?>,
    val loop: Float,
    val scale: Float,
    val lit: Float,
)

private fun pat(cells: List<Int?>, loop: Float, scale: Float, lit: Float = LatticeLitDefault) =
    LatticePattern(cells, loop, scale, lit)

// Wave geometries of the reference, keyed by name and then by grid size
private val LatticePatterns: Map<String, Map<Int, LatticePattern>> =
    mapOf(
        "arrow" to mapOf(3 to pat(listOf(1, 2, 3, 0, 1, 2, 1, 2, 3), 7.2f, 1f)),
        "dots" to mapOf(3 to pat(listOf(0, 1, 2, 0, 1, 2, 0, 1, 2), 3f, 2.4f)),
        "ripple" to mapOf(3 to pat(listOf(2, 1, 2, 1, 0, 1, 2, 1, 2), 4.8f, 1.5f)),
        "spiral" to mapOf(3 to pat(listOf(0, 1, 2, 7, 8, 3, 6, 5, 4), 9f, 1.2f, 0.35f)),
        "orbit" to
            mapOf(
                3 to pat(listOf(0, 1, 2, 7, null, 3, 6, 5, 4), 8f, 1.2f),
                4 to
                    pat(
                        listOf(0, 1, 2, 3, 11, null, null, 4, 10, null, null, 5, 9, 8, 7, 6),
                        6f,
                        1.2f,
                        0.45f,
                    ),
            ),
        "snake" to
            mapOf(
                3 to pat(listOf(0, 1, 2, 5, 4, 3, 6, 7, 8), 9f, 1f, 0.35f),
                4 to
                    pat(
                        listOf(0, 1, 2, 3, 7, 6, 5, 4, 8, 9, 10, 11, 15, 14, 13, 12),
                        16f,
                        1f,
                        0.25f,
                    ),
            ),
        "sweep" to mapOf(4 to pat(listOf(0, 1, 2, 3, 1, 2, 3, 4, 2, 3, 4, 5, 3, 4, 5, 6), 5f, 1f, 0.45f)),
        "spin" to mapOf(4 to pat(listOf(0, 0, 1, 1, 0, 0, 1, 1, 3, 3, 2, 2, 3, 3, 2, 2), 4f, 1.6f, 0.35f)),
        "rain" to mapOf(4 to pat(listOf(0, 2, 1, 3, 1, 3, 2, 4, 2, 4, 3, 5, 3, 5, 4, 6), 4f, 1.2f, 0.35f)),
        "pulse" to mapOf(4 to pat(listOf(2, 1, 1, 2, 1, 0, 0, 1, 1, 0, 0, 1, 2, 1, 1, 2), 2.4f, 2.5f, 0.45f)),
    )

// Fallback wave of a grid size, the reference defaults three to orbit and four to sweep
private val LatticeFallback = mapOf(3 to "orbit", 4 to "sweep")

// Tiles that stay lit when the wave settles into its mark
private val LatticeMarks: Map<Int, Map<String, List<Int>>> =
    mapOf(
        3 to
            mapOf(
                LatticeStatusDone to listOf(2, 3, 5, 7),
                LatticeStatusError to listOf(0, 2, 4, 6, 8),
            ),
        4 to
            mapOf(
                LatticeStatusDone to listOf(7, 8, 10, 13),
                LatticeStatusError to listOf(0, 3, 5, 6, 9, 10, 12, 15),
            ),
    )

// Grid size of the loader, anything but four falls back to the three wide lattice
internal fun latticeGrid(grid: Int): Int = if (grid == 4) 4 else 3

// Geometry of a named pattern, an unknown name or a missing grid size falls back to the default
internal fun latticePattern(name: String, grid: Int): LatticePattern {
    val n = latticeGrid(grid)
    return LatticePatterns[name]?.get(n)
        ?: LatticePatterns[LatticeFallback.getValue(n)]!!.getValue(n)
}

// Tiles of the settled mark, an unknown mark falls back to the check
internal fun latticeMarks(grid: Int, mark: String): List<Int> {
    val table = LatticeMarks.getValue(latticeGrid(grid))
    return table[mark] ?: table.getValue(LatticeStatusDone)
}

// Tiles that stay lit once the wave settles: a finished thought fills the whole lattice so the row
// reads as a completed grid, a failed one keeps the cross of the reference
internal fun latticeSettledCells(grid: Int, mark: String): List<Int> {
    val n = latticeGrid(grid)
    return if (mark == LatticeStatusDone) (0 until n * n).toList()
    else latticeMarks(n, LatticeStatusError)
}

// Delay scale of the pattern: one step of the reference times the pattern scale
internal fun latticeUnitMs(pattern: LatticePattern, stepMs: Int): Float = stepMs * pattern.scale

// Length of one full loop of the wave in milliseconds
internal fun latticeCycleMs(pattern: LatticePattern, stepMs: Int): Int =
    Math.round(pattern.loop * latticeUnitMs(pattern, stepMs))

// Start offset of one tile, the reference parks every tile two loops ahead so the wave is already
// running on the first frame
internal fun latticeDelayMs(pattern: LatticePattern, unit: Int?, stepMs: Int): Int {
    if (unit == null) return 0
    return Math.round(unit * latticeUnitMs(pattern, stepMs)) - latticeCycleMs(pattern, stepMs) * 2
}

// Normalised progress of one tile at the given clock, wrapped into the unit interval
internal fun latticePhase(tMs: Long, delayMs: Int, cycleMs: Int): Float {
    if (cycleMs <= 0) return 0f
    val raw = (tMs - delayMs).toFloat() / cycleMs
    return raw - floor(raw)
}

// Level of one tile, zero outside its window and one across the bright part of the loop
internal fun latticeLevel(phase: Float, lit: Float): Float {
    val p = phase - floor(phase)
    val share = if (lit <= 0f) LatticeLitDefault else lit.coerceAtMost(1f)
    val rise = share * LatticeRiseShare
    val fall = share * LatticeFallShare
    return when {
        p <= 0f -> 0f
        p < rise -> p / rise
        p < fall -> 1f
        p < share -> 1f - (p - fall) / (share - fall)
        else -> 0f
    }
}

// Opacity of one tile in the running wave
internal fun latticeAlpha(level: Float, idle: Float = LatticeIdleDefault): Float =
    idle + (1f - idle) * level.coerceIn(0f, 1f)

// Size factor of one tile, the reference shrinks the silhouette outside the bright window
internal fun latticeScale(level: Float): Float =
    LatticeScaleMin + (1f - LatticeScaleMin) * level.coerceIn(0f, 1f)

// Tenths of a second of the stopwatch, the whole area ticks at one hundred milliseconds
internal fun latticeTenths(elapsedMs: Long): Long = elapsedMs.coerceAtLeast(0L) / 100L

// Stopwatch text, tenths of a second under a minute and minutes plus tenths above
internal fun latticeClock(tenths: Long): String {
    val t = tenths.coerceAtLeast(0L)
    if (t < 600L) return String.format(Locale.US, "%.1fs", t / 10.0)
    return String.format(Locale.US, "%dm %.1fs", t / 600L, (t % 600L) / 10.0)
}