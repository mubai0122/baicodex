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

package b.ai.device.sys.keep

import android.content.Context
import android.net.wifi.WifiManager
import android.os.PowerManager
import b.ai.App

object Keep {

    private const val TAG_WAKE = "baicodex:task"

    private const val TAG_WIFI = "baicodex:wifi"

    private const val TIMEOUT_MS = 30 * 60 * 1000L

    private var count = 0

    private var wake: PowerManager.WakeLock? = null

    private var wifi: WifiManager.WifiLock? = null

    @Synchronized
    fun acquire() {
        count++
        if (count > 1) {
            runCatching { wake?.acquire(TIMEOUT_MS) }
            return
        }
        val app = App.self
        if (wake == null) {
            val pm = app.getSystemService(Context.POWER_SERVICE) as? PowerManager

            wake =
                pm?.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, TAG_WAKE)?.apply {
                    setReferenceCounted(false)
                }
        }
        runCatching { wake?.acquire(TIMEOUT_MS) }
        if (wifi == null) {
            val wm = app.applicationContext.getSystemService(Context.WIFI_SERVICE) as? WifiManager

            @Suppress("DEPRECATION")
            wifi =
                wm?.createWifiLock(WifiManager.WIFI_MODE_FULL_HIGH_PERF, TAG_WIFI)?.apply {
                    setReferenceCounted(false)
                }
        }
        runCatching { wifi?.acquire() }
    }

    @Synchronized
    fun release() {
        if (count > 0) count--
        if (count > 0) return
        runCatching { if (wake?.isHeld == true) wake?.release() }
        runCatching { if (wifi?.isHeld == true) wifi?.release() }
    }

    @Synchronized fun held(): Boolean = count > 0
}
