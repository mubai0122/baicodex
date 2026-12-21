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

package b.ai.core.cfg.app
import b.ai.core.cfg.io.Store
import b.ai.core.data.log.Logs
import b.ai.core.model.chat.WorkMode
import b.ai.native.security.Vault
import b.ai.net.api.llm.text

import android.content.Context
import b.ai.core.cfg.io.Prefs
import androidx.compose.runtime.MutableState
import b.ai.core.misc.state.MainState
import java.io.File

// Default terminal palette: dark grey ink on a near-black sheet.
private const val TERM_FG_DEFAULT: Int = 0xFFD5DBE5.toInt()
private const val TERM_BG_DEFAULT: Int = 0xFF0E1116.toInt()

object Cfg {
    const val SYSTEM_PROMPT_FILE = "system_prompt.md"
    const val CTX_COUNT_MIN = 10
    const val CTX_COUNT_MAX = 150
    const val CTX_MODE_BOTH = 0
    const val CTX_MODE_USAGE = 1
    const val CTX_MODE_COUNT = 2
    const val RETRY_NET = 0
    /** Ship the API key rotation switch disabled: a fresh profile uses one key unless rotation is turned on */
    const val KEY_ROTATE_DEFAULT = false
    val KEY_FREEZE_CHOICES: List<Int> = listOf(10, 30, 60, 300, 600, 1440)
    val RETRY_ALL: List<Int> = listOf(
        0, 400, 401, 402, 403, 404, 405, 407, 408, 409, 410, 413, 415, 418,
        421, 422, 423, 425, 426, 428, 429, 451, 500, 501, 502, 503, 504, 505,
        506, 507, 508, 510, 511, 520, 521, 522, 523, 524, 525, 527, 529, 530
    )
    val RETRY_LEGACY: List<Int> =
        listOf(0, 400, 401, 403, 404, 408, 409, 413, 422, 429, 500, 502, 503, 504, 529)
    const val RETRY_CODE_MIN = 100
    const val RETRY_CODE_MAX = 599
    const val RETRY_CUSTOM_MAX = 32
    private var sp: Prefs? = null
    private val cache = java.util.concurrent.ConcurrentHashMap<String, MutableState<Any?>>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> mem(key: String, def: T): MutableState<T> =
        cache.getOrPut(key) { MainState(def as Any?) } as MutableState<T>

    private fun loadAll(p: Prefs) {
        var n = 0
        for ((k, v) in p.all()) {
            if (v !is Boolean && v !is Int && v !is Long && v !is Float && v !is String) continue
            if (cache.containsKey(k)) continue
            cache[k] = MainState(v as Any?)
            n++
        } //逐个灌入
        Logs.i("Cfg", "auto load $n keys")
    } //全自动回读

    fun init(c: Context) {
        if (sp != null) return
        val p = Prefs.get(c)
        sp = p
        loadAll(p)
        val legacy = LinkedHashMap<String, String>()
        listOf("api_key", "asr_key", "tts_key", "a2a_token", "tavily_key").forEach { k ->
            p.getString(k, "")?.takeIf { it.isNotEmpty() }?.let { v -> legacy[k] = v }
        }
        p.all().forEach { (k, v) ->
            if (v is String && v.isNotEmpty() && (k.startsWith("profkey_") || (k.startsWith("search_cfg_") && k.endsWith("_key")))) {
                legacy[k] = v
            }
        }
        val legacyUser = LinkedHashMap<String, String>()
        listOf("fb_token", "ssh_pass").forEach { k ->
            p.getString(k, "")?.takeIf { it.isNotEmpty() }?.let { v -> legacyUser[k] = v }
        }
        if (legacy.isNotEmpty() || legacyUser.isNotEmpty()) {
            if (legacy.isNotEmpty()) Vault.adopt(legacy, Vault.API)
            if (legacyUser.isNotEmpty()) Vault.adopt(legacyUser, Vault.USER)
            val e = p.edit()
            legacy.keys.forEach { e.remove(it) }
            legacyUser.keys.forEach { e.remove(it) }
            e.apply()
        }
        runCatching {
            fun move(k: String, v: String) {
                if (v.isNotBlank() && Vault.get(k, Vault.SSH).isBlank()) Vault.put(k, v, Vault.SSH)
            }
            move("host", p.getString("ssh_host", "").orEmpty())
            val port = p.getInt("ssh_port", 0)
            if (port in 1..65535) move("port", port.toString())
            move("user", p.getString("ssh_user", "").orEmpty())
            move("pass", Vault.get("ssh_pass", Vault.USER))
            Vault.put("ssh_pass", "", Vault.USER)
            p.edit().remove("ssh_host").remove("ssh_port").remove("ssh_user").apply()
        }
        runCatching {
            Vault.put("acc_token", "", Vault.USER)
            p.edit().remove("acc_token").remove("acc_uid").remove("acc_uname")
                .remove("acc_nick").remove("acc_avatar").remove("acc_onboarded").apply()
        }
        mem("fb_token", "").value = Vault.get("fb_token", Vault.USER)
        mem("fb_email", "").value = p.getString("fb_email", "") ?: ""
        mem("profile_models", emptyList<String>())
        mem("api_key", "").value = Vault.get("api_key")
        if (p.contains("summary_level")) {
            mem("summary_level", 2).value = p.getInt("summary_level", 1).coerceIn(0, 2)
        } else {
            if (!p.contains("summary_words")) {
                mem("summary_level", 2).value = 2
            } else {
                val old = p.getInt("summary_words", 300)
                mem("summary_level", 2).value = when {
                    old <= 0 -> 2
                    old <= 150 -> 0
                    old <= 800 -> 1
                    else -> 2
                }
            }
        }
        mem("tavily_key", "").value = Vault.get("tavily_key")
        // Migration: the sentence splitter used to be one boolean. Anyone who had it on lands on
        // the guarded realistic mode, everyone else keeps it off so their chat stays unchanged.
        runCatching {
            if (!p.contains("waifu_split") && p.contains("waifu_real")) {
                val on = p.getBoolean("waifu_real", false)
                val mode = if (on) 3 else 0
                mem("waifu_split", 3).value = mode
                put("waifu_split", mode)
            }
        }
        mem("ssh_host", "").value = Vault.get("host", Vault.SSH)
        mem("ssh_port", 22).value = Vault.get("port", Vault.SSH).toIntOrNull()?.takeIf { it in 1..65535 } ?: 22
        mem("ssh_user", "").value = Vault.get("user", Vault.SSH)
        mem("ssh_pass", "").value = Vault.get("pass", Vault.SSH)
        mem("gh_user", "").value = Vault.get("gh_user", Vault.SSH)
        mem("gh_token", "").value = Vault.get("gh_token", Vault.SSH)
        mem("plan_extra", "").value = p.getString("plan_extra", "").orEmpty()
        // Migration: chain and DAG used to share one flat set of keys. If the new per-form
        // keys are absent, copy the old values into whichever form was selected.
        runCatching {
            val hadDag = p.getBoolean("plan_dag", false)
            if (!p.contains("orch_chain_on")) {
                val on = !hadDag
                mem("orch_chain_on", true).value = on
                put("orch_chain_on", on)
            }
            if (!p.contains("orch_dag_on")) {
                mem("orch_dag_on", false).value = hadDag
                put("orch_dag_on", hadDag)
            }
            if (!p.contains("chain_show")) {
                val v = p.getBoolean("plan_show", true)
                mem("chain_show", true).value = v
                put("chain_show", v)
            }
            if (!p.contains("chain_retry")) {
                val v = p.getBoolean("plan_retry", true)
                mem("chain_retry", true).value = v
                put("chain_retry", v)
            }
            if (!p.contains("chain_max_steps")) {
                val v = p.getInt("plan_max_steps", 0)
                mem("chain_max_steps", 0).value = v
                put("chain_max_steps", v)
            }
            if (!p.contains("chain_extra")) {
                val v = p.getString("plan_extra", "").orEmpty()
                mem("chain_extra", "").value = v
                put("chain_extra", v)
            }
            if (!p.contains("dag_show")) {
                val v = p.getBoolean("plan_show", true)
                mem("dag_show", true).value = v
                put("dag_show", v)
            }
            if (!p.contains("dag_retry")) {
                val v = p.getBoolean("plan_retry", true)
                mem("dag_retry", true).value = v
                put("dag_retry", v)
            }
            if (!p.contains("dag_max_nodes")) {
                val v = p.getInt("plan_max_steps", 0)
                mem("dag_max_nodes", 0).value = v
                put("dag_max_nodes", v)
            }
            if (!p.contains("dag_extra")) {
                val v = p.getString("plan_extra", "").orEmpty()
                mem("dag_extra", "").value = v
                put("dag_extra", v)
            }
            // One-time move from the two independent booleans to the single exclusive form.
            // Priority: DAG only -> dag, chain (or both) -> chain, neither -> off.
            if (!p.contains("orch_form")) {
                val chain = mem("orch_chain_on", true).value
                val dag = mem("orch_dag_on", false).value
                val f = when {
                    dag && !chain -> "dag"
                    chain -> "chain"
                    else -> "off"
                }
                mem("orch_form", "chain").value = f
                put("orch_form", f)
            }
        } // per-form migration
        // One-time widening of the retry code preset: a user who had the old 15 codes fully ticked
        // meant "retry on anything", so keep that intent instead of leaving the new codes unticked.
        runCatching {
            if (!p.contains("retry_widened")) {
                val cur = retryCodes
                if (cur.isNotEmpty() && cur == RETRY_LEGACY.toSet()) {
                    retryCodes = RETRY_ALL.toSet()
                }
                put("retry_widened", true)
            }
        } // retry preset widening
        val bg = p.getString("bg_img", "")!!
        val bgAlive = bg.isNotBlank() && java.io.File(bg).exists()
        if (bg.isNotBlank() && !bgAlive) put("bg_img", "")
        mem("bg_img", "").value = if (bgAlive) bg else ""
        if (!Store.exists(SYSTEM_PROMPT_FILE)) {
            val v = p.getString("system_prompt", "")!!
            if (v.isNotBlank()) {
                Store.write(SYSTEM_PROMPT_FILE, v)
                mem("system_prompt", "").value = v
            }
        } else {
            mem("system_prompt", "").value = Store.read(SYSTEM_PROMPT_FILE) ?: p.getString("system_prompt", "")!!
        }
        mem("a2a_token", "").value = Vault.get("a2a_token")
        mem("tts_key", "").value = Vault.get("tts_key")
        mem("asr_key", "").value = Vault.get("asr_key")
        mem("asr_key", "").value = Vault.get("asr_key")
        mem("asr_dg_key", "").value = Vault.get("asr_dg_key")
        mem("slider_track_h", 12).value = p.getInt("slider_track_h", 12).coerceIn(8, 22)
        mem("ctx_mode", CTX_MODE_BOTH).value = p.getInt("ctx_mode", CTX_MODE_BOTH).coerceIn(CTX_MODE_BOTH, CTX_MODE_COUNT)
        mem("native_search_tool", "").value = p.getString("native_search_tool", "").orEmpty()
        mem("tool_timeout_sec", 180).value = p.getInt("tool_timeout_sec", 180).coerceIn(0, 3600)
        mem("backup_edit_days", 0).value = p.getInt("backup_edit_days", 0).coerceIn(0, 3650)
        mem("backup_delete_days", 0).value = p.getInt("backup_delete_days", 0).coerceIn(0, 3650)
        mem("log_days", 0).value = p.getInt("log_days", 0).coerceIn(0, 3650)
        mem("md_math", 1).value = p.getInt("md_math", 1).coerceIn(0, 2)
        //冻结时间戳是一次性的：过期的槽留在盘上只会一直变多，启动时顺手清掉一遍
        runCatching {
            val now = System.currentTimeMillis()
            val dead = p.all().filter { (k, v) -> k.startsWith("frz_") && ((v as? Long) ?: 0L) <= now }.keys
            if (dead.isNotEmpty()) {
                val e = p.edit()
                dead.forEach { e.remove(it); cache.remove(it) }
                e.apply()
            }
        }
    } //init

    private fun put(k: String, v: Any?) {
        val e = sp?.edit() ?: return
        when (v) {
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            //Long must be matched before the String fallback: freeze timestamps are millis and
            //would otherwise be written as an empty string and blow up when read back as Long
            is Long -> e.putLong(k, v)
            is Float -> e.putFloat(k, v)
            else -> e.putString(k, v as? String ?: "")
        }
        e.apply()
    }

    private fun putNow(k: String, v: Any?) {
        val e = sp?.edit() ?: return
        when (v) {
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
            is Float -> e.putFloat(k, v)
            else -> e.putString(k, v as? String ?: "")
        }
        e.commit()
    }

    var modelsRev: Long
        get() = mem("models_rev", 0L).value
        set(v) { mem("models_rev", 0L).value = v; putNow("models_rev", v) }
    var modelsFileAt: Long
        get() = mem("models_file_at", 0L).value
        set(v) { mem("models_file_at", 0L).value = v; putNow("models_file_at", v) }

    var modelsSnap: String
        get() = mem("models_snap", "").value
        set(v) { mem("models_snap", "").value = v; putNow("models_snap", v) }

