/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 12:08:44
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io.backup

import android.content.Context
import b.ai.agent.persona.Personas
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Paths
import b.ai.core.cfg.io.Prefs
import b.ai.core.cfg.io.Store
import java.io.File
import java.io.InputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import org.json.JSONObject

/**
 * Settings share export: the picked groups are copied out of the preference store into a
 * plain zip so another user can read what was shared. Only the groups the user ticked
 * enter the archive, appearance, gesture and typography start ticked, the agent roles
 * and the extra system prompt start unticked.
 */
object CfgShare {

    // Folder the shared archives land in, relative to the external baicode root
    const val DIR = "config"

    /**
     * Resolves the share folder under the external baicode root so the archive is visible in
     * any file manager. Paths.ensure falls back to the app files dir when external storage is
     * not mounted, and the returned folder always exists.
     */
    fun dir(): File = Paths.dir(DIR)

    enum class Grp(val id: String, val on: Boolean) {
        LOOK("look", true),
        GESTURE("gesture", true),
        TYPE("type", true),
        ROLES("roles", false),
        PROMPT("prompt", false),
    }

    // Exact keys per group
    private val EXACT =
        mapOf(
            Grp.LOOK to
                setOf(
                    "tactile_btn",
                    "theme_tint",
                    "wall_tint",
                    "dark_theme",
                    "card_alpha",
                    "card_corner",
                    "dialog_corner",
                    "chat_card_style",
                    "ui_font_file",
                    "ai_font_file",
                    "user_font_file",
                    "font_scale",
                    "no_avatar",
                    "slider_accent",
                    "slider_track",
                    "slider_track_h",
                ),
            Grp.GESTURE to
                setOf(
                    "edge_swipe",
                    "predictive_back",
                    "enter_send",
                    "exit_confirm",
                    "haptic_switch",
                    "scroll_btn_style",
                ),
            Grp.TYPE to setOf("global_indent"),
            Grp.ROLES to setOf("sub_agents"),
            Grp.PROMPT to setOf("prompt_order"),
        )

    // Prefix matches per group, the family keys change together so they travel together
    private val PREFIX =
        mapOf(
            Grp.LOOK to
                listOf(
                    "glass_",
                    "bg_",
                    "bubble_",
                    "avatar_",
                    "charge_",
                    "fc_",
                    "se_new_",
                ),
            Grp.GESTURE to listOf("scroll_jump_"),
            Grp.TYPE to listOf("md_", "mm_"),
            Grp.ROLES to emptyList(),
            Grp.PROMPT to listOf("prompt_opt_", "system_prompt"),
        )

    // True when the key belongs to the group, exact hits and prefix hits both count
    fun owns(g: Grp, key: String): Boolean =
        EXACT[g]?.contains(key) == true || PREFIX[g]?.any { key.startsWith(it) } == true

    // Every preference key of the picked groups, sorted so the archive is stable
    fun keys(all: Collection<String>, picked: Set<Grp>): List<String> =
        all.filter { k -> picked.any { owns(it, k) } }.sorted()

    // Archive layout, a group only shows up when the user ticked it
    fun entries(picked: Set<Grp>): List<String> =
        buildList {
                add("share.json")
                if (Grp.ROLES in picked) add("roles.json")
                if (Grp.PROMPT in picked) add("prompt.md")
            }
            .sorted()

    // Archive name carries the stamp so several shares never overwrite each other
    fun zipName(stamp: Long): String = "Baicodex-settings-$stamp.zip"

