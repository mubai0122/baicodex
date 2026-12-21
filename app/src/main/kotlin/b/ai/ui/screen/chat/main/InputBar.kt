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

package b.ai.ui.screen.chat.main

import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.widget.longPress
import b.ai.ui.widget.PlainPopup
import b.ai.ui.widget.PlainPopupItem
import b.ai.ui.widget.tapLong
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.glass.CardBackdropHolder
import b.ai.ui.glass.GlassPanel
import b.ai.ui.glass.LocalCardBackdrop
import b.ai.ui.glass.TactileChip
import b.ai.ui.glass.TactileCircle
import b.ai.ui.input.CfgPanelBody
import b.ai.ui.input.ModelPanelBody
import androidx.compose.runtime.CompositionLocalProvider
import b.ai.ui.app.LocalTopLayer
import b.ai.ui.app.TopLayerState
import b.ai.ui.app.TopLayer
import b.ai.ui.app.rememberInputBarPopupLayout
import top.yukonga.miuix.kmp.glass.GlassPopupItem
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import b.ai.core.data.log.Logs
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
import b.ai.ui.input.CfgPanel
import b.ai.ui.input.ModelPanel
import b.ai.ui.input.SheetHead
import b.ai.ui.input.SheetShell
import b.ai.ui.input.SkillPanel
import b.ai.ui.input.TagPanel
import b.ai.ui.screen.pet.ModelIntroDialog
import b.ai.ui.screen.pet.PetInApp
import b.ai.ui.screen.settings.perm.A11yPermDialog

import b.ai.ui.widget.AvatarView
import b.ai.ui.widget.ChoiceRow
import b.ai.ui.widget.FileChips
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcBack
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.IcCode
import b.ai.ui.widget.IcCopy
import b.ai.ui.widget.IcCube
import b.ai.ui.widget.IcExpand
import b.ai.ui.widget.IcWand
import b.ai.ui.widget.IcGrid
import b.ai.ui.widget.IcLayers
import b.ai.ui.widget.IcMenu
import b.ai.ui.widget.IcKeyboard
import b.ai.ui.widget.EdgeGlow
import b.ai.ui.widget.IcMic
import b.ai.ui.widget.IcPencil
import b.ai.ui.widget.IcPlus
import b.ai.ui.widget.IcSearch
import b.ai.ui.widget.IcSend
import b.ai.ui.widget.IcSpark
import b.ai.ui.widget.IcWandToCheck
import b.ai.ui.widget.IcStopSquare
import b.ai.ui.widget.IcTap
import b.ai.ui.widget.IcTrain
import b.ai.ui.widget.ImgFull
import b.ai.ui.widget.ImgThumbs
import b.ai.ui.widget.ImgView
import b.ai.ui.widget.ImgViewerDialog
import b.ai.ui.widget.MdText
import b.ai.ui.widget.ScrollDownButton
import b.ai.ui.widget.Tag
import b.ai.ui.widget.ToolIcon
import b.ai.ui.dialog.BottomSheetCard
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.LocalPageBackdrop
import b.ai.ui.glass.ProvideCardBackdrop
import b.ai.ui.glass.backdropPageInset
import b.ai.ui.glass.drawPageBg
import b.ai.ui.glass.glassPageLayer
import b.ai.ui.glass.glassLazyListState
import b.ai.ui.glass.GlassPerf
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.glass.pageBg
import b.ai.ui.input.AttachPanel
import b.ai.ui.overlay.Ime
import b.ai.core.cfg.io.Drafts
import b.ai.ui.screen.settings.agent.IntentInbox
import b.ai.ui.widget.tap
import b.ai.net.api.llm.text
import b.ai.net.api.llm.OptResult
import b.ai.net.api.llm.PromptOptimizer

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.sp
import b.ai.agent.run.Agent
import b.ai.agent.run.RunningTool
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import b.ai.core.media.img.Avatar
import b.ai.core.data.io.Attach
import b.ai.core.data.card.Cards
import b.ai.core.cfg.app.Cfg
import b.ai.core.pet.balance.BalWatch
import b.ai.core.pet.balance.PetBalance
import androidx.compose.ui.draw.clip
import b.ai.core.model.chat.ChatMsg
import b.ai.core.media.img.Images
import b.ai.core.model.chat.MsgMeta
import b.ai.core.data.io.Pastes
import b.ai.agent.persona.Personas
import b.ai.core.data.db.Repo
import b.ai.core.data.profile.Profiles
import b.ai.core.plugin.skill.Skills
import b.ai.core.model.voice.Speak
import b.ai.core.model.voice.Audio
import b.ai.core.model.voice.Voice
import b.ai.device.fs.Diff
import java.util.Date
import java.util.Locale
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.LocalUserFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import kotlin.math.roundToInt
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.Backdrop
import top.yukonga.miuix.kmp.glass.glassPanel
import top.yukonga.miuix.kmp.material.GlassDefaults
import top.yukonga.miuix.kmp.material.GlassEdgeStrokes
import top.yukonga.miuix.kmp.material.GlassMaterials
import top.yukonga.miuix.kmp.material.GlassShape
import top.yukonga.miuix.kmp.material.GlassShadows
import top.yukonga.miuix.kmp.material.isRuntimeShaderSupported
import top.yukonga.miuix.kmp.squircle.squircleSurface
import b.ai.ui.theme.DarkColors
import androidx.compose.ui.res.stringResource
import b.ai.R
import b.ai.App

