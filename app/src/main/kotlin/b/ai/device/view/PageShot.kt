/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: PageShot.kt
 * Purpose: Renders one HTML source file into a PNG through a private WebView host.
 *
 * This host is deliberately separate from the browser tool: the browser tool keeps a long lived
 * WebView for page interaction, while this one is a one shot painter that only needs a layout
 * pass. The two viewport modes mirror how a mobile browser switches to desktop mode: the phone
 * mode keeps the system user agent and the device width, the desktop mode swaps in a desktop
 * user agent and a wide layout viewport of about 980 CSS pixels, which is where the "request
 * desktop site" switch in mobile browsers lands.
 */

package b.ai.device.view

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.view.View
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import b.ai.App
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.roundToInt

internal object PageShot {

    // The desktop user agent mobile browsers send when the desktop switch is on
    const val DESKTOP_UA =
        "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) " +
            "Chrome/119.0.0.0 Safari/537.36"

    // Width of the layout viewport in desktop mode, the same figure chrome uses for android
    const val DESKTOP_VIEWPORT = 980

    // Longest screenshot kept, a page taller than this is cut at this height
    const val MAX_TALL_FACTOR = 3

    // Hard guards so a broken page can not allocate an unbounded bitmap
    private const val MIN_SHOT_W = 360
    private const val MAX_SHOT_W = 1600
    private const val MAX_SHOT_H = 6000

    private val main = Handler(Looper.getMainLooper())

    // One result of one capture, width and height are zero when nothing was drawn
    data class Out(val ok: Boolean, val text: String, val width: Int = 0, val height: Int = 0)

    // Runs one blocking step on the main thread, null on timeout or failure
    private fun <T> onMain(ms: Long, block: () -> T): T? {
        if (Looper.myLooper() == Looper.getMainLooper()) return runCatching(block).getOrNull()
        var out: T? = null
        val gate = CountDownLatch(1)
        main.post {
            out = runCatching(block).getOrNull()
            gate.countDown()
        }
        return if (gate.await(ms, TimeUnit.MILLISECONDS)) out else null
    }

    // Builds a throwaway WebView configured for the requested viewport mode
    @SuppressLint("SetJavaScriptEnabled")
    private fun openView(pc: Boolean, settle: CountDownLatch): WebView {
        val ctx = App.act ?: App.self
        val w = WebView(ctx)
        val s = w.settings
        s.javaScriptEnabled = true
        s.domStorageEnabled = true
        // The capture is of the page itself, remote images can not be fetched offline anyway
        s.loadsImagesAutomatically = false
        s.blockNetworkImage = true
        s.cacheMode = WebSettings.LOAD_DEFAULT
        s.textZoom = 100
        if (pc) {
            // Desktop mode swaps the user agent and asks for the wide layout viewport
            s.userAgentString = DESKTOP_UA
            s.useWideViewPort = true
            s.loadWithOverviewMode = true
        } else {
            s.userAgentString = s.userAgentString.orEmpty() + " BaiAgent/1.8"
            s.useWideViewPort = false
            s.loadWithOverviewMode = false
        }
        w.webViewClient =
            object : WebViewClient() {
                override fun onPageFinished(v: WebView?, u: String?) {
                    settle.countDown()
                }

                // Remote bitmaps never load, answer them with an empty png so layout keeps going
                override fun shouldInterceptRequest(
                    v: WebView?,
                    r: WebResourceRequest?,
                ): WebResourceResponse? {
                    val u = r?.url?.toString().orEmpty()
                    if (!u.startsWith("file:")) return WebResourceResponse("image/png", null, null)
                    return null
                }
            }
        // A WebView draws itself only while it is part of a window, so it is parked off screen
        runCatching {
            val root = App.act?.window?.decorView as? ViewGroup ?: return@runCatching
            val dm = App.self.resources.displayMetrics
            w.alpha = 0f
            root.addView(w, ViewGroup.LayoutParams(dm.widthPixels, dm.heightPixels))
            w.translationX = -dm.widthPixels * 3f
        }
        return w
    }

    // Injects a viewport meta when the page carries none, the desktop mode asks for 980 CSS pixels
    private fun withViewport(html: String, pc: Boolean): String {
        if (Regex("(?i)<meta[^>]+name\\s*=\\s*[\"']?viewport").containsMatchIn(html)) return html
        val meta =
            if (pc) "<meta name=\"viewport\" content=\"width=$DESKTOP_VIEWPORT\">"
            else "<meta name=\"viewport\" content=\"width=device-width, initial-scale=1\">"
        val head = Regex("(?i)<head[^>]*>").find(html)
        if (head != null) {
            val at = head.range.last + 1
            return html.substring(0, at) + meta + html.substring(at)
        }
        // A fragment without a head still renders, the meta is simply prepended
        return meta + html
    }

