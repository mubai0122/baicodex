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

package b.ai.ui.widget.doc.md

import android.annotation.SuppressLint
import android.webkit.ConsoleMessage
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.core.data.log.Logs
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.CodeBgDarkArgb
import b.ai.ui.theme.CodeBlockBgArgb
import b.ai.ui.theme.DarkColors
import b.ai.ui.theme.MdInk
import b.ai.ui.theme.MdPreviewBg
import b.ai.ui.theme.MdPreviewBgArgb
import b.ai.ui.theme.MdPreviewBgDark
import b.ai.ui.theme.MdPreviewBgDarkArgb
import b.ai.ui.theme.MdScrim
import b.ai.ui.theme.MdScrimDark
import b.ai.ui.theme.OnAccent
import b.ai.ui.widget.view.previewResponse
import b.ai.ui.widget.base.IcMenu
import b.ai.ui.widget.base.tap

private const val TAG_MD = "MdPreview"

// Opaque surface tone per preview mode; a transparent WebView background makes Chromium composite
// through an alpha surface and its gpu layers get dropped on some builds
internal fun previewSurfaceArgb(transparent: Boolean, kind: String): Int =
    when {
        transparent -> if (DarkColors) CodeBgDarkArgb else CodeBlockBgArgb
        kind == "svg" -> MdPreviewBgDarkArgb
        else -> MdPreviewBgArgb
    }

internal val PREVIEW_H = 180.dp

internal val PREVIEW_MIN_H = 120.dp

internal val PREVIEW_MAX_H = 520.dp

internal fun previewKind(lang: String): String? =
    when (lang.trim().lowercase()) {
        "svg" -> "svg"
        "html",
        "htm",
        "xhtml" -> "html"
        else -> null
    }

// Hex form of an argb tone so the document paints the exact same surface as the WebView behind it
private fun hexOf(argb: Int): String = String.format("#%06X", 0xFFFFFF and argb)

private fun svgDoc(svg: String, bgHex: String): String =
    """
    <!DOCTYPE html><html><head>
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <style>
      html,body{margin:0;padding:0;background:$bgHex;}
      body{padding:6px;box-sizing:border-box;}
      svg{display:block;width:100%;height:auto;}
    </style></head><body>$svg</body></html>
"""
        .trimIndent()

private fun htmlDoc(html: String, bgHex: String): String {
    // The document never paints transparent, a see through page pushes Chromium onto the alpha
    // surface path where its gpu layers get dropped on this WebView build
    val style = "<style>html,body{background:$bgHex;}</style>"
    val head = """<meta name="viewport" content="width=device-width, initial-scale=1.0">""" + style

    if (html.contains("<head", true)) {
        val i = html.indexOf('>', html.indexOf("<head", 0, true))
        return if (i > 0) html.substring(0, i + 1) + head + html.substring(i + 1) else head + html
    }
    return "<!DOCTYPE html><html><head>$head</head><body>$html</body></html>"
}

internal fun previewDoc(code: String, kind: String, bgArgb: Int): String {
    val hex = hexOf(bgArgb)
    return when (kind) {
        "svg" -> svgDoc(code, hex)
        else -> htmlDoc(code, hex)
    }
}

