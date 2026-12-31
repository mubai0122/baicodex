/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.kit.sheet

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.device.fs.Workspace
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton

object WsPurge {
    var open by mutableStateOf(false)

    var ver by mutableStateOf(0)
}

@Composable
fun WsPurgeDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()

    var stage by remember { mutableStateOf("confirm") }
    var batch by remember { mutableStateOf<List<Workspace.WsInfo>>(emptyList()) }
    var total by remember { mutableStateOf(0) }
    var bytes by remember { mutableStateOf(0L) }
    var step by remember { mutableStateOf("") }
    var doneCount by remember { mutableStateOf(0) }
    var freed by remember { mutableStateOf(0L) }
    var bad by remember { mutableStateOf(0) }

    LaunchedEffect(Unit) {
        val r =
            withContext(Dispatchers.IO) {
                runCatching { Workspace.listAll(true) }
                    .getOrDefault(emptyList())
                    .filter { it.unbound && !it.current && it.exists && !it.isDefault }
            }
        batch = r
        total = r.size
        bytes = r.sumOf { it.bytes }
    }

    ScrimCard(onDismiss = if (stage == "running") null else onClose) {
        Text(
            stringResource(R.string.wsq_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        when (stage) {
            "running" -> {
                Text(stringResource(R.string.wsq_running), fontSize = 13.sp, color = AccentBlue)
                if (step.isNotBlank()) {
                    Spacer(Modifier.height(4.dp))
                    Text(step, fontSize = 10.sp, color = TextSecondary)
                }
            }
            "done" -> {
                Text(
                    stringResource(R.string.wsq_done, doneCount, Workspace.human(freed)),
                    fontSize = 13.sp,
                    color = TextPrimary,
                )
                if (bad > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.wsq_fail, bad),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
            }
            else -> {
                Text(
                    stringResource(R.string.wsq_d, total, Workspace.human(bytes)),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )

                batch.take(6).forEach { w ->
                    Spacer(Modifier.height(5.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            w.name,
                            fontSize = 11.sp,
                            color = TextPrimary,
                            maxLines = 1,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(Workspace.human(w.bytes), fontSize = 10.sp, color = TextSecondary)
                    }
                }
                if (batch.size > 6) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        stringResource(R.string.wsq_more, batch.size - 6),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    stringResource(R.string.wsq_note),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            when (stage) {
                "running" ->
                    Text(
                        stringResource(R.string.wsq_cancel),
                        fontSize = 12.sp,
                        color = TextSecondary,
                        modifier =
                            Modifier.liquidBg(
                                    androidx.compose.foundation.shape.RoundedCornerShape(8.dp),
                                    tint = SurfaceMuted,
                                )
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                    )
                "done" -> PrimaryButton(stringResource(R.string.wsq_ok)) { onClose() }
                else -> {
                    GhostButton(stringResource(R.string.wsq_cancel)) { onClose() }
                    Spacer(Modifier.width(10.dp))
                    PrimaryButton(stringResource(R.string.wsq_go), enabled = total > 0) {
                        stage = "running"
                        step = ""
                        scope.launch {
                            val r =
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                        Workspace.purgeUnused(ctx) { i, n, name ->
                                            scope.launch {
                                                step = ctx.getString(R.string.wsq_step, i, n, name)
                                            }
                                        }
                                    }
                                        .getOrElse { Triple(0, 0L, 0) }
                                }
                            doneCount = r.first
                            freed = r.second
                            bad = r.third
                            stage = "done"
                            WsPurge.ver++
                        }
                    }
                }
            }
        }
        if (stage != "done") {
            Spacer(Modifier.height(8.dp))
            Column(Modifier.fillMaxWidth().padding(top = 0.dp)) {
                Text(
                    stringResource(R.string.wsq_keep),
                    fontSize = 9.sp,
                    color = TextSecondary,
                )
            }
        }
    }
}
