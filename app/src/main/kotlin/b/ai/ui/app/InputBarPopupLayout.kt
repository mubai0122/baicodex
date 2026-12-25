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

internal val ChatInputPopupMargin = 8.dp

internal data class InputBarPopupLayout(
    val gap: Dp,
    val maxHeight: Dp,
)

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

    val maxHeightDp =
        if (inputContainerTopPx > statusBarTopPx) {
                ((inputContainerTopPx - statusBarTopPx - marginPx - safeMarginPx) / density).dp
            } else {
                defaultMaxHeightDp
            }
            .coerceIn(96.dp, defaultMaxHeightDp)

    if (inputContainerTopPx <= 0f || anchorBottomPx <= 0f) {
        return InputBarPopupLayout(gap = 0.dp, maxHeight = maxHeightDp)
    }

    val targetBottomPx = inputContainerTopPx - marginPx
    val baseGapPx = (targetBottomPx - anchorBottomPx).coerceAtMost(0f)
    val gapPx =
        if (measuredHeightPx > 0f && anchorTopPx > 0f) {
            val minTopPx = statusBarTopPx + safeMarginPx
            val shiftedTop = anchorTopPx + baseGapPx
            val below = windowBottomPx - safeMarginPx - shiftedTop
            val above = targetBottomPx - minTopPx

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
}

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

    val windowBottomPx =
        LocalWindowInfo.current.containerSize.height - navBarBottomPx - captionBarBottomPx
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
}
