/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 09:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw.bt

import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothProfile
import android.content.Context
import b.ai.App
import b.ai.core.perm.Perms
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

internal enum class BtProfile(val label: String, val id: Int) {
    A2DP("A2DP 音频", BluetoothProfile.A2DP),
    HEADSET("HFP 通话", BluetoothProfile.HEADSET),
    HID("HID 输入", 4),
}

object BtConnect {

    private fun ensureConnectPerm(): Boolean {
        val c = App.self
        if (Perms.granted(c, "android.permission.BLUETOOTH_CONNECT")) return true
        Priv.exec("pm grant ${c.packageName} android.permission.BLUETOOTH_CONNECT", 15_000L)
        return Perms.granted(c, "android.permission.BLUETOOTH_CONNECT")
    }

    private fun adapter(): BluetoothAdapter? = runCatching {
        (App.self.getSystemService(Context.BLUETOOTH_SERVICE)
                as? android.bluetooth.BluetoothManager)
            ?.adapter
    }
        .getOrNull()

    private fun resolve(target: String): String? {
        val t = target.trim()
        if (t.isEmpty()) return null
        val mac = Regex("""^([0-9A-Fa-f]{2}:){5}[0-9A-Fa-f]{2}$""")
        if (mac.matches(t)) return t.uppercase()
        return BtCache.find(t)?.mac
    }

    fun run(target: String, action: String): HwOut {
        val act = action.trim().lowercase().ifEmpty { "connect" }
        if (act != "pair" && act != "connect") {
            return Log.fail("蓝牙连接", "参数校验", "action=$action 不认识", "可用 pair（只配对）或 connect（配对并连接）")
        }
        val ad =
            adapter()
                ?: return Log.fail("蓝牙连接", "BluetoothManager.adapter", "本机没有蓝牙适配器", "这台设备不支持蓝牙")
        if (!ad.isEnabled) {
            return Log.fail("蓝牙连接", "BluetoothAdapter.isEnabled=false", "蓝牙处于关闭状态", "先调 bt_on 打开蓝牙")
        }
        if (!ensureConnectPerm()) {
            return Log.fail(
                "蓝牙连接",
                "pm grant android.permission.BLUETOOTH_CONNECT",
                "应用没有拿到 BLUETOOTH_CONNECT，且 shell 层授权失败",
                "在系统设置里给 Baicodex 授予「附近的设备」权限，或确认 root / Shizuku 可用",
            )
        }
        val mac =
            resolve(target)
                ?: return Log.fail(
                    "蓝牙连接",
                    "目标解析",
                    "「$target」既不是 MAC 也不在上次扫描结果里",
                    "先 bt_scan 一轮拿到准确的名字或 MAC，再按其中的值连接",
                )
        val dev =
            runCatching { ad.getRemoteDevice(mac) }.getOrNull()
                ?: return Log.fail(
                    "蓝牙连接",
                    "getRemoteDevice($mac)",
                    "系统不接受这个 MAC",
                    "MAC 格式应为 AA:BB:CC:DD:EE:FF",
                )
        val name = runCatching { dev.name }.getOrNull().orEmpty().ifEmpty { mac }
        if (dev.bondState != BluetoothDevice.BOND_BONDED) {
            val bond = bond(dev)
            if (!bond.ok) return bond
        }
        if (act == "pair") return Log.done("已与「$name」配对", mac)
        return connect(ad, dev, name)
    }

    private fun bond(dev: BluetoothDevice): HwOut {
        val started = runCatching { dev.createBond() }.getOrDefault(false)
        if (!started) {
            return Log.fail(
                "蓝牙配对",
                "BluetoothDevice.createBond()",
                "系统拒绝发起配对（返回 false）",
                "该设备可能已被其它主机配对并拒绝新配对；先在系统蓝牙页面查看状态",
            )
        }

        repeat(20) {
            runCatching { Thread.sleep(500L) }
            if (dev.bondState == BluetoothDevice.BOND_BONDED) return HwOut.ok("paired")
        }
        return Log.fail(
            "蓝牙配对",
            "createBond -> bondState 校验",
            "十秒内 bondState 仍是 ${bondStateText(dev.bondState)}",
            "首次配对通常需要对方确认；PIN 码弹窗在本应用里不显示，改用系统蓝牙页面完成首次配对后再 bt_connect",
        )
    }

    private fun bondStateText(s: Int): String =
        when (s) {
            BluetoothDevice.BOND_BONDED -> "已配对"
            BluetoothDevice.BOND_BONDING -> "配对中"
            else -> "未配对"
        }

    private fun connect(ad: BluetoothAdapter, dev: BluetoothDevice, name: String): HwOut {
        val trail = StringBuilder()
        for (p in BtProfile.values()) {
            val latch = CountDownLatch(1)
            var proxy: BluetoothProfile? = null
            val c = App.self
            val listener =
                object : BluetoothProfile.ServiceListener {
                    override fun onServiceConnected(profile: Int, service: BluetoothProfile?) {
                        proxy = service
                        latch.countDown()
                    }

                    override fun onServiceDisconnected(profile: Int) {
                        latch.countDown()
                    }
                }
            runCatching { ad.getProfileProxy(c, listener, p.id) }
            if (!latch.await(3, TimeUnit.SECONDS) || proxy == null) {
                trail.append(if (trail.isEmpty()) "" else " -> ").append(p.label).append(" 拿不到代理")
                continue
            }
            val asked = runCatching {
                proxy!!
                    .javaClass
                    .getMethod("connect", BluetoothDevice::class.java)
                    .invoke(proxy, dev) as? Boolean ?: false
            }
                .getOrElse { e ->
                    trail
                        .append(if (trail.isEmpty()) "" else " -> ")
                        .append(p.label)
                        .append(' ')
                        .append(e.javaClass.simpleName)
                    runCatching { ad.closeProfileProxy(p.id, proxy) }
                    false
                }
            if (asked) {

                repeat(16) {
                    runCatching { Thread.sleep(500L) }
                    val st = runCatching { ad.getProfileConnectionState(p.id) }.getOrDefault(-1)
                    if (st == BluetoothProfile.STATE_CONNECTED) {
                        runCatching { ad.closeProfileProxy(p.id, proxy) }
                        return Log.done("已连接蓝牙「$name」", "${p.label} $dev.address")
                    }
                }
                trail.append(if (trail.isEmpty()) "" else " -> ").append(p.label).append(" 已请求但未连上")
            } else if (!trail.contains(p.label)) {
                trail.append(if (trail.isEmpty()) "" else " -> ").append(p.label).append(" 拒绝请求")
            }
            runCatching { ad.closeProfileProxy(p.id, proxy) }
        }
        return Log.fail(
            "蓝牙连接",
            trail.toString().ifEmpty { "A2DP / HFP / HID 均未提供代理" },
            "没有一个 profile 在超时内进入已连接状态",
            "隐藏的 connect() 需要 BLUETOOTH_PRIVILEGED，普通应用常被拦；改在系统蓝牙页面点一次该设备，配对后的自动连接由系统接管",
        )
    }
}
