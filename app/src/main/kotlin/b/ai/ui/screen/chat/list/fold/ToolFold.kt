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

package b.ai.ui.screen.chat.list.fold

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
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.CardWell
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.widget.base.ToolIcon
import b.ai.ui.widget.base.tap

internal sealed class ChatRow {
    abstract val msgs: List<ChatMsg>

    abstract val key: Any

    data class One(val m: ChatMsg) : ChatRow() {
        override val msgs: List<ChatMsg>
            get() = listOf(m)

        override val key: Any
            get() = m.id
    }

    data class Tools(val run: List<ChatMsg>) : ChatRow() {
        override val msgs: List<ChatMsg>
            get() = run

        override val key: Any
            get() = "tf" + run.first().id
    }
}

internal fun isToolCarrier(m: ChatMsg): Boolean =
    m.role == "assistant" &&
        m.content.isBlank() &&
        m.reasoning.isBlank() &&
        m.toolCalls.isNotEmpty() &&
        !m.isError &&
        m.suggests.isEmpty() &&
        m.images.isEmpty() &&
        m.files.isEmpty()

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

        var j = i
        while (j < visible.size && visible[j].role == "tool") j++
        val run = visible.subList(i, j)
        if (run.size > threshold) out.add(ChatRow.Tools(run))
        else run.forEach { out.add(ChatRow.One(it)) }
        i = j
    }
    return out
}

@Composable
internal fun ToolFoldGroup(
    run: List<ChatMsg>,
    onCard: Boolean = false,
    inline: @Composable (ChatMsg) -> Unit,
) {

    var open by remember(run.first().id) { mutableStateOf(false) }
    val failed = run.count { it.isError }
    Column(Modifier.fillMaxWidth()) {
        Row(
            Modifier.fillMaxWidth().tap { open = !open }.padding(vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            androidx.compose.foundation.layout.Box(
                Modifier.size(18.dp)
                    .background(
                        when {
                            failed > 0 -> DangerRedSoft
                            onCard -> CardWell
                            else -> SurfaceMuted
                        },
                        RoundedCornerShape(6.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                ToolIcon(
                    run.lastOrNull()?.toolName,
                    if (failed > 0) DangerRed else AccentBlue,
                    side = 11.dp,
                )
            }
            Spacer(Modifier.width(6.dp))
            Text(
                stringResource(R.string.cs_tool_fold, run.size),
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
                maxLines = 1,
            )
            if (failed > 0) {
                Spacer(Modifier.width(6.dp))
                Text(
                    stringResource(R.string.cs_fail_count, failed),
                    fontSize = 9.sp,
                    color = DangerRed,
                )
            }
            Spacer(Modifier.weight(1f))
            Text(
                if (open) stringResource(R.string.cs_collapse)
                else stringResource(R.string.cs_expand),
                fontSize = 10.sp,
                color = AccentBlue,
            )
        }
        if (open) {
            Column(
                Modifier.fillMaxWidth().padding(start = 10.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                run.forEach { inline(it) }
            }
        }
    }
}
