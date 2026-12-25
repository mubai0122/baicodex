/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.api.site

import android.media.MediaDrm
import android.os.Build
import android.util.Log
import b.ai.App
import b.ai.core.cfg.app.Bai
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.UUID
import org.json.JSONObject

object Usage {
    private val ENDPOINT: String
        get() = Bai.api("/api/use/put.php")

    private const val TAG = "bai.usage"

    private val WIDEVINE = UUID.fromString("edef8ba9-79d6-4ace-a3c8-27dcd51d21ed")

    fun deviceCode(): String {
        val raw = "${drmId()}:${Build.MODEL}:${App.self.packageName}"
        val d = MessageDigest.getInstance("SHA-256").digest(raw.toByteArray(Charsets.UTF_8))
        return d.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    private fun drmId(): String = runCatching {
        val drm = MediaDrm(WIDEVINE)
        try {
            drm.getPropertyByteArray(MediaDrm.PROPERTY_DEVICE_UNIQUE_ID).joinToString("") {
                "%02x".format(it.toInt() and 0xFF)
            }
        } finally {
            runCatching { drm.release() }
        }
    }
        .getOrDefault("")

    fun reportOnce() {
        Thread {
            runCatching { post(deviceCode(), 1) }
                .onSuccess { Log.i(TAG, "上报成功 $it") }
                .onFailure {
                    if (it is Duplicate) Log.i(TAG, "上报已记过账，不重试：${it.message}")
                    else Log.w(TAG, "上报失败 ${it.message}")
                }
        }
            .apply { isDaemon = true }
            .start()
    }

    private class Duplicate(msg: String) : Exception(msg)

    private fun nonce(): String {
        val b = ByteArray(16)
        SecureRandom().nextBytes(b)
        return b.joinToString("") { "%02x".format(it.toInt() and 0xFF) }
    }

    private fun post(code: String, count: Int): String {
        val body =
            JSONObject()
                .put("deviceCode", code)
                .put("count", count)
                .put("timestamp", System.currentTimeMillis() / 1000)
                .put("nonce", nonce())
                .toString()
        val c = URL(ENDPOINT).openConnection() as HttpURLConnection
        c.connectTimeout = 10_000
        c.readTimeout = 15_000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        return try {
            c.outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            val http = c.responseCode
            val text =
                (if (http in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            if (http == 409) throw Duplicate(text.take(200))
            if (http !in 200..299) error("HTTP $http: ${text.take(200)}")
            text
        } finally {
            c.disconnect()
        }
    }
}
