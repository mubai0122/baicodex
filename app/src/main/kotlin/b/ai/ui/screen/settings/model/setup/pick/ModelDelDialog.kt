/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.setup.pick

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.widget.base.tap
import b.ai.ui.screen.settings.model.setup.DialogHead

/**
 * Confirmation before dropping a saved config. The delete entry lives in the editor panel, so
 * this dialog only asks by the same name the capsules show.
 */

@Composable
internal fun ModelDelDialog(name: String, onCancel: () -> Unit, onOk: () -> Unit) {
    BackHandler { onCancel() }
    ScrimCard(onDismiss = onCancel) {
        DialogHead(stringResource(R.string.ms_del_cur), onCancel)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.ms_del_msg, name),
            fontSize = 12.sp,
            color = TextPrimary,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Box(
                Modifier.weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onCancel() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.ms_multi_cancel),
                    fontSize = 13.sp,
                    color = TextPrimary,
                )
            }
            Box(
                Modifier.weight(1f)
                    .liquidBg(RoundedCornerShape(12.dp), tint = DangerRed, gate = 0.dp)
                    .tap { onOk() }
                    .padding(vertical = 12.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    stringResource(R.string.tx_631cd220),
                    fontSize = 13.sp,
                    color = OnAccent,
                )
            }
        }
    }
}