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

package b.ai.ui.screen.settings.kit

import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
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
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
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
import androidx.compose.ui.draw.alpha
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
import b.ai.ui.theme.inkPresetSwatches
import b.ai.ui.theme.parseInk
import androidx.compose.ui.graphics.Color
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
import b.ai.ui.theme.OnAccent

@Composable
internal fun PersonaRow(p: Persona, selected: Boolean, onSelect: () -> Unit, onEdit: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 5.dp)
            .liquidBg(RoundedCornerShape(12.dp), tint = if (selected) AccentBlueSoft else SurfaceMuted, gate = 0.dp)
            .tap { onSelect() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.padding(end = 8.dp)) { AvatarView(p.avatar, 28.dp) }
        Column(Modifier.weight(1f)) {
            Text(Personas.displayName(p).ifBlank { stringResource(R.string.se_265) }, fontSize = 13.sp, color = TextPrimary, maxLines = 1)
            Text(
                Personas.brief(p) + if (p.profileId.isNotBlank()) {
                    stringResource(
                        R.string.se2_bind_fmt,
                        Profiles.list.firstOrNull { it.id == p.profileId }?.label ?: stringResource(R.string.se_267)
                    )
                } else "",
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
        if (selected) {
            Text(stringResource(R.string.se_268), fontSize = 10.sp, color = AccentBlue)
            Spacer(Modifier.width(6.dp))
        }
        Text(
            stringResource(R.string.se_256),
            fontSize = 11.sp,
            color = TextSecondary,
            modifier = Modifier
                .liquidBg(RoundedCornerShape(8.dp), gate = 0.dp)
                .tap { onEdit() }
                .padding(horizontal = 9.dp, vertical = 5.dp)
        )
    }
}

@Composable
internal fun PersonaDialog(
    persona: Persona,
    onSave: (Persona) -> Unit,
    onDelete: () -> Unit,
    onClose: () -> Unit
) {
    var name by remember(persona.id) { mutableStateOf(persona.name) }
    var avatar by remember(persona.id) { mutableStateOf(persona.avatar) }
    var desc by remember(persona.id) { mutableStateOf(persona.desc) }
    var prompt by remember(persona.id) { mutableStateOf(persona.prompt) }
    var scenario by remember(persona.id) { mutableStateOf(persona.scenario) }
    var firstMsg by remember(persona.id) { mutableStateOf(persona.firstMsg) }
    var examples by remember(persona.id) { mutableStateOf(persona.examples) }
    var postHistory by remember(persona.id) { mutableStateOf(persona.postHistory) }
    var profileId by remember(persona.id) { mutableStateOf(persona.profileId) }
    ScrimCard {
        Text(
            if (persona.id.isBlank()) stringResource(R.string.se2_persona_add) else stringResource(R.string.se_269),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.se_270),
            fontSize = 10.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(6.dp))
        Column(Modifier.weight(1f, fill = false).heightIn(max = 400.dp).verticalScroll(glassScrollState())) {
            AvatarPick(
                stringResource(R.string.se_271),
                if (avatar.isBlank()) stringResource(R.string.se_272) else stringResource(R.string.se_273),
                avatar
            ) { avatar = it }
            Field(stringResource(R.string.se_274), name, { name = it }, placeholder = stringResource(R.string.se_275))
            Field(stringResource(R.string.se_276), desc, { desc = it }, placeholder = stringResource(R.string.se_277))
            Field(
                stringResource(R.string.se_278),
                prompt,
                { prompt = it },
                placeholder = stringResource(R.string.se_279),
                singleLine = false,
                minLines = 6
            )
            Field(
                stringResource(R.string.se_280),
                scenario,
                { scenario = it },
                placeholder = stringResource(R.string.se_281),
                singleLine = false,
                minLines = 2
            )
            Field(
                stringResource(R.string.se_282),
                firstMsg,
                { firstMsg = it },
                placeholder = stringResource(R.string.se_283),
                singleLine = false,
                minLines = 2
            )
            Field(
                stringResource(R.string.se_284),
                examples,
                { examples = it },
                placeholder = stringResource(R.string.se_285),
                singleLine = false,
                minLines = 4
            )
            Field(
                stringResource(R.string.se_286),
                postHistory,
                { postHistory = it },
                placeholder = stringResource(R.string.se_287),
                singleLine = false,
                minLines = 3
            )
            val boundName = Profiles.list.firstOrNull { it.id == profileId }?.label.orEmpty()
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.se_288) + if (profileId.isBlank()) stringResource(R.string.se_289) else boundName,
                    fontSize = 11.sp,
                    color = TextSecondary
                )
                Spacer(Modifier.width(8.dp))
                if (profileId.isNotBlank()) {
                    Text(
                        stringResource(R.string.se_290),
                        fontSize = 11.sp,
                        color = AccentBlue,
                        modifier = Modifier
                            .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                            .tap { profileId = "" }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            Profiles.list.forEach { pf ->
                ChoiceRow(
                    pf.label.ifBlank { pf.model },
                    pf.model,
                    profileId == pf.id
                ) { profileId = if (profileId == pf.id) "" else pf.id }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (persona.id.isNotBlank()) {
                Text(
                    stringResource(R.string.se_143),
                    fontSize = 12.sp,
                    color = DangerRed,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .weight(1f)
                        .background(DangerRedSoft, RoundedCornerShape(10.dp))
                        .tap { onDelete() }
                        .padding(vertical = 11.dp)
                )
            }
            Text(
                stringResource(R.string.se_142),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { onClose() }
                    .padding(vertical = 11.dp)
            )
            Text(
                stringResource(R.string.se_264),
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .weight(1f)
                    .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue, gate = 0.dp)
                    .tap {
                        onSave(
                            persona.copy(
                                name = name,
                                avatar = avatar,
                                desc = desc,
                                prompt = prompt,
                                scenario = scenario,
                                firstMsg = firstMsg,
                                examples = examples,
                                postHistory = postHistory,
                                profileId = profileId
                            )
                        )
                    }
                    .padding(vertical = 11.dp)
            )
        }
    }
}

