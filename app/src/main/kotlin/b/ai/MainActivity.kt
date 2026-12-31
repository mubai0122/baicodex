/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.fragment.app.FragmentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import b.ai.agent.run.Agent
import b.ai.agent.run.aux.ask.AskInbox
import b.ai.agent.run.aux.ask.AskText
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.lang.Lang
import b.ai.core.data.log.Logs
import b.ai.core.model.voice.asr.Speak
import b.ai.core.perm.Perms
import b.ai.device.app.FChat
import b.ai.device.pet.Pet
import b.ai.device.pet.PetSvc
import b.ai.device.sys.a11y.AutoA11y
import b.ai.device.sys.alarm.Alarms
import b.ai.device.sys.host.PetGrant
import b.ai.net.api.github.GitHubLogin
import b.ai.net.api.llm.think.ThinkLib
import b.ai.net.api.site.Announce
import b.ai.net.api.update.Update
import b.ai.net.doc.Consent
import b.ai.net.doc.Isuse
import b.ai.ui.dialog.sheet.AskSheet
import b.ai.ui.dialog.fatal.CrashDialog
import b.ai.ui.dialog.fatal.CrashUi
import b.ai.ui.dialog.fatal.ExitDialog
import b.ai.ui.dialog.fatal.ExitUi
import b.ai.ui.dialog.fatal.HaltDialog
import b.ai.ui.dialog.fatal.ModReboot
import b.ai.ui.dialog.fatal.ModRebootDialog
import b.ai.ui.dialog.Overlay
import b.ai.ui.dialog.PermNoticeDialog
import b.ai.ui.dialog.ToolConfirmDialog
import b.ai.ui.dialog.fatal.armExitConfirm
import b.ai.ui.glass.fx.BackdropHost
import b.ai.ui.nav.Rt
import b.ai.ui.nav.navDepth
import b.ai.ui.nav.rememberNavi
import b.ai.ui.overlay.drawer.DrawerCtl
import b.ai.ui.overlay.drawer.DrawerHost
import b.ai.ui.overlay.drawer.DrawerPanel
import b.ai.ui.overlay.ime.Ime
import b.ai.ui.screen.chat.dialog.ToolDetailDialog
import b.ai.ui.screen.chat.dialog.ToolUi
import b.ai.ui.screen.chat.main.ChatScreen
import b.ai.ui.screen.chat.sheet.PlanSheet
import b.ai.ui.screen.misc.fb.FeedbackDetailScreen
import b.ai.ui.screen.misc.fb.FeedbackScreen
import b.ai.ui.screen.misc.MigrateGate
import b.ai.ui.screen.misc.OnboardingScreen
import b.ai.ui.screen.misc.Tos
import b.ai.ui.screen.misc.TosScreen
import b.ai.ui.screen.pet.PetPermAsk
import b.ai.ui.screen.pet.PetScreen
import b.ai.ui.screen.plugins.PluginsScreen
import b.ai.ui.screen.pref.PrefAskDialog
import b.ai.ui.screen.pref.PrefUi
import b.ai.ui.screen.pref.PrefWizardScreen
import b.ai.ui.screen.settings.about.upd.AnnounceDialog
import b.ai.ui.screen.settings.about.upd.AnnounceUi
import b.ai.ui.screen.settings.about.upd.UpdateDialog
import b.ai.ui.screen.settings.about.upd.UpdateHistoryDialog
import b.ai.ui.screen.settings.about.upd.UpdateTipDialog
import b.ai.ui.screen.settings.about.upd.UpdateUi
import b.ai.ui.screen.settings.agent.dsh.DshScreen
import b.ai.ui.screen.settings.agent.dev.IntentInbox
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.core.SettingsScreen
import b.ai.ui.screen.settings.ia.term.LinuxTermScreen
import b.ai.ui.screen.settings.ia.WorkspaceScreen
import b.ai.ui.screen.settings.model.setup.pick.ModelDraft
import b.ai.ui.screen.settings.model.local.dlg.ThinkLibDialog
import b.ai.ui.screen.settings.perm.a11y.A11yAuto
import b.ai.ui.screen.settings.perm.a11y.A11yAutoDialog
import b.ai.ui.screen.settings.perm.a11y.A11ySetup
import b.ai.ui.screen.settings.perm.a11y.A11ySetupDialog
import b.ai.ui.screen.settings.ui.MemorySheet
import b.ai.ui.screen.user.gh.GhDialogs
import b.ai.ui.screen.user.gh.GhUi
import b.ai.ui.screen.user.gh.GhWeb
import b.ai.ui.screen.user.gh.GhWebPage
import b.ai.ui.screen.user.JoinGroupDialog
import b.ai.ui.screen.user.Rate
import b.ai.ui.screen.user.StarDialog
import b.ai.ui.screen.user.gh.StarSheet
import b.ai.ui.theme.BaiTheme
import b.ai.ui.theme.BgGray
import kotlin.system.exitProcess
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import top.yukonga.miuix.kmp.nav.gesture.navSwipeDismiss
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection

