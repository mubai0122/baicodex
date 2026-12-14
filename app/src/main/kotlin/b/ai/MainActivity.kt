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
import b.ai.core.data.log.Logs
import b.ai.device.sys.a11y.AutoA11y
import b.ai.device.app.FChat
import b.ai.device.pet.Pet
import b.ai.device.sys.host.PetGrant
import b.ai.device.pet.PetSvc
import b.ai.net.api.site.Announce
import b.ai.ui.screen.settings.about.AnnounceUi
import b.ai.ui.overlay.Ime

import android.content.Context
import android.content.Intent
import android.app.Activity
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.tween
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.animation.core.Animatable
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import top.yukonga.miuix.kmp.nav.core.rememberNavSystemCornerRadius
import b.ai.ui.nav.Rt
import b.ai.ui.nav.navDepth
import b.ai.ui.nav.rememberNavi
import top.yukonga.miuix.kmp.nav.gesture.navSwipeDismiss
import top.yukonga.miuix.kmp.nav.transition.NavSwipeDirection
import androidx.compose.ui.graphics.Color as ComposeColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.Lang
import b.ai.core.perm.Perms
import b.ai.device.sys.alarm.Alarms
import b.ai.net.api.github.GitHubLogin
import b.ai.net.doc.Consent
import b.ai.net.doc.Isuse
import b.ai.net.api.update.Update
import b.ai.ui.screen.user.GhDialogs
import b.ai.ui.screen.user.GhUi
import b.ai.ui.screen.user.GhWeb
import b.ai.ui.screen.user.GhWebPage
import b.ai.ui.screen.settings.about.AnnounceDialog
import b.ai.ui.screen.settings.core.SeNav
import b.ai.ui.screen.settings.model.ModelDraft
import b.ai.ui.dialog.AskSheet
import b.ai.ui.dialog.CrashDialog
import b.ai.ui.dialog.CrashUi
import b.ai.ui.screen.settings.perm.A11yAuto
import b.ai.ui.screen.settings.perm.A11yAutoDialog
import b.ai.ui.screen.settings.perm.A11ySetup
import b.ai.ui.screen.settings.perm.A11ySetupDialog
import b.ai.ui.glass.BackdropHost
import b.ai.ui.screen.chat.main.ChatScreen
import b.ai.ui.overlay.DrawerCtl
import b.ai.ui.overlay.DrawerHost
import b.ai.ui.overlay.DrawerPanel
import b.ai.ui.screen.misc.FeedbackDetailScreen
import b.ai.ui.screen.misc.FeedbackScreen
import b.ai.ui.dialog.HaltDialog
import b.ai.ui.screen.settings.agent.IntentInbox
import b.ai.ui.screen.user.JoinGroupDialog
import b.ai.ui.screen.misc.OnboardingScreen
import b.ai.ui.screen.pref.PrefAskDialog
import b.ai.ui.screen.pref.PrefUi
import b.ai.ui.screen.pref.PrefWizardScreen
import b.ai.ui.dialog.Overlay
import b.ai.ui.dialog.PermNoticeDialog
import b.ai.ui.screen.pet.PetPermAsk
import b.ai.ui.screen.pet.PetScreen
import b.ai.ui.screen.settings.core.SettingsScreen
import b.ai.ui.screen.settings.ia.WorkspaceScreen
import b.ai.ui.screen.settings.ui.MemorySheet
import b.ai.ui.screen.misc.MigrateGate
import b.ai.ui.screen.chat.sheet.PlanSheet
import b.ai.ui.screen.settings.agent.DshScreen
import b.ai.ui.screen.plugins.PluginsScreen
import b.ai.ui.screen.user.StarSheet
import b.ai.ui.screen.user.Rate
import b.ai.ui.screen.user.StarDialog
import b.ai.ui.dialog.ToolConfirmDialog
import b.ai.ui.screen.chat.dialog.ToolDetailDialog
import b.ai.ui.screen.chat.dialog.ToolUi
import b.ai.ui.screen.misc.Tos
import b.ai.ui.screen.misc.TosScreen
import b.ai.ui.screen.settings.about.UpdateDialog
import b.ai.ui.screen.settings.about.UpdateHistoryDialog
import b.ai.ui.screen.settings.about.UpdateTipDialog
import b.ai.ui.screen.settings.about.UpdateUi
import b.ai.ui.theme.BaiTheme
import b.ai.core.model.voice.Speak
import b.ai.ui.theme.BgGray
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.coroutines.cancellation.CancellationException
import kotlin.system.exitProcess

