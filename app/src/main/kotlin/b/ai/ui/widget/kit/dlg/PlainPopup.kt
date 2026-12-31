/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.kit.dlg

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.ui.glass.fx.LocalOverlayBackdrop
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap

@Composable
fun PlainPopup(
    show: Boolean,
    onDismiss: () -> Unit,
    width: Dp = 340.dp,
    maxHeight: Dp = 440.dp,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!show) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        // The popup shares the dialog blur, so it reads the same overlay backdrop as ScrimCard
        val backdrop = LocalOverlayBackdrop.current
        Box(
            Modifier.fillMaxSize().tap { onDismiss() },
            contentAlignment = Alignment.Center,
        ) {
            Column(
                Modifier.widthIn(max = width)
                    .heightIn(max = maxHeight)
                    .panelGlass(backdrop, 16.dp, ignorePerfGate = true)
                    .tap {}
                    .padding(vertical = 6.dp),
                content = content,
            )
        }
    }
}

@Composable
fun PlainPopupItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .tap(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 14.sp, color = TextPrimary, maxLines = 1)
    }
}