    var skillsRev: Long
        get() = mem("skills_rev", 0L).value
        set(v) { mem("skills_rev", 0L).value = v; putNow("skills_rev", v) }
    var skillsFileAt: Long
        get() = mem("skills_file_at", 0L).value
        set(v) { mem("skills_file_at", 0L).value = v; putNow("skills_file_at", v) }

    var onboarded: Boolean
        get() = mem("onboarded", false).value
        set(v) { mem("onboarded", false).value = v; put("onboarded", v) }
    var onboardStep: Int
        get() = mem("onboard_step", 0).value
        set(v) { mem("onboard_step", 0).value = v; put("onboard_step", v) }
    var a11yDone: Boolean
        get() = mem("a11y_done", false).value
        set(v) { mem("a11y_done", false).value = v; put("a11y_done", v) }

    var joinDismissed: Boolean
        get() = mem("join_dismissed", false).value
        set(v) { mem("join_dismissed", false).value = v; put("join_dismissed", v) }

    var joinSeen: Int
        get() = mem("join_seen", 0).value
        set(v) { mem("join_seen", 0).value = v; put("join_seen", v) }

    var annSeen: String
        get() = mem("ann_seen", "").value
        set(v) { mem("ann_seen", "").value = v; put("ann_seen", v) }

    var sshHost: String
        get() = mem("ssh_host", "").value
        set(v) { mem("ssh_host", "").value = v; Vault.put("host", v.trim(), Vault.SSH) }
    var sshPort: Int
        get() = mem("ssh_port", 22).value
        set(v) {
            val n = if (v in 1..65535) v else 22
            mem("ssh_port", 22).value = n
            Vault.put("port", n.toString(), Vault.SSH)
        }
    var sshUser: String
        get() = mem("ssh_user", "").value
        set(v) { mem("ssh_user", "").value = v; Vault.put("user", v.trim(), Vault.SSH) }
    var sshPass: String
        get() = mem("ssh_pass", "").value
        set(v) { mem("ssh_pass", "").value = v; Vault.put("pass", v, Vault.SSH) }

    var ghUser: String
        get() = mem("gh_user", "").value
        set(v) { mem("gh_user", "").value = v; Vault.put("gh_user", v.trim(), Vault.SSH) }
    var ghToken: String
        get() = mem("gh_token", "").value
        set(v) { mem("gh_token", "").value = v; Vault.put("gh_token", v.trim(), Vault.SSH) }

    var joinJoined: Boolean
        get() = mem("join_joined", false).value
        set(v) { mem("join_joined", false).value = v; put("join_joined", v) }

    var usedSec: Int
        get() = mem("used_sec", 0).value
        set(v) { mem("used_sec", 0).value = v; put("used_sec", v) }

    var starShown: Boolean
        get() = mem("star_shown", false).value
        set(v) { mem("star_shown", false).value = v; put("star_shown", v) }

    var noRate: Boolean
        get() = mem("no_rate", false).value
        set(v) { mem("no_rate", false).value = v; put("no_rate", v) }

    var fbToken: String
        get() = mem("fb_token", "").value
        set(v) { mem("fb_token", "").value = v; Vault.put("fb_token", v, Vault.USER) }

    var fbEmail: String
        get() = mem("fb_email", "").value
        set(v) { mem("fb_email", "").value = v; put("fb_email", v) }

    var plEmail: String
        get() = mem("pl_email", "").value
        set(v) { mem("pl_email", "").value = v; put("pl_email", v) }

    var plgInstalled: String
        get() = mem("plg_installed", "").value
        set(v) { mem("plg_installed", "").value = v; put("plg_installed", v) }

    var tosAgreed: Int
        get() = mem("tos_agreed", 0).value
        set(v) { mem("tos_agreed", 0).value = v; put("tos_agreed", v) }

    var migClean: Boolean
        get() = mem("mig_clean", false).value
        set(v) { mem("mig_clean", false).value = v; put("mig_clean", v) }

    var tosSent: Int
        get() = mem("tos_sent", 0).value
        set(v) { mem("tos_sent", 0).value = v; put("tos_sent", v) }

    var lang: String
        get() = mem("lang", "").value
        set(v) { mem("lang", "").value = v; put("lang", v) }

    var llmThreads: Int
        get() = mem("llm_threads", 0).value
        set(v) { mem("llm_threads", 0).value = v; put("llm_threads", v) }

    var llmCtx: Int
        get() = mem("llm_ctx", 4096).value
        set(v) { mem("llm_ctx", 4096).value = v; put("llm_ctx", v) }

    var llmGpu: Int
        get() = mem("llm_gpu", 0).value
        set(v) { mem("llm_gpu", 0).value = v; put("llm_gpu", v) }

    var llmMaxTok: Int
        get() = mem("llm_max_tok", 512).value
        set(v) { mem("llm_max_tok", 512).value = v; put("llm_max_tok", v) }
    var llmTemp: Float
        get() = mem("llm_temp", 0.8f).value
        set(v) { mem("llm_temp", 0.8f).value = v; put("llm_temp", v) }
    var llmTopP: Float
        get() = mem("llm_top_p", 0.9f).value
        set(v) { mem("llm_top_p", 0.9f).value = v; put("llm_top_p", v) }
    var llmRep: Float
        get() = mem("llm_rep", 1.1f).value
        set(v) { mem("llm_rep", 1.1f).value = v; put("llm_rep", v) }

    var llmModel: String
        get() = mem("llm_model", "").value
        set(v) { mem("llm_model", "").value = v; put("llm_model", v) }

    var llmLocal: Boolean
        get() = mem("llm_local", false).value
        set(v) { mem("llm_local", false).value = v; put("llm_local", v) }
    var workMode: WorkMode
        get() = WorkMode.of(mem("work_mode", WorkMode.NORMAL.id).value)
        set(v) { mem("work_mode", WorkMode.NORMAL.id).value = v.id; put("work_mode", v.id) }

    var agentMode: AgentMode
        get() = AgentMode.of(mem("agent_mode", AgentMode.STANDARD.id).value)
        set(v) { mem("agent_mode", AgentMode.STANDARD.id).value = v.id; put("agent_mode", v.id) }

    var zeroWidth: Boolean
        get() = mem("zero_width", false).value
        set(v) { mem("zero_width", false).value = v; put("zero_width", v) }

    var providerId: String
        get() = mem("provider_id", "deepseek").value
        set(v) { mem("provider_id", "deepseek").value = v; put("provider_id", v) }

    var baseUrl: String
        get() = mem("base_url", "").value
        set(v) { mem("base_url", "").value = v; put("base_url", v) }
    var httpConfirmed: Boolean
        get() = mem("http_confirmed", false).value
        set(v) { mem("http_confirmed", false).value = v; put("http_confirmed", v) }

    var profileModels: List<String>
        get() = mem("profile_models", emptyList<String>()).value
        set(v) { mem("profile_models", emptyList<String>()).value = v }
    var petModelTip: Boolean
        get() = mem("pet_model_tip", false).value
        set(v) { mem("pet_model_tip", false).value = v; put("pet_model_tip", v) }

    var apiKey: String
        get() = mem("api_key", "").value
        set(v) { mem("api_key", "").value = v; Vault.put("api_key", v) }

    var model: String
        get() = mem("model", "").value
        set(v) { mem("model", "").value = v; put("model", v) }

    var workflow: String
        get() = mem("workflow", "general").value
        set(v) { mem("workflow", "general").value = v; put("workflow", v) }
    var ctxAuto: Boolean
        get() = mem("ctx_auto", true).value
        set(v) { mem("ctx_auto", true).value = v; put("ctx_auto", v) }

    /**
     * 后台压缩：自动压缩改在后台协程里跑，不阻塞这一轮请求。
     * 压缩完成前照常把完整历史喂给模型；摘要落库后，请求体自动切成「摘要 + 保留条数」。
     * 只在 ctxAuto 开启时才有意义（关闭自动压缩时这个开关不参与任何判定）。
     */
    var ctxBg: Boolean
        get() = mem("ctx_bg", true).value
        set(v) { mem("ctx_bg", true).value = v; put("ctx_bg", v) }


    /** C 端后缀开关（开关本体在「从 DeepSeek 导入历史」弹窗里）：开 = 导入的会话标题带「（DeepSeek）/（导入）」，关 = 按原标题 */
    var importSuffix: Boolean
        get() = mem("import_suffix", true).value
        set(v) { mem("import_suffix", true).value = v; put("import_suffix", v) }

    /** 余额通知：每次进 App 自动查一次余额，低于阈值就发通知 */
    var balNotify: Boolean
        get() = mem("bal_notify", true).value
        set(v) { mem("bal_notify", true).value = v; put("bal_notify", v) }

    /** 余额阈值（元）：低于这个数才提醒，1~100 */
    var balThreshold: Int
        get() = mem("bal_threshold", 2).value
        set(v) { mem("bal_threshold", 2).value = v; put("bal_threshold", v) }

    /**
     * 余额查询来源：空 = 自动（DeepSeek 官方优先 → 列表第一条）；
     * 非空 = 指定某条模型配置的 id（Profiles.list 里的 id），余额只查这条的 Key
     */
    var balProfileId: String
        get() = mem("bal_profile_id", "").value
        set(v) { mem("bal_profile_id", "").value = v; put("bal_profile_id", v) }

    var ctxBudget: Int
        get() = mem("ctx_budget", 12000).value
        set(v) { mem("ctx_budget", 12000).value = v; put("ctx_budget", v) }

    var ctxKeep: Int
        get() = mem("ctx_keep", 4).value
        set(v) { mem("ctx_keep", 4).value = v; put("ctx_keep", v) }

    /**
     * 未压缩条数阈值（10~150）：条数超过它就进入条数分支。
     * 滑到最右 CTX_COUNT_MAX 视为无限制，此时条数分支永不单独触发，只剩用量分支。
     */
    var ctxMsgCount: Int
        get() = mem("ctx_msg_count", 16).value.coerceIn(CTX_COUNT_MIN, CTX_COUNT_MAX)
        set(v) {
            val n = v.coerceIn(CTX_COUNT_MIN, CTX_COUNT_MAX)
            mem("ctx_msg_count", 16).value = n
            put("ctx_msg_count", n)
        } //条数阈值，带边界收敛

    /** 条数阈值是否已拉到最右侧的「无限制」 */
    val ctxCountUnlimited: Boolean
        get() = ctxMsgCount >= CTX_COUNT_MAX

    /**
     * 压缩触发方式：多分支（默认）/ 仅看用量 / 仅看条数。
     * 多分支 = 用量到阈值或条数超限（且占用过 1/4 预算）任一成立就压；
     * 仅看用量 = 只看上面的百分比阈值；仅看条数 = 只看条数（同样受 1/4 预算下限保护）。
     */
    var ctxMode: Int
        get() = mem("ctx_mode", CTX_MODE_BOTH).value
        set(v) {
            val n = v.coerceIn(CTX_MODE_BOTH, CTX_MODE_COUNT)
            mem("ctx_mode", CTX_MODE_BOTH).value = n
            put("ctx_mode", n)
        } //压缩触发方式

    var summaryPrompt: String
        get() = mem("summary_prompt", "").value
        set(v) { mem("summary_prompt", "").value = v; put("summary_prompt", v) }

    var summaryLevel: Int
        get() = mem("summary_level", 2).value
        set(v) {
            val n = v.coerceIn(0, 2)
            mem("summary_level", 2).value = n
            put("summary_level", n)
        }

    val summaryWords: Int
        get() = when (summaryLevel.coerceIn(0, 2)) {
            //简洁：只是应急档，长对话一定会丢细节，默认不选
            0 -> 1500
            //详细：够放下一个中大型任务的全部现场，别为了短而删
            1 -> 12000
            // 全面（默认）：不设字数上限，由提示词里的 50000 token 硬上限兜住
            else -> 0
        }

    var summaryProfileId: String
        get() = mem("summary_profile", "").value
        set(v) { mem("summary_profile", "").value = v; put("summary_profile", v) }

    var titleProfileId: String
        get() = mem("title_profile", "").value
        set(v) { mem("title_profile", "").value = v; put("title_profile", v) }
    var memProfileId: String
        get() = mem("mem_profile_id", "").value
        set(v) { mem("mem_profile_id", "").value = v; put("mem_profile_id", v) }

    /** Model profile used by the preference wizard; blank means follow the chat model. */
    var prefProfileId: String
        get() = mem("pref_profile", "").value
        set(v) { mem("pref_profile", "").value = v; put("pref_profile", v) }

    /** Questionnaire answers as JSON; stable keys only, rendered into the system prompt. */
    var prefJson: String
        get() = mem("pref_json", "").value
        set(v) { mem("pref_json", "").value = v; put("pref_json", v) }

    /** Free text summary of the profile, editable from the settings page. */
    var prefSummary: String
        get() = mem("pref_summary", "").value
        set(v) { mem("pref_summary", "").value = v; put("pref_summary", v) }

    /** Set once the wizard has been finished at least once; gates the cold start prompt. */
    var prefDone: Boolean
        get() = mem("pref_done", false).value
        set(v) { mem("pref_done", false).value = v; put("pref_done", v) }

    /** Checkbox from the cold start prompt: never offer the wizard again. */
    var prefNever: Boolean
        get() = mem("pref_never", false).value
        set(v) { mem("pref_never", false).value = v; put("pref_never", v) }

    /** Whether the profile block is appended to the system prompt. */
    var prefInject: Boolean
        get() = mem("pref_inject", true).value
        set(v) { mem("pref_inject", true).value = v; put("pref_inject", v) }


