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

package b.ai.ui.widget
import b.ai.ui.glass.liquidBg
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.emoji.Emojis
import b.ai.net.api.llm.text
import b.ai.ui.theme.LocalAiFont

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.Placeholder
import androidx.compose.ui.text.PlaceholderVerticalAlign
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.appendInlineContent
import androidx.compose.foundation.text.InlineTextContent
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.LinkInteractionListener
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.headWeight
import b.ai.ui.theme.inkOf
import b.ai.ui.theme.inkWeight
import b.ai.ui.theme.strongWeight
import androidx.compose.ui.res.stringResource
import b.ai.R
import b.ai.net.search.SearchHit
import b.ai.ui.theme.CodeBlockBg
import b.ai.ui.theme.CodeBgDark

//代码块底色：深色模式下不能还是浅灰，否则整块糊成一片
private val CodeBg get() = if (DarkColors) CodeBgDark else CodeBlockBg

/**Markdown 的一个块：标题 / 段落 / 列表 / 引用 / 代码 / 分割线 */
private sealed interface MdBlock {
    data class Code(val lang: String, val code: String) : MdBlock
    data class Head(val level: Int, val text: String) : MdBlock
    data class Bul(val level: Int, val text: String) : MdBlock
    data class Num(val level: Int, val num: Int, val text: String) : MdBlock
    data class Quote(val text: String) : MdBlock
    data class Para(val text: String) : MdBlock
    /**表格：head 是表头单元格，rows 是数据行（行内长度不齐时按最长的列数补空） */
    data class Table(val head: List<String>, val rows: List<List<String>>) : MdBlock
    /**数学公式块：tex 是 LaTeX 源码（不含分隔符），渲染引擎由设置项决定 */
    data class Math(val tex: String) : MdBlock
    /**Mind map block: src is the raw fenced body, parsed by MindMapView */
    data class MindMap(val src: String) : MdBlock
    /**Story block: dialogue plus narration, parsed by StoryParse and drawn by StoryView */
    data class Story(val src: String) : MdBlock
    /**Bar or line chart block, parsed by ChartParse and drawn by ChartView */
    data class Chart(val src: String) : MdBlock
    /**Vertical timeline block, parsed by ChartParse and drawn by TimelineView */
    data class Timeline(val src: String) : MdBlock
    /**Flow chart block, parsed by ChartParse and drawn by FlowView */
    data class Flow(val src: String) : MdBlock
    data object Rule : MdBlock
} //Markdown块类型

/**把文本切成块：只认代码块、标题、列表、引用、分割线，其余按段落合并 */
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
        //块级公式要优先吃掉：它可能横跨多行，落进段落兜底就永远拼不回来了
        val math = if (t.startsWith("\\[") || t.startsWith("$$")) MathKit.readBlock(lines, i) else null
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
                //Unclosed fence (streaming) consumes the rest of the buffer; the index
                //is clamped so it never runs past the line list.
                while (i < lines.size && !lines[i].trim().startsWith("```")) {
                    sb.append(lines[i]).append('\n')
                    i++
                }
                if (i < lines.size) i++ //skip the closing fence only when it exists
                val body = sb.toString().trimEnd('\n')
                // Diagram fences are rendered as graphics instead of code blocks. The
                // alias list keeps both mermaid spellings and the shorter form working.
                when (lang) {
                    "mindmap", "mind-map", "mind_map" -> out.add(MdBlock.MindMap(body))
                    "story", "novel", "narrative" -> out.add(MdBlock.Story(body))
                    "chart", "barchart", "bar-chart", "linechart", "line-chart" ->
                        out.add(MdBlock.Chart(body))

                    "timeline", "time-line" -> out.add(MdBlock.Timeline(body))
                    "flow", "flowchart", "mermaid" -> out.add(MdBlock.Flow(body))
                    else -> out.add(MdBlock.Code(lang, body))
                }//when lang
            }//fence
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
                //表格：本行有竖线且下一行是 |---|---| 分隔行时整块吃下来，不能落进段落兜底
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
                        out.add(MdBlock.Num(o.groupValues[1].length / 2, o.groupValues[2].toIntOrNull() ?: 1, o.groupValues[3]))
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
} //切块

/**表格分隔行：形如 | --- | :--: | ---: |，只允许 - : | 与空白 */
private fun isSepRow(t: String): Boolean {
    if (!t.contains('-')) return false
    if (!t.contains('|') && !t.contains(':')) return false
    val cells = splitRow(t)
    return cells.isNotEmpty() && cells.all { c -> c.isNotEmpty() && c.all { it == '-' || it == ':' } }
} //表格分隔行

