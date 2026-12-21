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

import b.ai.BuildConfig
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.miuix.ChatTopBarBackdrop
import b.ai.ui.screen.chat.miuix.captureChatBackdrop
import b.ai.ui.screen.chat.miuix.rememberChatBackdrop
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.widget.longPress
import b.ai.ui.widget.tapLong
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.glass.CardBackdropHolder
import b.ai.ui.glass.GlassPanel
import b.ai.ui.glass.LocalCardBackdrop
import b.ai.ui.glass.TactileChip
import b.ai.ui.glass.TactileCircle
import b.ai.ui.input.CfgPanel
import b.ai.ui.input.ModelPanel
import b.ai.ui.input.SheetHead
import b.ai.ui.input.SheetShell
import b.ai.ui.input.SkillPanel
import b.ai.ui.input.TagPanel
import b.ai.ui.screen.pet.ModelIntroDialog
import b.ai.ui.screen.pet.PetInApp
import b.ai.ui.screen.settings.perm.A11yPermDialog
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.core.sePage

import b.ai.ui.widget.AvatarView
import b.ai.ui.widget.PlainPopup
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
import b.ai.ui.widget.IcTick
import b.ai.ui.widget.IcTrain
import b.ai.ui.widget.ImgFull
import b.ai.ui.widget.ImgThumbs
import b.ai.ui.widget.ImgView
import b.ai.ui.widget.ImgViewerDialog
import b.ai.ui.widget.MediaAttach
import b.ai.ui.widget.MediaView
import b.ai.ui.widget.MediaViewerDialog
import b.ai.ui.widget.MdText
import b.ai.ui.widget.ScrollDownButton
import b.ai.ui.widget.ScrollJumpPanel
import b.ai.ui.widget.ScrollJumpPill
import b.ai.ui.widget.ScrollUpKeySlot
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
import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.core.content.FileProvider
import java.io.File
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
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
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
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
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.selection.SelectionContainer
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
import androidx.compose.runtime.SideEffect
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
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TileMode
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
import b.ai.agent.run.AskInbox
import b.ai.agent.run.RetryInfo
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
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.LocalUserFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import kotlin.math.roundToInt
import androidx.compose.runtime.CompositionLocalProvider
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixBackdrop
import b.ai.ui.app.AgentAppTheme
import b.ai.ui.app.LocalTopLayer
import b.ai.ui.app.TopLayerHost
import b.ai.ui.app.TopLayer
import b.ai.ui.app.TopLayerState
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import b.ai.ui.app.AppearanceSettings
import b.ai.ui.app.AppearanceThemeMode
import b.ai.ui.theme.DarkColors
import androidx.compose.ui.res.stringResource
import b.ai.R
import b.ai.App

internal fun hintPool(ctx: Context): List<String> {
    val custom = Cfg.hintText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    return custom.ifEmpty { listOf(ctx.getString(R.string.cs_hint)) }
}

