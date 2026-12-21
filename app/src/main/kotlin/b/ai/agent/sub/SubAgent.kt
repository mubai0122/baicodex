/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:04
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.sub
import b.ai.agent.run.Agent
import b.ai.agent.run.PromptStore
import b.ai.agent.tool.Tools

import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.perm.Perms
import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.RateLimit
import b.ai.net.api.llm.RateSpec
import b.ai.net.api.llm.text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.isActive
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicInteger
/**
 * One subtask dispatched to a sub-agent.
 * priority decides queueing order (high > normal > low); agent names the preset
 * (an AgentPreset name or id) that supplies the tool whitelist and extra prompt.
 */
data class SubTask(
    val title: String,
    val task: String,
    val priority: String = "normal",
    val agent: String = ""
) {
    /** 排队权重：数字越小越先跑 */
    val rank: Int get() = when (priority.lowercase()) {
        "high" -> 0
        "low" -> 2
        else -> 1
    }
}

/** 单个分智能体的产物 */
data class SubOut(val title: String, val ok: Boolean, val text: String, val rounds: Int, val priority: String = "normal")

/** 分智能体：自带消息列表，工具权限跟随主智能体（走同一个确认弹窗），跑到自己给出结论为止 */
object SubAgents {
    /** 并行上限：8 核但可用内存只有 1.5G 上下，3 路同时请求已经够用，再多只会互相拖慢 */
    const val MAX_PARALLEL = 3
    /** 一批最多收几条：超过就先砍掉，避免模型一次派十几条把内存打满 */
    const val MAX_TASKS = 6

    /** 系统提示词走 PromptStore：正文由 local.properties 的 seed.prompt.sub.agent 注入，代码里只留兜底 */
    private val SYS: String get() = PromptStore.subAgent

    /** 分智能体不能碰的工具：嵌套派活、向用户提问（会卡住并行）、屏幕胶囊（全局单例会互抢） */
    private val BLOCK = setOf(Tools.SUB, Tools.ASK, Tools.SCREEN)

    private val host get() = App.self

    /**
     * Tool definitions for one sub-agent: the full surface minus blocked tools,
     * further narrowed to the preset whitelist when a preset is given.
     */
    private fun defs(preset: AgentPreset? = null): JSONArray {
        val all = Tools.definitions()
        val white = preset?.allowed
        val out = JSONArray()
        for (i in 0 until all.length()) {
            val o = all.optJSONObject(i) ?: continue
            val n = o.optJSONObject("function")?.optString("name").orEmpty()
            if (n in BLOCK) continue
            if (white != null && n !in white) continue
            out.put(o)
        }
        return out
    } //工具定义

    /**
     * 并行跑完一批子任务，合并成一份文本交回主上下文。
     * confirm 由 Agent 提供：策略跟随主智能体，需要确认时弹同一个工具确认框（多个子智能体排队）。
     */
    suspend fun run(
        tasks: List<SubTask>,
        onStatus: (String) -> Unit,
        confirm: suspend (name: String, args: JSONObject, callId: String) -> Boolean
    ): String = coroutineScope {
        if (tasks.isEmpty()) return@coroutineScope "没有可执行的子任务。"
        //高优先级先占并行槽：稳定排序，同优先级保持模型给的顺序
        //预设可以覆盖排队权重，但只在任务自己没显式要求时生效
        val list = tasks.take(MAX_TASKS).sortedBy { rankOf(it) }
        val total = list.size
        val doneCount = AtomicInteger(0)
        //闸门限流：同时最多 MAX_PARALLEL 路，其余排队，别把 8 核小机压出 OOM
        val gate = Semaphore(MAX_PARALLEL)
        val outs = list.mapIndexed { i, t ->
            val idx = i + 1
            async(Dispatchers.IO) {
                gate.withPermit {
                    onStatus(host.getString(R.string.ag_sub_run, idx, total, t.title.take(20)))
                    val preset = AgentPresets.byName(t.agent)
                    val out = one(t, defs(preset), preset, confirm)
                    onStatus(host.getString(R.string.ag_sub_done, doneCount.incrementAndGet(), total))
                    out
                }
            }
        }.awaitAll()
        render(outs)
    } //并行调度

