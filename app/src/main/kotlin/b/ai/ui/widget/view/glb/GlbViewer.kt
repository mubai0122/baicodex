/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 06:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Three dimensional model viewer: the bundled three.js page renders a glb or gltf model that the
 * host streams through a small JavaScript bridge, and a side drawer toggles the display helpers
 * such as the grid, the reference axes, the ground plane, the orthographic view, clipping and the
 * exploded parts layout.
 */
package b.ai.ui.widget.view.glb

import android.annotation.SuppressLint
import android.util.Base64
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.R
import b.ai.core.data.log.Logs
import b.ai.device.model.GlbConf
import b.ai.device.model.GlbToolsSeed
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.ScrimBlack
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.theme.cardFace
import kotlinx.coroutines.delay
import org.json.JSONObject
import org.json.JSONTokener
import java.io.File
import java.io.RandomAccessFile
import top.yukonga.miuix.kmp.basic.Card
import top.yukonga.miuix.kmp.basic.CardDefaults
import top.yukonga.miuix.kmp.basic.Slider
import b.ai.ui.widget.base.IcChevron
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcSliders
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.tap
import b.ai.ui.widget.view.previewAssetUrl
import b.ai.ui.widget.view.previewResponse

private const val TAG_GLB = "GlbViewer"

internal const val GLB_VIEWER_ASSET = "preview/glb/viewer.html"

// Each model format loads its own page, both pages share the same rendering stage module
internal const val STL_VIEWER_ASSET = "preview/stl/viewer.html"

// Page that renders this model file, picked from the extension the host resolved
internal fun glbViewerAsset(path: String): String =
    if (path.substringAfterLast('.', "").lowercase() == "stl") STL_VIEWER_ASSET else GLB_VIEWER_ASSET

// Query the page reads once at boot, it carries the stored switches and the engine tier
internal fun glbViewerQuery(cfg: GlbConf.Cfg): String = GlbConf.pageQuery(cfg)

// Boot url of one model file, the asset page plus the stored boot options
internal fun glbViewerUrl(path: String, cfg: GlbConf.Cfg): String =
    previewAssetUrl(glbViewerAsset(path)) + glbViewerQuery(cfg)

// A path that resolves to no readable file never boots the page, it is reported instead
internal fun glbViewerMissing(path: String): Boolean =
    !runCatching { File(path).isFile }.getOrDefault(false)

// View switches the drawer owns, serialised into one call of the page side apply hook
internal data class GlbTools(
    val grid: Boolean = false,
    val axes: Boolean = false,
    val plane: Boolean = false,
    val wire: Boolean = false,
    val clip: Boolean = false,
    val clipPos: Float = 0.5f,
    val explode: Float = 0f,
    val flat: Boolean = false,
    val gridDiv: Int = 10,
    // Stage overlays the host draws itself, the page never reads these three
    val compass: Boolean = false,
    val zoomPad: Boolean = false,
    val perfPanel: Boolean = false,
)
// Drawer starting values come from the stored preview settings
internal fun glbToolsOf(seed: GlbToolsSeed): GlbTools =
    GlbTools(
        grid = seed.grid,
        axes = seed.axes,
        plane = seed.plane,
        wire = seed.wire,
        clip = seed.clip,
        clipPos = seed.clipPos,
        explode = seed.explode,
        flat = seed.flat,
        gridDiv = seed.gridDiv,
        compass = seed.compass,
        zoomPad = seed.zoomPad,
        perfPanel = seed.perfPanel,
    )

// JSON payload the page expects: exactly the keys applyTools reads, clamped to its own ranges
internal fun glbToolsJson(t: GlbTools): String =
    JSONObject()
        .put("grid", t.grid)
        .put("axes", t.axes)
        .put("plane", t.plane)
        .put("wire", t.wire)
        .put("clip", t.clip)
        .put("clipPos", t.clipPos.coerceIn(0f, 1f).toDouble())
        .put("explode", t.explode.coerceIn(0f, 1f).toDouble())
        .put("flat", t.flat)
        .put("gridDiv", GlbConf.normGridDiv(t.gridDiv))
        .toString()