    // Builds the zip with the picked groups, returns the file so the sheet can offer actions
    fun export(ctx: Context, picked: Set<Grp>, onLog: (String) -> Unit = {}): File? {
        if (picked.isEmpty()) {
            onLog("没有勾选任何配置项")
            return null
        }
        val out = File(dir(), zipName(System.currentTimeMillis()))
        val all = Prefs.get(ctx).all()
        val keep = keys(all.keys, picked)
        val doc = JSONObject()
        picked.forEach { g ->
            val sub = JSONObject()
            keep.filter { owns(g, it) }.forEach { k ->
                val v = all[k]
                if (v is Boolean || v is Int || v is Long || v is Float || v is String) sub.put(k, v)
            }
            doc.put(g.id, sub)
        }
        ZipOutputStream(out.outputStream().buffered()).use { z ->
            fun put(name: String, text: String) {
                z.putNextEntry(ZipEntry(name))
                z.write(text.toByteArray(Charsets.UTF_8))
                z.closeEntry()
                onLog("+ $name")
            }
            put("share.json", doc.toString(2))
            if (Grp.ROLES in picked) {
                val roles = JSONObject()
                all["sub_agents"]?.let { roles.put("agents", it.toString()) }
                Store.read(Personas.FILE)?.let { roles.put("personas", it) }
                put("roles.json", roles.toString(2))
            }
            if (Grp.PROMPT in picked) {
                val prompt = Store.read(Cfg.SYSTEM_PROMPT_FILE) ?: Cfg.systemPrompt
                put("prompt.md", prompt)
            }
        }
        return out
    }

    // Flattens the group map of share.json into one key value table, only owned keys survive
    fun parseShare(text: String): Map<String, Any> {
        val out = LinkedHashMap<String, Any>()
        val doc = runCatching { JSONObject(text) }.getOrNull() ?: return out
        val gids = doc.keys()
        while (gids.hasNext()) {
            val gid = gids.next()
            val g = Grp.entries.firstOrNull { it.id == gid } ?: continue
            val sub = doc.optJSONObject(gid) ?: continue
            val names = sub.keys()
            while (names.hasNext()) {
                val k = names.next()
                if (!owns(g, k)) continue
                when (val v = sub.opt(k)) {
                    is Boolean -> out[k] = v
                    is Int -> out[k] = v
                    is Long -> out[k] = v
                    // JSON numbers come back as double, the float setters need the narrow type
                    is Double -> out[k] = v.toFloat()
                    is String -> out[k] = v
                }
            }
        }
        return out
    }

    // Writes one plain value with the setter that matches its runtime type
    fun putValue(e: Prefs.Ed, k: String, v: Any) {
        when (v) {
            is Boolean -> e.putBoolean(k, v)
            is Int -> e.putInt(k, v)
            is Long -> e.putLong(k, v)
            is Float -> e.putFloat(k, v)
            else -> e.putString(k, v.toString())
        }
    }

    // Applies a parsed share table, returns how many keys were written
    fun applyShare(ctx: Context, values: Map<String, Any>): Int {
        if (values.isEmpty()) return 0
        val e = Prefs.get(ctx).edit()
        values.forEach { (k, v) -> putValue(e, k, v) }
        e.apply()
        return values.size
    }

    // Reads every file of a share archive into a name to text table
    fun readEntries(ins: InputStream): Map<String, String> {
        val out = LinkedHashMap<String, String>()
        ZipInputStream(ins.buffered()).use { z ->
            while (true) {
                val e = z.nextEntry ?: break
                if (!e.isDirectory) out[e.name] = z.readBytes().toString(Charsets.UTF_8)
                z.closeEntry()
            }
        }
        return out
    }

    // Inverse of export: the prefs go back into the store, roles and prompt into their files
    fun import(ctx: Context, ins: InputStream, onLog: (String) -> Unit = {}): Boolean {
        val files = runCatching { readEntries(ins) }.getOrNull() ?: return false
        val share = files["share.json"] ?: return false
        val values = parseShare(share)
        val n = applyShare(ctx, values)
        onLog("+ $n keys")
        val roles = files["roles.json"]
        if (roles != null) {
            val doc = runCatching { JSONObject(roles) }.getOrNull()
            doc?.optString("agents")?.takeIf { it.isNotBlank() }?.let { a ->
                Prefs.get(ctx).edit().putString("sub_agents", a).apply()
                onLog("+ sub_agents")
            }
            doc?.optString("personas")?.takeIf { it.isNotBlank() }?.let { p ->
                Store.write(Personas.FILE, p)
                onLog("+ ${Personas.FILE}")
            }
        }
        // The prompt entry only exists when the prompt group was ticked on export
        files["prompt.md"]?.let { p ->
            Store.write(Cfg.SYSTEM_PROMPT_FILE, p)
            onLog("+ prompt")
        }
        return n > 0 || roles != null || files["prompt.md"] != null
    }
}