/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.vbai

import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.secret.Secret
import b.ai.core.misc.state.MainState
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.delay
import org.json.JSONObject

private fun tx(id: Int, vararg args: Any): String =
    try {
        App.self.getString(id, *args)
    } catch (e: Exception) {
        ""
    }

object VbaiAuth {
    const val APP_ID = "vbai-code"
    const val API = "https://ai.baiccb.cn/api"
    const val BASE = "https://ai.baiccb.cn/v1"
    const val SITE = "https://ai.baiccb.cn/"
    private const val K_KEY = "vbai_key"
    private const val K_MASK = "vbai_mask"
    private const val K_USER = "vbai_user"
    private const val K_PLAN = "vbai_plan"
    private const val K_BAL = "vbai_balance"
    private const val K_TOKEN = "vbai_token"
    private const val K_BASE = "vbai_base"
    private const val START_GUARD_MS = 60_000L

    @Volatile private var lastStartAt = 0L

    var stage by MainState("")
        private set

    var msg by MainState("")
        private set

    var verify by MainState("")
        private set

    var left by mutableIntStateOf(0)
        private set

    var busy by MainState(false)
        private set

    var user by MainState(Secret.get(K_USER))
        private set

    var plan by MainState(Secret.get(K_PLAN))
        private set

    var balance by MainState(Secret.get(K_BAL))
        private set

    var masked by MainState(Secret.get(K_MASK))
        private set

    val logged: Boolean
        get() = Secret.get(K_KEY).isNotBlank()

    fun key(): String = Secret.get(K_KEY)

    fun base(): String = Secret.get(K_BASE).ifBlank { BASE }

    fun sync() {
        user = Secret.get(K_USER)
        plan = Secret.get(K_PLAN)
        balance = Secret.get(K_BAL)
        masked = Secret.get(K_MASK)
    }

    suspend fun login(): Boolean {
        if (occupied()) return false
        busy = true
        stage = "start"
        msg = tx(R.string.vb_s_starting)
        left = 0
        try {
            val start = post("/app/device/start", JSONObject().put("app_id", APP_ID))
            if (start == null) {
                stage = "error"
                msg = lastErr
                return false
            }
            val d = start.optJSONObject("data") ?: JSONObject()
            val code = d.optString("code")
            if (code.isBlank()) {
                stage = "error"
                msg = start.optString("message").ifBlank { tx(R.string.vb_s_nocode) }
                return false
            }
            val ex = d.optInt("expires_in", 300)
            val wait = d.optInt("poll_after", 2).coerceIn(1, 10)
            verify = d.optString("verify_url")
            stage = "wait"
            msg = tx(R.string.vb_s_wait)
            openBrowser(verify)

            val deadline = System.currentTimeMillis() + ex * 1000L
            while (System.currentTimeMillis() < deadline) {
                delay(wait * 1000L)
                if (!busy) return false
                left = ((deadline - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
                val r =
                    post("/app/device/poll", JSONObject().put("app_id", APP_ID).put("code", code))
                if (r == null) {
                    msg = tx(R.string.vb_s_retry, left)
                    continue
                }
                when (r.optJSONObject("data")?.optString("status") ?: "") {
                    "ok" -> {
                        adopt(r.optJSONObject("data")!!)
                        stage = "ok"
                        msg = tx(R.string.vb_s_ok)
                        return true
                    }
                    "expired" -> {
                        stage = "expired"
                        msg = tx(R.string.vb_s_expired)
                        return false
                    }
                    else -> msg = tx(R.string.vb_s_waiting, left)
                }
            }
            stage = "expired"
            msg = tx(R.string.vb_s_expired)
            return false
        } catch (e: Exception) {
            stage = "error"
            msg = e.message ?: tx(R.string.vb_s_fail)
            return false
        } finally {
            busy = false
        }
    }

    fun cancel() {
        if (busy) {
            busy = false
            msg = tx(R.string.vb_s_cancel)
        }
    }

    fun logout() {
        listOf(K_KEY, K_MASK, K_USER, K_PLAN, K_BAL, K_TOKEN, K_BASE).forEach { Secret.put(it, "") }
        user = ""
        plan = ""
        balance = ""
        masked = ""
        stage = ""
        msg = ""
        verify = ""
        left = 0
    }

    fun fillModel(): Boolean {
        val k = key()
        if (k.isBlank()) return false
        Cfg.baseUrl = base()
        Cfg.apiKey = k
        if (Cfg.model.isBlank()) Cfg.model = "deepseek-flash"
        return true
    }

    private fun adopt(d: JSONObject) {
        val app = d.optJSONObject("app")
        val us = d.optJSONObject("user")
        val ak = d.optJSONObject("api_key")
        val ss = d.optJSONObject("session")
        Secret.put(K_KEY, ak?.optString("value").orEmpty())
        Secret.put(K_MASK, ak?.optString("masked").orEmpty())
        Secret.put(K_BASE, ak?.optString("base_url").orEmpty().ifBlank { BASE })
        Secret.put(K_TOKEN, ss?.optString("token").orEmpty())
        Secret.put(K_USER, us?.optString("username").orEmpty())
        Secret.put(K_PLAN, us?.optString("plan").orEmpty())
        val bal = us?.optDouble("balance", 0.0) ?: 0.0
        Secret.put(K_BAL, fmtMoney(bal))
        sync()
        if (app != null) android.util.Log.d("Vbai", "authorized by " + app.optString("name"))
    }

    private fun fmtMoney(v: Double): String = String.format(java.util.Locale.US, "%.2f", v)

    private fun occupied(): Boolean {
        val now = System.currentTimeMillis()
        if (busy) return true
        if (now - lastStartAt < START_GUARD_MS) {
            stage = "error"
            msg = tx(R.string.vb_s_guard, (START_GUARD_MS - (now - lastStartAt)) / 1000)
            return true
        }
        lastStartAt = now
        return false
    }

    private fun openBrowser(url: String) {
        if (url.isBlank()) return
        runCatching {
            App.self.startActivity(
                Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    @Volatile private var lastErr = ""

    private fun post(path: String, body: JSONObject): JSONObject? {
        var conn: HttpURLConnection? = null
        return try {
            conn =
                (URL(API + path).openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    connectTimeout = 12_000
                    readTimeout = 20_000
                    doOutput = true
                    setRequestProperty("Content-Type", "application/json")
                    setRequestProperty("Accept", "application/json")
                    setRequestProperty("User-Agent", "Baicodex-Android")
                }
            conn.outputStream.use { it.write(body.toString().toByteArray()) }
            val code = conn.responseCode
            val txt = runCatching {
                (if (code in 200..299) conn.inputStream else conn.errorStream)
                    ?.bufferedReader()
                    ?.use { it.readText() }
                    .orEmpty()
            }
                .getOrDefault("")
            val j = runCatching { JSONObject(txt) }.getOrNull()
            if (j == null) {
                lastErr =
                    when (code) {
                        429 -> tx(R.string.vb_s_429)
                        410 -> tx(R.string.vb_s_410)
                        else -> tx(R.string.vb_s_http, code)
                    }
                null
            } else {
                if (code !in 200..299 || !j.optBoolean("ok", false)) {
                    lastErr = j.optString("message").ifBlank { tx(R.string.vb_s_failhttp, code) }
                    null
                } else j
            }
        } catch (e: Exception) {
            lastErr = tx(R.string.vb_s_net, e.message ?: e.javaClass.simpleName)
            null
        } finally {
            runCatching { conn?.disconnect() }
        }
    }
}
