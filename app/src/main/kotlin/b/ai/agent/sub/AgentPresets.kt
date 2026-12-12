/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 18:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.sub

import android.content.Context
import androidx.compose.runtime.mutableStateOf
import b.ai.agent.tool.Tools
import b.ai.core.cfg.io.Prefs
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

/**
 * One sub-agent preset: a named tool whitelist plus a short description and an
 * optional extra instruction block. The main model can either pick a preset by
 * name when it calls subagent_run, or leave the field empty to get the generic
 * sub-agent.
 *
 * Every runtime knob below defaults to "follow the session" (blank / zero / -1)
 * so an untouched preset behaves exactly like the generic sub-agent, while a
 * tuned preset can diverge on model, effort, round budget, timeout and weight.
 */
data class AgentPreset(
    val id: String,
    val name: String,
    val desc: String,
    val tools: List<String>,
    val promptExtra: String = "",
    // When on, every side-effect tool is refused even if it is whitelisted
    val readOnly: Boolean = false,
    // Seeded presets can be restored with one tap, user presets cannot
    val builtin: Boolean = false,
    // Pinned model encoded by ModelRef, empty means follow the session model
    val modelRef: String = ModelRef.FOLLOW,
    // Round budget for this sub-agent, 0 keeps the global default
    val rounds: Int = 0,
    // Sampling temperature, -1 keeps the session value
    val temperature: Float = -1f,
    // Thinking effort level, blank keeps the session value
    val thinkEffort: String = "",
    // Per-call tool timeout in seconds, 0 keeps the global / model supplied one
    val timeoutSec: Int = 0,
    // Queue weight override: blank keeps whatever priority the task declared
    val weight: String = ""
) {
    /** Effective whitelist: preset tools minus anything blocked for sub-agents */
    val allowed: Set<String> get() = tools.filterNot { it in AgentPresets.HIDDEN }.toSet()

    /** True when this preset pins its own model instead of following the session */
    val pinned: Boolean get() = ModelRef.profileId(modelRef).isNotEmpty()

    /** Display label of the pinned model, or empty when following the session */
    fun modelLabel(): String {
        val t = ModelRef.resolve(modelRef) ?: return ""
        return t.label
    }
}

/** Preset library backed by the main config store, mirroring how Flows is stored */
object AgentPresets {
    /** Hard cap on presets so the picker stays scannable */
    const val MAX = 40

    /** Tools a sub-agent can never call: nested dispatch, user prompts and the global screen capsule */
    internal val HIDDEN = setOf(Tools.SUB, Tools.ASK, Tools.SCREEN)

    /** Side-effect tools: refused outright when a preset is marked read-only */
    internal val WRITE_TOOLS = setOf(
        Tools.WRITE, Tools.EDIT, Tools.MAKE_DIR, Tools.DELETE, Tools.MOVE, Tools.ZIP,
        Tools.SHELL, Tools.LINUX, Tools.TERM_SEND, Tools.GIT, Tools.CRON, Tools.NOTI,
        Tools.SCREEN, Tools.MEMORY, Tools.MEMORY_DEL, Tools.SKILL_READ
    ).minus(Tools.SKILL_READ)

    private val cache = mutableStateOf<List<AgentPreset>>(emptyList())
    private var sp: Prefs? = null

    val list: List<AgentPreset> get() = cache.value