private fun backLog(msg: String) {
    Logs.i("Back", msg)
    android.util.Log.i("BackProbe", msg)
}

// FragmentActivity is the androidx host required by BiometricPrompt; it extends ComponentActivity
class MainActivity : FragmentActivity() {
    private var fgSince = 0L

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    }

    override fun onPause() {
        if (fgSince > 0) {
            val add = ((SystemClock.elapsedRealtime() - fgSince) / 1000L).toInt()
            if (add > 0) Cfg.usedSec = Cfg.usedSec + add
            fgSince = 0L
        }
        // Exit-policy locks relock as soon as the app leaves the foreground
        Agent.expireLocksOnExit()
        super.onPause()
    }

    override fun onDestroy() {
        Speak.release()
        super.onDestroy()
    }

    fun applySecure(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tf = android.os.SystemClock.uptimeMillis()
        readTaskPrompt(intent)
        applySecure(Cfg.noShot)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
        b.ai.ui.overlay.ime.Ime.attach(this)
        backLog(
            "onCreate sdk=" +
                android.os.Build.VERSION.SDK_INT +
                " target=" +
                applicationInfo.targetSdkVersion,
        )
        setContent {
            BaiTheme {
                Root()
                android.util.Log.w(
                    "Boot",
                    "composition done +" + (android.os.SystemClock.uptimeMillis() - tf) + "ms",
                )
            }
        }
        val vto = window.decorView.viewTreeObserver
        vto.addOnDrawListener(
            object : android.view.ViewTreeObserver.OnDrawListener {
                private var done = false

                override fun onDraw() {
                    if (done) return
                    done = true
                    android.util.Log.w(
                        "Boot",
                        "first frame drawn +" + (android.os.SystemClock.uptimeMillis() - tf) + "ms",
                    )
                    window.decorView.post { runCatching { vto.removeOnDrawListener(this) } }
                }
            },
        )
    }

    override fun onResume() {
        super.onResume()
        fgSince = SystemClock.elapsedRealtime()
        // A session that relocked while we were away must ask again before showing its content
        Agent.relockOnResume()
        Rate.check()
        if (Cfg.fcOn) runCatching { b.ai.device.app.FChat.show(this) }

        if (b.ai.device.sys.keep.Recents.wanted()) {
            runCatching { b.ai.device.sys.keep.Recents.apply(hide = true) }
        }
        if (!b.ai.device.sys.a11y.AutoA11y.need(this)) return
        Thread({ runCatching { b.ai.device.sys.a11y.AutoA11y.run(this) } }, "auto-a11y")
            .apply { isDaemon = true }
            .start()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readTaskPrompt(intent)
    }

    private fun readTaskPrompt(i: Intent?) {

        i?.getStringExtra(b.ai.ui.screen.chat.main.menu.EXTRA_SESSION)
            ?.takeIf { it.isNotBlank() }
            ?.let { sid ->
                b.ai.ui.screen.chat.main.menu.ChatIntentInbox.session = sid
                i.removeExtra(b.ai.ui.screen.chat.main.menu.EXTRA_SESSION)
            }
        val p = i?.getStringExtra(Alarms.EXTRA_PROMPT) ?: return
        if (p.isNotBlank()) {
            IntentInbox.prompt = p
            i.removeExtra(Alarms.EXTRA_PROMPT)
        }
    }
}

