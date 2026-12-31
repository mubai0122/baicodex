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

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.perm.Perms
import b.ai.device.sys.a11y.AutoA11y
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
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
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object A11yAuto {
    val open = mutableStateOf(false)
}

@Composable
fun A11yAutoDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current

    var phase by remember { mutableIntStateOf(0) }
    var step by remember { mutableIntStateOf(0) }
    var prog by remember { mutableFloatStateOf(0f) }
    var err by remember { mutableStateOf("") }
    var autoRun by remember { mutableStateOf(true) }
    var ch by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        ch = withContext(Dispatchers.IO) { AutoA11y.channels(ctx).firstOrNull() }
    }
    LaunchedEffect(phase) {
        if (phase != 1) return@LaunchedEffect
        prog = 0.1f
        step = 0
        val ok =
            withContext(Dispatchers.IO) {
                AutoA11y.run(ctx) { s, msg ->
                    when (s) {
                        0 -> {
                            step = 0
                            prog = 0.35f
                        }
                        1 -> {
                            step = 1
                            prog = 0.8f
                        }
                        2 -> {
                            step = 1
                            prog = 1f
                        }
                        else -> err = msg
                    }
                }
            }
        Cfg.autoA11y = autoRun
        phase = if (ok) 2 else 3
    }

    ScrimCard(onDismiss = onClose) {
        when (phase) {
            0 -> {
                Text(
                    stringResource(R.string.se_350),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(
                        R.string.se_351,
                        when (ch) {
                            "shizuku" -> "Shizuku"
                            "root" -> "Root"
                            else -> stringResource(R.string.se_349)
                        },
                    ),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(12.dp))
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).clickable {
                        autoRun = !autoRun
                    },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        Modifier.size(18.dp)
                            .clip(RoundedCornerShape(5.dp))
                            .liquidBg(
                                RoundedCornerShape(5.dp),
                                tint = if (autoRun) AccentBlue else AccentBlueSoft,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (autoRun) {
                            Icon(
                                Icons.Filled.Check,
                                null,
                                tint = OnAccent,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.se_352), fontSize = 12.sp, color = TextPrimary)
                }
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GhostButton(stringResource(R.string.se_142)) { onClose() }
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(stringResource(R.string.se_353), enabled = true) { phase = 1 }
                }
            }
            1 -> {
                Text(
                    stringResource(R.string.se_354),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Spacer(Modifier.height(10.dp))
                LinearProgressIndicator(
                    progress = { prog },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
                    color = AccentBlue,
                    trackColor = AccentBlueSoft,
                )
                Spacer(Modifier.height(10.dp))
                Text(
                    stringResource(if (step == 0) R.string.se_355 else R.string.se_356),
                    fontSize = 12.sp,
                    color = if (step == 0) TextSecondary else OkGreen,
                )
            }
            2 -> {
                Text(
                    stringResource(R.string.se_357),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = OkGreen,
                )
                Spacer(Modifier.height(6.dp))
                Text(stringResource(R.string.se_358), fontSize = 12.sp, color = TextPrimary)
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(if (Cfg.autoA11y) R.string.se_359 else R.string.se_360),
                    fontSize = 11.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    PrimaryButton(stringResource(R.string.se_361), enabled = true) { onClose() }
                }
            }
            else -> {
                Text(
                    stringResource(R.string.se_362),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = DangerRed,
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    err.ifBlank { stringResource(R.string.se_363) },
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(14.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    GhostButton(stringResource(R.string.se_364)) { onClose() }
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(stringResource(R.string.se_365), enabled = true) {
                        Perms.openA11y(ctx)
                        onClose()
                    }
                }
            }
        }
    }
}

@Composable
internal fun A11yAutoHint() {
    Text(
        stringResource(R.string.se_346),
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
    )
    Spacer(Modifier.height(4.dp))
    Text(stringResource(R.string.se_347), fontSize = 12.sp, color = TextSecondary)
}
