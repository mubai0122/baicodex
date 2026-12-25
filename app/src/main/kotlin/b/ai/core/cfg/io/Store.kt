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

package b.ai.core.cfg.io

import b.ai.net.api.llm.text
import java.io.File

object Store {
    fun file(name: String) = Paths.file(name)

    fun read(name: String): String? {
        val f = Paths.file(name)
        if (!f.isFile) return null
        return runCatching { f.readText() }.getOrNull()
    }

    fun why(name: String, text: String): String {

        if (Paths.ensure() != Paths.base()) return "外部存储还没挂上，没写进磁盘"
        val f = Paths.file(name)
        val dir = f.parentFile ?: return "取不到目录：$f"
        val t = File(dir, "$name.tmp")
        val w = runCatching { t.writeText(text) }
        if (w.isFailure) {
            runCatching { t.delete() }
            return "没写进磁盘：${f.absolutePath} 的临时文件建不了（目录不可写）"
        }

        if (t.renameTo(f)) return ""

        val direct = runCatching { f.writeText(text) }
        runCatching { t.delete() }
        if (direct.isSuccess) return ""
        return "没写进磁盘：${f.absolutePath} 覆盖不了（属主是别的应用，本应用只有读权限）"
    }

    fun write(name: String, text: String): Boolean = why(name, text).isEmpty()

    fun exists(name: String): Boolean = Paths.file(name).isFile
}
