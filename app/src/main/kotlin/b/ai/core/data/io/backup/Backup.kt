/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io.backup

import android.content.Context
import b.ai.core.cfg.io.Paths
import b.ai.core.cfg.io.Prefs
import b.ai.core.data.db.Repo
import java.io.BufferedOutputStream
import java.io.File
import java.io.InputStream
import java.io.OutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import b.ai.core.data.io.store.Layout

object Backup {
    private const val RESTORE = "restore"
    private const val CFG_JSON = "bai_cfg.json"
    private const val CFG_XML = "bai_cfg.xml"
    // External trees that never enter a backup: local models, logs and crash dumps are huge
    // and carry no state the user cannot regenerate, config holds derived share archives
    private val EXT_SKIP = setOf("models", "logs", "crash", "crashlog", "config")
    // Private trees that live beside the workspace and are skipped for the same reason
    private val USER_SKIP = setOf("linux")
    // Private trees staged under the restore dir and copied over the live dirs on apply
    private val TREES = listOf("img", "petstore", "kernel", "user", "statistics")
    private fun dbFile(ctx: Context) = ctx.getDatabasePath("bai.db")

    private fun statFile(ctx: Context) = ctx.getDatabasePath("bai_stat.db")

    private fun prefsDir(ctx: Context) = File(Layout.dir(ctx, Layout.PREFS), Prefs.MAIN)

    private fun restoreDir(ctx: Context) = Layout.dir(ctx, Layout.COMPRESS + "/" + RESTORE)

    fun pending(ctx: Context): Boolean = runCatching {
        restoreDir(ctx).listFiles()?.isNotEmpty() == true
    }
        .getOrDefault(false)

    fun export(
        ctx: Context,
        out: OutputStream,
        includeVault: Boolean = false,
        onLog: (String) -> Unit = {},
        box: CfgBox.Opts? = null,
    ): Boolean = runCatching {
        Repo.checkpoint()
        Prefs.flushAll()
        val tmp = File(Layout.dir(ctx, Layout.COMPRESS), "export.tmp")
        ZipOutputStream(BufferedOutputStream(tmp.outputStream())).use { z ->
            fun put(name: String, f: File) {
                if (!f.isFile) return
                f.inputStream().use { ins ->
                    z.putNextEntry(ZipEntry(name))
                    ins.copyTo(z)
                }
                z.closeEntry()
                onLog("+ $name ${f.length() / 1024}K")
            }
            // Depth first walk of one tree, top level names in skipTop stay out of the archive
            fun walk(root: File, prefix: String, skipTop: Set<String>) {
                root.listFiles()?.sortedBy { it.name }?.forEach { f ->
                    if (f.isDirectory) {
                        if (f.parentFile == root && f.name in skipTop) {
                            onLog("- skip $prefix${f.name}/")
                            return@forEach
                        }
                        walk(f, "$prefix${f.name}/", emptySet())
                    } else if (f.isFile) {
                        put("$prefix${f.name}", f)
                    }
                }
            }
            put("bai.db", dbFile(ctx))
            put("bai_stat.db", statFile(ctx))
            prefsDir(ctx)
                .listFiles()
                ?.filter { it.isFile && it.name.endsWith(".json") }
                ?.sortedBy { it.name }
                ?.forEach { put("prefs/" + it.name, it) }
            // External root carries both files and trees, models, logs and crash dumps are skipped
            walk(Paths.base(), "baicode/", EXT_SKIP)
            // Private trees owned by the app, walked whole so nested state comes along
            walk(Layout.dir(ctx, Layout.IMG), "img/", setOf("avatars"))
            walk(File(ctx.filesDir, "petstore"), "petstore/", emptySet())
            walk(Layout.dir(ctx, Layout.KERNEL), "kernel/", emptySet())
            walk(Layout.dir(ctx, Layout.USER), "user/", USER_SKIP)
            walk(Layout.dir(ctx, Layout.STAT), "statistics/", emptySet())
            Layout.dir(ctx, Layout.AVATAR)
                .listFiles()
                ?.filter { it.isFile }
                ?.forEach {
                    put("avatars/" + it.name, it)
                }
            if (includeVault) {
                var n = 0
                Layout.dir(ctx, Layout.CFG)
                    .listFiles()
                    ?.filter { it.isFile && it.name.endsWith(".baicodex") }
                    ?.sortedBy { it.name }
                    ?.forEach { f ->
                        put("vault/" + f.name, f)
                        n++
                    }
                onLog("加密配置 $n 个")
            }
        }
        onLog("打包完成 ${tmp.length() / 1024}K")
        try {
            // The guarded container is only used when the user turned a gate on
            if (box != null && box.any) {
                if (!CfgBox.seal(tmp, out, box)) {
                    onLog("加密失败：容器写入出错")
                    return@runCatching false
                }
                onLog("已加密并加固")
            } else {
                BackupCrypt.seal(tmp, out)
                onLog("已加密")
            }
        } finally {
            tmp.delete()
        }
        true
    }
        .getOrDefault(false)

