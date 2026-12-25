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

import android.content.Context
import b.ai.core.cfg.io.Prefs
import b.ai.core.misc.state.MainState
import b.ai.core.task.alarm.Runs
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class FlowStep(
    val title: String,
    val task: String,
    val retry: Int = 1,
    val onFail: String = "stop",
) {
    val retries: Int
        get() = retry.coerceIn(0, 3)

    val skip: Boolean
        get() = onFail.equals("skip", true)
}

data class Flow(
    val id: String,
    val name: String,
    val steps: List<FlowStep>,
    val at: Long = 0L,
    val daily: Boolean = false,
    val auto: Boolean = true,
    val on: Boolean = true,
    val lastAt: Long = 0L,
    val lastOk: Boolean = true,
    val lastNote: String = "",
)

object Flows {
    const val MAX_STEPS = 12

    private val cache = MainState<List<Flow>>(emptyList())
    private var sp: Prefs? = null

    val list: List<Flow>
        get() = cache.value

    val active: List<Flow>
        get() = cache.value.filter { it.on && it.at > 0L && it.steps.isNotEmpty() }

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        cache.value = runCatching { parse(p.getString("flows", "")) }.getOrDefault(emptyList())
    }

    private fun parse(raw: String?): List<Flow> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length())
            .map { i ->
                val o = arr.optJSONObject(i) ?: JSONObject()
                Flow(
                    id = o.optString("id"),
                    name = o.optString("name"),
                    steps = stepsFrom(o.optJSONArray("steps")),
                    at = o.optLong("at", 0L),
                    daily = o.optBoolean("daily", false),
                    auto = o.optBoolean("auto", true),
                    on = o.optBoolean("on", true),
                    lastAt = o.optLong("lastAt", 0L),
                    lastOk = o.optBoolean("lastOk", true),
                    lastNote = o.optString("lastNote"),
                )
            }
            .filter { it.id.isNotBlank() && it.steps.isNotEmpty() }
    }

    fun stepsFrom(arr: JSONArray?): List<FlowStep> {
        if (arr == null) return emptyList()
        val out = ArrayList<FlowStep>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i)
            if (o != null) {
                val task = o.optString("task").trim()
                if (task.isEmpty()) continue
                out.add(
                    FlowStep(
                        title = o.optString("title").trim().ifBlank { "步骤" + (out.size + 1) },
                        task = task,
                        retry = o.optInt("retry", 1),
                        onFail =
                            o.optString("on_fail")
                                .trim()
                                .ifBlank { o.optString("onFail") }
                                .ifBlank { "stop" },
                    ),
                )
            } else {
                val s = arr.optString(i).trim()
                if (s.isNotEmpty()) out.add(FlowStep("步骤" + (out.size + 1), s))
            }
        }
        return out.take(MAX_STEPS)
    }

    private fun save() {
        val arr = JSONArray()
        cache.value.forEach { f ->
            val steps = JSONArray()
            f.steps.forEach { s ->
                steps.put(
                    JSONObject()
                        .put("title", s.title)
                        .put("task", s.task)
                        .put("retry", s.retry)
                        .put("onFail", s.onFail),
                )
            }
            arr.put(
                JSONObject()
                    .put("id", f.id)
                    .put("name", f.name)
                    .put("steps", steps)
                    .put("at", f.at)
                    .put("daily", f.daily)
                    .put("auto", f.auto)
                    .put("on", f.on)
                    .put("lastAt", f.lastAt)
                    .put("lastOk", f.lastOk)
                    .put("lastNote", f.lastNote),
            )
        }
        sp?.edit()?.putString("flows", arr.toString())?.apply()
    }

    fun byId(id: String): Flow? = cache.value.firstOrNull { it.id == id }

    fun add(name: String, steps: List<FlowStep>, at: Long, daily: Boolean, auto: Boolean): Flow {
        val f =
            Flow(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifBlank { "工作流" },
                steps = steps.take(MAX_STEPS),
                at = at,
                daily = daily,
                auto = auto,
                on = true,
            )
        cache.value = cache.value + f
        save()
        return f
    }

    fun update(f: Flow) {
        cache.value =
            cache.value.map { if (it.id == f.id) f.copy(steps = f.steps.take(MAX_STEPS)) else it }
        save()
    }

    fun remove(id: String) {
        cache.value = cache.value.filterNot { it.id == id }
        save()
        Runs.clear(Runs.FLOW, id)
    }

    fun toggle(id: String, on: Boolean) {
        cache.value = cache.value.map { if (it.id == id) it.copy(on = on) else it }
        save()
    }

    fun touch(id: String, at: Long) {
        cache.value = cache.value.map { if (it.id == id) it.copy(at = at) else it }
        save()
    }

    fun mark(id: String, ok: Boolean, note: String) {
        if (id.isBlank()) return
        val now = System.currentTimeMillis()
        cache.value =
            cache.value.map {
                if (it.id == id) it.copy(lastAt = now, lastOk = ok, lastNote = note.take(200))
                else it
            }
        save()
    }
}
