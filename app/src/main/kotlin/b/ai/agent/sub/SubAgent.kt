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

import b.ai.App
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.agent.run.prompt.PromptStore
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.perm.Perms
import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import b.ai.net.api.llm.call.RateLimit
import b.ai.net.api.llm.call.RateSpec
import b.ai.net.api.llm.text
import java.util.concurrent.atomic.AtomicInteger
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

data class SubTask(
    val title: String,
    val task: String,
    val priority: String = "normal",
    val agent: String = "",
) {
    val rank: Int
        get() =
            when (priority.lowercase()) {
                "high" -> 0
                "low" -> 2
                else -> 1
            }
}

data class SubOut(
    val title: String,
    val ok: Boolean,
    val text: String,
    val rounds: Int,
    val priority: String = "normal",
)

object SubAgents {
    const val MAX_PARALLEL = 3
    const val MAX_TASKS = 6

    private val SYS: String
        get() = PromptStore.subAgent

    // Partial injection trims part of the table, so the sub agent needs the same lookup hint
    // the main loop appends to its own system prompt
    private fun sysOf(preset: AgentPreset?): String = buildString {
        append(SYS)
        if (preset != null && preset.promptExtra.isNotBlank()) {
            append("\n\n").append(preset.promptExtra.trim())
        }
        if (Cfg.toolInjectMode == Cfg.INJECT_PARTIAL && Tools.nameOnly().isNotEmpty()) {
            append("\n\n").append(PromptStore.toolNames)
        }
    }

    private val BLOCK = setOf(Tools.SUB, Tools.ASK, Tools.SCREEN)

    private val host
        get() = App.self

    private fun defs(preset: AgentPreset? = null): JSONArray {
        val white = preset?.allowed
        val out = JSONArray()
        // A sub agent is a self contained loop, so it reads the full table and then applies
        // the same injection preference the main loop uses
        val all = Tools.allDefinitions()
        for (i in 0 until all.length()) {
            val o = all.optJSONObject(i) ?: continue
            val n = o.optJSONObject("function")?.optString("name").orEmpty()
            if (n in BLOCK) continue
            if (white != null && n !in white) continue
            // Partial injection trims the entry instead of dropping it, so shape decides
            out.put(Tools.shape(o, n) ?: continue)
        }
        return out
    }

    suspend fun run(
        tasks: List<SubTask>,
        onStatus: (String) -> Unit,
        confirm: suspend (name: String, args: JSONObject, callId: String) -> Boolean,
    ): String = coroutineScope {
        if (tasks.isEmpty()) return@coroutineScope "没有可执行的子任务。"
        val list = tasks.take(MAX_TASKS).sortedBy { rankOf(it) }
        val total = list.size
        val doneCount = AtomicInteger(0)
        val gate = Semaphore(MAX_PARALLEL)
        val outs =
            list
                .mapIndexed { i, t ->
                    val idx = i + 1
                    async(Dispatchers.IO) {
                        gate.withPermit {
                            onStatus(
                                host.getString(R.string.ag_sub_run, idx, total, t.title.take(20)),
                            )
                            val preset = AgentPresets.byName(t.agent)
                            val out = one(t, defs(preset), preset, confirm)
                            onStatus(
                                host.getString(
                                    R.string.ag_sub_done,
                                    doneCount.incrementAndGet(),
                                    total,
                                ),
                            )
                            out
                        }
                    }
                }
                .awaitAll()
        render(outs)
    }

    suspend fun runOne(
        t: SubTask,
        confirm: suspend (name: String, args: JSONObject, callId: String) -> Boolean,
    ): SubOut {
        val preset = AgentPresets.byName(t.agent)
        return one(t, defs(preset), preset, confirm)
    }

    private fun rankOf(t: SubTask): Int {
        val p = AgentPresets.byName(t.agent)
        val w = p?.weight.orEmpty()
        if (w.isNotEmpty() && t.priority.lowercase().let { it == "" || it == "normal" }) {
            return if (w == "high") 0 else 2
        }
        return t.rank
    }

    private suspend fun one(
        t: SubTask,
        defs: JSONArray,
        preset: AgentPreset?,
        confirm: suspend (String, JSONObject, String) -> Boolean,
    ): SubOut {
        val sys = sysOf(preset)
        val msgs =
            JSONArray()
                .put(JSONObject().put("role", "system").put("content", sys))
                .put(
                    JSONObject()
                        .put("role", "user")
                        .put("content", "优先级：" + t.priority + "。任务：" + t.task),
                )
        var last = ""
        var round = 0
        try {
            while (currentCoroutineContext().isActive) {
                round++
                val resp = ask(msgs, defs, preset)
                val content = resp.text("content")
                if (content.isNotBlank()) last = content
                val calls = toolCalls(resp)
                if (calls.length() == 0) {
                    return SubOut(t.title, true, content.ifBlank { last }, round, t.priority)
                }
                msgs.put(
                    JSONObject()
                        .put("role", "assistant")
                        .put("content", content)
                        .put("tool_calls", calls),
                )
                for (i in 0 until calls.length()) {
                    val c = calls.optJSONObject(i) ?: continue
                    val fn = c.optJSONObject("function") ?: JSONObject()
                    val name = fn.text("name")
                    val id = c.text("id")
                    val args = runCatching {
                        JSONObject(fn.text("arguments").ifBlank { "{}" })
                    }
                        .getOrElse { JSONObject() }
                    msgs.put(
                        JSONObject()
                            .put("role", "tool")
                            .put("tool_call_id", id)
                            .put("content", exec(name, args, id, preset, confirm).take(12_000)),
                    )
                }
            }
            currentCoroutineContext().ensureActive()
            return SubOut(t.title, true, last, round, t.priority)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Throwable) {
            return SubOut(
                t.title,
                false,
                "出错：" + (e.message ?: e.javaClass.simpleName),
                round,
                t.priority,
            )
        }
    }

