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

package b.ai.core.cfg.io

import android.os.Environment
import b.ai.App
import java.io.File
import java.security.SecureRandom

object Paths {

    const val DIR = "baicode"

    private val rnd = SecureRandom()

    internal var baseOverride: File? = null

    fun base(): File = baseOverride ?: File(Environment.getExternalStorageDirectory(), DIR)

    fun ensure(): File {
        val f = base()
        if (f.isDirectory) return f
        runCatching { f.mkdirs() }
        return if (f.isDirectory) f
        else File(App.self.filesDir, DIR).also { runCatching { it.mkdirs() } }
    }

    fun externalOk(): Boolean = Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED

    fun file(name: String): File = File(ensure(), name)

    const val WSUB = "workspace"

    fun workspaceRoot(): File = File(ensure(), WSUB).also { runCatching { it.mkdirs() } }

    const val WSDEF = "default"

    fun defaultWorkspace(): File = File(workspaceRoot(), WSDEF).also { runCatching { it.mkdirs() } }

    const val SSKILL = "skill"

    fun skillRoot(): File = File(ensure(), SSKILL).also { runCatching { it.mkdirs() } }

    fun hashName(): String {
        val b = ByteArray(12)
        rnd.nextBytes(b)
        val h = b.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        return (0 until 6).joinToString("-") { h.substring(it * 4, it * 4 + 4) }
    }

    fun newDir(): File {
        val root = workspaceRoot()
        var f = File(root, hashName())
        var i = 0
        while (f.exists() && i++ < 8) f = File(root, hashName())
        runCatching { f.mkdirs() }
        return f
    }

    fun dir(name: String): File = File(ensure(), name).also { runCatching { it.mkdirs() } }
}
