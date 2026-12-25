/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw

import android.os.Build

data class HwOut(val ok: Boolean, val text: String) {
    companion object {
        fun ok(t: String): HwOut = HwOut(true, t)

        fun fail(t: String): HwOut = HwOut(false, t)
    }
}

enum class Path(val label: String) {
    API("应用内 API"),
    SETTINGS("WRITE_SETTINGS"),
    SHELL("Shell"),
    ROOT("root"),
    SHIZUKU("Shizuku"),
    INTENT("系统 Intent"),
}

object Log {

    fun device(): String {
        val rom = runCatching { Vendor.rom.label }.getOrDefault("通用")
        return "${Build.MANUFACTURER} ${Build.MODEL} / $rom / Android ${Build.VERSION.RELEASE}" +
            " (API ${Build.VERSION.SDK_INT})"
    }

    fun fail(title: String, path: String, cause: String?, hint: String? = null): HwOut {
        val sb = StringBuilder("失败：").append(title)
        sb.append("\n  设备：").append(device())
        sb.append("\n  路径：").append(path)
        val c = cause?.trim().orEmpty()
        if (c.isNotEmpty()) sb.append("\n  原因：").append(c.take(300))
        if (!hint.isNullOrBlank()) sb.append("\n  建议：").append(hint)
        return HwOut(false, sb.toString())
    }

    fun done(action: String, detail: String? = null): HwOut =
        HwOut(true, if (detail.isNullOrBlank()) action else "$action（$detail）")
}
