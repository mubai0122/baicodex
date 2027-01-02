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

package b.ai.ui.input

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.PromptTags
import b.ai.core.data.profile.Profiles
import b.ai.core.model.chat.opt.Effort
import b.ai.core.plugin.skill.Providers
import b.ai.core.plugin.skill.SkillPacks
import b.ai.net.mcp.Mcp
import b.ai.ui.dialog.BottomSheetCard
import b.ai.ui.gesture.HorizontalDragGate
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.model.setup.pick.profileCapsule
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.kit.BrandIcon
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcInfo
import b.ai.ui.widget.base.ModelLabel
import b.ai.ui.widget.base.tap
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

@Composable
internal fun SheetShell(content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(16.dp)
    val outer =
        Modifier.fillMaxWidth()
            .shadow(10.dp, shape)
            .background(SurfaceWhite, shape)
            .border(1.dp, BorderGray, shape)
    Column(outer) {
        Column(
            Modifier.heightIn(max = 210.dp).verticalScroll(glassScrollState()).padding(12.dp),
            content = content,
        )
    }
}

@Composable
internal fun SheetHead(title: String, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
        Spacer(Modifier.weight(1f))
        androidx.compose.foundation.layout.Box(
            Modifier.size(22.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap { onClose() },
            contentAlignment = Alignment.Center,
        ) {
            IcClose(TextSecondary, side = 10.dp)
        }
    }
}

@Composable
internal fun AttachPanel(
    onClose: () -> Unit,
    onPickImage: () -> Unit,
    onPickFile: (kind: String, mime: String) -> Unit,
    onSkill: () -> Unit,
    onTag: () -> Unit,
) {
    val ctx = LocalContext.current
    SheetShell {
        SheetHead(stringResource(R.string.ip_title), onClose)
        AttachRow(stringResource(R.string.ip_img), stringResource(R.string.ip_img_d)) {
            onPickImage()
        }
        AttachRow(stringResource(R.string.ip_file), stringResource(R.string.ip_file_d)) {
            onPickFile(ctx.getString(R.string.ip_file), "*/*")
        }
        AttachRow(stringResource(R.string.ip_audio), stringResource(R.string.ip_audio_d)) {
            onPickFile(ctx.getString(R.string.ip_audio), "audio/*")
        }
        AttachRow(stringResource(R.string.ip_video), stringResource(R.string.ip_video_d)) {
            onPickFile(ctx.getString(R.string.ip_video), "video/*")
        }
        AttachRow(stringResource(R.string.ip_music), stringResource(R.string.ip_music_d)) {
            onPickFile(ctx.getString(R.string.ip_music), "audio/*")
        }
        AttachRow(
            App.self.getString(R.string.b4_prompt_tags),
            App.self.getString(R.string.b5_snippet_sub),
        ) {
            onTag()
        }
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlueSoft)
                .tap { onSkill() }
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.ip_skill), fontSize = 12.sp, color = AccentBlue)
            Spacer(Modifier.width(6.dp))
            Text(stringResource(R.string.ip_skill_d), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            Text("›", fontSize = 14.sp, color = AccentBlue)
        }
    }
}

@Composable
private fun AttachRow(label: String, desc: String, onTap: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .padding(bottom = 4.dp)
            .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            .tap { onTap() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 12.sp, color = TextPrimary)
        Spacer(Modifier.width(8.dp))
        Text(desc, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
    }
}

@Composable
internal fun SkillPanel(onClose: () -> Unit, onInsert: (String) -> Unit) {
    SheetShell {
        SheetHead(stringResource(R.string.ip_skill), onClose)
        val ctx = LocalContext.current
        SkillPacks.packs.forEach { s ->
            Row(
                Modifier.fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap { onInsert("@" + s.name.ifBlank { s.id } + " ") }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        s.name.ifBlank { s.id } + if (s.on) "" else stringResource(R.string.ip_off),
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        s.desc.ifBlank { s.readme.take(40) },
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
                Text("＠", fontSize = 13.sp, color = AccentBlue)
            }
        }
        val mcpTools = Mcp.tools
        if (mcpTools.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.mcp_group), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            mcpTools.forEach { t ->
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap {
                            onInsert(ctx.getString(R.string.mcp_use_pre, t.name, t.server) + "\n")
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "MCP·" + t.server + "·" + t.name,
                            fontSize = 12.sp,
                            color = TextPrimary,
                            maxLines = 1,
                        )
                        Text(t.desc, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
                    }
                    Text("＋", fontSize = 13.sp, color = AccentBlue)
                }
            }
        }
    }
}

