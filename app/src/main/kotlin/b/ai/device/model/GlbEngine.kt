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
 * Render engine tiers of the bundled model previewer.
 *
 * Rust and C++ are the implementation languages of these backends, never a tier of their own, so
 * the list only holds rendering paths. The id is stored in glb.json and rides the page query, an
 * unknown id always falls back to webview, and a tier whose native pipeline is not wired in yet
 * keeps the selection while the WebView page keeps doing the drawing.
 */

package b.ai.device.model

import b.ai.R
import b.ai.native.model.ModelKernel
import org.json.JSONArray

// One rendering path the settings page offers, label and description resolve to string resources
data class GlbEngine(
    val id: String,
    val labelRes: Int,
    val descRes: Int,
)

object GlbEngines {
    const val WEBVIEW = "webview"
    const val OPENGL = "opengl"
    const val OPENES = "openes"
    const val VULKAN = "vulkan"
    // Display order of the settings page, the native tables list the same ids in the same order
    val ORDER = listOf(WEBVIEW, OPENGL, OPENES, VULKAN)
    val ALL =
        listOf(
            GlbEngine(WEBVIEW, R.string.m3dr_webview, R.string.m3dr_webview_d),
            GlbEngine(OPENGL, R.string.m3dr_opengl, R.string.m3dr_opengl_d),
            GlbEngine(OPENES, R.string.m3dr_openes, R.string.m3dr_openes_d),
            GlbEngine(VULKAN, R.string.m3dr_vulkan, R.string.m3dr_vulkan_d),
        )

    // Probe flag shared with the Rust and C++ tables: the id is part of the registry
    const val F_KNOWN = 1

    // Probe flag shared with the Rust and C++ tables: a native pipeline is compiled into the build
    const val F_NATIVE = 2

    // Lowercase and trim, an unknown id is reported as webview instead of being guessed
    fun norm(id: String): String {
        val key = id.trim().lowercase()
        return if (ORDER.contains(key)) key else WEBVIEW
    }

    // Label of the tier, an unknown id shows the webview label
    fun labelRes(id: String): Int = ALL.firstOrNull { it.id == norm(id) }?.labelRes ?: R.string.m3dr_webview

    // Description of the tier, an unknown id shows the webview description
    fun descRes(id: String): Int = ALL.firstOrNull { it.id == norm(id) }?.descRes ?: R.string.m3dr_webview_d

    // Lowercase and trim without any fallback, an unknown id stays unknown
    fun raw(id: String): String = id.trim().lowercase()

    // Capability bits of the tier, an unknown id reports zero like the native tables do
    fun probe(id: String): Int {
        val key = raw(id)
        if (!ORDER.contains(key)) return 0
        val native = ModelKernel.engineProbe(key)
        return if (native != 0) native else F_KNOWN
    }

    // True when a native pipeline for this tier is part of the running build
    fun available(id: String): Boolean = probe(id) and F_NATIVE != 0

    // Every tier keeps its selection, a tier without a backend is rendered by the page instead
    fun fallsBack(id: String): Boolean = !available(id) && norm(id) != WEBVIEW

    // Ids the native registry reports, empty when the shell is unavailable
    fun nativeIds(): List<String> =
        runCatching {
            val raw = ModelKernel.engineList()
            if (raw.isBlank()) return emptyList()
            val arr = JSONArray(raw)
            (0 until arr.length()).mapNotNull { i -> arr.optJSONObject(i)?.optString("id") }
        }
            .getOrDefault(emptyList())

}