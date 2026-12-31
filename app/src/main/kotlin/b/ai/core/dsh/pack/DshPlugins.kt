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
import java.io.File
import b.ai.core.dsh.sdk.DshFile

data class DshPlugin(
    val id: String,
    val name: String,
    val bundle: String,
    val disabled: Boolean,
    val condition: String? = null,
) {

    val short: String
        get() = if (name.startsWith("@")) name.substringAfter("/", name) else name

    val kind: String
        get() =
            when {
                short.startsWith("dsh-tool-") || short == "dsh-tools" -> "tool"
                short.startsWith("dsh-skill") -> "skill"
                short.startsWith("dsh-mcp") -> "mcp"
                short.startsWith("dsh-web") or short.contains("web-") -> "web"
                short.startsWith("dsh-command") || short == "dsh-commands" -> "cmd"
                short.contains("office") -> "office"
                short.startsWith("dsh-subagent") || short.contains("agent") -> "agent"
                else -> "core"
            }

    val capable: Boolean
        get() = kind != "core"
}

object DshPlugins {

    const val PROFILE = "sdk"

    private const val DSH_HOME = "/root/.dsh"
    private const val BUNDLE_ROOT = "/opt/node24/lib/node_modules/@deepseek-ai"

    private const val BUNDLE_ROOT_ALT =
        "/opt/node24/lib/node_modules/@deepseek-ai/dsh/node_modules/@deepseek-ai"

    private fun profileDirAbs(): File = Linux.inside("$DSH_HOME/profiles/$PROFILE")

    fun patchFile(): File = File(profileDirAbs(), "cordis.patch.yml")

    fun ready(): Boolean = DshFile.isFile(File(profileDirAbs(), "package.json"))

    fun list(): Result<List<DshPlugin>> = runCatching {
        val dir = profileDirAbs()
        val pkgFile = File(dir, "package.json")

        val pkgText =
            DshFile.readText(pkgFile)
                ?: throw IllegalStateException(
                    "读不到 $DSH_HOME/profiles/$PROFILE/package.json（权限或文件缺失）",
                )

        val bundles = parseBundles(pkgText)
        if (bundles.isEmpty()) throw IllegalStateException("profile 里没有 dsh.profile.bundles，无法展开插件")

        val rows = LinkedHashMap<String, DshPlugin>()
        bundles.forEach { full ->
            val shortName = full.substringAfter("/", full)
            val text = readPatchOfBundle(shortName)
            if (text == null) return@forEach
            parsePatch(text, shortName, rows)
        }

        DshFile.readText(patchFile())?.let { parsePatch(it, "user", rows) }

        rows.values.toList()
    }

    fun setEnabled(id: String, enabled: Boolean): Result<Unit> =
        if (id.isBlank()) Result.failure(IllegalArgumentException("插件 id 为空"))
        else DshPatch.setEnabled(patchFile(), id, enabled)

    fun uninstall(id: String): Result<Unit> =
        if (id.isBlank()) Result.failure(IllegalArgumentException("插件 id 为空"))
        else DshPatch.removeInsert(patchFile(), id)

    private fun parseBundles(json: String): List<String> {
        val key = "\"bundles\""
        val at = json.indexOf(key)
        if (at < 0) return emptyList()
        val open = json.indexOf('[', at)
        val close = json.indexOf(']', open + 1)
        if (open < 0 || close < 0) return emptyList()
        return json
            .substring(open + 1, close)
            .split(',')
            .map { it.trim().trim('"').trim() }
            .filter { it.isNotBlank() }
    }

    private fun readPatchOfBundle(shortName: String): String? {
        listOf(
                "$BUNDLE_ROOT/$shortName/cordis.patch.yml",
                "$BUNDLE_ROOT_ALT/$shortName/cordis.patch.yml",
            )
            .forEach { rel ->
                val f = Linux.inside(rel)
                if (DshFile.isFile(f)) return DshFile.readText(f)
            }
        return null
    }

    private fun parsePatch(text: String, bundle: String, rows: LinkedHashMap<String, DshPlugin>) {
        var id: String? = null
        var name: String? = null
        var disabled: Boolean? = null
        var cond: String? = null

        fun flush() {
            val pid = id ?: return
            val prev = rows[pid]
            rows[pid] =
                DshPlugin(
                    id = pid,
                    name = name ?: prev?.name ?: "",
                    bundle = prev?.bundle ?: bundle,
                    disabled = disabled ?: prev?.disabled ?: false,
                    condition = cond ?: prev?.condition,
                )
            id = null
            name = null
            disabled = null
            cond = null
        }

        text.lineSequence().forEach { raw ->
            val t = raw.trim()
            if (t.isEmpty() || t.startsWith("#")) return@forEach
            if (t.startsWith("- ")) {

                flush()
                val body = t.removePrefix("- ").trim()
                if (body.startsWith("id:")) id = unquote(body.removePrefix("id:").trim())

                return@forEach
            }

            when {
                t.startsWith("id:") && id == null -> id = unquote(t.removePrefix("id:").trim())
                t.startsWith("name:") -> name = unquote(t.removePrefix("name:").trim())
                t.startsWith("disabled:") -> {
                    val v = t.removePrefix("disabled:").trim()
                    if (v.startsWith("!!js")) {

                        cond = unquote(v.removePrefix("!!js").trim())
                        disabled = false
                    } else {
                        disabled = v.startsWith("true")
                    }
                }
                else -> Unit
            }
        }
        flush()
    }

    private fun unquote(s: String): String = s.removeSurrounding("'").removeSurrounding("\"").trim()
}
