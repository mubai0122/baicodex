/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mi.cloud

import b.ai.core.cfg.io.Store
import b.ai.core.cfg.secret.Secret
import org.json.JSONArray
import org.json.JSONObject

object MiStore {
    private const val FILE = "miot.json"

    class Row(
        val did: String,
        var name: String,
        var model: String,
        var urn: String,
        var ip: String,
        var online: Boolean,
        var homeId: String,
        var roomName: String,
        var lastSeen: Long,
    )

    private fun tokKey(did: String) = "miot_tok_$did"

    fun token(did: String): String = Secret.get(tokKey(did))

    fun putToken(did: String, token: String) {
        if (did.isEmpty() || token.isEmpty()) return
        Secret.put(tokKey(did), token)
    }

    fun load(): MutableList<Row> {
        val raw = Store.read(FILE) ?: return ArrayList()
        val arr = runCatching { JSONArray(raw) }.getOrNull() ?: return ArrayList()
        val out = ArrayList<Row>(arr.length())
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val did = o.optString("did")
            if (did.isEmpty()) continue
            out.add(
                Row(
                    did = did,
                    name = o.optString("name"),
                    model = o.optString("model"),
                    urn = o.optString("urn"),
                    ip = o.optString("ip"),
                    online = o.optBoolean("online", false),
                    homeId = o.optString("homeId"),
                    roomName = o.optString("roomName"),
                    lastSeen = o.optLong("lastSeen", 0L),
                ),
            )
        }
        return out
    }

    fun save(rows: List<Row>): Boolean {
        val arr = JSONArray()
        for (r in rows) {
            arr.put(
                JSONObject()
                    .put("did", r.did)
                    .put("name", r.name)
                    .put("model", r.model)
                    .put("urn", r.urn)
                    .put("ip", r.ip)
                    .put("online", r.online)
                    .put("homeId", r.homeId)
                    .put("roomName", r.roomName)
                    .put("lastSeen", r.lastSeen),
            )
        }
        return Store.write(FILE, arr.toString())
    }

    fun merge(cloud: List<MiCloud.Dev>): MutableList<Row> {
        val rows = load()
        val byDid = LinkedHashMap<String, Row>()
        rows.forEach { byDid[it.did] = it }
        val now = System.currentTimeMillis()
        for (d in cloud) {
            val old = byDid[d.did]
            if (old == null) {
                val r =
                    Row(d.did, d.name, d.model, d.urn, d.ip, d.online, d.homeId, d.roomName, now)
                rows.add(r)
                byDid[d.did] = r
            } else {
                old.name = d.name
                old.model = d.model
                old.urn = d.urn
                if (d.ip.isNotEmpty()) old.ip = d.ip
                old.online = d.online
                old.homeId = d.homeId
                old.roomName = d.roomName
                old.lastSeen = now
            }
            if (d.token.isNotEmpty()) putToken(d.did, d.token)
        }
        save(rows)
        return rows
    }

    fun find(did: String): Row? = load().firstOrNull { it.did == did }

    fun clear() {
        val rows = load()
        rows.forEach { Secret.put(tokKey(it.did), "") }
        Store.write(FILE, "[]")
    }
}
