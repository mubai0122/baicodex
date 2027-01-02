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

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.key
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.agent.run.aux.ask.AskInbox
import b.ai.agent.tool.Tools
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.store.Opener
import b.ai.core.media.img.Avatar
import b.ai.core.misc.time.Dates
import b.ai.core.model.chat.ChatMsg
import b.ai.core.model.chat.MsgMeta
import b.ai.net.api.llm.text
import b.ai.net.mm.meta.MediaDesc
import b.ai.net.search.agg.SearchHit
import b.ai.net.search.agg.roundCites
import b.ai.ui.glass.panel.TactileChip
import b.ai.ui.glass.fx.baiCardBg
import b.ai.ui.screen.chat.at.*
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.CardDivider
import b.ai.ui.theme.CardQuote
import b.ai.ui.theme.CardWell
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.LocalUserFont
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.WarnAmber
import b.ai.ui.widget.base.AvatarView
import b.ai.ui.widget.view.media.FileChips
import b.ai.ui.widget.view.media.ImgFull
import b.ai.ui.widget.view.media.ImgView
import b.ai.ui.widget.view.fx.LatticeEaseOut
import b.ai.ui.widget.view.fx.LatticeLoader
import b.ai.ui.widget.view.fx.LatticeStatusDone
import b.ai.ui.widget.view.fx.LatticeStatusWorking
import b.ai.ui.widget.doc.md.MdText
import b.ai.ui.widget.view.media.MsgMedia
import b.ai.ui.widget.view.media.MsgMediaCards
import b.ai.ui.widget.view.media.MsgPicCards
import b.ai.ui.widget.view.media.MsgPics
import b.ai.ui.widget.base.ToolIcon
import b.ai.ui.widget.base.longPress
import b.ai.ui.widget.base.tap
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import b.ai.ui.screen.chat.list.diff.DiffView
import b.ai.ui.screen.chat.list.diff.EXIT_PART
import b.ai.ui.screen.chat.list.diff.ROUTE_EXIT
import b.ai.ui.screen.chat.list.diff.RewriteDropExpandMs
import b.ai.ui.screen.chat.list.diff.RewriteDropFadeMs
import b.ai.ui.screen.chat.list.diff.RewriteDropShrinkMs
import b.ai.ui.screen.chat.list.diff.argsOf
import b.ai.ui.screen.chat.list.diff.diffFileOf
import b.ai.ui.screen.chat.list.diff.splitDiff
import b.ai.ui.screen.chat.list.fold.ChatRow
import b.ai.ui.screen.chat.list.fold.MsgLongPress
import b.ai.ui.screen.chat.list.fold.SuggestLive
import b.ai.ui.screen.chat.list.fold.ThinkOpen
import b.ai.ui.screen.chat.list.fold.ToolFoldGroup
import b.ai.ui.screen.chat.list.fold.foldToolRuns
import b.ai.ui.screen.chat.list.fold.toolIntents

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
}

@Composable
internal fun MoreRoundsPill(text: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.Center,
    ) {
        Box(
            Modifier.baiCardBg(CircleShape, tint = SurfaceMuted, gate = 0.dp)
                .tap { onClick() }
                .padding(horizontal = 14.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(text, fontSize = 11.sp, color = TextSecondary)
        }
    }
}

@Composable
internal fun BranchBar(idx: Int, total: Int, tailPad: Dp, onSwitch: (Int) -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(end = tailPad, top = 1.dp, bottom = 1.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BranchArrow("‹") { onSwitch(-1) }
        Text(
            "$idx/$total",
            fontSize = 10.sp,
            color = TextSecondary,
            modifier = Modifier.padding(horizontal = 3.dp),
        )
        BranchArrow("›") { onSwitch(1) }
    }
}

internal fun branchTailPad(user: Boolean): Dp =
    when {
        user && Cfg.showAvatar -> avatarLane()
        user -> 0.dp
        else -> 16.dp
    }

