/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 09:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.base.set

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.cardFace
import b.ai.ui.glass.panel.LocalPanelBackdrop
import b.ai.ui.glass.panel.panelGlass
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SwitchColors
import top.yukonga.miuix.kmp.theme.MiuixTheme

@Composable
fun SeCard(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {

    val corner = Cfg.cardCorner.coerceIn(0, 32).dp

    // A page that captured a panel backdrop upgrades every card to the input box glass
    val backdrop = LocalPanelBackdrop.current
    if (backdrop != null) {
        Column(
            modifier =
                modifier.fillMaxWidth().panelGlass(backdrop, corner).padding(insideMargin),
            content = content,
        )
        return
    }

    val face = cardFace(SurfaceCard)
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = corner,
        insideMargin = insideMargin,
        colors = CardDefaults.defaultColors(color = face),
    ) {
        content()
    }
}

@Composable
fun SeDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = MiuixTheme.colorScheme.outline.copy(alpha = 0.12f),
    )
}

@Composable
fun SeSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SeSwitchDefaults.colors(),
) {
    top.yukonga.miuix.kmp.basic.Switch(
        checked = checked,
        onCheckedChange = { v -> onCheckedChange?.invoke(v) },
        modifier = modifier,
        colors = colors,
        enabled = enabled,
    )
}

object SeSwitchDefaults {
    @Composable
    fun colors(
        checkedThumbColor: Color = OnAccent,
        checkedTrackColor: Color = AccentBlue,
    ): SwitchColors =
        top.yukonga.miuix.kmp.basic.SwitchDefaults.switchColors(
            checkedThumbColor = checkedThumbColor,
            checkedTrackColor = checkedTrackColor,
        )
}