// Animation metadata the page reports once the model parsed, clips == 0 hides the timeline
internal data class GlbAnim(
    val clips: Int = 0,
    val name: String = "",
    val duration: Float = 0f,
)

// Playback progress the host polls from the page so the timeline slider follows the clip
internal data class GlbAnimState(
    val clips: Int = 0,
    val name: String = "",
    val duration: Float = 0f,
    val time: Float = 0f,
    val playing: Boolean = false,
)

// Parses the page animation payload, a malformed answer degrades to a hidden timeline
internal fun parseGlbAnim(raw: String?): GlbAnim {
    if (raw.isNullOrBlank()) return GlbAnim()
    return runCatching {
        val o = JSONObject(raw)
        GlbAnim(
            clips = o.optInt("clips"),
            name = o.optString("name"),
            duration = o.optDouble("duration", 0.0).toFloat(),
        )
    }
        .getOrDefault(GlbAnim())
}

// Parses the page playback snapshot, unknown fields default to a paused zero position
internal fun parseGlbAnimState(raw: String?): GlbAnimState {
    if (raw.isNullOrBlank()) return GlbAnimState()
    return runCatching {
        val o = JSONObject(raw)
        GlbAnimState(
            clips = o.optInt("clips"),
            name = o.optString("name"),
            duration = o.optDouble("duration", 0.0).toFloat(),
            time = o.optDouble("time", 0.0).toFloat(),
            playing = o.optBoolean("playing"),
        )
    }
        .getOrDefault(GlbAnimState())
}

// evaluateJavascript hands back a json literal, unwrap it before any json parse
internal fun glbJsString(raw: String?): String {
    if (raw.isNullOrBlank() || raw == "null") return ""
    return runCatching { JSONTokener(raw).nextValue() as? String ?: "" }.getOrDefault("")
}

// Fraction of the clip already played, clamped so the slider never leaves its own range
internal fun glbTimelineFrac(time: Float, duration: Float): Float =
    if (duration <= 0f) 0f else (time / duration).coerceIn(0f, 1f)

// Margin under which the playhead counts as parked on the last frame of the clip
internal const val GLB_END_EPS = 0.02f

// True when the playhead sits on the last frame, the playback switch then restarts the clip
internal fun glbAtClipEnd(time: Float, duration: Float): Boolean =
    duration > 0f && time >= duration - GLB_END_EPS

// Seconds readout of the timeline, one decimal keeps the label stable while it ticks
internal fun glbTimeLabel(time: Float, duration: Float): String {
    val t = time.coerceIn(0f, maxOf(duration, 0f))
    return String.format("%.1f / %.1fs", t, duration.coerceAtLeast(0f))
}

// bridge that lets the page pull the model in chunks instead of fetching it over the network
internal class GlbBridge(
    private val path: String,
    private val onReady: () -> Unit,
    private val onAnim: (String) -> Unit = {},
) {
    // Counts bridge traffic so a multi megabyte transfer is summarised instead of spammed
    private var chunks = 0
    private var bytes = 0L

    @JavascriptInterface
    fun size(): Long {
        val n = runCatching { File(path).length() }.getOrDefault(0L)
        Logs.i(TAG_GLB, "bridge size=$n path=$path")
        return n
    }

    @JavascriptInterface
    fun read(off: Long, len: Int): String {
        val f = File(path)
        if (!f.isFile || off < 0L || len <= 0) {
            Logs.w(TAG_GLB, "read refused off=$off len=$len file=${f.isFile}")
            return ""
        }
        return runCatching {
            RandomAccessFile(f, "r").use { raf ->
                val start = off.coerceAtMost(raf.length())
                val n = minOf(len.toLong(), raf.length() - start).toInt()
                val buf = ByteArray(n)
                raf.seek(start)
                raf.readFully(buf)
                chunks++
                bytes += n
                Logs.d(TAG_GLB, "read off=$start n=$n total=$bytes chunks=$chunks")
                Base64.encodeToString(buf, Base64.NO_WRAP)
            }
        }
            .getOrElse {
                Logs.e(TAG_GLB, "read chunk failed off=$off len=$len", it)
                ""
            }
    }

    @JavascriptInterface
    fun ready() {
        Logs.i(TAG_GLB, "bridge ready chunks=$chunks bytes=$bytes")
        onReady()
    }

    @JavascriptInterface
    fun log(msg: String) {
        Logs.i(TAG_GLB, "page: $msg")
    }

    @JavascriptInterface
    fun anim(json: String) {
        Logs.i(TAG_GLB, "anim $json")
        onAnim(json)
    }
}

