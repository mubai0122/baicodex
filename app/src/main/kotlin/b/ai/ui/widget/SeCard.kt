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

/**
 * 说明：设置页专用的一批 miuix 观感封装（卡片 / 分隔线 / 开关）。
 * 这里刻意不经过 CardBox：CardBox 被全 App 共用（chat、抽屉、弹层都吃它），
 * 改它会连带把聊天页的液态玻璃观感一起换掉，所以设置页走独立的实色卡片。
 */

package b.ai.ui.widget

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
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.cardFace
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SwitchColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import b.ai.ui.theme.OnAccent

/**
 * Settings page card: always a miuix solid Card, it does not follow the liquid glass switch.
 * The inner margin defaults to 16dp; pass 0 when the miuix component (ArrowPreference and so
 * on) brings its own padding.
 */
@Composable
fun SeCard(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    // Corner radius follows the user setting so every card shares one angle
    val corner = Cfg.cardCorner.coerceIn(0, 32).dp
    // The card opacity slider has to reach this card too: it used to be the only container in
    // the app that ignored it, which is why the settings page stayed fully opaque while the
    // chat cards turned translucent. cardFace is the single source of that conversion.
    val face = cardFace(SurfaceCard)
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = corner,
        insideMargin = insideMargin,
        // The face uses the theme tinted SurfaceCard instead of a hardcoded white, so switching
        // the theme recolors every card. Never hardcode pure white here.
        colors = CardDefaults.defaultColors(color = face)
    ) { content() } // Solid card: the first and last row spacing is decided by insideMargin
} // Settings page solid card

/** 卡片内的行分隔线：左侧留 16dp 缩进，跟 miuix 设置页的观感一致 */
@Composable
fun SeDivider() {
    HorizontalDivider(
        modifier = Modifier.padding(start = 16.dp),
        thickness = 0.5.dp,
        color = MiuixTheme.colorScheme.outline.copy(alpha = 0.12f)
    )
} //行分隔线

/** 设置页开关：miuix Switch 的薄封装，颜色默认走主题强调色 */
@Composable
fun SeSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    colors: SwitchColors = SeSwitchDefaults.colors()
) {
    top.yukonga.miuix.kmp.basic.Switch(
        checked = checked,
        onCheckedChange = { v -> onCheckedChange?.invoke(v) },
        modifier = modifier,
        colors = colors,
        enabled = enabled
    )
} //miuix 开关

/** 开关配色：沿用原来的「强调色轨道 + 白滑块」，只是换成了 miuix 的颜色结构 */
object SeSwitchDefaults {
    @Composable
    fun colors(
        checkedThumbColor: Color = OnAccent,
        checkedTrackColor: Color = AccentBlue
    ): SwitchColors = top.yukonga.miuix.kmp.basic.SwitchDefaults.switchColors(
        checkedThumbColor = checkedThumbColor,
        checkedTrackColor = checkedTrackColor
    )
} //开关配色