/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24 02:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.balance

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
import b.ai.core.data.profile.Profiles

object BalNote {
    private const val CH = "balance_low"
    private const val ID = 0x9A17

    private fun channel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CH) != null) return
        nm.createNotificationChannel(
            NotificationChannel(
                    CH,
                    c.getString(R.string.bal_ch_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                )
                .apply {
                    description = c.getString(R.string.bal_ch_desc)
                },
        )
    }

    fun low(c: Context, text: String, threshold: Int) {
        runCatching {
            channel(c)
            val open =
                Intent(c, MainActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
            val pi =
                PendingIntent.getActivity(
                    c,
                    ID,
                    open,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
            val title = c.getString(R.string.bal_note_title)
            val body = c.getString(R.string.bal_note_text, text, threshold)
            val n =
                NotificationCompat.Builder(c, CH)
                    .setSmallIcon(R.drawable.ic_stat_baicodex)
                    .setContentTitle(title)
                    .setContentText(body)
                    .setStyle(NotificationCompat.BigTextStyle().bigText(body))
                    .setAutoCancel(true)
                    .setContentIntent(pi)
                    .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                    .build()
            c.getSystemService(NotificationManager::class.java)?.notify(ID, n)
        }
    }
}

object BalWatch {

    @Volatile
    var last: Bal? = null
        private set

    @Volatile
    var lastMs: Long = 0L
        private set

    fun put(b: Bal) {
        last = b
        lastMs = System.currentTimeMillis()
    }

    fun boot() {
        if (!Cfg.balNotify) return
        val src = Profiles.balanceSource() ?: return
        if (src.apiKey.isBlank()) return
        PetBalance.fetchNumAsync(src.baseUrl, src.apiKey) { b ->
            put(b)

            if (b.below(Cfg.balThreshold.toDouble())) {
                runCatching { BalNote.low(App.self, b.text, Cfg.balThreshold) }
            }
        }
    }
}