@Composable
internal fun PolicyChip(
    label: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Text(
        label,
        fontSize = 11.sp,
        color = if (selected) AccentBlue else TextSecondary,
        maxLines = 1,
        softWrap = false,
        textAlign = TextAlign.Center,
        modifier = modifier
            .liquidBg(RoundedCornerShape(8.dp)
            , tint = if (selected) AccentBlueSoft else SurfaceMuted, gate = 0.dp)
            .tap { onClick() }
            .padding(horizontal = 6.dp, vertical = 6.dp)
    )
}

@Composable
internal fun switchHaptic(): () -> Unit {
    val haptic = LocalHapticFeedback.current
    return { if (Cfg.hapticSwitch) haptic.performHapticFeedback(HapticFeedbackType.Confirm) }
}

@Composable
internal fun CapSwitch(title: String, desc: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val haptic = switchHaptic()
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 14.sp, color = TextPrimary)
            Text(desc, fontSize = 11.sp, color = TextSecondary)
        }
        SeSwitch(
            checked = checked,
            onCheckedChange = { v ->
                haptic()
                onChange(v)
            },
            colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue)
        )
    }
}

@Composable
internal fun NotiLimitRow() {
    var text by remember { mutableStateOf(if (Cfg.notiLimit <= 0) "" else Cfg.notiLimit.toString()) }
    GlassSlider(
        stringResource(R.string.se_324),
        if (text.isEmpty()) stringResource(R.string.se_325) else text,
        Cfg.notiLimit.coerceIn(0, 100).toFloat(),
        0f..100f,
        step = 5f
    ) { v ->
        val n = ((v / 5).toInt() * 5).coerceIn(0, 100)
        Cfg.notiLimit = n
        text = if (n == 0) "" else n.toString()
    }
    Row(Modifier.fillMaxWidth()) {
        Spacer(Modifier.weight(1f))
        Box(
            Modifier
                .width(52.dp)
                .height(32.dp)
                .liquidBg(RoundedCornerShape(9.dp), gate = 0.dp)
                .border(1.dp, BorderGray, RoundedCornerShape(9.dp)),
            contentAlignment = Alignment.Center
        ) {
            BasicTextField(
                value = text,
                onValueChange = { s ->
                    val d = s.filter { it.isDigit() }.take(4)
                    text = d
                    Cfg.notiLimit = d.toIntOrNull() ?: 0
                },
                singleLine = true,
                textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary, textAlign = TextAlign.Center),
                cursorBrush = SolidColor(AccentBlue),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.Center) {
                        if (text.isEmpty()) {
                            Text(stringResource(R.string.se_325), fontSize = 11.sp, color = TextSecondary)
                        }
                        inner()
                    }
                }
            )
        }
    }
}

