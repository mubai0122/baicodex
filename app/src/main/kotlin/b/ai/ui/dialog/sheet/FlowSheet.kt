/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.dialog.sheet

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
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import b.ai.App
import b.ai.R
import b.ai.agent.flow.Flow
import b.ai.agent.flow.FlowRunner
import b.ai.agent.flow.FlowStep
import b.ai.agent.flow.Flows
import b.ai.core.misc.time.Dates
import b.ai.core.task.alarm.Schedules
import b.ai.device.sys.alarm.Alarms
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.kit.PolicyChip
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
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.tap
import java.util.Date
import java.util.Locale
import b.ai.ui.dialog.ScrimCard

private data class StepDraft(val task: String, val retry: Int, val onFail: String)

@Composable
fun FlowSheet(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val fmtTime = remember { Dates.of("HH:mm", Locale.CHINA) }
    val fmtDate = remember { Dates.of("yyyy-MM-dd", Locale.CHINA) }
    val now = remember { Date() }
    var name by remember { mutableStateOf("") }
    var steps by remember { mutableStateOf(listOf(StepDraft("", 1, "stop"))) }
    var time by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(fmtDate.format(now)) }
    var daily by remember { mutableStateOf(true) }
    var auto by remember { mutableStateOf(true) }
    var editId by remember { mutableStateOf("") }
    var err by remember { mutableStateOf("") }
    val flows = Flows.list

    ScrimCard(onDismiss = onClose) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                if (editId.isBlank()) stringResource(R.string.tx_228526dc)
                else stringResource(R.string.tx_7e33ff66),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                stringResource(R.string.tx_b15d9127),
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
                .heightIn(max = 430.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Text(
                stringResource(R.string.tx_31ce34b3),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Field(
                stringResource(R.string.tx_d7ec2d3f),
                name,
                { name = it },
                stringResource(R.string.tx_2ab5016f),
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.tx_ac635e14, Flows.MAX_STEPS),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
            )
            steps.forEachIndexed { i, s ->
                StepCard(
                    index = i,
                    draft = s,
                    canDel = steps.size > 1,
                    onTask = { v ->
                        steps = steps.toMutableList().also { it[i] = s.copy(task = v) }
                    },
                    onRetry = { r ->
                        steps = steps.toMutableList().also { it[i] = s.copy(retry = r) }
                    },
                    onFail = { f ->
                        steps = steps.toMutableList().also { it[i] = s.copy(onFail = f) }
                    },
                    onDel = { steps = steps.filterIndexed { k, _ -> k != i } },
                )
            }
            if (steps.size < Flows.MAX_STEPS) {
                GhostButton(stringResource(R.string.tx_48c0b024), Modifier.fillMaxWidth()) {
                    steps = steps + StepDraft("", 1, "stop")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Box(Modifier.weight(1f)) {
                    Field(stringResource(R.string.tx_6d489c3b), time, { time = it }, "08:30")
                }
                Spacer(Modifier.width(8.dp))
                Box(Modifier.weight(1f)) {
                    Field(stringResource(R.string.tx_4ff1e74e), date, { date = it }, "2026-01-01")
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PolicyChip(stringResource(R.string.tx_78623eae), daily) { daily = true }
                PolicyChip(stringResource(R.string.tx_db75b769), !daily) { daily = false }
                PolicyChip(stringResource(R.string.tx_25f61a7d), auto) { auto = !auto }
            }
            if (err.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(err, fontSize = 11.sp, color = DangerRed)
            }
            Spacer(Modifier.height(10.dp))
            Text(
                if (editId.isBlank()) stringResource(R.string.tx_8fedcfe7)
                else stringResource(R.string.tx_c5575b3f),
                fontSize = 13.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.fillMaxWidth()
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                        .tap {
                            val valid = steps.filter { it.task.isNotBlank() }
                            val at = if (time.isBlank()) 0L else flowParseAt(date, time, daily)
                            when {
                                name.isBlank() -> err = App.self.getString(R.string.fl_name_ph)
                                valid.isEmpty() -> err = App.self.getString(R.string.fl_need_step)
                                time.isNotBlank() && at == null ->
                                    err = App.self.getString(R.string.fl_bad_time)
                                else -> {
                                    err = ""
                                    val list = valid.mapIndexed { i, s ->
                                        FlowStep(
                                            App.self.getString(R.string.fl_steps) + " " + (i + 1),
                                            s.task.trim(),
                                            s.retry,
                                            s.onFail,
                                        )
                                    }
                                    val f =
                                        if (editId.isBlank()) {
                                            Flows.add(name, list, at ?: 0L, daily, auto)
                                        } else {
                                            val old = Flows.byId(editId)
                                            val merged =
                                                (old ?: Flow(editId, name, list)).copy(
                                                    name = name,
                                                    steps = list,
                                                    auto = auto,
                                                    at = at ?: 0L,
                                                    daily = daily,
                                                    on = true,
                                                )
                                            Flows.update(merged)
                                            merged
                                        }
                                    if (f.at > 0L) Alarms.scheduleFlow(ctx, f)
                                    else Alarms.cancelFlow(ctx, f.id)
                                    name = ""
                                    steps = listOf(StepDraft("", 1, "stop"))
                                    time = ""
                                    editId = ""
                                    android.widget.Toast.makeText(
                                            ctx,
                                            b.ai.App.self.getString(R.string.tx_2d5c2af2) + f.name,
                                            android.widget.Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                }
                            }
                        }
                        .padding(vertical = 10.dp),
            )
            if (editId.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                GhostButton(stringResource(R.string.tx_cbb46593), Modifier.fillMaxWidth()) {
                    editId = ""
                    name = ""
                    steps = listOf(StepDraft("", 1, "stop"))
                    time = ""
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.tx_b0bf14a8),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = TextSecondary,
            )
            if (flows.isEmpty()) {
                Text(
                    stringResource(R.string.tx_acb7ed5c),
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(vertical = 6.dp),
                )
            } else {
                flows.forEach { f ->
                    FlowRow(
                        f = f,
                        onEdit = {
                            editId = f.id
                            name = f.name
                            steps =
                                f.steps
                                    .map { StepDraft(it.task, it.retry, it.onFail) }
                                    .ifEmpty { listOf(StepDraft("", 1, "stop")) }
                            time = if (f.at > 0L) fmtTime.format(Date(f.at)) else ""
                            date =
                                if (f.at > 0L) fmtDate.format(Date(f.at)) else fmtDate.format(now)
                            daily = f.daily
                            auto = f.auto
                        },
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.tx_5dda83bb),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}

@Composable
private fun StepCard(
    index: Int,
    draft: StepDraft,
    canDel: Boolean,
    onTask: (String) -> Unit,
    onRetry: (Int) -> Unit,
    onFail: (String) -> Unit,
    onDel: () -> Unit,
) {
    Column(
        Modifier.fillMaxWidth()
            .padding(top = 6.dp)
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.tx_69d06c37, index + 1),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            if (canDel) {
                Text(
                    stringResource(R.string.tx_2f4aaddd),
                    fontSize = 10.sp,
                    color = DangerRed,
                    modifier =
                        Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                            .tap { onDel() }
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                )
            }
        }
        Field(
            label = "",
            value = draft.task,
            onValueChange = onTask,
            placeholder = stringResource(R.string.tx_d11f8934),
            singleLine = false,
            minLines = 2,
        )
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.tx_37cd8040),
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            PolicyChip("0", draft.retry == 0) { onRetry(0) }
            PolicyChip("1", draft.retry == 1) { onRetry(1) }
            PolicyChip("2", draft.retry == 2) { onRetry(2) }
            PolicyChip("3", draft.retry == 3) { onRetry(3) }
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                stringResource(R.string.tx_41b17b34),
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            PolicyChip(stringResource(R.string.tx_a0b7f94f), draft.onFail.equals("stop", true)) {
                onFail("stop")
            }
            PolicyChip(stringResource(R.string.tx_92636e8c), draft.onFail.equals("skip", true)) {
                onFail("skip")
            }
        }
    }
}

@Composable
private fun FlowRow(f: Flow, onEdit: () -> Unit) {
    val ctx = LocalContext.current
    var running by remember { mutableStateOf(false) }
    Column(
        Modifier.fillMaxWidth()
            .padding(vertical = 3.dp)
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .tap { onEdit() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    f.name + if (f.on) "" else stringResource(R.string.tx_d70c841a),
                    fontSize = 12.sp,
                    color = if (f.on) TextPrimary else TextSecondary,
                )
                val head =
                    StringBuilder()
                        .append(f.steps.size)
                        .append(App.self.getString(R.string.fl_step_suffix))
                if (f.at > 0L) {
                    head
                        .append(" · ")
                        .append(
                            if (f.daily) stringResource(R.string.tx_552daf03)
                            else stringResource(R.string.tx_75b4235d),
                        )
                        .append(Alarms.fmt(f.at))
                    if (!f.auto) head.append(stringResource(R.string.tx_44544558))
                } else {
                    head.append(App.self.getString(R.string.fl_untimed))
                }
                Text(head.toString(), fontSize = 10.sp, color = TextSecondary)
                if (f.lastAt > 0L) {
                    Text(
                        App.self.getString(R.string.fl_last_run) +
                            Alarms.fmt(f.lastAt) +
                            if (f.lastOk) stringResource(R.string.tx_f28e75cf)
                            else
                                stringResource(R.string.tx_f73d0c19) +
                                    if (f.lastNote.isBlank()) ""
                                    else "：" + f.lastNote.replace("\n", " ").take(28),
                        fontSize = 10.sp,
                        color = if (f.lastOk) OkGreen else DangerRed,
                        maxLines = 1,
                    )
                }
            }
            Switch(
                checked = f.on,
                onCheckedChange = { on ->
                    Flows.toggle(f.id, on)
                    if (on) Alarms.scheduleFlow(ctx, f.copy(on = true))
                    else Alarms.cancelFlow(ctx, f.id)
                },
                colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue),
                modifier = Modifier.height(28.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                if (running) stringResource(R.string.tx_ec361222)
                else stringResource(R.string.tx_9873c205),
                fontSize = 11.sp,
                color = if (running) TextSecondary else AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft)
                        .tap(enabled = !running) {
                            running = true
                            FlowRunner.launchManual(f) { out ->
                                running = false
                                android.widget.Toast.makeText(
                                        ctx,
                                        if (out.ok)
                                            "「" +
                                                f.name +
                                                b.ai.App.self.getString(R.string.tx_10cee180)
                                        else
                                            "「" +
                                                f.name +
                                                b.ai.App.self.getString(R.string.tx_3fea387c),
                                        android.widget.Toast.LENGTH_SHORT,
                                    )
                                    .show()
                            }
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
            )
            Text(
                stringResource(R.string.tx_2f4aaddd),
                fontSize = 11.sp,
                color = DangerRed,
                modifier =
                    Modifier.background(DangerRedSoft, RoundedCornerShape(8.dp))
                        .tap {
                            Alarms.cancelFlow(ctx, f.id)
                            Flows.remove(f.id)
                        }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
            )
        }
    }
}

private fun flowParseAt(date: String, time: String, daily: Boolean): Long? {
    val fmt = Dates.of("yyyy-MM-dd HH:mm", Locale.CHINA)
    fmt.isLenient = false
    val d = runCatching { fmt.parse("${date.trim()} ${time.trim()}") }.getOrNull() ?: return null
    val at = d.time
    val now = System.currentTimeMillis()
    if (at > now) return at
    return if (daily) b.ai.core.task.alarm.Schedules.rollForward(at, true, now) else null
}
