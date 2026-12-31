/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:08
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.voice

import android.media.MediaPlayer
import android.media.MediaRecorder
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import b.ai.App
import b.ai.core.cfg.app.Cfg
import b.ai.core.misc.state.MainState
import b.ai.net.api.llm.text
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import org.json.JSONObject
import b.ai.core.model.voice.asr.AsrPresets
import b.ai.core.model.voice.asr.SherpaAsr

object Audio {

    var recing by MainState(false)
        private set

    var busy by MainState(false)
        private set

    var playing by MainState(false)
        private set

    var error by MainState("")
        private set

    private var rec: MediaRecorder? = null
    private var recFile: File? = null
    private var player: MediaPlayer? = null
    private val main = android.os.Handler(android.os.Looper.getMainLooper())

    private fun asrBase(): String {
        val preset = AsrPresets.of(Cfg.asrVendor).base
        return (Cfg.asrBase.ifBlank { preset }).ifBlank { Cfg.baseUrl }.trim().trimEnd('/')
    }

    private fun ttsBase(): String = Cfg.ttsBase.ifBlank { Cfg.baseUrl }.trim().trimEnd('/')

    private fun key(custom: String): String = custom.ifBlank { Cfg.apiKey }.trim()

    var recSec by MainState(0)
        private set

    private var clock: Runnable? = null
    private var limit: Runnable? = null
    private var cb: ((String) -> Unit)? = null

