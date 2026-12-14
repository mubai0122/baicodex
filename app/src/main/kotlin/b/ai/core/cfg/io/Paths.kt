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

/**
 * 全局数据根：所有可读可改的东西都落在外部存储的 baicode 目录。
 * 技能、角色、自定义提示是普通文件，用户和模型都能直接编辑；默认工作区是根下的哈希目录。
 */
object Paths {
    /** 根目录名，实际路径 = 外部存储根/baicode，任何机型都一致 */
    const val DIR = "baicode"

    private val rnd = SecureRandom()

    /**
     * Test only: redirect the whole data root to a scratch directory.
     * Null keeps the real external storage path, production never sets it.
     */
    internal var baseOverride: File? = null

    fun base(): File = baseOverride ?: File(Environment.getExternalStorageDirectory(), DIR)

    /** 确保根目录存在再返回，拿不到外部存储时退回应用私有目录 */
    fun ensure(): File {
        val f = base()
        if (f.isDirectory) return f
        runCatching { f.mkdirs() }
        return if (f.isDirectory) f else File(App.self.filesDir, DIR).also { runCatching { it.mkdirs() } }
    } //根目录

    /** 外部存储是否已经挂上：没挂上时 ensure() 会静默退回私有目录，读写全会打偏 */
    fun externalOk(): Boolean = Environment.getExternalStorageState() == Environment.MEDIA_MOUNTED

    fun file(name: String): File = File(ensure(), name)

    /** 新版本工作区根：baicode/workspace；旧版直接把哈希目录挂在 baicode 下面 */
    const val WSUB = "workspace"

    fun workspaceRoot(): File = File(ensure(), WSUB).also { runCatching { it.mkdirs() } }

    /** 关掉「新会话自动绑定」时全局共用的默认工作区目录名：固定名，不用哈希，方便用户自己找 */
    const val WSDEF = "default"

    /** 全局默认工作区：baicode/workspace/default，不存在就建 */
    fun defaultWorkspace(): File = File(workspaceRoot(), WSDEF).also { runCatching { it.mkdirs() } }

    /** 外部技能包根：baicode/skill，一个文件夹一个技能 */
    const val SSKILL = "skill"

    fun skillRoot(): File = File(ensure(), SSKILL).also { runCatching { it.mkdirs() } }

    /** 4-4-4-4-4-4 的哈希目录名：24 位小写 hex 分六段 */
    fun hashName(): String {
        val b = ByteArray(12)
        rnd.nextBytes(b)
        val h = b.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
        return (0 until 6).joinToString("-") { h.substring(it * 4, it * 4 + 4) }
    } //哈希目录名

    /** 新建一个哈希目录（碰撞就重摇），落新的 workspace 根下，返回绝对路径 */
    fun newDir(): File {
        val root = workspaceRoot()
        var f = File(root, hashName())
        var i = 0
        while (f.exists() && i++ < 8) f = File(root, hashName())
        runCatching { f.mkdirs() }
        return f
    } //新哈希目录

    /** 按名字取根下子目录，不存在就建 */
    fun dir(name: String): File = File(ensure(), name).also { runCatching { it.mkdirs() } }
} //全局数据根与哈希目录