/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.run.turn

import b.ai.App
import java.io.File

object Checkpoint {
    private const val MAX_CHARS = 400

    private const val TTL_MS = 30 * 60 * 1000L

    private fun dir(): File = File(App.self.filesDir, "run_ck").apply { mkdirs() }

    private fun file(sid: String): File = File(dir(), sid.replace('/', '_') + ".txt")

    fun save(sid: String, step: String) {
        runCatching {
            val body = System.currentTimeMillis().toString() + "\n" + step.take(MAX_CHARS)
            file(sid).writeText(body)
        }
    }

    fun read(sid: String): String? = runCatching {
        val f = file(sid)
        if (!f.exists()) return null
        val parts = f.readText().split('\n', limit = 2)
        val ts = parts.getOrNull(0)?.toLongOrNull() ?: 0L
        val step = parts.getOrNull(1)?.trim().orEmpty()
        if (step.isBlank() || System.currentTimeMillis() - ts > TTL_MS) {
            f.delete()
            null
        } else {
            step
        }
    }
        .getOrNull()

    fun clear(sid: String) {
        runCatching { file(sid).delete() }
    }
}
