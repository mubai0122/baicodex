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
 * Instrumented tests for the performance readout of the model viewer.
 *
 * The three numbers of the panel are parsed out of proc files and turned into a percentage, so
 * every step is pinned here with a hand written sample. A wrong field index would silently show
 * a plausible but wrong cpu load, which is exactly the kind of bug a screenshot never reveals.
 */
package b.ai.ui.widget.view.glb

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class GlbPerfTest {
    // A real /proc/self/stat shape, the command field contains spaces and brackets on purpose
    private val statLine =
        "1234 (Baicodex :: main) S 1 1234 1234 0 -1 4194560 100 0 0 0 35 7 0 0 20 0 12 0 100 1000 500" +
            " 18446744073709551615 0 0 0 0 0 0 0 0 0 0 0 0 17 3 0 0 0 0 0 0 0 0 0 0 0 0 0"

    @Test
    fun ticksAreTheSumOfUserAndSystemTime() {
        // utime 35 plus stime 7 of the sample line above
        assertEquals(42L, glbStatTicks(statLine))
    }
    @Test
    fun malformedStatYieldsMinusOne() {
        assertEquals(-1L, glbStatTicks(""))
        assertEquals(-1L, glbStatTicks("1234 (no-close"))
        assertEquals(-1L, glbStatTicks("1234 (cmd) S 1 2 3"))
        assertEquals(-1L, glbStatTicks("1234 (cmd) S 1 2 3 4 5 6 7 8 9 10 11 abc 13"))
    }
    @Test
    fun residentMemoryIsReadFromVmRss() {
        val status = "Name:\tBaicodex\nVmPeak:\t 2000000 kB\nVmRSS:\t  512000 kB\nThreads:\t42\n"
        assertEquals(512000L, glbRssKb(status))
    }
    @Test
    fun missingVmRssYieldsMinusOne() {
        assertEquals(-1L, glbRssKb("Name:\tBaicodex\n"))
        assertEquals(-1L, glbRssKb(""))
    }
    @Test
    fun cpuLoadIsPercentOfOneCore() {
        // 100 ticks over one second is 100 percent of a single core
        assertEquals(100, glbCpuPercent(0L, 0L, 100L, 1000L))
        // 200 ticks over one second means two cores fully busy
        assertEquals(200, glbCpuPercent(0L, 0L, 200L, 1000L))
        // 50 ticks over half a second is still one full core
        assertEquals(100, glbCpuPercent(0L, 0L, 50L, 500L))
    }
    @Test
    fun cpuLoadRejectsBadIntervals() {
        assertEquals(0, glbCpuPercent(-1L, 0L, 100L, 1000L))
        assertEquals(0, glbCpuPercent(0L, 0L, -1L, 1000L))
        assertEquals(0, glbCpuPercent(100L, 0L, 100L, 1000L))
        assertEquals(0, glbCpuPercent(0L, 1000L, 100L, 1000L))
    }
    @Test
    fun cpuLoadIsCapped() {
        // A counter jump of a full minute inside one sample must not print a huge number
        assertEquals(999, glbCpuPercent(0L, 0L, 6000L, 1L))
    }
    @Test
    fun fpsIsFramesOverTheInterval() {
        assertEquals(60, glbFps(0L, 0L, 60L, 1000L))
        assertEquals(30, glbFps(100L, 0L, 160L, 2000L))
        assertEquals(144, glbFps(0L, 0L, 72L, 500L))
    }
    @Test
    fun fpsRejectsCounterResets() {
        assertEquals(0, glbFps(500L, 0L, 100L, 1000L))
        assertEquals(0, glbFps(0L, 1000L, 60L, 1000L))
        // A slower interval still reads a rate, the panel just takes longer to settle
        assertEquals(12, glbFps(0L, 0L, 60L, 5000L))
    }
    @Test
    fun memoryShowsWholeMegabytes() {
        assertEquals(500, glbMemMb(512000L))
        assertEquals(0, glbMemMb(1023L))
        assertEquals(0, glbMemMb(-1L))
    }
    @Test
    fun panelTextCarriesAllThreeNumbers() {
        val t = glbPerfText(60, 42, 500, "FPS", "CPU", "Memory")
        assertTrue(t.contains("60"))
        assertTrue(t.contains("42%"))
        assertTrue(t.contains("500 MB"))
        assertTrue(t.contains("FPS") && t.contains("CPU") && t.contains("Memory"))
    }
    @Test
    fun firstSampleOnlySeedsTheCounters() {
        val s = GlbPerfSampler()
        val first = s.sample(frames = 0L, nowMs = 1000L, stat = statLine, status = "VmRSS:\t  204800 kB\n")
        assertEquals(0, first.fps)
        assertEquals(0, first.cpuPct)
        assertEquals(200, first.memMb)
    }
    @Test
    fun secondSampleReportsTheInterval() {
        val s = GlbPerfSampler()
        s.sample(0L, 1000L, statLine, "VmRSS:\t  204800 kB\n")
        // One second later the tick counter moved from 42 to 107 and the frame counter by 60
        val next = s.sample(60L, 2000L, statLine.replace(" 35 7 ", " 100 7 "), "VmRSS:\t  409600 kB\n")
        assertEquals(60, next.fps)
        assertEquals(65, next.cpuPct)
        assertEquals(400, next.memMb)
    }
    @Test
    fun unreadableProcKeepsThePanelAlive() {
        val s = GlbPerfSampler()
        s.sample(0L, 0L, "", "")
        val next = s.sample(60L, 1000L, "", "")
        assertEquals(60, next.fps)
        assertEquals(0, next.cpuPct)
        assertEquals(0, next.memMb)
    }
    @Test
    fun sampleIntervalStaysAtOneSecond() {
        assertEquals(1000L, GLB_PERF_SAMPLE_MS)
    }
    @Test
    fun realProcFilesOfThisProcessParse() {
        // The panel runs against the real files on device, so they have to yield sane values
        val ticks = glbStatTicks(glbReadProc("/proc/self/stat"))
        assertTrue("utime plus stime must be readable", ticks >= 0L)
        val rss = glbRssKb(glbReadProc("/proc/self/status"))
        assertTrue("VmRSS must be readable", rss > 0L)
    }
}