    var think: Boolean
        get() = mem("think", false).value
        set(v) { mem("think", false).value = v; put("think", v) }

    var thinkEffort: String
        get() = mem("think_effort", "medium").value
        set(v) { mem("think_effort", "medium").value = v; put("think_effort", v) }

    var thinkLevel: Int
        get() = mem("think_level", 0).value
        set(v) {
            val n = v.coerceIn(0, 5)
            mem("think_level", 0).value = n
            put("think_level", n)
        }

    var thinkRules: String
        get() = mem("think_rules", "").value
        set(v) { mem("think_rules", "").value = v; put("think_rules", v) }

    /** 提示词优化总开关：关掉后输入框不再出现魔法棒，设置页下面所有优化选项一并收起 */
    var promptOptOn: Boolean
        get() = mem("prompt_opt_on", true).value
        set(v) { mem("prompt_opt_on", true).value = v; put("prompt_opt_on", v) }

    var promptOptProfileId: String
        get() = mem("prompt_opt_profile", "").value
        set(v) { mem("prompt_opt_profile", "").value = v; put("prompt_opt_profile", v) }

    var promptOptKeep: Boolean
        get() = mem("prompt_opt_keep", true).value
        set(v) { mem("prompt_opt_keep", true).value = v; put("prompt_opt_keep", v) }

    var promptOrder: Int
        get() = mem("prompt_order", 0).value
        set(v) {
            val n = v.coerceIn(0, 1)
            mem("prompt_order", 0).value = n
            put("prompt_order", n)
        }

    /**
     * 编排总开关（设置 →模型 →编排）。
     *
     * On by default as of the comprehensive planning mode: the mode is meant to be the
     * out of the box behaviour, and the complexity gate below keeps short goals from
     * paying for it. An install that already stored false keeps its choice.
     */
    var planFirst: Boolean
        get() = mem("plan_first", true).value
        set(v) { mem("plan_first", true).value = v; put("plan_first", v) }

    /**
     * Legacy selector kept for migration only: true = the user had DAG selected.
     * Chain and DAG are now two independent toggles, so this key is no longer edited by the UI.
     */
    var planDag: Boolean
        get() = mem("plan_dag", false).value
        set(v) { mem("plan_dag", false).value = v; put("plan_dag", v) }

    /**
     * Orchestration form, the single source of truth: "off" / "chain" / "dag".
     * Chain and DAG are mutually exclusive by construction, so no code path can
     * ever inject both planning blocks into one system prompt.
     */
    var orchForm: String
        get() = mem("orch_form", "chain").value.let {
            if (it == "chain" || it == "dag") it else "off"
        }
        set(v) {
            val f = if (v == "chain" || v == "dag") v else "off"
            mem("orch_form", "chain").value = f
            put("orch_form", f)
        }

    /**
     * Orchestration mode, the layer above [orchForm].
     *
     * "full" is the comprehensive planning mode and the default. There the chain and the
     * DAG stop being an exclusive choice: both inject, the DAG acting as an aid on top of
     * the ordered chain, and the extra aids below (plan first, dual plan, backup plan,
     * auto priority) become available.
     *
     * "classic" keeps the old exclusive choice byte for byte, so an install that never
     * touches the new selector reads exactly the same prompt as before.
     */
    var orchMode: String
        get() = mem("orch_mode", "full").value.let { if (it == "classic") it else "full" }
        set(v) {
            val m = if (v == "classic") v else "full"
            mem("orch_mode", "full").value = m
            put("orch_mode", m)
        }

    /** True when the comprehensive planning mode is the active form */
    val orchFull: Boolean get() = orchMode == "full"

    /** Comprehensive mode: the ordered step chain, on by default */
    var orchFullChain: Boolean
        get() = mem("orch_full_chain", true).value
        set(v) { mem("orch_full_chain", true).value = v; put("orch_full_chain", v) }

    /** Comprehensive mode: the DAG as an aid over the chain, on by default */
    var orchFullDag: Boolean
        get() = mem("orch_full_dag", true).value
        set(v) { mem("orch_full_dag", true).value = v; put("orch_full_dag", v) }

    /** Comprehensive mode: publish the plan and wait for confirmation before acting */
    var orchPlanMode: Boolean
        get() = mem("orch_plan_mode", true).value
        set(v) { mem("orch_plan_mode", true).value = v; put("orch_plan_mode", v) }

    /** Comprehensive mode: draft two candidate plans and let the user pick one */
    var orchDualPlan: Boolean
        get() = mem("orch_dual_plan", true).value
        set(v) { mem("orch_dual_plan", true).value = v; put("orch_dual_plan", v) }

    /** Comprehensive mode: keep the plan the user did not pick as the fallback */
    var orchBackupPlan: Boolean
        get() = mem("orch_backup_plan", true).value
        set(v) { mem("orch_backup_plan", true).value = v; put("orch_backup_plan", v) }

    /** Comprehensive mode: every decomposed subtask carries a priority without being asked */
    var orchAutoPriority: Boolean
        get() = mem("orch_auto_priority", true).value
        set(v) { mem("orch_auto_priority", true).value = v; put("orch_auto_priority", v) }

    /**
     * Chain block active.
     * Comprehensive mode reads its own switch, so the chain and the DAG can stack;
     * classic mode still reads the exclusive form.
     */
    val orchChainOn: Boolean get() = if (orchFull) orchFullChain else orchForm == "chain"

    /** DAG block active; independent from the chain under comprehensive mode */
    val orchDagOn: Boolean get() = if (orchFull) orchFullDag else orchForm == "dag"

    /** 只在复杂目标时拆解：两种情况共用，一句话能做完的直接做 */
    var planComplexOnly: Boolean
        get() = mem("plan_complex_only", true).value
        set(v) { mem("plan_complex_only", true).value = v; put("plan_complex_only", v) }

    /** 步骤链：是否把步骤清单展示给用户 */
    var chainShow: Boolean
        get() = mem("chain_show", true).value
        set(v) { mem("chain_show", true).value = v; put("chain_show", v) }

    /** 步骤链：失败时是否自行调整后续步骤 */
    var chainRetry: Boolean
        get() = mem("chain_retry", true).value
        set(v) { mem("chain_retry", true).value = v; put("chain_retry", v) }

    /** 步骤链：子任务上限，0 = 不限 */
    var chainMaxSteps: Int
        get() = mem("chain_max_steps", 0).value
        set(v) {
            val n = v.coerceIn(0, 50)
            mem("chain_max_steps", 0).value = n
            put("chain_max_steps", n)
        }

    /** 步骤链：额外要求，原样拼进该段末尾 */
    var chainExtra: String
        get() = mem("chain_extra", "").value
        set(v) { mem("chain_extra", "").value = v; put("chain_extra", v) }

    /** DAG：是否把节点图展示给用户 */
    var dagShow: Boolean
        get() = mem("dag_show", true).value
        set(v) { mem("dag_show", true).value = v; put("dag_show", v) }

    /** DAG：节点失败时是否重排下游 */
    var dagRetry: Boolean
        get() = mem("dag_retry", true).value
        set(v) { mem("dag_retry", true).value = v; put("dag_retry", v) }

    /** DAG：节点数上限，0 = 不限 */
    var dagMaxNodes: Int
        get() = mem("dag_max_nodes", 0).value
        set(v) {
            val n = v.coerceIn(0, 50)
            mem("dag_max_nodes", 0).value = n
            put("dag_max_nodes", n)
        }

    /** DAG：是否允许互不依赖的分支并行推进 */
    var dagParallel: Boolean
        get() = mem("dag_parallel", true).value
        set(v) { mem("dag_parallel", true).value = v; put("dag_parallel", v) }

    /** DAG：额外要求，原样拼进该段末尾 */
    var dagExtra: String
        get() = mem("dag_extra", "").value
        set(v) { mem("dag_extra", "").value = v; put("dag_extra", v) }

    /**
     * Legacy flat keys, kept so old installs do not lose their settings.
     * Read only during migration in init(); the UI edits the per-form keys above.
     */
    var planShow: Boolean
        get() = mem("plan_show", true).value
        set(v) { mem("plan_show", true).value = v; put("plan_show", v) }

    var planRetry: Boolean
        get() = mem("plan_retry", true).value
        set(v) { mem("plan_retry", true).value = v; put("plan_retry", v) }

    var planMaxSteps: Int
        get() = mem("plan_max_steps", 0).value
        set(v) { mem("plan_max_steps", v.coerceIn(0, 50)).value = v.coerceIn(0, 50); put("plan_max_steps", v.coerceIn(0, 50)) }

    var planExtra: String
        get() = mem("plan_extra", "").value
        set(v) { mem("plan_extra", "").value = v; put("plan_extra", v) }

    var replyStyle: String
        get() = mem("reply_style", "").value
        set(v) { mem("reply_style", "").value = v; put("reply_style", v) }

    var promptOptStyle: String
        get() = mem("prompt_opt_style", "").value
        set(v) { mem("prompt_opt_style", "").value = v; put("prompt_opt_style", v) }

    /**关掉「保持原语言」后的输出语种：auto = 自动（由模型按原文判断）；其余值 = 强制统一成该语种*/
    var promptOptLang: String
        get() = mem("prompt_opt_lang", "auto").value
        set(v) { mem("prompt_opt_lang", "auto").value = v; put("prompt_opt_lang", v) }

    /**永不询问优化方向：开启后优化器不许反问，信息不足就按最短理解直接改，改不了就原样返回 */
    var promptOptNoAsk: Boolean
        get() = mem("prompt_opt_noask", true).value
        set(v) { mem("prompt_opt_noask", true).value = v; put("prompt_opt_noask", v) }

    /**开启自定义补充优化：关掉时设置页不显示「优化方向自定义」输入框，也不往提示里拼 */
    var promptOptExtraOn: Boolean
        get() = mem("prompt_opt_extra_on", false).value
        set(v) { mem("prompt_opt_extra_on", false).value = v; put("prompt_opt_extra_on", v) }

    /**自定义优化偏好总开关：开关两个下拉（档位 / 风格）才生效 */
    var promptOptPrefOn: Boolean
        get() = mem("prompt_opt_pref_on", false).value
        set(v) { mem("prompt_opt_pref_on", false).value = v; put("prompt_opt_pref_on", v) }

    /**优化偏好档位：auto / brief / full / detail，对应「自动 / 极简 / 全面 / 详细」*/
    var promptOptLevel: String
        get() = mem("prompt_opt_level", "auto").value
        set(v) { mem("prompt_opt_level", "auto").value = v; put("prompt_opt_level", v) }

    /**优化偏好风格：auto / strict / code / draw / science，对应「自动 / 严谨 / 代码 / 绘图 / 科学」*/
    var promptOptTone: String
        get() = mem("prompt_opt_tone", "auto").value
        set(v) { mem("prompt_opt_tone", "auto").value = v; put("prompt_opt_tone", v) }

    var topP: Float
        get() = mem("top_p", -1f).value
        set(v) { mem("top_p", -1f).value = v; put("top_p", v) }

    var topK: Int
        get() = mem("top_k", 0).value
        set(v) { mem("top_k", 0).value = v; put("top_k", v) }

    var presencePenalty: Float
        get() = mem("presence_penalty", -9f).value
        set(v) { mem("presence_penalty", -9f).value = v; put("presence_penalty", v) }

    var frequencyPenalty: Float
        get() = mem("frequency_penalty", -9f).value
        set(v) { mem("frequency_penalty", -9f).value = v; put("frequency_penalty", v) }

    var repeatPenalty: Float
        get() = mem("repeat_penalty", 0f).value
        set(v) { mem("repeat_penalty", 0f).value = v; put("repeat_penalty", v) }

    var toolBudgetTokens: Int
        get() = mem("tool_budget_tokens", 0).value
        set(v) { mem("tool_budget_tokens", 0).value = v; put("tool_budget_tokens", v) }

    var temperature: Float
        get() = mem("temperature", -1f).value
        set(v) { mem("temperature", -1f).value = v; put("temperature", v) }

    var modelVision: Boolean
        get() = mem("model_vision", true).value
        set(v) { mem("model_vision", true).value = v; put("model_vision", v) }

    var modelToolCall: Boolean
        get() = mem("model_tool_call", true).value
        set(v) { mem("model_tool_call", true).value = v; put("model_tool_call", v) }

    var modelReasoning: Boolean
        get() = mem("model_reasoning", true).value
        set(v) { mem("model_reasoning", true).value = v; put("model_reasoning", v) }

    var modelNativeSearch: Boolean
        get() = mem("model_native_search", false).value
        set(v) { mem("model_native_search", false).value = v; put("model_native_search", v) }

    /**
     * 本轮要不要模型搜（三条杠里的搜索开关）。
     * 与上面的 modelNativeSearch 分工：那个是「模型/配置声明支持搜索」的能力项（进 profile 存档），
     * 这个是「这次用不用」的意愿项（只在本机记忆，不进配置快照）。两者互不改写，只有能力没声明时这里无权开启。
     */
    var nativeSearchOn: Boolean
        get() = mem("native_search_on", false).value
        set(v) { mem("native_search_on", false).value = v; put("native_search_on", v) }

    /** 是否向服务端下发创造性采样参数（temperature / top_p / top_k）：不认这些字段的厂商会直接 400 */
    var modelCreative: Boolean
        get() = mem("model_creative", false).value
        set(v) { mem("model_creative", false).value = v; put("model_creative", v) }

