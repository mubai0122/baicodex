/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:10
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.plugin.install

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
import b.ai.net.api.llm.text

object PluginNote {
    private const val CH = "plugin_task"

    private fun channel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CH) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CH, "插件任务", NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = "插件下载安装与上传提交的结果提示"
            },
        )
    }

    fun done(title: String, text: String, id: Int = 0x91A1) {
        val c = b.ai.App.self
        runCatching {
            channel(c)
            val open =
                Intent(c, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi =
                PendingIntent.getActivity(
                    c,
                    id,
                    open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            val n =
                NotificationCompat.Builder(c, CH)
                    .setSmallIcon(R.drawable.ic_stat_baicodex)
                    .setContentTitle(title)
                    .setContentText(text.take(80))
                    .setStyle(NotificationCompat.BigTextStyle().bigText(text.take(500)))
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .build()
            c.getSystemService(NotificationManager::class.java)?.notify(id, n)
        }
    }
}
