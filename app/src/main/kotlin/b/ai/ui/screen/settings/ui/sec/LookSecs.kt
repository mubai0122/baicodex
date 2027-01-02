/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ui.sec

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.Lang
import b.ai.core.data.profile.Profiles
import b.ai.core.media.img.Avatar
import b.ai.core.media.wall.TintPick
import b.ai.core.perm.Perms
import b.ai.device.app.FChat
import b.ai.device.pet.Pet
import b.ai.device.sys.host.PetGrant
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.FontStore
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.AvatarPick
import b.ai.ui.widget.base.ChoiceRow
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeDivider
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.ui.appIconSec

internal val FontPresets =
    listOf(
        R.string.se_163 to 0.9f,
        R.string.se_164 to 1f,
        R.string.se_165 to 1.15f,
        R.string.se_166 to 1.3f,
    )

internal const val TOOL_PAGE = 12

// The lattice glow row under the think switch is shown exactly while the full thinking layout is on
internal fun thinkFullRowVisible(thinkFull: Boolean): Boolean = thinkFull

internal fun scrollBtnStyleLabels() =
    listOf(
        App.self.getString(R.string.b4_default_white),
        App.self.getString(R.string.b5_inherit_glass),
        App.self.getString(R.string.b6_inherit_accent),
    )

internal val jumpTextRes =
    listOf(R.string.se_jump_src_user, R.string.se_jump_src_ai, R.string.se_jump_src_both)