    /** 是否向服务端下发重复控制参数（presence / frequency / repeat penalty）：同上，按厂商能力开关 */
    var modelRepeat: Boolean
        get() = mem("model_repeat", false).value
        set(v) { mem("model_repeat", false).value = v; put("model_repeat", v) }

    /** 接口协议：chat = OpenAI Chat Completions（/chat/completions）；responses = OpenAI Responses API（/responses） */
    var modelProtocol: String
        get() = mem("model_protocol", "chat").value
        set(v) { mem("model_protocol", "chat").value = v; put("model_protocol", v) }

    var tavilyKey: String
        get() = mem("tavily_key", "").value
        set(v) { mem("tavily_key", "").value = v; Vault.put("tavily_key", v.trim()) }
    var searchProvider: String
        get() = mem("search_provider", "").value
        set(v) { mem("search_provider", "").value = v; put("search_provider", v) }

    /** Comma separated ids of every enabled search provider; empty means legacy single value. */
    var searchProviders: String
        get() = mem("search_providers", "").value
        set(v) { mem("search_providers", "").value = v; put("search_providers", v) }

    /** Id of the provider used first among the enabled ones; blank falls back to the first active. */
    var searchDefault: String
        get() = mem("search_default", "").value
        set(v) { mem("search_default", "").value = v; put("search_default", v) }
    /**
     * 多模态能力自填连接（不再复用模型档案）：
     * 每个能力（image / video / voice）各存 base / key / model / proto 四项，
     * 外加该能力的生成参数默认值（aspect / quality / seconds / voice / format …）。
     * key 走 Vault（密钥），其余走普通 SharedPreferences（不含密钥）。
     */
    fun mmCfg(region: String, field: String): String {
        if (region.isBlank() || field.isBlank()) return ""
        val k = "mm_${region}_$field"
        val st = mem(k, if (field == "proto") "auto" else "")
        if (st.value == "") st.value = if (field == "key") Vault.get(k) else (sp?.getString(k, "") ?: "")
        return st.value
    } //读多模态配置
    fun setMmCfg(region: String, field: String, v: String) {
        if (region.isBlank() || field.isBlank()) return
        val k = "mm_${region}_$field"
        mem(k, if (field == "proto") "auto" else "").value = v
        if (field == "key") Vault.put(k, v.trim()) else put(k, v)
    } //写多模态配置

    /** Model reference for the "AI concurrent summary" block (ModelRef string); blank follows the session model. */
    var aiSumRef: String
        get() = mem("ai_sum_ref", "").value
        set(v) { mem("ai_sum_ref", "").value = v; put("ai_sum_ref", v) }


    var personaId: String
        get() = mem("persona_id", "").value
        set(v) { mem("persona_id", "").value = v; put("persona_id", v) }

    var personaSeed: Int
        get() = mem("persona_seed", 0).value
        set(v) { mem("persona_seed", 0).value = v; put("persona_seed", v) }

    var avatarOn: Boolean
        get() = mem("avatar_on", true).value
        set(v) { mem("avatar_on", true).value = v; put("avatar_on", v) }

    /** 不使用双方头像：用户头像与 AI 头像一起隐藏；与 avatarOn 取与，只做「临时全关」的开关 */
    var noAvatar: Boolean
        get() = mem("no_avatar", false).value
        set(v) { mem("no_avatar", false).value = v; put("no_avatar", v) }

    /** 实际是否显示头像：头像总开关打开且没勾「不使用双方头像」时为真，全工程只读这一处 */
    val showAvatar: Boolean get() = avatarOn && !noAvatar

    var avatarUser: String
        get() = mem("avatar_user", "").value
        set(v) { mem("avatar_user", "").value = v; put("avatar_user", v) }

    var avatarAiMode: String
        get() = mem("avatar_ai_mode", "persona").value
        set(v) { mem("avatar_ai_mode", "persona").value = v; put("avatar_ai_mode", v) }

    var bubbleCapsule: Boolean
        get() = mem("bubble_capsule", false).value
        set(v) { mem("bubble_capsule", false).value = v; put("bubble_capsule", v) }

    /** 气泡左右内边距（dp）：胶囊模式下自动再 +4，给弧线留余量 */
    var bubblePadH: Int
        get() = mem("bubble_pad_h", 12).value
        set(v) { mem("bubble_pad_h", 12).value = v; put("bubble_pad_h", v) }

    /** 气泡上下内边距（dp）：胶囊模式下自动 -1，避免整体显得过胖 */
    var bubblePadV: Int
        get() = mem("bubble_pad_v", 12).value
        set(v) { mem("bubble_pad_v", 12).value = v; put("bubble_pad_v", v) }

    /** 气泡圆角（dp）：胶囊模式在此值上 +2，默认为 16dp 的大圆角 */
    var bubbleRadius: Int
        get() = mem("bubble_radius", 14).value
        set(v) { mem("bubble_radius", 14).value = v; put("bubble_radius", v) }

    /** 聊天头像边长（dp）：AI 与用户两侧共用，气泡左缘缩进按它推算 */
    var avatarSize: Int
        get() = mem("avatar_size", 28).value
        set(v) { mem("avatar_size", 28).value = v; put("avatar_size", v) }

    /** 输入框最大高度（dp）：浮窗/展开输入区超过后内部滚动，而不是继续顶掉消息列表 */
    var inputMaxH: Int
        get() = mem("input_max_h", 380).value
        set(v) { mem("input_max_h", 380).value = v; put("input_max_h", v) }

    /** 输入框最大行数：超出的文字在输入框内滚动 */
    var inputLines: Int
        get() = mem("input_lines", 5).value
        set(v) { mem("input_lines", 5).value = v; put("input_lines", v) }

    /**
     * 聊天卡片样式：0 = 分式；1 = 整体式；2 = 无卡片（消息与工具内容贴边显示）。
     * Default is 2 (no card): a bubble face would cause one background / radius jump
     * when streaming hands over to the persisted message, so cards are off by default.
     * Users who already saved an old value keep their own choice; only fresh installs see 2.
     */
    var chatCardStyle: Int
        get() = mem("chat_card_style", 2).value
        set(v) { mem("chat_card_style", 2).value = v; put("chat_card_style", v) }

    var avatarAi: String
        get() = mem("avatar_ai", "").value
        set(v) { mem("avatar_ai", "").value = v; put("avatar_ai", v) }

    var waifuMode: Boolean
        get() = mem("waifu_mode", false).value
        set(v) { mem("waifu_mode", false).value = v; put("waifu_mode", v) }

    /**
     * Thinking expand style.
     * true  = new style: an expanded block shows the whole reasoning with no height cap.
     * false = legacy style: an expanded block scrolls inside a 240dp window.
     * Default is true because the uncapped block reads better on every device we ship to.
     */
    var thinkFull: Boolean
        get() = mem("think_full", true).value
        set(v) { mem("think_full", true).value = v; put("think_full", v) }

    /**
     * Whether search replies may carry inline source chips.
     *
     * On: the system prompt and the web_search tool description ask the model to mark
     * `[n]` after a sentence, and replies render those markers as favicon + page title chips.
     * Off: the citation rules are left out of the prompt and the renderer draws no chips.
     * Default is on because the feature is the reason the citation rules exist at all.
     */
    var searchCite: Boolean
        get() = mem("search_cite", true).value
        set(v) { mem("search_cite", true).value = v; put("search_cite", v) }

    /**
     * How many consecutive tool calls may stay expanded before the run folds into one row.
     * 0 disables folding entirely. Default 2: one or two calls read fine inline, three or
     * more turn into a wall of rows and hide the actual answer.
     */
    var toolFold: Int
        get() = mem("tool_fold", 2).value
        set(v) {
            val n = v.coerceIn(0, 9)
            mem("tool_fold", 2).value = n
            put("tool_fold", n)
        }

    /**
     * Ask before leaving the app.
     * When on, the first back press at the chat root shows a confirm card instead of
     * finishing; a second back press (or the card button) really exits.
     */
    var exitConfirm: Boolean
        get() = mem("exit_confirm", false).value
        set(v) { mem("exit_confirm", false).value = v; put("exit_confirm", v) }

    var waifuBounce: Boolean
        get() = mem("waifu_bounce", true).value
        set(v) { mem("waifu_bounce", true).value = v; put("waifu_bounce", v) }

    var waifuReal: Boolean
        get() = mem("waifu_real", false).value
        set(v) { mem("waifu_real", false).value = v; put("waifu_real", v) }

    /**
     * Sentence splitting mode used while streaming a reply.
     *
     * 0 = off, the whole paragraph lands as one message.
     * 1 = legacy, split after sentence punctuation, long sentences re-broken at commas (72 chars).
     * 2 = realistic, split at commas too so every bubble stays short (26 chars).
     * 3 = guarded realistic, same as 2 but code fences, tables and display math are never cut.
     *
     * Default is 3: a reply that contains a code block used to be chopped in the middle of it,
     * which is worse than one long bubble.
     */
    var waifuSplit: Int
        get() = mem("waifu_split", 3).value
        set(v) {
            val n = v.coerceIn(0, 3)
            mem("waifu_split", 3).value = n
            put("waifu_split", n)
        }

    /** True when the active splitting mode uses the realistic bubble width and pop animation. */
    val waifuNarrow: Boolean
        get() = waifuSplit >= 2

    var waifuTypeMs: Int
        get() = mem("waifu_type_ms", 45).value
        set(v) {
            val n = v.coerceIn(20, 150)
            mem("waifu_type_ms", 45).value = n
            put("waifu_type_ms", n)
        }
    var waifuTyping: Boolean
        get() = mem("waifu_typing", true).value
        set(v) { mem("waifu_typing", true).value = v; put("waifu_typing", v) }

    /**
     * Master switch for the three follow-up question chips under the last reply.
     *
     * Off means the prompt never asks for the options block, so no reply carries it and nothing is
     * stored. Turning it off does not delete chips already written to history.
     */
    var suggestOn: Boolean
        get() = mem("suggest_on", true).value
        set(v) { mem("suggest_on", true).value = v; put("suggest_on", v) }

    /**
     * What a chip does when tapped: true sends it straight away, false fills the composer.
     *
     * Sending straight away is the default because the whole point of the chips is one tap, but a
     * user who likes to edit before sending still needs the other mode.
     */
    var suggestSend: Boolean
        get() = mem("suggest_send", true).value
        set(v) { mem("suggest_send", true).value = v; put("suggest_send", v) }

    /**
     * Whether the persistent background authorization is in force.
     *
     * Written by [b.ai.device.sys.keep.BgKeep] after the shell commands actually succeeded, so
     * the settings card reflects the device instead of the button the user pressed.
     */
    var bgKeepOn: Boolean
        get() = mem("bg_keep_on", false).value
        set(v) { mem("bg_keep_on", false).value = v; put("bg_keep_on", v) }

    /**
     * Whether the recents entry stays hidden, which rides along with [bgKeepOn].
     *
     * Defaults to on, because hiding the entry is what keeps a swipe-clear from killing the
     * process the authorization was granted for. Turning it off is allowed and asks for a
     * confirmation first, since a careless swipe then ends the background run.
     */
    var bgHideRecents: Boolean
        get() = mem("bg_hide_recents", true).value
        set(v) { mem("bg_hide_recents", true).value = v; put("bg_hide_recents", v) }


    var systemPrompt: String
        get() = mem("system_prompt", "").value
        set(v) {
            mem("system_prompt", "").value = v
            put("system_prompt", v)

            Store.write(SYSTEM_PROMPT_FILE, v)
        }

    private fun searchCfgKey(provider: String, field: String): String =
        if (provider == "tavily" && field == "key") "tavily_key" else "search_cfg_${provider}_$field"

    private fun searchCfgSecret(field: String): Boolean = field == "key" || field.endsWith("_key")

    fun searchCfg(provider: String, field: String): String {
        if (provider.isBlank() || field.isBlank()) return ""
        val k = searchCfgKey(provider, field)
        val st = mem(k, "")
        if (st.value == "") st.value = if (searchCfgSecret(field)) Vault.get(k) else sp?.getString(k, "") ?: ""
        return st.value
    }

    fun setSearchCfg(provider: String, field: String, v: String) {
        if (provider.isBlank() || field.isBlank()) return
        val k = searchCfgKey(provider, field)
        mem(k, "").value = v
        if (searchCfgSecret(field)) Vault.put(k, v.trim()) else put(k, v)
    }

    /** 自定义原生联网声明（JSON）：填了就覆盖内置厂商规则，{"body":{..}} 浅合并 / {"tools":[..]} 追加 / {"type":..} 单条工具 */
    var nativeSearchTool: String
        get() = mem("native_search_tool", "").value
        set(v) { mem("native_search_tool", "").value = v; put("native_search_tool", v) }

    var extraParams: String
        get() = mem("extra_params", "").value
        set(v) { mem("extra_params", "").value = v; put("extra_params", v) }

    var workspace: String
        get() = mem("workspace", "").value
        set(v) { mem("workspace", "").value = v; put("workspace", v) }

    var defaultWorkspace: String
        get() = mem("default_workspace", "").value
        set(v) { mem("default_workspace", "").value = v; put("default_workspace", v) }

