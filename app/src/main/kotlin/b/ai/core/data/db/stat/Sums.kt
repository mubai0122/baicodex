/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:06
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.db.stat

import b.ai.native.security.Vault

object Sums {
    private const val BF = Vault.SUM
    private val KEY = Regex("""upto:(\d+)""")

    private fun key(sid: String, marker: String): String? {
        if (sid.isBlank()) return null
        val n = KEY.find(marker)?.groupValues?.get(1) ?: return null
        return "sum:$sid:$n"
    }

    fun put(sid: String, marker: String, body: String): String {
        val k = key(sid, marker) ?: return marker + body
        if (body.isBlank() || !Vault.writable(BF)) return marker + body
        Vault.put(k, body, BF)
        return if (Vault.get(k, BF) == body) marker else marker + body
    }

    fun open(sid: String, content: String): String {
        val i = content.indexOf("]]")
        if (i < 0) return content
        val k = key(sid, content) ?: return content
        if (!Vault.writable(BF)) return content
        val body = Vault.get(k, BF)
        if (body.isBlank()) return content
        return content.substring(0, i + 2) + body
    }

    fun drop(sid: String) {
        if (sid.isBlank() || !Vault.writable(BF)) return
        val head = "sum:$sid:"
        runCatching {
            Vault.snapshot(BF).keys.filter { it.startsWith(head) }.forEach { Vault.put(it, "", BF) }
        }
    }
}
