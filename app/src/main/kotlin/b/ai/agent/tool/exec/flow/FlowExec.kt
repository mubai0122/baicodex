/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.exec.flow

import b.ai.App
import b.ai.agent.flow.Flows
import b.ai.core.data.db.Repo
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.aux.FnModel
import b.ai.core.model.chat.Route
import b.ai.core.plugin.skill.Providers
import b.ai.core.task.alarm.Schedules
import b.ai.device.sys.alarm.Alarms
import b.ai.net.api.a2a.A2A as A2aClient
import b.ai.net.api.a2a.A2aNode
import b.ai.net.api.a2a.A2aNodes
import b.ai.net.api.a2a.A2aRes
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.text
import b.ai.net.mcp.Mcp
import java.util.Calendar
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
import b.ai.agent.tool.Tools
import b.ai.agent.tool.exec.Extra

internal fun extra(name: String, a: JSONObject): ToolOutcome {
    val r =
        when (name) {
            Tools.GIT ->
                Extra.git(
                    a.optString("path"),
                    a.optString("action", "status"),
                    a.optString("message"),
                    a.optInt("limit", 20),
                )
            Tools.TODO ->
                Extra.todo(a.optString("action", "list"), a.optString("text"), a.optString("id"))
            Tools.TIME ->
                Extra.time(a.optString("action", "now"), a.optString("value"), a.optString("to"))
            Tools.CRON ->
                Extra.cron(
                    a.optString("action", "list"),
                    a.optString("prompt"),
                    a.optString("at"),
                    a.optBoolean("daily", false),
                    a.optBoolean("auto", true),
                    a.optString("id"),
                )
            else ->
                Extra.diff(
                    a.optString("a"),
                    a.optString("b"),
                    a.optString("file_a"),
                    a.optString("file_b"),
                )
        }
    return ToolOutcome(r.ok, r.text, Route.SANDBOX)
}

internal fun flowSave(args: JSONObject): ToolOutcome {
    val steps = Flows.stepsFrom(args.optJSONArray("steps"))
    if (steps.isEmpty()) return ToolOutcome(false, "flow_save 需要至少一个带 task 的步骤", Route.SANDBOX)
    val daily = args.optBoolean("daily", false)
    val at = parseAt(args.optString("at"), daily)
    val name = args.optString("name").trim().ifBlank { "工作流" }
    val auto = args.optBoolean("auto", true)
    val off = args.optString("id").trim()
    val old = if (off.isNotBlank()) Flows.byId(off) else null
    val f =
        if (old != null) {
            val merged =
                old.copy(
                    name = name,
                    steps = steps,
                    auto = auto,
                    at = if (at > 0L) at else old.at,
                    daily = if (at > 0L) daily else old.daily,
                    on = args.optBoolean("on", true),
                )
            Flows.update(merged)
            merged
        } else {
            Flows.add(name, steps, at, daily, auto)
        }
    if (f.at > 0L) Alarms.scheduleFlow(App.self, f) else Alarms.cancelFlow(App.self, f.id)
    val sb = StringBuilder()
    sb.append("已保存工作流「").append(f.name).append("」（id=").append(f.id).append("），共 ")
    sb.append(f.steps.size).append(" 步")
    if (f.at > 0L) {
        sb.append("，").append(if (f.daily) "每天 " else "").append(Alarms.fmt(f.at))
        sb.append(if (f.auto) " 自动执行" else " 只提醒")
    } else {
        sb.append("，未绑定定时")
    }
    sb.append("。要马上跑就调 flow_run 带上这个 id。")
    return ToolOutcome(true, sb.toString(), Route.SANDBOX)
}