/**按竖线切单元格：首尾的 | 不算空列，\| 是字面竖线不算分隔 */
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
} //切单元格

/**读一张表：返回 (块, 下一行下标)；表头 + 分隔行 + 连续的数据行 */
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
} //读表格块

/**正文里的绝对路径：点击后弹「打开方式」面板，样式统一蓝色下划线 */
private val MdPathLink: TextLinkStyles
    //get() 而不是顶层常量：AccentBlue 跟随深浅色，写死会在切主题后留下旧色
    get() = TextLinkStyles(
        style = SpanStyle(color = AccentBlue, textDecoration = TextDecoration.Underline)
    )

/**路径字符集：字母数字（含中文）、分隔符与常见文件名字符；标点一律截断 */
private fun isPathChar(c: Char): Boolean =
    c.isLetterOrDigit() || c == '/' || c == '.' || c == '_' || c == '-' ||
        c == '~' || c == '+' || c == '@' || c == '#' || c == '%'

/**
 * 从 start 处识别一段绝对路径，返回结束下标（不含）；不像路径时返回 -1。
 * 只认「绝对路径 + 至少两段 + 末段带扩展名」，避免把 a/b、日期、分数误判成路径。
 */
private fun pathEnd(t: String, start: Int): Int {
    var i = start
    while (i < t.length && isPathChar(t[i])) i++
    //尾部标点属于句子，不属于路径
    while (i > start && (t[i - 1] == '.' || t[i - 1] == ',' || t[i - 1] == ';' || t[i - 1] == ':' ||
            t[i - 1] == ')' || t[i - 1] == ']' || t[i - 1] == '}' || t[i - 1] == '!' || t[i - 1] == '?')
    ) i--
    if (i - start < 6) return -1
    val p = t.substring(start, i)
    if (p.count { it == '/' } < 2) return -1
    val last = p.substringAfterLast('/')
    if (last.isEmpty() || !last.contains('.')) return -1
    return i
} //路径边界

/**把一个已确认的路径追加成可点击链接：tag 用路径本身 */
private fun AnnotatedString.Builder.appendPath(p: String, onPath: (String) -> Unit) {
    withLink(
        LinkAnnotation.Clickable(
            tag = p,
            styles = MdPathLink,
            linkInteractionListener = LinkInteractionListener { onPath(p) }
        )
    ) { append(p) }
} //追加路径链接

/**
 * 把一个已确认的路径追加成「图标 + 文件名」小卡片。
 * 卡片宽度必须在这里实测好：InlineTextContent 的占位尺寸无法自适应，给错就是裁字或留空。
 */
private fun AnnotatedString.Builder.appendPathChip(p: String, onPath: (String) -> Unit, sink: ChipSink) {
    val key = "mdpath_${sink.slots.size}"
    val label = chipLabel(p)
    sink.slots[key] = pathChipSlot(p, label, sink) { onPath(p) }
    appendInlineContent(key, alternateText = p)
} //追加路径卡片

/**行内样式：`代码`、**粗**、*斜*、[文字](链接)、绝对路径，其余原样 */
private fun inlineMd(text: String, onPath: (String) -> Unit, strong: FontWeight, sink: ChipSink? = null): AnnotatedString =
    buildAnnotatedString { inlineAppend(text, onPath, strong, sink) }

/** Citation token written by the model: `[3]` */
private val CITE_RE = Regex("""\[(\d{1,2})]""")

