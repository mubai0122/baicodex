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

@Composable
internal fun InputBar(
    input: String,
    hint: String,
    modelLabel: String,
    modeLabel: String,
    onOpenMode: () -> Unit,
    onChange: (String) -> Unit,
    //大段粘贴转存成文件后的回调（长文本挂成附件）；语音听写与普通输入不会走到这里
    onFile: (String) -> Unit = {},
    images: List<String>,
    files: List<String>,
    onOpenConfig: () -> Unit,
    onOpenAttach: () -> Unit,
    // Camera entry inside the plus popup: the page owns the system camera launch and imports the shot
    onCamera: () -> Unit = {},
    //加号弹窗里的图库 / 文件选择：由页面把系统选择器交给输入区，弹窗才能像 参考实现 一样就地弹出
    onPickImage: () -> Unit = {},
    onPickFile: (kind: String, mime: String) -> Unit = { _, _ -> },
    onOpenModel: () -> Unit,
    //模型弹窗里的「配置 / 去设置选模型」入口：由页面提供，弹窗自己只管关不关
    onOpenModelSettings: () -> Unit = {},
    onExpand: () -> Unit,
    onRemoveImage: (String) -> Unit,
    onRemoveFile: (String) -> Unit,
    //语音模式：整条输入行换成长按说话，语音位换键盘位
    voiceMode: Boolean = false,
    onToggleVoice: () -> Unit = {},
    //面板锚点上报：点哪个胶囊就把它的屏幕矩形交给页面，面板卡片按它定位
    onAnchor: (Rect) -> Unit = {},
    onHoldStart: () -> Unit = {},
    onHoldEnd: (Boolean) -> Unit = {},
    //简约输入框态用：上下文预算环从顶栏挪到三条杠左边，需要占用值与锚点回调
    ctxTok: Int = 0,
    ctxBudget: Int = 0,
    onOpenCtx: () -> Unit = {},
    onCtxPos: (Int, Int) -> Unit = { _, _ -> },
    //聊天页根采样器（miuix LayerBackdrop）：非空且设备支持运行时着色器时，输入框走真玻璃
    glassBackdrop: Backdrop? = null,
    //页面根层的顶层承载器状态：玻璃弹窗要提到根层渲染（），否则被输入区裁剪/压住
    topLayer: TopLayerState,
    //玻璃卡片本体的屏幕矩形（不含外层避让内边距）：页面拿它当消息可见/可采样的边界，
    //底边用于裁剪下沿，左右边用于让裁剪圆角与卡片圆角重合
    onCardBounds: (Rect) -> Unit = {},
    //键盘是否处于静止（收起/升起完成）。为 true 时才采卡片矩形：
    //键盘动画期间鼠标位置每帧都在变，在布局回调里写 state 会让输入栏每帧重新测量（含 BasicTextField 文本测量），
    //这是「输入框上移动画掉帧」最贵的一笔开销
    imeIdle: Boolean = true,
    onSend: () -> Unit
) {
    val ctx = LocalContext.current
    //四个入口胶囊各自的屏幕矩形：点的时候交给页面，面板卡片按它贴边弹出
    var rModel by remember { mutableStateOf(Rect.Zero) }
    var rMode by remember { mutableStateOf(Rect.Zero) }
    var rCfg by remember { mutableStateOf(Rect.Zero) }
    var rAttach by remember { mutableStateOf(Rect.Zero) }
    //输入框聚焦请求：点容器里任何空白处都直接进输入态（原来只有正文那一小块能点，热区太窄）
    val inputFocus = remember { FocusRequester() }
    //长按输入框直接开语音识别：450ms 内抬手就交给文本框正常放光标，按住不放才算长按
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
            //语音关闭时不吃长按：手势直接放行，文本框照常弹选择菜单
            if (!Audio.voiceOn()) return@awaitEachGesture
            Voice.toggle(ctx) { t -> onChange((latestInput + t).trim()) }
            //这次长按剩下的事件全吃掉，免得文本框同时弹出文字选择菜单
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                e.changes.forEach { it.consume() }
                if (e.changes.none { it.pressed }) break
            }
        }
    }
    //悬浮模式：只把输入框本体拎出来浮着，外层不铺任何背景，留着 BgGray 底
    //实体键盘：用 TextFieldValue 自己持光标，回车发送、Shift+回车换行，左右键自己挪（部分外接键盘/输入法不转给文本框）
    var field by remember { mutableStateOf(TextFieldValue(input)) }
    //外部改文本（发送后清空 / 草稿恢复 / @插入 / 长按语音识别插入）才同步进输入框。
    //输入法正在组合时绝不改写文本或光标：讯飞语音听写会一直 setComposingText 累积，
    //抢一次就让输入法认为上下文变了，这次识别作废 —— 用户看到的就是「说到一半被截断」。
    //用 snapshotFlow 取最新值，避免「旧字符串 vs 新输入框」对不上时把文本回退到上一版。
    LaunchedEffect(Unit) {
        snapshotFlow { latestInput }.collect { v ->
            if (field.text != v && field.composition == null) field = TextFieldValue(v, TextRange(v.length))
        }
    }
    fun caretTo(i: Int) {
        val at = i.coerceIn(0, field.text.length)
        field = field.copy(selection = TextRange(at))
    }
    //排版结果：上下键要按「同一列、上一行/下一行」落位，只靠字符偏移会在换行处乱跳
    var layoutRes by remember { mutableStateOf<androidx.compose.ui.text.TextLayoutResult?>(null) }
    fun caretLine(dy: Int) {
        val lr = layoutRes ?: return
        val at = field.selection.start.coerceIn(0, field.text.length)
        val line = lr.getLineForOffset(at)
        val target = line + dy
        if (target < 0 || target > lr.lineCount - 1) return
        //沿用当前列的水平位置，找不到就取该行末尾
        val x = lr.getHorizontalPosition(at, usePrimaryDirection = true)
        val y = (lr.getLineTop(target) + lr.getLineBottom(target)) / 2f
        caretTo(lr.getOffsetForPosition(androidx.compose.ui.geometry.Offset(x, y)))
    }
    val keyHandling = Modifier.onPreviewKeyEvent { e ->
        if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val t = field.text
        when {
            e.key == Key.Enter || e.key == Key.NumPadEnter -> {
                //回车发送开关（设置 → 个性化）：关掉后回车只换行，Shift+回车始终换行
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
                //多行时按行移动；单行没有上一行就交给默认（回到开头由系统处理）
                if (layoutRes != null) { caretLine(-1); true } else false
            }
            e.key == Key.DirectionDown && !e.isShiftPressed -> {
                if (layoutRes != null) { caretLine(1); true } else false
            }
            //小键盘回车已在上面合并处理，这里不再单独分支
            else -> false
        }
    }
    val floating = Cfg.floatInput
    //简约输入框态：思考/最大收起、运行模式进模型面板、输入框变透明胶囊、语音改圆形键
    val minimal = Cfg.uiMinimalInput
    //加号 / 三条杠的玻璃形变弹窗（）：按钮自己拥有弹窗状态，就地弹在按钮上方，
    //不再走页面那套「面板槽位 + 锚点矩形」的自绘卡片
    var showAttach by remember { mutableStateOf(false) }
    var showCfg by remember { mutableStateOf(false) }
    //模型胶囊也走同一套玻璃弹窗（配置列表 → 该配置已勾选的模型）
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
    //输入卡片顶边（像素）：弹窗按它算可用高度，绝不压住输入框
    var cardTopPx by remember { mutableFloatStateOf(0f) }
    //用 rememberUpdatedState 包一层：布局回调挂在 Unit key 上不会因参数变化重建，
    //直接捕获 imeIdle 会永远是首帧值
    val idleState = rememberUpdatedState(imeIdle)
    //抽屉推开正文的距离（px）：采样自己坐标前先问一句「我是不是被整体挪走了」
    val drawerShift = b.ai.ui.overlay.LocalDrawerShift.current
    //加号弹窗：上方空间足够就向下排，键盘弹起时也不会被裁
    val attachLayout = rememberInputBarPopupLayout(
        inputContainerTopPx = cardTopPx,
        anchorTopPx = attachTop,
        anchorBottomPx = attachBottom,
        measuredHeightPx = attachPopupH
    )
    //三条杠弹窗：内容是长卡片（开关 + 滑块），高度上限比加号那版放宽
    val cfgLayout = rememberInputBarPopupLayout(
        inputContainerTopPx = cardTopPx,
        anchorTopPx = cfgTop,
        anchorBottomPx = cfgBottom,
        measuredHeightPx = cfgPopupH
    )
    //模型弹窗：同样是长列表（配置 → 模型），按同一套空间预算算高度
    val modelLayout = rememberInputBarPopupLayout(
        inputContainerTopPx = cardTopPx,
        anchorTopPx = modelTop,
        anchorBottomPx = modelBottom,
        measuredHeightPx = modelPopupH
    )
    //模型卡片宽度：玻璃弹窗默认按内容宽度收，行里的开关和滑块会被挤得很窄。
    //这里给一个实宽（窄屏时自动收到屏宽 - 40dp），正文 Column 也用同一个宽度，行才会横向铺满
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
            //简约态：这四个 chip 全部收起（模式进模型面板、语音变圆形键到底部）
            if (!minimal) {
            //运行模式：五档（计划 / 标准 / 代码 / 极简 / 创造），放在快捷键第一位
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
            //深度思考开关：直接改配置，下一轮请求生效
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
            //最大模式：把单轮上限抬到 8192，长任务不容易被截断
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
            //语音总开关关掉时（设置 →模型 →语音引擎=关闭）这里整块不渲染
            if (Audio.voiceOn()) {
            Spacer(Modifier.width(6.dp))
            //语音：点一下进语音模式（话筒换成键盘），再点一下回文字输入；听写本身改成按住说话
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
                            //接口模式显示已录秒数与上限，看着数字知道还要说多久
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
            } //语音开关
            }
            //全屏输入入口（旧位置）：总开关关掉、或者开着新逻辑时都不出现；
            //新逻辑下入口在三条杠左侧、超过设置里的阈值字数才出现，不再在这里重复一个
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
            //选中就是缩略图，右上角 × 直接删
            ImgThumbs(images = images, size = 56.dp, onRemove = onRemoveImage)
        }
        if (files.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            //文件同样挂着一条，× 摘掉
            FileChips(files = files, onRemove = onRemoveFile)
        }
        //错误只在输入区停 3 秒：语音不可用这类提示常驻会把输入框顶高，切键盘也不会自己消（用户反馈）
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
        //输入容器与发送键都从 44dp 起算，单行时严格等高；多行时发送键贴底
        //悬浮模式：输入框和发送键各自带投影浮起来，周围仍是页面底色，不再铺整块白卡
        //简约态：透明胶囊不要投影，去掉这层阴影（用户：发送键背景模糊与阴影都去掉）
        val floatShadow = if (floating && !minimal) Modifier.shadow(12.dp, RoundedCornerShape(14.dp)) else Modifier
        //忙的时候也允许「发送」：点下去进排队队列，按钮自己切半透明态
        val hasContent = input.isNotBlank() || images.isNotEmpty() || files.isNotEmpty()
        //语音模式：整条输入行换成一个「长按说话」条，键盘 / 发送都让位
        if (voiceMode) {
            VoiceHoldBar(
                onStart = onHoldStart,
                onEnd = onHoldEnd,
                onSwitchKeyboard = onToggleVoice,
                modifier = Modifier.fillMaxWidth().then(floatShadow)
            )
        } else {
        //输入框和纸飞机键同一个容器：glassPanel（真玻璃 + 边缘高光 + 轻折射），
//设备不支持运行时着色器（Android 13 以下）时自动回落 squircle 实色底，观感仍与卡片一致
//抽屉在场（含拖动与开合动画）期间走平涂胶囊：玻璃每帧都要按整页新变换重采样，
//而抽屉动画期间输入栏正好在视野右侧那条里。只切 Modifier，不动子树（BasicTextField 不会被重建）
val glassOn = glassBackdrop != null && isRuntimeShaderSupported() && GlassPerf.heavy
val radius = if (minimal) 20.dp else 24.dp
val inputShape = remember(radius) { GlassShape(radius) }
//简约态：输入框不要任何底色/描边（用户反馈「输入框又有背景了」），只留一颗透明胶囊
val glassBox = if (glassOn) {
    Modifier.glassPanel(
        backdrop = glassBackdrop,
        shape = inputShape,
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
    //兜底（无着色器 / 未接采样器）：统一白卡胶囊，简约态只去描边、不去底色
    Modifier
        .clip(if (minimal) RoundedCornerShape(50) else RoundedCornerShape(14.dp))
        .background(SurfaceCard)
        .border(if (minimal) 0.dp else 1.dp, BorderGray, if (minimal) RoundedCornerShape(50) else RoundedCornerShape(14.dp))
}//输入容器底
//简约态：上下高度压一点、左侧留多点空（占位文字整体右移，胶囊左弧不吃字）
//非简约态也再收 2dp：垂直留白少了，文字区就更"满"，点击也更容易落在输入框里
val boxPadStart = if (minimal) 18.dp else 10.dp
val boxPadV = if (minimal) 4.dp else 6.dp
//输入框本体：玻璃/阴影套在整行上（语音键、发送键、三个图标都在框内），
//内层 Row 只负责排布，图标才能贴着「整行右内边」与发送键右缘对齐
Box(
    Modifier
        .fillMaxWidth()
        .heightIn(min = if (minimal) 40.dp else 44.dp)
        .then(floatShadow)
        .then(glassBox)
        //卡片真实矩形：消息最多只能穿到这里，再往下直接裁掉（不再用浮层底边，那个偏低一条内边距）
        .onGloballyPositioned {
            //只在键盘静止时采样：动画期间位置每帧都在变，写 state 会让整条输入栏每帧重测
            if (!idleState.value) return@onGloballyPositioned
            //抽屉把整页推开了：boundsInRoot 含整层平移，采进来裁剪线会歪掉面板宽度那一截
            if (drawerShift() > 0.5f) return@onGloballyPositioned
            val r = it.boundsInRoot()
            cardTopPx = r.top //弹窗按卡片顶边算可用高度
            onCardBounds(r)
        }
        //整块输入容器都能点：空白处 / 底排留白点下去直接聚焦输入框，
        //子控件（按钮、模型胶囊）自己会消费触摸，这里不会抢它们的点击
        .pointerInput(Unit) {
            detectTapGestures(onTap = { runCatching { inputFocus.requestFocus() } })
        }
        .padding(start = boxPadStart, end = 6.dp, top = boxPadV, bottom = boxPadV)
) {
Row(
    Modifier.fillMaxWidth(),
    //语音键与发送键压在输入框最下面：多行输入时不再跟着正文浮在中间
    verticalAlignment = Alignment.Bottom
) {
            Column(Modifier.weight(1f)) {
                    //正文独占一行：全屏 / 配置 / 附件统一挪到底部那一排
                    //正文区对齐参考实现：最小高 36dp、内边距 6/5，占位文字与正文同基线
                    Box(
                        //右侧给「全屏 / 配置 / 附件 / 优化」四个图标让位：全屏按钮只在长文本时出现，
                        //所以这里跟着字数动态留白，短文本不白白少掉 32dp 的行宽
                        Modifier.fillMaxWidth().padding(end = if (input.length > 15) 128.dp else 96.dp)
                            //正文区再高一点：文字区更好点命中，多行时也不会显得扁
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
                                //输入法正在组合（含语音听写）就原样收下，任何改写都会打断它
                                val composing = v.composition != null
                                //@技能整段删除：退格落在 token 里就整块抹掉，不留半截
                                val t = when {
                                    composing -> v.text
                                    v.text.length < base.length -> atomicMentionDelete(base, v.text)
                                    else -> v.text
                                }
                                //粘贴转存（长文挂附件）只在非组合输入时做：语音听写的累积文本不能被当成粘贴吞掉
                                val out = if (composing) t else pasteGuard(base, t) { p -> onFile(p) }
                                field = if (out == v.text) v
                                else v.copy(text = out, selection = TextRange(out.length), composition = null)
                                if (out != input) onChange(out)
                            },
                            textStyle = androidx.compose.ui.text.TextStyle(fontSize = 13.sp, color = TextPrimary),
                            maxLines = Cfg.inputLines,
                            //软键盘右下角给「发送」：手机上回车键是 IME action，不走 KeyEvent，
                            //只接管 onPreviewKeyEvent 的话，外接键盘能用、软键盘还是换行
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                                imeAction = androidx.compose.ui.text.input.ImeAction.Send
                            ),
                            keyboardActions = androidx.compose.foundation.text.KeyboardActions(
                                onSend = { onSend() }
                            ),
                            onTextLayout = { layoutRes = it },
                            //@名称 渲染成蓝色标签（只染色不改字，光标位置不变）
                            visualTransformation = mentionVisual(),
                            cursorBrush = SolidColor(AccentBlue),
                            modifier = Modifier.fillMaxWidth().focusRequester(inputFocus).then(longPressVoice).then(keyHandling)
                        )
                    }
        //输入框右侧外侧：配置（三条杠）／附件（加号）／提示词优化，贴在语音键与发送键正上方、靠右对齐
                    Spacer(Modifier.height(2.dp))
                    //底部一行：左边模型胶囊（超出就省略，不挤压右侧按钮），右边配置与附件
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Row(
                            Modifier
                                // Weighted with fill = false: the pill only claims the space it
                                // needs and never eats the ring lane. Without the weight a long
                                // model name pushed the context ring out of the visible row.
                                .weight(1f, fill = false)
                                //宽度上限按 200dp 基线 ×1.7 = 340dp，长模型名尽量整串显示
                                .widthIn(max = 340.dp)
                                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                                .glassPopupAnchor(modelAnchor, cornerRadius = 12.dp)
                                .onGloballyPositioned {
                                    val r = it.boundsInRoot()
                                    rModel = r
                                    modelTop = r.top
                                    modelBottom = r.bottom
                                }
                                //模型胶囊自己弹玻璃弹窗，不再走页面面板槽位
                                .tap { showModel = true }
                                //高度压 2dp：上下内边距各减 1dp，胶囊整体矮 2dp（用户反馈「太高」）
                                //左右内边距加宽：宽度太窄时模型名会被提前省略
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
                            //右侧折叠箭头已按用户要求删掉：整个胶囊就是按钮，多余指向符号只会占宽
                        }
//右侧图标组靠 Row 末尾对齐：胶囊已经带 weight，剩余空间自然落在它右边
                        Spacer(Modifier.weight(1f))
                        Spacer(Modifier.width(6.dp))
                        //简约态：预算环放在魔法棒右侧，紧贴容器外那颗语音键（顶栏那只环在极简标题栏里被收起）
                        if (minimal) {
                            CtxRing(tokens = ctxTok, budget = ctxBudget, onPos = onCtxPos) { onOpenCtx() }
                            Spacer(Modifier.width(2.dp))
                        }
                    }
                }
            Spacer(Modifier.width(6.dp))
            //简约态：语音改成圆形包裹的按键，紧贴发送键左侧（顶部那枚语音 chip 已收起）
            if (minimal && Audio.voiceOn()) {
                VoiceCircle(
                    voiceMode = voiceMode,
                    listening = Voice.listening,
                    onTap = onToggleVoice
                )
                Spacer(Modifier.width(6.dp))
            }
            //纸飞机小圈：内嵌在输入框右侧，禁用时灰底灰图标
            SendButton(hasContent = hasContent, onSend = onSend, minimal = minimal)
        }
        //三个图标：贴输入框整行右内边（右缘与发送键对齐），纵向叠在语音键/发送键正上方
        //在 glassBox 内部，所以仍在输入框里面；不占布局高度
        Row(
            Modifier.align(Alignment.BottomEnd).padding(bottom = 38.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
                        //三条杠：配置——玻璃形变弹窗，内容是长卡片（开关 + 滑块）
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
                        //加号：附件——玻璃形变弹窗（图片 / 文件 / 音频 / 视频 / 歌曲）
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
                        //全屏输入：字数过阈值才冒出来（短文本没必要全屏），缩小后放到加号右边
                        //尺寸从 32dp/19dp 收到 24dp/15dp：原来那颗比加号还大，抢视线
                        if (Cfg.fullInputOn && input.length > Cfg.fullInputTh) {
                            Box(
                                Modifier.size(24.dp).tap { onExpand() },
                                contentAlignment = Alignment.Center
                            ) {
                                IcExpand(TextSecondary, side = 15.dp, stroke = 1.5.dp)
                            }
                        }
                        //全屏输入挪到加号右边：最右那颗才是放大，尺寸收到 24dp
                        //提示词优化（原在底部行，跟上面两个一起收到框顶）
                        //提示词优化
                        //原文单独存一份，回滚时原样写回，不做二次加工
                        var optBack by remember { mutableStateOf<String?>(null) }
                        var optBusy by remember { mutableStateOf(false) }
                        val optScope = rememberCoroutineScope()
                        //总开关关掉就不出现魔法棒：设置 →对话 →提示词优化 里可关
                        if (Cfg.promptOptOn) {
                        Box(
                            Modifier
                                .size(36.dp)
                                .tap(enabled = input.isNotBlank() && !optBusy) {
                                    val back = optBack
                                    if (back != null) {
                                        //已经优化过：点一下还原原文
                                        onChange(back)
                                        optBack = null
                                    } else {
                                        //第一次：先留原文，再跑优化，结果回填输入框
                                        val origin = input
                                        optScope.launch {
                                            optBusy = true
                                            val out = PromptOptimizer.run(origin, Cfg.agentMode, images + files, modeLabel)
                                            optBusy = false
                                            //按失败原因给准话：别再把「没配模型」「内容超长」「接口报错」混成一句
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
                                //已优化：魔法棒直接形变成对号（自绘、单色、无底），点一下回滚
                                IcWandToCheck(AccentBlue, side = 21.dp, stroke = 2.6.dp)
                            } else {
                                Box(Modifier.size(23.dp), contentAlignment = Alignment.Center) {
                                    //可优化态：魔法棒 + 三颗递进闪星；点下去它自己直接变对号，不经过加号
                                    IcWand(
                                        if (optBusy) TextSecondary.copy(alpha = 0.45f) else TextSecondary,
                                        side = 21.dp,
                                        stroke = 2.0.dp
                                    )
                                }
                            }
                        }
                        } //提示词优化总开关
        }
        }

        }
    }

    //两个玻璃形变弹窗（）：挂在 TopLayer 上，弹出时不会在自己的子树里采样到自己。
    //LocalTopLayer 在这里就地提供，宿主是页面根层的 TopLayerHost
    CompositionLocalProvider(LocalTopLayer provides topLayer) {
    TopLayer {
        //附件列表条目：玻璃弹窗与无玻璃兜底共用同一份数据，文案/动作不会走样
        val attachPicks = listOf(
            // Camera first: shooting a photo is the most frequent attachment path.
            // Every row uses an outline icon from miuix glass so the whole sheet keeps one weight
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
        //加号 → 附件列表：与 附件选择器组件 完全一套玻璃弹窗外观
        if (glassBackdrop != null) {
            //探针：三个弹窗任一打开时留一条日志，用户反馈「点了没反应」时能直接分辨走的是哪条分支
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
                //只在展开时组合正文：弹窗关闭时不做任何组合，就不会有滑块/动画在后台空转
                if (showAttach) {
                //图片 / 文件 / 音频 / 视频 / 歌曲：一行一项，点完立刻收起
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
            //三条杠 → 本轮配置：长卡片内容塞进同一个玻璃弹窗，高度上限按输入框上方剩余空间给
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
                //长卡片正文只在展开时组合：滑块与 LaunchedEffect 平时不跑，滚动列表才不掉帧
                //玻璃弹窗自己不带内边距，正文四周留白要自己加，否则会顶到弹窗边缘上
                if (showCfg) Column(Modifier.padding(horizontal = 16.dp, vertical = 14.dp)) {
                    CfgPanelBody()
                }
            }//三条杠玻璃弹窗
            //模型胶囊 → 配置列表 / 该配置已勾选的模型，同一套玻璃弹窗
            GlassTransformPopup(
                show = showModel,
                onDismissRequest = { showModel = false },
                anchor = modelAnchor,
                backdrop = glassBackdrop,
                gap = modelLayout.gap,
                //宽度直接写死到 modelCardW：min/max 同时给，弹窗不再按内容收缩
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
            //无玻璃兜底：SDK_INT < 33（安卓12及以下）拿不到 backdrop，上面整块玻璃弹窗都不会组合，
            //以前这里就是空缺 → 加号 / 三条杠 / 模型胶囊点了毫无反应。改用系统 Dialog 顶上，功能一致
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

/** 简约态的语音键：不要外圈、不要底色，只留一个话筒图标（录音中变红）；
 *  点一下在语音 / 键盘之间切换 */
@Composable
internal fun VoiceCircle(voiceMode: Boolean, listening: Boolean, onTap: () -> Unit) {
    Box(
        Modifier.size(34.dp).clip(CircleShape).tap { onTap() },
        contentAlignment = Alignment.Center
    ) {
        if (voiceMode) IcKeyboard(TextSecondary, side = 19.dp)
        else IcMic(if (listening) DangerRed else TextSecondary, side = 19.dp)
    }
} //圆形语音键

/** 按住说话的条子：按下开听、上滑取消、松手收尾；光效由外部按回调驱动 */
@Composable
internal fun VoiceHoldBar(
    onStart: () -> Unit,
    onEnd: (Boolean) -> Unit,
    //右侧键盘键：点一下从语音切回文字输入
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
                        //上滑超过 56dp 就算取消：松手时这段识别结果直接丢掉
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
        //中间那组（话筒 + 提示文字）保持水平居中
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
        //右端键盘键：语音模式下唯一的回头路，点一下回到键盘输入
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
} //长按说话条