/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 09:30:00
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
import android.bluetooth.le.ScanCallback
import android.bluetooth.le.ScanResult
import android.bluetooth.le.ScanSettings
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import b.ai.App
import b.ai.core.perm.Perms
import b.ai.device.sys.hw.HwOut
import b.ai.device.sys.hw.Log
import b.ai.device.sys.hw.Priv

internal data class BtDev(
    val mac: String,
    val name: String,
    val rssi: Int,
    val ble: Boolean,
    val bonded: Boolean,
)

internal object BtCache {
    @Volatile private var last: List<BtDev> = emptyList()

    fun save(list: List<BtDev>) {
        last = list
    }

    fun load(): List<BtDev> = last

    fun find(key: String): BtDev? {
        val k = key.trim()
        if (k.isEmpty()) return null
        val list = last
        return list.firstOrNull { it.mac.equals(k, ignoreCase = true) }
            ?: list.firstOrNull { it.name == k }
            ?: list.firstOrNull { it.name.isNotEmpty() && it.name.startsWith(k, ignoreCase = true) }
    }
}

internal fun btScanWindow(seconds: Int): Int = seconds.coerceIn(3, 20)

object BtScan {

    private fun ensureScanPerm(): Boolean {
        val c = App.self
        if (Perms.granted(c, "android.permission.BLUETOOTH_SCAN")) return true

        Priv.exec("pm grant ${c.packageName} android.permission.BLUETOOTH_SCAN", 15_000L)
        if (Perms.granted(c, "android.permission.BLUETOOTH_SCAN")) return true
        Priv.exec("pm grant ${c.packageName} android.permission.BLUETOOTH_CONNECT", 15_000L)
        return Perms.granted(c, "android.permission.BLUETOOTH_SCAN")
    }

    private fun adapter(): BluetoothAdapter? = runCatching {
        (App.self.getSystemService(Context.BLUETOOTH_SERVICE)
                as? android.bluetooth.BluetoothManager)
            ?.adapter
    }
        .getOrNull()

    fun scan(seconds: Int = 8): HwOut {
        val secs = btScanWindow(seconds)
        val ad =
            adapter()
                ?: return Log.fail("扫描蓝牙", "BluetoothManager.adapter", "本机没有蓝牙适配器", "这台设备不支持蓝牙")
        if (!ad.isEnabled) {
            return Log.fail(
                "扫描蓝牙",
                "BluetoothAdapter.isEnabled=false",
                "蓝牙处于关闭状态",
                "先调 bt_on 打开蓝牙再扫描",
            )
        }
        if (!ensureScanPerm()) {
            return Log.fail(
                "扫描蓝牙",
                "pm grant android.permission.BLUETOOTH_SCAN",
                "应用没有拿到 BLUETOOTH_SCAN，且 shell 层授权失败",
                "在系统设置里给 Baicodex 授予「附近的设备」权限，或确认 root / Shizuku 可用",
            )
        }
        val found = LinkedHashMap<String, BtDev>()
        fun put(dev: BtDev) {
            val old = found[dev.mac]
            if (old == null || dev.rssi > old.rssi) found[dev.mac] = dev
        }
        val c = App.self

        val rx =
            object : BroadcastReceiver() {
                override fun onReceive(ctx: Context?, intent: Intent?) {
                    val d =
                        intent?.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE)
                            ?: return
                    val rssi =
                        intent.getShortExtra(BluetoothDevice.EXTRA_RSSI, Short.MIN_VALUE).toInt()
                    runCatching {
                        put(
                            BtDev(
                                d.address,
                                d.name.orEmpty(),
                                rssi,
                                ble = false,
                                bonded = d.bondState == BluetoothDevice.BOND_BONDED,
                            ),
                        )
                    }
                }
            }
        val bleCb =
            object : ScanCallback() {
                override fun onScanResult(callbackType: Int, result: ScanResult) {
                    val d = result.device
                    val nm =
                        runCatching { d.name }.getOrNull()
                            ?: runCatching { result.scanRecord?.deviceName }.getOrNull().orEmpty()
                    put(
                        BtDev(
                            d.address,
                            nm,
                            result.rssi,
                            ble = true,
                            bonded = d.bondState == BluetoothDevice.BOND_BONDED,
                        ),
                    )
                }
            }
        var registered = false
        var bleStarted = false
        try {

            val filter = IntentFilter(BluetoothDevice.ACTION_FOUND)
            if (Build.VERSION.SDK_INT >= 33)
                c.registerReceiver(rx, filter, Context.RECEIVER_NOT_EXPORTED)
            else c.registerReceiver(rx, filter)
            registered = true
            runCatching { ad.startDiscovery() }
            val scanner = runCatching { ad.bluetoothLeScanner }.getOrNull()
            if (scanner != null) {
                val st =
                    ScanSettings.Builder().setScanMode(ScanSettings.SCAN_MODE_LOW_LATENCY).build()
                runCatching { scanner.startScan(null, st, bleCb) }
                bleStarted = true
            }
            runCatching { Thread.sleep(secs * 1000L) }
        } finally {
            runCatching { ad.cancelDiscovery() }
            if (bleStarted) runCatching { ad.bluetoothLeScanner?.stopScan(bleCb) }
            if (registered) runCatching { c.unregisterReceiver(rx) }
        }

        runCatching {
            ad.bondedDevices?.forEach { d ->
                put(BtDev(d.address, d.name.orEmpty(), -127, ble = false, bonded = true))
            }
        }
        val list = found.values.sortedByDescending { it.rssi }
        BtCache.save(list)
        if (list.isEmpty()) {
            return Log.fail(
                "扫描蓝牙",
                "startDiscovery + BluetoothLeScanner.startScan",
                "在 $secs 秒窗口内没有发现任何设备",
                "确认附近设备处于可发现状态；部分 ROM 关闭「蓝牙扫描」后台限制后才能收到结果",
            )
        }
        val sb = StringBuilder("发现 ${list.size} 个蓝牙设备（按信号强弱）：")
        list.take(20).forEachIndexed { i, d ->
            sb.append('\n').append(i + 1).append(". ").append(d.name.ifEmpty { "(未命名)" })
            sb.append("  ").append(d.mac)
            if (d.rssi > -127) sb.append("  ").append(d.rssi).append("dBm")
            sb.append("  ").append(if (d.ble) "BLE" else "经典")
            if (d.bonded) sb.append("  已配对")
        }
        if (list.size > 20) sb.append("\n…其余 ${list.size - 20} 个未列出")
        return HwOut(true, sb.toString())
    }
}