@Composable
internal fun TagPanel(onClose: () -> Unit, onInsert: (String) -> Unit) {
    SheetShell {
        SheetHead(App.self.getString(R.string.b4_prompt_tags), onClose)
        val list = PromptTags.list()
        if (list.isEmpty()) {
            Text(stringResource(R.string.tx_8982c592), fontSize = 11.sp, color = TextSecondary)
            return@SheetShell
        }
        list.forEach { t ->
            Row(
                Modifier.fillMaxWidth()
                    .padding(bottom = 4.dp)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap { onInsert(t.body) }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        t.name + if (t.on) stringResource(R.string.tx_3e424c4a) else "",
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        t.body.replace("\n", " ").take(60),
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
                Text("＋", fontSize = 13.sp, color = AccentBlue)
            }
        }
    }
}

@Composable
internal fun CfgPanel(onClose: () -> Unit) {
    SheetShell {
        SheetHead(stringResource(R.string.ip_cfg), onClose)
        CfgPanelBody()
    }
}

@Composable
internal fun CfgPanelBody() {
    val ctx = LocalContext.current
    fun denyThinkOff(): Boolean = false
    fun denyIfSearchOn(): Boolean = false
    fun denyIfThinkOn(): Boolean {
        if (!Cfg.think) {
            Cfg.think = true
            Profiles.capture()
        }
        return false
    }
    val canThink = Cfg.modelReasoning || Cfg.think
    if (canThink) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.ip_think), fontSize = 12.sp, color = TextPrimary)
                val forced = !Cfg.think && b.ai.net.api.llm.think.ThinkWire.forced(Cfg.baseUrl, Cfg.model)
                Text(
                    when {
                        // Persistent mode drops every effort field, so no tier is worth printing
                        Cfg.think && Cfg.thinkPersistent -> stringResource(R.string.think_persistent)
                        Cfg.think -> "reasoning_effort=${Cfg.thinkEffort}"
                        forced -> stringResource(R.string.think_forced)
                        else -> stringResource(R.string.ip_think_off)
                    },
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Switch(
                checked = Cfg.think,
                onCheckedChange = { on ->
                    when {
                        !on && denyThinkOff() -> Unit
                        on && denyIfSearchOn() -> Unit
                        else -> {
                            if (!on && Cfg.nativeSearchOn) Cfg.nativeSearchOn = false
                            Cfg.think = on
                            Profiles.capture()
                        }
                    }
                },
                colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue),
            )
        }
        val table =
            Effort.table(Cfg.providerId, Cfg.model, Cfg.profThinkLevels, Cfg.profThinkLevelsJson)
        val effortLevels = table.labels
        val li = table.indexOf(Cfg.thinkEffort)
        LaunchedEffect(Cfg.providerId, Cfg.model, table.source) {
            if (effortLevels.none { it.equals(Cfg.thinkEffort, true) }) {
                Cfg.thinkEffort = effortLevels[li]
                Cfg.thinkLevel = li + 1
            }
        }
        // Persistent mode owns the budget, so the fixed ladder is replaced by its own hint
        if (Cfg.thinkPersistent) {
            Text(
                stringResource(R.string.think_persistent_hint),
                fontSize = 10.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(6.dp))
        } else if (table.showable) {
            val onPickLevel: (Int) -> Unit = { v ->
                val i = v.coerceIn(0, effortLevels.lastIndex)
                Cfg.thinkEffort = effortLevels[i]
                Cfg.thinkLevel = i + 1
            }
            if (Cfg.seNewCharge) {
                val fastSupported = b.ai.net.api.llm.call.fastTierSupported(Cfg.model)
                CodexChargeSlider(
                    levels = effortLevels,
                    index = li,
                    enabled = Cfg.think,
                    fastOn = Cfg.fastTier && fastSupported,
                    onFastToggle = if (fastSupported) ({ Cfg.fastTier = !Cfg.fastTier }) else null,
                    onIndex = onPickLevel,
                )
            } else {
                ChargeSlider(
                    levels = effortLevels,
                    index = li,
                    enabled = Cfg.think,
                    onIndex = onPickLevel,
                )
            }
            // The slider used to sit flush against the native search row underneath it
            Spacer(Modifier.height(10.dp))
        } else {
            Text(stringResource(R.string.think_no_level), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
        }
    }
    val curProfile = Profiles.list.firstOrNull { it.id == Cfg.profileId }
    val nsSupported = curProfile?.nativeSearch == true
    LaunchedEffect(nsSupported, Cfg.profileId) {
        if (!nsSupported && Cfg.nativeSearchOn) Cfg.nativeSearchOn = false
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.se_386), fontSize = 12.sp, color = TextPrimary)
            Text(
                when {
                    !nsSupported -> App.self.getString(R.string.b4_native_search_off)
                    Cfg.nativeSearchOn -> stringResource(R.string.se_387)
                    else -> stringResource(R.string.se_388)
                },
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        Switch(
            checked = Cfg.nativeSearchOn && nsSupported,
            enabled = nsSupported,
            onCheckedChange = { on ->
                when {
                    on && denyIfThinkOn() -> Unit
                    else -> Cfg.nativeSearchOn = on
                }
            },
            colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue),
        )
    }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.se_069), fontSize = 12.sp, color = TextPrimary)
            Text(
                if (Cfg.modelToolCall) stringResource(R.string.se_070)
                else stringResource(R.string.se_071),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        Switch(
            checked = Cfg.modelToolCall,
            onCheckedChange = {
                Cfg.modelToolCall = it
                Profiles.capture()
            },
            colors = SwitchDefaults.colors(checkedTrackColor = AccentBlue),
        )
    }
    Spacer(Modifier.height(6.dp))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(R.string.ip_max), fontSize = 12.sp, color = TextPrimary)
            Text(
                if (Cfg.maxMode) stringResource(R.string.ip_max_d)
                else stringResource(R.string.ip_max_off),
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
}

