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

package b.ai.core.cfg.emoji

import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.io.Paths
import b.ai.core.cfg.io.Store
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

object Emojis {

    data class Item(
        val group: String,
        val name: String,
        val emoji: String = "",
        val file: String = "",
    )

    sealed class Seg {
        data class Txt(val text: String) : Seg()

        data class Pic(val item: Item) : Seg()
    }

    private const val INDEX = "emoji_index.json"
    private const val DIR = "emoji"
    private val MARK = Regex("\\[e:([^\\]]{1,24})\\]")

    private val BUILTIN: List<Item> =
        listOf(
            Item("情绪", "开心", "😄"),
            Item("情绪", "难过", "😢"),
            Item("情绪", "生气", "😠"),
            Item("情绪", "惊讶", "😮"),
            Item("情绪", "无语", "😑"),
            Item("情绪", "害羞", "😳"),
            Item("情绪", "偷笑", "🤭"),
            Item("情绪", "困", "😪"),
            Item("动作", "点赞", "👍"),
            Item("动作", "鼓掌", "👏"),
            Item("动作", "加油", "💪"),
            Item("动作", "思考", "🤔"),
            Item("动作", "ok", "👌"),
            Item("动作", "握手", "🤝"),
            Item("动作", "敬礼", "🫡"),
            Item("动作", "吃瓜", "🍉"),
            Item("形象", "狗头", "🐶"),
            Item("形象", "柴犬", "🐕"),
            Item("形象", "猫", "🐱"),
            Item("形象", "熊猫", "🐼"),
            Item("形象", "玫瑰", "🌹"),
            Item("形象", "爱心", "❤️"),
            Item("形象", "烟花", "🎆"),
            Item("形象", "火", "🔥"),
        )

    private var custom: List<Item>? = null

    fun dir(): File = Paths.dir(DIR)

    private fun customList(): List<Item> {
        val c = custom
        if (c != null) return c
        val l = load()
        custom = l
        return l
    }

    private fun merged(): List<Item> {
        val cust = customList()
        val over = cust.associateBy { it.name }
        val out = ArrayList<Item>()
        BUILTIN.forEach { b -> out.add(over[b.name] ?: b) }

        cust.forEach { if (BUILTIN.none { b -> b.name == it.name }) out.add(it) }
        return out
    }

    fun all(): List<Item> = merged()

    fun groups(): List<Pair<String, List<Item>>> {
        val order = ArrayList<String>()
        BUILTIN.forEach { if (it.group !in order) order.add(it.group) }
        merged().forEach { if (it.group !in order) order.add(it.group) }
        return order
            .map { g -> g to merged().filter { it.group == g } }
            .filter { it.second.isNotEmpty() }
    }

    fun find(name: String): Item? =
        merged().firstOrNull { it.name == name && (it.emoji.isNotBlank() || it.file.isNotBlank()) }

    fun upsert(group: String, name: String, emoji: String, file: String) {
        val g = group.trim().ifBlank { "自定义" }
        val n =
            name.trim().ifBlank {
                return
            }
        val cur = customList().filterNot { it.name == n }
        custom = cur + Item(g, n, emoji.trim(), file)
        save()
    }

    fun setImage(name: String, file: String) {
        val it0 = merged().firstOrNull { it.name == name } ?: return
        upsert(it0.group, it0.name, if (file.isBlank()) it0.emoji else "", file)
    }

    fun remove(name: String) {
        val hit = merged().firstOrNull { it.name == name } ?: return
        val isBuiltin = BUILTIN.any { it.name == name }
        val rest = customList().filterNot { it.name == name }
        custom = if (isBuiltin) rest + Item(hit.group, name, "", "") else rest
        fileOf(hit).takeIf { it.isNotBlank() }?.let { runCatching { File(it).delete() } }
        save()
    }

    fun reset() {
        customList().forEach { i ->
            i.file.takeIf { it.isNotBlank() }?.let { runCatching { File(it).delete() } }
        }
        custom = emptyList()
        runCatching { dir().listFiles()?.forEach { it.delete() } }
        save()
    }

    fun split(text: String): List<Seg> {
        if (!text.contains("[e:")) return listOf(Seg.Txt(text))
        val out = ArrayList<Seg>()
        var last = 0
        MARK.findAll(text).forEach { m ->
            val item = find(m.groupValues[1].trim())
            if (item == null) return@forEach
            if (m.range.first > last) out.add(Seg.Txt(text.substring(last, m.range.first)))
            out.add(Seg.Pic(item))
            last = m.range.last + 1
        }
        if (last < text.length) out.add(Seg.Txt(text.substring(last)))
        if (out.isEmpty()) return listOf(Seg.Txt(text))
        return out
    }

    fun fileOf(i: Item): String = i.file

    fun prompt(): String {
        val names =
            all()
                .filter { it.emoji.isNotBlank() || it.file.isNotBlank() }
                .joinToString(" / ") { it.name }
        if (names.isBlank()) return ""
        val body =
            PromptI18n.render(
                PromptI18n.pick("emoji.body"),
                mapOf("names" to names),
            )
        return body + "\n"
    }

    private fun load(): List<Item> {
        val raw = Store.read(INDEX) ?: return emptyList()
        return runCatching {
                val arr = JSONArray(raw)
                (0 until arr.length()).mapNotNull { i ->
                    val o = arr.optJSONObject(i) ?: return@mapNotNull null
                    val name = o.optString("name").trim()
                    if (name.isBlank()) return@mapNotNull null
                    Item(
                        o.optString("group").ifBlank { "自定义" },
                        name,
                        o.optString("emoji"),
                        o.optString("file"),
                    )
                }
            }
            .getOrDefault(emptyList())
    }

    private fun save() {
        val arr = JSONArray()
        customList().forEach { i ->
            arr.put(
                JSONObject()
                    .put("group", i.group)
                    .put("name", i.name)
                    .put("emoji", i.emoji)
                    .put("file", i.file),
            )
        }
        Store.why(INDEX, arr.toString(2))
    }

    fun importImage(bytes: ByteArray, name: String): String {
        val d = dir()
        if (!d.isDirectory && !d.mkdirs()) return ""
        val f = File(d, "e_" + Integer.toHexString(name.hashCode()) + ".png")
        return if (runCatching { f.writeBytes(bytes) }.isSuccess) f.absolutePath else ""
    }

    fun groupNames(): List<String> = groups().map { it.first }
}