    var darkTheme: Int
        get() = mem("dark_theme", 0).value
        set(v) { mem("dark_theme", 0).value = v; put("dark_theme", v) }

    var fontScale: Float
        get() = mem("font_scale", 1f).value
        set(v) { mem("font_scale", 1f).value = v; put("font_scale", v) }

    var floatInput: Boolean
        get() = mem("float_input", false).value
        set(v) { mem("float_input", false).value = v; put("float_input", v) }

    /** 极简标题栏：顶栏透明、只留按钮，标题随列表上滑渐隐（预算环与工作区入口改到别处） */
    var uiMinimalBar: Boolean
        get() = mem("ui_minimal_bar", false).value
        set(v) { mem("ui_minimal_bar", false).value = v; put("ui_minimal_bar", v) }
    /** 简约输入框态：无底胶囊输入框 + 圆形语音键 + 运行模式收进模型面板 */
    var uiMinimalInput: Boolean
        get() = mem("ui_minimal_input", false).value
        set(v) { mem("ui_minimal_input", false).value = v; put("ui_minimal_input", v) }
    // Minimal home: empty chat keeps only a centered two-line greeting, no typewriter, no feature tiles
    var uiMinimalHome: Boolean
        get() = mem("ui_minimal_home", true).value
        set(v) { mem("ui_minimal_home", true).value = v; put("ui_minimal_home", v) }

    // Update source for the history page: "github" pulls the public release list, "official" uses
    // the project endpoint. GitHub stays the default because it needs no build-time configuration.
    var updSrc: String
        get() = mem("upd_src", "github").value
        set(v) { mem("upd_src", "github").value = v; put("upd_src", v) }

    /** 文件显示偏好：开启后聊天正文里识别到的绝对路径不再是蓝字，而是「图标 +文件名」小卡片 */
    var fileChip: Boolean
        get() = mem("file_chip", false).value
        set(v) { mem("file_chip", false).value = v; put("file_chip", v) }


    /** 回车键是否直接发送；关掉时回车只换行（外接键盘/物理键盘场景用） */
    var enterSend: Boolean
        get() = mem("enter_send", true).value
        set(v) { mem("enter_send", true).value = v; put("enter_send", v) }

    var voiceInput: Boolean
        get() = mem("voice_input", false).value
        set(v) { mem("voice_input", false).value = v; put("voice_input", v) }

    /** Master switch for the whole full-screen input feature: off means no entry point at all */
    var fullInputOn: Boolean
        get() = mem("full_input_on", true).value
        set(v) { mem("full_input_on", true).value = v; put("full_input_on", v) }

    var fullInputNew: Boolean
        get() = mem("full_input_new", true).value
        set(v) { mem("full_input_new", true).value = v; put("full_input_new", v) }

    /** Character count that makes the full-screen entry appear when the new logic is on */
    var fullInputTh: Int
        get() = mem("full_input_th", 15).value
        set(v) { mem("full_input_th", 15).value = v; put("full_input_th", v) }

    var pasteToFile: Boolean
        get() = mem("paste_to_file", true).value
        set(v) { mem("paste_to_file", true).value = v; put("paste_to_file", v) }

    var pasteLimit: Int
        get() = mem("paste_limit", 3000).value
        set(v) { mem("paste_limit", 3000).value = v; put("paste_limit", v) }

    /**
     * 附件复制上限（MB）：选进来的文件小于它就整份复制进私有目录；
     * 超过就直接持久引用原文件（content://），不再复制——1GB 的 APK 也就不会占双份空间、也不用等几分钟。
     */
    var attachCopyMax: Int
        get() = mem("attach_copy_max", 16).value
        set(v) { mem("attach_copy_max", 16).value = v; put("attach_copy_max", v) }

    var glassCard: Boolean
        get() = mem("glass_card", false).value
        set(v) { mem("glass_card", false).value = v; put("glass_card", v) }

    var cardAlpha: Int
        get() = mem("card_alpha", 100).value
        set(v) { mem("card_alpha", 100).value = v; put("card_alpha", v) }

    var cardCorner: Int
        get() = mem("card_corner", 16).value
        set(v) { mem("card_corner", 16).value = v.coerceIn(0, 32); put("card_corner", v.coerceIn(0, 32)) }

    /**
     * Quiet screen operation, experimental (设置 →权限 →屏幕操作).
     *
     * "off" is the default and behaves exactly like before. "guard" checks the target window
     * before and after every tap / swipe / long press and aborts the action when the window
     * changed underneath us, so a foreground switch can not turn the injected gesture into a
     * tap on the wrong screen. "isolate" additionally tries to run the target app on a second
     * virtual display, which needs Shizuku or Root because the accessibility gesture API has no
     * display parameter and the shell path is the only way to aim at another display. Any
     * unsupported device degrades to "guard" at runtime and says so.
     */
    var a11yQuiet: String
        get() = mem("a11y_quiet", "off").value.let { if (it == "guard" || it == "isolate") it else "off" }
        set(v) {
            val m = if (v == "guard" || v == "isolate") v else "off"
            mem("a11y_quiet", "off").value = m
            put("a11y_quiet", m)
        }

    /** True when any quiet screen operation level is on */
    val a11yQuietOn: Boolean get() = a11yQuiet != "off"

    /** True when the isolate level is selected, the window guard is implied by it */
    val a11yQuietIso: Boolean get() = a11yQuiet == "isolate"

    var scrollBtnStyle: Int
        get() = mem("scroll_btn_style", 0).value
        set(v) { mem("scroll_btn_style", 0).value = v.coerceIn(0, 2); put("scroll_btn_style", v.coerceIn(0, 2)) }

    /** Whether the upward message jump key is shown above the scroll down key */
    var scrollJumpOn: Boolean
        get() = mem("scroll_jump_on", true).value
        set(v) { mem("scroll_jump_on", true).value = v; put("scroll_jump_on", v) }

    /** How many conversation rounds the jump panel shows at most */
    var scrollJumpCount: Int
        get() = mem("scroll_jump_count", 7).value.coerceIn(3, 20)
        set(v) {
            val n = v.coerceIn(3, 20)
            mem("scroll_jump_count", 7).value = n
            put("scroll_jump_count", n)
        }

    /** Jump pill text source: 0 = user message, 1 = first sentence of the AI reply, 2 = both */
    var scrollJumpText: Int
        get() = mem("scroll_jump_text", 2).value.coerceIn(0, 2)
        set(v) { mem("scroll_jump_text", 2).value = v.coerceIn(0, 2); put("scroll_jump_text", v.coerceIn(0, 2)) }

    /** Whether the jump pill text is truncated to scrollJumpChars characters */
    var scrollJumpClip: Boolean
        get() = mem("scroll_jump_clip", true).value
        set(v) { mem("scroll_jump_clip", true).value = v; put("scroll_jump_clip", v) }

    /** Character budget of one jump pill when truncation is on */
    var scrollJumpChars: Int
        get() = mem("scroll_jump_chars", 40).value.coerceIn(10, 120)
        set(v) {
            val n = v.coerceIn(10, 120)
            mem("scroll_jump_chars", 40).value = n
            put("scroll_jump_chars", n)
        } //jump pill char budget

    /**
     * Model preference when re-sending after a context compaction.
     * false = inherit the profile frozen when the round started (default).
     * true = resolve the backend again on every re-send, so a profile switched from the
     * three-line picker while the round was running is picked up immediately.
     */
    var ctxResendLive: Boolean
        get() = mem("ctx_resend_live", false).value
        set(v) { mem("ctx_resend_live", false).value = v; put("ctx_resend_live", v) }



    var termFont: Int
        get() = mem("term_font", 10).value
        set(v) { mem("term_font", 10).value = v.coerceIn(9, 14); put("term_font", v.coerceIn(9, 14)) }

    var termFontFile: String
        get() = mem("term_font_file", "").value
        set(v) { mem("term_font_file", "").value = v; put("term_font_file", v) }

    var termFg: Int
        get() = mem("term_fg", TERM_FG_DEFAULT).value
        set(v) { mem("term_fg", TERM_FG_DEFAULT).value = v; put("term_fg", v) }

    var termBg: Int
        get() = mem("term_bg", TERM_BG_DEFAULT).value
        set(v) { mem("term_bg", TERM_BG_DEFAULT).value = v; put("term_bg", v) }

    var uiFontFile: String
        get() = mem("ui_font_file", "").value
        set(v) { mem("ui_font_file", "").value = v; put("ui_font_file", v) }

    var userFontFile: String
        get() = mem("user_font_file", "").value
        set(v) { mem("user_font_file", "").value = v; put("user_font_file", v) }

    var aiFontFile: String
        get() = mem("ai_font_file", "").value
        set(v) { mem("ai_font_file", "").value = v; put("ai_font_file", v) }

    var globalIndent: Int
        get() = mem("global_indent", 0).value
        set(v) { mem("global_indent", 0).value = v.coerceIn(0, 32); put("global_indent", v.coerceIn(0, 32)) }

    var dialogCorner: Int
        get() = mem("dialog_corner", 20).value
        set(v) { mem("dialog_corner", 20).value = v.coerceIn(0, 32); put("dialog_corner", v.coerceIn(0, 32)) }

    var sliderAccent: Boolean
        get() = mem("slider_accent", false).value
        set(v) { mem("slider_accent", false).value = v; put("slider_accent", v) }

    var sliderTrack: Int
        get() = mem("slider_track", 18).value
        set(v) { mem("slider_track", 18).value = v.coerceIn(5, 60); put("slider_track", v.coerceIn(5, 60)) }

    // Track thickness of every GlassSlider. 12dp by default, adjustable 8..22dp.
    // The getter clamps stored values so configs saved with the old 26dp default still render in range.
    var sliderTrackH: Int
        get() = mem("slider_track_h", 12).value.coerceIn(8, 22)
        set(v) {
            val n = v.coerceIn(8, 22)
            mem("slider_track_h", 12).value = n
            put("slider_track_h", n)
        }

    var mdFont: Int
        get() = mem("md_font", 13).value
        set(v) { mem("md_font", 13).value = v.coerceIn(11, 18); put("md_font", v.coerceIn(11, 18)) }

    var mdLine: Int
        get() = mem("md_line", 155).value
        set(v) { mem("md_line", 155).value = v.coerceIn(100, 220); put("md_line", v.coerceIn(100, 220)) }

    var mdGap: Int
        get() = mem("md_gap", 8).value
        set(v) { mem("md_gap", 8).value = v.coerceIn(0, 24); put("md_gap", v.coerceIn(0, 24)) }

    var mdIndent: Int
        get() = mem("md_indent", 12).value
        set(v) { mem("md_indent", 12).value = v.coerceIn(0, 32); put("md_indent", v.coerceIn(0, 32)) }

    var mdPad: Int
        get() = mem("md_pad", 0).value
        set(v) { mem("md_pad", 0).value = v.coerceIn(0, 24); put("md_pad", v.coerceIn(0, 24)) }

    var mdCode: Int
        get() = mem("md_code", 12).value
        set(v) { mem("md_code", 12).value = v.coerceIn(9, 16); put("md_code", v.coerceIn(9, 16)) }

    /**
     * Body text weight of AI replies: 0 = normal, 1 = medium, 2 = semi bold, 3 = bold.
     * Applies to every markdown block, and inline `**strong**` always sits one step above
     * whatever this is set to, so emphasis keeps working at any weight.
     */
    var mdWeight: Int
        get() = mem("md_weight", 0).value
        set(v) { mem("md_weight", 0).value = v.coerceIn(0, 3); put("md_weight", v.coerceIn(0, 3)) }

    /** Body text colour preset: 0 = follow theme, 1..8 = fixed ink presets, 9 = [mdInkCustom]. */
    var mdInk: Int
        get() = mem("md_ink", 0).value
        set(v) { mem("md_ink", 0).value = v.coerceIn(0, 9); put("md_ink", v.coerceIn(0, 9)) }

    /** Custom ink in any notation the parser accepts (#RGB / #RRGGBB / #AARRGGBB / 0xRRGGBB / r,g,b). */
    var mdInkCustom: String
        get() = mem("md_ink_custom", "#1A1C1E").value
        set(v) { mem("md_ink_custom", "#1A1C1E").value = v.trim(); put("md_ink_custom", v.trim()) }

    /**
     * 数学公式渲染引擎：0=关闭（原样显示源码） 1=KaTeX（WebView，还原度最高） 2=JLaTeXMath（原生位图，快且省内存）
     * 只影响块级公式的渲染方式；行内公式恒用 JLaTeXMath（KaTeX 无法嵌入文本流）
     */
    var mdMath: Int
        get() = mem("md_math", 1).value
        set(v) { mem("md_math", 1).value = v.coerceIn(0, 2); put("md_math", v.coerceIn(0, 2)) }

    /**
     * Chart width policy: false = always fit the block (the whole plot is squeezed into the
     * screen), true = fixed point pitch with horizontal scrolling so a long series keeps
     * readable spacing. Default false.
     */
    var mdChartScroll: Boolean
        get() = mem("md_chart_scroll", false).value
        set(v) { mem("md_chart_scroll", false).value = v; put("md_chart_scroll", v) }

    /**
     * How many chart categories show in the viewport while scroll mode is on.
     * 0 = adaptive (fixed point pitch, about seven points visible), 1..100 = manual count.
     */
    var mdChartCols: Int
        get() = mem("md_chart_cols", 0).value
        set(v) { mem("md_chart_cols", 0).value = v.coerceIn(0, 100); put("md_chart_cols", v.coerceIn(0, 100)) }

