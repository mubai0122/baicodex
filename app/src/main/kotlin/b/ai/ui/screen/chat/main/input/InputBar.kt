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

package b.ai.ui.screen.chat.main.input

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.log.Logs
import b.ai.core.model.chat.opt.Effort
import b.ai.core.model.voice.Audio
import b.ai.core.model.voice.Voice
import b.ai.net.api.llm.call.OptResult
import b.ai.net.api.llm.call.PromptOptimizer
import b.ai.net.api.llm.text
import b.ai.ui.app.theme.LocalTopLayer
import b.ai.ui.app.TopLayer
import b.ai.ui.app.TopLayerState
import b.ai.ui.app.rememberInputBarPopupLayout
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.glass.panel.glassFlatBlur
import b.ai.ui.input.CfgPanelBody
import b.ai.ui.input.chargePaletteOf
import b.ai.ui.input.composerGlow
import b.ai.ui.input.glowArmed
import b.ai.ui.input.glowEffortAtMax
import b.ai.ui.input.rememberComposerGlow
import b.ai.ui.input.ModelPanelBody
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.view.media.FileChips
import b.ai.ui.widget.base.IcExpand
import b.ai.ui.widget.base.IcKeyboard
import b.ai.ui.widget.base.IcMic
import b.ai.ui.widget.base.IcSpark
import b.ai.ui.widget.base.IcWand
import b.ai.ui.widget.base.IcWandToCheck
import b.ai.ui.widget.view.media.ImgThumbs
import b.ai.ui.widget.kit.dlg.PlainPopup
import b.ai.ui.widget.kit.dlg.PlainPopupItem
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.glass.glassPopupAnchor
import top.yukonga.miuix.kmp.glass.glassPopupAnchorContent
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import top.yukonga.miuix.kmp.icon.MiuixIcons
import top.yukonga.miuix.kmp.icon.glass.Audio
import top.yukonga.miuix.kmp.icon.glass.CameraOutline
import top.yukonga.miuix.kmp.icon.glass.File
import top.yukonga.miuix.kmp.icon.glass.ImageOutline
import top.yukonga.miuix.kmp.icon.glass.Music
import top.yukonga.miuix.kmp.icon.glass.Video
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import b.ai.ui.screen.chat.main.bar.ringOnInputBar

internal fun inputCornerRadius(minimal: Boolean): Dp = if (minimal) 20.dp else 24.dp

// Same character threshold as the top bar model slot, the pill used to depend on its own width
internal const val ModelPillMaxChars = 40

internal fun clipModelPill(name: String, max: Int = ModelPillMaxChars): String {
    val t = name.trim()
    return if (t.length <= max) t else t.take(max) + "…"
}

// Horizontal padding inside the text box, the reserve math has to account for it
private val InputTextInset = 6.dp

// Breathing room kept between the text and the overlaid action row
private val InputOverlayGap = 4.dp

// The overlaid action row, it shares its right edge with the voice and send row below it
internal fun inputOverlayWidth(expand: Boolean, optimize: Boolean): Dp {
    var w = 64
    if (expand) w += 24
    if (optimize) w += 36
    return w.dp
}

// The voice circle only joins the bottom row in minimal mode while one is really rendered
internal fun inputBottomRowWidth(minimal: Boolean, voiceOn: Boolean): Dp {
    var w = 42
    if (minimal && voiceOn) w += 40
    return w.dp
}

// Only the part of the overlay that sticks out past the bottom row really covers the text field
internal fun inputEndReserve(
    expand: Boolean,
    optimize: Boolean,
    minimal: Boolean,
    voiceOn: Boolean,
): Dp {
    val overhang = inputOverlayWidth(expand, optimize) - inputBottomRowWidth(minimal, voiceOn)
    return (overhang - InputTextInset + InputOverlayGap).coerceAtLeast(0.dp)
}

// Corner radius of the flat blurred composer in extreme performance mode. It keeps the rounded
// rectangle corner of the glass body instead of the pill the flat fallback uses, so the card
// never turns into a capsule once its glass sampling passes are dropped
internal fun inputFlatRadius(minimal: Boolean): Dp = inputCornerRadius(minimal)

// Hairline outline of the flat blurred composer, it replaces the rim and edge stroke the glass
// body painted before the sampling passes were dropped
internal fun inputFlatBorder(minimal: Boolean): Dp = if (minimal) 0.dp else 1.dp

