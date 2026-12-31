/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about.cfg

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Prefs
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcCheckRound
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeDivider
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.about.CfgResetGroup
import b.ai.ui.screen.settings.about.CfgResetGroups

// Keys restored per frame, small batches keep the bar alive without freezing the list
private const val RESET_BATCH = 4

// Pause between batches in milliseconds, long enough for a frame to draw the new progress
private const val RESET_BATCH_MS = 16L

/**
 * Restore defaults page: one tick row per setting group plus a select all switch, then the
 * action card with the progress bar. The whole page lives in one lazy item because the row
 * ticks, the counter and the running restore have to share one state holder.
 */
internal fun LazyListScope.cfgResetSec() {
    item { CfgResetBody() }
}

@Composable
private fun CfgResetBody() {
    val scope = rememberCoroutineScope()
    var picked by remember { mutableStateOf(emptySet<String>()) }
    var done by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf("") }
    // Shown when the action button is pressed without a single ticked group
    val emptyTip = stringResource(R.string.rs_empty)

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(
            stringResource(R.string.rs_title),
            stringResource(R.string.rs_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.rs_title),
        )
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    // The label flips once everything is ticked so the switch reads as a way back
                    Text(
                        stringResource(
                            if (cfgResetAllPicked(CfgResetGroups, picked)) R.string.rs_none
                            else R.string.rs_all
                        ),
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.rs_sel, cfgResetSelectedCount(CfgResetGroups, picked)),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = cfgResetAllPicked(CfgResetGroups, picked),
                    onCheckedChange = { on ->
                        // Turning the switch off clears the whole ticked set
                        picked = if (on) CfgResetGroups.map { it.id }.toSet() else emptySet()
                    },
                    enabled = !busy,
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                )
            }
            Spacer(Modifier.height(4.dp))
            SeDivider()
            CfgResetGroups.forEach { g ->
                ResetGroupRow(g, g.id in picked, !busy) { picked = cfgResetToggle(picked, g.id) }
            }
        }
        Spacer(Modifier.height(10.dp))
        SeCard {
            Text(stringResource(R.string.rs_tip), fontSize = 11.sp, color = TextSecondary)
            if (busy || total > 0) {
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { cfgResetProgress(done, total) },
                    modifier = Modifier.fillMaxWidth(),
                    color = AccentBlue,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (busy) stringResource(R.string.rs_progress, done, total)
                    else stringResource(R.string.rs_done, done, total),
                    fontSize = 11.sp,
                    color = TextPrimary,
                    fontWeight = FontWeight.Medium,
                )
            }
            if (tip.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(tip, fontSize = 11.sp, color = TextSecondary)
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                GhostButton(
                    if (busy) stringResource(R.string.rs_busy) else stringResource(R.string.rs_go),
                    modifier = Modifier.height(38.dp),
                ) {
                    if (busy) return@GhostButton
                    val plan = cfgResetPlan(CfgResetGroups, picked)
                    if (plan.isEmpty()) {
                        tip = emptyTip
                        return@GhostButton
                    }
                    busy = true
                    done = 0
                    total = plan.size
                    tip = ""
                    scope.launch {
                        var n = 0
                        for (k in plan) {
                            // Each key leaves the store and falls back to its shipped default
                            Cfg.resetKey(k)
                            n++
                            if (n % RESET_BATCH == 0) {
                                done = n
                                delay(RESET_BATCH_MS)
                            }
                        }
                        done = n
                        // One flush at the end keeps the store and the live state in step
                        withContext(Dispatchers.IO) { runCatching { Prefs.flushAll() } }
                        busy = false
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.rs_restart), fontSize = 10.sp, color = TextSecondary)
        }
    }
}

@Composable
private fun ResetGroupRow(
    g: CfgResetGroup,
    checked: Boolean,
    enabled: Boolean,
    onToggle: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .tap { if (enabled) onToggle() }
            .padding(vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // A ticked row carries the round check mark, an unticked one an empty circle
        if (checked) {
            IcCheckRound(color = AccentBlue, side = 18.dp)
        } else {
            Box(Modifier.size(18.dp).clip(CircleShape).border(1.dp, BorderGray, CircleShape))
        }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(stringResource(g.titleRes), fontSize = 13.sp, color = TextPrimary)
            Text(
                stringResource(R.string.rs_count, g.keys.size),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
}