    /** 工作流用：单跑一个子智能体，跑挂了由调用方决定重试还是停下 */
    suspend fun runOne(
        t: SubTask,
        confirm: suspend (name: String, args: JSONObject, callId: String) -> Boolean
    ): SubOut {
        val preset = AgentPresets.byName(t.agent)
        return one(t, defs(preset), preset, confirm)
    } //单步执行

    /** Queue rank: a preset weight overrides the priority only when the task left it at normal */
    private fun rankOf(t: SubTask): Int {
        val p = AgentPresets.byName(t.agent)
        val w = p?.weight.orEmpty()
        if (w.isNotEmpty() && t.priority.lowercase().let { it == "" || it == "normal" }) {
            return if (w == "high") 0 else 2
        }
        return t.rank
    }

    /**
     * Single sub-agent loop: model -> tools -> report.
     * The preset (when present) owns the tool definitions, the extra system
     * prompt and the read-only lock enforced in exec().
     */
    private suspend fun one(
        t: SubTask,
        defs: JSONArray,
        preset: AgentPreset?,
        confirm: suspend (String, JSONObject, String) -> Boolean
    ): SubOut {
        // Preset extra instructions are appended to the base sub-agent prompt
        val sys = if (preset == null || preset.promptExtra.isBlank()) SYS
        else SYS + "\n\n" + preset.promptExtra.trim()
        val msgs = JSONArray()
            .put(JSONObject().put("role", "system").put("content", sys))
            .put(
                JSONObject().put("role", "user")
                    .put("content", "优先级：" + t.priority + "。任务：" + t.task)
            )
        var last = ""
        var round = 0
        try {
            // No round budget: the sub-agent keeps calling tools until it answers
            // without any tool call, or the caller cancels the whole run
            while (currentCoroutineContext().isActive) {
                round++
                val resp = ask(msgs, defs, preset)
                val content = resp.text("content")
                if (content.isNotBlank()) last = content
                val calls = toolCalls(resp)
                if (calls.length() == 0) {
                    return SubOut(t.title, true, content.ifBlank { last }, round, t.priority)
                }
                //工具调用原样回填，再逐个执行
                msgs.put(
                    JSONObject().put("role", "assistant").put("content", content).put("tool_calls", calls)
                )
                for (i in 0 until calls.length()) {
                    val c = calls.optJSONObject(i) ?: continue
                    val fn = c.optJSONObject("function") ?: JSONObject()
                    val name = fn.text("name")
                    val id = c.text("id")
                    val args = runCatching { JSONObject(fn.text("arguments").ifBlank { "{}" }) }
                        .getOrElse { JSONObject() }
                    msgs.put(
                        JSONObject().put("role", "tool").put("tool_call_id", id)
                            .put("content", exec(name, args, id, preset, confirm).take(12_000))
                    )
                }
            }
            // Loop only exits when the caller cancels: resume the normal cancellation path so a
            // stopped workflow never treats the aborted step as a successful one
            currentCoroutineContext().ensureActive()
            return SubOut(t.title, true, last, round, t.priority)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return SubOut(t.title, false, "出错：" + (e.message ?: e.javaClass.simpleName), round, t.priority)
        }
    } //单个子智能体

