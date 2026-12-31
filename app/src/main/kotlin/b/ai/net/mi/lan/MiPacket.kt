/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mi.lan

import b.ai.native.security.MiCrypto
import org.json.JSONObject

object MiPacket {
    const val H0 = 0x21
    const val H1 = 0x31
    const val HEAD = 32

    private fun md5(b: ByteArray, len: Int): ByteArray? =
        MiCrypto.md5(if (len == b.size) b else b.copyOf(len))

    fun hex2bytes(hex: String): ByteArray? {
        val s = hex.trim().replace(":", "").replace(" ", "")
        if (s.length != 32) return null
        val out = ByteArray(16)
        for (i in 0 until 16) {
            val hi = Character.digit(s[i * 2], 16)
            val lo = Character.digit(s[i * 2 + 1], 16)
            if (hi < 0 || lo < 0) return null
            out[i] = ((hi shl 4) or lo).toByte()
        }
        return out
    }

    fun bytes2hex(b: ByteArray): String {
        val sb = StringBuilder(b.size * 2)
        for (x in b) sb.append(String.format("%02x", x))
        return sb.toString()
    }

    private fun putLong(b: ByteArray, at: Int, v: Long) {
        for (i in 0 until 8) b[at + i] = ((v shr (56 - 8 * i)) and 0xFF).toByte()
    }

    fun didOf(b: ByteArray): Long {
        if (b.size < 12) return -1
        var v = 0L
        for (i in 4 until 12) v = (v shl 8) or (b[i].toLong() and 0xFF)
        return v
    }

    fun stampOf(b: ByteArray): Long {
        if (b.size < 16) return 0
        return ((b[12].toLong() and 0xFF) shl 24) or
            ((b[13].toLong() and 0xFF) shl 16) or
            ((b[14].toLong() and 0xFF) shl 8) or
            (b[15].toLong() and 0xFF)
    }

    fun probe(virtualDid: Long): ByteArray {
        val b = ByteArray(32)
        b[0] = H0.toByte()
        b[1] = H1.toByte()
        b[2] = 0
        b[3] = 32
        for (i in 4 until 16) b[i] = 0xFF.toByte()
        "MDID".toByteArray(Charsets.US_ASCII).copyInto(b, 16)
        putLong(b, 20, virtualDid)
        return b
    }

    fun pack(token: ByteArray, did: Long, stamp: Int, json: String): ByteArray? {
        if (token.size != 16) return null
        val enc =
            MiCrypto.aes128Cbc(token, token, json.toByteArray(Charsets.UTF_8), true) ?: return null
        val total = HEAD + enc.size
        val out = ByteArray(total)
        out[0] = H0.toByte()
        out[1] = H1.toByte()
        out[2] = ((total shr 8) and 0xFF).toByte()
        out[3] = (total and 0xFF).toByte()
        putLong(out, 4, did)
        out[12] = ((stamp shr 24) and 0xFF).toByte()
        out[13] = ((stamp shr 16) and 0xFF).toByte()
        out[14] = ((stamp shr 8) and 0xFF).toByte()
        out[15] = (stamp and 0xFF).toByte()
        System.arraycopy(token, 0, out, 16, 16)
        System.arraycopy(enc, 0, out, HEAD, enc.size)
        val sum = md5(out, total) ?: return null
        System.arraycopy(sum, 0, out, 16, 16)
        return out
    }

    fun unpack(token: ByteArray, raw: ByteArray): JSONObject? {
        if (token.size != 16 || raw.size <= HEAD) return null
        if (raw[0] != H0.toByte() || raw[1] != H1.toByte()) return null
        return runCatching {
            val len = ((raw[2].toInt() and 0xFF) shl 8) or (raw[3].toInt() and 0xFF)
            val body =
                raw.copyOfRange(0, minOf(raw.size, if (len in HEAD..raw.size) len else raw.size))
            val md5Orig = body.copyOfRange(16, 32)
            System.arraycopy(token, 0, body, 16, 16)
            val calc = md5(body, body.size) ?: return null
            if (!md5Orig.contentEquals(calc)) return null
            val clear =
                MiCrypto.aes128Cbc(token, token, body.copyOfRange(HEAD, body.size), false)
                    ?: return null
            val s = String(clear, Charsets.UTF_8).trimEnd('\u0000')
            if (s.isEmpty()) null else JSONObject(s)
        }
            .getOrNull()
    }
}
