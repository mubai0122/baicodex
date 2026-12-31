/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:07
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.usage

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import b.ai.App
import b.ai.agent.run.prompt.PromptI18n
import java.util.Calendar

object Usage {
    data class App(val name: String, val minutes: Int)

    fun allow(c: Context): Boolean = runCatching {
        val om = c.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
        val mode =
            if (Build.VERSION.SDK_INT >= 29) {
                om.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    c.packageName,
                )
            } else {
                @Suppress("DEPRECATION")
                om.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    c.packageName,
                )
            }
        mode == AppOpsManager.MODE_ALLOWED
    }
        .getOrDefault(false)

    fun openPerm(c: Context) {
        runCatching {
            c.startActivity(
                Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
            .onFailure {
                runCatching {
                    c.startActivity(
                        Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                    )
                }
            }
    }

    fun today(c: Context): Pair<Int, List<App>> {
        val from =
            Calendar.getInstance()
                .apply {
                    set(Calendar.HOUR_OF_DAY, 0)
                    set(Calendar.MINUTE, 0)
                    set(Calendar.SECOND, 0)
                    set(Calendar.MILLISECOND, 0)
                }
                .timeInMillis
        val usm =
            c.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
                ?: return 0 to emptyList()
        val list =
            runCatching {
                usm.queryUsageStats(
                    UsageStatsManager.INTERVAL_DAILY,
                    from,
                    System.currentTimeMillis(),
                )
            }
                .getOrNull() ?: return 0 to emptyList()
        val pm = c.packageManager
        val agg = HashMap<String, Long>()
        list.forEach { s ->
            if (s.totalTimeInForeground <= 0L) return@forEach
            agg[s.packageName] = (agg[s.packageName] ?: 0L) + s.totalTimeInForeground
        }
        val total = (agg.values.sum() / 60_000L).toInt()
        val apps =
            agg.entries
                .sortedByDescending { it.value }
                .take(3)
                .map { e ->
                    val name = runCatching {
                        pm.getApplicationLabel(pm.getApplicationInfo(e.key, 0)).toString()
                    }
                        .getOrDefault(e.key)
                    App(name, (e.value / 60_000L).toInt())
                }
        return total to apps
    }

    fun hm(m: Int): String =
        if (m < 60) {
            "$m" + PromptI18n.pick("unit.min")
        } else {
            "${m / 60}" +
                PromptI18n.pick("unit.hour") +
                "${m % 60}" +
                PromptI18n.pick("unit.minShort")
        }
}
