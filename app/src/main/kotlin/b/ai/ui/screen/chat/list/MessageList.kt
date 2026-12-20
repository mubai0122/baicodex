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

package b.ai.ui.screen.chat.list

import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.main.*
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
import b.ai.ui.widget.MsgPicCards
import b.ai.ui.widget.MsgPics
import b.ai.ui.widget.MsgMedia
import b.ai.ui.widget.MsgMediaCards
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
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.baiCardBg
import b.ai.ui.glass.pageBg
import b.ai.ui.input.AttachPanel
import b.ai.ui.overlay.Ime
import b.ai.core.cfg.io.Drafts
import b.ai.ui.screen.settings.agent.IntentInbox
import b.ai.ui.widget.tap
import b.ai.net.mm.MediaDesc
import b.ai.net.api.llm.text
import b.ai.net.api.llm.OptResult
import b.ai.net.api.llm.PromptOptimizer
import b.ai.net.search.SearchAgg
import b.ai.net.search.SearchHit
import b.ai.net.search.roundCites

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.WindowInsets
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
import b.ai.agent.run.AskInbox
import b.ai.agent.run.RunningTool
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.AgentMode
import b.ai.core.media.img.Avatar
import b.ai.core.data.io.Attach
import b.ai.core.data.io.Opener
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
import b.ai.core.misc.time.Dates
import java.util.Date
import java.util.Locale
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.CardDivider
import b.ai.ui.theme.CardQuote
import b.ai.ui.theme.CardWell
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.theme.LocalUserFont
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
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
import androidx.compose.ui.res.stringResource
import b.ai.R

/**按轮分组：一条用户消息开启一轮，后面的助手/工具消息都归这一轮；总结卡不占轮次 */
internal fun roundsOf(list: List<ChatMsg>): List<List<ChatMsg>> {
    val out = ArrayList<List<ChatMsg>>()
    var cur = ArrayList<ChatMsg>()
    for (m in list) {
        if (m.role == "summary") continue
        if (m.role == "user" && cur.isNotEmpty()) {
            out.add(cur)
            cur = ArrayList()
        }
        cur.add(m)
    }
    if (cur.isNotEmpty()) out.add(cur)
    return out
} //按轮分组

/**展开更多轮次的胶囊：居中最上面，点一下多铺一批 */
@Composable
internal fun MoreRoundsPill(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center
    ) {
        Box(
            Modifier
                .baiCardBg(CircleShape, tint = SurfaceMuted, gate = 0.dp)
                .tap { onClick() }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(text, fontSize = 11.sp, color = TextSecondary)
        }
    }
} //展开更多轮次胶囊

/**
 * Branch switcher: `‹ n/m ›` sits right below the message it belongs to and is aligned with
 * that message's tail, so a resent message keeps its version switch at the bottom-right.
 * Clicking an arrow walks to the sibling message and moves the session head with it.
 *
 * @param tailPad end inset matching the message tail, see [branchTailPad]
 */
@Composable
internal fun BranchBar(idx: Int, total: Int, tailPad: Dp, onSwitch: (Int) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .padding(end = tailPad, top = 1.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically
    ) {
        BranchArrow("‹") { onSwitch(-1) }
        Text(
            "$idx/$total",
            fontSize = 10.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 3.dp)
        )
        BranchArrow("›") { onSwitch(1) }
    }
} //branch switcher

/**
 * End inset for [BranchBar] so the arrows stop exactly at the message tail:
 * a user message that still draws its avatar on the right reserves the avatar lane,
 * every other message keeps the usual 16dp breathing room.
 */
internal fun branchTailPad(user: Boolean): Dp = when {
    user && Cfg.showAvatar -> avatarLane()
    user -> 0.dp
    else -> 16.dp
} //branch tail inset

/** 箭头小块：只留一个透明点击区，按下变蓝，不再套背景方块 */
@Composable
internal fun BranchArrow(glyph: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val press by src.collectIsPressedAsState()
    Box(
        Modifier
            .size(20.dp)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(glyph, fontSize = 14.sp, color = if (press) AccentBlue else TextSecondary)
    }
} //分支箭头

/**
 * 「对方正在输入…」占位气泡：分句模式下这条已发出、下一条还在等打字时长时出现。
 * 三个点按 360ms 循环轮流点亮，不做无限动画对象，只用一个相位整数驱动，开销最小。
 */
@Composable
internal fun TypingBubble() {
    var phase by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(360)
            phase = (phase + 1) % 3
        }
    } //三点轮流亮
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        //无卡片模式下头像按轮只出现一次，占位气泡不再重复挂头像
        if (Cfg.showAvatar && Cfg.chatCardStyle != 2) {
            AvatarView(Avatar.aiPath(), Cfg.avatarSize.dp)
            Spacer(Modifier.width(6.dp))
        }
        Row(
            Modifier
                .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape()))
                .padding(
                    horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(),
                    vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV()
                ),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(stringResource(R.string.cs_typing), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.width(3.dp))
            repeat(3) { i ->
                Text(
                    "·",
                    fontSize = 14.sp,
                    color = if (i == phase) TextPrimary else TextSecondary.copy(alpha = 0.35f)
                )
            }
        }
    }
} //正在输入占位

