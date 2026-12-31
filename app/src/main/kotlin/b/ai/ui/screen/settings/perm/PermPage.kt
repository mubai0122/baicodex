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
import b.ai.ui.widget.base.IcBattery
import b.ai.ui.widget.base.IcBell
import b.ai.ui.widget.base.IcClock
import b.ai.ui.widget.base.IcFolder
import b.ai.ui.widget.base.IcMic
import b.ai.ui.widget.base.IcTap
import b.ai.ui.widget.base.IcWindow
import kotlinx.coroutines.delay

@Composable
fun PermList(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current

    var tick by remember { mutableIntStateOf(0) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1500)
            tick++
        }
    }

    val launcher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) {
            tick++
        }

    Column(modifier.fillMaxWidth()) {
        PermRow(
            name = stringResource(R.string.pe_a11y_t),
            desc = stringResource(R.string.pe_a11y_d),
            on = remember(tick) { Perms.a11yOn(ctx) },
            icon = { c -> IcTap(c, 17.dp) },
        ) {
            Perms.openSpecial(ctx, Perms.SP_A11Y)
        }

        PermRow(
            name = stringResource(R.string.pe_overlay_t),
            desc = stringResource(R.string.pe_overlay_d),
            on = remember(tick) { Perms.specialOn(ctx, Perms.SP_OVERLAY) },
            icon = { c -> IcWindow(c, 17.dp) },
        ) {
            Perms.openSpecial(ctx, Perms.SP_OVERLAY)
        }

        PermRow(
            name = stringResource(R.string.pe_battery_t),
            desc = stringResource(R.string.pe_battery_d),
            on = remember(tick) { Perms.specialOn(ctx, Perms.SP_BATTERY) },
            icon = { c -> IcBattery(c, 17.dp) },
        ) {
            Perms.openSpecial(ctx, Perms.SP_BATTERY)
        }

        if (Build.VERSION.SDK_INT >= 30) {
            PermRow(
                name = stringResource(R.string.pe_files_t),
                desc = stringResource(R.string.pe_files_d),
                on = remember(tick) { Perms.allFiles() },
                icon = { c -> IcFolder(c, 17.dp) },
            ) {
                Perms.openAllFiles(ctx)
            }
        } else {
            PermRow(
                name = stringResource(R.string.pe_storage_t),
                desc = stringResource(R.string.pe_storage_d),
                on =
                    remember(tick) {
                        Perms.granted(ctx, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    },
                icon = { c -> IcFolder(c, 17.dp) },
            ) {
                launcher.launch(
                    arrayOf(
                        Manifest.permission.READ_EXTERNAL_STORAGE,
                        Manifest.permission.WRITE_EXTERNAL_STORAGE,
                    ),
                )
            }
        }

        PermRow(
            name = stringResource(R.string.pe_mic_t),
            desc = stringResource(R.string.pe_mic_d),
            on = remember(tick) { Perms.granted(ctx, Manifest.permission.RECORD_AUDIO) },
            icon = { c -> IcMic(c, 17.dp) },
        ) {
            launcher.launch(arrayOf(Manifest.permission.RECORD_AUDIO))
        }

        if (Build.VERSION.SDK_INT >= 33) {
            PermRow(
                name = stringResource(R.string.pe_notice_t),
                desc = stringResource(R.string.pe_notice_d),
                on = remember(tick) { Perms.granted(ctx, Manifest.permission.POST_NOTIFICATIONS) },
                icon = { c -> IcBell(c, 17.dp) },
            ) {
                launcher.launch(arrayOf(Manifest.permission.POST_NOTIFICATIONS))
            }
        }

        PermRow(
            name = stringResource(R.string.pe_alarm_t),
            desc = stringResource(R.string.pe_alarm_d),
            on = remember(tick) { Alarms.canExact(ctx) },
            icon = { c -> IcClock(c, 17.dp) },
        ) {
            Alarms.openExactAlarmSettings(ctx)
        }
    }
}