@Composable
internal fun BgImagePick() {
    val ctx = LocalContext.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        val p = Wallpaper.import(ctx, uri) ?: return@rememberLauncherForActivityResult
        Cfg.bgImg = p
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.bg_img_t), fontSize = 13.sp, color = TextPrimary)
            Text(stringResource(R.string.bg_img_d), fontSize = 10.sp, color = TextSecondary)
        }
        Text(
            stringResource(R.string.cm_pick_image),
            fontSize = 11.sp,
            color = AccentBlue,
            modifier = Modifier
                .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                .tap { pick.launch("image/*") }
                .padding(horizontal = 9.dp, vertical = 5.dp)
        )
        if (Cfg.bgImg.isNotBlank()) {
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(R.string.bg_clear),
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier
                    .liquidBg(RoundedCornerShape(8.dp), tint = SurfaceMuted, gate = 0.dp)
                    .tap { Cfg.bgImg = "" }
                    .padding(horizontal = 9.dp, vertical = 5.dp)
            )
        }
    }
    if (Cfg.bgImg.isNotBlank()) {
        Spacer(Modifier.height(8.dp))
        GlassSlider(
            stringResource(R.string.bg_blur_t),
            "${Cfg.bgBlur}%",
            Cfg.bgBlur.toFloat(),
            0f..100f,
            step = 1f
        ) { Cfg.bgBlur = it.toInt() }
        Text(stringResource(R.string.bg_blur_d), fontSize = 10.sp, color = TextSecondary)
    }
}

@Composable
internal fun PetEntryRow(onOpenPet: () -> Unit) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.pet_sec), fontSize = 14.sp, color = TextPrimary)
            Text(
                if (!Cfg.petOn) stringResource(R.string.pet_route_none)
                else if (Cfg.petGlobal) stringResource(R.string.pet_global)
                else stringResource(R.string.pet_in_app),
                fontSize = 11.sp,
                color = TextSecondary
            )
        }
        Box(
            Modifier
                .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                .tap { onOpenPet() }
                .padding(7.dp)
        ) {
            Icon(
                painterResource(R.drawable.ic_pet_cfg),
                contentDescription = stringResource(R.string.pet_pg_t),
                tint = AccentBlue,
                modifier = Modifier.size(15.dp)
            )
        }
        Spacer(Modifier.width(8.dp))
        SeSwitch(
            checked = Cfg.petOn,
            colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
            onCheckedChange = { on ->
                Cfg.petOn = on
                if (on) {
                    if (Cfg.petGlobal && b.ai.device.pet.Pet.canShow(ctx)) b.ai.device.pet.PetSvc.start(ctx)
                } else {
                    b.ai.device.pet.PetSvc.stop(ctx)
                    b.ai.device.pet.Pet.hide()
                }
            }
        )
    }
}

@Composable
internal fun FollowBlock(visible: Boolean, content: @Composable () -> Unit) {
    Column(
        Modifier
            .fillMaxWidth()
            .clipToBounds()
            .animateContentSize(animationSpec = tween(240, easing = FastOutSlowInEasing))
    ) {
        AnimatedVisibility(
            visible = visible,
            enter = fadeIn(animationSpec = tween(170, delayMillis = 60, easing = FastOutSlowInEasing)),
            exit = fadeOut(animationSpec = tween(100, easing = LinearOutSlowInEasing))
        ) {
            Column(Modifier.fillMaxWidth()) { content() }
        }
    }
}

