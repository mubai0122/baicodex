/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-29 22:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.util.LruCache
import android.webkit.JavascriptInterface
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.TextSecondary
import org.json.JSONObject
import ru.noties.jlatexmath.JLatexMathAndroid
import ru.noties.jlatexmath.JLatexMathDrawable
import b.ai.ui.theme.MathWatermark
import b.ai.App
import b.ai.R

/**
 * 数学公式渲染：解析 + 双引擎（KaTeX / JLaTeXMath）+ 行内位图。
 *
 * 引擎分工：
 * - 块级公式（`$$…$$`、`\[…\]`）按设置项 Cfg.mdMath 走 KaTeX（WebView，还原度最高）或 JLaTeXMath（原生位图，快且省内存）；
 * - 行内公式（`$…$`、`\(…\)`）恒用 JLaTeXMath —— KaTeX 跑在 WebView 里，没法嵌进 Compose 文本流。
 * KaTeX 资源全部内置在 assets/katex/（js + css + 20 个 woff2），离线可用，WebView 里禁网。
 */
object MathKit {

    /** 关闭：公式原样显示（不当 Markdown 处理，避免用户只想看源码时被吞掉） */
    const val OFF = 0

    /** KaTeX：WebView 渲染，还原度最高（默认） */
    const val KATEX = 1

    /** JLaTeXMath：原生 Canvas 位图，快、省内存，个别冷门命令不支持 */
    const val JLATEX = 2

    const val HOST = "file:///android_asset/katex/host.html"

    /** 位图缓存：公式本体 + 字号 + 颜色 → Bitmap；同一条消息反复重组不该反复排版 */
    private val cache = object : LruCache<String, Bitmap>(48) {} //行内公式位图缓存

    @Volatile
    private var inited = false //JLaTeXMath 字体只需装载一次

    /**
     * 把一段 LaTeX 渲染成位图；失败（语法不支持 / 字体没装载）返回 null，由调用方退回源码显示。
     * textPx 是物理像素字号（Canvas 直接画），argb 是文字颜色。
     */
    fun bitmap(ctx: Context, tex: String, textPx: Float, argb: Int): Bitmap? {
        val src = tex.trim()
        if (src.isEmpty()) return null
        val key = "$argb|$textPx|$src"
        cache.get(key)?.let { return it } //命中直接给
        if (!inited) {
            //App 里已有 JLatexMathInitProvider，这里再兜一次底（重复调用无害）
            runCatching { JLatexMathAndroid.init(ctx.applicationContext) }
            inited = true
        } //装载字体
        val bmp = runCatching {
            val d = JLatexMathDrawable.builder(src)
                .textSize(textPx)
                .color(argb)
                .padding(0)
                .build()
            val w = d.intrinsicWidth.coerceAtLeast(1)
            val h = d.intrinsicHeight.coerceAtLeast(1)
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, w, h)
            d.draw(Canvas(b))
            b
        }.getOrNull()
        if (bmp != null) cache.put(key, bmp)
        return bmp
    } //渲染位图

    /**
     * 从 Markdown 行数组里吃掉一个块级公式：起点必须是 `$$` 或 `\[`。
     * 返回 (公式源码, 下一个下标)；不是公式起点返回 null。
     * 支持三种写法：同行闭合（`$$x$$`）、跨行累积到闭合行、以及 `\[` 单独成行后逐行累积到 `\]`。
     */
    fun readBlock(lines: List<String>, start: Int): Pair<String, Int>? {
        if (start >= lines.size) return null
        val t = lines[start].trim()
        val open: String
        val close: String
        when {
            t.startsWith("\\[") -> { open = "\\["; close = "\\]" }
            t.startsWith("$$") -> { open = "$$"; close = "$$" }
            else -> return null
        } //判开头
        val head = t.removePrefix(open)
        //一次成块：`$$x$$` / `\[x\]` 写在同一行
        val sameLine = head.indexOf(close)
        if (sameLine >= 0) {
            val tex = head.substring(0, sameLine).trim()
            return if (tex.isEmpty()) null else tex to (start + 1)
        } //同行闭合
        val sb = StringBuilder(head)
        var i = start + 1
        while (i < lines.size) {
            val cur = lines[i]
            val ct = cur.trim()
            if (ct.endsWith(close)) {
                sb.append('\n').append(ct.removeSuffix(close))
                val tex = sb.toString().trim()
                return if (tex.isEmpty()) null else tex to (i + 1)
            }
            sb.append('\n').append(cur)
            i++
        }
        //一直没闭合：不当公式，交回段落兜底，避免把整条消息吞掉
        return null
    } //读块级公式

    /**
     * 扫一行里的行内公式：返回「文本段 / 公式段」顺序表。
     * `$…$` 要求 $ 后不是空白、且同一行内成对（避免把「价格 $5 到 $9」当成公式）；
     * `\(…\)` 直接按成对处理。
     */
    fun splitInline(text: String): List<Seg> {
        val out = ArrayList<Seg>()
        val sb = StringBuilder()
        var i = 0
        val n = text.length
        fun flushText() {
            if (sb.isNotEmpty()) {
                out.add(Seg.Txt(sb.toString()))
                sb.setLength(0)
            }
        } //吐文本段
        while (i < n) {
            val c = text[i]
            if (c == '\\' && i + 1 < n && text[i + 1] == '(') {
                val end = text.indexOf("\\)", i + 2)
                if (end > i + 2) {
                    flushText()
                    out.add(Seg.Tex(text.substring(i + 2, end)))
                    i = end + 2
                    continue
                }
            } //\( \)
            if (c == '$' && i + 1 < n && text[i + 1] != '$' && !text[i + 1].isWhitespace()) {
                var end = -1
                var j = i + 1
                while (j < n) {
                    if (text[j] == '$' && text[j - 1] != '\\') { end = j; break }
                    j++
                }
                if (end > i + 1) {
                    val tex = text.substring(i + 1, end)
                    //纯数字（$5、$100）大概率是金额，不做公式
                    val looksMoney = tex.all { it.isDigit() || it == ',' || it == '.' }
                    if (!looksMoney) {
                        flushText()
                        out.add(Seg.Tex(tex))
                        i = end + 1
                        continue
                    }
                }
            } //$ $
            sb.append(c)
            i++
        }
        flushText()
        return out
    } //扫描行内公式

    /** 行内公式切段结果 */
    sealed interface Seg {
        data class Txt(val text: String) : Seg
        data class Tex(val tex: String) : Seg
    } //行内段

    /** assets 自检：KaTeX 三件套与字体是否齐（缺了就只能走 JLaTeXMath） */
    fun assetsReport(ctx: Context): String {
        val names = runCatching { ctx.assets.list("katex")?.toList() ?: emptyList() }.getOrElse { emptyList() }
        val fonts = runCatching { ctx.assets.list("katex/fonts")?.size ?: 0 }.getOrElse { 0 }
        val ok = names.contains("host.html") && names.contains("katex.min.js") && names.contains("katex.min.css")
        return "host/katex.min.js/css=${if (ok) "在" else "缺失"} 字体=$fonts 个" +
            (if (ok && fonts > 0) "" else App.self.getString(R.string.b4_katex_fallback))
    } //资产自检
} //MathKit 公式渲染