// Outline of the composer card, the typing light is clipped by the very same outline so it never
// leaks past the corners of the glass or the flat surface
@Composable
private fun inputCardShape(glassBackdrop: Backdrop?): Shape {
    val minimal = Cfg.uiMinimalInput
    val radius = inputCornerRadius(minimal)
    val glassOn =
        glassBackdrop != null && isRuntimeShaderSupported() && GlassPerf.body && !GlassPerf.flat
    return when {
        glassOn -> remember(radius) { GlassShape(radius) }
        GlassPerf.flat -> remember(radius) { RoundedCornerShape(inputFlatRadius(minimal)) }
        minimal -> RoundedCornerShape(50)
        else -> RoundedCornerShape(14.dp)
    }
}

@Composable
internal fun inputSurface(glassBackdrop: Backdrop?): Modifier {
    val minimal = Cfg.uiMinimalInput
    val radius = inputCornerRadius(minimal)
    val flatShape = if (minimal) RoundedCornerShape(50) else RoundedCornerShape(14.dp)
    val glassOn = glassBackdrop != null && isRuntimeShaderSupported() && GlassPerf.body
    return if (glassOn && GlassPerf.flat) {
        // Extreme performance mode keeps the composer blur, drops the refraction and rim passes,
        // and paints the hairline outline on the rounded rectangle corner of the glass body
        val shape = remember(radius) { RoundedCornerShape(radius) }
        Modifier.glassFlatBlur(glassBackdrop!!, shape)
            .border(inputFlatBorder(minimal), BorderGray, shape)
    } else if (glassOn) {
        Modifier.glassPanel(
            backdrop = glassBackdrop!!,
            shape = remember(radius) { GlassShape(radius) },
            style = GlassDefaults.style(DarkColors),
            material = GlassMaterials.puredThinGlass(DarkColors),
            stroke =
                GlassEdgeStrokes.forTheme(
                    isDark = DarkColors,
                    light = GlassEdgeStrokes.SmallLight,
                    dark = GlassEdgeStrokes.SmallDark,
                ),
            shadow = GlassShadows.Regular,
            shading = false,
            fallback = Modifier.squircleSurface(color = SurfaceCard, cornerRadius = radius),
        )
    } else {
        Modifier.clip(flatShape)
            .background(SurfaceCard)
            .border(if (minimal) 0.dp else 1.dp, BorderGray, flatShape)
    }
}