/**行内样式本体：单独拎出来，好让「文本段 + 公式段」混排时能复用同一套样式规则 */
private fun AnnotatedString.Builder.inlineAppend(
    text: String,
    onPath: (String) -> Unit,
    strong: FontWeight,
    sink: ChipSink? = null,
    cites: Map<Int, SearchHit> = emptyMap()
) {
    var i = 0
    val n = text.length
    while (i < n) {
        val c = text[i]
        // Citation markers: [n] becomes a source chip when that number is in the reply cite map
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
        //绝对路径优先：前面不能紧贴字母数字或冒号，否则是 URL / 相对路径 / 除法
        if (c == '/') {
            val prev = if (i > 0) text[i - 1] else ' '
            if (!prev.isLetterOrDigit() && prev != ':' && prev != '/' && prev != '\\') {
                val end = pathEnd(text, i)
                if (end > i) {
                    val p = text.substring(i, end)
                    //卡片模式与蓝字模式在这里分叉：两种都对同一个 onPath 回调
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
                //反引号里整体就是一个路径时同样给链接：AI 习惯把路径包在行内代码里
                val whole = if (inner.startsWith("/") && pathEnd(inner, 0) == inner.length) inner else null
                if (whole != null) {
                    if (sink != null) {
                        appendPathChip(whole, onPath, sink)
                    } else {
                        withLink(
                            LinkAnnotation.Clickable(
                                tag = whole,
                                styles = MdPathLink,
                                linkInteractionListener = LinkInteractionListener { onPath(whole) }
                            )
                        ) {
                            withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = CodeBg)) { append(whole) }
                        }
                    }
                } else {
                    withStyle(SpanStyle(fontFamily = FontFamily.Monospace, background = CodeBg)) { append(inner) }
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
                withStyle(SpanStyle(fontStyle = FontStyle.Italic)) { append(text.substring(i + 1, end)) }
                i = end + 1
                continue
            }
        }
        if (c == '[') {
            val close = text.indexOf(']', i + 1)
            if (close > i && close + 1 < n && text[close + 1] == '(') {
                val e2 = text.indexOf(')', close + 2)
                if (e2 > close) {
                    withStyle(SpanStyle(color = AccentBlue)) { append(text.substring(i + 1, close)) }
                    i = e2 + 1
                    continue
                }
            }
        }
        append(c)
        i++
    }
} //行内样式体

/**
 * 把「文本段 / 公式段」拼成一条 AnnotatedString：
 * 公式段用 appendInlineContent 占位，真正的位图由调用方通过 inlineContent 塞进来 ——
 * 这样公式能和文字同行共排、跟着换行，而不是像块级那样另起一行。
 */
private fun buildMathText(
    parts: List<MathKit.Seg>,
    bmps: List<android.graphics.Bitmap?>,
    onPath: (String) -> Unit,
    strong: FontWeight,
    sink: ChipSink? = null,
    cites: Map<Int, SearchHit> = emptyMap()
): AnnotatedString =
    buildAnnotatedString {
        parts.forEachIndexed { idx, p ->
            when (p) {
                is MathKit.Seg.Txt -> inlineAppend(p.text, onPath, strong, sink, cites)
                is MathKit.Seg.Tex ->
                    if (bmps.getOrNull(idx) != null) {
                        appendInlineContent("mdmath_$idx", alternateText = p.tex)
                    } else {
                        //位图渲染失败（命令不支持）：原样显示 $tex$，至少信息不丢
                        append("$" + p.tex + "$")
                    }
            }
        }
    } //拼行内公式文本

/**
 * 代码块：语言标签 + 复制 / 预览切换（svg、html 可预览）+ 预览全屏。
 * 预览高度由 [WebPreview] 按内容实测自适应（夹在 min/max 之间），短图不留白、长图不撑墙。
 */
