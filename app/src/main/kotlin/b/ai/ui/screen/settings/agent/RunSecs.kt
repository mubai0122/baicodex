/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Run history block for the automation page: the newest finished run of every scheduled task and
 * workflow, expandable to the full report, so a tapped notification always has a readable result.
 */

package b.ai.ui.screen.settings.agent

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.flow.Flows
import b.ai.core.task.alarm.Runs
import b.ai.core.task.alarm.Schedules
import b.ai.device.sys.alarm.Alarms
import b.ai.ui.screen.settings.kit.FollowBlock
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.tap

// Automation page section: latest run per task / flow, newest first.
internal fun LazyListScope.autoHistorySec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_run_hist), stringResource(R.string.se_run_hist_sub))
        SeCard { RunHistory() }
    }
}//run history section

// One expandable row per owner; tapping shows the full report that the notification only teases.
@Composable
private fun RunHistory() {
    var rev by remember { mutableStateOf(0) }
    var openAt by remember { mutableStateOf(-1L) }
    val rows = remember(rev) {
        val tasks = Schedules.list.mapNotNull { s ->
            Runs.list(Runs.TASK, s.id).firstOrNull()?.let {
                s.prompt.replace("\n", " ").take(18) to it
            }
        }
        val flows = Flows.list.mapNotNull { f ->
            Runs.list(Runs.FLOW, f.id).firstOrNull()?.let { f.name to it }
        }
        (tasks + flows).sortedByDescending { it.second.at }.take(6)
    }
    if (rows.isEmpty()) {
        Text(stringResource(R.string.se_run_none), fontSize = 12.sp, color = TextSecondary)
        return
    }
    rows.forEachIndexed { i, row ->
        val name = row.first
        val run = row.second
        if (i > 0) Spacer(Modifier.height(10.dp))
        val open = openAt == run.at
        Column(
            Modifier.fillMaxWidth().tap {
                openAt = if (open) -1L else run.at
            }
        ) {
            Row(Modifier.fillMaxWidth().heightIn(min = 40.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f).padding(end = 8.dp)) {
                    Text(
                        name + " · " + stringResource(if (run.ok) R.string.se_run_ok else R.string.se_run_fail),
                        fontSize = 13.sp,
                        color = if (run.ok) TextPrimary else DangerRed
                    )
                    Text(
                        Alarms.fmt(run.at) + (if (run.ok) "" else " · " + stringResource(R.string.se_run_fail)),
                        fontSize = 10.5.sp,
                        color = TextSecondary
                    )
                }
                Text(
                    stringResource(if (open) R.string.se_backup_hide else R.string.se_backup_show),
                    fontSize = 12.sp,
                    color = AccentBlue
                )
            }
            FollowBlock(open) {
                Text(
                    run.text.trim().ifBlank { stringResource(R.string.se_run_none) },
                    fontSize = 11.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
        }
    }
    Spacer(Modifier.height(10.dp))
    //Clearing drops every owner's file; the rows disappear on the next recompose.
    Text(
        stringResource(R.string.se_run_clear),
        fontSize = 12.5.sp,
        color = if (rows.isEmpty()) TextSecondary else OkGreen,
        modifier = Modifier.tap {
            Schedules.list.forEach { Runs.clear(Runs.TASK, it.id) }
            Flows.list.forEach { Runs.clear(Runs.FLOW, it.id) }
            rev++
        }.padding(vertical = 6.dp)
    )
}//run history rows