/** Back-gesture probe: same line goes to the in-app log and to logcat, so it can be  * inspected both from 「设置→日志」 and from a shell (logcat -s BackProbe) */
private fun backLog(msg: String) {
    Logs.i("Back", msg)
    android.util.Log.i("BackProbe", msg)
}

class MainActivity : ComponentActivity() {
    //本次前台开始的时刻（elapsedRealtime），onPause 时结算成累计使用时长
    private var fgSince = 0L

    //换语言后要生效就得重建 Activity，所以 Context 在 attach 阶段就包成选定语言
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(Lang.wrap(newBase))
    } //包语言后的 Context
    //离开前台就把这段时长累加进 used_sec：只用来判定「用满 2 小时要不要邀请评价」
    override fun onPause() {
        if (fgSince > 0) {
            val add = ((SystemClock.elapsedRealtime() - fgSince) / 1000L).toInt()
            if (add > 0) Cfg.usedSec = Cfg.usedSec + add
            fgSince = 0L
        }
        super.onPause()
    } //累计前台时长
    //进程退出前把 TTS 引擎关掉，否则念到一半退出会漏声音
    override fun onDestroy() {
        Speak.release()
        super.onDestroy()
    } //释放朗读引擎

    /** 禁止截图：加上 FLAG_SECURE 后截屏与录屏拿到的就是黑屏，设置里改开关时即时生效 */
    fun applySecure(on: Boolean) {
        if (on) window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        else window.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
    } //防截取标记

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val tf = android.os.SystemClock.uptimeMillis()
        readTaskPrompt(intent)
        //禁止截图：开关开着就在最早期给窗口打上防截取标记，系统层直接取不到画面
        applySecure(Cfg.noShot)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        //键盘高度兜底：部分 ROM（鸿蒙 4）不上报 ime insets，靠它把输入框顶上来
        b.ai.ui.overlay.Ime.attach(this)
        //注意：这里绝不能挂常驻 enabled 的 OnBackPressedCallback。
        //官方文档明确写着「App 在 default/overlay 优先级持有一个 enabled 的返回回调，系统就不再跑
        //预测性返回动画，而是把整个返回交给你」——实测就是 progress 恒 0、touchX 恒为起点、整次
        //手势只有 3~4 帧。没有回调时系统按默认语义处理（能退栈就退栈，退无可退就 finish）。
        backLog(
            "onCreate sdk=" + android.os.Build.VERSION.SDK_INT +
                " target=" + applicationInfo.targetSdkVersion
        )
        setContent {
            BaiTheme {
                Root()
                android.util.Log.w("Boot", "composition done +" + (android.os.SystemClock.uptimeMillis() - tf) + "ms")
            }
        }
        val vto = window.decorView.viewTreeObserver
        vto.addOnDrawListener(object : android.view.ViewTreeObserver.OnDrawListener {
            //只记第一帧：OnDrawListener 每帧都会回调，这里若没摘干净就是每帧一条日志（实测 368 条）
            private var done = false
            override fun onDraw() {
                if (done) return
                done = true
                android.util.Log.w("Boot", "first frame drawn +" + (android.os.SystemClock.uptimeMillis() - tf) + "ms")
                //派发中直接 remove 不生效，挪到下一帧之前再摘
                window.decorView.post { runCatching { vto.removeOnDrawListener(this) } }
            }
        })
    } //入口：透明状态栏/导航条 + 浅色主题

    //每次回到前台补一次无障碍：系统常把它掐掉，Shizuku 在的话直接写回 secure 设置
    override fun onResume() {
        super.onResume()
        //回到前台重新开始计时，并顺手判一次要不要弹评价调研
        fgSince = SystemClock.elapsedRealtime()
        Rate.check()
        //悬浮聊天窗：开关开着就补挂一次，进程重启后窗口是会丢的
        if (Cfg.fcOn) runCatching { b.ai.device.app.FChat.show(this) }
        if (!b.ai.device.sys.a11y.AutoA11y.need(this)) return
        Thread({ runCatching { b.ai.device.sys.a11y.AutoA11y.run(this) } }, "auto-a11y").apply { isDaemon = true }.start()
    } //自动补无障碍

    //通知点开而不是冷启动时也会走这里，重新把任务内容送进输入框
    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        readTaskPrompt(intent)
    }

    private fun readTaskPrompt(i: Intent?) {
        val p = i?.getStringExtra(Alarms.EXTRA_PROMPT) ?: return
        if (p.isNotBlank()) {
            IntentInbox.prompt = p
            i.removeExtra(Alarms.EXTRA_PROMPT)
        }
    } //取出定时任务携带的提示词
}

