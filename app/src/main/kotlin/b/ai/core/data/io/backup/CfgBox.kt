/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 10:02:11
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
import b.ai.native.security.Guard
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
import java.security.DigestInputStream
import java.security.DigestOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.zip.Deflater
import java.util.zip.DeflaterOutputStream
import java.util.zip.InflaterInputStream
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Container for the guarded configuration export.
 * The header magic separates this format from the legacy sealed backup, the two optional
 * gates ride in the header so the import side can answer before reading any payload.
 * Layout: magic | ver | flags | salt | device tag | nonce | password check | payload hash,
 * followed by the AES GCM cipher text of the deflated archive.
 */
object CfgBox {

    // Header magic, the whole format is recognised by comparing this prefix
    const val MAGIC = "baicodexconfigexportation"

    const val VER = 1

    // Bit one marks the password gate, bit two marks the device binding
    const val FLAG_PASS = 1
    const val FLAG_DEV = 1 shl 1

    const val EXT = ".baicodex"

    private const val SALT = 16
    private const val DEV = 16
    private const val NONCE = 12
    private const val CHECK = 16
    private const val HASH = 32
    private const val TAG_BITS = 128
    private const val ITER = 60_000
    private const val VER_LEN = 1
    private const val FLAG_LEN = 1

    // magic + ver + flags + salt + device tag + nonce + password check + payload hash
    const val HEAD = 25 + VER_LEN + FLAG_LEN + SALT + DEV + NONCE + CHECK + HASH

    enum class Res {
        OK,
        NEED_PASS,
        PASS_BAD,
        DEVICE,
        BAD,
    }

    // Security switches picked in the export sheet, both may be on at the same time
    data class Opts(val pass: String = "", val device: Boolean = false) {
        val any: Boolean
            get() = pass.isNotEmpty() || device
    }

    // The device tag is the public half of the device factor, sixteen ascii bytes
    private fun devBytes(): ByteArray =
        Guard.deviceTag().take(DEV).padEnd(DEV, '0').toByteArray(Charsets.US_ASCII)

    private fun sha256(vararg parts: ByteArray): ByteArray {
        val md = MessageDigest.getInstance("SHA-256")
        parts.forEach { md.update(it) }
        return md.digest()
    }

    private fun pbkdf(pass: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pass.toCharArray(), salt, ITER, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    // The password gate contributes the base key, the device factor is folded in afterwards
    private fun keyOf(salt: ByteArray, dev: ByteArray, pass: String, passOn: Boolean, devOn: Boolean) =
        run {
            val base =
                if (passOn) pbkdf(pass, salt)
                else sha256(BuildConfig.BAI_BK_KEY.toByteArray(), salt)
            if (devOn) sha256(base, dev) else base
        }

    fun isBox(f: File): Boolean = runCatching {
        if (f.length() < MAGIC.length + VER_LEN + FLAG_LEN) return false
        val head = ByteArray(MAGIC.length)
        f.inputStream().use { ins ->
            if (ins.read(head) != MAGIC.length) return false
        }
        String(head, Charsets.US_ASCII) == MAGIC
    }
        .getOrDefault(false)

    // Reads the header only, so the import sheet can ask for the password up front
    private fun headOf(f: File): ByteArray? = runCatching {
        if (!isBox(f)) return null
        val head = ByteArray(HEAD)
        f.inputStream().use { ins ->
            var got = 0
            while (got < HEAD) {
                val n = ins.read(head, got, HEAD - got)
                if (n <= 0) break
                got += n
            }
            if (got < HEAD) return null
        }
        head
    }
        .getOrNull()

    private fun flagsOf(f: File): Int {
        val head = headOf(f) ?: return 0
        return head[MAGIC.length + VER_LEN].toInt() and 0xFF
    }

    fun needsPass(f: File): Boolean = flagsOf(f) and FLAG_PASS != 0

    fun boundDev(f: File): Boolean = flagsOf(f) and FLAG_DEV != 0

    // Seals the given archive, returns right after the payload hash hits the header
    fun seal(src: File, out: OutputStream, opts: Opts) = runCatching {
        val salt = ByteArray(SALT).also { SecureRandom().nextBytes(it) }
        val dev = if (opts.device) devBytes() else ByteArray(DEV)
        val nonce = ByteArray(NONCE).also { SecureRandom().nextBytes(it) }
        val passOn = opts.pass.isNotEmpty()
        val flags = (if (passOn) FLAG_PASS else 0) or (if (opts.device) FLAG_DEV else 0)
        val check = if (passOn) pbkdf(opts.pass, salt).copyOf(CHECK) else ByteArray(CHECK)
        val key = keyOf(salt, dev, opts.pass, passOn, opts.device)
        // Deflate first so the header can carry the hash of the exact bytes that get sealed
        val body = File(src.parentFile, "box.body.tmp")
        runCatching { body.delete() }
        val md = MessageDigest.getInstance("SHA-256")
        val hash =
            body.outputStream().use { raw ->
                val dg = DigestOutputStream(raw, md)
                DeflaterOutputStream(dg, Deflater(Deflater.BEST_SPEED), 64 * 1024).use { z ->
                    src.inputStream().use { ins -> ins.copyTo(z, 64 * 1024) }
                }
                md.digest()
            }
        val head =
            ByteArray(HEAD).also { h ->
                val m = MAGIC.toByteArray(Charsets.US_ASCII)
                System.arraycopy(m, 0, h, 0, m.size)
                var i = m.size
                h[i++] = VER.toByte()
                h[i++] = flags.toByte()
                System.arraycopy(salt, 0, h, i, SALT)
                i += SALT
                System.arraycopy(dev, 0, h, i, DEV)
                i += DEV
                System.arraycopy(nonce, 0, h, i, NONCE)
                i += NONCE
                System.arraycopy(check, 0, h, i, CHECK)
                i += CHECK
                System.arraycopy(hash, 0, h, i, HASH)
            }
        out.write(head)
        val cipher =
            Cipher.getInstance("AES/GCM/NoPadding").apply {
                init(Cipher.ENCRYPT_MODE, SecretKeySpec(key, "AES"), GCMParameterSpec(TAG_BITS, nonce))
                updateAAD(head)
            }
        try {
            body.inputStream().use { ins ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val n = ins.read(buf)
                    if (n <= 0) break
                    val p = cipher.update(buf, 0, n)
                    if (p != null && p.isNotEmpty()) out.write(p)
                }
            }
            out.write(cipher.doFinal())
            out.flush()
        } finally {
            runCatching { body.delete() }
        }
    }
        .isSuccess

