/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 09:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.hw

import b.ai.device.sys.hw.calendar.Event
import org.json.JSONObject

object Hw {

    val HIGH: Set<String> = setOf("data_on", "spot_on", "air_on", "wifi_connect", "bt_connect")

    val actions: List<String> =
        listOf(
            "torch_on",
            "torch_off",
            "torch_state",
            "torch_bright",
            "torch_dim",
            "wifi_on",
            "wifi_off",
            "wifi_state",
            "wifi_scan",
            "wifi_connect",
            "data_on",
            "data_off",
            "data_state",
            "loc_on",
            "loc_off",
            "loc_state",
            "bt_on",
            "bt_off",
            "bt_state",
            "bt_scan",
            "bt_connect",
            "air_on",
            "air_off",
            "air_state",
            "spot_on",
            "spot_off",
            "spot_state",
            "nfc_state",
            "nfc_open",
            "rotate_auto",
            "rotate_lock",
            "rotate_state",
            "bright",
            "bright_auto",
            "bright_state",
            "volume",
            "volume_state",
            "ringer",
            "alarm",
            "timer",
            "clock_open",
            "calendar",
            "calendar_open",
        )

    fun label(action: String): String =
        when (action) {
            "torch_on" -> "开手电筒"
            "torch_off" -> "关手电筒"
            "torch_state" -> "查手电筒"
            "torch_bright" -> "调手电亮度"
            "torch_dim" -> "查手电调光"
            "wifi_on" -> "开 WiFi"
            "wifi_off" -> "关 WiFi"
            "wifi_state" -> "查 WiFi"
            "wifi_scan" -> "扫 WiFi"
            "wifi_connect" -> "连 WiFi"
            "data_on" -> "开移动数据"
            "data_off" -> "关移动数据"
            "data_state" -> "查移动数据"
            "loc_on" -> "开定位"
            "loc_off" -> "关定位"
            "loc_state" -> "查定位"
            "bt_on" -> "开蓝牙"
            "bt_off" -> "关蓝牙"
            "bt_state" -> "查蓝牙"
            "bt_scan" -> "扫蓝牙"
            "bt_connect" -> "连蓝牙"
            "air_on" -> "开飞行模式"
            "air_off" -> "关飞行模式"
            "air_state" -> "查飞行模式"
            "spot_on" -> "开热点"
            "spot_off" -> "关热点"
            "spot_state" -> "查热点"
            "nfc_state" -> "查 NFC"
            "nfc_open" -> "打开 NFC 设置"
            "rotate_auto" -> "自动旋转"
            "rotate_lock" -> "锁定方向"
            "rotate_state" -> "查方向"
            "bright" -> "调亮度"
            "bright_auto" -> "自动亮度"
            "bright_state" -> "查亮度"
            "volume" -> "调音量"
            "volume_state" -> "查音量"
            "ringer" -> "铃声模式"
            "alarm" -> "设闹钟"
            "timer" -> "设倒计时"
            "clock_open" -> "打开时钟"
            "calendar" -> "设日程"
            "calendar_open" -> "打开日历"
            else -> action
        }

    fun highRisk(action: String): Boolean = action in HIGH

    fun appLevel(action: String): Boolean =
        when (action.trim().lowercase()) {
            "torch_on",
            "torch_off",
            "torch_state",
            "torch_dim",
            "wifi_scan",
            "bt_scan",
            "volume",
            "volume_state",
            "ringer",
            "alarm",
            "timer",
            "clock_open",
            "calendar",
            "calendar_open",
            "nfc_state",
            "nfc_open" -> true
            else -> false
        }

