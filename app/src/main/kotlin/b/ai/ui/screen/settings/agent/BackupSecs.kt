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

/**
 * Tool preferences: automatic file backup for the edit / delete tools. The two policies are
 * rendered as two independent cards under a single group title. Rendered inside the tool
 * permission page, between the timeout block and the global permission card.
 */

package b.ai.ui.screen.settings.agent

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.screen.settings.kit.FollowBlock
import b.ai.ui.screen.settings.kit.switchHaptic
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SeSwitch
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.SelectField
import b.ai.ui.widget.tap

// Custom day count sentinel: picking it reveals the free-form input.
internal const val KEEP_CUSTOM = -1

// Retention presets; KEEP_CUSTOM is always the last entry.
internal val KEEP_PRESETS = listOf(0, 3, 5, 7, 10, 30, KEEP_CUSTOM)

// Lower / upper bound for the free-form day input.
internal const val KEEP_MIN_DAYS = 0
internal const val KEEP_MAX_DAYS = 3650

// True when the stored day count is outside the preset table, meaning the custom slot holds it.
internal fun keepIsCustom(days: Int): Boolean = days !in KEEP_PRESETS

// Initial text of the free-form input: only a positive custom value is prefilled.
internal fun keepCustomSeed(days: Int): String =
    if (days !in KEEP_PRESETS && days > 0) days.toString() else ""

// Clamp a free-form day count into the accepted range.
internal fun keepClamp(days: Int): Int = days.coerceIn(KEEP_MIN_DAYS, KEEP_MAX_DAYS)

// Tool preferences block: one group title followed by two independent backup cards.
internal fun LazyListScope.toolPrefSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_tool_pref), stringResource(R.string.se_tool_pref_sub))
        // Card one: snapshot taken before a file edit.
        SeCard {
            var editOn by remember { mutableStateOf(Cfg.backupEditOn) }
            var editDays by remember { mutableStateOf(Cfg.backupEditKeepDays) }
            BackupToggle(
                title = stringResource(R.string.se_backup_edit),
                hint = stringResource(R.string.se_backup_edit_sub),
                on = editOn,
                onToggle = {
                    editOn = it
                    Cfg.backupEditOn = it
                }
            )
            //Retention row slides in and out with the switch, never pops.
            FollowBlock(editOn) {
                KeepDaysField(editDays) { editDays = it; Cfg.backupEditKeepDays = it }
            }
        }
        Spacer(Modifier.height(10.dp))
        // Card two: snapshot taken before a file delete. Kept as a separate card so the two
        // policies never read as one combined switch group.
        SeCard {
            var delOn by remember { mutableStateOf(Cfg.backupDeleteOn) }
            var delDays by remember { mutableStateOf(Cfg.backupDeleteKeepDays) }
            BackupToggle(
                title = stringResource(R.string.se_backup_del),
                hint = stringResource(R.string.se_backup_del_sub),
                on = delOn,
                onToggle = {
                    delOn = it
                    Cfg.backupDeleteOn = it
                }
            )
            FollowBlock(delOn) {
                KeepDaysField(delDays) { delDays = it; Cfg.backupDeleteKeepDays = it }
            }
        }
    }
}//tool preferences block

// One on/off row with a two-line title.
@Composable
private fun BackupToggle(title: String, hint: String, on: Boolean, onToggle: (Boolean) -> Unit) {
    val haptic = switchHaptic()
    Row(
        Modifier.fillMaxWidth().heightIn(min = 44.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 13.5.sp, color = TextPrimary)
            Text(hint, fontSize = 10.5.sp, color = TextSecondary)
        }
        SeSwitch(checked = on, onCheckedChange = { haptic(); onToggle(it) })
    }
}//two-line toggle row

// Retention picker: presets in the dropdown, free-form input only while "custom" is picked.
@Composable
internal fun KeepDaysField(days: Int, onPick: (Int) -> Unit) {
    //Anything outside the preset table means the custom slot is active.
    var customOn by remember { mutableStateOf(keepIsCustom(days)) }
    var custom by remember { mutableStateOf(keepCustomSeed(days)) }
    val value = if (customOn) {
        val n = custom.toIntOrNull()
        if (n != null) stringResource(R.string.se_backup_days, n) else stringResource(R.string.se_custom)
    } else keepText(days)
    SelectField(
        stringResource(R.string.se_backup_keep),
        value,
        KEEP_PRESETS,
        optionLabel = { if (it == KEEP_CUSTOM) stringResource(R.string.se_custom) else keepText(it) },
        isSelected = { o -> if (o == KEEP_CUSTOM) customOn else !customOn && days == o },
        onSelect = { o ->
            if (o == KEEP_CUSTOM) {
                customOn = true
            } else {
                customOn = false
                custom = ""
                onPick(o)
            }
        }
    )
    //The day input only exists while the custom slot is picked.
    FollowBlock(customOn) {
        Row(
            Modifier.fillMaxWidth().padding(bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            //自定义天数输入框：胶囊形（圆角拉满）+ 常规输入框(56dp)一半的高度，别在卡片里撑出一大块空白
            BasicTextField(
                value = custom,
                onValueChange = { v -> custom = v.filter { it.isDigit() }.take(4) },
                singleLine = true,
                textStyle = TextStyle(fontSize = 13.sp, color = TextPrimary),
                cursorBrush = SolidColor(AccentBlue),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                    .weight(1f)
                    .height(28.dp)
                    .background(SurfaceMuted, CircleShape),
                decorationBox = { inner ->
                    //BasicTextField 默认顶端对齐，矮胶囊里必须手动垂直居中，否则文字贴着上边
                    Box(
                        Modifier.fillMaxSize().padding(horizontal = 12.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        if (custom.isEmpty()) {
                            Text(stringResource(R.string.b4_days), fontSize = 12.sp, color = TextSecondary)
                        }
                        inner()
                    }
                }
            )
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.se_backup_apply),
                fontSize = 12.5.sp,
                color = AccentBlue,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.tap {
                    custom.toIntOrNull()?.let { onPick(keepClamp(it)) }
                }.padding(8.dp)
            )
        }
    }
}//retention picker

@Composable
internal fun keepText(days: Int): String =
    if (days <= 0) stringResource(R.string.se_backup_forever)
    else stringResource(R.string.se_backup_days, days)//retention label