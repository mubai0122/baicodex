/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Native surface host of the model viewer.
 *
 * The wired tiers draw through the C++ EGL pipeline instead of the bundled page, so the stage is
 * a plain SurfaceView the kernel renders into while Compose keeps the drawer, the close affordance
 * and the exit confirmation. A tier without a pipeline and a failed attach both fall back to the
 * WebView dialog, so the user never lands on an empty stage.
 */

package b.ai.ui.widget.view.glb

import android.view.Surface
import android.view.SurfaceHolder
import android.view.SurfaceView
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import b.ai.core.data.log.Logs
import b.ai.device.model.GlbConf
import b.ai.device.model.GlbEngines
import b.ai.native.model.ModelGl
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceCard
import b.ai.ui.theme.TextPrimary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.IcSliders
import b.ai.ui.widget.base.tap

private const val TAG_GLB_NATIVE = "GlbViewer"

// Tier that draws through the native pipeline, an empty answer keeps the WebView page
internal fun glbNativeEngine(cfg: GlbConf.Cfg): String {
    if (!ModelGl.available) return ""
    val id = GlbEngines.norm(cfg.engine)
    return if (GlbEngines.available(id)) id else ""
}

@Composable
internal fun GlbNativeDialog(
    path: String,
    cfg: GlbConf.Cfg,
    tier: String,
    onClose: () -> Unit,
    onFallback: () -> Unit,
) {
    // The scene handle is owned by this composable, the native side frees the mesh on close
    var handle by remember(path, tier) { mutableStateOf(0L) }
    var surface by remember(path, tier) { mutableStateOf<Surface?>(null) }
    var viewW by remember(path, tier) { mutableStateOf(0) }
    var viewH by remember(path, tier) { mutableStateOf(0) }
    var ready by remember(path, tier) { mutableStateOf(false) }
    var drawer by remember(path) { mutableStateOf(false) }
    var confirmExit by remember(path) { mutableStateOf(false) }
    var tools by remember(path) { mutableStateOf(glbToolsOf(GlbConf.defaultTools(cfg))) }
    // Camera snapshot and frame rate readout behind the compass and the performance panel
    var viewState by remember(path) { mutableStateOf(GlbViewState()) }
    var perf by remember(path) { mutableStateOf(GlbPerf()) }
    // Clip metadata and playback progress of the native pipeline, clips == 0 hides the timeline
    var anim by remember(path, tier) { mutableStateOf(GlbAnim()) }
    var animState by remember(path, tier) { mutableStateOf(GlbAnimState()) }
    // Playback switch the drawer flips, the pipeline starts playing when the config allows it
    var animPlay by remember(path, tier) { mutableStateOf(cfg.autoPlay) }
    val stageBg = remember(cfg) { Color(cfg.bg) }
    // Decoding a multi megabyte model never runs on the main thread
    LaunchedEffect(path, tier) {
        // The grid density is baked into the helper buffer, so the pipeline needs it at open time
        val h = withContext(Dispatchers.IO) { ModelGl.open(path, tier, cfg.fov, cfg.dist, cfg.gridDiv) }
        handle = h
        Logs.i(TAG_GLB_NATIVE, "native open tier=$tier handle=$h info=${ModelGl.info(h)}")
    }

    // The pipeline starts once both the scene and the surface are there
    LaunchedEffect(handle, surface, viewW, viewH) {
        val h = handle
        val win = surface
        if (h == 0L || win == null || viewW <= 0 || viewH <= 0) return@LaunchedEffect
        val err = withContext(Dispatchers.IO) { ModelGl.attach(h, win, viewW, viewH) }
        Logs.i(TAG_GLB_NATIVE, "native attach tier=$tier err=$err info=${ModelGl.info(h)}")
        if (err.isEmpty()) ready = true else onFallback()
    }

    // Every drawer switch is pushed straight into the pipeline
    LaunchedEffect(handle, tools, cfg.bg) {
        if (handle == 0L) return@LaunchedEffect
        ModelGl.tools(
            handle,
            tools.grid,
            tools.axes,
            tools.plane,
            tools.wire,
            tools.clip,
            tools.clipPos,
            tools.explode,
            tools.flat,
            cfg.bg,
            tools.gridDiv,
        )
    }

    // The drawer playback switch reaches the pipeline, a seek is a one shot fraction of the clip
    LaunchedEffect(handle, ready, animPlay, cfg.loop) {
        if (handle == 0L || !ready) return@LaunchedEffect
        ModelGl.anim(handle, animPlay, cfg.loop)
    }
    // While a clip exists the timeline polls the pipeline, a still model never polls
    LaunchedEffect(handle, ready, anim.clips) {
        if (handle == 0L || !ready || anim.clips <= 0) return@LaunchedEffect
        while (true) {
            val s = parseGlbAnimState(withContext(Dispatchers.IO) { ModelGl.animInfo(handle) })
            if (s.clips > 0) animState = s
            delay(cfg.pollMs.toLong())
        }
    }
    // The clip metadata is read once the pipeline drew its first frame, clips == 0 hides it
    LaunchedEffect(handle, ready) {
        if (handle == 0L || !ready) return@LaunchedEffect
        val s = parseGlbAnimState(withContext(Dispatchers.IO) { ModelGl.animInfo(handle) })
        if (s.clips > 0) {
            anim = GlbAnim(clips = s.clips, name = s.name, duration = s.duration)
            animState = s
        }
    }

    // Camera and frame counter of the pipeline feed both overlays through one poll
    LaunchedEffect(handle, ready, tools.compass, tools.perfPanel) {
        if (handle == 0L || !ready || !(tools.compass || tools.perfPanel)) return@LaunchedEffect
        while (true) {
            val raw = withContext(Dispatchers.IO) { ModelGl.stats(handle) }
            viewState = parseGlbView(raw)
            delay(GLB_PERF_SAMPLE_MS)
        }
    }
    // The performance panel samples the process itself, the frame count comes from the pipeline
    LaunchedEffect(handle, ready, tools.perfPanel) {
        if (handle == 0L || !ready || !tools.perfPanel) return@LaunchedEffect
        glbPerfRun(frames = { viewState.frames }) { perf = it }
    }
    // Closing the dialog drops the render thread before the mesh is freed
    DisposableEffect(path, tier) {
        onDispose {
            ModelGl.close(handle)
            Logs.i(TAG_GLB_NATIVE, "native close tier=$tier")
        }
    }

    // Back unwinds the confirmation first, then the drawer, then the preview itself
    fun requestBack() {
        if (confirmExit) confirmExit = false
        else if (drawer) drawer = false
        else if (cfg.exitConfirm) confirmExit = true
        else onClose()
    }

    fun requestExit() {
        if (cfg.exitConfirm) confirmExit = true else onClose()
    }

    Dialog(
        onDismissRequest = { requestBack() },
        properties =
            DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false),
    ) {
        Box(Modifier.fillMaxSize().background(stageBg)) {
            AndroidView(
                modifier =
                    Modifier.fillMaxSize().pointerInput(handle) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            val h = handle
                            if (h == 0L) return@detectTransformGestures
                            // A drag orbits, a pinch dollies the camera in or out
                            if (pan.x != 0f || pan.y != 0f) ModelGl.orbit(h, pan.x, pan.y)
                            if (zoom != 1f) ModelGl.zoom(h, 1f / zoom)
                        }
                    },
                factory = { ctx ->
                    SurfaceView(ctx).apply {
                        holder.addCallback(
                            object : SurfaceHolder.Callback {
                                override fun surfaceCreated(h: SurfaceHolder) {
                                    surface = h.surface
                                }

                                override fun surfaceChanged(h: SurfaceHolder, format: Int, w: Int, hh: Int) {
                                    surface = h.surface
                                    viewW = w
                                    viewH = hh
                                    // A rotation reaches here with the context still alive
                                    val hd = handle
                                    if (hd != 0L && ready) ModelGl.resize(hd, w, hh)
                                }

                                override fun surfaceDestroyed(h: SurfaceHolder) {
                                    // The GL surface must be gone before the window is dropped
                                    ModelGl.detach(handle)
                                    ready = false
                                    surface = null
                                }
                            }
                        )
                    }
                },
            )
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
                modifier =
                    Modifier.align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = 56.dp, start = 10.dp),
            )
            // Zoom buttons drive the same dolly call the pinch gesture uses
            if (tools.zoomPad) GlbZoomPad(
                onZoom = { inward ->
                    if (handle != 0L) ModelGl.zoom(handle, glbZoomFactor(inward))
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
                // A seek is a one shot fraction of the clip, the switch toggles playback
                onSeek = { f -> if (handle != 0L) ModelGl.anim(handle, animPlay, cfg.loop, f) },
                onPlaying = { on ->
                    animPlay = on
                    if (handle != 0L) {
                        // A clip parked on its last frame restarts from the head instead of idling
                        val atEnd = glbAtClipEnd(animState.time, animState.duration)
                        if (on && atEnd) ModelGl.anim(handle, true, cfg.loop, 0f)
                        else ModelGl.anim(handle, on, cfg.loop)
                    }
                },
                onReset = {
                    tools = GlbTools()
                    ModelGl.reset(handle)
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