internal fun chatSearch(args: JSONObject): ToolOutcome {
    val q = args.optString("query").trim()
    if (q.isBlank()) return ToolOutcome(false, "chat_search 需要一个关键词", Route.SANDBOX)
    val sid = args.optString("session_id").trim()
    val role = args.optString("role", "all").trim().lowercase()
    val incSum = args.optBoolean("include_compressed", false)

    val atFrom = stampOf(args.optString("at_from"))
    val atTo = stampOf(args.optString("at_to"))
    val hits = Repo.searchMessages(q, args.optInt("limit", 20), sid, role, incSum, atFrom, atTo)
    if (hits.isEmpty()) {
        return ToolOutcome(
            true,
            "没有找到包含「$q」的历史消息" +
                (if (sid.isBlank()) "" else "（会话 $sid）") +
                (if (role == "user") "，且限定为「我说的话」。"
                else if (role == "assistant") "，且限定为「AI 说的话」。" else "。") +
                (if (!incSum) "压缩摘要未计入，需要的话带 include_compressed=true。" else ""),
            Route.SANDBOX,
        )
    }
    val df = Dates.of("MM-dd HH:mm", Locale.getDefault())
    val uCount = hits.count { it.role == "user" }
    val aCount = hits.count { it.role == "assistant" }
    val sCount = hits.count { it.compressed }
    val sb = StringBuilder("找到 ").append(hits.size).append(" 条包含「").append(q).append("」的消息")
    sb.append("（用户 ").append(uCount).append(" / 助手 ").append(aCount)
    if (incSum) sb.append(" / 压缩摘要 ").append(sCount)
    sb.append("）：\n")
    hits.forEach { h ->
        val who =
            if (h.role == "user") "用户"
            else if (h.role == "assistant") "助手（AI）" else if (h.compressed) "压缩摘要" else h.role
        sb.append("\n- [").append(df.format(java.util.Date(h.at))).append("] ")
        sb.append(h.title.ifBlank { "未命名会话" }).append(" · ").append(who)
        sb.append("（id=").append(h.id).append(" session=").append(h.sessionId).append("）\n  ")

        val body = h.content.replace('\n', ' ')
        val i = body.indexOf(q)
        val from = (i - 60).coerceAtLeast(0)
        val to = (i + q.length + 120).coerceAtMost(body.length)
        if (from > 0) sb.append("…")
        sb.append(body.substring(from, to))
        if (to < body.length) sb.append("…")
        sb.append('\n')
    }
    sb.append("\n要看某条前后的完整对话，拿上面的 id 调 chat_context。")
    return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
}

internal fun chatContext(args: JSONObject): ToolOutcome {
    val id = args.optLong("message_id", 0L)
    if (id <= 0L) {
        return ToolOutcome(false, "chat_context 需要 message_id（chat_search 命中里的 id）", Route.SANDBOX)
    }
    val before = args.optInt("before", 6).coerceIn(0, 30)
    val after = args.optInt("after", 6).coerceIn(0, 30)
    val cap = args.optInt("max_chars", 1200).coerceIn(120, 6000)
    val rows = Repo.contextAround(id, before, after)
    if (rows.isEmpty()) {
        return ToolOutcome(
            false,
            "没有找到 id=$id 的消息：可能已被删除，或者 id 写错了。",
            Route.SANDBOX,
        )
    }
    val sid = Repo.sessionOfMessage(id).orEmpty()
    val title = if (sid.isBlank()) "" else Repo.session(sid)?.title.orEmpty()
    val df = Dates.of("MM-dd HH:mm", Locale.getDefault())
    val sb = StringBuilder()
    sb.append("会话「").append(title.ifBlank { "未命名会话" }).append("」（session=").append(sid).append("），")
    sb.append("锚点 id=")
        .append(id)
        .append(" 的前 ")
        .append(before)
        .append(" / 后 ")
        .append(after)
        .append(" 条：\n")
    rows.forEach { r ->
        sb.append("\n").append(if (r.msg.id == id) "▶ " else "  ")
        sb.append('[').append(df.format(java.util.Date(r.at))).append("] ")
        sb.append(roleWord(r.msg)).append("（id=").append(r.msg.id).append("）\n")
        sb.append("    ").append(snippetOf(r.msg, cap)).append('\n')
    }
    sb.append("\n要看更多：拿其中一条的 id 再调 chat_context，或者调大 before / after。")
    return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
}

