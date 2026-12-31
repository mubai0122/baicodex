/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 10:35:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.bar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.model.chat.ChatMsg
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap

internal data class FindHit(
    val id: Long,
    val role: String,
    val snippet: String,
    val at: Int,
    val len: Int,
)

private const val SNIPPET_WINDOW = 28

internal const val FindHitLimit = 20

internal val FindPopupWidth = 300.dp

internal val FindPopupMaxHeight = 420.dp

internal fun findHits(
    messages: List<ChatMsg>,
    query: String,
    limit: Int = FindHitLimit,
): List<FindHit> {
    val q = query.trim()
    if (q.isEmpty()) return emptyList()
    val out = ArrayList<FindHit>()
    for (m in messages) {
        if (out.size >= limit) break
        val body = m.content
        if (body.isEmpty()) continue
        val at = body.indexOf(q, ignoreCase = true)
        if (at < 0) continue

        val from = (at - SNIPPET_WINDOW / 2).coerceAtLeast(0)
        val to = (at + q.length + SNIPPET_WINDOW / 2).coerceAtMost(body.length)

        val cut = body.substring(from, to).replace('\n', ' ')
        out.add(FindHit(m.id, m.role, cut, (at - from).coerceAtLeast(0), q.length))
    }
    return out
}

@Composable
private fun markedSnippet(hit: FindHit): AnnotatedString = buildAnnotatedString {
    val s = hit.snippet
    val from = hit.at.coerceIn(0, s.length)
    val to = (hit.at + hit.len).coerceIn(from, s.length)
    append(s.substring(0, from))
    withStyle(SpanStyle(color = AccentBlue, fontWeight = FontWeight.SemiBold)) {
        append(s.substring(from, to))
    }
    append(s.substring(to))
}

@Composable
private fun roleLabel(role: String): String =
    when (role) {
        "user" -> stringResource(R.string.find_role_user)
        "summary" -> stringResource(R.string.find_role_summary)
        else -> stringResource(R.string.find_role_assistant)
    }

@Composable
internal fun ChatFindBody(glass: Boolean, onJump: (Long) -> Unit, onBack: () -> Unit) {
    val all = b.ai.agent.run.Agent.messages
    var query by remember { mutableStateOf("") }
    val hits = remember(query, all) { findHits(all, query) }
    Row(
        Modifier.fillMaxWidth().tap(onClick = onBack).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(Icons.Filled.ArrowBack, null, Modifier.size(16.dp), tint = AccentBlue)
        Spacer(Modifier.width(6.dp))
        Text(
            stringResource(R.string.find_title),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = AccentBlue,
        )
        Spacer(Modifier.weight(1f))
        if (query.isNotBlank()) {
            Text(
                stringResource(R.string.find_count, hits.size),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
    }
    Row(
        Modifier.fillMaxWidth()
            .padding(horizontal = 12.dp)
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.weight(1f)) {
            if (query.isEmpty()) {
                Text(stringResource(R.string.find_hint), fontSize = 12.sp, color = TextSecondary)
            }
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                textStyle = TextStyle(fontSize = 12.sp, color = TextPrimary),
                singleLine = true,
                cursorBrush = SolidColor(AccentBlue),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
    Spacer(Modifier.height(6.dp))
    if (query.isNotBlank() && hits.isEmpty()) {
        Text(
            stringResource(R.string.find_empty),
            fontSize = 11.sp,
            color = TextSecondary,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
    // The glass popup already owns a scroll container and measures its content with an
    // unbounded height, so a nested verticalScroll there throws; only the plain popup scrolls
    val listModifier =
        if (glass) Modifier.fillMaxWidth()
        else
            Modifier.fillMaxWidth()
                .heightIn(max = FindPopupMaxHeight)
                .verticalScroll(rememberScrollState())
    Column(listModifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        hits.forEach { hit ->
            val mark = markedSnippet(hit)
            Column(
                Modifier.fillMaxWidth()
                    .tap { onJump(hit.id) }
                    .padding(horizontal = 16.dp, vertical = 7.dp),
            ) {
                Text(roleLabel(hit.role), fontSize = 9.sp, color = TextSecondary)
                Text(
                    mark,
                    fontSize = 11.5.sp,
                    color = TextPrimary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}