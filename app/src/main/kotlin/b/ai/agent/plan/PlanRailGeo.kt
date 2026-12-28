/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Per session geometry of the plan rail.
 *
 * Every chat keeps its own anchored edge and vertical stop, so dragging the rail in one session
 * never moves it in another. The whole map lives in one prefs string, one line per session in
 * the shape sid|side|y, and a session without a line falls back to the default anchor.
 */
package b.ai.agent.plan
import b.ai.core.cfg.app.Cfg
// Edge and vertical stop of the rail inside one chat session
data class RailAnchor(val side: Int = 0, val y: Float = 0.5f)
object PlanRailGeo {
    // Parse the stored lines, malformed entries are dropped instead of breaking the whole map
    fun parse(raw: String): Map<String, RailAnchor> {
        val out = LinkedHashMap<String, RailAnchor>()
        raw.split('\n').forEach { line ->
            val t = line.trim()
            if (t.isEmpty()) return@forEach
            val parts = t.split('|')
            if (parts.size != 3) return@forEach
            val sid = parts[0].trim()
            if (sid.isEmpty()) return@forEach
            val side = parts[1].trim().toIntOrNull()?.coerceIn(0, 1) ?: 0
            val y = parts[2].trim().toFloatOrNull()?.coerceIn(0f, 1f) ?: 0.5f
            out[sid] = RailAnchor(side, y)
        }
        return out
    }
    // Serialize the map back to the stored shape, one session per line in insertion order
    fun encode(map: Map<String, RailAnchor>): String =
        map.entries.joinToString("\n") { (sid, a) ->
            sid + "|" + a.side.coerceIn(0, 1) + "|" + a.y.coerceIn(0f, 1f)
        }
    // Anchor of one session, the default when the chat never moved its rail
    fun get(sess: String): RailAnchor =
        if (sess.isEmpty()) RailAnchor() else parse(Cfg.planRailAnchors)[sess] ?: RailAnchor()
    // Remember the anchor of one session, other sessions keep their own line untouched
    fun put(sess: String, side: Int, y: Float) {
        if (sess.isEmpty()) return
        val map = LinkedHashMap(parse(Cfg.planRailAnchors))
        map[sess] = RailAnchor(side.coerceIn(0, 1), y.coerceIn(0f, 1f))
        Cfg.planRailAnchors = encode(map)
    }
}
