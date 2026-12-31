/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.data.io.import

import b.ai.core.cfg.app.Cfg
import b.ai.core.data.db.Repo
import b.ai.core.model.chat.ChatMsg
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.zip.ZipFile
import org.json.JSONArray
import org.json.JSONObject

object DeepSeekImport {
    private const val ACCEPT: String = "*" + "/" + "*"

    data class Result(
        val sessions: Int = 0,
        val msgs: Int = 0,
        val files: Int = 0,
        val skipped: Int = 0,
        val err: String? = null,
    )

    data class Entry(val path: String, val title: String, val msgs: Int)

    interface Sink {
        fun newSession(title: String, category: String): String

        fun setWorkspace(sessionId: String, path: String)

        fun append(sessionId: String, msg: ChatMsg)
    }

    object RepoSink : Sink {
        override fun newSession(title: String, category: String): String =
            Repo.newSession(title, category).id

        override fun setWorkspace(sessionId: String, path: String) {
            Repo.setWorkspace(sessionId, path)
        }

        override fun append(sessionId: String, msg: ChatMsg) {
            Repo.append(sessionId, msg)
        }
    }

    fun scan(zip: File): List<Entry> {
        if (!zip.isFile) return emptyList()
        return runCatching {
                ZipFile(zip).use { z ->
                    sessionPaths(z).mapNotNull { path ->
                        val text =
                            runCatching {
                                z.getInputStream(z.getEntry(path)).use {
                                    it.readBytes().toString(Charsets.UTF_8)
                                }
                            }
                                .getOrNull() ?: return@mapNotNull null
                        val root =
                            runCatching { JSONObject(text) }.getOrNull() ?: return@mapNotNull null
                        Entry(
                            path = path,
                            title = root.optString("title").ifBlank { "DeepSeek" },
                            msgs = root.optJSONArray("messages")?.length() ?: 0,
                        )
                    }
                }
            }
            .getOrDefault(emptyList())
    }

    fun pick(all: List<Entry>, only: Set<String>?): List<Entry> =
        if (only == null) all else all.filter { it.path in only }

    private fun sessionPaths(z: ZipFile): List<String> =
        z.entries()
            .toList()
            .map { it.name }
            .filter {
                it.startsWith("chat_sessions/") && it.endsWith(".json") && !it.contains("_files/")
            }

