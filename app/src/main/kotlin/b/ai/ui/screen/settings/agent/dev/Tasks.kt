/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.agent.dev

import android.Manifest
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.misc.time.Dates
import b.ai.core.perm.Perms
import b.ai.core.task.alarm.Schedules
import b.ai.core.task.alarm.Task
import b.ai.device.sys.alarm.Alarms
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.tap
import java.util.Date
import java.util.Locale

object IntentInbox {
    var prompt by mutableStateOf<String?>(null)
}

@Composable
fun TaskDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val fmtTime = remember { Dates.of("HH:mm", Locale.CHINA) }
    val fmtDate = remember { Dates.of("yyyy-MM-dd", Locale.CHINA) }
    val now = remember { Date() }
    var prompt by remember { mutableStateOf("") }
    var time by remember { mutableStateOf(fmtTime.format(now)) }
    var date by remember { mutableStateOf(fmtDate.format(now)) }
    var daily by remember { mutableStateOf(true) }
    var auto by remember { mutableStateOf(true) }
    var err by remember { mutableStateOf("") }
    val tasks = Schedules.list
    val exact = Alarms.canExact(ctx)
    val battery = Alarms.batteryOk(ctx)
    val notice =
        android.os.Build.VERSION.SDK_INT < 33 ||
            Perms.granted(ctx, Manifest.permission.POST_NOTIFICATIONS)

    ScrimCard(onDismiss = onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tk_title),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.tk_close),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(horizontal = 10.dp, vertical = 5.dp),
            )
        }
        Spacer(Modifier.height(6.dp))
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 380.dp)
                .verticalScroll(glassScrollState()),
        ) {
            PermRow(stringResource(R.string.tk_exact), exact, stringResource(R.string.tk_grant)) {
                Alarms.openExactAlarmSettings(ctx)
            }
            PermRow(
                stringResource(R.string.tk_battery),
                battery,
                stringResource(R.string.tk_to_settings),
            ) {
                Alarms.openBatterySettings(ctx)
            }
            PermRow(
                stringResource(R.string.tk_notice),
                notice,
                stringResource(R.string.tk_to_settings),
            ) {
                Perms.openAppSettings(ctx)
            }

            Field(
                label = stringResource(R.string.tk_what),
                value = prompt,
                onValueChange = { prompt = it },
                placeholder = stringResource(R.string.tk_what_hint),
                singleLine = false,
                minLines = 3,
            )
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) {
                    Field(stringResource(R.string.tk_time), time, { time = it }, "08:30")
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    Field(stringResource(R.string.tk_date), date, { date = it }, "2026-01-01")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PolicyChip(stringResource(R.string.tk_daily), daily) { daily = true }
                PolicyChip(stringResource(R.string.tk_once), !daily) { daily = false }
                PolicyChip(stringResource(R.string.tk_auto), auto) { auto = !auto }
            }
            if (err.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(err, fontSize = 11.sp, color = DangerRed)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                stringResource(R.string.tk_save),
                fontSize = 13.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.fillMaxWidth()
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                        .tap {
                            val at = parseAt(date, time, daily)
                            if (prompt.isBlank()) {
                                err = ctx.getString(R.string.tk_err_no_prompt)
                            } else if (at == null) {
                                err = ctx.getString(R.string.tk_err_time)
                            } else {
                                err = ""
                                val t = Schedules.add(prompt, at, daily, auto)
                                Alarms.schedule(ctx, t)
                                prompt = ""
                            }
                        }
                        .padding(vertical = 10.dp),
            )
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.tk_list),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
            )
            if (tasks.isEmpty()) {
                Text(
                    stringResource(R.string.tk_empty),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                tasks.forEach { t -> TaskRow(t, exact) }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.tk_note),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
internal fun PermRow(label: String, ok: Boolean, action: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 11.sp, color = TextPrimary)
        Spacer(Modifier.width(6.dp))
        Text(
            if (ok) stringResource(R.string.tk_ready) else stringResource(R.string.tk_off),
            fontSize = 10.sp,
            color = if (ok) OkGreen else DangerRed,
        )
        Spacer(Modifier.weight(1f))
        if (!ok) {
            Text(
                action,
                fontSize = 10.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft)
                        .tap { onClick() }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
            )
        }
    }
}

@Composable
internal fun TaskRow(t: Task, exact: Boolean) {
    val ctx = LocalContext.current
    val haptic = switchHaptic()
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 3.dp)
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                (if (t.daily) stringResource(R.string.tk_every) + " " else "") +
                    Alarms.fmt(t.at) +
                    if (t.on) "" else stringResource(R.string.tk_paused),
                fontSize = 12.sp,
                color = if (!t.on) TextSecondary else if (exact) TextPrimary else DangerRed,
            )
            Text(
                t.prompt.replace("\n", " ").take(46),
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        SeSwitch(
            checked = t.on,
            onCheckedChange = { on ->
                haptic()
                Schedules.toggle(t.id, on)
                if (on) Alarms.schedule(ctx, t) else Alarms.cancel(ctx, t.id)
            },
            colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
            modifier = Modifier.height(28.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.tk_del),
            fontSize = 11.sp,
            color = DangerRed,
            modifier =
                Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                    .tap {
                        Alarms.cancel(ctx, t.id)
                        Schedules.remove(t.id)
                    }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
        )
    }
}

internal fun parseAt(date: String, time: String, daily: Boolean): Long? {
    val fmt = Dates.of("yyyy-MM-dd HH:mm", Locale.CHINA)
    fmt.isLenient = false
    val d = runCatching { fmt.parse("${date.trim()} ${time.trim()}") }.getOrNull() ?: return null
    val now = System.currentTimeMillis()
    val at = d.time
    if (at > now) return at
    return if (daily) Schedules.rollForward(at, true, now) else null
}
