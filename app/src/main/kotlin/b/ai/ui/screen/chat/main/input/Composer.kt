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

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.zIndex
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.agent.run.RunningTool
import b.ai.agent.run.aux.queueDragSlot
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.db.Repo
import b.ai.core.data.profile.Profiles
import b.ai.core.media.wall.TintPick
import b.ai.core.model.chat.ChatMsg
import b.ai.core.pet.balance.BalWatch
import b.ai.core.pet.balance.PetBalance
import b.ai.net.api.llm.text
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.CardBackdropHolder
import b.ai.ui.glass.fx.LocalCardBackdrop
import b.ai.ui.glass.panel.TactileChip
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.CtxSegCache
import b.ai.ui.theme.CtxSegOutput
import b.ai.ui.theme.CtxSegWrite
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OkGreenSoft
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.set.CapsuleSwitch
import b.ai.ui.widget.view.fx.RefineFrame
import b.ai.ui.widget.view.fx.RefineGenerating
import b.ai.ui.widget.view.fx.refineAspectOf
import b.ai.ui.widget.view.fx.refineSizeOf
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcPencil
import b.ai.ui.widget.base.IcSend
import b.ai.ui.widget.base.IcStopSquare
import b.ai.ui.widget.base.ToolIcon
import b.ai.ui.widget.base.tap

import java.util.Locale
import kotlin.math.roundToInt
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import org.json.JSONObject
import top.yukonga.miuix.kmp.blur.Backdrop
import b.ai.ui.screen.chat.main.CtxSliceTip
import b.ai.ui.screen.chat.main.ctxBarHit
import b.ai.ui.screen.chat.main.ctxCacheRate
import b.ai.ui.screen.chat.main.ctxRingTap
import b.ai.ui.screen.chat.main.ctxSliceTipText
import b.ai.ui.screen.chat.main.ctxSliceTokens
import b.ai.ui.screen.chat.main.ctxSliceTone