private fun measureDocHeight(wv: WebView, onResult: (Float) -> Unit) {
    val js =
        "(function(){var d=document.documentElement,b=document.body;" +
            "return Math.max(0,d?d.scrollHeight:0,b?b.scrollHeight:0,d?d.offsetHeight:0);})()"
    wv.evaluateJavascript(js) { raw ->
        onResult(raw?.trim()?.trim('"')?.toFloatOrNull() ?: 0f)
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun WebPreview(
    code: String,
    kind: String,
    modifier: Modifier = Modifier,
    interactive: Boolean = false,
    transparent: Boolean = true,
    baseUrl: String? = null,
) {

    val surface = previewSurfaceArgb(transparent, kind)
    val doc = remember(code, kind, surface) { previewDoc(code, kind, surface) }

    var measured by remember(doc) { mutableStateOf<Dp?>(null) }
    val fitH = (measured ?: PREVIEW_H).coerceIn(PREVIEW_MIN_H, PREVIEW_MAX_H)
    val boxMod = if (interactive) modifier else modifier.height(fitH)

    key(doc, baseUrl) {
        AndroidView(
            modifier = boxMod,
            factory = { ctx ->
                WebView(ctx).apply {
                    // An opaque view background keeps the page on the ordinary compositing path,
                    // a transparent one drops the gpu layers of the page on this WebView build
                    setBackgroundColor(surface)
                    Logs.i(
                        TAG_MD,
                        "webview inline bg=${Integer.toHexString(surface)}" +
                            " hw=$isHardwareAccelerated layer=$layerType kind=$kind transparent=$transparent",
                    )
                    isVerticalScrollBarEnabled = interactive
                    isHorizontalScrollBarEnabled = interactive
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
                    settings.builtInZoomControls = interactive
                    settings.displayZoomControls = false
                    settings.useWideViewPort = true
                    settings.loadWithOverviewMode = true

                    webChromeClient = WebChromeClient()
                    webViewClient =
                        object : WebViewClient() {

                            override fun shouldInterceptRequest(
                                view: WebView,
                                request: android.webkit.WebResourceRequest,
                            ): android.webkit.WebResourceResponse? =
                                previewResponse(request.url.toString(), baseUrl)

                            override fun onPageFinished(view: WebView, url: String?) {
                                // Re-read the hardware flag once the view is attached, it reads false
                                // while the WebView is still being built inside the factory block
                                Logs.i(
                                    TAG_MD,
                                    "page finished inline hw=${view.isHardwareAccelerated}" +
                                        " layer=${view.layerType} kind=$kind bg=${Integer.toHexString(surface)}",
                                )
                                if (interactive) return
                                measureDocHeight(view) { px ->
                                    if (px > 0f) {
                                        val d = px / view.resources.displayMetrics.density
                                        val old = measured

                                        if (old == null || kotlin.math.abs(old.value - d) > 1f)
                                            measured = d.dp
                                    }
                                }
                            }
                        }

                    loadDataWithBaseURL(baseUrl, doc, "text/html", "utf-8", null)
                }
            },
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
internal fun UrlFullscreen(url: String, interceptBase: String? = null, onClose: () -> Unit) {
    Dialog(
        onDismissRequest = onClose,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Box(Modifier.fillMaxSize().background(MdPreviewBg)) {
            key(url, interceptBase) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            // Same opaque background as the inline preview so the page keeps the
                            // ordinary compositing path instead of an alpha surface
                            setBackgroundColor(MdPreviewBgArgb)
                            Logs.i(
                                TAG_MD,
                                "webview full bg=${Integer.toHexString(MdPreviewBgArgb)}" +
                                    " hw=$isHardwareAccelerated layer=$layerType url=$url",
                            )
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
                            webChromeClient =
                                object : WebChromeClient() {
                                    override fun onConsoleMessage(m: ConsoleMessage): Boolean {
                                        Logs.i(
                                            TAG_MD,
                                            "console ${m.messageLevel()}: ${m.message()} @${m.lineNumber()}",
                                        )
                                        return true
                                    }
                                }
                            webViewClient =
                                object : WebViewClient() {

                                    override fun shouldInterceptRequest(
                                        view: WebView,
                                        request: android.webkit.WebResourceRequest,
                                    ): android.webkit.WebResourceResponse? =
                                        previewResponse(request.url.toString(), interceptBase)

                                    override fun onPageFinished(view: WebView, url: String?) {
                                        Logs.i(TAG_MD, "page finished url=$url")
                                    }

                                    override fun onReceivedError(
                                        v: WebView,
                                        request: android.webkit.WebResourceRequest,
                                        error: android.webkit.WebResourceError,
                                    ) {
                                        Logs.e(
                                            TAG_MD,
                                            "page error ${error.errorCode} ${error.description}" +
                                                " url=${request.url}",
                                        )
                                    }
                                }
                            if (url.isNotBlank()) loadUrl(url)
                        }
                    },
                )
            }

            Box(
                Modifier.align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(
                        RoundedCornerShape(12.dp),
                        tint = MdScrim,
                        gate = 0.dp,
                    )
                    .tap { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                IcMenu(MdInk, side = 18.dp)
            }
        }
    }
}

@Composable
internal fun PreviewFullscreen(
    code: String,
    kind: String,
    onClose: () -> Unit,
    baseUrl: String? = null,
) {
    val dark = kind == "svg"
    val bg = if (dark) MdPreviewBgDark else MdPreviewBg
    Dialog(
        onDismissRequest = onClose,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Box(Modifier.fillMaxSize().background(bg)) {
            WebPreview(
                code,
                kind,
                Modifier.fillMaxSize(),
                interactive = true,
                transparent = false,
                baseUrl = baseUrl,
            )

            Box(
                Modifier.align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(
                        RoundedCornerShape(12.dp),
                        tint = if (dark) MdScrimDark else MdScrim,
                        gate = 0.dp,
                    )
                    .tap { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                IcMenu(if (dark) OnAccent else MdInk, side = 18.dp)
            }
        }
    }
}