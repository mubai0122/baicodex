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

package b.ai.ui.widget.doc.md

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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.theme.MathWatermark
import b.ai.ui.theme.TextSecondary
import org.json.JSONObject
import ru.noties.jlatexmath.JLatexMathAndroid
import ru.noties.jlatexmath.JLatexMathDrawable

object MathKit {

    const val OFF = 0

    const val KATEX = 1

    const val JLATEX = 2

    const val HOST = "file:///android_asset/katex/host.html"

    private val cache = object : LruCache<String, Bitmap>(48) {}

    @Volatile private var inited = false

    fun bitmap(ctx: Context, tex: String, textPx: Float, argb: Int): Bitmap? {
        val src = tex.trim()
        if (src.isEmpty()) return null
        val key = "$argb|$textPx|$src"
        cache.get(key)?.let {
            return it
        }
        if (!inited) {

            runCatching { JLatexMathAndroid.init(ctx.applicationContext) }
            inited = true
        }
        val bmp = runCatching {
            val d = JLatexMathDrawable.builder(src).textSize(textPx).color(argb).padding(0).build()
            val w = d.intrinsicWidth.coerceAtLeast(1)
            val h = d.intrinsicHeight.coerceAtLeast(1)
            val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            d.setBounds(0, 0, w, h)
            d.draw(Canvas(b))
            b
        }
            .getOrNull()
        if (bmp != null) cache.put(key, bmp)
        return bmp
    }

    fun readBlock(lines: List<String>, start: Int): Pair<String, Int>? {
        if (start >= lines.size) return null
        val t = lines[start].trim()
        val open: String
        val close: String
        when {
            t.startsWith("\\[") -> {
                open = "\\["
                close = "\\]"
            }
            t.startsWith("$$") -> {
                open = "$$"
                close = "$$"
            }
            else -> return null
        }
        val head = t.removePrefix(open)

        val sameLine = head.indexOf(close)
        if (sameLine >= 0) {
            val tex = head.substring(0, sameLine).trim()
            return if (tex.isEmpty()) null else tex to (start + 1)
        }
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

        return null
    }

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
        }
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
            }
            if (c == '$' && i + 1 < n && text[i + 1] != '$' && !text[i + 1].isWhitespace()) {
                var end = -1
                var j = i + 1
                while (j < n) {
                    if (text[j] == '$' && text[j - 1] != '\\') {
                        end = j
                        break
                    }
                    j++
                }
                if (end > i + 1) {
                    val tex = text.substring(i + 1, end)

                    val looksMoney = tex.all { it.isDigit() || it == ',' || it == '.' }
                    if (!looksMoney) {
                        flushText()
                        out.add(Seg.Tex(tex))
                        i = end + 1
                        continue
                    }
                }
            }
            sb.append(c)
            i++
        }
        flushText()
        return out
    }

    sealed interface Seg {
        data class Txt(val text: String) : Seg

        data class Tex(val tex: String) : Seg
    }

    fun assetsReport(ctx: Context): String {
        val names = runCatching {
            ctx.assets.list("katex")?.toList() ?: emptyList()
        }
            .getOrElse { emptyList() }
        val fonts = runCatching { ctx.assets.list("katex/fonts")?.size ?: 0 }.getOrElse { 0 }
        val ok =
            names.contains("host.html") &&
                names.contains("katex.min.js") &&
                names.contains("katex.min.css")
        return "host/katex.min.js/css=${if (ok) "在" else "缺失"} 字体=$fonts 个" +
            (if (ok && fonts > 0) "" else App.self.getString(R.string.b4_katex_fallback))
    }
}

@Composable
internal fun mathInlineBitmap(tex: String, size: TextUnit, color: Color): Bitmap? {
    val ctx = LocalContext.current
    val d = LocalDensity.current
    val px = with(d) { size.toPx() }
    val argb = color.toArgb()
    return remember(tex, px, argb) { MathKit.bitmap(ctx, tex, px, argb) }
}

@Composable
internal fun MathBlock(tex: String, size: TextUnit, color: Color) {
    when (Cfg.mdMath) {
        MathKit.JLATEX -> JLatexBlock(tex, size, color)
        MathKit.KATEX -> KatexBlock(tex, size, color)
        else ->
            Text(
                "\\[\n$tex\n\\]",
                fontSize = Cfg.mdCode.sp,
                color = TextSecondary,
                modifier =
                    Modifier.fillMaxWidth()
                        .background(MathWatermark, RoundedCornerShape(8.dp))
                        .padding(8.dp),
            )
    }
}

@Composable
private fun JLatexBlock(tex: String, size: TextUnit, color: Color) {
    val bmp = mathInlineBitmap(tex, size, color)
    val scroll = rememberScrollState()
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.horizontalScroll(scroll).wrapContentWidth(),
            )
        } else {

            Text(tex, fontSize = Cfg.mdCode.sp, color = TextSecondary)
        }
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun KatexBlock(tex: String, size: TextUnit, color: Color) {
    val d = LocalDensity.current

    val fsDp = with(d) { size.toDp().value }
    val argb = color.toArgb()
    var hPx by remember(tex, fsDp, argb) { mutableIntStateOf(0) }
    val texNow = rememberUpdatedState(tex)
    val fsNow = rememberUpdatedState(fsDp)
    val argbNow = rememberUpdatedState(argb)

    fun script(): String {
        val hex = String.format("#%06X", 0xFFFFFF and argbNow.value)
        val lit = JSONObject.quote(texNow.value)
        return "render($lit, '$hex', ${fsNow.value});"
    }

    AndroidView(
        modifier = Modifier.fillMaxWidth().height(if (hPx > 0) hPx.dp else (fsDp * 3.2f).dp),
        factory = { c ->
            WebView(c).apply {
                setBackgroundColor(android.graphics.Color.TRANSPARENT)
                settings.javaScriptEnabled = true
                settings.allowFileAccess = true
                settings.blockNetworkLoads = true
                settings.textZoom = 100
                settings.displayZoomControls = false
                isVerticalScrollBarEnabled = false
                isHorizontalScrollBarEnabled = false
                overScrollMode = WebView.OVER_SCROLL_NEVER
                addJavascriptInterface(
                    object {

                        @JavascriptInterface
                        fun onHeight(h: Int) {
                            post { hPx = h.coerceAtLeast(1) }
                        }
                    },
                    "BaiMath",
                )
                tag = "loading"
                webViewClient =
                    object : WebViewClient() {
                        override fun onPageFinished(v: WebView, url: String?) {
                            v.tag = "ready"
                            v.evaluateJavascript(script(), null)
                        }
                    }
                loadUrl(MathKit.HOST)
            }
        },
        update = { wv ->
            if (wv.tag == "ready") wv.evaluateJavascript(script(), null)
        },
    )
}
