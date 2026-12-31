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
// Instrumented tests for the pure logic of the lattice loader ported from React Bits
package b.ai.ui.widget.view.fx

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pins the wave maths, the marks and the stopwatch text of the lattice loader. */
@RunWith(AndroidJUnit4::class)
class LatticeLoaderTest {

    // Only the three and four wide lattices exist, any other request falls back to three
    @Test
    fun gridFallsBackToThree() {
        assertEquals(3, latticeGrid(3))
        assertEquals(4, latticeGrid(4))
        assertEquals(3, latticeGrid(0))
        assertEquals(3, latticeGrid(9))
    }

    // The reference defaults three to orbit and keeps the holes of that ring
    @Test
    fun orbitPatternKeepsItsHoles() {
        val p = latticePattern("orbit", 3)
        assertEquals(9, p.cells.size)
        assertNull(p.cells[4])
        assertEquals(8f, p.loop)
        assertEquals(1.2f, p.scale)
        assertEquals(LatticeLitDefault, p.lit)
    }

    // An unknown name falls back to the wave of its grid size
    @Test
    fun unknownPatternFallsBackByGrid() {
        assertEquals(latticePattern("orbit", 3), latticePattern("nope", 3))
        assertEquals(latticePattern("sweep", 4), latticePattern("nope", 4))
    }

    // A name that only exists for four wide lattices still resolves on a three wide one
    @Test
    fun fourWideOnlyPatternStillResolvesOnThree() {
        val p = latticePattern("sweep", 3)
        assertEquals(9, p.cells.size)
        assertEquals(latticePattern("orbit", 3), p)
    }

    // Every pattern of the reference keeps one entry per tile of its grid
    @Test
    fun everyPatternCoversItsGrid() {
        listOf("arrow", "dots", "ripple", "spiral", "orbit", "snake", "sweep", "spin", "rain", "pulse")
            .forEach { name ->
                listOf(3, 4).forEach { n ->
                    val p = latticePattern(name, n)
                    assertEquals("$name on $n", n * n, p.cells.size)
                    assertTrue("$name on $n must hold a loop", p.loop > 0f)
                }
            }
    }

    // The settled marks hold the hand written checks and crosses of the reference
    @Test
    fun marksMatchTheReference() {
        assertEquals(listOf(2, 3, 5, 7), latticeMarks(3, LatticeStatusDone))
        assertEquals(listOf(0, 2, 4, 6, 8), latticeMarks(3, LatticeStatusError))
        assertEquals(listOf(7, 8, 10, 13), latticeMarks(4, LatticeStatusDone))
        assertEquals(listOf(0, 3, 5, 6, 9, 10, 12, 15), latticeMarks(4, LatticeStatusError))
    }

    // An unknown mark falls back to the check so a settled loader always draws a mark
    @Test
    fun unknownMarkFallsBackToTheCheck() {
        assertEquals(latticeMarks(3, LatticeStatusDone), latticeMarks(3, "weird"))
    }

    // A finished thought fills every tile of the grid, so the settled loader reads as full
    @Test
    fun aFinishedThoughtFillsEveryTile() {
        assertEquals((0 until 9).toList(), latticeSettledCells(3, LatticeStatusDone))
        assertEquals((0 until 16).toList(), latticeSettledCells(4, LatticeStatusDone))
        // The grid argument keeps its usual fallback, any other size reads as three wide
        assertEquals((0 until 9).toList(), latticeSettledCells(7, LatticeStatusDone))
    }

    // A failed thought keeps the cross of the reference instead of filling up
    @Test
    fun aFailedThoughtKeepsTheCross() {
        assertEquals(latticeMarks(3, LatticeStatusError), latticeSettledCells(3, LatticeStatusError))
        assertEquals(latticeMarks(4, LatticeStatusError), latticeSettledCells(4, LatticeStatusError))
        // An unknown settled mark falls back to the check of the old entry point
        assertEquals(latticeMarks(3, LatticeStatusDone), latticeSettledCells(3, "weird"))
    }

    // One step scales with the pattern and the loop is the rounded product of loop and step
    @Test
    fun cycleFollowsTheLoopAndTheScale() {
        val p = latticePattern("dots", 3)
        assertEquals(90f * 2.4f, latticeUnitMs(p, 90), 0f)
        assertEquals(648, latticeCycleMs(p, 90))
    }

