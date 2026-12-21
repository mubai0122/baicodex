/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Media controller: play / pause / stop / previous / next plus media volume by percent or by step.
 *
 * Playback keys have no public API a normal app may call. AudioManager.dispatchMediaKeyEvent
 * needs MEDIA_CONTENT_CONTROL (signature|privileged), and MediaSessionManager.getActiveSessions
 * needs an enabled NotificationListenerService, so the only route that works without extra
 * permissions is the shell: `cmd media_session dispatch <play|pause|play-pause|stop|next|prev>`
 * from Android 11, and `input keyevent KEYCODE_MEDIA_*` on older builds.
 *
 * Two shell quirks are handled here:
 * 1. Android 11 and 12 pass an empty package name from `cmd media_session dispatch`, which some
 *    Media3 sessions reject by crashing ("packageName should be nonempty"). Those two releases
 *    therefore try `input keyevent` first and only fall back to the session command.
 * 2. From Android 13 the shell fills in `com.android.shell`, so the session command is preferred;
 *    input injection still works as the fallback.
 *
 * Volume uses AudioManager directly (no permission for STREAM_MUSIC). After a write the index is
 * read back: when headphones hit the safe-volume ceiling the system silently clamps the value,
 * so the write is retried once with FLAG_SHOW_UI, letting the system show its own warning dialog
 * instead of claiming the requested volume took effect. Vendor subclasses override only the
 * parts that actually differ; the selection happens in [Media].
 */
package b.ai.device.sys.hw.media

import android.content.Context
import android.media.AudioManager
import android.os.Build
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv
import b.ai.device.sys.hw.volume.Volume

/** One media controller implementation; vendor files override only what differs. */
interface MediaImpl {
    /** Send one playback key: play / pause / toggle / stop / next / previous. */
    fun command(kind: String): HwOut

    /** Set media volume by percent (0..100) or by raw step level (0..max); level wins when both present. */
    fun volume(percent: Int?, level: Int?, stream: String): HwOut

    /** Raise or lower volume by a number of steps. */
    fun step(stream: String, up: Boolean, steps: Int): HwOut

    /** Current volume plus the adapter name, so a failure report can name the vendor path. */
    fun state(): HwOut
} //media contract

/** MediaSession dispatch word for a playback action; null when the action is unknown. */
internal fun mediaSessionWord(kind: String): String? = when (kind) {
    "play" -> "play"
    "pause" -> "pause"
    "toggle" -> "play-pause"
    "stop" -> "stop"
    "next" -> "next"
    "previous" -> "previous"
    else -> null
} //session word

/** KeyEvent name for the input fallback of a playback action; null when unknown. */
internal fun mediaKeyCode(kind: String): String? = when (kind) {
    "play" -> "KEYCODE_MEDIA_PLAY"
    "pause" -> "KEYCODE_MEDIA_PAUSE"
    "toggle" -> "KEYCODE_MEDIA_PLAY_PAUSE"
    "stop" -> "KEYCODE_MEDIA_STOP"
    "next" -> "KEYCODE_MEDIA_NEXT"
    "previous" -> "KEYCODE_MEDIA_PREVIOUS"
    else -> null
} //keycode name

/**
 * Base command order for one playback action.
 *
 * Android 11/12: input first, session command second (Media3 empty package bug).
 * Android 13+: session command first, input second.
 * Android 10 and older: input only, `cmd media_session dispatch` did not exist.
 */
internal fun baseDispatchCommands(kind: String, sdk: Int): List<String> {
    val word = mediaSessionWord(kind) ?: return emptyList()
    val key = mediaKeyCode(kind) ?: return emptyList()
    val session = "cmd media_session dispatch $word"
    val input = "input keyevent $key"
    return when {
        sdk >= 33 -> listOf(session, input)
        sdk >= 30 -> listOf(input, session)
        else -> listOf(input)
    }
} //base plan

