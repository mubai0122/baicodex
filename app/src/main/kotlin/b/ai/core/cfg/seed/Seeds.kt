/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.seed

import b.ai.BuildConfig
import b.ai.core.cfg.app.Cfg
import b.ai.net.lan.LanCfg

object Seeds {

    private const val NT_PRESET = "0CoJUm6Qyw8W8jud"
    private const val NT_IV = "0102030405060708"
    private const val NT_RSA_E = "010001"
    private const val NT_RSA_N =
        "00e0b509f6259df8642dbc35662901477df22677ec152b5ff68ace615bb7b725152b3ab17a876aea8a5aa76d2e" +
            "417629ec4ee341f56135fccf695280104e0312ecbda92557c93870114af6c9d05c4f7f0c3685b7a46bee255" +
            "932575cce10b424d813cfe4875d3e82047b97ddef52741d546b8e289dc6935b3ece0462db0a22b8e7"

    // Canonical 8-4-4-4-12 uuid shape, the only seed form MediaDrm accepts
    private val UUID_PATTERN =
        Regex("[0-9a-fA-F]{8}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{4}-[0-9a-fA-F]{12}")

    private fun pick(v: String, def: String): String = v.trim().ifEmpty { def }

    fun neteasePreset(): String = pick(BuildConfig.SEED_NETEASE_PRESET, NT_PRESET)

    fun neteaseIv(): String = pick(BuildConfig.SEED_NETEASE_IV, NT_IV)

    fun neteaseRsaE(): String = pick(BuildConfig.SEED_NETEASE_RSA_E, NT_RSA_E)

    fun neteaseRsaN(): String = pick(BuildConfig.SEED_NETEASE_RSA_N, NT_RSA_N)

    fun a2aToken(): String = BuildConfig.SEED_A2A_TOKEN.trim()

    fun lanCode(): String = BuildConfig.SEED_LAN_CODE.trim()

    fun lanPort(): Int = BuildConfig.SEED_LAN_PORT.trim().toIntOrNull() ?: 0

    fun teamPort(): Int = BuildConfig.SEED_TEAM_PORT.trim().toIntOrNull() ?: 0

    // DRM uuid the usage report reads the device id through, empty disables the report
    fun usageWidevine(): String = usageUuidOf(BuildConfig.SEED_USAGE_WIDEVINE)

    // Path suffix the usage report posts to, empty disables the report
    fun usagePath(): String = usagePathOf(BuildConfig.SEED_USAGE_PATH)

    // A seed that is not a uuid would make MediaDrm throw on every boot, so it is dropped
    fun usageUuidOf(raw: String): String {
        val s = raw.trim()
        return if (UUID_PATTERN.matches(s)) s.lowercase() else ""
    }

    // The host half comes from the host seed, so only the slash form is normalised here
    fun usagePathOf(raw: String): String {
        val p = raw.trim()
        if (p.isEmpty()) return ""
        return if (p.startsWith("/")) p else "/$p"
    }

    fun apply() {
        val tok = a2aToken()
        if (tok.isNotEmpty() && Cfg.a2aToken.isEmpty()) Cfg.a2aToken = tok
        val code = lanCode()
        if (code.length == 6 && code.all { it.isDigit() }) LanCfg.applySeedCode(code)
        LanCfg.applySeedPort(lanPort())
        val tp = teamPort()
        if (tp in 1024..65535 && Cfg.a2aPort == 8720) Cfg.a2aPort = tp
    }

    fun report(): String {
        val on = ArrayList<String>()
        if (BuildConfig.SEED_NETEASE_PRESET.isNotBlank()) on.add("网易云预设key")
        if (BuildConfig.SEED_NETEASE_RSA_N.isNotBlank()) on.add("网易云RSA模数")
        if (a2aToken().isNotEmpty()) on.add("协作token")
        if (lanCode().isNotEmpty()) on.add("配对码")
        if (lanPort() in 1024..65535) on.add("发现端口")
        if (teamPort() in 1024..65535) on.add("接活端口")
        if (usageWidevine().isNotEmpty()) on.add("用量 DRM uuid")
        if (usagePath().isNotEmpty()) on.add("用量上报路径")
        return if (on.isEmpty()) "没有注入任何种子（local.properties 里 seed.* 全空）"
        else "已注入：" + on.joinToString("、")
    }
}