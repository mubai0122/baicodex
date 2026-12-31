/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.doc.md

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.emoji.Emojis
import b.ai.net.api.llm.text
import b.ai.net.search.agg.SearchHit
import b.ai.ui.glass.panel.chatGlassOn
import b.ai.ui.glass.panel.chatGlassSurface
import b.ai.ui.glass.panel.inlineCodeTint
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.CodeBgDark
import b.ai.ui.theme.CodeBlockBg
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.LocalAiFont
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.headWeight
import b.ai.ui.theme.inkOf
import b.ai.ui.theme.inkWeight
import b.ai.ui.theme.strongWeight
import kotlinx.coroutines.delay
import b.ai.ui.widget.kit.sheet.PathSheet
import b.ai.ui.widget.doc.chart.ChartView
import b.ai.ui.widget.doc.chart.FlowView
import b.ai.ui.widget.doc.chart.MindMapView
import b.ai.ui.widget.doc.chart.TimelineView
import b.ai.ui.widget.doc.story.StoryView
import b.ai.ui.widget.base.tap

private val CodeBg
    get() = if (DarkColors) CodeBgDark else CodeBlockBg

private sealed interface MdBlock {
    data class Code(val lang: String, val code: String) : MdBlock

    data class Head(val level: Int, val text: String) : MdBlock

    data class Bul(val level: Int, val text: String) : MdBlock

    data class Num(val level: Int, val num: Int, val text: String) : MdBlock

    data class Quote(val text: String) : MdBlock

    data class Para(val text: String) : MdBlock

    data class Table(val head: List<String>, val rows: List<List<String>>) : MdBlock

    data class Math(val tex: String) : MdBlock

    data class MindMap(val src: String) : MdBlock

    data class Story(val src: String) : MdBlock

    data class Chart(val src: String) : MdBlock

    data class Timeline(val src: String) : MdBlock

    data class Flow(val src: String) : MdBlock

    data object Rule : MdBlock
}

private fun parseMd(src: String): List<MdBlock> {
    val out = ArrayList<MdBlock>()
    val lines = src.replace("\r\n", "\n").split("\n")
    val buf = StringBuilder()
    fun flush() {
        if (buf.isNotBlank()) out.add(MdBlock.Para(buf.toString().trim()))
        buf.setLength(0)
    }
    val head = Regex("^(#{1,6})\\s+(.*)$")
    val bul = Regex("^(\\s*)[-*+]\\s+(.*)$")
    val num = Regex("^(\\s*)(\\d+)[.)]\\s+(.*)$")
    var i = 0
    while (i < lines.size) {
        val raw = lines[i]
        val t = raw.trim()

        val math =
            if (t.startsWith("\\[") || t.startsWith("$$")) MathKit.readBlock(lines, i) else null
        when {
            math != null -> {
                flush()
                out.add(MdBlock.Math(math.first))
                i = math.second
            }
            t.startsWith("```") -> {
                flush()
                val lang = t.removePrefix("```").trim().lowercase()
                val sb = StringBuilder()
                i++

                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    sb.append(lines[i]).append('\n')
                    i++
                }
                if (i < lines.size) i++
                val body = sb.toString().trimEnd('\n')

                when (lang) {
                    "mindmap",
                    "mind-map",
                    "mind_map" -> out.add(MdBlock.MindMap(body))
                    "story",
                    "novel",
                    "narrative" -> out.add(MdBlock.Story(body))
                    "chart",
                    "barchart",
                    "bar-chart",
                    "linechart",
                    "line-chart" -> out.add(MdBlock.Chart(body))

                    "timeline",
                    "time-line" -> out.add(MdBlock.Timeline(body))
                    "flow",
                    "flowchart",
                    "mermaid" -> out.add(MdBlock.Flow(body))
                    else -> out.add(MdBlock.Code(lang, body))
                }
            }
            t.isEmpty() -> {
                flush()
                i++
            }
            t == "---" || t == "***" || t == "___" -> {
                flush()
                out.add(MdBlock.Rule)
                i++
            }
            else -> {

                if (t.contains('|') && i + 1 < lines.size && isSepRow(lines[i + 1].trim())) {
                    flush()
                    val (block, next) = readTable(lines, i)
                    out.add(block)
                    i = next
                    continue
                }
                val h = head.find(t)
                val b = bul.find(raw)
                val o = num.find(raw)
                when {
                    h != null -> {
                        flush()
                        out.add(MdBlock.Head(h.groupValues[1].length, h.groupValues[2]))
                        i++
                    }
                    t.startsWith("> ") || t == ">" -> {
                        flush()
                        out.add(MdBlock.Quote(t.removePrefix(">").trim()))
                        i++
                    }
                    b != null -> {
                        flush()
                        out.add(MdBlock.Bul(b.groupValues[1].length / 2, b.groupValues[2]))
                        i++
                    }
                    o != null -> {
                        flush()
                        out.add(
                            MdBlock.Num(
                                o.groupValues[1].length / 2,
                                o.groupValues[2].toIntOrNull() ?: 1,
                                o.groupValues[3],
                            ),
                        )
                        i++
                    }
                    else -> {
                        if (buf.isNotEmpty()) buf.append('\n')
                        buf.append(t)
                        i++
                    }
                }
            }
        }
    }
    flush()
    return out
}

