/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 23:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Regression tests for the memory sampling in PerfStat.
 *
 * The sampling loop used to call ActivityManager.getProcessMemoryInfo four times per
 * sample point, which is four smaps_rollup reads every 1.5 seconds. Those reads land on the
 * vendor kernel's page accounting path, so what these tests pin down is the shape of the
 * result rather than timing: the row set must be stable, PSS must stay bounded, and a
 * second sample close in time must produce a real CPU delta.
 *
 * PerfStat is a singleton, so no case assumes it runs first.
 */

package b.ai.core.dev

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PerfStatTest {

    private val ctx get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test
    fun sampleReportsThreeRows() {
        val snap = PerfStat.sample(ctx)
        // Self, terminal session and exec process, always all three
        assertEquals(3, snap.rows.size)
        assertTrue("进程数应至少为 1", snap.procs >= 1)
        assertTrue("PSS 不应为负", snap.pssKb >= 0)
    }

    @Test
    fun consecutiveSamplesProduceCpuDelta() {
        PerfStat.sample(ctx)
        Thread.sleep(400)
        val second = PerfStat.sample(ctx)
        // Two samples within the gap threshold give a real delta, never a negative value
        assertTrue("相邻两次采样应拿到 CPU 基线", second.rows.any { it.cpu != null })
        assertTrue("CPU 不应为负", second.rows.all { (it.cpu ?: 0.0) >= 0.0 })
    }

    @Test
    fun repeatedSamplesKeepPssBounded() {
        // Four samples inside the cache window share one smaps read, so PSS stays stable
        val values = (0 until 4).map { PerfStat.sample(ctx).pssKb }
        assertTrue("PSS 应始终非负", values.all { it >= 0 })
        assertTrue("单一进程 PSS 不应超过 16GB", values.all { it < 16L * 1024 * 1024 })
    }

    @Test
    fun historyReadsBackRecordedPoints() {
        PerfStat.record(12.5f)
        val hist = PerfStat.history()
        assertTrue("记录后应能读回历史点", hist.isNotEmpty())
        // History is capped so the curve never grows without bound
        assertTrue("历史点数不应超过上限", hist.size <= PerfStat.HIST_MAX)
    }
}