/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.sdk

import b.ai.device.shell.local.Linux
import java.io.File

object DshFile {

    private fun q(s: String): String = "'" + s.replace("'", "'\\''") + "'"

    fun readText(file: File): String? {
        runCatching {
            return file.readText()
        }
        val r = Linux.run("cat ${q(file.absolutePath)}", 15_000L)
        return if (r.ok && r.out.isNotEmpty()) r.out else null
    }

    fun isFile(file: File): Boolean {
        if (runCatching { file.isFile }.getOrDefault(false)) return true
        val r = Linux.run("test -f ${q(file.absolutePath)} && echo YES", 10_000L)
        return r.out.contains("YES")
    }
}