internal fun LazyListScope.uiLookSec() {
    item {
        val act = LocalContext.current as? Activity
        val pickLang: (String) -> Unit = { code ->
            if (Cfg.lang != code) {
                Cfg.lang = code
                act?.recreate()
            }
        }
        SectionTitle(stringResource(R.string.se_167), stringResource(R.string.se_168), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_167))
        SeCard {
            val langs = Lang.options
            SelectField(
                stringResource(R.string.se_167),
                langs.firstOrNull { it.first == Cfg.lang }?.second
                    ?: stringResource(R.string.se_187),
                langs.map { it.first },
                optionLabel = { code -> langs.first { it.first == code }.second },
                isSelected = { Cfg.lang == it },
                onSelect = { pickLang(it) },
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_new_style_t), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_new_style_t))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_new_ui_t),
                stringResource(R.string.se_new_ui_d),
                Cfg.seNewUi,
            ) {
                Cfg.seNewUi = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_render_t),
                stringResource(R.string.se_new_render_d),
                Cfg.seNewRender,
            ) {
                Cfg.seNewRender = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_perf_t),
                stringResource(R.string.se_new_perf_d),
                Cfg.seNewPerf,
            ) {
                Cfg.seNewPerf = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_btn_t),
                stringResource(R.string.se_new_btn_d),
                Cfg.seNewBtn,
            ) {
                Cfg.seNewBtn = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_prefix_t),
                stringResource(R.string.se_new_prefix_d),
                Cfg.seNewPrefix,
            ) {
                Cfg.seNewPrefix = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_charge_t),
                stringResource(R.string.se_new_charge_d),
                Cfg.seNewCharge,
            ) {
                Cfg.seNewCharge = it
            }

            // Both extensions belong to the new slider style, so they fold away with it and the
            // typing glow keeps the slot right above the config entry
            AnimatedVisibility(
                visible = chargeCfgRowVisible(Cfg.seNewCharge),
                enter =
                    fadeIn(tween(FoldEnterFadeMs)) +
                        expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                exit =
                    fadeOut(tween(FoldExitFadeMs)) +
                        shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
            ) {
                Column {
                    SeDivider()
                    CapSwitch(
                        stringResource(R.string.se_new_glow_t),
                        stringResource(R.string.se_new_glow_d),
                        Cfg.seNewGlow,
                    ) {
                        Cfg.seNewGlow = it
                    }
                    // The permanent glow is an extension of the typing halo, so it folds with it
                    AnimatedVisibility(
                        visible = glowAlwaysRowVisible(Cfg.seNewGlow),
                        enter =
                            fadeIn(tween(FoldEnterFadeMs)) +
                                expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                        exit =
                            fadeOut(tween(FoldExitFadeMs)) +
                                shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
                    ) {
                        Column {
                            SeDivider()
                            // Extension of the typing glow, it drops the top tier gate and follows think only
                            CapSwitch(
                                stringResource(R.string.se_glow_always_t),
                                stringResource(R.string.se_glow_always_d),
                                Cfg.seGlowAlways,
                            ) {
                                Cfg.seGlowAlways = it
                            }
                        }
                    }
                    SeDivider()
                    Row(
                        Modifier.fillMaxWidth().tap { sePage("ui_charge")?.let { SeNav.push(it) } },
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                stringResource(R.string.se_charge_cfg_t),
                                fontSize = 14.sp,
                                color = TextPrimary,
                            )
                            Text(
                                stringResource(R.string.se_charge_cfg_sub),
                                fontSize = 11.sp,
                                color = TextSecondary,
                            )
                        }
                        Icon(
                            Icons.Filled.ChevronRight,
                            contentDescription = null,
                            tint = TextSecondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_diff_t),
                stringResource(R.string.se_new_diff_d),
                Cfg.seNewDiff,
            ) {
                Cfg.seNewDiff = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_new_drawer_t),
                stringResource(R.string.se_new_drawer_d),
                Cfg.seNewDrawer,
            ) {
                Cfg.seNewDrawer = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_tool_capsule_t),
                stringResource(R.string.se_tool_capsule_d),
                Cfg.toolCapsule,
            ) {
                Cfg.toolCapsule = it
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_think_full_t),
                stringResource(R.string.se_think_full_d),
                Cfg.thinkFull,
            ) {
                Cfg.thinkFull = it
            }
            // The lattice glow is an extension of the full thinking layout, so it folds away with it
            AnimatedVisibility(
                visible = thinkFullRowVisible(Cfg.thinkFull),
                enter =
                    fadeIn(tween(FoldEnterFadeMs)) +
                        expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                exit =
                    fadeOut(tween(FoldExitFadeMs)) +
                        shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
            ) {
                Column {
                    SeDivider()
                    CapSwitch(
                        stringResource(R.string.se_lattice_glow_t),
                        stringResource(R.string.se_lattice_glow_d),
                        Cfg.latticeGlow,
                    ) {
                        Cfg.latticeGlow = it
                    }
                }
            }
            SeDivider()
            CapSwitch(
                stringResource(R.string.se_search_cite_t),
                stringResource(R.string.se_search_cite_d),
                Cfg.searchCite,
            ) {
                Cfg.searchCite = it
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_030), stringResource(R.string.se_185), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_030))
        SeCard {
            SelectField(
                stringResource(R.string.se_030),
                when (Cfg.darkTheme) {
                    1 -> stringResource(R.string.se_188)
                    2 -> stringResource(R.string.se_189)
                    else -> stringResource(R.string.se_187)
                },
                listOf(0, 1, 2),
                optionLabel = {
                    when (it) {
                        1 -> stringResource(R.string.se_188)
                        2 -> stringResource(R.string.se_189)
                        else -> stringResource(R.string.se_187)
                    }
                },
                isSelected = { Cfg.darkTheme == it },
                onSelect = { Cfg.darkTheme = it },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                when (Cfg.darkTheme) {
                    1 -> stringResource(R.string.se_190)
                    2 -> stringResource(R.string.se_191)
                    else -> stringResource(R.string.se_192)
                },
                fontSize = 11.sp,
                color = TextSecondary,
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_tint_t), stringResource(R.string.se_tint_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_tint_t))
        SeCard {
            val ctx = LocalContext.current
            val scope = rememberCoroutineScope()
            CapSwitch(
                stringResource(R.string.tx_walltint_t),
                if (Cfg.wallTint) stringResource(R.string.tx_walltint_on)
                else stringResource(R.string.tx_walltint_off),
                Cfg.wallTint,
            ) { on ->
                Cfg.wallTint = on
                if (on) {
                    scope.launch {
                        val seed = withContext(Dispatchers.IO) { TintPick.refresh(ctx) }
                        if (seed == 0) {
                            Cfg.wallTint = false
                            Toast.makeText(ctx, R.string.tx_walltint_fail, Toast.LENGTH_SHORT)
                                .show()
                        }
                    }
                }
            }
            LaunchedEffect(Cfg.wallTint, Cfg.bgImg) {
                if (Cfg.wallTint) withContext(Dispatchers.IO) { TintPick.refresh(ctx) }
            }
            Spacer(Modifier.height(10.dp))
            SelectField(
                stringResource(R.string.se_tint_t),
                stringResource(TINT_NAMES[Cfg.themeTint.coerceIn(0, TINT_NAMES.lastIndex)]),
                TINT_NAMES.indices.toList(),
                optionLabel = { stringResource(TINT_NAMES[it]) },
                isSelected = { Cfg.themeTint == it },
                enabled = !Cfg.wallTint,
                onSelect = { Cfg.themeTint = it },
            )
            if (Cfg.wallTint) {
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.tx_walltint_tip),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_032), stringResource(R.string.se_193), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_032))
        SeCard {
            SelectField(
                stringResource(R.string.se_032),
                FontPresets.firstOrNull { kotlin.math.abs(Cfg.fontScale - it.second) < 0.01f }
                    ?.let { stringResource(it.first) } ?: stringResource(R.string.se_164),
                FontPresets.map { it.second },
                optionLabel = { v -> stringResource(FontPresets.first { it.second == v }.first) },
                isSelected = { kotlin.math.abs(Cfg.fontScale - it) < 0.01f },
                onSelect = { Cfg.fontScale = it },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.se_font_cur, (Cfg.fontScale * 100).toInt()),
                fontSize = 11.sp,
                color = TextSecondary,
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_8456bc40), stringResource(R.string.tx_0b5342ec), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_8456bc40))
        SeCard {
            var fontVer by remember { mutableIntStateOf(0) }
            val opts = remember(fontVer) { FontStore.options() }
            val ctx = LocalContext.current
            val pickFont =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    if (uri != null) {
                        val f = FontStore.import(ctx, uri)
                        if (f != null) {
                            fontVer = fontVer + 1
                            Toast.makeText(
                                    ctx,
                                    ctx.getString(R.string.tx_946262ed) + f.name,
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        } else {
                            Toast.makeText(
                                    ctx,
                                    ctx.getString(R.string.tx_84defbe5),
                                    Toast.LENGTH_SHORT,
                                )
                                .show()
                        }
                    }
                }
            SelectField(
                stringResource(R.string.tx_99557469),
                FontStore.label(Cfg.uiFontFile),
                opts,
                desc = stringResource(R.string.tx_a5bccdfb),
                optionLabel = {
                    if (it.isEmpty()) stringResource(R.string.tx_a52f5c20) else FontStore.label(it)
                },
                isSelected = { Cfg.uiFontFile == it },
                onSelect = { Cfg.uiFontFile = it },
            )
            SelectField(
                stringResource(R.string.tx_c4e93556),
                FontStore.label(Cfg.userFontFile),
                opts,
                optionLabel = {
                    if (it.isEmpty()) stringResource(R.string.tx_112be922) else FontStore.label(it)
                },
                isSelected = { Cfg.userFontFile == it },
                onSelect = { Cfg.userFontFile = it },
            )
            SelectField(
                stringResource(R.string.tx_f2af02ae),
                FontStore.label(Cfg.aiFontFile),
                opts,
                optionLabel = {
                    if (it.isEmpty()) stringResource(R.string.tx_112be922) else FontStore.label(it)
                },
                isSelected = { Cfg.aiFontFile == it },
                onSelect = { Cfg.aiFontFile = it },
            )
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.tx_7b5ff17c),
                "${Cfg.globalIndent} dp",
                Cfg.globalIndent.toFloat(),
                0f..32f,
                1f,
            ) {
                Cfg.globalIndent = it.toInt()
            }
            Spacer(Modifier.height(6.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GhostButton(
                    stringResource(R.string.tx_d94fd817),
                    modifier = Modifier.height(36.dp),
                ) {
                    pickFont.launch(arrayOf("*/*"))
                }
                Spacer(Modifier.width(8.dp))
                Text(
                    if (opts.size <= 1) stringResource(R.string.tx_4d6e461d)
                    else stringResource(R.string.tx_935695b1, opts.size - 1),
                    fontSize = 10.5.sp,
                    color = TextSecondary,
                )
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_366d6528), stringResource(R.string.tx_73d7e891), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_366d6528))
        SeCard {
            GlassSlider(
                stringResource(R.string.tx_4210b61b),
                "${Cfg.dialogCorner} dp",
                Cfg.dialogCorner.toFloat(),
                0f..32f,
                2f,
            ) {
                Cfg.dialogCorner = it.toInt()
            }
            GlassSlider(
                stringResource(R.string.tx_b972541e),
                "${Cfg.sliderTrack}%",
                Cfg.sliderTrack.toFloat(),
                5f..60f,
                5f,
            ) {
                Cfg.sliderTrack = it.toInt()
            }
            GlassSlider(
                stringResource(R.string.tx_a83942eb),
                "${Cfg.sliderTrackH} dp",
                Cfg.sliderTrackH.toFloat(),
                8f..22f,
                1f,
            ) {
                Cfg.sliderTrackH = it.toInt()
            }
            Text(stringResource(R.string.tx_5d94fa40), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
            Row(
                Modifier.fillMaxWidth().heightIn(min = 44.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val haptic = switchHaptic()
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.tx_9bfd20b1),
                        fontSize = 13.5.sp,
                        color = TextPrimary,
                    )
                    Text(
                        if (Cfg.sliderAccent) stringResource(R.string.tx_0556c32b)
                        else stringResource(R.string.tx_daf51302),
                        fontSize = 10.5.sp,
                        color = TextSecondary,
                    )
                }
                SeSwitch(
                    checked = Cfg.sliderAccent,
                    onCheckedChange = {
                        haptic()
                        Cfg.sliderAccent = it
                    },
                    colors =
                        SeSwitchDefaults.colors(
                            checkedThumbColor = SurfaceWhite,
                            checkedTrackColor = AccentBlue,
                        ),
                )
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_bg), stringResource(R.string.se_bg_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_bg))
        SeCard {
            SelectField(
                stringResource(R.string.se_bg),
                when (Cfg.bgStyle) {
                    1 -> stringResource(R.string.se_bg_grad)
                    2 -> stringResource(R.string.se_bg_dots)
                    else -> stringResource(R.string.se_bg_plain)
                },
                listOf(0, 1, 2),
                optionLabel = {
                    when (it) {
                        1 -> stringResource(R.string.se_bg_grad)
                        2 -> stringResource(R.string.se_bg_dots)
                        else -> stringResource(R.string.se_bg_plain)
                    }
                },
                isSelected = { Cfg.bgStyle == it },
                onSelect = { Cfg.bgStyle = it },
            )
            Spacer(Modifier.height(10.dp))
            BgImagePick()
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_glass_t), stringResource(R.string.se_glass_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_glass_t))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_glass_card),
                stringResource(R.string.se_glass_card_d),
                Cfg.glassCard,
            ) {
                Cfg.glassCard = it
            }
            FollowBlock(Cfg.glassCard) {
                Spacer(Modifier.height(10.dp))
                GlassSlider(
                    stringResource(R.string.tx_713fd45a),
                    "${Cfg.glassLens} dp",
                    Cfg.glassLens.toFloat(),
                    0f..24f,
                    step = 1f,
                ) {
                    Cfg.glassLens = it.toInt()
                }
                Text(stringResource(R.string.tx_1b605a1e), fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                GlassSlider(
                    stringResource(R.string.tx_d73f1ed6),
                    "${Cfg.glassHi}%",
                    Cfg.glassHi.toFloat(),
                    0f..100f,
                    step = 5f,
                ) {
                    Cfg.glassHi = it.toInt()
                }
                Text(stringResource(R.string.tx_e82c50b0), fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.height(8.dp))
                GlassSlider(
                    stringResource(R.string.tx_fd5f796f),
                    "${Cfg.glassVeil}%",
                    Cfg.glassVeil.toFloat(),
                    0f..60f,
                    step = 2f,
                ) {
                    Cfg.glassVeil = it.toInt()
                }
                Text(stringResource(R.string.tx_ba3f1876), fontSize = 10.sp, color = TextSecondary)
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_tactile),
                stringResource(R.string.se_tactile_d),
                Cfg.tactileBtn,
            ) {
                Cfg.tactileBtn = it
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_glass_bar),
                stringResource(R.string.se_glass_bar_d),
                Cfg.glassBar,
            ) {
                Cfg.glassBar = it
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_grad_blur_t),
                stringResource(R.string.se_grad_blur_d),
                Cfg.gradBlur,
            ) {
                Cfg.gradBlur = it
            }
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                stringResource(R.string.se_glass_blur),
                stringResource(R.string.se_glass_blur_v, Cfg.glassBlur),
                Cfg.glassBlur.toFloat(),
                0f..20f,
                step = 1f,
            ) {
                Cfg.glassBlur = it.toInt()
            }
            Text(stringResource(R.string.se_glass_blur_d), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                stringResource(R.string.tx_fa5d97dd),
                "${Cfg.cardAlpha}%",
                Cfg.cardAlpha.toFloat(),
                0f..100f,
                step = 5f,
            ) {
                Cfg.cardAlpha = it.toInt()
            }
            Text(stringResource(R.string.tx_47aeba9f), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                stringResource(R.string.tx_3d86509a),
                "${Cfg.cardCorner} dp",
                Cfg.cardCorner.toFloat(),
                0f..32f,
                step = 4f,
            ) {
                Cfg.cardCorner = it.toInt()
            }
            Text(stringResource(R.string.tx_ec83af0d), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            SelectField(
                label = stringResource(R.string.tx_f778da7e),
                value = scrollBtnStyleLabels()[Cfg.scrollBtnStyle],
                options = listOf(0, 1, 2),
                desc = stringResource(R.string.tx_96a5feb3),
                optionLabel = { scrollBtnStyleLabels()[it] },
                isSelected = { it == Cfg.scrollBtnStyle },
                onSelect = { Cfg.scrollBtnStyle = it },
            )
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_jump_t),
                stringResource(R.string.se_jump_d),
                Cfg.scrollJumpOn,
            ) {
                Cfg.scrollJumpOn = it
            }
            AnimatedVisibility(
                visible = Cfg.scrollJumpOn,
                enter =
                    fadeIn(tween(FoldEnterFadeMs)) +
                        expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                exit =
                    fadeOut(tween(FoldExitFadeMs)) +
                        shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
            ) {
                Column {
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        label = stringResource(R.string.se_jump_count),
                        value = stringResource(R.string.se2_n_items, Cfg.scrollJumpCount),
                        options = listOf(5, 7, 10, 15, 20),
                        optionLabel = { stringResource(R.string.se2_n_items, it) },
                        isSelected = { Cfg.scrollJumpCount == it },
                        onSelect = { Cfg.scrollJumpCount = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    SelectField(
                        label = stringResource(R.string.se_jump_text),
                        value = stringResource(jumpTextRes[Cfg.scrollJumpText]),
                        options = listOf(0, 1, 2),
                        optionLabel = { stringResource(jumpTextRes[it]) },
                        isSelected = { Cfg.scrollJumpText == it },
                        onSelect = { Cfg.scrollJumpText = it },
                    )
                    Spacer(Modifier.height(8.dp))
                    CapSwitch(
                        stringResource(R.string.se_jump_clip),
                        stringResource(R.string.se_jump_clip_d),
                        Cfg.scrollJumpClip,
                    ) {
                        Cfg.scrollJumpClip = it
                    }
                    AnimatedVisibility(
                        visible = Cfg.scrollJumpClip,
                        enter =
                            fadeIn(tween(FoldEnterFadeMs)) +
                                expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                        exit =
                            fadeOut(tween(FoldExitFadeMs)) +
                                shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
                    ) {
                        Column {
                            Spacer(Modifier.height(8.dp))
                            GlassSlider(
                                stringResource(R.string.se_jump_chars),
                                stringResource(R.string.se_jump_chars_v, Cfg.scrollJumpChars),
                                Cfg.scrollJumpChars.toFloat(),
                                10f..120f,
                                step = 5f,
                            ) {
                                Cfg.scrollJumpChars = it.toInt()
                            }
                        }
                    }
                }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_033), stringResource(R.string.se_195), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_033))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_196),
                stringResource(R.string.se_197),
                Cfg.floatInput,
            ) {
                Cfg.floatInput = it
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_fullin_on_t),
                stringResource(R.string.se_fullin_on_d),
                Cfg.fullInputOn,
            ) {
                Cfg.fullInputOn = it
            }
            FollowBlock(Cfg.fullInputOn) {
                Spacer(Modifier.height(10.dp))
                CapSwitch(
                    stringResource(R.string.se_fullin_t),
                    stringResource(R.string.se_fullin_d),
                    Cfg.fullInputNew,
                ) {
                    Cfg.fullInputNew = it
                }
                FollowBlock(Cfg.fullInputNew) {
                    Spacer(Modifier.height(6.dp))
                    GlassSlider(
                        stringResource(R.string.se_fullin_th),
                        stringResource(R.string.se_fullin_th_v, Cfg.fullInputTh),
                        Cfg.fullInputTh.toFloat(),
                        5f..200f,
                        step = 5f,
                    ) {
                        Cfg.fullInputTh = it.toInt()
                    }
                    Text(
                        stringResource(R.string.se_fullin_th_d),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_paste_t),
                stringResource(R.string.se_paste_d),
                Cfg.pasteToFile,
            ) {
                Cfg.pasteToFile = it
            }
            FollowBlock(Cfg.pasteToFile) {
                Spacer(Modifier.height(6.dp))
                GlassSlider(
                    stringResource(R.string.se_paste_limit),
                    stringResource(R.string.se_paste_limit_v, Cfg.pasteLimit),
                    Cfg.pasteLimit.toFloat(),
                    500f..20000f,
                    step = 500f,
                ) {
                    Cfg.pasteLimit = it.toInt()
                }
                Text(
                    stringResource(R.string.se_paste_limit_d),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_035), stringResource(R.string.se_198), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_035))
        SeCard {
            Field(
                label = stringResource(R.string.se_199),
                value = Cfg.hintText,
                onValueChange = { Cfg.hintText = it },
                placeholder = stringResource(R.string.se_200),
                singleLine = false,
                minLines = 3,
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (Cfg.hintText.isBlank()) stringResource(R.string.se2_hint_none)
                else
                    stringResource(
                        R.string.se2_hint_n,
                        Cfg.hintText.lines().count { it.isNotBlank() },
                    ),
                fontSize = 11.sp,
                color = TextSecondary,
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_tool_fold_t), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_tool_fold_t))
        SeCard {
            GlassSlider(
                stringResource(R.string.se_tool_fold_t),
                if (Cfg.toolFold <= 0) stringResource(R.string.se_tool_fold_off)
                else stringResource(R.string.se_tool_fold_v, Cfg.toolFold),
                Cfg.toolFold.toFloat(),
                0f..8f,
                step = 1f,
            ) {
                Cfg.toolFold = it.toInt()
            }
            Text(stringResource(R.string.se_tool_fold_d), fontSize = 10.sp, color = TextSecondary)
        }
    }
    appIconSec()
}