/** Corner radius of the input container: pill-like when minimal, regular otherwise. */
internal fun inputCornerRadius(minimal: Boolean): Dp = if (minimal) 20.dp else 24.dp

/**
 * Background of the bottom input container: a pured thin glass panel when the page backdrop is
 * live, otherwise the flat SurfaceCard fill with its hairline border. The send queue sits right
 * above the input and is meant to read as the very same material, so it calls this helper too
 * instead of inventing a lighter veil of its own.
 */
@Composable
internal fun inputSurface(glassBackdrop: Backdrop?): Modifier {
    val minimal = Cfg.uiMinimalInput
    val radius = inputCornerRadius(minimal)
    val flatShape = if (minimal) RoundedCornerShape(50) else RoundedCornerShape(14.dp)
    val glassOn = glassBackdrop != null && isRuntimeShaderSupported() && GlassPerf.heavy
    return if (glassOn) {
        Modifier.glassPanel(
            backdrop = glassBackdrop!!,
            shape = remember(radius) { GlassShape(radius) },
            style = GlassDefaults.style(DarkColors),
            material = GlassMaterials.puredThinGlass(DarkColors),
            stroke = GlassEdgeStrokes.forTheme(
                isDark = DarkColors,
                light = GlassEdgeStrokes.SmallLight,
                dark = GlassEdgeStrokes.SmallDark
            ),
            shadow = GlassShadows.Regular,
            shading = false,
            fallback = Modifier.squircleSurface(color = SurfaceCard, cornerRadius = radius)
        )
    } else {
        Modifier
            .clip(flatShape)
            .background(SurfaceCard)
            .border(if (minimal) 0.dp else 1.dp, BorderGray, flatShape)
    }
} //输入容器底

