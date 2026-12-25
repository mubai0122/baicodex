/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.peak

import b.ai.core.cfg.io.Paths
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.util.Calendar
import org.json.JSONObject

object PeakHours {

    private const val AM_FROM = 9 * 60
    private const val AM_TO = 12 * 60

    private const val PM_FROM = 14 * 60
    private const val PM_TO = 18 * 60

    private const val API = "https://timor.tech/api/holiday/year/%d"

    @Volatile private var loadedYear = -1

    @Volatile private var holidays: Set<String> = emptySet()
    @Volatile private var workdays: Set<String> = emptySet()
    @Volatile private var refreshing = false

    private fun file(): File = File(Paths.dir("pet"), "holidays.json")

    fun peak(now: Long = System.currentTimeMillis()): Boolean {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        if (!workday(c)) return false
        val mins = c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
        return mins in AM_FROM until AM_TO || mins in PM_FROM until PM_TO
    }

    fun offPeak(now: Long = System.currentTimeMillis()): Boolean = !peak(now)

    fun workday(now: Long = System.currentTimeMillis()): Boolean {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        return workday(c)
    }

    private fun workday(c: Calendar): Boolean {
        val key = key(c)
        ensure(c.get(Calendar.YEAR))
        if (holidays.contains(key)) return false
        if (workdays.contains(key)) return true
        val dow = c.get(Calendar.DAY_OF_WEEK)
        return dow != Calendar.SATURDAY && dow != Calendar.SUNDAY
    }

    fun dayKind(now: Long = System.currentTimeMillis()): String {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        val key = key(c)
        ensure(c.get(Calendar.YEAR))
        if (holidays.contains(key)) return "法定节假日"
        if (workdays.contains(key)) return "调休补班"
        val dow = c.get(Calendar.DAY_OF_WEEK)
        if (dow == Calendar.SATURDAY) return "周六"
        if (dow == Calendar.SUNDAY) return "周日"
        return "工作日"
    }

    fun describe(now: Long = System.currentTimeMillis()): String {
        val c = Calendar.getInstance()
        c.timeInMillis = now
        ensure(c.get(Calendar.YEAR))
        val sb = StringBuilder()
        sb.append(
            String.format(
                "现在：%04d-%02d-%02d %02d:%02d %s\n",
                c.get(Calendar.YEAR),
                c.get(Calendar.MONTH) + 1,
                c.get(Calendar.DAY_OF_MONTH),
                c.get(Calendar.HOUR_OF_DAY),
                c.get(Calendar.MINUTE),
                dayKind(now),
            ),
        )
        sb.append("判定：${if (peak(now)) "高峰" else "错峰"}\n")
        sb.append("高峰口径：工作日 09:00–12:00、14:00–18:00（含调休补班日，排除法定节假日）\n")
        sb.append("节假日表：${holidays.size} 条，补班表：${workdays.size} 条，年份=$loadedYear\n")
        sb.append(
            "数据文件：${file().absolutePath}（${if (file().isFile) "已存在" else "未生成，当前按周一至周五兜底"}）\n",
        )
        return sb.toString()
    }

    fun refresh(year: Int): String = runCatching {
        fetchInto(year)
    }
        .fold(
            onSuccess = { "已更新 $year 年节假日表：${holidays.size} 个假日 / ${workdays.size} 个补班日" },
            onFailure = { "更新失败：${it.message ?: it.javaClass.simpleName}（继续按周一至周五兜底）" },
        )

    private fun ensure(year: Int) {
        if (loadedYear == year) return
        load(year)
        if (loadedYear == year) return
        autoRefresh(year)
    }

    private fun autoRefresh(year: Int) {
        if (refreshing) return
        refreshing = true
        Thread {
            runCatching { fetchInto(year) }
            refreshing = false
        }
            .apply { isDaemon = true }
            .start()
    }

    private fun load(year: Int) {
        val f = file()
        if (!f.isFile) return
        runCatching {
            val o = JSONObject(f.readText())
            if (o.optInt("year", -1) != year) return
            holidays = arr(o.optJSONArray("holidays"))
            workdays = arr(o.optJSONArray("workdays"))
            loadedYear = year
        }
    }

    private fun arr(a: org.json.JSONArray?): Set<String> {
        if (a == null) return emptySet()
        val set = HashSet<String>(a.length())
        for (i in 0 until a.length()) set.add(a.optString(i))
        return set
    }

    private fun fetchInto(year: Int) {
        val conn = URL(API.format(year)).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        conn.setRequestProperty("Accept", "application/json")
        try {
            if (conn.responseCode != 200) throw IllegalStateException("HTTP ${conn.responseCode}")
            val body = conn.inputStream.bufferedReader(Charsets.UTF_8).use { it.readText() }
            val root = JSONObject(body)
            if (root.optInt("code", -1) != 0)
                throw IllegalStateException("接口返回 code=${root.optInt("code")}")
            val hs = HashSet<String>()
            val ws = HashSet<String>()
            val obj = root.optJSONObject("holiday") ?: JSONObject()
            val keys = obj.keys()
            while (keys.hasNext()) {
                val item = obj.optJSONObject(keys.next()) ?: continue
                val date = item.optString("date")
                if (date.length != 10 || !date.startsWith("$year-")) continue
                if (item.optBoolean("holiday")) hs.add(date) else ws.add(date)
            }

            val out =
                JSONObject()
                    .put("year", year)
                    .put("at", System.currentTimeMillis())
                    .put("holidays", org.json.JSONArray(hs.toList().sorted()))
                    .put("workdays", org.json.JSONArray(ws.toList().sorted()))
            file().writeText(out.toString())
            holidays = hs
            workdays = ws
            loadedYear = year
        } finally {
            conn.disconnect()
        }
    }

    private fun key(c: Calendar): String =
        String.format(
            "%04d-%02d-%02d",
            c.get(Calendar.YEAR),
            c.get(Calendar.MONTH) + 1,
            c.get(Calendar.DAY_OF_MONTH),
        )
}
