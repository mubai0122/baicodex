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

package b.ai.ui.screen.chat.at

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.tool.Tools
import b.ai.core.plugin.skill.SkillPacks
import b.ai.device.fs.Workspace
import b.ai.net.api.llm.text
import b.ai.net.mcp.Mcp
import b.ai.net.mcp.McpTool
import b.ai.net.search.agg.Search
import b.ai.ui.glass.panel.panelGlass
import b.ai.ui.screen.chat.dialog.*
import b.ai.ui.screen.chat.list.*
import b.ai.ui.screen.chat.list.diff.*
import b.ai.ui.screen.chat.list.fold.*
import b.ai.ui.screen.chat.main.*
import b.ai.ui.screen.chat.main.bar.*
import b.ai.ui.screen.chat.main.input.*
import b.ai.ui.screen.chat.main.menu.*
import b.ai.ui.screen.chat.sheet.*
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import top.yukonga.miuix.kmp.blur.Backdrop

data class Mention(val start: Int, val token: String)

internal val PANEL_RADIUS = 20.dp

fun mentionOf(text: String): Mention? {
    val at = text.lastIndexOf('@')
    if (at < 0) return null
    // Check the tail length before cutting it, a huge draft would copy megabytes per keystroke
    if (text.length - at - 1 > 120) return null
    val tail = text.substring(at + 1)
    if (tail.contains('\n')) return null
    val fileMode = tail == "files" || tail.startsWith("files ")

    if (!fileMode && tail.contains(' ')) return null
    return Mention(at, tail)
}

