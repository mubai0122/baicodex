/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.agent.sec

import android.widget.Toast
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.backup.Backups
import b.ai.core.data.io.store.Opener
import b.ai.core.data.log.Logs
import b.ai.core.misc.time.Dates
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.kit.FollowBlock
import b.ai.ui.screen.settings.kit.switchHaptic
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay

private val DAY_FMT = Dates.of("yyyy-MM-dd", Locale.US)

internal fun LazyListScope.logSec() {
    item {
        SectionTitle(stringResource(R.string.se_pg_log), stringResource(R.string.se_pg_log_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_log))
        SeCard {
            val haptic = switchHaptic()
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.se_log_on),
                        fontSize = 13.5.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.se_log_on_sub),
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = Cfg.logOn,
                    onCheckedChange = {
                        haptic()
                        Cfg.logOn = it
                    },
                )
            }
            FollowBlock(Cfg.logOn) {
                KeepDaysField(Cfg.logKeepDays) {
                    Cfg.logKeepDays = it
                    Logs.purge()
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.se_log_crypt),
                        fontSize = 13.5.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.se_log_crypt_sub),
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(checked = true, onCheckedChange = null, enabled = false)
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_pg_log), stringResource(R.string.se_pg_log_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_pg_log))
        SeCard { LogTools() }
    }
}

@Composable
private fun LogTools() {
    val ctx = LocalContext.current
    var open by remember { mutableStateOf(false) }
    var rev by remember { mutableStateOf(0) }
    var askWipe by remember { mutableStateOf(false) }
    var daysOpen by remember { mutableStateOf(false) }
    val days = remember(rev) { Logs.days() }
    val dir = remember { Logs.root() }
    val size = remember(rev, dir) { Backups.sizeText(dir) }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.se_log_stat),
            fontSize = 13.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (days.isEmpty()) stringResource(R.string.se_log_stat_none)
            else stringResource(R.string.se_log_stat_v, days.size, size),
            fontSize = 11.5.sp,
            color = TextSecondary,
        )
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).tap {
            open = !open
            if (open) rev++
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.se_log_view),
            fontSize = 13.5.sp,
            color = TextPrimary,
            modifier = Modifier.weight(1f),
        )
        Text(
            if (open) stringResource(R.string.se_backup_hide)
            else stringResource(R.string.se_backup_show),
            fontSize = 12.sp,
            color = AccentBlue,
        )
    }
    FollowBlock(open) {
        val today = remember(rev) { DAY_FMT.format(Date()) }
        val body = remember(rev, today) { Logs.read(today).takeLast(6000) }
        if (body.isBlank()) {
            Text(
                stringResource(R.string.se_log_none),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        } else {
            Text(
                body,
                fontSize = 10.5.sp,
                color = TextSecondary,
                fontWeight = FontWeight.Normal,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
    }
    val todayName = remember(rev) { DAY_FMT.format(Date()) }
    fun fail(msg: String) {
        Toast.makeText(ctx, ctx.getString(R.string.se_log_fail, msg), Toast.LENGTH_SHORT).show()
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).tap {
            val f = java.io.File(Logs.root(), "$todayName.log")
            if (!f.isFile) {
                Toast.makeText(ctx, ctx.getString(R.string.se_log_none_today), Toast.LENGTH_SHORT)
                    .show()
            } else {
                Opener.share(ctx, f.absolutePath)?.let { fail(it) }
            }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.se_log_share_today),
                fontSize = 13.5.sp,
                color = TextPrimary,
            )
            Text(
                stringResource(R.string.se_log_share_today_d),
                fontSize = 10.5.sp,
                color = TextSecondary,
            )
        }
        Text(stringResource(R.string.se_log_act_share), fontSize = 12.sp, color = AccentBlue)
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).tap { daysOpen = !daysOpen },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.se_log_share_other),
                fontSize = 13.5.sp,
                color = TextPrimary,
            )
            Text(
                stringResource(R.string.se_log_share_other_d),
                fontSize = 10.5.sp,
                color = TextSecondary,
            )
        }
        Text(
            if (daysOpen) stringResource(R.string.se_backup_hide)
            else stringResource(R.string.se_backup_show),
            fontSize = 12.sp,
            color = AccentBlue,
        )
    }
    FollowBlock(daysOpen) {
        val hist =
            remember(rev, daysOpen, todayName) {
                Logs.days().filter { it != todayName }.reversed()
            }
        if (hist.isEmpty()) {
            Text(
                stringResource(R.string.se_log_none),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.padding(vertical = 6.dp),
            )
        }
        hist.forEach { d ->
            val f = remember(d) { java.io.File(Logs.root(), "$d.log") }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 40.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(d, fontSize = 12.5.sp, color = TextPrimary)
                    Text(Backups.sizeText(f), fontSize = 10.sp, color = TextSecondary)
                }
                Text(
                    stringResource(R.string.se_log_act_share),
                    fontSize = 12.sp,
                    color = AccentBlue,
                    modifier =
                        Modifier.tap {
                            Opener.share(ctx, f.absolutePath)?.let { fail(it) }
                        },
                )
                Spacer(Modifier.width(14.dp))
                Text(
                    stringResource(R.string.se_log_act_open),
                    fontSize = 12.sp,
                    color = AccentBlue,
                    modifier =
                        Modifier.tap {
                            Opener.open(ctx, f.absolutePath)?.let { fail(it) }
                        },
                )
            }
        }
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp).tap {
            Opener.openDir(ctx, Logs.root().absolutePath)?.let { fail(it) }
        },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.se_log_open_dir), fontSize = 13.5.sp, color = TextPrimary)
            Text(
                stringResource(R.string.se_log_open_dir_d),
                fontSize = 10.5.sp,
                color = TextSecondary,
            )
        }
        Text(stringResource(R.string.se_log_act_open), fontSize = 12.sp, color = AccentBlue)
    }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            stringResource(R.string.se_log_wipe),
            fontSize = 13.5.sp,
            color = AccentBlue,
            modifier = Modifier.weight(1f).tap { askWipe = true },
        )
    }
    HostInOverlay(askWipe) {
        if (askWipe) {
            WipeConfirmDialog(
                onCancel = { askWipe = false },
                onConfirm = {
                    askWipe = false
                    val n = Logs.wipe()
                    Toast.makeText(
                            ctx,
                            ctx.getString(R.string.se_log_wipe_ok, n),
                            Toast.LENGTH_SHORT,
                        )
                        .show()
                    rev++
                },
            )
        }
    }
}

@Composable
private fun WipeConfirmDialog(onCancel: () -> Unit, onConfirm: () -> Unit) {
    var left by remember { mutableStateOf(5) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            left -= 1
        }
    }
    ScrimCard(onDismiss = onCancel) {
        Text(
            stringResource(R.string.se_log_wipe_ask_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.se_log_wipe_ask_d), fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                stringResource(R.string.se_log_wipe_cancel),
                fontSize = 13.sp,
                color = TextPrimary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onCancel() }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
            )
            Spacer(Modifier.width(8.dp))
            Text(
                if (left > 0) stringResource(R.string.se_log_wipe_wait, left)
                else stringResource(R.string.se_log_wipe_now),
                fontSize = 13.sp,
                color = if (left > 0) TextSecondary else OnAccent,
                modifier =
                    Modifier.liquidBg(
                            RoundedCornerShape(10.dp),
                            tint = if (left > 0) SurfaceMuted else AccentBlue,
                        )
                        .tap(enabled = left <= 0) { onConfirm() }
                        .padding(horizontal = 16.dp, vertical = 9.dp),
            )
        }
    }
}
