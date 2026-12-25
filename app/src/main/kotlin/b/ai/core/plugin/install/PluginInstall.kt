/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.plugin.install

import android.content.Context
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.plugin.skill.SkillPacks
import java.io.File
import java.util.zip.ZipInputStream
import org.json.JSONObject

object PluginInstall {
    private const val TMP = "plugin_tmp"
    private const val ENTRY_MAX = 2000
    private const val BYTES_MAX = 64L * 1024 * 1024

    data class Result(val ok: Boolean, val dir: File? = null, val msg: String = "")

    private fun tmpRoot(): File = Paths.dir(TMP)

    private fun safe(name: String): String {
        val s = name.trim().replace(Regex("[^\\w\\u4e00-\\u9fa5.-]+"), "_").trim('_', '.', '-')
        return (s.ifBlank { "plugin-" + System.currentTimeMillis().toString(36) }).take(48)
    }

    private fun freeName(root: File, base: String): String {
        var n = base
        var i = 1
        while (File(root, n).exists() && i < 999) {
            i++
            n = base + "-" + i
        }
        return n
    }

    fun install(
        ctx: Context,
        zip: File,
        hint: String,
        id: Int = 0,
        ver: String = "",
        replace: String = "",
    ): Result {
        val root = Paths.skillRoot()
        val tmp = File(tmpRoot(), "i" + System.currentTimeMillis().toString(36))
        var total = 0L
        var count = 0

        var aside: File? = null
        var oldDir: File? = null
        return try {
            tmp.mkdirs()
            ZipInputStream(zip.inputStream().buffered()).use { z ->
                while (true) {
                    val e = z.nextEntry ?: break
                    val raw = e.name.replace('\\', '/')
                    if (
                        raw.isBlank() ||
                            raw.startsWith("/") ||
                            Regex("(^|/)\\.\\.(/|$)").containsMatchIn(raw)
                    ) {
                        return Result(false, msg = "包内有非法路径：" + raw.take(40))
                    }
                    if (e.isDirectory) continue
                    if (++count > ENTRY_MAX) return Result(false, msg = "包内文件太多（上限 2000 个）")
                    val dst = File(tmp, raw)

                    if (!dst.canonicalPath.startsWith(tmp.canonicalPath + File.separator)) {
                        return Result(false, msg = "包内有非法路径：" + raw.take(40))
                    }
                    dst.parentFile?.mkdirs()
                    dst.outputStream().use { out ->
                        val buf = ByteArray(64 * 1024)
                        while (true) {
                            val n = z.read(buf)
                            if (n <= 0) break
                            total += n
                            if (total > BYTES_MAX) return Result(false, msg = "解压后体积过大，拒绝安装")
                            out.write(buf, 0, n)
                        }
                    }
                }
            }
            val packRoot =
                packRootOf(tmp) ?: return Result(false, msg = "包里没有 skill.json 或 SKILL.md，不是插件包")

            if (replace.isNotBlank()) {
                val od = File(root, replace)
                if (od.isDirectory) {
                    val bak = File(tmpRoot(), "o" + System.currentTimeMillis().toString(36))
                    if (!od.renameTo(bak)) {
                        return Result(false, msg = "旧版本正被占用，先关掉相关会话再更新")
                    }
                    oldDir = od
                    aside = bak
                }
            }
            val name =
                if (aside != null) replace else freeName(root, safe(dirNameOf(packRoot, hint)))
            val dst = File(root, name)
            if (!packRoot.renameTo(dst)) {

                packRoot.copyRecursively(dst, overwrite = true)
                packRoot.deleteRecursively()
            }
            aside?.deleteRecursively()
            SkillPacks.reload(ctx)
            if (id > 0) {
                markSave(id, name, ver, hint)
            }
            Result(true, dst, name)
        } catch (t: Throwable) {

            val od = oldDir
            val bak = aside
            if (od != null && bak != null && bak.isDirectory && !od.exists()) {
                runCatching { bak.renameTo(od) }
            }
            Result(false, msg = t.message?.take(80) ?: "解压失败")
        } finally {

            runCatching { tmp.deleteRecursively() }
        }
    }

    data class Mark(val id: Int, val dir: String, val ver: String, val name: String)

    fun marks(): List<Mark> {
        val raw = Cfg.plgInstalled
        if (raw.isBlank()) return emptyList()
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return emptyList()
        val out = ArrayList<Mark>()
        o.keys().forEach { k ->
            val n = k.toIntOrNull() ?: return@forEach
            val m = o.optJSONObject(k) ?: return@forEach
            val dir = m.optString("dir")
            if (dir.isNotBlank()) out.add(Mark(n, dir, m.optString("ver"), m.optString("name")))
        }
        return out
    }

    fun markSave(id: Int, dir: String, ver: String, name: String = "") {
        if (id <= 0) return
        val o = runCatching { JSONObject(Cfg.plgInstalled) }.getOrNull() ?: JSONObject()
        runCatching {
            o.put(id.toString(), JSONObject().put("dir", dir).put("ver", ver).put("name", name))
            Cfg.plgInstalled = o.toString()
        }
    }

    fun markDrop(id: Int) {
        val o = runCatching { JSONObject(Cfg.plgInstalled) }.getOrNull() ?: return
        if (!o.has(id.toString())) return
        o.remove(id.toString())
        Cfg.plgInstalled = o.toString()
    }

    fun remove(ctx: Context, id: Int, dir: String): Result {
        val root = Paths.skillRoot()
        val d = File(root, dir)

        if (dir.isNotBlank() && d.parentFile?.canonicalPath == root.canonicalPath && d.exists()) {
            if (!d.deleteRecursively()) return Result(false, msg = "删不掉，可能还在被占用")
        }
        markDrop(id)
        SkillPacks.reload(ctx)
        return Result(true, d, dir)
    }

    private fun packRootOf(tmp: File): File? {
        fun hasManifest(d: File) = File(d, "skill.json").isFile || File(d, "SKILL.md").isFile
        if (hasManifest(tmp)) return tmp
        val kids = tmp.listFiles()?.filter { it.isDirectory }.orEmpty()
        val one = kids.singleOrNull() ?: return null
        return if (hasManifest(one)) one else null
    }

    private fun dirNameOf(packRoot: File, hint: String): String {
        val jf = File(packRoot, "skill.json")
        if (jf.isFile) {
            runCatching {
                val o = JSONObject(jf.readText())
                val id = o.optString("id").trim()
                if (id.isNotEmpty()) return id
                val n = o.optString("name").trim()
                if (n.isNotEmpty()) return n
            }
        }
        val md = File(packRoot, "SKILL.md")
        if (md.isFile) {
            runCatching {
                md.useLines { lines ->
                    var i = 0
                    for (l in lines) {
                        if (i++ > 8) break
                        val t = l.trim()
                        if (t.startsWith("name:")) {
                            val v = t.removePrefix("name:").trim().trim('"', '\'')
                            if (v.isNotEmpty()) return v
                        }
                    }
                }
            }
        }
        return hint.ifBlank { packRoot.name }
    }
}
