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

package b.ai.ui.screen.chat.dialog

import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.list.*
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
import b.ai.ui.theme.WarnAmber
import b.ai.ui.theme.WarnAmberSoft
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
import b.ai.ui.theme.OnAccent

/**
 * Preview slot for the developer panel: non null while a synthetic tool message is being
 * shown. Kept next to the card so the demo and the real entry never drift apart.
 */
object ToolUi {
    var demo by mutableStateOf<ChatMsg?>(null)
}

/**
 * Tool detail card: parameters, output and, for a failure or a cut body, the two ways to
 * get the record out of the app (share a log file / open a pre-filled feedback).
 * @param onFeedback invoked after the report text is handed to the feedback channel; the
 *   caller closes this card and navigates.
 */
@Composable
internal fun ToolDetailDialog(
    m: ChatMsg,
    onClose: () -> Unit,
    onFeedback: () -> Unit = {},
    /** Jump to a printed message: the caller switches session and scrolls to that id */
    onJump: (ChatJump) -> Unit = {}
) {
    val ctx = LocalContext.current
    val state = remember(m.id, m.isError, m.truncated, m.content) { ToolReport.stateOf(m) }
    // Only a failure or a cut body gets the report row: a clean run has nothing to report
    val reportable = state != ToolState.OK
    var shareErr by remember(m.id) { mutableStateOf("") }
    val args = remember(m.id, m.toolCallId) { argsOf(m) }
    //详情里的输出同样拆成摘要 + 改动行，不然 [[diff]] 标记会原文漏出来
    val split = remember(m.id, m.content) { splitDiff(m.content) }
    // Line count is derived once; a 4000 line dump must not be re-split on every frame
    val outLines = remember(split) {
        val ls = split.first.split("\n")
        if (ls.isNotEmpty() && ls.last().isEmpty()) ls.dropLast(1) else ls
    }
    // History tools print message ids: turn them into jump chips, one per printed id
    val jumps = remember(m.id, m.toolName, split.first) {
        if (isChatHistoryTool(m.toolName)) chatJumpTargets(split.first) else emptyList()
    }
    var copied by remember(m.id) { mutableStateOf(false) }
    ScrimCard(onDismiss = onClose) {
        // The body takes every pixel the card can spare: with fill = false a long transcript
        // collapsed the card to a thin strip and the buttons floated mid screen, which is what
        // made this dialog look broken on open
        Column(Modifier.weight(1f, fill = true).verticalScroll(glassScrollState())) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                Tools.label(m.toolName ?: ""),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary
            )
            Spacer(Modifier.width(8.dp))
            when (state) {
                ToolState.ERROR -> Tag(stringResource(R.string.cs_fail), DangerRed, DangerRedSoft)
                ToolState.TRUNCATED -> Tag(stringResource(R.string.cs_trunc), WarnAmber, WarnAmberSoft)
                ToolState.OK -> Tag(stringResource(R.string.cs_done), OkGreen, SurfaceMuted)
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!args.isNullOrBlank()) {
            Text(stringResource(R.string.cs_params), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(max = 160.dp)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .padding(10.dp)
                    .verticalScroll(glassScrollState())
            ) {
                Text(
                    prettyJson(args),
                    fontSize = 11.sp,
                    color = TextPrimary,
                    fontFamily = FontFamily.Monospace
                )
            }
            Spacer(Modifier.height(10.dp))
        }
        // Real line count, so the header tells the user how big the output is before scrolling
        Text(
            stringResource(R.string.cs_out_stat, outLines.size, split.first.length),
            fontSize = 11.sp,
            color = TextSecondary
        )
        // Jump chips: tapping one leaves this card and lands on that message in its session
        if (jumps.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                jumps.take(24).forEach { j ->
                    Box(
                        Modifier
                            .liquidBg(RoundedCornerShape(8.dp), tint = AccentBlue)
                            .tap { onJump(j) }
                            .padding(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text(
                            stringResource(R.string.cs_jump_to, j.id),
                            fontSize = 11.sp,
                            color = OnAccent,
                            maxLines = 1
                        )
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
        Box(
            Modifier
                .fillMaxWidth()
                // Raised from 300dp: shell transcripts and compiler logs got cut far too early
                .heightIn(max = 420.dp)
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState())
        ) {
            Column {
                if (split.first.isBlank()) {
                    Text(
                        stringResource(R.string.cs_no_output),
                        fontSize = 11.sp,
                        color = if (m.isError) DangerRed else TextPrimary,
                        fontFamily = FontFamily.Monospace
                    )
                } else {
                    // Gutter + bash oriented colouring; plain tools get flat text
                    NumberedOutput(
                        text = split.first,
                        highlight = isShellTool(m.toolName) || m.isError
                    )
                }
                if (split.second.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    DiffView(split.second, scroll = false)
                }
            }
        }
        //耗时放在输出之后：先看结果，再看这条花了多久
        if (m.toolMs > 0) {
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.cs_elapsed) + msText(m.toolMs),
                fontSize = 11.sp,
                color = TextSecondary,
                fontFamily = FontFamily.Monospace
            )
        }
        } //可滚内容结束
        // A cut body is only half the story: say so before the buttons, otherwise the red
        // text looks like a plain failure and nobody thinks to export the log.
        if (reportable && shareErr.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(shareErr, fontSize = 11.sp, color = DangerRed)
        }
        Spacer(Modifier.height(12.dp))
        // Two rows: the report actions only exist for a failure or a cut body, the plain
        // copy / close pair always sits at the bottom so muscle memory survives.
        if (reportable) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ToolBtn(
                    stringResource(R.string.cs_share_log),
                    Modifier.weight(1f),
                    primary = true
                ) {
                    shareErr = ToolReport.share(ctx, m).orEmpty()
                }
                ToolBtn(
                    stringResource(R.string.cs_report),
                    Modifier.weight(1f),
                    primary = true
                ) {
                    ToolReport.toFeedback(m)
                    onFeedback()
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        //按钮行固定 46dp 不吃压缩：大字体或小屏时上面滚，按钮不会被挤成一条
        Row(
            Modifier
                .fillMaxWidth()
                .height(46.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .tap {
                        runCatching {
                            val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                            cm.setPrimaryClip(ClipData.newPlainText("bai", split.first))
                        }
                        copied = true
                    },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    if (copied) stringResource(R.string.cs_copied) else stringResource(R.string.cs_copy_output),
                    fontSize = 12.sp,
                    color = TextSecondary,
                    maxLines = 1
                )
            }
            Box(
                Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                    .tap { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Text(
                    stringResource(R.string.cs_close),
                    fontSize = 12.sp,
                    color = OnAccent,
                    maxLines = 1
                )
            }
        }
    }
} //工具详情弹窗

/**
 * One report action: accent when it carries the record out, muted stays for the exit.
 *
 * The label is wrapped in a centred box instead of being drawn straight into the
 * filled surface: a Text with fillMaxHeight aligns its own baseline at the top, which
 * is what made the report row read as vertically off centre next to the copy / close
 * pair below it.
 */
@Composable
private fun ToolBtn(text: String, modifier: Modifier = Modifier, primary: Boolean = false, onClick: () -> Unit) {
    Box(
        modifier = modifier
            .fillMaxHeight()
            .liquidBg(RoundedCornerShape(10.dp), tint = if (primary) AccentBlue else SurfaceMuted)
            .tap { onClick() }
            .padding(horizontal = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text,
            fontSize = 12.sp,
            color = if (primary) OnAccent else TextPrimary,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            maxLines = 1
        )
    }
} // Report action button