    fun run(action: String, a: JSONObject): HwOut =
        when (action.trim().lowercase()) {
            "torch_on" -> torch(a, true)
            "torch_off" -> torch(a, false)
            "torch_state" -> torchValue()
            "torch_bright" -> torchBright(a)
            "torch_dim" -> torchDim()
            "wifi_on" -> wifi.shimOn()
            "wifi_off" -> wifi.shimOff()
            "wifi_state" -> wifi.shimState()
            "wifi_scan" -> b.ai.device.sys.hw.wifi.WifiScan.scan(a.optInt("limit", 12))
            "wifi_connect" ->
                b.ai.device.sys.hw.wifi.WifiConnect.join(
                    a.optString("ssid", ""),
                    a.optString("password", ""),
                    a.optString("security", ""),
                )
            "data_on" -> dataValue(true)
            "data_off" -> dataValue(false)
            "data_state" -> dataValue(null)
            "loc_on" -> locBox.on()
            "loc_off" -> locBox.off()
            "loc_state" -> locBox.state()
            "bt_on" -> btBox.on()
            "bt_off" -> btBox.off()
            "bt_state" -> btBox.state()
            "bt_scan" -> b.ai.device.sys.hw.bt.BtScan.scan(a.optInt("seconds", 8))

            "bt_connect" ->
                b.ai.device.sys.hw.bt.BtConnect.run(
                    a.optString("target", ""),
                    a.optString("mode", "connect"),
                )
            "air_on" -> airBox.on()
            "air_off" -> airBox.off()
            "air_state" -> airBox.state()
            "spot_on" -> spotBox.on(a.optString("ssid", ""), a.optString("password", ""))
            "spot_off" -> spotBox.off()
            "spot_state" -> spotBox.state()
            "nfc_state" -> nfcBox.state()
            "nfc_open" -> nfcBox.open()
            "rotate_auto" -> rotate.auto(rotOn(a))
            "rotate_lock" -> rotate.lock(a.optInt("degrees", -1))
            "rotate_state" -> rotate.state()
            "bright" -> bright.set(a.optInt("percent", -1))
            "bright_auto" -> bright.auto(brightOn(a))
            "bright_state" -> bright.state()
            "volume" -> volume.set(a.optString("stream", "music"), a.optInt("percent", -1))
            "volume_state" -> volume.state()
            "ringer" -> volume.ringer(a.optString("mode", ""))
            "alarm" -> alarm(a)
            "timer" -> timer(a)
            "clock_open" -> alarmOpen()
            "calendar" -> calendar(a)
            "calendar_open" -> calendarOpen(a)
            else ->
                Log.fail(
                    "执行硬件操作",
                    "action 分发",
                    "action=$action 不在支持清单里",
                    "可用动作：" + actions.joinToString(" / "),
                )
        }

    private fun torch(a: JSONObject, on: Boolean): HwOut {
        val strength = a.optInt("strength", -1)
        if (strength != -1 && strength !in 1..5) {
            return Log.fail("开关手电筒", "参数校验", "strength=$strength 越界", "亮度档取 1..5，不填则用系统默认")
        }
        return if (on) torchBox.set(true, strength) else torchBox.set(false)
    }

    private fun torchValue(): HwOut = torchBox.state()

    private fun torchBright(a: JSONObject): HwOut {
        val p = a.optInt("percent", -1)
        if (p !in 0..100) {
            return Log.fail("调节手电筒亮度", "参数校验", "percent=$p 越界", "percent 取 0..100，0 表示关闭")
        }
        if (p == 0) return torchBox.set(false)
        return torchBox.setBright(p)
    }

    private fun torchDim(): HwOut {
        val path = torchBox.dimPath()
        return if (torchBox.dimSupported()) {
            Log.done("手电筒支持调光", "$path，当前 ${torchBox.halLevels()} 档 HAL")
        } else {
            Log.done("手电筒不支持调光", "camera HAL 只有 1 档，且没有可写的 torch LED 节点")
        }
    }

    private fun dataValue(enable: Boolean?): HwOut =
        when (enable) {
            null -> dataBox.state()
            true -> dataBox.set(true)
            false -> dataBox.set(false)
        }

    private fun rotOn(a: JSONObject): Boolean =
        if (a.has("enable")) a.optBoolean("enable") else true

    private fun brightOn(a: JSONObject): Boolean =
        if (a.has("enable")) a.optBoolean("enable") else true

