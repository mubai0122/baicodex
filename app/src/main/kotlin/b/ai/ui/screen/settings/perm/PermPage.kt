/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-08 23:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 说明：全应用唯一的权限清单。引导流程和设置页都渲染这一份，
 * 一条权限一行（独立矢量图标 + 名称 + 状态 + 入口），不再各写一套。
 */

package b.ai.ui.screen.settings.perm

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import b.ai.R
import b.ai.core.perm.Perms
import b.ai.device.sys.alarm.Alarms
import b.ai.ui.widget.IcBattery
import b.ai.ui.widget.IcBell
import b.ai.ui.widget.IcClock
import b.ai.ui.widget.IcFolder
import b.ai.ui.widget.IcMic
import b.ai.ui.widget.IcTap
import b.ai.ui.widget.IcWindow
import kotlinx.coroutines.delay

/**
 * 权限清单：一条一行的统一入口。
 *
 * 每行的勾选状态靠定时轮询刷新——这些开关（无障碍 / 悬浮窗 / 电池白名单 / 所有文件）
 * 都没有可靠的变更回调，用户从系统页返回时只能重读。运行期权限走系统弹窗，
 * 结果回调里也顺手刷新一次，免得等下一轮轮询。
 */
@Composable
fun PermList(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    // 每次轮询 +1：所有行的状态都 remember 在它上面，一次自增刷新整张表
    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            tick++
        }
    }
    // 运行期权限：麦克风 / 通知，走系统弹窗
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { tick++ }

    Column(modifier.fillMaxWidth()) {
        // 无障碍服务：读屏 / 点屏
        PermRow(
            name = stringResource(R.string.pe_a11y_t),
            desc = stringResource(R.string.pe_a11y_d),
            on = remember(tick) { Perms.a11yOn(ctx) },
            icon = { c -> IcTap(c, 17.dp) }
        ) { Perms.openSpecial(ctx, Perms.SP_A11Y) }

        // 悬浮窗：运行状态胶囊浮在其他应用上层
        PermRow(
            name = stringResource(R.string.pe_overlay_t),
            desc = stringResource(R.string.pe_overlay_d),
            on = remember(tick) { Perms.specialOn(ctx, Perms.SP_OVERLAY) },
            icon = { c -> IcWindow(c, 17.dp) }
        ) { Perms.openSpecial(ctx, Perms.SP_OVERLAY) }

        // 电池优化白名单：锁屏后任务不被系统掐掉
        PermRow(
            name = stringResource(R.string.pe_battery_t),
            desc = stringResource(R.string.pe_battery_d),
            on = remember(tick) { Perms.specialOn(ctx, Perms.SP_BATTERY) },
            icon = { c -> IcBattery(c, 17.dp) }
        ) { Perms.openSpecial(ctx, Perms.SP_BATTERY) }

        // Android 11+ 的所有文件访问；更老的系统换成存储读写运行期权限
        if (Build.VERSION.SDK_INT >= 30) {
            PermRow(
                name = stringResource(R.string.pe_files_t),
                desc = stringResource(R.string.pe_files_d),
                on = remember(tick) { Perms.allFiles() },
                icon = { c -> IcFolder(c, 17.dp) }
            ) { Perms.openAllFiles(ctx) }
        } else {
            PermRow(
                name = stringResource(R.string.pe_storage_t),
                desc = stringResource(R.string.pe_storage_d),
                on = remember(tick) { Perms.granted(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE) },
                icon = { c -> IcFolder(c, 17.dp) }
            ) {
                launcher.launch(
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE
                    )
                )
            }
        }

        // 麦克风：语音输入
        PermRow(
            name = stringResource(R.string.pe_mic_t),
            desc = stringResource(R.string.pe_mic_d),
            on = remember(tick) { Perms.granted(ctx, Manifest.permission.RECORD_AUDIO) },
            icon = { c -> IcMic(c, 17.dp) }
        ) { launcher.launch(arrayOf(Manifest.permission.RECORD_AUDIO)) }

        // 通知：Android 13+ 才有这个运行期权限
        if (Build.VERSION.SDK_INT >= 33) {
            PermRow(
                name = stringResource(R.string.pe_notice_t),
                desc = stringResource(R.string.pe_notice_d),
                on = remember(tick) { Perms.granted(ctx, Manifest.permission.POST_NOTIFICATIONS) },
                icon = { c -> IcBell(c, 17.dp) }
            ) { launcher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS)) }
        }

        // 精确闹钟：定时任务按点触发
        PermRow(
            name = stringResource(R.string.pe_alarm_t),
            desc = stringResource(R.string.pe_alarm_d),
            on = remember(tick) { Alarms.canExact(ctx) },
            icon = { c -> IcClock(c, 17.dp) }
        ) { Alarms.openExactAlarmSettings(ctx) }
    }
} //权限清单
