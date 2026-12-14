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
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.drawscope.clipRect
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
import java.text.SimpleDateFormat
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

/** 输入框占位提示候选：设置→外观 里填多行就每行一条随机轮换；没填就是「请输入问题」 */
internal fun hintPool(ctx: Context): List<String> {
    val custom = Cfg.hintText.lines().map { it.trim() }.filter { it.isNotEmpty() }
    return custom.ifEmpty { listOf(ctx.getString(R.string.cs_hint)) }
} //占位提示候选

/** 对话主界面 */
@Composable
fun ChatScreen(
    onOpenDrawer: () -> Unit,
    onOpenSettings: (Int) -> Unit = {},
    //工作区绑定已经改成独立页面，这里只发跳转信号
    onOpenWorkspace: () -> Unit = {},
    // 工具卡片的「一键反馈」：报告正文先塞进 ToolReport.prefill，再跳反馈页消费一次
    onOpenFeedback: () -> Unit = {}
) {
    val ctx = LocalContext.current
    var input by remember { mutableStateOf("") }
    //待发送附件在下面声明，这里先留一个「草稿载入完成」的标记，避免载入前就被写回覆盖
    var draftReady by remember { mutableStateOf(false) }
    //随机 placeholder：候选来自设置（默认「请输入问题」），发送后重抽一次
    val hintWords = hintPool(LocalContext.current)
    var hint by remember(hintWords) { mutableStateOf(hintWords.random()) }
    //错误回复「去配置」：缺模型跳到模型配置子页，缺权限去外观页（2），缺环境去扩展页（3）
    //底栏顺序：0 对话 / 1 模型 / 2 外观 / 3 扩展 / 4 统计 / 5 关于
    //只切 tab 会停在「模型」分类首页，还得再点一次，所以顺手把「模型配置」子页压栈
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
    var menuFor by remember { mutableStateOf<ChatMsg?>(null) }
    //「复制部分内容」的全文面板：跟操作菜单分开，菜单关掉它才出现
    var copyPartFor by remember { mutableStateOf<ChatMsg?>(null) }
    //摘要卡片的菜单：重新总结 / 加指令重总结；sumNote 为真时弹指令输入框
    var sumMenu by remember { mutableStateOf<ChatMsg?>(null) }
    var sumNote by remember { mutableStateOf(false) }
    var promptReq by remember { mutableStateOf<PromptReq?>(null) }
    // 正在编辑重发的那条消息：非空时发送不走普通 send，而是把这一条改成新版本
    var editFor by remember(Agent.sessionId) { mutableStateOf<Long?>(null) }
    //上下文用量小卡片：原来走根弹窗层是一张居中大卡，现在改成贴顶栏预算环的小卡片
    var ctxOpen by remember { mutableStateOf(false) }
    //预算环在根坐标系里的右下角，小卡片按它锚定
    var ctxRingX by remember { mutableIntStateOf(0) }
    var ctxRingY by remember { mutableIntStateOf(0) }
    //信息面板只允许开一个：六个布尔量各自为政会让「点模型却弹出运行模式」这类串台必然发生
    var panel by remember { mutableStateOf(InfoPanel.None) }
    //面板锚点：只在点下去那一刻写入，绝不能在布局回调里写，否则页面一重排就会把锚点冲掉
    var panelAnchor by remember { mutableStateOf(Rect.Zero) }
    //顶栏角色胶囊自己的矩形：布局回调只写这一份，点它时再搬进 panelAnchor
    var rPersona by remember { mutableStateOf(Rect.Zero) }
    //智能体切换：点副标题里「头像 + 名字」，从原位缩放展开一块玻璃弹窗（只切换，不提供编辑入口）
    var showPersona by remember { mutableStateOf(false) }
    val personaAnchor = rememberGlassPopupAnchor()
    //整页在根坐标系里的上下边（像素）：面板往上顶 / 往下翻都按这两个值算，容器不在 (0,0) 也不会偏
    var rootTop by remember { mutableIntStateOf(0) }
    var rootBottom by remember { mutableIntStateOf(0) }
    //根容器左右边（像素）：裁剪容器要按卡片矩形的左右内缩量对齐
    var rootLeft by remember { mutableIntStateOf(0) }
    var rootRight by remember { mutableIntStateOf(0) }
    //输入区实测高度：点空白收起的遮罩只铺到输入区上沿，胶囊还要能继续点
    var inputH by remember { mutableIntStateOf(0) }
    //输入栏浮层顶边（屏幕坐标）：卡片底边 = 顶边 + inputH，跟导航条内边距取到多少无关
    var inputTopY by remember { mutableIntStateOf(0) }
    //输入框玻璃卡片本体的屏幕矩形：由 InputBar 实测上报，裁剪边界与圆角都以它为准
    var inputCardRect by remember { mutableStateOf(Rect.Zero) }
    //键盘上移量（px）：输入栏不再走 imePadding（布局阶段），改成整块搬到绘制层做平移
    val imeLift = remember { Animatable(0f) }
    //输入栏静止时底部与屏幕底之间的间隙（px）：就是导航条/手势条那一段。
    //注意不能用 WindowInsets.navigationBars 取——在本层级它已被上层消费，getBottom 读到的是 0
    //（实测日志：ime 1072 时输入栏只上移 1072，底部残留 98px 空缝，正是这段没减掉）。
    //所以直接实测：静止底边离屏幕底多远，键盘弹起后就吃掉多远
    var bottomGapPx by remember { mutableIntStateOf(0) }
    //键盘原始 inset（立即更新，不等落地）：只用来判断「现在键盘到底在不在」，
    //不能用 imeLayoutPx 判断——它要等 340ms 才落地，这 340ms 里输入栏其实已经上移了，
    //拿它当「键盘已收起」的判据会把上移后的卡片底边误当成静止底边（视口被压成 113dp，正文全被裁掉）
    var imeRawPx by remember { mutableIntStateOf(0) }
    //键盘位移「已停稳」标志（true = 没有位移动画在跑）：只在起停各翻一次，
    //供布局回调判断能不能采样——布局回调里每帧写 state 会让整条输入栏（含文本测量）每帧重测
    var imeSettled by remember { mutableStateOf(true) }
    //布局回调挂在 Unit key 上不会随参数重建，必须用 rememberUpdatedState 拿最新值
    val imeSettledRef = rememberUpdatedState(imeSettled)
    //抽屉把正文整体推开的距离（px）：只在回调里读，不订阅动画
    val drawerShiftPx = b.ai.ui.overlay.LocalDrawerShift.current
    //窗口级导航条高度（px）：Compose 的 WindowInsets.navigationBars 在本层级被上层消费后读到 0，
    //所以直接问 window 要原始 insets。只在键盘收起时刷新，避免键盘态把它冲成 0
    val rootView = androidx.compose.ui.platform.LocalView.current
    var winNavPx by remember { mutableIntStateOf(0) }
    //诊断输出：logcat 被自家 Provider 的对话日志刷爆了，改写到 cache 目录，排查完整块删掉
    val diagCtx = androidx.compose.ui.platform.LocalContext.current
    val diagFile = remember(diagCtx) { java.io.File(diagCtx.cacheDir, "chatview.log") }
    val diag = remember(diagFile) { b.ai.ui.screen.chat.main.DiagLog(diagFile) }
    LaunchedEffect(Unit) {
        //上一次上报的值与时间戳：用来判断系统是「逐帧上报动画」还是「只报终值突变」
        var lastPx = -1
        var lastAt = 0L
        snapshotFlow { Ime.inset }.collect { px ->
            //诊断：记录系统上报的原始值，排查键盘弹起后正文消失时要用（排查完可删）
            android.util.Log.d("ChatView", "ime.inset=$px fallback=${Ime.fallback}")
            diag.line("ime.inset=$px fallback=${Ime.fallback}")
            imeRawPx = px
            //位移开始前先把「停稳」放掉，动画结束后再置真（只在两次翻转时写状态）
            if (imeSettled) imeSettled = false
            val now = System.nanoTime()
            val gapMs = if (lastAt == 0L) Long.MAX_VALUE else (now - lastAt) / 1_000_000L
            //两次上报间隔 <70ms ⇒ 系统正逐帧推进键盘动画，直接 snapTo 跟着走，叠缓动会慢半拍；
            //间隔很大 ⇒ ROM 只报一次终值（本机实测就是这种），这时候 snapTo 会让输入栏先于键盘瞬移到顶，
            //必须自己补一段和键盘持平的 tween，两段动画才咬得住
            val perFrame = gapMs < 70L && px != lastPx
            lastPx = px
            lastAt = now
            //上移量 = ime - 底部间隙（键盘吃掉导航条那一段），否则会多留一条 nav 高的空缝
            val target = (px - bottomGapPx).coerceAtLeast(0).toFloat()
            if (px > 0 && Ime.fallback == 0 && perFrame) imeLift.snapTo(target)
            else imeLift.animateTo(
                target,
                tween(if (px > 0) 300 else 220, easing = LinearOutSlowInEasing)
            )
            //位移动画收尾：布局回调从这里之后才允许重新采样（卡片矩形、输入栏顶边）
            imeSettled = true
        }
    }//键盘上移量
    //键盘的「布局落地值」：动画期间布局一律不动（否则 LazyColumn 每帧重排，就是原来的卡顿来源），
    //等位移动画停稳后再一次性把列表视口缩到位——这一步必须做，不然列表的滚动范围还是整屏，
    //最后几条消息会被键盘永远压在下面，滚不上来
    var imeLayoutPx by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        snapshotFlow { Ime.inset }.collectLatest { px ->
            if (px == imeLayoutPx) return@collectLatest
            //等位移动画（300ms）停稳后再落地；这里等 380ms 留一段余量
            delay(380)
            imeLayoutPx = px
            diag.line("settle imeLayout=$px")
        }
    }//键盘布局落地值
    //顶栏高度：顶栏从布局里拿出来浮在内容上以后，列表要靠它算顶部内边距，测到一次就固定
    var topBarH by remember { mutableIntStateOf(0) }
    //聊天页玻璃采样源：列表与输入栏整片画进这张纹理，顶栏玻璃从中取样（渐进模糊）
    val chatBackdrop = rememberChatBackdrop()
    //顶层承载器：输入栏的玻璃弹窗要提到页面根层渲染，被输入区裁剪或遮挡都算错（做法）
    val topLayer = remember { TopLayerState() }
