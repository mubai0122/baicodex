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

import android.content.Context
import androidx.compose.runtime.MutableState
import b.ai.core.cfg.io.Prefs
import b.ai.core.cfg.io.Store
import b.ai.core.data.log.Logs
import b.ai.core.misc.state.MainState
import b.ai.core.model.chat.opt.PrivAccessChoices
import b.ai.core.model.chat.WorkMode
import b.ai.native.security.Vault
import b.ai.net.api.llm.text
import java.io.File

private const val TERM_FG_DEFAULT: Int = 0xFFD5DBE5.toInt()
private const val TERM_BG_DEFAULT: Int = 0xFF0E1116.toInt()

object Cfg {
    const val SYSTEM_PROMPT_FILE = "system_prompt.md"
    const val CTX_COUNT_MIN = 10
    const val CTX_COUNT_MAX = 150
    const val CTX_MODE_BOTH = 0
    const val CTX_MODE_USAGE = 1
    const val CTX_MODE_COUNT = 2
    const val CTX_STYLE_RING = 0
    const val CTX_STYLE_GAUGE = 1
    const val CTX_STYLE_COUNT = 1
    const val RETRY_NET = 0

    // The theme colour follows the wallpaper unless the user turns the tint switch off
    const val WALL_TINT_DEFAULT = true

    const val KEY_ROTATE_DEFAULT = false
    const val INPUT_LINES_DEFAULT = 2
    val KEY_FREEZE_CHOICES: List<Int> = listOf(10, 30, 60, 300, 600, 1440)
    val RETRY_ALL: List<Int> =
        listOf(
            0,
            400,
            401,
            402,
            403,
            404,
            405,
            407,
            408,
            409,
            410,
            413,
            415,
            418,
            421,
            422,
            423,
            425,
            426,
            428,
            429,
            451,
            500,
            501,
            502,
            503,
            504,
            505,
            506,
            507,
            508,
            510,
            511,
            520,
            521,
            522,
            523,
            524,
            525,
            527,
            529,
            530,
        )
    val RETRY_LEGACY: List<Int> =
        listOf(0, 400, 401, 403, 404, 408, 409, 413, 422, 429, 500, 502, 503, 504, 529)
    const val RETRY_CODE_MIN = 100
    const val RETRY_CODE_MAX = 599
    const val RETRY_CUSTOM_MAX = 32
    private var sp: Prefs? = null
    private val cache = java.util.concurrent.ConcurrentHashMap<String, MutableState<Any?>>()

    // Shipped default of each key, captured on the first read of the property
    private val defaults = java.util.concurrent.ConcurrentHashMap<String, Any?>()

    @Suppress("UNCHECKED_CAST")
    private fun <T> mem(key: String, def: T): MutableState<T> =
        run {
            if (def != null) defaults.putIfAbsent(key, def)
            cache.getOrPut(key) { MainState(def as Any?) } as MutableState<T>
        }

    /**
     * Drops one key so it falls back to its shipped default. The stored value disappears from
     * the preference store and the live state is set back, so screens reading the key follow
     * at once. Returns true when the key really carried a value.
     */
    fun resetKey(key: String): Boolean {
        val p = sp ?: return false
        val st = cache[key]
        if (!p.contains(key) && st == null) return false
        p.edit().remove(key).apply()
        val def = defaults[key]
        // Without a captured default the entry leaves the cache, the next read rebuilds it
        if (st != null && def != null) st.value = def else cache.remove(key)
        return true
    }

    private fun loadAll(p: Prefs) {
        var n = 0
        for ((k, v) in p.all()) {
            if (v !is Boolean && v !is Int && v !is Long && v !is Float && v !is String) continue
            if (cache.containsKey(k)) continue
            cache[k] = MainState(v as Any?)
            n++
        }
        Logs.i("Cfg", "auto load $n keys")
    }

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
            if (
                v is String &&
                    v.isNotEmpty() &&
                    (k.startsWith("profkey_") ||
                        (k.startsWith("search_cfg_") && k.endsWith("_key")))
            ) {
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
            p.edit()
                .remove("acc_token")
                .remove("acc_uid")
                .remove("acc_uname")
                .remove("acc_nick")
                .remove("acc_avatar")
                .remove("acc_onboarded")
                .apply()
        }
        mem("fb_token", "").value = Vault.get("fb_token", Vault.USER)
        mem("fb_email", "").value = p.getString("fb_email", "") ?: ""

        if (p.contains("perm_quick")) {
            p.edit().remove("perm_quick").apply()
            cache.remove("perm_quick")
        }
        mem("profile_models", emptyList<String>())
        mem("api_key", "").value = Vault.get("api_key")
        if (p.contains("summary_level")) {
            mem("summary_level", 2).value = p.getInt("summary_level", 1).coerceIn(0, 2)
        } else {
            if (!p.contains("summary_words")) {
                mem("summary_level", 2).value = 2
            } else {
                val old = p.getInt("summary_words", 300)
                mem("summary_level", 2).value =
                    when {
                        old <= 0 -> 2
                        old <= 150 -> 0
                        old <= 800 -> 1
                        else -> 2
                    }
            }
        }
        mem("tavily_key", "").value = Vault.get("tavily_key")

        runCatching {
            if (!p.contains("waifu_split") && p.contains("waifu_real")) {
                val on = p.getBoolean("waifu_real", false)
                val mode = if (on) 3 else 0
                mem("waifu_split", 3).value = mode
                put("waifu_split", mode)
            }
        }
        runCatching {
            // Existing profiles may still carry the old off value, force the three switches once
            MinimalDefaults.applyOnce(migMinimal) { k, v ->
                mem(k, v).value = v
                put(k, v)
            }
        }
        mem("ssh_host", "").value = Vault.get("host", Vault.SSH)
        mem("ssh_port", 22).value =
            Vault.get("port", Vault.SSH).toIntOrNull()?.takeIf { it in 1..65535 } ?: 22
        mem("ssh_user", "").value = Vault.get("user", Vault.SSH)
        mem("ssh_pass", "").value = Vault.get("pass", Vault.SSH)
        mem("gh_user", "").value = Vault.get("gh_user", Vault.SSH)
        mem("gh_token", "").value = Vault.get("gh_token", Vault.SSH)
        mem("plan_extra", "").value = p.getString("plan_extra", "").orEmpty()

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

