/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 12:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.pref

import b.ai.agent.run.prompt.PromptI18n
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Providers
import b.ai.net.api.llm.LlmClient
import org.json.JSONArray
import org.json.JSONObject

data class MbtiQ(
    val q: String,
    val a: String,
    val aDim: String,
    val b: String,
    val bDim: String,
)

data class PrefData(
    val mbti: String = "",
    val uses: List<String> = emptyList(),
    val code: List<String> = emptyList(),
    val style: String = "",
    val ask: String = "",
    val extra: String = "",
    val summary: String = "",
)

object UserPref {

    const val USE_CODE = "code"
    const val USE_OPS = "ops"
    const val USE_RP = "rp"
    const val USE_WRITE = "write"
    const val USE_STUDY = "study"
    const val USE_LIFE = "life"
    val USES = listOf(USE_CODE, USE_OPS, USE_RP, USE_WRITE, USE_STUDY, USE_LIFE)

    const val CODE_NONE = "cmt_none"
    const val CODE_WHY = "cmt_why"
    const val CODE_DOC = "cmt_doc"
    val CODES = listOf(CODE_NONE, CODE_WHY, CODE_DOC)

    const val STYLE_TERSE = "terse"
    const val STYLE_DETAIL = "detail"
    const val STYLE_STEP = "step"
    val STYLES = listOf(STYLE_TERSE, STYLE_DETAIL, STYLE_STEP)

    const val ASK_ALWAYS = "always"
    const val ASK_SELF = "self"
    const val ASK_MIX = "mix"
    val ASKS = listOf(ASK_ALWAYS, ASK_SELF, ASK_MIX)

    val MBTI =
        listOf(
            "INTJ",
            "INTP",
            "ENTJ",
            "ENTP",
            "INFJ",
            "INFP",
            "ENFJ",
            "ENFP",
            "ISTJ",
            "ISFJ",
            "ESTJ",
            "ESFJ",
            "ISTP",
            "ISFP",
            "ESTP",
            "ESFP",
        )

    private val USE_CN =
        mapOf(
            USE_CODE to "代码编写",
            USE_OPS to "系统运维",
            USE_RP to "角色扮演",
            USE_WRITE to "写作",
            USE_STUDY to "学习咨询",
            USE_LIFE to "日常生活",
        )
    private val CODE_CN =
        mapOf(
            CODE_NONE to "注释少而准",
            CODE_WHY to "注释解释为什么",
            CODE_DOC to "关键处写文档注释",
        )
    private val STYLE_CN =
        mapOf(
            STYLE_TERSE to "精简，只给结论",
            STYLE_DETAIL to "详细，带解释",
            STYLE_STEP to "分步骤，可照做",
        )
    private val ASK_CN =
        mapOf(
            ASK_ALWAYS to "先问我",
            ASK_SELF to "自己判断",
            ASK_MIX to "小事自己判断，大事问我",
        )

    fun load(): PrefData {
        val raw = Cfg.prefJson
        if (raw.isBlank()) return PrefData(summary = Cfg.prefSummary)
        return runCatching {
            val o = JSONObject(raw)
            PrefData(
                mbti = o.optString("mbti"),
                uses = names(o.optJSONArray("uses")),
                code = names(o.optJSONArray("code")),
                style = o.optString("style"),
                ask = o.optString("ask"),
                extra = o.optString("extra"),
                summary = Cfg.prefSummary,
            )
        }
            .getOrElse { PrefData(summary = Cfg.prefSummary) }
    }

    fun save(d: PrefData) {
        val o =
            JSONObject()
                .put("mbti", d.mbti)
                .put("uses", JSONArray(d.uses))
                .put("code", JSONArray(d.code))
                .put("style", d.style)
                .put("ask", d.ask)
                .put("extra", d.extra)
        Cfg.prefJson = o.toString()
        Cfg.prefSummary = d.summary
    }

    fun reset() {
        Cfg.prefJson = ""
        Cfg.prefSummary = ""
        Cfg.prefDone = false
        Cfg.prefNever = false
    }

    fun ready(): Boolean =
        Cfg.prefDone && (Cfg.prefSummary.isNotBlank() || Cfg.prefJson.isNotBlank())

    fun prompt(): String {
        if (!Cfg.prefDone) return ""
        val body = bodyOf(load()).trim()
        if (body.isBlank()) return ""
        val head = PromptI18n.pick("pref.head")
        val note = PromptI18n.pick("pref.note")
        return head + "\n" + body + "\n" + note + "\n\n"
    }

