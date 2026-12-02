/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 06:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.app

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.captionBar
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.glass.GlassPopupDefaults

/*
 * 底部输入区弹层几何计算。
 * 从 eta 的 AgentChatFileAttachments.kt 抽出，live 的输入栏只需要这一小段纯逻辑，
 * 不必为此把整棵 eta 附件选择器拉进来。
 */

/** 输入栏弹层与输入容器的固定间距 */
internal val ChatInputPopupMargin = 8.dp

/** 计算出的弹层几何：向上偏移量与最大高度 */
internal data class InputBarPopupLayout(
    val gap: Dp,
    val maxHeight: Dp,
)

/**
 * 底部输入区弹窗需悬浮在整块输入容器上方，避免回退向上展开时压住按钮与输入栏本身。
 *
 * `GlassTransformPopup` 内部按无 `ime` 的窗口底边判断是否向下展开；当软键盘抬高输入栏时，
 * 下方看似空余极大而触发向下对齐，导致菜单压回输入框并被键盘裁切。这里按相同的窗口底边
 * 提前判定实际对齐方向，并在向下对齐分支反推 `gap`，让菜单底边始终停在输入栏上方 [ChatInputPopupMargin]。
 */
internal fun calculateInputBarPopupLayout(
    inputContainerTopPx: Float,
    anchorTopPx: Float,
    anchorBottomPx: Float,
    measuredHeightPx: Float,
    statusBarTopPx: Float,
    windowBottomPx: Float,
    safeMarginPx: Float,
    marginPx: Float,
    density: Float,
    defaultMaxHeightDp: Dp = GlassPopupDefaults.MaxHeight,
): InputBarPopupLayout {
    //可用高度＝输入容器顶部到状态栏之间扣掉安全边距，下限 96dp 防止键盘很高时压成一条
    val maxHeightDp = if (inputContainerTopPx > statusBarTopPx) {
        ((inputContainerTopPx - statusBarTopPx - marginPx - safeMarginPx) / density).dp
    } else {
        defaultMaxHeightDp
    }.coerceIn(96.dp, defaultMaxHeightDp)

    //布局还没量出来时给零值，调用方按默认贴底渲染
    if (inputContainerTopPx <= 0f || anchorBottomPx <= 0f) {
        return InputBarPopupLayout(gap = 0.dp, maxHeight = maxHeightDp)
    }

    val targetBottomPx = inputContainerTopPx - marginPx
    val baseGapPx = (targetBottomPx - anchorBottomPx).coerceAtMost(0f)
    val gapPx = if (measuredHeightPx > 0f && anchorTopPx > 0f) {
        val minTopPx = statusBarTopPx + safeMarginPx
        val shiftedTop = anchorTopPx + baseGapPx
        val below = windowBottomPx - safeMarginPx - shiftedTop
        val above = targetBottomPx - minTopPx
        //下方放得下、或下方空间比上方大 = miuix 会向下对齐，此时反推 gap 把底边顶回输入栏上沿
        val willAlignTop = measuredHeightPx <= below || below >= above
        if (willAlignTop) {
            ((targetBottomPx - measuredHeightPx) - anchorTopPx).coerceAtMost(0f)
        } else {
            baseGapPx
        }
    } else {
        baseGapPx
    }
    return InputBarPopupLayout(gap = (gapPx / density).dp, maxHeight = maxHeightDp)
} //几何计算

/** 在组合里读窗口 insets 与容器高度，产出 [InputBarPopupLayout] */
@Composable
internal fun rememberInputBarPopupLayout(
    inputContainerTopPx: Float,
    anchorTopPx: Float,
    anchorBottomPx: Float,
    measuredHeightPx: Float,
): InputBarPopupLayout {
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density).toFloat()
    val navBarBottomPx = WindowInsets.navigationBars.getBottom(density).toFloat()
    val captionBarBottomPx = WindowInsets.captionBar.getBottom(density).toFloat()
    //容器高度扣掉导航栏与任务栏，得到「真实可用的窗口底边」
    val windowBottomPx = LocalWindowInfo.current.containerSize.height - navBarBottomPx - captionBarBottomPx
    return with(density) {
        calculateInputBarPopupLayout(
            inputContainerTopPx = inputContainerTopPx,
            anchorTopPx = anchorTopPx,
            anchorBottomPx = anchorBottomPx,
            measuredHeightPx = measuredHeightPx,
            statusBarTopPx = statusBarTopPx,
            windowBottomPx = windowBottomPx,
            safeMarginPx = GlassPopupDefaults.SafeMargin.toPx(),
            marginPx = ChatInputPopupMargin.toPx(),
            density = this.density,
        )
    }
} //insets 版