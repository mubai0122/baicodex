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

/**
 * Persistent background authorization.
 *
 * The keep-alive locks in `Keep` only hold CPU and Wi-Fi while a task runs, which is not
 * enough for tool streams that wake the app long after the user left: the system can still
 * defer or freeze the process. This object grants the two things only a shell or root
 * channel can change, and undoes them on request.
 *
 * Granted state:
 *  - `appops RUN_IN_BACKGROUND` / `RUN_ANY_IN_BACKGROUND` set to allow, so the app is not
 *    subject to the app-standby background restriction;
 *  - the package on the device-idle allow list, so Doze does not cut network or alarms;
 *  - the standby bucket raised to `working_set`, which is the strongest bucket the platform
 *    still lets a third party app sit in without being a system app;
 *  - the recents entry hidden, so a swipe-clear cannot kill the process.
 *
 * Recents hiding is the only part that needs no privilege at all, so it lives in
 * [Recents] and is re-applied on every foreground entry: the flag is persistent per task,
 * but several ROMs rebuild the task record and silently drop it.
 */

package b.ai.device.sys.keep

import android.app.ActivityManager
import android.content.Context
import b.ai.App
import b.ai.core.cfg.app.Cfg
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz

/**
 * One command channel able to run a shell line as uid 0 or 2000.
 *
 * Root is preferred because it needs no user-service round trip, Shizuku is the fallback so
 * a device without root still gets the feature. The chosen channel is reported back so the
 * settings card can say which one was actually used instead of claiming success blindly.
 */
internal enum class BgChannel(val label: String) {
    ROOT("root"),
    SHIZUKU("Shizuku"),
    NONE("none");
}

/** Result of one grant or revoke, with the raw manager output for the failure path. */
internal data class BgResult(
    val ok: Boolean,
    val channel: BgChannel,
    /** Failing step name, empty on success. */
    val step: String = "",
    /** Trimmed manager output, so a refusal is never reported as a fake success. */
    val detail: String = ""
) {
    companion object {
        fun fail(channel: BgChannel, step: String, detail: String): BgResult =
            BgResult(false, channel, step, detail.take(200))
    }
}

object BgKeep {

    /** Package name whose appops and bucket we touch. Never hardcoded, the test build differs. */
    private val pkg: String get() = App.self.packageName

    /** AppOps names; both exist since API 21 and the any-in-background one since 26. */
    private const val OP_RUN = "RUN_IN_BACKGROUND"
    private const val OP_ANY = "RUN_ANY_IN_BACKGROUND"

    /**
     * Pick the channel to use, preferring root.
     *
     * A Shizuku probe is only attempted when root is unavailable, because probing Shizuku
     * binds a user service and costs a few hundred milliseconds.
     */
    internal fun channel(ctx: Context = App.self): BgChannel = when {
        Root.probe().ok -> BgChannel.ROOT
        Shiz.probe(ctx).ok -> BgChannel.SHIZUKU
        else -> BgChannel.NONE
    }

    /** True when at least one privileged channel is usable, gating the whole settings card. */
    fun available(ctx: Context = App.self): Boolean = channel(ctx) != BgChannel.NONE

    /** Run one command on [ch], returning the raw result so failures keep their reason. */
    private fun exec(ch: BgChannel, cmd: String): ShellResult = when (ch) {
        BgChannel.ROOT -> Root.run(cmd, timeoutMs = 20_000L)
        BgChannel.SHIZUKU -> Shiz.run(cmd, timeoutMs = 20_000L)
        BgChannel.NONE -> ShellResult(-1, "没有可用的 root 或 Shizuku 通道")
    }

    /** A command counts as done only when the channel reported exit code 0. */
    private fun step(ch: BgChannel, name: String, cmd: String): BgResult? {
        val r = exec(ch, cmd)
        if (r.code != 0) return BgResult.fail(ch, name, r.out.ifBlank { "退出码 ${r.code}，无输出" })
        return null
    }

