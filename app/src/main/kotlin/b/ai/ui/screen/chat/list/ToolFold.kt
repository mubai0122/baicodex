/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 01:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Folding of consecutive tool results. A turn that runs five tools in a row buries the
// actual answer under five near identical rows, so anything longer than the configured
// threshold collapses into a single "called N tools" row that expands on tap.

package b.ai.ui.screen.chat.list

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.model.chat.ChatMsg
import b.ai.ui.glass.baiCardBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.CardWell
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.ToolIcon
import b.ai.ui.widget.tap

/**
 * One render row of the transcript: either a single message or a folded run of tool results.
 * Both carry the full message list so jump-to-message and branch lookups keep working
 * even when the target hides inside a folded group.
 */
internal sealed class ChatRow {
    abstract val msgs: List<ChatMsg>

    /** Stable LazyColumn key: numeric for a plain message, prefixed string for a folded run */
    abstract val key: Any

    data class One(val m: ChatMsg) : ChatRow() {
        override val msgs: List<ChatMsg> get() = listOf(m)
        override val key: Any get() = m.id
    }

    data class Tools(val run: List<ChatMsg>) : ChatRow() {
        override val msgs: List<ChatMsg> get() = run
        override val key: Any get() = "tf" + run.first().id
    }
}

/**
 * True when the message is a bare tool-call carrier: an assistant row whose only payload is the
 * list of calls it is about to make, with no prose, no reasoning and nothing else to show.
 * The agent writes one such row per step, so adjacent tool results are always separated by it.
 * It draws no content of its own, so treating it as a rendered row both hides nothing and
 * breaks every tool run apart; folding therefore looks through it instead. Usage stats it may
 * carry still reach the whole-round summary, which merges meta straight from the round.
 */
internal fun isToolCarrier(m: ChatMsg): Boolean =
    m.role == "assistant" &&
        m.content.isBlank() &&
        m.reasoning.isBlank() &&
        m.toolCalls.isNotEmpty() &&
        !m.isError &&
        m.suggests.isEmpty() &&
        m.images.isEmpty() &&
        m.files.isEmpty()

/**
 * Split a message list into render rows, grouping runs of adjacent tool results.
 * A run longer than [threshold] becomes one folded row; [threshold] <= 0 disables folding,
 * and a run at or below the threshold stays expanded because two rows read fine inline.
 * Tool-call carriers are dropped from the row list: they are invisible, and keeping them
 * would cut one long tool streak into single-call runs that never reach the threshold.
 */
internal fun foldToolRuns(items: List<ChatMsg>, threshold: Int): List<ChatRow> {
    val visible = items.filterNot { isToolCarrier(it) }
    if (threshold <= 0 || visible.isEmpty()) return visible.map { ChatRow.One(it) }
    val out = ArrayList<ChatRow>(visible.size)
    var i = 0
    while (i < visible.size) {
        val m = visible[i]
        if (m.role != "tool") {
            out.add(ChatRow.One(m))
            i++
            continue
        }
        // Walk the whole adjacent tool block first: only its total length decides folding
        var j = i
        while (j < visible.size && visible[j].role == "tool") j++
        val run = visible.subList(i, j)
        if (run.size > threshold) out.add(ChatRow.Tools(run))
        else run.forEach { out.add(ChatRow.One(it)) }
        i = j
    }
    return out
} //切分渲染行

/**
 * The collapsed stand-in for a long run of tool calls: one row saying how many ran,
 * with the same icon and error tint the single row would have used.
 * Tapping toggles the group; expanded groups list their rows with [inline].
 */
@Composable
internal fun ToolFoldGroup(
    run: List<ChatMsg>,
    /** true when the folded row is drawn inside a whole-round card, which needs the recessed tone */
    onCard: Boolean = false,
    inline: @Composable (ChatMsg) -> Unit
) {
    // Collapsed by default: the whole point is to get the answer back into view
    var open by remember(run.first().id) { mutableStateOf(false) }
    val failed = run.count { it.isError }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier
                .fillMaxWidth()
                .tap { open = !open }
                .padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            androidx.compose.foundation.layout.Box(
                Modifier
                    .size(18.dp)
                    // Same rule as the single tool row: the card variant uses the recessed tone so
                    // the row does not stack a bordered chip on the card face
                    .background(
                        when {
                            failed > 0 -> DangerRedSoft
                            onCard -> CardWell
                            else -> SurfaceMuted
                        },
                        RoundedCornerShape(6.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                ToolIcon(run.lastOrNull()?.toolName, if (failed > 0) DangerRed else AccentBlue, side = 11.dp)
            }
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.cs_tool_fold, run.size),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1
            )
            if (failed > 0) {
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.cs_fail_count, failed), fontSize = 9.sp, color = DangerRed)
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (open) stringResource(R.string.cs_collapse) else stringResource(R.string.cs_expand),
                fontSize = 10.sp,
                color = AccentBlue
            )
        }
        if (open) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                run.forEach { inline(it) }
            }
        }
    }
} //折叠后的工具组