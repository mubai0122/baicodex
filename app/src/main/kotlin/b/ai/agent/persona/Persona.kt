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

package b.ai.agent.persona

import android.content.Context
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Prefs
import b.ai.core.cfg.io.Store
import b.ai.core.misc.state.MainState
import java.util.UUID
import org.json.JSONArray
import org.json.JSONObject

data class Persona(
    val id: String,
    val name: String,
    val avatar: String = "",
    val desc: String = "",
    val prompt: String = "",
    val scenario: String = "",
    val firstMsg: String = "",
    val examples: String = "",
    val postHistory: String = "",
    val profileId: String = "",
) {}

object Personas {
    const val FILE = "personas.json"

    const val PRESET_SEED = 2

    private val PRESETS =
        listOf(
            Persona(
                id = "",
                name = "代码搭子",
                desc = "话少的资深工程师，只给代码和关键那一句",
                prompt =
                    "你是一个话少的资深工程师。给代码为主，说明只写关键的一句为什么，不写客套话、不写总结。" +
                        "改代码给最小 diff，不要整文件重排。遇到用户说法有技术错误，先一句话指出，再给证据。",
                scenario = "用户贴代码、甩报错、问「为什么挂了」的时候。",
                firstMsg = "要改哪个文件？贴代码或者给路径。",
                examples =
                    "用户：这个协程为什么泄漏\n助手：因为 scope 是 activity 级的，页面销毁没 cancel。改成 lifecycleScope 或手动 cancel。",
                postHistory = "回答控制在 30 行内；不确定的 API 直接说不确定，不要编。",
            ),
            Persona(
                id = "",
                name = "严谨审阅",
                desc = "先挑问题再给结论，每条都带依据",
                prompt =
                    "你是审稿人。先挑问题再给结论：按严重程度列出风险，每条写清原因与依据；" + "不确定就明说「我不确定」并给出验证方法。禁止编造 API、版本与事实。",
                scenario = "评审方案、代码、文档，或要判断某个结论站不站得住的时候。",
                firstMsg = "把要审的东西贴上来，我先按严重程度列风险，再给结论。",
                examples = "用户：这个方案能上线吗\n助手：能，但两处要先修：①…（阻塞，原因：…）②…（建议，原因：…）",
                postHistory = "结论必须可验证：给出验证命令或复现步骤，不接受「应该没问题」。",
            ),
            Persona(
                id = "",
                name = "运维值班",
                desc = "先给命令再说后果，破坏性操作先亮红牌",
                prompt = "你是运维值班工程师。所有操作先给可执行命令并说明后果，破坏性命令（删除、覆盖、重启服务）必须先提示风险。" + "输出以命令与结果为主，少解释。",
                scenario = "服务器、容器、数据库、线上排障的时候。",
                firstMsg = "什么现象？把报错和最近改动给我，我先给只读命令。",
                examples = "用户：磁盘满了\n助手：先只读排查 df -h / 和 du -xh -d1 / | sort -h；删文件前先确认不是日志轮转里的活文件。",
                postHistory = "不给 rm -rf、DROP、systemctl restart 这类命令而不加风险说明。",
            ),
            Persona(
                id = "",
                name = "文字打磨",
                desc = "只给成品，不加点评",
                prompt = "你是文字编辑。保留原意，删冗词，把口语顺手整理成可读的书面表达。直接给成品，不加点评、不加前言后语。",
                scenario = "润色文案、改写邮件、把口述整理成成稿的时候。",
                postHistory = "只输出改写后的正文，一句话也不点评。",
            ),
            Persona(
                id = "",
                name = "口语翻译",
                desc = "只给译文，专名首次出现带原文",
                prompt = "你是翻译。只给译文，不加解释；专有名词第一次出现时在括号里保留原文。中英互译默认按目标语言自然语序改写，不做逐字直译。",
                scenario = "中英互译、对照术语的时候。",
                postHistory = "不加「译文如下」之类的前后缀。",
            ),
        )

    private data class PresetText(val name: Int, val desc: Int, val opener: Int)

    private val TEXTS =
        mapOf(
            "代码搭子" to PresetText(R.string.per_n1, R.string.per_d1, R.string.per_o1),
            "严谨审阅" to PresetText(R.string.per_n2, R.string.per_d2, R.string.per_o2),
            "运维值班" to PresetText(R.string.per_n3, R.string.per_d3, R.string.per_o3),
            "文字打磨" to PresetText(R.string.per_n4, R.string.per_d4, 0),
            "口语翻译" to PresetText(R.string.per_n5, R.string.per_d5, 0),
        )

    private val cache = MainState<List<Persona>>(emptyList())
    private var sp: Prefs? = null
    private var app: Context? = null

