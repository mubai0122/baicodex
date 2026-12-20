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

package b.ai.native.security
import b.ai.core.cfg.app.Cfg
import b.ai.net.api.llm.text

import android.util.Log

object Mask {
    private const val TAG = "bai.mask"

        private const val KEY = "rules"

        private val ok: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

        fun boot() {
        if (!ok) {
            Log.w(TAG, "native 未加载，脱敏退化为只靠提示词")
            return
        }
        val cache = Vault.get(KEY, Vault.MASK)
        if (cache.isNotBlank() && !install(cache)) Log.w(TAG, "缓存规则没能装载")
    }

        fun install(kv: String): Boolean {
        if (!ok || kv.isBlank()) return false
        return runCatching { nativeRules(kv) }.getOrDefault(false)
    }

        fun text(s: String): String {
        if (!ok || s.isEmpty() || !Cfg.maskOut) return s
        return runCatching { nativeMask(s) }.getOrDefault(s)
    }

        fun shape(): Int = if (ok) runCatching { nativeShape() }.getOrDefault(0) else 0

    private external fun nativeRules(kv: String): Boolean
    private external fun nativeMask(s: String): String
    private external fun nativeShape(): Int
}