    private suspend fun exec(
        name: String,
        args: JSONObject,
        callId: String,
        preset: AgentPreset?,
        confirm: suspend (String, JSONObject, String) -> Boolean,
    ): String {
        if (name in BLOCK) return "分智能体不能调用「" + Tools.label(name) + "」，这一步交给主智能体。"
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
        val pin = preset?.timeoutSec ?: 0
        val runArgs =
            if (pin > 0) JSONObject(args.toString()).put(Tools.TIMEOUT_PIN_KEY, pin) else args
        val sec = Tools.timeoutFor(runArgs)
        return try {
            val r =
                Agent.guardTool(name, runArgs) {
                    withContext(Dispatchers.IO) { Tools.execute(name, Tools.stripTimeout(runArgs)) }
                }
            when {
                r == null ->
                    "工具执行超时：「" + Tools.label(name) + "」超过 " + sec + " 秒没有返回，已放弃等待并判为失败，本次没有产生任何结果。"
                r.isSuccess -> r.getOrThrow().let { if (it.ok) it.text else "工具报错：" + it.text }
                else -> "工具执行异常：" + (r.exceptionOrNull()?.message ?: "未知错误")
            }
        } finally {
            Agent.endTool(seq)
        }
    }

    private suspend fun effortFor(preset: AgentPreset?): String {
        val e = preset?.thinkEffort.orEmpty().trim()
        if (e.isNotEmpty()) return e
        return Agent.subBackend()?.thinkEffort ?: Cfg.thinkEffort
    }

    private suspend fun tempFor(preset: AgentPreset?): Double? {
        val t = preset?.temperature ?: -1f
        if (t >= 0f) return t.toDouble()
        val b = Agent.subBackend()
        val v = b?.temperature?.takeIf { it >= 0f } ?: Cfg.temperature.takeIf { it >= 0f }
        return v?.toDouble()
    }

    private suspend fun endpointFor(preset: AgentPreset?): Endpoint {
        val ref = preset?.modelRef.orEmpty()
        ModelRef.resolve(ref)?.let { t ->
            val pid = ModelRef.profileId(ref)
            val p = Profiles.byId(pid)
            val rate =
                if (p != null) RateSpec(on = p.rateOn, rpm = p.rpm, tpm = p.tpm) else RateSpec.NONE
            return Endpoint(t.providerId, t.baseUrl, t.apiKey, t.model, t.protocol, true, pid, rate)
        }
        val b = Agent.subBackend()
        val key =
            b?.key
                ?: (Cfg.keyList(Cfg.profileId).filter { it.isNotBlank() }.firstOrNull()
                    ?: Cfg.apiKey)
        val pid = b?.profileId.orEmpty()
        val p = pid.takeIf { it.isNotEmpty() }?.let { Profiles.byId(it) }
        val rate =
            if (p != null) RateSpec(on = p.rateOn, rpm = p.rpm, tpm = p.tpm)
            else RateSpec(on = Cfg.profRateOn, rpm = Cfg.profRpm, tpm = Cfg.profTpm)
        return Endpoint(
            b?.providerId ?: Cfg.providerId,
            b?.baseUrl ?: Cfg.baseUrl,
            key,
            b?.model ?: Cfg.model,
            b?.protocol ?: Cfg.modelProtocol,
            false,
            pid.ifEmpty { Cfg.profileId },
            rate,
        )
    }

    private data class Endpoint(
        val providerId: String,
        val baseUrl: String,
        val key: String,
        val model: String,
        val protocol: String,
        val pinned: Boolean,
        val profileId: String = "",
        val rate: RateSpec = RateSpec.NONE,
    )

    private suspend fun ask(msgs: JSONArray, defs: JSONArray?, preset: AgentPreset?): JSONObject {
        val ep = endpointFor(preset)
        val think = ep.pinned && pinnedThink(preset)
        val client =
            LlmClient(
                ep.baseUrl,
                ep.key,
                Providers.byId(ep.providerId).auth,
                protocol = ep.protocol,
            )
        val runCtx = currentCoroutineContext()
        val permit =
            RateLimit.await(
                RateLimit.keyOf(ep.profileId, ep.model),
                ep.rate,
                RateLimit.estimate(msgs),
            ) {
                !runCtx.isActive
            }
        val t0 = System.currentTimeMillis()
        val resp =
            try {
                withContext(Dispatchers.IO) {
                    client.chat(
                        ep.model,
                        msgs,
                        tempFor(preset),
                        think,
                        effortFor(preset),
                        Agent.subBackend()?.extraParams ?: Cfg.extraParams,
                        defs,
                    )
                }
            } catch (t: Throwable) {
                RateLimit.settle(permit, 0)
                if (t !is kotlinx.coroutines.CancellationException) {
                    b.ai.core.data.usage.UsageLog.fail(
                        Providers.byId(ep.providerId).name,
                        ep.model,
                        "",
                        "sub",
                        t0,
                    )
                }
                throw t
            }
        RateLimit.settle(permit, RateLimit.tokensOf(resp))
        b.ai.core.data.usage.UsageLog.fromResp(
            resp,
            Providers.byId(ep.providerId).name,
            ep.model,
            "",
            "sub",
            t0,
        )
        return resp
    }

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
    }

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
    }
}