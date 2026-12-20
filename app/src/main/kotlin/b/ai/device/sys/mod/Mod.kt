/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Root module flashing: detection, inspection and installation.
 *
 * Three managers are supported because each one exposes a different binary and a different
 * command line. All of them install through the same two phase scheme: the archive is written
 * to modules_update/<id> and only swapped in at the next boot by post-fs-data. That property
 * is what makes a failed install safe. The active module directory is never touched during
 * installation, so cancelling a pending update is always a matter of deleting the staging
 * directory, never of restoring a backup.
 *
 * Every entry point degrades to a hard failure with the raw output attached instead of
 * guessing: reporting success on a failed flash would leave the user believing a module is
 * active when it is not.
 */

package b.ai.device.sys.mod

import b.ai.device.shell.root.Root
import java.io.File
import java.util.zip.ZipFile

/** Root manager that owns /data/adb/modules on this device */
internal enum class ModKind(val label: String) {
    KERNEL_SU("KernelSU"),
    APATCH("APatch"),
    MAGISK("Magisk")
}

/**
 * One detected manager.
 *
 * bin is the exact path that gets executed, so a device with more than one manager installed
 * still runs the one whose directory was found first. updateDir is kept next to modulesDir
 * because the cancel path needs both: the staging copy to delete and the update marker inside
 * the live module directory to clear.
 */
internal data class ModCtx(
    val kind: ModKind,
    val bin: String,
    val modulesDir: String,
    val updateDir: String
) {
    val brief: String get() = "${kind.label}（$bin）"
}

/**
 * The parts of module.prop that matter before an install.
 *
 * Read straight out of the archive so the user can be told exactly what is about to be flashed
 * without extracting anything to disk. id is mandatory because it names the staging directory.
 */
internal data class ModProp(
    val id: String,
    val name: String,
    val version: String,
    val versionCode: Long,
    val author: String,
    val desc: String
) {
    val brief: String
        get() = name.ifBlank { id } + " " + version.ifBlank { "?" } +
            if (versionCode > 0L) "（versionCode $versionCode）" else ""
}

/** Outcome of one flash attempt, always carrying the raw output so failures stay diagnosable */
internal data class FlashResult(
    val ok: Boolean,
    val text: String,
    val rebootNeeded: Boolean = false
)

object Mod {

    /** Candidate binaries in priority order: the manager that owns /data/adb wins */
    private val CANDIDATES = listOf(
        Triple(ModKind.KERNEL_SU, "/data/adb/ksud", "/data/adb/ksu/bin/ksud"),
        Triple(ModKind.APATCH, "/data/adb/apd", "/data/adb/ap/bin/apd"),
        Triple(ModKind.MAGISK, "/data/adb/magisk/magisk", "/data/adb/magisk/magisk64")
    )

    /** Directories the model is nudged toward when it omits a path or gives a bare file name */
    internal val SEARCH_DIRS = listOf(
        "/sdcard/Download",
        "/sdcard/Downloads",
        "/sdcard/MagiskModules",
        "/sdcard/modules",
        "/data/local/tmp",
        "/sdcard"
    )

    /** Staging directory shared by all three managers */
    private const val MODULES = "/data/adb/modules"
    private const val UPDATES = "/data/adb/modules_update"

    /**
     * Root markers that a normal app process can actually stat.
     *
     * /data/adb is mode 0700 owned by root, so every manager binary inside it is invisible to the
     * app process (verified on device: run-as reports Permission denied). Only the bind mounted
     * su lands somewhere world readable, which is why this list exists: it is the cheapest hint
     * that the device is rooted, and it needs no su grant and no process spawn.
     */
    private val SU_HINTS = listOf(
        "/system/bin/su", "/system/xbin/su", "/sbin/su", "/su/bin/su",
        "/debug_ramdisk/su", "/data/adb/ksu/bin/su", "/data/adb/ap/bin/su"
    )

    /**
     * Cheap guess that this device is rooted, based on paths alone.
     *
     * Deliberately does not call Root.suPath(): that falls back to spawning a shell when none of
     * its candidates exist, and this runs on every Tools.all build. A stat of a few fixed paths
     * costs nothing and never raises a grant dialog.
     */
    internal fun suLikely(): Boolean = SU_HINTS.any { File(it).exists() }

    /**
     * Detect the manager by path only.
     *
     * Split out from find() because Tools.all probes this on every definitions build, and a
     * root probe there would raise a su dialog just for listing the tool.
     */
    internal fun binPath(): Pair<ModKind, String>? {
        for ((kind, primary, alt) in CANDIDATES) {
            if (File(primary).exists()) return kind to primary
            if (File(alt).exists()) return kind to alt
        }
        return null
    } //按路径探测管理器