@Composable
private fun CodeBlock(b: MdBlock.Code) {
    val ctx = LocalContext.current
    var done by remember(b.code) { mutableStateOf(false) }
    //能不能预览：svg / html 才出现「预览」按钮，其余语言保持原样
    val kind = remember(b.lang) { previewKind(b.lang) }
    var preview by remember(b.code) { mutableStateOf(false) }
    var full by remember(b.code) { mutableStateOf(false) }
    if (done) {
        androidx.compose.runtime.LaunchedEffect(b.code) {
            kotlinx.coroutines.delay(2000)
            done = false
        }
    }
    Column(Modifier.fillMaxWidth().background(CodeBg, RoundedCornerShape(10.dp))) {
        Row(
            Modifier.fillMaxWidth().padding(start = 10.dp, end = 6.dp, top = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(b.lang.ifBlank { "code" }, fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.weight(1f))
            //代码 / 预览 切换
            if (kind != null) {
                MdChip(
                    text = stringResource(if (preview) R.string.md_code else R.string.md_preview),
                    color = if (preview) AccentBlue else TextPrimary
                ) { preview = !preview }
                Spacer(Modifier.width(4.dp))
                //全屏只在预览态出现：代码态全屏没有意义
                if (preview) {
                    MdChip(text = stringResource(R.string.md_fullscreen), color = TextPrimary) { full = true }
                    Spacer(Modifier.width(4.dp))
                }
            }
            MdChip(
                text = if (done) stringResource(R.string.md_copied) else stringResource(R.string.md_copy),
                color = if (done) OkGreen else TextPrimary
            ) {
                mdCopy(ctx, b.code)
                done = true
            }
        }
        if (preview && kind != null) {
            //预览区：透明底 + 高度自适应（WebPreview 内部按内容实测，不再写死 240dp）
            WebPreview(
                b.code,
                kind,
                Modifier
                    .fillMaxWidth()
                    .padding(start = 6.dp, end = 6.dp, top = 4.dp, bottom = 8.dp)
            )
        } else {
            Text(
                b.code,
                fontFamily = FontFamily.Monospace,
                fontSize = Cfg.mdCode.sp, //代码块字号可配，默认 12sp
                color = TextPrimary,
                modifier = Modifier.fillMaxWidth().padding(start = 10.dp, end = 10.dp, top = 4.dp, bottom = 10.dp)
            )
        }
    }
    //全屏预览另开窗口：不受气泡宽度与圆角影响
    if (full && kind != null) PreviewFullscreen(b.code, kind, onClose = { full = false })
} //代码块 + 复制 + 预览

/** 代码块头部的小胶囊按钮：复制 / 预览 / 全屏共用一套样式 */
@Composable
private fun MdChip(text: String, color: Color, onClick: () -> Unit) {
    Box(
        Modifier
            .liquidBg(RoundedCornerShape(6.dp))
            .tap { onClick() }
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(text, fontSize = 10.sp, color = color)
    }
} //代码块小按钮

/**剪贴板：Markdown 组件自带一份，避免依赖页面的私有函数 */
private fun mdCopy(ctx: Context, text: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText("bai", text))
}

/** 行内解析结果：文字本体 + 槽位内容（卡片模式下的文件卡片），关掉卡片时槽位为空 */
private class MdInlineOut(
    val text: AnnotatedString,
    val inline: Map<String, InlineTextContent>
)

/**
 * 行内解析结果按文本缓存：滚动时这些块会反复重组，每次重建 AnnotatedString 就是白烧帧预算。
 * 卡片模式开启时额外产出一份槽位表，调用方把它交给 Text(inlineContent = ...)。
 * [cites] 是这条回复里 [n] 角标的映射，非空时角标也走同一张槽位表，所以即使关了文件卡片
 * 也得建 sink，否则角标无处安放。
 */
@Composable
private fun mdInlineOut(
    text: String,
    onPath: (String) -> Unit,
    strong: FontWeight,
    cites: Map<Int, SearchHit> = emptyMap()
): MdInlineOut {
    //回调每次组合都是新实例，用 rememberUpdatedState 让缓存的结果始终打到最新的展开逻辑
    val cb = rememberUpdatedState(onPath)
    val chip = Cfg.fileChip
    val meter = rememberTextMeasurer()
    val density = LocalDensity.current
    // Ambient text style: the chip Text merges against it, so the measuring pass must too
    val aiFont = LocalAiFont.current
    val chipStyle = remember(aiFont) { chipStyleOf(aiFont) }
    return remember(text, chip, density, meter, strong, cites, chipStyle) {
        if (!chip && cites.isEmpty()) {
            MdInlineOut(inlineMd(text, { p -> cb.value(p) }, strong), emptyMap())
        } else {
            //每次解析新建 sink：槽位 id 从 0 数起，复用旧 sink 会留下上一次的脏槽位
            val sink = ChipSink(meter, density, chipStyle)
            val body = buildAnnotatedString { inlineAppend(text, { p -> cb.value(p) }, strong, sink, cites) }
            MdInlineOut(body, sink.slots)
        }
    }
}

/** Streaming re-parse interval in ms; one token every 20ms must not rebuild the block tree. */
private const val MD_STREAM_MS = 48L

/** Block cursor appended while the answer is still streaming. */
private const val MD_CURSOR = "▍"

/**
 * Leading + trailing throttle for streaming text.
 * The first update after a quiet period goes through immediately, later ones are paced to
 * [MD_STREAM_MS]; a pending update is never dropped because the effect re-runs on each change.
 */
@Composable
private fun mdThrottled(src: String): String {
    var shown by remember { mutableStateOf(src) }
    val stamp = remember { longArrayOf(0L) }
    LaunchedEffect(src) {
        val wait = MD_STREAM_MS - (System.currentTimeMillis() - stamp[0])
        if (wait > 0) delay(wait)
        stamp[0] = System.currentTimeMillis()
        shown = src
    }//LaunchedEffect src
    return shown
}//mdThrottled

