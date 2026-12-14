/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// 本文件作用：聊天页的 Miuix（HyperOS 4）玻璃外观层——根背景采样器、渐进模糊顶栏、玻璃图标按钮。
// 设计参照 参考实现：顶栏背景带比内容高 20dp 向下溢出绘制（不占布局），模糊半径按竖直渐变递减，
// 再叠一层从 50% 渐隐到 0 的 scrim，滚动内容从顶栏下方穿过时被“渐进吃掉”，不会再看到一条硬底色。
package b.ai.ui.screen.chat.miuix

import androidx.compose.ui.res.stringResource
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import top.yukonga.miuix.kmp.theme.MiuixTheme
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.GlassPerf
import b.ai.ui.glass.drawPageBg
import b.ai.ui.theme.BgGray
import b.ai.App
import b.ai.R

/** 聊天页根背景采样器：整页内容都画进这张离屏纹理，顶栏/输入栏玻璃再从中取样。
 *  注意必须画 drawPageBg()（底色 + 色系渐变 + 自定义背景图）而不是只垫一块 BgGray：
 *  只垫纯色的话，浅色主题下顶栏模糊采到的是一片近白灰，看起来就是一条「白块」压在有色页面上 */
@Composable
internal fun rememberChatBackdrop(): LayerBackdrop? {
    //没有运行时着色器（Android 13 以下）就不建离屏：玻璃自动回落平涂，省掉整屏采样开销
    if (!isRuntimeShaderSupported()) return null
    //组合期取 Density：录制块里读 DrawScope.density 会自引用爆栈
    val d = LocalDensity.current
    return rememberLayerBackdrop {
        drawPageBg(d)
        drawContent()
    }
}//聊天页 backdrop

/** 把 backdrop 挂到根容器上（只有挂了才有人被采样） */
internal fun Modifier.captureChatBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null) this else layerBackdrop(backdrop)

/**
 * 渐进模糊顶栏背景。
 * 关键点：背景层高度 = 顶栏内容高 + [overhang]，向下溢出只绘制不占位，
 * 所以列表不会被顶低，而内容滑到顶栏下方时会逐渐被模糊吸走。
 */
@Composable
internal fun ChatTopBarBackdrop(
    backdrop: Backdrop?,
    backgroundColor: Color,
    overhang: Dp = 20.dp,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    //不支持着色器时退化成一条向下渐隐的纯色带，至少不会出现硬边
    //抽屉在场（含拖动与开合动画）期间一律平涂：顶栏是整条宽度的大面 + 20dp 溢出，
    //渐进模糊要按整页新变换每帧重算，是抽屉动画里最贵的一笔
    //这里只切 Modifier，不切结构：重组时子树节点全部复用，同一个 Box 只换背景层
    val progressive = backdrop != null && isRuntimeShaderSupported() && GlassPerf.heavy && Cfg.gradBlur
    val background = if (progressive) {
        val tint = remember(backgroundColor) { listOf(BlendColorEntry(backgroundColor.copy(alpha = 0.06f))) }
        //scrim：只负责轻微的对比度兜底。这里刻意压得很淡（最高 18%），
        //因为采样源现在已经包含页面真实背景（色系渐变 / 自定义背景图），
        //叠太厚就会把下面那点颜色重新洗成一条「白带」
        val scrim = remember(backgroundColor) {
            Brush.verticalGradient(
                0f to backgroundColor.copy(alpha = 0.18f),
                0.3f to backgroundColor.copy(alpha = 0.12f),
                0.55f to backgroundColor.copy(alpha = 0.08f),
                0.78f to backgroundColor.copy(alpha = 0.04f),
                0.92f to backgroundColor.copy(alpha = 0.01f),
                1f to Color.Transparent
            )
        }
        Modifier
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                gradient = ProgressiveBlur.Top.copy(curve = 0.25f),
                blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                colors = BlurDefaults.blurColors(blendColors = tint)
            )
            .drawWithContent {
                drawContent()
                drawRect(brush = scrim)
            }
    } else {
        //Blur off or shader unsupported: use eta's bandBrush instead of a flat block.
        //The band is semi transparent, alpha 0.9 at the top fading out downward with a
        //smootherstep curve, so the page background and scrolling content stay visible
        //underneath and no white or solid strip appears on top
        Modifier.background(remember(backgroundColor) { GlassTopAppBarDefaults.bandBrush(backgroundColor) })
    }
    ChatBackdropLayout(
        modifier = modifier,
        backgroundHeight = { h -> h + overhang.roundToPx() },
        backgroundModifier = background,
        content = content
    )
}//渐进模糊顶栏背景

