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

package b.ai.ui.screen.settings.agent

import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.model.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.ui.*
import b.ai.agent.memory.MemOrganizer
import b.ai.agent.memory.Memory
import b.ai.native.security.BxKernel
import b.ai.ui.dialog.guardStateText
import b.ai.ui.glass.glassScrollState
import b.ai.ui.dialog.GuardBusyDialog
import b.ai.ui.dialog.GuardOffDialog
import b.ai.ui.dialog.GuardProgressDialog
import b.ai.ui.dialog.GuardWarnDialog
import b.ai.ui.dialog.MaskWarnDialog
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.dialog.SimpleDialog
import b.ai.ui.screen.user.Rate
import b.ai.ui.widget.AvatarView
import b.ai.ui.dialog.FlowSheet
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.PackDialog
import b.ai.ui.dialog.PermAsk
import b.ai.ui.dialog.PermAskDialog
import b.ai.ui.glass.GlassPerf
import b.ai.ui.glass.ProvideCardBackdrop
import b.ai.ui.glass.backdropPageInset
import b.ai.ui.glass.drawPageBg
import b.ai.ui.glass.glassLazyListState
import b.ai.ui.glass.glassPageLayer
import b.ai.ui.glass.liquidBg
import b.ai.ui.glass.pageBg
import b.ai.ui.screen.stat.StatUi
import b.ai.ui.screen.stat.statTab
import b.ai.ui.widget.AvatarPick
import b.ai.core.data.db.Repo
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.ChoiceRow
import b.ai.ui.widget.Field
import b.ai.ui.widget.FloatTab
import b.ai.ui.widget.FloatTabBar
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcChevron
import b.ai.ui.widget.IcTrash
import b.ai.ui.widget.LocalPicker
import b.ai.ui.widget.MdText
import b.ai.ui.widget.PickItem
import b.ai.ui.widget.PickSheet
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.SelectField
import b.ai.ui.widget.WsPurge
import b.ai.ui.widget.WsPurgeDialog
import b.ai.ui.widget.tap
import b.ai.core.cfg.app.Bai
import b.ai.core.net.WebWipe
import b.ai.core.task.hook.Noti
import b.ai.device.sys.a11y.AutoA11y
import b.ai.device.pet.PetSvc
import b.ai.net.api.llm.text
import b.ai.net.api.llm.ThinkRules
import b.ai.net.mi.MiConf
import b.ai.native.security.MiCrypto

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import android.os.Handler
import android.os.Build
import android.os.Looper
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.List
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import b.ai.ui.widget.SeSwitch
import androidx.compose.ui.res.painterResource
import b.ai.ui.widget.SeSwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.agent.run.Agent
import b.ai.agent.tool.Tools
import android.app.Activity
import b.ai.core.media.img.Avatar
import b.ai.core.model.voice.Audio
import b.ai.core.model.voice.AsrPresets
import b.ai.core.data.io.Backup
import b.ai.native.security.Guard
import b.ai.core.cfg.app.Cfg
import b.ai.device.sys.island.Island
import b.ai.device.sys.island.Vendor
import b.ai.core.cfg.app.Lang
import b.ai.net.mcp.Mcp
import b.ai.native.security.Mask
import b.ai.net.mcp.McpServer
import b.ai.core.cfg.env.Env
import b.ai.core.cfg.env.PromptVars
import b.ai.core.model.voice.Speak
import b.ai.core.perm.Perms
import b.ai.agent.persona.Persona
import b.ai.agent.persona.Personas
import b.ai.core.data.profile.Profiles
import b.ai.net.api.a2a.A2aNodes
import b.ai.agent.flow.Flows
import b.ai.net.api.a2a.A2aSrv
import b.ai.core.task.alarm.Schedules
import b.ai.core.task.hook.Triggers
import b.ai.net.search.Search
import b.ai.core.plugin.skill.Skill
import b.ai.core.plugin.skill.Skills
import b.ai.core.cfg.secret.Secret
import b.ai.core.plugin.skill.SkillPacks
import b.ai.core.plugin.skill.SkillPack
import b.ai.core.media.wall.Wallpaper
import b.ai.core.model.chat.WorkMode
import b.ai.device.shell.root.Shiz
import b.ai.device.sys.alarm.Alarms
import b.ai.device.app.FChat
import b.ai.device.shell.local.Linux
import b.ai.device.pet.Pet
import b.ai.device.sys.host.PetGrant
import b.ai.device.sys.host.SecureWin
import b.ai.device.sys.probe.Router
import b.ai.device.shell.local.Toolchain
import b.ai.device.fs.Workspace
import b.ai.net.api.update.Update
import b.ai.net.doc.MaskRules
import b.ai.MainActivity
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.ui.res.stringResource
import b.ai.R
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import b.ai.ui.theme.FontStore
import b.ai.ui.theme.LocalAiFont
import b.ai.ui.theme.LocalUserFont
import kotlin.math.roundToInt
import androidx.compose.ui.graphics.Color
import b.ai.ui.theme.OnAccent
import b.ai.App

