/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mm.gen

import android.util.Base64
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import b.ai.net.mm.Mm
import b.ai.net.mm.MmConn
import b.ai.net.mm.MmKind
import b.ai.net.mm.MmProto
import b.ai.net.mm.MmResult

object ImageGen {
    fun generate(prompt: String, size: String = "", n: Int = 1): MmResult {
        val c = Mm.conn(MmKind.IMAGE) ?: return MmResult.fail(Mm.notReady(MmKind.IMAGE))
        if (prompt.isBlank()) return MmResult.fail("生图需要 prompt：描述你想要的画面。")
        val aspect = Cfg.mmCfg("image", "aspect").ifBlank { "1:1" }
        val quality = Cfg.mmCfg("image", "quality").ifBlank { "1k" }
        val px = Mm.imagePx(aspect, quality)
        val sz = size.ifBlank { "${px.first}x${px.second}" }
        val cnt = n.coerceIn(1, 4)
        return runCatching {
            when (c.proto) {
                MmProto.OPENAI -> openai(c, prompt, sz, cnt)
                MmProto.GEMINI -> gemini(c, prompt, aspect, quality)
                MmProto.DASHSCOPE -> dashscope(c, prompt, aspect, quality, cnt)
                MmProto.VOLC -> openai(c, prompt, sz, cnt)
                MmProto.MINIMAX -> MmResult.fail("MiniMax 暂不提供文生图接口，请换其它协议或厂商。")
            }
        }
            .getOrElse { MmResult.fail("生图失败：${it.message}") }
    }

    private fun openai(c: MmConn, prompt: String, size: String, n: Int): MmResult {
        val body =
            JSONObject()
                .put("model", c.model)
                .put("prompt", prompt)
                .put("n", n)
                .put("response_format", "b64_json")
        if (size.isNotBlank()) body.put("size", size)
        val raw = Mm.postJson(Mm.join(c.baseUrl, "/images/generations"), c.apiKey, body.toString())
        val o = JSONObject(raw)
        val arr = o.optJSONArray("data") ?: return MmResult.fail("响应缺少 data：${raw.take(300)}")
        val files = ArrayList<java.io.File>()
        for (i in 0 until arr.length()) {
            val item = arr.optJSONObject(i) ?: continue
            val b64 = item.optString("b64_json")
            val url = item.optString("url")
            val bytes =
                when {
                    b64.isNotBlank() -> Base64.decode(b64, Base64.DEFAULT)
                    url.isNotBlank() -> Mm.fetch(url)
                    else -> continue
                }
            files += Mm.save(MmKind.IMAGE, bytes, extOf(url, "png"))
        }
        if (files.isEmpty()) return MmResult.fail("接口没返回可用图片：${raw.take(300)}")
        return MmResult.ok(files[0], render(files))
    }

    private fun gemini(c: MmConn, prompt: String, aspect: String, quality: String): MmResult {
        val url = Mm.join(c.baseUrl, "/models/${c.model}:generateContent") + "?key=" + c.apiKey
        val imageCfg = JSONObject().put("aspectRatio", aspect).put("imageSize", quality.uppercase())
        val body =
            JSONObject()
                .put(
                    "contents",
                    org.json
                        .JSONArray()
                        .put(
                            JSONObject()
                                .put(
                                    "parts",
                                    org.json.JSONArray().put(JSONObject().put("text", prompt)),
                                ),
                        ),
                )
                .put(
                    "generationConfig",
                    JSONObject()
                        .put("responseModalities", org.json.JSONArray().put("TEXT").put("IMAGE"))
                        .put("imageConfig", imageCfg),
                )
        val raw = Mm.postJson(url, "", body.toString())
        val o = JSONObject(raw)
        val cands =
            o.optJSONArray("candidates") ?: return MmResult.fail("响应缺少 candidates：${raw.take(300)}")
        val files = ArrayList<java.io.File>()
        for (i in 0 until cands.length()) {
            val parts =
                cands.optJSONObject(i)?.optJSONObject("content")?.optJSONArray("parts") ?: continue
            for (j in 0 until parts.length()) {
                val inline = parts.optJSONObject(j)?.optJSONObject("inlineData") ?: continue
                val b64 = inline.optString("data")
                if (b64.isBlank()) continue
                val mime = inline.optString("mimeType", "image/png")
                files +=
                    Mm.save(
                        MmKind.IMAGE,
                        Base64.decode(b64, Base64.DEFAULT),
                        mime.substringAfter('/', "png"),
                    )
            }
        }
        if (files.isEmpty()) return MmResult.fail("Gemini 没返回图片内容：${raw.take(300)}")
        return MmResult.ok(files[0], render(files))
    }