@Composable
fun ChatScreen(
    onOpenDrawer: () -> Unit,
    onOpenSettings: (Int) -> Unit = {},
    onOpenWorkspace: () -> Unit = {},
    onOpenFeedback: () -> Unit = {}
) {
    val ctx = LocalContext.current
    var input by remember { mutableStateOf("") }
    var draftReady by remember { mutableStateOf(false) }
    val hintWords = hintPool(LocalContext.current)
    var hint by remember(hintWords) { mutableStateOf(hintWords.random()) }
    val openModelCfg: () -> Unit = {
        SeNav.clear()
        sePage("model_cfg")?.let { SeNav.push(it) }
        onOpenSettings(1)
    }
    val fixTo: (String) -> Unit = { kind ->
        when (kind) {
            Agent.ERR_MODEL -> openModelCfg()
            Agent.ERR_PERM -> onOpenSettings(2)
            else -> onOpenSettings(3)
        }
    }
    var fullInput by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<ChatMsg?>(null) }
    // Running tool opened as a dialog; keyed by seq so a new call never reuses the old view
    var runDetail by remember { mutableStateOf<RunningTool?>(null) }
    var menuFor by remember { mutableStateOf<ChatMsg?>(null) }
    var copyPartFor by remember { mutableStateOf<ChatMsg?>(null) }
    var sumMenu by remember { mutableStateOf<ChatMsg?>(null) }
    var sumNote by remember { mutableStateOf(false) }
    var promptReq by remember { mutableStateOf<PromptReq?>(null) }
    var editFor by remember(Agent.sessionId) { mutableStateOf<Long?>(null) }
    var ctxOpen by remember { mutableStateOf(false) }
    var ctxRingX by remember { mutableIntStateOf(0) }
    var ctxRingY by remember { mutableIntStateOf(0) }
    var panel by remember { mutableStateOf(InfoPanel.None) }
    var panelAnchor by remember { mutableStateOf(Rect.Zero) }
    var rPersona by remember { mutableStateOf(Rect.Zero) }
    var showPersona by remember { mutableStateOf(false) }
    val personaAnchor = rememberGlassPopupAnchor()
    var rootTop by remember { mutableIntStateOf(0) }
    var rootBottom by remember { mutableIntStateOf(0) }
    var rootLeft by remember { mutableIntStateOf(0) }
    var rootRight by remember { mutableIntStateOf(0) }
    var inputH by remember { mutableIntStateOf(0) }
    var inputTopY by remember { mutableIntStateOf(0) }
    var inputCardRect by remember { mutableStateOf(Rect.Zero) }
    val imeLift = remember { Animatable(0f) }
    var bottomGapPx by remember { mutableIntStateOf(0) }
    // Keyboard height and the settled flag live in plain fields, never in snapshot state. The
    // platform reports one inset per animation frame; holding that in mutableStateOf made every
    // such frame invalidate this entire screen, list and messages included.
    val imeTrack = remember { b.ai.ui.overlay.ImeTrack() }
    val drawerShiftPx = b.ai.ui.overlay.LocalDrawerShift.current
    val rootView = androidx.compose.ui.platform.LocalView.current
    var winNavPx by remember { mutableIntStateOf(0) }
    val diagCtx = androidx.compose.ui.platform.LocalContext.current
    val diagFile = remember(diagCtx) { java.io.File(diagCtx.cacheDir, "chatview.log") }
    val diag = remember(diagFile) { b.ai.ui.screen.chat.main.DiagLog(diagFile) }
    // Decides per sample whether to follow the keyboard directly or ease towards it: input methods
    // differ, some animate the inset per frame and some report the final height in one jump
    val imeFollow = remember { b.ai.ui.overlay.ImeFollow() }
    LaunchedEffect(Unit) {
        snapshotFlow { Ime.inset }.collect { px ->
            diag.line("ime.inset=$px fallback=${Ime.fallback}")
            imeTrack.rawPx = px
            imeTrack.settled = false
            val target = (px - bottomGapPx).coerceAtLeast(0).toFloat()
            if (imeFollow.snap(px, Ime.fallback, rootView.height)) imeLift.snapTo(target)
            else imeLift.animateTo(
                target,
                tween(if (px > 0) 300 else 220, easing = LinearOutSlowInEasing)
            )
            imeTrack.settled = true
            // Tell the input bar to publish the bounds it captured during the animation
            imeTrack.settleTick++
        }
    }//键盘上移量
    var imeLayoutPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        snapshotFlow { Ime.inset }.collectLatest { px ->
            if (px == imeLayoutPx) return@collectLatest
            delay(380)
            imeLayoutPx = px
            diag.line("settle imeLayout=$px")
        }
    }//键盘布局落地值
    var topBarH by remember { mutableIntStateOf(0) }
    val chatBackdrop = rememberChatBackdrop()
    val topLayer = remember { TopLayerState() }
     val bgDensity = LocalDensity.current
     val glassBtnBackdrop = rememberMiuixBackdrop {
         drawPageBg(bgDensity)
         drawContent()
     }
    var attachKind by remember { mutableStateOf(ctx.getString(R.string.cs_attach)) }
    var pendingImgs by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    // A media card asks for its file to ride along with the next message
    LaunchedEffect(Unit) {
        snapshotFlow { MediaAttach.want.value }.collect { p ->
            if (p == null) return@collect
            // Images belong in the image lane so the model gets them as pictures
            val img = p.substringAfterLast('.', "").lowercase() in
                setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "avif")
            if (img) {
                if (p !in pendingImgs) pendingImgs = pendingImgs + p
            } else if (p !in pendingFiles) {
                pendingFiles = pendingFiles + p
            }
            MediaAttach.want.value = null
        }
    }
    LaunchedEffect(Agent.sessionId) {
        val sid = Agent.sessionId.orEmpty()
        draftReady = false
        Drafts.sweep()
        val d = withContext(Dispatchers.IO) { Drafts.load(sid) }
        input = d.text
        pendingImgs = d.images
        pendingFiles = d.files
        editFor = d.editId.takeIf { id -> id != 0L && Agent.messages.any { it.id == id } }
        draftReady = true
    }
    LaunchedEffect(input, pendingImgs, pendingFiles, editFor, Agent.sessionId) {
        val sid = Agent.sessionId ?: return@LaunchedEffect
        if (!draftReady) return@LaunchedEffect
        delay(800)
        Drafts.save(sid, input, pendingImgs, pendingFiles, editFor ?: 0L)
    }
    val listState = glassLazyListState()
    val scope = rememberCoroutineScope()
    val newFx = remember { Animatable(1f) }
    val newFxScale = remember { Animatable(1f) }
    LaunchedEffect(Agent.newChatTick) {
        if (Agent.newChatTick == 0) return@LaunchedEffect
        newFx.snapTo(0.35f)
        newFxScale.snapTo(0.985f)
        launch { newFx.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
        launch { newFxScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
    }
    val den = LocalDensity.current
    val sbPx = WindowInsets.statusBars.getTop(den).coerceAtLeast(0)
    val topPad = with(den) {
        (if (topBarH > 0) topBarH else 56.dp.roundToPx() + sbPx).toDp()
    }
    val inputBarDp = with(den) { inputH.toDp() }
    val modelLabel = Profiles.list.firstOrNull { it.id == Cfg.profileId }?.label
        ?: Cfg.model.ifBlank { stringResource(R.string.cs_pick_model) }
    var cardBottomIdle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(inputCardRect.bottom, rootBottom, winNavPx) {
        if (imeTrack.settled && imeTrack.rawPx == 0 && inputCardRect.bottom > 0f &&
            inputCardRect.bottom >= rootBottom * 0.5f
        ) {
            cardBottomIdle = inputCardRect.bottom
            val gap = (rootBottom - inputCardRect.bottom).roundToInt()
            bottomGapPx = if (gap in 0..(rootBottom / 8)) gap else winNavPx
        }
    }//静止底边 + 底部间隙
    LaunchedEffect(rootView, imeLayoutPx) {
        if (imeTrack.rawPx != 0) return@LaunchedEffect
        val vi = androidx.core.view.ViewCompat.getRootWindowInsets(rootView)
        val nav = vi?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        if (nav != winNavPx) winNavPx = nav
    }//窗口级导航条
    val listViewportDp = with(den) {
        val bottomPx = cardBottomIdle.takeIf { it > 0f }
            ?: inputCardRect.bottom.takeIf { it > 0f }
            ?: (inputTopY + inputH).takeIf { it > 0 }?.toFloat()
            ?: rootBottom.toFloat()
        (bottomPx - rootTop).coerceAtLeast(0f).toDp()
    }
    val cardInsetStartDp = with(den) {
        (inputCardRect.left - rootLeft).coerceAtLeast(0f).toDp()
    }
    val cardInsetEndDp = with(den) {
        (rootRight - inputCardRect.right).coerceAtLeast(0f).toDp()
    }
    val inputRadius = if (Cfg.uiMinimalInput) 20.dp else 24.dp
    // Frame sampling is opt in as well: it used to pull 60 frames and write 60 lines after every
    // keyboard settle, which is measurable work on the frame the user is still watching
    if (BuildConfig.DEBUG && diag.enabled) LaunchedEffect(imeLayoutPx) {
        var last = 0L
        val sb = StringBuilder()
        repeat(60) {
            val t = withFrameNanos { it }
            val dt = if (last == 0L) 0L else (t - last) / 1_000_000L
            last = t
            sb.append(
                "frame dt=${dt}ms vp=${listViewportDp} ideBottom=${cardBottomIdle.toInt()} imeLayout=$imeLayoutPx " +
                    "inputBar=$inputBarDp card=${inputCardRect.top.toInt()}/${inputCardRect.bottom.toInt()} " +
                    "root=$rootTop..$rootBottom n=${listState.layoutInfo.totalItemsCount} " +
                    "first=${listState.firstVisibleItemIndex} off=${listState.firstVisibleItemScrollOffset} " +
                    "imeLift=${imeLift.value.toInt()} gap=$bottomGapPx\n"
            )
        }
        diag.line(sb.toString())
    }//诊断采样
    val inputGapDp = with(den) {
        ((inputTopY + inputH) - inputCardRect.bottom.roundToInt()).coerceAtLeast(0).toDp()
    }
    val bottomSlack = with(den) { 24.dp.roundToPx() }
    val atBottom by remember(Agent.sessionId, bottomSlack) {
        derivedStateOf {
            listState.layoutInfo.totalItemsCount == 0 || !listState.canScrollForward
        }
    }
    // System scroll capture (Android 14 long screenshot) re-draws the window once per scroll step.
    // While it runs we hide floating overlays, pause auto paging and anchor the gradient to the
    // scroll phase so the stitched result has no duplicated keys, no endless paging and no seam.
    val capturing = LocalScrollCaptureInProgress.current
    val capturingNow = rememberUpdatedState(capturing)
    var follow by remember(Agent.sessionId) { mutableStateOf(true) }
    // Visibility of the scroll keys is debounced and gated by auto-follow: the streaming loop
    // re-pins the list every 100ms, so canScrollForward flips for a frame between new content and
    // the next follow scroll. Driving the keys off raw atBottom made them twitch on and off.
    var jumpKeyOn by remember(Agent.sessionId) { mutableStateOf(false) }
    LaunchedEffect(Agent.sessionId) {
        snapshotFlow { jumpKeyWanted(atBottom, follow) }
            .collectLatest { want ->
                if (!want) {
                    jumpKeyOn = false
                } else {
                    delay(240)
                    jumpKeyOn = true
                }
            }
    }
    val (pageTop, pageBottom) = backdropPageInset()
    val pageDensity = LocalDensity.current
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        val full = size.height + pageTop + pageBottom
        if (capturingNow.value) {
            // During scroll capture each frame is redrawn at a new scroll step and only the newly
            // revealed top strip is stitched in. A viewport fixed gradient repeats per strip and
            // leaves a hard seam, so anchor it to the scroll phase with a mirrored tile instead.
            drawPageBg(
                pageDensity,
                offsetY = -pageTop - captureGradientShift(listState.capturePhase(), full),
                fullHeight = full,
                tileMode = TileMode.Mirror
            )
        } else {
            drawPageBg(pageDensity, offsetY = -pageTop, fullHeight = full)
        }
        drawContent()
    }
    val cardBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawContent()
    }
    val pickImgs = rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                val added = withContext(Dispatchers.IO) {
                    uris.mapNotNull { Images.importFrom(ctx, it) }
                }
                pendingImgs = pendingImgs + added
            }
        }
    }
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val p = withContext(Dispatchers.IO) { Attach.importFrom(ctx, uri) }
                if (p != null && p !in pendingFiles) pendingFiles = pendingFiles + p
            }
        }
    }

    var shotFile by remember { mutableStateOf<File?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val f = shotFile
        shotFile = null
        if (f == null) return@rememberLauncherForActivityResult
        if (r.resultCode != Activity.RESULT_OK) {
            f.delete()
            return@rememberLauncherForActivityResult
        }
        if (!f.exists() || f.length() == 0L) {
            f.delete()
            hint = ctx.getString(R.string.cs_cam_empty)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            val out = withContext(Dispatchers.IO) {
                runCatching {
                    Images.importFrom(ctx, FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f))
                }.getOrNull().also { f.delete() }
            }
            if (out != null && out !in pendingImgs) pendingImgs = pendingImgs + out
            else if (out == null) hint = ctx.getString(R.string.cs_cam_empty)
        }
    }
    fun openCamera() {
        if (!hasCameraApp(ctx)) {
            hint = ctx.getString(R.string.cs_cam_none)
            return
        }
        val dir = File(ctx.cacheDir, "camera").apply { mkdirs() }
        val f = File(dir, "shot-${System.currentTimeMillis()}.jpg")
        val fired = runCatching {
            val u = FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f)
            shotFile = f
            takePhoto.launch(captureIntent(ctx, u))
        }
        if (fired.isFailure) {
            f.delete()
            shotFile = null
            hint = ctx.getString(R.string.cs_cam_none)
        }
    }

    var voiceMode by remember { mutableStateOf(Cfg.voiceInput) }
    val glow = remember { Animatable(0f) }

    val kbCtl = LocalSoftwareKeyboardController.current
    val focusMgr = LocalFocusManager.current

    fun sendNow(extra: String = "") {
        val t = (input + extra).trim()
        val imgs = pendingImgs
        val fs = pendingFiles
        if (t.isEmpty() && imgs.isEmpty() && fs.isEmpty()) return
        input = ""
        pendingImgs = emptyList()
        pendingFiles = emptyList()
        hint = hintWords.random()
        fullInput = false
        kbCtl?.hide()
        focusMgr.clearFocus()
        val fallback = if (imgs.isNotEmpty()) ctx.getString(R.string.cs_see_images)
        else ctx.getString(R.string.cs_see_files)
        follow = true
        Agent.sessionId?.let { Drafts.clear(it) }
        val eid = editFor
        editFor = null
        if (eid != null) Agent.editResend(eid, if (t.isEmpty()) fallback else t, imgs, fs)
        else Agent.send(if (t.isEmpty()) fallback else t, imgs, fs)
    }

    fun holdStart() {
        Voice.holdStart(ctx) { t -> if (t.isNotBlank()) sendNow(t) }
        scope.launch { glow.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    }

    fun holdEnd(cancelled: Boolean) {
        if (cancelled) Voice.holdCancel() else Voice.holdEnd()
        scope.launch { glow.animateTo(0f, tween(200)) }
    }

    LaunchedEffect(IntentInbox.prompt) {
        val p = IntentInbox.prompt ?: return@LaunchedEffect
        IntentInbox.prompt = null
        input = p
    }

    // An answer that could not resume its turn lands here instead of being sent: the user gets to
    // read it before it goes out, which is the whole point of turning automatic delivery off.
    // Waits for the draft load to finish, otherwise that effect overwrites the field with d.text.
    val fill = AskInbox.fill
    LaunchedEffect(fill, draftReady) {
        if (!draftReady) return@LaunchedEffect
        val t = AskInbox.take() ?: return@LaunchedEffect
        input = if (input.isBlank()) t else "$input\n$t"
    }

    LaunchedEffect(Agent.sessionId) {
        if (Agent.focusMsg != null) return@LaunchedEffect
        withFrameNanos { }
        val last = Agent.messages.size - 1
        if (last >= 0) listState.scrollToItem(last, Int.MAX_VALUE / 2)
        follow = true
    }
    LaunchedEffect(Agent.sessionId) {
        var began = false
        snapshotFlow { listState.isScrollInProgress }.collect { on ->
            if (on) {
                follow = false
                began = true
            } else if (began) {
                began = false
                follow = atBottom
            }
        }
    }
    LaunchedEffect(Agent.sessionId, follow) {
        if (!follow) return@LaunchedEffect
        snapshotFlow {
            Agent.messages.size * 1_000_000L + Agent.streamText.length + Agent.runningTools.size * 10_000_000L +
                (Agent.retry?.let { 2_000_000_000L + it.nth } ?: 0L)
        }
            .sample(100)
            .collect {
                if (Agent.focusMsg != null) return@collect
                val n = listState.layoutInfo.totalItemsCount
                if (n > 0) listState.scrollToItem(n - 1, Int.MAX_VALUE / 2)
            }
    }

    var petIntro by remember { mutableStateOf(!Cfg.petModelTip) }
    val panelOpen = panel != InfoPanel.None
    var jumpOpen by remember(Agent.sessionId) { mutableStateOf(false) }
    val allRounds = remember(Agent.messages) { roundsOf(Agent.messages) }
    val roundOfMsg = remember(allRounds) {
        buildMap { allRounds.forEachIndexed { i, r -> r.forEach { m -> put(m.id, i) } } }
    }
    var jumpAnchor by remember(Agent.sessionId) { mutableIntStateOf(Int.MAX_VALUE) }
    LaunchedEffect(Agent.sessionId, roundOfMsg) {
        snapshotFlow {
            val info = listState.layoutInfo.visibleItemsInfo.firstOrNull()
            val k = info?.key
            when {
                k is String && k.startsWith("r") ->
                    k.removePrefix("r").toLongOrNull()?.let { roundOfMsg[it] } ?: Int.MAX_VALUE
                k is String && k.startsWith("tf") ->
                    k.removePrefix("tf").toLongOrNull()?.let { roundOfMsg[it] } ?: Int.MAX_VALUE
                k is Long -> roundOfMsg[k] ?: Int.MAX_VALUE
                info == null -> Int.MAX_VALUE
                else -> 0
            }
        }.collect { jumpAnchor = it }
    }
    val jumpPills = remember(
        allRounds, jumpAnchor, Cfg.scrollJumpOn,
        Cfg.scrollJumpText, Cfg.scrollJumpClip, Cfg.scrollJumpChars
    ) {
        if (!Cfg.scrollJumpOn) emptyList()
        else {
            val rawEnd = if (jumpAnchor == Int.MAX_VALUE) allRounds.size else jumpAnchor + 1
            val end = rawEnd.coerceIn(0, allRounds.size)
            if (end <= 0) emptyList()
            else allRounds.subList(0, end).mapNotNull { r ->
                val id = r.firstOrNull()?.id ?: return@mapNotNull null
                ScrollJumpPill(id, jumpPillText(r))
            }
        }
    }
     val cst = remember(Agent.messages) { ctxStat(Agent.messages) }

    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            val r = it.boundsInRoot()
            rootTop = r.top.roundToInt()
            rootBottom = r.bottom.roundToInt()
            rootLeft = r.left.roundToInt()
            rootRight = r.right.roundToInt()
        }
    ) {
    Box(
        Modifier.fillMaxSize().layerBackdrop(cardBackdrop).drawBehind {
            if (capturingNow.value) {
                val h = size.height
                drawPageBg(
                    pageDensity,
                    offsetY = -captureGradientShift(listState.capturePhase(), h),
                    fullHeight = h,
                    tileMode = TileMode.Mirror
                )
            } else {
                drawPageBg(pageDensity)
            }
        }
    )
    ProvideCardBackdrop(cardBackdrop) {
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .glassPageLayer(pageBackdrop)
            .captureChatBackdrop(chatBackdrop)
            .miuixLayerBackdrop(glassBtnBackdrop)
    ) {

        BackHandler(enabled = panelOpen) {
            panel = InfoPanel.None
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                .then(
                    if (panelOpen) {
                        Modifier.pointerInput(Unit) {
                            detectTapGestures {
                                panel = InfoPanel.None
                            }
                        }
                    } else {
                        Modifier
                    }
                )
        ) {
            if (Agent.messages.isEmpty() && !panelOpen) {
                EmptyState(
                    modifier = Modifier.fillMaxSize().padding(bottom = inputBarDp),
                    onPick = { input = it }
                )
            } else if (Agent.messages.isNotEmpty()) {
                var shown by remember(Agent.sessionId) { mutableIntStateOf(ROUND_PAGE) }
                val rounds = allRounds
                val sums = remember(Agent.messages) { Agent.messages.filter { it.role == "summary" } }
                val head = (rounds.size - shown).coerceAtLeast(0)
                val whole = Cfg.chatCardStyle == 1

                val flat = remember(rounds, head) {
                    if (head == 0) rounds.flatten() else rounds.drop(head).flatten()
                }
                val rows = remember(flat, Cfg.toolFold) { foldToolRuns(flat, Cfg.toolFold) }
                val visRounds = remember(rounds, head) {
                    if (head == 0) rounds else rounds.drop(head)
                }
                val headAvatarIds = remember(visRounds, Cfg.chatCardStyle) {
                    if (Cfg.chatCardStyle != 2) emptySet<Long>()
                    else visRounds.mapNotNullTo(HashSet()) { r ->
                        // Tool call carriers are dropped by foldToolRuns, so the avatar must not
                        // land on one: it belongs to the first row that is actually drawn
                        r.firstOrNull {
                            it.role != "user" && it.role != "tool" && it.role != "summary" && !isToolCarrier(it)
                        }?.id
                    }
                }
                LaunchedEffect(Agent.sessionId, head) {
                    snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                        .collect { (i, off) ->
                            // Scroll capture keeps scrolling the list up; without this gate every
                            // reached top would page in more rounds and the capture would never end.
                            if (captureAutoPage(i, off, head, capturingNow.value)) shown += ROUND_PAGE
                        }
                }
                LaunchedEffect(Agent.sessionId, Agent.focusMsg, head, whole) {
                    val fid = Agent.focusMsg ?: return@LaunchedEffect
                    if (Agent.messages.none { it.id == fid }) {
                        Agent.clearFocusMsg()
                        return@LaunchedEffect
                    }
                    val reachable = if (whole) visRounds.any { r -> r.any { it.id == fid } }
                    else rows.any { r -> r.msgs.any { it.id == fid } }
                    if (!reachable) {
                        if (head > 0) shown += ROUND_PAGE else Agent.clearFocusMsg()
                        return@LaunchedEffect
                    }
                    withFrameNanos { }
                    val idx = if (whole) visRounds.indexOfFirst { r -> r.any { it.id == fid } }
                    else rows.indexOfFirst { r -> r.msgs.any { it.id == fid } }
                    if (idx < 0) {
                        Agent.clearFocusMsg()
                        return@LaunchedEffect
                    }
                    val lead = sums.size + if (head > 0) 1 else 0
                    follow = false
                    listState.animateScrollToItem((lead + idx).coerceAtLeast(0))
                    Agent.clearFocusMsg()
                    follow = !listState.canScrollForward
                }
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(listViewportDp)
                        .padding(start = cardInsetStartDp, end = cardInsetEndDp)
                        .clip(RoundedCornerShape(bottomStart = inputRadius, bottomEnd = inputRadius))
                ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            alpha = newFx.value
                            scaleX = newFxScale.value
                            scaleY = newFxScale.value
                            transformOrigin = TransformOrigin.Center
                        },
                    state = listState,
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = topPad + 4.dp,
                        // Drop the input bar reservation while capturing so the long screenshot ends flush with the content
                        bottom = 14.dp + if (capturingNow.value) 0.dp else inputBarDp + with(den) {
                            (imeLayoutPx - bottomGapPx).coerceIn(0, (rootBottom - rootTop).coerceAtLeast(0)).toDp()
                        }
                    ),
                    verticalArrangement = Arrangement.spacedBy(if (Cfg.chatCardStyle == 2) 12.dp else 8.dp)
                ) {
                    items(sums, key = { "sum" + it.id }) { m ->
                        Column(Modifier.fillMaxWidth()) {
                            MessageItem(
                                m,
                                onToolDetail = { detail = it },
                                onLongPress = { menuFor = it },
                                onSumLong = { sumMenu = it },
                                onFix = fixTo
                            )
                        }
                    }
                    if (head > 0) {
                        item("more-rounds") {
                            MoreRoundsPill(stringResource(R.string.cs_more_rounds, head)) {
                                shown += ROUND_PAGE
                            }
                        }
                    }
                    if (whole) {
                        items(visRounds, key = { "r" + it.first().id }) { r ->
                            RoundCard(
                                round = r,
                                onToolDetail = { detail = it },
                                onLongPress = { menuFor = it },
                                onSumLong = { sumMenu = it },
                                onFix = fixTo,
                                modifier = Modifier.branchReveal(r.any { x -> x.id == Agent.branchFlashId })
                            )
                        }
                    } else {
                    items(rows, key = { it.key }) { row ->
                        when (row) {
                            is ChatRow.Tools -> {
                                Column(
                                    Modifier
                                        .fillMaxWidth()
                                        .branchReveal(row.msgs.any { it.id == Agent.branchFlashId })
                                ) {
                                    ToolFoldGroup(row.run) { m ->
                                        MessageItem(
                                            m,
                                            onToolDetail = { detail = it },
                                            onLongPress = { menuFor = it },
                                            onSumLong = { sumMenu = it },
                                            onFix = fixTo,
                                            showAvatar = false
                                        )
                                    }
                                }
                            }

                            is ChatRow.One -> {
                                val m = row.m
                                BubbleBounce(m.id, m.role == "user") {
                                    Column(
                                        Modifier
                                            .fillMaxWidth()
                                            .branchReveal(m.id == Agent.branchFlashId)
                                    ) {
                                        MessageItem(
                                            m,
                                            onToolDetail = { detail = it },
                                            onLongPress = { menuFor = it },
                                            onSumLong = { sumMenu = it },
                                            onFix = fixTo,
                                            showAvatar = Cfg.chatCardStyle != 2 || m.id in headAvatarIds
                                        )
                                        if (m.bTotal > 1) {
                                            BranchBar(m.bIdx, m.bTotal, branchTailPad(m.role == "user")) { d ->
                                                Agent.switchBranch(m.id, d)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (Agent.busy && Agent.runningHere() && (Agent.streamText.isNotEmpty() || Agent.streamReason.isNotEmpty())) {
                        item("live") { StreamingMsg(Agent.streamText, Agent.streamReason) }
                    }
                    if (Agent.runningHere()) {
                        Agent.runningTools.forEach { rt ->
                            item("run-" + rt.seq) { RunningCard(rt) { runDetail = rt } }
                        }
                    }
                    if (Agent.retry != null) item("retry") { RetryCard() }
                    }
                    if (Agent.typing && Cfg.waifuMode && Cfg.waifuTyping) {
                        item("typing") { TypingBubble() }
                    }
                }
                }//列表容器
            }
        }

        if (Cfg.dshEngine) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.dh_chat_badge),
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier = Modifier
                        .background(AccentBlueSoft, RoundedCornerShape(8.dp))
                        .tap { Cfg.dshEngine = false }
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }//dsh 标记




    }

    // The bottom stack keeps queue, status line and input in normal flow so the queue bar stays
    // inside its parent's bounds; the old offset trick pushed it outside and broke pointer events
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            .navigationBarsPadding()
            // Hide the whole bottom stack while capturing: overlays are redrawn in every capture
            // frame and would otherwise smear or vanish across the stitched screenshot.
            .graphicsLayer { translationY = -imeLift.value; alpha = if (capturingNow.value) 0f else 1f }
            .onSizeChanged { inputH = it.height }
            .onGloballyPositioned {
                if (!imeTrack.settled) return@onGloballyPositioned
                if (drawerShiftPx() > 0.5f) return@onGloballyPositioned
                val y = it.boundsInRoot().top.roundToInt()
                if (y != inputTopY) {
                    inputTopY = y
                    android.util.Log.d("ChatView", "inputTop=$y inputH=$inputH root=$rootTop..$rootBottom")
                }
            }
    ) {
        Column(Modifier.fillMaxWidth()) {
        if (editFor != null) {
            Row(
                Modifier
                    .padding(bottom = 6.dp)
                    .liquidBg(RoundedCornerShape(999.dp), tint = SurfaceMuted)
                    .tap { editFor = null }
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("✕", fontSize = 10.sp, color = TextSecondary)
                Spacer(Modifier.width(6.dp))
                Text(
                    App.self.getString(R.string.b4_editing_cancel),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        }
        if (Agent.queue.isNotEmpty()) {
            QueueBar(
                items = Agent.queue,
                // Same backdrop as the input bar, so both surfaces blur the very same layer
                glassBackdrop = chatBackdrop,
                onEdit = { id ->
                    Agent.pullQueued(id)?.let { q ->
                        input = q.text
                        pendingImgs = pendingImgs + q.images.filterNot { it in pendingImgs }
                        pendingFiles = pendingFiles + q.files.filterNot { it in pendingFiles }
                    }
                },
                onSendNow = { Agent.promoteQueued(it) },
                onDrop = { Agent.dropQueued(it) }
            )
        }//发送队列
        AnimatedVisibility(
            visible = atBottom,
            enter = fadeIn(tween(160)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it / 2 }
        ) {
            RunStatusLine()
        }
        InputBar(
        input = input,
        hint = hint,
        modelLabel = modelLabel,
        modeLabel = stringResource(Cfg.agentMode.labelRes),
        onOpenMode = { panel = if (panel == InfoPanel.Mode) InfoPanel.None else InfoPanel.Mode },
        onChange = { v -> input = v },
        onFile = { p -> pendingFiles = pendingFiles + p },
        images = pendingImgs,
        files = pendingFiles,
        onOpenConfig = { panel = if (panel == InfoPanel.Cfg) InfoPanel.None else InfoPanel.Cfg },
        onOpenAttach = { panel = if (panel == InfoPanel.Attach) InfoPanel.None else InfoPanel.Attach },
        onCamera = { openCamera() },
        onPickImage = { pickImgs.launch("image/*") },
        onPickFile = { kind, mime ->
            attachKind = kind
            pickFile.launch(arrayOf(mime))
        },
        onOpenModel = { panel = if (panel == InfoPanel.Model) InfoPanel.None else InfoPanel.Model },
        onOpenModelSettings = { openModelCfg() },
        onExpand = { fullInput = true },
        onRemoveImage = { p ->
            pendingImgs = pendingImgs - p
            Images.delete(p)
        },
        onRemoveFile = { p ->
            pendingFiles = pendingFiles - p
            if (p.startsWith(Pastes.dir().absolutePath)) Pastes.forget(p)
        },
        voiceMode = voiceMode,
        onToggleVoice = { voiceMode = !voiceMode; Cfg.voiceInput = voiceMode },
        onAnchor = { panelAnchor = it },
        onHoldStart = { holdStart() },
        onHoldEnd = { c -> holdEnd(c) },
        ctxTok = cst[0],
        ctxBudget = Cfg.ctxTokenBudget,
        onOpenCtx = { ctxOpen = true },
        onCtxPos = { x, y -> ctxRingX = x; ctxRingY = y },
        glassBackdrop = chatBackdrop,
        topLayer = topLayer,
        onCardBounds = { r ->
            if (r != inputCardRect) inputCardRect = r
        },
        imeTrack = imeTrack,
        onSend = { sendNow() }
    )
        }//排队 + 状态 + 输入栏
    LaunchedEffect(atBottom) { if (atBottom) jumpOpen = false }
    // Scroll capture redraws overlays on every frame, so drop the floating keys entirely instead
    // of letting them repeat down the stitched long screenshot. Removing them avoids a fade frame.
    if (!capturingNow.value) AnimatedVisibility(
        visible = jumpKeyOn,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 14.dp)
            .offset(y = (-40).dp - if (Cfg.scrollJumpOn) ScrollUpKeySlot else 0.dp),
        enter = fadeIn(tween(160)) + scaleIn(
            animationSpec = tween(220, easing = FastOutSlowInEasing),
            initialScale = 0.82f,
            transformOrigin = TransformOrigin(1f, 1f)
        ) + slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 3 },
        exit = fadeOut(tween(140)) + scaleOut(
            animationSpec = tween(180, easing = FastOutSlowInEasing),
            targetScale = 0.82f,
            transformOrigin = TransformOrigin(1f, 1f)
        ) + slideOutVertically(tween(180, easing = FastOutSlowInEasing)) { it / 3 }
    ) {
        ScrollDownButton(
            busy = Agent.busy,
            backdrop = chatBackdrop,
            jumpOpen = jumpOpen,
            onJumpPanel = { jumpOpen = !jumpOpen },
            modifier = Modifier
        ) {
            follow = true
            jumpOpen = false
            scope.launch {
                val n = listState.layoutInfo.totalItemsCount
                if (n > 0) listState.animateScrollToItem(n - 1)
            }
        }
    }
    }//输入栏浮层

    if (jumpOpen) BackHandler(enabled = true) { jumpOpen = false }
    if (!capturingNow.value) ScrollJumpPanel(
        visible = jumpOpen,
        pills = jumpPills,
        bottomPad = inputBarDp + ScrollUpKeySlot + 20.dp,
        onJump = { id ->
            jumpOpen = false
            Agent.focusHere(id)
        },
        onClose = { jumpOpen = false }
    )

    if (!panelOpen) {
        val denP = LocalDensity.current
        val mi = mentionOf(input)
        val si = slashToken(input)
        var lastMention by remember { mutableStateOf<Mention?>(null) }
        var lastSlash by remember { mutableStateOf<String?>(null) }
        var lastKind by remember { mutableIntStateOf(0) }
        SideEffect {
            if (mi != null) {
                lastMention = mi
                lastKind = 1
            }
            if (si != null) {
                lastSlash = si
                lastKind = 2
            }
        }
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = inputBarDp + with(denP) { 2.dp })
                .graphicsLayer { translationY = -imeLift.value }
        ) {
            AnimatedVisibility(
                visible = mi != null || si != null,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                enter = fadeIn(tween(140, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 4 },
                exit = fadeOut(tween(100)) + slideOutVertically(tween(160)) { it / 4 }
            ) {
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = cardInsetStartDp, end = cardInsetEndDp)
                        .heightIn(max = 340.dp)
                ) {
                    val m = mi ?: if (lastKind == 1) lastMention else null
                    val s = si ?: if (lastKind == 2) lastSlash else null
                    if (m != null) {
                        MentionPanel(token = m.token, maxListH = 180.dp, backdrop = chatBackdrop) { text ->
                            input = input.substring(0, m.start) + text
                        }
                    } else if (s != null) {
                        SlashPanel(
                            s,
                            backdrop = chatBackdrop,
                            onPick = { cmd ->
                                input = ""
                                val msg = execSlash(cmd, ctx, onOpenSettings, persona = { showPersona = true })
                                if (msg.isNotEmpty()) hint = msg
                            },
                            // Picking a tool or skill inserts an @mention so the model is told
                            // about the pick by the same path the @ panel uses
                            onPickMention = { text -> input = text }
                        )
                    }
                }
            }
        }
    }

    ChatTopBarBackdrop(
        backdrop = chatBackdrop,
        backgroundColor = BgGray,
        overhang = 12.dp,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            .onSizeChanged { if (it.height > 0) topBarH = it.height }
    ) {
        AgentAppTheme(
            appearance = remember(DarkColors) {
                AppearanceSettings(
                    themeMode = if (DarkColors) AppearanceThemeMode.DARK else AppearanceThemeMode.LIGHT
                )
            },
            provideGlassHost = false
        ) {
            TopBar(
                modifier = Modifier.statusBarsPadding(),
                backdrop = glassBtnBackdrop,
                onOpenDrawer = onOpenDrawer,
                onOpenWorkspace = onOpenWorkspace,
                onPersona = { showPersona = !showPersona },
                onPersonaPos = { rPersona = it },
                personaAnchor = personaAnchor,
                onOpenCtx = { ctxOpen = true },
                onCtxPos = { x, y -> ctxRingX = x; ctxRingY = y },
                ctxTok = cst[0],
                ctxFreshCount = cst[1],
                ctxFreshTok = cst[2],
                minimal = Cfg.uiMinimalBar
            )
        }
    }

    val den = LocalDensity.current
    val inputDp = with(den) { inputH.toDp() }
    val scrW = with(den) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    val fullW = scrW - with(den) { 24.dp.toPx() }
    val cardW = minOf(with(den) { 480.dp.toPx() }, fullW)
    val rawX = if (panelAnchor.center.x > scrW / 2f) panelAnchor.right - cardW else panelAnchor.left
    val cardX = if (cardW >= fullW) with(den) { 12.dp.toPx() }
    else rawX.coerceIn(with(den) { 8.dp.toPx() }, (scrW - cardW - with(den) { 8.dp.toPx() }).coerceAtLeast(0f))
    val pageH = (rootBottom - rootTop).toFloat()
    val placeAbove = pageH > 0f && (panelAnchor.top - rootTop) > pageH * 0.4f
    val gapPx = with(den) { 6.dp.toPx() }
    val maxPad = (pageH - with(den) { 8.dp.toPx() }).coerceAtLeast(0f)
    val padBottomPx = if (placeAbove) (rootBottom - panelAnchor.top + gapPx).coerceIn(0f, maxPad) else 0f
    val padTopPx = if (placeAbove) 0f else (panelAnchor.bottom - rootTop + gapPx).coerceIn(0f, maxPad)
    CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
        if (panelOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = inputDp)
                    .tap { panel = InfoPanel.None }
            )
        }
        val personaSheet = panel == InfoPanel.Persona
        AnimatedVisibility(
            visible = panelOpen,
            modifier = if (personaSheet) {
                Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(bottom = inputDp)
            } else {
                Modifier
                    .align(if (placeAbove) Alignment.BottomStart else Alignment.TopStart)
                    .padding(top = with(den) { padTopPx.toDp() }, bottom = with(den) { padBottomPx.toDp() })
                    .offset { IntOffset(cardX.roundToInt(), 0) }
                    .width(with(den) { cardW.toDp() })
            },
            enter = if (personaSheet) fadeIn(tween(110)) + slideInVertically(tween(240)) { it }
            else fadeIn(tween(90)) + slideInVertically(tween(150)) { it / 2 },
            exit = if (personaSheet) fadeOut(tween(90)) + slideOutVertically(tween(180)) { it }
            else fadeOut(tween(80)) + slideOutVertically(tween(120)) { it / 2 }
        ) {
            when (panel) {
                InfoPanel.Mode -> ModeCard(onClose = { panel = InfoPanel.None })
                InfoPanel.Attach -> AttachPanel(
                    onClose = { panel = InfoPanel.None },
                    onPickImage = {
                        panel = InfoPanel.None
                        pickImgs.launch("image/*")
                    },
                    onPickFile = { kind, mime ->
                        panel = InfoPanel.None
                        attachKind = kind
                        pickFile.launch(arrayOf(mime))
                    },
                    onSkill = { panel = InfoPanel.Skill },
                    onTag = { panel = InfoPanel.Tag }
                )
                InfoPanel.Tag -> TagPanel(
                    onClose = { panel = InfoPanel.None },
                    onInsert = { txt ->
                        panel = InfoPanel.None
                        input = if (input.isBlank()) txt else "$input\n$txt"
                    }
                )
                InfoPanel.Skill -> SkillPanel(
                    onClose = { panel = InfoPanel.None },
                    onInsert = { txt ->
                        panel = InfoPanel.None
                        input = if (input.isBlank()) txt else "$input\n$txt"
                    }
                )
                InfoPanel.Model -> ModelPanel(
                    onClose = { panel = InfoPanel.None },
                    onOpenSettings = {
                        panel = InfoPanel.None
                        openModelCfg()
                    }
                )
                InfoPanel.Persona -> PersonaPanel(
                    onClose = { panel = InfoPanel.None },
                    onManage = {
                        panel = InfoPanel.None
                        onOpenSettings(3)
                    }
                )
                InfoPanel.Cfg -> CfgPanel(onClose = { panel = InfoPanel.None })
                InfoPanel.None -> Unit
            }
        }
    }

    // Re-read the live instance every frame: the captured one stopped growing the moment the
    // dialog opened, so streaming arguments would freeze at whatever they were on tap
    val liveRun = runDetail?.let { old -> Agent.runningTools.firstOrNull { it.seq == old.seq } }
    // The dialog belongs to a live call: once the call finishes its entry vanishes, so drop the
    // stale selection here instead of keeping the overlay (and its full-screen blur) open
    LaunchedEffect(liveRun, runDetail) {
        if (runDetail != null && liveRun == null) runDetail = null
    }
    HostInOverlay(
        detail != null || menuFor != null || promptReq != null || fullInput ||
            sumMenu != null || sumNote || b.ai.device.sys.a11y.A11y.needPerm.value || ImgView.path.value != null ||
            petIntro || copyPartFor != null || MediaView.path.value != null ||
            liveRun != null
    ) {
        val d = detail
        val mn = menuFor
        val sm = sumMenu
        val pr = promptReq
        val img = ImgView.path.value
        val clip = MediaView.path.value
        when {
            // The running call is the most urgent thing on screen, draw it above the rest
            liveRun != null -> RunningToolDialog(liveRun) { runDetail = null }
            img != null -> ImgViewerDialog(img) { ImgView.close() }
            clip != null -> MediaViewerDialog(clip) { MediaView.close() }
            petIntro -> ModelIntroDialog(
                onClose = {
                    Cfg.petModelTip = true
                    Cfg.petSeen = b.ai.net.api.update.Update.clientCode()
                    petIntro = false
                }
            )
            b.ai.device.sys.a11y.A11y.needPerm.value -> A11yPermDialog { b.ai.device.sys.a11y.A11y.permHandled() }
            fullInput -> FullInputDialog(
                value = input,
                onChange = { v -> input = v },
                onFile = { p -> pendingFiles = pendingFiles + p },
                images = pendingImgs,
                files = pendingFiles,
                onRemoveImage = { p ->
                    pendingImgs = pendingImgs - p
                    Images.delete(p)
                },
                onRemoveFile = { p ->
                    pendingFiles = pendingFiles - p
                    if (p.startsWith(Pastes.dir().absolutePath)) Pastes.forget(p)
                },
                canSend = !Agent.busy &&
                    (input.isNotBlank() || pendingImgs.isNotEmpty() || pendingFiles.isNotEmpty()),
                onClose = { fullInput = false },
                onSend = {
                    val t = input.trim()
                    val imgs = pendingImgs
                    val fs = pendingFiles
                    if (t.isNotEmpty() || imgs.isNotEmpty() || fs.isNotEmpty()) {
                        input = ""
                        pendingImgs = emptyList()
                        pendingFiles = emptyList()
                        hint = hintWords.random()
                        fullInput = false
                        val fallback = when {
                            imgs.isNotEmpty() -> ctx.getString(R.string.cs_see_images)
                            else -> ctx.getString(R.string.cs_see_files)
                        }
                        val eid = editFor
                        editFor = null
                        if (eid != null) Agent.editResend(eid, if (t.isEmpty()) fallback else t, imgs, fs)
                        else Agent.send(if (t.isEmpty()) fallback else t, imgs, fs)
                    }
                }
            )
            d != null -> ToolDetailDialog(
                d,
                onClose = { detail = null },
                onFeedback = {
                    detail = null
                    onOpenFeedback()
                },
                onJump = { j ->
                    detail = null
                    // Same handwritten jump the star sheet uses: land before switching
                    // sessions, so the list has a target the moment the new branch arrives
                    Agent.openSessionAt(j.sessionId.ifBlank { Agent.sessionId.orEmpty() }, j.id)
                }
            )
            sm != null -> SummaryMenuDialog(
                onRegen = {
                    Agent.recompact()
                    sumMenu = null
                },
                onRegenNote = {
                    sumNote = true
                    sumMenu = null
                },
                onCopy = {
                    copyText(ctx, sm.content.replace(Regex("""\[\[upto:\d+]]"""), "").trim())
                    sumMenu = null
                },
                onClose = { sumMenu = null }
            )
            sumNote -> PromptDialog(
                title = stringResource(R.string.cs_sum_note),
                hint = stringResource(R.string.cs_sum_note_hint),
                initial = "",
                confirm = stringResource(R.string.cs_sum_note_confirm),
                onClose = { sumNote = false },
                onConfirm = { text ->
                    sumNote = false
                    Agent.recompact(text)
                }
            )
            mn != null -> MsgMenuDialog(
                m = mn,
                onEdit = {
                    menuFor = null
                    editFor = mn.id
                    input = mn.content
                    pendingImgs = mn.images
                    pendingFiles = mn.files
                    hint = hintWords.random()
                    kbCtl?.show()
                },
                onRegen = {
                    Agent.regenerate(mn.id)
                    menuFor = null
                },
                onRegenWith = {
                    promptReq = PromptReq(mn, false)
                    menuFor = null
                },
                onCopy = {
                    copyText(ctx, mn.content)
                    menuFor = null
                },
                onCopyPart = {
                    copyPartFor = mn
                    menuFor = null
                },
                onStar = {
                    Agent.toggleStar(mn, !mn.starred)
                    menuFor = null
                },
                onSpeak = {
                    Speak.say(mn.content, true)
                    menuFor = null
                },
                onDelete = {
                    Agent.deleteMessage(mn)
                    menuFor = null
                },
                onClose = { menuFor = null }
            )
            copyPartFor != null -> MessageTextSheet(
                m = copyPartFor!!,
                onCopyAll = {
                    copyText(ctx, copyPartFor!!.content)
                    copyPartFor = null
                },
                onClose = { copyPartFor = null }
            )
            pr != null -> PromptDialog(
                title = if (pr.edit) stringResource(R.string.cs_edit_resend) else stringResource(R.string.cs_regen_hint),
                hint = if (pr.edit) stringResource(R.string.cs_edit_desc) else stringResource(R.string.cs_regen_hint_desc),
                initial = if (pr.edit) pr.m.content else "",
                confirm = if (pr.edit) stringResource(R.string.cs_send) else stringResource(R.string.cs_regen),
                onClose = { promptReq = null },
                onConfirm = { text ->
                    promptReq = null
                    if (pr.edit) Agent.editResend(pr.m.id, text, pr.m.images, pr.m.files) else Agent.regenerate(pr.m.id, text)
                }
            )
        }
    }
    if (ctxOpen) {
        Box(Modifier.fillMaxSize().tap { ctxOpen = false })
        CtxCard(cst[0], Cfg.ctxTokenBudget, cst[1], cst[2], ctxRingX, ctxRingY)
    }
        EdgeGlow(glow.value)
        CompositionLocalProvider(LocalTopLayer provides topLayer) {
            TopLayer {
                if (chatBackdrop != null) {
                    GlassTransformPopup(
                        show = showPersona,
                        onDismissRequest = { showPersona = false },
                        anchor = personaAnchor,
                        backdrop = chatBackdrop,
                        gap = 8.dp,
                        sizing = GlassPopupSizing(maxHeight = 420.dp),
                        anchorContent = {
                            val role = Personas.current()
                            Text(
                                role?.let { Personas.displayName(it) }?.takeIf { it.isNotBlank() }
                                    ?: stringResource(R.string.cs_default_persona),
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1
                            )
                        }
                    ) {
                        if (showPersona) PersonaListBody { showPersona = false }
                    }
                } else {
                    PlainPopup(show = showPersona, onDismiss = { showPersona = false }) {
                        PersonaListBody { showPersona = false }
                    }
                }
            }
        }
        TopLayerHost(state = topLayer)
        PetInApp(Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 96.dp))
    }
    }//根内容层
}
@Composable
private fun RunStatusLine(modifier: Modifier = Modifier) {
    if (!Agent.busy || Agent.status.isBlank()) return
    var tick by remember { mutableStateOf(0L) }
    LaunchedEffect(Agent.busy, Agent.busySince) {
        while (Agent.busy && Agent.busySince > 0L) {
            tick = System.currentTimeMillis()
            kotlinx.coroutines.delay(500)
        }
        tick = 0L
    }
    val el = if (Agent.busySince > 0L && tick > 0L) {
        ((tick - Agent.busySince) / 1000L).coerceAtLeast(0L)
    } else 0L
    val live = buildString {
        append(Agent.status)
        if (el > 0) append(" \u00b7 ${el}s")
        if (Agent.streamText.isNotEmpty()) append(" \u00b7 " + stringResource(R.string.cs_chars_unit, Agent.streamText.length))
    }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            live,
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}//运行状态行（无停止按钮）