internal fun LazyListScope.uiPersonSec(onOpenPet: () -> Unit) {
    item {
        SectionTitle(stringResource(R.string.se_169), stringResource(R.string.se_170), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_169))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_171),
                stringResource(R.string.se_172),
                Cfg.showAvatar,
            ) { on ->
                Cfg.avatarOn = on
                Cfg.noAvatar = !on
            }
            FollowBlock(Cfg.showAvatar) {
                Spacer(Modifier.height(10.dp))
                GlassSlider(
                    stringResource(R.string.ui_avatar_size),
                    "${Cfg.avatarSize} dp",
                    Cfg.avatarSize.toFloat(),
                    20f..48f,
                    step = 2f,
                ) {
                    Cfg.avatarSize = it.toInt()
                }
                Text(
                    stringResource(R.string.ui_avatar_size_d),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
    }
    if (Cfg.showAvatar) {
        item {
            Spacer(Modifier.height(10.dp))
            AvatarPick(
                stringResource(R.string.se_177),
                stringResource(R.string.se_178),
                Cfg.avatarUser,
            ) { p ->
                Avatar.forget(Cfg.avatarUser)
                Cfg.avatarUser = p
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            AvatarPick(
                stringResource(R.string.se_179),
                stringResource(R.string.se_180),
                Avatar.aiPath(),
            ) { p ->
                Avatar.forget(Cfg.avatarAi)
                Cfg.avatarAi = p
                Cfg.avatarAiMode = if (p.isEmpty()) "persona" else "custom"
            }
        }
        item {
            Spacer(Modifier.height(10.dp))
            SeCard {
                ChoiceRow(
                    stringResource(R.string.se_181),
                    stringResource(R.string.se_182),
                    Cfg.avatarAiMode != "custom",
                ) {
                    Cfg.avatarAiMode = "persona"
                }
                ChoiceRow(
                    stringResource(R.string.se_183),
                    if (Cfg.avatarAi.isEmpty()) stringResource(R.string.se_184)
                    else stringResource(R.string.se_186),
                    Cfg.avatarAiMode == "custom",
                ) {
                    if (Cfg.avatarAi.isNotBlank()) Cfg.avatarAiMode = "custom"
                }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SeCard {
            val styleLabels =
                listOf(
                    stringResource(R.string.se_card_style_split),
                    stringResource(R.string.se_card_style_whole),
                    stringResource(R.string.se_card_style_none),
                )
            SelectField(
                label = stringResource(R.string.se_card_style),
                value = styleLabels.getOrElse(Cfg.chatCardStyle) { styleLabels[2] },
                options = listOf(0, 1, 2),
                optionLabel = { styleLabels[it] },
                isSelected = { it == Cfg.chatCardStyle },
                onSelect = { v ->
                    Cfg.chatCardStyle = v
                    Cfg.noAvatar = v == 2
                },
            )
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.se_card_style_note),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
    item {
        Spacer(Modifier.height(10.dp))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_173),
                stringResource(R.string.se_174),
                Cfg.bubbleCapsule,
            ) {
                Cfg.bubbleCapsule = it
            }
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                stringResource(R.string.ui_bubble_pad_h),
                "${Cfg.bubblePadH} dp",
                Cfg.bubblePadH.toFloat(),
                6f..24f,
                step = 1f,
            ) {
                Cfg.bubblePadH = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.ui_bubble_pad_v),
                "${Cfg.bubblePadV} dp",
                Cfg.bubblePadV.toFloat(),
                4f..20f,
                step = 1f,
            ) {
                Cfg.bubblePadV = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.ui_bubble_radius),
                "${Cfg.bubbleRadius} dp",
                Cfg.bubbleRadius.toFloat(),
                0f..24f,
                step = 1f,
            ) {
                Cfg.bubbleRadius = it.toInt()
            }
            Text(stringResource(R.string.ui_bubble_note), fontSize = 10.sp, color = TextSecondary)
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_min_t), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_min_t))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_min_bar),
                stringResource(R.string.se_min_bar_d),
                Cfg.uiMinimalBar,
            ) {
                Cfg.uiMinimalBar = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_min_input),
                stringResource(R.string.se_min_input_d),
                Cfg.uiMinimalInput,
            ) {
                Cfg.uiMinimalInput = it
            }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.se_min_home),
                stringResource(R.string.se_min_home_d),
                Cfg.uiMinimalHome,
            ) {
                Cfg.uiMinimalHome = it
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.se_min_note), fontSize = 10.sp, color = TextSecondary)
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_bal), stringResource(R.string.se_bal_sub), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_bal))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_bal_on),
                stringResource(R.string.se_bal_on_d),
                Cfg.balNotify,
            ) {
                Cfg.balNotify = it
            }
            FollowBlock(Cfg.balNotify) {
                Spacer(Modifier.height(6.dp))
                GlassSlider(
                    stringResource(R.string.se_bal_th),
                    stringResource(R.string.se_bal_th_v, Cfg.balThreshold),
                    Cfg.balThreshold.toFloat(),
                    1f..100f,
                    step = 1f,
                ) {
                    Cfg.balThreshold = it.toInt()
                }
                Text(stringResource(R.string.se_bal_th_d), fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.height(10.dp))
                val balProfiles = Profiles.list
                val balSrc = balProfiles.firstOrNull { it.id == Cfg.balProfileId }
                // Option text names the model, the empty config reads the placeholder not the vendor
                val balNoModel = stringResource(R.string.ms_no_model)
                SelectField(
                    stringResource(R.string.se_bal_src),
                    balSrc?.let { profileCapsule(it, balNoModel) }
                        ?: stringResource(R.string.se_bal_src_auto),
                    listOf("") + balProfiles.map { it.id },
                    optionLabel = { id ->
                        if (id.isBlank()) stringResource(R.string.se_bal_src_auto)
                        else
                            balProfiles.firstOrNull { it.id == id }?.let {
                                profileCapsule(it, balNoModel)
                            } ?: id
                    },
                    isSelected = { Cfg.balProfileId == it },
                    onSelect = { Cfg.balProfileId = it },
                )
                Text(stringResource(R.string.se_bal_src_d), fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
    uiPrefSec(onOpenPet)
}

internal fun LazyListScope.uiNavSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_2ecb1bb9), stringResource(R.string.tx_bb007351), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_2ecb1bb9))
        SeCard {
            val fctx = LocalContext.current
            val overlayOk = Pet.canShow(fctx)
            val aliveOk = Perms.batteryFree(fctx)
            SelfCheckRow(
                stringResource(R.string.tx_720ab972),
                if (overlayOk) stringResource(R.string.tx_0c47bf01)
                else stringResource(R.string.tx_b6f6ccf7),
                overlayOk,
            ) {
                PetGrant.openOverlaySetting(fctx)
            }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.tx_2911c1e5),
                if (aliveOk) stringResource(R.string.tx_cd36e684)
                else stringResource(R.string.tx_adc2cb46),
                aliveOk,
            ) {
                Perms.openSpecial(fctx, Perms.SP_BATTERY)
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.tx_3b4c7ed4),
                if (Cfg.fcOn) stringResource(R.string.tx_d742e670)
                else stringResource(R.string.tx_9ec0f5da),
                Cfg.fcOn,
            ) { on ->
                if (!on) {
                    Cfg.fcOn = false
                    FChat.hide()
                } else if (Pet.canShow(fctx)) {
                    Cfg.fcOn = true
                    FChat.show(fctx)
                } else {
                    Cfg.fcOn = false
                    PetGrant.openOverlaySetting(fctx)
                }
            }
            Spacer(Modifier.height(10.dp))
            GlassSlider(
                stringResource(R.string.tx_cae01fea),
                "${Cfg.fcW} dp",
                Cfg.fcW.toFloat(),
                220f..480f,
                step = 10f,
            ) {
                Cfg.fcW = it.toInt()
                FChat.apply()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.tx_c73258a2),
                "${Cfg.fcH} dp",
                Cfg.fcH.toFloat(),
                260f..900f,
                step = 20f,
            ) {
                Cfg.fcH = it.toInt()
                FChat.apply()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.tx_e013ea26),
                "${Cfg.fcAlpha}%",
                Cfg.fcAlpha.toFloat(),
                40f..100f,
                step = 5f,
            ) {
                Cfg.fcAlpha = it.toInt()
                FChat.apply()
            }
            Text(stringResource(R.string.tx_529f8817), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.tx_48f369a7),
                "${Cfg.fcFont} sp",
                Cfg.fcFont.toFloat(),
                10f..22f,
                step = 1f,
            ) {
                Cfg.fcFont = it.toInt()
                FChat.apply()
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(
                    stringResource(R.string.tx_e90e4777),
                    modifier = Modifier.height(36.dp),
                ) {
                    Cfg.fcX = -1
                    Cfg.fcY = -1
                    FChat.apply()
                }
                GhostButton(
                    if (Cfg.fcOn) stringResource(R.string.tx_5f4766cc)
                    else stringResource(R.string.tx_ea02bb1f),
                    modifier = Modifier.height(36.dp),
                ) {
                    if (Cfg.fcOn) {
                        Cfg.fcOn = false
                        FChat.hide()
                    } else if (Pet.canShow(fctx)) {
                        Cfg.fcOn = true
                        FChat.show(fctx)
                    } else {
                        PetGrant.openOverlaySetting(fctx)
                    }
                }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_037), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_037))
        SeCard {
            CapSwitch(
                stringResource(R.string.se2_back_title),
                stringResource(R.string.se2_back_desc),
                Cfg.predictiveBack,
            ) {
                Cfg.predictiveBack = it
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_edge_swipe_t),
                stringResource(R.string.se_edge_swipe_d),
                Cfg.edgeSwipe,
            ) {
                Cfg.edgeSwipe = it
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.se_exit_confirm_t),
                stringResource(R.string.se_exit_confirm_d),
                Cfg.exitConfirm,
            ) {
                Cfg.exitConfirm = it
            }
        }
    }
}