@Composable
private fun Root() {
    val backOwner = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
    LaunchedEffect(Unit) {
        backLog(
            "dispatcherOwner=" +
                (backOwner != null) +
                " activity=" +
                (backOwner?.javaClass?.simpleName ?: "null"),
        )
    }
    var gateOpen by remember { mutableStateOf(true) }
    if (gateOpen) {
        MigrateGate { gateOpen = false }
        return
    }
    var needTos by remember { mutableStateOf(Cfg.tosAgreed < Tos.version()) }
    LaunchedEffect(Unit) {
        withContext(Dispatchers.IO) { Tos.loadRemote() }
        if (Cfg.tosAgreed < Tos.version()) needTos = true
    }
    if (needTos) {
        TosScreen(changed = Cfg.tosAgreed > 0) {
            Cfg.tosAgreed = Tos.version()
            Consent.reportIfNeeded()
            needTos = false
        }
        return
    }
    val nav = rememberNavi(if (Cfg.onboarded) Rt.Chat else Rt.Setup)
    val screen = nav.current.id
    val scope = rememberCoroutineScope()
    val drawerCtl = remember { DrawerCtl() }
    val ctx = LocalContext.current
    var missing by remember { mutableStateOf(Perms.missing(ctx)) }
    var permNotice by remember { mutableStateOf(false) }
    var exitAsk by remember { mutableStateOf(false) }
    var petPerm by remember { mutableStateOf(false) }
    var starsOpen by remember { mutableStateOf(false) }
    var memOpen by remember { mutableStateOf(false) }
    var backFx by remember { mutableFloatStateOf(0f) }
    val swipeProg = remember { Animatable(0f) }
    LaunchedEffect(swipeProg) {
        snapshotFlow { swipeProg.value }.collect { backFx = it }
    }
    var settingsTab by remember { mutableStateOf(0) }
    var fbId by remember { mutableStateOf(0) }
    val permLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {
            missing = Perms.missing(ctx)
            permNotice = missing.isNotEmpty()
        }
    var halted by remember { mutableStateOf(false) }
    var crashDir by remember {
        mutableStateOf(runCatching { b.ai.core.data.crash.CrashReport.pending() }.getOrNull())
    }
    var joinOpen by remember { mutableStateOf(false) }
    var prefAsk by remember { mutableStateOf(false) }
    var thinkLibOpen by remember { mutableStateOf(false) }
    var updChecked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        Agent.ensureSession()
        if (missing.isNotEmpty()) permLauncher.launch(Perms.runtime().toTypedArray())
        if (!withContext(Dispatchers.IO) { Isuse.on() }) {
            halted = true
            return@LaunchedEffect
        }
        val info = withContext(Dispatchers.IO) { runCatching { Update.check() }.getOrNull() }
        if (info != null && info.updateEnabled && info.hasUpdate) UpdateUi.prompt = info
        updChecked = true
        val annItem =
            withContext(Dispatchers.IO) {
                runCatching { b.ai.net.api.site.Announce.check() }.getOrNull()
            }
        if (annItem != null && (annItem.always || Cfg.annSeen != annItem.id))
            b.ai.ui.screen.settings.about.upd.AnnounceUi.cur = annItem
    }

    val upd = UpdateUi.prompt
    val updHis = UpdateUi.history
    val updTip = UpdateUi.tip
    val ann = b.ai.ui.screen.settings.about.upd.AnnounceUi.cur
    LaunchedEffect(updChecked, upd, updHis) {
        if (!updChecked || halted || upd != null || updHis != null) return@LaunchedEffect
        if (!Cfg.onboarded || Cfg.joinDismissed || Cfg.joinSeen >= Update.clientCode())
            return@LaunchedEffect
        Cfg.joinSeen = Update.clientCode()
        joinOpen = true
    }
    LaunchedEffect(Cfg.onboarded) {
        if (Cfg.onboarded && !Cfg.a11yDone) A11ySetup.open.value = true
    }
    LaunchedEffect(Cfg.onboarded, updChecked) {
        if (!Cfg.onboarded || !updChecked) return@LaunchedEffect
        if (!Cfg.ready || Cfg.prefDone || Cfg.prefNever) return@LaunchedEffect
        if (upd != null || updHis != null || ann != null) return@LaunchedEffect
        prefAsk = true
    }
    // One shot prompt for the thinking library, driven by the stored flag alone: it shows while
    // that flag is still zero and only steps aside for a dialog that is already on screen
    LaunchedEffect(updChecked, joinOpen, prefAsk, Cfg.onboarded, ann, upd, updHis, crashDir) {
        if (!updChecked || halted || thinkLibOpen || !Cfg.onboarded) return@LaunchedEffect
        if (joinOpen || prefAsk || PrefUi.wizard) return@LaunchedEffect
        if (A11ySetup.open.value || A11yAuto.open.value) return@LaunchedEffect
        if (ann != null || upd != null || updHis != null || crashDir != null) return@LaunchedEffect
        if (!ThinkLib.pending()) return@LaunchedEffect
        thinkLibOpen = true
    }
    val active =
        halted ||
            joinOpen ||
            prefAsk ||
            thinkLibOpen ||
            PrefUi.wizard ||
            Rate.ask ||
            GhUi.mode.isNotEmpty() ||
            Agent.pending != null ||
            Agent.askPanel != null ||
            Agent.ask != null ||
            Agent.plan != null ||
            Overlay.active ||
            permNotice ||
            (upd != null) ||
            updHis != null ||
            ann != null ||
            starsOpen ||
            memOpen ||
            A11ySetup.open.value ||
            A11yAuto.open.value ||
            ModReboot.pending.value.isNotEmpty() ||
            crashDir != null ||
            CrashUi.demo != null ||
            ToolUi.demo != null ||
            exitAsk ||
            ExitUi.demo
    val dialogOn = active
    val drawerActive by
        produceState(initialValue = drawerCtl.active, drawerCtl) {
            snapshotFlow { drawerCtl.active }.distinctUntilChanged().collect { value = it }
        }
    val drawerOpening = drawerActive
    val anyOverlay = active || drawerOpening

    val wantDark =
        when (Cfg.darkTheme) {
            1 -> false
            2 -> true
            else -> androidx.compose.foundation.isSystemInDarkTheme()
        }
    val act = ctx as? ComponentActivity
    LaunchedEffect(wantDark) {
        act?.enableEdgeToEdge(
            statusBarStyle =
                if (wantDark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle =
                if (wantDark) SystemBarStyle.dark(Color.TRANSPARENT)
                else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
        )
    }

    LaunchedEffect(Unit) {
        if (Cfg.petOn && Cfg.petGlobal && Cfg.onboarded && !b.ai.device.pet.Pet.canShow(ctx))
            petPerm = true
    }
    fun goBackOnce() {
        if (screen == "settings" && SeNav.depth > 0) {
            SeNav.pop()
        } else {
            nav.back()
        }
    }

    val backable =
        screen == "settings" ||
            screen == "pet" ||
            screen == "workspace" ||
            screen == "terminal" ||
            screen == "plugins" ||
            screen == "dsh"
    val pageBackOn = backable && !drawerActive && !(screen == "settings" && ModelDraft.dirty)

    fun backAll() {
        when {
            drawerActive && drawerCtl.wantOpen.value -> drawerCtl.close()
            GhWeb.open -> GhWeb.open = false
            starsOpen -> starsOpen = false
            memOpen -> memOpen = false
            screen == "settings" && ModelDraft.dirty ->
                ModelDraft.guard {
                    if (SeNav.depth > 0) SeNav.pop() else nav.back()
                }
            pageBackOn -> goBackOnce()
        }
    }

    val anyPanel = (drawerActive && drawerCtl.wantOpen.value) || GhWeb.open || starsOpen || memOpen
    val returnable = pageBackOn || anyPanel
    PredictiveBackHandler(enabled = returnable && Cfg.predictiveBack) { progress ->
        try {
            progress.collect { e -> backFx = e.progress }
            backAll()
        } finally {
            backFx = 0f
        }
    }
    BackHandler(enabled = returnable && !Cfg.predictiveBack) { backAll() }
    val exitGuard = armExitConfirm(screen, Cfg.exitConfirm, dialogOn)
    BackHandler(enabled = exitGuard) { exitAsk = true }

    DrawerHost(
        ctl = drawerCtl,
        gestures = screen == "chat" && !dialogOn,
        panel = {
            DrawerPanel(
                onNewChat = {
                    Agent.newSession()
                    nav.to("chat")
                    drawerCtl.close()
                },
                onOpenSettings = {
                    nav.to("settings")
                    drawerCtl.close()
                },
                onOpenPlugins = {
                    nav.to("plugins")
                    drawerCtl.close()
                },
                onOpenAccount = {
                    drawerCtl.close()
                    GhUi.open(if (GitHubLogin.logged) "edit" else "login")
                },
                onClose = { drawerCtl.close() },
            )
        },
    ) {
        val imeFallbackDp = with(LocalDensity.current) { b.ai.ui.overlay.ime.Ime.fallback.toDp() }
        val imeMod =
            if (screen == "chat") Modifier
            else Modifier.padding(bottom = imeFallbackDp).windowInsetsPadding(WindowInsets.ime)
        val swipeArmed = Cfg.edgeSwipe && pageBackOn && !dialogOn
        LaunchedEffect(swipeArmed, screen) {
            backLog(
                "swipe armed=" +
                    swipeArmed +
                    " edge=" +
                    Cfg.edgeSwipe +
                    " pageBack=" +
                    pageBackOn +
                    " dialog=" +
                    dialogOn +
                    " screen=" +
                    screen,
            )
        }
        Box(
            Modifier.fillMaxSize()
                .background(BgGray)
                .then(imeMod)
                .navSwipeDismiss(
                    enabled = swipeArmed,
                    direction =
                        if (LocalLayoutDirection.current == LayoutDirection.Rtl)
                            NavSwipeDirection.RightToLeft
                        else NavSwipeDirection.LeftToRight,
                    animatedTop = swipeProg,
                    topIndex = 0,
                    onCommit = {
                        scope.launch {
                            swipeProg.snapTo(0f)
                            nav.back()
                        }
                    },
                    onCancel = { backLog("swipe cancel p=" + swipeProg.value) },
                ),
        ) {
            BackdropHost(
                active = anyOverlay,
                scrim = dialogOn,
                content = {
                    Box(Modifier.fillMaxSize()) {
                        val corner = rememberNavSystemCornerRadius()
                        AnimatedContent(
                            targetState = nav.current,
                            transitionSpec = {
                                val forward = navDepth(targetState.id) > navDepth(initialState.id)
                                if (forward) {
                                    (slideInHorizontally(
                                        tween(320, easing = FastOutSlowInEasing),
                                    ) { w ->
                                        -(w * 0.25f).toInt()
                                    } + fadeIn(tween(320), initialAlpha = 0.9f)) togetherWith
                                        (slideOutHorizontally(
                                            tween(320, easing = FastOutSlowInEasing),
                                        ) { w ->
                                            w
                                        } + fadeOut(tween(0)))
                                } else {
                                    (slideInHorizontally(
                                        tween(320, easing = FastOutSlowInEasing),
                                    ) { w ->
                                        w
                                    } + fadeIn(tween(320), initialAlpha = 0.9f)) togetherWith
                                        (slideOutHorizontally(
                                            tween(320, easing = FastOutSlowInEasing),
                                        ) { w ->
                                            -(w * 0.25f).toInt()
                                        } + fadeOut(tween(0)))
                                }
                            },
                            label = "screen",
                        ) { cur ->
                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(corner))) {
                                when (cur) {
                                    Rt.Setup -> OnboardingScreen { nav.to("chat") }
                                    Rt.Settings ->
                                        SettingsScreen(
                                            backProgress = backFx,
                                            initialTab = settingsTab,
                                            onBack = { nav.to("chat") },
                                            onOpenFeedback = { nav.to("feedback") },
                                            onOpenPet = { nav.to("pet") },
                                            onOpenDsh = { nav.to("dsh") },
                                            onOpenStars = { starsOpen = true },
                                            onOpenMemory = { memOpen = true },
                                            onOpenChatMsg = { sid, mid ->
                                                SeNav.clear()
                                                nav.to("chat")
                                                Agent.openSessionAt(sid, mid)
                                            },
                                        )
                                    Rt.Pet ->
                                        PetScreen(
                                            backProgress = backFx,
                                            onBack = { nav.to("settings") },
                                        )
                                    Rt.Workspace ->
                                        WorkspaceScreen(
                                            backProgress = backFx,
                                            onBack = { nav.to("chat") },
                                        )
                                    Rt.Terminal ->
                                        LinuxTermScreen(
                                            backProgress = backFx,
                                            onBack = { nav.to("chat") },
                                        )
                                    Rt.Feedback ->
                                        FeedbackScreen(
                                            onBack = { nav.to("settings") },
                                            onOpenDetail = { id ->
                                                fbId = id
                                                nav.to("fb_detail")
                                            },
                                        )
                                    Rt.FbDetail -> FeedbackDetailScreen(fbId) { nav.to("feedback") }
                                    Rt.Plugins ->
                                        PluginsScreen(
                                            backProgress = backFx,
                                            onBack = { nav.to("chat") },
                                        )
                                    Rt.Dsh ->
                                        DshScreen(
                                            backProgress = backFx,
                                            onBack = { nav.to("settings") },
                                        )
                                    Rt.Chat ->
                                        ChatScreen(
                                            onOpenDrawer = { drawerCtl.open() },
                                            onOpenSettings = { t ->
                                                settingsTab = t
                                                nav.to("settings")
                                            },
                                            onOpenWorkspace = { nav.to("workspace") },
                                            onOpenTerminal = { nav.to("terminal") },
                                            onOpenFeedback = { nav.to("feedback") },
                                        )
                                }
                            }
                        }
                    }
                },
                overlay = {
                    val p = Agent.pending
                    val askView = Agent.askPanel
                    val pl = Agent.plan
                    val cdir = crashDir ?: CrashUi.demo
                    fun dropCrash() {
                        crashDir = null
                        CrashUi.demo = null
                    }
                    when {
                        halted ->
                            HaltDialog {
                                (ctx as? Activity)?.finishAffinity()
                                exitProcess(0)
                            }
                        exitAsk ->
                            ExitDialog(
                                onExit = {
                                    (ctx as? Activity)?.finishAffinity()
                                    exitProcess(0)
                                },
                                onCancel = { exitAsk = false },
                            )
                        ExitUi.demo ->
                            ExitDialog(
                                onExit = { ExitUi.demo = false },
                                onCancel = { ExitUi.demo = false },
                            )
                        cdir != null ->
                            CrashDialog(
                                showMail = b.ai.core.data.crash.CrashReport.DEV_MAIL.isNotBlank(),
                                onShare = {
                                    dropCrash()
                                    val zip = b.ai.core.data.crash.CrashReport.zip(cdir)
                                    if (zip != null)
                                        b.ai.core.data.io.store.Opener.share(ctx, zip.absolutePath)
                                    b.ai.core.data.crash.CrashReport.ack(cdir)
                                },
                                onMail = {
                                    dropCrash()
                                    val intent =
                                        Intent(Intent.ACTION_SENDTO).apply {
                                            data =
                                                android.net.Uri.parse(
                                                    "mailto:" +
                                                        b.ai.core.data.crash.CrashReport.DEV_MAIL,
                                                )
                                            putExtra(
                                                Intent.EXTRA_SUBJECT,
                                                b.ai.core.data.crash.CrashReport.mailSubject(),
                                            )
                                            putExtra(
                                                Intent.EXTRA_TEXT,
                                                b.ai.core.data.crash.CrashReport.mailBody(cdir),
                                            )
                                        }
                                    runCatching { ctx.startActivity(intent) }
                                    b.ai.core.data.crash.CrashReport.ack(cdir)
                                },
                                onFeedback = {
                                    dropCrash()
                                    b.ai.core.data.crash.CrashReport.prefill =
                                        b.ai.core.data.crash.CrashReport.text(cdir)
                                    b.ai.core.data.crash.CrashReport.ack(cdir)
                                    nav.to("feedback")
                                },
                                onIgnore = {
                                    dropCrash()
                                    b.ai.core.data.crash.CrashReport.ack(cdir)
                                },
                            )
                        ToolUi.demo != null ->
                            ToolDetailDialog(
                                ToolUi.demo!!,
                                onClose = { ToolUi.demo = null },
                                onFeedback = { ToolUi.demo = null },
                            )
                        PrefUi.wizard ->
                            PrefWizardScreen(
                                onBack = { PrefUi.close() },
                                onDone = { PrefUi.finish() },
                            )
                        askView != null ->
                            AskSheet(
                                askView,
                                onEdit = { page, picked, custom, customOn ->
                                    Agent.editAsk(page, picked, custom, customOn)
                                },
                                onSubmit = { answers ->
                                    val drop = Agent.answerAsk(answers)
                                    if (drop != null) {
                                        if (drop.answers.any { it.isNotBlank() }) {
                                            val text = AskText.of(drop.questions, drop.answers)
                                            if (Cfg.askResume) Agent.send(text)
                                            else AskInbox.fill = text
                                        }
                                    }
                                },
                            )
                        pl != null -> PlanSheet(pl)
                        p != null -> ToolConfirmDialog(p)
                        ModReboot.pending.value.isNotEmpty() -> ModRebootDialog()
                        GhUi.mode.isNotEmpty() -> GhDialogs()
                        petPerm ->
                            PetPermAsk(
                                onClose = { petPerm = false },
                                onGrant = {
                                    petPerm = false
                                    b.ai.device.sys.host.PetGrant.grant(ctx) { r ->
                                        if (r.ok && Cfg.petGlobal) b.ai.device.pet.PetSvc.start(ctx)
                                    }
                                },
                                onOpen = {
                                    petPerm = false
                                    b.ai.device.sys.host.PetGrant.openOverlaySetting(ctx)
                                },
                            )
                        permNotice ->
                            PermNoticeDialog(
                                missing = missing,
                                onRetry = {
                                    permNotice = false
                                    permLauncher.launch(Perms.runtime().toTypedArray())
                                },
                                onSettings = {
                                    permNotice = false
                                    Perms.openAppSettings(ctx)
                                },
                                onClose = { permNotice = false },
                            )
                        upd != null -> UpdateDialog(upd) { UpdateUi.close() }
                        updHis != null -> UpdateHistoryDialog(updHis) { UpdateUi.close() }
                        updTip != null -> UpdateTipDialog(updTip) { UpdateUi.close() }
                        ann != null ->
                            AnnounceDialog(ann) {
                                if (!ann.always) Cfg.annSeen = ann.id
                                b.ai.ui.screen.settings.about.upd.AnnounceUi.close()
                            }
                        memOpen -> MemorySheet { memOpen = false }
                        A11yAuto.open.value -> A11yAutoDialog { A11yAuto.open.value = false }
                        A11ySetup.open.value ->
                            A11ySetupDialog {
                                A11ySetup.open.value = false
                                Cfg.a11yDone = true
                            }
                        starsOpen ->
                            StarSheet(
                                onClose = { starsOpen = false },
                                onOpen = { sid, mid ->
                                    starsOpen = false
                                    nav.to("chat")
                                    Agent.openSessionAt(sid, mid)
                                },
                            )
                        Rate.ask ->
                            StarDialog(manual = Rate.manual) { never ->
                                if (never) Cfg.noRate = true
                                if (!Rate.manual) Cfg.starShown = true
                                Rate.ask = false
                                Rate.manual = false
                            }
                        prefAsk ->
                            PrefAskDialog(
                                onLater = { never ->
                                    if (never) Cfg.prefNever = true
                                    prefAsk = false
                                },
                                onStart = {
                                    prefAsk = false
                                    PrefUi.open()
                                },
                            )
                        thinkLibOpen ->
                            ThinkLibDialog(
                                onLater = { _ ->
                                    ThinkLib.ack()
                                    thinkLibOpen = false
                                },
                                // The dialog shows its own progress and result, so the swap happens
                                // there and only the count comes back
                                onUpdate = { ThinkLib.apply() },
                                onFinish = { thinkLibOpen = false },
                            )
                        joinOpen ->
                            JoinGroupDialog { never ->
                                if (never) Cfg.joinDismissed = true
                                joinOpen = false
                            }
                        else -> Overlay.content?.invoke()
                    }
                },
            )
            if (GhWeb.open)
                GhWebPage(
                    onDone = {
                        GhWeb.open = false
                        GhUi.done()
                    },
                    onClose = { GhWeb.open = false },
                )
        }
    }
}

private fun depthOf(screen: String): Int =
    when (screen) {
        "setup" -> -1
        "chat" -> 0
        "settings" -> 1
        "pet",
        "workspace",
        "terminal",
        "plugins",
        "feedback" -> 2
        "fb_detail" -> 3
        else -> 1
    }