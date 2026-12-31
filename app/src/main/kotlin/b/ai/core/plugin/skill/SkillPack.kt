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

package b.ai.core.plugin.skill

import android.content.Context
import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.io.Paths
import b.ai.core.misc.state.MainState
import b.ai.native.script.Dsl
import b.ai.net.api.llm.text
import java.io.File
import org.json.JSONArray
import org.json.JSONObject

data class SkillFn(
    val skill: String,
    val name: String,
    val kind: String,
    val desc: String,
    val params: Map<String, String>,
    val file: String,
    val body: String,
    val bad: String = "",
)

data class SkillPack(
    val id: String,
    val name: String,
    val desc: String,
    val readme: String,
    val funcs: List<SkillFn>,
    val dir: String,
    val on: Boolean,
)

object SkillPacks {
    private val cache = MainState<List<SkillPack>>(emptyList())

    val packs: List<SkillPack>
        get() = cache.value

    val funcs: List<SkillFn>
        get() = cache.value.filter { it.on }.flatMap { it.funcs }.filter { it.bad.isEmpty() }

    fun reload(c: Context) {
        seed(c)
        val out = ArrayList<SkillPack>()
        runCatching {
            Paths.skillRoot()
                .listFiles()
                ?.sortedBy { it.name }
                ?.forEach { d ->
                    if (d.isDirectory) loadDir(d)?.let { out.add(it) }
                }
        }
        runCatching {
            Skills.list.forEach { s ->
                if (out.any { it.id == s.id }) return@forEach
                out.add(SkillPack(s.id, s.name, s.desc, s.body, emptyList(), "", s.on))
            }
        }
        cache.value = out
    }

