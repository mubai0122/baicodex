/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.perm.a11y

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.perm.Perms
import b.ai.device.sys.a11y.AutoA11y
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.ia.hub.*
import b.ai.ui.screen.settings.ia.term.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

object A11ySetup {
    val open = mutableStateOf(false)
}

@Composable
fun A11ySetupDialog(onDone: () -> Unit) {
    val ctx = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var tick by remember { mutableIntStateOf(0) }
    val on = remember(tick) { Perms.a11yOn(ctx) }

    var canAuto by remember { mutableStateOf(false) }
    LaunchedEffect(on) {
        canAuto =
            if (on) false
            else
                withContext(Dispatchers.IO) {
                    b.ai.device.sys.a11y.AutoA11y.quickChannel(ctx) != null
                }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1200)
            tick++
        }
    }
    ScrimCard(onDismiss = onDone) {
        Column(
            Modifier.fillMaxWidth().heightIn(max = 380.dp).verticalScroll(rememberScrollState()),
        ) {
            if (step == 0) {
                Text(
                    stringResource(R.string.tx_bf4a564e),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.tx_cf7ceff5),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(10.dp))
                A11yDemo()
                Spacer(Modifier.height(10.dp))
                if (canAuto && !on) {
                    A11yAutoHint()
                } else {
                    Text(
                        stringResource(R.string.tx_bad2f54e),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    StepLine(1, stringResource(R.string.b4_a11y_step1))
                    StepLine(2, stringResource(R.string.b4_a11y_step2))
                    StepLine(3, stringResource(R.string.b4_a11y_step3))
                    StepLine(4, stringResource(R.string.b4_a11y_grey))
                }
                Spacer(Modifier.height(10.dp))
                Text(
                    if (on) stringResource(R.string.tx_d1849aef)
                    else stringResource(R.string.tx_0fa57e4a),
                    fontSize = 12.sp,
                    color = if (on) OkGreen else TextSecondary,
                )
            } else {
                Text(
                    stringResource(R.string.tx_1ed34876),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    if (on) stringResource(R.string.tx_3a7b8b88)
                    else stringResource(R.string.tx_be58e065),
                    fontSize = 12.sp,
                    color = if (on) OkGreen else DangerRed,
                )
                Spacer(Modifier.height(10.dp))
                if (!on) {
                    StepLine(1, App.self.getString(R.string.b4_a11y_step1))
                    StepLine(2, App.self.getString(R.string.b4_a11y_step2))
                    StepLine(3, App.self.getString(R.string.b4_a11y_step3))
                    StepLine(4, App.self.getString(R.string.b4_a11y_grey))
                    Spacer(Modifier.height(10.dp))
                }
                Text(stringResource(R.string.tx_8b920852), fontSize = 11.sp, color = TextSecondary)
            }
        }
        Spacer(Modifier.height(14.dp))

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (step == 0) {
                GhostButton(stringResource(R.string.tx_87e4d9ef), modifier = Modifier.weight(1f)) {
                    onDone()
                }
                when {
                    on ->
                        PrimaryButton(
                            stringResource(R.string.tx_38ce27d8),
                            enabled = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            step = 1
                        }
                    canAuto ->
                        PrimaryButton(
                            stringResource(R.string.se_348),
                            enabled = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            A11yAuto.open.value = true
                        }
                    else ->
                        PrimaryButton(
                            stringResource(R.string.tx_5e213ddb),
                            enabled = true,
                            modifier = Modifier.weight(1f),
                        ) {
                            Perms.openA11y(ctx)
                        }
                }
            } else {
                if (!on) {
                    GhostButton(
                        stringResource(R.string.tx_5e213ddb),
                        modifier = Modifier.weight(1f),
                    ) {
                        Perms.openA11y(ctx)
                    }
                }
                PrimaryButton(
                    stringResource(R.string.mdl_done),
                    enabled = true,
                    modifier = Modifier.weight(1f),
                ) {
                    onDone()
                }
            }
        }
    }
}