@Composable
private fun RetryCard() {
    val info = Agent.retry ?: return
    val ctx = LocalContext.current
    val running = info.phase == RetryInfo.PHASE_RUNNING
    var open by remember { mutableStateOf(false) }
    // Only a recovered turn auto clears: a failure card stays so the detail can be opened until
    // the next run replaces it; the success card is a toast-like confirmation
    LaunchedEffect(info.phase) {
        if (info.phase == RetryInfo.PHASE_OK) {
            delay(6000)
            Agent.clearRetry()
        }
    }
    val tint = when (info.phase) {
        RetryInfo.PHASE_OK -> OkGreen
        RetryInfo.PHASE_FAIL -> DangerRed
        RetryInfo.PHASE_ABORT -> TextSecondary
        else -> AccentBlue
    }
    val tintSoft = when (info.phase) {
        RetryInfo.PHASE_OK -> OkGreen.copy(alpha = 0.14f)
        RetryInfo.PHASE_FAIL -> DangerRedSoft
        RetryInfo.PHASE_ABORT -> SurfaceMuted
        else -> AccentBlueSoft
    }
    val title = when (info.phase) {
        RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok)
        RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail)
        RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort)
        else -> stringResource(R.string.cs_retry_t)
    }
    val line = when (info.phase) {
        RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok_n, info.nth)
        RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail_n, info.nth)
        RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort_n, info.nth)
        else -> stringResource(R.string.cs_retry_nth, info.nth, info.total)
    }
    val code = if (info.code == Cfg.RETRY_NET) stringResource(R.string.cs_retry_net)
    else stringResource(R.string.cs_retry_code, info.code)
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = if (Cfg.showAvatar) 34.dp else 0.dp)
            .liquidBg(bubbleShape(12.dp))
            .border(1.dp, BorderGray, bubbleShape(12.dp))
            .tap { open = true }
            .padding(horizontal = bubblePadH(10.dp), vertical = bubblePadV(10.dp))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(22.dp)
                    .liquidBg(RoundedCornerShape(7.dp), tint = tintSoft),
                contentAlignment = Alignment.Center
            ) {
                when (info.phase) {
                    RetryInfo.PHASE_RUNNING -> CircularProgressIndicator(
                        modifier = Modifier.size(12.dp),
                        strokeWidth = 1.6.dp,
                        color = AccentBlue
                    )
                    RetryInfo.PHASE_OK -> IcTick(OkGreen, side = 11.dp, stroke = 1.8.dp)
                    else -> IcClose(tint, side = 11.dp, stroke = 1.7.dp)
                }
            }
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    title,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = if (running) TextPrimary else tint,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    line,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(8.dp))
            if (running) {
                Text(
                    stringResource(R.string.cs_cancel),
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier = Modifier
                        .tap { Agent.cancelRetry() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            } else {
                Text(code, fontSize = 10.sp, color = tint)
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cs_retry_view), fontSize = 10.sp, color = AccentBlue)
            }
        }
        if (info.detail.isNotBlank()) {
            Spacer(Modifier.height(4.dp))
            Text(
                info.detail,
                fontSize = 10.sp,
                color = TextSecondary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
    HostInOverlay(open) {
        if (open) {
            RetryDetailDialog(
                info = info,
                onCopy = { copyText(ctx, retryCopyText(info)) },
                onClose = { open = false }
            )
        }
    }
}

/** Plain text payload copied from the retry detail dialog: status, code and the raw error. */
private fun retryCopyText(info: RetryInfo): String = buildString {
    append(info.phase).append('\n')
    append(if (info.code == Cfg.RETRY_NET) "network" else "HTTP " + info.code).append('\n')
    append(info.detail.ifBlank { "-" })
}

@Composable
private fun RetryDetailDialog(info: RetryInfo, onCopy: () -> Unit, onClose: () -> Unit) {
    val tint = when (info.phase) {
        RetryInfo.PHASE_OK -> OkGreen
        RetryInfo.PHASE_FAIL -> DangerRed
        RetryInfo.PHASE_ABORT -> TextSecondary
        else -> AccentBlue
    }
    val title = when (info.phase) {
        RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok)
        RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail)
        RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort)
        else -> stringResource(R.string.cs_retry_t)
    }
    val line = when (info.phase) {
        RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok_n, info.nth)
        RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail_n, info.nth)
        RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort_n, info.nth)
        else -> stringResource(R.string.cs_retry_nth, info.nth, info.total)
    }
    val code = if (info.code == Cfg.RETRY_NET) stringResource(R.string.cs_retry_net)
    else stringResource(R.string.cs_retry_code, info.code)
    ScrimCard(onDismiss = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.cs_retry_detail_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f)
            )
            Text(
                stringResource(R.string.cs_retry_copy),
                fontSize = 12.sp,
                color = AccentBlue,
                modifier = Modifier
                    .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                    .tap { onCopy() }
                    .padding(horizontal = 10.dp, vertical = 6.dp)
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.cs_retry_close),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier.tap { onClose() }.padding(horizontal = 6.dp, vertical = 6.dp)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$title · $line", fontSize = 11.sp, color = tint)
            Spacer(Modifier.weight(1f))
            Text(code, fontSize = 11.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(8.dp))
        Column(Modifier.fillMaxWidth().heightIn(max = 360.dp).verticalScroll(glassScrollState())) {
            SelectionContainer {
                Text(
                    info.detail.ifBlank { stringResource(R.string.cs_retry_empty) },
                    fontSize = 12.sp,
                    lineHeight = 19.sp,
                    color = TextPrimary
                )
            }
        }
    }
}
@Composable
private fun PersonaListBody(onPicked: () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .heightIn(max = 400.dp)
            .verticalScroll(rememberScrollState())
    ) {
        PersonaRow("", stringResource(R.string.cs_default_persona), Cfg.personaId.isBlank()) {
            Agent.setPersona("")
            onPicked()
        }
        Personas.list.forEach { p ->
            PersonaRow(
                avatar = p.avatar,
                name = Personas.displayName(p).ifBlank { stringResource(R.string.cs_persona_unnamed) },
                selected = Cfg.personaId == p.id
            ) {
                Agent.setPersona(p.id)
                onPicked()
            }
        }
    }
}

