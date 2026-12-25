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

package b.ai.core.task.hook

import android.content.Context
import b.ai.core.cfg.io.Prefs
import b.ai.core.misc.state.MainState
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class NoteTrigger(
    val id: String,
    val app: String,
    val keyword: String,
    val prompt: String,
    val on: Boolean,
    val lastAt: Long,
)

object Triggers {
    private const val GAP = 60_000L

    private val cache = MainState<List<NoteTrigger>>(emptyList())
    private var sp: Prefs? = null

    val list: List<NoteTrigger>
        get() = cache.value

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        cache.value =
            runCatching { parse(p.getString("note_triggers", "")) }.getOrDefault(emptyList())
    }

    private fun parse(raw: String?): List<NoteTrigger> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length())
            .map { i ->
                val o = arr.optJSONObject(i) ?: JSONObject()
                NoteTrigger(
                    id = o.optString("id"),
                    app = o.optString("app"),
                    keyword = o.optString("keyword"),
                    prompt = o.optString("prompt"),
                    on = o.optBoolean("on", true),
                    lastAt = o.optLong("lastAt", 0L),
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
                    .put("app", t.app)
                    .put("keyword", t.keyword)
                    .put("prompt", t.prompt)
                    .put("on", t.on)
                    .put("lastAt", t.lastAt),
            )
        }
        sp?.edit()?.putString("note_triggers", arr.toString())?.apply()
    }

    fun add(app: String, keyword: String, prompt: String): NoteTrigger {
        val t =
            NoteTrigger(
                id = UUID.randomUUID().toString(),
                app = app.trim(),
                keyword = keyword.trim(),
                prompt = prompt.trim(),
                on = true,
                lastAt = 0L,
            )
        cache.value = cache.value + t
        save()
        return t
    }

    fun remove(id: String) {
        cache.value = cache.value.filterNot { it.id == id }
        save()
    }

    fun toggle(id: String, on: Boolean) {
        cache.value = cache.value.map { if (it.id == id) it.copy(on = on) else it }
        save()
    }

    fun match(
        pkg: String,
        app: String,
        title: String,
        body: String = "",
        now: Long = System.currentTimeMillis(),
    ): NoteTrigger? {
        val hit =
            cache.value.firstOrNull { t ->
                t.on &&
                    t.prompt.isNotBlank() &&
                    (t.app.isBlank() || t.app.equals(pkg, true) || app.contains(t.app, true)) &&
                    (t.keyword.isBlank() ||
                        title.contains(t.keyword, true) ||
                        body.contains(t.keyword, true))
            } ?: return null
        if (now - hit.lastAt < GAP) return null
        cache.value = cache.value.map { if (it.id == hit.id) it.copy(lastAt = now) else it }
        save()
        return hit
    }
}