    /**
     * Shell steps a grant runs, in order.
     *
     * Pure so the command table can be asserted in tests without a device: a wrong appops name
     * or a missing step would otherwise only show up as a silent no-op on a real ROM.
     */
    internal fun grantOps(pkg: String): List<Pair<String, String>> = listOf(
        "appops:$OP_RUN" to "cmd appops set $pkg $OP_RUN allow",
        "appops:$OP_ANY" to "cmd appops set $pkg $OP_ANY allow",
        // Device idle allow list: harmless when already present, the `+` form is idempotent.
        "deviceidle" to "dumpsys deviceidle whitelist +$pkg",
        // Working set is the strongest non-system bucket; `active` needs a foreground service
        // and would be reset by the platform as soon as the app leaves the foreground.
        "bucket" to "am set-standby-bucket $pkg working_set"
    )

    /**
     * Shell steps a revoke runs, in order.
     *
     * `ignore` rather than `deny` restores the platform default, which is what the device had
     * before the feature was ever used. The bucket goes back to `frequent`, the value Android
     * assigns to an app the user actually opens now and then.
     */
    internal fun revokeOps(pkg: String): List<Pair<String, String>> = listOf(
        "appops:$OP_RUN" to "cmd appops set $pkg $OP_RUN ignore",
        "appops:$OP_ANY" to "cmd appops set $pkg $OP_ANY ignore",
        "deviceidle" to "dumpsys deviceidle whitelist -$pkg",
        "bucket" to "am set-standby-bucket $pkg frequent"
    )

    /**
     * Grant every persistent background allowance.
     *
     * Each step is reported separately: a partially granted device still keeps whatever
     * succeeded, and the caller shows the failing step instead of a generic error.
     */
    internal fun grant(): BgResult {
        val ch = channel()
        if (ch == BgChannel.NONE) return BgResult.fail(ch, "channel", "root 与 Shizuku 都不可用")

        for ((name, cmd) in grantOps(pkg)) step(ch, name, cmd)?.let { return it }

        Cfg.bgKeepOn = true
        // Recents hiding is the default that rides along with the main grant, so re-granting
        // re-arms it even if a previous session had switched it off.
        Cfg.bgHideRecents = true
        Recents.apply(hide = true)
        return BgResult(true, ch)
    }

    /** Revoke the allowances granted by [grant]. */
    internal fun revoke(): BgResult {
        val ch = channel()
        if (ch == BgChannel.NONE) return BgResult.fail(ch, "channel", "root 与 Shizuku 都不可用")

        for ((name, cmd) in revokeOps(pkg)) step(ch, name, cmd)?.let { return it }

        Cfg.bgKeepOn = false
        // Revoking must also drop the recents flag, otherwise the entry stays hidden forever.
        Recents.apply(hide = false)
        return BgResult(true, ch)
    }
}

/**
 * Recents hiding, which needs no privilege at all.
 *
 * `ActivityManager.AppTask.setExcludeFromRecents(true)` only touches tasks owned by the
 * calling uid, so it works from a plain app and the platform persists the flag. Several ROM
 * task managers recreate the task record on launch, so it must be re-applied every time the
 * activity becomes visible instead of once at grant time.
 */
object Recents {

    /**
     * Apply the flag to every task of this app.
     *
     * Only called on the main thread, because `appTasks` reaches into the activity manager
     * and the setter is a synchronous binder call.
     */
    fun apply(hide: Boolean) {
        val am = App.self.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager ?: return
        runCatching { am.appTasks }.getOrNull()?.forEach { task ->
            runCatching { task.setExcludeFromRecents(hide) }
        }
    }

    /** True when the current configuration wants the entry hidden. */
    fun wanted(): Boolean = recentsWanted(Cfg.bgKeepOn, Cfg.bgHideRecents)
}

/**
 * Recents hiding only makes sense while the main grant is in force.
 *
 * Pure so the rule is asserted without touching [Cfg]: turning the recents toggle on while the
 * main grant is off must not hide the entry, or the user loses their only way back to the app.
 */
internal fun recentsWanted(keepOn: Boolean, hideRecents: Boolean): Boolean = keepOn && hideRecents