internal fun roleWord(m: ChatMsg): String =
    when {
        m.role == "user" -> "用户"
        m.role == "assistant" -> "助手（AI）"
        m.role == "summary" -> "压缩摘要"
        m.role == "tool" -> "工具 " + (m.toolName ?: "") + (if (m.isError) "（失败）" else "")
        else -> m.role
    }

internal fun snippetOf(m: ChatMsg, cap: Int): String {
    val body = buildString {
        if (m.content.isNotBlank()) append(m.content)
        if (m.reasoning.isNotBlank()) {
            if (isNotEmpty()) append(' ')
            append("（思考：").append(m.reasoning).append("）")
        }
    }
        .replace('\n', ' ')
        .replace('\r', ' ')
        .trim()
    if (body.isEmpty()) return "（空消息）"
    return if (body.length > cap) body.take(cap) + "…" else body
}

internal fun flowAuto(args: JSONObject): ToolOutcome {
    val goal = args.optString("goal").trim()
    if (goal.isBlank()) return ToolOutcome(false, "flow_auto 需要一个目标", Route.SANDBOX)
    val name = args.optString("name").trim().ifBlank { goal.take(12) }
    var steps = Flows.stepsFrom(args.optJSONArray("steps"))
    val drafted = steps.isEmpty()
    if (drafted) steps = draftSteps(goal)
    if (steps.isEmpty()) {
        return ToolOutcome(false, "没能拆出步骤：把目标写得更具体一点，或者直接给 steps", Route.SANDBOX)
    }

    if (steps.none { it.title.contains("自测") || it.title.contains("验收") }) {
        steps =
            steps +
                b.ai.agent.flow.FlowStep(
                    "自测与验收",
                    "逐项验证前面每一步的产出：能执行的命令就跑一遍并贴结果；不能执行的列出验收点与判断依据。" +
                        "任何一项没通过，说明原因、影响范围与修复建议，不要只说「已完成」。",
                )
    }
    val daily = args.optBoolean("daily", false)
    val at = parseAt(args.optString("at"), daily)
    val f = Flows.add(name, steps.take(Flows.MAX_STEPS), at, daily, true)
    if (f.at > 0L) Alarms.scheduleFlow(App.self, f)

    val sb = StringBuilder()
    sb.append("已创建工作流「").append(f.name).append("」（id=").append(f.id).append("），共 ")
    sb.append(f.steps.size).append(" 步")
    sb.append(if (drafted) "，步骤由模型按目标拆解" else "，步骤用的是你给的清单")
    if (f.at > 0L) sb.append("，定时 ").append(Alarms.fmt(f.at))
    sb.append("。\n\n步骤：\n")
    f.steps.forEachIndexed { i, st -> sb.append(i + 1).append(". ").append(st.title).append("\n") }
    sb.append("\n测试清单（按序验，全过才算完成）：\n")
    f.steps.forEachIndexed { i, st ->
        sb.append("- [ ] ").append(i + 1).append(". ").append(st.title.take(20))
        sb.append("：产出可核对、失败有明确报错\n")
    }
    sb.append("\n要立刻跑就调 flow_run 带上 id=").append(f.id).append("。")
    return ToolOutcome(true, sb.toString(), Route.SANDBOX)
}