/**
 * 分句气泡的弹出动画：只给刚追加的那一条跑一次 spring，历史消息一律静态，
 * 否则进会话会满屏一起弹。
 * 两套手感：
 *   · 普通（Q弹）：0.84 起弹、damping 0.42，会过头一点再落回来，像苹果 Messages；
 *   · 真实引擎：damping 0.78 不回头，配合淡入 + 上浮，更像原生列表插入，不喧宾夺主。
 * 动画值只在 graphicsLayer 的 lambda 里读 —— 走绘制阶段，不触发重组、不重新排版。
 */
@Composable
internal fun BubbleBounce(id: Long, end: Boolean, content: @Composable () -> Unit) {
    // Realistic modes swap the springy pop for a restrained fade-and-rise, so they animate even
    // when the bounce switch is off
    val real = Cfg.waifuMode && Cfg.waifuNarrow
    val on = Cfg.waifuMode && (Cfg.waifuBounce || real)
    //首次组合时就把「这条是不是刚来的」定下来，之后重组不再变，滚动时旧消息不会跟着弹
    val fresh = remember(id) { on && id == Agent.lastAppendId }
    if (!fresh) {
        content()
        return
    }
    val a = remember(id) { Animatable(0f) }
    LaunchedEffect(id) {
        val d = if (real) 0.78f else 0.42f
        a.animateTo(1f, spring(dampingRatio = d, stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow))
    }
    Box(
        Modifier.graphicsLayer {
            val p = a.value
            val s = if (real) 0.96f + 0.04f * p else 0.84f + 0.16f * p
            scaleX = s
            scaleY = s
            //真实引擎带淡入，更像消息刚到达；Q弹模式保持原样不透明
            alpha = if (real) 0.35f + 0.65f * p else 1f
            //从说话人那一侧冒出来：用户贴右下、AI 贴左下
            transformOrigin = TransformOrigin(if (end) 1f else 0f, 1f)
            translationY = (1f - p) * (if (real) 14f else 10f).dp.toPx()
        }
    ) { content() }
} //分句气泡 Q弹

/**
 * Shared AI bubble frame: the single implementation used by both the committed
 * message item and the streaming placeholder.
 *
 * Keeping one frame guarantees the avatar lane, corner radius, padding and
 * background stay identical the moment a streamed reply is committed to the
 * message list, so the bubble never visually jumps.
 *
 * @param showAvatar true to draw the avatar, false to only reserve its lane
 * @param onBubbleLongPress long press on the bubble itself (copy / menu)
 * @param trailing content rendered below the bubble inside the same lane, e.g. meta line
 * @param content bubble body
 */
@Composable
internal fun AiBubbleFrame(
    showAvatar: Boolean = true,
    onBubbleLongPress: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        // Avatar lane: either the avatar itself or the same reserved indent
        if (Cfg.showAvatar) {
            if (showAvatar) {
                AvatarView(Avatar.aiPath(), Cfg.avatarSize.dp)
                Spacer(Modifier.width(6.dp))
            } else {
                Spacer(Modifier.width(avatarLane()))
            }
        }
        // Real sentence engine narrows the bubble to 3/7 of the width
        val narrow = Cfg.waifuMode && Cfg.waifuNarrow
        val maxW = (LocalConfiguration.current.screenWidthDp * 3 / 7).dp
        Column(
            Modifier
                .weight(1f, fill = !narrow)
                .then(if (narrow) Modifier.widthIn(max = maxW) else Modifier)
        ) {
            Column(
                Modifier
                    // No-card mode draws no background at all, keeping the text flush
                    .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape()))
                    .then(if (onBubbleLongPress != null) Modifier.longPress { onBubbleLongPress() } else Modifier)
                    .padding(
                        horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(),
                        vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV()
                    ),
                content = content
            )
            trailing?.invoke()
        }
    }
} //共用 AI 气泡壳

/**
 * Citation map for one reply body: derived from the web_search tool output of the round the
 * reply belongs to, so a [n] marker is drawn as a source chip only when this very round ran a
 * search that produced that number. The appearance switch gates the whole feature: with it
 * off no chip is built at all and the raw [n] text stays as it was written.
 */
@Composable
private fun rememberCites(msgId: Long): Map<Int, SearchHit> = remember(Agent.messages, msgId, Cfg.searchCite) {
    if (!Cfg.searchCite) emptyMap() else roundCites(Agent.messages, msgId)
} //引用角标映射

