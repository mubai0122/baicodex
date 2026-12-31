/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.dialog.fatal

import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.device.sys.mod.Mod
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap
import b.ai.ui.dialog.ScrimCard

object ModReboot {

    val pending = mutableStateOf("")

    val busy = mutableStateOf(false)

    fun ask(brief: String) {
        Handler(Looper.getMainLooper()).post {
            pending.value = brief
            busy.value = false
        }
    }

    fun dismiss() {
        pending.value = ""
        busy.value = false
    }

    fun go() {
        if (busy.value) return
        busy.value = true
        val ok = Mod.reboot()
        if (!ok) busy.value = false
    }
}

@Composable
fun ModRebootDialog() {
    val brief = ModReboot.pending.value
    val busy = ModReboot.busy.value
    ScrimCard {
        Text(
            stringResource(R.string.mod_reboot_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.mod_reboot_d, brief),
            fontSize = 12.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.mod_reboot_warn),
            fontSize = 11.sp,
            color = DangerRed,
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.mod_reboot_later),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { ModReboot.dismiss() }
                        .padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
            Text(
                if (busy) stringResource(R.string.mod_reboot_doing)
                else stringResource(R.string.mod_reboot_now),
                fontSize = 12.sp,
                color = if (busy) TextSecondary else OnAccent,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(
                            RoundedCornerShape(10.dp),
                            tint = if (busy) SurfaceMuted else AccentBlue,
                        )
                        .tap { ModReboot.go() }
                        .padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.mod_reboot_tip), fontSize = 10.sp, color = TextSecondary)
    }
}
