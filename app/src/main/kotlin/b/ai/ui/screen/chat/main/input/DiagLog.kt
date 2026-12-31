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

package b.ai.ui.screen.chat.main.input

import java.io.File

class DiagLog(private val file: File) {

    val enabled: Boolean = runCatching { marker().exists() }.getOrDefault(false)

    private fun marker(): File = File(file.parentFile, "chatview.on")

    fun line(msg: String) {
        if (!enabled) return
        runCatching {
            file.appendText("${System.currentTimeMillis()} $msg\n")
        }
    }
}