    // A tile starts two loops early so the wave is already running on the very first frame
    @Test
    fun delayParksEveryTileTwoLoopsAhead() {
        val p = latticePattern("orbit", 3)
        val cycle = latticeCycleMs(p, 90)
        val unit = latticeUnitMs(p, 90)
        // The first tile of the orbit ring carries delay zero in step units
        assertEquals(-cycle * 2, latticeDelayMs(p, 0, 90))
        assertEquals(Math.round(3 * unit) - cycle * 2, latticeDelayMs(p, 3, 90))
        assertEquals(0, latticeDelayMs(p, null, 90))
    }

    // The phase wraps into the unit interval whatever the clock does
    @Test
    fun phaseWrapsIntoTheUnitInterval() {
        assertEquals(0.25f, latticePhase(250L, 0, 1000), 0.0001f)
        assertEquals(0.25f, latticePhase(1250L, 0, 1000), 0.0001f)
        assertEquals(0.5f, latticePhase(0L, -500, 1000), 0.0001f)
    }

    // A zero cycle never divides and simply parks the tile
    @Test
    fun zeroCycleParksTheTile() {
        assertEquals(0f, latticePhase(999L, 10, 0), 0f)
    }

    // The bright window rises, holds and falls exactly as the reference keyframes do
    @Test
    fun levelRisesHoldsAndFalls() {
        val lit = 0.6f
        assertEquals(0f, latticeLevel(0f, lit), 0f)
        assertEquals(0.5f, latticeLevel(lit * LatticeRiseShare / 2f, lit), 0.0001f)
        assertEquals(1f, latticeLevel(lit * 0.5f, lit), 0f)
        assertEquals(0f, latticeLevel(lit + 0.01f, lit), 0f)
    }

    // The fade out reaches zero right at the end of the bright window
    @Test
    fun fadeOutEndsAtTheWindowEdge() {
        val lit = 0.62f
        val near = lit - 0.0001f
        assertTrue(latticeLevel(near, lit) < 0.01f)
        assertFalse(latticeLevel(lit * LatticeFallShare - 0.001f, lit) < 0.99f)
    }

    // A pattern without a lit share keeps the reference default
    @Test
    fun zeroLitFallsBackToTheDefaultShare() {
        assertEquals(latticeLevel(0.3f, LatticeLitDefault), latticeLevel(0.3f, 0f), 0f)
    }

    // Opacity and size both follow the level and stay inside their bounds
    @Test
    fun alphaAndScaleFollowTheLevel() {
        assertEquals(LatticeIdleDefault, latticeAlpha(0f), 0f)
        assertEquals(1f, latticeAlpha(1f), 0f)
        assertEquals(LatticeScaleMin, latticeScale(0f), 0f)
        assertEquals(1f, latticeScale(1f), 0f)
        assertEquals(1f, latticeAlpha(4f), 0f)
        assertEquals(LatticeScaleMin, latticeScale(-2f), 0f)
    }

    // The stopwatch counts tenths and never goes below zero
    @Test
    fun stopwatchCountsTenths() {
        assertEquals(0L, latticeTenths(-100L))
        assertEquals(0L, latticeTenths(99L))
        assertEquals(12L, latticeTenths(1250L))
    }

    // Under a minute the stopwatch prints seconds with one decimal
    @Test
    fun stopwatchPrintsSecondsUnderAMinute() {
        assertEquals("0.0s", latticeClock(0L))
        assertEquals("3.4s", latticeClock(34L))
        assertEquals("59.9s", latticeClock(599L))
    }

    // Past a minute it switches to minutes plus seconds
    @Test
    fun stopwatchSwitchesToMinutes() {
        assertEquals("1m 0.0s", latticeClock(600L))
        assertEquals("2m 3.5s", latticeClock(1235L))
    }

    // The reference easing pair stays the literal cubic bezier of the stylesheet
    @Test
    fun easingPairMatchesTheStylesheet() {
        assertNotNull(LatticeEaseOut)
        assertNotNull(LatticeEaseInOut)
        // An ease out curve must already be past the midpoint half way through its run
        assertTrue(LatticeEaseOut.transform(0.5f) > 0.5f)
        assertTrue(LatticeEaseInOut.transform(0.5f) in 0.45f..0.55f)
    }
}