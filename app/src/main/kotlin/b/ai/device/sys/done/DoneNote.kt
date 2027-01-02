/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.done

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import b.ai.App
import b.ai.MainActivity
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.screen.chat.main.menu.EXTRA_SESSION

// A finished task only deserves a system notification when the user is not already looking at the
// answer, the foreground gate keeps the shade quiet while the app is visible
internal fun doneNoteAllowed(enabled: Boolean, appVisible: Boolean): Boolean =
    enabled && !appVisible

// Posts the "task finished" reminder, the single caller is the agent run end point
object DoneNote {
    private const val CH = "task_done"

    private const val ID = 0x9A2B

    // One slot per session, two chats finishing in a row must not overwrite each other
    internal fun noteId(sid: String): Int = ID + sid.hashCode()

    private fun channel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CH) != null) return
        nm.createNotificationChannel(
            NotificationChannel(
                    CH,
                    c.getString(R.string.done_ch_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                .apply {
                    description = c.getString(R.string.done_ch_desc)
                },
        )
    }

    // Title carries the session name so several finished chats stay apart in the shade
    internal fun build(c: Context, title: String, text: String, sid: String): Notification {
        val open =
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        // Tapping the reminder jumps straight back to the chat that finished
        if (sid.isNotBlank()) open.putExtra(EXTRA_SESSION, sid)
        val pi =
            PendingIntent.getActivity(
                c,
                noteId(sid),
                open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        return NotificationCompat.Builder(c, CH)
            .setSmallIcon(R.drawable.ic_stat_baicodex)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)
            .setContentIntent(pi)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .build()
    }

    // Called when a run ends, the gate keeps a foreground run silent
    fun taskDone(c: Context, title: String, sid: String): Boolean {
        if (!doneNoteAllowed(Cfg.doneNotify, App.visible)) return false
        return runCatching {
                channel(c)
                // An unnamed chat still has to produce a readable header
                val t = title.ifBlank { c.getString(R.string.island_task_title) }
                val body = c.getString(R.string.island_done)
                c.getSystemService(NotificationManager::class.java)?.notify(noteId(sid), build(c, t, body, sid))
                true
            }
            .getOrDefault(false)
    }
}
