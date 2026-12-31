/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 11:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Miuix dialogs that set up a private chat.
 *
 * The mode picker offers the three write-through ways of a private chat: a temporary row, a
 * password protected vault row and memory only. Choosing the vault asks for the password and the
 * access timing first, with a three second read delay because a forgotten password has no recovery.
 */
package b.ai.ui.screen.chat.main.menu

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.model.chat.PinCode
import b.ai.core.model.chat.opt.PrivAccessChoices
import b.ai.core.model.chat.opt.PrivMode
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.kit.dlg.PinDots
import b.ai.ui.widget.kit.dlg.PinHint
import b.ai.ui.widget.kit.dlg.PinPad
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.delay
import top.yukonga.miuix.kmp.window.WindowDialog

/** Seconds the vault notice must be read before the password can be confirmed */
private const val PRIV_READ_SECONDS = 3

/** Picker of the three private chat modes, opened when privacy is switched on */
@Composable
internal fun PrivPickDialog(picked: PrivMode, onPick: (PrivMode) -> Unit, onClose: () -> Unit) {
    WindowDialog(
        show = true,
        title = stringResource(R.string.priv_pick_title),
        summary = stringResource(R.string.priv_sec_sub),
        onDismissRequest = onClose,
    ) {
        Column(Modifier.fillMaxWidth()) {
            PrivMode.picks.forEachIndexed { i, mode ->
                if (i > 0) Spacer(Modifier.height(8.dp))
                Column(
                    Modifier.fillMaxWidth()
                        .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                        .tap { onPick(mode) }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    Text(
                        stringResource(mode.labelRes),
                        fontSize = 14.sp,
                        fontWeight = if (mode == picked) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (mode == picked) AccentBlue else TextPrimary,
                    )
                    Spacer(Modifier.height(2.dp))
                    mode.descRes?.let { d ->
                        Text(
                            stringResource(d),
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Text(
                stringResource(R.string.lock_cancel),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier =
                    Modifier.fillMaxWidth()
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(vertical = 11.dp),
            )
        }
    }
}

/** Password and access timing of a new vault chat, with a forced read delay before confirming */
@Composable
internal fun PrivVaultDialog(onConfirm: (String, Int) -> Unit, onClose: () -> Unit) {
    var pw by remember { mutableStateOf("") }
    var policy by remember { mutableStateOf(PrivAccessChoices.first()) }
    var left by remember { mutableIntStateOf(PRIV_READ_SECONDS) }
    LaunchedEffect(Unit) {
        while (left > 0) {
            delay(1000)
            left -= 1
        }
    }
    val ready = left <= 0 && PinCode.accepts(pw)
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.priv_mode_vault),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        // The warning stays in red: there is no way to recover a forgotten password
        PinHint(stringResource(R.string.priv_vault_pw_hint), true, Modifier.fillMaxWidth())
        Spacer(Modifier.height(6.dp))
        SelectField(
            label = stringResource(R.string.priv_vault_pick),
            value = lockPolicyLabel(policy),
            options = PrivAccessChoices,
            optionLabel = { lockPolicyLabel(it) },
            isSelected = { it == policy },
            onSelect = { policy = it },
        )
        Spacer(Modifier.height(10.dp))
        PinDots(pw, false)
        Spacer(Modifier.height(14.dp))
        PinPad(value = pw, onChange = { pw = it })
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                stringResource(R.string.lock_cancel),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(vertical = 11.dp),
            )
            Text(
                if (left > 0) stringResource(R.string.priv_read_wait, left)
                else stringResource(R.string.lock_ok),
                fontSize = 12.sp,
                textAlign = TextAlign.Center,
                color = if (ready) OnAccent else TextSecondary,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(
                            RoundedCornerShape(10.dp),
                            tint = if (ready) AccentBlue else SurfaceMuted,
                        )
                        .tap { if (ready) onConfirm(pw, policy) }
                        .padding(vertical = 11.dp),
            )
        }
    }
}