@Composable
fun GlbViewerDialog(path: String, onClose: () -> Unit) {
    // A file that vanished before the viewer opened is reported instead of a blank page
    if (glbViewerMissing(path)) {
        GlbMissingDialog(path, onClose)
        return
    }
    // The stored preview settings are read once per open, the drawer works on copies afterwards
    val cfg = remember(path) { GlbConf.load() }
    // A tier with a native pipeline draws on its own surface, the page keeps the rest
    val tier = remember(path, cfg.engine) { glbNativeEngine(cfg) }
    var pageFallback by remember(path, tier) { mutableStateOf(false) }
    if (tier.isNotEmpty() && !pageFallback) {
        GlbNativeDialog(
            path = path,
            cfg = cfg,
            tier = tier,
            onClose = onClose,
            onFallback = {
                // An attach failure drops back to the page instead of an empty stage
                Logs.w(TAG_GLB, "native tier=$tier failed, falling back to page")
                pageFallback = true
            },
        )
        return
    }
    GlbPageDialog(path, cfg, onClose)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun GlbPageDialog(path: String, cfg: GlbConf.Cfg, onClose: () -> Unit) {
    var ready by remember(path) { mutableStateOf(false) }
    var drawer by remember(path) { mutableStateOf(false) }
    var tools by remember(path) { mutableStateOf(glbToolsOf(GlbConf.defaultTools(cfg))) }
    var view by remember(path) { mutableStateOf<WebView?>(null) }
    // Clip metadata reported by the page, clips == 0 hides the timeline section entirely
    var anim by remember(path) { mutableStateOf(GlbAnim()) }
    var animState by remember(path) { mutableStateOf(GlbAnimState()) }
    var confirmExit by remember(path) { mutableStateOf(false) }
    // Camera snapshot and frame rate readout behind the compass and the performance panel
    var viewState by remember(path) { mutableStateOf(GlbViewState()) }
    var perf by remember(path) { mutableStateOf(GlbPerf()) }
    // The page is loaded from its own https asset url so its relative module imports keep a
    // normal origin and are answered by the intercepting asset route; the stored settings ride
    // along as a query string because the page reads them once at boot
    val asset = remember(path) { glbViewerUrl(path, cfg) }
    val stageBg = remember(cfg) { Color(cfg.bg) }
    val stageArgb = remember(cfg) { cfg.bg or 0xFF000000.toInt() }

    // Every open is traced so a blank viewer always leaves a readable trail in the log file
    LaunchedEffect(path) { Logs.i(TAG_GLB, "open path=$path asset=$asset cfg=$cfg") }

    // Back unwinds one layer at a time: the confirmation, then the drawer, then the confirmation
    // again for the preview itself, so a stray back press never drops the loaded model
    fun requestBack() {
        if (confirmExit) confirmExit = false
        else if (drawer) drawer = false
        // A config that turns the confirmation off closes straight away
        else if (cfg.exitConfirm) confirmExit = true
        else onClose()
    }

    // An exit request from a button or the close affordance, the config decides if it asks first
    fun requestExit() {
        if (cfg.exitConfirm) confirmExit = true else onClose()
    }

    // Every tool change is pushed straight into the page, the view stays the single source of truth
    LaunchedEffect(ready, tools) {
        if (ready) view?.evaluateJavascript("window.GlbApp&&window.GlbApp.apply(${glbToolsJson(tools)})", null)
    }

    // While a clip exists the timeline polls the page, a still model never polls
    LaunchedEffect(ready, anim.clips) {
        if (!ready || anim.clips <= 0) return@LaunchedEffect
        while (true) {
            view?.evaluateJavascript("window.GlbAnim?window.GlbAnim():''") { raw ->
                val s = parseGlbAnimState(glbJsString(raw))
                if (s.clips > 0) animState = s
            }
            delay(cfg.pollMs.toLong())
        }
    }

    // Camera polling runs only while one of the overlays that needs it is on
    LaunchedEffect(ready, tools.compass, tools.perfPanel) {
        if (!ready || !(tools.compass || tools.perfPanel)) return@LaunchedEffect
        while (true) {
            view?.evaluateJavascript("window.GlbView?window.GlbView():''") { raw ->
                val s = parseGlbView(glbJsString(raw))
                viewState = s
            }
            delay(GLB_PERF_SAMPLE_MS)
        }
    }
    // The performance panel samples the process itself, the frame count comes from the page
    LaunchedEffect(ready, tools.perfPanel) {
        if (!ready || !tools.perfPanel) return@LaunchedEffect
        glbPerfRun(frames = { viewState.frames }) { perf = it }
    }
    // A timeline drag seeks the mixer, the page then keeps advancing from that position
    fun seek(f: Float) {
        animState = animState.copy(time = f * anim.duration)
        view?.evaluateJavascript("window.GlbApp&&window.GlbApp.seek($f)", null)
    }

    fun setPlaying(on: Boolean) {
        animState = animState.copy(playing = on)
        view?.evaluateJavascript("window.GlbApp&&window.GlbApp.play($on)", null)
    }

    Dialog(
        onDismissRequest = { requestBack() },
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(stageBg)) {
            key(path) {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            // An opaque view background keeps the page on the ordinary render path;
                            // a transparent one makes Chromium composite through an alpha surface and
                            // the webgl texture layer is dropped on this WebView build
                            setBackgroundColor(stageArgb)
                            Logs.i(
                                TAG_GLB,
                                "webview bg=opaque ${Integer.toHexString(stageArgb)}" +
                                    " hw=$isHardwareAccelerated layer=${layerType}",
                            )
                            isFocusable = true
                            isFocusableInTouchMode = true
                            overScrollMode = WebView.OVER_SCROLL_NEVER
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = false
                            settings.allowFileAccess = false
                            settings.allowContentAccess = false
                            settings.setSupportZoom(false)
                            settings.builtInZoomControls = false
                            settings.textZoom = 100
                            // Page and model are both local: network loads stay enabled so the
                            // intercepted preview.local requests are not dropped before interception
                            webChromeClient =
                                object : WebChromeClient() {
                                    override fun onConsoleMessage(
                                        m: android.webkit.ConsoleMessage,
                                    ): Boolean {
                                        Logs.i(
                                            TAG_GLB,
                                            "console ${m.messageLevel()}: ${m.message()} @${m.lineNumber()}",
                                        )
                                        return true
                                    }
                                }
                            addJavascriptInterface(
                                GlbBridge(
                                    path = path,
                                    onReady = { post { ready = true } },
                                    onAnim = { raw ->
                                        // The page reports its clip once the model parsed, the toast
                                        // driven timeline then polls the playback snapshot
                                        post {
                                            val a = parseGlbAnim(raw)
                                            anim = a
                                            animState =
                                                GlbAnimState(
                                                    clips = a.clips,
                                                    name = a.name,
                                                    duration = a.duration,
                                                    playing = a.clips > 0,
                                                )
                                        }
                                    },
                                ),
                                "BaiGlb",
                            )
                            webViewClient =
                                object : WebViewClient() {
                                    override fun shouldInterceptRequest(
                                        v: WebView,
                                        request: WebResourceRequest,
                                    ): WebResourceResponse? {
                                        val u = request.url.toString()
                                        val r = previewResponse(u, null)
                                        Logs.i(
                                            TAG_GLB,
                                            "req $u -> ${r?.statusCode ?: -1} ${r?.mimeType ?: "null"}",
                                        )
                                        return r
                                    }

                                    override fun onPageFinished(view: WebView, url: String?) {
                                        // The webview bg line above runs inside the factory block where
                                        // the view is not attached yet, so the hardware flag reads false
                                        // there. Repeat it here so the log reflects the real compositor.
                                        Logs.i(
                                            TAG_GLB,
                                            "page finished url=$url" +
                                                " hw=${view.isHardwareAccelerated} layer=${view.layerType}",
                                        )
                                        // Probe the live document so a silent page still reports its state
                                        val probe =
                                            "(function(){var h=document.getElementById('hint');" +
                                                "return document.readyState+' | hint='+(h?h.textContent:'none')" +
                                                "+' | canvas='+document.querySelectorAll('canvas').length" +
                                                "+' | mod='+(window.__glbModule===true);})()"
                                        view.evaluateJavascript(probe) { r -> Logs.i(TAG_GLB, "probe $r") }
                                        // A second probe shows whether the module ever booted
                                        view.postDelayed(
                                            {
                                                view.evaluateJavascript(probe) { r ->
                                                    Logs.i(TAG_GLB, "probe2 $r")
                                                }
                                                view.evaluateJavascript(
                                                    "window.GlbProbe?window.GlbProbe():'no-probe'"
                                                ) { r -> Logs.i(TAG_GLB, "scene $r") }
                                                view.evaluateJavascript(
                                                    "window.GlbPixels?window.GlbPixels():'no-pixels'"
                                                ) { r -> Logs.i(TAG_GLB, "pixels $r") }
                                                view.evaluateJavascript(
                                                    "window.GlbStage?window.GlbStage():'no-stage'"
                                                ) { r -> Logs.i(TAG_GLB, "stage $r") }
                                            },
                                            3000L,
                                        )
                                    }

                                    override fun onReceivedError(
                                        v: WebView,
                                        request: WebResourceRequest,
                                        error: android.webkit.WebResourceError,
                                    ) {
                                        Logs.e(
                                            TAG_GLB,
                                            "page error ${error.errorCode} ${error.description} url=${request.url}",
                                        )
                                    }
                                }
                            loadUrl(asset)
                        }
                            .also { view = it }
                    },
                )
            }

            // Close affordance stays top left, mirroring the other built in viewers
            Box(
                Modifier.align(Alignment.TopStart)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceCard, gate = 0.dp)
                    .tap { requestExit() },
                contentAlignment = Alignment.Center,
            ) {
                IcClose(TextPrimary, side = 16.dp)
            }
            // Compass sits below the close affordance so the two never overlap
            if (tools.compass) GlbCompass(
                state = viewState,
                modifier = Modifier.align(Alignment.TopStart).statusBarsPadding().padding(top = 56.dp, start = 10.dp),
            )
            // Zoom buttons stay clear of the drawer on the right edge
            if (tools.zoomPad) GlbZoomPad(
                onZoom = { inward ->
                    view?.evaluateJavascript(
                        "window.GlbApp&&window.GlbApp.zoom(${glbZoomFactor(inward)})",
                        null,
                    )
                },
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 12.dp, bottom = 90.dp),
            )
            // Performance readout sits bottom left, above the gesture bar
            if (tools.perfPanel) GlbPerfPanel(
                perf = perf,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 12.dp, bottom = 24.dp),
            )

            if (drawer) GlbToolDrawer(
                tools = tools,
                anim = anim,
                animState = animState,
                widthDp = cfg.drawerW,
                heightPct = cfg.drawerH,
                onChange = { tools = it },
                onSeek = { seek(it) },
                onPlaying = { setPlaying(it) },
                onReset = {
                    tools = GlbTools()
                    view?.evaluateJavascript("window.GlbApp&&window.GlbApp.reset()", null)
                },
                onExit = { requestExit() },
                modifier = Modifier.align(Alignment.CenterEnd),
            )

            Box(
                Modifier.align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(10.dp)
                    .size(38.dp)
                    .liquidBg(CircleShape, tint = if (drawer) AccentBlue else SurfaceCard, gate = 0.dp)
                    .tap { drawer = !drawer },
                contentAlignment = Alignment.Center,
            ) {
                IcSliders(if (drawer) OnAccent else TextPrimary, side = 17.dp)
            }

            // An exit always asks once more, an accidental tap never drops the loaded model;
            // the layer stays last so the scrim covers every control behind it
            if (confirmExit) GlbExitConfirm(
                onCancel = { confirmExit = false },
                onConfirm = {
                    confirmExit = false
                    drawer = false
                    onClose()
                },
            )
        }
    }
}