    fun download(url: String, out: File, onProgress: (Long, Long) -> Unit): String? {
        var u = url.trim()
        if (u.isEmpty()) return "先粘贴导出链接"
        var hops = 0
        while (hops++ < 6) {
            val c =
                runCatching { URL(u).openConnection() as HttpURLConnection }.getOrNull()
                    ?: return "链接格式不对"
            try {
                c.connectTimeout = 20000
                c.readTimeout = 45000
                c.instanceFollowRedirects = false
                c.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) Baicodex")
                c.setRequestProperty("Accept", ACCEPT)
                val code = c.responseCode
                if (code in 300..399) {
                    val loc = c.getHeaderField("Location")
                    if (loc.isNullOrBlank()) return "重定向缺少地址（$code）"
                    u = if (loc.startsWith("http")) loc else URL(URL(u), loc).toString()
                    c.disconnect()
                    continue
                }
                if (code != 200) return "服务器返回 HTTP $code"
                val total = c.contentLengthLong
                val parent = out.parentFile
                if (parent != null && !parent.exists()) parent.mkdirs()
                c.inputStream.use { ins ->
                    FileOutputStream(out).use { os ->
                        val buf = ByteArray(64 * 1024)
                        var got = 0L
                        while (true) {
                            val n = ins.read(buf)
                            if (n < 0) break
                            os.write(buf, 0, n)
                            got += n
                            onProgress(got, total)
                        }
                    }
                }
                return null
            } catch (e: Exception) {
                return e.message ?: "下载失败"
            } finally {
                runCatching { c.disconnect() }
            }
        }
        return "重定向次数过多"
    }

    fun importZip(
        zip: File,
        wsPath: String,
        only: Set<String>? = null,
        onStep: (String) -> Unit,
        sink: Sink = RepoSink,
    ): Result {
        if (!zip.isFile) return Result(err = "文件不存在：" + zip.name)
        var sessions = 0
        var msgs = 0
        var files = 0
        var skipped = 0
        return runCatching {
            ZipFile(zip).use { z ->
                val all = sessionPaths(z)
                if (all.isEmpty()) return@use Result(err = "这不是 DeepSeek 导出的历史对话包")
                val list = all.filter { only == null || it in only }
                skipped = all.size - list.size
                list.forEachIndexed { idx, path ->
                    val text =
                        runCatching {
                            z.getInputStream(z.getEntry(path)).use {
                                it.readBytes().toString(Charsets.UTF_8)
                            }
                        }
                            .getOrNull() ?: return@forEachIndexed
                    val root = runCatching { JSONObject(text) }.getOrNull() ?: return@forEachIndexed
                    val title = root.optString("title").ifBlank { "DeepSeek 对话" }
                    val sid = root.optString("id")
                    onStep("正在导入 ${idx + 1}/${list.size}：$title")
                    val name = if (Cfg.importSuffix) "$title（DeepSeek）" else title
                    val rowId = sink.newSession(name, "默认")
                    if (wsPath.isNotBlank()) runCatching { sink.setWorkspace(rowId, wsPath) }
                    sessions++

                    val arr = root.optJSONArray("messages") ?: JSONArray()
                    for (i in 0 until arr.length()) {
                        val msg = arr.optJSONObject(i) ?: continue
                        val user = msg.optString("role").equals("USER", true)
                        val frs = msg.optJSONArray("fragments") ?: JSONArray()
                        val body = StringBuilder()
                        val think = StringBuilder()
                        val imgs = ArrayList<String>()
                        val others = ArrayList<String>()
                        for (k in 0 until frs.length()) {
                            val fr = frs.optJSONObject(k) ?: continue
                            when (fr.optString("type")) {
                                "REQUEST" -> if (user) append(body, fr.optString("content"))
                                "RESPONSE" -> if (!user) append(body, fr.optString("content"))
                                "THINK" -> append(think, fr.optString("content"))
                                "FILE" -> {
                                    if (wsPath.isBlank()) continue
                                    val fa = fr.optJSONArray("files") ?: JSONArray()
                                    for (t in 0 until fa.length()) {
                                        val fo = fa.optJSONObject(t) ?: continue
                                        val dst =
                                            copyEntry(
                                                z,
                                                fo.optString("export_path"),
                                                wsPath,
                                                sid,
                                                fo.optString("file_name"),
                                            )
                                        if (dst != null) {
                                            files++
                                            if (fo.optBoolean("is_image")) imgs.add(dst)
                                            else others.add(dst)
                                        }
                                    }
                                }
                                else -> Unit
                            }
                        }
                        val textBody = body.toString().trim()
                        val textThink = think.toString().trim()
                        if (user) {
                            if (textBody.isBlank() && imgs.isEmpty() && others.isEmpty()) continue
                            sink.append(
                                rowId,
                                ChatMsg(
                                    role = "user",
                                    content = textBody,
                                    images = imgs,
                                    files = others,
                                ),
                            )
                            msgs++
                        } else {
                            if (textBody.isBlank() && textThink.isBlank()) continue
                            sink.append(
                                rowId,
                                ChatMsg(
                                    role = "assistant",
                                    content = textBody,
                                    reasoning = textThink,
                                ),
                            )
                            msgs++
                        }
                    }
                }
                Result(sessions = sessions, msgs = msgs, files = files, skipped = skipped)
            }
        }
            .getOrElse { Result(err = it.message ?: "解析失败") }
    }

    private fun append(sb: StringBuilder, s: String) {
        if (s.isBlank()) return
        if (sb.isNotEmpty()) sb.append("\n\n")
        sb.append(s.trim())
    }

    private fun copyEntry(
        z: ZipFile,
        path: String,
        wsPath: String,
        sid: String,
        name: String,
    ): String? {
        if (path.isBlank()) return null
        val e = z.getEntry(path) ?: return null
        val safe = name.ifBlank { path.substringAfterLast('/') }.replace('/', '_')
        val dir = File(File(wsPath, "deepseek_import"), sid.ifBlank { "unknown" })
        val dst = File(dir, safe)
        return runCatching {
            if (!dir.exists()) dir.mkdirs()
            z.getInputStream(e).use { ins -> FileOutputStream(dst).use { os -> ins.copyTo(os) } }
            dst.absolutePath
        }
            .getOrNull()
    }
}
