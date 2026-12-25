/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.model.voice

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.Log
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.misc.state.MainState

private const val TAG = "bai-voice"

object Voice {

    private var sysOn by MainState(false)

    val listening: Boolean
        get() = if (Audio.engine() != "sys") Audio.recing || Audio.busy else sysOn

    var sysError by MainState("")
        private set

    val error: String
        get() = if (Audio.engine() != "sys") Audio.error.ifBlank { sysError } else sysError

    private var sr: SpeechRecognizer? = null

    private var sysBroken = false

    fun toggle(ctx: Context, onText: (String) -> Unit) {
        if (apiFirst()) {
            Audio.toggleAsr(onText)
            return
        }
        if (sysOn) {
            stop()
            return
        }
        startSys(ctx, onText)
    }

    fun clearError() {
        sysError = ""
        Audio.clearError()
    }

    fun holdStart(ctx: Context, onText: (String) -> Unit) {
        sysError = ""
        if (apiFirst()) {
            Audio.toggleAsr(onText)
            return
        }
        startSys(ctx, onText)
    }

    fun holdEnd() {
        if (apiFirst()) {
            Audio.toggleAsr {}
            return
        }
        stop()
    }

    fun holdCancel() {
        Audio.cancelRec()
        runCatching { sr?.cancel() }
        release()
        sysError = ""
    }

    private fun apiFirst(): Boolean {
        val e = Audio.engine()

        if (e == "openai" || e == "deepgram" || e == "sherpa") return true
        return sysBroken && hasApi()
    }

    private fun startSys(ctx: Context, onText: (String) -> Unit) {
        sysError = ""
        if (!SpeechRecognizer.isRecognitionAvailable(ctx)) {
            Log.w(TAG, "isRecognitionAvailable=false，系统里没有可用的识别服务")
            sysError = ctx.getString(R.string.vo_no_service)
            return
        }

        release()

        val offline = Cfg.asrOffline
        val r = runCatching {
            if (offline && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                SpeechRecognizer.createOnDeviceSpeechRecognizer(ctx)
            } else {
                SpeechRecognizer.createSpeechRecognizer(ctx)
            }
        }
            .getOrNull()
        if (r == null) {
            Log.w(TAG, "createSpeechRecognizer 返回 null")
            sysError = ctx.getString(R.string.vo_init_fail)
            return
        }
        sr = r
        r.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) {}

                override fun onBeginningOfSpeech() {}

                override fun onRmsChanged(rmsdB: Float) {}

                override fun onBufferReceived(buffer: ByteArray?) {}

                override fun onEndOfSpeech() {}

                override fun onError(e: Int) {
                    Log.w(TAG, "onError code=$e lang=${Cfg.asrLang} -> ${errText(ctx, e)}")
                    sysOn = false

                    if (e == SpeechRecognizer.ERROR_CLIENT) {
                        sysBroken = true
                        release()
                        if (hasApi()) {
                            sysError = ctx.getString(R.string.vo_fallback)
                            Audio.toggleAsr(onText)
                        } else {
                            sysError = ctx.getString(R.string.vo_need_api)
                        }
                        return
                    }
                    sysError = errText(ctx, e)
                    release()
                }

                override fun onResults(results: Bundle?) {
                    sysOn = false
                    val list = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                    Log.i(TAG, "onResults ${list?.size ?: 0} 条")
                    val t = list?.firstOrNull().orEmpty()
                    if (t.isNotBlank()) onText(t)
                    release()
                }

                override fun onPartialResults(partialResults: Bundle?) {}

                override fun onEvent(eventType: Int, params: Bundle?) {}
            },
        )
        val i =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(
                    RecognizerIntent.EXTRA_LANGUAGE_MODEL,
                    RecognizerIntent.LANGUAGE_MODEL_FREE_FORM,
                )
                putExtra(RecognizerIntent.EXTRA_LANGUAGE, Cfg.asrLang.ifBlank { "zh-CN" })
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)

                if (offline) putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
            }

        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post { runCatching { r.startListening(i) } }
            sysOn = true
            return
        }
        val ok = runCatching { r.startListening(i) }.isSuccess
        if (!ok) {
            Log.w(TAG, "startListening 抛异常")
            sysError = ctx.getString(R.string.vo_start_fail)
            release()
            return
        }
        sysOn = true
    }

    fun stop() {
        runCatching { sr?.stopListening() }
        sysOn = false
    }

    fun release() {
        runCatching { sr?.destroy() }
        sr = null
        sysOn = false
    }

    private fun hasApi(): Boolean = Cfg.asrBase.isNotBlank() || Cfg.asrKey.isNotBlank()

    private fun errText(c: Context, e: Int): String =
        when (e) {
            SpeechRecognizer.ERROR_AUDIO -> c.getString(R.string.vo_audio)
            SpeechRecognizer.ERROR_CLIENT -> c.getString(R.string.vo_client)
            SpeechRecognizer.ERROR_INSUFFICIENT_PERMISSIONS -> c.getString(R.string.vo_perm)
            SpeechRecognizer.ERROR_NETWORK -> c.getString(R.string.vo_net)
            SpeechRecognizer.ERROR_NETWORK_TIMEOUT -> c.getString(R.string.vo_net_timeout)
            SpeechRecognizer.ERROR_NO_MATCH -> c.getString(R.string.vo_no_match)
            SpeechRecognizer.ERROR_RECOGNIZER_BUSY -> c.getString(R.string.vo_busy)
            SpeechRecognizer.ERROR_SERVER -> c.getString(R.string.vo_server)
            SpeechRecognizer.ERROR_SPEECH_TIMEOUT -> c.getString(R.string.vo_speech_timeout)
            else -> c.getString(R.string.vo_fail_fmt, e)
        }
}
