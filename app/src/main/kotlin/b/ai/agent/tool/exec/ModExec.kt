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
 * Execution side of the root module flashing tool.
 *
 * The split against Mod is deliberate: Mod owns everything that touches the device, this file
 * owns nothing but the translation between JSON arguments and human readable text. Keeping the
 * two apart means the dry run path (info) and the flashing path (flash) share one resolver for
 * the archive path, so the path the user was shown in the confirmation dialog is exactly the
 * path that gets flashed.
 */

package b.ai.agent.tool

import b.ai.core.model.chat.Route
import b.ai.device.sys.mod.Mod
import b.ai.device.sys.mod.ModCtx
import b.ai.device.sys.mod.ModKind
import b.ai.ui.dialog.ModReboot
import org.json.JSONObject

/**
 * Resolve the archive path and describe the module, then either report or flash it.
 *
 * Every failure mode returns ok = false. That matters more here than anywhere else in the
 * toolset: a false positive would leave the user believing a module is installed while the
 * device is still running the old boot image.
 */
internal fun flashModule(a: JSONObject): ToolOutcome {
    val act = a.optString("action").trim().lowercase()
    if (act.isEmpty()) return fail("缺少 action：要 info（只看）、flash（刷入）还是 cancel（撤销）")
    val ctx = Mod.find() ?: return fail(
        when {
            !Mod.suLikely() ->
                "这台设备没有 root：刷模块需要 KernelSU、Magisk 或 APatch，且必须解锁 bootloader。"
            !Mod.rootOk() ->
                "root 没有放行：先在 su 管理器里给本应用授权，再试。此工具必须走 root 通道。"
            else ->
                "有 root，但没找到受支持的管理器可执行文件。" +
                    "确认装的是 KernelSU、Magisk 或 APatch，并且它们的二进制在 /data/adb 下。"
        }
    )
    return when (act) {
        "info" -> info(ctx)
        "flash" -> flash(ctx, a)
        "cancel" -> cancel(ctx, a)
        else -> fail("不认识的 action：$act。只能是 info、flash 或 cancel。")
    }
} //刷模块入口

/** Read only path: report manager, module metadata and the version already installed */
private fun info(ctx: ModCtx): ToolOutcome {
    val ver = Mod.version(ctx).ifBlank { "未取到版本号" }
    val path = Mod.resolve("")
    val head = buildString {
        append("当前管理器：").append(ctx.brief)
        append("\n管理器版本：").append(ver)
        append("\n模块体系：").append(Mod.ecosystem(ctx))
        append("\n模块目录：").append(ctx.modulesDir)
        val ins = Mod.list(ctx)
        append("\n已安装模块：").append(ins.size).append(" 个")
        if (ins.isNotEmpty()) {
            append("\n")
            append(ins.take(20).joinToString("\n") { (id, p) ->
                "· " + (p?.brief ?: id) + "（" + id + "）"
            })
            if (ins.size > 20) append("\n…（共 ").append(ins.size).append(" 个，只列前 20）")
        }
    }
    val zip = path.first
    if (zip.isBlank()) return ToolOutcome(true, head + "\n\n默认下载目录里没有 zip：" + path.second, Route.ROOT)
    val (prop, why) = Mod.inspect(zip)
    if (prop == null) return ToolOutcome(false, head + "\n\n读不到 " + zip + " 的模块信息：" + why, Route.ROOT)
    val notes = Mod.compat(ctx, zip, prop)
    val text = buildString {
        append(head)
        append("\n\n待刷入的包：").append(zip)
        append("\n模块 id：").append(prop.id)
        append("\n模块名字：").append(prop.name.ifBlank { "（未写）" })
        append("\n模块版本：").append(prop.version.ifBlank { "（未写）" })
        if (prop.versionCode > 0L) append("\nversionCode：").append(prop.versionCode)
        append("\n作者：").append(prop.author.ifBlank { "（未写）" })
        if (prop.desc.isNotBlank()) append("\n描述：").append(prop.desc.take(300))
        if (Mod.installed(ctx, prop.id)) {
            append("\n\n这个模块已经装过，本次属于升级。")
        } else {
            append("\n\n这个模块当前没有安装，本次属于新装。")
        }
        // Compatibility hints are reported before the flash, never used to block it
        if (notes.isEmpty()) {
            append("\n\n兼容性：没发现已知问题。")
        } else {
            append("\n\n兼容性提示：")
            notes.forEach { append("\n· ").append(it) }
        }
    }
    return ToolOutcome(true, text, Route.ROOT)
} //报告模块与版本信息

/** Flash path: resolve, verify the archive, install, and ask about rebooting */
private fun flash(ctx: ModCtx, a: JSONObject): ToolOutcome {
    val (zip, why) = Mod.resolve(a.optString("path"))
    if (zip.isBlank()) return fail(why)
    val (prop, bad) = Mod.inspect(zip)
    if (prop == null) return fail("这个 zip 不能刷：" + bad)
    val notes = Mod.compat(ctx, zip, prop)
    val sec = a.optInt("timeout", 300).let { if (it <= 0) 300 else it.coerceAtMost(3600) }
    val r = Mod.install(ctx, zip, prop, sec)
    if (r.ok && r.rebootNeeded) {
        // The dialog is opened from the main thread and carries the module name so the user sees
        // exactly which module is waiting for a reboot, not a generic prompt.
        ModReboot.ask(prop.brief)
    }
    // Hints found before the flash are appended after the result so a lucky success still warns
    val warn = if (notes.isEmpty()) "" else "\n\n兼容性提示：\n" + notes.joinToString("\n") { "· " + it }
    val rebootNote = when {
        !r.ok -> ""
        a.optBoolean("reboot", false) -> if (Mod.reboot()) "\n\n已发出重启命令。" else "\n\n重启命令下发失败，请手动重启。"
        else -> "\n\n是否重启已弹窗询问用户，等用户决定，不要自己再发重启。"
    }
    return ToolOutcome(r.ok, r.text + warn + rebootNote, Route.ROOT)
} //刷入并询问重启

/** Cancel path: drop the staging copy so the next boot keeps the current modules */
private fun cancel(ctx: ModCtx, a: JSONObject): ToolOutcome {
    val id = a.optString("id").trim()
    if (id.isEmpty()) {
        val staged = Mod.list(ctx)
        val hint = if (staged.isEmpty()) "当前没有已安装的模块。" else "已安装：" + staged.joinToString("、") { it.first }
        return fail("撤销需要 id。先跑 action=info 看模块 id。$hint")
    }
    val t = Mod.cancel(ctx, id)
    return ToolOutcome(!t.startsWith("撤销失败"), t, Route.ROOT)
} //撤销待生效模块

/**
 * Failure helper.
 *
 * The wording starts with 失败 in every branch so the model can not mistake a refusal for a
 * partial success and start reporting the module as installed.
 */
private fun fail(msg: String): ToolOutcome =
    ToolOutcome(false, "失败：" + msg, Route.ROOT)

/** Kind of the detected manager, exposed for the confirmation dialog preview */
internal fun modKindLabel(): String = Mod.binPath()?.first?.label ?: ModKind.MAGISK.label