/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:22:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Volume control for the user-facing streams.
 *
 * AudioManager.setStreamVolume needs no permission, which makes volume the one
 * casually reversible capability of the whole hardware set. Two limits still have
 * to be handled:
 *
 * 1. Since N, a change that would toggle Do Not Disturb throws
 *    SecurityException unless the app holds Notification Policy Access, so every
 *    call catches it and explains how to grant it instead of crashing.
 * 2. Devices under a fixed volume policy ignore the call entirely; isVolumeFixed
 *    tells us before we bother and the result says so.
 *
 * The requested percentage is converted to the stream's own step count, because
 * the number of steps differs per stream and per device (music has 15 to 25,
 * ring has 7, alarm has 7).
 */
package b.ai.device.sys.hw.volume

import android.content.Context
import android.media.AudioManager
import android.os.Build
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log

object Volume {
    private val am: AudioManager? get() =
        App.self.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /** Stream ids exposed to the model, mapped from short names. */
    private val streams = mapOf(
        "music" to AudioManager.STREAM_MUSIC,
        "ring" to AudioManager.STREAM_RING,
        "alarm" to AudioManager.STREAM_ALARM,
        "notification" to AudioManager.STREAM_NOTIFICATION,
        "call" to AudioManager.STREAM_VOICE_CALL,
        "system" to AudioManager.STREAM_SYSTEM
    )

    /** Resolve a stream name; unknown names fall back to music. */
    fun streamOf(name: String): Pair<String, Int> {
        val k = name.trim().lowercase().ifEmpty { "music" }
        val id = streams[k] ?: AudioManager.STREAM_MUSIC
        return (if (streams.containsKey(k)) k else "music") to id
    } //stream lookup

    /** Set one stream to a percentage of its own step range. */
    fun set(stream: String, percent: Int): HwOut {
        val a = am ?: return Log.fail("调整音量", "AudioManager 不可用", "系统没有音频服务")
        if (runCatching { a.isVolumeFixed }.getOrDefault(false)) {
            return Log.fail("调整音量", "AudioManager.setStreamVolume", "这台设备的音量策略是固定的", "该设备不允许应用修改音量")
        }
        val (name, id) = streamOf(stream)
        val max = runCatching { a.getStreamMaxVolume(id) }.getOrDefault(-1)
        if (max <= 0) {
            return Log.fail("调整音量", "getStreamMaxVolume($name)", "取不到该音频流的最大档位", "该音频流在这台设备上不可用")
        }
        val idx = (max.toDouble() * percent.coerceIn(0, 100) / 100.0).toInt().coerceIn(0, max)
        val r = runCatching {
            a.setStreamVolume(id, idx, if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) 0 else 0)
        }
        if (r.isSuccess) {
            val got = runCatching { a.getStreamVolume(id) }.getOrDefault(idx)
            return Log.done("${label(name)}音量已设为 $percent%", "档位 $got/$max")
        }
        val e = r.exceptionOrNull()
        if (e is SecurityException) {
            return Log.fail(
                "调整${label(name)}音量",
                "setStreamVolume($name, $idx, 0)",
                "SecurityException：本次改动会切换「勿扰」状态，但没有通知策略访问权限",
                "到 设置 → 通知 → 勿扰访问 里给本应用授权后重试"
            )
        }
        return Log.fail("调整${label(name)}音量", "setStreamVolume($name, $idx, 0)", describe(e), null)
    } //set volume

    /** Read back every stream the model can address. */
    fun state(): HwOut {
        val a = am ?: return Log.fail("读取音量", "AudioManager 不可用", "系统没有音频服务")
        val sb = StringBuilder("当前音量：")
        for ((name, id) in streams) {
            val cur = runCatching { a.getStreamVolume(id) }.getOrDefault(-1)
            val max = runCatching { a.getStreamMaxVolume(id) }.getOrDefault(-1)
            if (cur < 0 || max <= 0) continue
            val pct = cur * 100 / max
            sb.append("\n  ").append(label(name)).append(' ').append(pct).append("%（").append(cur).append('/').append(max).append('）')
        }
        if (runCatching { a.ringerMode }.getOrDefault(-1) == AudioManager.RINGER_MODE_SILENT) {
            sb.append("\n注意：当前是静音模式，铃声与通知音量虽然写入了但不会响")
        }
        return HwOut(true, sb.toString())
    } //read volume

    /** Enable or disable silent mode through ringer mode, not through volume. */
    fun ringer(mode: String): HwOut {
        val a = am ?: return Log.fail("切换铃声模式", "AudioManager 不可用", "系统没有音频服务")
        val target = when (mode.trim().lowercase()) {
            "silent" -> AudioManager.RINGER_MODE_SILENT
            "vibrate" -> AudioManager.RINGER_MODE_VIBRATE
            "normal" -> AudioManager.RINGER_MODE_NORMAL
            else -> return Log.fail(
                "切换铃声模式",
                "参数校验",
                "mode=$mode 不是 silent / vibrate / normal",
                "只接受 silent（静音）/ vibrate（振动）/ normal（响铃）"
            )
        }
        val r = runCatching { a.ringerMode = target }
        if (r.isSuccess) {
            val got = runCatching { a.ringerMode }.getOrDefault(-1)
            return Log.done("铃声模式已切换", "当前状态码 $got")
        }
        val e = r.exceptionOrNull()
        if (e is SecurityException) {
            return Log.fail(
                "切换铃声模式",
                "ringerMode = $target",
                "SecurityException：切换静音属于勿扰策略，需要通知策略访问权限",
                "到 设置 → 通知 → 勿扰访问 里给本应用授权后重试"
            )
        }
        return Log.fail("切换铃声模式", "ringerMode = $target", describe(e), null)
    } //ringer mode

    private fun label(name: String): String = when (name) {
        "music" -> "媒体"
        "ring" -> "铃声"
        "alarm" -> "闹钟"
        "notification" -> "通知"
        "call" -> "通话"
        else -> "系统"
    } //stream label

    private fun describe(e: Throwable?): String = when (e) {
        null -> "原因未知"
        is SecurityException -> "SecurityException：" + (e.message ?: "")
        else -> e.javaClass.simpleName + "：" + (e.message ?: "")
    } //error text
} //volume