internal fun LazyListScope.extAutoSec(
    onNewTask: () -> Unit,
    onNewFlow: () -> Unit,
    onNewTrigger: () -> Unit
) {
    item {
        SectionTitle(stringResource(R.string.tx_85067db3), stringResource(R.string.tx_3ab3186c))
        SeCard {
            val tasks0 = Schedules.list
            val flows0 = Flows.list
            val rules0 = Triggers.list
            Text(
                App.self.getString(R.string.b5_sched) + tasks0.count { it.on } + "/" + tasks0.size +
                    App.self.getString(R.string.b5_flow) + flows0.count { it.on } + "/" + flows0.size +
                    App.self.getString(R.string.b5_trigger) + rules0.count { it.on } + "/" + rules0.size,
                fontSize = 13.sp,
                color = TextPrimary
            )
            Spacer(Modifier.height(10.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GhostButton(stringResource(R.string.tx_e5c4f1fc), modifier = Modifier.weight(1f).height(38.dp)) {
                    tasks0.filter { it.on }.forEach { Schedules.toggle(it.id, false) }
                    flows0.filter { it.on }.forEach { Flows.toggle(it.id, false) }
                    rules0.filter { it.on }.forEach { Triggers.toggle(it.id, false) }
                }
                GhostButton(stringResource(R.string.tx_f4590f7d), modifier = Modifier.weight(1f).height(38.dp)) {
                    tasks0.filterNot { it.on }.forEach { Schedules.toggle(it.id, true) }
                    flows0.filterNot { it.on }.forEach { Flows.toggle(it.id, true) }
                    rules0.filterNot { it.on }.forEach { Triggers.toggle(it.id, true) }
                }
            }
            Spacer(Modifier.height(6.dp))
            Text(
                stringResource(R.string.tx_950a94dd),
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
    item {
        SectionTitle(stringResource(R.string.se_044), stringResource(R.string.se2_task_sub))
        SeCard {
            val ctx = LocalContext.current
            val tasks = Schedules.list
            val on = tasks.count { it.on }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(end = 8.dp)) {
                    Icon(
                        Icons.Filled.DateRange,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (tasks.isEmpty()) stringResource(R.string.se2_task_none) else stringResource(R.string.se2_task_n, tasks.size, on),
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        if (tasks.isEmpty()) stringResource(R.string.se2_task_hint)
                        else tasks.filter { it.on }.take(2)
                            .joinToString("；") { "${if (it.daily) "每天 " else ""}${Alarms.fmt(it.at)} ${it.prompt.replace("\n", " ").take(16)}" }
                            .ifBlank { ctx.getString(R.string.se2_task_off) },
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
                GhostButton(stringResource(R.string.se2_manage)) { onNewTask() }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_228526dc), stringResource(R.string.tx_7bb29de8))
        SeCard {
            val flows = Flows.list
            val enabled = flows.count { it.on }
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(end = 8.dp)) {
                    Icon(
                        Icons.Filled.List,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        App.self.getString(R.string.b9_flow_stat, flows.size, enabled),
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        if (flows.isEmpty()) stringResource(R.string.tx_df74b581)
                        else flows.take(2).joinToString("；") { f ->
                            f.name + "（" + f.steps.size + App.self.getString(R.string.fl_step_suffix) +
                                (if (f.at > 0L) " · " + Alarms.fmt(f.at) else "") + "）"
                        },
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
                GhostButton(stringResource(R.string.tx_86454fc7)) { onNewFlow() }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.ntg_title), stringResource(R.string.ntg_sub))
        SeCard {
            val rules = Triggers.list
            val on = rules.count { it.on }
            val any = stringResource(R.string.ntg_any)
            val all = stringResource(R.string.ntg_allkw)
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(end = 8.dp)) {
                    Icon(
                        Icons.Filled.Email,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        if (rules.isEmpty()) stringResource(R.string.ntg_none)
                        else stringResource(R.string.ntg_count, rules.size, on),
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        if (rules.isEmpty()) stringResource(R.string.ntg_hint)
                        else rules.filter { it.on }.take(2)
                            .joinToString("；") { t -> t.app.ifBlank { any } + " · " + t.keyword.ifBlank { all } }
                            .ifBlank { stringResource(R.string.ntg_offall) },
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 2
                    )
                }
                GhostButton(stringResource(R.string.ntg_manage)) { onNewTrigger() }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_0e2af5f5), stringResource(R.string.tx_5b921cf1))
        SeCard {
            val c = LocalContext.current
            val exact = Alarms.canExact(c)
            val noti = Build.VERSION.SDK_INT < 33 ||
                Perms.granted(c, android.Manifest.permission.POST_NOTIFICATIONS)
            val alive = Perms.batteryFree(c)
            SelfCheckRow(
                stringResource(R.string.tx_15ec4b98),
                if (exact) stringResource(R.string.tx_2627160e) else stringResource(R.string.tx_06972491),
                exact
            ) { Alarms.openExactAlarmSettings(c) }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.tx_5660bcd2),
                if (noti) stringResource(R.string.tx_a6a648c1) else stringResource(R.string.tx_8508566e),
                noti
            ) { Perms.openNotiSettings(c) }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.tx_2911c1e5),
                if (alive) stringResource(R.string.tx_cc49b1fd) else stringResource(R.string.tx_b90dde67),
                alive
            ) { Perms.openSpecial(c, Perms.SP_BATTERY) }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_9f2e930a), stringResource(R.string.tx_02895542))
        SeCard {
            val soon = (Schedules.active.map { it.at to it.prompt.replace("\n", " ").take(18) } +
                Flows.list.filter { it.on && it.at > 0L }.map { it.at to (App.self.getString(R.string.b5_flow_dot) + it.name) })
                .sortedBy { it.first }
                .take(3)
            if (soon.isEmpty()) {
                Text(stringResource(R.string.tx_70607644), fontSize = 12.sp, color = TextSecondary)
            } else {
                soon.forEachIndexed { i, (at, name) ->
                    if (i > 0) Spacer(Modifier.height(6.dp))
                    Text(Alarms.fmt(at) + "  ·  " + name, fontSize = 12.sp, color = TextPrimary)
                }
            }
        }
    }
    autoHistorySec()
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_709d84ce), stringResource(R.string.tx_a71af5ad))
        SeCard {
            val c = LocalContext.current
            val notiOk = Build.VERSION.SDK_INT < 33 ||
                Perms.granted(c, android.Manifest.permission.POST_NOTIFICATIONS)
            val aliveOk = Perms.batteryFree(c)
            SelfCheckRow(
                stringResource(R.string.tx_846cdaf0),
                if (notiOk) stringResource(R.string.tx_c4da04aa) else stringResource(R.string.tx_b324c1b6),
                notiOk
            ) { Perms.openNotiSettings(c) }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.tx_2911c1e5),
                if (aliveOk) stringResource(R.string.tx_3a605fa6) else stringResource(R.string.tx_2474be5f),
                aliveOk
            ) { Perms.openSpecial(c, Perms.SP_BATTERY) }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.tx_3aaccc6e, Vendor.rom.label), fontSize = 10.sp, color = TextSecondary)
            val blocked = Island.blockedReason()
            if (blocked != null) {
                Spacer(Modifier.height(8.dp))
                Text(
                    blocked,
                    fontSize = 11.sp,
                    color = DangerRed,
                    modifier = Modifier
                        .liquidBg(RoundedCornerShape(8.dp), tint = DangerRedSoft)
                        .tap { Perms.openNotiSettings(c) }
                        .padding(horizontal = 10.dp, vertical = 7.dp)
                )
                Text(
                    stringResource(R.string.tx_af29b0db),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.tx_8280b5ae),
                stringResource(R.string.tx_12c3b1d7),
                Cfg.islandOn
            ) { Cfg.islandOn = it }
            Spacer(Modifier.height(10.dp))
            CapSwitch(
                stringResource(R.string.tx_b7a7dafe),
                stringResource(R.string.tx_edd7189b),
                Cfg.islandDone
            ) { Cfg.islandDone = it }
            FollowBlock(Cfg.islandDone) {
                Spacer(Modifier.height(8.dp))
                GlassSlider(
                    stringResource(R.string.tx_110dd655),
                    stringResource(R.string.tx_a6f0b1dc, Cfg.islandDoneSec),
                    Cfg.islandDoneSec.toFloat(),
                    0f..300f,
                    step = 10f
                ) { Cfg.islandDoneSec = it.toInt() }
                Text(stringResource(R.string.tx_8c7432b9), fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
} 

@Composable
internal fun SelfCheckRow(name: String, desc: String, ok: Boolean, onFix: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (ok) stringResource(R.string.tx_ecfa64c1) else stringResource(R.string.tx_4fcdbfe5),
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = if (ok) OkGreen else DangerRed,
            modifier = Modifier
                .background(if (ok) OkGreen.copy(alpha = 0.12f) else DangerRedSoft, RoundedCornerShape(6.dp))
                .padding(horizontal = 6.dp, vertical = 2.dp)
        )
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(name, fontSize = 13.sp, color = TextPrimary)
            Text(desc, fontSize = 11.sp, color = if (ok) TextSecondary else DangerRed)
        }
        if (!ok) {
            Text(
                stringResource(R.string.tx_5e213ddb),
                fontSize = 12.sp,
                color = AccentBlue,
                modifier = Modifier.tap { onFix() }.padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
} 

internal fun LazyListScope.extLinkSec(
    onOpenA2a: () -> Unit,
    onEditMcp: (McpServer) -> Unit
) {
    item {
        SectionTitle("A2A", stringResource(R.string.tx_6e63dd3c))
        SeCard {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.padding(end = 8.dp)) {
                    Icon(
                        Icons.Filled.Person,
                        contentDescription = null,
                        tint = AccentBlue,
                        modifier = Modifier.size(18.dp)
                    )
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        App.self.getString(R.string.b4_local_service) + if (A2aSrv.running) stringResource(R.string.tx_d9524747) + A2aSrv.baseUrl() else stringResource(R.string.tx_b15d9127),
                        fontSize = 13.sp,
                        color = TextPrimary
                    )
                    Text(
                        if (A2aNodes.list.isEmpty()) stringResource(R.string.tx_c51ed4da)
                        else stringResource(R.string.tx_ea9bc057) + A2aNodes.list.size + stringResource(R.string.tx_a3af3303) +
                            A2aNodes.list.take(2).joinToString("；") { it.name },
                        fontSize = 11.sp,
                        color = TextSecondary,
                        maxLines = 1
                    )
                }
                GhostButton(stringResource(R.string.tx_231fdea9)) { onOpenA2a() }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        McpSection(onEdit = onEditMcp)
    }
    } 