@Composable
internal fun GlassSlider(
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    step: Float,
    compact: Boolean = false,
    enabled: Boolean = true,
    onChange: (Float) -> Unit
) {
    val dim = if (enabled) Modifier else Modifier.alpha(0.45f)
    Row(verticalAlignment = Alignment.CenterVertically, modifier = dim) {
        Text(label, fontSize = if (compact) 11.sp else 14.sp, color = TextPrimary)
        Spacer(Modifier.weight(1f))
        Text(valueText, fontSize = if (compact) 10.sp else 11.sp, color = TextSecondary)
    }
    val span = (range.endInclusive - range.start).takeIf { it > 0f } ?: 1f
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)
    val trackColor = TextSecondary.copy(alpha = Cfg.sliderTrack / 100f)
    val activeColor = if (Cfg.sliderAccent) AccentBlue else SurfaceWhite.copy(alpha = 0.92f)
    val edgeColor = if (Cfg.sliderAccent) AccentBlue else BorderGray
    var width by remember { mutableIntStateOf(0) }
    val trackH = if (compact) (Cfg.sliderTrackH * 7 / 10).coerceAtLeast(8) else Cfg.sliderTrackH
    val track = trackH.dp
    val thumb = (trackH + 6).dp
    val rowH = if (compact) (trackH + 14).coerceAtLeast(32).dp else (trackH + 18).coerceAtLeast(44).dp
    val thumbPx = with(LocalDensity.current) { thumb.toPx() }
    val half = thumbPx / 2f
    fun pick(x: Float) {
        val w = width.toFloat()
        if (w <= 0f) return
        val usable = (w - thumbPx).coerceAtLeast(1f)
        var v = range.start + ((x - half) / usable).coerceIn(0f, 1f) * span
        if (step > 0f) v = range.start + (Math.round((v - range.start) / step) * step)
        onChange(v.coerceIn(range.start, range.endInclusive))
    }
    val usable = (width - thumbPx).coerceAtLeast(0f)
    val centerX = half + frac * usable
    Box(
        Modifier
            .fillMaxWidth()
            .height(rowH)
            .then(dim)
            .onSizeChanged { width = it.width }
            .pointerInput(range, step, width, enabled) {
                if (enabled) detectTapGestures { pick(it.x) }
            }
            .pointerInput(range, step, width, enabled) {
                if (enabled) {
                    detectHorizontalDragGestures(onDragStart = { pick(it.x) }) { ch, _ -> pick(ch.position.x) }
                }
            },
        contentAlignment = Alignment.CenterStart
    ) {
        Canvas(Modifier.fillMaxWidth().height(track)) {
            val h = size.height
            val r = CornerRadius(h / 2f)
            drawRoundRect(trackColor, size = Size(size.width, h), cornerRadius = r)
            if (frac > 0f) {
                val fillW = centerX.coerceAtLeast(h)
                drawRoundRect(activeColor, size = Size(fillW, h), cornerRadius = r)
            }
        }
        Box(
            Modifier
                .offset { IntOffset((centerX - half).roundToInt(), 0) }
                .size(thumb)
                .shadow(3.dp, CircleShape)
                .background(SurfaceWhite, CircleShape)
                .border(1.dp, edgeColor, CircleShape)
        )
    }
}
/** Name of one body ink slot: 0 follows the theme, 1..8 are the presets, 9 is the custom string. */
@Composable
private fun inkName(index: Int): String = stringResource(
    when (index) {
        1 -> R.string.md_ink_grey
        2 -> R.string.md_ink_blue
        3 -> R.string.md_ink_teal
        4 -> R.string.md_ink_green
        5 -> R.string.md_ink_amber
        6 -> R.string.md_ink_red
        7 -> R.string.md_ink_purple
        8 -> R.string.md_ink_pink
        9 -> R.string.md_ink_custom
        else -> R.string.md_ink_follow
    }
) //ink slot name

/** One round swatch: a coloured disc plus an optional glyph, ringed when it is the live choice. */
@Composable
private fun InkSwatch(active: Boolean, face: Color, glyph: String?, onPick: () -> Unit) {
    Box(
        Modifier
            .size(34.dp)
            .background(face, CircleShape)
            // Selected ring is drawn outside the disc so the colour itself is never covered
            .border(
                if (active) 2.dp else 1.dp,
                if (active) AccentBlue else BorderGray,
                CircleShape
            )
            .tap { onPick() },
        contentAlignment = Alignment.Center
    ) {
        if (glyph != null) Text(glyph, fontSize = 13.sp, color = SurfaceWhite)
    }
} //colour swatch

/**
 * Swatch row for the body ink setting: theme slot first, then the eight presets, then the custom
 * slot. The row scrolls horizontally because nine discs plus the custom entry never fit a phone.
 */
@Composable
private fun InkSwatchRow(selected: Int, onPick: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        InkSwatch(selected == 0, TextPrimary, "A") { onPick(0) }
        inkPresetSwatches().forEachIndexed { i, c ->
            InkSwatch(selected == i + 1, c, null) { onPick(i + 1) }
        }
        // Custom slot previews whatever the current string parses to, grey when it does not parse
        InkSwatch(selected == 9, parseInk(Cfg.mdInkCustom) ?: BorderGray, "✎") { onPick(9) }
    }
} //ink swatch row

