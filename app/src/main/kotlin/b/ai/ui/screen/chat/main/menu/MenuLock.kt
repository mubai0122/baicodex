/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 10:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.menu

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import b.ai.R
import b.ai.ui.widget.kit.dlg.PinSetDialog
import b.ai.ui.widget.kit.dlg.PinVerifyDialog
import b.ai.ui.widget.base.SelectField

internal val LockPolicies = listOf(0, 1, 3, 5, 24)

@Composable
internal fun lockPolicyLabel(hours: Int): String =
    if (hours <= 0) stringResource(R.string.lock_policy_exit)
    else stringResource(R.string.lock_policy_hours, hours)

/** Sets the password of a session, typed twice on the glass pad with the policy selector above it */
@Composable
internal fun LockSetDialog(onClose: () -> Unit, onConfirm: (String, Int) -> Unit) {
    var policy by remember { mutableStateOf(0) }
    PinSetDialog(
        title = stringResource(R.string.lock_set_title),
        hint = stringResource(R.string.lock_verify_title),
        confirmText = stringResource(R.string.pin_again),
        mismatchText = stringResource(R.string.pin_mismatch),
        onClose = onClose,
        onConfirm = { pw -> onConfirm(pw, policy) },
        note = stringResource(R.string.lock_set_hint),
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

/**
 * Asks for the password of a locked session. A biometric success counts as a verified password,
 * so the caller passes the same follow up action as a correct PIN through [onBioOk].
 */
@Composable
internal fun LockVerifyDialog(
    onClose: () -> Unit,
    onSubmit: suspend (String) -> Boolean,
    onBioOk: (() -> Unit)? = null,
) {
    PinVerifyDialog(
        title = stringResource(R.string.lock_verify_title),
        hint = stringResource(R.string.lock_verify_hint),
        wrongText = stringResource(R.string.lock_wrong),
        onClose = onClose,
        onSubmit = onSubmit,
        onBioOk = onBioOk,
    )
}