internal fun draftSteps(goal: String): List<b.ai.agent.flow.FlowStep> {
    val m = FnModel.conn(FnModel.SUMMARY)
    if (m[0].isNotBlank() && m[3].isNotBlank()) {
        val pay =
            JSONArray()
                .put(
                    JSONObject()
                        .put("role", "system")
                        .put(
                            "content",
                            "你是任务拆解器。把用户的目标拆成 2-6 个可执行步骤，每步一句话，写清做什么与产出物。" +
                                "只输出 JSON 数组，形如 [{\"title\":\"短标题\",\"task\":\"这一步要做什么\"}]，" +
                                "不要解释、不要 Markdown 代码块、不要额外字段。",
                        ),
                )
                .put(JSONObject().put("role", "user").put("content", goal))
        val txt = runCatching {
            LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                .chat(m[3], pay, temperature = 0.3, tools = JSONArray())
                .optString("content")
        }
            .getOrNull()
            .orEmpty()
        val arr = runCatching {
            val s = txt.indexOf('[')
            val e = txt.lastIndexOf(']')
            if (s >= 0 && e > s) JSONArray(txt.substring(s, e + 1)) else JSONArray()
        }
            .getOrNull()
        if (arr != null && arr.length() > 0) {
            val out = ArrayList<b.ai.agent.flow.FlowStep>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val t = o.optString("task").trim().ifBlank { o.optString("title").trim() }
                if (t.isEmpty()) continue
                out.add(
                    b.ai.agent.flow.FlowStep(
                        o.optString("title").trim().ifBlank { "步骤" + (out.size + 1) },
                        t,
                    ),
                )
            }
            if (out.isNotEmpty()) return out.take(Flows.MAX_STEPS)
        }
    }

    return goal
        .split('\n', '；', ';')
        .map {
            it.trim()
                .trim('-', '*', '·', '1', '2', '3', '4', '5', '6', '7', '8', '9', '.', '、', ' ')
        }
        .filter { it.length >= 4 }
        .take(6)
        .mapIndexed { i, t -> b.ai.agent.flow.FlowStep("步骤" + (i + 1), t) }
}

internal fun flowList(): ToolOutcome {
    val list = Flows.list
    if (list.isEmpty()) return ToolOutcome(true, "还没有保存过工作流。可以用 flow_save 建一条。", Route.SANDBOX)
    val sb = StringBuilder("共 ").append(list.size).append(" 条工作流：\n")
    list.forEach { f ->
        sb.append("\n- ").append(f.name).append("（id=").append(f.id).append("）")
        sb.append("，").append(f.steps.size).append(" 步")
        if (f.at > 0L) {
            sb.append("，").append(if (f.daily) "每天 " else "单次 ").append(Alarms.fmt(f.at))
            if (!f.on) sb.append("（已关）")
        } else {
            sb.append("，未绑定定时")
        }
        if (f.lastAt > 0L) {
            sb.append("\n  上次 ").append(Alarms.fmt(f.lastAt)).append(if (f.lastOk) " 成功" else " 失败")
            if (f.lastNote.isNotBlank())
                sb.append("：").append(f.lastNote.replace("\n", " ").take(60))
        }
        sb.append("\n  步骤：").append(f.steps.joinToString(" → ") { it.title.take(10) })
    }
    return ToolOutcome(true, sb.toString(), Route.SANDBOX)
}

internal fun a2a(args: JSONObject): ToolOutcome {
    val act = args.optString("action").lowercase().trim().ifBlank { "nodes" }
    if (act == "nodes") {
        val all = A2aNodes.list
        if (all.isEmpty()) {
            return ToolOutcome(
                true,
                "还没有保存过 A2A 对端。设置 → 扩展 → A2A 里加一条，或者直接在 node 里写 http(s):// 地址。",
                Route.SANDBOX,
            )
        }
        val sb = StringBuilder("共 ").append(all.size).append(" 个对端：\n")
        all.forEach {
            sb.append("- ").append(it.name).append("  ").append(it.url)
            if (it.token.isNotBlank()) sb.append("（带 token）")
            sb.append('\n')
        }
        return ToolOutcome(true, sb.toString().trim(), Route.SANDBOX)
    }
    val node =
        a2aNode(args.optString("node"))
            ?: return ToolOutcome(
                false,
                "找不到对端「" + args.optString("node") + "」。先调 action=nodes 看已保存的，或直接写 http(s):// 地址。",
                Route.SANDBOX,
            )
    val r: A2aRes =
        when (act) {
            "card" -> A2aClient.card(node)
            "send" -> A2aClient.send(node, args.optString("text"))
            "get" -> A2aClient.getTask(node, args.optString("task"))
            "cancel" -> A2aClient.cancelTask(node, args.optString("task"))
            "tasks" -> A2aClient.listTasks(node, args.optString("context"))
            else -> A2aRes(false, "不认识的 action：" + act)
        }
    return ToolOutcome(r.ok, r.text, Route.SANDBOX)
}

