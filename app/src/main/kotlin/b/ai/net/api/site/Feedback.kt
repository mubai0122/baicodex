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

import android.os.Build
import b.ai.core.cfg.app.Bai
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.store.Attach
import b.ai.net.api.update.Update
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject

object Feedback {
    private val BASE: String
        get() = Bai.api("/api/get/")

    private val SUBMIT: String
        get() = BASE + "feedback.php"

    private val MINE: String
        get() = BASE + "feedback-mine.php"

    const val BUG = "bug"
    const val IDEA = "idea"
    const val OTHER = "other"

    const val PENDING = 0
    const val PROCESSING = 1
    const val DONE = 2
    const val CLOSED = 3

    const val TYPE_IMAGE = "image"
    const val TYPE_LOG = "log"

    data class Attach(val type: String, val name: String, val mime: String, val bytes: ByteArray) {
        val size: Long
            get() = bytes.size.toLong()
    }

    data class FileInfo(val type: String, val name: String, val size: Long, val url: String)

    data class Item(
        val id: Int,
        val category: String,
        val status: Int,
        val content: String,
        val createdAt: String,
        val updatedAt: String,
        val msgCount: Int,
        val lastRole: String,
        val lastText: String,
        val lastAt: String,
        val rating: Int,
        val ratingText: String,
        val canReply: Boolean,
        val canRate: Boolean,
        val files: List<FileInfo> = emptyList(),
    )

    data class Msg(val role: String, val content: String, val createdAt: String)

    fun submit(
        category: String,
        content: String,
        contact: String,
        atts: List<Attach> = emptyList(),
    ): Int {
        val fields =
            linkedMapOf(
                "deviceCode" to Usage.deviceCode(),
                "category" to category,
                "content" to content.trim(),
                "appVersion" to Update.clientVersion(),
                "android" to (Build.VERSION.RELEASE ?: ""),
                "model" to (Build.MODEL ?: ""),
                "contact" to contact.trim(),
            )
        val json =
            if (atts.isEmpty()) {
                call(SUBMIT, JSONObject().also { o -> fields.forEach { (k, v) -> o.put(k, v) } })
            } else {
                parsed(postMultipart(SUBMIT, fields, atts))
            }
        val data = json.optJSONObject("data")
        val token = data?.optString("token").orEmpty()
        if (token.isNotBlank()) Cfg.fbToken = token
        return data?.optInt("id", 0) ?: 0
    }

    fun list(): List<Item> {
        if (Cfg.fbToken.isBlank()) return emptyList()
        val json = call(MINE, auth("list"))
        val arr = json.optJSONObject("data")?.optJSONArray("items") ?: return emptyList()
        return (0 until arr.length()).map { item(arr.getJSONObject(it)) }
    }

    fun detail(id: Int): Pair<Item, List<Msg>> {
        val json = call(MINE, auth("detail").put("id", id))
        val data = json.optJSONObject("data") ?: error("返回格式异常")
        val it = item(data.getJSONObject("item"))
        val arr = data.optJSONArray("msgs") ?: return it to emptyList()
        val msgs =
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                Msg(o.optString("role"), o.optString("content"), o.optString("createdAt"))
            }
        return it to msgs
    }

    fun reply(id: Int, text: String): Int {
        val json = call(MINE, auth("reply").put("id", id).put("text", text.trim()))
        return json.optJSONObject("data")?.optInt("status", 0) ?: 0
    }

    fun rate(id: Int, stars: Int, text: String): Int {
        val json =
            call(MINE, auth("rate").put("id", id).put("stars", stars).put("text", text.trim()))
        return json.optJSONObject("data")?.optInt("status", 0) ?: 0
    }

    private fun auth(act: String) =
        JSONObject().put("act", act).put("deviceCode", Usage.deviceCode()).put("token", Cfg.fbToken)

    private fun item(o: JSONObject) =
        Item(
            id = o.optInt("id"),
            category = o.optString("category"),
            status = o.optInt("status"),
            content = o.optString("content"),
            createdAt = o.optString("createdAt"),
            updatedAt = o.optString("updatedAt"),
            msgCount = o.optInt("msgCount"),
            lastRole = o.optString("lastRole"),
            lastText = o.optString("lastText"),
            lastAt = o.optString("lastAt"),
            rating = if (o.isNull("rating")) 0 else o.optInt("rating"),
            ratingText = o.optString("ratingText"),
            canReply = o.optBoolean("canReply"),
            canRate = o.optBoolean("canRate"),
            files =
                run {
                    val arr = o.optJSONArray("files") ?: return@run emptyList()
                    (0 until arr.length()).map { i ->
                        val f = arr.getJSONObject(i)
                        FileInfo(
                            type = f.optString("type"),
                            name = f.optString("name"),
                            size = f.optLong("size"),
                            url = BASE + f.optString("url"),
                        )
                    }
                },
        )

    private fun parsed(text: String): JSONObject {
        val json = runCatching { JSONObject(text) }.getOrNull() ?: error("返回格式异常")
        val code = json.optInt("code")
        if (code != 200) error(json.optString("msg", "请求失败"))
        return json
    }

    private fun call(url: String, body: JSONObject): JSONObject = parsed(post(url, body.toString()))

    private fun post(url: String, payload: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000
        c.readTimeout = 15000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "application/json; charset=utf-8")
        return try {
            c.outputStream.use { it.write(payload.toByteArray(Charsets.UTF_8)) }
            val http = c.responseCode
            val text =
                (if (http in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            if (text.isBlank()) error("HTTP $http")
            text
        } finally {
            c.disconnect()
        }
    }

    private fun postMultipart(
        url: String,
        fields: Map<String, String>,
        files: List<Attach>,
    ): String {
        val boundary = "----bai" + System.currentTimeMillis().toString(16)
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 10000
        c.readTimeout = 120000
        c.requestMethod = "POST"
        c.doOutput = true
        c.setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
        c.setChunkedStreamingMode(64 * 1024)
        return try {
            c.outputStream.use { os ->
                fun w(s: String) = os.write(s.toByteArray(Charsets.UTF_8))
                fields.forEach { (k, v) ->
                    w("--$boundary\r\nContent-Disposition: form-data; name=\"$k\"\r\n\r\n$v\r\n")
                }
                files.forEach { f ->
                    val name = f.name.replace("\"", "").ifBlank { "file" }
                    w(
                        "--$boundary\r\nContent-Disposition: form-data; name=\"files[]\"; filename=\"$name\"\r\n",
                    )
                    w("Content-Type: ${f.mime}\r\n\r\n")
                    os.write(f.bytes)
                    w("\r\n")
                }
                w("--$boundary--\r\n")
            }
            val http = c.responseCode
            val text =
                (if (http in 200..299) c.inputStream else c.errorStream)?.bufferedReader()?.use {
                    it.readText()
                } ?: ""
            if (text.isBlank()) error("HTTP $http")
            text
        } finally {
            c.disconnect()
        }
    }
}