internal fun LazyListScope.extAgentSec(
    onEdit: (Skill) -> Unit,
    onEditPersona: (Persona) -> Unit,
    onEditPack: (SkillPack) -> Unit
) {
    item {
        SectionTitle(stringResource(R.string.se_047), stringResource(R.string.se2_persona_sub))
        SeCard {
            ChoiceRow(stringResource(R.string.se2_persona_none), stringResource(R.string.se2_persona_none_sub), Cfg.personaId.isBlank()) { Agent.setPersona("") }
            Personas.list.forEach { p ->
                PersonaRow(
                    p = p,
                    selected = Cfg.personaId == p.id,
                    onSelect = { Agent.setPersona(p.id) },
                    onEdit = { onEditPersona(p) }
                )
            }
            Spacer(Modifier.height(10.dp))
            GhostButton(stringResource(R.string.se2_persona_add), modifier = Modifier.height(38.dp)) {
                onEditPersona(Persona(id = "", name = ""))
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_048), stringResource(R.string.se2_prompt_sub))
        SeCard {
            Field(
                label = stringResource(R.string.se2_prompt_label),
                value = Cfg.systemPrompt,
                onValueChange = { Cfg.systemPrompt = it },
                placeholder = stringResource(R.string.se_226),
                secret = false,
                singleLine = false,
                minLines = 3
            )
            Spacer(Modifier.height(6.dp))
            Text(
                if (Cfg.systemPrompt.isBlank()) stringResource(R.string.se_227)
                else stringResource(R.string.se2_prompt_len, Cfg.systemPrompt.length),
                fontSize = 10.sp,
                color = if (Cfg.systemPrompt.isBlank()) TextSecondary else OkGreen
            )
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.tx_f05a0996), fontSize = 10.sp, color = TextSecondary)
            Row(
                Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                PromptVars.ALL.forEach { v ->
                    Text(
                        v.token,
                        fontSize = 10.sp,
                        color = AccentBlue,
                        modifier = Modifier
                            .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                            .tap {
                                val cur = Cfg.systemPrompt
                                Cfg.systemPrompt = when {
                                    cur.isBlank() -> v.token
                                    cur.last().isWhitespace() -> cur + v.token
                                    else -> cur + " " + v.token
                                }
                            }
                            .padding(horizontal = 8.dp, vertical = 5.dp)
                    )
                }
            }
            Text(
                stringResource(R.string.tx_2ae34d78),
                fontSize = 10.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            SelectField(
                stringResource(R.string.tx_28d68b24),
                if (Cfg.promptOrder == 1) stringResource(R.string.tx_1cf2d4cf) else stringResource(R.string.tx_06d23d3f),
                listOf(0, 1),
                optionLabel = { if (it == 1) stringResource(R.string.tx_1cf2d4cf) else stringResource(R.string.tx_06d23d3f) },
                isSelected = { Cfg.promptOrder == it },
                onSelect = { Cfg.promptOrder = it }
            )
            Text(
                App.self.getString(R.string.b4_persona_note_a) +
                    App.self.getString(R.string.b4_persona_note_b),
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_049), stringResource(R.string.se_229))
        SeCard {
            val list = Skills.list
            if (list.isEmpty()) {
                Text(stringResource(R.string.se_230), fontSize = 13.sp, color = TextPrimary)
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.se_231) +
                        stringResource(R.string.se_232),
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            } else {
                list.forEach { s ->
                    SkillRow(s, onEdit = { onEdit(s) })
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                GhostButton(stringResource(R.string.se_233), modifier = Modifier.height(38.dp)) {
                    onEdit(Skill("", "", "", "", true))
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.se2_skill_enabled, Skills.enabled.size, list.size),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.skp_t), stringResource(R.string.skp_d))
        SkillPackBox(onEdit = onEditPack)
    }
    } 

