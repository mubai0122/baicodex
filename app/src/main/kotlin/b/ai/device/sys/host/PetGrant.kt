/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.host

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import b.ai.core.model.chat.Route
import b.ai.device.pet.Pet
import b.ai.device.shell.local.ShellResult
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz

object PetGrant {
    enum class Route {
        A11Y,
        MANUAL,
        NONE,
    }

    data class Res(val ok: Boolean, val route: String, val detail: String)

    private val main = Handler(Looper.getMainLooper())

    fun route(c: Context): Route =
        when {
            Pet.a11yActive() -> Route.A11Y
            runCatching { Settings.canDrawOverlays(c) }.getOrDefault(false) -> Route.MANUAL
            else -> Route.NONE
        }

    fun grant(c: Context, cb: (Res) -> Unit) {
        val ctx = c.applicationContext
        Thread {
            val r = runCatching { Root.run("id", 8_000) }.getOrNull()
            if (r != null && r.out.contains("uid=0")) {
                val log = exec(ctx) { cmd -> Root.run(cmd, 15_000) }
                main.post { cb(done(ctx, "root", log)) }
                return@Thread
            }
            val s = runCatching { Shiz.run("id", timeoutMs = 8_000) }.getOrNull()
            if (s != null && s.code == 0 && s.out.contains("uid=")) {
                val log = exec(ctx) { cmd -> Shiz.run(cmd, timeoutMs = 15_000) }
                main.post { cb(done(ctx, "shizuku", log)) }
                return@Thread
            }
            val why = if (r == null) "root 不可用" else "root 与 Shizuku 都不可用"
            main.post { cb(Res(false, "none", why)) }
        }
            .apply { isDaemon = true }
            .start()
    }

    private fun exec(ctx: Context, run: (String) -> ShellResult): String {
        val pkg = ctx.packageName
        val cmds =
            listOf(
                "appops set $pkg SYSTEM_ALERT_WINDOW allow",
                "pm grant $pkg android.permission.POST_NOTIFICATIONS",
            )
        val sb = StringBuilder()
        cmds.forEach { cmd ->
            val x = runCatching { run(cmd) }.getOrNull()
            sb.append(cmd).append(" → ").append(x?.code ?: -1)
            if (x != null && x.out.isNotBlank()) sb.append(' ').append(x.out.trim())
            sb.append('\n')
        }
        return sb.toString().trim()
    }

    private fun done(ctx: Context, via: String, log: String): Res {

        val ok =
            Pet.a11yActive() || runCatching { Settings.canDrawOverlays(ctx) }.getOrDefault(false)
        return Res(ok, via, log)
    }

    fun openOverlaySetting(c: Context) {
        runCatching {
            c.startActivity(
                Intent(
                        Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:" + c.packageName),
                    )
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun openNotiSetting(c: Context) {
        runCatching {
            c.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                    .putExtra(Settings.EXTRA_APP_PACKAGE, c.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }
}