@Composable
internal fun BarChip(
    active: Boolean,
    flatActive: Color,
    accent: Color = AccentBlue,
    modifier: Modifier = Modifier,
    onTap: () -> Unit,
    content: @Composable RowScope.() -> Unit,
) {

    val glassOn = Cfg.glassCard && (LocalCardBackdrop.current ?: CardBackdropHolder.current) != null

    val edge =
        Modifier.border(1.dp, if (active) accent else Color.Transparent, RoundedCornerShape(9.dp))
    if (glassOn) {
        Row(
            Modifier.then(modifier)
                .liquidBg(
                    RoundedCornerShape(9.dp),
                    tint = if (active) flatActive else SurfaceMuted,
                    highlightAlpha = 0.85f,
                    gate = 0.dp,
                )
                .then(edge)
                .tap { onTap() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    } else if (Cfg.tactileBtn) {
        TactileChip(
            active = active,
            accent = accent,
            modifier = modifier,
            onClick = onTap,
            content = content,
        )
    } else {
        Row(
            Modifier.then(modifier)
                .liquidBg(RoundedCornerShape(9.dp), tint = if (active) flatActive else SurfaceMuted)
                .then(edge)
                .tap { onTap() }
                .padding(horizontal = 9.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}

@Composable
internal fun SendButton(hasContent: Boolean, onSend: () -> Unit, minimal: Boolean = false) {

    if (Agent.busy && !hasContent) {
        Box(Modifier.size(36.dp).tap { Agent.stop() }, contentAlignment = Alignment.Center) {
            Box(
                Modifier.size(32.dp)
                    .shadow(3.dp, CircleShape, clip = false)
                    .background(TextPrimary, CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                IcStopSquare(BgGray, side = 13.dp)
            }
        }
        return
    }

    val queued = Agent.busy && hasContent

    val top =
        if (hasContent) lerp(AccentBlue, OnAccent, 0.20f) else lerp(SurfaceMuted, OnAccent, 0.45f)
    val bottom =
        if (hasContent) lerp(AccentBlue, ScrimBlack, 0.22f)
        else lerp(SurfaceMuted, ScrimBlack, 0.05f)
    val iconColor = if (hasContent) OnAccent else TextSecondary
    Box(Modifier.graphicsLayer { alpha = if (queued) 0.5f else 1f }) {
        Box(
            Modifier.size(36.dp).tap(enabled = hasContent) { onSend() },
            contentAlignment = Alignment.Center,
        ) {
            Box(
                Modifier.size(32.dp)
                    .shadow(if (hasContent) 5.dp else 2.dp, CircleShape, clip = false)
                    .background(Brush.verticalGradient(listOf(top, bottom)), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    Icons.Filled.ArrowForward,
                    contentDescription = null,
                    tint = iconColor,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

internal val QueueHitDp = 28

// Vertical gap above each queue row, the drag slot math counts it as part of the slot
internal val QueueGapDp = 3

// The bar scrolls instead of pushing the composer off screen once the queue gets long
internal val QueueBodyMaxDp = 168

@Composable
internal fun QueueBar(
    items: List<Agent.QueuedMsg>,
    glassBackdrop: Backdrop?,
    onEdit: (Long) -> Unit,
    onSendNow: (Long) -> Unit,
    onDrop: (Long) -> Unit,
    onMove: (Int, Int) -> Unit,
) {
    val rowPx = with(LocalDensity.current) { (QueueHitDp + QueueGapDp).dp.toPx() }
    var dragId by remember { mutableLongStateOf(0L) }
    var dragDy by remember { mutableFloatStateOf(0f) }

    // One slot move per new drag distance, the finger keeps the row and the list reorders behind it
    LaunchedEffect(dragId, dragDy, items.size) {
        if (dragId == 0L) return@LaunchedEffect
        val from = items.indexOfFirst { it.id == dragId }
        if (from < 0) return@LaunchedEffect
        val slot = queueDragSlot(from, dragDy, rowPx, items.size)
        if (slot != from) {
            dragDy -= (slot - from) * rowPx
            onMove(from, slot)
        }
    }

    Column(
        Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .then(inputSurface(glassBackdrop))
            .padding(horizontal = 10.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.cs_queue_title),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.cs_queue_tip),
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
        }

        Column(Modifier.fillMaxWidth().heightIn(max = QueueBodyMaxDp.dp).verticalScroll(rememberScrollState())) {
            items.forEachIndexed { i, q ->
                key(q.id) {
                    QueueRow(
                        q = q,
                        index = i,
                        rowPx = rowPx,
                        dragging = dragId == q.id,
                        dragDy = if (dragId == q.id) dragDy else 0f,
                        onEdit = { onEdit(q.id) },
                        onSendNow = { onSendNow(q.id) },
                        onDrop = { onDrop(q.id) },
                        onDragStart = {
                            dragId = q.id
                            dragDy = 0f
                        },
                        onDrag = { dragDy += it },
                        onDragEnd = {
                            dragId = 0L
                            dragDy = 0f
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun QueueRow(
    q: Agent.QueuedMsg,
    index: Int,
    rowPx: Float,
    dragging: Boolean,
    dragDy: Float,
    onEdit: () -> Unit,
    onSendNow: () -> Unit,
    onDrop: () -> Unit,
    onDragStart: () -> Unit,
    onDrag: (Float) -> Unit,
    onDragEnd: () -> Unit,
) {
    // Rows skipped over by the dragged row slide into their new slot instead of snapping there
    val shift = remember(q.id) { Animatable(0f) }
    var lastIndex by remember(q.id) { mutableIntStateOf(index) }
    LaunchedEffect(index) {
        if (lastIndex == index) return@LaunchedEffect
        shift.snapTo((lastIndex - index) * rowPx)
        lastIndex = index
        shift.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 620f))
    }
    Row(
        Modifier.fillMaxWidth()
            .padding(top = QueueGapDp.dp)
            .zIndex(if (dragging) 1f else 0f)
            .graphicsLayer {
                translationY = if (dragging) dragDy else shift.value
                val s = if (dragging) 1.02f else 1f
                scaleX = s
                scaleY = s
                alpha = if (dragging) 0.92f else 1f
            }
            .pointerInput(q.id, index) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { onDragStart() },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragEnd() },
                    onDrag = { change, amount ->
                        change.consume()
                        onDrag(amount.y)
                    },
                )
            },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(QueueHitDp.dp).tap { onEdit() },
            contentAlignment = Alignment.Center,
        ) {
            IcPencil(AccentBlue, side = 12.dp, stroke = 1.4.dp)
        }
        Spacer(Modifier.width(2.dp))
        Text(
            "${index + 1}",
            fontSize = 10.sp,
            color = TextSecondary,
            modifier = Modifier.width(11.dp),
        )
        Text(
            q.text.lineSequence().firstOrNull { it.isNotBlank() }.orEmpty(),
            fontSize = 11.sp,
            color = TextSecondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        Spacer(Modifier.width(2.dp))

        Box(
            Modifier.size(QueueHitDp.dp).tap { onSendNow() },
            contentAlignment = Alignment.Center,
        ) {
            IcSend(AccentBlue, side = 12.dp)
        }
        Spacer(Modifier.width(2.dp))
        Box(
            Modifier.size(QueueHitDp.dp).tap { onDrop() },
            contentAlignment = Alignment.Center,
        ) {
            IcClose(TextSecondary, side = 11.dp, stroke = 1.6.dp)
        }
    }
}

@Composable
internal fun RunningCard(rt: RunningTool, onOpen: () -> Unit) {
    val live =
        runningLabel(
            args = rt.args,
            doing = stringResource(R.string.cs_tool_doing),
            progress = stringResource(R.string.cs_tool_args_live, fmtNum(rt.argsLen.toLong())),
        )

    val intent = remember(rt.seq, Agent.streamText) { streamingIntent(Agent.streamText) }
    val pictureJob = rt.name == Tools.GEN_IMAGE
    Column(
        Modifier.fillMaxWidth().padding(start = if (Cfg.showAvatar) 34.dp else 0.dp),
    ) {
        if (intent.isNotBlank()) {
            Text(
                intent,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 8.dp, top = 2.dp, bottom = 3.dp, end = 8.dp),
            )
        }
        // A picture job reserves the box of its finished size and develops under the mist, so the
        // call reads as a frame that is filling in instead of a bare progress row
        if (pictureJob) {
            val aspect =
                remember(rt.seq, rt.args) {
                    refineAspectOf(
                        refineSizeOf(rt.args).ifBlank { Cfg.mmCfg("image", "aspect") },
                        1f,
                    )
                }
            RefineFrame(
                status = RefineGenerating,
                aspect = aspect,
                modifier = Modifier.padding(top = 3.dp, bottom = 5.dp, end = 4.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(bubbleShape(12.dp))
                .border(1.dp, BorderGray, bubbleShape(12.dp))
                .tap { onOpen() }
                .padding(horizontal = bubblePadH(10.dp), vertical = bubblePadV(10.dp)),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(22.dp).liquidBg(RoundedCornerShape(7.dp), tint = AccentBlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                ToolIcon(rt.name, AccentBlue, side = 13.dp)
            }
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    (if (rt.fromSub) stringResource(R.string.cs_tool_sub) else "") +
                        Tools.label(rt.name),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    live,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.width(8.dp))
            CircularProgressIndicator(
                modifier = Modifier.size(14.dp),
                strokeWidth = 1.8.dp,
                color = AccentBlue,
            )
        }
        // Long running tools publish a percentage, the bar and the speed sit under the card
        if (rt.percent >= 0) {
            ToolProgressBar(rt.percent, rt.speed)
        }
    }
}

// Live progress strip under a running tool card, only shown while the tool reports progress
@Composable
internal fun ToolProgressBar(percent: Int, speed: Long) {
    val pct = percent.coerceIn(0, 100)
    val flow = remember { Animatable(0f) }
    LaunchedEffect(pct) { flow.animateTo(pct / 100f, tween(180)) }
    Column(Modifier.fillMaxWidth().padding(top = 4.dp, start = 2.dp, end = 2.dp)) {
        Box(
            Modifier.fillMaxWidth()
                .height(3.dp)
                .liquidBg(RoundedCornerShape(2.dp), tint = SurfaceMuted),
        ) {
            Box(
                Modifier.fillMaxWidth(flow.value.coerceIn(0f, 1f))
                    .height(3.dp)
                    .liquidBg(RoundedCornerShape(2.dp), tint = AccentBlue),
            )
        }
        Row(Modifier.fillMaxWidth().padding(top = 2.dp)) {
            Text(
                pct.toString() + "%",
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            if (speed > 0L) {
                Text(
                    b.ai.net.dl.Downloader.speedText(speed),
                    fontSize = 9.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
internal fun RunningToolDialog(rt: RunningTool, onClose: () -> Unit) {
    val live =
        runningLabel(
            args = rt.args,
            doing = stringResource(R.string.cs_tool_doing),
            progress = stringResource(R.string.cs_tool_args_live, fmtNum(rt.argsLen.toLong())),
        )

    BackHandler { onClose() }
    ScrimCard(onDismiss = onClose) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(26.dp).liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft),
                contentAlignment = Alignment.Center,
            ) {
                ToolIcon(rt.name, AccentBlue, side = 15.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                (if (rt.fromSub) stringResource(R.string.cs_tool_sub) else "") +
                    Tools.label(rt.name),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                Modifier.size(26.dp).liquidBg(RoundedCornerShape(9.dp), tint = SurfaceMuted).tap {
                    onClose()
                },
                contentAlignment = Alignment.Center,
            ) {
                IcClose(TextSecondary, side = 11.dp, stroke = 1.6.dp)
            }
        }
        Spacer(Modifier.height(6.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            CircularProgressIndicator(
                modifier = Modifier.size(11.dp),
                strokeWidth = 1.6.dp,
                color = AccentBlue,
            )
            Spacer(Modifier.width(6.dp))
            Text(
                live,
                fontSize = 11.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }

        Column(Modifier.weight(1f, fill = true).verticalScroll(glassScrollState())) {
            Spacer(Modifier.height(10.dp))
            Text(stringResource(R.string.cs_params), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            Box(
                Modifier.fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                    .padding(10.dp)
                    .verticalScroll(glassScrollState()),
            ) {
                Text(
                    if (rt.args.isBlank()) stringResource(R.string.cs_tool_args_pending)
                    else rt.args,
                    fontSize = 10.sp,
                    color = TextPrimary,
                    fontFamily = FontFamily.Monospace,
                )
            }

            val stream = Agent.streamText
            if (stream.isNotBlank()) {
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(R.string.cs_tool_stream),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 240.dp)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .padding(10.dp)
                        .verticalScroll(glassScrollState()),
                ) {
                    Text(
                        stream.takeLast(4000),
                        fontSize = 10.sp,
                        color = TextPrimary,
                    )
                }
            }
        }
    }
}

internal fun argSummary(raw: String): String {
    val o = runCatching { JSONObject(raw) }.getOrNull() ?: return raw.replace("\n", " ").take(80)
    for (k in
        arrayOf(
            "path",
            "command",
            "query",
            "name",
            "task",
            "url",
            "pattern",
            "from",
            "text",
            "action",
        )) {
        val v = o.optString(k)
        if (v.isNotBlank()) return v.replace("\n", " ").take(80)
    }
    return raw.replace("\n", " ").take(80)
}

internal fun runningLabel(args: String, doing: String, progress: String): String {
    val summary = argSummary(args)
    return if (summary.isNotBlank()) summary + " · " + doing else progress
}

internal fun fmtNum(v: Long): String =
    when {
        v >= 1_000_000L -> String.format(Locale.US, "%.1fM", v / 1_000_000f)
        v >= 10_000L -> String.format(Locale.US, "%.1fk", v / 1000f)
        else -> v.toString()
    }

internal fun fmtNum(v: Int): String = fmtNum(v.toLong())

internal fun ctxStat(list: List<ChatMsg>): IntArray {
    val sm = list.lastOrNull { it.role == "summary" }
    val bound =
        sm?.let {
            Regex("""\[\[upto:(\d+)]]""").find(it.content)?.groupValues?.get(1)?.toLongOrNull()
        } ?: 0L
    val fresh = list.filter { it.role != "summary" && it.id > bound }
    val tokens = fresh.sumOf { m ->
        Cfg.estTokens(m.content) + m.toolCalls.sumOf { Cfg.estTokens(it.arguments) }
    }
    return intArrayOf(tokens, fresh.size, fresh.sumOf { it.meta?.totalTokens ?: 0 })
}

internal fun ringStrokeOf(ringDp: Dp): Dp = ringDp * 0.13f

internal fun ctxPctOf(tokens: Int, budget: Int): Int {
    if (budget <= 0) return 0

    return (tokens.toLong() * 100L / budget).coerceIn(0L, 999L).toInt()
}

internal fun ctxOverBudget(tokens: Int, budget: Int): Boolean =
    budget > 0 && tokens.toLong() > budget.toLong()

// Fill ratio of the budget visual, clamped so an overspent context still fills the whole bar
internal fun ctxFracOf(tokens: Int, budget: Int): Float =
    if (budget <= 0) 0f else (tokens.toFloat() / budget).coerceIn(0f, 1f)
internal fun ringArcOf(over: Boolean): Color = if (over) DangerRed else OkGreenSoft

internal fun ringPctFontOf(ringDp: Dp): TextUnit = (ringDp.value * 0.38f).coerceAtLeast(6.5f).sp

internal fun lumOf(c: Color): Float = 0.2126f * c.red + 0.7152f * c.green + 0.0722f * c.blue

internal fun ringToneOn(bg: Color): Color =
    if (lumOf(bg) < 0.2f) lerp(bg, Color.White, 0.22f) else lerp(bg, Color.Black, 0.18f)

@Composable
internal fun ctxRingBg(): Color {
    val img = Cfg.bgImg
    val tone = remember(img) { TintPick.toneFrom(img) }
    return if (tone != 0) Color(tone) else BgGray
}

@Composable
internal fun CtxRing(
    tokens: Int,
    budget: Int,
    onPos: (Int, Int) -> Unit,
    ringDp: Dp = 20.dp,
    hitDp: Dp = 34.dp,
    onTap: () -> Unit,
) {
    val pct = ctxFracOf(tokens, budget)
    val tone = ringToneOn(ctxRingBg())
    val over = ctxOverBudget(tokens, budget)
    val swDp = ringStrokeOf(ringDp)

    Box(
        Modifier.size(hitDp)
            .onGloballyPositioned {
                val r = it.boundsInRoot()
                onPos(r.right.toInt(), r.top.toInt())
            }
            .tap { onTap() },
        contentAlignment = Alignment.Center,
    ) {
        Canvas(Modifier.size(ringDp)) {
            val sw = swDp.toPx()
            val style = Stroke(width = sw, cap = StrokeCap.Round)
            val tl = Offset(sw / 2, sw / 2)
            val sz = Size(size.width - sw, size.height - sw)

            drawArc(tone.copy(alpha = 0.3f), -90f, 360f, false, tl, sz, style = style)
            if (pct > 0f) drawArc(ringArcOf(over), -90f, 360f * pct, false, tl, sz, style = style)
        }

        Text(
            ctxPctOf(tokens, budget).toString(),
            fontSize = ringPctFontOf(ringDp),
            fontWeight = FontWeight.Bold,
            color = if (over) DangerRed else TextSecondary,
            maxLines = 1,
            softWrap = false,
        )
    }
}

/**
 * Share of the drawn arc per token kind, in draw order: cached input, fresh input, cache write, output.
 */
internal data class CtxMix(
    val cache: Float,
    val input: Float,
    val write: Float,
    val output: Float,
)

// Split the filled arc by session usage so every kind keeps a slice that sums back to frac
internal fun ctxMixOf(
    prompt: Int,
    cached: Int,
    completion: Int,
    cacheWrite: Int,
    frac: Float,
): CtxMix {
    val f = frac.coerceIn(0f, 1f)
    val p = prompt.coerceAtLeast(0)
    val c = cached.coerceIn(0, p)
    // Cache writes are paid out of the prompt budget left after the cached read part
    val w = cacheWrite.coerceIn(0, p - c)
    val o = completion.coerceAtLeast(0)
    val total = p + o
    // No usage recorded yet: paint the whole arc as fresh input instead of leaving it empty
    if (total <= 0 || f <= 0f) return CtxMix(0f, f, 0f, 0f)
    return CtxMix(
        cache = f * c / total,
        input = f * (p - c - w) / total,
        write = f * w / total,
        output = f * o / total,
    )
}
// Tone of the fresh input slice turns red once the budget is blown
internal fun ctxInputTone(over: Boolean): Color = if (over) DangerRed else AccentBlue
// Expanded ring and gauge both print the percent sign so the label reads as a ratio
internal fun ctxPctLabel(tokens: Int, budget: Int): String =
    ctxPctOf(tokens, budget).toString() + "%"
// Compact legend under the visual: one row of four tone squares with their captions
@Composable
private fun CtxLegend(over: Boolean) {
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CtxLegendRow(CtxSegCache, stringResource(R.string.ctx_leg_cache))
        CtxLegendRow(ctxInputTone(over), stringResource(R.string.ctx_leg_input))
        CtxLegendRow(CtxSegWrite, stringResource(R.string.ctx_leg_write))
        CtxLegendRow(CtxSegOutput, stringResource(R.string.ctx_leg_out))
    }
}
// One legend entry: a tiny square of the slice tone followed by its caption
@Composable
private fun RowScope.CtxLegendRow(tone: Color, label: String) {
    Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(6.dp)
                .clip(RoundedCornerShape(1.5.dp))
                .background(tone),
        )
        Spacer(Modifier.width(3.dp))
        Text(
            label,
            fontSize = 8.sp,
            color = TextSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
// Card motion runs at 0.85x of the Compose default speed, calm without feeling sluggish
internal const val CTX_ANIM_SPEED = 0.85f
// Scale a Compose default duration into the calmer card motion
internal fun ctxAnimMs(baseMs: Int): Int = (baseMs / CTX_ANIM_SPEED).roundToInt()
// Entry spring eases at the same speed: stiffness scales with the square of the speed
internal val CTX_IN_STIFFNESS = Spring.StiffnessMediumLow * CTX_ANIM_SPEED * CTX_ANIM_SPEED
// Vertical placement of the card: above the anchor when there is room, else right below it,
// and never above minTop so the header chips stay clear of it
internal fun ctxCardY(anchorY: Int, cardH: Int, gapPx: Int, minTop: Int): Int {
    val upY = anchorY - cardH - gapPx
    if (upY >= minTop) return upY
    return (anchorY + gapPx).coerceAtLeast(minTop)
}
// Dimmed tone of the cooldown countdown, a little greyer than the number it trails
internal fun balCountdownTone(base: Color): Color = base.copy(alpha = base.alpha * 0.55f)
// Balance capsule label: the queried number stays primary while the cooldown countdown is dimmed
internal fun balCapsuleLabel(
    value: String,
    leftSec: Int,
    busy: Boolean,
    loading: String,
    tapText: String,
    cd: String,
    tone: Color,
): AnnotatedString =
    buildAnnotatedString {
        when {
            busy -> append(loading)
            leftSec > 0 && value.isNotBlank() -> {
                append(value)
                append(" · ")
                withStyle(SpanStyle(color = tone)) { append(cd) }
            }
            else -> append(value.ifBlank { tapText })
        }
    }
@Composable
internal fun CtxCard(
    tokens: Int,
    budget: Int,
    freshCount: Int,
    freshTok: Int,
    anchorX: Int,
    anchorY: Int,
    minTopPx: Int = 0,
    glassBackdrop: Backdrop? = null,
) {
    val sid = Agent.sessionId.orEmpty()
    // usage[0] = prompt, usage[1] = completion, usage[2] = cached prompt, usage[3] = cache write
    var usage by remember(sid) { mutableStateOf(LongArray(4)) }
    LaunchedEffect(sid) {
        usage = withContext(Dispatchers.IO) { Repo.usageSession(sid) }
    }
    val spent = usage[0] + usage[1]
    val prompt = usage[0].toInt()
    val completion = usage[1].toInt()
    val cached = usage[2].toInt()
    val cacheWrite = usage[3].toInt()
    val over = budget > 0 && tokens.toLong() * 100 / budget >= 70
    val d = LocalDensity.current
    val wDp = 260.dp
    var cardH by remember { mutableIntStateOf(0) }
    val gapPx = with(d) { 6.dp.toPx() }
    // The card never climbs into the header row, so the persona and model chips stay readable
    val minTop = maxOf(with(d) { 8.dp.toPx() }, minTopPx.toFloat())
    val x = (anchorX - with(d) { wDp.toPx() }).coerceAtLeast(with(d) { 8.dp.toPx() })
    val y = ctxCardY(anchorY, cardH, gapPx.roundToInt(), minTop.roundToInt()).toFloat()
    var born by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { born = true }
    val enter by
        animateFloatAsState(
            targetValue = if (born) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.7f, stiffness = CTX_IN_STIFFNESS),
            label = "ctxCardIn",
        )
    var nowMs by remember { mutableStateOf(System.currentTimeMillis()) }
    var busy by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(500L)
            nowMs = System.currentTimeMillis()
        }
    }
    val leftMs = (BAL_COOL_MS - (nowMs - BalWatch.lastMs)).coerceIn(0L, BAL_COOL_MS)
    val leftSec = ((leftMs + 999L) / 1000L).toInt()
    Column(
        Modifier.offset {
                IntOffset(
                    x.roundToInt(),
                    (y + (1f - enter) * with(d) { 14.dp.toPx() }).roundToInt(),
                )
            }
            .graphicsLayer {
                alpha = enter
                val s = 0.9f + 0.1f * enter
                scaleX = s
                scaleY = s
                transformOrigin = TransformOrigin(1f, 1f)
            }
            .width(wDp)
            .onSizeChanged { cardH = it.height }
            // Swallow taps inside the card so only the outside area closes it
            .tap {}
            // The input box glass, with a flatter corner so the card reads as a wide rectangle
            .panelGlass(glassBackdrop, 16.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.ctx_tip_title),
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            // Balance rides the title row instead of a dedicated block under the card
            Row(
                Modifier.clip(CircleShape)
                    .background(TextSecondary.copy(alpha = 0.12f))
                    .tap {
                        if (busy || leftSec > 0) return@tap
                        val src = Profiles.balanceSource() ?: return@tap
                        if (src.apiKey.isBlank()) return@tap
                        busy = true
                        PetBalance.fetchNumAsync(src.baseUrl, src.apiKey) { b ->
                            BalWatch.put(b)
                            busy = false
                        }
                    }
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(stringResource(R.string.ctx_bal), fontSize = 9.sp, color = TextSecondary)
                Spacer(Modifier.width(4.dp))
                Text(
                    balCapsuleLabel(
                        value = BalWatch.last?.text.orEmpty(),
                        leftSec = leftSec,
                        busy = busy,
                        loading = stringResource(R.string.ctx_bal_loading),
                        tapText = stringResource(R.string.ctx_bal_tap),
                        cd = stringResource(R.string.ctx_bal_cd_v, leftSec),
                        // The countdown is dimmed so the queried balance keeps the eye first
                        tone = balCountdownTone(TextPrimary),
                    ),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (busy) TextSecondary else TextPrimary,
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // The switch sits on its own row so long locale titles never squeeze it
        CapsuleSwitch(
            labels =
                listOf(
                    stringResource(R.string.ctx_view_ring),
                    stringResource(R.string.ctx_view_gauge),
                ),
            index = Cfg.ctxStyle,
            onSelect = { Cfg.ctxStyle = it },
        )
        Spacer(Modifier.height(8.dp))
        // The used line lives inside each visual so the swap animation carries it along
        val usedText = stringResource(R.string.ctx_tip_used, fmtNum(tokens), fmtNum(budget))
        val usedLine = stringResource(R.string.ctx_line_used, fmtNum(tokens))
        // Secondary line under the used line: fresh input and output
        val subLine =
            stringResource(
                R.string.ctx_line_sub,
                fmtNum(ctxSliceTokens(1, prompt, cached, cacheWrite, completion)),
                fmtNum(ctxSliceTokens(3, prompt, cached, cacheWrite, completion)),
            )
        // Cache hit rate rides on the right of the used line so it never wraps or gets cut
        val cacheLine = stringResource(R.string.ctx_line_cache, ctxCacheRate(prompt, cached))
        val budgetLine = stringResource(R.string.ctx_line_budget, fmtNum(budget))
        val totalLine = stringResource(R.string.ctx_tip_total, fmtNum(spent))
        val freshLine = stringResource(R.string.ctx_tip_fresh, fmtNum(freshTok), freshCount)
        AnimatedContent(
            targetState = Cfg.ctxStyle,
            transitionSpec = {
                // Directional slide so the swap reads as a page turn instead of a plain crossfade
                val forward = targetState == Cfg.CTX_STYLE_GAUGE
                (slideInHorizontally(tween(ctxAnimMs(260))) { w -> if (forward) w / 3 else -w / 3 } +
                    fadeIn(tween(ctxAnimMs(200)))) togetherWith
                    (slideOutHorizontally(tween(ctxAnimMs(200))) { w -> if (forward) -w / 3 else w / 3 } +
                        fadeOut(tween(ctxAnimMs(150)))) using SizeTransform(clip = false)
            },
            label = "ctxViewSwap",
        ) { style ->
            if (style == Cfg.CTX_STYLE_GAUGE)
                CtxGauge(tokens, budget, prompt, cached, cacheWrite, completion, usedText)
            else
                CtxBigRing(
                    tokens,
                    budget,
                    prompt,
                    cached,
                    cacheWrite,
                    completion,
                    usedLine,
                    cacheLine,
                    subLine,
                    budgetLine,
                    totalLine,
                    freshLine,
                )
        }
        Spacer(Modifier.height(6.dp))
        // The legend sits under the visual for both forms so it never steals the drawing area
        CtxLegend(over)
        // The ring prints both summary lines beside the ring, the gauge keeps them under the bar
        AnimatedVisibility(
            visible = Cfg.ctxStyle == Cfg.CTX_STYLE_GAUGE,
            enter = fadeIn(tween(ctxAnimMs(180))),
            exit = fadeOut(tween(ctxAnimMs(120))),
        ) {
            Column {
                Spacer(Modifier.height(8.dp))
                Text(totalLine, fontSize = 10.sp, color = TextPrimary)
                Spacer(Modifier.height(2.dp))
                Text(freshLine, fontSize = 10.sp, color = TextSecondary)
            }
        }
    }
}
// One summary line of the ring view: 10sp, semibold for the two budget lines only
@Composable
private fun CtxRingLine(text: String, tone: Color, semiBold: Boolean) {
    Text(
        text,
        fontSize = 10.sp,
        fontWeight = if (semiBold) FontWeight.SemiBold else FontWeight.Normal,
        color = tone,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
    )
}
// Ring form of the budget visual: the summary lines stack on the left of the ring
@Composable
private fun CtxBigRing(
    tokens: Int,
    budget: Int,
    prompt: Int,
    cached: Int,
    cacheWrite: Int,
    completion: Int,
    usedLine: String,
    cacheLine: String,
    subLine: String,
    budgetLine: String,
    totalLine: String,
    freshLine: String,
) {
    val over = ctxOverBudget(tokens, budget)
    val frac = ctxFracOf(tokens, budget)
    val mix = ctxMixOf(prompt, cached, completion, cacheWrite, frac)
    // Slices animate so a new reply stretches the ring instead of jumping
    val cacheFrac by animateFloatAsState(mix.cache, tween(ctxAnimMs(450)), label = "ctxRingCache")
    val inputFrac by animateFloatAsState(mix.input, tween(ctxAnimMs(450)), label = "ctxRingInput")
    val writeFrac by animateFloatAsState(mix.write, tween(ctxAnimMs(450)), label = "ctxRingWrite")
    val outFrac by animateFloatAsState(mix.output, tween(ctxAnimMs(450)), label = "ctxRingOut")
    // Which slice the last tap landed on, -1 when the finger fell outside the filled arc
    var tip by remember { mutableStateOf(-1) }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        // The summary lines take the free room on the left so the ring keeps hugging the right edge
        Column(Modifier.weight(1f).padding(end = 8.dp)) {
            // The cache rate extends straight after the used figure on one line, shrinking a little instead of wrapping or clipping
            var headScale by remember(usedLine, cacheLine) { mutableStateOf(1f) }
            val headLine = buildAnnotatedString {
                withStyle(SpanStyle(color = if (over) DangerRed else OkGreen, fontWeight = FontWeight.SemiBold)) {
                    append(usedLine)
                }
                append("  ")
                withStyle(SpanStyle(color = TextSecondary)) { append(cacheLine) }
            }
            Text(
                headLine,
                fontSize = (10f * headScale).sp,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Visible,
                onTextLayout = { res ->
                    if (res.hasVisualOverflow && headScale > 0.8f)
                        headScale = (headScale - 0.1f).coerceAtLeast(0.8f)
                },
            )
            CtxRingLine(subLine, TextSecondary, semiBold = false)
            CtxRingLine(budgetLine, TextPrimary, semiBold = true)
            CtxRingLine(totalLine, TextPrimary, semiBold = false)
            CtxRingLine(freshLine, TextSecondary, semiBold = false)
        }
        Box(
            Modifier.size(96.dp).pointerInput(mix) {
                detectTapGestures { off ->
                    tip = ctxRingTap(off.x, off.y, size.width.toFloat(), mix)
                }
            },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(Modifier.size(96.dp)) {
                val sw = 9.dp.toPx()
                val track = Stroke(width = sw, cap = StrokeCap.Round)
                val slice = Stroke(width = sw, cap = StrokeCap.Butt)
                val tl = Offset(sw / 2, sw / 2)
                val sz = Size(size.width - sw, size.height - sw)
                drawArc(
                    TextSecondary.copy(alpha = 0.18f),
                    -90f,
                    360f,
                    false,
                    tl,
                    sz,
                    style = track,
                )
                var at = -90f
                if (cacheFrac > 0f) {
                    drawArc(CtxSegCache, at, 360f * cacheFrac, false, tl, sz, style = slice)
                    at += 360f * cacheFrac
                }
                if (inputFrac > 0f) {
                    drawArc(ctxInputTone(over), at, 360f * inputFrac, false, tl, sz, style = slice)
                    at += 360f * inputFrac
                }
                if (writeFrac > 0f) {
                    drawArc(CtxSegWrite, at, 360f * writeFrac, false, tl, sz, style = slice)
                    at += 360f * writeFrac
                }
                if (outFrac > 0f)
                    drawArc(CtxSegOutput, at, 360f * outFrac, false, tl, sz, style = slice)
            }
            Text(
                ctxPctLabel(tokens, budget),
                fontSize = 19.sp,
                fontWeight = FontWeight.Bold,
                color = if (over) DangerRed else TextPrimary,
                maxLines = 1,
                softWrap = false,
            )
            // Tapping the arc reports the slice it covers in a small floating pill
            if (tip >= 0)
                CtxSliceTip(
                    text =
                        ctxSliceTipText(tip, prompt, cached, cacheWrite, completion),
                    tone = ctxSliceTone(tip, over),
                    onDismiss = { tip = -1 },
                )
        }
    }
}
// Gauge form of the budget visual: legend on top, the bar pinned to the bottom of the card
@Composable
private fun CtxGauge(
    tokens: Int,
    budget: Int,
    prompt: Int,
    cached: Int,
    cacheWrite: Int,
    completion: Int,
    usedText: String,
) {
    val over = ctxOverBudget(tokens, budget)
    val frac = ctxFracOf(tokens, budget)
    val mix = ctxMixOf(prompt, cached, completion, cacheWrite, frac)
    val cacheFrac by animateFloatAsState(mix.cache, tween(ctxAnimMs(450)), label = "ctxGaugeCache")
    val inputFrac by animateFloatAsState(mix.input, tween(ctxAnimMs(450)), label = "ctxGaugeInput")
    val writeFrac by animateFloatAsState(mix.write, tween(ctxAnimMs(450)), label = "ctxGaugeWrite")
    val outFrac by animateFloatAsState(mix.output, tween(ctxAnimMs(450)), label = "ctxGaugeOut")
    // Which slice the last tap landed on, -1 when the finger fell past the filled part
    var tip by remember { mutableStateOf(-1) }
    Column(Modifier.fillMaxWidth()) {
        // The used line rides the row above the bar, the percent stays on its right edge
        Row(
            Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                usedText,
                Modifier.weight(1f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (over) DangerRed else OkGreen,
                maxLines = 2,
            )
            Text(
                ctxPctLabel(tokens, budget),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = if (over) DangerRed else TextPrimary,
            )
        }
        Spacer(Modifier.height(5.dp))
        // The bar is the last row so the gauge line always sits at the bottom of the card
        Box {
            Row(
                Modifier.fillMaxWidth()
                    .height(16.dp)
                    .clip(CircleShape)
                    .background(TextSecondary.copy(alpha = 0.18f))
                    .pointerInput(mix) {
                        detectTapGestures { off ->
                            val x = off.x / size.width.coerceAtLeast(1)
                            tip = ctxBarHit(x, mix)
                        }
                    },
            ) {
                // Each kind takes a weighted slice; empty slices are dropped so weight stays valid
                if (cacheFrac > 0.001f)
                    Box(Modifier.fillMaxHeight().weight(cacheFrac).background(CtxSegCache))
                if (inputFrac > 0.001f)
                    Box(Modifier.fillMaxHeight().weight(inputFrac).background(ctxInputTone(over)))
                if (writeFrac > 0.001f)
                    Box(Modifier.fillMaxHeight().weight(writeFrac).background(CtxSegWrite))
                if (outFrac > 0.001f)
                    Box(Modifier.fillMaxHeight().weight(outFrac).background(CtxSegOutput))
            }
            // Tapping a slice reports its own numbers right under the bar
            if (tip >= 0)
                CtxSliceTip(
                    text = ctxSliceTipText(tip, prompt, cached, cacheWrite, completion),
                    tone = ctxSliceTone(tip, over),
                    onDismiss = { tip = -1 },
                )
        }
    }
}

internal const val BAL_COOL_MS = 60_000L