/**
 * MIUI / HyperOS command order.
 *
 * HyperOS gates input injection behind the「USB 调试（安全设置）」switch: `input keyevent` exits 0
 * but prints a SecurityException, so the base order (input first on API 30..32) fails there.
 * The session command does not need that switch, hence session first from Android 11 and input
 * only as fallback.
 */
internal fun miDispatchCommands(kind: String, sdk: Int): List<String> {
    val word = mediaSessionWord(kind) ?: return emptyList()
    val key = mediaKeyCode(kind) ?: return emptyList()
    val session = "cmd media_session dispatch $word"
    val input = "input keyevent $key"
    return if (sdk >= 30) listOf(session, input) else listOf(input)
} //mi plan

/** Base media controller: shell key dispatch plus AudioManager volume. */
open class BaseMedia : MediaImpl {
    protected val ctx: Context get() = App.self

    private val am: AudioManager? get() = ctx.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

    /** Command order for one playback action; vendor subclasses override this only. */
    protected open fun dispatchCommands(kind: String): List<String> =
        baseDispatchCommands(kind, Build.VERSION.SDK_INT)

    private fun verb(kind: String): String = when (kind) {
        "play" -> "播放"
        "pause" -> "暂停"
        "toggle" -> "切换播放/暂停"
        "stop" -> "停止播放"
        "next" -> "下一首"
        "previous" -> "上一首"
        else -> kind
    } //action verb

    override fun command(kind: String): HwOut {
        val cmds = dispatchCommands(kind)
        if (cmds.isEmpty()) {
            return Log.fail("媒体控制", "参数校验", "不支持的播放动作：$kind", "可用：play / pause / toggle / stop / next / previous")
        }
        val trail = StringBuilder()
        for (cmd in cmds) {
            val r = Priv.exec(cmd, 12_000L)
            if (trail.isNotEmpty()) trail.append(" -> ")
            trail.append(r.trail)
            // A zero exit code with a denial message is a failed injection on several ROMs, so
            // Priv.Run.ok already checked both; only a clean run counts as success
            if (r.ok) return Log.done(verb(kind), "通道：$cmd")
        }
        return Log.fail(
            "媒体控制（${verb(kind)}）",
            trail.toString().ifEmpty { "无可用通道" },
            "所有播放控制通道都失败了（需要 root / Shizuku，或系统允许 shell 注入按键）",
            "确认工作方式已开 Shizuku/Root；MIUI / HyperOS 还需在开发者选项里打开「USB 调试（安全设置）」"
        )
    } //command

    private fun streamLabel(name: String): String = when (name) {
        "music" -> "媒体"
        "ring" -> "铃声"
        "alarm" -> "闹钟"
        "notification" -> "通知"
        "call" -> "通话"
        else -> "系统"
    } //stream label

    /**
     * Write one index and verify it by read-back.
     *
     * The second write uses FLAG_SHOW_UI, which is the only sanctioned way to trigger the
     * system's safe-volume confirmation when headphones clamp the requested level.
     */
    private fun applyIndex(name: String, id: Int, max: Int, target: Int, title: String): HwOut {
        val a = am ?: return Log.fail(title, "AudioManager 不可用", "系统没有音频服务")
        if (runCatching { a.isVolumeFixed }.getOrDefault(false)) {
            return Log.fail(title, "AudioManager.setStreamVolume", "这台设备的音量策略是固定的", "该设备不允许应用修改音量")
        }
        val r = runCatching { a.setStreamVolume(id, target, 0) }
        if (r.isFailure) {
            val e = r.exceptionOrNull()
            if (e is SecurityException) {
                return Log.fail(
                    title,
                    "setStreamVolume($name, $target, 0)",
                    "SecurityException：本次改动会切换「勿扰」状态，但没有通知策略访问权限",
                    "到 设置 → 通知 → 勿扰访问 里给本应用授权后重试"
                )
            }
            return Log.fail(title, "setStreamVolume($name, $target, 0)", e?.let { it.javaClass.simpleName + "：" + (it.message ?: "") })
        }
        var got = runCatching { a.getStreamVolume(id) }.getOrDefault(-1)
        if (got in 0 until target) {
            // Safe media volume clamp: retry with the UI flag so the system can ask the user
            runCatching { a.setStreamVolume(id, target, AudioManager.FLAG_SHOW_UI) }
            got = runCatching { a.getStreamVolume(id) }.getOrDefault(got)
        }
        if (got in 0 until target) {
            return Log.fail(
                title,
                "setStreamVolume($name, $target, FLAG_SHOW_UI) -> 读回校验",
                "目标档位 $target，读回 $got / $max",
                "目标是最大 $max 档，但系统只接受了 $got：耳机安全音量或厂商音量策略在拦截，需在系统弹窗里确认后再调"
            )
        }
        val pct = if (max <= 0) 0 else got * 100 / max
        return Log.done("${streamLabel(name)}音量已调到 $pct%", "档位 $got/$max")
    } //apply index

