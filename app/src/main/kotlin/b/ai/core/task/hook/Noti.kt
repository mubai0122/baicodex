/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.task.hook
import b.ai.agent.run.PromptI18n
import b.ai.core.data.io.Layout
import b.ai.net.api.llm.text

import android.content.Context
import android.content.Intent
import android.provider.Settings
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 通知收录：按天落盘，留应用名 + 标题 + 正文（正文有上限），最多留 3 天 */
object Noti {
    data class Row(val at: Long, val app: String, val title: String, val body: String = "")

    /** 注入时的字符上限：条数不限时靠它兜底，防止一次请求被刷爆 */
    private const val CAP_CHARS = 8000

    /** 单条标题 / 正文的长度上限：正文留够看要点，又不会把一条长群聊通知全塞进来 */
    private const val TITLE_CAP = 60
    private const val BODY_CAP = 800

    private fun dir(c: Context): File = Layout.dir(c, Layout.USER + "/noti").apply { mkdirs() }

    private fun day(ms: Long = System.currentTimeMillis()): String =
        SimpleDateFormat("yyyyMMdd", Locale.US).format(Date(ms))

    private fun file(c: Context, d: String = day()): File = File(dir(c), "n-$d.log")

    /** 通知使用权是否已给：系统把已启用的监听器包名记在 Secure 表里 */
    fun allow(c: Context): Boolean = runCatching {
        Settings.Secure.getString(c.contentResolver, "enabled_notification_listeners")
            ?.contains(c.packageName) == true
    }.getOrDefault(false)

    fun openPerm(c: Context) {
        runCatching {
            c.startActivity(
                Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            )
        }.onFailure {
            runCatching {
                c.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            }
        }
    } //去通知使用权页

    /** 进程内已记过的「应用|标题|发布时间」：通知使用权重连时系统会把通知栏里的存量通知回放一遍，靠它挡重复 */
    private val seen = HashSet<String>()

    /** 这个时间戳算不算今天：回放的存量通知 postTime 往往是前几天的，不能算今天收到 */
    fun isToday(at: Long): Boolean = day(at) == day()

    /** 记一条：自己发的、常驻的、标题正文都空的都不收；at 用通知本身的发布时间，不用记账时刻 */
    fun add(
        c: Context,
        pkg: String,
        app: String,
        title: String,
        body: String = "",
        ongoing: Boolean,
        at: Long = System.currentTimeMillis(),
    ) {
        if (ongoing) return
        if (pkg == c.packageName) return
        if (!isToday(at)) return
        val t = title.trim().take(TITLE_CAP)
        val b = body.trim().take(BODY_CAP)
        if (t.isEmpty() && b.isEmpty()) return
        if (!seen.add(app + "|" + t + "|" + b + "|" + at)) return
        if (seen.size > 2000) seen.clear()
        val row = JSONObject().put("t", at).put("a", app).put("s", t).put("b", b)
        runCatching { file(c).appendText(row.toString() + "\n") }
        clean(c)
    } //落一条

    /** 只留今天和前两天，别把私有目录撑大 */
    private fun clean(c: Context) {
        val now = System.currentTimeMillis()
        val keep = listOf(day(now), day(now - 86_400_000L), day(now - 172_800_000L))
            .map { "n-$it.log" }
            .toSet()
        runCatching { dir(c).listFiles()?.forEach { f -> if (f.name !in keep) f.delete() } }
    } //清理老文件

    /** 今日通知，按时间正序；limit <= 0 表示不限 */
    fun today(c: Context, limit: Int): List<Row> {
        val f = file(c)
        if (!f.isFile) return emptyList()
        val all = runCatching {
            f.readLines().mapNotNull { line ->
                if (line.isBlank()) return@mapNotNull null
                val o = runCatching { JSONObject(line) }.getOrNull() ?: return@mapNotNull null
                //老存档没有 "b"，默认空串
                Row(o.optLong("t"), o.optString("a"), o.optString("s"), o.optString("b"))
            }
        }.getOrDefault(emptyList())
        return if (limit > 0) all.takeLast(limit) else all
    } //今日通知

    fun count(c: Context): Int = runCatching {
        file(c).takeIf { it.isFile }?.readLines()?.count { it.isNotBlank() } ?: 0
    }.getOrDefault(0)

    /** 正文压成单行：换行、连续空白都折成一个空格，注入时不会把提示词撑成多行 */
    private fun oneLine(s: String): String =
        s.replace(Regex("\\s+"), " ").trim()

    /** 拼成给模型看的一行：条数 + 若干条「应用·标题：正文」，超字符上限就截断并标注 */
    fun brief(c: Context, limit: Int): String {
        if (!allow(c)) return PromptI18n.pick("noti.noauth", "通知 未授权（缺通知使用权）")
        val n = count(c)
        if (n <= 0) return PromptI18n.pick("noti.none", "通知 今天还没有收到（或监听刚开启）")
        val rows = today(c, limit)
        if (rows.isEmpty()) {
            return PromptI18n.render(
                PromptI18n.pick("noti.count", "通知 今日 {n} 条"),
                mapOf("n" to n.toString())
            )
        }
        val head = PromptI18n.render(
            PromptI18n.pick("noti.head", "通知 今日 {n} 条"),
            mapOf("n" to n.toString())
        )
        val sb = StringBuilder(head)
        sb.append(
            if (limit > 0) {
                PromptI18n.render(PromptI18n.pick("noti.recent", "，最近 {n} 条："), mapOf("n" to rows.size.toString()))
            } else {
                PromptI18n.pick("noti.all", "，全部：")
            }
        )
        var cut = false
        var used = 0
        val picked = ArrayList<String>()
        for (r in rows.asReversed()) {
            val head = r.app + "·" + r.title
            val b = oneLine(r.body)
            val one = if (b.isEmpty()) head else head + PromptI18n.pick("sep.colon", "：") + b
            if (used + one.length > CAP_CHARS) {
                cut = true
                break
            }
            used += one.length + 1
            picked.add(one)
        }
        sb.append(picked.joinToString(PromptI18n.pick("sep.pipe", "｜")))
        if (cut) sb.append(PromptI18n.pick("noti.omitted", "（更早的已省略）"))
        return sb.toString()
    } //拼注入口径
} //通知收录