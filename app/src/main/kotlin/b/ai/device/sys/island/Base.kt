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

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import b.ai.App
import b.ai.MainActivity
import b.ai.R

interface IslandImpl {

    fun show(spec: IslandSpec)

    fun cancel()
}

abstract class BaseIsland : IslandImpl {
    protected val ctx: Context
        get() = App.self

    protected open val channelId = "task_island"

    protected open val notifyId = IslandSvc.ID

    private val realChannel: String
        get() = channelId + "_v2"

    protected open fun channelName(): String = ctx.getString(R.string.island_ch_name)

    protected open fun importance(): Int = NotificationManager.IMPORTANCE_DEFAULT

    private fun ongoing(spec: IslandSpec) = spec.pinned

    protected fun hasPerm(): Boolean {
        if (Build.VERSION.SDK_INT < 33) return true
        return ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    fun channelOff(): Boolean {
        val nm =
            ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return false
        val ch = nm.getNotificationChannel(realChannel) ?: return false
        return ch.importance == NotificationManager.IMPORTANCE_NONE
    }

    private fun ensureChannel(nm: NotificationManager) {
        val exist = nm.getNotificationChannel(realChannel)
        if (exist != null) {

            if (
                exist.importance != NotificationManager.IMPORTANCE_NONE &&
                    exist.importance < importance()
            ) {
                runCatching { nm.deleteNotificationChannel(realChannel) }
            } else {
                return
            }
        }
        val ch =
            NotificationChannel(realChannel, channelName(), importance()).apply {
                setShowBadge(false)
                enableVibration(false)
                setSound(null, null)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            }
        nm.createNotificationChannel(ch)
    }

    protected fun prepare(): NotificationManager? {
        if (!hasPerm()) return null
        val nm =
            ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return null
        ensureChannel(nm)

        if (
            nm.getNotificationChannel(realChannel)?.importance ==
                NotificationManager.IMPORTANCE_NONE
        )
            return null
        return nm
    }

    protected val channelKey: String
        get() = realChannel

    protected fun openApp(): PendingIntent =
        PendingIntent.getActivity(
            ctx,
            0,
            Intent(ctx, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    protected fun stopIntent(): PendingIntent =
        PendingIntent.getService(
            ctx,
            7,
            Intent(ctx, IslandSvc::class.java).setAction(IslandSvc.ACTION_STOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )

    open fun notification(spec: IslandSpec): Notification? {
        if (prepare() == null) return null

        val b =
            NotificationCompat.Builder(ctx, realChannel)
                .setSmallIcon(R.drawable.ic_stat_baicodex)
                .setContentTitle(spec.title)
                .setContentText(spec.text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(spec.text))
                .setOngoing(ongoing(spec))
                .setOnlyAlertOnce(true)
                .setSilent(true)
                .setShowWhen(false)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setCategory(
                    if (spec.stage == Stage.RUN) NotificationCompat.CATEGORY_PROGRESS
                    else NotificationCompat.CATEGORY_STATUS,
                )
                .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
                .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
                .setContentIntent(openApp())

        if (spec.stage == Stage.RUN) {
            b.addAction(
                NotificationCompat.Action.Builder(
                        R.drawable.ic_stat_baicodex,
                        ctx.getString(R.string.island_stop),
                        stopIntent(),
                    )
                    .build(),
            )
        }
        if (spec.progress >= 0) {
            b.setProgress(100, spec.progress.coerceIn(0, 100), false)
        } else if (spec.stage == Stage.RUN) {
            b.setProgress(0, 0, true)
        } else {
            b.setProgress(0, 0, false)
        }
        decorate(b, spec)
        return runCatching { b.build() }.getOrNull()
    }

    protected open fun decorate(b: NotificationCompat.Builder, spec: IslandSpec) {}

    override fun show(spec: IslandSpec) {
        val n = notification(spec) ?: return

        if (IslandSvc.push(ctx, spec)) return

        val nm =
            ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        runCatching { nm.notify(notifyId, n) }
    }

    override fun cancel() {

        IslandSvc.stop(ctx)
    }
}
