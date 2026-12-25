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

package b.ai.core.task.alarm

import b.ai.core.cfg.io.Paths
import java.io.File
import org.json.JSONObject

data class Run(
    val at: Long,
    val ok: Boolean,
    val title: String,
    val text: String,
)

object Runs {
    const val TASK = "task"
    const val FLOW = "flow"

    private const val MAX = 30

    private const val MAX_TEXT = 6000

    private fun file(kind: String, owner: String): File =
        File(
            Paths.dir("runs"),
            kind + "-" + owner.filter { it.isLetterOrDigit() || it == '-' } + ".jsonl",
        )

    fun add(kind: String, owner: String, ok: Boolean, title: String, text: String) {
        if (owner.isBlank()) return
        runCatching {
            val f = file(kind, owner)
            f.parentFile?.mkdirs()
            val line =
                JSONObject()
                    .put("at", System.currentTimeMillis())
                    .put("ok", ok)
                    .put("title", title.take(120))
                    .put("text", text.take(MAX_TEXT))
                    .toString()
            val old = if (f.isFile) f.readLines().filter { it.isNotBlank() } else emptyList()
            f.writeText((old + line).takeLast(MAX).joinToString("\n"))
        }
    }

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
                        text = o.optString("text"),
                    ),
                )
            }
        }
        return out.asReversed()
    }

    fun clear(kind: String, owner: String) {
        runCatching { file(kind, owner).delete() }
    }
}

object PendingRun {

    @Volatile private var taskId: String? = null

    fun begin(id: String) {
        taskId = id
    }

    fun collect(text: String, ok: Boolean) {
        val id = taskId ?: return
        taskId = null
        val task = Schedules.byId(id)
        val body = text.trim().ifBlank { "（这一轮没有产生回复）" }
        Runs.add(Runs.TASK, id, ok, task?.prompt?.replace("\n", " ")?.take(40) ?: "定时任务", body)
        runCatching { b.ai.device.sys.alarm.Alarms.notifyTaskDone(id, task, ok, body) }
    }
}
