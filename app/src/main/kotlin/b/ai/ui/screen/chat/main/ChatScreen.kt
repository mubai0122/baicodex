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

import android.app.Activity
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.pointer.changedToDown
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalScrollCaptureInProgress
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import b.ai.App
import b.ai.BuildConfig
import b.ai.R
import b.ai.agent.persona.Personas
import b.ai.agent.run.Agent
import b.ai.agent.run.aux.ask.AskInbox
import b.ai.agent.run.aux.RetryInfo
import b.ai.agent.run.RunningTool
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Drafts
import b.ai.core.data.db.Repo
import b.ai.core.data.io.store.Attach
import b.ai.core.data.io.store.Pastes
import b.ai.core.data.profile.Profiles
import b.ai.core.media.img.Images
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.opt.PrivMode
import b.ai.core.model.voice.asr.Speak
import b.ai.core.model.voice.Voice
import b.ai.net.api.llm.text
import b.ai.ui.app.AgentAppTheme
import b.ai.ui.app.theme.AppearanceSettings
import b.ai.ui.app.theme.AppearanceThemeMode
import b.ai.ui.app.theme.LocalTopLayer
import b.ai.ui.app.TopLayer
import b.ai.ui.app.TopLayerHost
import b.ai.ui.app.TopLayerState
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.HiRefresh
import b.ai.ui.HiRefreshIdleTag
import b.ai.ui.HiRefreshTag
import b.ai.ui.glass.panel.LocalChatGlassBackdrop
import b.ai.ui.glass.fx.LocalPageBackdrop
import b.ai.ui.glass.fx.ProvideCardBackdrop
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.fx.capturePageBgBackdrop
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassLazyListState
import b.ai.ui.glass.fx.glassPageLayer
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.glass.fx.rememberPageBgBackdrop
import b.ai.ui.input.AttachPanel
import b.ai.ui.input.CfgPanel
import b.ai.ui.input.ModelPanel
import b.ai.ui.input.SkillPanel
import b.ai.ui.input.TagPanel
import b.ai.ui.overlay.ime.Ime
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.miuix.ChatTopBarBackdrop
import b.ai.ui.screen.chat.miuix.captureChatBackdrop
import b.ai.ui.screen.chat.miuix.rememberChatBackdrop
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.screen.pet.ModelIntroDialog
import b.ai.ui.screen.pet.PetInApp
import b.ai.ui.screen.settings.agent.dev.IntentInbox
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.core.sePage
import b.ai.ui.screen.settings.perm.a11y.A11yPermDialog
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.AvatarView
import b.ai.ui.widget.kit.EdgeGlow
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.view.media.ImgView
import b.ai.ui.widget.view.media.ImgViewerDialog
import b.ai.ui.widget.view.media.ImgPagerDialog
import b.ai.ui.widget.view.media.MediaAttach
import b.ai.ui.widget.view.media.MediaView
import b.ai.ui.widget.view.media.MediaViewerDialog
import b.ai.ui.widget.kit.dlg.PinVerifyDialog
import b.ai.ui.widget.kit.dlg.PlainPopup
import b.ai.ui.widget.kit.ScrollDownButton
import b.ai.ui.widget.kit.ScrollJumpPanel
import b.ai.ui.widget.kit.ScrollJumpPill
import b.ai.ui.widget.kit.ScrollUpKeySlot
import b.ai.ui.widget.base.Tag
import b.ai.ui.widget.base.tap
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import java.io.File
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.sample
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.LayerBackdrop
import top.yukonga.miuix.kmp.blur.layerBackdrop as miuixLayerBackdrop
import top.yukonga.miuix.kmp.blur.rememberLayerBackdrop as rememberMiuixBackdrop
import top.yukonga.miuix.kmp.glass.GlassPopupSizing
import top.yukonga.miuix.kmp.glass.GlassTransformPopup
import top.yukonga.miuix.kmp.glass.rememberGlassPopupAnchor
import b.ai.ui.screen.chat.main.bar.EmptyState
import b.ai.ui.screen.chat.main.bar.FindPopupMaxHeight
import b.ai.ui.screen.chat.main.bar.FindPopupWidth
import b.ai.ui.screen.chat.main.bar.MenuPage
import b.ai.ui.screen.chat.main.bar.MenuRowState
import b.ai.ui.screen.chat.main.bar.MenuRowsMaxHeightDp
import b.ai.ui.screen.chat.main.bar.PermPopupMaxHeight
import b.ai.ui.screen.chat.main.bar.PermPopupWidth
import b.ai.ui.screen.chat.main.bar.PersonaPanel
import b.ai.ui.screen.chat.main.bar.TopBar
import b.ai.ui.screen.chat.main.bar.TopBarMenuAction
import b.ai.ui.screen.chat.main.bar.TopBarMenuAnchorGlyph
import b.ai.ui.screen.chat.main.bar.TopBarMenuPages
import b.ai.ui.screen.chat.main.bar.topBarMenuActionOf
import b.ai.ui.screen.chat.main.bar.topBarShowsTempNote
import b.ai.ui.screen.chat.main.input.CtxCard
import b.ai.ui.screen.chat.main.input.FullInputDialog
import b.ai.ui.screen.chat.main.input.InputBar
import b.ai.ui.screen.chat.main.input.QueueBar
import b.ai.ui.screen.chat.main.input.ROUND_PAGE
import b.ai.ui.screen.chat.main.input.RunningCard
import b.ai.ui.screen.chat.main.input.RunningToolDialog
import b.ai.ui.screen.chat.main.input.StreamingMsg
import b.ai.ui.screen.chat.main.input.captureIntent
import b.ai.ui.screen.chat.main.input.ctxStat
import b.ai.ui.screen.chat.main.input.hasCameraApp
import b.ai.ui.screen.chat.main.menu.ChatIntentInbox
import b.ai.ui.screen.chat.main.menu.LockSetDialog
import b.ai.ui.screen.chat.main.menu.LockVerifyDialog
import b.ai.ui.screen.chat.main.menu.PrivPickDialog
import b.ai.ui.screen.chat.main.menu.PrivVaultDialog
import b.ai.ui.screen.chat.main.menu.SessionShortcut

// Everything the draft store needs from the screen in one comparable key, so the autosave flow can
// tell a real change from an unrelated recomposition without reading the text during composition
private data class DraftsKey(
    val sid: String?,
    val ready: Boolean,
    val text: String,
    val imgs: List<String>,
    val files: List<String>,
    val edit: Long?,
)

internal fun hintPool(ctx: Context): List<String> {
    val custom = Cfg.hintText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    return custom.ifEmpty { listOf(ctx.getString(R.string.cs_hint)) }
}