@Composable
internal fun GlbToolDrawer(
    tools: GlbTools,
    anim: GlbAnim,
    animState: GlbAnimState,
    widthDp: Int,
    heightPct: Int,
    onChange: (GlbTools) -> Unit,
    onSeek: (Float) -> Unit,
    onPlaying: (Boolean) -> Unit,
    onReset: () -> Unit,
    onExit: () -> Unit,
    modifier: Modifier = Modifier,
) {
    // Sections fold on their own header so the drawer stays short on a small screen
    var openDisplay by remember { mutableStateOf(true) }
    var openGeom by remember { mutableStateOf(true) }
    var openAnim by remember { mutableStateOf(true) }
    // Overlay switches stay folded by default so the tool list keeps its usual height
    var openOverlay by remember { mutableStateOf(false) }

    // Cap the panel height so the top bar and bottom edge stay reachable
    val screenH = LocalConfiguration.current.screenHeightDp
    val maxH = (screenH * heightPct.coerceIn(GlbConf.DRAWER_H_MIN, GlbConf.DRAWER_H_MAX) / 100).dp

    Column(
        modifier
            .heightIn(max = maxH)
            .width(widthDp.coerceIn(GlbConf.DRAWER_W_MIN, GlbConf.DRAWER_W_MAX).dp)
            .padding(vertical = 10.dp)
            .liquidBg(RoundedCornerShape(16.dp), tint = SurfaceCard, gate = 0.dp)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 12.dp),
    ) {
        Text(
            stringResource(R.string.glb_tools),
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
        )
        GlbSection(stringResource(R.string.glb_sec_display), openDisplay, { openDisplay = !openDisplay }) {
            GlbSwitchRow(stringResource(R.string.glb_grid), tools.grid) { onChange(tools.copy(grid = it)) }
            // The division count only matters while the grid is drawn, so it folds with its switch
            AnimatedVisibility(
                visible = tools.grid,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                GlbDivRow(
                    stringResource(R.string.glb_conf_grid_div),
                    tools.gridDiv,
                ) { onChange(tools.copy(gridDiv = it)) }
            }
            GlbSwitchRow(stringResource(R.string.glb_axes), tools.axes) { onChange(tools.copy(axes = it)) }
            GlbSwitchRow(stringResource(R.string.glb_plane), tools.plane) { onChange(tools.copy(plane = it)) }
        }
        GlbSection(stringResource(R.string.glb_sec_geom), openGeom, { openGeom = !openGeom }) {
            GlbSwitchRow(stringResource(R.string.glb_wire), tools.wire) { onChange(tools.copy(wire = it)) }
            GlbSwitchRow(stringResource(R.string.glb_dim), tools.flat) { onChange(tools.copy(flat = it)) }
            GlbSwitchRow(stringResource(R.string.glb_clip), tools.clip) { onChange(tools.copy(clip = it)) }
            AnimatedVisibility(visible = tools.clip, enter = expandVertically() + fadeIn(), exit = shrinkVertically() + fadeOut()) {
                GlbSliderRow(
                    stringResource(R.string.glb_clip_pos),
                    tools.clipPos,
                    "${(tools.clipPos * 100).toInt()}%",
                ) { onChange(tools.copy(clipPos = it)) }
            }
            GlbSwitchRow(stringResource(R.string.glb_explode_on), tools.explode > 0f) {
                onChange(tools.copy(explode = if (it) 0.5f else 0f))
            }
            AnimatedVisibility(
                visible = tools.explode > 0f,
                enter = expandVertically() + fadeIn(),
                exit = shrinkVertically() + fadeOut(),
            ) {
                GlbSliderRow(
                    stringResource(R.string.glb_explode),
                    tools.explode,
                    "${(tools.explode * 100).toInt()}%",
                ) { onChange(tools.copy(explode = it)) }
            }
        }
        // A still model hides the whole animation section instead of showing a dead slider
        if (anim.clips > 0)
            GlbSection(stringResource(R.string.glb_sec_anim), openAnim, { openAnim = !openAnim }) {
                GlbSwitchRow(stringResource(R.string.glb_play), animState.playing, onPlaying)
                GlbSliderRow(
                    anim.name.ifBlank { stringResource(R.string.glb_sec_anim) },
                    glbTimelineFrac(animState.time, anim.duration),
                    glbTimeLabel(animState.time, anim.duration),
                ) { onSeek(it) }
            }
        // Stage overlays live here now so the user switches them on where the stage is in view
        GlbSection(stringResource(R.string.glb_conf_sec_overlay), openOverlay, { openOverlay = !openOverlay }) {
            GlbSwitchRow(stringResource(R.string.glb_conf_compass), tools.compass) {
                onChange(tools.copy(compass = it))
            }
            GlbSwitchRow(stringResource(R.string.glb_conf_zoom_pad), tools.zoomPad) {
                onChange(tools.copy(zoomPad = it))
            }
            GlbSwitchRow(stringResource(R.string.glb_conf_perf), tools.perfPanel) {
                onChange(tools.copy(perfPanel = it))
            }
        }
        Spacer(Modifier.height(6.dp))
        GlbActionRow(stringResource(R.string.glb_reset), AccentBlue, onReset)
        Spacer(Modifier.height(6.dp))
        GlbActionRow(stringResource(R.string.glb_exit), DangerRed, onExit)
    }
}