/** 把一段 LaTeX 渲染成行内位图（行内公式恒走 JLaTeXMath，KaTeX 嵌不进文本流） */
@Composable
internal fun mathInlineBitmap(tex: String, size: TextUnit, color: Color): Bitmap? {
    val ctx = LocalContext.current
    val d = LocalDensity.current
    val px = with(d) { size.toPx() }
    val argb = color.toArgb()
    return remember(tex, px, argb) { MathKit.bitmap(ctx, tex, px, argb) }
} //行内公式位图

/**
 * 块级公式：按 Cfg.mdMath 选引擎。
 * 关闭时原样显示源码（带浅底，明确告诉用户这是公式源码而不是排版坏了）。
 */
@Composable
internal fun MathBlock(tex: String, size: TextUnit, color: Color) {
    when (Cfg.mdMath) {
        MathKit.JLATEX -> JLatexBlock(tex, size, color)
        MathKit.KATEX -> KatexBlock(tex, size, color)
        else -> Text(
            "\\[\n$tex\n\\]",
            fontSize = Cfg.mdCode.sp,
            color = TextSecondary,
            modifier = Modifier
                .fillMaxWidth()
                .background(MathWatermark, RoundedCornerShape(8.dp))
                .padding(8.dp)
        )
    }
} //块级公式

/** JLaTeXMath 块：同步排版成位图，公式比屏宽时横向可拖 */
@Composable
private fun JLatexBlock(tex: String, size: TextUnit, color: Color) {
    val bmp = mathInlineBitmap(tex, size, color)
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier
                    .horizontalScroll(scroll)
                    .wrapContentWidth()
            )
        } else {
            //排版失败（命令不支持）：退回源码，别留一片空白
            Text(tex, fontSize = Cfg.mdCode.sp, color = TextSecondary)
        }
    }
} //JLaTeXMath 块

/**
 * KaTeX 块：一个 WebView 渲染一条公式。
 * 透明底、禁网、禁滚动条；高度由页面测量后回传（BaiMath.onHeight），测量期间用估算高度占位减少跳动。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun KatexBlock(tex: String, size: TextUnit, color: Color) {
    val d = LocalDensity.current
    //CSS px 与 dp 基本对齐：设备宽度=device-width 时 1 CSS px ≈ 1 dp
    val fsDp = with(d) { size.toDp().value }
    val argb = color.toArgb()
    var hPx by remember(tex, fsDp, argb) { mutableIntStateOf(0) }
    val texNow = rememberUpdatedState(tex)
    val fsNow = rememberUpdatedState(fsDp)
    val argbNow = rememberUpdatedState(argb)

    /** 注入渲染脚本：用 JSONObject.quote 转义 tex，公式里有引号/换行也不会把脚本拼坏 */
    fun script(): String {
        val hex = String.format("#%06X", 0xFFFFFF and argbNow.value)
        val lit = JSONObject.quote(texNow.value)
        return "render($lit, '$hex', ${fsNow.value});"
    } //渲染脚本

    AndroidView(
        modifier = Modifier
            .fillMaxWidth()
            .height(if (hPx > 0) hPx.dp else (fsDp * 3.2f).dp), //没测到高度前先按 3 行估
        factory = { c ->
            WebView(c).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.allowFileAccess = true //file:// 页面要能读 assets 里的 js/css/字体
                settings.blockNetworkLoads = true //公式渲染一律离线，杜绝任何外连
                settings.textZoom = 100
                settings.displayZoomControls = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER
                addJavascriptInterface(object {
                    /** 页面测完高度回调；JavascriptInterface 跑在子线程，必须 post 回主线程改 state */
                    @JavascriptInterface
                    fun onHeight(h: Int) {
                        post { hPx = h.coerceAtLeast(1) }
                    }
                }, "BaiMath")
                tag = "loading"
                webViewClient = object : WebViewClient() {
                    override fun onPageFinished(v: WebView, url: String?) {
                        v.tag = "ready"
                        v.evaluateJavascript(script(), null) //页面就绪后再注入，否则函数还没定义
                    }
                }
                loadUrl(MathKit.HOST)
            }
        },
        update = { wv ->
            if (wv.tag == "ready") wv.evaluateJavascript(script(), null) //tex 变化时重渲染
        }
    )
} //KaTeX 块