    fun startRec(): Boolean {
        stopRec()
        error = ""
        val f = File(App.self.cacheDir, "asr-" + System.currentTimeMillis() + ".m4a")
        val r =
            if (Build.VERSION.SDK_INT >= 31) MediaRecorder(App.self)
            else @Suppress("DEPRECATION") MediaRecorder()
        val ok = runCatching {
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)

            r.setAudioSamplingRate(
                if (engine() == "sherpa") 16000 else Cfg.asrRate.coerceIn(8000, 48000),
            )
            r.setAudioChannels(1)
            r.setOutputFile(f.absolutePath)
            r.prepare()
            r.start()
        }
            .isSuccess
        if (!ok) {
            error = "录音启动失败"
            runCatching { r.release() }
            return false
        }
        rec = r
        recFile = f
        recing = true
        startClock()
        return true
    }

    fun stopRec(): File? {
        val r = rec ?: return null
        rec = null
        recing = false
        runCatching { r.stop() }
        runCatching { r.release() }
        return recFile
    }

    fun toggleAsr(onText: (String) -> Unit) {
        if (recing) {
            if (cb == null) cb = onText
            finish()
            return
        }
        cb = onText
        if (!startRec()) cb = null
    }

    private fun finish() {
        stopClock()
        val f = stopRec()
        if (f == null || !f.exists() || f.length() == 0L) {
            runCatching { f?.delete() }
            return
        }
        val once = cb
        cb = null
        busy = true
        error = ""
        Thread(
                {
                    val r = runCatching { transcribeAny(f) }
                    f.delete()
                    main.post {
                        busy = false
                        r.onSuccess { t -> once?.invoke(t) }
                            .onFailure { error = it.message ?: "转写失败" }
                    }
                },
                "bai-asr",
            )
            .start()
    }

    private fun startClock() {
        stopClock()
        recSec = 0
        val max = Cfg.asrMaxSec.coerceIn(5, 3600)
        var n = 0
        val tick =
            object : Runnable {
                override fun run() {
                    if (!recing) return
                    n++
                    recSec = n
                    if (n < max) main.postDelayed(this, 1000)
                }
            }
        val stop = Runnable {
            if (recing) {
                error = "已到 $max 秒上限，自动停止并转写"
                finish()
            }
        }
        clock = tick
        limit = stop
        main.postDelayed(tick, 1000)
        main.postDelayed(stop, max * 1000L)
    }

    private fun stopClock() {
        clock?.let { main.removeCallbacks(it) }
        limit?.let { main.removeCallbacks(it) }
        clock = null
        limit = null
        recSec = 0
    }

    fun cancelRec() {
        stopClock()
        cb = null
        stopRec()
        recFile?.delete()
        recFile = null
    }

    fun clearError() {
        error = ""
    }

    fun engine(): String {
        val e =
            Cfg.asrEngine.trim().ifEmpty {
                if (Cfg.asrMode == "api") "openai" else "sys"
            }

        if (Cfg.asrOffline && (e == "openai" || e == "deepgram")) return "sys"
        return e
    }

    fun voiceOn(): Boolean = engine() != "off"

    fun transcribeAny(f: File): String =
        when (engine()) {
            "off" -> throw IllegalStateException("语音输入已在设置 → 模型 → 语音里关闭")
            "deepgram" -> transcribeDeepgram(f)
            "sherpa" -> transcribeSherpa(f)
            else -> transcribe(f)
        }

    fun transcribeDeepgram(f: File): String {
        val key = Cfg.asrDgKey.trim()
        if (key.isEmpty()) throw IllegalStateException("Deepgram 还没填 API Key：设置 → 模型 → 语音输入")
        val model = Cfg.asrDgModel.ifBlank { "nova-3" }
        val lang = Cfg.asrLang.substringBefore('-').ifBlank { "zh" }
        val url =
            URL(
                Cfg.asrDgUrl.trimEnd('/') +
                    "/v1/listen?model=" +
                    java.net.URLEncoder.encode(model, "UTF-8") +
                    "&language=" +
                    java.net.URLEncoder.encode(lang, "UTF-8") +
                    "&smart_format=true&punctuate=true",
            )
        val c =
            (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 30000
                readTimeout = 120000
                setRequestProperty("Authorization", "Token $key")
                setRequestProperty(
                    "Content-Type",
                    if (f.name.endsWith(".wav")) "audio/wav" else "audio/mp4",
                )
            }
        c.outputStream.use { it.write(f.readBytes()) }
        val code = c.responseCode
        val text =
            (if (code in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
        c.disconnect()
        if (code !in 200..299) throw IllegalStateException("Deepgram HTTP $code " + text.take(200))
        val t = runCatching {
            JSONObject(text)
                .getJSONObject("results")
                .getJSONArray("channels")
                .getJSONObject(0)
                .getJSONArray("alternatives")
                .getJSONObject(0)
                .optString("transcript")
        }
            .getOrDefault("")
        if (t.isBlank()) throw IllegalStateException("Deepgram 没识别出内容")
        return t.trim()
    }

    fun transcribeSherpa(f: File): String {
        if (!SherpaAsr.runtimeOk()) {
            throw IllegalStateException("本地识别运行时没加载起来：当前安装包可能不是 arm64 版本")
        }
        val dir = Cfg.asrSherpaDir.trim()
        if (!SherpaAsr.modelOk(dir)) {
            throw IllegalStateException("模型目录不完整（缺 param/bin/tokens）：$dir")
        }
        val t = SherpaAsr.recognize(f, dir)
        if (t.isBlank()) throw IllegalStateException("没听清，再说一次")
        return t
    }

    fun transcribe(f: File): String {

        val cap = AsrPresets.of(Cfg.asrVendor).maxMb
        if (cap > 0 && f.length() > cap * 1024L * 1024L) {
            throw IllegalStateException(
                "这段录音 ${f.length() / 1024 / 1024}MB，超过 ${cap}MB 上限，缩短一点或换服务商",
            )
        }
        val url = URL(asrBase() + "/audio/transcriptions")
        val boundary = "----bai" + System.nanoTime()
        val body = java.io.ByteArrayOutputStream()
        fun part(name: String, value: String) {
            body.write(
                ("--$boundary\r\nContent-Disposition: form-data; name=\"$name\"\r\n\r\n$value\r\n")
                    .toByteArray(),
            )
        }
        part("model", Cfg.asrModel.ifBlank { "whisper-1" })
        if (Cfg.asrLang.isNotBlank()) part("language", Cfg.asrLang.substringBefore('-'))
        body.write(
            ("--$boundary\r\nContent-Disposition: form-data; name=\"file\"; filename=\"a.m4a\"\r\n" +
                    "Content-Type: audio/mp4\r\n\r\n")
                .toByteArray(),
        )
        body.write(f.readBytes())
        body.write("\r\n--$boundary--\r\n".toByteArray())
        val c =
            (url.openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = 30000
                readTimeout = 120000
                setRequestProperty("Content-Type", "multipart/form-data; boundary=$boundary")
                if (key(Cfg.asrKey).isNotBlank())
                    setRequestProperty("Authorization", "Bearer " + key(Cfg.asrKey))
            }
        c.outputStream.use { it.write(body.toByteArray()) }
        val code = c.responseCode
        val text =
            (if (code in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
        c.disconnect()
        if (code !in 200..299) throw IllegalStateException("HTTP $code " + text.take(200))

        val t = runCatching {
            JSONObject(text).optString("text")
        }
            .getOrDefault("")
            .ifBlank {
                runCatching { JSONObject(text).optJSONObject("data")?.optString("text").orEmpty() }
                    .getOrDefault("")
            }
        if (t.isBlank()) throw IllegalStateException("没识别出内容")
        return t.trim()
    }

    fun listModels(): List<String> {
        val b = asrBase()
        if (b.isBlank()) throw IllegalStateException("baseUrl 还没填")
        val c =
            (URL(b + "/models").openConnection() as HttpURLConnection).apply {
                requestMethod = "GET"
                connectTimeout = 15000
                readTimeout = 30000
                setRequestProperty("Accept", "application/json")
                if (key(Cfg.asrKey).isNotBlank())
                    setRequestProperty("Authorization", "Bearer " + key(Cfg.asrKey))
            }
        val code = c.responseCode
        val text =
            (if (code in 200..299) c.inputStream else c.errorStream)
                ?.bufferedReader()
                ?.use { it.readText() }
                .orEmpty()
        c.disconnect()
        if (code !in 200..299) throw IllegalStateException("HTTP $code " + text.take(160))
        val obj =
            runCatching { JSONObject(text) }.getOrNull()
                ?: throw IllegalStateException("返回不是 JSON，这个服务可能没有 /models")
        val arr =
            obj.optJSONArray("data")
                ?: obj.optJSONArray("models")
                ?: throw IllegalStateException("返回里没有模型列表")
        val all = ArrayList<String>()
        for (i in 0 until arr.length()) {
            val o = arr.optJSONObject(i) ?: continue
            val id =
                o.optString("id").ifBlank {
                    o.optString("slug").ifBlank { o.optString("name") }
                }
            if (id.isNotBlank()) all.add(id)
        }

        val voice = all.filter {
            val n = it.lowercase()
            n.contains("whisper") ||
                n.contains("asr") ||
                n.contains("transcri") ||
                n.contains("sensevoice") ||
                n.contains("paraformer") ||
                n.contains("audio")
        }
        return (voice.ifEmpty { all }).distinct()
    }

    fun speak(text: String): Boolean {
        val t = text.trim()
        if (t.isEmpty()) return false
        error = ""
        val bytes = runCatching {
            val url = URL(ttsBase() + "/audio/speech")
            val json =
                JSONObject()
                    .put("model", Cfg.ttsModel.ifBlank { "tts-1" })
                    .put("voice", Cfg.ttsVoice.ifBlank { "alloy" })
                    .put("input", t.take(4000))
                    .put("response_format", "mp3")
            val c =
                (url.openConnection() as HttpURLConnection).apply {
                    requestMethod = "POST"
                    doOutput = true
                    connectTimeout = 30000
                    readTimeout = 120000
                    setRequestProperty("Content-Type", "application/json")
                    if (key(Cfg.ttsKey).isNotBlank())
                        setRequestProperty("Authorization", "Bearer " + key(Cfg.ttsKey))
                }
            c.outputStream.use { it.write(json.toString().toByteArray()) }
            val code = c.responseCode
            if (code !in 200..299) {
                val msg = c.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                c.disconnect()
                throw IllegalStateException("HTTP $code " + msg.take(200))
            }
            val b = c.inputStream.use { it.readBytes() }
            c.disconnect()
            b
        }
            .getOrElse {
                error = it.message ?: "合成失败"
                return false
            }
        val f = File(App.self.cacheDir, "tts.mp3")
        runCatching { FileOutputStream(f).use { it.write(bytes) } }
        stop()
        val mp = MediaPlayer()
        player = mp
        return runCatching {
            mp.setDataSource(f.absolutePath)
            mp.setOnCompletionListener {
                playing = false
                runCatching { it.release() }
                if (player === it) player = null
            }
            mp.prepare()
            mp.start()
            playing = true
            true
        }
            .getOrElse {
                error = it.message ?: "播放失败"
                playing = false
                runCatching { mp.release() }
                player = null
                false
            }
    }

    fun stop() {
        playing = false
        runCatching { player?.stop() }
        runCatching { player?.release() }
        player = null
    }

    fun release() {
        stop()
        cancelRec()
    }
}
