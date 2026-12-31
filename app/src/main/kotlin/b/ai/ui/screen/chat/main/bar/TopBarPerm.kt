/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.bar

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Cancel
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.QuestionMark
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap

internal val permQuickIds = listOf("follow", "ask_all", "open", "deny")

internal data class PermQuickRow(val id: String, val label: String, val desc: String)

internal fun permQuickModeOf(id: String): String = if (id in permQuickIds) id else "follow"

internal fun permMenuLabelRes(mode: String): Int =
    when (permQuickModeOf(mode)) {
        "ask_all" -> R.string.perm_quick_ask
        "open" -> R.string.perm_quick_open
        "deny" -> R.string.perm_quick_deny
        else -> R.string.top_menu_permission
    }

// Menu row glyph mirrors the quick picker so the icon always matches the mode in force
internal fun permMenuIconOf(mode: String): ImageVector =
    when (permQuickModeOf(mode)) {
        "ask_all" -> Icons.Filled.QuestionMark
        "open" -> Icons.Filled.CheckCircle
        "deny" -> Icons.Filled.Cancel
        // Follow settings uses the hollow shield, the mode is not overridden locally
        else -> ShieldOutline
    }

internal val ShieldOutline: ImageVector = Icons.Outlined.Shield

internal val PermPopupWidth = 300.dp

internal val PermPopupMaxHeight = 360.dp

@Composable
internal fun topBarPermRows(): List<PermQuickRow> =
    listOf(
        PermQuickRow(
            "follow",
            stringResource(R.string.perm_quick_follow),
            stringResource(R.string.perm_quick_follow_d),
        ),
        PermQuickRow(
            "ask_all",
            stringResource(R.string.perm_quick_ask),
            stringResource(R.string.perm_quick_ask_d),
        ),
        PermQuickRow(
            "open",
            stringResource(R.string.perm_quick_open),
            stringResource(R.string.perm_quick_open_d),
        ),
        PermQuickRow(
            "deny",
            stringResource(R.string.perm_quick_deny),
            stringResource(R.string.perm_quick_deny_d),
        ),
    )

@Composable
private fun PermQuickGlyph(id: String) {
    Box(Modifier.size(22.dp)) {
        when (id) {
            "open" -> {
                Icon(ShieldOutline, null, Modifier.size(22.dp), tint = TextSecondary)
                Icon(
                    Icons.Filled.CheckCircle,
                    null,
                    Modifier.align(Alignment.BottomEnd).size(12.dp),
                    tint = OkGreen,
                )
            }

            "deny" -> {
                Icon(ShieldOutline, null, Modifier.size(22.dp), tint = TextSecondary)
                Icon(
                    Icons.Filled.Cancel,
                    null,
                    Modifier.align(Alignment.BottomEnd).size(12.dp),
                    tint = DangerRed,
                )
            }
            "ask_all" ->
                Icon(Icons.Filled.QuestionMark, null, Modifier.size(22.dp), tint = TextSecondary)
            // Follow settings keeps the hollow shield glyph like the menu row
            else -> Icon(ShieldOutline, null, Modifier.size(22.dp), tint = TextSecondary)
        }
    }
}

@Composable
private fun PermQuickRowView(row: PermQuickRow, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tap(onClick = onClick).padding(horizontal = 16.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PermQuickGlyph(row.id)
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(row.label, fontSize = 14.sp, color = TextPrimary, maxLines = 1)
            Text(row.desc, fontSize = 10.5.sp, color = TextSecondary, maxLines = 2)
        }
        if (selected) {
            Spacer(Modifier.width(8.dp))
            Icon(Icons.Filled.Check, null, Modifier.size(16.dp), tint = AccentBlue)
        }
    }
}

@Composable
internal fun TopBarPermBody(current: String, onPick: (String) -> Unit, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tap(onClick = onBack).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.ArrowBack, null, Modifier.size(16.dp), tint = AccentBlue)
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.perm_quick_title),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AccentBlue,
        )
    }
    topBarPermRows().forEach { row ->
        PermQuickRowView(row, selected = row.id == current) { onPick(row.id) }
    }
}