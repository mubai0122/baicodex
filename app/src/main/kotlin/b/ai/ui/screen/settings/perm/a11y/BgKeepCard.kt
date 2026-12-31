/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.perm.a11y

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.device.sys.keep.BgKeep
import b.ai.device.sys.keep.BgResult
import b.ai.device.sys.keep.Recents
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeSwitch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

internal object BgKeepAsk {

    val kind = mutableStateOf<String?>(null)

    val pending = mutableStateOf<String?>(null)

    fun open(k: String) {
        kind.value = k
    }

    fun close() {
        kind.value = null
    }

    fun confirm(k: String) {
        kind.value = null
        pending.value = k
    }
}

private const val CD_GRANT = 2
private const val CD_REVOKE = 3
private const val CD_HIDE_OFF = 2

internal fun bgAskSeconds(kind: String): Int =
    when (kind) {
        "grant" -> CD_GRANT
        "revoke" -> CD_REVOKE
        "hideOff" -> CD_HIDE_OFF
        else -> CD_GRANT
    }

@Composable
internal fun BgKeepCard() {
    var busy by remember { mutableStateOf(false) }
    var result by remember { mutableStateOf<BgResult?>(null) }

    val channel = remember(Cfg.workMode) { BgKeep.channel() }
    val on = Cfg.bgKeepOn

    val act = BgKeepAsk.pending.value
    LaunchedEffect(act) {
        if (act == null) return@LaunchedEffect
        BgKeepAsk.pending.value = null
        busy = true
        result = null
        val r =
            withContext(Dispatchers.IO) {
                if (act == "revoke") BgKeep.revoke() else BgKeep.grant()
            }
        busy = false
        result = r
    }

    Column(
        Modifier.fillMaxWidth().alpha(if (busy) 0.6f else 1f),
    ) {
        if (on) {
            Text(
                stringResource(R.string.bgkeep_on, channel.label),
                fontSize = 11.sp,
                color = OkGreen,
            )
            Spacer(Modifier.height(8.dp))
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            if (on) {
                GhostButton(stringResource(R.string.bgkeep_revoke)) {
                    if (!busy) BgKeepAsk.open("revoke")
                }
            } else {
                PrimaryButton(stringResource(R.string.bgkeep_grant), enabled = !busy) {
                    BgKeepAsk.open("grant")
                }
            }
            if (busy) {
                Text(
                    stringResource(R.string.bgkeep_working),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }

        if (on) {
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.bgkeep_hide),
                        fontSize = 13.sp,
                        color = TextPrimary,
                    )
                    Text(
                        stringResource(R.string.bgkeep_hide_sub),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Spacer(Modifier.width(8.dp))
                SeSwitch(
                    checked = Cfg.bgHideRecents,
                    enabled = !busy,
                    onCheckedChange = { want ->
                        if (want) {

                            Cfg.bgHideRecents = true
                            Recents.apply(hide = true)
                        } else {
                            BgKeepAsk.open("hideOff")
                        }
                    },
                )
            }
        }
        result?.let { r ->
            Spacer(Modifier.height(8.dp))
            Text(
                if (r.ok) {
                    stringResource(R.string.bgkeep_ok, r.channel.label)
                } else {
                    stringResource(R.string.bgkeep_fail, r.step, r.detail)
                },
                fontSize = 11.sp,
                color = if (r.ok) OkGreen else DangerRed,
            )
        }
    }
}

@Composable
internal fun BgKeepAskDialog() {
    val kind = BgKeepAsk.kind.value ?: return
    val title =
        when (kind) {
            "grant" -> stringResource(R.string.bgkeep_grant_t)
            "revoke" -> stringResource(R.string.bgkeep_revoke_t)
            else -> stringResource(R.string.bgkeep_hide_off_t)
        }
    val body =
        when (kind) {
            "grant" -> stringResource(R.string.bgkeep_grant_b)
            "revoke" -> stringResource(R.string.bgkeep_revoke_b)
            else -> stringResource(R.string.bgkeep_hide_off_b)
        }
    val cd = bgAskSeconds(kind)
    ScrimCard(onDismiss = { BgKeepAsk.close() }) {
        Text(title, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(6.dp))
        Text(body, fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.bgkeep_cancel)) { BgKeepAsk.close() }
            Spacer(Modifier.width(10.dp))
            CountdownButton(seconds = cd, label = stringResource(R.string.bgkeep_confirm)) {
                if (kind == "hideOff") {
                    BgKeepAsk.close()

                    Cfg.bgHideRecents = false
                    Recents.apply(hide = false)
                } else {
                    BgKeepAsk.confirm(kind)
                }
            }
        }
    }
}

@Composable
private fun CountdownButton(seconds: Int, label: String, onFire: () -> Unit) {
    var left by remember(seconds) { mutableIntStateOf(seconds) }
    LaunchedEffect(seconds) {
        while (left > 0) {
            delay(1000)
            left -= 1
        }
    }
    if (left > 0) {
        PrimaryButton(
            text = stringResource(R.string.bgkeep_wait, left),
            enabled = false,
            onClick = {},
        )
    } else {
        PrimaryButton(label, enabled = true) { onFire() }
    }
}