@Composable
internal fun BranchArrow(glyph: String, onClick: () -> Unit) {
    val src = remember { MutableInteractionSource() }
    val press by src.collectIsPressedAsState()
    Box(
        Modifier.size(20.dp)
            .clickable(interactionSource = src, indication = null, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(glyph, fontSize = 14.sp, color = if (press) AccentBlue else TextSecondary)
    }
}

@Composable
internal fun TypingBubble() {
    var phase by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            kotlinx.coroutines.delay(360)
            phase = (phase + 1) % 3
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        if (Cfg.showAvatar && Cfg.chatCardStyle != 2) {
            AvatarView(Avatar.aiPath(), Cfg.avatarSize.dp)
            Spacer(Modifier.width(6.dp))
        }
        Row(
            Modifier.then(
                    if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape()),
                )
                .padding(
                    horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(),
                    vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV(),
                ),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.cs_typing), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.width(3.dp))
            repeat(3) { i ->
                Text(
                    "·",
                    fontSize = 14.sp,
                    color = if (i == phase) TextPrimary else TextSecondary.copy(alpha = 0.35f),
                )
            }
        }
    }
}

@Composable
internal fun BubbleBounce(id: Long, end: Boolean, content: @Composable () -> Unit) {

    val real = Cfg.waifuMode && Cfg.waifuNarrow
    val on = Cfg.waifuMode && (Cfg.waifuBounce || real)

    val fresh = remember(id) { on && id == Agent.lastAppendId }
    if (!fresh) {
        content()
        return
    }
    val a = remember(id) { Animatable(0f) }
    LaunchedEffect(id) {
        val d = if (real) 0.78f else 0.42f
        a.animateTo(
            1f,
            spring(
                dampingRatio = d,
                stiffness = androidx.compose.animation.core.Spring.StiffnessMediumLow,
            ),
        )
    }
    Box(
        Modifier.graphicsLayer {
            val p = a.value
            val s = if (real) 0.96f + 0.04f * p else 0.84f + 0.16f * p
            scaleX = s
            scaleY = s

            alpha = if (real) 0.35f + 0.65f * p else 1f

            transformOrigin = TransformOrigin(if (end) 1f else 0f, 1f)
            translationY = (1f - p) * (if (real) 14f else 10f).dp.toPx()
        },
    ) {
        content()
    }
}

@Composable
internal fun AiBubbleFrame(
    showAvatar: Boolean = true,
    onBubbleLongPress: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        if (Cfg.showAvatar) {
            if (showAvatar) {
                AvatarView(Avatar.aiPath(), Cfg.avatarSize.dp)
                Spacer(Modifier.width(6.dp))
            } else {
                Spacer(Modifier.width(avatarLane()))
            }
        }

        val narrow = Cfg.waifuMode && Cfg.waifuNarrow
        val maxW = (LocalConfiguration.current.screenWidthDp * 3 / 7).dp
        Column(
            Modifier.weight(1f, fill = !narrow)
                .then(if (narrow) Modifier.widthIn(max = maxW) else Modifier),
        ) {
            Column(
                Modifier.then(
                        if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape()),
                    )
                    .then(
                        if (onBubbleLongPress != null) Modifier.longPress { onBubbleLongPress() }
                        else Modifier,
                    )
                    .padding(
                        horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(),
                        vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV(),
                    ),
                content = content,
            )
            trailing?.invoke()
        }
    }
}

@Composable
private fun rememberCites(msgId: Long): Map<Int, SearchHit> =
    remember(Agent.messages, msgId, Cfg.searchCite) {
        if (!Cfg.searchCite) emptyMap() else roundCites(Agent.messages, msgId)
    }

