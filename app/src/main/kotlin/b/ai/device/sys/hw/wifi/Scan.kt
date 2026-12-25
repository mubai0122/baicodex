/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 09:10:00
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

internal data class WifiAp(
    val ssid: String,
    val bssid: String,
    val rssi: Int,
    val freq: Int,
    val sec: String,
)

private val ScanRow =
    Regex(
        """^\s*([0-9A-Fa-f]{2}(?::[0-9A-Fa-f]{2}){5})\s+(\d+)\s+(-?\d+)(?:\([^)]*\))?\s+([0-9.]+)\s+(.*)$""",
    )

internal fun parseScanTable(out: String): List<WifiAp> {
    val list = ArrayList<WifiAp>()
    for (raw in out.lineSequence()) {
        val m = ScanRow.find(raw) ?: continue
        val rest = m.groupValues[5]
        val cut = rest.indexOf('[')
        val ssid = (if (cut >= 0) rest.substring(0, cut) else rest).trim()

        if (ssid.isEmpty()) continue
        val flags = if (cut >= 0) rest.substring(cut) else ""
        val rssi = m.groupValues[3].toIntOrNull() ?: continue
        list.add(
            WifiAp(
                ssid = ssid,
                bssid = m.groupValues[1].lowercase(),
                rssi = rssi,
                freq = m.groupValues[2].toIntOrNull() ?: 0,
                sec = secOfFlags(flags),
            ),
        )
    }
    return list
}

internal fun secOfFlags(flags: String): String {
    val f = flags.uppercase()
    return when {
        f.contains("SAE") || f.contains("WPA3") -> "wpa3"
        f.contains("WPA2") || f.contains("RSN") || f.contains("WPA-PSK") || f.contains("WPA-") ->
            "wpa2"
        f.contains("WEP") -> "wep"
        f.contains("OWE") -> "owe"
        else -> "open"
    }
}

internal fun foldAps(rows: List<WifiAp>): List<WifiAp> {
    val best = LinkedHashMap<String, WifiAp>()
    for (r in rows) {
        val old = best[r.ssid]
        if (old == null || r.rssi > old.rssi) best[r.ssid] = r
    }
    return best.values.sortedByDescending { it.rssi }
}

internal fun shq(s: String): String = "'" + s.replace("'", "'\\''") + "'"

internal fun bandOf(freq: Int): String = if (freq >= 5000) "5G" else "2.4G"

object WifiScan {

    fun scan(limit: Int = 12): HwOut {
        val top = limit.coerceIn(1, 40)
        val start = Priv.exec("cmd wifi start-scan", 20_000L)

        runCatching { Thread.sleep(3000L) }
        val r = Priv.exec("cmd wifi list-scan-results", 20_000L)
        if (!r.ok) {
            return Log.fail(
                "扫描 WiFi",
                r.trail,
                r.res.out.trim().ifEmpty { if (start.ok) null else start.trail },
                "扫描需要 root 或 Shizuku；`cmd wifi` 在 Android 9 及以下不存在，可先 wifi_on 再试",
            )
        }
        val aps = foldAps(parseScanTable(r.res.out))
        if (aps.isEmpty()) {
            return Log.fail(
                "扫描 WiFi",
                "cmd wifi list-scan-results",
                "结果表里没有可用条目（start-scan 被限流或附近没有广播）",
                "等 5 秒再试；也可以先在系统 WLAN 页面手动刷新一次",
            )
        }
        val sb = StringBuilder("扫描到 ").append(aps.size).append(" 个 WiFi（按信号强弱）：")
        aps.take(top).forEachIndexed { i, ap ->
            sb.append('\n').append(i + 1).append(". ").append(ap.ssid)
            sb.append("  ").append(ap.rssi).append("dBm")
            sb.append("  ").append(ap.sec)
            sb.append("  ").append(bandOf(ap.freq))
            sb.append("  ").append(ap.bssid)
        }
        if (aps.size > top) sb.append("\n…其余 ").append(aps.size - top).append(" 个未列出")
        return HwOut(true, sb.toString())
    }
}