@Composable
internal fun MessageItem(
    m: ChatMsg,
    onToolDetail: (ChatMsg) -> Unit,
    onLongPress: (ChatMsg) -> Unit,
    onSumLong: (ChatMsg) -> Unit,
    /** 错误回复的「去配置」：传 errKind，由调用方决定跳哪一页设置 */
    onFix: (String) -> Unit = {},
    /**
     * 本条消息是否占用左侧头像位：true = 头像 + 缩进，false = 只留 34dp 缩进不画头像。
     * 无卡片样式下由 ChatScreen 每轮只给第一条 AI 侧内容置 true，效果等同整体式「整轮一张头像」。
     */
    showAvatar: Boolean = true
) {
    val ctx = LocalContext.current
    val thinkLatestId = remember(Agent.messages) { latestReasonId(Agent.messages) }
    when (m.role) {
        // User messages share one composer between the split and the whole-round styles
        "user" -> UserMsg(m, onLongPress = onLongPress)

        "tool" -> ToolMsg(m, onOpen = { onToolDetail(m) })
        "summary" -> SummaryMsg(m) { onSumLong(m) }

        else -> {
            // AI bubble body only; the shared frame owns avatar lane, background and padding
            val mt = m.meta
            AiBubbleFrame(
                showAvatar = showAvatar,
                onBubbleLongPress = { if (m.content.isNotBlank()) copyText(ctx, m.content); onLongPress(m) },
                // Sentence mode draws the meta line below the bubble, outside the frame body
                trailing = if (mt != null && Cfg.waifuMode && (Cfg.showUsage || Cfg.showMeta)) {
                    {
                        Spacer(Modifier.height(4.dp))
                        MetaLine(mt)
                    }
                } else null
            ) {
                if (m.reasoning.isNotBlank()) ThinkBlock(m, latest = thinkLatestId == m.id)
                // Inline local image paths: render as cards instead of raw text
                val pics = remember(m.content) { MsgPics.scan(m.content) }
                if (pics.isNotEmpty()) {
                    MsgPicCards(pics) { ImgView.open(it) }
                    Spacer(Modifier.height(6.dp))
                }
                // Video and audio artifacts get their own card: poster frame plus player
                val clips = remember(m.content) { MsgMedia.scan(m.content) }
                if (clips.isNotEmpty()) {
                    MsgMediaCards(clips)
                    Spacer(Modifier.height(6.dp))
                }
                if (m.content.isNotBlank()) {
                    // No-card mode: markdown body must not add its own padding, so the
                    // body left edge aligns with the thinking block above it
                    MdText(
                        m.content,
                        color = if (m.isError) DangerRed else null,
                        flush = Cfg.chatCardStyle == 2,
                        cites = rememberCites(m.id)
                    )
                }
                // Error reply: recovery actions pinned under the body
                if (m.isError) {
                    Spacer(Modifier.height(8.dp))
                    ErrActions(m, onFix)
                }
                // Same chips in the split style: one tap stays consistent across both layouts
                SuggestRow(m.suggests, m.id)
                // Non-sentence mode keeps the meta line inside the bubble
                if (mt != null && !Cfg.waifuMode && (Cfg.showUsage || Cfg.showMeta)) {
                    Spacer(Modifier.height(6.dp))
                    MetaLine(mt)
                }
            }
        }
    }
} //单条消息渲染

/**
 * 整体式聊天卡：一轮（你那句 + 该轮所有 AI 回复 / 思考 / 工具 / 附件 / 统计）收进同一张玻璃卡。
 *
 * 结构：
 *  · 头部：头像 + 你那句的摘要 + 「n 条」+ 展开箭头，整条可点；
 *  · 展开区：你的原话（浅底小块）→ 按到达顺序铺本轮回复与工具 → 尾部附带（统计行、分支切换、错误按钮）；
 *  · 折叠：高度走 animateContentSize 形变，箭头跟着转 180°，折叠后只剩一行头部。
 *
 * 取舍：卡内不再套气泡（不出现「卡里还有气泡」的双层玻璃），内容按段落铺开。
 */