    override fun volume(percent: Int?, level: Int?, stream: String): HwOut {
        if (percent != null && percent !in 0..100) {
            return Log.fail("调音量", "参数校验", "percent=$percent 越界", "percent 取 0..100")
        }
        val a = am ?: return Log.fail("调音量", "AudioManager 不可用", "系统没有音频服务")
        val (name, id) = Volume.streamOf(stream)
        val max = runCatching { a.getStreamMaxVolume(id) }.getOrDefault(-1)
        if (max <= 0) return Log.fail("调${streamLabel(name)}音量", "getStreamMaxVolume($name)", "取不到该音频流的最大档位", "该音频流在这台设备上不可用")
        val target = when {
            level != null -> {
                if (level !in 0..max) {
                    return Log.fail("调${streamLabel(name)}音量", "参数校验", "level=$level 越界（0..$max）", "档位从 0 数到 $max")
                }
                level
            }
            percent != null -> (max.toDouble() * percent / 100.0).toInt().coerceIn(0, max)
            else -> return Log.fail("调${streamLabel(name)}音量", "参数校验", "没有给 percent 或 level", "给 percent（0..100）或 level（0..$max），查当前值用 action=state")
        }
        return applyIndex(name, id, max, target, "调${streamLabel(name)}音量")
    } //set volume

    override fun step(stream: String, up: Boolean, steps: Int): HwOut {
        val a = am ?: return Log.fail("调音量", "AudioManager 不可用", "系统没有音频服务")
        val (name, id) = Volume.streamOf(stream)
        val max = runCatching { a.getStreamMaxVolume(id) }.getOrDefault(-1)
        if (max <= 0) return Log.fail("调${streamLabel(name)}音量", "getStreamMaxVolume($name)", "取不到该音频流的最大档位", "该音频流在这台设备上不可用")
        val n = steps.coerceAtLeast(1)
        if (n > max) return Log.fail("调${streamLabel(name)}音量", "参数校验", "step=$steps 超过最大档位 $max", "step 取 1..$max，默认 1")
        val cur = runCatching { a.getStreamVolume(id) }.getOrDefault(-1)
        if (cur < 0) return Log.fail("调${streamLabel(name)}音量", "getStreamVolume($name)", "读不到当前档位")
        val target = (if (up) cur + n else cur - n).coerceIn(0, max)
        if (target == cur) {
            val pct = cur * 100 / max
            return Log.done("${streamLabel(name)}音量已在${if (up) "最高" else "最低"}档", "$pct%（档位 $cur/$max）")
        }
        return applyIndex(name, id, max, target, "调${streamLabel(name)}音量")
    } //step volume

