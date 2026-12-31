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
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.pref.UserPref
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.pref.PrefUi
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn

object PrefDraft {
    var clearAsk by mutableStateOf(false)
}

internal fun LazyListScope.chatPrefSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.pre_page_t), stringResource(R.string.pre_page_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.pre_page_t))
        SeCard {
            CapSwitch(
                stringResource(R.string.pre_inject_t),
                stringResource(R.string.pre_inject_d),
                Cfg.prefInject,
            ) {
                Cfg.prefInject = it
            }
        }
    }
    item {
        Spacer(Modifier.height(12.dp))
        val data = UserPref.load()

        val empty =
            !Cfg.prefDone || (data.summary.isBlank() && data.mbti.isBlank() && data.uses.isEmpty())
        SeCard {
            if (empty) {
                Text(
                    stringResource(R.string.pre_empty),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    lineHeight = 19.sp,
                )
            } else {
                if (data.mbti.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            stringResource(R.string.pre_mbti_show),
                            fontSize = 12.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            data.mbti,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = AccentBlue,
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                }
                if (data.uses.isNotEmpty()) {
                    Text(
                        stringResource(R.string.pre_use_show),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(6.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        data.uses.forEach { key -> PrefTag(useLabel(key)) }
                    }
                    Spacer(Modifier.height(12.dp))
                }
                if (data.summary.isNotBlank()) {
                    Text(
                        stringResource(R.string.pre_sum_show),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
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
                    PrimaryButton(
                        text = stringResource(R.string.pre_edit),
                        modifier = Modifier.weight(1f),
                    ) {
                        PrefUi.open()
                    }
                    if (Cfg.prefDone) {
                        GhostButton(
                            text = stringResource(R.string.pre_clear),
                            modifier = Modifier.weight(1f),
                        ) {
                            PrefDraft.clearAsk = true
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PrefTag(label: String) {
    Box(
        Modifier.liquidBg(RoundedCornerShape(50), tint = AccentBlueSoft, gate = 0.dp)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(label, fontSize = 11.sp, color = AccentBlue)
    }
}

private fun useLabel(key: String): String =
    when (key) {
        UserPref.USE_CODE -> App.self.getString(R.string.b4_pref_code)
        UserPref.USE_OPS -> App.self.getString(R.string.b4_pref_ops)
        UserPref.USE_RP -> App.self.getString(R.string.b4_pref_role)
        UserPref.USE_WRITE -> App.self.getString(R.string.b4_pref_write)
        UserPref.USE_STUDY -> App.self.getString(R.string.b4_pref_study)
        UserPref.USE_LIFE -> App.self.getString(R.string.b4_pref_daily)
        else -> key
    }

@Composable
fun PrefClearDialog(onClose: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.pre_clear_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.pre_clear_d),
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 19.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.ms_multi_cancel)) { onClose() }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(stringResource(R.string.pre_clear)) {
                UserPref.reset()
                onClose()
            }
        }
    }
}
