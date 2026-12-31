
/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Settings page of the bundled 3d previewer.
 *
 * Every value the viewer page reads at boot and every switch its drawer starts from is
 * editable here, so no picture parameter is hidden inside the page. Edits land in the
 * same store the viewer loads, saved with a short debounce so a slider drag does not
 * write the file on every step.
 */

package b.ai.ui.screen.settings.kit.sec

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.device.model.GlbConf
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.GlbBgPresets
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.delay
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.kit.GlassSlider

fun LazyListScope.glbConfSec() {
    item { GlbConfBody() }
}

@Composable
internal fun GlbConfBody() {
    var cfg by remember { mutableStateOf(GlbConf.load()) }
    var savedFlag by remember { mutableStateOf(false) }

    // Slider drags fire on every step, a short debounce keeps the file write off the drag path
    LaunchedEffect(cfg) {
        delay(240)
        if (GlbConf.save(cfg).isEmpty()) {
            savedFlag = true
            delay(1200)
            savedFlag = false
        }
    }

    fun put(next: GlbConf.Cfg) {
        cfg = next
    }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(
            stringResource(R.string.glb_conf_title),
            stringResource(R.string.glb_conf_sub),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.glb_conf_title),
        )

        // Rendering: tone, antialias, pixel ratio and camera
        SectionTitle(stringResource(R.string.glb_conf_sec_look), null, icon = seSecIconOn(Cfg.seNewPrefix, R.string.glb_conf_sec_look))
        SeCard {
            Text(stringResource(R.string.glb_conf_bg), fontSize = 14.sp, color = TextPrimary)
            Text(
                stringResource(R.string.glb_conf_bg_d),
                fontSize = 11.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlbBgPresets.forEach { tone ->
                    val on = cfg.bg == tone
                    Box(
                        Modifier.size(38.dp)
                            .background(Color(tone), RoundedCornerShape(10.dp))
                            .border(
                                if (on) 2.dp else 1.dp,
                                if (on) AccentBlue else BorderGray,
                                RoundedCornerShape(10.dp),
                            )
                            .tap { put(cfg.copy(bg = tone)) },
                        contentAlignment = Alignment.Center,
                    ) {}
                }
            }
            Spacer(Modifier.height(12.dp))
            CapSwitch(
                stringResource(R.string.glb_conf_aa),
                stringResource(R.string.glb_conf_aa_d),
                cfg.antialias,
            ) { put(cfg.copy(antialias = it)) }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_conf_dpr),
                cfg.dpr.toString(),
                cfg.dpr.toFloat(),
                GlbConf.DPR_MIN.toFloat()..GlbConf.DPR_MAX.toFloat(),
                step = 1f,
            ) { put(cfg.copy(dpr = it.toInt())) }
            Text(
                stringResource(R.string.glb_conf_dpr_d),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_conf_fov),
                "${cfg.fov}°",
                cfg.fov.toFloat(),
                GlbConf.FOV_MIN.toFloat()..GlbConf.FOV_MAX.toFloat(),
                step = 1f,
            ) { put(cfg.copy(fov = it.toInt())) }
            Text(
                stringResource(R.string.glb_conf_fov_d),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_conf_dist),
                "${cfg.dist}%",
                cfg.dist.toFloat(),
                GlbConf.DIST_MIN.toFloat()..GlbConf.DIST_MAX.toFloat(),
                step = 1f,
            ) { put(cfg.copy(dist = it.toInt())) }
            Text(
                stringResource(R.string.glb_conf_dist_d),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }

        Spacer(Modifier.height(10.dp))

        // Drawer geometry and host interaction
        SectionTitle(stringResource(R.string.glb_conf_sec_drawer), null, icon = seSecIconOn(Cfg.seNewPrefix, R.string.glb_conf_sec_drawer))
        SeCard {
            GlassSlider(
                stringResource(R.string.glb_conf_drawer_w),
                "${cfg.drawerW}dp",
                cfg.drawerW.toFloat(),
                GlbConf.DRAWER_W_MIN.toFloat()..GlbConf.DRAWER_W_MAX.toFloat(),
                step = 4f,
            ) { put(cfg.copy(drawerW = it.toInt())) }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_conf_drawer_h),
                "${cfg.drawerH}%",
                cfg.drawerH.toFloat(),
                GlbConf.DRAWER_H_MIN.toFloat()..GlbConf.DRAWER_H_MAX.toFloat(),
                step = 2f,
            ) { put(cfg.copy(drawerH = it.toInt())) }
            Text(
                stringResource(R.string.glb_conf_drawer_d),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_conf_poll),
                "${cfg.pollMs}ms",
                cfg.pollMs.toFloat(),
                GlbConf.POLL_MIN.toFloat()..GlbConf.POLL_MAX.toFloat(),
                step = 50f,
            ) { put(cfg.copy(pollMs = it.toInt())) }
            Text(
                stringResource(R.string.glb_conf_poll_d),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_conf_exit_confirm),
                stringResource(R.string.glb_conf_exit_confirm_d),
                cfg.exitConfirm,
            ) { put(cfg.copy(exitConfirm = it)) }
        }

        Spacer(Modifier.height(10.dp))

        // Defaults the drawer starts from on every open
        SectionTitle(
            stringResource(R.string.glb_conf_sec_tools),
            stringResource(R.string.glb_conf_sec_tools_d),
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.glb_conf_sec_tools),
        )
        SeCard {
            CapSwitch(
                stringResource(R.string.glb_grid),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.grid,
            ) { put(cfg.copy(grid = it)) }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_axes),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.axes,
            ) { put(cfg.copy(axes = it)) }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_plane),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.plane,
            ) { put(cfg.copy(plane = it)) }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_wire),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.wire,
            ) { put(cfg.copy(wire = it)) }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_dim),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.flat,
            ) { put(cfg.copy(flat = it)) }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_clip),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.clip,
            ) { put(cfg.copy(clip = it)) }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_clip_pos),
                "${cfg.clipPos}%",
                cfg.clipPos.toFloat(),
                0f..100f,
                step = 1f,
            ) { put(cfg.copy(clipPos = it.toInt())) }
            Spacer(Modifier.height(8.dp))
            GlassSlider(
                stringResource(R.string.glb_explode),
                "${cfg.explode}%",
                cfg.explode.toFloat(),
                0f..100f,
                step = 1f,
            ) { put(cfg.copy(explode = it.toInt())) }
        }

        Spacer(Modifier.height(10.dp))

        // Playback defaults, the page reads these as the initial animation state
        SeCard {
            CapSwitch(
                stringResource(R.string.glb_conf_auto_play),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.autoPlay,
            ) { put(cfg.copy(autoPlay = it)) }
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                stringResource(R.string.glb_conf_loop),
                stringResource(R.string.glb_conf_sec_tools_d),
                cfg.loop,
            ) { put(cfg.copy(loop = it)) }
        }

        Spacer(Modifier.height(10.dp))
        // Stage grid density stays here, the compass, zoom pad and perf switches moved into the
        // previewer drawer so they are switched on where the stage is visible
        SectionTitle(
            stringResource(R.string.glb_conf_sec_overlay),
            null,
            icon = seSecIconOn(Cfg.seNewPrefix, R.string.glb_conf_sec_overlay),
        )
        SeCard {
            GlassSlider(
                stringResource(R.string.glb_conf_grid_div),
                "${cfg.gridDiv}",
                cfg.gridDiv.toFloat(),
                GlbConf.GRID_MIN.toFloat()..GlbConf.GRID_MAX.toFloat(),
                step = GlbConf.GRID_STEP.toFloat(),
            ) { put(cfg.copy(gridDiv = it.toInt())) }
            Text(
                stringResource(R.string.glb_conf_grid_div_d),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            GhostButton(
                stringResource(R.string.glb_conf_reset),
                modifier = Modifier.height(40.dp),
            ) { put(GlbConf.Cfg()) }
            Spacer(Modifier.height(0.dp))
            if (savedFlag) {
                Spacer(Modifier.fillMaxWidth(0.06f))
                Text(
                    stringResource(R.string.glb_conf_saved),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.glb_conf_reset_d),
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}