@Composable
private fun PersonaRow(avatar: String, name: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 3.dp)
            .liquidBg(
                RoundedCornerShape(12.dp),
                tint = if (selected) AccentBlueSoft else SurfaceMuted,
                gate = 0.dp
            )
            .then(
                if (selected) Modifier.border(1.dp, AccentBlue, RoundedCornerShape(12.dp)) else Modifier
            )
            .tap { onClick() }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AvatarView(avatar, 26.dp, TextSecondary)
        Spacer(Modifier.width(10.dp))
        Text(
            name,
            fontSize = 14.sp,
            color = TextPrimary,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (selected) Text("✓", fontSize = 14.sp, color = AccentBlue)
    }
}

@Composable
private fun Modifier.branchReveal(hit: Boolean): Modifier {
    val fade = remember { Animatable(1f) }
    val rise = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    LaunchedEffect(Agent.branchFlashTick) {
        if (!hit || Agent.branchFlashTaken >= Agent.branchFlashTick) return@LaunchedEffect
        Agent.branchFlashTaken = Agent.branchFlashTick
        fade.snapTo(0.25f)
        rise.snapTo(9f)
        launch { fade.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }
        launch { rise.animateTo(0f, tween(200, easing = FastOutSlowInEasing)) }
    }
    return graphicsLayer {
        alpha = fade.value
        translationY = rise.value * density
    }
}
internal fun jumpPillText(round: List<ChatMsg>): String {
    val user = round.firstOrNull { it.role == "user" }?.content.orEmpty()
    val ai = round.firstOrNull { it.role == "assistant" }?.content.orEmpty()
    val raw = when (Cfg.scrollJumpText) {
        0 -> jumpFirstLine(user)
        1 -> jumpFirstSentence(ai)
        else -> listOf(jumpFirstLine(user), jumpFirstSentence(ai))
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    val text = raw.replace("\n", " ").trim()
    if (text.isBlank()) return "..."
    if (!Cfg.scrollJumpClip) return text
    val n = Cfg.scrollJumpChars
    return if (text.length > n) text.take(n) + "..." else text
}

// Scroll keys may appear only when the list is away from the bottom and the user is in control:
// while auto-follow is on, the list re-pins itself, so a transient canScrollForward is not a signal
internal fun jumpKeyWanted(atBottom: Boolean, follow: Boolean): Boolean = !atBottom && !follow

// Scroll capture policy helpers used by the LocalScrollCaptureInProgress branches in ChatScreen.
// The list auto-pages when it reaches the top; while capturing that would keep growing forever.
internal fun captureAutoPage(index: Int, offset: Int, head: Int, capturing: Boolean): Boolean =
    !capturing && index == 0 && offset == 0 && head > 0

// Continuous scroll phase in item units. Within the first visible item it is offset / size and it
// lands on the next integer at an item boundary, so it never jumps between adjacent capture frames.
internal fun capturePhaseOf(index: Int, offset: Int, size: Int): Float =
    index + (offset.toFloat() / size.coerceAtLeast(1)).coerceIn(0f, 1f)

// Virtual pixel shift derived from the phase; one gradient period spans about three screens of
// items, enough for the mirrored tile to read as a slow gradient rather than a repeated pattern.
internal fun captureGradientShift(phase: Float, height: Float): Float = phase * height / 3f

// Read the current scroll phase from the list state; used by the draw lambdas during capture.
private fun LazyListState.capturePhase(): Float {
    val first = layoutInfo.visibleItemsInfo.firstOrNull() ?: return 0f
    return capturePhaseOf(first.index, firstVisibleItemScrollOffset, first.size)
}

private fun jumpFirstLine(body: String): String =
    body.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()

private fun jumpFirstSentence(body: String): String {
    val line = jumpFirstLine(body)
    if (line.isBlank()) return ""
    val cut = line.indexOfFirst { it == '。' || it == '！' || it == '？' || it == '；' || it == '.' || it == '!' || it == '?' }
    return if (cut >= 0) line.substring(0, cut + 1) else line
}