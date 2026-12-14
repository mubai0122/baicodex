/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 08:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 作用：文生视频生成器。连接信息来自「设置 → 模型 → 多模态 → 生视频」自填项，
 * 默认参数（分辨率档 / 比例 / 时长）也取自该页；按协议族分发到
 * DashScope 万相（异步 video-synthesis）/ 火山方舟 Seedance（异步 tasks）/ OpenAI 兼容（/videos）。
 */

package b.ai.net.mm

import b.ai.core.cfg.app.Cfg
import org.json.JSONObject

object VideoGen {
    /**
     * 生成视频并落盘（mp4）。
     * @param prompt  画面描述
     * @param size    显式分辨率（"1280x720"）；留空则用设置页的「分辨率 + 比例」换算
     * @param seconds 显式时长（秒），0 = 用设置页配置
     */
    fun generate(prompt: String, size: String = "", seconds: Int = 0): MmResult {
        val c = Mm.conn(MmKind.VIDEO) ?: return MmResult.fail(Mm.notReady(MmKind.VIDEO))
        if (prompt.isBlank()) return MmResult.fail("生视频需要 prompt：描述你想要的镜头。")
        val aspect = Cfg.mmCfg("video", "aspect").ifBlank { "16:9" }
        val res = Cfg.mmCfg("video", "res").ifBlank { "720p" }
        val dur = if (seconds > 0) seconds else
            (Cfg.mmCfg("video", "seconds").toIntOrNull() ?: 5).coerceIn(1, 30)
        val px = Mm.videoPx(res, aspect)
        //工具显式给了分辨率就用它，否则按设置页档位换算
        val sz = size.ifBlank { "${px.first}x${px.second}" }
        return runCatching {
            when (c.proto) {
                MmProto.DASHSCOPE -> dashscope(c, prompt, sz, dur, res, aspect)
                MmProto.VOLC -> volc(c, prompt, res, aspect, dur)
                MmProto.OPENAI -> openai(c, prompt, sz, dur)
                MmProto.GEMINI -> MmResult.fail("Gemini 暂不支持视频生成，请换 DashScope 或火山方舟。")
                MmProto.MINIMAX -> MmResult.fail("MiniMax 视频接口暂未接入，请换 DashScope 或火山方舟。")
            }
        }.getOrElse { MmResult.fail("生视频失败：${it.message}") }
    } //执行生视频

    /**
     * DashScope 万相：异步提交 → 轮询 output.task_status → output.video_url。
     * wan3.0 / wan2.7 起改用 resolution + ratio 两档参数；更早的模型仍用 size（"1280*720"）。
     */
    private fun dashscope(
        c: MmConn,
        prompt: String,
        size: String,
        seconds: Int,
        res: String,
        aspect: String
    ): MmResult {
        val base = if (c.baseUrl.contains("dashscope")) c.baseUrl else "https://dashscope.aliyuncs.com/api/v1"
        val params = JSONObject()
        val newStyle = c.model.startsWith("wan3") || c.model.startsWith("wan2.7")
        if (newStyle) {
            params.put("resolution", res.uppercase())
            params.put("ratio", aspect)
        } else if (size.isNotBlank()) {
            params.put("size", size.replace("x", "*"))
        }
        if (seconds > 0) params.put("duration", seconds)
        val body = JSONObject()
            .put("model", c.model)
            .put("input", JSONObject().put("prompt", prompt))
            .put("parameters", params)
        val createUrl = Mm.join(base, "/services/aigc/video-generation/video-synthesis")
        val raw = Mm.postJson(
            createUrl, c.apiKey, body.toString(),
            timeoutMs = 180_000,
            extraHeaders = mapOf("X-DashScope-Async" to "enable")
        )
        val taskId = JSONObject(raw).optJSONObject("output")?.optString("task_id").orEmpty()
        if (taskId.isBlank()) return MmResult.fail("提交失败：${raw.take(300)}")
        val pollUrl = Mm.join(base, "/tasks/$taskId")
        //视频比图片慢得多：最长等 10 分钟
        val (done, last) = Mm.poll(pollUrl, c.apiKey, 600) { txt ->
            JSONObject(txt).optJSONObject("output")?.optString("task_status") in listOf("SUCCEEDED", "FAILED", "CANCELED")
        }
        if (!done) return MmResult.fail(last)
        val out = JSONObject(last).optJSONObject("output") ?: return MmResult.fail("任务无 output：${last.take(300)}")
        if (out.optString("task_status") != "SUCCEEDED") {
            return MmResult.fail("任务 ${out.optString("task_status")}：${last.take(300)}")
        }
        val url = out.optString("video_url").ifBlank {
            out.optJSONArray("results")?.optJSONObject(0)?.optString("url").orEmpty()
        }
        if (url.isBlank()) return MmResult.fail("任务成功但没有视频地址：${last.take(300)}")
        val f = Mm.save(MmKind.VIDEO, Mm.fetch(url), "mp4")
        return MmResult.ok(f, "已生成视频：\n${f.absolutePath}")
    } //DashScope 万相

