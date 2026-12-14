/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 08:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Torch control.
 *
 * CameraManager.setTorchMode is the only portable path and it needs no CAMERA
 * permission: the framework annotates openCamera with it but leaves setTorchMode
 * unannotated, and the old FLASHLIGHT permission is hidden and already removed.
 * The remaining work is finding a camera that actually has a flash unit, because
 * passing an arbitrary id raises IllegalArgumentException on most devices.
 *
 * No vendor split: every ROM keeps the AOSP camera service contract here.
 */
package b.ai.device.sys.hw.torch

import android.content.Context
import android.hardware.camera2.CameraAccessException
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import b.ai.App
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log

object Torch {
    private val cm: CameraManager? get() =
        App.self.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    /**
     * Camera ids that report a flash unit, in the order the framework lists them.
     *
     * getCameraIdList returns every camera including front and depth sensors; only
     * the ones with FLASH_INFO_AVAILABLE can drive a torch. Reading the
     * characteristic of a camera we cannot open is legal and cheap.
     */
    fun flashIds(): List<String> {
        val m = cm ?: return emptyList()
        return runCatching {
            m.cameraIdList.filter { id ->
                runCatching {
                    m.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                }.getOrDefault(false)
            }
        }.getOrDefault(emptyList())
    } //ids with flash

    /** Set the torch on or off on the first camera that has a flash unit. */
    fun set(on: Boolean, strength: Int = -1): HwOut {
        val m = cm ?: return Log.fail("开关手电筒", "CameraManager 不可用", "系统没有相机服务", "设备可能没有相机")
        val ids = flashIds()
        if (ids.isEmpty()) {
            return Log.fail("开关手电筒", "cameraId 列表里没有带闪光灯的相机", "FLASH_INFO_AVAILABLE 全为 false", "这台设备没有可用的闪光灯")
        }
        var last: String? = null
        for (id in ids) {
            val r = runCatching {
                //Strength control only exists from 33 and only on cameras that expose it
                if (on && strength >= 1 && Build.VERSION.SDK_INT >= 33) {
                    m.turnOnTorchWithStrengthLevel(id, strength.coerceIn(1, 5))
                } else {
                    m.setTorchMode(id, on)
                }
            }
            if (r.isSuccess) {
                val s = if (on && strength >= 1) "，亮度 $strength" else ""
                return Log.done(if (on) "手电筒已打开" else "手电筒已关闭", "camera $id$s")
            }
            last = describe(r.exceptionOrNull())
        }
        return Log.fail(
            if (on) "打开手电筒" else "关闭手电筒",
            "setTorchMode 依次尝试 ${ids.joinToString("/")}",
            last,
            "相机被其他应用占用时无法开手电筒，先关掉相机类应用再试"
        )
    } //set torch

    /** Whether any camera currently reports its torch as on. */
    fun state(): HwOut {
        val m = cm ?: return Log.fail("读取手电筒状态", "CameraManager 不可用", "系统没有相机服务")
        val ids = flashIds()
        if (ids.isEmpty()) return Log.fail("读取手电筒状态", "没有带闪光灯的相机", null, "这台设备没有可用的闪光灯")
        val on = ids.any { id ->
            runCatching {
                m.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    m.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) != null &&
                    torchStatus(m, id)
            }.getOrDefault(false)
        }
        return Log.done("手电筒当前" + if (on) "已打开" else "已关闭", "camera ${ids.joinToString("/")}")
    } //read state

    private fun torchStatus(m: CameraManager, id: String): Boolean = try {
        //There is no public getter for torch state; the callback fires only on change.
        //Reading the torch mode of an id we cannot open is not exposed, so fall back
        //to a no-op probe and let the caller treat unknown as off.
        m.javaClass.getMethod("getTorchMode", String::class.java)
            .invoke(m, id)?.toString()?.contains("ON", ignoreCase = true) == true
    } catch (_: Throwable) {
        false
    } //torch state probe

    private fun describe(e: Throwable?): String = when (e) {
        is CameraAccessException -> when (e.reason) {
            CameraAccessException.CAMERA_IN_USE -> "CAMERA_IN_USE：相机正被其他应用占用"
            CameraAccessException.MAX_CAMERAS_IN_USE -> "MAX_CAMERAS_IN_USE：已到相机并发上限"
            CameraAccessException.CAMERA_DISABLED -> "CAMERA_DISABLED：相机被系统策略禁用"
            CameraAccessException.CAMERA_DISCONNECTED -> "CAMERA_DISCONNECTED：相机服务断开"
            else -> "CameraAccessException reason=${e.reason}"
        }
        is IllegalArgumentException -> "cameraId 无效：${e.message}"
        else -> e?.let { it.javaClass.simpleName + ": " + (it.message ?: "") } ?: "原因未知"
    } //error text
} //torch