//顶栏按钮的采样源：参考实现的 GlassIconButton 用的是 miuix 自己的 Backdrop 体系，这里单独记一张同内容纹理
     //同样要画 drawPageBg()：只垫 BgGray 的话，浅色主题下这颗玻璃钮采到的是近白灰，看着就是块白
     val bgDensity = LocalDensity.current
     val glassBtnBackdrop = rememberMiuixBackdrop {
         drawPageBg(bgDensity)
         drawContent()
     }
    //附件分类：同一个选择器按这里的 mime 与标签区分图片 / 音频 / 视频 / 音乐
    var attachKind by remember { mutableStateOf(ctx.getString(R.string.cs_attach)) }
    var pendingImgs by remember { mutableStateOf<List<String>>(emptyList()) }
    //待发送文件：选文件 / 超长粘贴进来的，发送前就挂在输入区，跟选完文件是一个形态
    var pendingFiles by remember { mutableStateOf<List<String>>(emptyList()) }
    //会话切换：把输入框换成这个会话自己的草稿（drafts/<sid>.prkcovs），切走再回来不丢
    LaunchedEffect(Agent.sessionId) {
        val sid = Agent.sessionId.orEmpty()
        draftReady = false
        Drafts.sweep()
        val d = withContext(Dispatchers.IO) { Drafts.load(sid) }
        input = d.text
        pendingImgs = d.images
        pendingFiles = d.files
        // Restore the edit target only when that message still exists in this session
        editFor = d.editId.takeIf { id -> id != 0L && Agent.messages.any { it.id == id } }
        draftReady = true
    }
    //停手 0.8 秒才落盘，避免每敲一个字都写一次文件
    LaunchedEffect(input, pendingImgs, pendingFiles, editFor, Agent.sessionId) {
        val sid = Agent.sessionId ?: return@LaunchedEffect
        if (!draftReady) return@LaunchedEffect
        delay(800)
        Drafts.save(sid, input, pendingImgs, pendingFiles, editFor ?: 0L)
    }
    //滑动联动：滑动期间全站玻璃降成平涂，停手 180ms 再升回来（气泡一屏五条，每条一次离屏必掉帧）
    val listState = glassLazyListState()
    val scope = rememberCoroutineScope()
    //新会话入场：整页轻放大淡入。只用 graphicsLayer，布局尺寸一帧都不动
    val newFx = remember { Animatable(1f) }
    val newFxScale = remember { Animatable(1f) }
    LaunchedEffect(Agent.newChatTick) {
        if (Agent.newChatTick == 0) return@LaunchedEffect
        newFx.snapTo(0.35f)
        newFxScale.snapTo(0.985f)
        launch { newFx.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
        launch { newFxScale.animateTo(1f, tween(240, easing = FastOutSlowInEasing)) }
    }
    //用户是不是停在底部：以列表真实布局为准（最后一条可见、且底部余量 <24dp），不用「消息数」猜
    val den = LocalDensity.current
    //顶栏自己的状态栏内边距：顶栏是浮层，不在 Column 的 systemBars 里，要自己避让
    val sbPx = WindowInsets.statusBars.getTop(den).coerceAtLeast(0)
    //列表顶部的栏高留白：顶栏浮层整条（含状态栏）压在内容上，这里留的就是它的完整高度
    val topPad = with(den) {
        (if (topBarH > 0) topBarH else 56.dp.roundToPx() + sbPx).toDp()
    }
    //输入区高度：输入栏必须放在采样层外面（玻璃采样自己所在的子树 = RenderNode 自引用，会直接栈溢出崩 RenderThread）
    val inputBarDp = with(den) { inputH.toDp() }
    //不上报 ime 的 ROM（鸿蒙 4 这类）的键盘高度已经并进 Ime.inset，
    //输入栏与列表统一读它，这里不再单独算一份 fallback 留白
    //左下角 chip 显示当前配置名；没配过就退回模型名（输入栏已移出 Column，这里提前算）
    val modelLabel = Profiles.list.firstOrNull { it.id == Cfg.profileId }?.label
        ?: Cfg.model.ifBlank { stringResource(R.string.cs_pick_model) }
    //列表视口底边 = 输入框卡片本体的底边（InputBar 实测上报），再按底部圆角裁掉越界内容。
    //关键：这里只认「键盘收起时的静止底边」。
    //InputBar 的 boundsInRoot 会带上键盘位移，键盘一动这个值每帧都变，
    //拿它算视口 = LazyColumn 每帧重新布局（卡），而且会和底部留白里的键盘高度重复计算，
    //最后把整屏内容顶出可视区（就是「点输入框后正文变纯色」那个 bug）
    var cardBottomIdle by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(inputCardRect.bottom, imeSettled, rootBottom, winNavPx) {
        //只在「键盘不在且位移已停稳」时记录静止底边。
        //判据不能用 380ms 后才落地的 imeLayoutPx：键盘刚弹起、输入栏已经上移的那段时间里，
        //会把上移后的底边当成静止底边写进来
        //兜底：静止底边必须落在屏幕下半部分，否则说明采到的是「上移后」的矩形，直接丢弃
        if (imeSettled && imeRawPx == 0 && inputCardRect.bottom > 0f &&
            inputCardRect.bottom >= rootBottom * 0.5f
        ) {
            cardBottomIdle = inputCardRect.bottom
            //顺手量出底部间隙（导航条/手势条高度）：键盘弹起时要把它从位移里减掉，
            //不然输入栏会停在键盘顶上方整整这一段的位置
            val gap = (rootBottom - inputCardRect.bottom).roundToInt()
            //合理性检查：把「带位移的矩形」误当静止矩形时，算出来的会是整段键盘高度，
            //所以只接受小于屏高 1/8 的值，否则退回窗口级导航条高度
            bottomGapPx = if (gap in 0..(rootBottom / 8)) gap else winNavPx
        }
    }//静止底边 + 底部间隙
    //窗口级 insets 采样：键盘收起时才刷新，键盘在场时报的导航条语义不同（有些 ROM 会直接报 0）
    LaunchedEffect(rootView, imeRawPx) {
        if (imeRawPx != 0) return@LaunchedEffect
        val vi = androidx.core.view.ViewCompat.getRootWindowInsets(rootView)
        val nav = vi?.getInsets(androidx.core.view.WindowInsetsCompat.Type.navigationBars())?.bottom ?: 0
        if (nav != winNavPx) winNavPx = nav
    }//窗口级导航条
    val listViewportDp = with(den) {
        //优先用静止底边；还没测到就退回实测矩形 / 浮层底边 / 整屏
        val bottomPx = cardBottomIdle.takeIf { it > 0f }
            ?: inputCardRect.bottom.takeIf { it > 0f }
            ?: (inputTopY + inputH).takeIf { it > 0 }?.toFloat()
            ?: rootBottom.toFloat()
        (bottomPx - rootTop).coerceAtLeast(0f).toDp()
    }
    //裁剪容器左右内缩＝卡片左右边到页面左右边的距离：内缩后圆角与卡片圆角完全重合，
    //否则裁剪的圆角画在卡片外侧，会把卡片自己的圆角弧切掉，看着就成了直角
    val cardInsetStartDp = with(den) {
        (inputCardRect.left - rootLeft).coerceAtLeast(0f).toDp()
    }
    val cardInsetEndDp = with(den) {
        (rootRight - inputCardRect.right).coerceAtLeast(0f).toDp()
    }
    //Input bar card top inset: the card starts a few dp below the bar box top, so the run status
    //line has to drop by that amount to hug the card with only a hairline gap
    val statusDropDp = with(den) {
        (inputCardRect.top - inputTopY).coerceIn(0f, 32.dp.toPx()).toDp()
    }
    //输入框卡片圆角：必须与 InputBar 里的 radius 保持一致，裁剪形状才对得上卡片的圆角
    val inputRadius = if (Cfg.uiMinimalInput) 20.dp else 24.dp
    //诊断：键盘状态一变，就连续采 60 帧把视口/列表落点/帧间隔写文件（排查完删）
    // Debug-only: 60 back-to-back frame callbacks plus a synchronous file append per
    // IME state change is measurable on low-end devices, and the log is only ever
    // read during development. Gated behind BuildConfig.DEBUG so release builds
    // compile the whole sampling loop away.
    if (BuildConfig.DEBUG) LaunchedEffect(imeLayoutPx) {
        var last = 0L
        //先收集再一次性落盘：每帧同步写文件本身就会拖慢帧率，测不出真实数值
        val sb = StringBuilder()
        repeat(60) {
            val t = withFrameNanos { it }
            //帧间隔（ms）：120Hz 满帧是 8.3，掉到 16.6 就是掉一半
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
    //浮层底边与卡片底边之间的空隙（导航条避让 + 兜底高度，键盘弹起时为 0 附近）
    val inputGapDp = with(den) {
        ((inputTopY + inputH) - inputCardRect.bottom.roundToInt()).coerceAtLeast(0).toDp()
    }
    val bottomSlack = with(den) { 24.dp.roundToPx() }
    val atBottom by remember(Agent.sessionId, bottomSlack) {
        derivedStateOf {
            //到底＝再也滚不动了。原先按「最后一条是否可见」判断，但列表底部有一整块
            //输入区的留白，最后一条完整可见时留白还在下面，于是永远被判成到底，
            //回到底部按钮就再也不会出现
            listState.layoutInfo.totalItemsCount == 0 || !listState.canScrollForward
        }
    }
    //是否跟随贴底：滚动停下来时按落点决定（落到底部就继续跟，翻到上面就停跟）；
    //发送消息、点「回到底部」都会把它强制拉回 true
    //键盘停稳后只把「底部留白」补上去，不缩视口、不自动贴底：
    //视口一缩或强行滚到底，都会让正文看着被键盘「带着往上走」，用户明确不要这个
    var follow by remember(Agent.sessionId) { mutableStateOf(true) }
    //底部面板的采样源：录制整页内容；面板自己浮在页面外，不会采到自己
    val (pageTop, pageBottom) = backdropPageInset()
    //录制块里只认组合期拿到的 Density（见 drawPageBg 注释）
    val pageDensity = LocalDensity.current
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        //采样层必须含真背景：只垫纯色的话，玻璃在没内容的地方采到的就是一块灰白
        drawPageBg(pageDensity, offsetY = -pageTop, fullHeight = size.height + pageTop + pageBottom)
        drawContent()
    }
    //卡片玻璃的采样源：纯背景一层，不能含消息卡自己，否则采到上一帧的自己
    val cardBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawContent()
    }
    //相册多选：压缩进私有目录，发送时按 base64 内联给模型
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
    //任意文件：复制进私有目录，直接挂成待发送附件，模型自己用 read_file 看
    val pickFile = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            scope.launch {
                val p = withContext(Dispatchers.IO) { Attach.importFrom(ctx, uri) }
                if (p != null && p !in pendingFiles) pendingFiles = pendingFiles + p
            }
        }
    }

    // Camera: write into a private temp file handed to the system camera through FileProvider.
    // The intent itself is built in CameraShot.captureIntent so the API 38 URI grant change is
    // handled in one place instead of being duplicated at the call site.
    var shotFile by remember { mutableStateOf<File?>(null) }
    val takePhoto = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { r ->
        val f = shotFile
        shotFile = null
        if (f == null) return@rememberLauncherForActivityResult
        if (r.resultCode != Activity.RESULT_OK) {
            // Cancelled or failed: drop the temp file so cache never piles up empty shots
            f.delete()
            return@rememberLauncherForActivityResult
        }
        // Some camera apps report RESULT_OK without ever writing EXTRA_OUTPUT
        if (!f.exists() || f.length() == 0L) {
            f.delete()
            hint = ctx.getString(R.string.cs_cam_empty)
            return@rememberLauncherForActivityResult
        }
        scope.launch {
            // Reuse the album import chain: camera output is 4 to 8 MP, raw bytes would blow up the body
            val out = withContext(Dispatchers.IO) {
                runCatching {
                    Images.importFrom(ctx, FileProvider.getUriForFile(ctx, "${ctx.packageName}.fileprovider", f))
                }.getOrNull().also { f.delete() }
            }
            if (out != null && out !in pendingImgs) pendingImgs = pendingImgs + out
            else if (out == null) hint = ctx.getString(R.string.cs_cam_empty)
        }
    }
    // Build the output file, then fire the system camera; no camera app means clean up at once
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

    //语音模式：点语音按钮把输入行整条换成「长按说话」，语音位同时换成键盘位；开关状态记忆在 Cfg
    var voiceMode by remember { mutableStateOf(Cfg.voiceInput) }
    //长按光效进度：按下 0→1 沿边框走一圈，松手回 0
    val glow = remember { Animatable(0f) }

    //发完就收起键盘：输入法长时间占着屏幕下部，正文可见区就只剩一条
    val kbCtl = LocalSoftwareKeyboardController.current
    val focusMgr = LocalFocusManager.current

    //把当前输入与附件发出去：手打和语音识别回来走同一条路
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
        //发出去就把「跟随贴底」拉回来：紧接着的消息增长会自己把列表滚到最新一条
        follow = true
        //发出去就把这轮的草稿清掉，切回来不该再看见已经发过的内容
        Agent.sessionId?.let { Drafts.clear(it) }
        val eid = editFor
        editFor = null
        // 编辑态：这一发改的是历史里那条消息，图片与文件按输入区当前内容一起提交
        if (eid != null) Agent.editResend(eid, if (t.isEmpty()) fallback else t, imgs, fs)
        else Agent.send(if (t.isEmpty()) fallback else t, imgs, fs)
    } //发送当前输入

    //长按开始：点火光效 + 开听；识别回来的文本直接发出去
    fun holdStart() {
        Voice.holdStart(ctx) { t -> if (t.isNotBlank()) sendNow(t) }
        scope.launch { glow.animateTo(1f, tween(650, easing = FastOutSlowInEasing)) }
    } //长按说话

    //松手：上滑取消就丢掉这段，否则等识别结果自动发送；光效一起退场
    fun holdEnd(cancelled: Boolean) {
        if (cancelled) Voice.holdCancel() else Voice.holdEnd()
        scope.launch { glow.animateTo(0f, tween(200)) }
    } //松手结束

    //定时任务通知点开：把内容填进输入框，等用户看过再发
    LaunchedEffect(IntentInbox.prompt) {
        val p = IntentInbox.prompt ?: return@LaunchedEffect
        IntentInbox.prompt = null
        input = p
    }

    //进会话只跳到底一次，不要动画：以前每次消息数变化都 animate，分页铺开加流式会让动画反复重启，看着就是疯狂滚动
    //Key stays on the session alone: keying it on focusMsg made the pill jump snap back to the
    //bottom the instant the locator cleared the target, roughly a second after the jump
    LaunchedEffect(Agent.sessionId) {
        //有落点（收藏夹跳过来的那条）时别贴底，交给下面的定位 effect
        if (Agent.focusMsg != null) return@LaunchedEffect
        //等这一帧把列表铺出来，否则 totalItemsCount 还是 0，跳了个空
        withFrameNanos { }
        val last = Agent.messages.size - 1
        if (last >= 0) listState.scrollToItem(last, Int.MAX_VALUE / 2)
        follow = true
    }
    //滚动落点决定是否继续跟随：程序自己贴底也会走这里，落到尾部就还是 true，不影响
    LaunchedEffect(Agent.sessionId) {
        var began = false
        snapshotFlow { listState.isScrollInProgress }.collect { on ->
            if (on) {
                //手指一动手就暂停跟随：正在翻历史时被拽回底部是最烦的那种抢
                follow = false
                began = true
            } else if (began) {
                began = false
                follow = atBottom //落到底部就恢复跟随
            }
        }
    }
    //内容增长贴底：新消息落库 / 流式字变长 / 工具卡片插入都算；节流 100ms，别每帧重新摆放列表
    LaunchedEffect(Agent.sessionId, follow) {
        if (!follow) return@LaunchedEffect
        snapshotFlow {
            //四路拼成一个数，任何一路动了都会 emit；重试卡片是列表里的一条，也算一路
            Agent.messages.size * 1_000_000L + Agent.streamText.length + Agent.runningTools.size * 10_000_000L +
                (Agent.retry?.let { 2_000_000_000L + it.nth } ?: 0L)
        }
            .sample(100)
            .collect {
                //A locate is still in flight: never steal the scroll position from it
                if (Agent.focusMsg != null) return@collect
                val n = listState.layoutInfo.totalItemsCount
                //贴底用瞬移不用动画：流式期间每 100ms 一段动画会互相打架，看着就是抽搐
                if (n > 0) listState.scrollToItem(n - 1, Int.MAX_VALUE / 2)
            }
    }

    //1.7.0 起只提示一次「全新模型配置」；旧的桌宠引导属于 1.6.0，不再反复弹
    var petIntro by remember { mutableStateOf(!Cfg.petModelTip) }
    //输入区上方的内联面板：+ / 三条横线 / 技能包，跟 @ 面板同一位置
    //键盘兜底已下沉到 Root 的根容器，这里不再重复补（重复补会多留一段空白）
    val panelOpen = panel != InfoPanel.None
    // Upper history jump panel visibility: closed by default, reset whenever the session changes
    var jumpOpen by remember(Agent.sessionId) { mutableStateOf(false) }
    // 整段历史按轮切分：列表分页和上方跳转胶囊共用同一份，避免重复分组
    val allRounds = remember(Agent.messages) { roundsOf(Agent.messages) }
    // 消息 id → 轮次下标：胶囊锚点定位用
    val roundOfMsg = remember(allRounds) {
        buildMap { allRounds.forEachIndexed { i, r -> r.forEach { m -> put(m.id, i) } } }
    }
    // 胶囊锚点＝当前视口最上面那一轮：翻在历史里时只列「这一屏之前」的轮次；
    // Int.MAX_VALUE 表示还没滚动（视口在底部），此时等同于「最近的 N 轮」
    var jumpAnchor by remember(Agent.sessionId) { mutableIntStateOf(Int.MAX_VALUE) }
    LaunchedEffect(Agent.sessionId, roundOfMsg) {
        snapshotFlow {
            val info = listState.layoutInfo.visibleItemsInfo.firstOrNull()
            val k = info?.key
            when {
                // 整体式：key 是「r + 轮首消息 id」
                k is String && k.startsWith("r") ->
                    k.removePrefix("r").toLongOrNull()?.let { roundOfMsg[it] } ?: Int.MAX_VALUE
                // Folded tool group: anchor to the round its first member belongs to
                k is String && k.startsWith("tf") ->
                    k.removePrefix("tf").toLongOrNull()?.let { roundOfMsg[it] } ?: Int.MAX_VALUE
                // 分式 / 无卡片：key 直接是消息 id
                k is Long -> roundOfMsg[k] ?: Int.MAX_VALUE
                // 总结卡 / 「更多轮次」胶囊贴着最上面：上面已经没有更早的轮次
                info == null -> Int.MAX_VALUE
                else -> 0
            }
        }.collect { jumpAnchor = it }
    }
    // 每轮一颗胶囊：截到「当前视口之前」为止，最下面那颗就是当前屏正上方的那一轮
    // 面板不按「最近 N 轮」开窗：当前屏往上的历史一轮不落地全列出来，
    // 面板自己滚动就能一直往上翻，打开时自动停在最底部（紧贴当前屏的那一轮）
    val jumpPills = remember(
        allRounds, jumpAnchor, Cfg.scrollJumpOn,
        Cfg.scrollJumpText, Cfg.scrollJumpClip, Cfg.scrollJumpChars
    ) {
        if (!Cfg.scrollJumpOn) emptyList()
        else {
            // 面板要连「当前屏所在那一轮」一起列：anchor 是该轮下标，end 取 anchor + 1，
            // 否则自己刚发的那条（你正看着的那一轮）永远查不到
            val rawEnd = if (jumpAnchor == Int.MAX_VALUE) allRounds.size else jumpAnchor + 1
            val end = rawEnd.coerceIn(0, allRounds.size)
            if (end <= 0) emptyList()
            else allRounds.subList(0, end).mapNotNull { r ->
                val id = r.firstOrNull()?.id ?: return@mapNotNull null
                ScrollJumpPill(id, jumpPillText(r))
            }
        }
    }
     //只在消息列表变了才重算上下文占用，免得输入框每敲一个字都扫一遍全量消息；顶栏和小卡片共用
     val cst = remember(Agent.messages) { ctxStat(Agent.messages) }
    //极简标题栏已不再渲染标题文字，滚动淡出逻辑随之停用（fade 参数保留在 TopBar 签名里仅为兼容）

    //外层 Box 只为了给「应用内桌宠」一个右下角锚点
    Box(
        Modifier.fillMaxSize().onGloballyPositioned {
            val r = it.boundsInRoot()
            rootTop = r.top.roundToInt()
            rootBottom = r.bottom.roundToInt()
            rootLeft = r.left.roundToInt()
            rootRight = r.right.roundToInt()
        }
    ) {
    //纯背景一层，卡片玻璃只采它
    Box(Modifier.fillMaxSize().layerBackdrop(cardBackdrop).pageBg())
    ProvideCardBackdrop(cardBackdrop) {
//整页铺满屏幕（含状态栏/导航条区域）：页面纹理背景必须画到最顶，否则状态栏那一条会露出窗口底色，
//看起来就是一条硬编码的白带；系统栏避让交给顶栏与输入栏这两个浮层自己处理
    Column(
        Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
            .glassPageLayer(pageBackdrop)
            .captureChatBackdrop(chatBackdrop)
            .miuixLayerBackdrop(glassBtnBackdrop)
    ) {
        //顶栏已经浮到内容之上（见本 Column 之后），这里不再占一行高度：
        //列表从屏幕顶端开始铺，只在 contentPadding 里留出栏高，滚动时内容从栏下穿过

        //面板开着时返回键先收面板，别直接退出应用
        BackHandler(enabled = panelOpen) {
            panel = InfoPanel.None
        }
        Box(
            Modifier
                .weight(1f)
                .fillMaxWidth()
                //面板开着时点聊天区空白就收起；detectTapGestures 只在没拖动时触发，列表照常滚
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
            //面板弹出时不渲染启动卡：直接消失，位置留给面板，也避免关闭时手指落在卡片上误触
            if (Agent.messages.isEmpty() && !panelOpen) {
                EmptyState(
                    modifier = Modifier.fillMaxSize().padding(bottom = inputBarDp),
                    onPick = { input = it }
                )
            } else if (Agent.messages.isNotEmpty()) {
                //进会话只铺最近 12 轮：往上滑或点顶部胶囊再放一批，别一进来就把整段历史排版一遍
                var shown by remember(Agent.sessionId) { mutableIntStateOf(ROUND_PAGE) }
                val rounds = allRounds
                //总结卡不占轮次，永远贴在最上面
                val sums = remember(Agent.messages) { Agent.messages.filter { it.role == "summary" } }
                val head = (rounds.size - shown).coerceAtLeast(0)
                //卡片样式：0=分式按条铺，1=整体式按轮铺（一轮一张卡，见 RoundCard）
                val whole = Cfg.chatCardStyle == 1

                val flat = remember(rounds, head) {
                    if (head == 0) rounds.flatten() else rounds.drop(head).flatten()
                }
                // Rows actually rendered: adjacent tool results longer than the threshold fold
                // into a single row, so a five-tool turn no longer buries the answer
                val rows = remember(flat, Cfg.toolFold) { foldToolRuns(flat, Cfg.toolFold) }
                val visRounds = remember(rounds, head) {
                    if (head == 0) rounds else rounds.drop(head)
                }
                //无卡片样式下头像每轮只出现一次：AI 头像只挂在本轮第一条 AI 侧内容上，
                //和整体式「整轮一张头像」视觉一致；其余消息只保留缩进
                val headAvatarIds = remember(visRounds, Cfg.chatCardStyle) {
                    if (Cfg.chatCardStyle != 2) emptySet<Long>()
                    //只挑正文类消息（非 user / 非工具 / 非总结）：工具行和总结卡没有头像位，
                    //挂在它们身上等于本轮头像丢失，所以让本轮第一条正文承担这一张头像
                    else visRounds.mapNotNullTo(HashSet()) { r ->
                        r.firstOrNull { it.role != "user" && it.role != "tool" && it.role != "summary" }?.id
                    }
                }
                //滑到最顶自动再放一批；列表项都有稳定 key，往前面插内容不会把当前可见位置顶跑
                LaunchedEffect(Agent.sessionId, head) {
                    snapshotFlow { listState.firstVisibleItemIndex to listState.firstVisibleItemScrollOffset }
                        .collect { (i, off) -> if (i == 0 && off == 0 && head > 0) shown += ROUND_PAGE }
                }
                //收藏夹跳转落点：把目标消息滚到可见位置。落在还没铺开的历史里就先多放一批，effect 会随 head 重跑
                LaunchedEffect(Agent.sessionId, Agent.focusMsg, head, whole) {
                    val fid = Agent.focusMsg ?: return@LaunchedEffect
                    //消息已经不在当前列表（被压缩/删除）：直接丢掉落点，别一直挂着
                    if (Agent.messages.none { it.id == fid }) {
                        Agent.clearFocusMsg()
                        return@LaunchedEffect
                    }
                    val reachable = if (whole) visRounds.any { r -> r.any { it.id == fid } }
                    else rows.any { r -> r.msgs.any { it.id == fid } }
                    if (!reachable) {
                        //还有更早的轮次没铺开：再放一批就重进这个 effect
                        if (head > 0) shown += ROUND_PAGE else Agent.clearFocusMsg()
                        return@LaunchedEffect
                    }
                    //等一帧让 LazyColumn 把这一批真的铺出来，否则 index 是旧布局的
                    withFrameNanos { }
                    val idx = if (whole) visRounds.indexOfFirst { r -> r.any { it.id == fid } }
                    else rows.indexOfFirst { r -> r.msgs.any { it.id == fid } }
                    if (idx < 0) {
                        Agent.clearFocusMsg()
                        return@LaunchedEffect
                    }
                    //列表头部的固定项：总结卡 + （还有更早轮次时的胶囊）
                    val lead = sums.size + if (head > 0) 1 else 0
                    //落到历史里就不再跟着最新一条跑，否则贴底逻辑会立刻把位置抢回去
                    follow = false
                    listState.animateScrollToItem((lead + idx).coerceAtLeast(0))
                    Agent.clearFocusMsg()
                    // Resume following only when the landing spot already sits at the bottom,
                    // otherwise the next stream tick would drag the view back down
                    follow = !listState.canScrollForward
                }
                //列表视口＝屏幕顶部到输入框底边：消息能一路画到输入栏背后（玻璃照样采得到），
                //越过输入框底边的那部分直接裁掉，不会漏到导航条空白区。
                //裁剪形状必须带底部圆角（与输入框卡片同一半径），否则滑到边界处会把卡片的圆角切成直角
                Box(
                    Modifier
                        .fillMaxWidth()
                        .height(listViewportDp)
                        //先内缩到卡片左右边，再按同一半径裁底部两角：裁剪圆角与卡片圆角重合，
                        //既挡住卡片圆角外侧漏出的消息，又不会把卡片自己的圆角切成直角
                        .padding(start = cardInsetStartDp, end = cardInsetEndDp)
                        .clip(RoundedCornerShape(bottomStart = inputRadius, bottomEnd = inputRadius))
                        //注意：这里不要再做「绘制阶段裁剪」。裁剪会让键盘动画刚起的那几百毫秒里，
                        //列表底部被裁掉一整条键盘高度，而键盘窗口还没画完，看起来就是正文被吞了一块。
                        //视口高度改由 imeLayoutPx 在动画停稳后一次性缩到位（见 listViewportDp）
                ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        //新会话入场：淡入 + 轻微放大归位，读值只在绘制层，不触发重组
                        .graphicsLayer {
                            alpha = newFx.value
                            scaleX = newFxScale.value
                            scaleY = newFxScale.value
                            transformOrigin = TransformOrigin.Center
                        },
                    state = listState,
                    //底部留白 = 输入区高度 + 键盘高度（停稳后各更新一次，动画期间不变）。
                    //数学关系：最后一条的底边 = 视口底边 - 留白 = 输入栏上移后的顶边，
                    //正好露在输入框上面。视口底边必须用「静止底边」（见 listViewportDp），
                    //否则键盘高度会被算两遍，内容直接被顶出屏幕
                    contentPadding = PaddingValues(
                        start = 14.dp,
                        end = 14.dp,
                        top = topPad + 4.dp,
                        bottom = 14.dp + inputBarDp + with(den) {
                            //留白里的键盘高度必须同样是 ime - 底部间隙：输入栏实际只上移了这么多，
                            //按原始 ime 留白会让最后一条离输入框多出一整条导航条的距离
                            //防御：任何 ROM 报出离谱的 ime 值都不许吃掉整屏
                            (imeLayoutPx - bottomGapPx).coerceIn(0, (rootBottom - rootTop).coerceAtLeast(0)).toDp()
                        }
                    ),
                    //无卡片样式下各段（我的消息 / AI 首条回复 / 思考 / 正文）之间没有卡片边界，
                    //靠这行间距把段与段分开，避免整轮糊成一块；其余样式维持原 8dp
                    verticalArrangement = Arrangement.spacedBy(if (Cfg.chatCardStyle == 2) 12.dp else 8.dp)
                ) {
                    //总结卡始终置顶：它压住的是更早那段上下文，跟着一起折叠就再也看不到了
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
                    //还有更早的轮次没铺开时，最上面中间给一颗胶囊，点它多放一批
                    if (head > 0) {
                        item("more-rounds") {
                            MoreRoundsPill(stringResource(R.string.cs_more_rounds, head)) {
                                shown += ROUND_PAGE
                            }
                        }
                    }
                    //整体式：一轮一张卡。key 用轮首条 id，插新内容不会把已有轮重建
                    if (whole) {
                        items(visRounds, key = { "r" + it.first().id }) { r ->
                            RoundCard(
                                round = r,
                                onToolDetail = { detail = it },
                                onLongPress = { menuFor = it },
                                onSumLong = { sumMenu = it },
                                onFix = fixTo,
                                // One-shot reveal when a branch switch landed inside this round
                                modifier = Modifier.branchReveal(r.any { x -> x.id == Agent.branchFlashId })
                            )
                        }
                    } else {
                    //key 用消息 id：不给 key 时列表一更新就整段重新组合，滚动也跟着抖
                    items(rows, key = { it.key }) { row ->
                        when (row) {
                            is ChatRow.Tools -> {
                                // A folded run of tool results: one row that opens on tap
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
                                            // One-shot reveal when this item is the branch the switch moved to
                                            .branchReveal(m.id == Agent.branchFlashId)
                                    ) {
                                        MessageItem(
                                            m,
                                            onToolDetail = { detail = it },
                                            onLongPress = { menuFor = it },
                                            onSumLong = { sumMenu = it },
                                            onFix = fixTo,
                                            //无卡片样式：本轮首条 AI 内容才挂头像，其余只留缩进对齐
                                            showAvatar = Cfg.chatCardStyle != 2 || m.id in headAvatarIds
                                        )
                                        // Resent / regenerated reachable versions: `‹ n/m ›` goes right under
                                        // the message and is aligned with its tail (right edge for a user message)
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
                    //流式增量：边收边渲染，落库前就看得见字在长。
                    //必须排在运行工具卡之前：思考属于「发出这次调用之前」的产物，
                    //排在后面就会被后插入的工具卡顶到下面，看起来像思考发生在执行之后
                    if (Agent.busy && Agent.runningHere() && (Agent.streamText.isNotEmpty() || Agent.streamReason.isNotEmpty())) {
                        item("live") { StreamingMsg(Agent.streamText, Agent.streamReason) }
                    }
                    //工具执行中的转圈卡：模型一返回调用就出现，执行完才换成正常结果行
                    if (Agent.runningHere()) {
                        Agent.runningTools.forEach { rt ->
                            item("run-" + rt.seq) { RunningCard(rt) }
                        }
                    }
                    //重试卡片：跟工具卡一样是列表里的一条，会跟着对话流上下走，不再浮在输入框上
                    if (Agent.retry != null) item("retry") { RetryCard() }
                    }
                    //分句间隙的「对方正在输入…」：只在这一条已发完、下一条还没到时出现
                    if (Agent.typing && Cfg.waifuMode && Cfg.waifuTyping) {
                        item("typing") { TypingBubble() }
                    }
                }
                //回到底部：翻在历史里时浮在右下角，点它带动画跳回最新一条；
                //AI 进行中时圆钮外圈转一道主题色光弧（见 ScrollDownButton），配色三档走 Cfg.scrollBtnStyle
                //回到底部按钮已挪到页面根层（见列表容器之后），这里不再放
                }//列表容器
            }
        }
        //回到底部按钮已挪到输入栏浮层（见下），这里不再放

        //dsh 引擎标记：开着就常驻一条，点一下当场关掉（关掉后下一轮走自家循环）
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
        //运行状态行（阶段文案 + 秒表 + 已收字数）已挪到输入栏浮层里，贴在输入框正上方，
        //跟着键盘一起上移；终止统一由发送键承担（忙且输入区为空时它就是终止键），这里不再重复给按钮

        //输入区上方：+ / 三条横线的内联面板不再挤在 Column 里，改成页面外浮层（见 Column 之后），才能采到真背景


        //@ 候选面板与 / 快捷指令面板已改到输入栏浮层上方的 Popup（见本 Column 之后）：
        //塞在 Column 里会被输入栏整块盖住，加 padding 又会把面板顶出屏幕底边

        //左下角 chip 的文案已提前到函数顶层算好（输入栏现在在采样层外面）
        //发送队列已挪到输入栏浮层里（贴在输入框正上方），这里不再挂——挂在这里会被输入栏盖住点不到
        //输入栏已经挪到采样层外面（见本 Column 之后），这里不再放输入框
    }

    //输入栏浮层：必须待在采样层（Column）外面。
    //它自己的 glassPanel 要采样 chatBackdrop，如果还在被采样的子树里，玻璃节点会采样到自己的渲染树：
    //RenderNode 循环引用 → prepareTreeImpl 无限递归 → 栈溢出（SIGSEGV in libhwui，512 帧）
    //LocalTopLayer 在 InputBar 内部就地提供：玻璃弹窗要提到页面根层（TopLayerHost）去画
    Box(
        Modifier
            .align(Alignment.BottomCenter)
            .fillMaxWidth()
            //导航条避让：输入栏已经不在 Column（systemBars padding）里，这里自己补。
            //这里不再单独补 Ime.fallback：键盘避让统一由上面的 graphicsLayer 位移承担，
            //fallback 的值本来就等于 Ime.inset（不上报的 ROM 两者同源），再垫一层留白就是双份
            .navigationBarsPadding()
            //键盘位移改走绘制层：以前用 imePadding，键盘动画每秒几十帧都在改内边距，
            //整条输入栏连同整页都要重排一次；现在布局固定贴底，只改 graphicsLayer 的 translationY，
            //进度在绘制 lambda 里读 Animatable，不触发重组也不触发 measure/layout
            // No counter-translation against the drawer shift: giving the composer its own layer clips
            // the sampling padding that glass extends beyond its bounds (a white sliver on the left edge),
            // and it samples the same page backdrop layer, so it must move with the parent.
            .graphicsLayer { translationY = -imeLift.value }
            .onSizeChanged { inputH = it.height }
            .onGloballyPositioned {
                //位移没停稳就不采样：布局回调里读动画值会让本节点每帧重新测量，
                //连整条输入栏（含 BasicTextField 文本测量）一起拖下水，120Hz 直接掉帧
                if (!imeSettledRef.value) return@onGloballyPositioned
                //抽屉把整页推开了：此时 boundsInRoot 含整层平移，采进来顶边会凭空多出「面板宽度」，
                //静默丢掉这次采样，等抽屉收完再采
                if (drawerShiftPx() > 0.5f) return@onGloballyPositioned
                //位移为 0 时 boundsInRoot 就是静止坐标，不需要再减位移
                val y = it.boundsInRoot().top.roundToInt()
                //布局量变化才打一行，方便排查「视口高度算错」这类问题
                if (y != inputTopY) {
                    inputTopY = y
                    android.util.Log.d("ChatView", "inputTop=$y inputH=$inputH root=$rootTop..$rootBottom")
                }
            }
    ) {
    //发送队列 + 运行状态行：都贴在输入框正上方（以前挂在页面 Column 尾部，被输入栏整块盖住点不到）。
    //用 offset 抬高，浮层测量不受影响；队列条目变多时这一列变高，Box 尺寸跟着长，列表留白自动重算
    Column(
        Modifier
            .align(Alignment.BottomStart)
            .offset(y = -(inputBarDp + 2.dp))
    ) {
        //编辑态提示：告诉用户这一发会改历史里的那条消息，点一下就能退出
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
        //发送队列排在状态行上面：队列是用户要操作的东西，离输入框越近越顺手
        if (Agent.queue.isNotEmpty()) {
            QueueBar(
                items = Agent.queue,
                onEdit = { id ->
                    //取回编辑：从队列摘掉，正文与附件原样放回输入区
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
        //运行状态行（正在请求模型…）：贴着输入框上沿只留一点点空隙，
        //往上翻历史时淡出收起，避免读旧消息时还被一行状态钉住视线
        AnimatedVisibility(
            visible = atBottom,
            enter = fadeIn(tween(160)) + slideInVertically(tween(200, easing = FastOutSlowInEasing)) { it / 2 },
            exit = fadeOut(tween(120)) + slideOutVertically(tween(160, easing = FastOutSlowInEasing)) { it / 2 }
        ) {
            RunStatusLine(Modifier.offset(y = statusDropDp - 2.dp))
        }
    }//队列 + 状态行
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
        //三条杠 / 加号 / 模型都能再点一次关掉；面板状态只有一个字段，天然互斥
        onOpenConfig = { panel = if (panel == InfoPanel.Cfg) InfoPanel.None else InfoPanel.Cfg },
        onOpenAttach = { panel = if (panel == InfoPanel.Attach) InfoPanel.None else InfoPanel.Attach },
        // Camera entry inside the plus popup: launch the system camera, the shot lands in pendingImgs
        onCamera = { openCamera() },
        //加号玻璃弹窗里的系统选择器：图片走图库，其余按 mime 走文件选择
        onPickImage = { pickImgs.launch("image/*") },
        onPickFile = { kind, mime ->
            attachKind = kind
            pickFile.launch(arrayOf(mime))
        },
        onOpenModel = { panel = if (panel == InfoPanel.Model) InfoPanel.None else InfoPanel.Model },
        //模型弹窗里的「模型配置」：直接落到设置 → 模型 → 模型配置子页，不是只打开设置首页
        onOpenModelSettings = { openModelCfg() },
        onExpand = { fullInput = true },
        onRemoveImage = { p ->
            pendingImgs = pendingImgs - p
            Images.delete(p)
        },
        onRemoveFile = { p ->
            pendingFiles = pendingFiles - p
            //粘贴转存的文件跟着一起清；用户自己选的文件不动原件
            if (p.startsWith(Pastes.dir().absolutePath)) Pastes.forget(p)
        },
        voiceMode = voiceMode,
        onToggleVoice = { voiceMode = !voiceMode; Cfg.voiceInput = voiceMode },
        onAnchor = { panelAnchor = it },
        onHoldStart = { holdStart() },
        onHoldEnd = { c -> holdEnd(c) },
        //简约输入框态：预算环挪到三条杠左边，锚点仍交给页面统一渲染小卡片
        ctxTok = cst[0],
        ctxBudget = Cfg.ctxTokenBudget,
        onOpenCtx = { ctxOpen = true },
        onCtxPos = { x, y -> ctxRingX = x; ctxRingY = y },
        //输入框的玻璃采样源：和顶栏共用聊天页那一张，滚动时背景跟着动
        glassBackdrop = chatBackdrop,
        topLayer = topLayer,
        //只有值变了才写，防止布局回调→重组→布局的抖动。
        //静止态下 boundsInRoot 不含位移，直接就是「静止矩形」；动画期间 InputBar 内部已跳过上报
        onCardBounds = { r ->
            if (r != inputCardRect) inputCardRect = r
        },
        //位移动画期间不要采卡片矩形：否则整条输入栏每帧重测。
        //必须是「键盘已收起 + 位移已停稳」才采——键盘弹起后即便动画停稳，boundsInRoot 仍带着位移，
        //采进来会把底部间隙算成整段键盘高度（实测污染成 1072，输入栏就再也不上移了）
        imeIdle = imeSettled && imeRawPx == 0,
        onSend = { sendNow() }
    )
    //回到底部：挂在与输入栏同一个浮层里（BoxScope），再上移一颗按钮高度浮到输入栏上方。
    //之前放在列表裁剪容器内，视口被裁到卡片底边后按钮会被一起裁掉，等于永久消失
    // Close the panel whenever the keys go away, otherwise it lingers over the list
    LaunchedEffect(atBottom) { if (atBottom) jumpOpen = false }
    AnimatedVisibility(
        visible = !atBottom,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(end = 14.dp)
            // The up key stacks above the down key, so shift the column up by one slot to
            // keep the down key exactly where it used to be
            .offset(y = (-40).dp - if (Cfg.scrollJumpOn) ScrollUpKeySlot else 0.dp),
        // Appear and disappear as a shrink and grow anchored on the bottom end, so the keys
        // collapse toward the composer instead of being cut off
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

    //历史跳转胶囊：画在页面层，点空白关闭，点胶囊定位到那一轮
    //打开 / 关闭都走动画（fade + 上浮 + 微缩放 + 胶囊依次错峰出现），不再硬切
    // Back key closes the panel first instead of leaving the page
    if (jumpOpen) BackHandler(enabled = true) { jumpOpen = false }
    ScrollJumpPanel(
        visible = jumpOpen,
        pills = jumpPills,
        bottomPad = inputBarDp + ScrollUpKeySlot + 20.dp,
        onJump = { id ->
            jumpOpen = false
            Agent.focusHere(id)
        },
        onClose = { jumpOpen = false }
    )

    //@ 候选 / / 快捷指令面板：画在页面层，不再用 Popup。
    //Popup 是独立窗口，拿不到 LocalCardBackdrop，liquidBg 只能退成实色平涂（这就是「没有模糊背景」），
    //也没法做进出场动画。移到页面层后玻璃能采到页面背景；位置交给 graphicsLayer 跟随键盘位移，
    //尺寸挂在一个 fillMaxSize 的空层里，不参与输入栏测量，不会引起抖动。
    if (!panelOpen) {
        val denP = LocalDensity.current
        val mi = mentionOf(input)
        val si = slashToken(input)
        //退出动画期间还要画上一次的内容：记住最后一个非空值，AnimatedVisibility 收起时才不会瞬间空掉
        var lastMention by remember { mutableStateOf<Mention?>(null) }
        var lastSlash by remember { mutableStateOf<String?>(null) }
        // Which panel was shown last: 1 for @, 2 for /. Needed so the exit animation replays the right one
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
                // The panel sits flush on the input bar: same bottom edge, only a 2dp seam gap
                .padding(bottom = inputBarDp + with(denP) { 2.dp })
                //和输入栏同一套位移：键盘动画只改绘制层，不触发重组、不重排
                .graphicsLayer { translationY = -imeLift.value }
        ) {
            AnimatedVisibility(
                visible = mi != null || si != null,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth(),
                enter = fadeIn(tween(140, easing = FastOutSlowInEasing)) +
                    slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 4 },
                exit = fadeOut(tween(100)) + slideOutVertically(tween(160)) { it / 4 }
            ) {
                //高度上限按键盘上方的可用空间给：键盘升起后列表自己收，不会被键盘顶穿
                //左右内缩与输入框卡片完全一致，整块面板看起来就是从输入框里长出来的
                Column(
                    Modifier
                        .fillMaxWidth()
                        .padding(start = cardInsetStartDp, end = cardInsetEndDp)
                        .heightIn(max = 340.dp)
                ) {
                    // During the exit animation mi / si are already null, so fall back to the last shown one
                    val m = mi ?: if (lastKind == 1) lastMention else null
                    val s = si ?: if (lastKind == 2) lastSlash else null
                    if (m != null) {
                        MentionPanel(token = m.token, maxListH = 180.dp, backdrop = chatBackdrop) { text ->
                            input = input.substring(0, m.start) + text
                        }
                    } else if (s != null) {
                        SlashPanel(s, backdrop = chatBackdrop) { cmd ->
                            input = ""
                            val msg = execSlash(cmd, ctx, onOpenSettings, persona = { showPersona = true })
                            if (msg.isNotEmpty()) hint = msg
                        }
                    }
                }
            }
        }
    }

    //顶栏浮层：不再占布局、不再有任何整块底色。
    //背景带比栏高多 20dp 向下溢出绘制（不占位），从顶往下模糊半径递减、叠 scrim 渐隐，
    //内容滚到栏下时被"渐进吃掉"，这就是 参考实现 的顶栏做法；Android 13 以下自动退成渐隐色带
    ChatTopBarBackdrop(
        backdrop = chatBackdrop,
        backgroundColor = BgGray,
        //模糊带整体上收一点：溢出从 20dp 减到 12dp，底边随之上移，不再压到第一条消息上
        overhang = 12.dp,
        modifier = Modifier
            .align(Alignment.TopCenter)
            .fillMaxWidth()
            //不给浮层加 statusBarsPadding：背景带必须从屏幕最顶开始画，
            //否则状态栏那一段会露出窗口底色（参考实现的 TopBarBackdrop 同样是整条铺到顶部）
            .onSizeChanged { if (it.height > 0) topBarH = it.height }
    ) {
        //状态栏安全区只作用在栏内容上：按钮/标题往下挪，背景带仍然铺到最顶。
        //AgentAppTheme 只包顶栏这一小块，用来提供 MiuixTheme（OS4 玻璃按钮取色需要），页面色板仍是我们的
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
                //极简标题栏：透明 + 只留按钮
                minimal = Cfg.uiMinimalBar
            )
        }
    }

    //底部面板：跟预算卡同一套跟手逻辑；横向贴被点胶囊，纵向顶在它上沿，太靠上（顶栏角色胶囊）就翻到它下面
    val den = LocalDensity.current
    val inputDp = with(den) { inputH.toDp() }
    val scrW = with(den) { LocalConfiguration.current.screenWidthDp.dp.toPx() }
    //卡片宽度：左右各留 12dp 撑到屏宽，只有很宽的屏幕才封顶 480dp
    val fullW = scrW - with(den) { 24.dp.toPx() }
    val cardW = minOf(with(den) { 480.dp.toPx() }, fullW)
    //右侧那排（三条杠 / 加号）右边缘对齐，左侧那排（模型 / 模式）左边缘对齐
    val rawX = if (panelAnchor.center.x > scrW / 2f) panelAnchor.right - cardW else panelAnchor.left
    //撑满屏宽时锚点对齐没意义，直接左右各 12dp，跟 SheetShell 的内容内边距对上
    val cardX = if (cardW >= fullW) with(den) { 12.dp.toPx() }
    else rawX.coerceIn(with(den) { 8.dp.toPx() }, (scrW - cardW - with(den) { 8.dp.toPx() }).coerceAtLeast(0f))
    //锚点在容器上半就翻到控件下方，下半屏一律顶在控件上沿，中间留 6dp
    val pageH = (rootBottom - rootTop).toFloat()
    val placeAbove = pageH > 0f && (panelAnchor.top - rootTop) > pageH * 0.4f
    val gapPx = with(den) { 6.dp.toPx() }
    //夹一层保险：padding 一旦超过容器高度，Compose 会把内容顶到最上面，绝不能让它出现这种值
    val maxPad = (pageH - with(den) { 8.dp.toPx() }).coerceAtLeast(0f)
    val padBottomPx = if (placeAbove) (rootBottom - panelAnchor.top + gapPx).coerceIn(0f, maxPad) else 0f
    val padTopPx = if (placeAbove) 0f else (panelAnchor.bottom - rootTop + gapPx).coerceIn(0f, maxPad)
    CompositionLocalProvider(LocalPageBackdrop provides pageBackdrop) {
        //点面板外的空白收起；下沿卡在输入区上，输入区里的胶囊还能继续点
        if (panelOpen) {
            Box(
                Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(bottom = inputDp)
                    .tap { panel = InfoPanel.None }
            )
        }
        //智能体选择走「从下往上拉」的底部弹层：满宽、贴在输入栏上方，跟其它面板的贴点定位区分开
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
                        //直接进「模型配置」子页（openModelCfg 里已按 tab=1 打开并把子页压栈）
                        openModelCfg()
                    }
                )
                InfoPanel.Persona -> PersonaPanel(
                    onClose = { panel = InfoPanel.None },
                    onManage = {
                        panel = InfoPanel.None
                        //扩展是第 4 个 tab（索引 3）：模型 / 对话 / 外观 / 扩展 / 统计 / 关于
                        onOpenSettings(3)
                    }
                )
                InfoPanel.Cfg -> CfgPanel(onClose = { panel = InfoPanel.None })
                InfoPanel.None -> Unit
            }
        }
    }

    //工具详情、长按菜单、重发/重生成输入框统一走根弹窗层，卡片本身不会被录进模糊背景
    HostInOverlay(
        detail != null || menuFor != null || promptReq != null || fullInput ||
            sumMenu != null || sumNote || b.ai.device.sys.a11y.A11y.needPerm.value || ImgView.path.value != null ||
            petIntro || copyPartFor != null
    ) {
        val d = detail
        val mn = menuFor
        val sm = sumMenu
        val pr = promptReq
        val img = ImgView.path.value
        when {
            //全屏看图排最前：点开哪儿都能盖住其它面板
            img != null -> ImgViewerDialog(img) { ImgView.close() }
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
                    // 编辑重发：正文与附件一起回填主输入区。走输入区而不是纯文本弹窗，
                    // @ 提及 / 斜杠命令 / 工具引用 / 加号新增附件全都能继续用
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
        //上下文用量小卡片：贴着顶栏预算环弹出，点外面任意处收起
    if (ctxOpen) {
        Box(Modifier.fillMaxSize().tap { ctxOpen = false })
        CtxCard(cst[0], Cfg.ctxTokenBudget, cst[1], cst[2], ctxRingX, ctxRingY)
    }
        //语音长按的边框光效：画在最外层，压在整页之上，只看得到贴着机身边缘的一条
        EdgeGlow(glow.value)
        //智能体切换：点顶栏副标题里的「头像 + 名字」，从原位置缩放展开一块玻璃弹窗。
        //只提供切换，不放「管理角色」入口——编辑智能体统一去设置里做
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
                        //正文只在展开时组合：关掉后列表与滚动都不参与重组
                        if (showPersona) PersonaListBody { showPersona = false }
                    }
                } else {
                    //无玻璃兜底：SDK_INT < 33（安卓12及以下）没有 backdrop，上面整块玻璃弹窗不会组合，
                    //以前点顶栏「头像 + 名字」毫无反应，这里用系统 Dialog 顶上
                    PlainPopup(show = showPersona, onDismiss = { showPersona = false }) {
                        PersonaListBody { showPersona = false }
                    }
                }
            }
        }
        //顶层承载器宿主：输入栏玻璃弹窗（加号 / 三条杠）在这里渲染，
        //提到根层才不会被输入区的裁剪和层级压住。空的时候不占触摸
        TopLayerHost(state = topLayer)
        //应用内桌宠：只在「仅应用内展示」时出现，压在输入区右上，不挡发送键
        PetInApp(Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 96.dp))
    }
    }//根内容层
} //聊天界面
/**
 * 运行状态行：阶段文案 + 秒表 + 已收字数，贴在输入框正上方。
 * 只有真在跑才渲染（停手后不留「已停止」杵在那儿）；终止统一走发送键，这里不给按钮。
 * 自带计时器：每秒两跳刷新秒数，外壳重组不会打断它。
 */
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