    fun brief(): String {
        if (!Cfg.prefDone) return ""
        val body = bodyOf(load()).trim()
        if (body.isBlank()) return ""

        return body.split("\n").joinToString(PromptI18n.pick("sep.semi")) { it.trim() }
    }

    fun mbtiOf(answers: List<String>): String {
        val count = HashMap<Char, Int>()
        answers.forEach { pick ->
            val c = pick.trim().uppercase().firstOrNull() ?: return@forEach
            count[c] = (count[c] ?: 0) + 1
        }
        fun pick(a: Char, b: Char): Char = if ((count[a] ?: 0) >= (count[b] ?: 0)) a else b
        return "${pick('E', 'I')}${pick('S', 'N')}${pick('T', 'F')}${pick('J', 'P')}"
    }

    fun genQuestions(): List<MbtiQ>? {
        val m = conn()
        if (m[0].isBlank() || m[3].isBlank()) return null
        val pay =
            JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", Q_SYS))
                put(JSONObject().put("role", "user").put("content", Q_USER))
            }
        val msg =
            runCatching {
                LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                    .chat(m[3], pay, temperature = 0.7, tools = JSONArray())
            }
                .getOrNull() ?: return null
        val arr =
            runCatching { JSONArray(jsonSlice(msg.optString("content"))) }.getOrNull()
                ?: return null
        val out = ArrayList<MbtiQ>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val q = o.optString("q").trim()
            val a = o.optString("a").trim()
            val b = o.optString("b").trim()
            val ad = o.optString("ad").trim().uppercase().take(1)
            val bd = o.optString("bd").trim().uppercase().take(1)
            if (q.isBlank() || a.isBlank() || b.isBlank() || ad.isBlank() || bd.isBlank()) continue
            out.add(MbtiQ(q, a, ad, b, bd))
        }
        return out.take(12).ifEmpty { null }
    }

    fun summarize(d: PrefData): String? {
        val m = conn()
        if (m[0].isBlank() || m[3].isBlank()) return null
        val facts = bodyOf(d).trim()
        if (facts.isBlank()) return null
        val pay =
            JSONArray().apply {
                put(JSONObject().put("role", "system").put("content", SUM_SYS))
                put(JSONObject().put("role", "user").put("content", facts))
            }
        val msg =
            runCatching {
                LlmClient(m[0], m[1], Providers.byId(m[2]).auth, protocol = m[4])
                    .chat(m[3], pay, temperature = 0.2, tools = JSONArray())
            }
                .getOrNull() ?: return null
        return msg.optString("content").trim().ifBlank { null }
    }

    private fun conn(): Array<String> {
        val pid = Cfg.prefProfileId
        if (pid.isNotBlank()) {
            Profiles.byId(pid)
                ?.takeIf { it.model.isNotBlank() }
                ?.let {
                    return arrayOf(it.baseUrl, it.apiKey, it.providerId, it.model, it.protocol)
                }
        }
        return arrayOf(Cfg.baseUrl, Cfg.apiKey, Cfg.providerId, Cfg.model, Cfg.modelProtocol)
    }

    private fun bodyOf(d: PrefData): String = buildString {
        if (d.mbti.isNotBlank()) append("MBTI：").append(d.mbti).append("\n")
        val uses = d.uses.mapNotNull { USE_CN[it] }
        if (uses.isNotEmpty()) append("主要用途：").append(uses.joinToString("、")).append("\n")
        val codes = d.code.mapNotNull { CODE_CN[it] }
        if (codes.isNotEmpty()) append("代码偏好：").append(codes.joinToString("、")).append("\n")
        STYLE_CN[d.style]?.let { append("输出风格：").append(it).append("\n") }
        ASK_CN[d.ask]?.let { append("遇到歧义：").append(it).append("\n") }
        if (d.extra.isNotBlank()) append("补充说明：").append(d.extra.trim()).append("\n")
        if (d.summary.isNotBlank()) append(d.summary.trim())
    }

    private fun names(a: JSONArray?): List<String> {
        if (a == null) return emptyList()
        val out = ArrayList<String>(a.length())
        for (i in 0 until a.length()) {
            val v = a.optString(i).trim()
            if (v.isNotBlank()) out.add(v)
        }
        return out
    }

    private fun jsonSlice(raw: String): String {
        val s = raw.indexOf('[')
        val e = raw.lastIndexOf(']')
        if (s < 0 || e <= s) return raw.trim()
        return raw.substring(s, e + 1)
    }

    private val Q_SYS: String
        get() = PromptI18n.pick("pref.q.sys")

    private val Q_USER: String
        get() = PromptI18n.pick("pref.q.user")

    private val SUM_SYS: String
        get() = PromptI18n.pick("pref.sum.sys")
}
