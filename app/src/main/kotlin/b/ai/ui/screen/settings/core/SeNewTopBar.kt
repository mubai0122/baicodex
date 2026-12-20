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


internal val SeNewBarExpanded = 96.dp
internal val SeNewBarCollapsed = 56.dp
internal fun Modifier.captureSeBarBackdrop(backdrop: LayerBackdrop?): Modifier =
    if (backdrop == null) this else this.miuixLayerBackdrop(backdrop)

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
    val progressive = backdrop != null && isRuntimeShaderSupported() && Cfg.gradBlur
    val insetTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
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
        Modifier.background(fallbackBand)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .offset(y = -insetTop)
            .height(barH + insetTop)
            .then(band)
            .padding(top = insetTop),
        contentAlignment = Alignment.BottomStart
    ) {
        Row(
            Modifier
                .fillMaxWidth()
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
}