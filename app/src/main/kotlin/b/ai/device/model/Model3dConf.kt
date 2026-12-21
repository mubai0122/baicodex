/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.model

import b.ai.core.cfg.io.Store
import org.json.JSONObject

/**
 * Configuration for the model3d modelling tool.
 *
 * Only choices live here: which engine is the default and which apt mirror the
 * optional engines install from. Whether an engine is actually installed is
 * never stored, it is probed from the rootfs every time, so deleting a package
 * by hand in the terminal is reflected immediately.
 */
object Model3dConf {
    private const val FILE = "model3d.json"

    /** Mirror ids understood by [Model3dEnv.mirrorCmd]. */
    const val MIRROR_TUNA = "tuna"
    const val MIRROR_OFFICIAL = "official"

    /** One config snapshot; every field has a safe default. */
    data class Cfg(
        val enabled: Boolean = true,
        val defaultEngine: String = Model3dEnv.MESH,
        val mirror: String = MIRROR_TUNA
    )

    @Volatile
    private var cache: Cfg? = null

    /** Read config; a corrupted file falls back to defaults instead of crashing settings. */
    fun load(): Cfg {
        cache?.let { return it }
        val raw = Store.read(FILE)
        val o = if (raw.isNullOrBlank()) null else runCatching { JSONObject(raw) }.getOrNull()
        val mirror = o?.optString("mirror")?.trim()?.lowercase().orEmpty()
        val engine = o?.optString("defaultEngine")?.trim()?.lowercase().orEmpty()
        val c = Cfg(
            enabled = o?.optBoolean("enabled", true) ?: true,
            defaultEngine = if (engine in Model3dEnv.IDS) engine else Model3dEnv.MESH,
            mirror = if (mirror == MIRROR_OFFICIAL) MIRROR_OFFICIAL else MIRROR_TUNA
        )
        cache = c
        return c
    }

    /** Write config; returns an empty string on success, otherwise the reason for the user. */
    fun save(c: Cfg): String {
        val o = JSONObject()
            .put("enabled", c.enabled)
            .put("defaultEngine", c.defaultEngine.takeIf { it in Model3dEnv.IDS } ?: Model3dEnv.MESH)
            .put("mirror", if (c.mirror == MIRROR_OFFICIAL) MIRROR_OFFICIAL else MIRROR_TUNA)
        if (!Store.write(FILE, o.toString())) return "配置写不进磁盘"
        cache = null
        return ""
    }

    /** Whether the tool is allowed to run at all. */
    fun ready(): Boolean = load().enabled
}