@Composable
fun ChatScreen(
    onOpenDrawer: () -> Unit,
    onOpenSettings: (Int) -> Unit = {},
    onOpenWorkspace: () -> Unit = {},
    onOpenTerminal: () -> Unit = {},
    onOpenFeedback: () -> Unit = {},
) {
    val ctx = LocalContext.current
    // The draft lives in a State holder so the composer subscribes to it alone, reading the value
    // straight inside this screen body would recompose the chat list on every keystroke
    val inputHolder = remember { mutableStateOf("") }
    var input by inputHolder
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
    var showMenu by remember { mutableStateOf(false) }

    var menuPage by remember { mutableStateOf(MenuPage.Rows) }
    val menuAnchor = rememberGlassPopupAnchor()

    var lockSetFor by remember { mutableStateOf<String?>(null) }
    var rootTop by remember { mutableIntStateOf(0) }
    var rootBottom by remember { mutableIntStateOf(0) }
    var rootLeft by remember { mutableIntStateOf(0) }
    var rootRight by remember { mutableIntStateOf(0) }
    var inputH by remember { mutableIntStateOf(0) }
    var inputTopY by remember { mutableIntStateOf(0) }
    var inputCardRect by remember { mutableStateOf(Rect.Zero) }
    val imeLift = remember { Animatable(0f) }
    var bottomGapPx by remember { mutableIntStateOf(0) }

    val imeTrack = remember { b.ai.ui.overlay.ime.ImeTrack() }
    val drawerShiftPx = b.ai.ui.overlay.drawer.LocalDrawerShift.current
    val rootView = androidx.compose.ui.platform.LocalView.current
    var winNavPx by remember { mutableIntStateOf(0) }
    val diagCtx = androidx.compose.ui.platform.LocalContext.current
    val diagFile = remember(diagCtx) { java.io.File(diagCtx.cacheDir, "chatview.log") }
    val diag = remember(diagFile) { b.ai.ui.screen.chat.main.input.DiagLog(diagFile) }

    val imeFollow = remember { b.ai.ui.overlay.ime.ImeFollow() }
    LaunchedEffect(Unit) {
        snapshotFlow { Ime.inset }
            .collect { px ->
                diag.line("ime.inset=$px fallback=${Ime.fallback}")
                imeTrack.rawPx = px
                imeTrack.settled = false
                val target = (px - bottomGapPx).coerceAtLeast(0).toFloat()
                if (imeFollow.snap(px, Ime.fallback, rootView.height)) imeLift.snapTo(target)
                else
                    imeLift.animateTo(
                        target,
                        tween(if (px > 0) 300 else 220, easing = LinearOutSlowInEasing),
                    )
                imeTrack.settled = true

                imeTrack.settleTick++
            }
    }
    var imeLayoutPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        snapshotFlow { Ime.inset }
            .collectLatest { px ->
                if (px == imeLayoutPx) return@collectLatest
                delay(380)
                imeLayoutPx = px
                diag.line("settle imeLayout=$px")
            }
    }
    var topBarH by remember { mutableIntStateOf(0) }
    val chatBackdrop = rememberChatBackdrop()

    val chatGlassBackdrop = rememberMiuixBackdrop { drawContent() }
    val topLayer = remember { TopLayerState() }
    // The top bar and its buttons live inside the layer node that captures this backdrop, so the
    // layer records the page background only and can never walk into its own subtree
    val glassBtnBackdrop: LayerBackdrop? = rememberPageBgBackdrop()
    var attachKind by remember { mutableStateOf(ctx.getString(R.string.cs_attach)) }
    var pendingImgs by remember { mutableStateOf<List<String>>(emptyList()) }
    var pendingFiles by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        snapshotFlow { MediaAttach.want.value }
            .collect { p ->
                if (p == null) return@collect

                val img =
                    p.substringAfterLast('.', "").lowercase() in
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
        withContext(Dispatchers.IO) {
            Drafts.sweep()
            Drafts.load(sid)
        }
            .also { d ->
                input = d.text
                pendingImgs = d.images
                pendingFiles = d.files
                editFor = d.editId.takeIf { id -> id != 0L && Agent.messages.any { it.id == id } }
            }
        draftReady = true
    }
    // The draft key is observed inside a snapshot flow, so keying an effect on the text itself would
    // read it during composition and recompose the whole screen on every keystroke
    LaunchedEffect(Unit) {
        snapshotFlow {
                DraftsKey(
                    sid = Agent.sessionId,
                    ready = draftReady,
                    text = inputHolder.value,
                    imgs = pendingImgs,
                    files = pendingFiles,
                    edit = editFor,
                )
            }
            .collectLatest { k ->
                val sid = k.sid ?: return@collectLatest
                if (!k.ready) return@collectLatest
                delay(800)
                // A big draft is megabytes of JSON, saving it on the main thread stalls typing
                withContext(Dispatchers.IO) {
                    Drafts.save(sid, k.text, k.imgs, k.files, k.edit ?: 0L)
                }
            }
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
    val topPad =
        with(den) {
            (if (topBarH > 0) topBarH else 56.dp.roundToPx() + sbPx).toDp()
        }
    val inputBarDp = with(den) { inputH.toDp() }
    // The input bar pill names the model alone, a config that has not picked one yet falls back
    // to the running model name and then to the pick prompt instead of the vendor name
    val modelLabel =
        Profiles.list.firstOrNull { it.id == Cfg.profileId }?.displayName?.ifBlank { null }
            ?: Cfg.model.ifBlank { stringResource(R.string.cs_pick_model) }
    var cardBottomIdle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(inputCardRect.bottom, rootBottom, winNavPx) {
        if (
            imeTrack.settled &&
                imeTrack.rawPx == 0 &&
                inputCardRect.bottom > 0f &&
                inputCardRect.bottom >= rootBottom * 0.5f
        ) {
            cardBottomIdle = inputCardRect.bottom
            val gap = (rootBottom - inputCardRect.bottom).roundToInt()
            bottomGapPx = if (gap in 0..(rootBottom / 8)) gap else winNavPx
        }
    }
    LaunchedEffect(rootView, imeLayoutPx) {
        if (imeTrack.rawPx != 0) return@LaunchedEffect
        val vi = androidx.core.view.ViewCompat.getRootWindowInsets(rootView)
        val nav =
            vi?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        if (nav != winNavPx) winNavPx = nav
    }
    val listViewportDp =
        with(den) {
            val bottomPx =
                cardBottomIdle.takeIf { it > 0f }
                    ?: inputCardRect.bottom.takeIf { it > 0f }
                    ?: (inputTopY + inputH).takeIf { it > 0 }?.toFloat()
                    ?: rootBottom.toFloat()
            (bottomPx - rootTop).coerceAtLeast(0f).toDp()
        }
    val cardInsetStartDp =
        with(den) {
            (inputCardRect.left - rootLeft).coerceAtLeast(0f).toDp()
        }
    val cardInsetEndDp =
        with(den) {
            (rootRight - inputCardRect.right).coerceAtLeast(0f).toDp()
        }
    val inputRadius = if (Cfg.uiMinimalInput) 20.dp else 24.dp

    if (BuildConfig.DEBUG && diag.enabled)
        LaunchedEffect(imeLayoutPx) {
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
                        "imeLift=${imeLift.value.toInt()} gap=$bottomGapPx\n",
                )
            }
            diag.line(sb.toString())
        }
    val inputGapDp =
        with(den) {
            ((inputTopY + inputH) - inputCardRect.bottom.roundToInt()).coerceAtLeast(0).toDp()
        }
    val bottomSlack = with(den) { 24.dp.roundToPx() }
    val atBottom by
        remember(Agent.sessionId, bottomSlack) {
            derivedStateOf {
                listState.layoutInfo.totalItemsCount == 0 || !listState.canScrollForward
            }
        }
    val capturing = LocalScrollCaptureInProgress.current
    val capturingNow = rememberUpdatedState(capturing)
    var follow by remember(Agent.sessionId) { mutableStateOf(true) }

    // Bumped on every finger down, the think auto scroll counts idle time from it
    var touchTick by remember { mutableIntStateOf(0) }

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

            drawPageBg(
                pageDensity,
                offsetY = -pageTop - captureGradientShift(listState.capturePhase(), full),
                fullHeight = full,
                tileMode = TileMode.Mirror,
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
    val pickImgs =
        rememberLauncherForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            if (uris.isNotEmpty()) {
                scope.launch {
                    val added =
                        withContext(Dispatchers.IO) {
                            uris.mapNotNull { Images.importFrom(ctx, it) }
                        }
                    pendingImgs = pendingImgs + added
                }
            }
        }
    val pickFile =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                scope.launch {
                    val p = withContext(Dispatchers.IO) { Attach.importFrom(ctx, uri) }
                    if (p != null && p !in pendingFiles) pendingFiles = pendingFiles + p
                }
            }
        }

    var shotFile by remember { mutableStateOf<File?>(null) }
    val takePhoto =
        rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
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
                val out =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            Images.importFrom(
                                ctx,
                                FileProvider.getUriForFile(
                                    ctx,
                                    "${ctx.packageName}.fileprovider",
                                    f,
                                ),
                            )
                        }
                            .getOrNull()
                            .also { f.delete() }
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
        val fallback =
            if (imgs.isNotEmpty()) ctx.getString(R.string.cs_see_images)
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

    LaunchedEffect(ChatIntentInbox.session) {
        val sid = ChatIntentInbox.session ?: return@LaunchedEffect
        ChatIntentInbox.session = null
        // The lock gate lives inside Agent.openSession, so a deep link asks for the password too
        Agent.openSession(sid)
    }

    val fill = AskInbox.fill
    LaunchedEffect(fill, draftReady) {
        if (!draftReady) return@LaunchedEffect
        val t = AskInbox.take() ?: return@LaunchedEffect
        input = if (input.isBlank()) t else "$input\n$t"
    }

    LaunchedEffect(Agent.sessionId) {
        if (Agent.focusMsg != null) return@LaunchedEffect
        withFrameNanos {}
        val last = Agent.messages.size - 1
        if (last >= 0) listState.scrollToItem(last, Int.MAX_VALUE / 2)
        follow = true
    }
    LaunchedEffect(Agent.sessionId) {
        var began = false
        snapshotFlow { listState.isScrollInProgress }
            .collect { on ->
                if (on) {
                    follow = false
                    began = true
                } else if (began) {
                    began = false
                    follow = atBottom
                }
            }
    }

    // The follow scroll chases the tail, the think area itself rolls with the eased curve
    LaunchedEffect(Agent.sessionId, follow) {
        if (!follow) return@LaunchedEffect
        snapshotFlow {
                Agent.messages.size * 1_000_000L +
                    Agent.streamText.length +
                    Agent.runningTools.size * 10_000_000L +
                    (Agent.retry?.let { 2_000_000_000L + it.nth } ?: 0L)
            }
            .sample(100)
            .collect {
                if (Agent.focusMsg != null) return@collect
                val n = listState.layoutInfo.totalItemsCount
                if (n > 0) listState.scrollToItem(n - 1, Int.MAX_VALUE / 2)
            }
    }

    // The eased scrolls and the lattice both want the fastest panel mode, it drops once they idle
    LaunchedEffect(Agent.busy, ThinkOpen.count) {
        HiRefresh.hold(HiRefreshTag, Agent.busy || ThinkOpen.count > 0)
    }
    DisposableEffect(Unit) { onDispose { HiRefresh.hold(HiRefreshTag, false) } }

    // An expanded think block settles the chat back to the bottom once the screen is left alone
    LaunchedEffect(Agent.sessionId, ThinkOpen.count, touchTick) {
        if (!thinkIdleScrollWanted(ThinkOpen.count > 0, listState.isScrollInProgress)) {
            return@LaunchedEffect
        }
        delay(ThinkIdleMs)
        if (listState.isScrollInProgress) return@LaunchedEffect
        follow = true
        scope.launch {
            val i = scrollBottomIndex(listState.layoutInfo.totalItemsCount)
            if (i >= 0) {
                HiRefresh.hold(HiRefreshIdleTag, true)
                try {
                    listState.animateScrollToItem(i, ScrollBottomOffset)
                } finally {
                    HiRefresh.hold(HiRefreshIdleTag, false)
                }
            }
        }
    }

    var petIntro by remember { mutableStateOf(!Cfg.petModelTip) }
    val panelOpen = panel != InfoPanel.None
    var jumpOpen by remember(Agent.sessionId) { mutableStateOf(false) }
    val allRounds = remember(Agent.messages) { roundsOf(Agent.messages) }
    val roundOfMsg =
        remember(allRounds) {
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
        }
            .collect { jumpAnchor = it }
    }
    val jumpPills =
        remember(
            allRounds,
            jumpAnchor,
            Cfg.scrollJumpOn,
            Cfg.scrollJumpText,
            Cfg.scrollJumpClip,
            Cfg.scrollJumpChars,
        ) {
            if (!Cfg.scrollJumpOn) emptyList()
            else {
                val rawEnd = if (jumpAnchor == Int.MAX_VALUE) allRounds.size else jumpAnchor + 1
                val end = rawEnd.coerceIn(0, allRounds.size)
                if (end <= 0) emptyList()
                else
                    allRounds.subList(0, end).mapNotNull { r ->
                        val id = r.firstOrNull()?.id ?: return@mapNotNull null
                        ScrollJumpPill(id, jumpPillText(r))
                    }
            }
        }
    val cst = remember(Agent.messages) { ctxStat(Agent.messages) }

    Box(
        Modifier.fillMaxSize()
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        // Any finger down restarts the idle countdown of the think auto scroll
                        awaitPointerEvent().changes.forEach { if (it.changedToDown()) touchTick++ }
                    }
                }
            }
            .onGloballyPositioned {
            val r = it.boundsInRoot()
            rootTop = r.top.roundToInt()
            rootBottom = r.bottom.roundToInt()
            rootLeft = r.left.roundToInt()
            rootRight = r.right.roundToInt()
        },
    ) {
        Box(
            Modifier.fillMaxSize()
                .layerBackdrop(cardBackdrop)
                .miuixLayerBackdrop(chatGlassBackdrop)
                .drawBehind {
                    if (capturingNow.value) {
                        val h = size.height
                        drawPageBg(
                            pageDensity,
                            offsetY = -captureGradientShift(listState.capturePhase(), h),
                            fullHeight = h,
                            tileMode = TileMode.Mirror,
                        )
                    } else {
                        drawPageBg(pageDensity)
                    }
                },
        )
        ProvideCardBackdrop(cardBackdrop) {
            Column(
                Modifier.fillMaxSize()
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
                    )
                    .glassPageLayer(pageBackdrop)
                    .captureChatBackdrop(chatBackdrop)
                    .capturePageBgBackdrop(glassBtnBackdrop),
            ) {
                BackHandler(enabled = panelOpen) {
                    panel = InfoPanel.None
                }
                Box(
                    Modifier.weight(1f)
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
                            },
                        ),
                ) {
                    if (Agent.messages.isEmpty() && !panelOpen) {
                        EmptyState(
                            modifier = Modifier.fillMaxSize().padding(bottom = inputBarDp),
                            onPick = { input = it },
                        )
                    } else if (Agent.messages.isNotEmpty()) {
                        var shown by remember(Agent.sessionId) { mutableIntStateOf(ROUND_PAGE) }
                        val rounds = allRounds
                        val sums =
                            remember(Agent.messages) {
                                Agent.messages.filter { it.role == "summary" }
                            }
                        val head = (rounds.size - shown).coerceAtLeast(0)
                        val whole = Cfg.chatCardStyle == 1

                        val flat =
                            remember(rounds, head) {
                                if (head == 0) rounds.flatten() else rounds.drop(head).flatten()
                            }
                        val rows = remember(flat, Cfg.toolFold) { foldToolRuns(flat, Cfg.toolFold) }
                        val visRounds =
                            remember(rounds, head) {
                                if (head == 0) rounds else rounds.drop(head)
                            }
                        val headAvatarIds =
                            remember(visRounds, Cfg.chatCardStyle) {
                                if (Cfg.chatCardStyle != 2) emptySet<Long>()
                                else
                                    visRounds.mapNotNullTo(HashSet()) { r ->
                                        r.firstOrNull {
                                                it.role != "user" &&
                                                    it.role != "tool" &&
                                                    it.role != "summary" &&
                                                    !isToolCarrier(it)
                                            }
                                            ?.id
                                    }
                            }
                        LaunchedEffect(Agent.sessionId, head) {
                            snapshotFlow {
                                listState.firstVisibleItemIndex to
                                    listState.firstVisibleItemScrollOffset
                            }
                                .collect { (i, off) ->
                                    if (captureAutoPage(i, off, head, capturingNow.value))
                                        shown += ROUND_PAGE
                                }
                        }
                        LaunchedEffect(Agent.sessionId, Agent.focusMsg, head, whole) {
                            val fid = Agent.focusMsg ?: return@LaunchedEffect
                            if (Agent.messages.none { it.id == fid }) {
                                Agent.clearFocusMsg()
                                return@LaunchedEffect
                            }
                            val reachable =
                                if (whole) visRounds.any { r -> r.any { it.id == fid } }
                                else rows.any { r -> r.msgs.any { it.id == fid } }
                            if (!reachable) {
                                if (head > 0) shown += ROUND_PAGE else Agent.clearFocusMsg()
                                return@LaunchedEffect
                            }
                            withFrameNanos {}
                            val idx =
                                if (whole) visRounds.indexOfFirst { r -> r.any { it.id == fid } }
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
                            Modifier.fillMaxWidth()
                                .height(listViewportDp)
                                .padding(start = cardInsetStartDp, end = cardInsetEndDp)
                                .clip(
                                    RoundedCornerShape(
                                        bottomStart = inputRadius,
                                        bottomEnd = inputRadius,
                                    ),
                                ),
                        ) {
                            CompositionLocalProvider(
                                LocalChatGlassBackdrop provides chatGlassBackdrop,
                            ) {
                                LazyColumn(
                                    modifier =
                                        Modifier.fillMaxSize().graphicsLayer {
                                            alpha = newFx.value
                                            scaleX = newFxScale.value
                                            scaleY = newFxScale.value
                                            transformOrigin = TransformOrigin.Center
                                        },
                                    state = listState,
                                    contentPadding =
                                        PaddingValues(
                                            start = 14.dp,
                                            end = 14.dp,
                                            top = topPad + 4.dp,
                                            bottom =
                                                14.dp +
                                                    if (capturingNow.value) 0.dp
                                                    else
                                                        inputBarDp +
                                                            with(den) {
                                                                (imeLayoutPx - bottomGapPx)
                                                                    .coerceIn(
                                                                        0,
                                                                        (rootBottom - rootTop)
                                                                            .coerceAtLeast(0),
                                                                    )
                                                                    .toDp()
                                                            },
                                        ),
                                    verticalArrangement =
                                        Arrangement.spacedBy(
                                            if (Cfg.chatCardStyle == 2) 12.dp else 8.dp,
                                        ),
                                ) {
                                    items(sums, key = { "sum" + it.id }) { m ->
                                        Column(Modifier.fillMaxWidth()) {
                                            MessageItem(
                                                m,
                                                onToolDetail = { detail = it },
                                                onLongPress = { menuFor = it },
                                                onSumLong = { sumMenu = it },
                                                onFix = fixTo,
                                            )
                                        }
                                    }
                                    if (head > 0) {
                                        item("more-rounds") {
                                            MoreRoundsPill(
                                                stringResource(R.string.cs_more_rounds, head),
                                            ) {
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
                                                modifier =
                                                    Modifier.branchReveal(
                                                        r.any { x -> x.id == Agent.branchFlashId },
                                                    ),
                                            )
                                        }
                                    } else {
                                        items(rows, key = { it.key }) { row ->
                                            when (row) {
                                                is ChatRow.Tools -> {
                                                    Column(
                                                        Modifier.fillMaxWidth()
                                                            .branchReveal(
                                                                row.msgs.any {
                                                                    it.id == Agent.branchFlashId
                                                                },
                                                            ),
                                                    ) {
                                                        ToolFoldGroup(row.run) { m ->
                                                            MessageItem(
                                                                m,
                                                                onToolDetail = { detail = it },
                                                                onLongPress = { menuFor = it },
                                                                onSumLong = { sumMenu = it },
                                                                onFix = fixTo,
                                                                showAvatar = false,
                                                            )
                                                        }
                                                    }
                                                }

                                                is ChatRow.One -> {
                                                    val m = row.m
                                                    BubbleBounce(m.id, m.role == "user") {
                                                        Column(
                                                            Modifier.fillMaxWidth()
                                                                .branchReveal(
                                                                    m.id == Agent.branchFlashId,
                                                                ),
                                                        ) {
                                                            MessageItem(
                                                                m,
                                                                onToolDetail = { detail = it },
                                                                onLongPress = { menuFor = it },
                                                                onSumLong = { sumMenu = it },
                                                                onFix = fixTo,
                                                                showAvatar =
                                                                    Cfg.chatCardStyle != 2 ||
                                                                        m.id in headAvatarIds,
                                                            )
                                                            if (m.bTotal > 1) {
                                                                BranchBar(
                                                                    m.bIdx,
                                                                    m.bTotal,
                                                                    branchTailPad(m.role == "user"),
                                                                ) { d ->
                                                                    Agent.switchBranch(m.id, d)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                        if (
                                            Agent.busy &&
                                                Agent.runningHere() &&
                                                (Agent.streamText.isNotEmpty() ||
                                                    Agent.streamReason.isNotEmpty())
                                        ) {
                                            item("live") {
                                                StreamingMsg(Agent.streamText, Agent.streamReason)
                                            }
                                        }
                                        if (Agent.runningHere()) {
                                            Agent.runningTools.forEach { rt ->
                                                item("run-" + rt.seq) {
                                                    RunningCard(rt) { runDetail = rt }
                                                }
                                            }
                                        }
                                        if (Agent.retry != null) item("retry") { RetryCard() }
                                    }
                                    if (Agent.typing && Cfg.waifuMode && Cfg.waifuTyping) {
                                        item("typing") { TypingBubble() }
                                    }
                                }
                            }
                        }
                    }
                }

                if (Cfg.dshEngine) {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.dh_chat_badge),
                            fontSize = 11.sp,
                            color = AccentBlue,
                            modifier =
                                Modifier.background(AccentBlueSoft, RoundedCornerShape(8.dp))
                                    .tap { Cfg.dshEngine = false }
                                    .padding(horizontal = 8.dp, vertical = 3.dp),
                        )
                    }
                }
            }

            Box(
                Modifier.align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .graphicsLayer {
                        translationY = -imeLift.value
                        alpha = if (capturingNow.value) 0f else 1f
                    }
                    .onSizeChanged { inputH = it.height }
                    .onGloballyPositioned {
                        if (!imeTrack.settled) return@onGloballyPositioned
                        if (drawerShiftPx() > 0.5f) return@onGloballyPositioned
                        val y = it.boundsInRoot().top.roundToInt()
                        if (y != inputTopY) {
                            inputTopY = y
                            android.util.Log.d(
                                "ChatView",
                                "inputTop=$y inputH=$inputH root=$rootTop..$rootBottom",
                            )
                        }
                    },
            ) {
                Column(Modifier.fillMaxWidth()) {
                    if (editFor != null) {
                        Row(
                            Modifier.padding(bottom = 6.dp)
                                .liquidBg(RoundedCornerShape(999.dp), tint = SurfaceMuted)
                                .tap { editFor = null }
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("✕", fontSize = 10.sp, color = TextSecondary)
                            Spacer(Modifier.width(6.dp))
                            Text(
                                App.self.getString(R.string.b4_editing_cancel),
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                        }
                    }
                    if (Agent.queue.isNotEmpty()) {
                        QueueBar(
                            items = Agent.queue,
                            glassBackdrop = chatBackdrop,
                            onEdit = { id ->
                                Agent.pullQueued(id)?.let { q ->
                                    input = q.text
                                    pendingImgs =
                                        pendingImgs + q.images.filterNot { it in pendingImgs }
                                    pendingFiles =
                                        pendingFiles + q.files.filterNot { it in pendingFiles }
                                }
                            },
                            onSendNow = { Agent.promoteQueued(it) },
                            onDrop = { Agent.dropQueued(it) },
                            onMove = { from, to -> Agent.moveQueued(from, to) },
                        )
                    }
                    AnimatedVisibility(
                        visible = atBottom,
                        enter =
                            fadeIn(tween(160)) +
                                slideInVertically(tween(200, easing = FastOutSlowInEasing)) {
                                    it / 2
                                },
                        exit =
                            fadeOut(tween(120)) +
                                slideOutVertically(tween(160, easing = FastOutSlowInEasing)) {
                                    it / 2
                                },
                    ) {
                        RunStatusLine()
                    }
                    InputBar(
                        inputState = inputHolder,
                        hint = hint,
                        modelLabel = modelLabel,
                        modeLabel = stringResource(Cfg.agentMode.labelRes),
                        onOpenMode = {
                            panel = if (panel == InfoPanel.Mode) InfoPanel.None else InfoPanel.Mode
                        },
                        onChange = { v -> input = v },
                        onFile = { p -> pendingFiles = pendingFiles + p },
                        images = pendingImgs,
                        files = pendingFiles,
                        onOpenConfig = {
                            panel = if (panel == InfoPanel.Cfg) InfoPanel.None else InfoPanel.Cfg
                        },
                        onOpenAttach = {
                            panel =
                                if (panel == InfoPanel.Attach) InfoPanel.None else InfoPanel.Attach
                        },
                        onCamera = { openCamera() },
                        onPickImage = { pickImgs.launch("image/*") },
                        onPickFile = { kind, mime ->
                            attachKind = kind
                            pickFile.launch(arrayOf(mime))
                        },
                        onOpenModel = {
                            panel =
                                if (panel == InfoPanel.Model) InfoPanel.None else InfoPanel.Model
                        },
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
                        onToggleVoice = {
                            voiceMode = !voiceMode
                            Cfg.voiceInput = voiceMode
                        },
                        onAnchor = { panelAnchor = it },
                        onHoldStart = { holdStart() },
                        onHoldEnd = { c -> holdEnd(c) },
                        ctxTok = cst[0],
                        ctxBudget = Cfg.ctxTokenBudget,
                        onOpenCtx = { ctxOpen = true },
                        onCtxPos = { x, y ->
                            ctxRingX = x
                            ctxRingY = y
                        },
                        glassBackdrop = chatBackdrop,
                        topLayer = topLayer,
                        onCardBounds = { r ->
                            if (r != inputCardRect) inputCardRect = r
                        },
                        imeTrack = imeTrack,
                        onSend = { sendNow() },
                    )
                }
                LaunchedEffect(atBottom) { if (atBottom) jumpOpen = false }

                if (!capturingNow.value)
                    AnimatedVisibility(
                        visible = jumpKeyOn,
                        modifier =
                            Modifier.align(Alignment.TopEnd)
                                .padding(end = 14.dp)
                                .offset(
                                    y = (-40).dp - if (Cfg.scrollJumpOn) ScrollUpKeySlot else 0.dp,
                                ),
                        enter =
                            fadeIn(tween(160)) +
                                scaleIn(
                                    animationSpec = tween(220, easing = FastOutSlowInEasing),
                                    initialScale = 0.82f,
                                    transformOrigin = TransformOrigin(1f, 1f),
                                ) +
                                slideInVertically(tween(220, easing = FastOutSlowInEasing)) {
                                    it / 3
                                },
                        exit =
                            fadeOut(tween(140)) +
                                scaleOut(
                                    animationSpec = tween(180, easing = FastOutSlowInEasing),
                                    targetScale = 0.82f,
                                    transformOrigin = TransformOrigin(1f, 1f),
                                ) +
                                slideOutVertically(tween(180, easing = FastOutSlowInEasing)) {
                                    it / 3
                                },
                    ) {
                        ScrollDownButton(
                            busy = Agent.busy,
                            backdrop = chatBackdrop,
                            jumpOpen = jumpOpen,
                            onJumpPanel = { jumpOpen = !jumpOpen },
                            modifier = Modifier,
                        ) {
                            follow = true
                            jumpOpen = false
                            scope.launch {
                                // The big offset drives the last item past the viewport edge so the
                                // list lands on its real bottom instead of the top of that item
                                val i = scrollBottomIndex(listState.layoutInfo.totalItemsCount)
                                if (i >= 0) listState.animateScrollToItem(i, ScrollBottomOffset)
                            }
                        }
                    }
            }

            if (jumpOpen) BackHandler(enabled = true) { jumpOpen = false }
            if (!capturingNow.value)
                ScrollJumpPanel(
                    visible = jumpOpen,
                    pills = jumpPills,
                    bottomPad = inputBarDp + ScrollUpKeySlot + 20.dp,
                    onJump = { id ->
                        jumpOpen = false
                        Agent.focusHere(id)
                    },
                    onClose = { jumpOpen = false },
                )

            if (!panelOpen) {
                val denP = LocalDensity.current
                // Reading the draft straight here would recompose the whole screen, chat list
                // included, on every keystroke. The derived state only invalidates on real changes
                val mi by remember { derivedStateOf { mentionOf(input) } }
                val si by remember { derivedStateOf { slashToken(input) } }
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
                    Modifier.fillMaxSize()
                        .padding(bottom = inputBarDp + with(denP) { 2.dp })
                        .graphicsLayer { translationY = -imeLift.value },
                ) {
                    AnimatedVisibility(
                        visible = mi != null || si != null,
                        modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                        enter =
                            fadeIn(tween(140, easing = FastOutSlowInEasing)) +
                                slideInVertically(tween(240, easing = FastOutSlowInEasing)) {
                                    it / 4
                                },
                        exit = fadeOut(tween(100)) + slideOutVertically(tween(160)) { it / 4 },
                    ) {
                        Column(
                            Modifier.fillMaxWidth()
                                .padding(start = cardInsetStartDp, end = cardInsetEndDp)
                                .heightIn(max = 340.dp),
                        ) {
                            val m = mi ?: if (lastKind == 1) lastMention else null
                            val s = si ?: if (lastKind == 2) lastSlash else null
                            if (m != null) {
                                MentionPanel(
                                    token = m.token,
                                    maxListH = 180.dp,
                                    backdrop = chatBackdrop,
                                ) { text ->
                                    input = input.substring(0, m.start) + text
                                }
                            } else if (s != null) {
                                SlashPanel(
                                    s,
                                    backdrop = chatBackdrop,
                                    onPick = { cmd ->
                                        input = ""
                                        scope.launch {
                                            val msg =
                                                execSlash(
                                                    cmd,
                                                    ctx,
                                                    onOpenSettings,
                                                    persona = { showPersona = true },
                                                )
                                            if (msg.isNotEmpty()) hint = msg
                                        }
                                    },
                                    onPickMention = { text -> input = text },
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
                modifier =
                    Modifier.align(Alignment.TopCenter).fillMaxWidth().onSizeChanged {
                        if (it.height > 0) topBarH = it.height
                    },
            ) {
                AgentAppTheme(
                    appearance =
                        remember(DarkColors) {
                            AppearanceSettings(
                                themeMode =
                                    if (DarkColors) AppearanceThemeMode.DARK
                                    else AppearanceThemeMode.LIGHT,
                            )
                        },
                    provideGlassHost = false,
                ) {
                    TopBar(
                        modifier = Modifier.statusBarsPadding(),
                        backdrop = glassBtnBackdrop,
                        onOpenDrawer = onOpenDrawer,
                        onPersona = { showPersona = !showPersona },
                        onPersonaPos = { rPersona = it },
                        personaAnchor = personaAnchor,
                        menuAnchor = menuAnchor,
                        onOpenMenu = { showMenu = !showMenu },
                        onOpenCtx = { ctxOpen = true },
                        onCtxPos = { x, y ->
                            ctxRingX = x
                            ctxRingY = y
                        },
                        ctxTok = cst[0],
                        ctxFreshCount = cst[1],
                        ctxFreshTok = cst[2],
                        minimal = Cfg.uiMinimalBar,
                        emptyChat = Agent.messages.isEmpty(),
                        privOn = Agent.privMode.isPrivate,
                        tempNote = topBarShowsTempNote(Agent.privMode),
                        onTogglePriv = { Agent.togglePriv() },
                    )
                }
            }

            val den = LocalDensity.current
            val inputDp = with(den) { inputH.toDp() }
            val scrW = with(den) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
            val fullW = scrW - with(den) { 24.dp.toPx() }
            val cardW = minOf(with(den) { 480.dp.toPx() }, fullW)
            val rawX =
                if (panelAnchor.center.x > scrW / 2f) panelAnchor.right - cardW
                else panelAnchor.left
            val cardX =
                if (cardW >= fullW) with(den) { 12.dp.toPx() }
                else
                    rawX.coerceIn(
                        with(den) { 8.dp.toPx() },
                        (scrW - cardW - with(den) { 8.dp.toPx() }).coerceAtLeast(0f),
                    )
            val pageH = (rootBottom - rootTop).toFloat()
            val placeAbove = pageH > 0f && (panelAnchor.top - rootTop) > pageH * 0.4f
            val gapPx = with(den) { 6.dp.toPx() }
            val maxPad = (pageH - with(den) { 8.dp.toPx() }).coerceAtLeast(0f)
            val padBottomPx =
                if (placeAbove) (rootBottom - panelAnchor.top + gapPx).coerceIn(0f, maxPad) else 0f
            val padTopPx =
                if (placeAbove) 0f else (panelAnchor.bottom - rootTop + gapPx).coerceIn(0f, maxPad)
            CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
                if (panelOpen) {
                    Box(
                        Modifier.fillMaxSize()
                            .windowInsetsPadding(WindowInsets.safeDrawing)
                            .padding(bottom = inputDp)
                            .tap { panel = InfoPanel.None },
                    )
                }
                val personaSheet = panel == InfoPanel.Persona
                AnimatedVisibility(
                    visible = panelOpen,
                    modifier =
                        if (personaSheet) {
                            Modifier.align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .padding(bottom = inputDp)
                        } else {
                            Modifier.align(
                                    if (placeAbove) Alignment.BottomStart else Alignment.TopStart,
                                )
                                .padding(
                                    top = with(den) { padTopPx.toDp() },
                                    bottom = with(den) { padBottomPx.toDp() },
                                )
                                .offset { IntOffset(cardX.roundToInt(), 0) }
                                .width(with(den) { cardW.toDp() })
                        },
                    enter =
                        if (personaSheet) fadeIn(tween(110)) + slideInVertically(tween(240)) { it }
                        else fadeIn(tween(90)) + slideInVertically(tween(150)) { it / 2 },
                    exit =
                        if (personaSheet) fadeOut(tween(90)) + slideOutVertically(tween(180)) { it }
                        else fadeOut(tween(80)) + slideOutVertically(tween(120)) { it / 2 },
                ) {
                    when (panel) {
                        InfoPanel.Mode -> ModeCard(onClose = { panel = InfoPanel.None })
                        InfoPanel.Attach ->
                            AttachPanel(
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
                                onTag = { panel = InfoPanel.Tag },
                            )
                        InfoPanel.Tag ->
                            TagPanel(
                                onClose = { panel = InfoPanel.None },
                                onInsert = { txt ->
                                    panel = InfoPanel.None
                                    input = if (input.isBlank()) txt else "$input\n$txt"
                                },
                            )
                        InfoPanel.Skill ->
                            SkillPanel(
                                onClose = { panel = InfoPanel.None },
                                onInsert = { txt ->
                                    panel = InfoPanel.None
                                    input = if (input.isBlank()) txt else "$input\n$txt"
                                },
                            )
                        InfoPanel.Model ->
                            ModelPanel(
                                onClose = { panel = InfoPanel.None },
                                onOpenSettings = {
                                    panel = InfoPanel.None
                                    openModelCfg()
                                },
                            )
                        InfoPanel.Persona ->
                            PersonaPanel(
                                onClose = { panel = InfoPanel.None },
                                onManage = {
                                    panel = InfoPanel.None
                                    onOpenSettings(3)
                                },
                            )
                        InfoPanel.Cfg -> CfgPanel(onClose = { panel = InfoPanel.None })
                        InfoPanel.None -> Unit
                    }
                }
            }

            val liveRun = runDetail?.let { old ->
                Agent.runningTools.firstOrNull { it.seq == old.seq }
            }

            LaunchedEffect(liveRun, runDetail) {
                if (runDetail != null && liveRun == null) runDetail = null
            }
            HostInOverlay(
                detail != null ||
                    menuFor != null ||
                    promptReq != null ||
                    fullInput ||
                    sumMenu != null ||
                    sumNote ||
                    b.ai.device.sys.a11y.A11y.needPerm.value ||
                    ImgView.paths.value.isNotEmpty() ||
                    petIntro ||
                    copyPartFor != null ||
                    MediaView.path.value != null ||
                    liveRun != null ||
                    lockSetFor != null ||
                    Agent.lockAskFor != null ||
                    Agent.lockDropFor != null ||
                    Agent.privPickFor != null ||
                    Agent.privVaultFor != null ||
                    Agent.archAskFor != null,
            ) {
                val d = detail
                val mn = menuFor
                val sm = sumMenu
                val pr = promptReq
                val imgs = ImgView.paths.value
                val clip = MediaView.path.value
                when {
                    liveRun != null -> RunningToolDialog(liveRun) { runDetail = null }
                    imgs.isNotEmpty() -> ImgPagerDialog(imgs, ImgView.start.value) { ImgView.close() }
                    clip != null -> MediaViewerDialog(clip) { MediaView.close() }
                    petIntro ->
                        ModelIntroDialog(
                            onClose = {
                                Cfg.petModelTip = true
                                Cfg.petSeen = b.ai.net.api.update.Update.clientCode()
                                petIntro = false
                            },
                        )
                    b.ai.device.sys.a11y.A11y.needPerm.value ->
                        A11yPermDialog { b.ai.device.sys.a11y.A11y.permHandled() }
                    fullInput ->
                        FullInputDialog(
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
                            canSend =
                                !Agent.busy &&
                                    (input.isNotBlank() ||
                                        pendingImgs.isNotEmpty() ||
                                        pendingFiles.isNotEmpty()),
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
                                    val fallback =
                                        when {
                                            imgs.isNotEmpty() ->
                                                ctx.getString(R.string.cs_see_images)
                                            else -> ctx.getString(R.string.cs_see_files)
                                        }
                                    val eid = editFor
                                    editFor = null
                                    if (eid != null)
                                        Agent.editResend(
                                            eid,
                                            if (t.isEmpty()) fallback else t,
                                            imgs,
                                            fs,
                                        )
                                    else Agent.send(if (t.isEmpty()) fallback else t, imgs, fs)
                                }
                            },
                        )
                    d != null ->
                        ToolDetailDialog(
                            d,
                            onClose = { detail = null },
                            onFeedback = {
                                detail = null
                                onOpenFeedback()
                            },
                            onJump = { j ->
                                detail = null

                                Agent.openSessionAt(
                                    j.sessionId.ifBlank { Agent.sessionId.orEmpty() },
                                    j.id,
                                )
                            },
                        )
                    sm != null ->
                        SummaryMenuDialog(
                            onRegen = {
                                Agent.recompact()
                                sumMenu = null
                            },
                            onRegenNote = {
                                sumNote = true
                                sumMenu = null
                            },
                            onCopy = {
                                copyText(
                                    ctx,
                                    sm.content.replace(Regex("""\[\[upto:\d+]]"""), "").trim(),
                                )
                                sumMenu = null
                            },
                            onClose = { sumMenu = null },
                        )
                    sumNote ->
                        PromptDialog(
                            title = stringResource(R.string.cs_sum_note),
                            hint = stringResource(R.string.cs_sum_note_hint),
                            initial = "",
                            confirm = stringResource(R.string.cs_sum_note_confirm),
                            onClose = { sumNote = false },
                            onConfirm = { text ->
                                sumNote = false
                                Agent.recompact(text)
                            },
                        )
                    mn != null ->
                        MsgMenuDialog(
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
                            onClose = { menuFor = null },
                        )
                    copyPartFor != null ->
                        MessageTextSheet(
                            m = copyPartFor!!,
                            onCopyAll = {
                                copyText(ctx, copyPartFor!!.content)
                                copyPartFor = null
                            },
                            onClose = { copyPartFor = null },
                        )
                    pr != null ->
                        PromptDialog(
                            title =
                                if (pr.edit) stringResource(R.string.cs_edit_resend)
                                else stringResource(R.string.cs_regen_hint),
                            hint =
                                if (pr.edit) stringResource(R.string.cs_edit_desc)
                                else stringResource(R.string.cs_regen_hint_desc),
                            initial = if (pr.edit) pr.m.content else "",
                            confirm =
                                if (pr.edit) stringResource(R.string.cs_send)
                                else stringResource(R.string.cs_regen),
                            onClose = { promptReq = null },
                            onConfirm = { text ->
                                promptReq = null
                                if (pr.edit)
                                    Agent.editResend(pr.m.id, text, pr.m.images, pr.m.files)
                                else Agent.regenerate(pr.m.id, text)
                            },
                        )

                    lockSetFor != null ->
                        LockSetDialog(
                            onClose = { lockSetFor = null },
                            onConfirm = { pw, policy ->
                                val id = lockSetFor
                                lockSetFor = null
                                if (id != null) {
                                    Agent.lockSession(id, pw, policy)
                                    android.widget.Toast.makeText(
                                            ctx,
                                            R.string.lock_set_done,
                                            android.widget.Toast.LENGTH_SHORT,
                                        )
                                        .show()
                                }
                            },
                        )
                    Agent.lockAskFor != null ->
                        LockVerifyDialog(
                            onClose = { Agent.cancelLockAsk() },
                            onSubmit = { pw ->
                                val id = Agent.lockAskFor
                                val ok = if (id == null) false else Agent.verifyLock(id, pw)
                                if (ok && id != null) {
                                    // Grant first, otherwise the gate would block the reopen
                                    Agent.acceptLock(id)
                                    Agent.openSession(id)
                                }
                                ok
                            },
                            onBioOk = {
                                val id = Agent.lockAskFor
                                if (id != null) {
                                    scope.launch {
                                        Agent.acceptLock(id)
                                        Agent.openSession(id)
                                    }
                                }
                            },
                        )
                    Agent.lockDropFor != null ->
                        LockVerifyDialog(
                            onClose = { Agent.cancelLockDrop() },
                            onSubmit = { pw ->
                                val id = Agent.lockDropFor
                                val ok = if (id == null) false else Agent.verifyLock(id, pw)
                                if (ok && id != null) Agent.acceptDropLock(id)
                                ok
                            },
                            onBioOk = { Agent.lockDropFor?.let { Agent.acceptDropLock(it) } },
                        )
                    Agent.privPickFor != null ->
                        PrivPickDialog(
                            picked = PrivMode.of(Cfg.privMode),
                            onPick = { Agent.pickPriv(it) },
                            onClose = { Agent.cancelPrivPick() },
                        )
                    Agent.privVaultFor != null ->
                        PrivVaultDialog(
                            onConfirm = { pw, policy -> Agent.confirmPrivVault(pw, policy) },
                            onClose = { Agent.cancelPrivVault() },
                        )
                    Agent.archAskFor != null ->
                        PinVerifyDialog(
                            title = stringResource(R.string.arch_pw_verify_title),
                            hint = stringResource(R.string.arch_pw_verify_hint),
                            wrongText = stringResource(R.string.arch_pw_wrong),
                            onClose = { Agent.cancelArchAsk() },
                            onSubmit = { pw -> Agent.acceptArch(pw) },
                            onBioOk = { Agent.acceptArchBio() },
                        )
                }
            }
            if (ctxOpen) {
                Box(Modifier.fillMaxSize().tap { ctxOpen = false })
                // The card stays below the header so the persona and provider chips never get covered
                val ctxTopPx = topBarH + with(den) { 6.dp.roundToPx() }
                CtxCard(
                    cst[0],
                    Cfg.ctxTokenBudget,
                    cst[1],
                    cst[2],
                    ctxRingX,
                    ctxRingY,
                    minTopPx = ctxTopPx,
                    glassBackdrop = chatBackdrop,
                )
            }
            EdgeGlow(glow.value)
            // The plan rail covers the whole chat box so it can be dragged in both axes, and the
            // drop zone is lifted clear of the input bar so releasing never lands on the composer
            PlanRail(
                modifier = Modifier.align(Alignment.CenterStart).fillMaxSize(),
                backdrop = chatBackdrop,
                bottomInset = inputBarDp,
            )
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
                                    role
                                        ?.let { Personas.displayName(it) }
                                        ?.takeIf { it.isNotBlank() }
                                        ?: stringResource(R.string.cs_default_persona),
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                    maxLines = 1,
                                )
                            },
                        ) {
                            if (showPersona) PersonaListBody { showPersona = false }
                        }
                    } else {
                        PlainPopup(show = showPersona, onDismiss = { showPersona = false }) {
                            PersonaListBody { showPersona = false }
                        }
                    }

                    val curRow = Agent.sessions.firstOrNull { it.id == Agent.sessionId }
                    val menuState =
                        MenuRowState(
                            pinned = curRow?.pinned == true,
                            locked = curRow?.locked == true,
                            archived = curRow?.archived == true,
                        )
                    val menuPick: (String) -> Unit = { id ->
                        val sid = Agent.sessionId.orEmpty()
                        when (topBarMenuActionOf(id)) {
                            TopBarMenuAction.NewChat -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                Agent.newSession()
                            }
                            TopBarMenuAction.Workspace -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                onOpenWorkspace()
                            }
                            TopBarMenuAction.Permission -> menuPage = MenuPage.Perm
                            TopBarMenuAction.Terminal -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                onOpenTerminal()
                            }
                            TopBarMenuAction.Pin -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                if (sid.isNotEmpty()) Agent.pinSession(sid, !menuState.pinned)
                            }

                            TopBarMenuAction.Lock -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                if (sid.isNotEmpty()) {
                                    // Locking is free; removing a lock always asks for the password
                                    if (menuState.locked) Agent.requestDropLock(sid)
                                    else lockSetFor = sid
                                }
                            }
                            TopBarMenuAction.Share -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                // Export reads the history and writes a file, so it runs in a coroutine
                                scope.launch {
                                    Agent.exportCurrent()?.let { p ->
                                        b.ai.core.data.io.store.Opener.share(ctx, p)?.let { msg ->
                                            android.widget.Toast.makeText(
                                                    ctx,
                                                    msg,
                                                    android.widget.Toast.LENGTH_SHORT,
                                                )
                                                .show()
                                        }
                                    }
                                }
                            }

                            TopBarMenuAction.Find -> menuPage = MenuPage.Find
                            // The delete row confirms by its own swipe and never reaches this pick
                            TopBarMenuAction.Delete -> menuPage = MenuPage.Rows
                            TopBarMenuAction.Home -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                val ok = SessionShortcut.pin(ctx, sid, curRow?.title.orEmpty())
                                val msg = if (ok) R.string.home_pinned else R.string.home_pin_fail
                                android.widget.Toast.makeText(
                                        ctx,
                                        msg,
                                        android.widget.Toast.LENGTH_SHORT,
                                    )
                                    .show()
                            }
                            TopBarMenuAction.Archive -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                                if (sid.isNotEmpty()) Agent.setArchived(sid, !menuState.archived)
                            }
                            TopBarMenuAction.Pending -> {
                                showMenu = false
                                menuPage = MenuPage.Rows
                            }
                        }
                    }

                    val menuDelete: () -> Unit = {
                        showMenu = false
                        menuPage = MenuPage.Rows
                        Agent.sessionId?.let { Agent.deleteSession(it) }
                    }
                    val menuBack: () -> Unit = { menuPage = MenuPage.Rows }

                    val menuJump: (Long) -> Unit = { msgId ->
                        showMenu = false
                        menuPage = MenuPage.Rows
                        Agent.focusHere(msgId)
                    }
                    if (chatBackdrop != null) {
                        GlassTransformPopup(
                            show = showMenu,
                            onDismissRequest = {
                                showMenu = false
                                menuPage = MenuPage.Rows
                            },
                            anchor = menuAnchor,
                            backdrop = chatBackdrop,
                            gap = 8.dp,
                            sizing =
                                when (menuPage) {
                                    // Tall enough for all rows to drop at once, no scrolling
                                    MenuPage.Rows ->
                                        GlassPopupSizing(maxHeight = MenuRowsMaxHeightDp.dp)
                                    MenuPage.Find ->
                                        GlassPopupSizing(
                                            minWidth = FindPopupWidth,
                                            maxWidth = FindPopupWidth,
                                            maxHeight = FindPopupMaxHeight,
                                        )
                                    MenuPage.Perm ->
                                        GlassPopupSizing(
                                            minWidth = PermPopupWidth,
                                            maxWidth = PermPopupWidth,
                                            maxHeight = PermPopupMaxHeight,
                                        )
                                },
                            anchorContent = { TopBarMenuAnchorGlyph() },
                        ) {
                            if (showMenu) {
                                TopBarMenuPages(
                                    glass = true,
                                    page = menuPage,
                                    state = menuState,
                                    onPick = menuPick,
                                    onConfirmDelete = menuDelete,
                                    onJump = menuJump,
                                    onBack = menuBack,
                                    permMode = Cfg.permQuick,
                                    onPickPerm = { m ->
                                        Agent.setPermQuick(m)
                                        menuPage = MenuPage.Rows
                                    },
                                )
                            }
                        }
                    } else {
                        PlainPopup(
                            show = showMenu,
                            onDismiss = {
                                showMenu = false
                                menuPage = MenuPage.Rows
                            },
                            maxHeight = MenuRowsMaxHeightDp.dp,
                        ) {
                            TopBarMenuPages(
                                glass = false,
                                page = menuPage,
                                state = menuState,
                                onPick = menuPick,
                                onConfirmDelete = menuDelete,
                                onJump = menuJump,
                                onBack = menuBack,
                                permMode = Cfg.permQuick,
                                onPickPerm = { m ->
                                    Agent.setPermQuick(m)
                                    menuPage = MenuPage.Rows
                                },
                            )
                        }
                    }
                }
            }
            TopLayerHost(state = topLayer)
            PetInApp(Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 96.dp))
        }
    }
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
    val el =
        if (Agent.busySince > 0L && tick > 0L) {
            ((tick - Agent.busySince) / 1000L).coerceAtLeast(0L)
        } else 0L
    val live = buildString {
        append(Agent.status)
        if (el > 0) append(" \u00b7 ${el}s")
        if (Agent.streamText.isNotEmpty())
            append(" \u00b7 " + stringResource(R.string.cs_chars_unit, Agent.streamText.length))
    }
    Row(
        modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            live,
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun RetryCard() {
    val info = Agent.retry ?: return
    val ctx = LocalContext.current
    val running = info.phase == RetryInfo.PHASE_RUNNING
    var open by remember { mutableStateOf(false) }

    LaunchedEffect(info.phase) {
        if (info.phase == RetryInfo.PHASE_OK) {
            delay(6000)
            Agent.clearRetry()
        }
    }
    val tint =
        when (info.phase) {
            RetryInfo.PHASE_OK -> OkGreen
            RetryInfo.PHASE_FAIL -> DangerRed
            RetryInfo.PHASE_ABORT -> TextSecondary
            else -> AccentBlue
        }
    val tintSoft =
        when (info.phase) {
            RetryInfo.PHASE_OK -> OkGreen.copy(alpha = 0.14f)
            RetryInfo.PHASE_FAIL -> DangerRedSoft
            RetryInfo.PHASE_ABORT -> SurfaceMuted
            else -> AccentBlueSoft
        }
    val title =
        when (info.phase) {
            RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok)
            RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail)
            RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort)
            else -> stringResource(R.string.cs_retry_t)
        }
    val line =
        when (info.phase) {
            RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok_n, info.nth)
            RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail_n, info.nth)
            RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort_n, info.nth)
            else -> stringResource(R.string.cs_retry_nth, info.nth, info.total)
        }
    val code =
        if (info.code == Cfg.RETRY_NET) stringResource(R.string.cs_retry_net)
        else stringResource(R.string.cs_retry_code, info.code)
    Column(
        Modifier.fillMaxWidth()
            .padding(start = if (Cfg.showAvatar) 34.dp else 0.dp)
            .liquidBg(bubbleShape(12.dp))
            .border(1.dp, BorderGray, bubbleShape(12.dp))
            .tap { open = true }
            .padding(horizontal = bubblePadH(10.dp), vertical = bubblePadV(10.dp)),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(22.dp).liquidBg(RoundedCornerShape(7.dp), tint = tintSoft),
                contentAlignment = Alignment.Center,
            ) {
                when (info.phase) {
                    RetryInfo.PHASE_RUNNING ->
                        CircularProgressIndicator(
                            modifier = Modifier.size(12.dp),
                            strokeWidth = 1.6.dp,
                            color = AccentBlue,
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
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    line,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            if (running) {
                Text(
                    stringResource(R.string.cs_cancel),
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier =
                        Modifier.tap { Agent.cancelRetry() }
                            .padding(horizontal = 6.dp, vertical = 4.dp),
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
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
    HostInOverlay(open) {
        if (open) {
            RetryDetailDialog(
                info = info,
                onCopy = { copyText(ctx, retryCopyText(info)) },
                onClose = { open = false },
            )
        }
    }
}

private fun retryCopyText(info: RetryInfo): String = buildString {
    append(info.phase).append('\n')
    append(if (info.code == Cfg.RETRY_NET) "network" else "HTTP " + info.code).append('\n')
    append(info.detail.ifBlank { "-" })
}

@Composable
private fun RetryDetailDialog(info: RetryInfo, onCopy: () -> Unit, onClose: () -> Unit) {
    val tint =
        when (info.phase) {
            RetryInfo.PHASE_OK -> OkGreen
            RetryInfo.PHASE_FAIL -> DangerRed
            RetryInfo.PHASE_ABORT -> TextSecondary
            else -> AccentBlue
        }
    val title =
        when (info.phase) {
            RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok)
            RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail)
            RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort)
            else -> stringResource(R.string.cs_retry_t)
        }
    val line =
        when (info.phase) {
            RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok_n, info.nth)
            RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail_n, info.nth)
            RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort_n, info.nth)
            else -> stringResource(R.string.cs_retry_nth, info.nth, info.total)
        }
    val code =
        if (info.code == Cfg.RETRY_NET) stringResource(R.string.cs_retry_net)
        else stringResource(R.string.cs_retry_code, info.code)
    ScrimCard(onDismiss = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.cs_retry_detail_title),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Text(
                stringResource(R.string.cs_retry_copy),
                fontSize = 12.sp,
                color = AccentBlue,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft, gate = 0.dp)
                        .tap { onCopy() }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.cs_retry_close),
                fontSize = 12.sp,
                color = TextSecondary,
                modifier = Modifier.tap { onClose() }.padding(horizontal = 6.dp, vertical = 6.dp),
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
                    color = TextPrimary,
                )
            }
        }
    }
}

