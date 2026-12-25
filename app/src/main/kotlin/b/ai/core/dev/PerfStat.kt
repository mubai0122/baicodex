/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dev

import android.app.ActivityManager
import android.content.Context
import android.os.Process
import b.ai.core.cfg.io.Paths
import java.io.File

object PerfStat {

    data class Row(
        val name: String,
        val note: String,
        val cpu: Double?,
        val pssKb: Long,
        val procs: Int,
    )

    data class Snap(val rows: List<Row>, val pssKb: Long, val procs: Int)

    data class Point(val at: Long, val cpu: Float)

    const val HIST_SPAN = 60_000L
    const val HIST_MAX = 40

    private const val GAP_MS = 5_000L

    private fun histFile(): File = File(Paths.ensure(), "perf_cpu.txt")

    fun history(): List<Point> {
        val now = System.currentTimeMillis()
        val f = histFile()
        if (!f.isFile) return emptyList()
        val out = ArrayList<Point>()
        runCatching {
            f.forEachLine { l ->
                val parts = l.split(',')
                if (parts.size >= 2) {
                    val at = parts[0].toLongOrNull() ?: return@forEachLine
                    val v = parts[1].toFloatOrNull() ?: return@forEachLine
                    if (now - at <= HIST_SPAN) out.add(Point(at, v))
                }
            }
        }
        return out.takeLast(HIST_MAX)
    }

    fun record(cpu: Float) {
        val now = System.currentTimeMillis()
        val list = history().filter { now - it.at <= HIST_SPAN }.toMutableList()
        list.add(Point(now, cpu))
        val keep = list.takeLast(HIST_MAX)
        runCatching {
            histFile().writeText(keep.joinToString("\n") { "${it.at},${it.cpu}" })
        }
    }

    private const val HZ = 100.0

    private var lastAt = 0L
    private val lastTicks = HashMap<Int, Long>()

    private class Proc(val pid: Int, val ppid: Int, val ticks: Long)

    private fun statOf(pid: Int): Proc? {
        val raw = runCatching { File("/proc/$pid/stat").readText() }.getOrNull() ?: return null
        val cut = raw.lastIndexOf(')')
        if (cut < 0) return null
        val f = raw.substring(cut + 1).trim().split(' ').filter { it.isNotEmpty() }
        if (f.size < 13) return null

        val ppid = f[1].toIntOrNull() ?: return null
        val u = f[11].toLongOrNull() ?: 0L
        val s = f[12].toLongOrNull() ?: 0L
        return Proc(pid, ppid, u + s)
    }

    private fun scan(): Map<Int, Proc> {
        val m = HashMap<Int, Proc>()
        val names = File("/proc").list() ?: return m
        for (n in names) {
            val pid = n.toIntOrNull() ?: continue
            val p = statOf(pid) ?: continue
            m[pid] = p
        }
        return m
    }

    private fun subtree(root: Int, all: Map<Int, Proc>): List<Int> {
        val kids = HashMap<Int, MutableList<Int>>()
        all.values.forEach { kids.getOrPut(it.ppid) { ArrayList() }.add(it.pid) }
        val out = ArrayList<Int>()
        val q = ArrayDeque<Int>()
        q.addLast(root)
        while (q.isNotEmpty()) {
            val cur = q.removeFirst()
            kids[cur]?.forEach {
                out.add(it)
                q.addLast(it)
            }
        }
        return out
    }

    private fun cmdOf(pid: Int): String = runCatching {
        File("/proc/$pid/cmdline").readText().substringBefore('\u0000').trim()
    }
        .getOrDefault("")

    private const val PSS_TTL = 5_000L

    private const val PSS_SLOW_MS = 400L

    private const val PSS_FAILS = 2

    private const val PSS_BACKOFF = 120_000L

    private var pssAt = 0L
    private var pssMap: Map<Int, Long> = emptyMap()
    private var pssFails = 0
    private var pssRetryAt = 0L

    private fun pssBatch(ctx: Context, pids: List<Int>): Map<Int, Long> {
        if (pids.isEmpty()) return emptyMap()
        val now = System.currentTimeMillis()

        if (now < pssRetryAt) return emptyMap()

        if (pssMap.isNotEmpty() && now - pssAt <= PSS_TTL) return pssMap
        val started = System.currentTimeMillis()

        val got: Map<Int, Long>? = runCatching {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val infos = am.getProcessMemoryInfo(pids.toIntArray())
            val out = HashMap<Int, Long>(pids.size)
            pids.forEachIndexed { i, pid ->
                val kb = infos.getOrNull(i)?.totalPss?.toLong() ?: 0L

                if (kb > 0L) out[pid] = kb
            }
            out as Map<Int, Long>
        }
            .getOrNull()
        val cost = System.currentTimeMillis() - started
        if (got == null || cost > PSS_SLOW_MS) {
            pssFails++
            if (pssFails >= PSS_FAILS) {
                pssRetryAt = now + PSS_BACKOFF
                pssFails = 0
            }
            return emptyMap()
        }
        pssFails = 0
        pssAt = now
        pssMap = got
        return got
    }

    private fun pssOf(batch: Map<Int, Long>, pid: Int): Long = batch[pid] ?: 0L

    private fun pssOf(batch: Map<Int, Long>, pids: Collection<Int>): Long = pids.sumOf {
        batch[it] ?: 0L
    }

    fun sample(ctx: Context): Snap {
        val me = Process.myPid()
        val all = scan()
        val now = System.currentTimeMillis()

        val gap = now - lastAt
        val dt = if (lastAt > 0L && gap <= GAP_MS) gap / 1000.0 else 0.0
        val exec = all.keys.firstOrNull { cmdOf(it).startsWith(ctx.packageName + ":exec") }
        val term = subtree(me, all)
        val execAll = if (exec != null) listOf(exec) + subtree(exec, all) else emptyList<Int>()

        val batch = pssBatch(ctx, (listOf(me) + term + execAll).distinct())

        fun cpuOf(pids: Collection<Int>): Double? {
            if (dt <= 0.0 || pids.isEmpty()) return null
            var d = 0L
            pids.forEach { p ->
                val t = all[p]?.ticks ?: return@forEach
                val old = lastTicks[p] ?: return@forEach
                d += (t - old).coerceAtLeast(0L)
            }
            return d / HZ / dt * 100.0
        }

        val rows =
            listOf(
                Row("软件本体", "界面、Agent 与插件（同进程，分不出插件单项）", cpuOf(listOf(me)), pssOf(batch, me), 1),
                Row(
                    "终端会话",
                    if (term.isEmpty()) "没有开着的会话" else "sh / proot / apt 等子进程",
                    cpuOf(term),
                    pssOf(batch, term),
                    term.size,
                ),
                Row(
                    "执行进程",
                    if (exec == null) "未启动（Shizuku 命令走这里）" else "Shizuku 命令（:exec）",
                    cpuOf(execAll),
                    pssOf(batch, execAll),
                    execAll.size,
                ),
            )
        val every = (listOf(me) + term + execAll).distinct()

        lastAt = now
        lastTicks.clear()
        all.forEach { (k, v) -> lastTicks[k] = v.ticks }
        return Snap(rows, pssOf(batch, every), every.size)
    }
}
