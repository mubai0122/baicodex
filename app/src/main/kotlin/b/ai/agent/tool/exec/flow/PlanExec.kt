/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Execution layer of the four plan tools.
 *
 * The tools share one store, so every reply prints ids the next call can consume directly:
 * a first level id such as P1 addresses the whole plan, a detail id such as P1-2 addresses a
 * single secondary entry. Closing hides a plan from the chat rail without dropping its data.
 */
package b.ai.agent.tool.exec.flow
import b.ai.agent.plan.Plan
import b.ai.agent.plan.PlanStatus
import b.ai.agent.plan.Plans
import b.ai.core.model.chat.Route
import org.json.JSONArray
import org.json.JSONObject
import b.ai.agent.tool.ToolOutcome
// Text block describing one plan with both levels, ids included so the model can address them
internal fun planText(p: Plan): String {
    val sb = StringBuilder()
    sb.append(p.id)
        .append("  ")
        .append(p.title)
        .append("  [")
        .append(PlanStatus.name(p.status))
        .append(" ")
        .append(p.doneCount)
        .append("/")
        .append(p.total)
        .append("]")
    if (p.closed) sb.append("  已关闭")
    if (p.steps.isEmpty()) {
        sb.append("\n  （还没有二级条目）")
        return sb.toString()
    }
    p.steps.forEach { s ->
        sb.append("\n  ")
            .append(s.id)
            .append("  [")
            .append(PlanStatus.name(s.status))
            .append("]  ")
            .append(s.title)
    }
    return sb.toString()
}
// Read the secondary entry list from a create call, accepting arrays of strings or objects
internal fun planStepsFrom(args: JSONObject): List<String> {
    val out = ArrayList<String>()
    val arr = args.optJSONArray("steps")
    if (arr != null) {
        for (i in 0 until arr.length()) {
            val s = arr.optString(i).trim()
            if (s.isNotEmpty()) out += s
            else arr.optJSONObject(i)?.optString("title")?.trim()?.takeIf { it.isNotEmpty() }?.let {
                out += it
            }
        }
    }
    // A single secondary entry may also arrive as a plain title field
    val one = args.optString("step").trim()
    if (one.isNotEmpty()) out += one
    return out.distinct()
}
internal fun planCreate(args: JSONObject): ToolOutcome {
    val title = args.optString("title").trim()
    if (title.isEmpty()) {
        return ToolOutcome(false, "plan_create 需要 title：一级 plan 的名字写一句话", Route.SANDBOX)
    }
    val steps = planStepsFrom(args)
    if (steps.isEmpty()) {
        return ToolOutcome(
            false,
            "plan_create 需要 steps：至少一条二级 plan，每条写一句要做什么",
            Route.SANDBOX,
        )
    }
    val p = Plans.create(title, steps)
    // A fresh plan always reopens the rail of the chat that asked for it
    Plans.show(p.sessionId)
    val detail = p.steps.joinToString("、") { it.id }
    return ToolOutcome(
        true,
        "已创建 ${p.id} ${p.title}，二级条目 " + p.steps.size + " 条，详细 ID：$detail\n" + planText(p) +
            "\n左侧 Plan 侧栏已显示。",
        Route.SANDBOX,
    )
}
internal fun planFind(args: JSONObject): ToolOutcome {
    val kw = args.optString("keyword").ifBlank { args.optString("query") }.trim()
    val hit = Plans.find(kw)
    val wantJson = args.optBoolean("json", false)
    if (wantJson) {
        val arr = JSONArray()
        hit.forEach { p ->
            val steps = JSONArray()
            p.steps.forEach { s ->
                steps.put(
                    JSONObject()
                        .put("id", s.id)
                        .put("title", s.title)
                        .put("status", s.status),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("title", p.title)
                    .put("status", p.status)
                    .put("closed", p.closed)
                    .put("steps", steps),
            )
        }
        return ToolOutcome(true, arr.toString(), Route.SANDBOX)
    }
    if (hit.isEmpty()) {
        return ToolOutcome(
            true,
            if (kw.isEmpty()) "还没有任何 plan。要新建就调 plan_create。" else "没有匹配「$kw」的 plan。",
            Route.SANDBOX,
        )
    }
    val head =
        if (kw.isEmpty()) "共 ${hit.size} 个 plan：" else "匹配「$kw」的 plan 有 ${hit.size} 个："
    val body = hit.joinToString("\n") { planText(it) }
    return ToolOutcome(true, head + "\n" + body, Route.SANDBOX)
}
internal fun planStatus(args: JSONObject): ToolOutcome {
    val id = args.optString("id").trim()
    val status = PlanStatus.parse(args.optString("status"))
    if (id.isEmpty()) {
        return ToolOutcome(false, "plan_status 需要 id：一级 id（如 P1）或二级 id（如 P1-2）", Route.SANDBOX)
    }
    if (status.isEmpty()) {
        return ToolOutcome(false, "plan_status 需要 status：待完成 / 进行中 / 已完成", Route.SANDBOX)
    }
    val n = Plans.setStatus(id, status)
    if (n < 0) return ToolOutcome(false, "找不到 id=$id 的 plan 或二级条目，先用 plan_find 查", Route.SANDBOX)
    if (n == 0) return ToolOutcome(false, "$id 还没有二级条目，先加条目再改状态", Route.SANDBOX)
    val owner = if (Plans.byIdIn(id) != null) id else id.substringBeforeLast('-')
    val p = Plans.byIdIn(owner)
    val head = "已把 $id 标为 ${PlanStatus.name(status)}" + if (n > 1) "（$n 条二级一起改）" else ""
    return ToolOutcome(true, head + if (p != null) "\n" + planText(p) else "", Route.SANDBOX)
}
internal fun planClose(args: JSONObject): ToolOutcome {
    val id = args.optString("id").trim()
    if (id.isEmpty()) return ToolOutcome(false, "plan_close 需要 id：一级 id（如 P1）", Route.SANDBOX)
    val reopen = args.optBoolean("reopen", false)
    if (!Plans.close(id, !reopen)) {
        return ToolOutcome(false, "找不到 id=$id 的 plan，先用 plan_find 查", Route.SANDBOX)
    }
    return ToolOutcome(
        true,
        if (reopen) "$id 已重新打开，回到左侧 Plan 侧栏" else "$id 已关闭，左侧 Plan 侧栏不再显示它（数据还在，reopen=true 可以恢复）",
        Route.SANDBOX,
    )
}