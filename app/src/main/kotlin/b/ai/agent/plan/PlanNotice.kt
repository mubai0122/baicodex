/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Feedback and command handling for the plan rail visibility.
 *
 * The rail can be hidden by dragging it into the drop zone or by the /plan false command, and it
 * comes back on /plan true or as soon as the model creates another plan. Every entry point shares
 * this file so the toast wording and the one time clipboard copy never drift apart.
 */
package b.ai.agent.plan
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import b.ai.R
import b.ai.core.cfg.app.Cfg
// Command handed to the user once, so the reopen path never has to be remembered
internal const val PLAN_REOPEN_CMD = "/plan true"
object PlanNotice {
    // True requests the rail back, false hides it, null means this is an ordinary message
    fun parse(raw: String): Boolean? {
        val t = raw.trim().lowercase()
        if (!t.startsWith("/plan")) return null
        val arg = t.removePrefix("/plan").trim()
        return when (arg) {
            "true", "on", "1", "show", "open", "开启" -> true
            "false", "off", "0", "hide", "close", "关闭" -> false
            else -> null
        }
    }
    // Apply the requested visibility, no message is appended and the model is not called
    fun apply(ctx: Context, show: Boolean, sess: String?) {
        if (sess.isNullOrBlank()) {
            toast(ctx, ctx.getString(R.string.plan_rail_no_sid))
            return
        }
        if (show) {
            Plans.show(sess)
            // An empty rail cannot render anything, so say so instead of faking a success
            val any = Plans.active(sess).isNotEmpty()
            toast(
                ctx,
                ctx.getString(if (any) R.string.plan_rail_shown else R.string.plan_rail_empty),
            )
            return
        }
        Plans.hide(sess)
        afterHide(ctx)
    }
    // Feedback right after the rail was hidden by the drop zone
    fun afterHide(ctx: Context) {
        // Only the very first hide copies the reopen command, later hides just print the hint
        if (Cfg.planRailCopyDone) {
            toast(ctx, ctx.getString(R.string.plan_rail_hide_hint))
            return
        }
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        runCatching { cm?.setPrimaryClip(ClipData.newPlainText("bai", PLAN_REOPEN_CMD)) }
        Cfg.planRailCopyDone = true
        // A toast is plain text, so name the message by what actually happened
        toast(ctx, ctx.getString(R.string.plan_rail_hide_copied))
    }
    private fun toast(ctx: Context, msg: String) {
        val main = Handler(Looper.getMainLooper())
        if (Looper.myLooper() == Looper.getMainLooper()) {
            Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show()
        } else {
            main.post { runCatching { Toast.makeText(ctx, msg, Toast.LENGTH_LONG).show() } }
        }
    }
}