@Composable
internal fun RoundCard(
    round: List<ChatMsg>,
    onToolDetail: (ChatMsg) -> Unit,
    onLongPress: (ChatMsg) -> Unit,
    onSumLong: (ChatMsg) -> Unit,
    onFix: (String) -> Unit,
    /** Outer modifier so the caller can attach the branch-switch reveal */
    modifier: Modifier = Modifier
) {
    val user = round.firstOrNull { it.role == "user" }
    val rest = round.filter { it.role != "user" }
    //一轮一张卡：卡头不再放摘要标题 / 条数 / 折叠箭头。
    //之前那行标题是把用户原话又缩了一遍，和卡里的真实气泡重复，所以整行去掉，卡始终展开。
    Column(
        modifier
            .fillMaxWidth()
            //无卡片模式下整轮按透明内容流排版，头像与工具调用仍沿用原有结构。
            .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape(18.dp), gate = 0.dp))
            .padding(horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(12.dp), vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV(10.dp))
    ) {
        //你的原话：走和分式完全同一个 UserMsg，样式一字不改
        if (user != null) {
            UserMsg(user, onLongPress = onLongPress, onCard = true)
            // A resent user message keeps its own version switch, pinned under the bubble tail
            if (user.bTotal > 1) {
                BranchBar(user.bIdx, user.bTotal, branchTailPad(user = true)) { d ->
                    Agent.switchBranch(user.id, d)
                }
            }
        }
        //本轮回复左侧统一挂一张 AI 头像（整轮一张，和 ChatGPT 一致；多条消息各挂一张会刷屏）
        val body: @Composable () -> Unit = {
            //每条工具行上方要写出模型为什么做这一步：意图来自它调用前说的那句话，
            //整轮只在换轮时重算一次，不随每条消息重组
            val intents = remember(rest) { toolIntents(rest) }
            //本轮所有回复：思考块 / 正文 / 工具入口 / 错误按钮，按到达顺序铺
            // Long stretches of tool calls fold into one row so the answer stays readable;
            // foldToolRuns keeps everything else in place, only adjacent tool results group up
            val rows = foldToolRuns(rest, Cfg.toolFold)
            rows.forEachIndexed { i, row ->
                // Two prose bodies stacked inside one card read as a single wall of text, so a
                // hairline goes between them. Tool rows already carry a badge and their own
                // spacing, so a message that follows a tool row needs none
                val prev = rows.getOrNull(i - 1)
                if (i > 0 && isProseRow(row) && prev != null && isProseRow(prev)) {
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(0.5.dp)
                            .background(CardDivider)
                    )
                }
                when (row) {
                    is ChatRow.Tools -> ToolFoldGroup(row.run, onCard = true) { m ->
                        ToolLine(m, intents[m.id].orEmpty()) { onToolDetail(m) }
                    }
                    is ChatRow.One -> roundOne(row.m, onLongPress, onFix, onToolDetail, onSumLong, intents)
                }
                // Resent / regenerated reply: keep `‹ n/m ›` under the message, aligned to its tail
                row.msgs.forEach { m ->
                    if (m.bTotal > 1) {
                        BranchBar(m.bIdx, m.bTotal, branchTailPad(user = false)) { d ->
                            Agent.switchBranch(m.id, d)
                        }
                    }
                }
            }
            //卡片最下方：整轮用量汇总（token 合计 / 耗时 / 模型，只露出一行）
            val metas = rest.mapNotNull { it.meta }
            if (metas.isNotEmpty() && (Cfg.showUsage || Cfg.showMeta)) {
                Spacer(Modifier.height(8.dp))
                MetaLine(mergeMeta(metas))
            }
        }
        //关注头像开关：关掉时行为和之前完全一致，一点位移都没有
        if (Cfg.showAvatar && rest.isNotEmpty()) {
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.Top) {
                AvatarView(Avatar.aiPath(), Cfg.avatarSize.dp)
                Spacer(Modifier.width(6.dp))
                Column(Modifier.weight(1f)) { body() }
            }
        } else {
            body()
        }
    }
} //整体式聊天卡

/**
 * True when a render row is an AI prose body, which is the only row type that needs a hairline
 * separator in front of it. Tool rows and summary cards already draw their own container.
 */
private fun isProseRow(row: ChatRow): Boolean =
    row is ChatRow.One && row.m.role != "tool" && row.m.role != "summary"

/**
 * One non-folded row inside a whole-round card: a tool line, a summary card or an AI body.
 * Kept as a named composable so the folding loop above stays a flat when-expression.
 */
@Composable
private fun roundOne(
    m: ChatMsg,
    onLongPress: (ChatMsg) -> Unit,
    onFix: (String) -> Unit,
    onToolDetail: (ChatMsg) -> Unit,
    onSumLong: (ChatMsg) -> Unit,
    intents: Map<Long, String> = emptyMap()
) {
    when (m.role) {
        //执行命令在卡内只留一行入口，参数与输出全在弹窗里看
        "tool" -> ToolLine(m, intents[m.id].orEmpty()) { onToolDetail(m) }
        "summary" -> SummaryMsg(m) { onSumLong(m) }
        else -> RoundAiBody(m, onLongPress = onLongPress, onFix = onFix)
    }
} //卡内单条

/**
 * 整体式卡内的一条工具执行：先一行交代模型为什么做这一步，再一行入口（图标 + 工具名 + 耗时 + 「详情」），
 * 参数与输出全部收进 ToolDetailDialog，不在卡内展开，也不再带 34dp 头像缩进（之前因此偏右）。
 *
 * @param intent the sentence the model wrote before this call; empty when it went straight to the
 *   call with no prose, in which case only the tool row is drawn and nothing shifts
 */