@Composable
internal fun ModelPanel(onClose: () -> Unit, onOpenSettings: () -> Unit) {
    SheetShell {
        ModelPanelBody(onClose = onClose, onOpenSettings = onOpenSettings)
    }
}

@Composable
internal fun ModelPanelBody(onClose: () -> Unit, onOpenSettings: () -> Unit) {
    var sub by remember { mutableStateOf<String?>(null) }
    BackHandler(enabled = sub != null) { sub = null }
    val pageDir = if (sub != null) 1 else -1
    val enter = remember { Animatable(1f) }
    LaunchedEffect(sub) {
        enter.snapTo(0f)
        enter.animateTo(1f, tween(190))
    }

    Column(
        Modifier.graphicsLayer {
            alpha = enter.value
            translationX = (1f - enter.value) * pageDir * 18.dp.toPx()
        },
    ) {
        val one = sub?.let { id -> Profiles.list.firstOrNull { it.id == id } }
        if (one == null) {
            SheetHead(stringResource(R.string.ip_model), onClose)
            if (Cfg.uiMinimalInput) {
                val modes = ModeSeg.ORDER
                val idx = ModeSeg.indexOf(Cfg.agentMode)
                // Only the no injection slot owns the explanation line, folded by default
                var tipOn by remember { mutableStateOf(false) }
                val hf = LocalHapticFeedback.current
                var trackPx by remember { mutableStateOf(0) }
                val segPx = if (trackPx <= 0) 0f else trackPx / modes.size.toFloat()
                // The thumb follows the finger while dragging and springs to the slot afterwards
                val thumb = remember { Animatable(0f) }
                val thumbScope = rememberCoroutineScope()
                var dragging by remember { mutableStateOf(false) }
                LaunchedEffect(idx, segPx) {
                    if (!dragging && segPx > 0f)
                        thumb.animateTo(
                            segPx * idx,
                            spring(dampingRatio = 0.78f, stiffness = Spring.StiffnessMediumLow),
                        )
                }
                // One haptic per slot change, shared by the tap path and the drag path
                fun pick(slot: Int) {
                    if (slot == ModeSeg.indexOf(Cfg.agentMode)) return
                    hf.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    b.ai.agent.run.Agent.setAgentMode(modes[slot])
                }
                Box(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 6.dp)
                        .height(32.dp)
                        .onSizeChanged { trackPx = it.width }
                        .pointerInput(trackPx) {
                            if (trackPx <= 0) return@pointerInput
                            val seg = trackPx / modes.size.toFloat()
                            val maxX = (trackPx - seg).coerceAtLeast(0f)
                            detectHorizontalDragGestures(
                                onDragStart = { off ->
                                    dragging = true
                                    thumbScope.launch { thumb.snapTo((off.x - seg / 2f).coerceIn(0f, maxX)) }
                                    pick(ModeSeg.indexAt(off.x, trackPx))
                                },
                                onDragEnd = {
                                    dragging = false
                                    thumbScope.launch {
                                        thumb.animateTo(
                                            seg * ModeSeg.indexOf(Cfg.agentMode),
                                            spring(
                                                dampingRatio = 0.78f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        )
                                    }
                                },
                                onDragCancel = {
                                    dragging = false
                                    thumbScope.launch {
                                        thumb.animateTo(
                                            seg * ModeSeg.indexOf(Cfg.agentMode),
                                            spring(
                                                dampingRatio = 0.78f,
                                                stiffness = Spring.StiffnessMediumLow,
                                            ),
                                        )
                                    }
                                },
                            ) { change, _ ->
                                change.consume()
                                thumbScope.launch {
                                    thumb.snapTo((change.position.x - seg / 2f).coerceIn(0f, maxX))
                                }
                                pick(ModeSeg.indexAt(change.position.x, trackPx))
                            }
                        }
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted),
                ) {
                    if (segPx > 0f) {
                        val thumbW = with(LocalDensity.current) { segPx.toDp() }
                        Box(
                            Modifier.offset { IntOffset(thumb.value.roundToInt(), 0) }
                                .width(thumbW)
                                .height(32.dp)
                                .padding(2.dp)
                                .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft),
                        )
                    }
                    Row(Modifier.fillMaxSize()) {
                        modes.forEachIndexed { i, m ->
                            val on = i == idx
                            Box(
                                Modifier.weight(1f).fillMaxHeight().tap { pick(i) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    stringResource(m.labelRes),
                                    fontSize = 11.sp,
                                    fontWeight = if (on) FontWeight.Bold else FontWeight.Medium,
                                    color = if (on) AccentBlue else TextSecondary,
                                    maxLines = 1,
                                )
                                if (ModeSeg.hasInfo(m)) {
                                    // The glyph sits in the top right corner of its own slot and the
                                    // hit box is exactly the glyph, it must not cover the label or
                                    // the neighbouring slot
                                    Box(
                                        Modifier.align(Alignment.TopEnd)
                                            .padding(ModeSeg.INFO_INSET)
                                            .size(ModeSeg.INFO_HIT)
                                            .tap { tipOn = !tipOn },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        IcInfo(
                                            TextSecondary,
                                            side = ModeSeg.INFO_SIDE,
                                            stroke = ModeSeg.INFO_STROKE,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (ModeSeg.tipVisible(tipOn)) {
                    Text(
                        stringResource(R.string.mode_none_tip),
                        fontSize = 10.sp,
                        color = TextSecondary,
                        modifier = Modifier.fillMaxWidth().padding(bottom = 6.dp),
                    )
                }
            }
            if (Profiles.list.isEmpty()) {
                Text(
                    stringResource(R.string.ip_no_profile),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(6.dp))
            }
            Profiles.list.forEach { p ->
                val sel = p.id == Cfg.profileId
                Row(
                    Modifier.fillMaxWidth()
                        .padding(bottom = 4.dp)
                        .liquidBg(
                            RoundedCornerShape(10.dp),
                            tint = if (sel) AccentBlueSoft else SurfaceMuted,
                        )
                        .tap {
                            Profiles.capture()
                            Profiles.select(p.id)
                            b.ai.agent.run.Agent.bindProfile(p.id)
                            sub = p.id
                        }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    BrandIcon(
                        id = p.providerId,
                        baseUrl = p.baseUrl,
                        name = Providers.byId(p.providerId).name,
                        hint = p.model,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            // Row title names the config, the vendor also sits on the brand icon
                            profileCapsule(p, stringResource(R.string.ip_no_model)),
                            fontSize = 12.sp,
                            color = if (sel) AccentBlue else TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            p.model.ifBlank { stringResource(R.string.ip_no_model) },
                            fontSize = 10.sp,
                            color = TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text("›", fontSize = 12.sp, color = AccentBlue)
                }
            }
            Row(
                Modifier.fillMaxWidth()
                    .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlueSoft)
                    .tap { onOpenSettings() }
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.ip_profile), fontSize = 12.sp, color = AccentBlue)
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.ip_profile_sub),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.weight(1f))
                Text("›", fontSize = 14.sp, color = AccentBlue)
            }
        } else {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "‹",
                    fontSize = 20.sp,
                    color = TextSecondary,
                    modifier =
                        Modifier.tap { sub = null }.padding(horizontal = 8.dp, vertical = 2.dp),
                )
                Text(
                    one.label,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                )
            }
            Spacer(Modifier.height(6.dp))
            if (one.models.isEmpty()) {
                Text(
                    stringResource(R.string.ms_multi_empty),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Row(
                    Modifier.fillMaxWidth()
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlueSoft)
                        .tap { onOpenSettings() }
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.ms_multi_go), fontSize = 12.sp, color = AccentBlue)
                    Spacer(Modifier.weight(1f))
                    Text("›", fontSize = 14.sp, color = AccentBlue)
                }
            } else {
                one.models.forEach { m ->
                    val sel = m == Cfg.model && one.id == Cfg.profileId
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(bottom = 4.dp)
                            .liquidBg(
                                RoundedCornerShape(10.dp),
                                tint = if (sel) AccentBlueSoft else SurfaceMuted,
                            )
                            .tap {
                                Profiles.select(one.id)
                                b.ai.agent.run.Agent.bindProfile(one.id)
                                Cfg.model = m
                                Profiles.capture()
                                onClose()
                            }
                            .padding(horizontal = 10.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ModelLabel(
                            model = m,
                            fontSize = 12.sp,
                            color = if (sel) AccentBlue else TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (sel) Text("✓", fontSize = 12.sp, color = AccentBlue)
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    stringResource(R.string.ms_multi_hint),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
    }
}

private val SoftLevels = intArrayOf(R.string.ip_lv_low, R.string.ip_lv_mid, R.string.ip_lv_high)

private const val ChargeCells = 24
private val ChargeDeep = AccentBlue
private val ChargeCore = AccentBlueSoft

private val ChargeSpring = spring<Float>(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium)

@Composable
private fun ChargeSlider(
    levels: List<String>,
    index: Int,
    enabled: Boolean,
    modifier: Modifier = Modifier,
    onIndex: (Int) -> Unit,
) {
    val count = levels.size.coerceAtLeast(2)
    val span = (count - 1).toFloat()
    fun ratioOf(i: Int): Float = i.coerceIn(0, count - 1) / span
    val scope = rememberCoroutineScope()
    val dragTag = remember { Any() }
    val settle = remember(count) { Animatable(ratioOf(index)) }
    var dragRatio by remember(count) { mutableFloatStateOf(ratioOf(index)) }
    var dragging by remember { mutableStateOf(false) }
    var settling by remember { mutableStateOf(false) }
    val ratio = if (dragging) dragRatio else settle.value
    val knobDp = 14.dp
    val knobPx = with(LocalDensity.current) { knobDp.toPx() }
    var barPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(index, count) {
        if (!dragging && !settling) settle.animateTo(ratioOf(index), ChargeSpring)
    }
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by
        animateFloatAsState(
            if (pressed) 1.1f else 1f,
            spring(dampingRatio = 0.55f, stiffness = Spring.StiffnessMedium),
            label = "charge-press",
        )
    var held by remember { mutableStateOf<PressInteraction.Press?>(null) }
    fun hold(p: Offset) {
        val e = PressInteraction.Press(p)
        held = e
        scope.launch { interaction.emit(e) }
    }
    fun drop() {
        val e = held ?: return
        held = null
        scope.launch { interaction.emit(PressInteraction.Release(e)) }
    }
    fun settleTo() {
        val v = (dragRatio * span).roundToInt().coerceIn(0, count - 1)
        if (v != index) onIndex(v)
        scope.launch {
            settling = true
            settle.snapTo(dragRatio)
            dragging = false
            settle.animateTo(ratioOf(v), ChargeSpring)
            settling = false
        }
    }
    // Extreme performance mode freezes the burn sweep, the infinite transition would otherwise
    // keep the slider redrawing every frame while no glass sampling is on
    val deepT: Float
    val coreT: Float
    if (Cfg.seNewPerf) {
        deepT = 0f
        coreT = 0f
    } else {
        val burn = rememberInfiniteTransition(label = "charge-burn")
        deepT =
            burn.animateFloat(
                    0f,
                    1f,
                    infiniteRepeatable(tween(1100), RepeatMode.Reverse),
                    label = "charge-burn-deep",
                )
                .value
        coreT =
            burn.animateFloat(
                    0f,
                    1f,
                    infiniteRepeatable(tween(700), RepeatMode.Reverse),
                    label = "charge-burn-core",
                )
                .value
    }
    val burning = (ratio * span).roundToInt() >= count - 1
    val deepColor = if (burning) lerp(ChargeDeep, ChargeCore, deepT) else ChargeDeep
    val coreColor = if (burning) lerp(ChargeCore, OnAccent, coreT) else ChargeCore
    Column(modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.35f)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(R.string.ip_strength), fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            Text(
                levels[(ratio * span).roundToInt().coerceIn(0, count - 1)].uppercase(),
                fontSize = 10.sp,
                color = AccentBlue,
                fontWeight = FontWeight.Bold,
            )
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier.fillMaxWidth()
                .height(26.dp)
                .onSizeChanged { barPx = it.width }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    try {
                        detectHorizontalDragGestures(
                            onDragStart = { off ->
                                HorizontalDragGate.claim(dragTag)
                                dragRatio = (off.x / size.width.toFloat()).coerceIn(0f, 1f)
                                dragging = true
                                hold(off)
                            },
                            onDragEnd = {
                                HorizontalDragGate.release(dragTag)
                                drop()
                                settleTo()
                            },
                            onDragCancel = {
                                HorizontalDragGate.release(dragTag)
                                drop()
                                settleTo()
                            },
                        ) { change, _ ->
                            change.consume()
                            dragRatio = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        }
                    } finally {
                        HorizontalDragGate.release(dragTag)
                    }
                }
                .pointerInput(enabled) {
                    if (!enabled) return@pointerInput
                    detectTapGestures { off ->
                        dragRatio = (off.x / size.width.toFloat()).coerceIn(0f, 1f)
                        dragging = true
                        hold(off)
                        drop()
                        settleTo()
                    }
                },
        ) {
            Box(Modifier.matchParentSize().clip(RoundedCornerShape(13.dp)).background(SurfaceMuted))
            Canvas(Modifier.fillMaxSize()) {
                drawCharge(ratio, burning, deepColor, coreColor)
            }
            Box(
                Modifier.align(Alignment.CenterStart)
                    .offset {
                        IntOffset(((barPx - knobPx).coerceAtLeast(0f) * ratio).roundToInt(), 0)
                    }
                    .size(knobDp)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    }
                    .background(OnAccent, CircleShape)
                    .border(2.dp, if (burning) deepColor else AccentBlue, CircleShape),
            )
        }
    }
}

