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
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.content.ContextCompat
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.device.sys.keep.Keep

object Island {
    private val main = Handler(Looper.getMainLooper())

    private val impl: IslandImpl by lazy { Vendor.shared }

    private var pending: Runnable? = null

    private var running = false

    private fun defaultTitle(): String = App.self.getString(R.string.island_task_title)

    private fun clearPending() {
        pending?.let { main.removeCallbacks(it) }
        pending = null
    }

    fun taskStart(title: String, text: String) {
        clearPending()
        running = true

        Keep.acquire()
        val t = title.ifBlank { defaultTitle() }

        val body = if (Cfg.islandOn) text else App.self.getString(R.string.island_bg_keep)
        impl.show(IslandSpec(t, body, -1, Stage.RUN))
    }

    fun taskUpdate(title: String, text: String, progress: Int = -1) {
        if (!Cfg.islandOn || !running) return
        impl.show(IslandSpec(title.ifBlank { defaultTitle() }, text, progress, Stage.RUN))
    }

    fun taskDone(title: String, text: String) {
        running = false

        Keep.release()
        if (!Cfg.islandOn) {
            clearPending()
            impl.cancel()
            return
        }
        clearPending()

        val sec = if (Cfg.islandDone) Cfg.islandDoneSec.coerceIn(0, 3600) else 0
        val stay = if (sec > 0) sec else 8

        impl.show(
            IslandSpec(title.ifBlank { defaultTitle() }, text, 100, Stage.DONE, pinned = false),
        )
        val r = Runnable {
            pending = null
            impl.cancel()
        }
        pending = r
        main.postDelayed(r, stay * 1000L)
    }

    fun cancel() {
        running = false
        clearPending()

        Keep.release()
        impl.cancel()
    }

    fun blockedReason(): String? {
        if (!Cfg.islandOn) return null
        val c = App.self

        if (
            Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(c, Manifest.permission.POST_NOTIFICATIONS) !=
                    PackageManager.PERMISSION_GRANTED
        ) {
            return c.getString(R.string.island_no_perm)
        }
        val nm = c.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
        if (nm != null && !nm.areNotificationsEnabled()) return c.getString(R.string.island_no_perm)

        if ((Vendor.shared as? BaseIsland)?.channelOff() == true)
            return c.getString(R.string.island_ch_off)
        return null
    }
}