    override fun state(): HwOut {
        val a = am ?: return Log.fail("读取媒体状态", "AudioManager 不可用", "系统没有音频服务")
        val (name, id) = Volume.streamOf("music")
        val max = runCatching { a.getStreamMaxVolume(id) }.getOrDefault(-1)
        val cur = runCatching { a.getStreamVolume(id) }.getOrDefault(-1)
        if (max <= 0 || cur < 0) {
            return Log.fail("读取媒体状态", "getStreamVolume($name)", "取不到媒体音量", "该音频流在这台设备上不可用")
        }
        val pct = cur * 100 / max
        val sb = StringBuilder()
        sb.append("媒体控制器（").append(javaClass.simpleName).append("）")
        sb.append("\n媒体音量：").append(pct).append("%（档位 ").append(cur).append('/').append(max).append("）")
        if (runCatching { a.ringerMode }.getOrDefault(-1) == AudioManager.RINGER_MODE_SILENT) {
            sb.append("\n注意：当前是静音模式，播放控制仍会生效但不会有声音")
        }
        return HwOut(true, sb.toString())
    } //state
} //base media

/** Facade: pick the vendor implementation for the current ROM. */
object Media {
    val actions: List<String> = listOf(
        "play", "pause", "toggle", "stop", "next", "previous",
        "volume", "volume_up", "volume_down", "state"
    )

    /** Chinese label for one action, used by the tool card title. */
    fun label(action: String): String = when (action) {
        "play" -> "播放"
        "pause" -> "暂停"
        "toggle" -> "切换播放暂停"
        "stop" -> "停止播放"
        "next" -> "下一首"
        "previous", "prev" -> "上一首"
        "volume" -> "调音量"
        "volume_up" -> "音量加"
        "volume_down" -> "音量减"
        "state" -> "查媒体状态"
        else -> action
    } //action label

    /**
     * Whether the action stays inside the app process.
     * Volume and state use AudioManager only; playback keys go through the privilege layer.
     */
    fun appLevel(action: String): Boolean = when (action.trim().lowercase()) {
        "volume", "volume_up", "volume_down", "state" -> true
        else -> false
    } //app level

    val impl: MediaImpl by lazy {
        when {
            b.ai.device.sys.hw.Vendor.isMi -> b.ai.device.sys.hw.media.mi.MiMedia()
            b.ai.device.sys.hw.Vendor.isOppo -> b.ai.device.sys.hw.media.oppo.OppoMedia()
            b.ai.device.sys.hw.Vendor.isVivo -> b.ai.device.sys.hw.media.vivo.VivoMedia()
            b.ai.device.sys.hw.Vendor.isSamsung -> b.ai.device.sys.hw.media.samsung.SamsungMedia()
            b.ai.device.sys.hw.Vendor.isHonor || b.ai.device.sys.hw.Vendor.isHuawei ->
                b.ai.device.sys.hw.media.honor.HonorMedia()
            else -> BaseMedia()
        }
    } //vendor impl

    val name: String get() = impl.javaClass.simpleName

    /** Dispatch one action; args are read with presence checks so 0 is a real value. */
    fun run(action: String, a: org.json.JSONObject): HwOut {
        val act = action.trim().lowercase()
        val stream = a.optString("stream", "music")
        return when (act) {
            "play", "pause", "toggle", "stop", "next" -> impl.command(act)
            "previous", "prev" -> impl.command("previous")
            "volume" -> impl.volume(
                percent = if (a.has("percent")) a.optInt("percent", -1) else null,
                level = if (a.has("level")) a.optInt("level", -1) else null,
                stream = stream
            )
            "volume_up" -> impl.step(stream, up = true, steps = a.optInt("step", 1))
            "volume_down" -> impl.step(stream, up = false, steps = a.optInt("step", 1))
            "state" -> impl.state()
            else -> Log.fail(
                "执行媒体控制",
                "action 分发",
                "action=$action 不在支持清单里",
                "可用动作：" + actions.joinToString(" / ")
            )
        }
    } //dispatch
} //media facade