    /**
     * Chart palette source: false = the fixed eight colour wheel, true = derive every series colour
     * from the live accent colour so diagrams follow the theme. Default false.
     */
    var mdChartTint: Boolean
        get() = mem("md_chart_tint", false).value
        set(v) { mem("md_chart_tint", false).value = v; put("md_chart_tint", v) }

    /** Mind map node font size in sp. Default 12. */
    var mmFont: Int
        get() = mem("mm_font", 12).value
        set(v) { mem("mm_font", 12).value = v.coerceIn(9, 18); put("mm_font", v.coerceIn(9, 18)) }

    /** Horizontal gap between sibling nodes in dp. Default 14. */
    var mmGapX: Int
        get() = mem("mm_gapx", 14).value
        set(v) { mem("mm_gapx", 14).value = v.coerceIn(4, 40); put("mm_gapx", v.coerceIn(4, 40)) }

    /** Vertical gap between parent and child levels in dp. Default 34. */
    var mmGapY: Int
        get() = mem("mm_gapy", 34).value
        set(v) { mem("mm_gapy", 34).value = v.coerceIn(16, 80); put("mm_gapy", v.coerceIn(16, 80)) }

    /** Node inner padding in dp, i.e. distance from text to node border. Default 8. */
    var mmPad: Int
        get() = mem("mm_pad", 8).value
        set(v) { mem("mm_pad", 8).value = v.coerceIn(4, 20); put("mm_pad", v.coerceIn(4, 20)) }

    /** Node corner radius in dp. Default 10. */
    var mmRadius: Int
        get() = mem("mm_radius", 10).value
        set(v) { mem("mm_radius", 10).value = v.coerceIn(0, 24); put("mm_radius", v.coerceIn(0, 24)) }

    /** Connector style: 0 = straight line, 1 = orthogonal elbow, 2 = bezier curve. Default 2. */
    var mmLink: Int
        get() = mem("mm_link", 2).value
        set(v) { mem("mm_link", 2).value = v.coerceIn(0, 2); put("mm_link", v.coerceIn(0, 2)) }

    /** Layout direction: 0 = top-down tree, 1 = left/right split around the root. Default 0. */
    var mmLayout: Int
        get() = mem("mm_layout", 0).value
        set(v) { mem("mm_layout", 0).value = v.coerceIn(0, 1); put("mm_layout", v.coerceIn(0, 1)) }

    /** Max inline canvas height in dp before the map collapses into a full screen view. Default 360. */
    var mmMaxH: Int
        get() = mem("mm_maxh", 360).value
        set(v) { mem("mm_maxh", 360).value = v.coerceIn(180, 900); put("mm_maxh", v.coerceIn(180, 900)) }

    var islandOn: Boolean
        get() = mem("island_on", true).value
        set(v) { mem("island_on", true).value = v; put("island_on", v) }

    var islandDone: Boolean
        get() = mem("island_done", true).value
        set(v) { mem("island_done", true).value = v; put("island_done", v) }

    var islandDoneSec: Int
        get() = mem("island_done_sec", 20).value
        set(v) { mem("island_done_sec", 20).value = v; put("island_done_sec", v) }

    var bkSecrets: Boolean
        get() = mem("bk_secrets", true).value
        set(v) { mem("bk_secrets", true).value = v; put("bk_secrets", v) }

    var tactileBtn: Boolean
        get() = mem("tactile_btn", false).value
        set(v) { mem("tactile_btn", false).value = v; put("tactile_btn", v) }

    /** 开关触感反馈：设置页里切换任意开关时轻震一下（个性化页可关）。 */
    var hapticSwitch: Boolean
        get() = mem("haptic_switch", true).value
        set(v) { mem("haptic_switch", true).value = v; put("haptic_switch", v) }

    var glassBar: Boolean
        get() = mem("glass_bar", false).value
        set(v) { mem("glass_bar", false).value = v; put("glass_bar", v) }

    var glassBlur: Int
        get() = mem("glass_blur", 4).value
        set(v) { mem("glass_blur", 4).value = v; put("glass_blur", v) }

    var glassLens: Int
        get() = mem("glass_lens", 8).value
        set(v) { mem("glass_lens", 8).value = v; put("glass_lens", v) }

    var glassHi: Int
        get() = mem("glass_hi", 50).value
        set(v) { mem("glass_hi", 50).value = v; put("glass_hi", v) }

    var glassVeil: Int
        get() = mem("glass_veil", 12).value
        set(v) { mem("glass_veil", 12).value = v; put("glass_veil", v) }

    var themeTint: Int
        get() = mem("theme_tint", 0).value
        set(v) { mem("theme_tint", 0).value = v; put("theme_tint", v) }

    var bgStyle: Int
        get() = mem("bg_style", 0).value
        set(v) { mem("bg_style", 0).value = v; put("bg_style", v) }

    var bgImg: String
        get() = mem("bg_img", "").value
        set(v) { mem("bg_img", "").value = v; put("bg_img", v) }

    var bgBlur: Int
        get() = mem("bg_blur", 0).value
        set(v) { mem("bg_blur", 0).value = v.coerceIn(0, 100); put("bg_blur", v.coerceIn(0, 100)) }

    /** 壁纸取色：开着时色系由背景图主色决定，上面的色系下拉变灰不可选 */
    var wallTint: Boolean
        get() = mem("wall_tint", false).value
        set(v) { mem("wall_tint", false).value = v; put("wall_tint", v) }

    /** 从壁纸取到的种色（ARGB int，0 表示还没取到）；落盘是为了冷启动直接上色，不用再解一次图 */
    var wallTintSeed: Int
        get() = mem("wall_tint_seed", 0).value
        set(v) { mem("wall_tint_seed", 0).value = v; put("wall_tint_seed", v) }

    var hintText: String
        get() = mem("hint_text", "").value
        set(v) { mem("hint_text", "").value = v; put("hint_text", v) }

    /**
     * 全局侧滑返回：系统给不了进度时，由应用自己在屏幕左边缘接管横向拖拽，
     * 直接驱动返回跟手动画。默认开，所有二级页都能侧滑。
     */
    var edgeSwipe: Boolean
        get() = mem("edge_swipe", true).value
        set(v) { mem("edge_swipe", true).value = v; put("edge_swipe", v) }

    /**
     * 预测性返回：系统手势按住时先把当前页缩小、露出下一层，中途松手还能取消。
     * 只有系统支持（Android 13+ 且开发者选项开了预测性返回动画）时才有跟手动画，
     * 其余设备退回普通返回，所以这里只管「应用侧要不要跟手」，不决定系统行为。
     */
    var predictiveBack: Boolean
        get() = mem("predictive_back", true).value
        set(v) { mem("predictive_back", true).value = v; put("predictive_back", v) }

    /** 渐变式模糊：关闭后聊天顶栏改为半透明实色，省掉逐帧重算的渐进模糊 */
    var gradBlur: Boolean
        get() = mem("grad_blur", true).value
        set(v) { mem("grad_blur", true).value = v; put("grad_blur", v) }

    /** 新版设置 UI（实验性）：大标题 + 玻璃模糊顶栏，关闭则回原顶栏 */
    var seNewUi: Boolean
        get() = mem("se_new_ui", false).value
        set(v) { mem("se_new_ui", false).value = v; put("se_new_ui", v) }

    /** New drawer UI: borderless rows, title only, grouped by last activity time */
    var seNewDrawer: Boolean
        get() = mem("se_new_drawer", true).value
        set(v) { mem("se_new_drawer", true).value = v; put("se_new_drawer", v) }

    var priceIn: Float
        get() = mem("price_in", 0f).value
        set(v) { mem("price_in", 0f).value = v; put("price_in", v) }

    var priceOut: Float
        get() = mem("price_out", 0f).value
        set(v) { mem("price_out", 0f).value = v; put("price_out", v) }

    var priceCache: Float
        get() = mem("price_cache", 0f).value
        set(v) { mem("price_cache", 0f).value = v; put("price_cache", v) }

    var autoBindWorkspace: Boolean
        get() = mem("auto_bind_workspace", true).value
        set(v) { mem("auto_bind_workspace", true).value = v; put("auto_bind_workspace", v) }
    var sessionWorkspace: String
        get() = mem("session_workspace", "").value
        set(v) { mem("session_workspace", "").value = v; put("session_workspace", v) }

    /** Which session the app opens on launch: 0 = remembered pick, 1 = newest, 2 = fresh chat. */
    var sessionStartMode: Int
        get() = mem("session_start_mode", 0).value
        set(v) { mem("session_start_mode", 0).value = v; putNow("session_start_mode", v) }

    /**
     * Last session the user picked, reopened on launch in remember mode.
     * Committed synchronously: the process may be killed right after the user taps a chat.
     */
    var lastSessionId: String
        get() = mem("last_session_id", "").value
        set(v) { mem("last_session_id", "").value = v; putNow("last_session_id", v) }


    var sessionWsManual: Boolean
        get() = mem("session_ws_manual", false).value
        set(v) { mem("session_ws_manual", false).value = v; put("session_ws_manual", v) }

    var wsMigrated: Boolean
        get() = mem("ws_migrated", false).value
        set(v) { mem("ws_migrated", false).value = v; put("ws_migrated", v) }

    var profileId: String
        get() = mem("profile_id", "default").value
        set(v) { mem("profile_id", "default").value = v; put("profile_id", v) }

    var maxTokens: Int
        get() = mem("max_tokens", 0).value
        set(v) { mem("max_tokens", 0).value = v; put("max_tokens", v) }

    var maxMode: Boolean
        get() = mem("max_mode", false).value
        set(v) { mem("max_mode", false).value = v; put("max_mode", v) }

    var devShow: Boolean
        get() = mem("dev_show", false).value
        set(v) { mem("dev_show", false).value = v; put("dev_show", v) }

    var devOn: Boolean
        get() = mem("dev_on", false).value
        set(v) { mem("dev_on", false).value = v; put("dev_on", v) }

    var linuxMirrorNode: String
        get() = mem("linux_mirror_node", "").value
        set(v) { mem("linux_mirror_node", "").value = v; put("linux_mirror_node", v) }

    var profileName: String
        get() = mem("profile_name", "").value
        set(v) { mem("profile_name", "").value = v; put("profile_name", v) }

    var profileCustom: Boolean
        get() = mem("profile_custom", false).value
        set(v) { mem("profile_custom", false).value = v; put("profile_custom", v) }

    var profileSeed: Int
        get() = mem("profile_seed", 0).value
        set(v) { mem("profile_seed", 0).value = v; put("profile_seed", v) }

    var injectTime: Boolean
        get() = mem("inject_time", true).value
        set(v) { mem("inject_time", true).value = v; put("inject_time", v) }

    var injectBattery: Boolean
        get() = mem("inject_battery", false).value
        set(v) { mem("inject_battery", false).value = v; put("inject_battery", v) }

    /** Append the elapsed time to every real tool result the model receives. */
    var toolStampTime: Boolean
        get() = mem("tool_stamp_time", true).value
        set(v) { mem("tool_stamp_time", true).value = v; put("tool_stamp_time", v) }

    /** Append the current battery level to every real tool result. */
    var toolStampBattery: Boolean
        get() = mem("tool_stamp_battery", false).value
        set(v) { mem("tool_stamp_battery", false).value = v; put("tool_stamp_battery", v) }

    var injectPlace: Boolean
        get() = mem("inject_place", false).value
        set(v) { mem("inject_place", false).value = v; put("inject_place", v) }

    var injectPrecise: Boolean
        get() = mem("inject_precise", false).value
        set(v) { mem("inject_precise", false).value = v; put("inject_precise", v) }

    var placeGeo: Boolean
        get() = mem("place_geo", true).value
        set(v) { mem("place_geo", true).value = v; put("place_geo", v) }

    var injectNoti: Boolean
        get() = mem("inject_noti", false).value
        set(v) { mem("inject_noti", false).value = v; put("inject_noti", v) }

    var notiLimit: Int
        get() = mem("noti_limit", 0).value
        set(v) { mem("noti_limit", 0).value = v; put("noti_limit", v) }

    /**注入设备信息：system 里的「设备：厂商 机型 / Android 版本」，实时段再补屏幕、内存、ABI */
    var injectDevice: Boolean
        get() = mem("inject_device", true).value
        set(v) { mem("inject_device", true).value = v; put("inject_device", v) }

    /**注入长期记忆：关掉时一条都不下发，模型这轮看不到记忆表 */
    var injectMem: Boolean
        get() = mem("inject_mem", true).value
        set(v) { mem("inject_mem", true).value = v; put("inject_mem", v) }

    /**记忆注入条数：0 = 不限；默认 35 条，够覆盖常用偏好又不至于把提示词撑爆 */
    var injectMemCount: Int
        get() = mem("inject_mem_count", 35).value
        set(v) { mem("inject_mem_count", v.coerceAtLeast(0)).value = v.coerceAtLeast(0); put("inject_mem_count", v.coerceAtLeast(0)) }

    var fcOn: Boolean
        get() = mem("fc_on", false).value
        set(v) { mem("fc_on", false).value = v; put("fc_on", v) }

    var fcW: Int
        get() = mem("fc_w", 300).value
        set(v) { mem("fc_w", 300).value = v; put("fc_w", v) }

