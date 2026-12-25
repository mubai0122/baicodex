/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:14
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.island

import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat

class IslandSvc : Service() {

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {

        if (intent?.action == ACTION_STOP) {
            runCatching { b.ai.agent.run.Agent.stop() }
            stopSelf()
            return START_NOT_STICKY
        }
        if (intent == null) {
            stopSelf()
            return START_NOT_STICKY
        }
        val spec =
            IslandSpec.from(
                title = intent.getStringExtra(IslandSpec.K_TITLE),
                text = intent.getStringExtra(IslandSpec.K_TEXT),
                progress = intent.getIntExtra(IslandSpec.K_PROGRESS, -1),
                run = intent.getBooleanExtra(IslandSpec.K_RUN, true),
                pinned = intent.getBooleanExtra(IslandSpec.K_PINNED, true),
            )
        val n = (Vendor.shared as? BaseIsland)?.notification(spec)
        if (n == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val type =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            } else {
                0
            }
        val ok = runCatching { ServiceCompat.startForeground(this, ID, n, type) }.isSuccess
        if (!ok) {
            stopSelf()
            return START_NOT_STICKY
        }
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        super.onDestroy()
    }

    companion object {

        const val ID = 0x7a01

        const val ACTION_STOP = "b.ai.island.STOP"

        fun push(ctx: Context, spec: IslandSpec): Boolean = runCatching {
            val i =
                Intent(ctx, IslandSvc::class.java)
                    .putExtra(IslandSpec.K_TITLE, spec.title)
                    .putExtra(IslandSpec.K_TEXT, spec.text)
                    .putExtra(IslandSpec.K_PROGRESS, spec.progress)
                    .putExtra(IslandSpec.K_RUN, spec.stage == Stage.RUN)
                    .putExtra(IslandSpec.K_PINNED, spec.pinned)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ContextCompat.startForegroundService(ctx, i)
            } else {
                ctx.startService(i)
            }
            true
        }
            .getOrDefault(false)

        fun stop(ctx: Context) {
            runCatching { ctx.stopService(Intent(ctx, IslandSvc::class.java)) }
            (ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(ID)
        }
    }
}
