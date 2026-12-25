/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:05
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.cfg.secret

import b.ai.core.cfg.io.Store
import b.ai.native.security.Vault
import org.json.JSONObject

object Secret {

    const val FILE = "secrets.json"

    fun all(): Map<String, String> = Vault.snapshot(Vault.SECRET)

    fun get(name: String): String = Vault.get(name, Vault.SECRET)

    fun put(name: String, value: String) {
        Vault.put(name, value, Vault.SECRET)
    }

    fun migrate() {
        val raw = Store.read(FILE) ?: return
        val o = runCatching { JSONObject(raw) }.getOrNull() ?: return
        val m = LinkedHashMap<String, String>()
        o.keys().forEach { k ->
            val v = o.optString(k)
            if (v.isNotEmpty()) m[k] = v
        }
        if (m.isNotEmpty()) Vault.adopt(m, Vault.SECRET)
        runCatching { Store.file(FILE).delete() }
    }

    fun validName(name: String): Boolean =
        name.isNotEmpty() &&
            name[0].let { !it.isDigit() } &&
            name.all { it.isLetterOrDigit() || it == '_' }
}
