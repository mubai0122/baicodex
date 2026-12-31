/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.local

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.device.shell.local.LinuxMirror
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.PickCard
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
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun MirrorPickerDialog(onDismiss: () -> Unit) {
    val scope = rememberCoroutineScope()
    var manifest by remember { mutableStateOf<LinuxMirror.Manifest?>(null) }
    var probes by remember { mutableStateOf<List<LinuxMirror.Probe>>(emptyList()) }
    var busy by remember { mutableStateOf(true) }
    var round by remember { mutableIntStateOf(0) }
    var picked by remember { mutableStateOf(Cfg.linuxMirrorNode) }

    LaunchedEffect(round) {
        busy = true
        probes = emptyList()
        val acc = java.util.Collections.synchronizedList(ArrayList<LinuxMirror.Probe>())
        val m =
            withContext(Dispatchers.IO) {
                val mf = LinuxMirror.fetchManifest()
                val nodes = mf?.nodes ?: LinuxMirror.FALLBACK_NODES
                val res =
                    LinuxMirror.probeAll(nodes) { p ->
                        acc.add(p)
                        scope.launch(Dispatchers.Main) { probes = acc.toList() }
                    }
                mf to res
            }
        manifest = m.first
        probes = m.second
        busy = false
    }

    val nodes = manifest?.nodes ?: LinuxMirror.FALLBACK_NODES
    val best = LinuxMirror.pick(probes)
    val byId = probes.associateBy { it.node.id }

    HostInOverlay(active = true) {
        // Mirror picker follows the narrow picker shell as well
        PickCard(onDismiss = onDismiss) {
            Text(
                stringResource(R.string.tx_1f8dd094),
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                if (busy) stringResource(R.string.tx_89e93f24, probes.size, nodes.size)
                else stringResource(R.string.tx_89bde44d, LinuxMirror.fastTtfbMs),
                fontSize = 11.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(10.dp))
            Column(
                Modifier.fillMaxWidth()
                    .heightIn(max = 330.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                MirrorRow(
                    title = stringResource(R.string.tx_6d8aba37),
                    subtitle =
                        if (busy) stringResource(R.string.tx_7765b216)
                        else
                            App.self.getString(
                                R.string.mdl_mirror_best,
                                best?.node?.name ?: App.self.getString(R.string.mdl_mirror_none),
                            ),
                    selected = picked.isBlank(),
                    accent = true,
                ) {
                    Cfg.linuxMirrorNode = ""
                    picked = ""
                }
                nodes.forEach { node ->
                    val p = byId[node.id]
                    val speed =
                        when {
                            p == null -> stringResource(R.string.mdl_mirror_wait)
                            !p.ok -> stringResource(R.string.tx_c6d082e2, p.err)
                            else ->
                                "TTFB ${p.ttfbMs}ms · ${p.speedText()}" +
                                    if (p.fast()) stringResource(R.string.tx_b2b2c8e5) else ""
                        }
                    MirrorRow(
                        title = node.name,
                        subtitle = speed,
                        selected = picked == node.id,
                        accent = p?.fast() == true,
                    ) {
                        Cfg.linuxMirrorNode = node.id
                        picked = node.id
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                GhostButton(
                    if (busy) stringResource(R.string.tx_7765b216)
                    else stringResource(R.string.tx_ef121b59),
                ) {
                    if (!busy) round++
                }
                Spacer(Modifier.width(10.dp))
                PrimaryButton(stringResource(R.string.mdl_done)) { onDismiss() }
            }
        }
    }
}

@Composable
internal fun MirrorRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    accent: Boolean,
    onClick: () -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 3.dp)
            .liquidBg(
                RoundedCornerShape(10.dp),
                tint = if (selected) AccentBlue.copy(alpha = 0.16f) else SurfaceMuted,
                gate = 0.dp,
            )
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, fontSize = 12.sp, color = if (selected) AccentBlue else TextPrimary)
            Text(subtitle, fontSize = 10.sp, color = if (accent) OkGreen else TextSecondary)
        }
        if (selected) Text("●", fontSize = 10.sp, color = AccentBlue)
    }
}