    private fun isZip(f: File): Boolean = runCatching {
        if (f.length() < 4) return false
        val h = ByteArray(4)
        f.inputStream().use { it.read(h) }
        h[0] == 0x50.toByte() &&
            h[1] == 0x4B.toByte() &&
            h[2] == 0x03.toByte() &&
            h[3] == 0x04.toByte()
    }
        .getOrDefault(false)

    // Copies the picked file into the compress dir so the box header can be probed up front
    fun stageRaw(ctx: Context, ins: InputStream): File? = runCatching {
        val raw = File(Layout.dir(ctx, Layout.COMPRESS), "import.tmp")
        raw.outputStream().use { ins.copyTo(it) }
        raw
    }
        .getOrNull()

    fun stageImport(
        ctx: Context,
        ins: InputStream,
        onLog: (String) -> Unit = {},
        pass: String = "",
        raw: File? = null,
    ): Boolean =
        runCatching {
            val dir = restoreDir(ctx)
            dir.listFiles()?.forEach { runCatching { it.deleteRecursively() } }
            val staged = raw ?: stageRaw(ctx, ins) ?: return false
            val zip =
                when {
                    CfgBox.isBox(staged) -> {
                        val plain = File(Layout.dir(ctx, Layout.COMPRESS), "import.zip")
                        val res = CfgBox.open(staged, plain, pass)
                        // The staged file survives a gate failure, so a wrong password can retry
                        if (res != CfgBox.Res.OK) {
                            onLog(
                                when (res) {
                                    CfgBox.Res.NEED_PASS -> "这个备份需要导入密码"
                                    CfgBox.Res.PASS_BAD -> "密码不对，无法导入"
                                    CfgBox.Res.DEVICE -> "设备校验失败：这个文件绑定了其它设备"
                                    else -> "文件已损坏或被改动"
                                }
                            )
                            return false
                        }
                        staged.delete()
                        onLog("已解密 ${plain.length() / 1024}K")
                        plain
                    }
                    BackupCrypt.isSealed(staged) -> {
                        val plain = File(Layout.dir(ctx, Layout.COMPRESS), "import.zip")
                        val ok = BackupCrypt.open(staged, plain)
                        staged.delete()
                        if (!ok) {
                            onLog("备份无法解密：密钥对不上或文件已损坏")
                            return false
                        }
                        onLog("已解密 ${plain.length() / 1024}K")
                        plain
                    }
                    isZip(staged) -> staged
                    else -> {
                        staged.delete()
                        onLog("这个文件不完整，可能已经损坏")
                        return false
                    }
                }
            var hasDb = false
            try {
                ZipInputStream(zip.inputStream().buffered()).use { z ->
                    while (true) {
                        val e = z.nextEntry ?: break
                        val name = e.name
                        if (e.isDirectory) continue
                        when {
                            name == "bai.db" -> {
                                File(dir, "bai.db").outputStream().use { z.copyTo(it) }
                                hasDb = true
                                onLog("+ bai.db")
                            }
                            name == "bai_stat.db" -> {
                                File(dir, "bai_stat.db").outputStream().use { z.copyTo(it) }
                                onLog("+ bai_stat.db")
                            }
                            name == CFG_JSON || name == CFG_XML -> {
                                File(dir, name).outputStream().use { z.copyTo(it) }
                                onLog("+ $name")
                            }
                            name.startsWith("prefs/") -> {
                                val f = File(dir, name)
                                f.parentFile?.mkdirs()
                                f.outputStream().use { z.copyTo(it) }
                                onLog("+ $name")
                            }
                            name.startsWith("baicode/") -> {
                                val f = File(Paths.ensure(), name.removePrefix("baicode/"))
                                f.parentFile?.mkdirs()
                                f.outputStream().use { z.copyTo(it) }
                                onLog("+ $name")
                            }
                            name.startsWith("avatars/") -> {
                                val f =
                                    File(
                                        Layout.dir(ctx, Layout.AVATAR),
                                        name.removePrefix("avatars/"),
                                    )
                                f.parentFile?.mkdirs()
                                f.outputStream().use { z.copyTo(it) }
                                onLog("+ $name")
                            }
                            // App owned trees are staged whole and swapped in by applyPending
                            TREES.any { name.startsWith("$it/") } -> {
                                val f = File(dir, name)
                                f.parentFile?.mkdirs()
                                f.outputStream().use { z.copyTo(it) }
                                onLog("+ $name")
                            }
                            name.startsWith("vault/") -> {
                                val f = File(dir, name)
                                f.parentFile?.mkdirs()
                                f.outputStream().use { z.copyTo(it) }
                                onLog("+ $name（加密配置）")
                            }
                        }
                        z.closeEntry()
                    }
                }
            } finally {
                zip.delete()
            }
            hasDb
        }
        .getOrDefault(false)