private fun isSepRow(t: String): Boolean {
    if (!t.contains('-')) return false
    if (!t.contains('|') && !t.contains(':')) return false
    val cells = splitRow(t)
    return cells.isNotEmpty() &&
        cells.all { c -> c.isNotEmpty() && c.all { it == '-' || it == ':' } }
}

private fun splitRow(t: String): List<String> {
    var s = t.trim()
    if (s.startsWith("|")) s = s.substring(1)
    if (s.endsWith("|")) s = s.dropLast(1)
    val out = ArrayList<String>()
    val sb = StringBuilder()
    var i = 0
    while (i < s.length) {
        val c = s[i]
        if (c == '\\' && i + 1 < s.length && s[i + 1] == '|') {
            sb.append('|')
            i += 2
            continue
        }
        if (c == '|') {
            out.add(sb.toString().trim())
            sb.setLength(0)
            i++
            continue
        }
        sb.append(c)
        i++
    }
    out.add(sb.toString().trim())
    return out
}

private fun readTable(lines: List<String>, start: Int): Pair<MdBlock.Table, Int> {
    val head = splitRow(lines[start].trim())
    val rows = ArrayList<List<String>>()
    var i = start + 2
    while (i < lines.size) {
        val r = lines[i].trim()
        if (r.isEmpty() || !r.contains('|')) break
        if (isSepRow(r)) {
            i++
            continue
        }
        rows.add(splitRow(r))
        i++
    }
    return MdBlock.Table(head, rows) to i
}

private val MdPathLink: TextLinkStyles
    get() =
        TextLinkStyles(
            style = SpanStyle(color = AccentBlue, textDecoration = TextDecoration.Underline),
        )

private fun isPathChar(c: Char): Boolean =
    c.isLetterOrDigit() ||
        c == '/' ||
        c == '.' ||
        c == '_' ||
        c == '-' ||
        c == '~' ||
        c == '+' ||
        c == '@' ||
        c == '#' ||
        c == '%'

private fun pathEnd(t: String, start: Int): Int {
    var i = start
    while (i < t.length && isPathChar(t[i])) i++

    while (
        i > start &&
            (t[i - 1] == '.' ||
                t[i - 1] == ',' ||
                t[i - 1] == ';' ||
                t[i - 1] == ':' ||
                t[i - 1] == ')' ||
                t[i - 1] == ']' ||
                t[i - 1] == '}' ||
                t[i - 1] == '!' ||
                t[i - 1] == '?')
    ) i--
    if (i - start < 6) return -1
    val p = t.substring(start, i)
    if (p.count { it == '/' } < 2) return -1
    val last = p.substringAfterLast('/')
    if (last.isEmpty() || !last.contains('.')) return -1
    return i
}

