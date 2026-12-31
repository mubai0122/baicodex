/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-21 00:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.run.prompt

object PromptStore {
    private fun of(key: String): String = PromptI18n.pick(key)

    private fun render(tpl: String, vars: Map<String, String>): String {
        var s = tpl
        vars.forEach { (k, v) -> s = s.replace("{$k}", v) }
        return s
    }

    // Base identity block, always placed ahead of the image and card prompts
    val identity: String
        get() = of("identity.base")
    val modePlan: String
        get() = of("mode.plan")

    val modeStandard: String
        get() = of("mode.standard")

    val modeCode: String
        get() = of("mode.code")

    val modeMinimal: String
        get() = of("mode.minimal")

    val modeCreator: String
        get() = of("mode.creator")

    val planChain: String
        get() = PromptI18n.pick("plan.chain")

    val diagramRule: String
        get() = of("diagram.rule")

    val planDag: String
        get() = PromptI18n.pick("plan.dag")

    val planComplex: String
        get() = PromptI18n.pick("plan.complex")

    val planNoParallel: String
        get() = PromptI18n.pick("plan.noParallel")

    val planDagSilent: String
        get() = PromptI18n.pick("plan.dagSilent")

    val planSilent: String
        get() = PromptI18n.pick("plan.silent")

    val planStop: String
        get() = PromptI18n.pick("plan.stop")

    fun planLimit(n: Int): String =
        if (n <= 0) ""
        else
            PromptI18n.render(
                PromptI18n.pick("plan.limit"),
                mapOf("n" to n.toString()),
            )

    val planExtraLabel: String
        get() = PromptI18n.pick("plan.extra")

    val planFullBridge: String
        get() = PromptI18n.pick("plan.fullBridge")

    val planFullConfirm: String
        get() = PromptI18n.pick("plan.fullConfirm")

    val planFullDual: String
        get() = PromptI18n.pick("plan.fullDual")

    val planFullBackup: String
        get() = PromptI18n.pick("plan.fullBackup")

    val planFullPriority: String
        get() = PromptI18n.pick("plan.fullPriority")

    fun choreo(dir: String): String =
        PromptI18n.render(
            PromptI18n.pick("choreo.protocol"),
            mapOf("dir" to dir),
        )

    val rulesBound: String
        get() = of("rules.bound")

    val rulesAbs: String
        get() = of("rules.abs")

    val ruleMask: String
        get() = of("rule.mask")

    val care: String
        get() = of("care")

    val searchOn: String
        get() = of("search.on")

    val searchOff: String
        get() = of("search.off")

    val noTool: String
        get() = of("no.tool")

    val noVision: String
        get() = of("no.vision")

    val wsNone: String
        get() = of("ws.none")

    fun wsBound(path: String, index: String, tree: String): String {
        val tpl = if (tree.isBlank()) of("ws.bound_notree") else of("ws.bound")
        return render(tpl, mapOf("path" to path, "index" to index, "tree" to tree))
    }

    val toolHint: String
        get() = of("tool.hint")

    // Tells the model that part of the surface carries no schema this turn
    val toolNames: String
        get() = of("tool.names")

    val screenStep: String
        get() = of("screen.step")

    val suggestRule: String
        get() = of("suggest.rule")

    val summaryTpl: String
        get() = of("summary")

    fun toolStamp(parts: List<String>): String {
        val body = parts.filter { it.isNotBlank() }.joinToString(PromptI18n.pick("sep.semi"))
        if (body.isBlank()) return ""
        return PromptI18n.render(
            PromptI18n.pick("tool.stamp"),
            mapOf("parts" to body),
        )
    }

    fun toolStampTime(ms: Long): String =
        if (ms <= 0L) ""
        else
            PromptI18n.render(
                PromptI18n.pick("tool.stampTime"),
                mapOf("ms" to formatMs(ms)),
            )

    fun toolStampBattery(c: android.content.Context?): String =
        if (c == null) "" else runCatching { b.ai.core.cfg.env.Env.batteryLine(c) }.getOrDefault("")

    private fun formatMs(ms: Long): String =
        if (ms < 1000L) "$ms ms" else String.format(java.util.Locale.US, "%.3f s", ms / 1000.0)

    val title: String
        get() = of("title")

    fun optimizer(rules: String): String {
        val tpl = of("optimizer")
        return render(tpl, mapOf("rules" to rules))
    }

    val memOrganizer: String
        get() = of("mem.organizer")

    val subAgent: String
        get() = of("sub.agent")

    val memScan: String
        get() = of("mem.scan")

    fun diagnose(): String {
        val table = PromptI18n.entries()
        val blank = table.filterValues { it.isBlank() }.keys
        val sb = StringBuilder()
        sb.append(PromptI18n.coverage()).append("\n")
        sb.append("表内条目：${table.size} 条，空值：${blank.size} 条\n")
        table.toSortedMap().forEach { (key, body) ->
            val head = body.replace("\n", " ⏎ ").replace("\r", "").take(38).ifBlank { "空" }
            sb.append("%-20s len=%-5d %s\n".format(key, body.length, head))
        }
        if (blank.isNotEmpty())
            sb.append("\n缺失（构建机上没有 prompt.gradle.kts）：${blank.joinToString(", ")}")
        return sb.toString()
    }
}