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

/**
 * Experimental Settings top bar: a large title that collapses into a compact one while the list
 * scrolls, sitting on a progressive-blur band sampled from the scrolling content underneath.
 * Only used when Cfg.seNewUi is on; the original header stays for every other case.
 */

package b.ai.ui.screen.settings.core

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.widget.tap
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.blur.BlendColorEntry
import top.yukonga.miuix.kmp.blur.BlurDefaults
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.ProgressiveBlur
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.progressiveTextureBlur
import top.yukonga.miuix.kmp.glass.GlassTopAppBarDefaults
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported

/** 新版设置页顶栏高度：展开态（大标题）与收缩态（普通标题），列表用它当顶部留白 */
internal val SeNewBarExpanded = 96.dp
internal val SeNewBarCollapsed = 56.dp

/**
 * 把 miuix 采样源挂到根容器上：只有挂上去才有人被采样，
 * 否则渐进模糊带采到的是一片空白（看起来就是一条纯色条）。
 */
internal fun Modifier.captureSeBarBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null) this else this.miuixLayerBackdrop(backdrop)

/**
 * 新版设置顶栏：渐进模糊带 + 可收缩大标题 + 搜索/返回按钮。
 * 模糊带是从列表内容层采样的，所以列表必须把内容滚到栏下面（用 contentPadding 让位），
 * 这样滚动时才会出现「内容被模糊吃掉」的效果。
 */
@Composable
internal fun SeNewTopBar(
    backdrop: Backdrop?,
    collapsed: Boolean,
    find: Boolean,
    onToggleFind: () -> Unit,
    onBack: () -> Unit
) {
    val barH by animateDpAsState(
        targetValue = if (collapsed) SeNewBarCollapsed else SeNewBarExpanded,
        animationSpec = tween(180),
        label = "seBarH"
    )
    val titleSize by animateFloatAsState(
        targetValue = if (collapsed) 19f else 28f,
        animationSpec = tween(180),
        label = "seBarTitle"
    )
    // Real progressive blur only when the shader is available and the user kept it on
    val progressive = backdrop != null && isRuntimeShaderSupported() && Cfg.gradBlur
    //状态栏必须一起进模糊带：外层容器吃了 safeDrawing 内边距，这里用负偏移把栏顶回屏幕顶端，
    //高度补上状态栏，内容再按状态栏下移，视觉上就是「模糊从状态栏开始」
    val insetTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    //模糊关闭时的条带与 eta 同款：miuix 的 bandBrush，用本体色做一条半透明条带，
    //透明度按 smootherstep（6t^5-15t^4+10t^3）从顶部 0.9 平滑衰减到底部 0，
    //半透明会透出下面的页面底与滚动内容，既不是实色块也不是阴影，并随主题色变化
    val bandColor = BgGray
    val fallbackBand = remember(bandColor) { GlassTopAppBarDefaults.bandBrush(bandColor) }
    val band = if (progressive) {
        val tint = remember { listOf(BlendColorEntry(BgGray.copy(alpha = 0.06f))) }
        Modifier
            .progressiveTextureBlur(
                backdrop = backdrop,
                shape = RectangleShape,
                gradient = ProgressiveBlur.Top.copy(curve = 0.25f),
                blurRadius = GlassTopAppBarDefaults.ProgressiveBlurRadius.value,
                colors = BlurDefaults.blurColors(blendColors = tint)
            )
    } else {
        //模糊关闭：半透明条带（同 eta），内容滚到带下缘是被透明度吃掉而不是被实色盖住
        Modifier.background(fallbackBand)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .offset(y = -insetTop)
            .height(barH + insetTop)
            .then(band)
            .padding(top = insetTop),
        //大标题必须贴栏底：Box 默认 TopStart 会把标题顶在状态栏下面，栏内下半部
        //那几十 dp 就成了「标题与内容之间的一大块空白」
        contentAlignment = Alignment.BottomStart
    ) {
        Row(
            Modifier
                .fillMaxWidth()
                //标题在栏内垂直居中，大标题态与收缩态都不贴边
                .padding(start = 18.dp, end = 10.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                stringResource(R.string.se_056),
                fontSize = titleSize.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary
            )
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .liquidBg(
                        RoundedCornerShape(9.dp),
                        tint = if (find) AccentBlueSoft else SurfaceWhite,
                        gate = 0.dp
                    )
                    .tap { onToggleFind() }
                    .padding(8.dp)
            ) {
                Icon(
                    Icons.Filled.Search,
                    contentDescription = stringResource(R.string.se_058),
                    //搜索按钮跟返回键一样走主题色，不再是一颗灰图标
                    tint = AccentBlue,
                    modifier = Modifier.size(15.dp)
                )
            }
            Spacer(Modifier.width(8.dp))
            Row(
                Modifier
                    .liquidBg(RoundedCornerShape(9.dp), tint = AccentBlueSoft, gate = 0.dp)
                    .tap { onBack() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.se_059),
                    tint = AccentBlue,
                    modifier = Modifier.size(14.dp)
                )
                Spacer(Modifier.width(4.dp))
                Text(stringResource(R.string.se_059), fontSize = 11.sp, color = AccentBlue)
            }
        }
    }
} //新版设置顶栏