    /**
     * 火山方舟 Seedance：POST /contents/generations/tasks → GET /tasks/{id} → content.video_url。
     * 分辨率 / 比例 / 时长走官方推荐的文本后缀参数：--rs720p --rt16:9 --dur5
     */
    private fun volc(c: MmConn, prompt: String, res: String, aspect: String, seconds: Int): MmResult {
        val base = if (c.baseUrl.contains("ark")) c.baseUrl else "https://ark.cn-beijing.volces.com/api/v3"
        val tail = buildString {
            append(" --rs").append(res.lowercase())
            append(" --rt").append(aspect)
            if (seconds > 0) append(" --dur").append(seconds)
        }
        val content = org.json.JSONArray()
            .put(JSONObject().put("type", "text").put("text", prompt + tail))
        val body = JSONObject().put("model", c.model).put("content", content)
        val createUrl = Mm.join(base, "/contents/generations/tasks")
        val raw = Mm.postJson(createUrl, c.apiKey, body.toString(), timeoutMs = 180_000)
        val taskId = JSONObject(raw).optString("id").orEmpty()
        if (taskId.isBlank()) return MmResult.fail("提交失败：${raw.take(300)}")
        val pollUrl = Mm.join(base, "/contents/generations/tasks/$taskId")
        val (done, last) = Mm.poll(pollUrl, c.apiKey, 600) { txt ->
            JSONObject(txt).optString("status").lowercase() in listOf("succeeded", "failed", "cancelled")
        }
        if (!done) return MmResult.fail(last)
        val o = JSONObject(last)
        if (o.optString("status").lowercase() != "succeeded") {
            return MmResult.fail("任务 ${o.optString("status")}：${last.take(300)}")
        }
        val url = o.optJSONObject("content")?.optString("video_url").orEmpty()
        if (url.isBlank()) return MmResult.fail("任务成功但没有视频地址：${last.take(300)}")
        val f = Mm.save(MmKind.VIDEO, Mm.fetch(url), "mp4")
        return MmResult.ok(f, "已生成视频：\n${f.absolutePath}")
    } //火山方舟 Seedance

    /** OpenAI 兼容：/videos 系接口（有则用，没有会明确报错，不做假成功） */
    private fun openai(c: MmConn, prompt: String, size: String, seconds: Int): MmResult {
        val body = JSONObject().put("model", c.model).put("prompt", prompt)
        if (size.isNotBlank()) body.put("size", size)
        if (seconds > 0) body.put("seconds", seconds)
        val raw = runCatching {
            Mm.postJson(Mm.join(c.baseUrl, "/videos"), c.apiKey, body.toString(), timeoutMs = 180_000)
        }.getOrElse { return MmResult.fail("当前厂商不支持 /videos 接口：${it.message}") }
        val o = JSONObject(raw)
        //两种形态：直接给 url，或给任务 id（带 status）
        val url = o.optString("url").ifBlank { o.optString("video_url") }
        if (url.isNotBlank()) {
            val f = Mm.save(MmKind.VIDEO, Mm.fetch(url), "mp4")
            return MmResult.ok(f, "已生成视频：\n${f.absolutePath}")
        }
        val taskId = o.optString("id").ifBlank { o.optString("task_id") }
        if (taskId.isBlank()) return MmResult.fail("接口没有返回视频或任务 id：${raw.take(300)}")
        val pollUrl = Mm.join(c.baseUrl, "/videos/$taskId")
        val (done, last) = Mm.poll(pollUrl, c.apiKey, 600) { txt ->
            JSONObject(txt).optString("status").lowercase() in
                listOf("completed", "succeeded", "failed", "cancelled")
        }
        if (!done) return MmResult.fail(last)
        val lo = JSONObject(last)
        val u2 = lo.optString("url").ifBlank {
            lo.optString("video_url").ifBlank { lo.optJSONObject("output")?.optString("url").orEmpty() }
        }
        if (u2.isBlank()) return MmResult.fail("任务结束但没有视频地址：${last.take(300)}")
        val f = Mm.save(MmKind.VIDEO, Mm.fetch(u2), "mp4")
        return MmResult.ok(f, "已生成视频：\n${f.absolutePath}")
    } //OpenAI 兼容
} //文生视频