@Composable
internal fun PermAllCard() {
    val cur = Cfg.policyAll
    Text(
        stringResource(R.string.perm_all_t),
        fontSize = 15.sp,
        fontWeight = FontWeight.Medium,
        color = TextPrimary
    )
    Spacer(Modifier.height(4.dp))
    Text(stringResource(R.string.perm_all_d), fontSize = 11.5.sp, color = TextSecondary)
    Spacer(Modifier.height(12.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        listOf(
            "allow" to R.string.perm_all_allow,
            "ask" to R.string.perm_all_ask,
            "deny" to R.string.perm_all_deny
        ).forEach { (key, res) ->
            val on = cur == key
            Box(
                Modifier
                    .background(
                        if (on) AccentBlue else SurfaceWhite,
                        RoundedCornerShape(50)
                    )
                    .border(1.dp, if (on) AccentBlue else BorderGray, RoundedCornerShape(50))
                    .tap { Cfg.policyAll = key }
                    .padding(horizontal = 20.dp, vertical = 9.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(res),
                    fontSize = 13.sp,
                    fontWeight = if (on) FontWeight.Medium else FontWeight.Normal,
                    color = if (on) OnAccent else TextPrimary
                )
            }
        }
    }
} 

internal fun LazyListScope.extToolSec() {
    item {
        SectionTitle(stringResource(R.string.se_tool_to), stringResource(R.string.se_tool_to_note))
        SeCard {
            SelectField(
                stringResource(R.string.se_tool_to),
                if (Cfg.toolTimeoutSec <= 0) stringResource(R.string.se_tool_to_off)
                else stringResource(R.string.se_tool_to_sec, Cfg.toolTimeoutSec),
                listOf(0, 60, 120, 180, 300, 600),
                optionLabel = {
                    if (it <= 0) stringResource(R.string.se_tool_to_off)
                    else stringResource(R.string.se_tool_to_sec, it)
                },
                isSelected = { Cfg.toolTimeoutSec == it },
                onSelect = { Cfg.toolTimeoutSec = it }
            )
            FollowBlock(Cfg.toolTimeoutSec > 0) {
                val haptic = switchHaptic()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 44.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            stringResource(R.string.se_tool_follow_ai),
                            fontSize = 13.5.sp,
                            color = TextPrimary
                        )
                        Text(
                            stringResource(R.string.se_tool_follow_ai_sub),
                            fontSize = 10.5.sp,
                            color = TextSecondary
                        )
                    }
                    SeSwitch(
                        checked = Cfg.toolTimeoutFollowAi,
                        onCheckedChange = { haptic(); Cfg.toolTimeoutFollowAi = it }
                    )
                }
            }
        }
    }
    item {
        SectionTitle(stringResource(R.string.se_tool_stamp), stringResource(R.string.se_tool_stamp_note))
        SeCard {
            CapSwitch(
                stringResource(R.string.se_tool_stamp_time),
                stringResource(R.string.se_tool_stamp_time_sub),
                Cfg.toolStampTime
            ) { Cfg.toolStampTime = it }
            Spacer(Modifier.height(6.dp))
            CapSwitch(
                stringResource(R.string.se_tool_stamp_batt),
                stringResource(R.string.se_tool_stamp_batt_sub),
                Cfg.toolStampBattery
            ) { Cfg.toolStampBattery = it }
        }
    }
    toolPrefSec()
    item {
        SectionTitle(stringResource(R.string.se_050), stringResource(R.string.se_235))
        SeCard { PermAllCard() }
    }
    item {
        Spacer(Modifier.height(14.dp))
        val tools = Tools.all.filterNot { it.startsWith(Tools.MCP) }
        var more by remember { mutableStateOf(false) }
        val g = Cfg.policyAll
        SeCard {
            (if (more) tools else tools.take(TOOL_PAGE)).forEach { tool ->
                val own = Cfg.policy(tool)
                val pol = Cfg.policyEff(tool)
                val risk = if (Tools.isHighRisk(tool)) stringResource(R.string.se2_risk_high, tool)
                else stringResource(R.string.se2_risk_normal, tool)
                SelectField(
                    Tools.label(tool),
                    when (pol) {
                        "allow" -> stringResource(R.string.se_239)
                        "deny" -> stringResource(R.string.se_240)
                        else -> stringResource(R.string.se_238)
                    },
                    listOf("ask", "allow", "deny"),
                    desc = if (g != "ask") risk + "\n" + stringResource(
                        R.string.perm_all_over,
                        stringResource(
                            when (pol) {
                                "allow" -> R.string.perm_all_allow
                                "deny" -> R.string.perm_all_deny
                                else -> R.string.perm_all_ask
                            }
                        )
                    ) else risk,
                    optionLabel = {
                        when (it) {
                            "allow" -> stringResource(R.string.se_239)
                            "deny" -> stringResource(R.string.se_240)
                            else -> stringResource(R.string.se_238)
                        }
                    },
                    isSelected = { own == it },
                    onSelect = { Cfg.setPolicy(tool, it) }
                )
            }
            if (!more && tools.size > TOOL_PAGE) {
                Spacer(Modifier.height(6.dp))
                GhostButton(stringResource(R.string.se_tools_more, tools.size - TOOL_PAGE)) {
                    more = true
                }
            }
        }
    }
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_c0a99954), stringResource(R.string.tx_bb3f978b))
        val ctx = LocalContext.current
        var wipeMsg by remember { mutableStateOf("") }
        var asking by remember { mutableStateOf(false) }
        HostInOverlay(asking) {
            if (asking) {
                ScrimCard(onDismiss = { asking = false }) {
                    Text(stringResource(R.string.tx_9ca1cb1f), fontSize = 16.sp, color = TextPrimary)
                    Spacer(Modifier.height(6.dp))
                    Text(
                        App.self.getString(R.string.b4_wipe_webview_a) +
                            App.self.getString(R.string.b4_wipe_webview_b),
                        fontSize = 12.sp,
                        color = TextSecondary
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        Text(
                            stringResource(R.string.tx_625fb26b),
                            fontSize = 13.sp,
                            color = TextSecondary,
                            modifier = Modifier.tap { asking = false }.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                        Text(
                            stringResource(R.string.tx_0a60a66c),
                            fontSize = 13.sp,
                            color = AccentBlue,
                            modifier = Modifier
                                .tap {
                                    asking = false
                                    wipeMsg = WebWipe.clearAll(ctx)
                                }
                                .padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
        SeCard {
            Text(
                App.self.getString(R.string.b4_wipe_webview_c) +
                    App.self.getString(R.string.b4_wipe_webview_d),
                fontSize = 11.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(8.dp))
            GhostButton(stringResource(R.string.tx_2898cdb7)) { asking = true }
            if (wipeMsg.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(wipeMsg, fontSize = 11.sp, color = TextPrimary)
            }
        }
    }
} 

internal fun LazyListScope.extWsSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_59fee9a5), stringResource(R.string.tx_0450050c))
        SeCard {
            val c = LocalContext.current
            val allOk = Perms.allFiles()
            SelfCheckRow(
                stringResource(R.string.tx_3ceeb66d),
                if (allOk) stringResource(R.string.tx_f3b58907) else stringResource(R.string.tx_119c6296),
                allOk
            ) { Perms.openAllFiles(c) }
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.tx_90d5ce80),
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
    }
    item {
        WorkspaceSection(onBrowse = { WorkspacePick.open = true })
    }
} 

