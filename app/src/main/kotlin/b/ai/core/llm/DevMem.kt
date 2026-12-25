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

package b.ai.core.llm

import android.app.ActivityManager
import android.content.Context
import android.os.Build

object DevMem {
    data class Info(val total: Long, val avail: Long, val low: Boolean)

    fun info(ctx: Context): Info = runCatching {
        val am = ctx.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val mi = ActivityManager.MemoryInfo()
        am.getMemoryInfo(mi)
        Info(mi.totalMem, mi.availMem, mi.lowMemory)
    }
        .getOrDefault(Info(0L, 0L, false))

    fun ratio(ctx: Context, modelBytes: Long): Double {
        val t = info(ctx).total
        return if (t <= 0L || modelBytes <= 0L) 0.0 else modelBytes.toDouble() / t.toDouble()
    }

    fun risk(ratio: Double): Int =
        when {
            ratio >= 0.9 -> 2
            ratio >= 0.6 -> 1
            else -> 0
        }

    fun soc(): String = runCatching {
        val model = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MODEL else ""
        val man = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) Build.SOC_MANUFACTURER else ""
        listOf(man, model).filter { it.isNotBlank() }.joinToString(" ").ifBlank { Build.HARDWARE }
    }
        .getOrDefault(Build.HARDWARE)
}