@Composable
fun MentionPanel(
    token: String,
    maxListH: Dp = 120.dp,
    backdrop: Backdrop? = null,
    onPick: (String) -> Unit,
) {
    val ctx = LocalContext.current
    val fileMode = token == "files" || token.startsWith("files ")
    val raw = if (fileMode) token.removePrefix("files").trim() else token.trim()
    var rows by remember(raw, fileMode) { mutableStateOf<List<File>>(emptyList()) }
    var loaded by remember(raw, fileMode) { mutableStateOf(!fileMode) }
    var wsFiles by remember { mutableStateOf<List<String>>(emptyList()) }

    LaunchedEffect(Unit) {
        wsFiles =
            withContext(Dispatchers.IO) {
                if (Workspace.bound()) Workspace.filesForMention() else emptyList()
            }
    }

    LaunchedEffect(raw, fileMode) {
        if (!fileMode) return@LaunchedEffect
        loaded = false

        val def = Workspace.path().ifBlank { "/sdcard" }
        val base = File(if (raw.isBlank()) def else Workspace.resolve(raw))
        val dir = if (base.isDirectory) base else base.parentFile
        val prefix = if (base.isDirectory) "" else base.name
        rows =
            withContext(Dispatchers.IO) {
                runCatching {
                        (dir?.listFiles() ?: emptyArray())
                            .filter { prefix.isBlank() || it.name.startsWith(prefix, true) }
                            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
                            .take(120)
                    }
                    .getOrDefault(emptyList())
            }
        loaded = true
    }

    Column(
        Modifier.fillMaxWidth().panelGlass(backdrop, PANEL_RADIUS),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                when {
                    fileMode -> stringResource(R.string.mn_files)
                    raw.isBlank() -> stringResource(R.string.mn_all)
                    else -> stringResource(R.string.mn_match, raw)
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                color = TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (fileMode) stringResource(R.string.mn_files_tip)
                else stringResource(R.string.mn_files_cmd),
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        LazyColumn(Modifier.heightIn(max = maxListH)) {
            if (fileMode) {
                when {
                    !loaded -> item { Hint(stringResource(R.string.mn_loading)) }
                    rows.isEmpty() -> item { Hint(stringResource(R.string.mn_empty_dir)) }
                    else ->
                        items(rows.size) { i ->
                            val f = rows[i]
                            val p = f.absolutePath
                            MentionRow(
                                title = if (f.isDirectory) "${f.name}/" else f.name,
                                sub =
                                    if (f.isDirectory) stringResource(R.string.mn_dir)
                                    else sizeText(f.length()),
                                onTap = { onPick(if (f.isDirectory) "files $p/" else "files $p") },
                            )
                        }
                }
            } else {

                val kps = SkillPacks.packs
                val ks =
                    if (raw.isBlank()) {
                        kps
                    } else {
                        kps.filter {
                            it.name.contains(raw, true) ||
                                it.id.contains(raw, true) ||
                                it.desc.contains(raw, true)
                        }
                    }
                val ts =
                    if (raw.isBlank()) {
                        Tools.all
                    } else {
                        Tools.all.filter {
                            it.contains(raw, true) || Tools.label(it).contains(raw, true)
                        }
                    }
                val wsHit = wsFiles.filter { raw.isBlank() || it.contains(raw, true) }.take(40)
                if (raw.isNotBlank() && ks.isEmpty() && ts.isEmpty() && wsHit.isEmpty()) {
                    item { Hint(stringResource(R.string.mn_no_match, raw)) }
                }
                item { GroupTitle(stringResource(R.string.mn_skills), ks.size) }
                if (ks.isEmpty()) {
                    item { Hint(stringResource(R.string.mn_no_skill)) }
                } else {
                    items(ks.size) { i ->
                        val s = ks[i]
                        val nm = s.name.ifBlank { s.id }
                        MentionRow(
                            title = nm + if (s.on) "" else stringResource(R.string.mn_off),
                            sub = s.desc.ifBlank { s.readme.take(40) },
                            onTap = { onPick("@$nm ") },
                        )
                    }
                }
                item { GroupTitle(stringResource(R.string.mn_tools), ts.size) }
                items(ts.size) { i ->
                    val t = ts[i]
                    MentionRow(Tools.label(t), t) { onPick("@$t ") }
                }

                val sps =
                    Search.actives.filter {
                        raw.isBlank() || it.id.contains(raw, true) || it.label.contains(raw, true)
                    }
                if (sps.isNotEmpty()) {
                    item { GroupTitle(stringResource(R.string.mn_search), sps.size) }
                    items(sps.size) { i ->
                        val p = sps[i]
                        MentionRow(p.label, "@${p.id}") { onPick("@${p.id} ") }
                    }
                }
                val ms =
                    if (raw.isBlank()) {
                        Mcp.tools
                    } else {
                        Mcp.tools.filter {
                            it.name.contains(raw, true) ||
                                it.desc.contains(raw, true) ||
                                it.server.contains(raw, true)
                        }
                    }
                if (ms.isNotEmpty()) {
                    item { GroupTitle(stringResource(R.string.mcp_group), ms.size) }
                    items(ms.size) { i ->
                        val m = ms[i]
                        MentionRow("MCP·" + m.server + "·" + m.name, m.desc.take(60)) {
                            onPick(mcpText(ctx, m))
                        }
                    }
                }
                if (wsFiles.isNotEmpty()) {
                    item { GroupTitle(stringResource(R.string.mn_ws_files), wsHit.size) }
                    if (wsHit.isEmpty()) {
                        item { Hint(stringResource(R.string.mn_ws_empty, raw)) }
                    } else {
                        items(wsHit.size) { i ->
                            val rel = wsHit[i]
                            MentionRow(rel, Workspace.name()) {
                                onPick("files " + Workspace.resolve(rel))
                            }
                        }
                    }
                }
                if (raw.isBlank()) {
                    item { GroupTitle(stringResource(R.string.mn_files), 0) }
                    item {
                        MentionRow(
                            "files",
                            stringResource(R.string.mn_files_desc) +
                                Workspace.path().ifBlank { "/sdcard" },
                        ) {
                            onPick("files " + (Workspace.path().ifBlank { "/sdcard" }) + "/")
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(4.dp))
    }
}

@Composable
internal fun GroupTitle(text: String, count: Int) {
    Row(
        Modifier.fillMaxWidth()
            .background(SurfaceMuted)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, fontSize = 10.sp, color = TextSecondary)
        if (count > 0) {
            Spacer(Modifier.width(5.dp))
            Text("$count", fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.weight(1f))
    }
}

@Composable
internal fun MentionRow(title: String, sub: String, onTap: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().tap { onTap() }.padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 12.sp, color = TextPrimary, maxLines = 1)
            if (sub.isNotBlank()) Text(sub, fontSize = 10.sp, color = TextSecondary, maxLines = 1)
        }
        Box(Modifier.width(4.dp))
    }
}

@Composable
internal fun Hint(text: String) {
    Text(text, fontSize = 10.sp, color = TextSecondary, modifier = Modifier.padding(12.dp))
}

internal fun skillText(ctx: Context, name: String, body: String): String =
    ctx.getString(R.string.mn_use_skill, name) + body.take(4000) + "\n"

internal fun mcpText(ctx: Context, t: McpTool): String =
    ctx.getString(R.string.mcp_use_pre, t.name, t.server) + "\n"

internal fun sizeText(n: Long): String =
    when {
        n >= 1L shl 20 -> "${n / (1L shl 20)} MB"
        n >= 1L shl 10 -> "${n / (1L shl 10)} KB"
        else -> "$n B"
    }

val MENTION_RE = Regex("@[^\\s@]{1,40}")

// Chars that end a mention token, the exact equivalent of the regex class [^\\s@]
private fun mentionStop(c: Char): Boolean =
    c == '@' ||
        c == ' ' ||
        c == '\t' ||
        c == '\n' ||
        c == '\u000B' ||
        c == '\u000C' ||
        c == '\r'

// Mention ranges of one text in a single linear pass, a huge draft would make the regex engine
// the hottest spot of every keystroke
internal fun mentionRanges(text: String): List<IntRange> {
    var out: MutableList<IntRange>? = null
    val n = text.length
    var i = 0
    while (i < n) {
        if (text[i] == '@') {
            var j = i + 1
            while (j < n && j - i <= 40 && !mentionStop(text[j])) j++
            // A lone '@' is not a mention, the token needs at least one char after it
            if (j > i + 1) {
                (out ?: ArrayList<IntRange>(4).also { out = it }).add(i until j)
                i = j
                continue
            }
        }
        i++
    }
    return out ?: emptyList()
}

// The mention token that covers the index, the walk stays inside the 40 char payload window so a
// huge single line draft never gets scanned back from end to start
internal fun mentionAt(text: String, index: Int): IntRange? {
    if (index < 0 || index >= text.length) return null
    // Removing the '@' itself removes the token it opens
    val at =
        if (text[index] == '@') index
        else {
            if (mentionStop(text[index])) return null
            val floor = maxOf(0, index - 39)
            var s = index
            while (s > floor && !mentionStop(text[s - 1])) s--
            if (s == 0 || text[s - 1] != '@') return null
            s - 1
        }
    var e = at + 1
    while (e < text.length && e - at <= 40 && !mentionStop(text[e])) e++
    // A lone '@' carries no payload and was never a mention
    if (e == at + 1) return null
    return at until e
}

private val MentionStyle =
    androidx.compose.ui.text.SpanStyle(
        color = b.ai.ui.theme.AccentBlue,
        background = b.ai.ui.theme.AccentBlueSoft,
        fontWeight = FontWeight.SemiBold,
    )

// Stateless transformation, one shared instance keeps the text field stable across recomposition.
// The last result is memoized because Compose filters the same text twice per frame. Text and
// result sit in one reference so a concurrent second text field can never read a mismatched pair
private object MentionVisual : androidx.compose.ui.text.input.VisualTransformation {

    @Volatile private var last: Pair<String, androidx.compose.ui.text.input.TransformedText>? = null

    override fun filter(text: androidx.compose.ui.text.AnnotatedString) = filterRaw(text.text)

    // Filter a plain string, tests reach this without building an annotated string first
    fun filterRaw(raw: String): androidx.compose.ui.text.input.TransformedText {
        val memo = last
        // Identity hits first: Compose hands the same String over twice per frame, and testing the
        // length up front keeps a huge draft from being compared char by char on every lookup
        if (memo != null && (memo.first === raw || memo.first == raw)) return memo.second
        val spans =
            mentionRanges(raw).map {
                androidx.compose.ui.text.AnnotatedString.Range(MentionStyle, it.first, it.last + 1)
            }
        // The annotated string keeps the source string, no char copy of a huge draft
        val out =
            androidx.compose.ui.text.input.TransformedText(
                androidx.compose.ui.text.AnnotatedString(raw, spans),
                androidx.compose.ui.text.input.OffsetMapping.Identity,
            )
        last = raw to out
        return out
    }
}

fun mentionVisual(): androidx.compose.ui.text.input.VisualTransformation = MentionVisual

fun atomicMentionDelete(old: String, new: String): String {
    if (old.length != new.length + 1) return new
    var i = 0
    while (i < new.length && old[i] == new[i]) i++
    // Only the token around the removed char can change, no need to rescan the whole draft
    val hit = mentionAt(old, i) ?: return new
    return old.removeRange(hit.first, hit.last + 1)
}