@Composable
private fun Root() {
    //返回探针：BackHandler 全靠这个所有者注册。
    //为 null 就说明整条返回链根本没挂上（所有返回都会静默失效），日志里一眼能看出来
    val backOwner = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
    LaunchedEffect(Unit) {
        backLog("dispatcherOwner=" + (backOwner != null) + " activity=" + (backOwner?.javaClass?.simpleName ?: "null"))
    }
    //启动门：检测到旧版工作区就必须先迁移，没迁完不进主界面（详情见 MigrateGate）
    var gateOpen by remember { mutableStateOf(true) }
    if (gateOpen) {
        MigrateGate { gateOpen = false }
        return
    }
    //协议版本先按本地兜底版本判：服务端版本在后台刷新，网络绝不许挡首帧
    var needTos by remember { mutableStateOf(Cfg.tosAgreed < Tos.version()) }
    //后台刷一次远端版本：刷到比本地已同意版本更高，再补弹一次（只会弹一次，同意后版本就对齐了）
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
    //页面栈交给 miuix NavDisplay 管：screen 只是栈顶 id 的只读视图，
    //跳页统一走 nav.to("xxx")，入栈 / 同级替换 / 回退由 Navi 决定
    val nav = rememberNavi(if (Cfg.onboarded) Rt.Chat else Rt.Setup)
    val screen = nav.current.id
    //抽屉动效自己管：进度 0..1，动画中途换目标就从当前位置接着走（打断）
    val scope = rememberCoroutineScope()
    val drawerCtl = remember { DrawerCtl() }
    val ctx = LocalContext.current
    //进应用即申请全部运行期权限：拒绝过一次之后只提示、不反复弹系统框
    var missing by remember { mutableStateOf(Perms.missing(ctx)) }
    var permNotice by remember { mutableStateOf(false) }
    //桌宠默认全局展示：没悬浮窗权限就先弹一次授权
    var petPerm by remember { mutableStateOf(false) }
    //收藏夹面板：必须挂在根弹窗层，抽屉内部挂弹窗会被抽屉盖住且无法点外部关闭
    var starsOpen by remember { mutableStateOf(false) }
    //永久记忆面板：同样走根弹窗层
    var memOpen by remember { mutableStateOf(false) }
    //跟手进度：边缘侧滑写进来，二级页据此位移、缩放、淡出
    var backFx by remember { mutableFloatStateOf(0f) }
    //侧滑进度源：miuix NavSwipeDismiss 要求调用方持有一个 Animatable，
    //它自己负责边缘起手、方向仲裁和松手后的 settle 动画
    val swipeProg = remember { Animatable(0f) }
    LaunchedEffect(swipeProg) {
        snapshotFlow { swipeProg.value }.collect { backFx = it }
    }
    //设置页从哪一页进：聊天页的模型面板点「模型配置」直接落到模型 tab
    var settingsTab by remember { mutableStateOf(0) }
    //反馈详情页看哪一条：从反馈页点「我的反馈」进来时带上编号
    var fbId by remember { mutableStateOf(0) }
    val permLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        missing = Perms.missing(ctx)
        permNotice = missing.isNotEmpty()
    }
    //停机开关：服务端说停止运营就只留退出提示，别的弹窗一律不参与
    var halted by remember { mutableStateOf(false) }
    // Crashing run left a snapshot behind: offer it once, read lazily so a broken dir never blocks boot
    var crashDir by remember { mutableStateOf(runCatching { b.ai.core.data.crash.CrashReport.pending() }.getOrNull()) }
    //「加入我们」卡片：更新卡片关掉之后再弹，同一版本只弹一次
    var joinOpen by remember { mutableStateOf(false) }
    //Personal preference offer: asked once per launch until the wizard is finished or dismissed for good
    var prefAsk by remember { mutableStateOf(false) }
    //启动检查是否已经走完：没走完不弹群卡片，免得抢在更新卡片前面
    var updChecked by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        Agent.ensureSession()
        if (missing.isNotEmpty()) permLauncher.launch(Perms.runtime().toTypedArray())
        //停机开关先读：关掉之后检查更新没有意义，直接进退出分支
        if (!withContext(Dispatchers.IO) { Isuse.on() }) {
            halted = true
            return@LaunchedEffect
        }
        //启动静默检查更新：确实有新版本才弹卡片，网络失败一声不响
        val info = withContext(Dispatchers.IO) { runCatching { Update.check() }.getOrNull() }
        if (info != null && info.updateEnabled && info.hasUpdate) UpdateUi.prompt = info
        updChecked = true
        //公告：always=true 的每次都弹，否则同一 id 只弹一次；拉不到就当没有
        val annItem = withContext(Dispatchers.IO) { runCatching { b.ai.net.api.site.Announce.check() }.getOrNull() }
        if (annItem != null && (annItem.always || Cfg.annSeen != annItem.id)) b.ai.ui.screen.settings.about.AnnounceUi.cur = annItem
    }

    val upd = UpdateUi.prompt
    val updHis = UpdateUi.history
    val updTip = UpdateUi.tip
    val ann = b.ai.ui.screen.settings.about.AnnounceUi.cur
    //群卡片要等更新卡片关掉：先看完版本更新再邀请进群，避免两张卡片抢同一个槽
    LaunchedEffect(updChecked, upd, updHis) {
        if (!updChecked || halted || upd != null || updHis != null) return@LaunchedEffect
        if (!Cfg.onboarded || Cfg.joinDismissed || Cfg.joinSeen >= Update.clientCode()) return@LaunchedEffect
        Cfg.joinSeen = Update.clientCode()
        joinOpen = true
    }