@Composable
internal fun InputBar(
    // The draft is taken as a State and read here, so typing recomposes this card alone instead of
    // the whole chat screen, its message list included
    inputState: androidx.compose.runtime.State<String>,
    hint: String,
    modelLabel: String,
    modeLabel: String,
    onOpenMode: () -> Unit,
    onChange: (String) -> Unit,
    onFile: (String) -> Unit = {},
    images: List<String>,
    files: List<String>,
    onOpenConfig: () -> Unit,
    onOpenAttach: () -> Unit,
    onCamera: () -> Unit = {},
    onPickImage: () -> Unit = {},
    onPickFile: (kind: String, mime: String) -> Unit = { _, _ -> },
    onOpenModel: () -> Unit,
    onOpenModelSettings: () -> Unit = {},
    onExpand: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onRemoveFile: (String) -> Unit,
    voiceMode: Boolean = false,
    onToggleVoice: () -> Unit = {},
    onAnchor: (Rect) -> Unit = {},
    onHoldStart: () -> Unit = {},
    onHoldEnd: (Boolean) -> Unit = {},
    ctxTok: Int = 0,
    ctxBudget: Int = 0,
    onOpenCtx: () -> Unit = {},
    onCtxPos: (Int, Int) -> Unit = { _, _ -> },
    glassBackdrop: Backdrop? = null,
    topLayer: TopLayerState,
    onCardBounds: (Rect) -> Unit = {},
    imeTrack: b.ai.ui.overlay.ime.ImeTrack? = null,
    onSend: () -> Unit,
) {
    val ctx = LocalContext.current
    // Reading the draft here scopes its invalidation to this card
    val input by inputState
    var rModel by remember { mutableStateOf(Rect.Zero) }
    var rMode by remember { mutableStateOf(Rect.Zero) }
    var rCfg by remember { mutableStateOf(Rect.Zero) }
    var rAttach by remember { mutableStateOf(Rect.Zero) }
    val inputFocus = remember { FocusRequester() }
    // Typing charges the halo around the composer card, its hue follows the charge palette. The
    // light only wakes while the effort slider sits on its top tier, like the reference prompt bar
    val atMaxEffort =
        remember(Cfg.think, Cfg.providerId, Cfg.model, Cfg.profThinkLevels, Cfg.profThinkLevelsJson, Cfg.thinkEffort) {
            val table = Effort.table(Cfg.providerId, Cfg.model, Cfg.profThinkLevels, Cfg.profThinkLevelsJson)
            glowEffortAtMax(Cfg.think, table.labels, Cfg.thinkEffort)
        }
    // Extreme performance mode parks the typing halo: its per frame loop would keep the composer
    // re-drawing while the glass sampling it drives is off
    val glowOn =
        glowArmed(Cfg.seNewCharge, Cfg.seNewGlow, atMaxEffort, Cfg.seGlowAlways, Cfg.think) &&
            !Cfg.seNewPerf
    val glow = rememberComposerGlow(glowOn)
    val glowPalette = chargePaletteOf(Cfg.chargePalette)
    val latestInput by rememberUpdatedState(input)
    val longPressVoice =
        Modifier.pointerInput(ctx) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                var held = true
                withTimeoutOrNull(450L) {
                    waitForUpOrCancellation(PointerEventPass.Initial)
                    held = false
                }
                if (!held) return@awaitEachGesture
                if (!Audio.voiceOn()) return@awaitEachGesture
                Voice.toggle(ctx) { t -> onChange((latestInput + t).trim()) }
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    e.changes.forEach { it.consume() }
                    if (e.changes.none { it.pressed }) break
                }
            }
        }
    var field by remember { mutableStateOf(TextFieldValue(input)) }
    LaunchedEffect(Unit) {
        snapshotFlow { latestInput }
            .collect { v ->
                if (field.text != v && field.composition == null)
                    field = TextFieldValue(v, TextRange(v.length))
            }
    }
    fun caretTo(i: Int) {
        val at = i.coerceIn(0, field.text.length)
        field = field.copy(selection = TextRange(at))
    }
    // The layout result is only read from key handlers, keeping it out of state stops every
    // keystroke from invalidating and recomposing the whole composer card
    val layoutRef = remember { arrayOfNulls<androidx.compose.ui.text.TextLayoutResult>(1) }
    fun caretLine(dy: Int) {
        val lr = layoutRef[0] ?: return
        val at = field.selection.start.coerceIn(0, field.text.length)
        val line = lr.getLineForOffset(at)
        val target = line + dy
        if (target < 0 || target > lr.lineCount - 1) return
        val x = lr.getHorizontalPosition(at, usePrimaryDirection = true)
        val y = (lr.getLineTop(target) + lr.getLineBottom(target)) / 2f
        caretTo(lr.getOffsetForPosition(androidx.compose.ui.geometry.Offset(x, y)))
    }
    val keyHandling = Modifier.onPreviewKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val t = field.text
        when {
            e.key == Key.Enter || e.key == Key.NumPadEnter -> {
                if (Cfg.enterSend && !e.isShiftPressed) {
                    onSend()
                } else {
                    val sel = field.selection
                    val nt = t.substring(0, sel.start) + "\n" + t.substring(sel.end)
                    field = TextFieldValue(nt, TextRange(sel.start + 1))
                    onChange(nt)
                }
                true
            }
            e.key == Key.DirectionLeft && !e.isShiftPressed -> {
                caretTo(field.selection.start - 1)
                true
            }
            e.key == Key.DirectionRight && !e.isShiftPressed -> {
                caretTo(field.selection.end + 1)
                true
            }
            e.key == Key.DirectionUp && !e.isShiftPressed -> {
                if (layoutRef[0] != null) {
                    caretLine(-1)
                    true
                } else false
            }
            e.key == Key.DirectionDown && !e.isShiftPressed -> {
                if (layoutRef[0] != null) {
                    caretLine(1)
                    true
                } else false
            }
            else -> false
        }
    }
    val floating = Cfg.floatInput
    val minimal = Cfg.uiMinimalInput
    var showAttach by remember { mutableStateOf(false) }
    var showCfg by remember { mutableStateOf(false) }
    var showModel by remember { mutableStateOf(false) }
    val attachAnchor = rememberGlassPopupAnchor()
    val cfgAnchor = rememberGlassPopupAnchor()
    val modelAnchor = rememberGlassPopupAnchor()
    var modelTop by remember { mutableFloatStateOf(0f) }
    var modelBottom by remember { mutableFloatStateOf(0f) }
    var modelPopupH by remember { mutableFloatStateOf(0f) }
    var attachTop by remember { mutableFloatStateOf(0f) }
    var attachBottom by remember { mutableFloatStateOf(0f) }
    var attachPopupH by remember { mutableFloatStateOf(0f) }
    var cfgTop by remember { mutableFloatStateOf(0f) }
    var cfgBottom by remember { mutableFloatStateOf(0f) }
    var cfgPopupH by remember { mutableFloatStateOf(0f) }
    var cardTopPx by remember { mutableFloatStateOf(0f) }

    val lastCard = remember { arrayOf(Rect.Zero) }
    val idleState = imeTrack
    val drawerShift = b.ai.ui.overlay.drawer.LocalDrawerShift.current

    val settleTick = idleState?.settleTick ?: 0
    LaunchedEffect(settleTick) {
        if (settleTick <= 0 || drawerShift() > 0.5f) return@LaunchedEffect
        val r = lastCard[0]
        if (r != Rect.Zero) {
            cardTopPx = r.top
            onCardBounds(r)
        }
    }
    val attachLayout =
        rememberInputBarPopupLayout(
            inputContainerTopPx = cardTopPx,
            anchorTopPx = attachTop,
            anchorBottomPx = attachBottom,
            measuredHeightPx = attachPopupH,
        )
    val cfgLayout =
        rememberInputBarPopupLayout(
            inputContainerTopPx = cardTopPx,
            anchorTopPx = cfgTop,
            anchorBottomPx = cfgBottom,
            measuredHeightPx = cfgPopupH,
        )
    val modelLayout =
        rememberInputBarPopupLayout(
            inputContainerTopPx = cardTopPx,
            anchorTopPx = modelTop,
            anchorBottomPx = modelBottom,
            measuredHeightPx = modelPopupH,
        )
    val modelCardW = with(LocalConfiguration.current) { minOf(screenWidthDp.dp - 40.dp, 340.dp) }
    val outer =
        Modifier.fillMaxWidth()
            .padding(
                start = if (floating) 12.dp else 12.dp,
                end = if (floating) 12.dp else 12.dp,
                top = if (floating) 8.dp else 4.dp,
                bottom = if (floating) 12.dp else 10.dp,
            )
    Column(outer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!minimal) {
                BarChip(
                    active = Cfg.agentMode != AgentMode.STANDARD,
                    flatActive = AccentBlueSoft,
                    onTap = {
                        onAnchor(rMode)
                        onOpenMode()
                    },
                    modifier = Modifier.onGloballyPositioned { rMode = it.boundsInRoot() },
                ) {
                    Text(
                        modeLabel,
                        fontSize = 10.sp,
                        fontWeight =
                            if (Cfg.agentMode != AgentMode.STANDARD) FontWeight.Bold
                            else FontWeight.Medium,
                        color =
                            if (Cfg.agentMode != AgentMode.STANDARD) AccentBlue else TextSecondary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.width(3.dp))
                    Icon(
                        Icons.Filled.KeyboardArrowDown,
                        contentDescription = null,
                        tint =
                            if (Cfg.agentMode != AgentMode.STANDARD) AccentBlue else TextSecondary,
                        modifier = Modifier.size(11.dp),
                    )
                }
                Spacer(Modifier.width(6.dp))
                BarChip(
                    active = Cfg.think,
                    flatActive = AccentBlueSoft,
                    onTap = { Cfg.think = !Cfg.think },
                ) {
                    IcSpark(if (Cfg.think) AccentBlue else TextSecondary, side = 12.dp)
                    Spacer(Modifier.width(5.dp))
                    Text(
                        if (Cfg.think) stringResource(R.string.cs_think_effort, Cfg.thinkEffort)
                        else stringResource(R.string.cs_think),
                        fontSize = 10.sp,
                        fontWeight = if (Cfg.think) FontWeight.Bold else FontWeight.Medium,
                        color = if (Cfg.think) AccentBlue else TextSecondary,
                    )
                }
                Spacer(Modifier.width(6.dp))
                BarChip(
                    active = Cfg.maxMode,
                    flatActive = AccentBlueSoft,
                    onTap = { Cfg.maxMode = !Cfg.maxMode },
                ) {
                    Text(
                        if (Cfg.maxMode) stringResource(R.string.cs_max_on)
                        else stringResource(R.string.cs_max),
                        fontSize = 10.sp,
                        fontWeight = if (Cfg.maxMode) FontWeight.Bold else FontWeight.Medium,
                        color = if (Cfg.maxMode) AccentBlue else TextSecondary,
                    )
                }
                if (Audio.voiceOn()) {
                    Spacer(Modifier.width(6.dp))
                    BarChip(
                        active = voiceMode || Voice.listening,
                        accent = DangerRed,
                        flatActive = DangerRedSoft,
                        onTap = onToggleVoice,
                    ) {
                        if (voiceMode) IcKeyboard(TextSecondary, side = 12.dp)
                        else IcMic(if (Voice.listening) DangerRed else TextSecondary, side = 12.dp)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            when {
                                voiceMode -> stringResource(R.string.cs_keyboard)
                                Voice.listening -> {
                                    val sec = Audio.recSec
                                    if (Cfg.asrMode == "api" && sec > 0)
                                        "$sec s / ${Cfg.asrMaxSec} s"
                                    else stringResource(R.string.cs_listening)
                                }
                                else -> stringResource(R.string.cs_voice)
                            },
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (Voice.listening) DangerRed else TextSecondary,
                        )
                    }
                }
            }
            if (Cfg.fullInputOn && !Cfg.fullInputNew) {
                Spacer(Modifier.width(6.dp))
                BarChip(active = false, flatActive = AccentBlueSoft, onTap = onExpand) {
                    IcExpand(TextSecondary, side = 12.dp, stroke = 1.5.dp)
                    Spacer(Modifier.width(4.dp))
                    Text(
                        stringResource(R.string.cs_fullscreen_entry),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (input.isNotEmpty()) {
                Text(
                    stringResource(R.string.cs_chars_unit, input.length),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
        if (images.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            ImgThumbs(images = images, size = 56.dp, onRemove = onRemoveImage)
        }
        if (files.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FileChips(files = files, onRemove = onRemoveFile)
        }
        LaunchedEffect(Voice.error) {
            if (Voice.error.isBlank()) return@LaunchedEffect
            kotlinx.coroutines.delay(3000)
            Voice.clearError()
        }
        if (Voice.error.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(Voice.error, fontSize = 10.sp, color = DangerRed)
        }
        Spacer(Modifier.height(6.dp))
        val floatShadow =
            if (floating && !minimal) Modifier.shadow(12.dp, RoundedCornerShape(14.dp))
            else Modifier
        val hasContent = input.isNotBlank() || images.isNotEmpty() || files.isNotEmpty()
        if (voiceMode) {
            VoiceHoldBar(
                onStart = onHoldStart,
                onEnd = onHoldEnd,
                onSwitchKeyboard = onToggleVoice,
                modifier = Modifier.fillMaxWidth().then(floatShadow),
            )
        } else {

            val glassBox = inputSurface(glassBackdrop)
            val cardShape = inputCardShape(glassBackdrop)
            val boxPadStart = if (minimal) 18.dp else 10.dp
            val showExpand = Cfg.fullInputOn && input.length > Cfg.fullInputTh
            val boxPadV = if (minimal) 4.dp else 6.dp
            Box(
                Modifier.fillMaxWidth()
                    .heightIn(min = if (minimal) 40.dp else 44.dp)
                    .then(floatShadow)
                    .then(glassBox)
                    // The light sits inside the card like the reference prompt bar: over the card
                    // face, under the text, and clipped by the same rounded outline
                    .then(
                        if (glowOn) {
                            Modifier.clip(cardShape).composerGlow(glow, glowPalette)
                        } else Modifier
                    )
                    .onGloballyPositioned {
                        val r = it.boundsInRoot()
                        lastCard[0] = r
                        if (idleState?.settled == false) return@onGloballyPositioned
                        if (drawerShift() > 0.5f) return@onGloballyPositioned
                        cardTopPx = r.top
                        onCardBounds(r)
                    }
                    .pointerInput(Unit) {
                        detectTapGestures(onTap = { runCatching { inputFocus.requestFocus() } })
                    }
                    .padding(start = boxPadStart, end = 6.dp, top = boxPadV, bottom = boxPadV),
            ) {
                Row(
                    Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Bottom,
                ) {
                    Column(Modifier.weight(1f)) {
                        Box(
                            Modifier.fillMaxWidth()
                                .padding(
                                    end =
                                        inputEndReserve(
                                            expand = showExpand,
                                            optimize = Cfg.promptOptOn,
                                            minimal = minimal,
                                            voiceOn = Audio.voiceOn(),
                                        )
                                )
                                .defaultMinSize(minHeight = 40.dp)
                                .padding(horizontal = 6.dp, vertical = 6.dp),
                        ) {
                            if (input.isEmpty()) {
                                Text(
                                    hint,
                                    fontSize = 13.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            BasicTextField(
                                value = field,
                                onValueChange = { v ->
                                    val base = field.text
                                    val composing = v.composition != null
                                    val t =
                                        when {
                                            composing -> v.text
                                            v.text.length < base.length ->
                                                atomicMentionDelete(base, v.text)
                                            else -> v.text
                                        }
                                    val out =
                                        if (composing) t else pasteGuard(base, t) { p -> onFile(p) }
                                    field =
                                        if (out == v.text) v
                                        else
                                            v.copy(
                                                text = out,
                                                selection = TextRange(out.length),
                                                composition = null,
                                            )
                                    // Only new characters charge the halo, deletions let it bleed away
                                    if (out.length > base.length) glow.bump()
                                    if (out != input) onChange(out)
                                },
                                textStyle =
                                    androidx.compose.ui.text.TextStyle(
                                        fontSize = 13.sp,
                                        color = TextPrimary,
                                    ),
                                maxLines = Cfg.inputLines,
                                keyboardOptions =
                                    androidx.compose.foundation.text.KeyboardOptions(
                                        imeAction =
                                            if (Cfg.enterSend)
                                                androidx.compose.ui.text.input.ImeAction.Send
                                            else androidx.compose.ui.text.input.ImeAction.Default,
                                    ),
                                keyboardActions =
                                    androidx.compose.foundation.text.KeyboardActions(
                                        onSend = { if (Cfg.enterSend) onSend() },
                                    ),
                                onTextLayout = { layoutRef[0] = it },
                                visualTransformation = mentionVisual(),
                                cursorBrush = SolidColor(AccentBlue),
                                modifier =
                                    Modifier.fillMaxWidth()
                                        .focusRequester(inputFocus)
                                        .then(longPressVoice)
                                        .then(keyHandling),
                            )
                        }
                        Spacer(Modifier.height(2.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            // The free width is owned by this box, not by the pill: a weighted pill
                            // next to a weighted spacer would split the row in half and ellipsis the
                            // name at about fifteen characters whatever the threshold says
                            Box(Modifier.weight(1f)) {
                                Row(
                                    Modifier.widthIn(max = 340.dp)
                                        .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                                        .glassPopupAnchor(modelAnchor, cornerRadius = 12.dp)
                                        .onGloballyPositioned {
                                            val r = it.boundsInRoot()
                                            rModel = r
                                            modelTop = r.top
                                            modelBottom = r.bottom
                                        }
                                        .tap { showModel = true }
                                        .padding(
                                            start = 16.dp,
                                            end = 14.dp,
                                            top = 4.dp,
                                            bottom = 4.dp,
                                        ),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        clipModelPill(modelLabel),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = TextSecondary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false),
                                    )
                                }
                            }
                            Spacer(Modifier.width(6.dp))

                            if (ringOnInputBar(minimal, Cfg.uiMinimalBar)) {
                                CtxRing(tokens = ctxTok, budget = ctxBudget, onPos = onCtxPos) {
                                    onOpenCtx()
                                }
                                Spacer(Modifier.width(2.dp))
                            }
                        }
                    }
                    Spacer(Modifier.width(6.dp))
                    if (minimal && Audio.voiceOn()) {
                        VoiceCircle(
                            voiceMode = voiceMode,
                            listening = Voice.listening,
                            onTap = onToggleVoice,
                        )
                        Spacer(Modifier.width(6.dp))
                    }
                    SendButton(hasContent = hasContent, onSend = onSend, minimal = minimal)
                }
                Row(
                    Modifier.align(Alignment.BottomEnd).padding(bottom = 38.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(32.dp)
                            .glassPopupAnchor(cfgAnchor, cornerRadius = 16.dp)
                            .onGloballyPositioned {
                                val b = it.boundsInRoot()
                                cfgTop = b.top
                                cfgBottom = b.bottom
                            }
                            .onGloballyPositioned { rCfg = it.boundsInRoot() }
                            .tap { showCfg = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Menu,
                            contentDescription = stringResource(R.string.cs_config),
                            tint = if (Cfg.maxMode || Cfg.think) AccentBlue else TextSecondary,
                            modifier = Modifier.size(20.dp).glassPopupAnchorContent(cfgAnchor),
                        )
                    }
                    Box(
                        Modifier.size(32.dp)
                            .glassPopupAnchor(attachAnchor, cornerRadius = 16.dp)
                            .onGloballyPositioned {
                                val b = it.boundsInRoot()
                                attachTop = b.top
                                attachBottom = b.bottom
                            }
                            .onGloballyPositioned { rAttach = it.boundsInRoot() }
                            .tap { showAttach = true },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = stringResource(R.string.cs_attach),
                            tint = TextSecondary,
                            modifier = Modifier.size(20.dp).glassPopupAnchorContent(attachAnchor),
                        )
                    }
                    if (showExpand) {
                        Box(
                            Modifier.size(24.dp).tap { onExpand() },
                            contentAlignment = Alignment.Center,
                        ) {
                            IcExpand(TextSecondary, side = 15.dp, stroke = 1.5.dp)
                        }
                    }
                    var optBack by remember { mutableStateOf<String?>(null) }
                    var optBusy by remember { mutableStateOf(false) }
                    val optScope = rememberCoroutineScope()
                    if (Cfg.promptOptOn) {
                        Box(
                            Modifier.size(36.dp).tap(enabled = input.isNotBlank() && !optBusy) {
                                val back = optBack
                                if (back != null) {
                                    onChange(back)
                                    optBack = null
                                } else {
                                    val origin = input
                                    optScope.launch {
                                        optBusy = true
                                        val out =
                                            PromptOptimizer.run(
                                                origin,
                                                Cfg.agentMode,
                                                images + files,
                                                modeLabel,
                                            )
                                        optBusy = false
                                        val why =
                                            when (out) {
                                                is OptResult.Ok -> {
                                                    optBack = origin
                                                    onChange(out.text)
                                                    ""
                                                }
                                                OptResult.EmptyInput ->
                                                    App.self.getString(R.string.b4_opt_empty_in)
                                                OptResult.TooLong ->
                                                    b.ai.App.self.getString(
                                                        R.string.tx_f8e3d0b7,
                                                        PromptOptimizer.MAX_IN,
                                                    )
                                                OptResult.NoModel ->
                                                    App.self.getString(R.string.b4_opt_no_model)
                                                OptResult.EmptyOut ->
                                                    App.self.getString(R.string.b4_opt_empty_out)
                                                is OptResult.Failed ->
                                                    b.ai.App.self.getString(
                                                        R.string.tx_52280f7d,
                                                        out.reason,
                                                    )
                                            }
                                        if (why.isNotEmpty()) {
                                            android.widget.Toast.makeText(
                                                    ctx,
                                                    why,
                                                    android.widget.Toast.LENGTH_LONG,
                                                )
                                                .show()
                                        }
                                    }
                                }
                            },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (optBack != null) {
                                IcWandToCheck(AccentBlue, side = 21.dp, stroke = 2.6.dp)
                            } else {
                                Box(Modifier.size(23.dp), contentAlignment = Alignment.Center) {
                                    IcWand(
                                        if (optBusy) TextSecondary.copy(alpha = 0.45f)
                                        else TextSecondary,
                                        side = 21.dp,
                                        stroke = 2.0.dp,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    CompositionLocalProvider(LocalTopLayer provides topLayer) {
        TopLayer {
            val attachPicks =
                listOf(
                    Triple(MiuixIcons.Glass.CameraOutline, ctx.getString(R.string.ip_camera)) {
                        onCamera()
                    },
                    Triple(MiuixIcons.Glass.ImageOutline, ctx.getString(R.string.ip_img)) {
                        onPickImage()
                    },
                    Triple(MiuixIcons.Glass.File, ctx.getString(R.string.ip_file)) {
                        onPickFile(ctx.getString(R.string.ip_file), "*/*")
                    },
                    Triple(MiuixIcons.Glass.Audio, ctx.getString(R.string.ip_audio)) {
                        onPickFile(ctx.getString(R.string.ip_audio), "audio/*")
                    },
                    Triple(MiuixIcons.Glass.Video, ctx.getString(R.string.ip_video)) {
                        onPickFile(ctx.getString(R.string.ip_video), "video/*")
                    },
                    Triple(MiuixIcons.Glass.Music, ctx.getString(R.string.ip_music)) {
                        onPickFile(ctx.getString(R.string.ip_music), "audio/*")
                    },
                )
            if (glassBackdrop != null) {
                LaunchedEffect(showAttach, showCfg, showModel) {
                    if (showAttach || showCfg || showModel) {
                        Logs.i(
                            "InputBar",
                            "弹窗打开(玻璃) attach=$showAttach cfg=$showCfg model=$showModel sdk=${android.os.Build.VERSION.SDK_INT}",
                        )
                    }
                }
                GlassTransformPopup(
                    show = showAttach,
                    onDismissRequest = { showAttach = false },
                    anchor = attachAnchor,
                    backdrop = glassBackdrop,
                    gap = attachLayout.gap,
                    sizing = GlassPopupSizing(maxHeight = attachLayout.maxHeight),
                    onMeasured = { attachPopupH = it.height },
                    anchorContent = {
                        Icon(
                            Icons.Filled.Add,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = TextSecondary,
                        )
                    },
                ) {
                    if (showAttach) {
                        attachPicks.forEachIndexed { i, item ->
                            GlassPopupItem(
                                text = item.second,
                                icon = item.first,
                                onClick = {
                                    showAttach = false
                                    attachPicks[i].third()
                                },
                            )
                        }
                    }
                }
                GlassTransformPopup(
                    show = showCfg,
                    onDismissRequest = { showCfg = false },
                    anchor = cfgAnchor,
                    backdrop = glassBackdrop,
                    gap = cfgLayout.gap,
                    sizing = GlassPopupSizing(maxHeight = cfgLayout.maxHeight),
                    onMeasured = { cfgPopupH = it.height },
                    anchorContent = {
                        Icon(
                            Icons.Filled.Menu,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp),
                            tint = TextSecondary,
                        )
                    },
                ) {
                    if (showCfg)
                        Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                            CfgPanelBody()
                        }
                }
                GlassTransformPopup(
                    show = showModel,
                    onDismissRequest = { showModel = false },
                    anchor = modelAnchor,
                    backdrop = glassBackdrop,
                    gap = modelLayout.gap,
                    sizing =
                        GlassPopupSizing(
                            minWidth = modelCardW,
                            maxWidth = modelCardW,
                            maxHeight = modelLayout.maxHeight,
                        ),
                    onMeasured = { modelPopupH = it.height },
                    anchorContent = {
                        Text(
                            clipModelPill(modelLabel),
                            fontSize = 12.sp,
                            color = TextSecondary,
                            maxLines = 1,
                        )
                    },
                ) {
                    if (showModel)
                        Column(
                            Modifier.width(modelCardW)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            ModelPanelBody(
                                onClose = { showModel = false },
                                onOpenSettings = {
                                    showModel = false
                                    onOpenModelSettings()
                                },
                            )
                        }
                }
            } else {
                LaunchedEffect(showAttach, showCfg, showModel) {
                    if (showAttach || showCfg || showModel) {
                        Logs.i("InputBar", App.self.getString(R.string.b4_popup_log_b))
                    }
                }
                PlainPopup(show = showAttach, onDismiss = { showAttach = false }) {
                    attachPicks.forEachIndexed { i, item ->
                        PlainPopupItem(
                            text = item.second,
                            icon = item.first,
                            onClick = {
                                showAttach = false
                                attachPicks[i].third()
                            },
                        )
                    }
                }
                PlainPopup(show = showCfg, onDismiss = { showCfg = false }, maxHeight = 520.dp) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                        CfgPanelBody()
                    }
                }
                PlainPopup(
                    show = showModel,
                    onDismiss = { showModel = false },
                    width = modelCardW,
                ) {
                    Column(
                        Modifier.width(modelCardW).padding(horizontal = 16.dp, vertical = 14.dp),
                    ) {
                        ModelPanelBody(
                            onClose = { showModel = false },
                            onOpenSettings = {
                                showModel = false
                                onOpenModelSettings()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun VoiceCircle(voiceMode: Boolean, listening: Boolean, onTap: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).tap { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        if (voiceMode) IcKeyboard(TextSecondary, side = 19.dp)
        else IcMic(if (listening) DangerRed else TextSecondary, side = 19.dp)
    }
}

@Composable
internal fun VoiceHoldBar(
    onStart: () -> Unit,
    onEnd: (Boolean) -> Unit,
    onSwitchKeyboard: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    var holding by remember { mutableStateOf(false) }
    var cancel by remember { mutableStateOf(false) }
    val cancelPx = with(LocalDensity.current) { 56.dp.toPx() }
    Box(
        modifier
            .heightIn(min = 44.dp)
            .liquidBg(RoundedCornerShape(14.dp), gate = 0.dp)
            .border(1.dp, BorderGray, RoundedCornerShape(14.dp))
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = true)
                    holding = true
                    cancel = false
                    onStart()
                    while (true) {
                        val e = awaitPointerEvent()
                        val c = e.changes.firstOrNull { it.id == down.id } ?: break
                        val up = down.position.y - c.position.y > cancelPx
                        if (up != cancel) cancel = up
                        if (!c.pressed) break
                        c.consume()
                    }
                    holding = false
                    onEnd(cancel)
                    cancel = false
                }
            }
            .padding(horizontal = 14.dp, vertical = 12.dp),
    ) {
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IcMic(if (holding) AccentBlue else TextSecondary, side = 15.dp)
            Spacer(Modifier.width(8.dp))
            Text(
                when {
                    cancel -> stringResource(R.string.cs_voice_cancel)
                    holding -> stringResource(R.string.cs_voice_end)
                    else -> stringResource(R.string.cs_voice_hold)
                },
                fontSize = 13.sp,
                fontWeight = if (holding) FontWeight.SemiBold else FontWeight.Normal,
                color =
                    when {
                        cancel -> DangerRed
                        holding -> AccentBlue
                        else -> TextSecondary
                    },
            )
        }
        Box(
            Modifier.align(Alignment.CenterEnd).size(34.dp).tap { onSwitchKeyboard() },
            contentAlignment = Alignment.Center,
        ) {
            IcKeyboard(TextSecondary, side = 19.dp)
        }
    }
}