    /** 执行一次工具调用：权限、确认、胶囊都跟随主智能体 */
    private suspend fun exec(
        name: String,
        args: JSONObject,
        callId: String,
        preset: AgentPreset?,
        confirm: suspend (String, JSONObject, String) -> Boolean
    ): String {
        if (name in BLOCK) return "分智能体不能调用「" + Tools.label(name) + "」，这一步交给主智能体。"
        // Preset whitelist is enforced here as well: the model may still emit a call for a
        // tool that was not sent to it, and that must not slip through
        if (preset != null && name !in preset.allowed) {
            return "「" + (preset.name) + "」这个预设没有「" + Tools.label(name) + "」的权限，换一个工具或交给主智能体。"
        }
        if (preset?.readOnly == true && name in AgentPresets.WRITE_TOOLS) {
            return "「" + preset.name + "」是只读预设，不能执行「" + Tools.label(name) + "」。"
        }
        if (!Tools.allowed(name)) return "当前运行模式不允许调用「" + Tools.label(name) + "」。"
        if (!Perms.ok(App.self)) {
            val lack = Perms.missing(App.self).joinToString("、") { Perms.label(it) }
            return "缺少系统权限（$lack），已直接拒绝本次工具调用。"
        }
        if (!confirm(name, args, callId)) return "用户拒绝执行该工具调用，未做任何改动。"
        val seq = Agent.beginTool(name, args.toString(), fromSub = true)
        // 预设自定义了超时就直接下发给看门狗，0 表示跟随全局 / 模型自己给的秒数
        val pin = preset?.timeoutSec ?: 0
        val runArgs = if (pin > 0) JSONObject(args.toString()).put(Tools.TIMEOUT_PIN_KEY, pin) else args
        val sec = Tools.timeoutFor(runArgs)
        return try {
            //子智能体的工具同样受超时保护：一步卡住不能让整个子任务挂死
            val r = Agent.guardTool(name, runArgs) {
                withContext(Dispatchers.IO) { Tools.execute(name, Tools.stripTimeout(runArgs)) }
            }
            when {
                r == null -> "工具执行超时：「" + Tools.label(name) + "」超过 " + sec +
                    " 秒没有返回，已放弃等待并判为失败，本次没有产生任何结果。"   //超时
                r.isSuccess -> r.getOrThrow().let { if (it.ok) it.text else "工具报错：" + it.text }
                else -> "工具执行异常：" + (r.exceptionOrNull()?.message ?: "未知错误")
            }
        } finally {
            Agent.endTool(seq)
        }
    } //执行工具

    /** 思考档位：预设显式指定就用它，否则跟随会话 */
    private suspend fun effortFor(preset: AgentPreset?): String {
        val e = preset?.thinkEffort.orEmpty().trim()
        if (e.isNotEmpty()) return e
        return Agent.subBackend()?.thinkEffort ?: Cfg.thinkEffort
    }

    /** 采样温度：预设显式指定就用它，否则跟随会话本轮的冻结值 */
    private suspend fun tempFor(preset: AgentPreset?): Double? {
        val t = preset?.temperature ?: -1f
        if (t >= 0f) return t.toDouble()
        val b = Agent.subBackend()
        val v = b?.temperature?.takeIf { it >= 0f } ?: Cfg.temperature.takeIf { it >= 0f }
        return v?.toDouble()
    }

    /**
     * 取一个可用后端。预设钉了模型就走钉住的端点，绝不写全局 Cfg
     * （并行三路各用各的模型，任何一处 Profiles.apply 都会互相踩），
     * 没钉或钉的配置已被删掉就回落到主通道本轮冻结的后端。
     */
    private suspend fun endpointFor(preset: AgentPreset?): Endpoint {
        val ref = preset?.modelRef.orEmpty()
        ModelRef.resolve(ref)?.let { t ->
            val pid = ModelRef.profileId(ref)
            val p = Profiles.byId(pid)
            val rate = if (p != null) RateSpec(on = p.rateOn, rpm = p.rpm, tpm = p.tpm)
            else RateSpec.NONE
            return Endpoint(t.providerId, t.baseUrl, t.apiKey, t.model, t.protocol, true, pid, rate)
        }
        val b = Agent.subBackend()
        val key = b?.key ?: (Cfg.keyList(Cfg.profileId).filter { it.isNotBlank() }.firstOrNull() ?: Cfg.apiKey)
        val pid = b?.profileId.orEmpty()
        val p = pid.takeIf { it.isNotEmpty() }?.let { Profiles.byId(it) }
        // Follow the profile when the session backend knows one, else the global mirrors
        val rate = if (p != null) RateSpec(on = p.rateOn, rpm = p.rpm, tpm = p.tpm)
        else RateSpec(on = Cfg.profRateOn, rpm = Cfg.profRpm, tpm = Cfg.profTpm)
        return Endpoint(
            b?.providerId ?: Cfg.providerId,
            b?.baseUrl ?: Cfg.baseUrl,
            key,
            b?.model ?: Cfg.model,
            b?.protocol ?: Cfg.modelProtocol,
            false,
            pid.ifEmpty { Cfg.profileId },
            rate
        )
    }

