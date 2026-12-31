/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-02 07:50:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.net.mm.gen

import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import b.ai.net.mm.Mm
import b.ai.net.mm.MmConn
import b.ai.net.mm.MmKind
import b.ai.net.mm.MmProto
import b.ai.net.mm.MmResult

object VoiceGen {
    fun generate(text: String, voice: String = "", format: String = ""): MmResult {
        val c = Mm.conn(MmKind.VOICE) ?: return MmResult.fail(Mm.notReady(MmKind.VOICE))
        if (text.isBlank()) return MmResult.fail("生语音需要 text：要朗读的内容。")
        val v = voice.trim().ifBlank { Cfg.mmCfg("voice", "voice") }
        val fmt =
            format.trim().ifBlank { Cfg.mmCfg("voice", "format") }.lowercase().ifBlank { "mp3" }
        return runCatching {
            when (c.proto) {
                MmProto.OPENAI,
                MmProto.VOLC -> openai(c, text, v, fmt)
                MmProto.DASHSCOPE -> dashscope(c, text, v)
                MmProto.MINIMAX -> minimax(c, text, v, fmt)
                MmProto.GEMINI -> gemini(c, text, v)
            }
        }
            .getOrElse { MmResult.fail("生语音失败：${it.message}") }
    }

    private fun openai(c: MmConn, text: String, voice: String, fmt: String): MmResult {
        val body =
            JSONObject()
                .put("model", c.model)
                .put("input", text)
                .put("voice", voice.ifBlank { "alloy" })
                .put("response_format", fmt)
        val bytes =
            Mm.postRaw(
                Mm.join(c.baseUrl, "/audio/speech"),
                c.apiKey,
                body.toString().toByteArray(Charsets.UTF_8),
                "application/json; charset=utf-8",
                timeoutMs = 300_000,
            )
        if (bytes.isEmpty()) return MmResult.fail("接口返回空音频。")
        val f = Mm.save(MmKind.VOICE, bytes, fmt)
        return MmResult.ok(f, "已生成语音：\n${f.absolutePath}")
    }

    private fun dashscope(c: MmConn, text: String, voice: String): MmResult {
        val base =
            if (c.baseUrl.contains("dashscope")) c.baseUrl
            else "https://dashscope.aliyuncs.com/api/v1"
        val input = JSONObject().put("text", text)
        if (voice.isNotBlank()) input.put("voice", voice)
        val body = JSONObject().put("model", c.model).put("input", input)
        val raw =
            Mm.postJson(
                Mm.join(base, "/services/aigc/multimodal-generation/generation"),
                c.apiKey,
                body.toString(),
                timeoutMs = 300_000,
            )
        val out =
            JSONObject(raw).optJSONObject("output")
                ?: return MmResult.fail("响应缺少 output：${raw.take(300)}")
        val url =
            out.optString("audio_url").ifBlank {
                out.optJSONObject("audio")?.optString("url").orEmpty()
            }
        if (url.isBlank()) return MmResult.fail("没有拿到音频地址：${raw.take(300)}")
        val f =
            Mm.save(
                MmKind.VOICE,
                Mm.fetch(url),
                url.substringBefore('?').substringAfterLast('.', "mp3"),
            )
        return MmResult.ok(f, "已生成语音：\n${f.absolutePath}")
    }

    private fun minimax(c: MmConn, text: String, voice: String, fmt: String): MmResult {
        val base = if (c.baseUrl.contains("minimax")) c.baseUrl else "https://api.minimax.chat/v1"
        val body =
            JSONObject()
                .put("model", c.model)
                .put("text", text)
                .put("stream", false)
                .put(
                    "voice_setting",
                    JSONObject()
                        .put("voice_id", voice.ifBlank { "male-qn-qingse" })
                        .put("speed", 1)
                        .put("vol", 1)
                        .put("pitch", 0),
                )
                .put(
                    "audio_setting",
                    JSONObject()
                        .put("format", fmt)
                        .put("sample_rate", 32000)
                        .put("bitrate", 128000),
                )
        val raw =
            Mm.postJson(Mm.join(base, "/t2a_v2"), c.apiKey, body.toString(), timeoutMs = 300_000)
        val o = JSONObject(raw)
        val sc = o.optJSONObject("base_resp")?.optInt("status_code", 0) ?: 0
        if (sc != 0) {
            val msg = o.optJSONObject("base_resp")?.optString("status_msg").orEmpty()
            return MmResult.fail("MiniMax 返回错误 $sc：$msg")
        }
        val hex = o.optJSONObject("data")?.optString("audio").orEmpty()
        if (hex.isBlank()) return MmResult.fail("没有拿到音频数据：${raw.take(300)}")
        val f = Mm.save(MmKind.VOICE, hexToBytes(hex), fmt)
        return MmResult.ok(f, "已生成语音：\n${f.absolutePath}")
    }

    private fun gemini(c: MmConn, text: String, voice: String): MmResult {
        val url = Mm.join(c.baseUrl, "/models/${c.model}:generateContent") + "?key=" + c.apiKey
        val cfg = JSONObject().put("responseModalities", org.json.JSONArray().put("AUDIO"))
        if (voice.isNotBlank()) {
            cfg.put(
                "speechConfig",
                JSONObject()
                    .put(
                        "voiceConfig",
                        JSONObject()
                            .put("prebuiltVoiceConfig", JSONObject().put("voiceName", voice)),
                    ),
            )
        }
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
                                    org.json.JSONArray().put(JSONObject().put("text", text)),
                                ),
                        ),
                )
                .put("generationConfig", cfg)
        val raw = Mm.postJson(url, "", body.toString(), timeoutMs = 300_000)
        val cands =
            JSONObject(raw).optJSONArray("candidates")
                ?: return MmResult.fail("响应缺少 candidates：${raw.take(300)}")
        val parts =
            cands.optJSONObject(0)?.optJSONObject("content")?.optJSONArray("parts")
                ?: return MmResult.fail("响应缺少 parts：${raw.take(300)}")
        for (i in 0 until parts.length()) {
            val inline = parts.optJSONObject(i)?.optJSONObject("inlineData") ?: continue
            val b64 = inline.optString("data")
            if (b64.isBlank()) continue
            val mime = inline.optString("mimeType", "audio/wav")
            val bytes = android.util.Base64.decode(b64, android.util.Base64.DEFAULT)
            val f = Mm.save(MmKind.VOICE, bytes, mime.substringAfter('/', "wav"))
            return MmResult.ok(f, "已生成语音：\n${f.absolutePath}")
        }
        return MmResult.fail("Gemini 没返回音频内容：${raw.take(300)}")
    }

    private fun hexToBytes(hex: String): ByteArray {
        val clean = hex.trim()
        val out = ByteArray(clean.length / 2)
        for (i in out.indices) {
            out[i] =
                ((Character.digit(clean[i * 2], 16) shl 4) + Character.digit(clean[i * 2 + 1], 16))
                    .toByte()
        }
        return out
    }
}