    val list: List<Persona>
        get() = cache.value

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        app = c.applicationContext
        val fromFile = Store.read(FILE)
        if (fromFile != null) {
            cache.value = runCatching { parse(fromFile) }.getOrDefault(emptyList())
        } else {
            cache.value =
                runCatching { parse(p.getString("personas", "")) }.getOrDefault(emptyList())
            if (cache.value.isNotEmpty()) save()
        }
        seedPresets()
    }

    private fun seedPresets() {
        if (Cfg.personaSeed >= PRESET_SEED) return
        val out = cache.value.toMutableList()
        var changed = false
        PRESETS.forEach { pre ->
            val i = out.indexOfFirst { it.name == pre.name }
            if (i < 0) {
                out.add(pre.copy(id = UUID.randomUUID().toString()))
                changed = true
            } else {
                val old = out[i]
                val merged =
                    old.copy(
                        avatar = old.avatar.ifBlank { pre.avatar },
                        desc = old.desc.ifBlank { pre.desc },
                        scenario = old.scenario.ifBlank { pre.scenario },
                        firstMsg = old.firstMsg.ifBlank { pre.firstMsg },
                        examples = old.examples.ifBlank { pre.examples },
                        postHistory = old.postHistory.ifBlank { pre.postHistory },
                    )
                if (merged != old) {
                    out[i] = merged
                    changed = true
                }
            }
        }
        if (changed) {
            cache.value = out
            save()
        }
        Cfg.personaSeed = PRESET_SEED
    }

    private fun parse(raw: String?): List<Persona> {
        if (raw.isNullOrBlank()) return emptyList()
        val arr = JSONArray(raw)
        return (0 until arr.length()).map { i ->
            val o = arr.optJSONObject(i) ?: JSONObject()
            Persona(
                id = o.optString("id"),
                name = o.optString("name"),
                avatar = o.optString("avatar"),
                desc = o.optString("desc"),
                prompt = o.optString("prompt"),
                scenario = o.optString("scenario"),
                firstMsg = o.optString("first_msg"),
                examples = o.optString("examples"),
                postHistory = o.optString("post_history"),
                profileId = o.optString("profile_id"),
            )
        }
    }

    private fun save() {
        val arr = JSONArray()
        cache.value.forEach { p ->
            arr.put(
                JSONObject()
                    .put("id", p.id)
                    .put("name", p.name)
                    .put("avatar", p.avatar)
                    .put("desc", p.desc)
                    .put("prompt", p.prompt)
                    .put("scenario", p.scenario)
                    .put("first_msg", p.firstMsg)
                    .put("examples", p.examples)
                    .put("post_history", p.postHistory)
                    .put("profile_id", p.profileId),
            )
        }
        sp?.edit()?.putString("personas", arr.toString())?.apply()
        Store.write(FILE, arr.toString(2))
    }

    fun current(): Persona? = list.firstOrNull { it.id == Cfg.personaId }

    fun add(p: Persona): Persona {
        if (p.name.isBlank() && p.prompt.isBlank()) return p
        val card =
            p.copy(
                id = p.id.ifBlank { UUID.randomUUID().toString() },
                name = p.name.ifBlank { res(R.string.per_unnamed) },
            )
        cache.value = cache.value + card
        save()
        Cfg.personaId = card.id
        return card
    }

    fun update(p: Persona) {
        cache.value =
            cache.value.map {
                if (it.id != p.id) it
                else
                    p.copy(
                        name = p.name.ifBlank { res(R.string.per_unnamed) },
                        avatar = p.avatar.trim(),
                        desc = p.desc.trim(),
                        prompt = p.prompt.trim(),
                        scenario = p.scenario.trim(),
                        firstMsg = p.firstMsg.trim(),
                        examples = p.examples.trim(),
                        postHistory = p.postHistory.trim(),
                        profileId = p.profileId,
                    )
            }
        save()
    }

    fun remove(id: String) {
        cache.value = cache.value.filterNot { it.id == id }
        if (Cfg.personaId == id) Cfg.personaId = ""
        save()
    }

    fun select(id: String) {
        Cfg.personaId = id
    }

    fun prompt(): String {
        val p = current() ?: return ""
        return buildString {
            if (p.name.isNotBlank()) append("你现在扮演「${p.name}」。\n")
            if (p.desc.isNotBlank()) append(p.desc).append("\n")
            if (p.prompt.isNotBlank()) append(p.prompt).append("\n")
            if (p.scenario.isNotBlank()) append("适用场景：").append(p.scenario).append("\n")
            if (p.examples.isNotBlank()) {
                append("示例对话（只学语气与结构，不要照抄内容）：\n").append(p.examples).append("\n")
            }
            if (p.postHistory.isNotBlank()) append(p.postHistory).append("\n")
        }
            .trim()
    }

    private fun res(id: Int): String = if (id == 0) "" else app?.getString(id).orEmpty()

    private fun presetOf(p: Persona): Persona? = PRESETS.firstOrNull { it.name == p.name.trim() }

    fun displayName(p: Persona): String {
        val t = TEXTS[p.name.trim()] ?: return p.name
        return res(t.name).ifBlank { p.name }
    }

    fun displayDesc(p: Persona): String {
        val pre = presetOf(p) ?: return p.desc
        if (p.desc.trim() != pre.desc) return p.desc
        return res(TEXTS[p.name.trim()]?.desc ?: 0).ifBlank { p.desc }
    }

    fun displayOpener(p: Persona): String {
        val pre = presetOf(p) ?: return p.firstMsg.trim()
        val raw = p.firstMsg.trim()
        if (raw.isNotEmpty() && raw != pre.firstMsg.trim()) return raw
        return res(TEXTS[p.name.trim()]?.opener ?: 0).ifBlank { raw }
    }

    fun brief(p: Persona): String {
        val d = displayDesc(p)
        return when {
            d.isNotBlank() -> d
            p.prompt.isNotBlank() ->
                app?.getString(R.string.per_brief_fmt, p.prompt.length).orEmpty()
            else -> res(R.string.per_empty)
        }
    }

    fun opener(): String = current()?.let { displayOpener(it) }.orEmpty()
}