//独立的无障碍激活流程：引导走完（进主界面）就弹一次，系统里已经开着也照样走；跑完记一笔
    LaunchedEffect(Cfg.onboarded) {
        if (Cfg.onboarded && !Cfg.a11yDone) A11ySetup.open.value = true
    }
    // Personal preference offer: only after a working model exists and nothing was collected yet
    LaunchedEffect(Cfg.onboarded, updChecked) {
        if (!Cfg.onboarded || !updChecked) return@LaunchedEffect
        if (!Cfg.ready || Cfg.prefDone || Cfg.prefNever) return@LaunchedEffect
        // Let the update and announcement cards go first, they carry higher priority
        if (upd != null || updHis != null || ann != null) return@LaunchedEffect
        prefAsk = true
    }
    val active = halted || joinOpen || prefAsk || PrefUi.wizard || Rate.ask || GhUi.mode.isNotEmpty() || Agent.pending != null || Agent.ask != null || Agent.plan != null || Overlay.active || permNotice || (upd != null) || updHis != null || ann != null ||
        starsOpen || memOpen || A11ySetup.open.value || A11yAuto.open.value ||
        // Crash card counts as an overlay too, otherwise the root layer never renders it
        crashDir != null || CrashUi.demo != null ||
        // Developer preview of the tool card, same reason
        ToolUi.demo != null
    val dialogOn = active
    //抽屉开合只订阅布尔，不读进度：组合期读 anim.value 会让抽屉每移一帧就重组整个 Root
    val drawerActive by produceState(initialValue = drawerCtl.active, drawerCtl) {
        snapshotFlow { drawerCtl.active }.distinctUntilChanged().collect { value = it }
    }
    //抽屉一开始动就起模糊，不等抽屉动画跑完，视觉上才是跟手
    //（上一版改成"停稳才糊"，观感上变成开完才突然糊一下，不跟手，退回跟手方案；
    // 真正的掉帧靠正文层去 3D + 抽屉期间玻璃降档解决）
    val drawerOpening = drawerActive
    val anyOverlay = active || drawerOpening

    //深色模式下状态栏/导航条要换成浅色图标，不然黑图标贴在深底上看不见
    val wantDark = when (Cfg.darkTheme) {
        1 -> false
        2 -> true
        else -> androidx.compose.foundation.isSystemInDarkTheme()
    }
    val act = ctx as? ComponentActivity
    LaunchedEffect(wantDark) {
        act?.enableEdgeToEdge(
            statusBarStyle = if (wantDark) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
            navigationBarStyle = if (wantDark) SystemBarStyle.dark(Color.TRANSPARENT)
            else SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        )
    }

    //只在启动时判一次：无障碍在跑或者已有悬浮窗权限就不会弹
    LaunchedEffect(Unit) {
        if (Cfg.petOn && Cfg.petGlobal && Cfg.onboarded && !b.ai.device.pet.Pet.canShow(ctx)) petPerm = true
    }
    // Back gesture entry points: the drawer, the root panels, the unsaved form guard and the
    // predictive callback below are the only consumers. Anything else falls through to the
    // system, which keeps its own predictive exit animation
    /** 一次返回：设置页先退它的二级栈，其余页面退一层导航栈 */
    fun goBackOnce() {
        if (screen == "settings" && SeNav.stack.isNotEmpty()) {
            SeNav.pop()
        } else {
            nav.back()
        }
    }

    //返回总入口：面板 → 未保存表单 → 页面栈，顺序和改造前的 BackHandler 优先级一致。
    //NavDisplay 会独占系统返回事件，所以返回逻辑集中在这里，不再额外注册 BackHandler
    val backable = screen == "settings" || screen == "pet" || screen == "workspace" ||
        screen == "plugins" || screen == "dsh"
    val pageBackOn = backable && !drawerActive && !(screen == "settings" && ModelDraft.dirty)

    /** 一次返回：面板先关，表单先过守卫，最后才退一层页面 */
    fun backAll() {
        when {
            //抽屉开着先收抽屉
            drawerActive && drawerCtl.wantOpen.value -> drawerCtl.close()
            //内置网页 / 收藏夹 / 记忆面板开着时先关它们
            GhWeb.open -> GhWeb.open = false
            starsOpen -> starsOpen = false
            memOpen -> memOpen = false
            //模型配置表单有未保存改动时先过 guard
            screen == "settings" && ModelDraft.dirty -> ModelDraft.guard {
                if (SeNav.stack.isNotEmpty()) SeNav.pop() else nav.back()
            }
            pageBackOn -> goBackOnce()
        }
    }

    //当前这次返回是否该由页面层处理：抽屉、内置网页、收藏夹、记忆面板、二级页面
    val anyPanel = (drawerActive && drawerCtl.wantOpen.value) || GhWeb.open || starsOpen || memOpen
    val returnable = pageBackOn || anyPanel
    //预测性返回（官方写法：manifest 的 enableOnBackInvokedCallback + PredictiveBackHandler）：
    //手势进度直接驱动页面跟手，跨过阈值松手才真的返回，中途放弃页面自己弹回
    PredictiveBackHandler(enabled = returnable && Cfg.predictiveBack) { progress ->
        try {
            progress.collect { e -> backFx = e.progress }
            backAll()
        } finally {
            backFx = 0f
        }
    }
    //关掉预测性返回（或系统不给这个能力）时退回普通返回：一步返回，不做跟手动画
    BackHandler(enabled = returnable && !Cfg.predictiveBack) { backAll() }

    //抽屉放在背景层外面，否则它自己也会被录进模糊层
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
                //工作区入口：极简外观下从顶栏移到抽屉，夹在头像右侧与关闭键左侧之间
                onOpenWorkspace = {
                    nav.to("workspace")
                    drawerCtl.close()
                },
                onClose = { drawerCtl.close() }
            )
        }
    ) {
        //键盘：官方上报走 WindowInsets.ime，不上报的 ROM（鸿蒙 4 这类）才用 Ime.fallback 补。
        //两者互斥（Ime 里官方有值时 fallback 归零），所以不会叠出双倍留白
        val imeFallbackDp = with(LocalDensity.current) { b.ai.ui.overlay.Ime.fallback.toDp() }
        //聊天页自己把键盘留白加在输入区上：这里再套一层就是双份，而且键盘动画每秒几十帧改 padding，整页都要重排
        val imeMod = if (screen == "chat") Modifier
        else Modifier.padding(bottom = imeFallbackDp).windowInsetsPadding(WindowInsets.ime)
        //Probe: records whether the swipe dismiss is armed at all on this screen, so a
        //missing gesture can be told apart from a missing switch or a wrong page
        val swipeArmed = Cfg.edgeSwipe && pageBackOn && !dialogOn
        LaunchedEffect(swipeArmed, screen) {
            backLog("swipe armed=" + swipeArmed + " edge=" + Cfg.edgeSwipe +
                " pageBack=" + pageBackOn + " dialog=" + dialogOn + " screen=" + screen)
        }
        Box(
            Modifier
                .fillMaxSize()
                .background(BgGray)
                .then(imeMod)
                //全局侧滑：miuix NavSwipeDismiss 负责边缘起手、方向仲裁与松手 settle，
                //我们只把它的进度同步给页面的跟手动画，提交时才真正退一层栈
                .navSwipeDismiss(
                    enabled = swipeArmed,
                    direction = if (LocalLayoutDirection.current == LayoutDirection.Rtl)
                        NavSwipeDirection.RightToLeft else NavSwipeDirection.LeftToRight,
                    animatedTop = swipeProg,
                    topIndex = 0,
                    onCommit = {
                        scope.launch {
                            //先复位再退栈：反序会让新页面先渲染一帧进度为 1 的位移
                            swipeProg.snapTo(0f)
                            nav.back()
                        }
                    },
                    onCancel = { backLog("swipe cancel p=" + swipeProg.value) }
                )
        ) {
            BackdropHost(
                active = anyOverlay,
                scrim = dialogOn,
                content = {
                    Box(Modifier.fillMaxSize()) {
                        //页面切换参数照抄 miuix NavTransitions.MiuixDefault（反编译得到的默认值）：
                        //新页从 25% 偏移起手、透明度 0.9→1；旧页整屏反向推出，过程中压暗 0.5
                        //NavDisplay 本身在 miuix-nav 0.9.5-rc01 里是 internal，所以宿主仍用 AnimatedContent，
                        //但位移、透明度、时长、圆角裁切、侧滑手势全部对齐同一套观感
                        val corner = rememberNavSystemCornerRadius()
                        AnimatedContent(
                            targetState = nav.current,
                            transitionSpec = {
                                val forward = navDepth(targetState.id) > navDepth(initialState.id)
                                if (forward) {
                                    (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { w -> -(w * 0.25f).toInt() } +
                                        fadeIn(tween(320), initialAlpha = 0.9f)) togetherWith
                                        (slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { w -> w } +
                                            fadeOut(tween(0)))
                                } else {
                                    (slideInHorizontally(tween(320, easing = FastOutSlowInEasing)) { w -> w } +
                                        fadeIn(tween(320), initialAlpha = 0.9f)) togetherWith
                                        (slideOutHorizontally(tween(320, easing = FastOutSlowInEasing)) { w -> -(w * 0.25f).toInt() } +
                                            fadeOut(tween(0)))
                                }
                            },
                            label = "screen"
                        ) { cur ->
                            //整屏按系统圆角裁切，和 NavDisplayEffects 的 cornerClip 一致
                            Box(Modifier.fillMaxSize().clip(RoundedCornerShape(corner))) {
                                when (cur) {
                                    Rt.Setup -> OnboardingScreen { nav.to("chat") }
                                    Rt.Settings -> SettingsScreen(
                                        backProgress = backFx,
                                        initialTab = settingsTab,
                                        onBack = { nav.to("chat") },
                                        onOpenFeedback = { nav.to("feedback") },
                                        onOpenPet = { nav.to("pet") },
                                        //dsh 引擎全屏页（设置 → 扩展 → dsh 引擎）
                                        onOpenDsh = { nav.to("dsh") },
                                        //收藏夹与记忆面板都挂在根弹窗层，设置页只负责发信号
                                        onOpenStars = { starsOpen = true },
                                        onOpenMemory = { memOpen = true },
                                        //设置 → 收藏夹 → 「打开」：切回聊天页并定位到那条消息，设置栈一起拍平
                                        onOpenChatMsg = { sid, mid ->
                                            SeNav.clear()
                                            nav.to("chat")
                                            Agent.openSessionAt(sid, mid)
                                        }
                                    )
                                    Rt.Pet -> PetScreen(backProgress = backFx, onBack = { nav.to("settings") })
                                    Rt.Workspace -> WorkspaceScreen(backProgress = backFx, onBack = { nav.to("chat") })
                                    Rt.Feedback -> FeedbackScreen(
                                        onBack = { nav.to("settings") },
                                        onOpenDetail = { id -> fbId = id; nav.to("fb_detail") }
                                    )
                                    Rt.FbDetail -> FeedbackDetailScreen(fbId) { nav.to("feedback") }
                                    Rt.Plugins -> PluginsScreen(backProgress = backFx, onBack = { nav.to("chat") })
                                    //dsh 引擎：设置 → 扩展 → dsh 引擎 进来的全屏 dsh 界面
                                    Rt.Dsh -> DshScreen(backProgress = backFx, onBack = { nav.to("settings") })
                                    Rt.Chat -> ChatScreen(
                                        onOpenDrawer = { drawerCtl.open() },
                                        onOpenSettings = { t ->
                                            settingsTab = t
                                            nav.to("settings")
                                        },
                                        onOpenWorkspace = { nav.to("workspace") },
                                        onOpenFeedback = { nav.to("feedback") }
                                    )
                                }
                            }
                        }
                    }
                },
                overlay = {
                    val p = Agent.pending
                    val q = Agent.ask
                    val pl = Agent.plan
                    // Crash card source: a real pending snapshot from the last launch, or a
                    // synthetic one the developer panel just injected for a layout preview
                    val cdir = crashDir ?: CrashUi.demo
                    // Closing the card has to clear both sources, the demo slot included
                    fun dropCrash() { crashDir = null; CrashUi.demo = null }
                    when {
                        //停机是最高优先级：别的弹窗一律让位，只剩退出
                        halted -> HaltDialog {
                            (ctx as? Activity)?.finishAffinity()
                            exitProcess(0)
                        }
                        // Crash card: the previous run died, offer the snapshot before anything else
                        cdir != null -> CrashDialog(
                            showMail = b.ai.core.data.crash.CrashReport.DEV_MAIL.isNotBlank(),
                            onShare = {
                                dropCrash()
                                val zip = b.ai.core.data.crash.CrashReport.zip(cdir)
                                if (zip != null) b.ai.core.data.io.Opener.share(ctx, zip.absolutePath)
                                b.ai.core.data.crash.CrashReport.ack(cdir)
                            },
                            onMail = {
                                dropCrash()
                                val intent = Intent(Intent.ACTION_SENDTO).apply {
                                    data = android.net.Uri.parse("mailto:" + b.ai.core.data.crash.CrashReport.DEV_MAIL)
                                    putExtra(Intent.EXTRA_SUBJECT, b.ai.core.data.crash.CrashReport.mailSubject())
                                    putExtra(Intent.EXTRA_TEXT, b.ai.core.data.crash.CrashReport.mailBody(cdir))
                                }
                                runCatching { ctx.startActivity(intent) }
                                b.ai.core.data.crash.CrashReport.ack(cdir)
                            },
                            onFeedback = {
                                dropCrash()
                                // Hand the snapshot text to the feedback page and open it pre-filled
                                b.ai.core.data.crash.CrashReport.prefill =
                                    b.ai.core.data.crash.CrashReport.text(cdir)
                                b.ai.core.data.crash.CrashReport.ack(cdir)
                                nav.to("feedback")
                            },
                            onIgnore = {
                                dropCrash()
                                b.ai.core.data.crash.CrashReport.ack(cdir)
                            }
                        )
                        // Tool card preview from the developer panel: synthetic message, real card
                        ToolUi.demo != null -> ToolDetailDialog(
                            ToolUi.demo!!,
                            onClose = { ToolUi.demo = null },
                            onFeedback = { ToolUi.demo = null }
                        )
                        //Personal preference wizard: a full screen page, so it goes above every card
                        PrefUi.wizard -> PrefWizardScreen(
                            onBack = { PrefUi.close() },
                            //Onboarding continues on its own once it sees PrefUi.backToSetup
                            onDone = { PrefUi.finish() }
                        )
                        q != null -> AskSheet(q)
                        pl != null -> PlanSheet(pl)
                        p != null -> ToolConfirmDialog(p)
                        //GitHub 账号卡：抽屉只改 GhUi.mode，卡片统一挂在这一层
                        GhUi.mode.isNotEmpty() -> GhDialogs()
                        // 中转站账号卡已下线
                        // VbaiUi.open -> VbaiDialogs()
                        petPerm -> PetPermAsk(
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
                            }
                        )
                        permNotice -> PermNoticeDialog(
                            missing = missing,
                            onRetry = {
                                permNotice = false
                                permLauncher.launch(Perms.runtime().toTypedArray())
                            },
                            onSettings = {
                                permNotice = false
                                Perms.openAppSettings(ctx)
                            },
                            onClose = { permNotice = false }
                        )
                        upd != null -> UpdateDialog(upd) { UpdateUi.close() }
                        updHis != null -> UpdateHistoryDialog(updHis) { UpdateUi.close() }
                        updTip != null -> UpdateTipDialog(updTip) { UpdateUi.close() }
                        ann != null -> AnnounceDialog(ann) {
                            //always=true 的公告不记已读，下次进应用还弹
                            if (!ann.always) Cfg.annSeen = ann.id
                            b.ai.ui.screen.settings.about.AnnounceUi.close()
                        }
                        memOpen -> MemorySheet { memOpen = false }
                        //独立激活流程优先于聊天页的失败弹窗，避免两个弹窗抢同一个 Overlay 槽
                        //一键激活优先：它本身就是从无障碍卡片点出来的，别被激活流程弹窗压住
                        A11yAuto.open.value -> A11yAutoDialog { A11yAuto.open.value = false }
                        A11ySetup.open.value -> A11ySetupDialog {
                            A11ySetup.open.value = false
                            Cfg.a11yDone = true
                        }
                        starsOpen -> StarSheet(
                            onClose = { starsOpen = false },
                            onOpen = { sid, mid ->
                                starsOpen = false
                                nav.to("chat")
                                //带上消息 id：聊天页会把那条滚到可见位置，而不是直接落在最新一条
                                Agent.openSessionAt(sid, mid)
                            }
                        )
                        //评价调研：用满 2 小时才出现，弹过或用户关掉就再也不来
                        Rate.ask -> StarDialog(manual = Rate.manual) { never ->
                            if (never) Cfg.noRate = true
                            //手动点开的这次不算「已经弹过」，不改 starShown，将来自动邀请照旧
                            if (!Rate.manual) Cfg.starShown = true
                            Rate.ask = false
                            Rate.manual = false
                        }
                        //Personal preference offer: below the launch cards, above nothing else
                        prefAsk -> PrefAskDialog(
                            onLater = { never ->
                                if (never) Cfg.prefNever = true
                                prefAsk = false
                            },
                            onStart = {
                                prefAsk = false
                                PrefUi.open()
                            }
                        )
                        //群卡片排在最后：其它弹窗都在它之上，勾了永不提醒就彻底不弹
                        joinOpen -> JoinGroupDialog { never ->
                            if (never) Cfg.joinDismissed = true
                            joinOpen = false
                        }
                        else -> Overlay.content?.invoke()
                    }
                }
            )
            //GitHub 内置登录页：全屏盖在最上层，登录成功后自动收起
            if (GhWeb.open) GhWebPage(
                onDone = {
                    GhWeb.open = false
                    GhUi.done()
                },
                onClose = { GhWeb.open = false }
            )
        }
    }
} //根容器：抽屉 + 内容层录制 + 卡片区真模糊 + 全局弹窗层
// 页面层级：数值越大越深，用来判定这次切换是进入还是退回
private fun depthOf(screen: String): Int = when (screen) {
    "setup" -> -1
    "chat" -> 0
    "settings" -> 1
    "pet", "workspace", "plugins", "feedback" -> 2
    "fb_detail" -> 3
    else -> 1
}