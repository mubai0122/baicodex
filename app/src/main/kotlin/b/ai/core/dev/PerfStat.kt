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

/**
 * 进程级性能采样：软件本体 / 终端会话 / 执行进程各算一份 CPU 与 PSS。
 * 插件（技能包、dex）跟界面跑在同一个进程里，进程级读不到分项，只能在文案里说明。
 * /proc/<pid> 读不到就说明不是本应用 uid 的进程，正好当过滤条件用。
 */
object PerfStat {
    /** 一行分项：cpu 为 null 表示第一次采样还没基线，内存单位 KB */
    data class Row(val name: String, val note: String, val cpu: Double?, val pssKb: Long, val procs: Int)
    data class Snap(val rows: List<Row>, val pssKb: Long, val procs: Int)
    /** 曲线上的一个点：采样时刻（毫秒）+ 三行合计 CPU 百分比 */
    data class Point(val at: Long, val cpu: Float)
    /** 曲线保留多久与几个点：1.5 秒一个点，40 个点正好一分钟 */
    const val HIST_SPAN = 60_000L
    const val HIST_MAX = 40
    /** 基线超过这么久就算断了：切页、锁屏回来第一个点不能拿几十分钟的 ticks 差去除 */
    private const val GAP_MS = 5_000L
    /** 曲线历史落盘的位置：数据在盘上，进页面只读历史，不是进页面才开始一秒一秒攒 */
    private fun histFile(): File = File(Paths.ensure(), "perf_cpu.txt")

