/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:14
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.native.llm

object Llama {
    private val loadErr: String by lazy {
        val e = runCatching { System.loadLibrary("baicodex") }.exceptionOrNull()
        if (e == null) "" else e.message?.takeIf { it.isNotBlank() } ?: e.javaClass.simpleName
    }

    private val loaded: Boolean by lazy { loadErr.isEmpty() }

    fun interface OnToken {
        fun on(text: String)
    }

    private external fun nativeLoad(path: String, threads: Int, gpuLayers: Int): Long

    private external fun nativeFree(h: Long)

    private external fun nativeMeta(h: Long): String

    private external fun nativeErr(): String

    private external fun nativeCtxNew(h: Long, ctxLen: Int): Long

    private external fun nativeCtxFree(c: Long)

    private external fun nativeSetSampling(
        c: Long,
        temp: Float,
        topP: Float,
        topK: Int,
        repeatPenalty: Float,
        seed: Int,
    )

    private external fun nativeRun(c: Long, prompt: String, maxTokens: Int, cb: OnToken?): Int

    private external fun nativeCancel(c: Long)

    private external fun nativeChat(
        h: Long,
        roles: Array<String>,
        texts: Array<String>,
        addAssistant: Boolean,
    ): String?

    fun available(): Boolean = loaded

    fun loadError(): String = loadErr

    fun lastErr(): String =
        if (!loaded) "native 没加载" else runCatching { nativeErr() }.getOrDefault("")

    fun load(path: String, threads: Int = 0, gpuLayers: Int = 0): Long =
        if (!loaded) 0L else runCatching { nativeLoad(path, threads, gpuLayers) }.getOrDefault(0L)

    fun free(h: Long) {
        if (loaded && h != 0L) runCatching { nativeFree(h) }
    }

    fun meta(h: Long): Map<String, String> {
        if (!loaded || h == 0L) return emptyMap()
        val raw = runCatching { nativeMeta(h) }.getOrDefault("")
        return raw.lineSequence()
            .mapNotNull { line ->
                val i = line.indexOf('=')
                if (i <= 0) null else line.substring(0, i) to line.substring(i + 1)
            }
            .toMap()
    }

    fun ctxNew(h: Long, ctxLen: Int = 0): Long =
        if (!loaded || h == 0L) 0L else runCatching { nativeCtxNew(h, ctxLen) }.getOrDefault(0L)

    fun ctxFree(c: Long) {
        if (loaded && c != 0L) runCatching { nativeCtxFree(c) }
    }

    fun setSampling(
        c: Long,
        temp: Float = 0.8f,
        topP: Float = 0.9f,
        topK: Int = 40,
        repeatPenalty: Float = 1.1f,
        seed: Int = -1,
    ) {
        if (loaded && c != 0L)
            runCatching { nativeSetSampling(c, temp, topP, topK, repeatPenalty, seed) }
    }

    fun run(c: Long, prompt: String, maxTokens: Int = 256, onToken: OnToken? = null): Int =
        if (!loaded || c == 0L) -1
        else runCatching { nativeRun(c, prompt, maxTokens, onToken) }.getOrDefault(-4)

    fun cancel(c: Long) {
        if (loaded && c != 0L) runCatching { nativeCancel(c) }
    }

    fun chat(h: Long, msgs: List<Pair<String, String>>, addAssistant: Boolean = true): String? {
        if (!loaded || h == 0L || msgs.isEmpty()) return null
        val roles = msgs.map { it.first }.toTypedArray()
        val texts = msgs.map { it.second }.toTypedArray()
        return runCatching { nativeChat(h, roles, texts, addAssistant) }.getOrNull()
    }
}
