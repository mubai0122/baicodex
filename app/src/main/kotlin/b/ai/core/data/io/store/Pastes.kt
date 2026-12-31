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

package b.ai.core.data.io.store

import b.ai.App
import b.ai.device.fs.Workspace
import b.ai.net.api.llm.text
import java.io.File
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

object Pastes {
    const val TTL_MS = 120_000L
    const val DIR = "paste"

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val kept = java.util.Collections.synchronizedSet(HashSet<String>())

    fun dir(): File {
        val ws = Workspace.path()
        val base = if (ws.isNotBlank()) File(ws) else Layout.dir(App.self, Layout.CACHE)
        return File(base, DIR)
    }

    fun save(text: String): String? = runCatching {
        val d = dir()
        if (!d.isDirectory && !d.mkdirs()) return null
        val name =
            "paste_" +
                System.currentTimeMillis() +
                "_" +
                Integer.toHexString(text.hashCode()) +
                ".txt"
        val f = File(d, name)
        f.writeText(text)
        scope.launch {
            delay(TTL_MS)
            if (!kept.contains(f.absolutePath)) runCatching { f.delete() }
        }
        f.absolutePath
    }
        .getOrNull()

    fun keep(path: String) {
        kept.add(path)
    }

    fun forget(path: String) {
        kept.remove(path)
        scope.launch { runCatching { File(path).delete() } }
    }

    fun purge() {
        scope.launch {
            val cut = System.currentTimeMillis() - TTL_MS
            dir().listFiles()?.forEach { f ->
                if (f.isFile && f.lastModified() < cut && !kept.contains(f.absolutePath))
                    runCatching { f.delete() }
            }
        }
    }
}
