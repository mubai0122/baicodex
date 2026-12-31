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

package b.ai.core.data.io.backup

import b.ai.BuildConfig
import java.io.File
import java.io.OutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object BackupCrypt {
    private const val MAGIC = "baicodexencryption"
    private const val VER = 1
    private const val NONCE = 12
    private const val TAG_BITS = 128
    const val EXT = ".baicodex"
    const val LEGACY = "35eac1baafc12fb15ca543e718aab71e023faee100f3b0e4c12d140d89fa0cf6"

    val LEGACY_KEYS = listOf(LEGACY, "baicodex-backup-placeholder")

    enum class Result {
        OK,
        LEGACY,
        FAIL,
    }

    private val key: ByteArray by lazy {
        MessageDigest.getInstance("SHA-256").digest(BuildConfig.BAI_BK_KEY.toByteArray())
    }

    private val legacyKeys: List<ByteArray> by lazy {
        BackupCrypt.LEGACY_KEYS.map {
            MessageDigest.getInstance("SHA-256").digest(it.toByteArray())
        }
    }

    fun isSealed(f: File): Boolean = runCatching {
        if (f.length() < MAGIC.length + 1) return false
        val head = ByteArray(MAGIC.length)
        f.inputStream().use { it.read(head) }
        String(head, Charsets.US_ASCII) == MAGIC
    }
        .getOrDefault(false)

    fun seal(src: File, out: OutputStream) {
        val nonce = ByteArray(NONCE).also { SecureRandom().nextBytes(it) }
        val head = MAGIC.toByteArray(Charsets.US_ASCII) + byteArrayOf(VER.toByte())
        out.write(head)
        out.write(nonce)
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
        c.updateAAD(head)
        src.inputStream().use { ins ->
            val buf = ByteArray(64 * 1024)
            while (true) {
                val n = ins.read(buf)
                if (n <= 0) break
                out.write(c.update(buf, 0, n))
            }
        }
        out.write(c.doFinal())
        out.flush()
    }

    fun open(src: File, dst: File): Boolean = openEx(src, dst) != Result.FAIL

    fun openEx(src: File, dst: File): Result {
        if (decTo(src, dst, key)) return Result.OK
        for (k in legacyKeys) if (decTo(src, dst, k)) return Result.LEGACY
        runCatching { if (dst.isFile) dst.delete() }
        return Result.FAIL
    }

    private fun decTo(src: File, dst: File, k: ByteArray): Boolean = runCatching {
        val skip = MAGIC.length + 1 + NONCE
        if (src.length() <= skip) return false
        src.inputStream().use { ins ->
            val head = ByteArray(MAGIC.length + 1)
            ins.read(head)
            if (String(head, 0, MAGIC.length, Charsets.US_ASCII) != MAGIC) return false
            if (head[MAGIC.length].toInt() != VER) return false
            val nonce = ByteArray(NONCE)
            ins.read(nonce)
            val c = Cipher.getInstance("AES/GCM/NoPadding")
            c.init(Cipher.DECRYPT_MODE, SecretKeySpec(k, "AES"), GCMParameterSpec(TAG_BITS, nonce))
            c.updateAAD(head)
            dst.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = ins.read(buf)
                    if (n <= 0) break
                    val p = c.update(buf, 0, n)
                    if (p != null) out.write(p)
                }
                out.write(c.doFinal())
            }
        }
        true
    }
        .getOrDefault(false)
}
