/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.keep

import android.app.ActivityManager
import android.content.Context
import b.ai.App
import b.ai.core.cfg.app.Cfg
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz

internal enum class BgChannel(val label: String) {
    ROOT("root"),
    SHIZUKU("Shizuku"),
    NONE("none"),
}

internal data class BgResult(
    val ok: Boolean,
    val channel: BgChannel,
    val step: String = "",
    val detail: String = "",
) {
    companion object {
        fun fail(channel: BgChannel, step: String, detail: String): BgResult =
            BgResult(false, channel, step, detail.take(200))
    }
}

object BgKeep {

    private val pkg: String
        get() = App.self.packageName

    private const val OP_RUN = "RUN_IN_BACKGROUND"
    private const val OP_ANY = "RUN_ANY_IN_BACKGROUND"

    internal fun channel(ctx: Context = App.self): BgChannel =
        when {
            Root.probe().ok -> BgChannel.ROOT
            Shiz.probe(ctx).ok -> BgChannel.SHIZUKU
            else -> BgChannel.NONE
        }

    fun available(ctx: Context = App.self): Boolean = channel(ctx) != BgChannel.NONE

    private fun exec(ch: BgChannel, cmd: String): ShellResult =
        when (ch) {
            BgChannel.ROOT -> Root.run(cmd, timeoutMs = 20_000L)
            BgChannel.SHIZUKU -> Shiz.run(cmd, timeoutMs = 20_000L)
            BgChannel.NONE -> ShellResult(-1, "没有可用的 root 或 Shizuku 通道")
        }

    private fun step(ch: BgChannel, name: String, cmd: String): BgResult? {
        val r = exec(ch, cmd)
        if (r.code != 0) return BgResult.fail(ch, name, r.out.ifBlank { "退出码 ${r.code}，无输出" })
        return null
    }

    internal fun grantOps(pkg: String): List<Pair<String, String>> =
        listOf(
            "appops:$OP_RUN" to "cmd appops set $pkg $OP_RUN allow",
            "appops:$OP_ANY" to "cmd appops set $pkg $OP_ANY allow",
            "deviceidle" to "dumpsys deviceidle whitelist +$pkg",
            "bucket" to "am set-standby-bucket $pkg working_set",
        )

    internal fun revokeOps(pkg: String): List<Pair<String, String>> =
        listOf(
            "appops:$OP_RUN" to "cmd appops set $pkg $OP_RUN ignore",
            "appops:$OP_ANY" to "cmd appops set $pkg $OP_ANY ignore",
            "deviceidle" to "dumpsys deviceidle whitelist -$pkg",
            "bucket" to "am set-standby-bucket $pkg frequent",
        )

    internal fun grant(): BgResult {
        val ch = channel()
        if (ch == BgChannel.NONE) return BgResult.fail(ch, "channel", "root 与 Shizuku 都不可用")

        for ((name, cmd) in grantOps(pkg)) step(ch, name, cmd)?.let {
            return it
        }

        Cfg.bgKeepOn = true

        Cfg.bgHideRecents = true
        Recents.apply(hide = true)
        return BgResult(true, ch)
    }

    internal fun revoke(): BgResult {
        val ch = channel()
        if (ch == BgChannel.NONE) return BgResult.fail(ch, "channel", "root 与 Shizuku 都不可用")

        for ((name, cmd) in revokeOps(pkg)) step(ch, name, cmd)?.let {
            return it
        }

        Cfg.bgKeepOn = false

        Recents.apply(hide = false)
        return BgResult(true, ch)
    }
}

object Recents {

    fun apply(hide: Boolean) {
        val am = App.self.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        runCatching { am.appTasks }
            .getOrNull()
            ?.forEach { task ->
                runCatching { task.setExcludeFromRecents(hide) }
            }
    }

    fun wanted(): Boolean = recentsWanted(Cfg.bgKeepOn, Cfg.bgHideRecents)
}

internal fun recentsWanted(keepOn: Boolean, hideRecents: Boolean): Boolean = keepOn && hideRecents
