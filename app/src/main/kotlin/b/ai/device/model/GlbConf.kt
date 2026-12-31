/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Stored configuration of the bundled 3d previewer.
 *
 * Every knob the viewer exposes in its drawer is also a default here, plus the appearance and
 * camera values the page can only read at boot (background tone, antialias, pixel ratio, fov,
 * fit distance). Values are clamped on both load and save so a hand edited file can never feed
 * the page a value it would not accept itself.
 */

package b.ai.device.model

import b.ai.core.cfg.io.Store
import b.ai.ui.theme.GlbStageBgArgb
import org.json.JSONObject

object GlbConf {
    private const val FILE = "glb.json"

    // Default stage tone comes from the theme file so no colour literal lives outside it
    val BG_DEFAULT: Int
        get() = GlbStageBgArgb
    const val DRAWER_W_MIN = 200
    const val DRAWER_W_MAX = 320
    const val DRAWER_H_MIN = 40
    const val DRAWER_H_MAX = 92
    const val POLL_MIN = 200
    const val POLL_MAX = 2000
    const val FOV_MIN = 20
    const val FOV_MAX = 90
    const val DIST_MIN = 80
    const val DIST_MAX = 200
    const val DPR_MIN = 1
    const val DPR_MAX = 3
    const val GRID_MIN = 4
    const val GRID_MAX = 40
    const val GRID_STEP = 2
    data class Cfg(
        val bg: Int = BG_DEFAULT,
        val drawerW: Int = 236,
        val drawerH: Int = 72,
        val antialias: Boolean = true,
        val dpr: Int = 2,
        val fov: Int = 42,
        val dist: Int = 135,
        val grid: Boolean = false,
        val axes: Boolean = false,
        val plane: Boolean = false,
        val wire: Boolean = false,
        val flat: Boolean = false,
        val clip: Boolean = false,
        val clipPos: Int = 50,
        val explode: Int = 0,
        val autoPlay: Boolean = true,
        val loop: Boolean = true,
        val pollMs: Int = 500,
        val exitConfirm: Boolean = true,
        val engine: String = GlbEngines.WEBVIEW,
        val gridDiv: Int = 10,
        val compass: Boolean = false,
        val zoomPad: Boolean = false,
        val perfPanel: Boolean = false,
    )

    @Volatile private var cache: Cfg? = null

    // Clamps every field into its own range, shared by load and save so both sides agree
    private fun norm(c: Cfg): Cfg =
        c.copy(
            bg = c.bg or 0xFF000000.toInt(),
            drawerW = c.drawerW.coerceIn(DRAWER_W_MIN, DRAWER_W_MAX),
            drawerH = c.drawerH.coerceIn(DRAWER_H_MIN, DRAWER_H_MAX),
            dpr = c.dpr.coerceIn(DPR_MIN, DPR_MAX),
            fov = c.fov.coerceIn(FOV_MIN, FOV_MAX),
            dist = c.dist.coerceIn(DIST_MIN, DIST_MAX),
            clipPos = c.clipPos.coerceIn(0, 100),
            explode = c.explode.coerceIn(0, 100),
            pollMs = c.pollMs.coerceIn(POLL_MIN, POLL_MAX),
            gridDiv = normGridDiv(c.gridDiv),
            engine = GlbEngines.norm(c.engine),
        )
    // The grid has to stay even, otherwise the two centre lines never line up with the origin
    fun normGridDiv(v: Int): Int =
        ((v / GRID_STEP) * GRID_STEP).coerceIn(GRID_MIN, GRID_MAX)

