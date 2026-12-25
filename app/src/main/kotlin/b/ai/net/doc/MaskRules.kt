/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.doc

import android.util.Log
import b.ai.core.cfg.app.Bai
import b.ai.core.cfg.app.Cfg
import b.ai.native.security.Mask
import b.ai.native.security.Vault
import b.ai.net.api.llm.text
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

object MaskRules {
    private const val TAG = "bai.mask.rules"

    private const val RULES = "rules"

    private const val STAMP = "stamp"

    private const val TTL = 24 * 3600_000L

    fun sync(force: Boolean = false): Boolean {
        if (!Cfg.maskOut && !force) return false
        val now = System.currentTimeMillis()
        val last = Vault.get(STAMP, Vault.MASK).toLongOrNull() ?: 0L
        if (!force && now - last < TTL) return true
        val body = pull() ?: return false
        Vault.put(RULES, body, Vault.MASK)
        Vault.put(STAMP, now.toString(), Vault.MASK)
        if (!Mask.install(body)) {
            Log.w(TAG, "服务端规则装载失败，继续用上一份")
            return false
        }
        return true
    }

    private fun pull(): String? {
        val conn =
            (URL(Bai.api("/api/secure/mask.php")).openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 8000
                readTimeout = 8000
                setRequestProperty("Accept", "application/json")
            }
        return try {
            if (conn.responseCode != 200) return null
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            val root = JSONObject(text)
            if (root.optInt("code") != 200) return null
            val rules = root.optJSONObject("data")?.optString("rules").orEmpty().trim()
            if (rules.indexOf('=') < 0) null else rules
        } catch (e: Exception) {
            Log.w(TAG, "规则拉取失败: ${e.message}")
            null
        } finally {
            conn.disconnect()
        }
    }
}