@Composable
private fun GlbSection(
    title: String,
    open: Boolean,
    onToggle: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        cornerRadius = 14.dp,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
        colors = CardDefaults.defaultColors(color = cardFace(SurfaceCard)),
    ) {
        Row(
            Modifier.fillMaxWidth().tap { onToggle() }.padding(vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                title,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            IcChevron(TextSecondary, down = open, side = 12.dp)
        }
        AnimatedVisibility(
            visible = open,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut(),
        ) {
            Column(Modifier.fillMaxWidth(), content = content)
        }
    }
}

@Composable
private fun GlbSwitchRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    Row(
        Modifier.fillMaxWidth().tap { onChange(!checked) }.padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, fontSize = 12.5.sp, color = TextPrimary, modifier = Modifier.weight(1f))
        SeSwitch(checked = checked, onCheckedChange = { onChange(it) })
    }
}

@Composable
private fun GlbSliderRow(label: String, value: Float, text: String, onChange: (Float) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(label, fontSize = 11.sp, color = TextSecondary, modifier = Modifier.weight(1f))
            Text(text, fontSize = 11.sp, color = TextSecondary)
        }
        Slider(
            value = value.coerceIn(0f, 1f),
            onValueChange = onChange,
            modifier = Modifier.fillMaxWidth(),
            valueRange = 0f..1f,
        )
    }
}