@Composable
internal fun InputBar(
    input: String,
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
    /** Keyboard tracking state, kept out of snapshot state so the keyboard never re-composes InputBar */
    imeTrack: b.ai.ui.overlay.ImeTrack? = null,
    onSend: () -> Unit
) {
    val ctx = LocalContext.current
    var rModel by remember { mutableStateOf(Rect.Zero) }
    var rMode by remember { mutableStateOf(Rect.Zero) }
    var rCfg by remember { mutableStateOf(Rect.Zero) }
    var rAttach by remember { mutableStateOf(Rect.Zero) }
    val inputFocus = remember { FocusRequester() }
    val latestInput by rememberUpdatedState(input)
    val longPressVoice = Modifier.pointerInput(ctx) {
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
        snapshotFlow { latestInput }.collect { v ->
            if (field.text != v && field.composition == null) field = TextFieldValue(v, TextRange(v.length))
        }
    }
    fun caretTo(i: Int) {
        val at = i.coerceIn(0, field.text.length)
        field = field.copy(selection = TextRange(at))
    }
    var layoutRes by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    fun caretLine(dy: Int) {
        val lr = layoutRes ?: return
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
                caretTo(field.selection.start - 1); true
            }
            e.key == Key.DirectionRight && !e.isShiftPressed -> {
                caretTo(field.selection.end + 1); true
            }
            e.key == Key.DirectionUp && !e.isShiftPressed -> {
                if (layoutRes != null) { caretLine(-1); true } else false
            }
            e.key == Key.DirectionDown && !e.isShiftPressed -> {
                if (layoutRes != null) { caretLine(1); true } else false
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
    // Bounds seen on every frame while the keyboard moves; published once the motion settles
    val lastCard = remember { arrayOf(Rect.Zero) }
    val idleState = imeTrack
    val drawerShift = b.ai.ui.overlay.LocalDrawerShift.current
    // The layout callback skips state writes during the keyboard animation, so the final bounds
    // have to be pushed when the animation ends, otherwise the popups anchor to the old position
    val settleTick = idleState?.settleTick ?: 0
    LaunchedEffect(settleTick) {
        if (settleTick <= 0 || drawerShift() > 0.5f) return@LaunchedEffect
        val r = lastCard[0]
        if (r != Rect.Zero) {
            cardTopPx = r.top
            onCardBounds(r)
        }
    }
    val attachLayout = rememberInputBarPopupLayout(
        inputContainerTopPx = cardTopPx,
        anchorTopPx = attachTop,
        anchorBottomPx = attachBottom,
        measuredHeightPx = attachPopupH
    )
    val cfgLayout = rememberInputBarPopupLayout(
        inputContainerTopPx = cardTopPx,
        anchorTopPx = cfgTop,
        anchorBottomPx = cfgBottom,
        measuredHeightPx = cfgPopupH
    )
    val modelLayout = rememberInputBarPopupLayout(
        inputContainerTopPx = cardTopPx,
        anchorTopPx = modelTop,
        anchorBottomPx = modelBottom,
        measuredHeightPx = modelPopupH
    )
    val modelCardW = with(LocalConfiguration.current) { minOf(screenWidthDp.dp - 40.dp, 340.dp) }
    val outer = Modifier
        .fillMaxWidth()
        .padding(
            start = if (floating) 12.dp else 12.dp,
            end = if (floating) 12.dp else 12.dp,
            top = if (floating) 8.dp else 4.dp,
            bottom = if (floating) 12.dp else 10.dp
        )
    Column(outer) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (!minimal) {
            BarChip(
                active = Cfg.agentMode != AgentMode.STANDARD,
                flatActive = AccentBlueSoft,
                onTap = { onAnchor(rMode); onOpenMode() },
                modifier = Modifier.onGloballyPositioned { rMode = it.boundsInRoot() }
            ) {
                Text(
                    modeLabel,
                    fontSize = 10.sp,
                    fontWeight = if (Cfg.agentMode != AgentMode.STANDARD) FontWeight.Bold else FontWeight.Medium,
                    color = if (Cfg.agentMode != AgentMode.STANDARD) AccentBlue else TextSecondary,
                    maxLines = 1
                )
                Spacer(Modifier.width(3.dp))
                Icon(
                    Icons.Filled.KeyboardArrowDown,
                    contentDescription = null,
                    tint = if (Cfg.agentMode != AgentMode.STANDARD) AccentBlue else TextSecondary,
                    modifier = Modifier.size(11.dp)
                )
            }
            Spacer(Modifier.width(6.dp))
            BarChip(
                active = Cfg.think,
                flatActive = AccentBlueSoft,
                onTap = { Cfg.think = !Cfg.think }
            ) {
                IcSpark(if (Cfg.think) AccentBlue else TextSecondary, side = 12.dp)
                Spacer(Modifier.width(5.dp))
                Text(
                    if (Cfg.think) stringResource(R.string.cs_think_effort, Cfg.thinkEffort) else stringResource(R.string.cs_think),
                    fontSize = 10.sp,
                    fontWeight = if (Cfg.think) FontWeight.Bold else FontWeight.Medium,
                    color = if (Cfg.think) AccentBlue else TextSecondary
                )
            }
            Spacer(Modifier.width(6.dp))
            BarChip(
                active = Cfg.maxMode,
                flatActive = AccentBlueSoft,
                onTap = { Cfg.maxMode = !Cfg.maxMode }
            ) {
                Text(
                    if (Cfg.maxMode) stringResource(R.string.cs_max_on) else stringResource(R.string.cs_max),
                    fontSize = 10.sp,
                    fontWeight = if (Cfg.maxMode) FontWeight.Bold else FontWeight.Medium,
                    color = if (Cfg.maxMode) AccentBlue else TextSecondary
                )
            }
            if (Audio.voiceOn()) {
            Spacer(Modifier.width(6.dp))
            BarChip(
                active = voiceMode || Voice.listening,
                accent = DangerRed,
                flatActive = DangerRedSoft,
                onTap = onToggleVoice
            ) {
                if (voiceMode) IcKeyboard(TextSecondary, side = 12.dp)
                else IcMic(if (Voice.listening) DangerRed else TextSecondary, side = 12.dp)
                Spacer(Modifier.width(4.dp))
                Text(
                    when {
                        voiceMode -> stringResource(R.string.cs_keyboard)
                        Voice.listening -> {
                            val sec = Audio.recSec
                            if (Cfg.asrMode == "api" && sec > 0) "$sec s / ${Cfg.asrMaxSec} s"
                            else stringResource(R.string.cs_listening)
                        }
                        else -> stringResource(R.string.cs_voice)
                    },
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (Voice.listening) DangerRed else TextSecondary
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
                        color = TextSecondary
                    )
                }
            }
            Spacer(Modifier.weight(1f))
            if (input.isNotEmpty()) {
                Text(stringResource(R.string.cs_chars_unit, input.length), fontSize = 10.sp, color = TextSecondary)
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
        val floatShadow = if (floating && !minimal) Modifier.shadow(12.dp, RoundedCornerShape(14.dp)) else Modifier
        val hasContent = input.isNotBlank() || images.isNotEmpty() || files.isNotEmpty()
        if (voiceMode) {
            VoiceHoldBar(
                onStart = onHoldStart,
                onEnd = onHoldEnd,
                onSwitchKeyboard = onToggleVoice,
                modifier = Modifier.fillMaxWidth().then(floatShadow)
            )
        } else {
// Input and queue share one material helper so the bar above the box never looks pasted on
val glassBox = inputSurface(glassBackdrop)
val boxPadStart = if (minimal) 18.dp else 10.dp
val boxPadV = if (minimal) 4.dp else 6.dp
Box(
    Modifier
        .fillMaxWidth()
        .heightIn(min = if (minimal) 40.dp else 44.dp)
        .then(floatShadow)
        .then(glassBox)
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
        .padding(start = boxPadStart, end = 6.dp, top = boxPadV, bottom = boxPadV)
) {
Row(
    Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.Bottom
) {
            Column(Modifier.weight(1f)) {
                    Box(
                        Modifier.fillMaxWidth().padding(end = if (input.length > 15) 128.dp else 96.dp)
                            .defaultMinSize(minHeight = 40.dp).padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        if (input.isEmpty()) {
                            Text(
                                hint,
                                fontSize = 13.sp,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        BasicTextField(
                            value = field,
                            onValueChange = { v ->
                                val base = field.text
                                val composing = v.composition != null
                                val t = when {
                                    composing -> v.text
                                    v.text.length < base.length -> atomicMentionDelete(base, v.text)
                                    else -> v.text
                                }
                                val out = if (composing) t else pasteGuard(base, t) { p -> onFile(p) }
                                field = if (out == v.text) v
                                else v.copy(text = out, selection = TextRange(out.length), composition = null)
                                if (out != input) onChange(out)
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = TextPrimary),
                            maxLines = Cfg.inputLines,
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                // The keyboard "send" action must follow the same switch as a
                                // physical Enter key, otherwise turning enterSend off still
                                // sends as soon as the IME action is pressed.
                                imeAction = if (Cfg.enterSend) androidx.compose.ui.text.input.ImeAction.Send
                                else androidx.compose.ui.text.input.ImeAction.Default
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSend = { if (Cfg.enterSend) onSend() }
                            ),
                            onTextLayout = { layoutRes = it },
                            visualTransformation = mentionVisual(),
                            cursorBrush = SolidColor(AccentBlue),
                            modifier = Modifier.fillMaxWidth().focusRequester(inputFocus).then(longPressVoice).then(keyHandling)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                .weight(1f, fill = false)
                                .widthIn(max = 340.dp)
                                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                                .glassPopupAnchor(modelAnchor, cornerRadius = 12.dp)
                                .onGloballyPositioned {
                                    val r = it.boundsInRoot()
                                    rModel = r
                                    modelTop = r.top
                                    modelBottom = r.bottom
                                }
                                .tap { showModel = true }
                                .padding(start = 16.dp, end = 14.dp, top = 4.dp, bottom = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                modelLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        if (minimal) {
                            CtxRing(tokens = ctxTok, budget = ctxBudget, onPos = onCtxPos) { onOpenCtx() }
                            Spacer(Modifier.width(2.dp))
                        }
                    }
                }
            Spacer(Modifier.width(6.dp))
            if (minimal && Audio.voiceOn()) {
                VoiceCircle(
                    voiceMode = voiceMode,
                    listening = Voice.listening,
                    onTap = onToggleVoice
                )
                Spacer(Modifier.width(6.dp))
            }
            SendButton(hasContent = hasContent, onSend = onSend, minimal = minimal)
        }
        Row(
            Modifier.align(Alignment.BottomEnd).padding(bottom = 38.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
                        Box(
                            Modifier
                                .size(32.dp)
                                .glassPopupAnchor(cfgAnchor, cornerRadius = 16.dp)
                                .onGloballyPositioned {
                                    val b = it.boundsInRoot()
                                    cfgTop = b.top
                                    cfgBottom = b.bottom
                                }
                                .onGloballyPositioned { rCfg = it.boundsInRoot() }
                                .tap { showCfg = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Menu,
                                contentDescription = stringResource(R.string.cs_config),
                                tint = if (Cfg.maxMode || Cfg.think) AccentBlue else TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .glassPopupAnchorContent(cfgAnchor)
                            )
                        }
                        Box(
                            Modifier
                                .size(32.dp)
                                .glassPopupAnchor(attachAnchor, cornerRadius = 16.dp)
                                .onGloballyPositioned {
                                    val b = it.boundsInRoot()
                                    attachTop = b.top
                                    attachBottom = b.bottom
                                }
                                .onGloballyPositioned { rAttach = it.boundsInRoot() }
                                .tap { showAttach = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Filled.Add,
                                contentDescription = stringResource(R.string.cs_attach),
                                tint = TextSecondary,
                                modifier = Modifier
                                    .size(20.dp)
                                    .glassPopupAnchorContent(attachAnchor)
                            )
                        }
                        if (Cfg.fullInputOn && input.length > Cfg.fullInputTh) {
                            Box(
                                Modifier.size(24.dp).tap { onExpand() },
                                contentAlignment = Alignment.Center
                            ) {
                                IcExpand(TextSecondary, side = 15.dp, stroke = 1.5.dp)
                            }
                        }
                        var optBack by remember { mutableStateOf<String?>(null) }
                        var optBusy by remember { mutableStateOf(false) }
                        val optScope = rememberCoroutineScope()
                        if (Cfg.promptOptOn) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .tap(enabled = input.isNotBlank() && !optBusy) {
                                    val back = optBack
                                    if (back != null) {
                                        onChange(back)
                                        optBack = null
                                    } else {
                                        val origin = input
                                        optScope.launch {
                                            optBusy = true
                                            val out = PromptOptimizer.run(origin, Cfg.agentMode, images + files, modeLabel)
                                            optBusy = false
                                            val why = when (out) {
                                                is OptResult.Ok -> {
                                                    optBack = origin
                                                    onChange(out.text)
                                                    ""
                                                }
                                                OptResult.EmptyInput -> App.self.getString(R.string.b4_opt_empty_in)
                                                OptResult.TooLong -> b.ai.App.self.getString(R.string.tx_f8e3d0b7, PromptOptimizer.MAX_IN)
                                                OptResult.NoModel -> App.self.getString(R.string.b4_opt_no_model)
                                                OptResult.EmptyOut -> App.self.getString(R.string.b4_opt_empty_out)
                                                is OptResult.Failed -> b.ai.App.self.getString(R.string.tx_52280f7d, out.reason)
                                            }
                                            if (why.isNotEmpty()) {
                                                android.widget.Toast.makeText(
                                                    ctx,
                                                    why,
                                                    android.widget.Toast.LENGTH_LONG
                                                ).show()
                                            }
                                        }
                                    }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (optBack != null) {
                                IcWandToCheck(AccentBlue, side = 21.dp, stroke = 2.6.dp)
                            } else {
                                Box(Modifier.size(23.dp), contentAlignment = Alignment.Center) {
                                    IcWand(
                                        if (optBusy) TextSecondary.copy(alpha = 0.45f) else TextSecondary,
                                        side = 21.dp,
                                        stroke = 2.0.dp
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
        val attachPicks = listOf(
            Triple(MiuixIcons.Glass.CameraOutline, ctx.getString(R.string.ip_camera)) { onCamera() },
            Triple(MiuixIcons.Glass.ImageOutline, ctx.getString(R.string.ip_img)) { onPickImage() },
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
            }
        )
        if (glassBackdrop != null) {
            LaunchedEffect(showAttach, showCfg, showModel) {
                if (showAttach || showCfg || showModel) {
                    Logs.i("InputBar", "弹窗打开(玻璃) attach=$showAttach cfg=$showCfg model=$showModel sdk=${android.os.Build.VERSION.SDK_INT}")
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
                        tint = TextSecondary
                    )
                }
            ) {
                if (showAttach) {
                attachPicks.forEachIndexed { i, item ->
                    GlassPopupItem(
                        text = item.second,
                        icon = item.first,
                        onClick = {
                            showAttach = false
                            attachPicks[i].third()
                        }
                    )
                }
                }//只在展开时组合
            }//加号玻璃弹窗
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
                        tint = TextSecondary
                    )
                }
            ) {
                if (showCfg) Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    CfgPanelBody()
                }
            }//三条杠玻璃弹窗
            GlassTransformPopup(
                show = showModel,
                onDismissRequest = { showModel = false },
                anchor = modelAnchor,
                backdrop = glassBackdrop,
                gap = modelLayout.gap,
                sizing = GlassPopupSizing(
                    minWidth = modelCardW,
                    maxWidth = modelCardW,
                    maxHeight = modelLayout.maxHeight
                ),
                onMeasured = { modelPopupH = it.height },
                anchorContent = {
                    Text(modelLabel, fontSize = 12.sp, color = TextSecondary, maxLines = 1)
                }
            ) {
                if (showModel) Column(Modifier.width(modelCardW).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    ModelPanelBody(
                        onClose = { showModel = false },
                        onOpenSettings = {
                            showModel = false
                            onOpenModelSettings()
                        }
                    )
                }
            }//模型玻璃弹窗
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
                        }
                    )
                }
            }//加号朴素弹窗
            PlainPopup(show = showCfg, onDismiss = { showCfg = false }, maxHeight = 520.dp) {
                Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    CfgPanelBody()
                }
            }//三条杠朴素弹窗
            PlainPopup(show = showModel, onDismiss = { showModel = false }, width = modelCardW) {
                Column(Modifier.width(modelCardW).padding(horizontal = 16.dp, vertical = 14.dp)) {
                    ModelPanelBody(
                        onClose = { showModel = false },
                        onOpenSettings = {
                            showModel = false
                            onOpenModelSettings()
                        }
                    )
                }
            }//模型朴素弹窗
        }
    }//玻璃弹窗层
    }//LocalTopLayer provider
}//输入区：图片 / 文件 / 语音 / 发送

@Composable
internal fun VoiceCircle(voiceMode: Boolean, listening: Boolean, onTap: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).tap { onTap() },
        contentAlignment = Alignment.Center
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
    modifier: Modifier = Modifier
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
            .padding(horizontal = 14.dp, vertical = 12.dp)
    ) {
        Row(
            Modifier.align(Alignment.Center),
            verticalAlignment = Alignment.CenterVertically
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
            color = when {
                cancel -> DangerRed
                holding -> AccentBlue
                else -> TextSecondary
            }
        )
        }
        Box(
            Modifier
                .align(Alignment.CenterEnd)
                .size(34.dp)
                .tap { onSwitchKeyboard() },
            contentAlignment = Alignment.Center
        ) {
            IcKeyboard(TextSecondary, side = 19.dp)
        }
    }
}