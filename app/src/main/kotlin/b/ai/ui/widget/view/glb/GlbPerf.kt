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
 * Performance readout of the model viewer.
 *
 * The panel shows the three numbers the user asked for: the live frame rate of the stage, the
 * process CPU load and the resident memory. Every calculation is a pure function so the panel
 * can be pinned by an instrumented test, the sampling itself is a small coroutine that reads
 * the two proc files Android exposes for a process.
 */
package b.ai.ui.widget.view.glb

import android.os.SystemClock
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.io.File

// Sample interval of the panel, one second is what a frame rate readout needs to settle
internal const val GLB_PERF_SAMPLE_MS = 1000L
// Linux reports the cpu ticks of a process in hundredths of a second
private const val USER_HZ = 100.0

// Parses utime plus stime of the current process out of one /proc/self/stat line. The second
// field is the command in parentheses and may contain spaces and parentheses itself, so the
// payload only starts after the last closing bracket. A malformed line yields -1.
internal fun glbStatTicks(stat: String): Long {
    if (stat.isBlank()) return -1L
    val end = stat.lastIndexOf(')')
    if (end < 0 || end >= stat.length - 1) return -1L
    val rest = stat.substring(end + 1).trim().split(' ').filter { it.isNotEmpty() }
    // Field 3 is the state, so utime (field 14) sits at index 11 and stime (field 15) at 12
    if (rest.size < 13) return -1L
    val utime = rest[11].toLongOrNull() ?: return -1L
    val stime = rest[12].toLongOrNull() ?: return -1L
    return utime + stime
}

// Resident memory of the process in kilobytes out of the VmRSS line of /proc/self/status
internal fun glbRssKb(status: String): Long {
    val line = status.lineSequence().firstOrNull { it.startsWith("VmRSS:") } ?: return -1L
    val parts = line.removePrefix("VmRSS:").trim().split(' ')
    return parts.firstOrNull()?.toLongOrNull() ?: -1L
}

// Cpu load of the whole process over one interval in percent of a single core, so a process
// busy on two cores reads 200. A non positive interval or a bad sample reads 0.
internal fun glbCpuPercent(prevTicks: Long, prevMs: Long, nowTicks: Long, nowMs: Long): Int {
    if (prevTicks < 0L || nowTicks < 0L) return 0
    val dTicks = nowTicks - prevTicks
    val dMs = nowMs - prevMs
    if (dTicks <= 0L || dMs <= 0L) return 0
    val pct = dTicks / USER_HZ * 1000.0 / dMs * 100.0
    return pct.toInt().coerceIn(0, 999)
}

// Frames per second between two frame counter reads, a counter reset reads 0 instead of a spike
internal fun glbFps(prevFrames: Long, prevMs: Long, nowFrames: Long, nowMs: Long): Int {
    val dFrames = nowFrames - prevFrames
    val dMs = nowMs - prevMs
    if (dFrames <= 0L || dMs <= 0L) return 0
    return (dFrames * 1000.0 / dMs).toInt().coerceIn(0, 999)
}

// Kilobytes to whole megabytes, keeps the panel label short and stable while it ticks
internal fun glbMemMb(rssKb: Long): Int = if (rssKb <= 0L) 0 else (rssKb / 1024L).toInt()

// One line of the panel: the three numbers with their localised labels in between
internal fun glbPerfText(fps: Int, cpuPct: Int, memMb: Int, fpsLabel: String, cpuLabel: String,
                         memLabel: String): String =
    "$fpsLabel $fps  ·  $cpuLabel $cpuPct%  ·  $memLabel $memMb MB"

// Reads the two proc files Android exposes for the current process, empty when unreadable
internal fun glbReadProc(path: String): String =
    runCatching { File(path).takeIf { it.canRead() }?.readText() ?: "" }.getOrDefault("")

// Snapshot the panel shows, all three values come from one sampling round
internal data class GlbPerf(val fps: Int = 0, val cpuPct: Int = 0, val memMb: Int = 0)

// Holds the previous sampling round so one call per poll turns the raw counters into a readout.
// The frame counter comes from whoever renders, the two proc files are read here, which keeps the
// math testable without touching a real process.
internal class GlbPerfSampler {
    private var prevFrames = -1L
    private var prevTicks = -1L
    private var prevMs = 0L

    // Feeds one round of raw counters in and gets the readout of the interval behind it
    fun sample(frames: Long, nowMs: Long, stat: String, status: String): GlbPerf {
        val ticks = glbStatTicks(stat)
        val mem = glbMemMb(glbRssKb(status))
        // The first round has no interval behind it, it only seeds the counters
        if (prevMs == 0L) {
            prevFrames = frames
            prevTicks = ticks
            prevMs = nowMs
            return GlbPerf(fps = 0, cpuPct = 0, memMb = mem)
        }
        val out =
            GlbPerf(
                fps = glbFps(prevFrames, prevMs, frames, nowMs),
                cpuPct = glbCpuPercent(prevTicks, prevMs, ticks, nowMs),
                memMb = mem,
            )
        prevFrames = frames
        prevTicks = ticks
        prevMs = nowMs
        return out
    }
}

// Reads the two proc files behind the cpu and memory columns of the panel
internal fun glbPerfSample(sampler: GlbPerfSampler, frames: Long): GlbPerf =
    sampler.sample(
        frames = frames,
        nowMs = SystemClock.elapsedRealtime(),
        stat = glbReadProc("/proc/self/stat"),
        status = glbReadProc("/proc/self/status"),
    )

// Polls the panel once per interval until the calling effect is cancelled. The frame counter is a
// plain lambda because the page tier reads it through its bridge and the native tier from its own
// pipeline, and neither of them belongs in this file.
internal suspend fun glbPerfRun(frames: () -> Long, onSample: (GlbPerf) -> Unit) {
    val sampler = GlbPerfSampler()
    // The first round only seeds the counters, so it runs before the delay loop
    onSample(withContext(Dispatchers.IO) { glbPerfSample(sampler, frames()) })
    while (currentCoroutineContext().isActive) {
        delay(GLB_PERF_SAMPLE_MS)
        onSample(withContext(Dispatchers.IO) { glbPerfSample(sampler, frames()) })
    }
}

// Overlay the viewer draws on top of the stage, hidden whenever its stored switch is off
@Composable
internal fun GlbPerfPanel(perf: GlbPerf, modifier: Modifier = Modifier) {
    val text =
        glbPerfText(
            fps = perf.fps,
            cpuPct = perf.cpuPct,
            memMb = perf.memMb,
            fpsLabel = stringResource(R.string.glb_perf_fps),
            cpuLabel = stringResource(R.string.glb_perf_cpu),
            memLabel = stringResource(R.string.glb_perf_mem),
        )
    Row(
        modifier
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceCard, gate = 0.dp)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Text(text, fontSize = 10.sp, color = TextPrimary)
    }
}

// A muted caption for a readout that is not available yet
@Composable
internal fun GlbPerfIdle(modifier: Modifier = Modifier) {
    Row(modifier.padding(horizontal = 10.dp, vertical = 6.dp)) {
        Text("…", fontSize = 10.sp, color = TextSecondary)
    }
}