    var fcH: Int
        get() = mem("fc_h", 430).value
        set(v) { mem("fc_h", 430).value = v; put("fc_h", v) }

    var fcFont: Int
        get() = mem("fc_font", 13).value
        set(v) { mem("fc_font", 13).value = v; put("fc_font", v) }

    var fcAlpha: Int
        get() = mem("fc_alpha", 100).value
        set(v) { mem("fc_alpha", 100).value = v; put("fc_alpha", v) }

    var fcX: Int
        get() = mem("fc_x", -1).value
        set(v) { mem("fc_x", -1).value = v; put("fc_x", v) }

    var fcY: Int
        get() = mem("fc_y", -1).value
        set(v) { mem("fc_y", -1).value = v; put("fc_y", v) }

    var a2aOn: Boolean
        get() = mem("a2a_on", false).value
        set(v) { mem("a2a_on", false).value = v; put("a2a_on", v) }
    var a2aPort: Int
        get() = mem("a2a_port", 8720).value
        set(v) { mem("a2a_port", 8720).value = v; put("a2a_port", v) }
    var a2aToken: String
        get() = mem("a2a_token", "").value
        set(v) { mem("a2a_token", "").value = v; Vault.put("a2a_token", v) }

    var petOn: Boolean
        get() = mem("pet_on", false).value
        set(v) { mem("pet_on", false).value = v; put("pet_on", v) }

    var petGlobal: Boolean
        get() = mem("pet_global", false).value
        set(v) { mem("pet_global", false).value = v; put("pet_global", v) }

    var petX: Int
        get() = mem("pet_x", -1).value
        set(v) { mem("pet_x", -1).value = v; put("pet_x", v) }

    var petY: Int
        get() = mem("pet_y", -1).value
        set(v) { mem("pet_y", -1).value = v; put("pet_y", v) }

    var petSize: Int
        get() = mem("pet_size", 120).value
        set(v) { val n = v.coerceIn(60, 260); mem("pet_size", 120).value = n; put("pet_size", n) }

    var petSeen: Int
        get() = mem("pet_seen", 0).value
        set(v) { mem("pet_seen", 0).value = v; put("pet_seen", v) }

    var petAlpha: Int
        get() = mem("pet_alpha", 100).value
        set(v) { val n = v.coerceIn(30, 100); mem("pet_alpha", 100).value = n; put("pet_alpha", n) }

    var petFlip: Boolean
        get() = mem("pet_flip", false).value
        set(v) { mem("pet_flip", false).value = v; put("pet_flip", v) }

    var petShadow: Boolean
        get() = mem("pet_shadow", true).value
        set(v) { mem("pet_shadow", true).value = v; put("pet_shadow", v) }

    var petCard: Boolean
        get() = mem("pet_card", false).value
        set(v) { mem("pet_card", false).value = v; put("pet_card", v) }

    var petFont: Int
        get() = mem("pet_font", 14).value
        set(v) { val n = v.coerceIn(9, 20); mem("pet_font", 14).value = n; put("pet_font", n) }

    var petFontBold: Boolean
        get() = mem("pet_font_bold", true).value
        set(v) { mem("pet_font_bold", true).value = v; put("pet_font_bold", v) }

    var petBubbleW: Int
        get() = mem("pet_bubble_w", 210).value
        set(v) { val n = v.coerceIn(100, 320); mem("pet_bubble_w", 210).value = n; put("pet_bubble_w", n) }

    var petBubbleR: Int
        get() = mem("pet_bubble_r", 14).value
        set(v) { val n = v.coerceIn(0, 28); mem("pet_bubble_r", 14).value = n; put("pet_bubble_r", n) }

    var petBubbleDark: Boolean
        get() = mem("pet_bubble_dark", false).value
        set(v) { mem("pet_bubble_dark", false).value = v; put("pet_bubble_dark", v) }

    var petFloat: Boolean
        get() = mem("pet_float", true).value
        set(v) { mem("pet_float", true).value = v; put("pet_float", v) }

    var petFloatAmp: Int
        get() = mem("pet_float_amp", 4).value
        set(v) { val n = v.coerceIn(0, 24); mem("pet_float_amp", 4).value = n; put("pet_float_amp", n) }

    var petFloatMs: Int
        get() = mem("pet_float_ms", 1600).value
        set(v) { val n = v.coerceIn(400, 4000); mem("pet_float_ms", 1600).value = n; put("pet_float_ms", n) }

    var petSwim: Boolean
        get() = mem("pet_swim", false).value
        set(v) { mem("pet_swim", false).value = v; put("pet_swim", v) }

    var petSwimSpeed: Int
        get() = mem("pet_swim_speed", 60).value
        set(v) { val n = v.coerceIn(10, 200); mem("pet_swim_speed", 60).value = n; put("pet_swim_speed", n) }

    var petSwimBounce: Boolean
        get() = mem("pet_swim_bounce", true).value
        set(v) { mem("pet_swim_bounce", true).value = v; put("pet_swim_bounce", v) }

    var petBounce: Boolean
        get() = mem("pet_bounce", true).value
        set(v) { mem("pet_bounce", true).value = v; put("pet_bounce", v) }

    var petBouncePct: Int
        get() = mem("pet_bounce_pct", 14).value
        set(v) { val n = v.coerceIn(0, 30); mem("pet_bounce_pct", 14).value = n; put("pet_bounce_pct", n) }

    var petTalk: Boolean
        get() = mem("pet_talk", true).value
        set(v) { mem("pet_talk", true).value = v; put("pet_talk", v) }

    var petBubbleMs: Int
        get() = mem("pet_bubble_ms", 2600).value
        set(v) { val n = v.coerceIn(800, 8000); mem("pet_bubble_ms", 2600).value = n; put("pet_bubble_ms", n) }

    var petTimedPct: Int
        get() = mem("pet_timed_pct", 35).value
        set(v) { val n = v.coerceIn(0, 100); mem("pet_timed_pct", 35).value = n; put("pet_timed_pct", n) }

    var petDblBal: Boolean
        get() = mem("pet_dbl_bal", true).value
        set(v) { mem("pet_dbl_bal", true).value = v; put("pet_dbl_bal", v) }

    var petSound: Boolean
        get() = mem("pet_sound", true).value
        set(v) { mem("pet_sound", true).value = v; put("pet_sound", v) }

    var petSoundVol: Int
        get() = mem("pet_sound_vol", 70).value
        set(v) { val n = v.coerceIn(20, 100); mem("pet_sound_vol", 70).value = n; put("pet_sound_vol", n) }

    var injectUsage: Boolean
        get() = mem("inject_usage", false).value
        set(v) { mem("inject_usage", false).value = v; put("inject_usage", v) }

    var autoA11y: Boolean
        get() = mem("auto_a11y", false).value
        set(v) { mem("auto_a11y", false).value = v; put("auto_a11y", v) }

    var showUsage: Boolean
        get() = mem("show_usage", true).value
        set(v) { mem("show_usage", true).value = v; put("show_usage", v) }

    var showMeta: Boolean
        get() = mem("show_meta", true).value
        set(v) { mem("show_meta", true).value = v; put("show_meta", v) }

    /**附带请求信息细分：回复底部那行小字里每一项都能单独关，默认全开（show_meta 关掉时整行细分不生效）*/
    var showSpeed: Boolean
        get() = mem("show_speed", true).value
        set(v) { mem("show_speed", true).value = v; put("show_speed", v) }

    var showLatency: Boolean
        get() = mem("show_latency", true).value
        set(v) { mem("show_latency", true).value = v; put("show_latency", v) }

    var showFirst: Boolean
        get() = mem("show_first", true).value
        set(v) { mem("show_first", true).value = v; put("show_first", v) }

    var showTime: Boolean
        get() = mem("show_time", true).value
        set(v) { mem("show_time", true).value = v; put("show_time", v) }

    var showProvider: Boolean
        get() = mem("show_provider", true).value
        set(v) { mem("show_provider", true).value = v; put("show_provider", v) }

    var showModel: Boolean
        get() = mem("show_model", true).value
        set(v) { mem("show_model", true).value = v; put("show_model", v) }

    var noStream: Boolean
        get() = mem("no_stream", false).value
        set(v) { mem("no_stream", false).value = v; put("no_stream", v) }

    /**
     * Master switch for send-failure retry. While it is off nothing below is applied and the agent
     * never re-issues a failed request; the settings page hides the dependent rows as well.
     */
    var retryOn: Boolean
        get() = mem("retry_on", false).value
        set(v) {
            mem("retry_on", false).value = v
            put("retry_on", v)
        }

    /**
     * Retry count for a failed send: how many re-issues are allowed on top of the first request,
     * range 1..10, default 5. Each retry rotates to the next API key, so a single-key profile
     * simply retries the same key.
     */
    var msgRetry: Int
        get() = mem("msg_retry", 5).value
        set(v) {
            val n = v.coerceIn(1, 10)
            mem("msg_retry", 5).value = n
            put("msg_retry", n)
        }

    /**
     * Seconds to wait between two attempts, range 1..15, default 3. A short gap on a rate limited
     * endpoint just hammers the same upstream again, so the default is deliberately gentle.
     */
    var retryGap: Int
        get() = mem("retry_gap", 3).value
        set(v) {
            val n = v.coerceIn(1, 15)
            mem("retry_gap", 3).value = n
            put("retry_gap", n)
        }

    /**
     * Master switch for API key rotation, disabled by default: a fresh profile keeps the classic
     * single key behaviour until the user turns rotation on. While on the agent walks the key list
     * and skips frozen keys; while off the classic round robin without freeze awareness is kept.
     */
    var keyRotate: Boolean
        get() = mem("key_rotate", KEY_ROTATE_DEFAULT).value
        set(v) {
            mem("key_rotate", KEY_ROTATE_DEFAULT).value = v
            put("key_rotate", v)
        }

    /** Freeze a key that just failed (auth / rate limit / server error) so rotation skips it */
    var keyFreeze: Boolean
        get() = mem("key_freeze", true).value
        set(v) {
            mem("key_freeze", true).value = v
            put("key_freeze", v)
        }

    /** How long a frozen key stays out of rotation, in minutes. 60 = one hour, the default. */
    var keyFreezeMin: Int
        get() = mem("key_freeze_min", 60).value
        set(v) {
            val n = if (v in KEY_FREEZE_CHOICES) v else 60
            mem("key_freeze_min", 60).value = n
            put("key_freeze_min", n)
        }

    /**
     * Unix millis until which [key] stays frozen; 0 = usable. The stored key name is a hash of the
     * secret so the plaintext never reaches the prefs file.
     */
    fun keyFrozenAt(key: String): Long =
        mem(freezeSlot(key), 0L).value.let { if (it <= System.currentTimeMillis()) 0L else it }

    /** Freeze one key for the configured window; returns the moment it becomes usable again */
    fun freezeKey(key: String): Long {
        if (key.isBlank()) return 0L
        val until = System.currentTimeMillis() + keyFreezeMin * 60_000L
        mem(freezeSlot(key), 0L).value = until
        put(freezeSlot(key), until)
        return until
    } //冻结一个 Key

    private fun freezeSlot(key: String): String =
        "frz_" + Integer.toHexString(key.trim().hashCode())

    /**
     * HTTP status codes worth retrying; [RETRY_NET] (0) means "no status code at all" (connect
     * failure / timeout / reset). Stored as a comma separated string because the prefs bridge only
     * carries primitive types. All codes ticked = retry on every failure.
     */
    var retryCodes: Set<Int>
        get() {
            val raw = mem("retry_codes", RETRY_ALL.joinToString(",")).value
            //空串 = 用户把所有码都取消了，此时不重试任何错误（不要回退到全选）
            return raw.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
        }
        set(v) {
            val s = v.sorted().joinToString(",")
            mem("retry_codes", RETRY_ALL.joinToString(",")).value = s
            put("retry_codes", s)
        }

    /**
     * User supplied retry codes that are not in [RETRY_ALL], stored as a comma separated string.
     * They behave like any preset code on the agent side, they only live in a separate list so the
     * settings page can render them as removable chips instead of the fixed preset row.
     */
    var retryCustom: Set<Int>
        get() {
            val raw = mem("retry_custom", "").value
            return sanitizeCodes(raw.split(',').mapNotNull { it.trim().toIntOrNull() }).toSet()
        }
        set(v) {
            val s = sanitizeCodes(v.toList()).sorted().joinToString(",")
            mem("retry_custom", "").value = s
            put("retry_custom", s)
        }

    /**
     * Effective retry set the agent reads: preset codes plus custom codes, minus anything the user
     * cleared. A code that shows up in both lists (the user typed 429 after ticking it) counts once.
     */
    val retryAll: Set<Int> get() = retryCodes + retryCustom

    /**
     * Adds one custom code after clamping it into [RETRY_CODE_MIN]..[RETRY_CODE_MAX]. Returns false
     * when the code is out of range or the list is already full, so the UI can show an inline error
     * instead of silently swallowing the input.
     */
    fun addRetryCustom(code: Int): Boolean {
        if (code !in RETRY_CODE_MIN..RETRY_CODE_MAX) return false
        val cur = retryCustom
        if (code in cur) return true
        if (cur.size >= RETRY_CUSTOM_MAX) return false
        retryCustom = cur + code
        return true
    } //添加自定义状态码