    private fun alarm(a: JSONObject): HwOut {
        val hour = a.optInt("hour", -1)
        val minute = a.optInt("minute", -1)
        val days = ArrayList<Int>()
        val arr = a.optJSONArray("days")
        if (arr != null) for (i in 0 until arr.length()) days.add(arr.optInt(i))
        val label = a.optString("label", "")
        val skip = a.optBoolean("skip_ui", true)
        return alarmBox.setAlarm(hour, minute, label, days, skip)
    }

    private fun timer(a: JSONObject): HwOut {
        val seconds = a.optInt("seconds", -1)
        return alarmBox.setTimer(seconds, a.optString("label", ""), a.optBoolean("skip_ui", true))
    }

    private fun alarmOpen(): HwOut = alarmBox.open()

    private fun calendar(a: JSONObject): HwOut {
        val title = a.optString("title", "").trim()
        val begin = a.optLong("begin", -1L)
        if (begin <= 0L) {
            return Log.fail("写入日程", "参数校验", "缺少 begin（开始时间的毫秒时间戳）", "begin 用 epoch 毫秒，可先让用户说清是哪天几点")
        }
        var end = a.optLong("end", -1L)
        if (end <= 0L) {
            val mins = a.optInt("minutes", -1)
            if (mins <= 0) {
                return Log.fail(
                    "写入日程",
                    "参数校验",
                    "既没有 end 也没有 minutes（时长）",
                    "给 end 毫秒时间戳，或给 minutes 表示持续多少分钟",
                )
            }
            end = begin + mins * 60_000L
        }
        val allDay = a.optBoolean("all_day", false)

        val b = if (allDay) midnight(begin) else begin
        val e = if (allDay) b + 86_400_000L else end
        val timezone =
            a.optString("timezone", "").trim().ifEmpty { java.util.TimeZone.getDefault().id }
        return calBox.insert(
            Event(
                title = title,
                description = a.optString("description", ""),
                location = a.optString("location", ""),
                begin = b,
                end = e,
                allDay = allDay,
                rrule = a.optString("rrule", ""),
                remindMinutes = a.optInt("remind_minutes", -1),
                timezone = timezone,
            ),
        )
    }

    private fun midnight(ms: Long): Long =
        java.util.Calendar.getInstance()
            .apply {
                timeInMillis = ms
                set(java.util.Calendar.HOUR_OF_DAY, 0)
                set(java.util.Calendar.MINUTE, 0)
                set(java.util.Calendar.SECOND, 0)
                set(java.util.Calendar.MILLISECOND, 0)
            }
            .timeInMillis

    private fun calendarOpen(a: JSONObject): HwOut = calBox.open(a.optString("day", ""))

    private val torchBox
        get() = b.ai.device.sys.hw.torch.Torch

    private val dataBox
        get() = b.ai.device.sys.hw.data.Data

    private val locBox
        get() = b.ai.device.sys.hw.loc.Loc

    private val btBox
        get() = b.ai.device.sys.hw.bt.Bt

    private val airBox
        get() = b.ai.device.sys.hw.air.Air

    private val spotBox
        get() = b.ai.device.sys.hw.spot.Spot

    private val nfcBox
        get() = b.ai.device.sys.hw.nfc.Nfc

    private val wifi
        get() = WifiShortcut

    private val rotate
        get() = b.ai.device.sys.hw.rotate.Rotate

    private val bright
        get() = b.ai.device.sys.hw.bright.Bright

    private val volume
        get() = b.ai.device.sys.hw.volume.Volume

    private val alarmBox
        get() = b.ai.device.sys.hw.alarm.ClockAlarm

    private val calBox
        get() = b.ai.device.sys.hw.calendar.SysCalendar

    private object WifiShortcut {
        fun shimOn(): HwOut = b.ai.device.sys.hw.wifi.Wifi.on()

        fun shimOff(): HwOut = b.ai.device.sys.hw.wifi.Wifi.off()

        fun shimState(): HwOut = b.ai.device.sys.hw.wifi.Wifi.state()
    }
}
