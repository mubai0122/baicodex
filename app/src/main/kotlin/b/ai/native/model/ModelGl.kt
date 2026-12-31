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
 * Native model preview pipeline behind the opengl and openes tiers.
 *
 * One handle owns a parsed mesh and its GL context, the render thread starts on attach and stops
 * on detach. Every call is a thin pass through to the C++ kernel, an unavailable library makes
 * open report an unusable handle so the host falls back to the page.
 */

package b.ai.native.model

import android.view.Surface

object ModelGl {

    // The kernel is the same shared object the rest of the native layer loads
    private val loaded: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    val available: Boolean
        get() = loaded

    // Parses the model file, a zero handle means no scene was created. gridDiv is the stored
    // ground grid density, it is baked into the helper buffer so it has to arrive before the build.
    fun open(path: String, engine: String, fov: Int, dist: Int, gridDiv: Int = 10): Long {
        if (!loaded) return 0L
        return runCatching { nativeOpen(path, engine, fov, dist, gridDiv) }.getOrDefault(0L)
    }

    fun close(handle: Long) {
        if (handle != 0L) runCatching { nativeClose(handle) }
    }

    // Starts drawing on the given surface, an empty answer means the pipeline is live
    fun attach(handle: Long, surface: Surface, width: Int, height: Int): String {
        if (handle == 0L) return "场景不可用"
        return runCatching { nativeAttach(handle, surface, width, height) }
            .getOrElse { "原生管线调用失败" }
    }

    fun detach(handle: Long) {
        if (handle != 0L) runCatching { nativeDetach(handle) }
    }

    fun resize(handle: Long, width: Int, height: Int) {
        if (handle != 0L && width > 0 && height > 0) runCatching { nativeResize(handle, width, height) }
    }

    fun orbit(handle: Long, dx: Float, dy: Float) {
        if (handle != 0L) runCatching { nativeOrbit(handle, dx, dy) }
    }

    fun zoom(handle: Long, scale: Float) {
        if (handle != 0L) runCatching { nativeZoom(handle, scale) }
    }

    fun tools(
        handle: Long,
        grid: Boolean,
        axes: Boolean,
        plane: Boolean,
        wire: Boolean,
        clip: Boolean,
        clipPos: Float,
        explode: Float,
        flat: Boolean,
        bg: Int,
        gridDiv: Int = 10,
    ) {
        if (handle == 0L) return
        runCatching {
            nativeTools(handle, grid, axes, plane, wire, clip, clipPos, explode, flat, bg, gridDiv)
        }
    }

    fun reset(handle: Long) {
        if (handle != 0L) runCatching { nativeReset(handle) }
    }

    // Timeline control of the clip the pipeline plays, seek is a fraction of the clip and a
    // negative value means no pending seek instead of a jump to the start
    fun anim(handle: Long, play: Boolean, loop: Boolean, seek: Float = -1f) {
        if (handle == 0L) return
        runCatching { nativeAnim(handle, play, loop, seek) }
    }

    // JSON playback snapshot the host timeline polls, an empty clip on a dead handle
    fun animInfo(handle: Long): String =
        if (handle == 0L) "{\"clips\":0,\"name\":\"\",\"duration\":0,\"time\":0,\"playing\":false}"
        else runCatching { nativeAnimInfo(handle) }
            .getOrDefault("{\"clips\":0,\"name\":\"\",\"duration\":0,\"time\":0,\"playing\":false}")

    // JSON snapshot of the pipeline state, empty when the kernel refused the call
    fun info(handle: Long): String =
        if (handle == 0L) "" else runCatching { nativeInfo(handle) }.getOrDefault("")
    // Camera and frame counter snapshot the host overlays poll, zeros on a dead handle
    fun stats(handle: Long): String =
        if (handle == 0L) "{\"yaw\":0,\"pitch\":0,\"dist\":0,\"frames\":0}"
        else runCatching { nativeStats(handle) }
            .getOrDefault("{\"yaw\":0,\"pitch\":0,\"dist\":0,\"frames\":0}")

    private external fun nativeOpen(
        path: String,
        engine: String,
        fov: Int,
        dist: Int,
        gridDiv: Int,
    ): Long

    private external fun nativeClose(handle: Long)

    private external fun nativeAttach(
        handle: Long,
        surface: Surface,
        width: Int,
        height: Int,
    ): String

    private external fun nativeDetach(handle: Long)

    private external fun nativeResize(handle: Long, width: Int, height: Int)

    private external fun nativeOrbit(handle: Long, dx: Float, dy: Float)

    private external fun nativeZoom(handle: Long, scale: Float)

    private external fun nativeTools(
        handle: Long,
        grid: Boolean,
        axes: Boolean,
        plane: Boolean,
        wire: Boolean,
        clip: Boolean,
        clipPos: Float,
        explode: Float,
        flat: Boolean,
        bg: Int,
        gridDiv: Int,
    )

    private external fun nativeAnim(handle: Long, play: Boolean, loop: Boolean, seek: Float)
    private external fun nativeAnimInfo(handle: Long): String

    private external fun nativeReset(handle: Long)
    private external fun nativeInfo(handle: Long): String
    private external fun nativeStats(handle: Long): String
}