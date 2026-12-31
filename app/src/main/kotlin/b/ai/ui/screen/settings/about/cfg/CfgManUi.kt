/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 14:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Configuration manager view state and the two action cards.
 *
 * The export gates used to live in a modal sheet with its own password dialog next to it. Both
 * sat on the single global overlay slot, so dismissing one cleared the content of the other and
 * the export never came back. The gates are now an inline panel under the two cards: one slot at
 * a time, no overlay involved, so the flow can never be cancelled from the outside.
 */
package b.ai.ui.screen.settings.about.cfg

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.core.data.io.backup.CfgBox
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.cardFace

// Which inline panel of the configuration manager is open, only one at a time
internal enum class CfgPanel {
    None,
    Export,
    ImportPass,
}

// Tapping the open card again folds its panel back
internal fun cfgTogglePanel(cur: CfgPanel, target: CfgPanel): CfgPanel =
    if (cur == target) CfgPanel.None else target

// The export waits for a password whenever the gate is on and the field is still empty
internal fun cfgExportBlocked(passOn: Boolean, pass: String): Boolean =
    passOn && pass.isBlank()

// The password gate rides in the container header, so the sheet has to build the same flags
internal fun cfgBoxOpts(passOn: Boolean, pass: String, dev: Boolean): CfgBox.Opts =
    CfgBox.Opts(if (passOn) pass else "", dev)

// Restoring an encrypted archive always needs the password typed into the panel
internal fun cfgImportBlocked(pass: String): Boolean = pass.isBlank()

// The busy flag is the only thing between the user and a second launch of the same action
internal fun cfgActionEnabled(busy: Boolean): Boolean = !busy

// Inner action card, the tint marks the card whose panel is currently open
@Composable
internal fun CfgActionCard(
    title: String,
    desc: String,
    active: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
) {
    val src = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(14.dp)
    val face = cardFace(if (active) AccentBlueSoft else SurfaceMuted)
    Column(
        modifier
            .background(face, shape)
            .border(1.dp, if (active) AccentBlue else BorderGray, shape)
            .clickable(interactionSource = src, indication = null, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
        Spacer(Modifier.height(4.dp))
        Text(desc, fontSize = 10.sp, color = TextSecondary)
    }
}

// Header line of an inline panel, the small title keeps the two directions apart
@Composable
internal fun CfgPanelHead(title: String) {
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterStart) {
        Text(title, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = AccentBlue)
    }
}