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

package b.ai.agent.run

import b.ai.BuildConfig

object PromptStore {
    /**
     * Resolve one prompt fragment.
     *
     * The body of every fragment lives in gradle/prompt.gradle.kts, which is kept out
     * of git and reaches the app through the generated prompt tables. No prompt text
     * may be stored in this source tree, so the lookup carries the key alone.
     */
    private fun of(key: String): String = PromptI18n.pick(key)
    private fun render(tpl: String, vars: Map<String, String>): String {
        var s = tpl
        vars.forEach { (k, v) -> s = s.replace("{$k}", v) }
        return s
    } //模板渲染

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

    /**编排：一张有序步骤链。拆解必须落到可执行动作，并按完成标准自检后再往下走 */
    val planChain: String
        get() = PromptI18n.pick("plan.chain")

    /**
     * Render grammar of the diagram fences the markdown layer can draw.
     * Without it the model only produces these blocks by luck: the renderer expects the
     * dialects implemented in ChartParse / StoryParse / MindMap, not mermaid.
     */
    val diagramRule: String
        get() = of("diagram.rule")

    /**编排：DAG形式，带依赖边与可并行分支；失败时先看下游受影响节点 */
    val planDag: String
        get() = PromptI18n.pick("plan.dag")

    /**编排附加项：只在复杂目标时拆解（默认开） */
    val planComplex: String
        get() = PromptI18n.pick("plan.complex")

    /**编排附加项：DAG 不允许并行（“允许并行分支”关掉时追加） */
    val planNoParallel: String
        get() = PromptI18n.pick("plan.noParallel")

    /**编排附加项：DAG 图不展示给用户 */
    val planDagSilent: String
        get() = PromptI18n.pick("plan.dagSilent")

    /**编排附加项：计划不输出给用户（「把计划展示给用户」关掉时追加） */
    val planSilent: String
        get() = PromptI18n.pick("plan.silent")

    /**编排附加项：失败不自行重排（「失败自动调整」关掉时追加） */
    val planStop: String
        get() = PromptI18n.pick("plan.stop")

    /**编排附加项：子任务上限；n<=0 表示不限 */
    fun planLimit(n: Int): String =
        if (n <= 0) "" else PromptI18n.render(
            PromptI18n.pick("plan.limit"),
            mapOf("n" to n.toString())
        )

    /**编排附加项：用户手写的额外规划要求 */
    val planExtraLabel: String
        get() = PromptI18n.pick("plan.extra")

    /**综合计划模式：DAG 作为步骤链的辅助，而不是与之二选一 */
    val planFullBridge: String
        get() = PromptI18n.pick("plan.fullBridge")

    /**综合计划模式：先把整份计划摆出来，等用户确认再动手 */
    val planFullConfirm: String
        get() = PromptI18n.pick("plan.fullConfirm")

    /**综合计划模式：给两套候选计划，由用户挑一套 */
    val planFullDual: String
        get() = PromptI18n.pick("plan.fullDual")

    /**综合计划模式：没被选中的那套留作备用计划 */
    val planFullBackup: String
        get() = PromptI18n.pick("plan.fullBackup")

    /**综合计划模式：拆解出来的每条子任务都要带优先级 */
    val planFullPriority: String
        get() = PromptI18n.pick("plan.fullPriority")

    /**编排工具激活后回灌的 choreography 协议，{dir} 是目录路径 */
    fun choreo(dir: String): String = PromptI18n.render(
        PromptI18n.pick("choreo.protocol"),
        mapOf("dir" to dir)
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
        // Without a directory tree the template drops that section entirely, so the
        // shorter key is used instead of trimming a Chinese literal out of the full one
        val tpl = if (tree.isBlank()) of("ws.bound_notree") else of("ws.bound")
        return render(tpl, mapOf("path" to path, "index" to index, "tree" to tree))
    } //工作区段

    val toolHint: String
        get() = of("tool.hint")

    val screenStep: String
        get() = of("screen.step")

    /** Rule that tells the model how to end a finished answer with follow-up questions */
    val suggestRule: String
        get() = of("suggest.rule")

    val summaryTpl: String
        get() = of("summary") //压缩器提示

    /**
     * Footer appended to a real tool result so the model knows how long the call
     * took and what the battery looked like at that moment. Both parts are
     * optional: an empty list means the footer collapses to an empty string and
     * the transcript keeps the raw tool output untouched.
     */
    fun toolStamp(parts: List<String>): String {
        val body = parts.filter { it.isNotBlank() }.joinToString(PromptI18n.pick("sep.semi"))
        if (body.isBlank()) return ""
        return PromptI18n.render(
            PromptI18n.pick("tool.stamp"),
            mapOf("parts" to body)
        )
    } //工具结果附加行

    /** One elapsed time part, e.g. "耗时 1.234 s" */
    fun toolStampTime(ms: Long): String =
        if (ms <= 0L) "" else PromptI18n.render(
            PromptI18n.pick("tool.stampTime"),
            mapOf("ms" to formatMs(ms))
        )

    /** One battery part, empty when the caller has no context to read it from */
    fun toolStampBattery(c: android.content.Context?): String =
        if (c == null) "" else runCatching { b.ai.core.cfg.env.Env.batteryLine(c) }.getOrDefault("")

    /** Milliseconds into a compact seconds string, three decimals below one second */
    private fun formatMs(ms: Long): String =
        if (ms < 1000L) "$ms ms" else String.format(java.util.Locale.US, "%.3f s", ms / 1000.0)

    /** 会话命名：一行 标题|描述 */
    val title: String
        get() = of("title")

    /** 提示词改写器；{rules} 由调用方按设置拼好 */
    fun optimizer(rules: String): String {
        val tpl = of("optimizer")
        return render(tpl, mapOf("rules" to rules))
    } //改写器提示

    /** 记忆整理器 */
    val memOrganizer: String
        get() = of("mem.organizer")

    /** 分智能体系统提示：只管自己那一条子任务，结论在前、依据在后 */
    val subAgent: String
        get() = of("sub.agent")

    /** 全库记忆整理（扫描所有会话提炼长期记忆）：只要条目，不要解释 */
    val memScan: String
        get() = of("mem.scan")

    /**
     * Self check of the prompt tables: which fragments this build actually carries.
     * Every body lives in gradle/prompt.gradle.kts, which is not under version control,
     * so an entry that resolves empty means the build machine had no prompt file and
     * that fragment ships blank instead of degrading to a literal in this source tree.
     */
    fun diagnose(): String {
        val table = PromptI18n.entries()
        val blank = table.filterValues { it.isBlank() }.keys
        val sb = StringBuilder()
        sb.append(PromptI18n.coverage()).append("\n")
        sb.append("表内条目：${table.size} 条，空值：${blank.size} 条\n")
        table.toSortedMap().forEach { (key, body) ->
            // First line summary: newlines collapsed so one fragment fits on one row
            val head = body.replace("\n", " ⏎ ").replace("\r", "").take(38).ifBlank { "空" }
            sb.append("%-20s len=%-5d %s\n".format(key, body.length, head))
        }
        if (blank.isNotEmpty()) sb.append("\n缺失（构建机上没有 prompt.gradle.kts）：${blank.joinToString(", ")}")
        return sb.toString()
    } //提示词表诊断
} //提示词仓库