    /**
     * Whether this device could have modules to manage, without asking for root.
     *
     * A manager binary inside /data/adb can not be stat'ed by the app process, so a false from
     * binPath() proves nothing on a rooted phone. suLikely() covers that case: the tool then
     * appears in the list and reports the real reason on first use, which is far better than a
     * rooted user never being able to find the tool at all.
     */
    internal fun available(): Boolean = binPath() != null || suLikely()

    /**
     * Find the manager that owns modules on this device.
     *
     * Detection is path based rather than command based: running an unknown binary just to ask
     * its version can block on a permission prompt, while checking for the file is free and
     * unambiguous. The direct stat only works on a device whose /data/adb happens to be
     * readable, so a rooted phone falls back to asking root itself, which is the only process
     * that can see inside that directory. Returns null when the device is not rooted at all or
     * no supported manager answers.
     */
    internal fun find(): ModCtx? {
        binPath()?.let { (kind, bin) -> return ModCtx(kind, bin, MODULES, UPDATES) }
        rootOk() || return null
        // Root can read /data/adb, so ask it which candidate exists instead of guessing
        for ((kind, primary, alt) in CANDIDATES) {
            for (p in listOf(primary, alt)) {
                val hit = runCatching { Root.run("test -x '$p' && echo 1", 8_000L) }
                    .getOrNull()?.out?.contains("1") == true
                if (hit) return ModCtx(kind, p, MODULES, UPDATES)
            }
        }
        return null
    } //探测模块管理器

    /** Whether the root channel actually answers, not merely whether a binary exists */
    internal fun rootOk(): Boolean = runCatching { Root.probe().ok }.getOrDefault(false)

    /**
     * Read module.prop out of a zip without extracting it.
     *
     * Returns null together with a reason when the archive is not a module at all. A missing or
     * empty id makes the archive unusable: every manager names its staging directory after it,
     * so there is no way to install such an archive even by hand.
     */
    internal fun inspect(zip: String): Pair<ModProp?, String> {
        val f = File(zip)
        if (!f.isFile) return null to "找不到这个文件：$zip"
        if (!f.canRead()) return null to "文件不可读（权限不足）：$zip"
        val text = runCatching {
            ZipFile(f).use { z ->
                val e = z.getEntry("module.prop") ?: return null to "压缩包里没有 module.prop，不是模块"
                z.getInputStream(e).bufferedReader().use { it.readText() }
            }
        }.getOrElse { return null to "读取压缩包失败：${it.message}" }
        val prop = parseProp(text)
        if (prop.id.isBlank()) return null to "module.prop 里没有 id，无法安装（id 用来命名安装目录）"
        return prop to ""
    } //读模块元信息

    /** Parse module.prop. Unknown keys are ignored on purpose so future fields do not break it */
    internal fun parseProp(text: String): ModProp {
        val map = HashMap<String, String>()
        text.lineSequence().forEach { line ->
            val t = line.trim()
            if (t.isEmpty() || t.startsWith("#")) return@forEach
            val i = t.indexOf('=')
            if (i <= 0) return@forEach
            map[t.substring(0, i).trim()] = t.substring(i + 1).trim()
        }
        return ModProp(
            id = map["id"].orEmpty(),
            name = map["name"].orEmpty(),
            version = map["version"].orEmpty(),
            versionCode = map["versionCode"]?.toLongOrNull() ?: 0L,
            author = map["author"].orEmpty(),
            desc = map["description"].orEmpty()
        )
    } //解析 module.prop

    /**
     * Compatibility notes for flashing one archive on the detected manager.
     *
     * These are hints, never gates. The tool can not know for certain whether a module will
     * work, and refusing a flash on a guess would be worse than letting the user decide with
     * the facts in hand. Every note is phrased as something to check, and an empty list means
     * the archive looks like a plain modern module.
     *
     * The three checks cover what actually differs between managers: the install script layout
     * (Magisk family modules ship customize.sh, recovery packages only ship META-INF), whether
     * the module needs a Zygisk provider the manager does not have, and the one known conflict
     * where ZygiskNext has to replace Magisk's built-in Zygisk rather than sit next to it.
     */
    internal fun compat(ctx: ModCtx, zip: String, prop: ModProp): List<String> {
        val entries = runCatching {
            ZipFile(File(zip)).use { z -> z.entries().asSequence().map { it.name }.toList() }
        }.getOrDefault(emptyList())
        if (entries.isEmpty()) return listOf("读不到压缩包里的文件列表，无法判断它的安装方式。")
        val notes = ArrayList<String>()
        val modern = entries.any { it == "customize.sh" }
        val legacy = entries.any { it.startsWith("META-INF/com/google/android/") }
        if (!modern && legacy) {
            notes.add(
                "这是旧式 recovery 安装包，只有 META-INF 安装脚本、没有 customize.sh。" +
                    "${ctx.kind.label} 的命令行安装器按新式脚本走，很可能装不上。"
            )
        }
        if (!modern && !legacy) {
            notes.add("压缩包里既没有 customize.sh 也没有 META-INF 安装脚本，管理器可能只是把文件铺进去而不跑安装流程。")
        }
        val tags = (prop.id + " " + prop.name + " " + prop.desc).lowercase()
        // A module whose own id says zygisk is the provider itself, so it does not need one
        val provider = prop.id.contains("zygisk")
        if (!provider && "zygisk" in tags && ctx.kind != ModKind.MAGISK) {
            notes.add("这个模块依赖 Zygisk，而 ${ctx.kind.label} 没有内置 Zygisk，需要先装 ZygiskNext 才能生效。")
        }
        if (provider && ctx.kind == ModKind.MAGISK) {
            notes.add("ZygiskNext 装在 Magisk 上要先关掉 Magisk 内置的 Zygisk，否则两者会冲突。")
        }
        return notes
    } //模块与管理器兼容性提示