private fun AnnotatedString.Builder.appendPath(p: String, onPath: (String) -> Unit) {
    withLink(
        LinkAnnotation.Clickable(
            tag = p,
            styles = MdPathLink,
            linkInteractionListener = LinkInteractionListener { onPath(p) },
        ),
    ) {
        append(p)
    }
}

private fun AnnotatedString.Builder.appendPathChip(
    p: String,
    onPath: (String) -> Unit,
    sink: ChipSink,
) {
    val key = "mdpath_${sink.slots.size}"
    val label = chipLabel(p)
    sink.slots[key] = pathChipSlot(p, label, sink) { onPath(p) }
    appendInlineContent(key, alternateText = p)
}

private fun inlineMd(
    text: String,
    onPath: (String) -> Unit,
    strong: FontWeight,
    sink: ChipSink? = null,
    codeBg: Color = CodeBg,
): AnnotatedString = buildAnnotatedString {
    inlineAppend(text, onPath, strong, sink, codeBg = codeBg)
}

private val CITE_RE = Regex("""\[(\d{1,2})]""")

private fun AnnotatedString.Builder.inlineAppend(
    text: String,
    onPath: (String) -> Unit,
    strong: FontWeight,
    sink: ChipSink? = null,
    cites: Map<Int, SearchHit> = emptyMap(),
    codeBg: Color = CodeBg,
) {
    var i = 0
    val n = text.length
    while (i < n) {
        val c = text[i]

        if (c == '[' && sink != null && cites.isNotEmpty()) {
            val m = CITE_RE.matchAt(text, i)
            if (m != null) {
                val idx = m.groupValues[1].toIntOrNull()
                val hit = if (idx != null) cites[idx] else null
                if (hit != null && idx != null) {
                    val key = "mdcite_${sink.slots.size}"
                    sink.slots[key] = citeChipSlot(idx, hit, sink)
                    appendInlineContent(key, alternateText = "[$idx]")
                    i = m.range.last + 1
                    continue
                }
            }
        }

        if (c == '/') {
            val prev = if (i > 0) text[i - 1] else ' '
            if (!prev.isLetterOrDigit() && prev != ':' && prev != '/' && prev != '\\') {
                val end = pathEnd(text, i)
                if (end > i) {
                    val p = text.substring(i, end)

                    if (sink != null) appendPathChip(p, onPath, sink) else appendPath(p, onPath)
                    i = end
                    continue
                }
            }
        }
        if (c == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i) {
                val inner = text.substring(i + 1, end)

                val whole =
                    if (inner.startsWith("/") && pathEnd(inner, 0) == inner.length) inner else null
                if (whole != null) {
                    if (sink != null) {
                        appendPathChip(whole, onPath, sink)
                    } else {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = whole,
                                styles = MdPathLink,
                                linkInteractionListener = LinkInteractionListener { onPath(whole) },
                            ),
                        ) {
                            withStyle(
                                SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg),
                            ) {
                                append(whole)
                            }
                        }
                    }
                } else {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = codeBg)) {
                        append(inner)
                    }
                }
                i = end + 1
                continue
            }
        }
        if (c == '*' && i + 1 < n && text[i + 1] == '*') {
            val end = text.indexOf("**", i + 2)
            if (end > i) {
                withStyle(SpanStyle(fontWeight = strong)) { append(text.substring(i + 2, end)) }
                i = end + 2
                continue
            }
        }
        if (c == '*') {
            val end = text.indexOf('*', i + 1)
            if (end > i) {
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) {
                    append(text.substring(i + 1, end))
                }
                i = end + 1
                continue
            }
        }
        if (c == '[') {
            val close = text.indexOf(']', i + 1)
            if (close > i && close + 1 < n && text[close + 1] == '(') {
                val e2 = text.indexOf(')', close + 2)
                if (e2 > close) {
                    withStyle(SpanStyle(color = AccentBlue)) {
                        append(text.substring(i + 1, close))
                    }
                    i = e2 + 1
                    continue
                }
            }
        }
        append(c)
        i++
    }
}

