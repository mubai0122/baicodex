/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:25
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
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import b.ai.ui.glass.liquidBg
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.MdScrim
import b.ai.ui.theme.MdPreviewBg
import b.ai.ui.theme.MdInk
import b.ai.ui.theme.MdScrimDark
import b.ai.ui.theme.MdPreviewBgDark

/**
 * 代码块预览：把 svg / html 代码块渲染成真实画面。
 *
 * 取舍：
 *  · 统一走 WebView——svg 按宽度等比铺开，html 原样加载，两套渲染器归一，省一个 svg 解析依赖；
 *  · 高度自适应：页面渲染完用 JS 量一次 scrollHeight，把真实内容高度回填给 Compose，
 *    并用 [PREVIEW_MIN_H] / [PREVIEW_MAX_H] 夹住，短内容不留一大片空白，长内容也不会把聊天页撑成一面墙；
 *  · 预览可交互：图片、链接、表单、脚本都放行（WebChromeClient + domStorage），只有内联态禁掉滚动，
 *    免得和聊天列表抢滑动手势；需要滚动就点全屏；
 *  · 全屏另开一个无宽度限制的 Dialog，铺满整块屏幕（含状态栏/导航栏），只留左上角一颗抽屉图标返回。
 */

/** 内容实测前的占位高度（量到真实高度后立刻替换） */
internal val PREVIEW_H = 180.dp

/** 内联预览的最小高度：太矮了看着像根线 */
internal val PREVIEW_MIN_H = 120.dp

/** 内联预览的最大高度：超过就裁掉，滚去看全屏 */
internal val PREVIEW_MAX_H = 520.dp

/** 哪种代码块能预览：返回 "svg" / "html"，不能预览返回 null */
internal fun previewKind(lang: String): String? = when (lang.trim().lowercase()) {
    "svg" -> "svg"
    "html", "htm", "xhtml" -> "html"
    else -> null
} //预览类型判定

/**
 * svg 原文 → 按宽度等比铺开的 html 壳。
 * 不再用 flex 居中 + height:100%（那样量到的永远是视口高度、内容一长就被 overflow:hidden 切掉）；
 * 改成 svg{width:100%;height:auto}，浏览器按 viewBox 的宽高比算出真实高度，量高才准。
 */
private fun svgDoc(svg: String): String = """
    <!DOCTYPE html><html><head>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <style>
      html,body{margin:0;padding:0;background:transparent;}
      body{padding:6px;box-sizing:border-box;}
      svg{display:block;width:100%;height:auto;}
    </style></head><body>$svg</body></html>
""".trimIndent() //svg 预览壳

/**
 * html 原文 → 保留自身样式，只补 viewport。
 * [transparent] = true（内联预览）时把页面底色抹透明，透出代码块的玻璃底；
 * 全屏时保持页面自己的背景，避免「深色字 + 透明底 → 全屏一片黑看不见字」。
 */
private fun htmlDoc(html: String, transparent: Boolean): String {
    val style = if (transparent) "<style>html,body{background:transparent;}</style>" else ""
    val head = """<meta name="viewport" content="width=device-width, initial-scale=1.0">""" + style
    //已经自带 <head> 的整页 html：把 viewport 插进去，其余不动（作者的 CSS / JS 全部保留）
    if (html.contains("<head", true)) {
        val i = html.indexOf('>', html.indexOf("<head", 0, true))
        return if (i > 0) html.substring(0, i + 1) + head + html.substring(i + 1) else head + html
    }
    return "<!DOCTYPE html><html><head>$head</head><body>$html</body></html>"
} //html 预览壳

/** 代码 → 可被 WebView 加载的完整文档 */
private fun previewDoc(code: String, kind: String, transparent: Boolean): String = when (kind) {
    "svg" -> svgDoc(code)
    else -> htmlDoc(code, transparent)
} //预览文档

// Directory base url and the request interceptor live in PreviewDir.kt

/** 量一次文档真实高度（px），量不到时回 0：调用方自己决定要不要更新 */
private fun measureDocHeight(wv: WebView, onResult: (Float) -> Unit) {
    val js = "(function(){var d=document.documentElement,b=document.body;" +
        "return Math.max(0,d?d.scrollHeight:0,b?b.scrollHeight:0,d?d.offsetHeight:0);})()"
    wv.evaluateJavascript(js) { raw ->
        onResult(raw?.trim()?.trim('"')?.toFloatOrNull() ?: 0f)
    } //量高回调
} //量内容高度