    /** Removes one custom code; returns false when it was not there to begin with */
    fun removeRetryCustom(code: Int): Boolean {
        val cur = retryCustom
        if (code !in cur) return false
        retryCustom = cur - code
        return true
    } //删除自定义状态码

    /** Keeps only in range codes, de-duplicated and capped at [RETRY_CUSTOM_MAX]; order preserved */
    private fun sanitizeCodes(list: List<Int>): List<Int> =
        list.asSequence()
            .filter { it in RETRY_CODE_MIN..RETRY_CODE_MAX }
            .distinct()
            .take(RETRY_CUSTOM_MAX)
            .toList()

    /** chat 引擎：true = 整轮对话交给 dsh 的 agent 循环（插件工具全部可用），false = 用自家循环 */
    var dshEngine: Boolean
        get() = mem("dsh_engine", false).value
        set(v) { mem("dsh_engine", false).value = v; put("dsh_engine", v) }

    var maskOut: Boolean
        get() = mem("mask_out", false).value
        set(v) {
            mem("mask_out", false).value = v
            put("mask_out", v)
            if (v && !noStream) noStream = true
        }

    var noShot: Boolean
        get() = mem("no_shot", false).value
        set(v) { mem("no_shot", false).value = v; put("no_shot", v) }

    var speakReplies: Boolean
        get() = mem("speak_replies", false).value
        set(v) { mem("speak_replies", false).value = v; put("speak_replies", v) }

    var asrEngine: String
        get() = mem("asr_engine", "").value
        set(v) { mem("asr_engine", "").value = v; put("asr_engine", v) }

    var asrDgKey: String
        get() = mem("asr_dg_key", "").value
        set(v) { mem("asr_dg_key", "").value = v; Vault.put("asr_dg_key", v.trim()) }

    var asrDgModel: String
        get() = mem("asr_dg_model", "nova-3").value
        set(v) { mem("asr_dg_model", "nova-3").value = v; put("asr_dg_model", v.trim()) }

    var asrDgUrl: String
        get() = mem("asr_dg_url", "https://api.deepgram.com").value
        set(v) { mem("asr_dg_url", "https://api.deepgram.com").value = v.trim().trimEnd('/'); put("asr_dg_url", v.trim().trimEnd('/')) }

    var asrSherpaDir: String
        get() = mem("asr_sherpa_dir", "").value
        set(v) { mem("asr_sherpa_dir", "").value = v.trim(); put("asr_sherpa_dir", v.trim()) }

    var asrSherpaSrc: String
        get() = mem("asr_sherpa_src", "").value
        set(v) { mem("asr_sherpa_src", "").value = v.trim(); put("asr_sherpa_src", v.trim()) }

    var asrMode: String
        get() = mem("asr_mode", "sys").value
        set(v) { mem("asr_mode", "sys").value = v; put("asr_mode", v) }

    var asrBase: String
        get() = mem("asr_base", "").value
        set(v) { mem("asr_base", "").value = v; put("asr_base", v.trim()) }

    var asrKey: String
        get() = mem("asr_key", "").value
        set(v) { mem("asr_key", "").value = v; Vault.put("asr_key", v.trim()) }

    var asrModel: String
        get() = mem("asr_model", "whisper-1").value
        set(v) { mem("asr_model", "whisper-1").value = v; put("asr_model", v.trim()) }

    var asrLang: String
        get() = mem("asr_lang", "zh-CN").value
        set(v) { mem("asr_lang", "zh-CN").value = v; put("asr_lang", v.trim()) }

    var asrVendor: String
        get() = mem("asr_vendor", "openai").value
        set(v) { mem("asr_vendor", "openai").value = v; put("asr_vendor", v) }

    var asrRate: Int
        get() = mem("asr_rate", 16000).value
        set(v) { mem("asr_rate", 16000).value = v; put("asr_rate", v) }

    var asrMaxSec: Int
        get() = mem("asr_max_sec", 60).value
        set(v) { mem("asr_max_sec", 60).value = v; put("asr_max_sec", v) }

    var asrOffline: Boolean
        get() = mem("asr_offline", false).value
        set(v) { mem("asr_offline", false).value = v; put("asr_offline", v) }

    var ttsMode: String
        get() = mem("tts_mode", "sys").value
        set(v) { mem("tts_mode", "sys").value = v; put("tts_mode", v) }

    var ttsBase: String
        get() = mem("tts_base", "").value
        set(v) { mem("tts_base", "").value = v; put("tts_base", v.trim()) }

    var ttsKey: String
        get() = mem("tts_key", "").value
        set(v) { mem("tts_key", "").value = v; Vault.put("tts_key", v.trim()) }

    var ttsModel: String
        get() = mem("tts_model", "tts-1").value
        set(v) { mem("tts_model", "tts-1").value = v; put("tts_model", v.trim()) }

    var ttsVoice: String
        get() = mem("tts_voice", "alloy").value
        set(v) { mem("tts_voice", "alloy").value = v; put("tts_voice", v.trim()) }

    var ctxTotal: Int
        get() = mem("ctx_total", 128000).value
        set(v) { mem("ctx_total", 128000).value = v; put("ctx_total", v) }

    var profCtxTotal: Int = 0

    var profThinkLevels: String = ""

    var profThinkLevelsJson: String = ""

    // Per profile rate limit mirrors. mem() keeps them in memory only (never put to prefs)
    // and, more importantly, makes them Compose state so a write repaints the settings switch.
    /** Master switch: on shows RPM / TPM, off disables throttling */
    var profRateOn: Boolean
        get() = mem("__prof_rate_on", false).value
        set(v) { mem("__prof_rate_on", false).value = v }

    /** Requests per minute, 0 = unlimited */
    var profRpm: Int
        get() = mem("__prof_rpm", 0).value
        set(v) { mem("__prof_rpm", 0).value = v }

    /** Tokens per minute, 0 = unlimited */
    var profTpm: Int
        get() = mem("__prof_tpm", 0).value
        set(v) { mem("__prof_tpm", 0).value = v }

    val ctxWin: Int
        get() = if (profCtxTotal > 0) profCtxTotal else ctxTotal

    var ctxPct: Int
        get() = mem("ctx_pct", 70).value
        set(v) {
            val n = v.coerceIn(10, 99)
            mem("ctx_pct", 70).value = n
            put("ctx_pct", n)
        }

    val ctxTokenBudget: Int
        get() = (ctxWin.toLong() * ctxPct / 100L).toInt()

    fun estTokens(s: String): Int {
        if (s.isEmpty()) return 0
        var cjk = 0
        var other = 0
        for (ch in s) {
            val c = ch.code
            if (c in 0x3000..0x303F || c in 0x3040..0x30FF || c in 0x3400..0x4DBF ||
                c in 0x4E00..0x9FFF || c in 0xAC00..0xD7AF || c in 0xF900..0xFAFF ||
                c in 0xFF00..0xFFEF
            ) cjk++ else other++
        }
        return cjk + (other * 2 + 6) / 7
    }

    var presetSeed: Int
        get() = mem("preset_seed", 0).value
        set(v) { mem("preset_seed", 0).value = v; put("preset_seed", v) }

    fun profileKey(id: String): String {
        if (id.isBlank()) return ""
        val k = "profkey_$id"
        val st = mem(k, "")
        if (st.value == "") st.value = Vault.get(k)
        return st.value
    }

    fun setProfileKey(id: String, v: String): Boolean {
        if (id.isBlank()) return false
        val k = "profkey_$id"
        mem(k, "").value = v
        return Vault.put(k, v)
    }

    fun keyList(id: String): List<String> =
        profileKey(id).split('\n', ',', ';', '\t')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun policy(tool: String): String = mem("policy_$tool", "ask").also {
        if (it.value == "ask") it.value = sp?.getString("policy_$tool", "ask") ?: "ask"
    }.value

    fun setPolicy(tool: String, policy: String) {
        mem("policy_$tool", "ask").value = policy
        put("policy_$tool", policy)
    }

    /**
     * 全局工具权限主控：allow / deny / ask。
     * 默认 ask（等价于「按单工具设置走」），只有 allow / deny 才真正覆盖单工具权限；
     * 用户在设置 → 扩展 → 工具权限 里点「一键永久同意 / 每次确认 / 一键永久拒绝」改的就是它。
     */
    var policyAll: String
        get() = mem("policy_all", "ask").also {
            if (it.value == "ask") it.value = sp?.getString("policy_all", "ask") ?: "ask"
        }.value
        set(v) {
            mem("policy_all", "ask").value = v
            put("policy_all", v)
        } //全局权限主控

    /**
     * 实际生效的策略：全局主控是 allow/deny 时直接覆盖单工具设置，
     * 是 ask 时回落到该工具自己的 policy。所有执行侧与 UI 一律读这个，别再直接读 policy()。
     */
    fun policyEff(tool: String): String {
        val g = policyAll
        return if (g == "allow" || g == "deny") g else policy(tool)
    } //生效策略

    /**
     * 工具执行超时（秒）：到点直接判失败并放弃等待，避免一个卡死的工具把整轮对话拖住。
     * 0 = 不限（老行为）。默认 180 秒：正常工具毫秒到几秒就回，超过三分钟基本就是卡死了。
     */
    var toolTimeoutSec: Int
        get() = mem("tool_timeout_sec", 180).value.coerceIn(0, 3600)
        set(v) {
            val n = v.coerceIn(0, 3600)
            mem("tool_timeout_sec", 180).value = n
            put("tool_timeout_sec", n)
        }

    // Auto backup of the file tools. Keep days = 0 means keep forever.
    var backupEditOn: Boolean
        get() = mem("backup_edit_on", true).value
        set(v) { mem("backup_edit_on", true).value = v; put("backup_edit_on", v) }

    var backupEditKeepDays: Int
        get() = mem("backup_edit_days", 0).value.coerceIn(0, 3650)
        set(v) { val n = v.coerceIn(0, 3650); mem("backup_edit_days", 0).value = n; put("backup_edit_days", n) }

    var backupDeleteOn: Boolean
        get() = mem("backup_delete_on", true).value
        set(v) { mem("backup_delete_on", true).value = v; put("backup_delete_on", v) }

    var backupDeleteKeepDays: Int
        get() = mem("backup_delete_days", 0).value.coerceIn(0, 3650)
        set(v) { val n = v.coerceIn(0, 3650); mem("backup_delete_days", 0).value = n; put("backup_delete_days", n) }

    // Global log switch and rolling retention (0 = never overwrite). Encryption is always on.
    var logOn: Boolean
        get() = mem("log_on", true).value
        set(v) { mem("log_on", true).value = v; put("log_on", v) }

    var logKeepDays: Int
        get() = mem("log_days", 0).value.coerceIn(0, 3650)
        set(v) { val n = v.coerceIn(0, 3650); mem("log_days", 0).value = n; put("log_days", n) }

    // When on, a timeout_sec supplied by the model wins and the value above is only the fallback.
    // With toolTimeoutSec == 0 (unlimited) the model always wins, this flag has no effect.
    var toolTimeoutFollowAi: Boolean
        get() = mem("tool_timeout_follow_ai", true).value
        set(v) { mem("tool_timeout_follow_ai", true).value = v; put("tool_timeout_follow_ai", v) } //工具执行超时

    val localReady: Boolean
        get() = llmLocal && llmModel.isNotBlank() && File(llmModel).isFile

    val ready: Boolean
        get() = localReady || (baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank())

    var draftKeepImg: Boolean
        get() = mem("draft_keep_img", false).value
        set(v) { mem("draft_keep_img", false).value = v; put("draft_keep_img", v) }

    var draftDays: Int
        get() = mem("draft_days", 7).value
        set(v) {
            val n = v.coerceIn(0, 365)
            mem("draft_days", 7).value = n
            put("draft_days", n)
        }

    /**
     * Keep the edit target in the draft: after tapping "edit and resend" and leaving the session,
     * coming back should still rewrite that same message instead of silently becoming a new send.
     * On by default, because losing the edit intent is a surprising data loss.
     */
    var draftKeepEdit: Boolean
        get() = mem("draft_keep_edit", true).value
        set(v) { mem("draft_keep_edit", true).value = v; put("draft_keep_edit", v) }

    /**
     * Keep an unanswered ask_user panel across a process death.
     *
     * On: the question is written to drafts/<sid>.ask.json and the sheet reopens on the next
     * visit, with the ticks the user already made. Off: the panel dies with the process, which
     * is the behaviour before this switch existed.
     */
    var askDraft: Boolean
        get() = mem("ask_draft", true).value
        set(v) { mem("ask_draft", true).value = v; put("ask_draft", v) }

    /**
     * How an answer is delivered once the turn that asked is gone.
     *
     * On: the answer is sent as a user message, so a fresh turn starts and the model still
     * receives it. Off: the answer is only filled into the input box for the user to send.
     * Had the turn survived, the answer always resumes that turn regardless of this switch.
     */
    var askResume: Boolean
        get() = mem("ask_resume", true).value
        set(v) { mem("ask_resume", true).value = v; put("ask_resume", v) }

    fun draft(sid: String): String =
        if (sid.isBlank()) "" else sp?.getString("draft_$sid", "") ?: ""

    fun setDraft(sid: String, text: String) {
        if (sid.isBlank()) return
        if (text.isBlank()) sp?.edit()?.remove("draft_$sid")?.apply()
        else sp?.edit()?.putString("draft_$sid", text)?.apply()
    }
}