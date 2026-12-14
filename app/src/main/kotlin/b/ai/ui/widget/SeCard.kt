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
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider
import top.yukonga.miuix.kmp.basic.SwitchColors
import top.yukonga.miuix.kmp.theme.MiuixTheme
import b.ai.ui.theme.OnAccent

/**
 * 设置页卡片：始终是 miuix 实色 Card，不吃「液态玻璃卡片」开关。
 * 内边距默认 16dp；要让 miuix 组件（ArrowPreference 等）自己带内边距时传 0。
 */
@Composable
fun SeCard(
    modifier: Modifier = Modifier,
    insideMargin: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit
) {
    //圆角沿用用户设置，跟其它卡片保持一个口径
    val corner = Cfg.cardCorner.coerceIn(0, 32).dp
    Card(
        modifier = modifier.fillMaxWidth(),
        cornerRadius = corner,
        insideMargin = insideMargin,
        // Card face uses SurfaceCard: white/black mixed with the current tint, so switching the
        // theme recolors every card. Never hardcode pure white here.
        colors = CardDefaults.defaultColors(color = SurfaceCard)
    ) { content() } //实色卡片：首尾两行与卡片边缘的关系由 insideMargin 决定
} //设置页实体卡片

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