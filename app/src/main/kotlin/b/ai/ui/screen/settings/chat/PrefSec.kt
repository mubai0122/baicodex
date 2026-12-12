/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-09 16:25:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.chat

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.pref.UserPref
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.liquidBg
import b.ai.ui.screen.pref.PrefUi
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.tap
import b.ai.App

/** Overlay state for the wipe confirmation, hosted by the settings root dialog layer. */
object PrefDraft {
    /** True while the "clear the profile" confirmation is on screen. */
    var clearAsk by mutableStateOf(false)
} //清空确认状态

/**
 * Personal preference section: the injection switch, a read only view of what was collected, and
 * the two actions that matter afterwards, re-run the wizard or wipe everything.
 */
internal fun LazyListScope.chatPrefSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.pre_page_t), stringResource(R.string.pre_page_d))
        SeCard {
            CapSwitch(
                stringResource(R.string.pre_inject_t),
                stringResource(R.string.pre_inject_d),
                Cfg.prefInject
            ) { Cfg.prefInject = it }
        }
    }
    item {
        Spacer(Modifier.height(12.dp))
        val data = UserPref.load()
        // Injection requires a finished wizard, so an unfinished profile is shown as empty.
        val empty = !Cfg.prefDone || (data.summary.isBlank() && data.mbti.isBlank() && data.uses.isEmpty())
        SeCard {
            if (empty) {
                Text(
                    stringResource(R.string.pre_empty),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 19.sp
                )
            } else {
                if (data.mbti.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(R.string.pre_mbti_show), fontSize = 12.sp, color = TextSecondary)
                        Spacer(Modifier.width(10.dp))
                        Text(data.mbti, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = AccentBlue)
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (data.uses.isNotEmpty()) {
                    Text(stringResource(R.string.pre_use_show), fontSize = 12.sp, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        data.uses.forEach { key -> PrefTag(useLabel(key)) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (data.summary.isNotBlank()) {
                    Text(stringResource(R.string.pre_sum_show), fontSize = 12.sp, color = TextSecondary)
                    Spacer(Modifier.height(6.dp))
                    Text(data.summary, fontSize = 12.sp, color = TextPrimary, lineHeight = 19.sp)
                }
            }
        }
    }
    item {
        Spacer(Modifier.height(12.dp))
        SeCard {
            Column {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    // Primary action: re-run the wizard. The draft is only written on the last step.
                    PrimaryButton(
                        text = stringResource(R.string.pre_edit),
                        modifier = Modifier.weight(1f)
                    ) { PrefUi.open() }
                    if (Cfg.prefDone) {
                        GhostButton(
                            text = stringResource(R.string.pre_clear),
                            modifier = Modifier.weight(1f)
                        ) { PrefDraft.clearAsk = true }
                    }
                }
            }
        }
    }
} //个人偏好子页

/** One read only tag inside the profile summary card. */
@Composable
private fun PrefTag(label: String) {
    Box(
        Modifier
            .liquidBg(RoundedCornerShape(50), tint = AccentBlueSoft, gate = 0.dp)
            .padding(horizontal = 10.dp, vertical = 5.dp)
    ) {
        Text(label, fontSize = 11.sp, color = AccentBlue)
    }
} //画像标签

/** Chinese label for a usage key; unknown keys fall back to the raw key. */
private fun useLabel(key: String): String = when (key) {
    UserPref.USE_CODE -> App.self.getString(R.string.b4_pref_code)
    UserPref.USE_OPS -> App.self.getString(R.string.b4_pref_ops)
    UserPref.USE_RP -> App.self.getString(R.string.b4_pref_role)
    UserPref.USE_WRITE -> App.self.getString(R.string.b4_pref_write)
    UserPref.USE_STUDY -> App.self.getString(R.string.b4_pref_study)
    UserPref.USE_LIFE -> App.self.getString(R.string.b4_pref_daily)
    else -> key
} //用途文案

/** Wipe confirmation; the settings root renders this in its overlay layer. */
@Composable
fun PrefClearDialog(onClose: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.pre_clear_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text(stringResource(R.string.pre_clear_d), fontSize = 12.sp, color = TextSecondary, lineHeight = 19.sp)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.ms_multi_cancel)) { onClose() }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(stringResource(R.string.pre_clear)) {
                // Drop the stored profile and flip every gate back so the offer returns.
                UserPref.reset()
                onClose()
            }
        }
    }
} //清空确认卡