// Number of slider steps between the smallest and the largest stored grid division
private val GLB_DIV_STEPS = (GlbConf.GRID_MAX - GlbConf.GRID_MIN) / GlbConf.GRID_STEP

// Grid division row: the slider runs over the allowed even steps, the label shows the cell count
@Composable
private fun GlbDivRow(label: String, value: Int, onChange: (Int) -> Unit) {
    GlbSliderRow(
        label = label,
        value = glbDivFrac(value),
        text = "${GlbConf.normGridDiv(value)}",
    ) { frac -> onChange(glbDivOf(frac)) }
}

// Position of one division count on the slider, the range is the stored even range
internal fun glbDivFrac(div: Int): Float {
    val step = (GlbConf.normGridDiv(div) - GlbConf.GRID_MIN) / GlbConf.GRID_STEP
    return step.toFloat() / GLB_DIV_STEPS.toFloat()
}

// Slider fraction back to the nearest allowed even division count
internal fun glbDivOf(frac: Float): Int {
    val step = Math.round(frac.coerceIn(0f, 1f) * GLB_DIV_STEPS)
    return GlbConf.normGridDiv(GlbConf.GRID_MIN + step * GlbConf.GRID_STEP)
}

@Composable
private fun GlbActionRow(
    label: String,
    tone: Color,
    onClick: () -> Unit,
    fill: Color = SurfaceMuted,
) {
    Card(
        modifier = Modifier.fillMaxWidth().tap { onClick() },
        cornerRadius = 12.dp,
        insideMargin = PaddingValues(vertical = 9.dp),
        colors = CardDefaults.defaultColors(color = if (fill == SurfaceMuted) cardFace(SurfaceMuted) else fill),
    ) {
        Text(
            label,
            fontSize = 12.5.sp,
            color = tone,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
internal fun GlbExitConfirm(onCancel: () -> Unit, onConfirm: () -> Unit) {
    Box(
        Modifier.fillMaxSize().background(ScrimBlack.copy(alpha = 0.5f)).tap { onCancel() },
        contentAlignment = Alignment.Center,
    ) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp).tap {},
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(18.dp),
            colors = CardDefaults.defaultColors(color = cardFace(SurfaceCard)),
        ) {
            Text(
                stringResource(R.string.glb_exit_confirm_t),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.glb_exit_confirm_d),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(14.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Box(Modifier.weight(1f)) {
                    GlbActionRow(stringResource(R.string.dw_cancel), TextPrimary, onCancel)
                }
                Box(Modifier.weight(1f)) {
                    GlbActionRow(stringResource(R.string.glb_exit), OnAccent, onConfirm, fill = AccentBlue)
                }
            }
        }
    }
}

@Composable
private fun GlbMissingDialog(path: String, onClose: () -> Unit) {
    Logs.w(TAG_GLB, "missing file path=$path")
    Dialog(onDismissRequest = { onClose() }) {
        Card(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 36.dp),
            cornerRadius = 16.dp,
            insideMargin = PaddingValues(18.dp),
            colors = CardDefaults.defaultColors(color = cardFace(SurfaceCard)),
        ) {
            Text(
                stringResource(R.string.glb_gone_t),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.height(8.dp))
            // The full path is shown so the user can tell which file was moved away
            Text(
                path,
                fontSize = 11.sp,
                lineHeight = 16.sp,
                color = TextSecondary,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(Modifier.height(8.dp))
            Text(
                stringResource(R.string.ps_gone),
                fontSize = 12.sp,
                lineHeight = 18.sp,
                color = DangerRed,
            )
            Spacer(Modifier.height(14.dp))
            GlbActionRow(stringResource(R.string.ms_multi_ok), TextPrimary, onClose)
        }
    }
}