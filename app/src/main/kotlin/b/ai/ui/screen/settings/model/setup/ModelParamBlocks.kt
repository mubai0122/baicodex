/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.setup

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.SelectField

// Creative sampling controls, shared by the capability card and the parameter card
@Composable
internal fun CreativeParamsBlock(showTitle: Boolean = true) {
    // The values still persist while the switch is off, the hint explains why nothing is sent
    if (!Cfg.modelCreative) {
        Text(
            stringResource(R.string.tx_5c1e0a75),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
    }
    SelectField(
        stringResource(R.string.se_083),
        if (Cfg.temperature < 0f) stringResource(R.string.se_084) else Cfg.temperature.toString(),
        listOf(-1f, 0f, 0.3f, 0.7f, 1f, 1.3f),
        optionLabel = { if (it < 0f) stringResource(R.string.se_084) else it.toString() },
        isSelected = { kotlin.math.abs(Cfg.temperature - it) < 0.01f },
        onSelect = {
            Cfg.temperature = it
            Profiles.capture()
        },
    )
    Spacer(Modifier.height(4.dp))
    Text(
        stringResource(R.string.se_085),
        fontSize = 10.sp,
        color = TextSecondary,
    )
    Spacer(Modifier.height(10.dp))

    if (showTitle) {
        Text(stringResource(R.string.tx_c71ac55d), fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
    }

    SelectField(
        stringResource(R.string.pm_top_p),
        value =
            if (Cfg.topP < 0f) stringResource(R.string.tx_18c63459)
            else String.format("%.2f", Cfg.topP),
        desc = stringResource(R.string.pm_top_p_key),
        options = listOf(-1f, 0.5f, 0.7f, 0.8f, 0.9f, 0.95f, 1f),
        optionLabel = {
            if (it < 0f) stringResource(R.string.tx_9559ce64) else String.format("%.2f", it)
        },
        isSelected = { kotlin.math.abs(Cfg.topP - it) < 0.001f },
        onSelect = {
            Cfg.topP = it
            Profiles.capture()
        },
    )
    SelectField(
        stringResource(R.string.pm_top_k),
        value =
            if (Cfg.topK <= 0) stringResource(R.string.tx_18c63459) else Cfg.topK.toString(),
        desc = stringResource(R.string.pm_top_k_key),
        options = listOf(0, 20, 40, 60, 80, 100),
        optionLabel = { if (it <= 0) stringResource(R.string.tx_9559ce64) else it.toString() },
        isSelected = { Cfg.topK == it },
        onSelect = {
            Cfg.topK = it
            Profiles.capture()
        },
    )
    Text(
        stringResource(R.string.tx_42c4c7c5),
        fontSize = 10.sp,
        color = TextSecondary,
    )
}

// Repetition penalties, kept next to the creative block so both cards stay in sync
@Composable
internal fun RepeatParamsBlock(showTitle: Boolean = true) {
    if (showTitle) {
        Text(stringResource(R.string.tx_69c6c8f3), fontSize = 12.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
    }

    if (!Cfg.modelRepeat) {
        Text(
            stringResource(R.string.tx_5c1e0a76),
            fontSize = 10.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
    }
    SelectField(
        stringResource(R.string.pm_presence),
        value =
            if (Cfg.presencePenalty < 0f) stringResource(R.string.tx_18c63459)
            else String.format("%.1f", Cfg.presencePenalty),
        desc = stringResource(R.string.pm_presence_key),
        options = listOf(-1f, 0f, 0.3f, 0.5f, 1f, 1.5f, 2f),
        optionLabel = {
            if (it < 0f) stringResource(R.string.tx_9559ce64) else String.format("%.1f", it)
        },
        isSelected = { kotlin.math.abs(Cfg.presencePenalty - it) < 0.001f },
        onSelect = {
            Cfg.presencePenalty = it
            Profiles.capture()
        },
    )
    SelectField(
        stringResource(R.string.pm_frequency),
        value =
            if (Cfg.frequencyPenalty < 0f) stringResource(R.string.tx_18c63459)
            else String.format("%.1f", Cfg.frequencyPenalty),
        desc = stringResource(R.string.pm_frequency_key),
        options = listOf(-1f, 0f, 0.3f, 0.5f, 1f, 1.5f, 2f),
        optionLabel = {
            if (it < 0f) stringResource(R.string.tx_9559ce64) else String.format("%.1f", it)
        },
        isSelected = { kotlin.math.abs(Cfg.frequencyPenalty - it) < 0.001f },
        onSelect = {
            Cfg.frequencyPenalty = it
            Profiles.capture()
        },
    )
    SelectField(
        stringResource(R.string.pm_repeat),
        value =
            if (Cfg.repeatPenalty <= 0f) stringResource(R.string.tx_18c63459)
            else String.format("%.2f", Cfg.repeatPenalty),
        desc = stringResource(R.string.pm_repeat_key),
        options = listOf(0f, 1f, 1.05f, 1.1f, 1.15f, 1.2f, 1.3f),
        optionLabel = {
            if (it <= 0f) stringResource(R.string.tx_9559ce64) else String.format("%.2f", it)
        },
        isSelected = { kotlin.math.abs(Cfg.repeatPenalty - it) < 0.001f },
        onSelect = {
            Cfg.repeatPenalty = it
            Profiles.capture()
        },
    )
    Text(
        stringResource(R.string.tx_c93d4306),
        fontSize = 10.sp,
        color = TextSecondary,
    )
}