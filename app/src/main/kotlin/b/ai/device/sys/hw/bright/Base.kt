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

package b.ai.device.sys.hw.bright

import android.content.Context
import android.os.PowerManager
import android.provider.Settings
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

interface BrightImpl {
    fun set(percent: Int): HwOut

    fun state(): HwOut

    fun auto(on: Boolean): HwOut
}

open class BaseBright : BrightImpl {
    protected val ctx: Context
        get() = App.self

    protected fun canWrite(): Boolean = runCatching {
        Settings.System.canWrite(ctx)
    }
        .getOrDefault(false)

    protected open fun maxRaw(): Int =
        runCatching {
                PowerManager::class.java.getField("BRIGHTNESS_ON").getInt(null)
            }
            .getOrDefault(255)
            .takeIf { it > 0 } ?: 255

    protected open fun minRaw(max: Int): Int =
        if (max > 255) {
            runCatching {
                    ctx.resources.getInteger(
                        ctx.resources.getIdentifier(
                            "config_screenBrightnessSettingMinimum",
                            "integer",
                            "android",
                        ),
                    )
                }
                .getOrDefault(1)
        } else 1

    @Suppress("DEPRECATION")
    protected fun read(): Int = runCatching {
        Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, -1)
    }
        .getOrDefault(-1)

    protected fun raw(percent: Int, max: Int, min: Int): Int {
        val p = percent.coerceIn(0, 100)
        if (p == 0) return if (min > 1) min else 1
        return (min + (max - min).toDouble() * p / 100.0).toInt().coerceIn(1, max)
    }

    protected open fun write(raw: Int): String {
        if (canWrite()) {
            val ok = runCatching {
                Settings.System.putInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS, raw)
            }
                .getOrDefault(false)
            return if (ok) "WRITE_SETTINGS 写入成功" else "WRITE_SETTINGS 写入被拒"
        }
        val r = Priv.put("system", "screen_brightness", raw.toString())
        return r.trail
    }

    override fun set(percent: Int): HwOut {
        val max = maxRaw()
        val min = minRaw(max)
        val raw = raw(percent, max, min)
        val trail = write(raw)
        val got = read()

        if (got >= 0 && kotlin.math.abs(got - raw) <= max / 100) {
            return Log.done("亮度已调到 $percent%", "raw=$raw / $min..$max")
        }
        return Log.fail(
            "把亮度调到 $percent%",
            trail + " -> 读回校验",
            "目标 raw=$raw，读回 raw=$got（量程 $min..$max）",
            hint(),
        )
    }

    override fun state(): HwOut {
        val max = maxRaw()
        val min = minRaw(max)
        val cur = read()
        if (cur < 0)
            return Log.fail("读取亮度", "Settings.System.SCREEN_BRIGHTNESS 读不到", null, "可能需要「修改系统设置」权限")
        val pct = if (max <= min) 0 else ((cur - min) * 100 / (max - min)).coerceIn(0, 100)
        val auto = runCatching {
            Settings.System.getInt(
                ctx.contentResolver,
                Settings.System.SCREEN_BRIGHTNESS_MODE,
                0,
            ) == Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
        }
            .getOrDefault(false)
        return Log.done(
            "当前亮度 $pct%" + if (auto) "（自动亮度已开启）" else "",
            "raw=$cur / $min..$max",
        )
    }

    override fun auto(on: Boolean): HwOut {
        val v =
            if (on) Settings.System.SCREEN_BRIGHTNESS_MODE_AUTOMATIC
            else Settings.System.SCREEN_BRIGHTNESS_MODE_MANUAL
        val trail =
            if (canWrite()) {
                runCatching {
                        Settings.System.putInt(
                            ctx.contentResolver,
                            Settings.System.SCREEN_BRIGHTNESS_MODE,
                            v,
                        )
                    }
                    .getOrDefault(false)
                    .let { if (it) "WRITE_SETTINGS 写入成功" else "WRITE_SETTINGS 写入被拒" }
            } else Priv.put("system", "screen_brightness_mode", v.toString()).trail
        val got = runCatching {
            Settings.System.getInt(ctx.contentResolver, Settings.System.SCREEN_BRIGHTNESS_MODE, -1)
        }
            .getOrDefault(-1)
        if (got == v) return Log.done(if (on) "自动亮度已开启" else "自动亮度已关闭", "mode=$v")
        return Log.fail(
            if (on) "开启自动亮度" else "关闭自动亮度",
            trail + " -> 读回校验",
            "写完后读回 screen_brightness_mode=$got",
            hint(),
        )
    }

    protected open fun hint(): String = "亮度写入需要「修改系统设置」权限或 root / Shizuku；开着自动亮度时系统可能立刻改回原值"
}

object Bright {
    val impl: BrightImpl by lazy {
        when {
            b.ai.device.sys.hw.Vendor.isMi -> b.ai.device.sys.hw.bright.mi.MiBright()
            b.ai.device.sys.hw.Vendor.isOppo -> b.ai.device.sys.hw.bright.oppo.OppoBright()
            b.ai.device.sys.hw.Vendor.isVivo -> b.ai.device.sys.hw.bright.vivo.VivoBright()
            b.ai.device.sys.hw.Vendor.isSamsung -> b.ai.device.sys.hw.bright.samsung.SamsungBright()
            else -> BaseBright()
        }
    }

    fun set(percent: Int): HwOut = impl.set(percent)

    fun state(): HwOut = impl.state()

    fun auto(on: Boolean): HwOut = impl.auto(on)

    val name: String
        get() = impl.javaClass.simpleName
}
