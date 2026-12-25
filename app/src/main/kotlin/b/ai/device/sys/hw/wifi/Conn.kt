/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 09:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.wifi

import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

internal data class ConnectCheck(val connected: String?, val failed: String, val raw: String)

internal val WIFI_SECS = listOf("open", "owe", "wpa2", "wpa3", "wep")

internal fun parseWifiStatus(out: String): ConnectCheck {
    var ssid: String? = null
    var failed = ""
    for (raw in out.lineSequence()) {
        val line = raw.trim()
        if (line.startsWith("Wifi is connected to")) {
            ssid = line.removePrefix("Wifi is connected to").trim().trim('"')
        }

        if (line.startsWith("Last failed:") || line.startsWith("Connect failed")) failed = line
    }
    return ConnectCheck(ssid, failed, out.trim())
}

internal fun passOk(sec: String, pass: String): Boolean =
    when (sec) {
        "open",
        "owe" -> pass.isEmpty()
        "wpa2",
        "wpa3" -> pass.length in 8..63 || pass.length == 64
        "wep" -> pass.isNotEmpty()
        else -> false
    }

object WifiConnect {

    fun join(ssid: String, pass: String, sec: String = ""): HwOut {
        val name = ssid.trim()
        if (name.isEmpty()) {
            return Log.fail("连接 WiFi", "参数校验", "ssid 为空", "先 wifi_scan 拿到准确的 SSID 再连")
        }
        val security = sec.trim().lowercase().ifEmpty { inferSec(name) }
        if (security !in WIFI_SECS) {
            return Log.fail(
                "连接 WiFi",
                "参数校验",
                "security=$sec 不在支持清单里",
                "可用：" + WIFI_SECS.joinToString(" / ") + "；不填则按最近一次扫描结果推断",
            )
        }
        if (!passOk(security, pass)) {
            return Log.fail(
                "连接 WiFi",
                "参数校验",
                "$security 网络的密码长度不合法（当前 ${pass.length} 位）",
                "wpa2 / wpa3 需要 8 到 63 位；open 与 owe 不带密码；wep 需要非空",
            )
        }
        if (!radioReady()) {
            return Log.fail(
                "连接 WiFi",
                "WifiManager.isWifiEnabled=false",
                "WiFi 处于关闭状态",
                "先调 wifi_on 打开 WiFi 再连接",
            )
        }
        val cmd = buildString {
            append("cmd wifi connect-network ").append(shq(name)).append(' ').append(security)
            if (pass.isNotEmpty()) append(' ').append(shq(pass))
        }
        val r = Priv.exec(cmd, 30_000L)
        if (!r.ok) {
            return Log.fail(
                "连接 WiFi",
                r.trail,
                r.res.out.trim().ifEmpty { "命令退出码 ${r.res.code}" },
                "连接需要 root 或 Shizuku；Android 13 起的 ROM 可能要求定位权限已开",
            )
        }

        var check = ConnectCheck(null, "", "")
        repeat(9) {
            runCatching { Thread.sleep(1000L) }
            val s = Priv.exec("cmd wifi status", 15_000L)
            check = parseWifiStatus(s.res.out)
            if (check.connected == name) return Log.done("已连接 WiFi「$name」", "security=$security")
        }
        val why =
            when {
                check.failed.isNotEmpty() -> check.failed
                check.connected != null && check.connected != name -> "当前连在「${check.connected}」上"
                else -> "命令返回成功但状态里没有出现该 SSID"
            }
        return Log.fail(
            "连接 WiFi",
            "cmd wifi connect-network -> cmd wifi status 校验",
            why,
            "密码或加密方式不对时会静默失败；用 wifi_scan 核对 security 后再试，必要时先在系统 WLAN 页面确认能连",
        )
    }

    private fun inferSec(ssid: String): String {
        val r = Priv.exec("cmd wifi list-scan-results", 20_000L)
        if (!r.ok) return ""
        return parseScanTable(r.res.out).firstOrNull { it.ssid == ssid }?.sec.orEmpty()
    }

    private fun radioReady(): Boolean = BaseWifi().radioOnNow()
}