    /**
     * One line describing how the detected manager handles modules.
     *
     * Written out instead of left implicit because the differences are what the user is asking
     * about when they ask whether a module will work.
     */
    internal fun ecosystem(ctx: ModCtx): String = when (ctx.kind) {
        ModKind.MAGISK -> "Magisk：原生新式模块，customize.sh 驱动，支持内置 Zygisk。"
        ModKind.KERNEL_SU -> "KernelSU：兼容 Magisk 格式模块，靠 OverlayFS 挂载，没有内置 Zygisk（需 ZygiskNext），不支持 .replace。"
        ModKind.APATCH -> "APatch：APM 格式，和 Magisk 模块基本一致，另支持内核态 KPM，没有内置 Zygisk（需 ZygiskNext）。"
    } //管理器模块体系说明

    /**
     * Turn whatever the model supplied into an absolute path to an existing zip.
     *
     * The model is not expected to know the layout of the device, so a bare file name or a
     * directory is accepted and resolved against the usual download folders. The newest zip
     * wins when a directory holds several, because a freshly downloaded module is almost always
     * the one the user means.
     */
    internal fun resolve(zip: String): Pair<String, String> {
        val raw = zip.trim()
        if (raw.isNotEmpty()) {
            val direct = File(raw)
            if (direct.isFile) return direct.absolutePath to ""
            if (direct.isDirectory) {
                newestZip(direct)?.let { return it.absolutePath to "" }
                return "" to "目录里没有 zip：${direct.absolutePath}"
            }
            if (!raw.contains('/')) {
                for (d in SEARCH_DIRS) {
                    val f = File(d, raw)
                    if (f.isFile) return f.absolutePath to ""
                }
            }
        }
        if (raw.isEmpty()) {
            for (d in SEARCH_DIRS) {
                newestZip(File(d))?.let { return it.absolutePath to "" }
            }
            return "" to "没有给路径，且默认下载目录里也没有找到任何 zip。先确认模块已下载到手机上。"
        }
        return "" to "找不到这个文件：$raw。可以给完整路径，或只给文件名让它去下载目录里找。"
    } //补全模块路径

    /** Newest zip directly inside [dir], ignoring subdirectories */
    private fun newestZip(dir: File): File? {
        if (!dir.isDirectory) return null
        return runCatching {
            dir.listFiles { f -> f.isFile && f.name.endsWith(".zip", true) }
                ?.maxByOrNull { it.lastModified() }
        }.getOrNull()
    } //取最新 zip

