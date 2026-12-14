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

/**
 * Hardware capability result type and the single place that builds failure logs.
 *
 * Every hardware action returns HwOut. A failure must answer four questions for
 * the user and for the next model turn: what was attempted, on which device,
 * through which path, and what the system actually said. Anything less turns a
 * vendor quirk into an unexplainable "failed".
 */
package b.ai.device.sys.hw

import android.os.Build

/** Result of one hardware action: ok plus the text the model will read back. */
data class HwOut(val ok: Boolean, val text: String) {
    companion object {
        fun ok(t: String): HwOut = HwOut(true, t)

        fun fail(t: String): HwOut = HwOut(false, t)
    }
} //action result

/** Which privilege layer an action actually used, so the log can name it. */
enum class Path(val label: String) {
    API("应用内 API"),
    SETTINGS("WRITE_SETTINGS"),
    SHELL("Shell"),
    ROOT("root"),
    SHIZUKU("Shizuku"),
    INTENT("系统 Intent")
} //privilege layer

/**
 * Failure log builder.
 *
 * Format is fixed on purpose: the first line names the action, then one line per
 * fact. The card in the chat UI collapses long tool output, and keeping each
 * fact on its own line means the visible head still carries the device and the
 * attempted path even after truncation.
 */
object Log {
    /** Human readable device identity: manufacturer + model + ROM + API level. */
    fun device(): String {
        val rom = runCatching { Vendor.rom.label }.getOrDefault("通用")
        return "${Build.MANUFACTURER} ${Build.MODEL} / $rom / Android ${Build.VERSION.RELEASE}" +
            " (API ${Build.VERSION.SDK_INT})"
    } //device identity

    /**
     * Build one failure report.
     *
     * @param title what the action was, written as a verb phrase in Chinese
     * @param path the layered trail actually attempted, joined with the arrow
     * @param cause raw exception message or command stderr; trimmed to keep the card readable
     * @param hint actionable suggestion shown last; omit when there is nothing useful to say
     */
    fun fail(title: String, path: String, cause: String?, hint: String? = null): HwOut {
        val sb = StringBuilder("失败：").append(title)
        sb.append("\n  设备：").append(device())
        sb.append("\n  路径：").append(path)
        val c = cause?.trim().orEmpty()
        if (c.isNotEmpty()) sb.append("\n  原因：").append(c.take(300))
        if (!hint.isNullOrBlank()) sb.append("\n  建议：").append(hint)
        return HwOut(false, sb.toString())
    } //failure report

    /** Short success header: keeps successful calls to one line when nothing else matters. */
    fun done(action: String, detail: String? = null): HwOut =
        HwOut(true, if (detail.isNullOrBlank()) action else "$action（$detail）") //success
} //failure log