internal fun LazyListScope.extLinuxSec() {
    item {
        LinuxTermPage()
    }
} 

internal fun LazyListScope.extDshSec(onOpen: () -> Unit) {
    item {
        DshPluginsPage()
    }
    item {
        Spacer(Modifier.height(18.dp))
        SectionTitle(stringResource(R.string.dh_engine_title), stringResource(R.string.dh_engine_sub))
        SeCard {
            Text(
                stringResource(R.string.dh_engine_desc),
                fontSize = 11.sp,
                color = TextSecondary
            )
            Spacer(Modifier.height(10.dp))
            PrimaryButton(stringResource(R.string.dh_engine_open), modifier = Modifier.fillMaxWidth()) { onOpen() }
        }
    }
    item {
        Spacer(Modifier.height(10.dp))
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.dh_engine_toggle), fontSize = 14.sp, color = TextPrimary)
                    Text(
                        if (Cfg.dshEngine) stringResource(R.string.dh_engine_on) else stringResource(R.string.dh_engine_off),
                        fontSize = 11.sp,
                        color = TextSecondary
                    )
                }
                SeSwitch(
                    checked = Cfg.dshEngine,
                    onCheckedChange = { Cfg.dshEngine = it },
                    colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue)
                )
            }
        }
    }
} 

