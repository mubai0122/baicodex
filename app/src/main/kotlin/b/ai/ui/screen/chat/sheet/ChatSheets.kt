/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Skills
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.screen.settings.kit.PolicyChip
import b.ai.ui.screen.settings.model.setup.pick.profileCapsule
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap

@Composable
internal fun AttachSheet(
    onClose: () -> Unit,
    onPickImage: () -> Unit,
    onPickFile: (kind: String, mime: String) -> Unit,
    onSkill: () -> Unit,
) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.ch_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.ch_sub), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        AttachRow(
            stringResource(R.string.ch_img),
            stringResource(R.string.ch_img_d),
            "image/*",
            onPickImage,
            onPickFile,
        )
        AttachRow(
            stringResource(R.string.ch_file),
            stringResource(R.string.ch_file_d),
            "*/*",
            null,
            onPickFile,
        )
        AttachRow(
            stringResource(R.string.ch_audio),
            stringResource(R.string.ch_audio_d),
            "audio/*",
            null,
            onPickFile,
        )
        AttachRow(
            stringResource(R.string.ch_video),
            stringResource(R.string.ch_video_d),
            "video/*",
            null,
            onPickFile,
        )
        AttachRow(
            stringResource(R.string.ch_music),
            stringResource(R.string.ch_music_d),
            "audio/*",
            null,
            onPickFile,
        )
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = AccentBlueSoft)
                .tap { onSkill() }
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ch_skill), fontSize = 13.sp, color = AccentBlue)
                Text(stringResource(R.string.ch_skill_d), fontSize = 10.sp, color = TextSecondary)
            }
            Text("›", fontSize = 15.sp, color = AccentBlue)
        }
    }
}

@Composable
internal fun AttachRow(
    label: String,
    desc: String,
    mime: String,
    onImage: (() -> Unit)?,
    onFile: (kind: String, mime: String) -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .padding(bottom = 6.dp)
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
            .tap { if (onImage != null) onImage() else onFile(label, mime) }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(label, fontSize = 13.sp, color = TextPrimary)
            Text(desc, fontSize = 10.sp, color = TextSecondary)
        }
        Text("›", fontSize = 15.sp, color = TextSecondary)
    }
}

@Composable
internal fun SkillSheet(onClose: () -> Unit, onInsert: (String) -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.ch_skill),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.ch_skill_sub), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 380.dp)
                .verticalScroll(glassScrollState()),
        ) {
            val ctx = LocalContext.current
            val pfx = ctx.getString(R.string.ip_skill_pre)
            Skills.list.forEach { s ->
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                        .tap {
                            onInsert(
                                pfx +
                                    s.name +
                                    "\n" +
                                    s.body.take(1200) +
                                    App.self.getString(R.string.b4_task_suffix),
                            )
                        }
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            Skills.displayName(ctx, s) +
                                if (s.on) stringResource(R.string.ch_on) else "",
                            fontSize = 13.sp,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            Skills.displayDesc(ctx, s).ifBlank { s.body.take(40) },
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                    Text("＋", fontSize = 15.sp, color = AccentBlue)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.ch_skill_tip), fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
internal fun ChatCfgSheet(onClose: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.ch_cfg),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(stringResource(R.string.ch_cfg_sub), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.ch_model), fontSize = 11.sp, color = TextSecondary)
        Spacer(Modifier.height(4.dp))
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 220.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Profiles.list.forEach { p ->
                val sel = p.id == Cfg.profileId
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .liquidBg(
                            RoundedCornerShape(10.dp),
                            tint = if (sel) AccentBlueSoft else SurfaceMuted,
                        )
                        .tap {
                            Profiles.capture()
                            Profiles.select(p.id)

                            b.ai.agent.run.Agent.bindProfile(p.id)
                        }
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            // Row title names the config, an empty model falls back to the hint
                            profileCapsule(p, stringResource(R.string.ch_no_model)),
                            fontSize = 12.sp,
                            color = if (sel) AccentBlue else TextPrimary,
                            maxLines = 1,
                        )
                        Text(
                            p.model.ifBlank { stringResource(R.string.ch_no_model) },
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    }
                    if (sel) Text("✓", fontSize = 12.sp, color = AccentBlue)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ch_think), fontSize = 13.sp, color = TextPrimary)
                val forced = !Cfg.think && b.ai.net.api.llm.think.ThinkWire.forced(Cfg.baseUrl, Cfg.model)
                Text(
                    when {
                        Cfg.think -> stringResource(R.string.ch_effort, Cfg.thinkEffort)
                        forced -> stringResource(R.string.think_forced)
                        else -> stringResource(R.string.ch_think_off)
                    },
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = Cfg.think,
                onCheckedChange = { Cfg.think = it },
                colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue),
            )
        }

        val thinkTable =
            b.ai.core.model.chat.opt.Effort.table(
                Cfg.providerId,
                Cfg.model,
                Cfg.profThinkLevels,
                Cfg.profThinkLevelsJson,
            )
// Persistent mode replaces the whole tier row, because it sends no effort at all
        if (Cfg.thinkPersistent) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                PolicyChip(stringResource(R.string.think_persistent), true) {
                    Cfg.thinkPersistent = false
                }
            }
        } else if (thinkTable.showable) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                thinkTable.labels.forEachIndexed { i, v ->
                    PolicyChip(v, Cfg.thinkEffort.equals(v, true)) {
                        Cfg.thinkEffort = v
                        Cfg.thinkLevel = i + 1
                    }
                }
                // Only the families that publish persistent mode get the extra chip
                if (b.ai.core.model.chat.opt.Thinking.persistent(Cfg.model)) {
                    PolicyChip(stringResource(R.string.think_persistent), false) {
                        Cfg.thinkPersistent = true
                        Cfg.think = true
                    }
                }
            }
        } else {
            Text(stringResource(R.string.think_no_level), fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ch_max), fontSize = 13.sp, color = TextPrimary)
                Text(
                    if (Cfg.maxMode) stringResource(R.string.ch_max_d)
                    else stringResource(R.string.ch_max_off),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = Cfg.maxMode,
                onCheckedChange = { Cfg.maxMode = it },
                colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue),
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(stringResource(R.string.ch_tip), fontSize = 10.sp, color = TextSecondary)
    }
}