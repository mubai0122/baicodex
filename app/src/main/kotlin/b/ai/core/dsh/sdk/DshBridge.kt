/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.dsh.sdk

object DshBridge {

    val available: Boolean by lazy {
        runCatching { System.loadLibrary("dsh_core") }.isSuccess
    }

    private external fun nativeStart(): Boolean

    private external fun nativeStop(): Boolean

    private external fun nativeStatus(): String

    private external fun nativeLogs(): String

    private external fun nativeSendPrompt(prompt: String): String

    fun start(): Boolean =
        if (available) runCatching { nativeStart() }.getOrDefault(false) else false

    fun stop(): Boolean = if (available) runCatching { nativeStop() }.getOrDefault(true) else true

    fun statusJson(): String =
        if (available) runCatching { nativeStatus() }.getOrDefault("{}") else "{}"

    fun logs(): String =
        if (available) runCatching { nativeLogs() }.getOrDefault("") else "dsh_core.so 未加载（阶段 0）"

    fun sendPrompt(prompt: String): String =
        if (available) runCatching { nativeSendPrompt(prompt) }.getOrDefault("") else ""
}