/**
 * Markdown 正文渲染：块级排版 + 行内样式，代码块自带复制按钮。
 * 字号 / 行距 / 块间距 / 列表缩进 / 左右内边距都可配（设置 → 外观 → Markdown 显示）；
 * size 传 null 时跟随配置里的正文字号，显式传值（如悬浮窗、计划面板）则以传值为准。
 * color 传 null 时跟随配置里的 AI 正文颜色，显式传值（错误回复的红字）则以传值为准。
 * streaming = true throttles re-parsing to one pass per MD_STREAM_MS and appends a block cursor.
 */
@Composable
fun MdText(
    src: String,
    color: Color? = null,
    size: TextUnit? = null,
    flush: Boolean = false,
    streaming: Boolean = false,
    cites: Map<Int, SearchHit> = emptyMap()
) {
    //Throttled source: the tree is re-parsed at most once per MD_STREAM_MS while streaming
    val display = if (streaming) mdThrottled(src) else src
    //Cursor is appended to the raw text so it flows inline with the last paragraph
    val body = if (streaming) display + MD_CURSOR else display
    val blocks = remember(body) { parseMd(body) }
    //点中路径后打开的面板：状态跟着这条消息走，弹窗内容由 PathSheet 自己渲染
    var openPath by remember { mutableStateOf<String?>(null) }
    val hitPath: (String) -> Unit = remember { { p -> openPath = p } }
    val fs = size ?: Cfg.mdFont.sp //正文字号：默认读配置
    val lh = (fs.value * Cfg.mdLine / 100f).sp //行距：按配置的百分比乘字高
    //AI 回复专属字体：设置里没单独挑就跟随全局字体（LocalAiFont 的默认值就是它）
    val ff = LocalAiFont.current
    //Body ink and weight come from the appearance settings, so one switch restyles every block
    val ink = color ?: inkOf()
    Column(
        verticalArrangement = Arrangement.spacedBy(Cfg.mdGap.dp),
        //左右内边距 = Markdown 自己的 + 全局缩进；
        //flush = true 时（无卡片聊天样式）两者都不加，正文与思考块同一条左边线贴边排
        modifier = if (flush) Modifier else Modifier.padding(horizontal = (Cfg.mdPad + Cfg.globalIndent).dp)
    ) {
        blocks.forEach { b ->
            when (b) {
                is MdBlock.Code -> CodeBlock(b)
                //标题跟着正文字号等比缩放，不再是写死的 17 / 15.5 / 14
                is MdBlock.Head -> RichLine(
                    b.text,
                    size = when (b.level) {
                        1 -> (fs.value * 1.31f).sp
                        2 -> (fs.value * 1.19f).sp
                        else -> (fs.value * 1.08f).sp
                    },
                    color = ink,
                    lineHeight = (fs.value * 1.69f).sp,
                    weight = headWeight(),
                    ff = ff,
                    onPath = hitPath,
                    cites = cites
                )
                is MdBlock.Bul -> Row(Modifier.padding(start = (b.level * Cfg.mdIndent).dp)) {
                    Text("•", fontSize = fs, color = TextSecondary, fontFamily = ff)
                    Spacer(Modifier.width(6.dp))
                    RichLine(b.text, size = fs, color = ink, lineHeight = lh, ff = ff, onPath = hitPath, cites = cites)
                }
                is MdBlock.Num -> Row(Modifier.padding(start = (b.level * Cfg.mdIndent).dp)) {
                    Text("${b.num}.", fontSize = fs, color = TextSecondary, fontFamily = ff)
                    Spacer(Modifier.width(6.dp))
                    RichLine(b.text, size = fs, color = ink, lineHeight = lh, ff = ff, onPath = hitPath, cites = cites)
                }
                is MdBlock.Quote -> Row(
                    Modifier
                        .fillMaxWidth()
                        .background(CodeBg, RoundedCornerShape(8.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                ) {
                    RichLine(b.text, size = fs, color = TextSecondary, lineHeight = lh, ff = ff, onPath = hitPath, cites = cites)
                }
                is MdBlock.Rule -> Box(
                    Modifier
                        .fillMaxWidth()
                        .padding(vertical = 2.dp)
                        .background(TextSecondary.copy(alpha = 0.25f), RoundedCornerShape(1.dp))
                        .padding(top = 0.5.dp)
                )
                is MdBlock.Table -> TableBlock(b, ink, fs, lh, ff, hitPath, cites)
                //块级公式：引擎由设置决定，这里只负责给字号与颜色
                is MdBlock.Math -> MathBlock(b.tex, fs, ink)
                //Mind map fence: parsed and drawn on its own canvas, colour comes from the body
                is MdBlock.MindMap -> MindMapView(b.src, ink)
                //Story fence: paper card with speaker lines, narration and stage directions
                is MdBlock.Story -> StoryView(b.src, ink)
                //Chart fence: bar or line plot on a canvas
                is MdBlock.Chart -> ChartView(b.src, ink)
                //Timeline fence: vertical axis with one row per event
                is MdBlock.Timeline -> TimelineView(b.src, ink)
                //Flow fence: layered node graph with curved arrows
                is MdBlock.Flow -> FlowView(b.src, ink)
                is MdBlock.Para -> RichLine(b.text, size = fs, color = ink, lineHeight = lh, ff = ff, onPath = hitPath, cites = cites)
            }
        }
    }
    //路径面板挂在正文节点之后：Dialog 自己开窗口，不参与这里的排版
    openPath?.let { p -> PathSheet(p) { openPath = null } }
} //Markdown 正文

/**
 * 表格块：外层固定占满可用宽度并持有底色，内层横向滚动——
 * 表比屏宽就左右拖，不再把列硬压成一条条折行「堆在一起」。
 * 列宽按「该列最宽单元格的单行实测像素」算（中文不再按 0.72 字数宽被低估），单列封顶 240dp、最少 44dp。
 */
@Composable
private fun TableBlock(
    b: MdBlock.Table,
    color: Color,
    fs: TextUnit,
    lh: TextUnit,
    ff: FontFamily,
    onPath: (String) -> Unit,
    cites: Map<Int, SearchHit> = emptyMap()
) {
    val cols = maxOf(b.head.size, b.rows.maxOfOrNull { it.size } ?: 0).coerceAtLeast(1)
    val meter = rememberTextMeasurer()
    val density = LocalDensity.current
    val cellStyle = TextStyle(fontSize = fs, lineHeight = lh, fontFamily = ff)
    val minW = 44.dp
    val maxW = 240.dp
    val padW = 8.dp   //单元格左右 padding（horizontal = 4.dp × 2）
    val widths = (0 until cols).map { c ->
        val cells = listOf(b.head.getOrNull(c).orEmpty()) + b.rows.map { it.getOrNull(c).orEmpty() }
        //单行实测：量的是「不折行要多少宽」，取该列最大值，长内容列自然撑宽去横向滚
        val px = cells.maxOfOrNull { t ->
            meter.measure(text = AnnotatedString(t), style = cellStyle, maxLines = 1).size.width
        } ?: 0
        (with(density) { px.toDp() } + padW).coerceIn(minW, maxW)
    }
    Box(
        Modifier
            .fillMaxWidth()
            .background(CodeBg.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
            .padding(6.dp)
    ) {
        //滚动只包内容层：底色与圆角留在外层，拖动时背景不会跟着跑
        Row(Modifier.horizontalScroll(rememberScrollState())) {
            Column {
                Row(Modifier.background(TextSecondary.copy(alpha = 0.12f), RoundedCornerShape(4.dp))) {
                    for (c in 0 until cols) TableCell(b.head.getOrNull(c).orEmpty(), widths[c], fs, lh, ff, color, true, onPath, cites)
                }
                b.rows.forEach { r ->
                    Row {
                        for (c in 0 until cols) TableCell(r.getOrNull(c).orEmpty(), widths[c], fs, lh, ff, color, false, onPath, cites)
                    }
                }
            }
        }
    }
}//表格块

/**一个单元格：表头加粗，正文走行内样式（表情、代码、链接照常） */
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
    cites: Map<Int, SearchHit> = emptyMap()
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
                inlineContent = io.inline
            )
        } else {
            RichLine(text, size = fs, color = color, lineHeight = lh, ff = ff, onPath = onPath, cites = cites)
        }
    }
} //单元格

