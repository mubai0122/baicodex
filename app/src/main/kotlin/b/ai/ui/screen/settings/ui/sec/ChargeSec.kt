/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ui.sec

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.model.chat.opt.Effort
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.input.ChargeMotionFast
import b.ai.ui.input.ChargeMotionFull
import b.ai.ui.input.ChargeMotionQuick
import b.ai.ui.input.ChargeMotionSmooth
import b.ai.ui.input.ChargeTicksDim
import b.ai.ui.input.ChargeTicksHidden
import b.ai.ui.input.ChargeTicksHighlight
import b.ai.ui.input.CodexChargeSlider
import b.ai.ui.screen.settings.core.se.SeHost
import b.ai.ui.screen.settings.core.ui.SeNewBarCollapsed
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeDivider
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField

private data class ChargeOption(val key: String, val title: Int, val desc: Int)

private val FallbackPreviewLevels = listOf("low", "medium", "high")

internal fun chargePreviewLevels(showable: Boolean, labels: List<String>): List<String> =
    if (showable && labels.size >= 2) labels else FallbackPreviewLevels

internal fun chargePreviewPad(seNewUi: Boolean, collapsed: Boolean): Dp =
    if (seNewUi && collapsed) SeNewBarCollapsed else 0.dp

// Shared fold spec of the expandable settings rows so every one of them opens and closes alike
internal const val FoldEnterFadeMs = 180

internal const val FoldEnterExpandMs = 220

internal const val FoldExitFadeMs = 80

internal const val FoldExitShrinkMs = 160

// The slider config row under the charge switch is shown exactly while the new charge is on
internal fun chargeCfgRowVisible(newCharge: Boolean): Boolean = newCharge

// The permanent glow row under the halo switch is shown exactly while the halo is on
internal fun glowAlwaysRowVisible(glowPref: Boolean): Boolean = glowPref

@Composable
private fun ChargePreview(host: SeHost) {
    val scroll = host.pageScroll

    val collapsed by
        remember(scroll) {
            derivedStateOf {
                val s = scroll ?: return@derivedStateOf false
                s.firstVisibleItemIndex > 0 || s.firstVisibleItemScrollOffset > 8
            }
        }
    val pad by
        animateDpAsState(
            targetValue = chargePreviewPad(Cfg.seNewUi, collapsed),
            animationSpec = tween(180),
            label = "chargePreviewPad",
        )
    val table =
        Effort.table(Cfg.providerId, Cfg.model, Cfg.profThinkLevels, Cfg.profThinkLevelsJson)
    val levels = chargePreviewLevels(table.showable, table.labels)

    var demo by remember(levels.size) { mutableIntStateOf(levels.lastIndex) }
    val corner = Cfg.cardCorner.coerceIn(0, 32).dp
    Column(
        Modifier.fillMaxWidth()
            .padding(top = pad, bottom = 8.dp)
            .liquidBg(RoundedCornerShape(corner), tint = SurfaceWhite, gate = 0.dp)
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(R.string.se_charge_preview_t),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(4.dp))
        CodexChargeSlider(levels = levels, index = demo, enabled = true) { demo = it }
    }
}

