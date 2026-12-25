/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.alarm

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import b.ai.App
import b.ai.MainActivity
import b.ai.R
import b.ai.agent.flow.Flow
import b.ai.agent.flow.Flows
import b.ai.core.misc.time.Dates
import b.ai.core.task.alarm.Schedules
import b.ai.core.task.alarm.Task
import b.ai.net.api.llm.text
import java.util.Date
import java.util.Locale

object Alarms {
    const val CH = "bai_task"
    const val EXTRA_ID = "task_id"
    const val EXTRA_PROMPT = "task_prompt"
    const val ACTION_FIRE = "b.ai.action.TASK_FIRE"
    const val EXTRA_FLOW = "flow_id"
    const val ACTION_FLOW = "b.ai.action.FLOW_FIRE"

    private const val FLOW_CH = "bai_flow"

    private fun am(c: Context): AlarmManager = c.getSystemService(AlarmManager::class.java)

    fun canExact(c: Context): Boolean =
        Build.VERSION.SDK_INT < 31 ||
            runCatching { am(c).canScheduleExactAlarms() }.getOrDefault(true)

    fun ensureChannel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(CH) != null) return
        nm.createNotificationChannel(
            NotificationChannel(CH, "定时任务", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "到点提醒并执行定时任务"
                enableVibration(true)
            },
        )
    }

    private fun fireIntent(c: Context, t: Task): PendingIntent {
        val i =
            Intent(c, TaskReceiver::class.java)
                .setAction("$ACTION_FIRE.${t.id}")
                .putExtra(EXTRA_ID, t.id)
        return PendingIntent.getBroadcast(
            c,
            t.id.hashCode(),
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun schedule(c: Context, t: Task) {
        if (!t.on || t.at <= 0L) return
        val a = am(c)
        val pi = fireIntent(c, t)
        val exact = canExact(c)
        runCatching {
            if (exact) {
                a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.at, pi)
            } else {
                a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.at, pi)
            }
        }
    }

    fun cancel(c: Context, id: String) {
        val t = Schedules.byId(id) ?: return
        runCatching { am(c).cancel(fireIntent(c, t)) }
    }

    private fun flowChannel(c: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = c.getSystemService(NotificationManager::class.java)
        if (nm.getNotificationChannel(FLOW_CH) != null) return
        nm.createNotificationChannel(
            NotificationChannel(FLOW_CH, "工作流进度", NotificationManager.IMPORTANCE_LOW).apply {
                description = "工作流跑到第几步的进度提示"
            },
        )
    }

    private fun flowIntent(c: Context, f: Flow): PendingIntent {
        val i =
            Intent(c, TaskReceiver::class.java)
                .setAction("$ACTION_FLOW.${f.id}")
                .putExtra(EXTRA_FLOW, f.id)
        return PendingIntent.getBroadcast(
            c,
            f.id.hashCode(),
            i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
    }

    fun scheduleFlow(c: Context, f: Flow) {
        if (!f.on || f.at <= 0L || f.steps.isEmpty()) return
        val a = am(c)
        val pi = flowIntent(c, f)
        runCatching {
            if (canExact(c)) {
                a.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, f.at, pi)
            } else {
                a.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, f.at, pi)
            }
        }
    }

    fun cancelFlow(c: Context, id: String) {
        val f = Flows.byId(id) ?: return
        runCatching { am(c).cancel(flowIntent(c, f)) }
    }

    fun notifyFlowText(f: Flow, text: String) {
        val c = b.ai.App.self
        flowChannel(c)
        val n =
            NotificationCompat.Builder(c, FLOW_CH)
                .setSmallIcon(R.drawable.ic_stat_baicodex)
                .setContentTitle("工作流「" + f.name.take(16) + "」")
                .setContentText(text)
                .setStyle(NotificationCompat.BigTextStyle().bigText(text))
                .setOnlyAlertOnce(true)
                .setOngoing(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .build()
        runCatching {
            c.getSystemService(NotificationManager::class.java).notify(f.id.hashCode(), n)
        }
    }

    fun notifyFlowDone(f: Flow, ok: Boolean, text: String) {
        val c = b.ai.App.self
        ensureChannel(c)
        val open =
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val pi =
            PendingIntent.getActivity(
                c,
                f.id.hashCode() + 3,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val n =
            NotificationCompat.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat_baicodex)
                .setContentTitle((if (ok) "工作流完成：" else "工作流失败：") + f.name.take(16))
                .setContentText(text.replace("\n", " ").take(80))
                .setStyle(NotificationCompat.BigTextStyle().bigText(text.take(1500)))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        runCatching {
            c.getSystemService(NotificationManager::class.java).notify(f.id.hashCode(), n)
        }
    }

    fun rescheduleAll(c: Context) {
        ensureChannel(c)
        Flows.init(c)
        val now = System.currentTimeMillis()
        Schedules.list.forEach { t ->
            if (!t.on) return@forEach
            if (t.at <= now) {
                if (t.daily) {
                    val next = Schedules.rollForward(t.at, true, now)
                    Schedules.touch(t.id, next)
                    schedule(c, t.copy(at = next))
                } else {
                    Schedules.toggle(t.id, false)
                }
            } else {
                schedule(c, t)
            }
        }

        Flows.list.forEach { f ->
            if (!f.on || f.steps.isEmpty()) return@forEach
            if (f.at <= now) {
                if (f.daily) {
                    val next = Schedules.rollForward(f.at, true, now)
                    Flows.touch(f.id, next)
                    scheduleFlow(c, f.copy(at = next))
                } else {
                    Flows.toggle(f.id, false)
                }
            } else {
                scheduleFlow(c, f)
            }
        }
    }

    fun notify(c: Context, t: Task) {
        ensureChannel(c)
        val open =
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_PROMPT, t.prompt)
        val pi =
            PendingIntent.getActivity(
                c,
                t.id.hashCode() + 7,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val n =
            NotificationCompat.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat_baicodex)
                .setContentTitle("定时任务到点")
                .setContentText(t.prompt.replace("\n", " ").take(80))
                .setStyle(NotificationCompat.BigTextStyle().bigText(t.prompt))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        runCatching {
            c.getSystemService(NotificationManager::class.java).notify(t.id.hashCode(), n)
        }
    }

    fun notifyTaskDone(id: String, t: Task?, ok: Boolean, text: String) {
        val c = b.ai.App.self
        ensureChannel(c)
        val open =
            Intent(c, MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
                .putExtra(EXTRA_ID, id)
        val pi =
            PendingIntent.getActivity(
                c,
                id.hashCode() + 11,
                open,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val title =
            (if (ok) "定时任务完成：" else "定时任务失败：") + (t?.prompt?.replace("\n", " ")?.take(16) ?: "任务")
        val n =
            NotificationCompat.Builder(c, CH)
                .setSmallIcon(R.drawable.ic_stat_baicodex)
                .setContentTitle(title)
                .setContentText(text.replace("\n", " ").take(80))
                .setStyle(NotificationCompat.BigTextStyle().bigText(text.take(1500)))
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
        runCatching { c.getSystemService(NotificationManager::class.java).notify(id.hashCode(), n) }
    }

    fun openExactAlarmSettings(c: Context) {
        if (Build.VERSION.SDK_INT < 31) return
        runCatching {
            c.startActivity(
                Intent(
                        Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,
                        Uri.parse("package:${c.packageName}"),
                    )
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun batteryOk(c: Context): Boolean = runCatching {
        c.getSystemService(android.os.PowerManager::class.java)
            .isIgnoringBatteryOptimizations(c.packageName)
    }
        .getOrDefault(true)

    fun openBatterySettings(c: Context) {
        runCatching {
            c.startActivity(
                Intent(
                        Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:${c.packageName}"),
                    )
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }
    }

    fun fmt(at: Long): String = Dates.of("MM-dd HH:mm", Locale.CHINA).format(Date(at))
}