@Composable
internal fun MessageItem(
    m: ChatMsg,
    onToolDetail: (ChatMsg) -> Unit,
    onLongPress: (ChatMsg) -> Unit,
    onSumLong: (ChatMsg) -> Unit,
    onFix: (String) -> Unit = {},
    showAvatar: Boolean = true,
) {
    val thinkLatestId = remember(Agent.messages) { latestReasonId(Agent.messages) }
    when (m.role) {
        "user" -> UserMsg(m, onLongPress = onLongPress)

        "tool" -> ToolMsg(m, onOpen = { onToolDetail(m) })
        "summary" -> SummaryMsg(m) { onSumLong(m) }

        else -> {

            val mt = m.meta
            AiBubbleFrame(
                showAvatar = showAvatar,
                onBubbleLongPress = { MsgLongPress.fire(m, onLongPress) },
                trailing =
                    if (mt != null && Cfg.waifuMode && (Cfg.showUsage || Cfg.showMeta)) {
                        {
                            Spacer(Modifier.height(4.dp))
                            MetaLine(mt)
                        }
                    } else null,
            ) {
                if (m.reasoning.isNotBlank()) ThinkBlock(m, latest = thinkLatestId == m.id)

                val pics = remember(m.content) { MsgPics.scan(m.content) }
                if (pics.isNotEmpty()) {
                    MsgPicCards(pics) { ImgView.open(it) }
                    Spacer(Modifier.height(6.dp))
                }

                val clips = remember(m.content) { MsgMedia.scan(m.content) }
                if (clips.isNotEmpty()) {
                    MsgMediaCards(clips)
                    Spacer(Modifier.height(6.dp))
                }
                if (m.content.isNotBlank()) {

                    MdText(
                        m.content,
                        color = if (m.isError) DangerRed else null,
                        flush = Cfg.chatCardStyle == 2,
                        cites = rememberCites(m.id),
                    )
                }

                if (m.isError) {
                    Spacer(Modifier.height(8.dp))
                    ErrActions(m, onFix)
                }

                SuggestRow(m.suggests, m.id)

                if (mt != null && !Cfg.waifuMode && (Cfg.showUsage || Cfg.showMeta)) {
                    Spacer(Modifier.height(6.dp))
                    MetaLine(mt)
                }
            }
        }
    }
}

@Composable
internal fun RoundCard(
    round: List<ChatMsg>,
    onToolDetail: (ChatMsg) -> Unit,
    onLongPress: (ChatMsg) -> Unit,
    onSumLong: (ChatMsg) -> Unit,
    onFix: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val user = round.firstOrNull { it.role == "user" }
    val rest = round.filter { it.role != "user" }

    Column(
        modifier
            .fillMaxWidth()
            .then(
                if (Cfg.chatCardStyle == 2) Modifier
                else Modifier.baiCardBg(bubbleShape(18.dp), gate = 0.dp),
            )
            .padding(
                horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(12.dp),
                vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV(10.dp),
            ),
    ) {
        if (user != null) {
            UserMsg(user, onLongPress = onLongPress, onCard = true)

            if (user.bTotal > 1) {
                BranchBar(user.bIdx, user.bTotal, branchTailPad(user = true)) { d ->
                    Agent.switchBranch(user.id, d)
                }
            }
        }

        val body: @Composable () -> Unit = {
            val intents = remember(rest) { toolIntents(rest) }

            val rows = foldToolRuns(rest, Cfg.toolFold)
            rows.forEachIndexed { i, row ->
                val prev = rows.getOrNull(i - 1)
                if (i > 0 && isProseRow(row) && prev != null && isProseRow(prev)) {
                    Box(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 8.dp)
                            .height(0.5.dp)
                            .background(CardDivider),
                    )
                }
                when (row) {
                    is ChatRow.Tools ->
                        ToolFoldGroup(row.run, onCard = true) { m ->
                            ToolLine(m, intents[m.id].orEmpty()) { onToolDetail(m) }
                        }
                    is ChatRow.One ->
                        roundOne(row.m, onLongPress, onFix, onToolDetail, onSumLong, intents)
                }

                row.msgs.forEach { m ->
                    if (m.bTotal > 1) {
                        BranchBar(m.bIdx, m.bTotal, branchTailPad(user = false)) { d ->
                            Agent.switchBranch(m.id, d)
                        }
                    }
                }
            }

            val metas = rest.mapNotNull { it.meta }
            if (metas.isNotEmpty() && (Cfg.showUsage || Cfg.showMeta)) {
                Spacer(Modifier.height(8.dp))
                MetaLine(mergeMeta(metas))
            }
        }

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
}

private fun isProseRow(row: ChatRow): Boolean =
    row is ChatRow.One && row.m.role != "tool" && row.m.role != "summary"