private fun buildMathText(
    parts: List<MathKit.Seg>,
    bmps: List<android.graphics.Bitmap?>,
    onPath: (String) -> Unit,
    strong: FontWeight,
    sink: ChipSink? = null,
    cites: Map<Int, SearchHit> = emptyMap(),
    codeBg: Color = CodeBg,
): AnnotatedString = buildAnnotatedString {
    parts.forEachIndexed { idx, p ->
        when (p) {
            is MathKit.Seg.Txt -> inlineAppend(p.text, onPath, strong, sink, cites, codeBg)
            is MathKit.Seg.Tex ->
                if (bmps.getOrNull(idx) != null) {
                    appendInlineContent("mdmath_$idx", alternateText = p.tex)
                } else {

                    append("$" + p.tex + "$")
                }
        }
    }
}

@Composable
private fun CodeBlock(b: MdBlock.Code) {
    val ctx = LocalContext.current
    var done by remember(b.code) { mutableStateOf(false) }

    val kind = remember(b.lang) { previewKind(b.lang) }
    var preview by remember(b.code) { mutableStateOf(false) }
    var full by remember(b.code) { mutableStateOf(false) }
    if (done) {
        androidx.compose.runtime.LaunchedEffect(b.code) {
            kotlinx.coroutines.delay(2000)
            done = false
        }
    }

    Column(Modifier.fillMaxWidth().chatGlassSurface(10.dp, CodeBg)) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(b.lang.ifBlank { "code" }, fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))

            if (kind != null) {
                MdChip(
                    text = stringResource(if (preview) R.string.md_code else R.string.md_preview),
                    color = if (preview) AccentBlue else TextPrimary,
                ) {
                    preview = !preview
                }
                Spacer(Modifier.width(4.dp))

                if (preview) {
                    MdChip(text = stringResource(R.string.md_fullscreen), color = TextPrimary) {
                        full = true
                    }
                    Spacer(Modifier.width(4.dp))
                }
            }
            MdChip(
                text =
                    if (done) stringResource(R.string.md_copied)
                    else stringResource(R.string.md_copy),
                color = if (done) OkGreen else TextPrimary,
            ) {
                mdCopy(ctx, b.code)
                done = true
            }
        }
        if (preview && kind != null) {

            WebPreview(
                b.code,
                kind,
                Modifier.fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 8.dp),
            )
        } else {
            Text(
                b.code,
                fontFamily = FontFamily.Monospace,
                fontSize = Cfg.mdCode.sp,
                color = TextPrimary,
                modifier =
                    Modifier.fillMaxWidth()
                        .padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 10.dp),
            )
        }
    }

    if (full && kind != null) PreviewFullscreen(b.code, kind, onClose = { full = false })
}

@Composable
private fun MdChip(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier.liquidBg(RoundedCornerShape(6.dp))
            .tap { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        Text(text, fontSize = 10.sp, color = color)
    }
}

private fun mdCopy(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("bai", text))
}

private class MdInlineOut(
    val text: AnnotatedString,
    val inline: Map<String, InlineTextContent>,
)

@Composable
private fun mdInlineOut(
    text: String,
    onPath: (String) -> Unit,
    strong: FontWeight,
    cites: Map<Int, SearchHit> = emptyMap(),
): MdInlineOut {

    val cb = rememberUpdatedState(onPath)
    val chip = Cfg.fileChip
    val meter = rememberTextMeasurer()
    val density = LocalDensity.current

    val aiFont = LocalAiFont.current
    val chipStyle = remember(aiFont) { chipStyleOf(aiFont) }

    val codeBg = inlineCodeTint(CodeBg, chatGlassOn())
    return remember(text, chip, density, meter, strong, cites, chipStyle, codeBg) {
        if (!chip && cites.isEmpty()) {
            MdInlineOut(inlineMd(text, { p -> cb.value(p) }, strong, codeBg = codeBg), emptyMap())
        } else {

            val sink = ChipSink(meter, density, chipStyle)
            val body = buildAnnotatedString {
                inlineAppend(text, { p -> cb.value(p) }, strong, sink, cites, codeBg)
            }
            MdInlineOut(body, sink.slots)
        }
    }
}

