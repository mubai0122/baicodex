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

import android.util.Log

object MiCrypto {
    private const val TAG = "bai.crypto"
    private val ok: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    private external fun nativeAes(
        key: ByteArray,
        iv: ByteArray,
        data: ByteArray,
        encrypt: Boolean,
    ): ByteArray?

    private external fun nativeMd5(data: ByteArray): ByteArray?

    private external fun nativeMd5Hex(data: ByteArray): String

    private external fun nativeSha1Hex(data: ByteArray): String

    private external fun nativeSelfTest(): Boolean

    fun aes128Cbc(key: ByteArray, iv: ByteArray, data: ByteArray, encrypt: Boolean): ByteArray? =
        if (!ok) null else runCatching { nativeAes(key, iv, data, encrypt) }.getOrNull()

    fun md5(data: ByteArray): ByteArray? =
        if (!ok) null else runCatching { nativeMd5(data) }.getOrNull()

    fun md5Hex(data: ByteArray): String =
        if (!ok) "" else runCatching { nativeMd5Hex(data) }.getOrDefault("")

    fun sha1Hex(data: ByteArray): String =
        if (!ok) "" else runCatching { nativeSha1Hex(data) }.getOrDefault("")

    fun selfTest(): Boolean {
        if (!ok) {
            Log.w(TAG, "native 未加载，加解密不可用")
            return false
        }
        val r = runCatching { nativeSelfTest() }.getOrDefault(false)
        if (!r) Log.e(TAG, "crypto 自检失败：摘要或 AES 与标准向量不符")
        return r
    }
}