@Composable
private fun roundOne(
    m: ChatMsg,
    onLongPress: (ChatMsg) -> Unit,
    onFix: (String) -> Unit,
    onToolDetail: (ChatMsg) -> Unit,
    onSumLong: (ChatMsg) -> Unit,
    intents: Map<Long, String> = emptyMap(),
) {
    when (m.role) {
        "tool" -> ToolLine(m, intents[m.id].orEmpty()) { onToolDetail(m) }
        "summary" -> SummaryMsg(m) { onSumLong(m) }
        else -> RoundAiBody(m, onLongPress = onLongPress, onFix = onFix)
    }
}

@Composable
internal fun ToolLine(m: ChatMsg, intent: String = "", onOpen: () -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        if (intent.isNotBlank()) {
            Text(
                intent,
                fontSize = 10.sp,
                lineHeight = 14.sp,
                color = TextSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 24.dp, top = 4.dp, end = 8.dp),
            )
        }
        Row(
            Modifier.fillMaxWidth().tap { onOpen() }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(18.dp)
                    .background(
                        when {
                            m.isError -> DangerRedSoft
                            Cfg.chatCardStyle == 2 -> SurfaceMuted
                            else -> CardWell
                        },
                        RoundedCornerShape(6.dp),
                    ),
                contentAlignment = Alignment.Center,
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
                modifier = Modifier.weight(1f),
            )

            val st = remember(m.id, m.isError, m.truncated, m.content) { ToolReport.stateOf(m) }
            if (st != ToolState.OK) {
                Text(
                    stringResource(
                        if (st == ToolState.ERROR) R.string.cs_fail else R.string.cs_trunc,
                    ),
                    fontSize = 9.sp,
                    color = if (st == ToolState.ERROR) DangerRed else WarnAmber,
                )
                Spacer(Modifier.width(6.dp))
            }
            if (m.toolMs > 0) {
                Text(
                    msText(m.toolMs),
                    fontSize = 9.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(stringResource(R.string.cs_detail), fontSize = 10.sp, color = AccentBlue)
        }
    }
}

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
            model = b.model.ifBlank { a.model },
        )
    }
}

@Composable
internal fun RoundAiBody(m: ChatMsg, onLongPress: (ChatMsg) -> Unit, onFix: (String) -> Unit) {
    val thinkLatestId = remember(Agent.messages) { latestReasonId(Agent.messages) }
    Column(
        Modifier.fillMaxWidth().padding(top = 8.dp).longPress { MsgLongPress.fire(m, onLongPress) },
    ) {
        if (m.reasoning.isNotBlank()) ThinkBlock(m, onCard = true, latest = thinkLatestId == m.id)

        val pics = remember(m.content) { MsgPics.scan(m.content) }
        if (pics.isNotEmpty()) {
            MsgPicCards(pics) { ImgView.open(it) }
            Spacer(Modifier.height(6.dp))
        }

        val clips = remember(m.content) { MsgMedia.scan(m.content) }
        if (clips.isNotEmpty()) {
            MsgMediaCards(clips)
            Spacer(Modifier.height(6.dp))
        }
        if (m.content.isNotBlank()) {

            MdText(
                m.content,
                color = if (m.isError) DangerRed else null,
                cites = rememberCites(m.id),
            )
        }
        if (m.isError) {
            Spacer(Modifier.height(8.dp))
            ErrActions(m, onFix)
        }

        SuggestRow(m.suggests, m.id)
    }
}