    /**
     * Flash one module zip.
     *
     * The pre-existing flag decides how a failed verification is cleaned up. Because every
     * manager stages into modules_update and only swaps at boot, deleting the staging directory
     * always restores the previous state: a fresh install simply disappears, an upgrade falls
     * back to the module that is still live in modules/. Success is only reported when both the
     * exit code and the staging directory agree, which is what keeps a silent failure from
     * being shown as a successful flash.
     */
    internal fun install(ctx: ModCtx, zip: String, prop: ModProp, timeoutSec: Int = 300): FlashResult {
        val live = File(ctx.modulesDir, prop.id)
        val preExisting = live.exists()
        val old = if (preExisting) readProp(File(live, "module.prop")) else null
        val cmd = when (ctx.kind) {
            ModKind.KERNEL_SU -> "${ctx.bin} module install '${zip}'"
            ModKind.MAGISK -> "${ctx.bin} --install-module '${zip}'"
            ModKind.APATCH -> "${ctx.bin} module install '${zip}'"
        }
        val r = runCatching { Root.run(cmd, timeoutSec * 1000L) }
            .getOrElse { return FlashResult(false, "执行安装命令失败：" + (it.message ?: "未知错误")) }
        val out = r.out.trim().takeLast(1800)
        // Both conditions have to hold: a zero exit code alone has been seen on managers that
        // print an error but still return success, and the staging dir alone does not prove the
        // installer finished. Requiring both keeps the tool from lying either way.
        val staged = File(ctx.updateDir, prop.id).exists() || File(live, "update").exists()
        if (r.code != 0 || !staged) {
            val why = if (r.code != 0) "退出码 ${r.code}" else "命令返回成功但没找到待生效目录"
            val rollback = cancel(ctx, prop.id)
            val head = if (preExisting) {
                "模块「${prop.id}」刷入失败（$why）。当前生效版本 " +
                    (old?.brief ?: "未知") + " 没有被改动，开机后仍是旧版本。"
            } else {
                "模块「${prop.id}」刷入失败（$why）。已清掉残留的待生效目录，设备状态与刷入前一致。"
            }
            return FlashResult(false, buildString {
                append(head)
                append('\n')
                append(rollback)
                if (out.isNotBlank()) {
                    append("\n\n安装器输出（末尾）：\n")
                    append(out)
                }
            })
        }
        val up = if (old != null && old.brief != prop.brief) "从 ${old.brief} 升级到 ${prop.brief}" else prop.brief
        return FlashResult(
            true,
            buildString {
                append("已刷入 ").append(prop.id).append("：").append(up)
                if (prop.author.isNotBlank()) append("，作者 ").append(prop.author)
                append("\n生效方式：重启后由 post-fs-data 挂载，现在还没生效。")
                if (preExisting && old != null && old.version != prop.version) {
                    append("\n旧版本目录里仍保留原文件，重启前撤销请用 action=cancel。")
                }
                if (out.isNotBlank()) {
                    append("\n\n安装器输出（末尾）：\n")
                    append(out.takeLast(900))
                }
            },
            rebootNeeded = true
        )
    } //刷入模块

    /**
     * Cancel a pending install.
     *
     * Deleting the staging directory is enough for a fresh install. For an upgrade the live
     * module also carries an update marker written by the installer, and that marker has to be
     * removed too or the swap still happens at the next boot.
     */
    internal fun cancel(ctx: ModCtx, id: String): String {
        if (id.isBlank()) return "模块 id 为空，没有可撤销的内容。"
        val staged = File(ctx.updateDir, id)
        // The marker lives inside the live module directory, so it needs one nested lookup
        val marker = File(File(ctx.modulesDir, id), "update")
        val hadStage = staged.exists()
        val hadMarker = marker.exists()
        runCatching { Root.run("rm -rf '${staged.absolutePath}'", 20_000L) }
        runCatching { Root.run("rm -f '${marker.absolutePath}'", 20_000L) }
        val left = File(ctx.updateDir, id).exists()
        return when {
            left -> "撤销失败：${staged.absolutePath} 仍在，需要手动删除。"
            hadStage || hadMarker -> "已撤销待生效的「$id」，设备状态回到刷入前。"
            else -> "没有找到待生效的「$id」，无需撤销。"
        }
    } //撤销待生效模块

    /** Every installed module id with its metadata, newest directory order as the manager left it */
    internal fun list(ctx: ModCtx): List<Pair<String, ModProp?>> {
        val dir = File(ctx.modulesDir)
        if (!dir.isDirectory) return emptyList()
        return runCatching {
            dir.listFiles().orEmpty()
                .filter { it.isDirectory }
                .sortedBy { it.name.lowercase() }
                .map { it.name to readProp(File(it, "module.prop")) }
        }.getOrDefault(emptyList())
    } //列已安装模块

    /** Whether a module id is already present in the live directory */
    internal fun installed(ctx: ModCtx, id: String): Boolean = File(ctx.modulesDir, id).exists()

    /** Best effort read of a module.prop that may be missing on a half written directory */
    private fun readProp(f: File): ModProp? =
        runCatching { if (f.isFile) parseProp(f.readText()) else null }.getOrNull()

    /** Manager version string, empty when the binary does not answer in time */
    internal fun version(ctx: ModCtx): String {
        val flag = if (ctx.kind == ModKind.MAGISK) "-v" else "--version"
        val out = runCatching { Root.run("${ctx.bin} $flag", 8_000L) }.getOrNull() ?: return ""
        return out.out.lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()
    } //管理器版本

    /**
     * Reboot the device.
     *
     * Kept here instead of in the tool so the reboot dialog and a future scheduled task can
     * share one implementation. Returns false when the command could not be issued at all.
     */
    internal fun reboot(): Boolean = runCatching {
        Root.run("svc power reboot", 15_000L).code == 0
    }.getOrDefault(false)
} //模块刷入