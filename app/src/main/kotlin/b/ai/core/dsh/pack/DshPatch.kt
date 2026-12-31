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

package b.ai.core.dsh.pack

import b.ai.device.shell.local.Linux
import b.ai.device.shell.local.ShellResult
import java.io.File
import b.ai.core.dsh.sdk.DshFile

data class PatchState(
    val inserts: LinkedHashMap<String, String> = LinkedHashMap(),
    val disabled: LinkedHashMap<String, Boolean> = LinkedHashMap(),
) {

    fun isDisabled(id: String): Boolean = disabled[id] == true
}

object DshPatch {

    fun read(file: File): PatchState {
        val st = PatchState()
        val text = DshFile.readText(file) ?: return st
        var id: String? = null
        var name: String? = null
        var disabled: Boolean? = null
        var inInsert = false

        fun flush() {
            val pid = id ?: return
            if (inInsert && name != null) st.inserts[pid] = name!!
            disabled?.let { st.disabled[pid] = it }
            id = null
            name = null
            disabled = null
        }

        text.lineSequence().forEach { raw ->
            val t = raw.trim()
            if (t.isEmpty() || t.startsWith("#")) return@forEach
            if (t == "- insert:") {
                flush()
                inInsert = true
                return@forEach
            }
            if (t.startsWith("- ")) {

                flush()
                inInsert = false
                val body = t.removePrefix("- ").trim()
                if (body.startsWith("id:")) id = unquote(body.removePrefix("id:").trim())
                return@forEach
            }
            when {
                t.startsWith("id:") && id == null -> id = unquote(t.removePrefix("id:").trim())
                t.startsWith("name:") -> name = unquote(t.removePrefix("name:").trim())
                t.startsWith("disabled:") ->
                    disabled = t.removePrefix("disabled:").trim().startsWith("true")
                else -> Unit
            }
        }
        flush()
        return st
    }

    fun write(file: File, st: PatchState): Result<Unit> = runCatching {
        val sb = StringBuilder()
        sb.appendLine("# 由 Baicodex 插件页维护：dsh profile 的用户 patch 层。")
        sb.appendLine("# insert = 新装插件装载行；- id + disabled = 对既有行的定向开关。")
        sb.appendLine("# 手改也安全：loader 按 id 匹配，最后写入者生效。")
        if (st.inserts.isEmpty() && st.disabled.isEmpty()) {
            sb.appendLine("[]")
        } else {
            if (st.inserts.isNotEmpty()) {
                sb.appendLine("- insert:")
                st.inserts.forEach { (id, name) ->
                    sb.appendLine("    - id: $id")
                    sb.appendLine("      name: '$name'")

                    if (st.isDisabled(id)) sb.appendLine("      disabled: true")
                }
            }
            st.disabled.forEach { (id, off) ->
                if (!off) return@forEach
                if (st.inserts.containsKey(id)) return@forEach
                sb.appendLine("- id: $id")
                sb.appendLine("  disabled: true")
            }
        }

        val body = sb.toString()

        val root = Linux.rootfs.absolutePath
        val rel = file.absolutePath.removePrefix(root).removePrefix("/")
        val r =
            if (rel.isNotEmpty() && rel != file.absolutePath) Linux.writeGuest(rel, body)
            else ShellResult(-1, "路径不在 rootfs 内：${file.absolutePath}")
        if (!r.ok) throw IllegalStateException("写 cordis.patch.yml 失败：${r.out.take(200)}")
    }

    fun setEnabled(file: File, id: String, enabled: Boolean): Result<Unit> = runCatching {
        val st = read(file)
        if (enabled) st.disabled.remove(id) else st.disabled[id] = true
        write(file, st).getOrThrow()
    }

    fun addInsert(file: File, pkg: String): Result<String> = runCatching {
        val st = read(file)
        val base = pkg.substringAfter("/", pkg).replace(Regex("[^a-zA-Z0-9._-]"), "-")
        var id = base
        var n = 2
        while (st.inserts.containsKey(id) && st.inserts[id] != pkg) id = "$base-$n".also { n++ }
        st.inserts[id] = pkg
        write(file, st).getOrThrow()
        id
    }

    fun removeInsert(file: File, id: String): Result<Unit> = runCatching {
        val st = read(file)
        st.inserts.remove(id)
        st.disabled.remove(id)
        write(file, st).getOrThrow()
    }

    private fun unquote(s: String): String = s.removeSurrounding("'").removeSurrounding("\"").trim()
}
