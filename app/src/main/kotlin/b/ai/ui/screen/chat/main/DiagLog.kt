/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main

import java.io.File

/**
 * Temporary on device diagnostics. Writes to a file instead of logcat because the provider
 * conversation logger floods the buffer.
 *
 * Writing is opt in: a marker file next to the log turns it on. A diagnostics sink that is always
 * live is a performance bug by itself, because appendText is a synchronous disk write and the
 * keyboard animation produces one call per frame.
 */
class DiagLog(private val file: File) {

/** True only when the marker file exists; resolved once so the hot path stays a field read */
    val enabled: Boolean = runCatching { marker().exists() }.getOrDefault(false)

    private fun marker(): File = File(file.parentFile, "chatview.on")

    /** Append one timestamped line; every failure is swallowed, diagnostics must never break the app */
    fun line(msg: String) {
        if (!enabled) return
        runCatching {
            file.appendText("${System.currentTimeMillis()} $msg\n")
        }//写文件
    }//line
}//诊断日志