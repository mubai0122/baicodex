/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24 02:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.run.turn

import b.ai.core.cfg.app.Cfg
import b.ai.core.data.db.Repo
import b.ai.core.data.db.stat.Sums
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.aux.Sum
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import b.ai.agent.run.prompt.PromptI18n
import b.ai.agent.run.prompt.PromptStore

object SessionOps {
    private const val RENDER_MAX = 12_000

    private const val MEM_PER_SESSION = 6_000

    private const val MEM_BATCH = 18_000

    private const val MEM_BATCH_MAX = 12

    data class Org(
        val sessionId: String,
        val title: String,
        val lines: List<String>,
        val batches: Int,
    )

    suspend fun compact(sid: String): String =
        withContext(Dispatchers.IO) {
            val list = runCatching { Repo.messages(sid) }.getOrDefault(emptyList())
            if (list.isEmpty()) return@withContext "这个会话还没有内容"
            val bound = markerOf(list.lastOrNull { it.role == "summary" }?.content)
            val fresh = list.filter { it.role != "summary" && it.id > bound }
            if (fresh.size <= 2) return@withContext "只有 ${fresh.size} 条未压缩消息，不用压"
            var cut = fresh.size - Cfg.ctxKeep.coerceAtLeast(2)
            if (cut <= 0) return@withContext "未压缩消息不够（保留最近 ${Cfg.ctxKeep} 条）"
            while (cut < fresh.size && fresh[cut].role == "tool") cut++
            if (cut >= fresh.size) return@withContext "可压缩段全是工具回包，跳过"
            val old = fresh.subList(0, cut)
            val prev = list.lastOrNull { it.role == "summary" }?.let { strip(it.content) }
            val render = render(old, prev)
            if (render.isBlank()) return@withContext "渲染不出可压缩的历史"
            val stat = stat(old)
            val input = if (stat.isBlank()) render else render + "\n\n" + stat
            val text = Sum.run(tpl(), input) ?: return@withContext "总结模型没返回内容，先检查「总结模型」配置"
            val marker = "[[upto:" + old.last().id + "]]"
            val saved = Sums.put(sid, marker, text)
            Repo.append(sid, ChatMsg(role = "summary", content = saved))
            "已压缩 ${old.size} 条消息（覆盖到第 ${old.last().id} 条）"
        }

    suspend fun organizeMemory(): Pair<Org?, String> =
        withContext(Dispatchers.IO) {
            val all = runCatching { Repo.sessions() }.getOrDefault(emptyList())
            if (all.isEmpty()) return@withContext null to "还没有任何会话"
            val parts = ArrayList<String>()
            all.forEach { s ->
                val msgs = runCatching { Repo.messages(s.id) }.getOrDefault(emptyList())
                if (msgs.isEmpty()) return@forEach
                val sb = StringBuilder("## ").append(s.title.ifBlank { "未命名会话" }).append('\n')
                msgs.forEach { m ->
                    when (m.role) {
                        "summary" -> sb.append("【已压缩摘要】").append(strip(m.content)).append('\n')
                        "user" -> sb.append("用户: ").append(oneLine(m.content, 240)).append('\n')
                        "assistant" ->
                            if (m.content.isNotBlank()) {
                                sb.append("助手: ").append(oneLine(m.content, 240)).append('\n')
                            }
                        else -> Unit
                    }
                }
                parts.add(sb.toString().take(MEM_PER_SESSION))
            }
            if (parts.isEmpty()) return@withContext null to "所有会话都是空的，没有可整理的记忆"
            val batches = ArrayList<String>()
            val cur = StringBuilder()
            parts.forEach { p ->
                if (cur.isNotEmpty() && cur.length + p.length > MEM_BATCH) {
                    batches.add(cur.toString())
                    cur.setLength(0)
                }
                cur.append(p).append('\n')
            }
            if (cur.isNotEmpty()) batches.add(cur.toString())
            val use = batches.take(MEM_BATCH_MAX)
            val out = StringBuilder()
            var ok = 0
            use.forEach { b ->
                val r = Sum.run(MEM_PROMPT, b)
                if (!r.isNullOrBlank()) {
                    out.append(r.trim()).append('\n')
                    ok++
                }
            }
            if (out.isBlank()) return@withContext null to "整理失败：总结模型没有返回内容"
            val title = "记忆整理 " + Dates.of("MM-dd HH:mm", Locale.getDefault()).format(Date())
            val row = Repo.newSession(title, "默认")
            Repo.append(
                row.id,
                ChatMsg(
                    role = "assistant",
                    content =
                        "扫描全部会话后整理出的长期记忆（共 ${use.size} 批，成功 $ok 批）：\n\n" + out.toString().trim(),
                ),
            )
            val lines =
                out.lineSequence()
                    .map { it.trim() }
                    .filter { it.startsWith("- ") || it.startsWith("* ") || it.startsWith("• ") }
                    .map { it.drop(2).trim() }
                    .filter { it.length >= 4 }
                    .distinct()
                    .take(200)
                    .toList()
            Org(row.id, title, lines, use.size) to
                "已整理 ${use.size} 批会话，新增 ${lines.size} 条候选记忆，结果在新会话「$title」"
        }

