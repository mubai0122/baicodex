/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:16:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Auto-rotate and screen orientation lock.
 *
 * Two settings keys work together. accelerometer_rotation decides whether the
 * sensor drives the screen, and when it is off user_rotation holds the locked
 * angle as 0 / 1 / 2 / 3 for 0 / 90 / 180 / 270 degrees.
 *
 * Writing them needs WRITE_SETTINGS, a protection-level permission the user must
 * grant from a settings screen, so every call checks canWrite first and returns a
 * one-tap fix instead of a raw SecurityException. When the app lacks the grant,
 * the same keys are written through the privilege layer, which needs no consent.
 *
 * The vendor problem is real: several ROMs accept the write and then keep the
 * sensor off, or flip it back within a second, so the result is always read back
 * and reported as a rollback rather than a success.
 */
package b.ai.device.sys.hw.rotate

import android.content.Context
import android.provider.Settings
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

/** One rotate implementation. Vendor files override only the write path. */
interface RotateImpl {
    fun auto(on: Boolean): HwOut

    fun lock(degrees: Int): HwOut

    fun state(): HwOut
} //rotate contract

/** Base auto-rotate: WRITE_SETTINGS first, privilege layer second. */
open class BaseRotate : RotateImpl {
    protected val ctx: Context get() = App.self

    /** Whether the user granted the protection-level write permission. */
    protected fun canWrite(): Boolean = runCatching { Settings.System.canWrite(ctx) }.getOrDefault(false)

    @Suppress("DEPRECATION")
    protected fun read(key: String, def: Int): Int =
        runCatching { Settings.System.getInt(ctx.contentResolver, key, def) }.getOrDefault(def)

    /**
     * Write one settings key, preferring the in-app API.
     *
     * The API path only exists when WRITE_SETTINGS is granted. Both paths end in
     * the same verification, so the caller does not care which one ran.
     */
    protected open fun write(key: String, value: Int): String {
        if (canWrite()) {
            val ok = runCatching {
                Settings.System.putInt(ctx.contentResolver, key, value)
            }.getOrDefault(false)
            return if (ok) "WRITE_SETTINGS 写入成功" else "WRITE_SETTINGS 写入被拒"
        }
        val r = Priv.put("system", key, value.toString())
        return r.trail
    } //write setting

    /** Poll until the key reports the wanted value. */
    protected fun settle(key: String, want: Int, tries: Int = 15): Boolean {
        repeat(tries) {
            if (read(key, -1) == want) return true
            runCatching { Thread.sleep(100L) }
        }
        return read(key, -1) == want
    } //settle poll

    override fun auto(on: Boolean): HwOut {
        val want = if (on) 1 else 0
        val trail = write(Settings.System.ACCELEROMETER_ROTATION, want)
        //Turning the sensor back on is meaningless unless the locked angle is also
        //cleared, so the same call resets user_rotation to the natural orientation.
        if (on) write(Settings.System.USER_ROTATION, 0)
        if (settle(Settings.System.ACCELEROMETER_ROTATION, want)) {
            return Log.done(if (on) "自动旋转已开启" else "自动旋转已关闭", "accelerometer_rotation=$want")
        }
        return Log.fail(
            if (on) "开启自动旋转" else "关闭自动旋转",
            trail + " -> 读回校验",
            "写完后读回 accelerometer_rotation=" + read(Settings.System.ACCELEROMETER_ROTATION, -1),
            hint()
        )
    } //auto rotate

    override fun lock(degrees: Int): HwOut {
        val idx = when (degrees) {
            0 -> 0
            90 -> 1
            180 -> 2
            270 -> 3
            else -> return Log.fail(
                "锁定屏幕方向",
                "参数校验",
                "degrees=$degrees 不在 0 / 90 / 180 / 270 之中",
                "只接受 0 / 90 / 180 / 270 四个角度"
            )
        }
        val trail = write(Settings.System.ACCELEROMETER_ROTATION, 0)
        write(Settings.System.USER_ROTATION, idx)
        if (settle(Settings.System.USER_ROTATION, idx)) {
            return Log.done("屏幕方向已锁定", "${degrees}°")
        }
        return Log.fail(
            "锁定屏幕方向到 ${degrees}°",
            trail + " -> 读回校验",
            "写完后读回 user_rotation=" + read(Settings.System.USER_ROTATION, -1),
            hint()
        )
    } //lock rotation

    override fun state(): HwOut {
        val auto = read(Settings.System.ACCELEROMETER_ROTATION, 1) == 1
        val deg = when (read(Settings.System.USER_ROTATION, 0)) {
            1 -> 90
            2 -> 180
            3 -> 270
            else -> 0
        }
        return Log.done(
            if (auto) "自动旋转：已开启" else "自动旋转：已关闭（锁定 $deg°）",
            "accelerometer_rotation=" + read(Settings.System.ACCELEROMETER_ROTATION, -1)
        )
    } //read state

    /** Vendor advice for the rollback message. */
    protected open fun hint(): String =
        "多数 ROM 需要「修改系统设置」权限：设置 → 应用 → 本应用 → 修改系统设置；或改用 root / Shizuku"
} //base rotate

/** Facade: pick the vendor implementation for the current ROM. */
object Rotate {
    val impl: RotateImpl by lazy {
        when {
            b.ai.device.sys.hw.Vendor.isMi -> b.ai.device.sys.hw.rotate.mi.MiRotate()
            b.ai.device.sys.hw.Vendor.isOppo -> b.ai.device.sys.hw.rotate.oppo.OppoRotate()
            else -> BaseRotate()
        }
    } //vendor impl

    fun auto(on: Boolean): HwOut = impl.auto(on)

    fun lock(degrees: Int): HwOut = impl.lock(degrees)

    fun state(): HwOut = impl.state()

    val name: String get() = impl.javaClass.simpleName
} //rotate facade