internal val EX_BOX_PLAN = listOf(
    R.string.tx_a39e54aa,
    R.string.tx_ccd94af0,
    R.string.tx_423b0645
)

internal fun LazyListScope.extPlanSec(titleRes: Int, subRes: Int, points: List<Int>) {
    item {
        SectionTitle(stringResource(titleRes), stringResource(subRes))
        SeCard {
            points.forEachIndexed { i, res ->
                if (i > 0) Spacer(Modifier.height(6.dp))
                Text("· " + stringResource(res), fontSize = 12.sp, color = TextPrimary)
            }
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.se_hub_soon), fontSize = 10.sp, color = TextSecondary)
        }
    }
} 
@Composable
internal fun SkillPackBox(onEdit: (SkillPack) -> Unit) {
    val ctx = LocalContext.current
    var packs by remember { mutableStateOf(SkillPacks.packs) }
    var broken by remember { mutableStateOf(SkillPacks.broken()) }
    SeCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    stringResource(R.string.skp_count, packs.size, packs.sumOf { it.funcs.size }),
                    fontSize = 13.sp,
                    color = TextPrimary
                )
                Text(stringResource(R.string.skp_d), fontSize = 9.sp, color = TextSecondary, maxLines = 2)
            }
            GhostButton(stringResource(R.string.skp_rescan), modifier = Modifier.height(34.dp)) {
                runCatching { SkillPacks.reload(ctx) }
                packs = SkillPacks.packs
                broken = SkillPacks.broken()
            }
        }
        packs.forEach { p ->
            Spacer(Modifier.height(6.dp))
            Column(
                Modifier
                    .fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onEdit(p) }
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            ) {
                Text(
                    p.name.ifBlank { p.id } + "（" + p.id + "）",
                    fontSize = 12.sp,
                    color = TextPrimary,
                    maxLines = 1
                )
                Text(
                    p.funcs.joinToString("、") { it.name }.ifBlank { p.desc },
                    fontSize = 9.sp,
                    color = TextSecondary,
                    maxLines = 2
                )
            }
        }
        if (broken.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.skp_broken), fontSize = 10.sp, color = DangerRed)
            broken.forEach { f ->
                Text("· ${f.skill}/${f.name}：${f.bad}", fontSize = 9.sp, color = DangerRed)
            }
        }
    }
} 

internal val SITE_URL: String get() = b.ai.core.cfg.app.Bai.host