    fun applyPending(ctx: Context): Boolean {
        var changed = false
        val pdb = File(restoreDir(ctx), "bai.db")
        if (pdb.isFile) {
            val target = dbFile(ctx)
            target.parentFile?.mkdirs()
            runCatching { target.delete() }
            runCatching { pdb.copyTo(target, overwrite = true) }
            runCatching { File(target.path + "-wal").delete() }
            runCatching { File(target.path + "-shm").delete() }
            runCatching { File(target.path + "-journal").delete() }
            pdb.delete()
            changed = true
        }
        val ps = File(restoreDir(ctx), "bai_stat.db")
        if (ps.isFile) {
            val target = statFile(ctx)
            target.parentFile?.mkdirs()
            runCatching { target.delete() }
            runCatching { ps.copyTo(target, overwrite = true) }
            runCatching { File(target.path + "-wal").delete() }
            runCatching { File(target.path + "-shm").delete() }
            runCatching { File(target.path + "-journal").delete() }
            ps.delete()
            changed = true
        }
        val pd = File(restoreDir(ctx), "prefs")
        val pj = File(restoreDir(ctx), CFG_JSON)
        val px = File(restoreDir(ctx), CFG_XML)
        val pdir = prefsDir(ctx)
        if (pd.isDirectory) {
            Prefs.reset()
            runCatching { pdir.deleteRecursively() }
            runCatching { pd.copyRecursively(pdir, overwrite = true) }
            pd.deleteRecursively()
            changed = true
        } else if (pj.isFile) {
            Prefs.reset()
            runCatching { pdir.deleteRecursively() }
            val legacy = File(Layout.dir(ctx, Layout.PREFS), Prefs.MAIN + ".json")
            legacy.parentFile?.mkdirs()
            runCatching { pj.copyTo(legacy, overwrite = true) }
            pj.delete()
            changed = true
        } else if (px.isFile) {
            val target = File(ctx.applicationInfo.dataDir + "/shared_prefs/" + CFG_XML)
            target.parentFile?.mkdirs()
            runCatching { px.copyTo(target, overwrite = true) }
            px.delete()
            Prefs.reset()
            runCatching { pdir.deleteRecursively() }
            changed = true
        }
        // App owned trees merge onto the live directories: a missing entry never wipes what the
        // device already has, which keeps the skipped linux tree alive across a restore
        val targets =
            listOf(
                "img" to Layout.dir(ctx, Layout.IMG),
                "petstore" to File(ctx.filesDir, "petstore"),
                "kernel" to Layout.dir(ctx, Layout.KERNEL),
                "user" to Layout.dir(ctx, Layout.USER),
                "statistics" to Layout.dir(ctx, Layout.STAT),
            )
        targets.forEach { (name, live) ->
            val staged = File(restoreDir(ctx), name)
            if (staged.isDirectory) {
                runCatching {
                    staged.listFiles()?.forEach { f ->
                        val dst = File(live, f.name)
                        if (f.isDirectory) f.copyRecursively(dst, overwrite = true)
                        else f.copyTo(dst, overwrite = true)
                    }
                }
                runCatching { staged.deleteRecursively() }
                changed = true
            }
        }
        val pv = File(restoreDir(ctx), "vault")
        if (pv.isDirectory) {
            val vdir = Layout.dir(ctx, Layout.CFG)
            vdir
                .listFiles()
                ?.filter { it.isFile && it.name.endsWith(".baicodex") }
                ?.forEach { f ->
                    runCatching {
                        val bak = File(f.parentFile, f.name + ".preimport")
                        if (bak.isFile) bak.delete()
                        if (!f.renameTo(bak)) f.copyTo(bak, overwrite = true)
                    }
                }
            pv.listFiles()
                ?.filter { it.isFile }
                ?.forEach { f ->
                    runCatching {
                        if (!f.renameTo(File(vdir, f.name)))
                            f.copyTo(File(vdir, f.name), overwrite = true)
                    }
                }
            pv.deleteRecursively()
            runCatching { b.ai.native.security.Vault.reload() }
            changed = true
        }
        return changed
    }
}