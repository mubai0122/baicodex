/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.flow

import b.ai.agent.run.Agent
import b.ai.agent.sub.SubAgents
import b.ai.agent.sub.SubOut
import b.ai.agent.sub.SubTask
import b.ai.core.task.alarm.Runs
import b.ai.device.sys.alarm.Alarms
import b.ai.net.api.llm.text
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject

data class StepOut(
    val title: String,
    val ok: Boolean,
    val text: String,
    val tries: Int,
    val skipped: Boolean = false,
)

data class FlowOut(val ok: Boolean, val text: String, val steps: List<StepOut>)

object FlowRunner {
    private const val CONFIRM_MS = 180_000L

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    suspend fun run(
        flow: Flow,
        onStatus: (String) -> Unit,
        confirm: suspend (name: String, args: JSONObject, callId: String) -> Boolean,
    ): FlowOut {
        val outs = ArrayList<StepOut>()
        val steps = flow.steps.take(Flows.MAX_STEPS)
        val total = steps.size
        var stop = false
        steps.forEachIndexed { i, s ->
            if (stop) {
                outs.add(StepOut(s.title, false, "前面有步骤失败且策略是「停住」，这一步没有执行。", 0, true))
                return@forEachIndexed
            }
            onStatus("工作流「${flow.name}」第 ${i + 1}/$total 步：" + s.title.take(16))
            val r = step(s, onStatus, confirm)
            outs.add(r)
            if (!r.ok && !s.skip) stop = true
        }
        return render(flow, outs)
    }

    fun launch(flow: Flow) {
        scope.launch {
            val out = runCatching {
                run(
                    flow,
                    { s -> b.ai.device.sys.alarm.Alarms.notifyFlowText(flow, s) },
                    { n, a, id ->
                        withTimeoutOrNull(CONFIRM_MS) { Agent.confirmFromSub(n, a, id) } ?: false
                    },
                )
            }
                .getOrElse {
                    FlowOut(false, "工作流出错：" + (it.message ?: it.javaClass.simpleName), emptyList())
                }
            runCatching { Runs.add(Runs.FLOW, flow.id, out.ok, flow.name, out.text) }
            runCatching { Flows.mark(flow.id, out.ok, out.text) }
            runCatching { b.ai.device.sys.alarm.Alarms.notifyFlowDone(flow, out.ok, out.text) }
        }
    }

    private suspend fun step(
        s: FlowStep,
        onStatus: (String) -> Unit,
        confirm: suspend (name: String, args: JSONObject, callId: String) -> Boolean,
    ): StepOut {
        var tries = 0
        var last: SubOut? = null
        while (tries <= s.retries) {
            tries++
            val out =
                try {
                    SubAgents.runOne(SubTask(s.title, s.task), confirm)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Throwable) {
                    SubOut(s.title, false, "出错：" + (e.message ?: e.javaClass.simpleName), 0)
                }
            last = out
            if (out.ok) return StepOut(s.title, true, out.text, tries)
            if (tries <= s.retries) {
                onStatus("「${s.title.take(12)}」失败，第 $tries 次重试")
                delay(900L * tries)
            }
        }
        return StepOut(s.title, false, last?.text.orEmpty().ifBlank { "（没有拿到结论）" }, tries)
    }

    fun render(flow: Flow, outs: List<StepOut>): FlowOut {
        val failed = outs.count { !it.ok && !it.skipped }
        val skipped = outs.count { it.skipped }
        val ok = failed == 0
        val sb = StringBuilder()
        sb.append("工作流「").append(flow.name).append("」：共 ").append(outs.size).append(" 步")
        if (failed > 0) sb.append("，失败 ").append(failed).append(" 步")
        if (skipped > 0) sb.append("，跳过 ").append(skipped).append(" 步")
        if (ok) sb.append("，全部通过")
        sb.append('\n')
        outs.forEachIndexed { i, o ->
            sb.append("\n## ").append(i + 1).append(". ").append(o.title.ifBlank { "步骤" })
            if (o.skipped) sb.append("（跳过）") else if (!o.ok) sb.append("（失败）")
            if (o.tries > 1) sb.append("（试了 ").append(o.tries).append(" 次）")
            sb.append('\n').append(o.text.trim()).append('\n')
        }
        return FlowOut(ok, sb.toString().trim(), outs)
    }

    fun launchManual(flow: Flow, done: (FlowOut) -> Unit) {
        scope.launch {
            val out = runCatching {
                run(
                    flow,
                    { _ -> },
                    { n, a, id ->
                        withTimeoutOrNull(CONFIRM_MS * 3) { Agent.confirmFromSub(n, a, id) }
                            ?: false
                    },
                )
            }
                .getOrElse {
                    FlowOut(false, "工作流出错：" + (it.message ?: it.javaClass.simpleName), emptyList())
                }
            runCatching { Runs.add(Runs.FLOW, flow.id, out.ok, flow.name, out.text) }
            runCatching { Flows.mark(flow.id, out.ok, out.text) }
            withContext(Dispatchers.Main) { runCatching { done(out) } }
        }
    }
}
