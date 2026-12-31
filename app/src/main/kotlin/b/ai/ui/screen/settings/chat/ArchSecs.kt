/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25 03:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.chat

import android.widget.Toast
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.lazy.LazyListScope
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.ui.screen.chat.main.menu.LockPolicies
import b.ai.ui.screen.chat.main.menu.lockPolicyLabel
import b.ai.ui.widget.kit.dlg.PinSetDialog
import b.ai.ui.widget.kit.dlg.PinVerifyDialog
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.tap
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary

/**
 * Dialog state of the archive password section. The settings screen renders the dialogs through
 * [ArchDialogs] in its global overlay, since the section itself lives inside a lazy column.
 */
object ArchUi {
    /** First time setup, reached either from the switch or after the old password was verified */
    var set by mutableStateOf(false)

    /** Asking for the current archive password before it may be replaced */
    var change by mutableStateOf(false)

    /** Asking for the current archive password before the switch may be turned off */
    var off by mutableStateOf(false)

    val open: Boolean
        get() = set || change || off

    fun close() {
        set = false
        change = false
        off = false
    }
}

/** Renders the archive password dialogs; call it from the settings overlay */
@Composable
fun ArchDialogs() {
    val ctx = LocalContext.current
    if (ArchUi.change) {
        PinVerifyDialog(
            title = stringResource(R.string.arch_pw_old_title),
            hint = stringResource(R.string.arch_pw_old_hint),
            wrongText = stringResource(R.string.arch_pw_wrong),
            onClose = { ArchUi.change = false },
            onSubmit = { pw -> Agent.verifyArch(pw) },
            onBioOk = {
                // Biometric counts as the old password, so the new one can be typed right away
                ArchUi.change = false
                ArchUi.set = true
            },
            onSuccess = {
                ArchUi.change = false
                ArchUi.set = true
            },
        )
    }
    if (ArchUi.off) {
        PinVerifyDialog(
            title = stringResource(R.string.arch_pw_old_title),
            hint = stringResource(R.string.arch_pw_old_hint),
            wrongText = stringResource(R.string.arch_pw_wrong),
            onClose = { ArchUi.off = false },
            onSubmit = { pw -> Agent.verifyArch(pw) },
            onBioOk = {
                // Biometric success also unlocks the switch, the archived chats stay protected
                ArchUi.off = false
                Agent.setArchEnabled(false)
                Toast.makeText(ctx, R.string.arch_pw_off, Toast.LENGTH_SHORT).show()
            },
            onSuccess = {
                ArchUi.off = false
                Agent.setArchEnabled(false)
                Toast.makeText(ctx, R.string.arch_pw_off, Toast.LENGTH_SHORT).show()
            },
        )
    }
    if (ArchUi.set) {
        var policy by remember { mutableStateOf(Cfg.archPwPolicy) }
        PinSetDialog(
            title = stringResource(R.string.arch_pw_new_title),
            hint = stringResource(R.string.arch_pw_new_hint),
            confirmText = stringResource(R.string.pin_again),
            mismatchText = stringResource(R.string.pin_mismatch),
            onClose = { ArchUi.set = false },
            onConfirm = { pw ->
                ArchUi.set = false
                Cfg.archPwPolicy = policy
                if (Cfg.archPwHash.isEmpty()) Agent.setArchPassword(pw) else Agent.changeArchPassword(pw)
                Toast.makeText(ctx, R.string.arch_pw_done, Toast.LENGTH_SHORT).show()
            },
            note = stringResource(R.string.arch_pw_forget),
            above = {
                SelectField(
                    label = stringResource(R.string.lock_policy_title),
                    value = lockPolicyLabel(policy),
                    options = LockPolicies,
                    optionLabel = { lockPolicyLabel(it) },
                    isSelected = { it == policy },
                    onSelect = { policy = it },
                )
            },
        )
    }
}

/** Archive password section of the session page plus the entry into the privacy sub page */
internal fun LazyListScope.chatArchSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.arch_pw_switch),
            stringResource(R.string.arch_pw_switch_d),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.arch_pw_switch),
        )
        SeCard {
            val ctx = LocalContext.current
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.arch_pw_switch),
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        if (Cfg.archPwHash.isEmpty()) stringResource(R.string.arch_pw_none)
                        else stringResource(R.string.arch_pw_switch_d),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = Cfg.archPwOn,
                    onCheckedChange = { on ->
                        if (on) {
                            // Turning on without a stored password asks for one right away
                            if (Cfg.archPwHash.isEmpty()) ArchUi.set = true
                            else Agent.setArchEnabled(true)
                        } else {
                            // Turning the gate off must prove the password first
                            ArchUi.off = true
                        }
                    },
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                )
            }
            if (Cfg.archPwOn) {
                Spacer(Modifier.height(8.dp))
                SelectField(
                    label = stringResource(R.string.lock_policy_title),
                    value = lockPolicyLabel(Cfg.archPwPolicy),
                    options = LockPolicies,
                    optionLabel = { lockPolicyLabel(it) },
                    isSelected = { Cfg.archPwPolicy == it },
                    onSelect = { Cfg.archPwPolicy = it },
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.arch_pw_forget),
                fontSize = 11.sp,
                color = DangerRed,
            )
            Spacer(Modifier.height(10.dp))
            Row(
                Modifier.fillMaxWidth()
                    .tap {
                        if (Cfg.archPwHash.isEmpty()) {
                            Toast.makeText(ctx, R.string.arch_pw_set_first, Toast.LENGTH_SHORT)
                                .show()
                        } else {
                            ArchUi.change = true
                        }
                    }
                    .padding(vertical = 4.dp),
            ) {
                Text(
                    stringResource(R.string.arch_pw_modify),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = AccentBlue,
                )
            }
        }
    }
}