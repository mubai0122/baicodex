/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Screen brightness.
 *
 * The percentage the user gives must be converted to the raw value the framework
 * stores in Settings.System.SCREEN_BRIGHTNESS, and that range is not a constant.
 * AOSP uses 0..255. MIUI widened it to 255 / 1023 / 2047 / 4095 / 8192 across
 * Android P through S, then deliberately went back to 255 on Android T to match
 * the public API. Some HyperOS builds still report a large value in
 * config_screenBrightnessSettingMaximum from the resource overlay while the
 * framework reads 0..255, so trusting the config alone makes brightness overshoot.
 *
 * The reliable probe is reflection on PowerManager.BRIGHTNESS_ON, which is the
 * value the framework itself clamps against. The resource is only a secondary
 * signal, and it never wins over the reflected constant.
 *
 * Writing needs WRITE_SETTINGS or the privilege layer, and the write is verified
 * because the auto-brightness controller on several ROMs rewrites the key.
 */
package b.ai.device.sys.hw.bright

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

/** One brightness implementation; vendor files override only the range probe. */
interface BrightImpl {
    fun set(percent: Int): HwOut

    fun state(): HwOut

    fun auto(on: Boolean): HwOut
} //brightness contract

/** Base brightness: reflect the real range, write, then verify. */
open class BaseBright : BrightImpl {
    protected val ctx: Context get() = App.self

    protected fun canWrite(): Boolean = runCatching { Settings.System.canWrite(ctx) }.getOrDefault(false)

    /**
     * Raw maximum of the brightness key.
     *
     * PowerManager.BRIGHTNESS_ON is a hidden constant the framework uses as the
     * clamp for the very same setting, so it is authoritative. Reflection failure
     * falls back to 255, which is the AOSP value on every modern build.
     */
    protected open fun maxRaw(): Int = runCatching {
        PowerManager::class.java.getField("BRIGHTNESS_ON").getInt(null)
    }.getOrDefault(255).takeIf { it > 0 } ?: 255 //range max

    /** Raw minimum: 1 on AOSP, and above 1 only on the widened MIUI ranges. */
    protected open fun minRaw(max: Int): Int = if (max > 255) {
        runCatching {
            ctx.resources.getInteger(
                ctx.resources.getIdentifier("config_screenBrightnessSettingMinimum", "integer", "android")
            )
        }.getOrDefault(1)
    } else 1 //range min

    @Suppress("DEPRECATION")
    protected fun read(): Int = runCatching {
        Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1)
    }.getOrDefault(-1)

    /** Convert a percentage into the raw scale, clamped at both ends. */
    protected fun raw(percent: Int, max: Int, min: Int): Int {
        val p = percent.coerceIn(0, 100)
        if (p == 0) return if (min > 1) min else 1
        return (min + (max - min).toDouble() * p / 100.0).toInt().coerceIn(1, max)
    } //percent to raw

    protected open fun write(raw: Int): String {
        if (canWrite()) {
            val ok = runCatching {
                Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw)
            }.getOrDefault(false)
            return if (ok) "WRITE_SETTINGS 写入成功" else "WRITE_SETTINGS 写入被拒"
        }
        val r = Priv.put("system", "screen_brightness", raw.toString())
        return r.trail
    } //write raw

    override fun set(percent: Int): HwOut {
        val max = maxRaw()
        val min = minRaw(max)
        val raw = raw(percent, max, min)
        val trail = write(raw)
        val got = read()
        //Rewriting auto brightness off is not needed: the system keeps the mode and
        //the manual value in separate keys, so writing the value is enough.
        if (got >= 0 && kotlin.math.abs(got - raw) <= max / 100) {
            return Log.done("亮度已调到 $percent%", "raw=$raw / $min..$max")
        }
        return Log.fail(
            "把亮度调到 $percent%",
            trail + " -> 读回校验",
            "目标 raw=$raw，读回 raw=$got（量程 $min..$max）",
            hint()
        )
    } //set brightness

    override fun state(): HwOut {
        val max = maxRaw()
        val min = minRaw(max)
        val cur = read()
        if (cur < 0) return Log.fail("读取亮度", "Settings.System.SCREEN_BRIGHTNESS 读不到", null, "可能需要「修改系统设置」权限")
        val pct = if (max <= min) 0 else ((cur - min) * 100 / (max - min)).coerceIn(0, 100)
        val auto = runCatching {
            Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, 0) ==
                Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }.getOrDefault(false)
        return Log.done(
            "当前亮度 $pct%" + if (auto) "（自动亮度已开启）" else "",
            "raw=$cur / $min..$max"
        )
    } //read state

    override fun auto(on: Boolean): HwOut {
        val v = if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        val trail = if (canWrite()) {
            runCatching {
                Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, v)
            }.getOrDefault(false).let { if (it) "WRITE_SETTINGS 写入成功" else "WRITE_SETTINGS 写入被拒" }
        } else Priv.put("system", "screen_brightness_mode", v.toString()).trail
        val got = runCatching {
            Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)
        }.getOrDefault(-1)
        if (got == v) return Log.done(if (on) "自动亮度已开启" else "自动亮度已关闭", "mode=$v")
        return Log.fail(
            if (on) "开启自动亮度" else "关闭自动亮度",
            trail + " -> 读回校验",
            "写完后读回 screen_brightness_mode=$got",
            hint()
        )
    } //auto brightness

    protected open fun hint(): String =
        "亮度写入需要「修改系统设置」权限或 root / Shizuku；开着自动亮度时系统可能立刻改回原值"
} //base brightness

/** Facade: pick the vendor implementation for the current ROM. */
object Bright {
    val impl: BrightImpl by lazy {
        when {
            b.ai.device.sys.hw.Vendor.isMi -> b.ai.device.sys.hw.bright.mi.MiBright()
            b.ai.device.sys.hw.Vendor.isOppo -> b.ai.device.sys.hw.bright.oppo.OppoBright()
            b.ai.device.sys.hw.Vendor.isVivo -> b.ai.device.sys.hw.bright.vivo.VivoBright()
            b.ai.device.sys.hw.Vendor.isSamsung -> b.ai.device.sys.hw.bright.samsung.SamsungBright()
            else -> BaseBright()
        }
    } //vendor impl

    fun set(percent: Int): HwOut = impl.set(percent)

    fun state(): HwOut = impl.state()

    fun auto(on: Boolean): HwOut = impl.auto(on)

    val name: String get() = impl.javaClass.simpleName
} //brightness facade