private const val MD_STREAM_MS = 48L

private const val MD_CURSOR = "▍"

@Composable
private fun mdThrottled(src: String): String {
    var shown by remember { mutableStateOf(src) }
    val stamp = remember { longArrayOf(0L) }
    LaunchedEffect(src) {
        val wait = MD_STREAM_MS - (System.currentTimeMillis() - stamp[0])
        if (wait > 0) delay(wait)
        stamp[0] = System.currentTimeMillis()
        shown = src
    }
    return shown
}

@Composable
fun MdText(
    src: String,
    color: Color? = null,
    size: TextUnit? = null,
    flush: Boolean = false,
    streaming: Boolean = false,
    cites: Map<Int, SearchHit> = emptyMap(),
) {

    val display = if (streaming) mdThrottled(src) else src

    val body = if (streaming) display + MD_CURSOR else display
    val blocks = remember(body) { parseMd(body) }

    var openPath by remember { mutableStateOf<String?>(null) }
    val hitPath: (String) -> Unit = remember { { p -> openPath = p } }
    val fs = size ?: Cfg.mdFont.sp
    val lh = (fs.value * Cfg.mdLine / 100f).sp

    val ff = LocalAiFont.current

    val ink = color ?: inkOf()
    Column(
        verticalArrangement = Arrangement.spacedBy(Cfg.mdGap.dp),
        modifier =
            if (flush) Modifier
            else Modifier.padding(horizontal = (Cfg.mdPad + Cfg.globalIndent).dp),
    ) {
        blocks.forEach { b ->
            when (b) {
                is MdBlock.Code -> CodeBlock(b)

                is MdBlock.Head ->
                    RichLine(
                        b.text,
                        size =
                            when (b.level) {
                                1 -> (fs.value * 1.31f).sp
                                2 -> (fs.value * 1.19f).sp
                                else -> (fs.value * 1.08f).sp
                            },
                        color = ink,
                        lineHeight = (fs.value * 1.69f).sp,
                        weight = headWeight(),
                        ff = ff,
                        onPath = hitPath,
                        cites = cites,
                    )
                is MdBlock.Bul ->
                    Row(Modifier.padding(start = (b.level * Cfg.mdIndent).dp)) {
                        Text("•", fontSize = fs, color = TextSecondary, fontFamily = ff)
                        Spacer(Modifier.width(6.dp))
                        RichLine(
                            b.text,
                            size = fs,
                            color = ink,
                            lineHeight = lh,
                            ff = ff,
                            onPath = hitPath,
                            cites = cites,
                        )
                    }
                is MdBlock.Num ->
                    Row(Modifier.padding(start = (b.level * Cfg.mdIndent).dp)) {
                        Text("${b.num}.", fontSize = fs, color = TextSecondary, fontFamily = ff)
                        Spacer(Modifier.width(6.dp))
                        RichLine(
                            b.text,
                            size = fs,
                            color = ink,
                            lineHeight = lh,
                            ff = ff,
                            onPath = hitPath,
                            cites = cites,
                        )
                    }
                is MdBlock.Quote ->
                    Row(
                        Modifier.fillMaxWidth()
                            .chatGlassSurface(8.dp, CodeBg)
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                    ) {
                        RichLine(
                            b.text,
                            size = fs,
                            color = TextSecondary,
                            lineHeight = lh,
                            ff = ff,
                            onPath = hitPath,
                            cites = cites,
                        )
                    }
                is MdBlock.Rule ->
                    Box(
                        Modifier.fillMaxWidth()
                            .padding(vertical = 2.dp)
                            .background(TextSecondary.copy(alpha = 0.25f), RoundedCornerShape(1.dp))
                            .padding(top = 0.5.dp),
                    )
                is MdBlock.Table -> TableBlock(b, ink, fs, lh, ff, hitPath, cites)

                is MdBlock.Math -> MathBlock(b.tex, fs, ink)

                is MdBlock.MindMap -> MindMapView(b.src, ink)

                is MdBlock.Story -> StoryView(b.src, ink)

                is MdBlock.Chart -> ChartView(b.src, ink)

                is MdBlock.Timeline -> TimelineView(b.src, ink)

                is MdBlock.Flow -> FlowView(b.src, ink)
                is MdBlock.Para ->
                    RichLine(
                        b.text,
                        size = fs,
                        color = ink,
                        lineHeight = lh,
                        ff = ff,
                        onPath = hitPath,
                        cites = cites,
                    )
            }
        }
    }

    openPath?.let { p -> PathSheet(p) { openPath = null } }
}