    fun load(): Cfg {
        cache?.let {
            return it
        }
        val raw = Store.read(FILE)
        val o = if (raw.isNullOrBlank()) null else runCatching { JSONObject(raw) }.getOrNull()
        val d = Cfg()
        val c =
            norm(
                Cfg(
                    bg = o?.optInt("bg", d.bg) ?: d.bg,
                    drawerW = o?.optInt("drawerW", d.drawerW) ?: d.drawerW,
                    drawerH = o?.optInt("drawerH", d.drawerH) ?: d.drawerH,
                    antialias = o?.optBoolean("antialias", d.antialias) ?: d.antialias,
                    dpr = o?.optInt("dpr", d.dpr) ?: d.dpr,
                    fov = o?.optInt("fov", d.fov) ?: d.fov,
                    dist = o?.optInt("dist", d.dist) ?: d.dist,
                    grid = o?.optBoolean("grid", d.grid) ?: d.grid,
                    axes = o?.optBoolean("axes", d.axes) ?: d.axes,
                    plane = o?.optBoolean("plane", d.plane) ?: d.plane,
                    wire = o?.optBoolean("wire", d.wire) ?: d.wire,
                    flat = o?.optBoolean("flat", d.flat) ?: d.flat,
                    clip = o?.optBoolean("clip", d.clip) ?: d.clip,
                    clipPos = o?.optInt("clipPos", d.clipPos) ?: d.clipPos,
                    explode = o?.optInt("explode", d.explode) ?: d.explode,
                    autoPlay = o?.optBoolean("autoPlay", d.autoPlay) ?: d.autoPlay,
                    loop = o?.optBoolean("loop", d.loop) ?: d.loop,
                    pollMs = o?.optInt("pollMs", d.pollMs) ?: d.pollMs,
                    exitConfirm = o?.optBoolean("exitConfirm", d.exitConfirm) ?: d.exitConfirm,
                    engine = o?.optString("engine", d.engine) ?: d.engine,
                    gridDiv = o?.optInt("gridDiv", d.gridDiv) ?: d.gridDiv,
                    compass = o?.optBoolean("compass", d.compass) ?: d.compass,
                    zoomPad = o?.optBoolean("zoomPad", d.zoomPad) ?: d.zoomPad,
                    perfPanel = o?.optBoolean("perfPanel", d.perfPanel) ?: d.perfPanel,
                )
            )
        cache = c
        return c
    }

    // Returns an empty string on success, otherwise the reason the file could not be written
    fun save(c: Cfg): String {
        val n = norm(c)
        val o =
            JSONObject()
                .put("bg", n.bg)
                .put("drawerW", n.drawerW)
                .put("drawerH", n.drawerH)
                .put("antialias", n.antialias)
                .put("dpr", n.dpr)
                .put("fov", n.fov)
                .put("dist", n.dist)
                .put("grid", n.grid)
                .put("axes", n.axes)
                .put("plane", n.plane)
                .put("wire", n.wire)
                .put("flat", n.flat)
                .put("clip", n.clip)
                .put("clipPos", n.clipPos)
                .put("explode", n.explode)
                .put("autoPlay", n.autoPlay)
                .put("loop", n.loop)
                .put("pollMs", n.pollMs)
                .put("exitConfirm", n.exitConfirm)
                .put("engine", n.engine)
                .put("gridDiv", n.gridDiv)
                .put("compass", n.compass)
                .put("zoomPad", n.zoomPad)
                .put("perfPanel", n.perfPanel)
        if (!Store.write(FILE, o.toString())) return "配置写不进磁盘"
        cache = null
        return ""
    }

    // Query string the page reads once at boot, only the values it cannot change at runtime
    fun pageQuery(c: Cfg): String {
        val n = norm(c)
        val bg = String.format("%06x", n.bg and 0xFFFFFF)
        return buildString {
            append("?bg=").append(bg)
            append("&fov=").append(n.fov)
            append("&dist=").append(n.dist)
            append("&dpr=").append(n.dpr)
            append("&aa=").append(if (n.antialias) 1 else 0)
            append("&play=").append(if (n.autoPlay) 1 else 0)
            append("&loop=").append(if (n.loop) 1 else 0)
            // The page only logs the tier and reports it in its probe; an unwired tier keeps
            // running on the WebView pipeline, the host states that on the settings page
            append("&engine=").append(n.engine)
            append("&gridDiv=").append(n.gridDiv)
            // Overlay switches only the page honours, the host keeps its own copies as well
            append("&compass=").append(if (n.compass) 1 else 0)
            append("&zoomPad=").append(if (n.zoomPad) 1 else 0)
            append("&perf=").append(if (n.perfPanel) 1 else 0)
        }
    }

    // Drawer state the previewer starts from, every switch mirrors one stored default
    fun defaultTools(c: Cfg): GlbToolsSeed =
        GlbToolsSeed(
            grid = c.grid,
            axes = c.axes,
            plane = c.plane,
            wire = c.wire,
            clip = c.clip,
            clipPos = c.clipPos.coerceIn(0, 100) / 100f,
            explode = c.explode.coerceIn(0, 100) / 100f,
            flat = c.flat,
            gridDiv = normGridDiv(c.gridDiv),
            compass = c.compass,
            zoomPad = c.zoomPad,
            perfPanel = c.perfPanel,
        )
}

// Plain value holder so this package stays free of the ui layer type
data class GlbToolsSeed(
    val grid: Boolean = false,
    val axes: Boolean = false,
    val plane: Boolean = false,
    val wire: Boolean = false,
    val clip: Boolean = false,
    val clipPos: Float = 0.5f,
    val explode: Float = 0f,
    val flat: Boolean = false,
    val gridDiv: Int = 10,
    val compass: Boolean = false,
    val zoomPad: Boolean = false,
    val perfPanel: Boolean = false,
)