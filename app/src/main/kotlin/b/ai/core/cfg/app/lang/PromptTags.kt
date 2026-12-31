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

package b.ai.core.cfg.app.lang

import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.io.Store
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

object PromptTags {
    data class Tag(val id: String, val name: String, val body: String, val on: Boolean = false)

    private const val FILE = "prompt_tags.json"
    private var cache: List<Tag>? = null

    fun list(): List<Tag> {
        val c = cache
        if (c != null) return c
        val l = load()
        cache = l
        return l
    }

    fun on(): List<Tag> = list().filter { it.on && it.body.isNotBlank() }

    fun prompt(): String {
        val l = on()
        if (l.isEmpty()) return ""
        return buildString {
            append(PromptI18n.pick("tag.head")).append("\n")
            val unnamed = PromptI18n.pick("tag.unnamed")
            l.forEach {
                append("- ")
                    .append(it.name.ifBlank { unnamed })
                    .append(PromptI18n.pick("sep.colon"))
                    .append(it.body.trim())
                    .append("\n")
            }
        }
            .trim()
    }

    fun add(name: String, body: String): Tag {
        val t = Tag(UUID.randomUUID().toString(), name.trim().ifBlank { "未命名片段" }, body.trim())
        cache = list() + t
        save()
        return t
    }

    fun update(t: Tag) {
        cache =
            list().map {
                if (it.id == t.id)
                    t.copy(name = t.name.trim().ifBlank { "未命名片段" }, body = t.body.trim())
                else it
            }
        save()
    }

    fun remove(id: String) {
        cache = list().filterNot { it.id == id }
        save()
    }

    fun setOn(id: String, on: Boolean) {
        cache = list().map { if (it.id == id) it.copy(on = on) else it }
        save()
    }

    private fun load(): List<Tag> {
        val raw = Store.read(FILE) ?: return emptyList()
        return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val id = o.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val name = o.optString("name")
                    val body = o.optString("body")

                    if (name.isBlank() && body.isBlank()) return@mapNotNull null
                    Tag(id, name, body, o.optBoolean("on"))
                }
            }
            .getOrDefault(emptyList())
    }

    private fun save() {
        val arr = JSONArray()
        list().forEach { t ->
            arr.put(
                JSONObject()
                    .put("id", t.id)
                    .put("name", t.name)
                    .put("body", t.body)
                    .put("on", t.on),
            )
        }
        Store.why(FILE, arr.toString(2))
    }
}