@Composable
private fun PersonaListBody(onPicked: () -> Unit) {
    Column(
        Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
            .heightIn(max = 400.dp)
            .verticalScroll(rememberScrollState()),
    ) {
        PersonaRow("", stringResource(R.string.cs_default_persona), Cfg.personaId.isBlank()) {
            Agent.setPersona("")
            onPicked()
        }
        Personas.list.forEach { p ->
            PersonaRow(
                avatar = p.avatar,
                name =
                    Personas.displayName(p).ifBlank { stringResource(R.string.cs_persona_unnamed) },
                selected = Cfg.personaId == p.id,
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
        modifier =
            Modifier.fillMaxWidth()
                .padding(vertical = 3.dp)
                .liquidBg(
                    RoundedCornerShape(12.dp),
                    tint = if (selected) AccentBlueSoft else SurfaceMuted,
                    gate = 0.dp,
                )
                .then(
                    if (selected) Modifier.border(1.dp, AccentBlue, RoundedCornerShape(12.dp))
                    else Modifier,
                )
                .tap { onClick() }
                .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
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
            modifier = Modifier.weight(1f),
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
    val raw =
        when (Cfg.scrollJumpText) {
            0 -> jumpFirstLine(user)
            1 -> jumpFirstSentence(ai)
            else ->
                listOf(jumpFirstLine(user), jumpFirstSentence(ai))
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
        }
    val text = raw.replace("\n", " ").trim()
    if (text.isBlank()) return "..."
    if (!Cfg.scrollJumpClip) return text
    val n = Cfg.scrollJumpChars
    return if (text.length > n) text.take(n) + "..." else text
}

internal fun jumpKeyWanted(atBottom: Boolean, follow: Boolean): Boolean = !atBottom && !follow

// Large scroll offset that drives the last item past the viewport edge so the list reaches its
// real bottom instead of parking on the top edge of that item
internal const val ScrollBottomOffset = Int.MAX_VALUE / 2

// Target item index for a jump to bottom, negative when the list is empty
internal fun scrollBottomIndex(count: Int): Int = if (count > 0) count - 1 else -1

// Idle time in milliseconds an expanded think block waits before the chat scrolls back down
internal const val ThinkIdleMs = 2_000L

// True when the idle auto scroll should fire: a think block is open and nothing is dragging
internal fun thinkIdleScrollWanted(thinkOpen: Boolean, scrolling: Boolean): Boolean =
    thinkOpen && !scrolling

internal fun captureAutoPage(index: Int, offset: Int, head: Int, capturing: Boolean): Boolean =
    !capturing && index == 0 && offset == 0 && head > 0

internal fun capturePhaseOf(index: Int, offset: Int, size: Int): Float {
    // A missing size or an offset past the item length is stale data; only the index survives
    if (size <= 0 || offset > size) return index.toFloat()
    return index + (offset.toFloat() / size).coerceIn(0f, 1f)
}

internal fun captureGradientShift(phase: Float, height: Float): Float = phase * height / 3f

private fun LazyListState.capturePhase(): Float {
    val first = layoutInfo.visibleItemsInfo.firstOrNull() ?: return 0f
    return capturePhaseOf(first.index, firstVisibleItemScrollOffset, first.size)
}

private fun jumpFirstLine(body: String): String =
    body.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()

private fun jumpFirstSentence(body: String): String {
    val line = jumpFirstLine(body)
    if (line.isBlank()) return ""
    val cut = line.indexOfFirst {
        it == '。' || it == '！' || it == '？' || it == '；' || it == '.' || it == '!' || it == '?'
    }
    return if (cut >= 0) line.substring(0, cut + 1) else line
}