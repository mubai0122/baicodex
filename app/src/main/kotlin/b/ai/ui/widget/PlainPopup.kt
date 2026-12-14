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

/**
 * 本文件作用：无玻璃设备的弹窗兜底。
 *
 * 背景：miuix 的 GlassTransformPopup / GlassPopupItem 依赖 AGSL RuntimeShader，
 * 而 isRuntimeShaderSupported() 的实现就是 Build.VERSION.SDK_INT >= 33（已反编译 miuix-material 0.9.5 确认）。
 * Android 12 及以下拿不到 backdrop，原先包在 if (backdrop != null) 里的弹窗整块不组合，
 * 表现就是「加号 / 三条杠 / 顶栏头像点了毫无反应」。
 * 这里用系统 Dialog 画一套朴素卡片，功能与玻璃版一致，只是没有模糊与形变过渡。
 */

package b.ai.ui.widget

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary

/** 朴素弹窗：页面居中一块实心卡片，点外部/返回键收起；内容由调用方填 */
@Composable
fun PlainPopup(
    show: Boolean,
    onDismiss: () -> Unit,
    width: Dp = 340.dp,
    maxHeight: Dp = 440.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    if (!show) return
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        //整屏透明遮罩：点空白收起（Dialog 的 dismissOnClickOutside 也会回调 onDismissRequest，双保险）
        Box(
            Modifier.fillMaxSize().tap { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                Modifier
                    .widthIn(max = width)
                    .heightIn(max = maxHeight)
                    .clip(RoundedCornerShape(16.dp))
                    .background(SurfaceCard)
                    //卡片自己吃掉点击：否则点条目的同时会被遮罩当成「点空白」直接关掉
                    .tap { }
                    .padding(vertical = 6.dp),
                content = content
            )
        }
    }
}//朴素弹窗兜底

/** 朴素弹窗里的条目行：图标 + 文案，间距对齐 GlassPopupItem，换过去不会像两个东西 */
@Composable
fun PlainPopupItem(text: String, icon: ImageVector, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .tap(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp), tint = TextSecondary)
        Spacer(Modifier.width(12.dp))
        Text(text, fontSize = 14.sp, color = TextPrimary, maxLines = 1)
    }
}//朴素条目
