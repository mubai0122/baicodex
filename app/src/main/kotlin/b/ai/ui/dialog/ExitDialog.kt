/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 03:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Exit confirmation card.
 *
 * Shown when the user turns on "ask before leaving" and presses back at the chat
 * root. Any further back press confirms the exit, which is the double press the
 * user asked for; the cancel button only dismisses the card.
 */

package b.ai.ui.dialog

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.glass.liquidBg
import b.ai.ui.widget.tap

/**
 * Developer preview switch for the exit card.
 *
 * The card only shows up after a back press at the chat root, so a plain preview flag is
 * needed to inspect the layout without arming the real exit path.
 */
object ExitUi {
    var demo by mutableStateOf(false)
}

/**
 * Decide whether the back press at the current screen must arm the exit card instead of
 * letting the system finish the activity.
 *
 * @param screen current navigation id.
 * @param confirm the user turned the confirmation on.
 * @param blocked some overlay already owns this back press.
 */
internal fun armExitConfirm(screen: String, confirm: Boolean, blocked: Boolean): Boolean =
    screen == "chat" && confirm && !blocked

/**
 * Double press to exit.
 *
 * @param onExit really leave the app.
 * @param onCancel dismiss the card and stay.
 */
@Composable
fun ExitDialog(onExit: () -> Unit, onCancel: () -> Unit) {
    // The second back press is the confirmation, which matches the gesture the user
    // already performed once. Cancel stays on the button only.
    BackHandler { onExit() }
    ScrimCard(onDismiss = onCancel) {
        Text(
            stringResource(R.string.exit_confirm_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.exit_confirm_d),
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ExitBtn(stringResource(R.string.exit_confirm_cancel), Modifier.weight(1f), muted = true) { onCancel() }
            ExitBtn(stringResource(R.string.exit_confirm_ok), Modifier.weight(1f)) { onExit() }
        }
    } // Exit card
} // Exit dialog

/** One action of the exit card: the confirm button inherits the accent, cancel stays muted. */
@Composable
private fun ExitBtn(text: String, modifier: Modifier = Modifier, muted: Boolean = false, onClick: () -> Unit) {
    Text(
        text,
        fontSize = 13.sp,
        fontWeight = FontWeight.Medium,
        color = if (muted) TextPrimary else OnAccent,
        textAlign = TextAlign.Center,
        maxLines = 1,
        modifier = modifier
            .liquidBg(RoundedCornerShape(12.dp), tint = if (muted) SurfaceMuted else AccentBlue)
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 13.dp)
    )
} // Action button