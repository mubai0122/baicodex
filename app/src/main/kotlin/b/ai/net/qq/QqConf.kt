/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.qq

import b.ai.core.cfg.io.Store
import b.ai.core.cfg.secret.Secret
import org.json.JSONObject

/**
 * QQ 官方机器人配置：省下 appId 与开关，appSecret 只进加密库。
 *
 * 配置落在 files/configs/qqbot.json，密钥走 Secret（Vault 加密），
 * 所以导出配置文件或误分享时不会把 clientSecret 带出去。
 */
object QqConf {
    private const val FILE = "qqbot.json"

    /** 密钥名，跨版本固定，改名等于让老用户重新填一次密钥 */
    const val KEY_SECRET = "qqbot_app_secret"

    /** 一次配置快照；所有字段都有安全默认值，没配过也能 load 出来 */
    data class Cfg(
        val enabled: Boolean = false,
        val appId: String = "",
        val appSecret: String = "",
        val sandbox: Boolean = false,
        val markdown: Boolean = false,
        val c2cOn: Boolean = true,
        val groupOn: Boolean = true,
        val guildOn: Boolean = true,
        val timeoutMs: Int = 15_000
    )

    @Volatile
    private var cache: Cfg? = null

    /** 读配置；坏了就退回默认值，不让设置页崩掉 */
    fun load(): Cfg {
        cache?.let { return it }
        val raw = Store.read(FILE)
        val o = if (raw.isNullOrBlank()) null else runCatching { JSONObject(raw) }.getOrNull()
        var secret = Secret.get(KEY_SECRET).trim()
        //老版本可能把密钥写进过明文 JSON，读到就搬进加密库并抹掉明文
        val legacy = o?.optString("appSecret")?.trim().orEmpty()
        if (secret.isEmpty() && legacy.isNotEmpty()) {
            secret = legacy
            Secret.put(KEY_SECRET, secret)
            runCatching {
                val clean = JSONObject(o.toString()).apply { remove("appSecret") }
                Store.write(FILE, clean.toString())
            }
        }
        val c = Cfg(
            enabled = o?.optBoolean("enabled", false) ?: false,
            appId = o?.optString("appId")?.trim().orEmpty(),
            appSecret = secret,
            sandbox = o?.optBoolean("sandbox", false) ?: false,
            markdown = o?.optBoolean("markdown", false) ?: false,
            c2cOn = o?.optBoolean("c2cOn", true) ?: true,
            groupOn = o?.optBoolean("groupOn", true) ?: true,
            guildOn = o?.optBoolean("guildOn", true) ?: true,
            timeoutMs = o?.optInt("timeoutMs", 15_000) ?: 15_000
        ).let { it.copy(timeoutMs = it.timeoutMs.coerceIn(3_000, 60_000)) }
        cache = c
        return c
    }

    /** 写配置；返回空串表示成功，否则是给人看的失败原因 */
    fun save(c: Cfg): String {
        if (c.appId.isNotBlank() || c.appSecret.isNotBlank()) {
            val why = check(c.appId, c.appSecret)
            if (why.isNotEmpty()) return why
        }
        Secret.put(KEY_SECRET, c.appSecret.trim())
        val o = JSONObject()
            .put("enabled", c.enabled)
            .put("appId", c.appId.trim())
            .put("sandbox", c.sandbox)
            .put("markdown", c.markdown)
            .put("c2cOn", c.c2cOn)
            .put("groupOn", c.groupOn)
            .put("guildOn", c.guildOn)
            .put("timeoutMs", c.timeoutMs.coerceIn(3_000, 60_000))
        if (!Store.write(FILE, o.toString())) return "配置写不进磁盘"
        cache = null
        return ""
    }

    /** 是否具备调接口的最小条件：填了 appId 与密钥并打开开关 */
    fun ready(): Boolean = load().let { it.enabled && it.appId.isNotBlank() && it.appSecret.isNotBlank() }

    /** 校验 appId 与密钥格式，空串表示通过 */
    fun check(appId: String, appSecret: String): String {
        val id = appId.trim()
        if (id.isEmpty()) return "appId 没填：在 QQ 开放平台 → 机器人 → 开发设置里复制 AppID"
        if (id.length !in 5..32 || !id.all { it.isDigit() }) return "appId 只应该是 5~32 位数字"
        val s = appSecret.trim()
        if (s.isEmpty()) return "appSecret 没填：和 appId 在同一个页面，点「生成」后复制"
        if (s.length !in 16..128) return "appSecret 长度不对，应该是一串 16 位以上的字母数字"
        if (s.any { it.isWhitespace() }) return "appSecret 里不能有空格或换行"
        return ""
    }
}