private fun DrawScope.drawCharge(ratio: Float, burning: Boolean, deep: Color, core: Color) {
    val padX = 3.dp.toPx()
    val padY = 3.dp.toPx()
    val gap = 1.2.dp.toPx()
    val cellH = (size.height - padY * 2f).coerceAtLeast(1f)
    val innerW = (size.width - padX * 2f).coerceAtLeast(1f)
    val cellW = ((innerW - gap * (ChargeCells - 1)) / ChargeCells).coerceAtLeast(1f)
    val pill = CornerRadius(cellH / 2f, cellH / 2f)
    val tick = CornerRadius(2.dp.toPx(), 2.dp.toPx())
    val p = ratio.coerceIn(0f, 1f)
    val filledW = innerW * p
    if (burning) {
        for (i in 1..3) {
            val grow = 2.dp.toPx() * i
            drawRoundRect(
                color = deep.copy(alpha = 0.14f / i),
                topLeft = Offset(-grow, padY - grow),
                size = Size(size.width + grow * 2f, cellH + grow * 2f),
                cornerRadius = CornerRadius((cellH + grow * 2f) / 2f, (cellH + grow * 2f) / 2f),
            )
        }
    }
    for (i in 0 until ChargeCells) {
        val left = padX + i * (cellW + gap)
        if (left < padX + filledW) continue
        drawRoundRect(
            color = OnAccent.copy(alpha = 0.72f),
            topLeft = Offset(left, padY),
            size = Size(cellW, cellH),
            cornerRadius = tick,
        )
    }
    if (filledW <= 1f) return
    drawRoundRect(
        color = deep,
        topLeft = Offset(padX, padY),
        size = Size(filledW, cellH),
        cornerRadius = pill,
    )
    if (filledW >= innerW - 0.5f) return
    val coreRight = padX + filledW
    val coreLeft = (coreRight - cellW * 1.6f).coerceAtLeast(padX)
    drawRoundRect(
        color = core,
        topLeft = Offset(coreLeft, padY),
        size = Size(coreRight - coreLeft, cellH),
        cornerRadius = pill,
    )
}