    private fun loadDir(d: File): SkillPack? {
        val jf = File(d, "skill.json")
        if (!jf.isFile) return loadMd(d)
        val o = runCatching { JSONObject(jf.readText()) }.getOrNull() ?: return null
        val id = o.optString("id").trim().ifBlank { d.name }
        val ver = o.optInt("dsl", 1)
        val readme = runCatching { File(d, "README.md").readText() }.getOrDefault("")
        val fnDir = File(d, "function")
        val list = ArrayList<SkillFn>()
        val arr = o.optJSONArray("funcs") ?: JSONArray()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i) ?: continue
            val name = f.optString("name").trim()
            if (name.isEmpty()) continue
            val kind = f.optString("kind").trim().ifEmpty { "cmd" }
            val file = f.optString("file").trim().ifEmpty { "$name.js" }
            val params = LinkedHashMap<String, String>()
            f.optJSONObject("params")?.let { p ->
                p.keys().forEach { k -> params[k] = p.optString(k) }
            }
            val body = runCatching { File(fnDir, file).readText() }.getOrNull()
            val bad =
                when {
                    ver != 1 -> "不支持的 dsl 版本 $ver"
                    body == null -> "缺 function/$file"
                    else -> Dsl.lint(body, kind, params).orEmpty()
                }
            list.add(
                SkillFn(id, name, kind, f.optString("desc"), params, file, body.orEmpty(), bad),
            )
        }
        return SkillPack(
            id,
            o.optString("name").trim().ifBlank { id },
            o.optString("desc"),
            readme,
            list,
            d.absolutePath,
            true,
        )
    }

    private fun loadMd(d: File): SkillPack? {
        val mf = File(d, "SKILL.md")
        if (!mf.isFile) return null
        val raw = runCatching { mf.readText() }.getOrNull() ?: return null
        val (meta, body) = front(raw)
        val name = meta["name"]?.trim().orEmpty().ifBlank { d.name }
        return SkillPack(
            d.name,
            name,
            meta["description"]?.trim().orEmpty(),
            body.trim(),
            emptyList(),
            d.absolutePath,
            true,
        )
    }

    private fun front(raw: String): Pair<Map<String, String>, String> {
        val text = raw.removePrefix("\uFEFF")
        val lines = text.split("\n")
        if (lines.firstOrNull()?.trim() != "---") return emptyMap<String, String>() to text
        val map = LinkedHashMap<String, String>()
        var i = 1
        var key = ""
        val folded = StringBuilder()
        fun flush() {
            if (key.isNotEmpty() && folded.isNotEmpty()) map[key] = folded.toString().trim()
            key = ""
            folded.setLength(0)
        }
        while (i < lines.size) {
            val l = lines[i]
            if (l.trim() == "---") break
            if (l.startsWith(" ") || l.startsWith("\t")) {
                if (key.isNotEmpty()) {
                    if (folded.isNotEmpty()) folded.append(' ')
                    folded.append(l.trim())
                }
                i++
                continue
            }
            flush()
            val c = l.indexOf(':')
            if (c > 0) {
                val k = l.substring(0, c).trim().lowercase()
                val v = l.substring(c + 1).trim()
                when {
                    v == ">" || v == "|" || v == ">-" || v == "|-" -> key = k
                    v.length >= 2 &&
                        ((v.startsWith("\"") && v.endsWith("\"")) ||
                            (v.startsWith("'") && v.endsWith("'"))) ->
                        map[k] = v.substring(1, v.length - 1)
                    else -> map[k] = v
                }
            }
            i++
        }
        flush()
        val body = if (i < lines.size) lines.drop(i + 1).joinToString("\n") else ""
        return map to body
    }

    fun pack(key: String): SkillPack? {
        val k = key.trim()
        if (k.isEmpty()) return null
        return cache.value.firstOrNull { it.id == k }
            ?: cache.value.firstOrNull { it.name == k }
            ?: cache.value.firstOrNull { it.id.equals(k, true) || it.name.equals(k, true) }
    }

    fun find(tool: String): SkillFn? = funcs.firstOrNull { it.name == tool }

    fun prompt(): String {
        val on =
            cache.value.filter {
                it.on && (it.funcs.isNotEmpty() || it.readme.isNotBlank() || it.desc.isNotBlank())
            }
        if (on.isEmpty()) return ""

        val head = PromptI18n.pick("skill.head")
        return buildString {
            append(head).append("\n")
            val unnamed = PromptI18n.pick("skill.unnamed")
            val bad = PromptI18n.pick("skill.bad")
            val badWrap = PromptI18n.pick("skill.badWrap")
            on.forEach { p ->
                append("- ").append(p.id).append(" \u2014 ").append(p.name.ifBlank { unnamed })
                if (p.desc.isNotBlank()) append(PromptI18n.pick("sep.colon")).append(p.desc)
                val fns =
                    p.funcs.joinToString(PromptI18n.pick("sep.comma")) {
                        if (it.bad.isEmpty()) it.name
                        else it.name + PromptI18n.render(badWrap, mapOf("bad" to bad))
                    }
                if (fns.isNotEmpty()) {
                    append(PromptI18n.pick("skill.fns"))
                        .append(fns)
                        .append(PromptI18n.pick("skill.fnsEnd"))
                }
                append("\n")
            }
        }
            .trim()
    }

    fun broken(): List<SkillFn> = cache.value.flatMap { it.funcs }.filter { it.bad.isNotEmpty() }

    fun secretsOf(body: String): List<String> {
        val head = '$' + "secret."
        val out = LinkedHashSet<String>()
        var i = body.indexOf(head)
        while (i >= 0) {
            var j = i + head.length
            val sb = StringBuilder()
            while (j < body.length && (body[j].isLetterOrDigit() || body[j] == '_')) {
                sb.append(body[j])
                j++
            }
            if (sb.isNotEmpty()) out.add(sb.toString())
            i = body.indexOf(head, j)
        }
        return out.toList()
    }

    private fun seed(c: Context) {
        val am = c.assets
        val names = runCatching { am.list("skills")?.toList() }.getOrNull() ?: return
        val root = Paths.skillRoot()
        names.forEach { n ->
            val dst = File(root, n)
            if (!dst.exists()) {
                runCatching { copyRes(am, "skills/$n", dst) }
                return@forEach
            }

            val md = File(dst, "SKILL.md")
            if (!md.exists()) runCatching { copyRes(am, "skills/$n/SKILL.md", md) }
        }
    }

    private fun copyRes(am: android.content.res.AssetManager, from: String, to: File) {
        val kids = runCatching { am.list(from) }.getOrNull().orEmpty()
        if (kids.isEmpty()) {
            to.parentFile?.mkdirs()
            am.open(from).use { i -> to.outputStream().use { o -> i.copyTo(o) } }
            return
        }
        to.mkdirs()
        kids.forEach { k -> copyRes(am, "$from/$k", File(to, k)) }
    }
}