    private fun markerOf(content: String?): Long {
        if (content.isNullOrBlank()) return 0L
        return Regex("""\[\[upto:(\d+)]]""").find(content)?.groupValues?.get(1)?.toLongOrNull()
            ?: 0L
    }

    private fun strip(text: String): String = text.replace(Regex("""\[\[upto:\d+]]"""), "").trim()

    private fun oneLine(text: String, cap: Int): String =
        text.replace("\n", " ").trim().let { if (it.length > cap) it.take(cap) + "…" else it }

    private fun render(list: List<ChatMsg>, prev: String?): String {
        val head = if (prev.isNullOrBlank()) "" else "此前摘要：$prev\n"
        for (cap in intArrayOf(600, 300, 120)) {
            val s = head + list.joinToString("\n") { oneLine(it.content, cap) }
            if (s.length <= RENDER_MAX) return s
        }
        return (head + list.joinToString("\n") { oneLine(it.content, 120) }).take(RENDER_MAX)
    }

    private fun stat(list: List<ChatMsg>): String {
        val calls = list.sumOf { it.toolCalls.size }
        if (calls <= 0) return ""
        val turns = list.count { it.toolCalls.isNotEmpty() }
        val cnt = LinkedHashMap<String, Int>()
        list.forEach { m -> m.toolCalls.forEach { c -> cnt[c.name] = (cnt[c.name] ?: 0) + 1 } }
        val top =
            cnt.entries
                .sortedByDescending { it.value }
                .take(6)
                .joinToString(PromptI18n.pick("sep.comma")) {
                    PromptI18n.render(
                        PromptI18n.pick("sum.top"),
                        mapOf("name" to it.key, "n" to it.value.toString()),
                    )
                }
        return PromptI18n.render(
            PromptI18n.pick("sum.stat"),
            mapOf(
                "turns" to turns.toString(),
                "calls" to calls.toString(),
                "top" to top,
                "skill" to "",
            ),
        )
    }

    private fun tpl(): String {
        val w = Cfg.summaryWords
        val extra = Cfg.summaryPrompt.trim()
        val base =
            if (extra.isEmpty()) PromptStore.summaryTpl
            else
                PromptStore.summaryTpl +
                    PromptI18n.render(PromptI18n.pick("sum.userwrap"), mapOf("extra" to extra))
        val limit =
            if (w > 0) {
                PromptI18n.render(PromptI18n.pick("sum.limit.words"), mapOf("w" to w.toString()))
            } else {
                PromptI18n.pick("sum.limit.free")
            }
        return base
            .replace("{level}", b.ai.core.model.chat.aux.Sum.levelName(Cfg.summaryLevel))
            .replace("{words}", w.coerceAtLeast(0).toString())
            .replace("{limit}", limit)
            .replace("{keep}", Cfg.ctxKeep.toString())
            .replace("{budget}", Cfg.ctxTokenBudget.toString())
    }

    private val MEM_PROMPT: String
        get() = PromptStore.memScan
}