internal fun LazyListScope.mdSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(
            stringResource(R.string.tx_ae6b6416),
            stringResource(R.string.tx_8539beb4)
        )
        SeCard {
            GlassSlider(stringResource(R.string.tx_5a3701e9), "${Cfg.mdFont} sp", Cfg.mdFont.toFloat(), 11f..18f, step = 1f) {
                Cfg.mdFont = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.tx_6ca4489d), "${Cfg.mdLine}%", Cfg.mdLine.toFloat(), 100f..220f, step = 5f) {
                Cfg.mdLine = it.toInt()
            }
            Text(stringResource(R.string.tx_fa9bac8d), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.tx_13853b5a), "${Cfg.mdGap} dp", Cfg.mdGap.toFloat(), 0f..24f, step = 2f) {
                Cfg.mdGap = it.toInt()
            }
            Text(stringResource(R.string.tx_9fcf1606), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.tx_cd758e7e), stringResource(R.string.tx_b4d10c2d, Cfg.mdIndent), Cfg.mdIndent.toFloat(), 0f..32f, step = 2f) {
                Cfg.mdIndent = it.toInt()
            }
            Text(stringResource(R.string.tx_8851751d), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.tx_b76fe1f2), "${Cfg.mdPad} dp", Cfg.mdPad.toFloat(), 0f..24f, step = 2f) {
                Cfg.mdPad = it.toInt()
            }
            Text(stringResource(R.string.tx_75af6edf), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.tx_279a3789), "${Cfg.mdCode} sp", Cfg.mdCode.toFloat(), 9f..16f, step = 1f) {
                Cfg.mdCode = it.toInt()
            }
            Text(stringResource(R.string.tx_fe8fe0cc), fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.md_weight_title), stringResource(R.string.md_weight_desc))
        SeCard {
            // Four fixed steps instead of a slider: only these four map onto real font weights
            val steps = listOf(
                R.string.md_weight_normal,
                R.string.md_weight_medium,
                R.string.md_weight_semi,
                R.string.md_weight_bold
            )
            steps.forEachIndexed { i, res ->
                ChoiceRow(stringResource(res), null, Cfg.mdWeight == i) { Cfg.mdWeight = i }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.md_ink_title), stringResource(R.string.md_ink_desc))
        SeCard {
            // Theme slot, eight presets and the custom slot share one scrollable row
            InkSwatchRow(Cfg.mdInk) { Cfg.mdInk = it }
            Spacer(Modifier.height(8.dp))
            Text(inkName(Cfg.mdInk), fontSize = 11.sp, color = TextSecondary)
            if (Cfg.mdInk == 9) {
                Field(
                    label = stringResource(R.string.md_ink_custom_label),
                    value = Cfg.mdInkCustom,
                    onValueChange = { Cfg.mdInkCustom = it },
                    placeholder = "#1A1C1E"
                )
                // Live validation: an unparsable string falls back to the theme, so say it out loud
                val ok = parseInk(Cfg.mdInkCustom) != null
                Text(
                    stringResource(if (ok) R.string.md_ink_custom_hint else R.string.md_ink_custom_bad),
                    fontSize = 10.sp,
                    color = if (ok) TextSecondary else DangerRed
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.md_math_title), stringResource(R.string.md_math_desc))
        SeCard {
            ChoiceRow(
                stringResource(R.string.md_math_katex),
                stringResource(R.string.md_math_katex_sub),
                Cfg.mdMath == b.ai.ui.widget.MathKit.KATEX
            ) { Cfg.mdMath = b.ai.ui.widget.MathKit.KATEX }
            ChoiceRow(
                stringResource(R.string.md_math_jlatex),
                stringResource(R.string.md_math_jlatex_sub),
                Cfg.mdMath == b.ai.ui.widget.MathKit.JLATEX
            ) { Cfg.mdMath = b.ai.ui.widget.MathKit.JLATEX }
            ChoiceRow(
                stringResource(R.string.md_math_off),
                stringResource(R.string.md_math_off_sub),
                Cfg.mdMath == b.ai.ui.widget.MathKit.OFF
            ) { Cfg.mdMath = b.ai.ui.widget.MathKit.OFF }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.md_mm_title), stringResource(R.string.md_mm_desc))
        SeCard {
            GlassSlider(stringResource(R.string.md_mm_font), "${Cfg.mmFont} sp", Cfg.mmFont.toFloat(), 9f..18f, step = 1f) {
                Cfg.mmFont = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.md_mm_gapx), "${Cfg.mmGapX} dp", Cfg.mmGapX.toFloat(), 4f..40f, step = 2f) {
                Cfg.mmGapX = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.md_mm_gapy), "${Cfg.mmGapY} dp", Cfg.mmGapY.toFloat(), 16f..80f, step = 2f) {
                Cfg.mmGapY = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.md_mm_pad), "${Cfg.mmPad} dp", Cfg.mmPad.toFloat(), 4f..20f, step = 1f) {
                Cfg.mmPad = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.md_mm_radius), "${Cfg.mmRadius} dp", Cfg.mmRadius.toFloat(), 0f..24f, step = 1f) {
                Cfg.mmRadius = it.toInt()
            }
            Spacer(Modifier.height(8.dp))
            GlassSlider(stringResource(R.string.md_mm_maxh), "${Cfg.mmMaxH} dp", Cfg.mmMaxH.toFloat(), 180f..900f, step = 30f) {
                Cfg.mmMaxH = it.toInt()
            }
            Text(stringResource(R.string.md_mm_maxh_sub), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.md_mm_link_title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            ChoiceRow(
                stringResource(R.string.md_mm_link_line),
                stringResource(R.string.md_mm_link_line_sub),
                Cfg.mmLink == 0
            ) { Cfg.mmLink = 0 }
            ChoiceRow(
                stringResource(R.string.md_mm_link_step),
                stringResource(R.string.md_mm_link_step_sub),
                Cfg.mmLink == 1
            ) { Cfg.mmLink = 1 }
            ChoiceRow(
                stringResource(R.string.md_mm_link_curve),
                stringResource(R.string.md_mm_link_curve_sub),
                Cfg.mmLink == 2
            ) { Cfg.mmLink = 2 }
            Spacer(Modifier.height(12.dp))
            Text(stringResource(R.string.md_mm_layout_title), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            ChoiceRow(
                stringResource(R.string.md_mm_layout_tree),
                stringResource(R.string.md_mm_layout_tree_sub),
                Cfg.mmLayout == 0
            ) { Cfg.mmLayout = 0 }
            ChoiceRow(
                stringResource(R.string.md_mm_layout_lr),
                stringResource(R.string.md_mm_layout_lr_sub),
                Cfg.mmLayout == 1
            ) { Cfg.mmLayout = 1 }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.md_chart_title), stringResource(R.string.md_chart_desc))
        SeCard {
            val mode = if (Cfg.mdChartScroll) 1 else 0
            SelectField(
                label = stringResource(R.string.md_chart_mode),
                value = stringResource(if (mode == 1) R.string.md_chart_scroll else R.string.md_chart_fit),
                options = listOf(0, 1),
                optionLabel = { stringResource(if (it == 1) R.string.md_chart_scroll else R.string.md_chart_fit) },
                isSelected = { mode == it },
                onSelect = { Cfg.mdChartScroll = it == 1 }
            )
            if (Cfg.mdChartScroll) {
                val manual = Cfg.mdChartCols > 0
                var lastManual by remember { mutableIntStateOf(if (Cfg.mdChartCols > 0) Cfg.mdChartCols else 8) }
                SelectField(
                    label = stringResource(R.string.md_chart_cols_label),
                    value = stringResource(
                        if (manual) R.string.md_chart_cols_manual else R.string.md_chart_cols_adaptive
                    ),
                    options = listOf(0, 1),
                    optionLabel = {
                        stringResource(
                            if (it == 1) R.string.md_chart_cols_manual else R.string.md_chart_cols_adaptive
                        )
                    },
                    isSelected = { (it == 1) == manual },
                    onSelect = { Cfg.mdChartCols = if (it == 1) lastManual else 0 }
                )
                if (manual) {
                    GlassSlider(
                        stringResource(R.string.md_chart_cols_slider),
                        stringResource(R.string.md_chart_cols_value, Cfg.mdChartCols),
                        Cfg.mdChartCols.toFloat(),
                        1f..100f,
                        step = 1f
                    ) {
                        val n = it.roundToInt().coerceIn(1, 100)
                        lastManual = n
                        Cfg.mdChartCols = n
                    }
                }
            }
            CapSwitch(
                stringResource(R.string.md_chart_tint),
                stringResource(R.string.md_chart_tint_sub),
                Cfg.mdChartTint
            ) { Cfg.mdChartTint = it }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.md_md_blocks), stringResource(R.string.md_md_blocks_desc))
        SeCard {
            Text(stringResource(R.string.tx_645dbc55), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            MdText(MD_PREVIEW)
        }
    }
}