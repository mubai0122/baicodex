/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 04:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.torch

import b.ai.device.sys.hw.Priv
import b.ai.device.sys.hw.Vendor

internal class TorchNode(val name: String, val max: Int)

internal object TorchSysfs {

    private fun preferred(): List<String> =
        when {
            Vendor.isMi -> listOf("torch-light", "led:torch", "flashlight", "torch")
            Vendor.isOppo -> listOf("led:torch", "torch-light", "flashlight", "torch")
            Vendor.isVivo -> listOf("led:torch", "torch-light", "torch")
            Vendor.isHuawei || Vendor.isHonor -> listOf("torch", "led:torch", "flashlight")
            Vendor.isSamsung -> listOf("led:torch", "flashlight", "torch")
            else -> listOf("led:torch", "torch-light", "flashlight", "torch")
        }

    private fun names(): List<String> {
        val r = Priv.exec("ls /sys/class/leds 2>/dev/null", 15_000L)
        if (!r.ok) return emptyList()
        return r.res.out.split(Regex("\\s+")).map { it.trim() }.filter { it.isNotEmpty() }
    }

    private fun maxOf(name: String): Int {
        val r = Priv.exec("cat /sys/class/leds/$name/max_brightness 2>/dev/null", 15_000L)
        if (!r.ok) return 0
        return r.res.out.trim().toIntOrNull() ?: 0
    }

    fun nodes(): List<TorchNode> {
        val all = names()
        if (all.isEmpty()) return emptyList()
        val out = ArrayList<TorchNode>()
        for (prefix in preferred()) {
            for (n in all) {
                if (n.startsWith(prefix) && out.none { it.name == n }) {
                    val m = maxOf(n)
                    if (m > 0) out.add(TorchNode(n, m))
                }
            }
            if (out.isNotEmpty()) break
        }
        return out
    }

    private fun write(name: String, value: Int): Boolean {
        val r = Priv.exec("echo $value > /sys/class/leds/$name/brightness", 15_000L)
        if (!r.ok) return false
        val back = Priv.exec("cat /sys/class/leds/$name/brightness 2>/dev/null", 15_000L)
        val got = back.res.out.trim().toIntOrNull() ?: return false
        return kotlin.math.abs(got - value) <= 1
    }

    fun current(): Int {
        val n = nodes().firstOrNull() ?: return -1
        val r = Priv.exec("cat /sys/class/leds/${n.name}/brightness 2>/dev/null", 15_000L)
        return r.res.out.trim().toIntOrNull() ?: -1
    }

    fun setPercent(percent: Int): Boolean {
        val n = nodes().firstOrNull() ?: return false
        val p = percent.coerceIn(0, 100)
        val v = if (p == 0) 0 else (n.max * p / 100).coerceAtLeast(1)
        return write(n.name, v)
    }

    fun maxPercent(): Int = if (nodes().isEmpty()) 0 else 100
}
