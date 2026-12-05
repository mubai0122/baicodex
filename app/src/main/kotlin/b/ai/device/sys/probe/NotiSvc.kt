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
import b.ai.agent.run.Agent
import b.ai.core.task.hook.Noti
import b.ai.core.task.hook.Triggers

import android.app.Notification
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification

/** 通知监听：把应用名、标题与正文交给 Noti 落盘（正文用于注入详情，超长会被截断） */
class NotiSvc : NotificationListenerService() {
    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        val s = sbn ?: return
        if (s.packageName == packageName) return
        val n = s.notification ?: return
        //常驻通知（音乐、下载、前台服务）不算用户要看的推送，直接跳过
        if (n.flags and Notification.FLAG_ONGOING_EVENT != 0) return
        //回放的存量通知 postTime 是它当初发布的时间，不是今天的就不当今天收到
        val at = s.postTime
        if (!b.ai.core.task.hook.Noti.isToday(at)) return
        val ex = n.extras
        val title = ex?.getCharSequence(Notification.EXTRA_TITLE)?.toString().orEmpty()
        //正文优先级：展开态 BigText > 多行 TextLines > 普通 text > 摘要；聊天类应用正文常在 BigText 里
        val body = runCatching {
            ex?.getCharSequence(Notification.EXTRA_BIG_TEXT)?.toString()
                ?: ex?.getCharSequenceArray(Notification.EXTRA_TEXT_LINES)?.joinToString("\n")
                ?: ex?.getCharSequence(Notification.EXTRA_TEXT)?.toString()
                ?: ex?.getCharSequence(Notification.EXTRA_SUMMARY_TEXT)?.toString()
                ?: ""
        }.getOrDefault("")
        val app = runCatching {
            packageManager.getApplicationLabel(packageManager.getApplicationInfo(s.packageName, 0)).toString()
        }.getOrDefault(s.packageName)
        b.ai.core.task.hook.Noti.add(this, s.packageName, app, title, body, false, at)
        fire(s.packageName, app, title, body)
    } //收到一条

    /** 通知触发：规则命中且 Agent 空闲就把 prompt 丢给它；忙时丢掉这一条，不排队堵住 */
    private fun fire(pkg: String, app: String, title: String, body: String) {
        runCatching {
            b.ai.core.task.hook.Triggers.init(this)
            val hit = b.ai.core.task.hook.Triggers.match(pkg, app, title, body) ?: return
            if (b.ai.agent.run.Agent.busy) return
            b.ai.agent.run.Agent.send(hit.prompt)
        }
    } //命中规则开跑
} //通知监听服务