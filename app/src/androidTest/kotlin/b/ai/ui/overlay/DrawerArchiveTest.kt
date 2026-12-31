/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 06:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the hidden archive section of the drawer.
 *
 * Covers the group split (archived rows stay out of the list, archived rows sort by activity), the
 * two phase pull interaction (hint strip first, archive group only after the hint is fully out)
 * and the cases that must NOT reveal anything: negative deltas, non finite input and bad ranges.
 */

package b.ai.ui.overlay

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.model.chat.SessionRow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.overlay.drawer.ArchiveHintHeightDp
import b.ai.ui.overlay.drawer.ArchiveHintPullDp
import b.ai.ui.overlay.drawer.ArchivePullThresholdDp
import b.ai.ui.overlay.drawer.archiveHintFraction
import b.ai.ui.overlay.drawer.archiveHintHeightPx
import b.ai.ui.overlay.drawer.archiveOpenFraction
import b.ai.ui.overlay.drawer.archivePullOf
import b.ai.ui.overlay.drawer.archiveShouldOpen
import b.ai.ui.overlay.drawer.drawerActive
import b.ai.ui.overlay.drawer.drawerArchived

@RunWith(AndroidJUnit4::class)
class DrawerArchiveTest {

    private fun row(id: String, archived: Boolean, updatedAt: Long) =
        SessionRow(id = id, title = id, category = "c", updatedAt = updatedAt, archived = archived)

    @Test
    fun activeGroupDropsArchivedRows() {
        val rows = listOf(row("a", false, 10L), row("b", true, 20L), row("c", false, 30L))
        val active = drawerActive(rows)
        assertEquals(listOf("a", "c"), active.map { it.id })
    }

    @Test
    fun archivedGroupKeepsOnlyArchivedRows() {
        val rows = listOf(row("a", false, 10L), row("b", true, 20L), row("c", true, 5L))
        val archived = drawerArchived(rows)
        assertEquals(listOf("b", "c"), archived.map { it.id })
    }

    @Test
    fun archivedGroupSortsByNewestActivityFirst() {
        val rows = listOf(row("old", true, 1L), row("new", true, 99L), row("mid", true, 50L))
        assertEquals(listOf("new", "mid", "old"), drawerArchived(rows).map { it.id })
    }

    @Test
    fun bothGroupsCanBeEmpty() {
        assertTrue(drawerActive(emptyList()).isEmpty())
        assertTrue(drawerArchived(emptyList()).isEmpty())
    }

    @Test
    fun pullAccumulatesAcrossFrames() {
        var acc = 0f
        acc = archivePullOf(acc, 30f)
        assertEquals(30f, acc, 0.001f)
        acc = archivePullOf(acc, 25f)
        assertEquals(55f, acc, 0.001f)
    }

    @Test
    fun pullIgnoresUpwardAndZeroDeltas() {
        // Finger moving up (negative available) is not a pull, and it resets the accumulator
        assertEquals(0f, archivePullOf(55f, -10f), 0.001f)
        assertEquals(0f, archivePullOf(55f, 0f), 0.001f)
    }

    @Test
    fun pullIgnoresNonFiniteInput() {
        assertEquals(0f, archivePullOf(Float.NaN, 40f), 0.001f)
        assertEquals(0f, archivePullOf(-5f, 40f), 0.001f)
        assertEquals(0f, archivePullOf(10f, Float.POSITIVE_INFINITY), 0.001f)
    }

    @Test
    fun thresholdOpensExactlyAtBoundary() {
        assertFalse(archiveShouldOpen(63.9f, 64f))
        assertTrue(archiveShouldOpen(64f, 64f))
        assertTrue(archiveShouldOpen(80f, 64f))
    }

    @Test
    fun thresholdGuardsBadInput() {
        assertFalse(archiveShouldOpen(Float.NaN, 64f))
        assertFalse(archiveShouldOpen(100f, 0f))
        assertFalse(archiveShouldOpen(100f, -1f))
        assertFalse(archiveShouldOpen(100f, Float.NaN))
    }

    @Test
    fun thresholdConstantIsPositive() {
        assertTrue(ArchivePullThresholdDp > 0f)
        assertTrue(ArchiveHintHeightDp > 0f)
        assertTrue(ArchiveHintPullDp > 0f)
        // The hint phase must finish before the archive group starts to unfold
        assertTrue(ArchiveHintPullDp < ArchivePullThresholdDp)
    }

    @Test
    fun hintFractionReachesOneAtHintPullAndStaysThere() {
        assertEquals(0f, archiveHintFraction(0f, 24f), 0.001f)
        assertEquals(0.5f, archiveHintFraction(12f, 24f), 0.001f)
        assertEquals(1f, archiveHintFraction(24f, 24f), 0.001f)
        // Pulling further keeps the hint fully out, it does not scroll away
        assertEquals(1f, archiveHintFraction(60f, 24f), 0.001f)
    }

    @Test
    fun hintFractionGuardsBadInput() {
        assertEquals(0f, archiveHintFraction(-10f, 24f), 0.001f)
        assertEquals(0f, archiveHintFraction(Float.NaN, 24f), 0.001f)
        assertEquals(0f, archiveHintFraction(12f, 0f), 0.001f)
        assertEquals(0f, archiveHintFraction(12f, Float.NaN), 0.001f)
    }

    @Test
    fun hintStripHeightGrowsDuringFirstPhaseOnly() {
        assertEquals(0f, archiveHintHeightPx(0f, 24f, 30f), 0.001f)
        assertEquals(15f, archiveHintHeightPx(12f, 24f, 30f), 0.001f)
        assertEquals(30f, archiveHintHeightPx(24f, 24f, 30f), 0.001f)
        assertEquals(30f, archiveHintHeightPx(64f, 24f, 30f), 0.001f)
    }

    @Test
    fun hintStripHeightGuardsBadInput() {
        assertEquals(0f, archiveHintHeightPx(12f, 24f, 0f), 0.001f)
        assertEquals(0f, archiveHintHeightPx(12f, 24f, Float.NaN), 0.001f)
        assertEquals(0f, archiveHintHeightPx(Float.NaN, 24f, 30f), 0.001f)
    }

    @Test
    fun openFractionStaysZeroUntilHintIsFullyOut() {
        // No archive group is shown while the hint strip is still sliding out
        assertEquals(0f, archiveOpenFraction(0f, 24f, 64f), 0.001f)
        assertEquals(0f, archiveOpenFraction(12f, 24f, 64f), 0.001f)
        assertEquals(0f, archiveOpenFraction(24f, 24f, 64f), 0.001f)
    }

    @Test
    fun openFractionGrowsFromHintPullToThreshold() {
        assertEquals(0.5f, archiveOpenFraction(44f, 24f, 64f), 0.001f)
        assertEquals(1f, archiveOpenFraction(64f, 24f, 64f), 0.001f)
        assertEquals(1f, archiveOpenFraction(120f, 24f, 64f), 0.001f)
    }

    @Test
    fun openFractionGuardsBadInput() {
        assertEquals(0f, archiveOpenFraction(Float.NaN, 24f, 64f), 0.001f)
        assertEquals(0f, archiveOpenFraction(44f, Float.NaN, 64f), 0.001f)
        assertEquals(0f, archiveOpenFraction(44f, 24f, Float.NaN), 0.001f)
        // Threshold must be strictly larger than the hint range
        assertEquals(0f, archiveOpenFraction(44f, 64f, 64f), 0.001f)
        assertEquals(0f, archiveOpenFraction(44f, 70f, 64f), 0.001f)
    }
}