@Composable
internal fun ToolLine(m: ChatMsg, intent: String = "", onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        //意图放在工具行前面：先读「为什么」，再读「做了什么」，顺序和模型的思考顺序一致
        if (intent.isNotBlank()) {
            Text(
                intent,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, top = 4.dp, end = 8.dp)
            )
        }
        Row(
            Modifier
                .fillMaxWidth()
                .tap { onOpen() }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
        Box(
            Modifier
                .size(18.dp)
                // Inside the whole-round card the badge uses the recessed well tone so the row does
                // not stack a second bordered chip on the card face; no-card mode and the error
                // state keep their own fills
                .background(
                    when {
                        m.isError -> DangerRedSoft
                        Cfg.chatCardStyle == 2 -> SurfaceMuted
                        else -> CardWell
                    },
                    RoundedCornerShape(6.dp)
                ),
            contentAlignment = Alignment.Center
        ) {
            ToolIcon(m.toolName, if (m.isError) DangerRed else AccentBlue, side = 11.dp)
        }
        Spacer(Modifier.width(6.dp))
        Text(
            Tools.label(m.toolName ?: ""),
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
            maxLines = 1,
            modifier = Modifier.weight(1f)
        )
        // 截断用琥珀色单独标出来：红色只留给真失败，两种态的处理方式不一样
        val st = remember(m.id, m.isError, m.truncated, m.content) { ToolReport.stateOf(m) }
        if (st != ToolState.OK) {
            Text(
                stringResource(if (st == ToolState.ERROR) R.string.cs_fail else R.string.cs_trunc),
                fontSize = 9.sp,
                color = if (st == ToolState.ERROR) DangerRed else WarnAmber
            )
            Spacer(Modifier.width(6.dp))
        }
        if (m.toolMs > 0) {
            Text(
                msText(m.toolMs),
                fontSize = 9.sp,
                color = TextSecondary,
                fontFamily = FontFamily.Monospace
            )
            Spacer(Modifier.width(6.dp))
        }
        Text(stringResource(R.string.cs_detail), fontSize = 10.sp, color = AccentBlue)
        } //工具行
    } //意图行加工具行
} //卡内工具入口：内容只在弹窗

/** 整轮汇总：把本轮每条回复的统计加起来，token 取和、耗时取和，模型/供应商取最后一条有值的 */
internal fun mergeMeta(list: List<MsgMeta>): MsgMeta {
    if (list.size == 1) return list.first()
    return list.reduce { a, b ->
        a.copy(
            ms = a.ms + b.ms,
            firstMs = if (a.firstMs > 0) a.firstMs else b.firstMs,
            promptTokens = a.promptTokens + b.promptTokens,
            completionTokens = a.completionTokens + b.completionTokens,
            cachedTokens = a.cachedTokens + b.cachedTokens,
            at = if (b.at > 0) b.at else a.at,
            provider = b.provider.ifBlank { a.provider },
            model = b.model.ifBlank { a.model }
        )
    }
} //整轮统计汇总

/** 整体式卡内的一条 AI 回复：不带自己的气泡，只有正文、思考、统计与错误按钮 */
@Composable
internal fun RoundAiBody(m: ChatMsg, onLongPress: (ChatMsg) -> Unit, onFix: (String) -> Unit) {
    val ctx = LocalContext.current
    val thinkLatestId = remember(Agent.messages) { latestReasonId(Agent.messages) }
    Column(
        Modifier
            .fillMaxWidth()
            .padding(top = 8.dp)
            .longPress {
                if (m.content.isNotBlank()) copyText(ctx, m.content)
                onLongPress(m)
            }
    ) {
        // Card variant uses an opaque fill: no second glass layer inside the round card
        if (m.reasoning.isNotBlank()) ThinkBlock(m, onCard = true, latest = thinkLatestId == m.id)
        //同分开式气泡：正文里的图片路径直接出卡片
        val pics = remember(m.content) { MsgPics.scan(m.content) }
        if (pics.isNotEmpty()) {
            MsgPicCards(pics) { ImgView.open(it) }
            Spacer(Modifier.height(6.dp))
        }
        //视频 / 音频产物同样出卡片，点开就是内置播放器
        val clips = remember(m.content) { MsgMedia.scan(m.content) }
        if (clips.isNotEmpty()) {
            MsgMediaCards(clips)
            Spacer(Modifier.height(6.dp))
        }
        if (m.content.isNotBlank()) {
            //同分开式气泡：引用角标只认本轮检索结果
            MdText(m.content, color = if (m.isError) DangerRed else null, cites = rememberCites(m.id))
        }
        if (m.isError) {
            Spacer(Modifier.height(8.dp))
            ErrActions(m, onFix)
        }
        // Follow-up chips belong to the bubble that carries them, which the agent leaves only on
        // the very last step of a finished turn
        SuggestRow(m.suggests, m.id)
        //整体式卡内同样不铺「→ 执行命令」胶囊与参数原文，工具入口只留 ToolLine 那一行
    }
} //卡内 AI 回复

