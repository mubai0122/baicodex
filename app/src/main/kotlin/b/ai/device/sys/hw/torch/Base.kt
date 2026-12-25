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
    private val cm: CameraManager?
        get() = App.self.getSystemService(Context.CAMERA_SERVICE) as? CameraManager

    fun flashIds(): List<String> {
        val m = cm ?: return emptyList()
        return runCatching {
                m.cameraIdList.filter { id ->
                    runCatching {
                            m.getCameraCharacteristics(id)
                                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
                        }
                        .getOrDefault(false)
                }
            }
            .getOrDefault(emptyList())
    }

    fun set(on: Boolean, strength: Int = -1): HwOut {
        val m = cm ?: return Log.fail("开关手电筒", "CameraManager 不可用", "系统没有相机服务", "设备可能没有相机")
        val ids = flashIds()
        if (ids.isEmpty()) {
            return Log.fail(
                "开关手电筒",
                "cameraId 列表里没有带闪光灯的相机",
                "FLASH_INFO_AVAILABLE 全为 false",
                "这台设备没有可用的闪光灯",
            )
        }
        var last: String? = null
        for (id in ids) {
            val r = runCatching {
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
            "相机被其他应用占用时无法开手电筒，先关掉相机类应用再试",
        )
    }

    fun halLevels(): Int {
        val m = cm ?: return 1
        if (Build.VERSION.SDK_INT < 33) return 1
        return runCatching {
                flashIds().maxOfOrNull { id ->
                    m.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_STRENGTH_MAXIMUM_LEVEL) ?: 1
                } ?: 1
            }
            .getOrDefault(1)
    }

    fun dimSupported(): Boolean = halLevels() > 1 || TorchSysfs.nodes().isNotEmpty()

    fun dimPath(): String =
        when {
            halLevels() > 1 -> "camera HAL（${halLevels()} 档）"
            TorchSysfs.nodes().isNotEmpty() -> "sysfs " + TorchSysfs.nodes().first().name
            else -> "不支持"
        }

    fun setBright(percent: Int): HwOut {
        val p = percent.coerceIn(1, 100)
        val levels = halLevels()
        if (levels > 1) {

            val lv = ((p * levels + 99) / 100).coerceIn(1, levels)
            val r = set(true, lv)
            if (r.ok) return HwOut(true, "${r.text}，亮度 $p%（HAL $lv/$levels 档）")
        }
        val nodes = TorchSysfs.nodes()
        if (nodes.isEmpty()) {
            return Log.fail(
                "调节手电筒亮度",
                "HAL 档位 $levels / sysfs 节点",
                "既没有多档位 HAL，也没有可写的 torch LED 节点",
                "这台设备的闪光灯只有开和关两态，无法调光",
            )
        }

        val opened = set(true)
        if (!opened.ok && TorchSysfs.current() <= 0) {
            return Log.fail(
                "调节手电筒亮度",
                opened.text.lineSequence().firstOrNull().orEmpty(),
                "系统没有接受点亮请求",
                "相机被其他应用占用时无法开手电筒，先关掉相机类应用再试",
            )
        }
        if (!TorchSysfs.setPercent(p)) {
            return Log.fail(
                "调节手电筒亮度",
                "写入 /sys/class/leds/${nodes.first().name}/brightness",
                "写入后读回的值与目标不一致",
                "该 ROM 的 LED 节点可能被 SELinux 只读保护，需要 root",
            )
        }
        val raw = TorchSysfs.current()
        return Log.done("手电筒亮度已设为 $p%", "sysfs ${nodes.first().name} = $raw/${nodes.first().max}")
    }

    fun state(): HwOut {
        val m = cm ?: return Log.fail("读取手电筒状态", "CameraManager 不可用", "系统没有相机服务")
        val ids = flashIds()
        if (ids.isEmpty()) return Log.fail("读取手电筒状态", "没有带闪光灯的相机", null, "这台设备没有可用的闪光灯")
        val on = ids.any { id ->
            runCatching {
                    m.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                        m.getCameraCharacteristics(id).get(CameraCharacteristics.LENS_FACING) !=
                            null &&
                        torchStatus(m, id)
                }
                .getOrDefault(false)
        }
        return Log.done("手电筒当前" + if (on) "已打开" else "已关闭", "camera ${ids.joinToString("/")}")
    }

    private fun torchStatus(m: CameraManager, id: String): Boolean =
        try {

            m.javaClass
                .getMethod("getTorchMode", String::class.java)
                .invoke(m, id)
                ?.toString()
                ?.contains("ON", ignoreCase = true) == true
        } catch (_: Throwable) {
            false
        }

    private fun describe(e: Throwable?): String =
        when (e) {
            is CameraAccessException ->
                when (e.reason) {
                    CameraAccessException.CAMERA_IN_USE -> "CAMERA_IN_USE：相机正被其他应用占用"
                    CameraAccessException.MAX_CAMERAS_IN_USE -> "MAX_CAMERAS_IN_USE：已到相机并发上限"
                    CameraAccessException.CAMERA_DISABLED -> "CAMERA_DISABLED：相机被系统策略禁用"
                    CameraAccessException.CAMERA_DISCONNECTED -> "CAMERA_DISCONNECTED：相机服务断开"
                    else -> "CameraAccessException reason=${e.reason}"
                }
            is IllegalArgumentException -> "cameraId 无效：${e.message}"
            else -> e?.let { it.javaClass.simpleName + ": " + (it.message ?: "") } ?: "原因未知"
        }
}
