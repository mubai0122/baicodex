/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.archive

import java.io.File

object Bz2tar {

    const val ERR_NATIVE = -9

    private val ok: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    fun available(): Boolean = ok

    fun extract(src: File, dstDir: File, names: Collection<String>): Int {
        if (!ok) return ERR_NATIVE
        if (!src.isFile) return -1
        if (names.isEmpty()) return -1
        dstDir.mkdirs()
        val list = names.toTypedArray()
        return runCatching {
                nativeExtract(
                    src.absolutePath,
                    dstDir.absolutePath.let { if (it.endsWith("/")) it else "$it/" },
                    list,
                )
            }
            .getOrDefault(ERR_NATIVE)
    }

    fun describe(code: Int): String =
        when (code) {
            0 -> "包是空的"
            -1 -> "打不开模型包"
            -2 -> "bz2 解压失败（包损坏或下载不全）"
            -3 -> "tar 结构不对（不是 tar.bz2）"
            -4 -> "写文件失败（存储空间不足？）"
            ERR_NATIVE -> "native 库不可用"
            else -> if (code < 0) "解压失败（$code）" else "解出 $code 个文件"
        }

    private external fun nativeExtract(src: String, dstDir: String, names: Array<String>): Int
}