/**
 * Follow-up question chips under a finished answer.
 *
 * The block that carried them was already stripped from the body by the agent, so this is plain
 * content: one tap either sends the question (the whole point of a one tap chip) or drops it into
 * the composer for the user to edit first, per [Cfg.suggestSend].
 *
 * A row lives exactly as long as its turn does. The moment any send starts, the row shrinks and
 * fades away instead of lingering under an answer that is no longer the last one, and a tap runs
 * the same exit so the question leaves with the chips that offered it.
 *
 * @param msgId the persisted id of the reply that carries these chips, used as the row identity
 */
@Composable
internal fun SuggestRow(items: List<String>, msgId: Long = 0L) {
    if (items.isEmpty()) return
    // A reply that is still streaming has no stored id yet and falls back to a key of its own.
    val fallback = remember(items) { SuggestLive.freshKey() }
    // Keyed by the reply id so the birth turn survives the message list being reloaded from disk,
    // which hands back fresh ChatMsg objects after every append.
    val key = if (msgId != 0L) msgId else fallback
    // Recorded once per row, so scrolling away and back cannot re-draw one that already expired.
    remember(key) { SuggestLive.note(key) }
    AnimatedVisibility(
        visible = SuggestLive.alive(key),
        enter = fadeIn(tween(180)) + expandVertically(tween(180)),
        exit = fadeOut(tween(160)) + shrinkVertically(tween(160))
    ) {
        FlowRow(
            Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items.forEach { q ->
                TactileChip(
                    active = false,
                    accent = AccentBlue,
                    onClick = {
                        // Hiding the row here makes the removal part of the same gesture: the
                        // chips cannot stay on screen while the turn they belong to is gone.
                        SuggestLive.use(key)
                        // Editing first is the only reason to prefer the composer over sending
                        if (Cfg.suggestSend) Agent.send(q) else AskInbox.fill = q
                    }
                ) {
                    Text(
                        q,
                        fontSize = 12.sp,
                        color = AccentBlue,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
} //追问建议

/**
 * 用户消息气泡：靠右、蓝调玻璃底、可选头像。
 * 分式（MessageItem）和整体式（RoundCard）都走这里，保证整体式不改变你发出去那条的样子。
 */
@Composable
internal fun UserMsg(
    m: ChatMsg,
    onLongPress: (ChatMsg) -> Unit,
    /** true = 铺在整体式卡片内部：气泡叠在卡自身的玻璃上，veil 不够就会被吸到看不见 */
    onCard: Boolean = false
) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth(),
        //自己的话照旧靠右（气泡习惯不变）；无卡片模式只是去掉背景，对齐方式不跟着改
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top
    ) {
        Box(
            Modifier
                .weight(1f, fill = false)
                //无卡片模式不画用户消息背景，其余模式维持原样。
                .then(
                    if (Cfg.chatCardStyle == 2) Modifier
                    // Inside a whole-round card the quote uses the lifted quote tone instead of the
                    // soft accent: the card face is white, so a near white accent fill vanished and
                    // your own message read as plain card text
                    else if (onCard) Modifier.background(CardQuote, bubbleShape())
                    else Modifier.baiCardBg(bubbleShape(), tint = AccentBlueSoft)
                )
                //长按即复制：先进剪贴板，再弹操作菜单
                .longPress { if (m.content.isNotBlank()) copyText(ctx, m.content); onLongPress(m) }
                //左右内边距额外加上「全局缩进」
                .padding(
                    horizontal = (if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH()) + Cfg.globalIndent.dp,
                    vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV()
                )
        ) {
            Column {
                if (m.images.isNotEmpty()) {
                    //发出去的图按原图尺寸展示（不裁成小方块），多了横向滑；长图点开看全图
                    ImgFull(images = m.images, maxWidth = 240.dp, maxHeight = 340.dp, onOpen = { ImgView.open(it) })
                    Spacer(Modifier.height(6.dp))
                }
                if (m.files.isNotEmpty()) {
                    //附件文件同样挂在气泡里，看得见自己带了什么；点一下交给外部应用（MT 管理器等）打开
                    FileChips(files = m.files, onOpen = { p ->
                        //打不开（文件被删 / 没有可用应用）就给一句提示，别让点击像没反应
                        Opener.open(ctx, p)?.let { why ->
                            android.widget.Toast.makeText(ctx, why, android.widget.Toast.LENGTH_SHORT).show()
                        }
                    })
                    Spacer(Modifier.height(6.dp))
                }
                // Main model has no image input: the attachments were described by the multimodal
                // model first, so mark the bubble and preview the description on tap
                if (MediaDesc.relayed(m.id)) {
                    val desc = MediaDesc.text(m.id).orEmpty()
                    Text(
                        stringResource(R.string.cs_media_relayed),
                        fontSize = 10.sp,
                        color = TextSecondary,
                        modifier = Modifier.tap {
                            if (desc.isNotBlank()) {
                                android.widget.Toast.makeText(ctx, desc, android.widget.Toast.LENGTH_LONG).show()
                            }
                        }
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    m.content,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    fontFamily = LocalUserFont.current
                )
            }
        }
        if (Cfg.showAvatar) {
            Spacer(Modifier.width(6.dp))
            AvatarView(Cfg.avatarUser, Cfg.avatarSize.dp)
        }
    }
} //用户消息气泡

/**消息气泡圆角：开了「消息强制高圆角」就在配置圆角上 +2dp，否则用配置的常规圆角 */
internal fun bubbleShape(regular: Dp = Cfg.bubbleRadius.dp): RoundedCornerShape =
    if (Cfg.bubbleCapsule) RoundedCornerShape(regular + 2.dp) else RoundedCornerShape(regular)

/**气泡内边距：大圆角要留余量，否则文字会顶到弧线上 */
internal fun bubblePadH(regular: Dp = Cfg.bubblePadH.dp): Dp = if (Cfg.bubbleCapsule) regular + 4.dp else regular

internal fun bubblePadV(regular: Dp = Cfg.bubblePadV.dp): Dp =
    if (Cfg.bubbleCapsule) (regular - 1.dp).coerceAtLeast(0.dp) else regular

/**聊天头像位宽：头像本身边长 + 6dp 间距；无头像时留同样的宽度，保证同一轮左边缘对齐 */
internal fun avatarLane(): Dp = Cfg.avatarSize.dp + 6.dp
/**回复底部那行小字：用量与请求信息，按设置里的两个开关拼 */
@Composable
internal fun MetaLine(m: MsgMeta) {
    val parts = ArrayList<String>(7)
    if (Cfg.showUsage) {
        parts.add(tokText(m.totalTokens) + " tok")
        //速度：只有真跑出过速度才有得显，单独一项开关
        if (m.speed > 0 && Cfg.showSpeed) parts.add(String.format(Locale.US, "%.0f tok/s", m.speed))
    }
    //元信息总开关关掉时整段细分都不生效，与旧配置（show_meta=false）语义保持一致
    if (Cfg.showMeta) {
        if (m.ms > 0 && Cfg.showLatency) parts.add(stringResource(R.string.cs_elapsed) + secText(m.ms) + "s")
        if (m.firstMs > 0 && Cfg.showFirst) parts.add(stringResource(R.string.cs_first) + secText(m.firstMs) + "s")
        if (m.at > 0 && Cfg.showTime) parts.add(Dates.of("HH:mm", Locale.getDefault()).format(Date(m.at)))
        if (m.provider.isNotBlank() && Cfg.showProvider) parts.add(m.provider)
        if (m.model.isNotBlank() && Cfg.showModel) parts.add(m.model)
    } //元信息细分
    if (parts.isEmpty()) return
    Text(
        parts.joinToString(" · "),
        fontSize = 9.sp,
        lineHeight = 13.sp,
        color = TextSecondary
    )
} //回复元信息

internal fun tokText(n: Int): String =
    if (n >= 1000) String.format(Locale.US, "%.1fk", n / 1000.0) else n.toString() //token 数

internal fun secText(ms: Long): String =
    if (ms < 10_000L) String.format(Locale.US, "%.1f", ms / 1000.0) else (ms / 1000L).toString() //秒数

/** 工具执行耗时：固定两位整数 + 三位小数，等宽字体下不会随数值跳动 */
internal fun msText(ms: Long): String = String.format(Locale.US, "%.3f ms", ms / 1000.0)

/**
 * Latest reasoning id in the current session: only this block keeps a preview line,
 * every earlier block collapses to its header row.
 */
internal fun latestReasonId(msgs: List<ChatMsg>): Long? =
    msgs.lastOrNull { it.reasoning.isNotBlank() }?.id

/**
 * Reasoning block.
 * The newest block keeps the current look: header row + a 90 char preview + tap to expand.
 * Older blocks collapse to the header row only (no preview text at all), tap to expand.
 *
 * onCard = true means it is rendered inside the whole-round card, whose outer surface is
 * already glass; a second baiCardBg here would look like a card inside a card, so the card
 * variant uses an opaque SurfaceMuted fill instead.
 *
 * @param latest true when this block belongs to the newest reasoning message of the session
 */
@Composable
internal fun ThinkBlock(m: ChatMsg, onCard: Boolean = false, latest: Boolean = true) {
    var open by remember(m.id) { mutableStateOf(false) }
    Column(
        Modifier
            .fillMaxWidth()
            //思考块与下方正文之间的间隔：无卡片模式没有气泡边距兜着，给足 12dp 才分得开
            .padding(bottom = if (Cfg.chatCardStyle == 2) 12.dp else 8.dp)
            .then(
                if (Cfg.chatCardStyle == 2) Modifier
                // Reasoning is the most recessed layer of the whole-round card, so it uses the
                // well tone rather than the flat muted fill that clashed with the card face
                else if (onCard) Modifier.background(CardWell, RoundedCornerShape(10.dp))
                else Modifier.baiCardBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
            )
            .tap { open = !open }
            //无卡片模式思考块也贴边，不留 9dp 内衬
            .padding(if (Cfg.chatCardStyle == 2) 0.dp else 9.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IcSpark(TextSecondary, side = 12.dp)
            Spacer(Modifier.width(5.dp))
            Text(stringResource(R.string.cs_think_proc), fontSize = 10.sp, color = TextSecondary, fontWeight = FontWeight.Medium)
            Spacer(Modifier.weight(1f))
            Text(
                if (open) stringResource(R.string.cs_collapse) else stringResource(R.string.cs_reason_chars, m.reasoning.length),
                fontSize = 10.sp,
                color = TextSecondary
            )
        }
        // Older blocks show no body until expanded: one header row is all they take
        if (open || latest) {
            Spacer(Modifier.height(4.dp))
            Text(
                if (open) m.reasoning else m.reasoning.replace("\n", " ").take(90) + "…",
                fontSize = 11.sp,
                color = TextSecondary,
                // New style: an expanded block grows to its full height so the whole
                // reasoning is readable in one pass. Legacy style keeps the capped
                // scrolling window that long blocks were clipped into before.
                modifier = if (open && !Cfg.thinkFull) {
                    Modifier.heightIn(max = 240.dp).verticalScroll(glassScrollState())
                } else {
                    Modifier
                }
            )
        }
    }
} //Reasoning block: newest keeps a preview, older collapse to the header row

@Composable
internal fun ToolMsg(m: ChatMsg, onOpen: () -> Unit) {
    //写文件类工具的结果尾部带 diff 段，拆出来单独渲染成红绿行
    val split = remember(m.id, m.content) { splitDiff(m.content) }
    val body = split.first
    val diff = split.second
    var diffOpen by remember(m.id) { mutableStateOf(false) }
    val first = summaryLine(body)
    //工具卡片跟 AI 气泡同宽：左边让出头像占的 34dp（头像全关时不留；无卡片模式同理，贴边）
    Column(
        Modifier
            .fillMaxWidth()
            .padding(start = if (Cfg.showAvatar) 34.dp else 0.dp)
            .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape(12.dp)))
            .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.border(
                1.dp,
                if (m.isError) DangerRed.copy(alpha = 0.35f) else BorderGray,
                bubbleShape(12.dp)
            ))
            .tap { onOpen() }
            .padding(horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(10.dp), vertical = if (Cfg.chatCardStyle == 2) 4.dp else bubblePadV(10.dp))
            ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .size(22.dp)
                    .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(RoundedCornerShape(7.dp), tint = if (m.isError) DangerRedSoft else AccentBlueSoft)),
                contentAlignment = Alignment.Center
            ) {
                ToolIcon(
                    m.toolName,
                    if (m.isError) DangerRed else AccentBlue,
                    side = 13.dp
                )
            }
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Tools.label(m.toolName ?: ""),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary
                )
                Text(
                    if (first.isBlank()) stringResource(R.string.cs_no_output) else first,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            //失败才挂徽标：成功的卡片不需再确认一次，省出的宽度留给摘要
            if (m.isError) {
                Text(stringResource(R.string.cs_fail), fontSize = 10.sp, color = DangerRed)
                Spacer(Modifier.width(6.dp))
            }
            if (m.toolMs > 0) {
                Text(
                    msText(m.toolMs),
                    fontSize = 9.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(stringResource(R.string.cs_detail), fontSize = 11.sp, color = AccentBlue)
        }
        //有 diff 就多一行「部分修改 +N −M」，点开就地看改动
        if (diff.isNotEmpty()) {
            val plus = diff.count { it.startsWith("+") }
            val minus = diff.count { it.startsWith("-") }
            Row(
                Modifier
                    .fillMaxWidth()
                    .tap { diffOpen = !diffOpen }
                    .padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(R.string.cs_part_diff),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.width(6.dp))
                Text("+$plus", fontSize = 10.sp, color = OkGreen)
                Spacer(Modifier.width(4.dp))
                Text("−$minus", fontSize = 10.sp, color = DangerRed)
                Spacer(Modifier.weight(1f))
                Text(
                    if (diffOpen) stringResource(R.string.cs_collapse) else stringResource(R.string.cs_expand),
                    fontSize = 10.sp,
                    color = AccentBlue
                )
            }
            if (diffOpen) {
                Spacer(Modifier.height(6.dp))
                DiffView(diff)
            }
        }
    }
} //工具结果：点开看详情弹窗，有改动就展开红绿行

/** 摘要首行：跳过「[通道] exit=0」这种纯路由行，并把行内的 exit=N 抹掉 */
internal fun summaryLine(body: String): String {
    for (raw in body.lineSequence()) {
        val t = raw.trim()
        if (t.isEmpty()) continue
        if (ROUTE_EXIT.matches(t)) continue
        return t.replace(EXIT_PART, "").take(80)
    }
    return ""
} //摘要首行