internal fun LazyListScope.chargeCfgSec(host: SeHost) {

    stickyHeader(key = "charge_preview", contentType = "charge_preview") { ChargePreview(host) }
    item {
        Spacer(Modifier.height(14.dp))
        SeCard {
            ChargePick(
                label = stringResource(R.string.se_charge_motion_t),
                options = motionOptions(),
                current = Cfg.chargeMotion,
            ) {
                Cfg.chargeMotion = it
            }
            SeDivider()
            ChargePick(
                label = stringResource(R.string.se_charge_ticks_t),
                options = ticksOptions(),
                current = Cfg.chargeTicks,
            ) {
                Cfg.chargeTicks = it
            }
            SeDivider()
            ChargePick(
                label = stringResource(R.string.se_charge_shape_t),
                options = shapeOptions(),
                current = Cfg.chargeShape,
            ) {
                Cfg.chargeShape = it
            }
            SeDivider()
            ChargePick(
                label = stringResource(R.string.se_charge_palette_t),
                options = paletteOptions(),
                current = Cfg.chargePalette,
            ) {
                Cfg.chargePalette = it
            }
            SeDivider()
            ChargePick(
                label = stringResource(R.string.se_charge_tap_t),
                options = tapOptions(),
                current = Cfg.chargeTap,
            ) {
                Cfg.chargeTap = it
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_charge_fx_t), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_charge_fx_t))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_charge_fx_meteor_t),
                stringResource(R.string.se_charge_fx_meteor_d),
                Cfg.chargeMeteor,
            ) {
                Cfg.chargeMeteor = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_charge_fx_depth_t),
                stringResource(R.string.se_charge_fx_depth_d),
                Cfg.chargeDepth,
            ) {
                Cfg.chargeDepth = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_charge_fx_twinkle_t),
                stringResource(R.string.se_charge_fx_twinkle_d),
                Cfg.chargeTwinkle,
            ) {
                Cfg.chargeTwinkle = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_charge_fx_burst_t),
                stringResource(R.string.se_charge_fx_burst_d),
                Cfg.chargeBurst,
            ) {
                Cfg.chargeBurst = it
            }
        }
    }
}

@Composable
private fun ChargePick(
    label: String,
    options: List<ChargeOption>,
    current: String,
    onPick: (String) -> Unit,
) {
    val cur = options.firstOrNull { it.key == current } ?: options.first()
    SelectField(
        label = label,
        value = stringResource(cur.title),
        options = options,
        desc = if (cur.desc != 0) stringResource(cur.desc) else null,
        optionLabel = { stringResource(it.title) },
        isSelected = { it.key == current },
        onSelect = { onPick(it.key) },
    )
}

private fun motionOptions(): List<ChargeOption> =
    listOf(
        ChargeOption(
            ChargeMotionFast,
            R.string.se_charge_motion_fast_t,
            R.string.se_charge_motion_fast_d,
        ),
        ChargeOption(
            ChargeMotionSmooth,
            R.string.se_charge_motion_smooth_t,
            R.string.se_charge_motion_smooth_d,
        ),
        ChargeOption(
            ChargeMotionQuick,
            R.string.se_charge_motion_quick_t,
            R.string.se_charge_motion_quick_d,
        ),
        ChargeOption(
            ChargeMotionFull,
            R.string.se_charge_motion_full_t,
            R.string.se_charge_motion_full_d,
        ),
    )

private fun ticksOptions(): List<ChargeOption> =
    listOf(
        ChargeOption(ChargeTicksHighlight, R.string.se_charge_ticks_highlight, 0),
        ChargeOption(ChargeTicksDim, R.string.se_charge_ticks_dim, 0),
        ChargeOption(ChargeTicksHidden, R.string.se_charge_ticks_hidden, 0),
    )

private fun shapeOptions(): List<ChargeOption> =
    listOf(
        ChargeOption("dot", R.string.se_charge_shape_dot, 0),
        ChargeOption("diamond", R.string.se_charge_shape_diamond, 0),
        ChargeOption("spark", R.string.se_charge_shape_spark, 0),
    )

private fun paletteOptions(): List<ChargeOption> =
    listOf(
        ChargeOption("default", R.string.se_charge_palette_default, 0),
        ChargeOption("aurora", R.string.se_charge_palette_aurora, 0),
        ChargeOption("sunset", R.string.se_charge_palette_sunset, 0),
    )

private fun tapOptions(): List<ChargeOption> =
    listOf(
        ChargeOption("smooth", R.string.se_charge_tap_smooth, R.string.se_charge_tap_smooth_d),
        ChargeOption("instant", R.string.se_charge_tap_instant, R.string.se_charge_tap_instant_d),
    )