    private fun dashscope(
        c: MmConn,
        prompt: String,
        aspect: String,
        quality: String,
        n: Int,
    ): MmResult {
        val base =
            if (c.baseUrl.contains("dashscope")) c.baseUrl
            else "https://dashscope.aliyuncs.com/api/v1"
        val body =
            JSONObject()
                .put("model", c.model)
                .put("input", JSONObject().put("prompt", prompt))
                .put(
                    "parameters",
                    JSONObject().put("size", dashSize(aspect, quality)).put("n", n),
                )
        val createUrl = Mm.join(base, "/services/aigc/text2image/image-synthesis")
        val raw =
            Mm.postJson(
                createUrl,
                c.apiKey,
                body.toString(),
                extraHeaders = mapOf("X-DashScope-Async" to "enable"),
            )
        val taskId = JSONObject(raw).optJSONObject("output")?.optString("task_id").orEmpty()
        if (taskId.isBlank()) return MmResult.fail("提交失败：${raw.take(300)}")
        val pollUrl = Mm.join(base, "/tasks/$taskId")
        val (done, last) =
            Mm.poll(pollUrl, c.apiKey, 180) { txt ->
                JSONObject(txt).optJSONObject("output")?.optString("task_status") in
                    listOf("SUCCEEDED", "FAILED", "CANCELED")
            }
        if (!done) return MmResult.fail(last)
        val out =
            JSONObject(last).optJSONObject("output")
                ?: return MmResult.fail("任务无 output：${last.take(300)}")
        if (out.optString("task_status") != "SUCCEEDED") {
            return MmResult.fail("任务 ${out.optString("task_status")}：${last.take(300)}")
        }
        val results =
            out.optJSONArray("results") ?: return MmResult.fail("任务无 results：${last.take(300)}")
        val files = ArrayList<java.io.File>()
        for (i in 0 until results.length()) {
            val url = results.optJSONObject(i)?.optString("url").orEmpty()
            if (url.isBlank()) continue
            files += Mm.save(MmKind.IMAGE, Mm.fetch(url), extOf(url, "png"))
        }
        if (files.isEmpty()) return MmResult.fail("任务成功但没拿到图片地址：${last.take(300)}")
        return MmResult.ok(files[0], render(files))
    }

    private fun dashSize(aspect: String, quality: String): String {
        val big = quality.equals("2k", true) || quality.equals("4k", true)
        return when (aspect) {
            "16:9" -> if (big) "1920*1080" else "1280*720"
            "9:16" -> if (big) "1080*1920" else "720*1280"
            "4:3" -> if (big) "1440*1080" else "1152*864"
            "3:4" -> if (big) "1080*1440" else "864*1152"
            "21:9" -> if (big) "2560*1080" else "1680*720"
            else -> if (big) "1440*1440" else "1024*1024"
        }
    }

    private fun extOf(url: String, def: String): String {
        val e = url.substringBefore('?').substringAfterLast('.', "")
        return if (e.length in 2..5) e else def
    }

    private fun render(files: List<java.io.File>): String = buildString {
        append("已生成 ${files.size} 张图片：\n")
        files.forEachIndexed { i, f -> append("\n${i + 1}. ${f.absolutePath}") }
        append("\n\n提示：可以直接把上面的路径交给 open_file 打开。")
    }
}