    /** All tool names worth offering in the preset editor */
    val catalogTools: List<String>
        get() = Tools.all.filterNot { it in HIDDEN }

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        val raw = p.getString("sub_agents", "").orEmpty()
        val loaded = runCatching { parse(raw) }.getOrDefault(emptyList())
        if (loaded.isEmpty()) {
            // First run: seed the built-in presets and persist them right away
            cache.value = seeds()
            save()
        } else {
            cache.value = loaded
        }
    } // read from disk, seeding on first run

    private fun parse(raw: String): List<AgentPreset> {
        if (raw.isBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val name = o.optString("name").trim()
            if (name.isBlank()) return@mapNotNull null
            val tools = ArrayList<String>()
            o.optJSONArray("tools")?.let { a ->
                for (k in 0 until a.length()) {
                    val t = a.optString(k).trim()
                    if (t.isNotEmpty()) tools.add(t)
                }
            }
            AgentPreset(
                id = o.optString("id").ifBlank { UUID.randomUUID().toString() },
                name = name,
                desc = o.optString("desc").trim(),
                tools = tools,
                promptExtra = o.optString("promptExtra"),
                readOnly = o.optBoolean("readOnly", false),
                builtin = o.optBoolean("builtin", false),
                modelRef = o.optString("modelRef", ModelRef.FOLLOW).trim(),
                rounds = o.optInt("rounds", 0).coerceIn(0, SubAgents.MAX_ROUNDS),
                temperature = o.optDouble("temperature", -1.0).toFloat()
                    .let { if (it < 0f) -1f else it.coerceIn(0f, 2f) },
                thinkEffort = o.optString("thinkEffort", "").trim(),
                timeoutSec = o.optInt("timeoutSec", 0).coerceIn(0, 86400),
                weight = o.optString("weight", "").trim().let {
                    if (it == "high" || it == "low") it else ""
                }
            )
        }
    } // restore one table

    private fun save() {
        val arr = JSONArray()
        cache.value.forEach { p ->
            val tools = JSONArray()
            p.tools.forEach { tools.put(it) }
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("desc", p.desc)
                    .put("tools", tools)
                    .put("promptExtra", p.promptExtra)
                    .put("readOnly", p.readOnly)
                    .put("builtin", p.builtin)
                    .put("modelRef", p.modelRef)
                    .put("rounds", p.rounds)
                    .put("temperature", p.temperature.toDouble())
                    .put("thinkEffort", p.thinkEffort)
                    .put("timeoutSec", p.timeoutSec)
                    .put("weight", p.weight)
            )
        }
        sp?.edit()?.putString("sub_agents", arr.toString())?.apply()
    } // persist the whole table

    fun byId(id: String): AgentPreset? = cache.value.firstOrNull { it.id == id }

    /** Look a preset up by display name first, then by id: the model only ever sees names */
    fun byName(name: String): AgentPreset? {
        val k = name.trim()
        if (k.isEmpty()) return null
        return cache.value.firstOrNull { it.name == k } ?: cache.value.firstOrNull { it.id == k }
    } // name or id lookup

    fun add(
        name: String,
        desc: String,
        tools: List<String>,
        promptExtra: String,
        readOnly: Boolean,
        modelRef: String = ModelRef.FOLLOW,
        rounds: Int = 0,
        temperature: Float = -1f,
        thinkEffort: String = "",
        timeoutSec: Int = 0,
        weight: String = ""
    ): AgentPreset? {
        val n = name.trim()
        if (n.isEmpty() || cache.value.size >= MAX) return null
        val p = AgentPreset(
            id = UUID.randomUUID().toString(),
            name = n,
            desc = desc.trim(),
            tools = tools.distinct(),
            promptExtra = promptExtra,
            readOnly = readOnly,
            builtin = false,
            modelRef = modelRef.trim(),
            rounds = rounds.coerceIn(0, SubAgents.MAX_ROUNDS),
            temperature = if (temperature < 0f) -1f else temperature.coerceIn(0f, 2f),
            thinkEffort = thinkEffort.trim(),
            timeoutSec = timeoutSec.coerceIn(0, 86400),
            weight = if (weight == "high" || weight == "low") weight else ""
        )
        cache.value = cache.value + p
        save()
        return p
    } // create

    fun update(p: AgentPreset) {
        val n = p.name.trim()
        if (n.isEmpty()) return
        cache.value = cache.value.map { if (it.id == p.id) p.copy(name = n, tools = p.tools.distinct()) else it }
        save()
    } // edit in place

    fun remove(id: String) {
        cache.value = cache.value.filterNot { it.id == id }
        save()
    } // delete

    fun duplicate(id: String): AgentPreset? {
        val src = byId(id) ?: return null
        return add(
            src.name + " 副本", src.desc, src.tools, src.promptExtra, src.readOnly,
            src.modelRef, src.rounds, src.temperature, src.thinkEffort, src.timeoutSec, src.weight
        )
    } // copy

    /** Wipe user edits and re-add the built-in presets */
    fun resetBuiltin() {
        cache.value = seeds()
        save()
    } // restore seeds

    /** One-line catalogue handed to the model inside the subagent_run description */
    fun catalog(): String {
        val l = cache.value
        if (l.isEmpty()) return ""
        return l.joinToString("；") { p ->
            val r = if (p.readOnly) "，只读" else ""
            p.name + "（" + p.desc.ifBlank { "无描述" } + r + "）"
        }
    } // human readable list

    /** The ten built-in presets: each one a narrow job with the smallest tool set that can do it */
    private fun seeds(): List<AgentPreset> = listOf(
        AgentPreset(
            id = "seed_scan",
            name = "代码-框架检查",
            desc = "只读梳理目录结构、入口、依赖与调用关系，不改一个字节",
            tools = listOf(Tools.READ, Tools.LIST, Tools.GREP, Tools.INFO, Tools.REF_SCAN, Tools.REF_REFS, Tools.REF_DEPS),
            promptExtra = "你只做勘察：给出结构、入口、依赖链与可疑点，不要提出修改补丁。",
            readOnly = true,
            builtin = true
        ),
        AgentPreset(
            id = "seed_patch",
            name = "代码-基础修改",
            desc = "小范围补丁式改动，跟着现有风格改",
            tools = listOf(Tools.READ, Tools.EDIT, Tools.WRITE, Tools.GREP, Tools.LIST, Tools.INFO),
            promptExtra = "只改必要的行，保持文件原有风格与缩进；改完列出改了哪个文件的哪几处。",
            builtin = true
        ),
        AgentPreset(
            id = "seed_refactor",
            name = "代码-重构",
            desc = "跨文件重命名、抽函数、调结构，并给出改动清单",
            tools = listOf(Tools.READ, Tools.EDIT, Tools.WRITE, Tools.GREP, Tools.LIST, Tools.REF_REFS, Tools.REF_DEPS, Tools.DIFF),
            promptExtra = "重构前先确认所有引用点，一次改完再验证；输出改动清单与回退方式。",
            builtin = true
        ),
        AgentPreset(
            id = "seed_build",
            name = "构建-编译排错",
            desc = "跑构建或测试命令，定位第一处真实报错",
            tools = listOf(Tools.SHELL, Tools.READ, Tools.GREP, Tools.TERM_VIEW, Tools.LIST),
            promptExtra = "先跑命令拿原始报错，从第一条错误往下修；不要一次改一堆猜测点。",
            builtin = true
        ),
        AgentPreset(
            id = "seed_search",
            name = "检索-仓库搜索",
            desc = "全仓关键词与符号定位，只回报命中位置",
            tools = listOf(Tools.GREP, Tools.LIST, Tools.READ, Tools.INFO, Tools.CHAT_SEARCH),
            promptExtra = "只回报文件、行号与关键片段，不要复制大段代码。",
            readOnly = true,
            builtin = true
        ),
        AgentPreset(
            id = "seed_web",
            name = "调研-联网资料",
            desc = "搜索并抓取网页，汇总事实与来源链接",
            tools = listOf(Tools.WEB_SEARCH, Tools.PAGE, Tools.HTTP, Tools.BROWSE),
            promptExtra = "结论必须带来源链接；互相冲突的说法要并列给出，不要替用户拍板。",
            readOnly = true,
            builtin = true
        ),
        AgentPreset(
            id = "seed_doc",
            name = "文档-写作",
            desc = "写 README、代码注释与发版说明",
            tools = listOf(Tools.READ, Tools.WRITE, Tools.EDIT, Tools.LIST, Tools.GREP),
            promptExtra = "先读现有文档对齐语气，再动笔；术语与命令名不要意译。",
            builtin = true
        ),
        AgentPreset(
            id = "seed_log",
            name = "数据-日志分析",
            desc = "切分大日志，统计错误分布与时间线",
            tools = listOf(Tools.READ, Tools.GREP, Tools.SHELL, Tools.INFO, Tools.DIFF),
            promptExtra = "先用命令做一次聚合统计，再抽样看细节；给结论时附条数。",
            builtin = true
        ),
        AgentPreset(
            id = "seed_ops",
            name = "运维-设备诊断",
            desc = "查电量、进程、空间与系统日志",
            tools = listOf(Tools.SHELL, Tools.LIST, Tools.INFO, Tools.NOTI, Tools.TIME),
            promptExtra = "只读诊断命令为主，确需改动前先说明命令和影响。",
            builtin = true
        ),
        AgentPreset(
            id = "seed_test",
            name = "校验-自测与回归",
            desc = "跑测试、比对输出与基线差异",
            tools = listOf(Tools.SHELL, Tools.READ, Tools.DIFF, Tools.TERM_VIEW, Tools.GREP),
            promptExtra = "先跑一次拿基线，再跑改动后那次；差异逐条列出，不要只看退出码。",
            builtin = true
        )
    ) // seeds
}