/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mi

import b.ai.BuildConfig
import b.ai.core.cfg.io.Store
import b.ai.core.cfg.secret.Secret
import org.json.JSONObject

object MiConf {
    private const val FILE = "miot_conf.json"
    private const val K_CID = "miot_client_id"

    class Cfg(
        val clientId: String,
        val redirect: String,
        val region: String,
        val lanFirst: Boolean,
        val timeoutMs: Int,
    )

    @Volatile private var cache: Cfg? = null

    fun load(): Cfg {
        cache?.let {
            return it
        }
        val raw = Store.read(FILE)
        val o = if (raw.isNullOrBlank()) null else runCatching { JSONObject(raw) }.getOrNull()
        var cid = Secret.get(K_CID).trim()
        if (cid.isEmpty()) {
            val legacy = o?.optString("clientId")?.trim().orEmpty()
            if (legacy.isNotEmpty()) {
                cid = legacy
                Secret.put(K_CID, cid)
                o?.remove("clientId")
                o?.let { Store.write(FILE, it.toString()) }
            }
        }
        if (cid.isEmpty()) {
            val seed = BuildConfig.MIOT_CLIENT_ID.trim()
            if (seed.isNotEmpty()) {
                cid = seed
                Secret.put(K_CID, cid)
            }
        }
        val c =
            Cfg(
                clientId = cid,
                redirect =
                    o?.optString("redirect")
                        ?.trim()
                        .orEmpty()
                        .ifEmpty { BuildConfig.MIOT_REDIRECT.trim() }
                        .ifEmpty { DEF_REDIRECT },
                region =
                    o?.optString("region")
                        ?.trim()
                        .orEmpty()
                        .ifEmpty { BuildConfig.MIOT_REGION.trim() }
                        .ifEmpty { DEF_REGION },
                lanFirst = o?.optBoolean("lanFirst", true) ?: true,
                timeoutMs = o?.optInt("timeoutMs", 4000) ?: 4000,
            )
        cache = c
        return c
    }

    fun save(c: Cfg): String {
        if (c.clientId.isNotBlank()) {
            val why = check(c.clientId, c.redirect, c.region)
            if (why.isNotEmpty()) return why
        }
        Secret.put(K_CID, c.clientId.trim())
        val o =
            JSONObject()
                .put("redirect", c.redirect.trim())
                .put("region", c.region.trim().ifEmpty { DEF_REGION })
                .put("lanFirst", c.lanFirst)
                .put("timeoutMs", c.timeoutMs)
        if (!Store.write(FILE, o.toString())) return "配置写不进磁盘"
        cache = null
        return ""
    }

    fun region(): String = load().region

    fun clientId(): String = load().clientId

    fun redirect(): String = load().redirect

    fun timeout(): Int = load().timeoutMs.coerceIn(1000, 20000)

    fun ready(): Boolean = clientId().isNotEmpty()

    fun check(clientId: String, redirect: String, region: String): String {
        val id = clientId.trim()
        if (id.isEmpty()) return "client_id 没填：需要你自己申请的应用身份，不能借用别人的"
        if (id.length !in 6..32 || !id.all { it.isDigit() }) return "client_id 只应该是 6~32 位数字"
        if (!redirect.startsWith("http://") && !redirect.startsWith("https://"))
            return "回调地址必须以 http:// 或 https:// 开头"
        val r = region.trim()
        if (r.isEmpty()) return "区域没填，国内填 cn"
        if (r.length > 10 || !r.all { it.isLowerCase() || it.isDigit() })
            return "区域只能是 cn / de / i2 / ru / sg / us 这类小写短码"
        return ""
    }

    const val DEF_REGION = "cn"
    const val DEF_REDIRECT = "https://localhost/miot/auth"
}
