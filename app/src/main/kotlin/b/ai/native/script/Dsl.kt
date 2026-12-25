/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.script

import b.ai.net.api.llm.text
import org.json.JSONObject

object Dsl {
    @Volatile private var loaded = false

    init {
        loaded = runCatching { System.loadLibrary("baicodex") }.isSuccess
    }

    val ready: Boolean
        get() = loaded

    fun lint(tpl: String, kind: String, params: Map<String, String>): String? {
        if (!loaded) return "DSL 引擎未加载"
        val r = nativeLint(tpl, kind, json(params))
        return if (r.startsWith("ERR\n")) r.removePrefix("ERR\n") else null
    }

    fun render(
        tpl: String,
        kind: String,
        params: Map<String, String>,
        secrets: Map<String, String>,
        args: Map<String, String>,
    ): Pair<Boolean, String> {
        if (!loaded) return false to "DSL 引擎未加载"
        val r = nativeRender(tpl, kind, json(params), json(secrets), json(args))
        return if (r.startsWith("OK\n")) true to r.substring(3)
        else false to r.removePrefix("ERR\n")
    }

    private fun json(m: Map<String, String>): String {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k, v) }
        return o.toString()
    }

    private external fun nativeLint(tpl: String, kind: String, params: String): String

    private external fun nativeRender(
        tpl: String,
        kind: String,
        params: String,
        secrets: String,
        args: String,
    ): String

    fun govern(text: String, maxChars: Int): String {
        if (!loaded) return "ERR\nDSL 引擎未加载"
        return runCatching { nativeGovern(text, maxChars) }
            .getOrElse { "ERR\n${it.message ?: "native 调用失败"}" }
    }

    private external fun nativeGovern(text: String, maxChars: Int): String
}
