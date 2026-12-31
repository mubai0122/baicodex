/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-01 14:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.llm.call

import b.ai.App
import b.ai.R
import org.json.JSONArray
import org.json.JSONObject

object CallGuard {
    fun check(calls: JSONArray?, truncated: Boolean, why: String = ""): String? {
        val n = calls?.length() ?: 0
        if (truncated && n > 0) {
            return tx(R.string.cg_trunc_title) +
                (if (why.isNotBlank()) tx(R.string.cg_trunc_why, why) else "") +
                tx(R.string.cg_trunc_body, n) +
                "\n" +
                tx(R.string.cg_trunc_hint)
        }
        if (calls == null) return null
        for (i in 0 until calls.length()) {
            val fn = calls.optJSONObject(i)?.optJSONObject("function") ?: continue
            val name = fn.optString("name").ifBlank { "?" }
            val a = fn.optString("arguments", "").trim()
            if (a.isEmpty()) continue
            if (runCatching { JSONObject(a) }.isFailure) {
                return tx(R.string.cg_bad_title, name) + tx(R.string.cg_bad_body, a.take(300))
            }
        }
        return null
    }

    fun argsOk(args: String): Boolean = runCatching { JSONObject(args) }.isSuccess

    fun badArgsText(name: String, args: String): String =
        tx(R.string.cg_bad_args, name, args.take(300))

    private fun tx(id: Int, vararg args: Any): String =
        try {
            App.self.getString(id, *args)
        } catch (e: Exception) {
            ""
        }
}
