/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.glass

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import b.ai.ui.theme.DarkColors
import b.ai.core.cfg.app.Cfg
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import b.ai.ui.theme.ScrimBlack

/** 弹窗卡片在窗口里的矩形，由 ScrimCard 上报（留给需要按卡片裁剪的效果用） */
class CardSlot {
    var rect by mutableStateOf(Rect.Zero)
}

val LocalCardSlot = compositionLocalOf<CardSlot?> { null }

/**
 * 页面级模糊：内容层交给 backdrop 采样，弹窗打开时整屏按同一份 backdrop 再画一遍并加模糊
 * （backdrop 的 blur 走 RenderEffect，低版本库内部退化），上面压遮罩，最后才是弹窗卡片。
 * 半径压到 10dp：全屏尺寸下每加一档半径都是实打实的 GPU 时间。
 */
@Composable
fun BackdropHost(
    active: Boolean,
    scrim: Boolean = true,
    content: @Composable () -> Unit,
    overlay: @Composable () -> Unit
) {
    val backdrop = rememberLayerBackdrop()
    val slot = remember { CardSlot() }
    //真弹窗（带遮罩的）打开期间整页降档：全屏那一次离屏已经很贵，底下几十个卡片不许再各做一遍
    //抽屉不算：它没有遮罩，压下去会把抽屉里的玻璃卡改成平涂，等于改了设计
    val modal = active && scrim
    DisposableEffect(modal) {
        GlassPerf.dialog = modal
        onDispose { if (modal) GlassPerf.dialog = false }
    }
    //模糊半径固定、只用 alpha 淡入：半径每帧变会让 RenderEffect 每帧重建，全屏尺寸下直接卡住
    val fade by animateFloatAsState(
        targetValue = if (active) 1f else 0f,
        animationSpec = tween(180),
        label = "backdropFade"
    )
    val scrimAlpha by animateFloatAsState(
        targetValue = if (active && scrim) 1f else 0f,
        animationSpec = tween(200),
        label = "backdropScrim"
    )

    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().layerBackdrop(backdrop)) { content() }

        //整屏模糊只给「带遮罩的真弹窗」用。抽屉不再做全屏模糊：抽屉动画期间整屏内容还在
        //平移+缩放，全屏 RenderEffect 每帧重算一遍就是掉帧的主因，改成压一层半透明遮罩即可
        //（抽屉的压暗层由 DrawerHost 自己那层 graphicsLayer alpha 承担，这里不重复叠）
        //低版本没有 RenderEffect：这一层离屏画不出东西，只留下面的遮罩兜底
        if (fade > 0.01f && modal && GlassPerf.device) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = fade }
                    .drawBackdrop(
                        backdrop = backdrop,
                        shape = { RectangleShape },
                        effects = { blur(Cfg.glassBlur.dp.toPx()) }
                    )
            )
        }

        if (scrimAlpha > 0f) {
            //深色下遮罩压得更重，否则模糊层看着还是发亮
            val base = if (DarkColors) 0.45f else 0.26f
            Box(Modifier.fillMaxSize().background(ScrimBlack.copy(alpha = base * scrimAlpha)))
        }

        CompositionLocalProvider(LocalCardSlot provides slot) {
            if (active) overlay()
        }
    }
} //内容层采样 + 整屏真模糊 + 遮罩 + 全局弹窗层