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

/**
 * Post flash reboot prompt.
 *
 * A freshly flashed module is only staged: the swap happens at the next boot. Users therefore
 * have to be told why a restart is needed before it happens, and the restart must stay a
 * deliberate click. The state lives in an object rather than in the chat screen so a background
 * conversation can raise the same prompt as the foreground one, and so a lost recomposition
 * does not silently drop the question.
 */

package b.ai.ui.dialog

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
import android.os.Handler
import android.os.Looper
import b.ai.R
import b.ai.device.sys.mod.Mod
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.tap

object ModReboot {
    /** Module brief waiting for a reboot, empty when no prompt is up */
    val pending = mutableStateOf("")

    /** Whether the reboot button is currently being issued, so a double tap can not run it twice */
    val busy = mutableStateOf(false)

    /**
     * Raise the prompt from any thread.
     *
     * The flash itself runs on an IO thread, and Compose state must be written on the main one,
     * so the write is posted instead of done inline.
     */
    fun ask(brief: String) {
        Handler(Looper.getMainLooper()).post {
            pending.value = brief
            busy.value = false
        }
    } //弹出重启询问

    fun dismiss() {
        pending.value = ""
        busy.value = false
    } //关掉询问

    /**
     * Issue the reboot.
     *
     * Not a direct svc call: the device is rebooted by the same helper the tool uses, so both
     * paths share one definition of what rebooting means. busy is cleared on failure only,
     * because a successful reboot is expected to kill this process.
     */
    fun go() {
        if (busy.value) return
        busy.value = true
        val ok = Mod.reboot()
        if (!ok) busy.value = false
    } //执行重启
} //重启询问状态

/** Reboot prompt shown after a successful flash */
@Composable
fun ModRebootDialog() {
    val brief = ModReboot.pending.value
    val busy = ModReboot.busy.value
    ScrimCard {
        Text(
            stringResource(R.string.mod_reboot_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.mod_reboot_d, brief),
            fontSize = 12.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.mod_reboot_warn),
            fontSize = 11.sp,
            color = DangerRed
        )
        Spacer(Modifier.height(14.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.mod_reboot_later),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap { ModReboot.dismiss() }
                    .padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Text(
                if (busy) stringResource(R.string.mod_reboot_doing) else stringResource(R.string.mod_reboot_now),
                fontSize = 12.sp,
                color = if (busy) TextSecondary else OnAccent,
                modifier = Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(10.dp), tint = if (busy) SurfaceMuted else AccentBlue)
                    .tap { ModReboot.go() }
                    .padding(vertical = 11.dp),
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.mod_reboot_tip), fontSize = 10.sp, color = TextSecondary)
    } //重启询问弹窗
}