@Composable
private fun TableBlock(
    b: MdBlock.Table,
    color: Color,
    fs: TextUnit,
    lh: TextUnit,
    ff: FontFamily,
    onPath: (String) -> Unit,
    cites: Map<Int, SearchHit> = emptyMap(),
) {
    val cols = maxOf(b.head.size, b.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    val meter = rememberTextMeasurer()
    val density = LocalDensity.current
    val cellStyle = TextStyle(fontSize = fs, lineHeight = lh, fontFamily = ff)
    val minW = 44.dp
    val maxW = 240.dp
    val padW = 8.dp
    val widths =
        (0 until cols).map { c ->
            val cells =
                listOf(b.head.getOrNull(c).orEmpty()) + b.rows.map { it.getOrNull(c).orEmpty() }

            val px =
                cells.maxOfOrNull { t ->
                    meter
                        .measure(text = AnnotatedString(t), style = cellStyle, maxLines = 1)
                        .size
                        .width
                } ?: 0
            (with(density) { px.toDp() } + padW).coerceIn(minW, maxW)
        }
    Box(
        Modifier.fillMaxWidth().chatGlassSurface(8.dp, CodeBg.copy(alpha = 0.5f)).padding(6.dp),
    ) {
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Column {
                Row(
                    Modifier.background(
                        TextSecondary.copy(alpha = 0.12f),
                        RoundedCornerShape(4.dp),
                    ),
                ) {
                    for (c in 0 until cols) TableCell(
                        b.head.getOrNull(c).orEmpty(),
                        widths[c],
                        fs,
                        lh,
                        ff,
                        color,
                        true,
                        onPath,
                        cites,
                    )
                }
                b.rows.forEach { r ->
                    Row {
                        for (c in 0 until cols) TableCell(
                            r.getOrNull(c).orEmpty(),
                            widths[c],
                            fs,
                            lh,
                            ff,
                            color,
                            false,
                            onPath,
                            cites,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TableCell(
    text: String,
    w: Dp,
    fs: TextUnit,
    lh: TextUnit,
    ff: FontFamily,
    color: Color,
    head: Boolean,
    onPath: (String) -> Unit,
    cites: Map<Int, SearchHit> = emptyMap(),
) {
    Box(Modifier.width(w).padding(horizontal = 4.dp, vertical = 3.dp)) {
        if (head) {
            val io = mdInlineOut(text, onPath, strongWeight(), cites)
            Text(
                io.text,
                fontSize = fs,
                color = color,
                lineHeight = lh,
                fontWeight = headWeight(),
                fontFamily = ff,
                inlineContent = io.inline,
            )
        } else {
            RichLine(
                text,
                size = fs,
                color = color,
                lineHeight = lh,
                ff = ff,
                onPath = onPath,
                cites = cites,
            )
        }
    }
}

@Composable
private fun RichLine(
    text: String,
    size: TextUnit,
    color: Color = TextPrimary,
    lineHeight: TextUnit = 20.sp,
    weight: FontWeight? = null,
    ff: FontFamily = FontFamily.Default,
    onPath: (String) -> Unit = {},
    cites: Map<Int, SearchHit> = emptyMap(),
) {

    val bodyW = weight ?: inkWeight()
    val strongW = strongWeight()

    val ctx = LocalContext.current
    val density = LocalDensity.current

    val meter = rememberTextMeasurer()
    val mathLine =
        remember(text, size, color) {
            if (Cfg.mdMath == MathKit.OFF) {
                null
            } else {
                val parts = MathKit.splitInline(text)
                if (parts.none { it is MathKit.Seg.Tex }) {
                    null
                } else {
                    val px = with(density) { size.toPx() }
                    val argb = color.toArgb()

                    val bmps = parts.map { p ->
                        if (p is MathKit.Seg.Tex) MathKit.bitmap(ctx, p.tex, px, argb) else null
                    }
                    parts to bmps
                }
            }
        }
    if (mathLine != null) {
        val chip = Cfg.fileChip

        val needSink = chip || cites.isNotEmpty()

        val aiFont = LocalAiFont.current
        val chipStyle = remember(aiFont) { chipStyleOf(aiFont) }

        val codeBg = inlineCodeTint(CodeBg, chatGlassOn())
        val out =
            remember(mathLine, chip, cites, chipStyle, density, codeBg) {
                val sink = if (needSink) ChipSink(meter, density, chipStyle) else null
                MdInlineOut(
                    buildMathText(
                        mathLine.first,
                        mathLine.second,
                        onPath,
                        strongW,
                        sink,
                        cites,
                        codeBg,
                    ),
                    sink?.slots ?: emptyMap(),
                )
            }
        val ic =
            remember(mathLine, out) {
                val m = HashMap<String, InlineTextContent>()
                mathLine.first.forEachIndexed { idx, p ->
                    val b = mathLine.second.getOrNull(idx)
                    if (p is MathKit.Seg.Tex && b != null) {

                        val w = with(density) { b.width.toSp() }
                        val h = with(density) { b.height.toSp() }
                        m["mdmath_$idx"] =
                            InlineTextContent(Placeholder(w, h, PlaceholderVerticalAlign.Center)) {
                                Image(
                                    bitmap = b.asImageBitmap(),
                                    contentDescription = null,
                                    contentScale = ContentScale.Fit,
                                )
                            }
                    }
                }
                m.putAll(out.inline)
                m
            }
        Text(
            out.text,
            fontSize = size,
            color = color,
            lineHeight = lineHeight,
            fontWeight = bodyW,
            fontFamily = ff,
            inlineContent = ic,
        )
        return
    }
    val segs = remember(text) { Emojis.split(text) }
    if (segs.size == 1 && segs[0] is Emojis.Seg.Txt) {
        val io = mdInlineOut(text, onPath, strongW, cites)
        Text(
            io.text,
            fontSize = size,
            color = color,
            lineHeight = lineHeight,
            fontWeight = bodyW,
            fontFamily = ff,
            inlineContent = io.inline,
        )
        return
    }

    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        segs.forEach { s ->
            when (s) {
                is Emojis.Seg.Txt ->
                    if (s.text.isNotEmpty()) {
                        val io = mdInlineOut(s.text, onPath, strongW, cites)
                        Text(
                            io.text,
                            fontSize = size,
                            color = color,
                            lineHeight = lineHeight,
                            fontWeight = bodyW,
                            fontFamily = ff,
                            inlineContent = io.inline,
                        )
                    }
                is Emojis.Seg.Pic -> EmojiView(s.item, size)
            }
        }
    }
}

@Composable
private fun EmojiView(item: Emojis.Item, size: TextUnit) {
    val d = (size.value * 1.5f).dp
    if (item.file.isNotBlank()) {
        val bmp =
            remember(item.file) {
                runCatching { android.graphics.BitmapFactory.decodeFile(item.file) }.getOrNull()
            }
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(d),
            )
            return
        }
    }
    Text(item.emoji.ifBlank { "" }, fontSize = size, color = TextPrimary)
}