/**
 * 重试卡片：形制对齐工具卡（[RunningCard] / ToolLine）。
 *
 * 一轮对话里无论重试多少次，都只有这一张卡片：
 *   · 重试中：左边转圈，标题「重试中」，副行「正在进行第 N 次重试（共 M 次）」，右侧「取消」；
 *   · 救回来：原地翻成成功态（绿），不再新建卡片；
 *   · 彻底失败：翻成失败态（红），副行「重试了 N 次，仍然失败」；
 *   · 用户取消：翻成取消态（灰），副行「已重试 N 次，已由你取消」。
 * 结束态停留几秒后由界面自己收起，Agent 不为了动画阻塞对话流程；点卡片也能立刻收起。
 */
@Composable
private fun RetryCard() {
    val info = Agent.retry ?: return
    val running = info.phase == RetryInfo.PHASE_RUNNING
    //结束态是给用户看一眼的，看清楚就收；点卡片可以提前收
    LaunchedEffect(info.phase) {
        if (!running) {
            delay(6000)
            Agent.clearRetry()
        }
    }
    //配色：进行中跟主题色，成功绿，失败红，取消用中性灰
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
    } //图标盒底色
    val title = when (info.phase) {
        RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok)
        RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail)
        RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort)
        else -> stringResource(R.string.cs_retry_t)
    } //卡片标题
    //副行：进行中报进度，结束态报「总共重试了几次」
    val line = when (info.phase) {
        RetryInfo.PHASE_OK -> stringResource(R.string.cs_retry_ok_n, info.nth)
        RetryInfo.PHASE_FAIL -> stringResource(R.string.cs_retry_fail_n, info.nth)
        RetryInfo.PHASE_ABORT -> stringResource(R.string.cs_retry_abort_n, info.nth)
        else -> stringResource(R.string.cs_retry_nth, info.nth, info.total)
    }
    //状态码：0 表示拿不到状态码（连接失败 / 超时），单独用「网络错误」文案
    val code = if (info.code == Cfg.RETRY_NET) stringResource(R.string.cs_retry_net)
    else stringResource(R.string.cs_retry_code, info.code)
    Column(
        Modifier
            .fillMaxWidth()
            // Same indent as the tool cards so it lines up with the assistant body
            .padding(start = if (Cfg.showAvatar) 34.dp else 0.dp)
            .liquidBg(bubbleShape(12.dp))
            .border(1.dp, BorderGray, bubbleShape(12.dp))
            .tap { if (!running) Agent.clearRetry() }
            .padding(horizontal = bubblePadH(10.dp), vertical = bubblePadV(10.dp))
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            //图标盒与工具卡同尺寸：22dp、7dp 圆角、同色系浅底
            Box(
                Modifier
                    .size(22.dp)
                    .liquidBg(RoundedCornerShape(7.dp), tint = tintSoft),
                contentAlignment = Alignment.Center
            ) {
                when (info.phase) {
                    //进行中转圈：结束态换成静态图标，避免「已经结束了还在转」的错觉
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
                //取消：只停后续重试，本轮按失败收尾，错误回复照常落到会话里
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
            }
        }
        //详情：进行中才有排查价值，结束态只看状态码与次数；卡片不是日志窗口，最多两行
        if (running && info.detail.isNotBlank()) {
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
} //重试卡片
/**
 * 智能体列表正文：顶栏玻璃弹窗与无玻璃兜底弹窗共用同一份。
 * 抽出来的原因：SDK_INT < 33（安卓12及以下）拿不到 backdrop，玻璃弹窗整块不组合，
 * 正文写在里面就等于功能直接消失；这里两处都调它，样式/行为一致。
 */
@Composable
private fun PersonaListBody(onPicked: () -> Unit) {
    Column(
        Modifier
            .padding(horizontal = 14.dp, vertical = 12.dp)
            .heightIn(max = 400.dp)
            .verticalScroll(rememberScrollState())
    ) {
        // Rows keep only avatar and role name: the description crowded the popup and
        // did not help picking a role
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
} //智能体列表正文

/** Agent picker row: leading avatar plus the role name, no description line */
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
} //智能体行

/**
 * One-shot reveal for the message a branch switch brought into view: the new page fades in
 * while it settles up a few dp. Both values are read only inside `graphicsLayer`, so the
 * animation never re-enters composition and never re-measures the list item.
 *
 * @param hit true for the item that owns [Agent.branchFlashId]
 */
@Composable
private fun Modifier.branchReveal(hit: Boolean): Modifier {
    val fade = remember { Animatable(1f) }
    val rise = remember { Animatable(0f) }
    val density = LocalDensity.current.density
    LaunchedEffect(Agent.branchFlashTick) {
        // Consume the tick once: an item scrolled back into view later must stay still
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
} //branch reveal
/**
 * One jump pill label for a conversation round. Source and truncation follow Cfg so the user can
 * pick between their own words, the first sentence of the reply, or both.
 */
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
} //jump pill label

/**First non blank line of a message body */
private fun jumpFirstLine(body: String): String =
    body.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()

/**First sentence of a message body: cut on the common CJK and latin terminators */
private fun jumpFirstSentence(body: String): String {
    val line = jumpFirstLine(body)
    if (line.isBlank()) return ""
    val cut = line.indexOfFirst { it == '。' || it == '！' || it == '？' || it == '；' || it == '.' || it == '!' || it == '?' }
    return if (cut >= 0) line.substring(0, cut + 1) else line
} //first sentence