@Composable
internal fun SuggestRow(items: List<String>, msgId: Long = 0L) {
    if (items.isEmpty()) return

    val fallback = remember(items) { SuggestLive.freshKey() }

    val key = if (msgId != 0L) msgId else fallback

    remember(key) { SuggestLive.note(key) }
    AnimatedVisibility(
        visible = SuggestLive.alive(key),
        enter = fadeIn(tween(180)) + expandVertically(tween(180)),
        exit = fadeOut(tween(160)) + shrinkVertically(tween(160)),
    ) {
        FlowRow(
            Modifier.fillMaxWidth().padding(top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            items.forEach { q ->
                TactileChip(
                    active = false,
                    accent = AccentBlue,
                    glass = true,
                    onClick = {
                        SuggestLive.use(key)

                        if (Cfg.suggestSend) Agent.send(q) else AskInbox.fill = q
                    },
                ) {
                    Text(
                        q,
                        fontSize = 12.sp,
                        color = AccentBlue,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
internal fun UserMsg(
    m: ChatMsg,
    onLongPress: (ChatMsg) -> Unit,
    onCard: Boolean = false,
) {
    val ctx = LocalContext.current
    Row(
        Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.weight(1f, fill = false)
                .then(
                    if (Cfg.chatCardStyle == 2) Modifier
                    else if (onCard) Modifier.background(CardQuote, bubbleShape())
                    else Modifier.baiCardBg(bubbleShape(), tint = AccentBlueSoft),
                )
                .longPress { MsgLongPress.fire(m, onLongPress) }
                .padding(
                    horizontal =
                        (if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH()) + Cfg.globalIndent.dp,
                    vertical = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadV(),
                ),
        ) {
            Column {
                // A single picture keeps the old spot above the text, a group drops to the bottom
                if (m.images.size == 1) {
                    ImgFull(
                        images = m.images,
                        maxWidth = 240.dp,
                        maxHeight = 340.dp,
                        onOpen = { list, i -> ImgView.open(list, i) },
                    )
                    Spacer(Modifier.height(6.dp))
                }
                if (m.files.isNotEmpty()) {

                    FileChips(
                        files = m.files,
                        onOpen = { p ->
                            Opener.open(ctx, p)?.let { why ->
                                android.widget.Toast.makeText(
                                        ctx,
                                        why,
                                        android.widget.Toast.LENGTH_SHORT,
                                    )
                                    .show()
                            }
                        },
                    )
                    Spacer(Modifier.height(6.dp))
                }

                if (MediaDesc.relayed(m.id)) {
                    val desc = MediaDesc.text(m.id).orEmpty()
                    Text(
                        stringResource(R.string.cs_media_relayed),
                        fontSize = 10.sp,
                        color = TextSecondary,
                        modifier =
                            Modifier.tap {
                                if (desc.isNotBlank()) {
                                    android.widget.Toast.makeText(
                                            ctx,
                                            desc,
                                            android.widget.Toast.LENGTH_LONG,
                                        )
                                        .show()
                                }
                            },
                    )
                    Spacer(Modifier.height(4.dp))
                }
                Text(
                    m.content,
                    fontSize = 13.sp,
                    color = TextPrimary,
                    fontFamily = LocalUserFont.current,
                )
                // The group follows the text, spans the bubble width and parks bottom end
                if (m.images.size > 1) {
                    Spacer(Modifier.height(6.dp))
                    ImgFull(
                        images = m.images,
                        maxWidth = 240.dp,
                        maxHeight = 340.dp,
                        stretch = true,
                        onOpen = { list, i -> ImgView.open(list, i) },
                    )
                }
            }
        }
        if (Cfg.showAvatar) {
            Spacer(Modifier.width(6.dp))
            AvatarView(Cfg.avatarUser, Cfg.avatarSize.dp)
        }
    }
}

internal fun bubbleShape(regular: Dp = Cfg.bubbleRadius.dp): RoundedCornerShape =
    if (Cfg.bubbleCapsule) RoundedCornerShape(regular + 2.dp) else RoundedCornerShape(regular)

internal fun bubblePadH(regular: Dp = Cfg.bubblePadH.dp): Dp =
    if (Cfg.bubbleCapsule) regular + 4.dp else regular

internal fun bubblePadV(regular: Dp = Cfg.bubblePadV.dp): Dp =
    if (Cfg.bubbleCapsule) (regular - 1.dp).coerceAtLeast(0.dp) else regular

internal fun avatarLane(): Dp = Cfg.avatarSize.dp + 6.dp

@Composable
internal fun MetaLine(m: MsgMeta) {
    val parts = ArrayList<String>(7)
    if (Cfg.showUsage) {
        parts.add(tokText(m.totalTokens) + " tok")

        if (m.speed > 0 && Cfg.showSpeed) parts.add(String.format(Locale.US, "%.0f tok/s", m.speed))
    }

    if (Cfg.showMeta) {
        if (m.ms > 0 && Cfg.showLatency)
            parts.add(stringResource(R.string.cs_elapsed) + secText(m.ms) + "s")
        if (m.firstMs > 0 && Cfg.showFirst)
            parts.add(stringResource(R.string.cs_first) + secText(m.firstMs) + "s")
        if (m.at > 0 && Cfg.showTime)
            parts.add(Dates.of("HH:mm", Locale.getDefault()).format(Date(m.at)))
        if (m.provider.isNotBlank() && Cfg.showProvider) parts.add(m.provider)
        if (m.model.isNotBlank() && Cfg.showModel) parts.add(m.model)
    }
    if (parts.isEmpty()) return
    Text(
        parts.joinToString(" · "),
        fontSize = 9.sp,
        lineHeight = 13.sp,
        color = TextSecondary,
    )
}

internal fun tokText(n: Int): String =
    if (n >= 1000) String.format(Locale.US, "%.1fk", n / 1000.0) else n.toString()

internal fun secText(ms: Long): String =
    if (ms < 10_000L) String.format(Locale.US, "%.1f", ms / 1000.0) else (ms / 1000L).toString()

// The thinking wave only runs while the newest block of a live run still has no body text. As soon
// as the answer starts the wave stops and the header switches to the measured duration
internal fun thinkWorking(latest: Boolean, busy: Boolean, bodyEmpty: Boolean): Boolean =
    latest && busy && bodyEmpty

internal fun msText(ms: Long): String = String.format(Locale.US, "%.3f ms", ms / 1000.0)

internal fun latestReasonId(msgs: List<ChatMsg>): Long? =
    msgs.lastOrNull { it.reasoning.isNotBlank() }?.id

@Composable
internal fun ThinkBlock(m: ChatMsg, onCard: Boolean = false, latest: Boolean = true) {
    var open by remember(m.id) { mutableStateOf(false) }

    // Publish the expanded state so the chat screen can arm the idle scroll to the bottom
    LaunchedEffect(m.id, open) { ThinkOpen.set(m.id, open) }

    // A block scrolled away or dropped must not keep the flag alive
    DisposableEffect(m.id) { onDispose { ThinkOpen.set(m.id, false) } }

    Column(
        Modifier.fillMaxWidth()
            .padding(bottom = if (Cfg.chatCardStyle == 2) 12.dp else 8.dp)
            .then(
                if (Cfg.chatCardStyle == 2) Modifier
                else if (onCard) Modifier.background(CardWell, RoundedCornerShape(10.dp))
                else Modifier.baiCardBg(RoundedCornerShape(10.dp), tint = SurfaceMuted),
            )
            .tap { open = !open }
            .padding(if (Cfg.chatCardStyle == 2) 0.dp else 9.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // The wave only runs while the answer body is still empty. Once body text exists the
            // thought is finished and the header reports how long it took
            val thinkMs = m.meta?.thinkMs ?: 0L
            val working = thinkWorking(latest, Agent.busy, m.content.isEmpty())
            val doneTitle =
                if (thinkMs > 0L) stringResource(R.string.cs_think_done_fmt, secText(thinkMs))
                else stringResource(R.string.cs_think_proc)
            LatticeLoader(
                label = stringResource(R.string.cs_think_proc),
                doneLabel = doneTitle,
                status = if (working) LatticeStatusWorking else LatticeStatusDone,
                doneColor = TextSecondary,
                fontSize = 10.sp,
                cellSize = 2.5.dp,
                gap = 1.dp,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (open) stringResource(R.string.cs_collapse)
                else stringResource(R.string.cs_reason_chars, m.reasoning.length),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }

        if (open || latest) {
            Spacer(Modifier.height(4.dp))
            val text = if (open) m.reasoning else m.reasoning.replace("\n", " ").take(90) + "…"
            // An expanded body keeps its tail in view with the eased scroll, a collapsed one just
            // prints the preview
            val bodyScroll = rememberThinkScroll(text, open)
            Text(
                text,
                fontSize = 11.sp,
                color = TextSecondary,
                modifier =
                    if (open && !Cfg.thinkFull) {
                        Modifier.heightIn(max = 240.dp).verticalScroll(bodyScroll)
                    } else {
                        Modifier
                    },
            )
        }
    }
}

@Composable
internal fun ToolMsg(m: ChatMsg, onOpen: () -> Unit) {

    val split = remember(m.id, m.content) { splitDiff(m.content) }
    val body = split.first
    val diff = split.second
    // The touched file of this call, the diff panel prints it above the hunk head
    val diffFile = remember(m.id, m.toolCallId) { diffFileOf(argsOf(m)) }
    var diffOpen by remember(m.id) { mutableStateOf(false) }
    val first = summaryLine(body)

    Column(
        Modifier.fillMaxWidth()
            .padding(start = if (Cfg.showAvatar) 34.dp else 0.dp)
            .then(if (Cfg.chatCardStyle == 2) Modifier else Modifier.baiCardBg(bubbleShape(12.dp)))
            .then(
                if (Cfg.chatCardStyle == 2) Modifier
                else
                    Modifier.border(
                        1.dp,
                        if (m.isError) DangerRed.copy(alpha = 0.35f) else BorderGray,
                        bubbleShape(12.dp),
                    ),
            )
            .tap { onOpen() }
            .padding(
                horizontal = if (Cfg.chatCardStyle == 2) 0.dp else bubblePadH(10.dp),
                vertical = if (Cfg.chatCardStyle == 2) 4.dp else bubblePadV(10.dp),
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(22.dp)
                    .then(
                        if (Cfg.chatCardStyle == 2) Modifier
                        else
                            Modifier.baiCardBg(
                                RoundedCornerShape(7.dp),
                                tint = if (m.isError) DangerRedSoft else AccentBlueSoft,
                            ),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ToolIcon(
                    m.toolName,
                    if (m.isError) DangerRed else AccentBlue,
                    side = 13.dp,
                )
            }
            Spacer(Modifier.width(7.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    Tools.label(m.toolName ?: ""),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextPrimary,
                )
                Text(
                    if (first.isBlank()) stringResource(R.string.cs_no_output) else first,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }

            if (m.isError) {
                Text(stringResource(R.string.cs_fail), fontSize = 10.sp, color = DangerRed)
                Spacer(Modifier.width(6.dp))
            }
            if (m.toolMs > 0) {
                Text(
                    msText(m.toolMs),
                    fontSize = 9.sp,
                    color = TextSecondary,
                    fontFamily = FontFamily.Monospace,
                )
                Spacer(Modifier.width(6.dp))
            }
            Text(stringResource(R.string.cs_detail), fontSize = 11.sp, color = AccentBlue)
        }

        if (diff.isNotEmpty()) {
            val plus = diff.count { it.startsWith("+") }
            val minus = diff.count { it.startsWith("-") }
            Row(
                Modifier.fillMaxWidth().tap { diffOpen = !diffOpen }.padding(top = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(R.string.cs_part_diff),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    fontWeight = FontWeight.Medium,
                )
                Spacer(Modifier.width(6.dp))
                Text("+$plus", fontSize = 10.sp, color = OkGreen)
                Spacer(Modifier.width(4.dp))
                Text("−$minus", fontSize = 10.sp, color = DangerRed)
                Spacer(Modifier.weight(1f))
                Text(
                    if (diffOpen) stringResource(R.string.cs_collapse)
                    else stringResource(R.string.cs_expand),
                    fontSize = 10.sp,
                    color = AccentBlue,
                )
            }
            // The listing drops down under the counter with the shared ease out curve, and the
            // unfolded form carries no shell of its own so only the rows appear
            AnimatedVisibility(
                visible = diffOpen,
                enter =
                    fadeIn(tween(RewriteDropFadeMs, easing = LatticeEaseOut)) +
                        expandVertically(
                            tween(RewriteDropExpandMs, easing = LatticeEaseOut),
                            expandFrom = Alignment.Top,
                        ),
                exit =
                    fadeOut(tween(RewriteDropFadeMs, easing = LatticeEaseOut)) +
                        shrinkVertically(
                            tween(RewriteDropShrinkMs, easing = LatticeEaseOut),
                            shrinkTowards = Alignment.Top,
                        ),
            ) {
                DiffView(diff, file = diffFile, inline = true, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

internal fun summaryLine(body: String): String {
    for (raw in body.lineSequence()) {
        val t = raw.trim()
        if (t.isEmpty()) continue
        if (ROUTE_EXIT.matches(t)) continue
        return t.replace(EXIT_PART, "").take(80)
    }
    return ""
}