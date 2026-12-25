/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.task.alarm

import android.content.Context
import b.ai.core.cfg.io.Prefs
import b.ai.core.misc.state.MainState
import java.util.Calendar
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class Task(
    val id: String,
    val prompt: String,
    val at: Long,
    val daily: Boolean,
    val auto: Boolean,
    val on: Boolean,
)

object Schedules {
    private val cache = MainState<List<Task>>(emptyList())
    private var sp: Prefs? = null

    val list: List<Task>
        get() = cache.value

    val active: List<Task>
        get() = cache.value.filter { it.on && it.at > 0L }

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        cache.value = runCatching { parse(p.getString("tasks", "")) }.getOrDefault(emptyList())
    }

    private fun parse(raw: String?): List<Task> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length())
            .map { i ->
                val o = arr.optJSONObject(i) ?: JSONObject()
                Task(
                    id = o.optString("id"),
                    prompt = o.optString("prompt"),
                    at = o.optLong("at", 0L),
                    daily = o.optBoolean("daily", false),
                    auto = o.optBoolean("auto", true),
                    on = o.optBoolean("on", true),
                )
            }
            .filter { it.id.isNotBlank() && it.prompt.isNotBlank() }
    }

    private fun save() {
        val arr = JSONArray()
        cache.value.forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("prompt", t.prompt)
                    .put("at", t.at)
                    .put("daily", t.daily)
                    .put("auto", t.auto)
                    .put("on", t.on),
            )
        }
        sp?.edit()?.putString("tasks", arr.toString())?.apply()
    }

    fun byId(id: String): Task? = cache.value.firstOrNull { it.id == id }

    fun add(prompt: String, at: Long, daily: Boolean, auto: Boolean): Task {
        val t =
            Task(
                id = UUID.randomUUID().toString(),
                prompt = prompt.trim(),
                at = at,
                daily = daily,
                auto = auto,
                on = true,
            )
        cache.value = cache.value + t
        save()
        return t
    }

    fun remove(id: String) {
        cache.value = cache.value.filterNot { it.id == id }
        save()
        Runs.clear(Runs.TASK, id)
    }

    fun toggle(id: String, on: Boolean) {
        cache.value = cache.value.map { if (it.id == id) it.copy(on = on) else it }
        save()
    }

    fun touch(id: String, at: Long) {
        cache.value = cache.value.map { if (it.id == id) it.copy(at = at) else it }
        save()
    }

    fun rollForward(at: Long, daily: Boolean, now: Long): Long {
        if (!daily) return at
        var t = at
        val cal = Calendar.getInstance()
        var guard = 0
        while (t <= now && guard < 400) {
            cal.timeInMillis = t
            cal.add(Calendar.DAY_OF_YEAR, 1)
            t = cal.timeInMillis
            guard++
        }
        return t
    }
}