    /** 读历史：丢掉一分钟以前的点，文件坏了就当空的 */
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
    } //读历史

    /** 记一个点：内存里留最近 40 个，再整份覆写回盘（40 行不到 1KB，一次采样写一次不成负担） */
    fun record(cpu: Float) {
        val now = System.currentTimeMillis()
        val list = history().filter { now - it.at <= HIST_SPAN }.toMutableList()
        list.add(Point(now, cpu))
        val keep = list.takeLast(HIST_MAX)
        runCatching {
            histFile().writeText(keep.joinToString("\n") { "${it.at},${it.cpu}" })
        }
    } //记一个点

    /** clk_tck：Android 上固定 100，直接除就是秒 */
    private const val HZ = 100.0

    private var lastAt = 0L
    private val lastTicks = HashMap<Int, Long>()

    private class Proc(val pid: Int, val ppid: Int, val ticks: Long)

    /** /proc/<pid>/stat：comm 里可能带空格和括号，所以从最后一个 ) 往后切 */
    private fun statOf(pid: Int): Proc? {
        val raw = runCatching { File("/proc/$pid/stat").readText() }.getOrNull() ?: return null
        val cut = raw.lastIndexOf(')')
        if (cut < 0) return null
        val f = raw.substring(cut + 1).trim().split(' ').filter { it.isNotEmpty() }
        if (f.size < 13) return null
        //comm 之后：0=state 1=ppid … 11=utime 12=stime
        val ppid = f[1].toIntOrNull() ?: return null
        val u = f[11].toLongOrNull() ?: 0L
        val s = f[12].toLongOrNull() ?: 0L
        return Proc(pid, ppid, u + s)
    } //单进程 CPU 累计 ticks

    private fun scan(): Map<Int, Proc> {
        val m = HashMap<Int, Proc>()
        val names = File("/proc").list() ?: return m
        for (n in names) {
            val pid = n.toIntOrNull() ?: continue
            val p = statOf(pid) ?: continue
            m[pid] = p
        }
        return m
    } //一次全量快照

    /** 某进程的全部后代（不含自己）：终端会话的 sh / proot / apt 都在这里 */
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
    } //后代链表

    private fun cmdOf(pid: Int): String = runCatching {
        File("/proc/$pid/cmdline").readText().substringBefore('\u0000').trim()
    }.getOrDefault("") //进程名

    /** PSS 缓存有效期：同一次采样里四行共用一份，避免重复读 smaps */
    private const val PSS_TTL = 5_000L

    /** 单次 PSS 采样超过这个耗时就算异常，开始计数 */
    private const val PSS_SLOW_MS = 400L

    /** 连续异常达到这个次数就熔断，这段时间不再碰 smaps */
    private const val PSS_FAILS = 2

    /** 熔断后多久放行一次重试 */
    private const val PSS_BACKOFF = 120_000L

    private var pssAt = 0L
    private var pssMap: Map<Int, Long> = emptyMap()
    private var pssFails = 0
    private var pssRetryAt = 0L

    /**
     * pid 到 PSS 的一批映射。
     *
     * ActivityManager.getProcessMemoryInfo 在系统侧就是读 /proc/<pid>/smaps_rollup，每次调用
     * 都要逐页统计。四行分项若各调一次，1.5 秒一个采样点就是每秒近三次 smaps 读取；这里合并
     * 成一次批量调用并缓存 [PSS_TTL]，读取量降一个数量级。
     *
     * 连续 [PSS_FAILS] 次调用异常（抛错或耗时超过 [PSS_SLOW_MS]）就熔断 [PSS_BACKOFF]，这段
     * 时间 PSS 显示为 0，而不是反复去撞同一条内核路径；CPU 采样完全不受影响。
     */
    private fun pssBatch(ctx: Context, pids: List<Int>): Map<Int, Long> {
        if (pids.isEmpty()) return emptyMap()
        val now = System.currentTimeMillis()
        // 熔断期内直接放弃，不触发任何系统调用
        if (now < pssRetryAt) return emptyMap()
        // 缓存期内复用上一次结果，同一个采样点内的四行共用一份
        if (pssMap.isNotEmpty() && now - pssAt <= PSS_TTL) return pssMap
        val started = System.currentTimeMillis()
        // 返回数组与入参顺序一一对应，所以按下标把结果映射回 pid
        val got: Map<Int, Long>? = runCatching {
            val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
            val infos = am.getProcessMemoryInfo(pids.toIntArray())
            val out = HashMap<Int, Long>(pids.size)
            pids.forEachIndexed { i, pid ->
                val kb = infos.getOrNull(i)?.totalPss?.toLong() ?: 0L
                // 非本 uid 的进程拿不到 PSS，丢掉，别把它当 0 混进合计
                if (kb > 0L) out[pid] = kb
            }
            out as Map<Int, Long>
        }.getOrNull()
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
    } //批量 PSS

    /** 单个 pid 的 PSS，从批量结果里取 */
    private fun pssOf(batch: Map<Int, Long>, pid: Int): Long = batch[pid] ?: 0L

    /** 一组 pid 的 PSS 合计 */
    private fun pssOf(batch: Map<Int, Long>, pids: Collection<Int>): Long =
        pids.sumOf { batch[it] ?: 0L }

    fun sample(ctx: Context): Snap {
        val me = Process.myPid()
        val all = scan()
        val now = System.currentTimeMillis()
        //两次采样隔太久（切页、锁屏、后台）就当没有基线，否则拿几十分钟的 ticks 差平均出来是一串假低值
        val gap = now - lastAt
        val dt = if (lastAt > 0L && gap <= GAP_MS) gap / 1000.0 else 0.0
        val exec = all.keys.firstOrNull { cmdOf(it).startsWith(ctx.packageName + ":exec") }
        val term = subtree(me, all)
        val execAll = if (exec != null) listOf(exec) + subtree(exec, all) else emptyList<Int>()
        // 一次批量取齐所有 PSS：四行分项与合计共用这份结果，避免重复读 smaps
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
        } //两次采样的 ticks 差折成单核百分比

        val rows = listOf(
            Row("软件本体", "界面、Agent 与插件（同进程，分不出插件单项）", cpuOf(listOf(me)), pssOf(batch, me), 1),
            Row("终端会话", if (term.isEmpty()) "没有开着的会话" else "sh / proot / apt 等子进程", cpuOf(term), pssOf(batch, term), term.size),
            Row("执行进程", if (exec == null) "未启动（Shizuku 命令走这里）" else "Shizuku 命令（:exec）", cpuOf(execAll), pssOf(batch, execAll), execAll.size)
        )
        val every = (listOf(me) + term + execAll).distinct()

        lastAt = now
        lastTicks.clear()
        all.forEach { (k, v) -> lastTicks[k] = v.ticks }
        return Snap(rows, pssOf(batch, every), every.size)
    } //一次采样
} //性能采样