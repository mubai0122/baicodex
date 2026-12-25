/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 04:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.db

import android.util.Base64
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object LockHash {
    private const val ITER = 12_000

    private const val LEN = 32

    private const val SALT = 16

    private val rnd = SecureRandom()

    fun make(pw: String): String {
        val salt = ByteArray(SALT).also { rnd.nextBytes(it) }
        val key = derive(pw, salt, ITER)
        return ITER.toString() +
            ":" +
            Base64.encodeToString(salt, Base64.NO_WRAP) +
            ":" +
            Base64.encodeToString(key, Base64.NO_WRAP)
    }

    fun verify(pw: String, stored: String?): Boolean = runCatching {
        val parts = (stored ?: return false).split(':')
        if (parts.size != 3) return false
        val iter = parts[0].toIntOrNull() ?: return false
        val salt = Base64.decode(parts[1], Base64.NO_WRAP)
        val want = Base64.decode(parts[2], Base64.NO_WRAP)
        if (iter <= 0 || salt.isEmpty() || want.isEmpty()) return false
        val got = derive(pw, salt, iter)
        if (got.size != want.size) return false
        var diff = 0
        for (i in got.indices) diff = diff or (got[i].toInt() xor want[i].toInt())
        diff == 0
    }
        .getOrDefault(false)

    private fun derive(pw: String, salt: ByteArray, iter: Int): ByteArray {
        val spec = PBEKeySpec(pw.toCharArray(), salt, iter, LEN * 8)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