            if (!p.contains("orch_form")) {
                val chain = mem("orch_chain_on", true).value
                val dag = mem("orch_dag_on", false).value
                val f =
                    when {
                        dag && !chain -> "dag"
                        chain -> "chain"
                        else -> "off"
                    }
                mem("orch_form", "chain").value = f
                put("orch_form", f)
            }
        }

        runCatching {
            if (!p.contains("retry_widened")) {
                val cur = retryCodes
                if (cur.isNotEmpty() && cur == RETRY_LEGACY.toSet()) {
                    retryCodes = RETRY_ALL.toSet()
                }
                put("retry_widened", true)
            }
        }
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
            mem("system_prompt", "").value =
                Store.read(SYSTEM_PROMPT_FILE) ?: p.getString("system_prompt", "")!!
        }
        mem("a2a_token", "").value = Vault.get("a2a_token")
        mem("tts_key", "").value = Vault.get("tts_key")
        mem("asr_key", "").value = Vault.get("asr_key")
        mem("asr_key", "").value = Vault.get("asr_key")
        mem("asr_dg_key", "").value = Vault.get("asr_dg_key")
        mem("slider_track_h", 12).value = p.getInt("slider_track_h", 12).coerceIn(8, 22)
        mem("ctx_mode", CTX_MODE_BOTH).value =
            p.getInt("ctx_mode", CTX_MODE_BOTH).coerceIn(CTX_MODE_BOTH, CTX_MODE_COUNT)
        mem("native_search_tool", "").value = p.getString("native_search_tool", "").orEmpty()
        mem("tool_timeout_sec", 180).value = p.getInt("tool_timeout_sec", 180).coerceIn(0, 3600)
        mem("backup_edit_days", 0).value = p.getInt("backup_edit_days", 0).coerceIn(0, 3650)
        mem("backup_delete_days", 0).value = p.getInt("backup_delete_days", 0).coerceIn(0, 3650)
        mem("log_days", 0).value = p.getInt("log_days", 0).coerceIn(0, 3650)
        mem("md_math", 1).value = p.getInt("md_math", 1).coerceIn(0, 2)

        runCatching {
            val now = System.currentTimeMillis()
            val dead =
                p.all()
                    .filter { (k, v) -> k.startsWith("frz_") && ((v as? Long) ?: 0L) <= now }
                    .keys
            if (dead.isNotEmpty()) {
                val e = p.edit()
                dead.forEach {
                    e.remove(it)
                    cache.remove(it)
                }
                e.apply()
            }
        }
    }

    private fun put(k: String, v: Any?) {
        val e = sp?.edit() ?: return
        when (v) {
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)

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
        set(v) {
            mem("models_rev", 0L).value = v
            putNow("models_rev", v)
        }

    var modelsFileAt: Long
        get() = mem("models_file_at", 0L).value
        set(v) {
            mem("models_file_at", 0L).value = v
            putNow("models_file_at", v)
        }

    var modelsSnap: String
        get() = mem("models_snap", "").value
        set(v) {
            mem("models_snap", "").value = v
            putNow("models_snap", v)
        }

    var skillsRev: Long
        get() = mem("skills_rev", 0L).value
        set(v) {
            mem("skills_rev", 0L).value = v
            putNow("skills_rev", v)
        }

    var skillsFileAt: Long
        get() = mem("skills_file_at", 0L).value
        set(v) {
            mem("skills_file_at", 0L).value = v
            putNow("skills_file_at", v)
        }

    var onboarded: Boolean
        get() = mem("onboarded", false).value
        set(v) {
            mem("onboarded", false).value = v
            put("onboarded", v)
        }

    var onboardStep: Int
        get() = mem("onboard_step", 0).value
        set(v) {
            mem("onboard_step", 0).value = v
            put("onboard_step", v)
        }

    var a11yDone: Boolean
        get() = mem("a11y_done", false).value
        set(v) {
            mem("a11y_done", false).value = v
            put("a11y_done", v)
        }

    var joinDismissed: Boolean
        get() = mem("join_dismissed", false).value
        set(v) {
            mem("join_dismissed", false).value = v
            put("join_dismissed", v)
        }

    var joinSeen: Int
        get() = mem("join_seen", 0).value
        set(v) {
            mem("join_seen", 0).value = v
            put("join_seen", v)
        }

    var annSeen: String
        get() = mem("ann_seen", "").value
        set(v) {
            mem("ann_seen", "").value = v
            put("ann_seen", v)
        }

    var sshHost: String
        get() = mem("ssh_host", "").value
        set(v) {
            mem("ssh_host", "").value = v
            Vault.put("host", v.trim(), Vault.SSH)
        }

    var sshPort: Int
        get() = mem("ssh_port", 22).value
        set(v) {
            val n = if (v in 1..65535) v else 22
            mem("ssh_port", 22).value = n
            Vault.put("port", n.toString(), Vault.SSH)
        }

    var sshUser: String
        get() = mem("ssh_user", "").value
        set(v) {
            mem("ssh_user", "").value = v
            Vault.put("user", v.trim(), Vault.SSH)
        }

    var sshPass: String
        get() = mem("ssh_pass", "").value
        set(v) {
            mem("ssh_pass", "").value = v
            Vault.put("pass", v, Vault.SSH)
        }

    var ghUser: String
        get() = mem("gh_user", "").value
        set(v) {
            mem("gh_user", "").value = v
            Vault.put("gh_user", v.trim(), Vault.SSH)
        }

    var ghToken: String
        get() = mem("gh_token", "").value
        set(v) {
            mem("gh_token", "").value = v
            Vault.put("gh_token", v.trim(), Vault.SSH)
        }

    var joinJoined: Boolean
        get() = mem("join_joined", false).value
        set(v) {
            mem("join_joined", false).value = v
            put("join_joined", v)
        }

    var usedSec: Int
        get() = mem("used_sec", 0).value
        set(v) {
            mem("used_sec", 0).value = v
            put("used_sec", v)
        }

    var starShown: Boolean
        get() = mem("star_shown", false).value
        set(v) {
            mem("star_shown", false).value = v
            put("star_shown", v)
        }

    var noRate: Boolean
        get() = mem("no_rate", false).value
        set(v) {
            mem("no_rate", false).value = v
            put("no_rate", v)
        }

    var fbToken: String
        get() = mem("fb_token", "").value
        set(v) {
            mem("fb_token", "").value = v
            Vault.put("fb_token", v, Vault.USER)
        }

    var fbEmail: String
        get() = mem("fb_email", "").value
        set(v) {
            mem("fb_email", "").value = v
            put("fb_email", v)
        }

    var plEmail: String
        get() = mem("pl_email", "").value
        set(v) {
            mem("pl_email", "").value = v
            put("pl_email", v)
        }

    var plgInstalled: String
        get() = mem("plg_installed", "").value
        set(v) {
            mem("plg_installed", "").value = v
            put("plg_installed", v)
        }

    var tosAgreed: Int
        get() = mem("tos_agreed", 0).value
        set(v) {
            mem("tos_agreed", 0).value = v
            put("tos_agreed", v)
        }

    var migClean: Boolean
        get() = mem("mig_clean", false).value
        set(v) {
            mem("mig_clean", false).value = v
            put("mig_clean", v)
        }

    var migMinimal: Boolean
        get() = mem(MinimalDefaults.KEY_MARKER, false).value
        set(v) {
            mem(MinimalDefaults.KEY_MARKER, false).value = v
            put(MinimalDefaults.KEY_MARKER, v)
        }

    var tosSent: Int
        get() = mem("tos_sent", 0).value
        set(v) {
            mem("tos_sent", 0).value = v
            put("tos_sent", v)
        }

    var lang: String
        get() = mem("lang", "").value
        set(v) {
            mem("lang", "").value = v
            put("lang", v)
        }

    var llmThreads: Int
        get() = mem("llm_threads", 0).value
        set(v) {
            mem("llm_threads", 0).value = v
            put("llm_threads", v)
        }

    var llmCtx: Int
        get() = mem("llm_ctx", 4096).value
        set(v) {
            mem("llm_ctx", 4096).value = v
            put("llm_ctx", v)
        }

    var llmGpu: Int
        get() = mem("llm_gpu", 0).value
        set(v) {
            mem("llm_gpu", 0).value = v
            put("llm_gpu", v)
        }

    var llmMaxTok: Int
        get() = mem("llm_max_tok", 512).value
        set(v) {
            mem("llm_max_tok", 512).value = v
            put("llm_max_tok", v)
        }

    var llmTemp: Float
        get() = mem("llm_temp", 0.8f).value
        set(v) {
            mem("llm_temp", 0.8f).value = v
            put("llm_temp", v)
        }

    var llmTopP: Float
        get() = mem("llm_top_p", 0.9f).value
        set(v) {
            mem("llm_top_p", 0.9f).value = v
            put("llm_top_p", v)
        }

    var llmRep: Float
        get() = mem("llm_rep", 1.1f).value
        set(v) {
            mem("llm_rep", 1.1f).value = v
            put("llm_rep", v)
        }

    var llmModel: String
        get() = mem("llm_model", "").value
        set(v) {
            mem("llm_model", "").value = v
            put("llm_model", v)
        }

    var llmLocal: Boolean
        get() = mem("llm_local", false).value
        set(v) {
            mem("llm_local", false).value = v
            put("llm_local", v)
        }

    var workMode: WorkMode
        get() = WorkMode.of(mem("work_mode", WorkMode.NORMAL.id).value)
        set(v) {
            mem("work_mode", WorkMode.NORMAL.id).value = v.id
            put("work_mode", v.id)
        }

    var agentMode: AgentMode
        get() = AgentMode.of(mem("agent_mode", AgentMode.STANDARD.id).value)
        set(v) {
            mem("agent_mode", AgentMode.STANDARD.id).value = v.id
            put("agent_mode", v.id)
        }

    var zeroWidth: Boolean
        get() = mem("zero_width", false).value
        set(v) {
            mem("zero_width", false).value = v
            put("zero_width", v)
        }

    var providerId: String
        get() = mem("provider_id", "deepseek").value
        set(v) {
            mem("provider_id", "deepseek").value = v
            put("provider_id", v)
        }

    var baseUrl: String
        get() = mem("base_url", "").value
        set(v) {
            mem("base_url", "").value = v
            put("base_url", v)
        }

    var httpConfirmed: Boolean
        get() = mem("http_confirmed", false).value
        set(v) {
            mem("http_confirmed", false).value = v
            put("http_confirmed", v)
        }

    var profileModels: List<String>
        get() = mem("profile_models", emptyList<String>()).value
        set(v) {
            mem("profile_models", emptyList<String>()).value = v
        }

    var petModelTip: Boolean
        get() = mem("pet_model_tip", false).value
        set(v) {
            mem("pet_model_tip", false).value = v
            put("pet_model_tip", v)
        }

    var apiKey: String
        get() = mem("api_key", "").value
        set(v) {
            mem("api_key", "").value = v
            Vault.put("api_key", v)
        }

    var model: String
        get() = mem("model", "").value
        set(v) {
            mem("model", "").value = v
            put("model", v)
        }

    var workflow: String
        get() = mem("workflow", "general").value
        set(v) {
            mem("workflow", "general").value = v
            put("workflow", v)
        }

    var ctxAuto: Boolean
        get() = mem("ctx_auto", true).value
        set(v) {
            mem("ctx_auto", true).value = v
            put("ctx_auto", v)
        }

    var ctxBg: Boolean
        get() = mem("ctx_bg", true).value
        set(v) {
            mem("ctx_bg", true).value = v
            put("ctx_bg", v)
        }

    var importSuffix: Boolean
        get() = mem("import_suffix", true).value
        set(v) {
            mem("import_suffix", true).value = v
            put("import_suffix", v)
        }

    var balNotify: Boolean
        get() = mem("bal_notify", true).value
        set(v) {
            mem("bal_notify", true).value = v
            put("bal_notify", v)
        }

    var balThreshold: Int
        get() = mem("bal_threshold", 2).value
        set(v) {
            mem("bal_threshold", 2).value = v
            put("bal_threshold", v)
        }

    var balProfileId: String
        get() = mem("bal_profile_id", "").value
        set(v) {
            mem("bal_profile_id", "").value = v
            put("bal_profile_id", v)
        }

    var ctxBudget: Int
        get() = mem("ctx_budget", 12000).value
        set(v) {
            mem("ctx_budget", 12000).value = v
            put("ctx_budget", v)
        }

    var ctxKeep: Int
        get() = mem("ctx_keep", 4).value
        set(v) {
            mem("ctx_keep", 4).value = v
            put("ctx_keep", v)
        }

    var ctxMsgCount: Int
        get() = mem("ctx_msg_count", 16).value.coerceIn(CTX_COUNT_MIN, CTX_COUNT_MAX)
        set(v) {
            val n = v.coerceIn(CTX_COUNT_MIN, CTX_COUNT_MAX)
            mem("ctx_msg_count", 16).value = n
            put("ctx_msg_count", n)
        }

    val ctxCountUnlimited: Boolean
        get() = ctxMsgCount >= CTX_COUNT_MAX

    var ctxMode: Int
        get() = mem("ctx_mode", CTX_MODE_BOTH).value
        set(v) {
            val n = v.coerceIn(CTX_MODE_BOTH, CTX_MODE_COUNT)
            mem("ctx_mode", CTX_MODE_BOTH).value = n
            put("ctx_mode", n)
        }

    var ctxStyle: Int
        get() = mem("ctx_style", CTX_STYLE_RING).value
        set(v) {
            val n = v.coerceIn(CTX_STYLE_RING, CTX_STYLE_COUNT)
            mem("ctx_style", CTX_STYLE_RING).value = n
            put("ctx_style", n)
        }
    // Rail anchor of every chat session, one line per session in the shape sid|side|y
    var planRailAnchors: String
        get() = mem("plan_rail_anchors", "").value
        set(v) {
            mem("plan_rail_anchors", "").value = v
            put("plan_rail_anchors", v)
        }
    // Chat sessions whose plan rail was hidden on purpose, newline separated ids
    var planHiddenSids: String
        get() = mem("plan_hidden_sids", "").value
        set(v) {
            mem("plan_hidden_sids", "").value = v
            put("plan_hidden_sids", v)
        }
    // Set once the hide toast has copied the reopen command into the clipboard, first time only
    var planRailCopyDone: Boolean
        get() = mem("plan_rail_copy_done", false).value
        set(v) {
            mem("plan_rail_copy_done", false).value = v
            put("plan_rail_copy_done", v)
        }
    var summaryPrompt: String
        get() = mem("summary_prompt", "").value
        set(v) {
            mem("summary_prompt", "").value = v
            put("summary_prompt", v)
        }

    var summaryLevel: Int
        get() = mem("summary_level", 2).value
        set(v) {
            val n = v.coerceIn(0, 2)
            mem("summary_level", 2).value = n
            put("summary_level", n)
        }

    val summaryWords: Int
        get() =
            when (summaryLevel.coerceIn(0, 2)) {
                0 -> 1500

                1 -> 12000

                else -> 0
            }

    var summaryProfileId: String
        get() = mem("summary_profile", "").value
        set(v) {
            mem("summary_profile", "").value = v
            put("summary_profile", v)
        }

    var titleProfileId: String
        get() = mem("title_profile", "").value
        set(v) {
            mem("title_profile", "").value = v
            put("title_profile", v)
        }

    var memProfileId: String
        get() = mem("mem_profile_id", "").value
        set(v) {
            mem("mem_profile_id", "").value = v
            put("mem_profile_id", v)
        }

    var prefProfileId: String
        get() = mem("pref_profile", "").value
        set(v) {
            mem("pref_profile", "").value = v
            put("pref_profile", v)
        }

    var prefJson: String
        get() = mem("pref_json", "").value
        set(v) {
            mem("pref_json", "").value = v
            put("pref_json", v)
        }

    var prefSummary: String
        get() = mem("pref_summary", "").value
        set(v) {
            mem("pref_summary", "").value = v
            put("pref_summary", v)
        }

    var prefDone: Boolean
        get() = mem("pref_done", false).value
        set(v) {
            mem("pref_done", false).value = v
            put("pref_done", v)
        }

    var prefNever: Boolean
        get() = mem("pref_never", false).value
        set(v) {
            mem("pref_never", false).value = v
            put("pref_never", v)
        }

    var prefInject: Boolean
        get() = mem("pref_inject", true).value
        set(v) {
            mem("pref_inject", true).value = v
            put("pref_inject", v)
        }

    var think: Boolean
        get() = mem("think", false).value
        set(v) {
            mem("think", false).value = v
            put("think", v)
        }

    var thinkEffort: String
        get() = mem("think_effort", "medium").value
        set(v) {
            mem("think_effort", "medium").value = v
            put("think_effort", v)
        }

    var thinkLevel: Int
        get() = mem("think_level", 0).value
        set(v) {
            // Six tiers are the widest ladder a model exposes, so the index ceiling is six
            val n = v.coerceIn(0, 6)
            mem("think_level", 0).value = n
            put("think_level", n)
        }

    // Persistent reason mode: the model runs its own budget instead of a fixed effort tier, so
    // every thinking field is omitted from the request body. Mutually exclusive with a fixed tier.
    var thinkPersistent: Boolean
        get() = mem("think_persistent", false).value
        set(v) {
            mem("think_persistent", false).value = v
            put("think_persistent", v)
        }
    var thinkRules: String
        get() = mem("think_rules", "").value
        set(v) {
            mem("think_rules", "").value = v
            put("think_rules", v)
        }

    // Single flag of the thinking library prompt: 0 while the build still has to ask, 1 once the
    // user picked update or later, whatever the answer was
    var thinkLibAck: Int
        get() = mem("think_lib_ack", 0).value
        set(v) {
            mem("think_lib_ack", 0).value = v
            put("think_lib_ack", v)
        }

    var promptOptOn: Boolean
        get() = mem("prompt_opt_on", true).value
        set(v) {
            mem("prompt_opt_on", true).value = v
            put("prompt_opt_on", v)
        }

    var promptOptProfileId: String
        get() = mem("prompt_opt_profile", "").value
        set(v) {
            mem("prompt_opt_profile", "").value = v
            put("prompt_opt_profile", v)
        }

    var promptOptKeep: Boolean
        get() = mem("prompt_opt_keep", true).value
        set(v) {
            mem("prompt_opt_keep", true).value = v
            put("prompt_opt_keep", v)
        }

    var promptOrder: Int
        get() = mem("prompt_order", 0).value
        set(v) {
            val n = v.coerceIn(0, 1)
            mem("prompt_order", 0).value = n
            put("prompt_order", n)
        }

    var planFirst: Boolean
        get() = mem("plan_first", true).value
        set(v) {
            mem("plan_first", true).value = v
            put("plan_first", v)
        }

    var planDag: Boolean
        get() = mem("plan_dag", false).value
        set(v) {
            mem("plan_dag", false).value = v
            put("plan_dag", v)
        }

    var orchForm: String
        get() =
            mem("orch_form", "chain").value.let {
                if (it == "chain" || it == "dag") it else "off"
            }
        set(v) {
            val f = if (v == "chain" || v == "dag") v else "off"
            mem("orch_form", "chain").value = f
            put("orch_form", f)
        }

    var orchMode: String
        get() = mem("orch_mode", "full").value.let { if (it == "classic") it else "full" }
        set(v) {
            val m = if (v == "classic") v else "full"
            mem("orch_mode", "full").value = m
            put("orch_mode", m)
        }

    val orchFull: Boolean
        get() = orchMode == "full"

    var orchFullChain: Boolean
        get() = mem("orch_full_chain", true).value
        set(v) {
            mem("orch_full_chain", true).value = v
            put("orch_full_chain", v)
        }

    var orchFullDag: Boolean
        get() = mem("orch_full_dag", true).value
        set(v) {
            mem("orch_full_dag", true).value = v
            put("orch_full_dag", v)
        }

    var orchPlanMode: Boolean
        get() = mem("orch_plan_mode", true).value
        set(v) {
            mem("orch_plan_mode", true).value = v
            put("orch_plan_mode", v)
        }

    var orchDualPlan: Boolean
        get() = mem("orch_dual_plan", true).value
        set(v) {
            mem("orch_dual_plan", true).value = v
            put("orch_dual_plan", v)
        }

    var orchBackupPlan: Boolean
        get() = mem("orch_backup_plan", true).value
        set(v) {
            mem("orch_backup_plan", true).value = v
            put("orch_backup_plan", v)
        }

    var orchAutoPriority: Boolean
        get() = mem("orch_auto_priority", true).value
        set(v) {
            mem("orch_auto_priority", true).value = v
            put("orch_auto_priority", v)
        }

    val orchChainOn: Boolean
        get() = if (orchFull) orchFullChain else orchForm == "chain"

    val orchDagOn: Boolean
        get() = if (orchFull) orchFullDag else orchForm == "dag"

    var planComplexOnly: Boolean
        get() = mem("plan_complex_only", true).value
        set(v) {
            mem("plan_complex_only", true).value = v
            put("plan_complex_only", v)
        }

    var chainShow: Boolean
        get() = mem("chain_show", true).value
        set(v) {
            mem("chain_show", true).value = v
            put("chain_show", v)
        }

    var chainRetry: Boolean
        get() = mem("chain_retry", true).value
        set(v) {
            mem("chain_retry", true).value = v
            put("chain_retry", v)
        }

    var chainMaxSteps: Int
        get() = mem("chain_max_steps", 0).value
        set(v) {
            val n = v.coerceIn(0, 50)
            mem("chain_max_steps", 0).value = n
            put("chain_max_steps", n)
        }

    var chainExtra: String
        get() = mem("chain_extra", "").value
        set(v) {
            mem("chain_extra", "").value = v
            put("chain_extra", v)
        }

    var dagShow: Boolean
        get() = mem("dag_show", true).value
        set(v) {
            mem("dag_show", true).value = v
            put("dag_show", v)
        }

    var dagRetry: Boolean
        get() = mem("dag_retry", true).value
        set(v) {
            mem("dag_retry", true).value = v
            put("dag_retry", v)
        }

    var dagMaxNodes: Int
        get() = mem("dag_max_nodes", 0).value
        set(v) {
            val n = v.coerceIn(0, 50)
            mem("dag_max_nodes", 0).value = n
            put("dag_max_nodes", n)
        }

    var dagParallel: Boolean
        get() = mem("dag_parallel", true).value
        set(v) {
            mem("dag_parallel", true).value = v
            put("dag_parallel", v)
        }

    var dagExtra: String
        get() = mem("dag_extra", "").value
        set(v) {
            mem("dag_extra", "").value = v
            put("dag_extra", v)
        }

    var planShow: Boolean
        get() = mem("plan_show", true).value
        set(v) {
            mem("plan_show", true).value = v
            put("plan_show", v)
        }

    var planRetry: Boolean
        get() = mem("plan_retry", true).value
        set(v) {
            mem("plan_retry", true).value = v
            put("plan_retry", v)
        }

    var planMaxSteps: Int
        get() = mem("plan_max_steps", 0).value
        set(v) {
            mem("plan_max_steps", v.coerceIn(0, 50)).value = v.coerceIn(0, 50)
            put("plan_max_steps", v.coerceIn(0, 50))
        }

    var planExtra: String
        get() = mem("plan_extra", "").value
        set(v) {
            mem("plan_extra", "").value = v
            put("plan_extra", v)
        }

    var replyStyle: String
        get() = mem("reply_style", "").value
        set(v) {
            mem("reply_style", "").value = v
            put("reply_style", v)
        }

    var promptOptStyle: String
        get() = mem("prompt_opt_style", "").value
        set(v) {
            mem("prompt_opt_style", "").value = v
            put("prompt_opt_style", v)
        }

    var promptOptLang: String
        get() = mem("prompt_opt_lang", "auto").value
        set(v) {
            mem("prompt_opt_lang", "auto").value = v
            put("prompt_opt_lang", v)
        }

    var promptOptNoAsk: Boolean
        get() = mem("prompt_opt_noask", true).value
        set(v) {
            mem("prompt_opt_noask", true).value = v
            put("prompt_opt_noask", v)
        }

    var promptOptExtraOn: Boolean
        get() = mem("prompt_opt_extra_on", false).value
        set(v) {
            mem("prompt_opt_extra_on", false).value = v
            put("prompt_opt_extra_on", v)
        }

    var promptOptPrefOn: Boolean
        get() = mem("prompt_opt_pref_on", false).value
        set(v) {
            mem("prompt_opt_pref_on", false).value = v
            put("prompt_opt_pref_on", v)
        }

    var promptOptLevel: String
        get() = mem("prompt_opt_level", "auto").value
        set(v) {
            mem("prompt_opt_level", "auto").value = v
            put("prompt_opt_level", v)
        }

    var promptOptTone: String
        get() = mem("prompt_opt_tone", "auto").value
        set(v) {
            mem("prompt_opt_tone", "auto").value = v
            put("prompt_opt_tone", v)
        }

    var topP: Float
        get() = mem("top_p", -1f).value
        set(v) {
            mem("top_p", -1f).value = v
            put("top_p", v)
        }

    var topK: Int
        get() = mem("top_k", 0).value
        set(v) {
            mem("top_k", 0).value = v
            put("top_k", v)
        }

    var presencePenalty: Float
        get() = mem("presence_penalty", -9f).value
        set(v) {
            mem("presence_penalty", -9f).value = v
            put("presence_penalty", v)
        }

    var frequencyPenalty: Float
        get() = mem("frequency_penalty", -9f).value
        set(v) {
            mem("frequency_penalty", -9f).value = v
            put("frequency_penalty", v)
        }

    var repeatPenalty: Float
        get() = mem("repeat_penalty", 0f).value
        set(v) {
            mem("repeat_penalty", 0f).value = v
            put("repeat_penalty", v)
        }

    var toolBudgetTokens: Int
        get() = mem("tool_budget_tokens", 0).value
        set(v) {
            mem("tool_budget_tokens", 0).value = v
            put("tool_budget_tokens", v)
        }

    var temperature: Float
        get() = mem("temperature", -1f).value
        set(v) {
            mem("temperature", -1f).value = v
            put("temperature", v)
        }

    var modelVision: Boolean
        get() = mem("model_vision", true).value
        set(v) {
            mem("model_vision", true).value = v
            put("model_vision", v)
        }

    var modelToolCall: Boolean
        get() = mem("model_tool_call", true).value
        set(v) {
            mem("model_tool_call", true).value = v
            put("model_tool_call", v)
        }

    var modelReasoning: Boolean
        get() = mem("model_reasoning", true).value
        set(v) {
            mem("model_reasoning", true).value = v
            put("model_reasoning", v)
        }

    var modelNativeSearch: Boolean
        get() = mem("model_native_search", false).value
        set(v) {
            mem("model_native_search", false).value = v
            put("model_native_search", v)
        }

    var nativeSearchOn: Boolean
        get() = mem("native_search_on", false).value
        set(v) {
            mem("native_search_on", false).value = v
            put("native_search_on", v)
        }

    var modelCreative: Boolean
        get() = mem("model_creative", false).value
        set(v) {
            mem("model_creative", false).value = v
            put("model_creative", v)
        }

    var modelRepeat: Boolean
        get() = mem("model_repeat", false).value
        set(v) {
            mem("model_repeat", false).value = v
            put("model_repeat", v)
        }

    var modelProtocol: String
        get() = mem("model_protocol", "chat").value
        set(v) {
            mem("model_protocol", "chat").value = v
            put("model_protocol", v)
        }

    var tavilyKey: String
        get() = mem("tavily_key", "").value
        set(v) {
            mem("tavily_key", "").value = v
            Vault.put("tavily_key", v.trim())
        }

    var searchProvider: String
        get() = mem("search_provider", "").value
        set(v) {
            mem("search_provider", "").value = v
            put("search_provider", v)
        }

    var searchProviders: String
        get() = mem("search_providers", "").value
        set(v) {
            mem("search_providers", "").value = v
            put("search_providers", v)
        }

    var searchDefault: String
        get() = mem("search_default", "").value
        set(v) {
            mem("search_default", "").value = v
            put("search_default", v)
        }

    fun mmCfg(region: String, field: String): String {
        if (region.isBlank() || field.isBlank()) return ""
        val k = "mm_${region}_$field"
        val st = mem(k, if (field == "proto") "auto" else "")
        if (st.value == "")
            st.value = if (field == "key") Vault.get(k) else (sp?.getString(k, "") ?: "")
        return st.value
    }

    fun setMmCfg(region: String, field: String, v: String) {
        if (region.isBlank() || field.isBlank()) return
        val k = "mm_${region}_$field"
        mem(k, if (field == "proto") "auto" else "").value = v
        if (field == "key") Vault.put(k, v.trim()) else put(k, v)
    }

    var aiSumRef: String
        get() = mem("ai_sum_ref", "").value
        set(v) {
            mem("ai_sum_ref", "").value = v
            put("ai_sum_ref", v)
        }

    var personaId: String
        get() = mem("persona_id", "").value
        set(v) {
            mem("persona_id", "").value = v
            put("persona_id", v)
        }

    var personaSeed: Int
        get() = mem("persona_seed", 0).value
        set(v) {
            mem("persona_seed", 0).value = v
            put("persona_seed", v)
        }

    var avatarOn: Boolean
        get() = mem("avatar_on", true).value
        set(v) {
            mem("avatar_on", true).value = v
            put("avatar_on", v)
        }

    var noAvatar: Boolean
        get() = mem("no_avatar", false).value
        set(v) {
            mem("no_avatar", false).value = v
            put("no_avatar", v)
        }

    val showAvatar: Boolean
        get() = avatarOn && !noAvatar

    var avatarUser: String
        get() = mem("avatar_user", "").value
        set(v) {
            mem("avatar_user", "").value = v
            put("avatar_user", v)
        }

    var avatarAiMode: String
        get() = mem("avatar_ai_mode", "persona").value
        set(v) {
            mem("avatar_ai_mode", "persona").value = v
            put("avatar_ai_mode", v)
        }

    var bubbleCapsule: Boolean
        get() = mem("bubble_capsule", false).value
        set(v) {
            mem("bubble_capsule", false).value = v
            put("bubble_capsule", v)
        }

    var toolCapsule: Boolean
        get() = mem("tool_capsule", true).value
        set(v) {
            mem("tool_capsule", true).value = v
            put("tool_capsule", v)
        }

    var bubblePadH: Int
        get() = mem("bubble_pad_h", 12).value
        set(v) {
            mem("bubble_pad_h", 12).value = v
            put("bubble_pad_h", v)
        }

    var bubblePadV: Int
        get() = mem("bubble_pad_v", 12).value
        set(v) {
            mem("bubble_pad_v", 12).value = v
            put("bubble_pad_v", v)
        }

    var bubbleRadius: Int
        get() = mem("bubble_radius", 14).value
        set(v) {
            mem("bubble_radius", 14).value = v
            put("bubble_radius", v)
        }

    var avatarSize: Int
        get() = mem("avatar_size", 28).value
        set(v) {
            mem("avatar_size", 28).value = v
            put("avatar_size", v)
        }

    var inputMaxH: Int
        get() = mem("input_max_h", 380).value
        set(v) {
            mem("input_max_h", 380).value = v
            put("input_max_h", v)
        }

    var inputLines: Int
        get() = mem("input_lines", INPUT_LINES_DEFAULT).value
        set(v) {
            mem("input_lines", INPUT_LINES_DEFAULT).value = v
            put("input_lines", v)
        }

    var chatCardStyle: Int
        get() = mem("chat_card_style", 2).value
        set(v) {
            mem("chat_card_style", 2).value = v
            put("chat_card_style", v)
        }

    var avatarAi: String
        get() = mem("avatar_ai", "").value
        set(v) {
            mem("avatar_ai", "").value = v
            put("avatar_ai", v)
        }

    var waifuMode: Boolean
        get() = mem("waifu_mode", false).value
        set(v) {
            mem("waifu_mode", false).value = v
            put("waifu_mode", v)
        }

    var thinkFull: Boolean
        get() = mem("think_full", SeDefaults.ThinkFull).value
        set(v) {
            mem("think_full", SeDefaults.ThinkFull).value = v
            put("think_full", v)
        }

    /** The thinking lattice lights a halo around its bright tiles by default */
    var latticeGlow: Boolean
        get() = mem("lattice_glow", true).value
        set(v) {
            mem("lattice_glow", true).value = v
            put("lattice_glow", v)
        }

    var searchCite: Boolean
        get() = mem("search_cite", true).value
        set(v) {
            mem("search_cite", true).value = v
            put("search_cite", v)
        }

    var toolFold: Int
        get() = mem("tool_fold", 2).value
        set(v) {
            val n = v.coerceIn(0, 9)
            mem("tool_fold", 2).value = n
            put("tool_fold", n)
        }

    var exitConfirm: Boolean
        get() = mem("exit_confirm", false).value
        set(v) {
            mem("exit_confirm", false).value = v
            put("exit_confirm", v)
        }

    var waifuBounce: Boolean
        get() = mem("waifu_bounce", true).value
        set(v) {
            mem("waifu_bounce", true).value = v
            put("waifu_bounce", v)
        }

    var waifuReal: Boolean
        get() = mem("waifu_real", false).value
        set(v) {
            mem("waifu_real", false).value = v
            put("waifu_real", v)
        }

    var waifuSplit: Int
        get() = mem("waifu_split", 3).value
        set(v) {
            val n = v.coerceIn(0, 3)
            mem("waifu_split", 3).value = n
            put("waifu_split", n)
        }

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
        set(v) {
            mem("waifu_typing", true).value = v
            put("waifu_typing", v)
        }

    var suggestOn: Boolean
        get() = mem("suggest_on", true).value
        set(v) {
            mem("suggest_on", true).value = v
            put("suggest_on", v)
        }

    var suggestSend: Boolean
        get() = mem("suggest_send", true).value
        set(v) {
            mem("suggest_send", true).value = v
            put("suggest_send", v)
        }

    var bgKeepOn: Boolean
        get() = mem("bg_keep_on", false).value
        set(v) {
            mem("bg_keep_on", false).value = v
            put("bg_keep_on", v)
        }

    var bgHideRecents: Boolean
        get() = mem("bg_hide_recents", true).value
        set(v) {
            mem("bg_hide_recents", true).value = v
            put("bg_hide_recents", v)
        }

    var systemPrompt: String
        get() = mem("system_prompt", "").value
        set(v) {
            mem("system_prompt", "").value = v
            put("system_prompt", v)

            Store.write(SYSTEM_PROMPT_FILE, v)
        }

    private fun searchCfgKey(provider: String, field: String): String =
        if (provider == "tavily" && field == "key") "tavily_key"
        else "search_cfg_${provider}_$field"

    private fun searchCfgSecret(field: String): Boolean = field == "key" || field.endsWith("_key")

    fun searchCfg(provider: String, field: String): String {
        if (provider.isBlank() || field.isBlank()) return ""
        val k = searchCfgKey(provider, field)
        val st = mem(k, "")
        if (st.value == "")
            st.value = if (searchCfgSecret(field)) Vault.get(k) else sp?.getString(k, "") ?: ""
        return st.value
    }

    fun setSearchCfg(provider: String, field: String, v: String) {
        if (provider.isBlank() || field.isBlank()) return
        val k = searchCfgKey(provider, field)
        mem(k, "").value = v
        if (searchCfgSecret(field)) Vault.put(k, v.trim()) else put(k, v)
    }

    var nativeSearchTool: String
        get() = mem("native_search_tool", "").value
        set(v) {
            mem("native_search_tool", "").value = v
            put("native_search_tool", v)
        }

    var extraParams: String
        get() = mem("extra_params", "").value
        set(v) {
            mem("extra_params", "").value = v
            put("extra_params", v)
        }

    var workspace: String
        get() = mem("workspace", "").value
        set(v) {
            mem("workspace", "").value = v
            put("workspace", v)
        }

    var defaultWorkspace: String
        get() = mem("default_workspace", "").value
        set(v) {
            mem("default_workspace", "").value = v
            put("default_workspace", v)
        }

    var darkTheme: Int
        get() = mem("dark_theme", 0).value
        set(v) {
            mem("dark_theme", 0).value = v
            put("dark_theme", v)
        }

    var fontScale: Float
        get() = mem("font_scale", 1f).value
        set(v) {
            mem("font_scale", 1f).value = v
            put("font_scale", v)
        }

    var floatInput: Boolean
        get() = mem("float_input", false).value
        set(v) {
            mem("float_input", false).value = v
            put("float_input", v)
        }

    var uiMinimalBar: Boolean
        get() = mem(MinimalDefaults.KEY_BAR, MinimalDefaults.BAR).value
        set(v) {
            mem(MinimalDefaults.KEY_BAR, MinimalDefaults.BAR).value = v
            put(MinimalDefaults.KEY_BAR, v)
        }

    var uiMinimalInput: Boolean
        get() = mem(MinimalDefaults.KEY_INPUT, MinimalDefaults.INPUT).value
        set(v) {
            mem(MinimalDefaults.KEY_INPUT, MinimalDefaults.INPUT).value = v
            put(MinimalDefaults.KEY_INPUT, v)
        }

    var uiMinimalHome: Boolean
        get() = mem(MinimalDefaults.KEY_HOME, MinimalDefaults.HOME).value
        set(v) {
            mem(MinimalDefaults.KEY_HOME, MinimalDefaults.HOME).value = v
            put(MinimalDefaults.KEY_HOME, v)
        }

    var updSrc: String
        get() = mem("upd_src", "github").value
        set(v) {
            mem("upd_src", "github").value = v
            put("upd_src", v)
        }

    var fileChip: Boolean
        get() = mem("file_chip", false).value
        set(v) {
            mem("file_chip", false).value = v
            put("file_chip", v)
        }

    var enterSend: Boolean
        get() = mem("enter_send", true).value
        set(v) {
            mem("enter_send", true).value = v
            put("enter_send", v)
        }

    var voiceInput: Boolean
        get() = mem("voice_input", false).value
        set(v) {
            mem("voice_input", false).value = v
            put("voice_input", v)
        }

    var fullInputOn: Boolean
        get() = mem("full_input_on", true).value
        set(v) {
            mem("full_input_on", true).value = v
            put("full_input_on", v)
        }

    var fullInputNew: Boolean
        get() = mem("full_input_new", true).value
        set(v) {
            mem("full_input_new", true).value = v
            put("full_input_new", v)
        }

    var fullInputTh: Int
        get() = mem("full_input_th", 15).value
        set(v) {
            mem("full_input_th", 15).value = v
            put("full_input_th", v)
        }

    var pasteToFile: Boolean
        get() = mem("paste_to_file", true).value
        set(v) {
            mem("paste_to_file", true).value = v
            put("paste_to_file", v)
        }

    var pasteLimit: Int
        get() = mem("paste_limit", 3000).value
        set(v) {
            mem("paste_limit", 3000).value = v
            put("paste_limit", v)
        }

    var attachCopyMax: Int
        get() = mem("attach_copy_max", 16).value
        set(v) {
            mem("attach_copy_max", 16).value = v
            put("attach_copy_max", v)
        }

    var glassCard: Boolean
        get() = mem("glass_card", false).value
        set(v) {
            mem("glass_card", false).value = v
            put("glass_card", v)
        }

    var cardAlpha: Int
        get() = mem("card_alpha", 100).value
        set(v) {
            mem("card_alpha", 100).value = v
            put("card_alpha", v)
        }

    var cardCorner: Int
        get() = mem("card_corner", 16).value
        set(v) {
            mem("card_corner", 16).value = v.coerceIn(0, 32)
            put("card_corner", v.coerceIn(0, 32))
        }

    var a11yQuiet: String
        get() =
            mem("a11y_quiet", "off").value.let {
                if (it == "guard" || it == "isolate") it else "off"
            }
        set(v) {
            val m = if (v == "guard" || v == "isolate") v else "off"
            mem("a11y_quiet", "off").value = m
            put("a11y_quiet", m)
        }

    val a11yQuietOn: Boolean
        get() = a11yQuiet != "off"

    val a11yQuietIso: Boolean
        get() = a11yQuiet == "isolate"

    var scrollBtnStyle: Int
        get() = mem("scroll_btn_style", 0).value
        set(v) {
            mem("scroll_btn_style", 0).value = v.coerceIn(0, 2)
            put("scroll_btn_style", v.coerceIn(0, 2))
        }

    var scrollJumpOn: Boolean
        get() = mem("scroll_jump_on", true).value
        set(v) {
            mem("scroll_jump_on", true).value = v
            put("scroll_jump_on", v)
        }

    var scrollJumpCount: Int
        get() = mem("scroll_jump_count", 7).value.coerceIn(3, 20)
        set(v) {
            val n = v.coerceIn(3, 20)
            mem("scroll_jump_count", 7).value = n
            put("scroll_jump_count", n)
        }

    var scrollJumpText: Int
        get() = mem("scroll_jump_text", 2).value.coerceIn(0, 2)
        set(v) {
            mem("scroll_jump_text", 2).value = v.coerceIn(0, 2)
            put("scroll_jump_text", v.coerceIn(0, 2))
        }

    var scrollJumpClip: Boolean
        get() = mem("scroll_jump_clip", true).value
        set(v) {
            mem("scroll_jump_clip", true).value = v
            put("scroll_jump_clip", v)
        }

    var scrollJumpChars: Int
        get() = mem("scroll_jump_chars", 40).value.coerceIn(10, 120)
        set(v) {
            val n = v.coerceIn(10, 120)
            mem("scroll_jump_chars", 40).value = n
            put("scroll_jump_chars", n)
        }

    var ctxResendLive: Boolean
        get() = mem("ctx_resend_live", false).value
        set(v) {
            mem("ctx_resend_live", false).value = v
            put("ctx_resend_live", v)
        }

    var termFont: Int
        get() = mem("term_font", 10).value
        set(v) {
            mem("term_font", 10).value = v.coerceIn(9, 14)
            put("term_font", v.coerceIn(9, 14))
        }

    var termFontFile: String
        get() = mem("term_font_file", "").value
        set(v) {
            mem("term_font_file", "").value = v
            put("term_font_file", v)
        }

    var termFg: Int
        get() = mem("term_fg", TERM_FG_DEFAULT).value
        set(v) {
            mem("term_fg", TERM_FG_DEFAULT).value = v
            put("term_fg", v)
        }

    var termBg: Int
        get() = mem("term_bg", TERM_BG_DEFAULT).value
        set(v) {
            mem("term_bg", TERM_BG_DEFAULT).value = v
            put("term_bg", v)
        }

    var uiFontFile: String
        get() = mem("ui_font_file", "").value
        set(v) {
            mem("ui_font_file", "").value = v
            put("ui_font_file", v)
        }

    var userFontFile: String
        get() = mem("user_font_file", "").value
        set(v) {
            mem("user_font_file", "").value = v
            put("user_font_file", v)
        }

    var aiFontFile: String
        get() = mem("ai_font_file", "").value
        set(v) {
            mem("ai_font_file", "").value = v
            put("ai_font_file", v)
        }

    var globalIndent: Int
        get() = mem("global_indent", 0).value
        set(v) {
            mem("global_indent", 0).value = v.coerceIn(0, 32)
            put("global_indent", v.coerceIn(0, 32))
        }

    var dialogCorner: Int
        get() = mem("dialog_corner", 28).value
        set(v) {
            mem("dialog_corner", 28).value = v.coerceIn(0, 32)
            put("dialog_corner", v.coerceIn(0, 32))
        }

    var sliderAccent: Boolean
        get() = mem("slider_accent", false).value
        set(v) {
            mem("slider_accent", false).value = v
            put("slider_accent", v)
        }

    var sliderTrack: Int
        get() = mem("slider_track", 18).value
        set(v) {
            mem("slider_track", 18).value = v.coerceIn(5, 60)
            put("slider_track", v.coerceIn(5, 60))
        }

    var sliderTrackH: Int
        get() = mem("slider_track_h", 12).value.coerceIn(8, 22)
        set(v) {
            val n = v.coerceIn(8, 22)
            mem("slider_track_h", 12).value = n
            put("slider_track_h", n)
        }

    var mdFont: Int
        get() = mem("md_font", 13).value
        set(v) {
            mem("md_font", 13).value = v.coerceIn(11, 18)
            put("md_font", v.coerceIn(11, 18))
        }

    var mdLine: Int
        get() = mem("md_line", 155).value
        set(v) {
            mem("md_line", 155).value = v.coerceIn(100, 220)
            put("md_line", v.coerceIn(100, 220))
        }

    var mdGap: Int
        get() = mem("md_gap", 8).value
        set(v) {
            mem("md_gap", 8).value = v.coerceIn(0, 24)
            put("md_gap", v.coerceIn(0, 24))
        }

    var mdIndent: Int
        get() = mem("md_indent", 12).value
        set(v) {
            mem("md_indent", 12).value = v.coerceIn(0, 32)
            put("md_indent", v.coerceIn(0, 32))
        }

    var mdPad: Int
        get() = mem("md_pad", 0).value
        set(v) {
            mem("md_pad", 0).value = v.coerceIn(0, 24)
            put("md_pad", v.coerceIn(0, 24))
        }

    var mdCode: Int
        get() = mem("md_code", 12).value
        set(v) {
            mem("md_code", 12).value = v.coerceIn(9, 16)
            put("md_code", v.coerceIn(9, 16))
        }

    var mdWeight: Int
        get() = mem("md_weight", 0).value
        set(v) {
            mem("md_weight", 0).value = v.coerceIn(0, 3)
            put("md_weight", v.coerceIn(0, 3))
        }

    var mdInk: Int
        get() = mem("md_ink", 0).value
        set(v) {
            mem("md_ink", 0).value = v.coerceIn(0, 9)
            put("md_ink", v.coerceIn(0, 9))
        }

    var mdInkCustom: String
        get() = mem("md_ink_custom", "#1A1C1E").value
        set(v) {
            mem("md_ink_custom", "#1A1C1E").value = v.trim()
            put("md_ink_custom", v.trim())
        }

    var mdMath: Int
        get() = mem("md_math", 1).value
        set(v) {
            mem("md_math", 1).value = v.coerceIn(0, 2)
            put("md_math", v.coerceIn(0, 2))
        }

    var mdChartScroll: Boolean
        get() = mem("md_chart_scroll", false).value
        set(v) {
            mem("md_chart_scroll", false).value = v
            put("md_chart_scroll", v)
        }

    var mdChartCols: Int
        get() = mem("md_chart_cols", 0).value
        set(v) {
            mem("md_chart_cols", 0).value = v.coerceIn(0, 100)
            put("md_chart_cols", v.coerceIn(0, 100))
        }

    var mdChartTint: Boolean
        get() = mem("md_chart_tint", false).value
        set(v) {
            mem("md_chart_tint", false).value = v
            put("md_chart_tint", v)
        }

    var mmFont: Int
        get() = mem("mm_font", 12).value
        set(v) {
            mem("mm_font", 12).value = v.coerceIn(9, 18)
            put("mm_font", v.coerceIn(9, 18))
        }

    var mmGapX: Int
        get() = mem("mm_gapx", 14).value
        set(v) {
            mem("mm_gapx", 14).value = v.coerceIn(4, 40)
            put("mm_gapx", v.coerceIn(4, 40))
        }

    var mmGapY: Int
        get() = mem("mm_gapy", 34).value
        set(v) {
            mem("mm_gapy", 34).value = v.coerceIn(16, 80)
            put("mm_gapy", v.coerceIn(16, 80))
        }

    var mmPad: Int
        get() = mem("mm_pad", 8).value
        set(v) {
            mem("mm_pad", 8).value = v.coerceIn(4, 20)
            put("mm_pad", v.coerceIn(4, 20))
        }

    var mmRadius: Int
        get() = mem("mm_radius", 10).value
        set(v) {
            mem("mm_radius", 10).value = v.coerceIn(0, 24)
            put("mm_radius", v.coerceIn(0, 24))
        }

    var mmLink: Int
        get() = mem("mm_link", 2).value
        set(v) {
            mem("mm_link", 2).value = v.coerceIn(0, 2)
            put("mm_link", v.coerceIn(0, 2))
        }

    var mmLayout: Int
        get() = mem("mm_layout", 0).value
        set(v) {
            mem("mm_layout", 0).value = v.coerceIn(0, 1)
            put("mm_layout", v.coerceIn(0, 1))
        }

    var mmMaxH: Int
        get() = mem("mm_maxh", 360).value
        set(v) {
            mem("mm_maxh", 360).value = v.coerceIn(180, 900)
            put("mm_maxh", v.coerceIn(180, 900))
        }

    var islandOn: Boolean
        get() = mem("island_on", true).value
        set(v) {
            mem("island_on", true).value = v
            put("island_on", v)
        }

    var islandDone: Boolean
        get() = mem("island_done", true).value
        set(v) {
            mem("island_done", true).value = v
            put("island_done", v)
        }

    var islandDoneSec: Int
        get() = mem("island_done_sec", 20).value
        set(v) {
            mem("island_done_sec", 20).value = v
            put("island_done_sec", v)
        }

    var doneNotify: Boolean
        get() = mem("done_notify", true).value
        set(v) {
            mem("done_notify", true).value = v
            put("done_notify", v)
        }

    var bkSecrets: Boolean
        get() = mem("bk_secrets", true).value
        set(v) {
            mem("bk_secrets", true).value = v
            put("bk_secrets", v)
        }

    var tactileBtn: Boolean
        get() = mem("tactile_btn", false).value
        set(v) {
            mem("tactile_btn", false).value = v
            put("tactile_btn", v)
        }

    var hapticSwitch: Boolean
        get() = mem("haptic_switch", true).value
        set(v) {
            mem("haptic_switch", true).value = v
            put("haptic_switch", v)
        }

    var glassBar: Boolean
        get() = mem("glass_bar", false).value
        set(v) {
            mem("glass_bar", false).value = v
            put("glass_bar", v)
        }

    var glassBlur: Int
        get() = mem("glass_blur", 4).value
        set(v) {
            mem("glass_blur", 4).value = v
            put("glass_blur", v)
        }

    var glassLens: Int
        get() = mem("glass_lens", 8).value
        set(v) {
            mem("glass_lens", 8).value = v
            put("glass_lens", v)
        }

    var glassHi: Int
        get() = mem("glass_hi", 50).value
        set(v) {
            mem("glass_hi", 50).value = v
            put("glass_hi", v)
        }

    var glassVeil: Int
        get() = mem("glass_veil", 12).value
        set(v) {
            mem("glass_veil", 12).value = v
            put("glass_veil", v)
        }

    var themeTint: Int
        get() = mem("theme_tint", 0).value
        set(v) {
            mem("theme_tint", 0).value = v
            put("theme_tint", v)
        }

    var bgStyle: Int
        get() = mem("bg_style", 0).value
        set(v) {
            mem("bg_style", 0).value = v
            put("bg_style", v)
        }

    var bgImg: String
        get() = mem("bg_img", "").value
        set(v) {
            mem("bg_img", "").value = v
            put("bg_img", v)
        }

    var bgBlur: Int
        get() = mem("bg_blur", 0).value
        set(v) {
            mem("bg_blur", 0).value = v.coerceIn(0, 100)
            put("bg_blur", v.coerceIn(0, 100))
        }

    var wallTint: Boolean
        get() = mem("wall_tint", WALL_TINT_DEFAULT).value
        set(v) {
            mem("wall_tint", WALL_TINT_DEFAULT).value = v
            put("wall_tint", v)
        }

    var wallTintSeed: Int
        get() = mem("wall_tint_seed", 0).value
        set(v) {
            mem("wall_tint_seed", 0).value = v
            put("wall_tint_seed", v)
        }

    var hintText: String
        get() = mem("hint_text", "").value
        set(v) {
            mem("hint_text", "").value = v
            put("hint_text", v)
        }

    // The app side edge swipe ships off, only a device without system back progress needs it
    var edgeSwipe: Boolean
        get() = mem("edge_swipe", GestureDefaults.EdgeSwipe).value
        set(v) {
            mem("edge_swipe", GestureDefaults.EdgeSwipe).value = v
            put("edge_swipe", v)
        }

    var predictiveBack: Boolean
        get() = mem("predictive_back", true).value
        set(v) {
            mem("predictive_back", true).value = v
            put("predictive_back", v)
        }

    var gradBlur: Boolean
        get() = mem("grad_blur", true).value
        set(v) {
            mem("grad_blur", true).value = v
            put("grad_blur", v)
        }

    var seNewUi: Boolean
        get() = mem("se_new_ui", true).value
        set(v) {
            mem("se_new_ui", true).value = v
            put("se_new_ui", v)
        }

    var seNewDrawer: Boolean
        get() = mem("se_new_drawer", SeDefaults.NewDrawer).value
        set(v) {
            mem("se_new_drawer", SeDefaults.NewDrawer).value = v
            put("se_new_drawer", v)
        }

    /**
     * Default privacy mode of a fresh private chat. Empty falls back to the temporary row, which
     * is still purged on the next start but survives a process kill.
     */
    var privMode: String
        get() = mem("priv_mode", "").value
        set(v) {
            mem("priv_mode", "").value = v
            put("priv_mode", v)
        }

    /**
     * Privacy chat storage preference. On means a fresh private chat is written to the database as
     * a temporary row and purged on the next start; off means it stays in memory only. Kept for the
     * old two-way choice; the three-way default now lives in [privMode].
     */
    var privSave: Boolean
        get() = mem("priv_save", true).value
        set(v) {
            mem("priv_save", true).value = v
            put("priv_save", v)
        }

    /**
     * Default access timing of a new vault chat: 0 asks again after leaving the app, 1/3/5/24
     * hours keep the unlock valid for that many hours. Stored per session as its lock policy.
     */
    var privAccess: Int
        get() = mem("priv_access", 0).value
        set(v) {
            val n = if (v in PrivAccessChoices) v else 0
            mem("priv_access", 0).value = n
            put("priv_access", n)
        }

    /**
     * Archive lock. On means the archive group and every archived chat ask for the six digit
     * archive password before they open. Off hides both behind the switch being turned back on.
     */
    var archPwOn: Boolean
        get() = mem("arch_pw_on", false).value
        set(v) {
            mem("arch_pw_on", false).value = v
            put("arch_pw_on", v)
        }

    /** Hashed six digit archive password, empty while the archive lock was never set up */
    var archPwHash: String
        get() = mem("arch_pw_hash", "").value
        set(v) {
            mem("arch_pw_hash", "").value = v
            put("arch_pw_hash", v)
        }

    /** Access timing of the archive password grant, mirrors the lock policy choices */
    var archPwPolicy: Int
        get() = mem("arch_pw_policy", 0).value
        set(v) {
            val n = if (v in PrivAccessChoices) v else 0
            mem("arch_pw_policy", 0).value = n
            put("arch_pw_policy", n)
        }

    var seNewRender: Boolean
        get() = mem("se_new_render", SeDefaults.NewRender).value
        set(v) {
            mem("se_new_render", SeDefaults.NewRender).value = v
            put("se_new_render", v)
        }

    /**
     * Extreme performance mode: every glass surface drops its refraction sampling, rim, edge and
     * colour blend passes and turns into a flat blurred plane, and the animations that drive glass
     * sampling stop. The backdrop blur itself stays on.
     */
    var seNewPerf: Boolean
        get() = mem("se_new_perf", SeDefaults.NewPerf).value
        set(v) {
            mem("se_new_perf", SeDefaults.NewPerf).value = v
            put("se_new_perf", v)
        }

    /** Shipped defaults of the opt-in new style switches, kept so the tests can pin them */
    object SeDefaults {
        const val NewRender = false
        const val NewDiff = false
        const val NewDrawer = true
        const val ThinkFull = true
        const val NewPerf = false
    }


    /** Ghost buttons and policy chips borrow the input box glass instead of the flat fill */
    var seNewBtn: Boolean
        get() = mem("se_new_btn", true).value
        set(v) {
            mem("se_new_btn", true).value = v
            put("se_new_btn", v)
        }

    /** Settings section titles render a stock material icon in front of the heading text */
    var seNewPrefix: Boolean
        get() = mem("se_new_prefix", true).value
        set(v) {
            mem("se_new_prefix", true).value = v
            put("se_new_prefix", v)
        }

    var seNewCharge: Boolean
        get() = mem("se_new_charge", ChargeDefaults.NewSlider).value
        set(v) {
            mem("se_new_charge", ChargeDefaults.NewSlider).value = v
            put("se_new_charge", v)
        }

    /** Typing charges a halo around the composer, its color follows the charge palette */
    var seNewGlow: Boolean
        get() = mem("se_new_glow", ChargeDefaults.Glow).value
        set(v) {
            mem("se_new_glow", ChargeDefaults.Glow).value = v
            put("se_new_glow", v)
        }

    /** The typing halo ignores the effort tier and only follows the think switch */
    var seGlowAlways: Boolean
        get() = mem("se_glow_always", ChargeDefaults.GlowAlways).value
        set(v) {
            mem("se_glow_always", ChargeDefaults.GlowAlways).value = v
            put("se_glow_always", v)
        }

    /** Diffs render in the rewrite style with per part accept and reject instead of a plain hunk */
    var seNewDiff: Boolean
        get() = mem("se_new_diff", SeDefaults.NewDiff).value
        set(v) {
            mem("se_new_diff", SeDefaults.NewDiff).value = v
            put("se_new_diff", v)
        }

    object ChargeDefaults {
        const val NewSlider = true
        const val Glow = true
        const val GlowAlways = false
        const val Motion = "full"
        const val Ticks = "hidden"
        const val Shape = "dot"
        const val Palette = "default"
        const val Meteor = false
        const val Depth = false
        const val Twinkle = false
        const val Burst = true
        const val Tap = "smooth"
    }

    // Shipped defaults of the navigation gesture switches
    object GestureDefaults {
        const val EdgeSwipe = false
    }

    var chargeMotion: String
        get() = mem("charge_motion", ChargeDefaults.Motion).value
        set(v) {
            mem("charge_motion", ChargeDefaults.Motion).value = v
            put("charge_motion", v)
        }

    var chargeTicks: String
        get() = mem("charge_ticks", ChargeDefaults.Ticks).value
        set(v) {
            mem("charge_ticks", ChargeDefaults.Ticks).value = v
            put("charge_ticks", v)
        }

    var chargeShape: String
        get() = mem("charge_shape", ChargeDefaults.Shape).value
        set(v) {
            mem("charge_shape", ChargeDefaults.Shape).value = v
            put("charge_shape", v)
        }

    var chargePalette: String
        get() = mem("charge_palette", ChargeDefaults.Palette).value
        set(v) {
            mem("charge_palette", ChargeDefaults.Palette).value = v
            put("charge_palette", v)
        }

    var chargeMeteor: Boolean
        get() = mem("charge_meteor", ChargeDefaults.Meteor).value
        set(v) {
            mem("charge_meteor", ChargeDefaults.Meteor).value = v
            put("charge_meteor", v)
        }

    var chargeDepth: Boolean
        get() = mem("charge_depth", ChargeDefaults.Depth).value
        set(v) {
            mem("charge_depth", ChargeDefaults.Depth).value = v
            put("charge_depth", v)
        }

    var chargeTwinkle: Boolean
        get() = mem("charge_twinkle", ChargeDefaults.Twinkle).value
        set(v) {
            mem("charge_twinkle", ChargeDefaults.Twinkle).value = v
            put("charge_twinkle", v)
        }

    var chargeBurst: Boolean
        get() = mem("charge_burst", ChargeDefaults.Burst).value
        set(v) {
            mem("charge_burst", ChargeDefaults.Burst).value = v
            put("charge_burst", v)
        }

    var chargeTap: String
        get() = mem("charge_tap", ChargeDefaults.Tap).value
        set(v) {
            mem("charge_tap", ChargeDefaults.Tap).value = v
            put("charge_tap", v)
        }

    /** 2x usage tier: asks the venue for the fast service tier on the models that list it */
    var fastTier: Boolean
        get() = mem("fast_tier", false).value
        set(v) {
            mem("fast_tier", false).value = v
            put("fast_tier", v)
        }

    var priceIn: Float
        get() = mem("price_in", 0f).value
        set(v) {
            mem("price_in", 0f).value = v
            put("price_in", v)
        }

    var priceOut: Float
        get() = mem("price_out", 0f).value
        set(v) {
            mem("price_out", 0f).value = v
            put("price_out", v)
        }

    var priceCache: Float
        get() = mem("price_cache", 0f).value
        set(v) {
            mem("price_cache", 0f).value = v
            put("price_cache", v)
        }

    var autoBindWorkspace: Boolean
        get() = mem("auto_bind_workspace", true).value
        set(v) {
            mem("auto_bind_workspace", true).value = v
            put("auto_bind_workspace", v)
        }

    var sessionWorkspace: String
        get() = mem("session_workspace", "").value
        set(v) {
            mem("session_workspace", "").value = v
            put("session_workspace", v)
        }

    var sessionStartMode: Int
        get() = mem("session_start_mode", 0).value
        set(v) {
            mem("session_start_mode", 0).value = v
            putNow("session_start_mode", v)
        }

    var lastSessionId: String
        get() = mem("last_session_id", "").value
        set(v) {
            mem("last_session_id", "").value = v
            putNow("last_session_id", v)
        }

    var sessionWsManual: Boolean
        get() = mem("session_ws_manual", false).value
        set(v) {
            mem("session_ws_manual", false).value = v
            put("session_ws_manual", v)
        }

    var wsMigrated: Boolean
        get() = mem("ws_migrated", false).value
        set(v) {
            mem("ws_migrated", false).value = v
            put("ws_migrated", v)
        }

    var profileId: String
        get() = mem("profile_id", "default").value
        set(v) {
            mem("profile_id", "default").value = v
            put("profile_id", v)
        }

    var maxTokens: Int
        get() = mem("max_tokens", 0).value
        set(v) {
            mem("max_tokens", 0).value = v
            put("max_tokens", v)
        }

    var maxMode: Boolean
        get() = mem("max_mode", false).value
        set(v) {
            mem("max_mode", false).value = v
            put("max_mode", v)
        }

    var devShow: Boolean
        get() = mem("dev_show", false).value
        set(v) {
            mem("dev_show", false).value = v
            put("dev_show", v)
        }

    var devOn: Boolean
        get() = mem("dev_on", false).value
        set(v) {
            mem("dev_on", false).value = v
            put("dev_on", v)
        }

    var linuxMirrorNode: String
        get() = mem("linux_mirror_node", "").value
        set(v) {
            mem("linux_mirror_node", "").value = v
            put("linux_mirror_node", v)
        }

    var profileName: String
        get() = mem("profile_name", "").value
        set(v) {
            mem("profile_name", "").value = v
            put("profile_name", v)
        }

    var profileCustom: Boolean
        get() = mem("profile_custom", false).value
        set(v) {
            mem("profile_custom", false).value = v
            put("profile_custom", v)
        }

    var profileSeed: Int
        get() = mem("profile_seed", 0).value
        set(v) {
            mem("profile_seed", 0).value = v
            put("profile_seed", v)
        }

    var injectTime: Boolean
        get() = mem("inject_time", true).value
        set(v) {
            mem("inject_time", true).value = v
            put("inject_time", v)
        }

    var injectBattery: Boolean
        get() = mem("inject_battery", false).value
        set(v) {
            mem("inject_battery", false).value = v
            put("inject_battery", v)
        }

    var toolStampTime: Boolean
        get() = mem("tool_stamp_time", true).value
        set(v) {
            mem("tool_stamp_time", true).value = v
            put("tool_stamp_time", v)
        }

    var toolStampBattery: Boolean
        get() = mem("tool_stamp_battery", false).value
        set(v) {
            mem("tool_stamp_battery", false).value = v
            put("tool_stamp_battery", v)
        }

    var injectPlace: Boolean
        get() = mem("inject_place", false).value
        set(v) {
            mem("inject_place", false).value = v
            put("inject_place", v)
        }

    var injectPrecise: Boolean
        get() = mem("inject_precise", false).value
        set(v) {
            mem("inject_precise", false).value = v
            put("inject_precise", v)
        }
    var placeGeo: Boolean
        get() = mem("place_geo", true).value
        set(v) {
            mem("place_geo", true).value = v
            put("place_geo", v)
        }

    var placeIp: Boolean
        get() = mem("place_ip", false).value
        set(v) {
            mem("place_ip", false).value = v
            put("place_ip", v)
        }


    var injectNoti: Boolean
        get() = mem("inject_noti", false).value
        set(v) {
            mem("inject_noti", false).value = v
            put("inject_noti", v)
        }

    var notiLimit: Int
        get() = mem("noti_limit", 0).value
        set(v) {
            mem("noti_limit", 0).value = v
            put("noti_limit", v)
        }

    var injectDevice: Boolean
        get() = mem("inject_device", true).value
        set(v) {
            mem("inject_device", true).value = v
            put("inject_device", v)
        }

    var injectMem: Boolean
        get() = mem("inject_mem", true).value
        set(v) {
            mem("inject_mem", true).value = v
            put("inject_mem", v)
        }

    var injectMemCount: Int
        get() = mem("inject_mem_count", 35).value
        set(v) {
            mem("inject_mem_count", v.coerceAtLeast(0)).value = v.coerceAtLeast(0)
            put("inject_mem_count", v.coerceAtLeast(0))
        }

    var fcOn: Boolean
        get() = mem("fc_on", false).value
        set(v) {
            mem("fc_on", false).value = v
            put("fc_on", v)
        }

    var fcW: Int
        get() = mem("fc_w", 300).value
        set(v) {
            mem("fc_w", 300).value = v
            put("fc_w", v)
        }

    var fcH: Int
        get() = mem("fc_h", 430).value
        set(v) {
            mem("fc_h", 430).value = v
            put("fc_h", v)
        }

    var fcFont: Int
        get() = mem("fc_font", 13).value
        set(v) {
            mem("fc_font", 13).value = v
            put("fc_font", v)
        }

    var fcAlpha: Int
        get() = mem("fc_alpha", 100).value
        set(v) {
            mem("fc_alpha", 100).value = v
            put("fc_alpha", v)
        }

    var fcX: Int
        get() = mem("fc_x", -1).value
        set(v) {
            mem("fc_x", -1).value = v
            put("fc_x", v)
        }

    var fcY: Int
        get() = mem("fc_y", -1).value
        set(v) {
            mem("fc_y", -1).value = v
            put("fc_y", v)
        }

    var a2aOn: Boolean
        get() = mem("a2a_on", false).value
        set(v) {
            mem("a2a_on", false).value = v
            put("a2a_on", v)
        }

    var a2aPort: Int
        get() = mem("a2a_port", 8720).value
        set(v) {
            mem("a2a_port", 8720).value = v
            put("a2a_port", v)
        }

    var a2aToken: String
        get() = mem("a2a_token", "").value
        set(v) {
            mem("a2a_token", "").value = v
            Vault.put("a2a_token", v)
        }

    var petOn: Boolean
        get() = mem("pet_on", false).value
        set(v) {
            mem("pet_on", false).value = v
            put("pet_on", v)
        }

    var petGlobal: Boolean
        get() = mem("pet_global", false).value
        set(v) {
            mem("pet_global", false).value = v
            put("pet_global", v)
        }

    var petX: Int
        get() = mem("pet_x", -1).value
        set(v) {
            mem("pet_x", -1).value = v
            put("pet_x", v)
        }

    var petY: Int
        get() = mem("pet_y", -1).value
        set(v) {
            mem("pet_y", -1).value = v
            put("pet_y", v)
        }

    var petSize: Int
        get() = mem("pet_size", 120).value
        set(v) {
            val n = v.coerceIn(60, 260)
            mem("pet_size", 120).value = n
            put("pet_size", n)
        }

    var petSeen: Int
        get() = mem("pet_seen", 0).value
        set(v) {
            mem("pet_seen", 0).value = v
            put("pet_seen", v)
        }

    var petAlpha: Int
        get() = mem("pet_alpha", 100).value
        set(v) {
            val n = v.coerceIn(30, 100)
            mem("pet_alpha", 100).value = n
            put("pet_alpha", n)
        }

    var petFlip: Boolean
        get() = mem("pet_flip", false).value
        set(v) {
            mem("pet_flip", false).value = v
            put("pet_flip", v)
        }

    var petShadow: Boolean
        get() = mem("pet_shadow", true).value
        set(v) {
            mem("pet_shadow", true).value = v
            put("pet_shadow", v)
        }

    var petCard: Boolean
        get() = mem("pet_card", false).value
        set(v) {
            mem("pet_card", false).value = v
            put("pet_card", v)
        }

    var petFont: Int
        get() = mem("pet_font", 14).value
        set(v) {
            val n = v.coerceIn(9, 20)
            mem("pet_font", 14).value = n
            put("pet_font", n)
        }

    var petFontBold: Boolean
        get() = mem("pet_font_bold", true).value
        set(v) {
            mem("pet_font_bold", true).value = v
            put("pet_font_bold", v)
        }

    var petBubbleW: Int
        get() = mem("pet_bubble_w", 210).value
        set(v) {
            val n = v.coerceIn(100, 320)
            mem("pet_bubble_w", 210).value = n
            put("pet_bubble_w", n)
        }

    var petBubbleR: Int
        get() = mem("pet_bubble_r", 14).value
        set(v) {
            val n = v.coerceIn(0, 28)
            mem("pet_bubble_r", 14).value = n
            put("pet_bubble_r", n)
        }

    var petBubbleDark: Boolean
        get() = mem("pet_bubble_dark", false).value
        set(v) {
            mem("pet_bubble_dark", false).value = v
            put("pet_bubble_dark", v)
        }

    var petBubbleStroke: Boolean
        get() = mem("pet_bubble_stroke", false).value
        set(v) {
            mem("pet_bubble_stroke", false).value = v
            put("pet_bubble_stroke", v)
        }

    var petBubbleTail: Boolean
        get() = mem("pet_bubble_tail", true).value
        set(v) {
            mem("pet_bubble_tail", true).value = v
            put("pet_bubble_tail", v)
        }

    var petFloat: Boolean
        get() = mem("pet_float", true).value
        set(v) {
            mem("pet_float", true).value = v
            put("pet_float", v)
        }

    var petFloatAmp: Int
        get() = mem("pet_float_amp", 4).value
        set(v) {
            val n = v.coerceIn(0, 24)
            mem("pet_float_amp", 4).value = n
            put("pet_float_amp", n)
        }

    var petFloatMs: Int
        get() = mem("pet_float_ms", 1600).value
        set(v) {
            val n = v.coerceIn(400, 4000)
            mem("pet_float_ms", 1600).value = n
            put("pet_float_ms", n)
        }

    var petSwim: Boolean
        get() = mem("pet_swim", false).value
        set(v) {
            mem("pet_swim", false).value = v
            put("pet_swim", v)
        }

    var petSwimSpeed: Int
        get() = mem("pet_swim_speed", 60).value
        set(v) {
            val n = v.coerceIn(10, 200)
            mem("pet_swim_speed", 60).value = n
            put("pet_swim_speed", n)
        }

    var petSwimBounce: Boolean
        get() = mem("pet_swim_bounce", true).value
        set(v) {
            mem("pet_swim_bounce", true).value = v
            put("pet_swim_bounce", v)
        }

    var petBounce: Boolean
        get() = mem("pet_bounce", true).value
        set(v) {
            mem("pet_bounce", true).value = v
            put("pet_bounce", v)
        }

    var petBouncePct: Int
        get() = mem("pet_bounce_pct", 14).value
        set(v) {
            val n = v.coerceIn(0, 30)
            mem("pet_bounce_pct", 14).value = n
            put("pet_bounce_pct", n)
        }

    var petTalk: Boolean
        get() = mem("pet_talk", true).value
        set(v) {
            mem("pet_talk", true).value = v
            put("pet_talk", v)
        }

    var petBubbleMs: Int
        get() = mem("pet_bubble_ms", 2600).value
        set(v) {
            val n = v.coerceIn(800, 8000)
            mem("pet_bubble_ms", 2600).value = n
            put("pet_bubble_ms", n)
        }

    var petTimedPct: Int
        get() = mem("pet_timed_pct", 35).value
        set(v) {
            val n = v.coerceIn(0, 100)
            mem("pet_timed_pct", 35).value = n
            put("pet_timed_pct", n)
        }

    var petDblBal: Boolean
        get() = mem("pet_dbl_bal", true).value
        set(v) {
            mem("pet_dbl_bal", true).value = v
            put("pet_dbl_bal", v)
        }

    var petSound: Boolean
        get() = mem("pet_sound", true).value
        set(v) {
            mem("pet_sound", true).value = v
            put("pet_sound", v)
        }

    var petSoundVol: Int
        get() = mem("pet_sound_vol", 70).value
        set(v) {
            val n = v.coerceIn(20, 100)
            mem("pet_sound_vol", 70).value = n
            put("pet_sound_vol", n)
        }

    var petSoundSet: String
        get() = mem("pet_sound_set", "duck").value
        set(v) {
            val s = b.ai.core.pet.sound.PetPack.setOf(v).key
            mem("pet_sound_set", "duck").value = s
            put("pet_sound_set", s)
        }

    var petAskSound: Boolean
        get() = mem("pet_ask_sound", false).value
        set(v) {
            mem("pet_ask_sound", false).value = v
            put("pet_ask_sound", v)
        }

    var petApproveSound: Boolean
        get() = mem("pet_approve_sound", false).value
        set(v) {
            mem("pet_approve_sound", false).value = v
            put("pet_approve_sound", v)
        }

    const val ROLE_DEFAULT = "@default"
    const val ROLE_1 = "@role1"
    const val ROLE_2 = "@role2"

    var petRoleKey: String
        get() {
            val k = mem("pet_role_key", "").value
            if (k.isNotEmpty()) return k

            val id = mem("pet_role_id", "").value
            if (id.isNotEmpty()) return id
            return if (mem("pet_role", 0).value == 1) ROLE_2 else ROLE_1
        }
        set(v) {
            val k = v.ifBlank { ROLE_DEFAULT }
            mem("pet_role_key", ROLE_DEFAULT).value = k
            put("pet_role_key", k)

            if (k.startsWith("@")) {
                if (mem("pet_role_id", "").value.isNotEmpty()) petRoleId = ""
                petRole = if (k == ROLE_2) 1 else 0
            } else {
                petRoleId = k
            }
        }

    var petRole: Int
        get() = mem("pet_role", 0).value
        set(v) {
            val n = v.coerceIn(0, 1)
            mem("pet_role", 0).value = n
            put("pet_role", n)
        }

    var petRoleId: String
        get() = mem("pet_role_id", "").value
        set(v) {
            mem("pet_role_id", v).value = v
            put("pet_role_id", v)
        }

    var petAnimId: String
        get() = mem("pet_anim_id", "").value
        set(v) {
            mem("pet_anim_id", v).value = v
            put("pet_anim_id", v)
        }

    var petAnimRandom: Boolean
        get() = mem("pet_anim_random", false).value
        set(v) {
            mem("pet_anim_random", false).value = v
            put("pet_anim_random", v)
        }

    var petRua: Boolean
        get() = mem("pet_rua", true).value
        set(v) {
            mem("pet_rua", true).value = v
            put("pet_rua", v)
        }

    var petTapAdvance: Boolean
        get() = mem("pet_tap_advance", false).value
        set(v) {
            mem("pet_tap_advance", false).value = v
            put("pet_tap_advance", v)
        }

    var petCost: Boolean
        get() = mem("pet_cost", true).value
        set(v) {
            mem("pet_cost", true).value = v
            put("pet_cost", v)
        }

    var petBudget: Float
        get() = mem("pet_budget", 0f).value
        set(v) {
            val n = v.coerceIn(0f, 100000f)
            mem("pet_budget", 0f).value = n
            put("pet_budget", n)
        }

    var petAlert: Float
        get() = mem("pet_alert", 0f).value
        set(v) {
            val n = v.coerceIn(0f, 100000f)
            mem("pet_alert", 0f).value = n
            put("pet_alert", n)
        }

    var petSnap: Boolean
        get() = mem("pet_snap", true).value
        set(v) {
            mem("pet_snap", true).value = v
            put("pet_snap", v)
        }

    var injectUsage: Boolean
        get() = mem("inject_usage", false).value
        set(v) {
            mem("inject_usage", false).value = v
            put("inject_usage", v)
        }

    var autoA11y: Boolean
        get() = mem("auto_a11y", false).value
        set(v) {
            mem("auto_a11y", false).value = v
            put("auto_a11y", v)
        }

    var showUsage: Boolean
        get() = mem("show_usage", true).value
        set(v) {
            mem("show_usage", true).value = v
            put("show_usage", v)
        }

    var showMeta: Boolean
        get() = mem("show_meta", true).value
        set(v) {
            mem("show_meta", true).value = v
            put("show_meta", v)
        }

    var showSpeed: Boolean
        get() = mem("show_speed", true).value
        set(v) {
            mem("show_speed", true).value = v
            put("show_speed", v)
        }

    var showLatency: Boolean
        get() = mem("show_latency", true).value
        set(v) {
            mem("show_latency", true).value = v
            put("show_latency", v)
        }

    var showFirst: Boolean
        get() = mem("show_first", true).value
        set(v) {
            mem("show_first", true).value = v
            put("show_first", v)
        }

    var showTime: Boolean
        get() = mem("show_time", true).value
        set(v) {
            mem("show_time", true).value = v
            put("show_time", v)
        }

    var showProvider: Boolean
        get() = mem("show_provider", true).value
        set(v) {
            mem("show_provider", true).value = v
            put("show_provider", v)
        }

    var showModel: Boolean
        get() = mem("show_model", true).value
        set(v) {
            mem("show_model", true).value = v
            put("show_model", v)
        }

    var noStream: Boolean
        get() = mem("no_stream", false).value
        set(v) {
            mem("no_stream", false).value = v
            put("no_stream", v)
        }

    var retryOn: Boolean
        get() = mem("retry_on", false).value
        set(v) {
            mem("retry_on", false).value = v
            put("retry_on", v)
        }

    var msgRetry: Int
        get() = mem("msg_retry", 5).value
        set(v) {
            val n = v.coerceIn(1, 10)
            mem("msg_retry", 5).value = n
            put("msg_retry", n)
        }

    var retryGap: Int
        get() = mem("retry_gap", 3).value
        set(v) {
            val n = v.coerceIn(1, 15)
            mem("retry_gap", 3).value = n
            put("retry_gap", n)
        }

    var keyRotate: Boolean
        get() = mem("key_rotate", KEY_ROTATE_DEFAULT).value
        set(v) {
            mem("key_rotate", KEY_ROTATE_DEFAULT).value = v
            put("key_rotate", v)
        }

    var keyFreeze: Boolean
        get() = mem("key_freeze", true).value
        set(v) {
            mem("key_freeze", true).value = v
            put("key_freeze", v)
        }

    var keyFreezeMin: Int
        get() = mem("key_freeze_min", 60).value
        set(v) {
            val n = if (v in KEY_FREEZE_CHOICES) v else 60
            mem("key_freeze_min", 60).value = n
            put("key_freeze_min", n)
        }

    fun keyFrozenAt(key: String): Long =
        mem(freezeSlot(key), 0L).value.let { if (it <= System.currentTimeMillis()) 0L else it }

    fun freezeKey(key: String): Long {
        if (key.isBlank()) return 0L
        val until = System.currentTimeMillis() + keyFreezeMin * 60_000L
        mem(freezeSlot(key), 0L).value = until
        put(freezeSlot(key), until)
        return until
    }

    private fun freezeSlot(key: String): String =
        "frz_" + Integer.toHexString(key.trim().hashCode())

    var retryCodes: Set<Int>
        get() {
            val raw = mem("retry_codes", RETRY_ALL.joinToString(",")).value

            return raw.split(',').mapNotNull { it.trim().toIntOrNull() }.toSet()
        }
        set(v) {
            val s = v.sorted().joinToString(",")
            mem("retry_codes", RETRY_ALL.joinToString(",")).value = s
            put("retry_codes", s)
        }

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

    val retryAll: Set<Int>
        get() = retryCodes + retryCustom

    fun addRetryCustom(code: Int): Boolean {
        if (code !in RETRY_CODE_MIN..RETRY_CODE_MAX) return false
        val cur = retryCustom
        if (code in cur) return true
        if (cur.size >= RETRY_CUSTOM_MAX) return false
        retryCustom = cur + code
        return true
    }

    fun removeRetryCustom(code: Int): Boolean {
        val cur = retryCustom
        if (code !in cur) return false
        retryCustom = cur - code
        return true
    }

    private fun sanitizeCodes(list: List<Int>): List<Int> =
        list
            .asSequence()
            .filter { it in RETRY_CODE_MIN..RETRY_CODE_MAX }
            .distinct()
            .take(RETRY_CUSTOM_MAX)
            .toList()

    var dshEngine: Boolean
        get() = mem("dsh_engine", false).value
        set(v) {
            mem("dsh_engine", false).value = v
            put("dsh_engine", v)
        }

    var maskOut: Boolean
        get() = mem("mask_out", false).value
        set(v) {
            mem("mask_out", false).value = v
            put("mask_out", v)
            if (v && !noStream) noStream = true
        }

    var noShot: Boolean
        get() = mem("no_shot", false).value
        set(v) {
            mem("no_shot", false).value = v
            put("no_shot", v)
        }

    var speakReplies: Boolean
        get() = mem("speak_replies", false).value
        set(v) {
            mem("speak_replies", false).value = v
            put("speak_replies", v)
        }

    var asrEngine: String
        get() = mem("asr_engine", "").value
        set(v) {
            mem("asr_engine", "").value = v
            put("asr_engine", v)
        }

    var asrDgKey: String
        get() = mem("asr_dg_key", "").value
        set(v) {
            mem("asr_dg_key", "").value = v
            Vault.put("asr_dg_key", v.trim())
        }

    var asrDgModel: String
        get() = mem("asr_dg_model", "nova-3").value
        set(v) {
            mem("asr_dg_model", "nova-3").value = v
            put("asr_dg_model", v.trim())
        }

    var asrDgUrl: String
        get() = mem("asr_dg_url", "https://api.deepgram.com").value
        set(v) {
            mem("asr_dg_url", "https://api.deepgram.com").value = v.trim().trimEnd('/')
            put("asr_dg_url", v.trim().trimEnd('/'))
        }

    var asrSherpaDir: String
        get() = mem("asr_sherpa_dir", "").value
        set(v) {
            mem("asr_sherpa_dir", "").value = v.trim()
            put("asr_sherpa_dir", v.trim())
        }

    var asrSherpaSrc: String
        get() = mem("asr_sherpa_src", "").value
        set(v) {
            mem("asr_sherpa_src", "").value = v.trim()
            put("asr_sherpa_src", v.trim())
        }

    var asrMode: String
        get() = mem("asr_mode", "sys").value
        set(v) {
            mem("asr_mode", "sys").value = v
            put("asr_mode", v)
        }

    var asrBase: String
        get() = mem("asr_base", "").value
        set(v) {
            mem("asr_base", "").value = v
            put("asr_base", v.trim())
        }

    var asrKey: String
        get() = mem("asr_key", "").value
        set(v) {
            mem("asr_key", "").value = v
            Vault.put("asr_key", v.trim())
        }

    var asrModel: String
        get() = mem("asr_model", "whisper-1").value
        set(v) {
            mem("asr_model", "whisper-1").value = v
            put("asr_model", v.trim())
        }

    var asrLang: String
        get() = mem("asr_lang", "zh-CN").value
        set(v) {
            mem("asr_lang", "zh-CN").value = v
            put("asr_lang", v.trim())
        }

    var asrVendor: String
        get() = mem("asr_vendor", "openai").value
        set(v) {
            mem("asr_vendor", "openai").value = v
            put("asr_vendor", v)
        }

    var asrRate: Int
        get() = mem("asr_rate", 16000).value
        set(v) {
            mem("asr_rate", 16000).value = v
            put("asr_rate", v)
        }

    var asrMaxSec: Int
        get() = mem("asr_max_sec", 60).value
        set(v) {
            mem("asr_max_sec", 60).value = v
            put("asr_max_sec", v)
        }

    var asrOffline: Boolean
        get() = mem("asr_offline", false).value
        set(v) {
            mem("asr_offline", false).value = v
            put("asr_offline", v)
        }

    var ttsMode: String
        get() = mem("tts_mode", "sys").value
        set(v) {
            mem("tts_mode", "sys").value = v
            put("tts_mode", v)
        }

    var ttsBase: String
        get() = mem("tts_base", "").value
        set(v) {
            mem("tts_base", "").value = v
            put("tts_base", v.trim())
        }

    var ttsKey: String
        get() = mem("tts_key", "").value
        set(v) {
            mem("tts_key", "").value = v
            Vault.put("tts_key", v.trim())
        }

    var ttsModel: String
        get() = mem("tts_model", "tts-1").value
        set(v) {
            mem("tts_model", "tts-1").value = v
            put("tts_model", v.trim())
        }

    var ttsVoice: String
        get() = mem("tts_voice", "alloy").value
        set(v) {
            mem("tts_voice", "alloy").value = v
            put("tts_voice", v.trim())
        }

    // Default window when max mode is off. 64k matches the shipped default of every provider
    var ctxTotal: Int
        get() = mem("ctx_total", 64000).value
        set(v) {
            mem("ctx_total", 64000).value = v
            put("ctx_total", v)
        }

    // Window used instead of ctxTotal while max mode is on. Kept separate so toggling max mode
    // never loses the smaller default the user picked
    var ctxMax: Int
        get() = mem("ctx_max", 200000).value
        set(v) {
            mem("ctx_max", 200000).value = v
            put("ctx_max", v)
        }

    // Window of the selected model, state backed so the budget ring redraws on every switch
    var profCtxTotal: Int
        get() = mem("__prof_ctx_total", 0).value
        set(v) {
            mem("__prof_ctx_total", 0).value = v
        }

    var profThinkLevels: String = ""

    var profThinkLevelsJson: String = ""

    var profRateOn: Boolean
        get() = mem("__prof_rate_on", false).value
        set(v) {
            mem("__prof_rate_on", false).value = v
        }

    var profRpm: Int
        get() = mem("__prof_rpm", 0).value
        set(v) {
            mem("__prof_rpm", 0).value = v
        }

    var profTpm: Int
        get() = mem("__prof_tpm", 0).value
        set(v) {
            mem("__prof_tpm", 0).value = v
        }

    // Effective window: max mode wins, the model window comes next, the global default last
    val ctxWin: Int
        get() = ctxWinOf(profCtxTotal, maxMode, ctxTotal, ctxMax)

    var ctxPct: Int
        get() = mem("ctx_pct", 70).value
        set(v) {
            val n = v.coerceIn(10, 99)
            mem("ctx_pct", 70).value = n
            put("ctx_pct", n)
        }

    // Window precedence: max mode overrides everything, then the model window, then the default
    internal fun ctxWinOf(profCtx: Int, maxOn: Boolean, base: Int, max: Int): Int =
        when {
            maxOn -> max
            profCtx > 0 -> profCtx
            else -> base
        }

    // Short window label shared by the settings selects and the effective-window hints
    internal fun ctxWinText(k: Int): String = if (k >= 1_000_000) "1M" else "${k / 1000}k"

    val ctxTokenBudget: Int
        get() = (ctxWin.toLong() * ctxPct / 100L).toInt()

    fun estTokens(s: String): Int {
        if (s.isEmpty()) return 0
        var cjk = 0
        var other = 0
        for (ch in s) {
            val c = ch.code
            if (
                c in 0x3000..0x303F ||
                    c in 0x3040..0x30FF ||
                    c in 0x3400..0x4DBF ||
                    c in 0x4E00..0x9FFF ||
                    c in 0xAC00..0xD7AF ||
                    c in 0xF900..0xFAFF ||
                    c in 0xFF00..0xFFEF
            )
                cjk++
            else other++
        }
        return cjk + (other * 2 + 6) / 7
    }

    var presetSeed: Int
        get() = mem("preset_seed", 0).value
        set(v) {
            mem("preset_seed", 0).value = v
            put("preset_seed", v)
        }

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
        profileKey(id)
            .split('\n', ',', ';', '\t')
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()

    fun policy(tool: String): String =
        mem("policy_$tool", "ask")
            .also {
                if (it.value == "ask") it.value = sp?.getString("policy_$tool", "ask") ?: "ask"
            }
            .value

    fun setPolicy(tool: String, policy: String) {
        mem("policy_$tool", "ask").value = policy
        put("policy_$tool", policy)
    }

    var policyAll: String
        get() =
            mem("policy_all", "ask")
                .also {
                    if (it.value == "ask") it.value = sp?.getString("policy_all", "ask") ?: "ask"
                }
                .value
        set(v) {
            mem("policy_all", "ask").value = v
            put("policy_all", v)
        }
    fun policyEff(tool: String): String {
        val g = policyAll
        return if (g == "allow" || g == "deny") g else policy(tool)
    }

    // Tool schema injection. All sends the full table, partial sends the switched on tools with
    // their parameter table and the rest as a name plus a one line summary, names sends only
    // the tool_help escape hatch and leaves the rest to the prompt.
    // All is the shipped default, so a fresh install hands every schema to the model
    const val INJECT_ALL = "all"
    const val INJECT_PARTIAL = "partial"
    const val INJECT_NAMES = "names"

    val injectModes: List<String> = listOf(INJECT_ALL, INJECT_PARTIAL, INJECT_NAMES)

    // Tools whose schema stays injected by default while the mode is partial
    val injectBase: Set<String> =
        setOf(
            "read_file",
            "write_file",
            "edit_file",
            "make_dir",
            "delete_file",
            "list_dir",
            "grep_files",
            "file_info",
            "move_path",
            "zip_op",
            "archive_op",
            "exec_shell",
            "linux_shell",
            "ask_user",
            "tool_help",
        )

    var toolInjectMode: String
        get() {
            val v = mem("tool_inject_mode", INJECT_ALL).value
            return if (v in injectModes) v else INJECT_ALL
        }
        set(v) {
            val m = if (v in injectModes) v else INJECT_ALL
            mem("tool_inject_mode", INJECT_ALL).value = m
            put("tool_inject_mode", m)
        }

    // Per tool switch, falls back to the base set when nothing was stored yet
    fun toolInjectSchema(tool: String): Boolean =
        mem("tool_inject_$tool", tool in injectBase).value

    fun setToolInjectSchema(tool: String, on: Boolean) {
        mem("tool_inject_$tool", tool in injectBase).value = on
        put("tool_inject_$tool", on)
    }


    var permQuick: String
        get() {
            val v = mem("perm_quick", "follow").value
            return if (v == "ask_all" || v == "open" || v == "deny") v else "follow"
        }
        set(v) {
            mem("perm_quick", "follow").value =
                if (v == "ask_all" || v == "open" || v == "deny") v else "follow"
        }

    var toolTimeoutSec: Int
        get() = mem("tool_timeout_sec", 180).value.coerceIn(0, 3600)
        set(v) {
            val n = v.coerceIn(0, 3600)
            mem("tool_timeout_sec", 180).value = n
            put("tool_timeout_sec", n)
        }

    var backupEditOn: Boolean
        get() = mem("backup_edit_on", true).value
        set(v) {
            mem("backup_edit_on", true).value = v
            put("backup_edit_on", v)
        }

    var backupEditKeepDays: Int
        get() = mem("backup_edit_days", 0).value.coerceIn(0, 3650)
        set(v) {
            val n = v.coerceIn(0, 3650)
            mem("backup_edit_days", 0).value = n
            put("backup_edit_days", n)
        }

    var backupDeleteOn: Boolean
        get() = mem("backup_delete_on", true).value
        set(v) {
            mem("backup_delete_on", true).value = v
            put("backup_delete_on", v)
        }

    var backupDeleteKeepDays: Int
        get() = mem("backup_delete_days", 0).value.coerceIn(0, 3650)
        set(v) {
            val n = v.coerceIn(0, 3650)
            mem("backup_delete_days", 0).value = n
            put("backup_delete_days", n)
        }

    var logOn: Boolean
        get() = mem("log_on", true).value
        set(v) {
            mem("log_on", true).value = v
            put("log_on", v)
        }

    var logKeepDays: Int
        get() = mem("log_days", 0).value.coerceIn(0, 3650)
        set(v) {
            val n = v.coerceIn(0, 3650)
            mem("log_days", 0).value = n
            put("log_days", n)
        }

    var toolTimeoutFollowAi: Boolean
        get() = mem("tool_timeout_follow_ai", true).value
        set(v) {
            mem("tool_timeout_follow_ai", true).value = v
            put("tool_timeout_follow_ai", v)
        }

    val localReady: Boolean
        get() = llmLocal && b.ai.core.llm.ModelHub.resolve(llmModel) != null

    val ready: Boolean
        get() = localReady || (baseUrl.isNotBlank() && apiKey.isNotBlank() && model.isNotBlank())

    var draftKeepImg: Boolean
        get() = mem("draft_keep_img", false).value
        set(v) {
            mem("draft_keep_img", false).value = v
            put("draft_keep_img", v)
        }

    var draftDays: Int
        get() = mem("draft_days", 7).value
        set(v) {
            val n = v.coerceIn(0, 365)
            mem("draft_days", 7).value = n
            put("draft_days", n)
        }

    var draftKeepEdit: Boolean
        get() = mem("draft_keep_edit", true).value
        set(v) {
            mem("draft_keep_edit", true).value = v
            put("draft_keep_edit", v)
        }

    var askDraft: Boolean
        get() = mem("ask_draft", true).value
        set(v) {
            mem("ask_draft", true).value = v
            put("ask_draft", v)
        }

    var askResume: Boolean
        get() = mem("ask_resume", true).value
        set(v) {
            mem("ask_resume", true).value = v
            put("ask_resume", v)
        }

    fun draft(sid: String): String =
        if (sid.isBlank()) "" else sp?.getString("draft_$sid", "") ?: ""

    fun setDraft(sid: String, text: String) {
        if (sid.isBlank()) return
        if (text.isBlank()) sp?.edit()?.remove("draft_$sid")?.apply()
        else sp?.edit()?.putString("draft_$sid", text)?.apply()
    }
}