    // Opens a guarded export, the gates are checked before any payload byte is touched
    fun open(src: File, dst: File, pass: String): Res {
        val head = headOf(src) ?: return Res.BAD
        if (head[MAGIC.length].toInt() != VER) return Res.BAD
        val flags = head[MAGIC.length + VER_LEN].toInt() and 0xFF
        var i = MAGIC.length + VER_LEN + FLAG_LEN
        val salt = head.copyOfRange(i, i + SALT).also { i += SALT }
        val dev = head.copyOfRange(i, i + DEV).also { i += DEV }
        val nonce = head.copyOfRange(i, i + NONCE).also { i += NONCE }
        val check = head.copyOfRange(i, i + CHECK).also { i += CHECK }
        val hash = head.copyOfRange(i, i + HASH)
        val passOn = flags and FLAG_PASS != 0
        val devOn = flags and FLAG_DEV != 0
        // The gates run in the agreed order: password first, the device tag after
        if (passOn) {
            if (pass.isEmpty()) return Res.NEED_PASS
            if (!pbkdf(pass, salt).copyOf(CHECK).contentEquals(check)) return Res.PASS_BAD
        }
        if (devOn && !dev.contentEquals(devBytes())) return Res.DEVICE
        val key = keyOf(salt, dev, pass, passOn, devOn)
        val cipher =
            runCatching {
                    Cipher.getInstance("AES/GCM/NoPadding").apply {
                        init(
                            Cipher.DECRYPT_MODE,
                            SecretKeySpec(key, "AES"),
                            GCMParameterSpec(TAG_BITS, nonce),
                        )
                        updateAAD(head)
                    }
                }
                .getOrNull() ?: return Res.BAD
        val md = MessageDigest.getInstance("SHA-256")
        val ok =
            runCatching {
                src.inputStream().use { raw ->
                    var skipped = 0L
                    while (skipped < HEAD) {
                        val n = raw.skip(HEAD - skipped)
                        if (n <= 0) break
                        skipped += n
                    }
                    val dg = DigestInputStream(CipherIn(raw, cipher), md)
                    InflaterInputStream(dg, java.util.zip.Inflater(), 64 * 1024).use { z ->
                        dst.outputStream().use { out -> z.copyTo(out, 64 * 1024) }
                    }
                }
                true
            }
                .getOrDefault(false)
        if (!ok || !md.digest().contentEquals(hash)) {
            runCatching { dst.delete() }
            return Res.BAD
        }
        return Res.OK
    }

    // Decrypts on the fly, the tag check happens on the final doFinal call
    private class CipherIn(
        private val ins: InputStream,
        private val cipher: Cipher,
    ) : InputStream() {

        private val raw = ByteArray(64 * 1024)
        private var pending = ByteArray(0)
        private var pos = 0
        private var done = false

        override fun read(): Int {
            val one = ByteArray(1)
            val n = read(one, 0, 1)
            return if (n <= 0) -1 else one[0].toInt() and 0xFF
        }

        override fun read(b: ByteArray, off: Int, len: Int): Int {
            while (pos >= pending.size) {
                if (done) return -1
                val n = ins.read(raw)
                if (n <= 0) {
                    pending =
                        try {
                            cipher.doFinal() ?: ByteArray(0)
                        } catch (e: Exception) {
                            throw IOException(e)
                        }
                    done = true
                    pos = 0
                    if (pending.isEmpty()) return -1
                } else {
                    pending = cipher.update(raw, 0, n) ?: ByteArray(0)
                    pos = 0
                }
            }
            val take = minOf(len, pending.size - pos)
            System.arraycopy(pending, pos, b, off, take)
            pos += take
            return take
        }

        override fun close() {
            ins.close()
        }
    }
}