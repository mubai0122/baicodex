/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:11
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.pet

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import b.ai.MainActivity
import b.ai.R

class PetSvc : Service() {
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        Pet.attachApp(this)
        startForegroundCompat()
        Pet.show()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int = START_STICKY

    override fun onDestroy() {
        Pet.hide()
        super.onDestroy()
    }

    companion object {
        private const val CH = "pet_keep"
        private const val ID = 0x9e1

        fun start(c: Context) {
            runCatching { c.startForegroundService(Intent(c, PetSvc::class.java)) }
        }

        fun stop(c: Context) {
            runCatching { c.stopService(Intent(c, PetSvc::class.java)) }
        }
    }

    private fun startForegroundCompat() {
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        if (nm.getNotificationChannel(CH) == null) {
            nm.createNotificationChannel(
                NotificationChannel(
                    CH,
                    getString(R.string.pet_keep_ch),
                    NotificationManager.IMPORTANCE_MIN,
                ),
            )
        }
        val pi =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
        val n =
            NotificationCompat.Builder(this, CH)
                .setSmallIcon(R.drawable.ic_stat_baicodex)
                .setContentTitle(getString(R.string.pet_keep_title))
                .setContentText(getString(R.string.pet_keep_text))
                .setOngoing(true)
                .setContentIntent(pi)
                .build()
        if (Build.VERSION.SDK_INT >= 34) {
            startForeground(ID, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE)
        } else {
            startForeground(ID, n)
        }
    }
}