internal fun a2aNode(key: String): A2aNode? {
    val k = key.trim()
    if (k.isEmpty()) return null
    A2aNodes.find(k)?.let {
        return it
    }
    if (!k.startsWith("http://") && !k.startsWith("https://")) return null
    return A2aNode(id = "", name = k, url = A2aNodes.norm(k))
}

internal fun parseAt(raw: String, daily: Boolean): Long {
    val s = raw.trim()
    if (s.isEmpty()) return 0L
    val now = System.currentTimeMillis()
    var at = 0L
    for (pat in listOf("yyyy-MM-dd HH:mm", "yyyy/MM/dd HH:mm", "HH:mm")) {
        val f = Dates.of(pat, Locale.CHINA)
        f.isLenient = false
        val d = runCatching { f.parse(s) }.getOrNull() ?: continue
        at = d.time
        if (pat == "HH:mm") {
            val src = Calendar.getInstance().apply { time = d }
            val c = Calendar.getInstance()
            c.set(Calendar.HOUR_OF_DAY, src.get(Calendar.HOUR_OF_DAY))
            c.set(Calendar.MINUTE, src.get(Calendar.MINUTE))
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            at = c.timeInMillis
        }
        break
    }
    if (at <= 0L) return 0L
    if (at > now) return at
    return if (daily) Schedules.rollForward(at, true, now) else 0L
}

internal fun stampOf(raw: String): Long {
    val s = raw.trim()
    if (s.isEmpty()) return 0L
    if (s.all { it.isDigit() }) {
        val n = s.toLongOrNull() ?: return 0L
        return if (s.length <= 10) n * 1000 else n
    }
    for (pat in listOf("yyyy-MM-dd HH:mm", "yyyy-MM-dd", "yyyy/MM/dd HH:mm", "yyyy/MM/dd")) {
        val f = Dates.of(pat, Locale.CHINA)
        f.isLenient = false
        val d = runCatching { f.parse(s) }.getOrNull() ?: continue
        return d.time
    }
    return 0L
}

internal fun mcpCall(full: String, args: JSONObject): ToolOutcome {
    if (!full.startsWith(Tools.MCP)) return ToolOutcome(false, "未知工具: $full", Route.SANDBOX)
    val t =
        Mcp.findTool(full)
            ?: return ToolOutcome(
                false,
                "MCP 能力 $full 不在本地缓存里：请到 设置 → 扩展 → MCP 服务 里点一次「刷新能力」。",
                Route.SANDBOX,
            )
    val s = Mcp.serverOf(t) ?: return ToolOutcome(false, "MCP 服务已被删除：$full", Route.SANDBOX)
    if (!s.on) return ToolOutcome(false, "MCP 服务「${s.name}」已停用，本次调用没有发出去。", Route.SANDBOX)
    val text = Mcp.callTool(s, t.name, args)
    val err = Mcp.lastError
    if (err.isNotEmpty()) return ToolOutcome(false, "MCP 调用失败：$err", Route.SANDBOX)
    if (text.isBlank()) return ToolOutcome(false, "MCP 服务「${s.name}」没有返回内容", Route.SANDBOX)
    return ToolOutcome(true, text, Route.SANDBOX)
}