/** 背景层向下溢出、但只按前景高度占位的布局 */
@Composable
private fun ChatBackdropLayout(
    backgroundHeight: Density.(Int) -> Int,
    modifier: Modifier,
    backgroundModifier: Modifier,
    content: @Composable () -> Unit
) {
    Layout(
        modifier = modifier,
        content = {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) {}
            Box(modifier = backgroundModifier)
            Box { content() }
        }
    ) { measurables, constraints ->
        //三个子节点：占位、背景、前景
        val foreground = measurables[2].measure(constraints.copy(minWidth = 0, minHeight = 0))
        val width = constraints.constrainWidth(foreground.width)
        val height = constraints.constrainHeight(foreground.height)
        val backdropHeight = backgroundHeight(height)
        val background = measurables[1].measure(Constraints.fixed(width, backdropHeight))
        layout(width, height) {
            background.placeRelative(0, 0)
            foreground.placeRelative(0, 0)
        }
    }
}//背景溢出布局

/**
 * 顶栏：抽屉键 + 弹性空位 + 动作按钮。
 * 玻璃按钮在支持着色器时走 glassPanel（真玻璃 + 边缘高光），否则退 squircle 平涂，
 * 两种情况都不会出现“白纱”底色，因为这里根本不叠 veil。
 */
@Composable
internal fun ChatTopBar(
    backdrop: Backdrop?,
    onOpenDrawer: () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MiuixTheme.colorScheme
    val isDark = colors.surface.luminanceOf() < 0.5f
    //顶栏模糊的底色必须跟页面底色（BgGray，含主题色 tint）走，不能用 colors.surface：
    //浅色下 surface 恒为纯白，一旦换主题/换色系，顶栏就会压出一条白块
    ChatTopBarBackdrop(backdrop = backdrop, backgroundColor = BgGray, modifier = modifier) {
        Row(
            // Search bar starts a little further left so the enlarged touch target keeps the
            // visible circle at the same place on screen
            Modifier.fillMaxWidth().padding(start = 4.dp, end = 12.dp, top = 8.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Drawer key: visible circle stays 40dp, touch target grows to 52dp
            GlassCircleButton(
                size = 40.dp,
                hitSize = 52.dp,
                backdrop = backdrop,
                isDark = isDark,
                onClick = { onOpenDrawer() }
            ) {
                Icon(
                    imageVector = Icons.Filled.Menu,
                    contentDescription = stringResource(R.string.b4_open_drawer),
                    tint = colors.onSurface,
                    modifier = Modifier.size(20.dp)
                )
            }//抽屉键
            androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
            actions()
        }
    }
}//聊天顶栏

/** 玻璃圆形按钮：有着色器走 glassPanel，没有就 squircle 平涂兜底。
 *  这里不做「抽屉期间降档」：按钮只有 40dp，玻璃成本本来就低，
 *  而它挂着 clickable 的按压反馈，按下瞬间改 Modifier 链会把按压态重建，正好砸在抽屉动画首帧上 */
@Composable
internal fun GlassCircleButton(
    size: Dp,
    backdrop: Backdrop?,
    isDark: Boolean,
    onClick: () -> Unit,
    // Touch target may be larger than the visible circle so the button is easier to hit
    hitSize: Dp = size,
    content: @Composable () -> Unit
) {
    val shape = remember(size) { GlassShape(size / 2) }
    val fallbackColor = GlassTopAppBarDefaults.buttonFill()
    Box(
        Modifier
            .size(hitSize)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Box(
            Modifier
                .size(size)
                .glassPanel(
                    backdrop = backdrop,
                    shape = shape,
                    style = GlassDefaults.style(isDark),
                    material = GlassTopAppBarDefaults.buttonMaterial(),
                    stroke = GlassTopAppBarDefaults.buttonStroke(),
                    shadow = GlassShadows.Regular,
                    shading = false,
                    fallback = Modifier
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .squircleSurface(color = fallbackColor, cornerRadius = size / 2)
                ),
            contentAlignment = Alignment.Center
        ) { content() }
    }
}//玻璃圆按钮

/** 统一水波纹点击（沿用 foundation 默认 indication） */
private fun Modifier.miuixTap(onClick: () -> Unit): Modifier =
    this.clickable(onClick = onClick)

/** 取亮度：Miuix 的 colorScheme.surface 决定明暗档 */
private fun Color.luminanceOf(): Float =
    (0.299f * red + 0.587f * green + 0.114f * blue)