    /** Resolved backend for one request: pinned or session derived, never global mutation */
    private data class Endpoint(
        val providerId: String,
        val baseUrl: String,
        val key: String,
        val model: String,
        val protocol: String,
        val pinned: Boolean,
        val profileId: String = "",
        val rate: RateSpec = RateSpec.NONE
    )

    // 子智能体默认关思考：并行跑要的是快，不是想得深。
    // 预设钉了模型且该模型声明支持推理时才允许下发思考参数，否则一律不发
    private suspend fun ask(msgs: JSONArray, defs: JSONArray?, preset: AgentPreset?): JSONObject {
        val ep = endpointFor(preset)
        val think = ep.pinned && pinnedThink(preset)
        val client = LlmClient(
            ep.baseUrl,
            ep.key,
            Providers.byId(ep.providerId).auth,
            protocol = ep.protocol
        )
        // Same per-model window as the main loop: one bucket per profile AND model, so two
        // models launched in parallel never share a quota while the same model does queue
        val runCtx = currentCoroutineContext()
        val permit = RateLimit.await(
            RateLimit.keyOf(ep.profileId, ep.model), ep.rate, RateLimit.estimate(msgs)
        ) { !runCtx.isActive }
        val t0 = System.currentTimeMillis()
        val resp = try {
            withContext(Dispatchers.IO) {
                client.chat(
                    ep.model, msgs,
                    tempFor(preset),
                    think,
                    effortFor(preset),
                    Agent.subBackend()?.extraParams ?: Cfg.extraParams,
                    defs
                )
            }
        } catch (t: Throwable) {
            // Failed request releases its reservation instead of consuming TPM budget
            RateLimit.settle(permit, 0)
            // Sub-agent failures are booked too so the error rate covers every request path
            if (t !is kotlinx.coroutines.CancellationException) {
                b.ai.core.data.usage.UsageLog.fail(
                    Providers.byId(ep.providerId).name, ep.model, "", "sub", t0
                )
            }
            throw t
        }
        // Replace the reserved estimate with the tokens the vendor actually reported
        RateLimit.settle(permit, RateLimit.tokensOf(resp))
        // Attribute sub-agent spend to its own feature tag in the usage ledger
        b.ai.core.data.usage.UsageLog.fromResp(
            resp, Providers.byId(ep.providerId).name, ep.model, "", "sub", t0
        )
        return resp
    } //一次请求

    /** 钉住的模型只在它自己声明支持推理时才下发思考参数 */
    private fun pinnedThink(preset: AgentPreset?): Boolean {
        val ref = preset?.modelRef.orEmpty()
        val p = Profiles.byId(ModelRef.profileId(ref)) ?: return false
        return p.reasoning
    }

    private fun toolCalls(resp: JSONObject): JSONArray {
        val arr = resp.optJSONArray("tool_calls") ?: return JSONArray()
        val out = JSONArray()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            if (o.optJSONObject("function") == null) continue
            out.put(o)
        }
        return out
    } //取出可执行的工具调用

    private fun render(outs: List<SubOut>): String {
        val ok = outs.count { it.ok }
        val sb = StringBuilder()
        sb.append("分智能体结果：共 ").append(outs.size).append(" 个，成功 ").append(ok).append(" 个\n")
        outs.forEach { o ->
            sb.append("\n## ").append(o.title.ifBlank { "未命名" })
            if (o.priority.lowercase() != "normal") sb.append("（").append(o.priority).append("）")
            if (!o.ok) sb.append("（失败）")
            sb.append('\n').append(o.text.trim()).append('\n')
        }
        return sb.toString().trim()
    } //合并结果
}