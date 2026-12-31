/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.local

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.dev.ApiProbe
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.agent.dev.copyText
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.model.setup.DialogHead

// One-time warning before the probe spends quota, the panel itself opens only after this
@Composable
internal fun ProbeConfirmDialog(onCancel: () -> Unit, onOk: () -> Unit) {
    BackHandler { onCancel() }
    ScrimCard(onDismiss = onCancel) {
        DialogHead(stringResource(R.string.mp_title), onCancel)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.mp_confirm),
            fontSize = 12.sp,
            color = TextPrimary,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ProbeAction(
                stringResource(R.string.ms_multi_cancel),
                TextPrimary,
                SurfaceMuted,
                Modifier.weight(1f),
                onClick = onCancel,
            )
            ProbeAction(
                stringResource(R.string.ms_multi_ok),
                OnAccent,
                AccentBlue,
                Modifier.weight(1f),
                onClick = onOk,
            )
        }
    }
}

// Second level dialog: pick the rounds, watch each segment, read and copy the report
@Composable
internal fun ProbePanelDialog(
    providerId: String,
    baseUrl: String,
    apiKey: String,
    model: String,
    protocol: String,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var picked by remember {
        mutableStateOf(probeRecommended(Cfg.modelVision, Cfg.modelToolCall, Cfg.modelReasoning))
    }
    var running by remember { mutableStateOf(false) }
    var active by remember { mutableStateOf<ProbeRound?>(null) }
    var generating by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf<Map<ProbeRound, ProbePhase>>(emptyMap()) }
    var report by remember { mutableStateOf("") }

    fun start() {
        if (running) return
        val list = probePicked(picked)
        running = true
        active = null
        generating = false
        finished = emptyMap()
        report = ""
        scope.launch {
            val o =
                withContext(Dispatchers.IO) {
                    ApiProbe.test(
                        providerId,
                        baseUrl,
                        apiKey,
                        model,
                        ProbeRound.VISION in list,
                        protocol = protocol,
                        tool = ProbeRound.TOOL in list,
                        params = ProbeRound.PARAM in list,
                        onRound = { key ->
                            val r = ProbeRound.entries.firstOrNull { it.key == key }
                            scope.launch {
                                active = r
                                generating = false
                            }
                        },
                        onGen = { scope.launch { generating = true } },
                        onRoundDone = { key, res ->
                            val r = ProbeRound.entries.firstOrNull { it.key == key }
                            if (r != null) {
                                scope.launch {
                                    finished =
                                        finished +
                                            (r to if (res.ok) ProbePhase.OK else ProbePhase.FAIL)
                                }
                            }
                        },
                    )
                }
            running = false
            active = null
            generating = false
            report = probeReportText(ctx, o)
        }
    }

    BackHandler { if (!running) onClose() }
    ScrimCard(onDismiss = if (running) null else onClose) {
        DialogHead(stringResource(R.string.mp_title), onClose)
        Spacer(Modifier.height(6.dp))
        Text(stringResource(R.string.mp_pick), fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(6.dp))

        val rec = probeRecommended(Cfg.modelVision, Cfg.modelToolCall, Cfg.modelReasoning)
        ProbeRound.entries.forEach { r ->
            val on = r in probePicked(picked)
            Row(
                Modifier.fillMaxWidth()
                    .tap(enabled = !running) {
                        picked =
                            if (on && r != ProbeRound.TEXT) picked - r
                            else if (on) picked else picked + r
                    }
                    .padding(vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(18.dp)
                        .liquidBg(
                            RoundedCornerShape(5.dp),
                            tint = if (on) AccentBlue else SurfaceMuted,
                            gate = 0.dp,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (on) IcTick(OnAccent, 11.dp)
                }
                Spacer(Modifier.width(9.dp))
                Text(
                    stringResource(r.labelRes),
                    fontSize = 13.sp,
                    color = if (on) TextPrimary else TextSecondary,
                    modifier = Modifier.weight(1f),
                )
                if (r in rec) {
                    Text(
                        stringResource(R.string.mp_rec),
                        fontSize = 9.sp,
                        color = AccentBlue,
                        modifier =
                            Modifier.liquidBg(
                                    RoundedCornerShape(6.dp),
                                    tint = AccentBlueSoft,
                                    gate = 0.dp,
                                )
                                .padding(horizontal = 5.dp, vertical = 2.dp),
                    )
                }
                Spacer(Modifier.width(8.dp))
                val phase =
                    probePhaseDuring(r, active, generating, finished)
                Text(
                    stringResource(phase.res),
                    fontSize = 10.sp,
                    color =
                        when (phase) {
                            ProbePhase.OK -> OkGreen
                            ProbePhase.FAIL -> DangerRed
                            ProbePhase.SEND,
                            ProbePhase.GEN -> AccentBlue
                            else -> TextSecondary
                        },
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Box(
            Modifier.fillMaxWidth()
                .heightIn(max = 220.dp)
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Text(
                report.ifBlank { stringResource(R.string.mp_idle) },
                fontSize = 11.sp,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                lineHeight = 16.sp,
            )
        }

        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                if (report.isBlank()) stringResource(R.string.mp_start)
                else stringResource(R.string.mp_again),
                enabled = !running,
                modifier = Modifier.weight(1f),
            ) { start() }
            ProbeAction(
                stringResource(R.string.mp_copy),
                AccentBlue,
                AccentBlueSoft,
                Modifier.weight(1f),
                enabled = report.isNotBlank(),
            ) {
                if (report.isBlank()) return@ProbeAction
                copyText(ctx, report)
                Toast.makeText(ctx, ctx.getString(R.string.cs_copied), Toast.LENGTH_SHORT).show()
            }
        }
        Spacer(Modifier.height(6.dp))
        Text(
            if (running) stringResource(R.string.tx_2ff33d1a) else "",
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}

@Composable
private fun ProbeAction(
    text: String,
    fg: androidx.compose.ui.graphics.Color,
    bg: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier
            .liquidBg(RoundedCornerShape(12.dp), tint = bg, gate = 0.dp)
            .tap(enabled = enabled) { onClick() }
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text,
            fontSize = 13.sp,
            color = if (enabled) fg else TextSecondary,
            fontWeight = FontWeight.Medium,
        )
    }
}