    // Renders one HTML file to a PNG, the caller owns the target path
    fun render(html: String, target: File, pc: Boolean, waitMs: Long = 8000L, tall: Boolean = true): Out {
        val settle = CountDownLatch(1)
        val view =
            onMain(8000) { openView(pc, settle) }
                ?: return Out(false, "网页宿主没有起来（主线程不可用）")
        return try {
            val body = withViewport(html, pc)
            val ok =
                onMain(8000) {
                    view.loadDataWithBaseURL(
                        "file:///android_asset/",
                        body,
                        "text/html",
                        "utf-8",
                        null,
                    )
                    true
                } ?: false
            if (!ok) return Out(false, "网页载入失败")
            // Waiting for onPageFinished is enough, the settle delay covers the first layout
            val done = settle.await(waitMs, TimeUnit.MILLISECONDS)
            Thread.sleep(240)
            val bmp =
                onMain(9000) { shoot(view, pc, tall) }
                    ?: return Out(false, "布局失败：页面还没有可绘制的高度")
            return save(bmp, target, done)
        } finally {
            onMain(4000) {
                runCatching {
                    (view.parent as? ViewGroup)?.removeView(view)
                    view.destroy()
                }
            }
        }
    }

    // Measures, lays out and draws the view, the same path the browser tool uses for its shots
    private fun shoot(view: WebView, pc: Boolean, tall: Boolean): Bitmap? {
        val dm = App.self.resources.displayMetrics
        val w = (if (view.width > 1) view.width else dm.widthPixels).coerceIn(MIN_SHOT_W, MAX_SHOT_W)
        var h = dm.heightPixels.coerceAtLeast(640)
        if (tall) {
            val content =
                runCatching { (view.contentHeight * dm.density).roundToInt() }.getOrDefault(0)
            if (content > h) h = content.coerceAtMost(dm.heightPixels * MAX_TALL_FACTOR)
        }
        h = h.coerceIn(1, MAX_SHOT_H)
        view.measure(
            View.MeasureSpec.makeMeasureSpec(w, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(h, View.MeasureSpec.EXACTLY),
        )
        view.layout(0, 0, w, h)
        if (w <= 1 || h <= 1) return null
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // A page with no background paints nothing at all, so the backdrop is filled first
        c.drawColor(SvgRender.BG)
        view.draw(c)
        return bmp
    }

    // Writes the bitmap out and reports the result in the tool reply shape
    private fun save(bmp: Bitmap, target: File, settled: Boolean): Out {
        return try {
            target.parentFile?.mkdirs()
            val wrote =
                runCatching {
                    FileOutputStream(target).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
                    .getOrDefault(false)
            if (!wrote) return Out(false, "写文件失败：" + target.absolutePath)
            val w = bmp.width
            val h = bmp.height
            val notes = StringBuilder()
            // No page finished event in time means the capture may hold only the first paint
            if (!settled) notes.append("（等待页面加载超时，可能只截到首屏）")
            // A page that never painted leaves the backdrop untouched, worth telling the model
            if (looksBlank(bmp)) notes.append("（画面几乎是空白，页面可能没有可见内容）")
            val text =
                "已截图 HTML 为 PNG：" +
                    w +
                    "x" +
                    h +
                    "，" +
                    SvgRender.sizeText(target.length()) +
                    notes +
                    "\n图片路径: " +
                    target.absolutePath
            Out(true, text, w, h)
        } finally {
            bmp.recycle()
        }
    }

    // True when the capture only ever saw the backdrop, used to warn about an empty page
    private fun looksBlank(bmp: Bitmap): Boolean {
        val stepX = (bmp.width / 16).coerceAtLeast(1)
        val stepY = (bmp.height / 16).coerceAtLeast(1)
        var x = stepX / 2
        var total = 0
        var same = 0
        while (x < bmp.width) {
            var y = stepY / 2
            while (y < bmp.height) {
                val c = runCatching { bmp.getPixel(x, y) }.getOrDefault(SvgRender.BG)
                total++
                if (c == SvgRender.BG) same++
                y += stepY
            }
            x += stepX
        }
        return total > 0 && same == total
    }
}