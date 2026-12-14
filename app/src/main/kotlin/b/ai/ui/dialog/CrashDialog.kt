/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-13 20:55:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Crash report card.
 *
 * Shown once on launch when the previous run died with an uncaught exception. The
 * card is intentionally non blocking: the user can forward the snapshot, file it
 * through the in app feedback page, or just dismiss it.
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
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.tap
import java.io.File

/**
 * Crash card state.
 *
 * [demo] holds a synthetic snapshot produced by the developer panel so the card can be
 * inspected without actually killing the process. The root overlay renders it exactly
 * like a real pending crash; dismissing it only clears this field.
 */
object CrashUi {
    /** Non null while the developer panel asks to preview the crash card */
    var demo by mutableStateOf<File?>(null)
}

/**
 * Crash card.
 *
 * @param showMail false when no developer mailbox is configured, the mail button is
 *   then hidden instead of wiring a mailto: into the void.
 */
@Composable
fun CrashDialog(
    showMail: Boolean,
    onShare: () -> Unit,
    onMail: () -> Unit,
    onFeedback: () -> Unit,
    onIgnore: () -> Unit
) {
    // Back key means "later": same as the ignore button, so the card never traps the user
    BackHandler { onIgnore() }
    ScrimCard(onDismiss = onIgnore) {
        Text(
            stringResource(R.string.crash_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = DangerRed
        )
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.crash_body),
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 18.sp
        )
        Spacer(Modifier.height(16.dp))
        // Two rows: forwarding channels on top, the neutral exit below
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CrashBtn(stringResource(R.string.crash_share), Modifier.weight(1f)) { onShare() }
            if (showMail) {
                CrashBtn(stringResource(R.string.crash_mail), Modifier.weight(1f)) { onMail() }
            }
            CrashBtn(stringResource(R.string.crash_fb), Modifier.weight(1f)) { onFeedback() }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CrashBtn(stringResource(R.string.crash_ignore), Modifier.weight(1f), muted = true) { onIgnore() }
        }
    } // Crash card
} // Crash dialog

/**
 * One action of the crash card: primary buttons inherit the accent, the exit stays muted.
 * The label is centered with real horizontal padding, otherwise a shared row leaves the
 * text glued to the left border and the buttons look unfinished.
 */
@Composable
private fun CrashBtn(text: String, modifier: Modifier = Modifier, muted: Boolean = false, onClick: () -> Unit) {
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