/**一行里可能带表情标记：命中就按段排（文字 +表情），没命中走原来的纯文本 */
@Composable
private fun RichLine(
    text: String,
    size: TextUnit,
    color: Color = TextPrimary,
    lineHeight: TextUnit = 20.sp,
    weight: FontWeight? = null,
    ff: FontFamily = FontFamily.Default,
    onPath: (String) -> Unit = {},
    cites: Map<Int, SearchHit> = emptyMap()
) {
    // Body weight and the emphasis weight both come from the appearance settings
    val bodyW = weight ?: inkWeight()
    val strongW = strongWeight()
    //行内公式优先：命中就把「文本段 / 公式段」拼成带 inlineContent 的文本，公式跟着文字同行共排
    val ctx = LocalContext.current
    val density = LocalDensity.current
    //卡片模式的实测工具：chip 宽度在组合期就要算出来，交给 Text 做占位
    val meter = rememberTextMeasurer()
    val mathLine = remember(text, size, color) {
        if (Cfg.mdMath == MathKit.OFF) {
            null
        } else {
            val parts = MathKit.splitInline(text)
            if (parts.none { it is MathKit.Seg.Tex }) {
                null
            } else {
                val px = with(density) { size.toPx() }
                val argb = color.toArgb()
                //行内公式恒用 JLaTeXMath 出位图：KaTeX 在 WebView 里，嵌不进文本流
                val bmps = parts.map { p -> if (p is MathKit.Seg.Tex) MathKit.bitmap(ctx, p.tex, px, argb) else null }
                parts to bmps
            }
        }
    } //切段 + 渲图
    if (mathLine != null) {
        val chip = Cfg.fileChip
        // Formula chips and citation chips share one slot table, so a sink is needed for either
        val needSink = chip || cites.isNotEmpty()
        // Same measuring style as the plain branch: chip labels draw with the AI font family
        val aiFont = LocalAiFont.current
        val chipStyle = remember(aiFont) { chipStyleOf(aiFont) }
        val out = remember(mathLine, chip, cites, chipStyle, density) {
            val sink = if (needSink) ChipSink(meter, density, chipStyle) else null
            MdInlineOut(
                buildMathText(mathLine.first, mathLine.second, onPath, strongW, sink, cites),
                sink?.slots ?: emptyMap()
            )
        }
        val ic = remember(mathLine, out) {
            val m = HashMap<String, InlineTextContent>()
            mathLine.first.forEachIndexed { idx, p ->
                val b = mathLine.second.getOrNull(idx)
                if (p is MathKit.Seg.Tex && b != null) {
                    //占位尺寸按位图实际像素折 dp：公式不糊，也不会把行高撑爆
                    val w = with(density) { b.width.toSp() }
                    val h = with(density) { b.height.toSp() }
                    m["mdmath_$idx"] = InlineTextContent(Placeholder(w, h, PlaceholderVerticalAlign.Center)) {
                        Image(bitmap = b.asImageBitmap(), contentDescription = null, contentScale = ContentScale.Fit)
                    }
                }
            }
            m.putAll(out.inline)
            m
        } //每个公式段一个占位
        Text(
            out.text,
            fontSize = size,
            color = color,
            lineHeight = lineHeight,
            fontWeight = bodyW,
            fontFamily = ff,
            inlineContent = ic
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
            inlineContent = io.inline
        )
        return
    }
    //表情跟文字混排：FlowRow 自动换行；行内 AnnotatedString 塞不进图片，所以这里不走 mdInline
    FlowRow(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        segs.forEach { s ->
            when (s) {
                is Emojis.Seg.Txt -> if (s.text.isNotEmpty()) {
                    val io = mdInlineOut(s.text, onPath, strongW, cites)
                    Text(
                        io.text,
                        fontSize = size,
                        color = color,
                        lineHeight = lineHeight,
                        fontWeight = bodyW,
                        fontFamily = ff,
                        inlineContent = io.inline
                    )
                }
                is Emojis.Seg.Pic -> EmojiView(s.item, size)
            }
        }
    }
} //带表情/公式的一行

/**表情本体：有图读图（同路径只解析一次），没图退回内置字符 */
@Composable
private fun EmojiView(item: Emojis.Item, size: TextUnit) {
    val d = (size.value * 1.5f).dp
    if (item.file.isNotBlank()) {
        val bmp = remember(item.file) {
            runCatching { android.graphics.BitmapFactory.decodeFile(item.file) }.getOrNull()
        }
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = item.name,
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(d)
            )
            return
        }
    }
    Text(item.emoji.ifBlank { "" }, fontSize = size, color = TextPrimary)
} //表情渲染