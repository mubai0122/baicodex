/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:13
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.probe

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import b.ai.agent.run.Agent
import b.ai.core.task.hook.Noti
import b.ai.core.task.hook.Triggers

class NotiSvc : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val s = sbn ?: return
        if (s.packageName == packageName) return
        val n = s.notification ?: return
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        val at = s.postTime
        if (!b.ai.core.task.hook.Noti.isToday(at)) return
        val ex = n.extras
        val title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        val body = runCatching {
            ex?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: ex?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
                ?: ex?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: ex?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
                ?: ""
        }
            .getOrDefault("")
        val app = runCatching {
            packageManager
                .getApplicationLabel(packageManager.getApplicationInfo(s.packageName, 0))
                .toString()
        }
            .getOrDefault(s.packageName)
        b.ai.core.task.hook.Noti.add(this, s.packageName, app, title, body, false, at)
        fire(s.packageName, app, title, body)
    }

    private fun fire(pkg: String, app: String, title: String, body: String) {
        runCatching {
            b.ai.core.task.hook.Triggers.init(this)
            val hit = b.ai.core.task.hook.Triggers.match(pkg, app, title, body) ?: return
            if (b.ai.agent.run.Agent.busy) return
            b.ai.agent.run.Agent.send(hit.prompt)
        }
    }
}
