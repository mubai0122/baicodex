/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the pnpm progress parser used by the plugin install progress bar.
 *
 * The parser turns pnpm's plain progress lines into a 0..100 integer, and the UI reads -1 as
 * "no real progress known" so it can fall back to the animated bar. A wrong number here means
 * the percentage jumps backwards or sticks at 0 for the whole install, so the samples below
 * cover the real line shapes recorded from pnpm 9 output.
 */

package b.ai.core.dsh

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.dsh.pack.DshInstall

@RunWith(AndroidJUnit4::class)
class PnpmProgressTest {

    @Test
    fun parsesDownloadedOverResolved() {
        assertEquals(25, DshInstall.parsePnpmProgress("Progress: resolved 12, reused 0, downloaded 3, added 0"))
    }

    @Test
    fun countsReusedAsAlreadyAvailable() {
        // A reused package needs no download, so it must count toward the progress numerator
        assertEquals(50, DshInstall.parsePnpmProgress("Progress: resolved 10, reused 5, downloaded 0, added 0"))
        assertEquals(60, DshInstall.parsePnpmProgress("Progress: resolved 10, reused 3, downloaded 3, added 1"))
    }

    @Test
    fun doneLineAnswersFullProgress() {
        assertEquals(100, DshInstall.parsePnpmProgress("Progress: resolved 12, reused 0, downloaded 12, added 12, done"))
        assertEquals(100, DshInstall.parsePnpmProgress("Packages: +12 -0, done"))
    }

    @Test
    fun resolvedZeroYieldsNoProgress() {
        // Before pnpm knows the dependency count there is nothing to divide by
        assertNull(DshInstall.parsePnpmProgress("Progress: resolved 0, reused 0, downloaded 0, added 0"))
    }

    @Test
    fun unrelatedLinesYieldNull() {
        assertNull(DshInstall.parsePnpmProgress("added 1 package in 1.2s"))
        assertNull(DshInstall.parsePnpmProgress(""))
        assertNull(DshInstall.parsePnpmProgress("Progress: resolved 12"))
    }

    @Test
    fun pnpmDoneSuffixWithoutProgressPrefixYieldsNull() {
        // A bare "done" is not a progress line and must not flash 100
        assertNull(DshInstall.parsePnpmProgress("done"))
    }

    @Test
    fun valueIsClampedToHundred() {
        // pnpm can print downloaded larger than resolved on a re-run; never show more than 100
        val v = DshInstall.parsePnpmProgress("Progress: resolved 2, reused 0, downloaded 5, added 0")
        assertEquals(100, v)
    }

    @Test
    fun isMonotonicOnRealisticSequence() {
        val lines = listOf(
            "Progress: resolved 0, reused 0, downloaded 0, added 0",
            "Progress: resolved 4, reused 0, downloaded 1, added 0",
            "Progress: resolved 8, reused 0, downloaded 4, added 0",
            "Progress: resolved 8, reused 0, downloaded 8, added 8, done"
        )
        val pcts = lines.mapNotNull { DshInstall.parsePnpmProgress(it) }
        assertEquals(listOf(25, 50, 100), pcts)
        assertEquals(pcts, pcts.sorted())
    }
}