/**
 * 预览本体。
 *
 * @param interactive true = 全屏态：允许滚动 / 缩放 / 点击，高度由外部 modifier 决定；
 *                    false = 内联态：高度按内容实测自适应，禁滚动（手势留给聊天列表）。
 * @param transparent 是否把页面底色抹透明（内联态用它透出代码块底色）。
 * @param baseUrl 文件预览时传所在目录（https://preview.local/…/），相对资源按目录整体解析；代码块预览为 null。
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebPreview(
    code: String,
    kind: String,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    transparent: Boolean = true,
    baseUrl: String? = null
) {
    // Memoised: for a large document previewDoc copies the whole text, so it must run once per
    // document instead of on every measured-height recomposition.
    val doc = remember(code, kind, transparent) { previewDoc(code, kind, transparent) }
    //实测内容高度：只在非全屏态使用，doc 变了就重新量
    var measured by remember(doc) { mutableStateOf<Dp?>(null) }
    val fitH = (measured ?: PREVIEW_H).coerceIn(PREVIEW_MIN_H, PREVIEW_MAX_H)
    val boxMod = if (interactive) modifier else modifier.height(fitH)
    //key 用文档内容 + baseUrl：内容或目录变了整棵子树重建，只有换代码时才重新 load
    key(doc, baseUrl) {
        AndroidView(
            modifier = boxMod,
            factory = { ctx ->
                WebView(ctx).apply {
                    setBackgroundColor(0)                    //透明：透出 Compose 那层底色
                    isVerticalScrollBarEnabled = interactive //内联态不滚，避免和列表抢手势
                    isHorizontalScrollBarEnabled = interactive
                    isFocusable = true                       //全屏态能聚焦，链接/表单才点得动
                    isFocusableInTouchMode = true
                    isClickable = true
                    overScrollMode = WebView.OVER_SCROLL_NEVER
                    settings.javaScriptEnabled = true        //html 预览可能带交互脚本
                    settings.domStorageEnabled = true        //页面存 localStorage 不崩
                    settings.loadsImagesAutomatically = true
                    settings.blockNetworkImage = false
                    settings.allowFileAccess = false              //文件预览走 preview.local 拦截，不直接读 file://
                    settings.allowContentAccess = false
                    settings.builtInZoomControls = interactive
                    settings.displayZoomControls = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true
                    //没有 WebChromeClient 时 alert / 弹层 / 部分媒体会静默失败，看着就是「点了没反应」
                    webChromeClient = WebChromeClient()
                    webViewClient = object : WebViewClient() {
                        //File previews resolve css / js / glb through the synthetic origin, same origin as the page
                        override fun shouldInterceptRequest(
                            view: WebView,
                            request: android.webkit.WebResourceRequest
                        ): android.webkit.WebResourceResponse? =
                            previewResponse(request.url.toString(), baseUrl)
                        //页面画完量一次：图片、字体晚到也能把高度撑开
                        override fun onPageFinished(view: WebView, url: String?) {
                            if (interactive) return
                            measureDocHeight(view) { px ->
                                if (px > 0f) {
                                    val d = px / view.resources.displayMetrics.density
                                    val old = measured
                                    //抖动超过 1dp 才回写，避免亚像素误差把重组打成死循环
                                    if (old == null || kotlin.math.abs(old.value - d) > 1f) measured = d.dp
                                }
                            } //回填高度
                        }
                    }
                    // Load once per factory: the whole AndroidView sits under key(doc, baseUrl), so a
                    // changed document rebuilds the node. The old update-block tag compared and
                    // re-concatenated the full document string on every recomposition.
                    loadDataWithBaseURL(baseUrl, doc, "text/html", "utf-8", null)
                }
            }
        )
    }
} //预览渲染

/**
 * In-app preview for a cited web page: full-screen WebView inside a dialog, same chrome as
 * [PreviewFullscreen] so the two previews feel like one feature.
 *
 * A blank or unreachable url is left to the WebView error page instead of crashing the chat,
 * and the close button stays on top of the page so the reader is never trapped.
 */
@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun UrlFullscreen(url: String, interceptBase: String? = null, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(Modifier.fillMaxSize().background(MdPreviewBg)) {
            key(url, interceptBase) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            isVerticalScrollBarEnabled = true
                            isHorizontalScrollBarEnabled = true
                            isFocusable = true
                            isFocusableInTouchMode = true
                            isClickable = true
                            overScrollMode = WebView.OVER_SCROLL_NEVER
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            settings.loadsImagesAutomatically = true
                            settings.blockNetworkImage = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.builtInZoomControls = true
                            settings.displayZoomControls = false
                            settings.useWideViewPort = true
                            settings.loadWithOverviewMode = true
                            webChromeClient = WebChromeClient()
                            webViewClient = object : WebViewClient() {
                                // Local file previews: the document and its siblings are streamed
                                // from the preview directory on the synthetic origin.
                                override fun shouldInterceptRequest(
                                    view: WebView,
                                    request: android.webkit.WebResourceRequest
                                ): android.webkit.WebResourceResponse? =
                                    previewResponse(request.url.toString(), interceptBase)
                            }
                            if (url.isNotBlank()) loadUrl(url)
                        }
                    }
                )
            }
            //返回按钮：贴着状态栏下方的左上角，点它退出预览
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(
                        RoundedCornerShape(12.dp),
                        tint = MdScrim,
                        gate = 0.dp
                    )
                    .tap { onClose() },
                contentAlignment = Alignment.Center
            ) {
                IcMenu(MdInk, side = 18.dp)
            }
        }
    }
} //网页预览

/**
 * 全屏预览：真全屏（含状态栏区域），WebView 铺满整屏并且可交互。
 * 返回只留一颗三条杠（和侧边抽屉同款图标）——点它退出预览。
 * 底色按内容类型分：html 用浅色（大多数页面是白底深字），svg 用暗色（图形自带颜色，暗底更好看）。
 */
@Composable
internal fun PreviewFullscreen(code: String, kind: String, onClose: () -> Unit, baseUrl: String? = null) {
    val dark = kind == "svg"
    val bg = if (dark) MdPreviewBgDark else MdPreviewBg
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(Modifier.fillMaxSize().background(bg)) {
            //真全屏：不预留任何边距，内容一直铺到状态栏 / 导航栏底下
            WebPreview(code, kind, Modifier.fillMaxSize(), interactive = true, transparent = false, baseUrl = baseUrl)
            //返回按钮：贴着状态栏下方的左上角，抽屉三条杠
            Box(
                Modifier
                    .align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(
                        RoundedCornerShape(12.dp),
                        tint = if (dark) MdScrimDark else MdScrim,
                        gate = 0.dp
                    )
                    .tap { onClose() },
                contentAlignment = Alignment.Center
            ) {
                IcMenu(if (dark) OnAccent else MdInk, side = 18.dp)
            }
        }
    }
} //全屏预览