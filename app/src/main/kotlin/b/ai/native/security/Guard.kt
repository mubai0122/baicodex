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

import android.os.Build
import android.os.SystemClock
import android.provider.Settings
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import b.ai.App
import b.ai.core.cfg.io.Prefs
import b.ai.core.cfg.secret.Secret
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

object Guard {
    private const val SP = "bai_guard"
    private const val K_ON = "on"
    private const val K_IV = "iv"
    private const val K_CT = "ct"
    private const val K_DEV = "dev"
    private const val K_COST = "cost"
    private const val ALIAS = "bai.guard.r"

    private val sp by lazy { Prefs.get(App.self, SP) }
    private val ok: Boolean by lazy { runCatching { System.loadLibrary("baicodex") }.isSuccess }

    val on: Boolean
        get() = ok && sp.getBoolean(K_ON, false)

    val ready: Boolean
        get() = ok && runCatching { nativeReady() }.getOrDefault(false)

    val sameDevice: Boolean
        get() = sp.getString(K_DEV, "") == deviceTag()

    val lastCostMs: Long
        get() = sp.getLong(K_COST, 0L)

    fun deviceTag(): String {
        val raw =
            listOf(
                    Build.FINGERPRINT,
                    Build.BOARD,
                    Build.HARDWARE,
                    Build.DEVICE,
                    Build.MANUFACTURER,
                    Build.MODEL,
                    androidId(),
                )
                .joinToString("|")
        return sha256(raw).take(16)
    }

    fun deviceName(): String = (Build.MANUFACTURER + " " + Build.MODEL).trim()

    @Volatile
    var lastFault: String = ""
        private set

    private var triedAt = 0L

    fun boot(): Boolean {
        if (!on) {
            lastFault = "off"
            return false
        }
        if (!sameDevice) {
            lastFault = "device"
            return false
        }
        val raw = unwrapR()
        if (raw == null) {
            lastFault = "nokey"
            return false
        }
        val rHex = raw.joinToString("") { "%02x".format(it) }
        val done = nativeStart(deviceFactor()) && nativeUnlock(rHex)
        raw.fill(0.toByte())
        lastFault = if (done) "" else "native"
        return done
    }

    fun retry(gapMs: Long = 3000L): Boolean {
        if (ready) return true
        if (!on) return false
        val now = SystemClock.elapsedRealtime()
        if (now - triedAt < gapMs) return ready
        triedAt = now
        return boot()
    }

    fun unrecoverable(): Boolean =
        on && (!sameDevice || runCatching { unwrapR() }.getOrNull() == null)

    fun reset(): Boolean = runCatching {
        wipenative()
        deleteKey()
        sp.edit().clear().commit()
        lastFault = "off"
        true
    }
        .getOrDefault(false)

    fun enable(onStep: (Int) -> Unit = {}): Boolean {
        if (on) return true
        if (!ok) return false
        val t0 = SystemClock.elapsedRealtime()
        onStep(1)
        val rHex = nativeRandom()
        if (rHex.length != 64) return false
        val r = hexBytes(rHex)
        val sealed = wrap(r)
        if (sealed == null) {
            r.fill(0.toByte())
            return false
        }
        if (!nativeStart(deviceFactor())) {
            r.fill(0.toByte())
            deleteKey()
            return false
        }
        if (!nativeUnlock(rHex)) {
            r.fill(0.toByte())
            deleteKey()
            return false
        }
        r.fill(0.toByte())
        onStep(2)
        runCatching { Secret.migrate() }
        Vault.loadAll()
        onStep(3)
        sp.edit()
            .putBoolean(K_ON, true)
            .putString(K_IV, b64(sealed.first))
            .putString(K_CT, b64(sealed.second))
            .putString(K_DEV, deviceTag())
            .commit()
        Vault.flushAll()
        sp.edit().putLong(K_COST, SystemClock.elapsedRealtime() - t0).commit()
        onStep(4)
        return true
    }

    fun disable(): Boolean {
        if (!ok) return false
        wipenative()
        Vault.wipeAll()
        deleteKey()
        sp.edit().clear().commit()
        return true
    }

    private fun wipenative() = runCatching { nativeLock() }

    private fun deviceFactor(): String =
        listOf(
                Build.FINGERPRINT,
                Build.BOARD,
                Build.HARDWARE,
                Build.DEVICE,
                Build.MANUFACTURER,
                Build.MODEL,
                androidId(),
            )
            .joinToString("|")

    private fun androidId(): String = runCatching {
        Settings.Secure.getString(App.self.contentResolver, Settings.Secure.ANDROID_ID)
    }
        .getOrDefault("")

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") {
            "%02x".format(it)
        }

    private fun b64(b: ByteArray): String = Base64.encodeToString(b, Base64.NO_WRAP)

    private fun unb64(s: String): ByteArray = runCatching {
        Base64.decode(s, Base64.NO_WRAP)
    }
        .getOrDefault(ByteArray(0))

    private fun hexBytes(s: String): ByteArray {
        val out = ByteArray(s.length / 2)
        for (i in out.indices) {
            out[i] =
                ((Character.digit(s[i * 2], 16) shl 4) or Character.digit(s[i * 2 + 1], 16))
                    .toByte()
        }
        return out
    }

    private fun wrap(r: ByteArray): Pair<ByteArray, ByteArray>? = runCatching {
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        val gspec = GCMParameterSpec(128, iv())
        c.init(Cipher.ENCRYPT_MODE, key(), gspec)
        c.iv to c.doFinal(r)
    }
        .getOrNull()

    private fun unwrapR(): ByteArray? = runCatching {
        val iv = unb64(sp.getString(K_IV, "") ?: "")
        val ct = unb64(sp.getString(K_CT, "") ?: "")
        if (iv.size != 12 || ct.isEmpty()) return null
        val c = Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, iv))
        c.doFinal(ct)
    }
        .getOrNull()

    private fun iv(): ByteArray = ByteArray(12).also { SecureRandom().nextBytes(it) }

    private fun key(): SecretKey {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        (ks.getEntry(ALIAS, null) as? KeyStore.SecretKeyEntry)?.let {
            return it.secretKey
        }
        val g = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore")
        if (Build.VERSION.SDK_INT >= 28) {
            val hard = runCatching {
                g.init(spec(true))
                g.generateKey()
            }
                .getOrNull()
            if (hard != null) return hard
        }
        g.init(spec(false))
        return g.generateKey()
    }

    private fun spec(strong: Boolean): KeyGenParameterSpec {
        val b =
            KeyGenParameterSpec.Builder(
                    ALIAS,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(false)
        if (strong && Build.VERSION.SDK_INT >= 28) b.setIsStrongBoxBacked(true)
        return b.build()
    }

    private fun deleteKey() = runCatching {
        val ks = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        if (ks.containsAlias(ALIAS)) ks.deleteEntry(ALIAS)
    }

    private external fun nativeStart(dev: String): Boolean

    private external fun nativeUnlock(r64: String): Boolean

    private external fun nativeLock()

    private external fun nativeReady(): Boolean

    private external fun nativeRandom(): String
}
