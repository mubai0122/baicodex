/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Run history for scheduled tasks and workflows: every finished run keeps its final report on
 * disk so the user can read the result after the notification is gone.
 */

package b.ai.core.task.alarm

import b.ai.core.cfg.io.Paths
import org.json.JSONObject
import java.io.File

/** One finished run: at = finish time, ok = success, title = short subject, text = full report. */
data class Run(
    val at: Long,
    val ok: Boolean,
    val title: String,
    val text: String
) //one run entry

/**
 * Append-only run history. One JSON-lines file per owner (task / flow id) under baicode/runs,
 * capped to [MAX] newest entries, oldest lines trimmed on write. Never throws.
 */
object Runs {
    const val TASK = "task"
    const val FLOW = "flow"

    /** How many runs to keep per owner. */
    private const val MAX = 30

    /** Hard cap on stored report length: a huge step report must not bloat the file. */
    private const val MAX_TEXT = 6000

    /** Per-owner history file: ids are UUIDs, so the name stays filesystem safe. */
    private fun file(kind: String, owner: String): File =
        File(Paths.dir("runs"), kind + "-" + owner.filter { it.isLetterOrDigit() || it == '-' } + ".jsonl")

    /** Record one finished run; silent on any IO problem. */
    fun add(kind: String, owner: String, ok: Boolean, title: String, text: String) {
        if (owner.isBlank()) return
        runCatching {
            val f = file(kind, owner)
            f.parentFile?.mkdirs()
            val line = JSONObject()
                .put("at", System.currentTimeMillis())
                .put("ok", ok)
                .put("title", title.take(120))
                .put("text", text.take(MAX_TEXT))
                .toString()
            val old = if (f.isFile) f.readLines().filter { it.isNotBlank() } else emptyList()
            f.writeText((old + line).takeLast(MAX).joinToString("\n"))
        }
    } //append one run

    /** Newest first. */
    fun list(kind: String, owner: String): List<Run> {
        if (owner.isBlank()) return emptyList()
        val f = file(kind, owner)
        if (!f.isFile) return emptyList()
        val out = ArrayList<Run>()
        runCatching {
            f.forEachLine { l ->
                if (l.isBlank()) return@forEachLine
                val o = runCatching { JSONObject(l) }.getOrNull() ?: return@forEachLine
                out.add(
                    Run(
                        at = o.optLong("at", 0L),
                        ok = o.optBoolean("ok", true),
                        title = o.optString("title"),
                        text = o.optString("text")
                    )
                )
            }
        }
        return out.asReversed()
    } //read history

    /** Drop every record of one owner (called when the task or flow is deleted). */
    fun clear(kind: String, owner: String) {
        runCatching { file(kind, owner).delete() }
    } //wipe one owner
} //run history

/**
 * Bridge between a scheduled task and the agent turn it starts: the alarm receiver marks the task
 * as pending, Agent.finish() hands back the final reply, and it lands in [Runs] plus a完成通知.
 */
object PendingRun {
    /** Task id whose agent turn is running right now; null when nothing is pending. */
    @Volatile
    private var taskId: String? = null

    /** Called by the alarm receiver right before Agent.send(). */
    fun begin(id: String) {
        taskId = id
    } //mark pending

    /** Called by Agent.finish(); ok = the last assistant message is not an error. */
    fun collect(text: String, ok: Boolean) {
        val id = taskId ?: return
        taskId = null
        val task = Schedules.byId(id)
        val body = text.trim().ifBlank { "（这一轮没有产生回复）" }
        Runs.add(Runs.TASK, id, ok, task?.prompt?.replace("\n", " ")?.take(40) ?: "定时任务", body)
        runCatching { b.ai.device.sys.alarm.Alarms.notifyTaskDone(id, task, ok, body) }
    } //land the result
} //pending task bridge