@Composable
private fun ModelPickSheet(
    label: String,
    loading: Boolean,
    models: List<String>,
    current: String,
    err: String?,
    onPick: (String) -> Unit,
    onRetry: () -> Unit,
    onClose: () -> Unit,
) {
    var q by remember { mutableStateOf("") }
    val kw = q.trim()
    val shown = if (kw.isEmpty()) models else models.filter { it.contains(kw, ignoreCase = true) }
    BottomSheetCard(onDismiss = onClose) {
        Box(Modifier.fillMaxWidth().padding(bottom = 6.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.width(36.dp).height(4.dp).background(BorderGray, CircleShape))
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    label.ifBlank { stringResource(R.string.ip_model) },
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    maxLines = 1,
                )
                Text(
                    if (loading) stringResource(R.string.ms_fetching)
                    else stringResource(R.string.ms_pulled, models.size),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            Text(
                stringResource(R.string.ms_fetch),
                fontSize = 11.sp,
                color = AccentBlue,
                modifier = Modifier.tap { onRetry() }.padding(horizontal = 6.dp, vertical = 4.dp),
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                .padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text("⌕", fontSize = 13.sp, color = TextSecondary)
            Spacer(Modifier.width(6.dp))
            Box(Modifier.weight(1f)) {
                if (q.isEmpty()) {
                    Text(
                        stringResource(R.string.ms_search),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                BasicTextField(
                    value = q,
                    onValueChange = { q = it },
                    textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                    singleLine = true,
                    cursorBrush = SolidColor(AccentBlue),
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            if (q.isNotEmpty()) {
                Text(
                    "✕",
                    fontSize = 12.sp,
                    color = TextSecondary,
                    modifier = Modifier.tap { q = "" }.padding(start = 6.dp),
                )
            }
        }
        Spacer(Modifier.height(6.dp))
        if (loading) {
            Box(
                Modifier.fillMaxWidth().padding(vertical = 44.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(stringResource(R.string.ms_fetching), fontSize = 13.sp, color = TextSecondary)
            }
        } else {
            if (err != null) {
                Text(
                    err,
                    fontSize = 11.sp,
                    color = DangerRed,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            Column(Modifier.fillMaxWidth().verticalScroll(glassScrollState())) {
                shown.forEach { m ->
                    val sel = m == current
                    Row(
                        Modifier.fillMaxWidth()
                            .liquidBg(
                                RoundedCornerShape(12.dp),
                                tint = if (sel) AccentBlueSoft else Color.Transparent,
                            )
                            .tap { onPick(m) }
                            .padding(horizontal = 12.dp, vertical = 13.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ModelLabel(
                            model = m,
                            fontSize = 15.sp,
                            color = if (sel) AccentBlue else TextPrimary,
                            modifier = Modifier.weight(1f),
                        )
                        if (sel) Text("✓", fontSize = 13.sp, color = AccentBlue)
                    }
                }
            }
        }
    }
}