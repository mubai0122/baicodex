/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.card.prov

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
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.import.ShareImport
import b.ai.device.fs.Workspace
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.core.se.*
import b.ai.ui.screen.settings.core.ui.*
import b.ai.ui.screen.settings.kit.*
import b.ai.ui.screen.settings.kit.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.shareImportEntry(onOpen: () -> Unit) {
    item {
        Spacer(Modifier.height(10.dp))
        SeCard {
            Row(
                Modifier.fillMaxWidth().tap { onOpen() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.Share, null, tint = AccentBlue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        App.self.getString(R.string.mdl_sh_import),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                    )
                    Text(
                        App.self.getString(R.string.mdl_sh_import_sub),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                }
                Text("›", fontSize = 18.sp, color = TextSecondary)
            }
        }
    }
}

@Composable
fun ShareImportDialog(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var raw by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    var pickMode by remember { mutableStateOf(false) }
    var suffixTip by remember { mutableStateOf(false) }
    var entries by remember { mutableStateOf<List<ShareImport.Entry>?>(null) }
    var picked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var errors by remember { mutableStateOf<List<String>>(emptyList()) }
    LaunchedEffect(suffixTip) {
        if (suffixTip) {
            delay(2000)
            suffixTip = false
        }
    }

    fun applyWrite(list: List<ShareImport.Entry>, only: Set<String>?) {
        val targets = ShareImport.pick(list, only)
        busy = true
        result = ""
        scope.launch {
            val r =
                withContext(Dispatchers.IO) {
                    ShareImport.write(
                        targets,
                        Workspace.path(),
                        onStep = { s -> scope.launch { step = s } },
                    )
                }
            busy = false
            step = ""
            if (r.err != null) {
                ok = false
                result = App.self.getString(R.string.mdl_sh_fail) + r.err
            } else {
                ok = true
                entries = null
                picked = emptySet()
                result =
                    App.self.getString(
                        R.string.mdl_sh_count,
                        r.sessions,
                        r.msgs,
                        r.thinks,
                        r.images,
                    )
                Agent.refreshSessions()
            }
        }
    }

    fun startScan() {
        val links = ShareImport.splitLinks(raw)
        if (links.isEmpty()) {
            result = App.self.getString(R.string.mdl_sh_need_url)
            return
        }
        busy = true
        result = ""
        errors = emptyList()
        scope.launch {
            val (list, errs) =
                withContext(Dispatchers.IO) {
                    ShareImport.scan(links, onStep = { s -> scope.launch { step = s } })
                }
            busy = false
            step = ""
            errors = errs
            if (list.isEmpty()) {
                entries = null
                result =
                    if (errs.isEmpty()) App.self.getString(R.string.mdl_sh_scan_empty)
                    else errs.first()
                return@launch
            }
            if (pickMode) {
                entries = list
                picked = list.map { it.link }.toSet()
            } else {
                applyWrite(list, null)
            }
        }
    }

    ScrimCard(onDismiss = { if (!busy) onClose() }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Share, null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    App.self.getString(R.string.mdl_sh_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f),
                )
                Box(
                    Modifier.size(26.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap {
                        if (!busy) onClose()
                    },
                    contentAlignment = Alignment.Center,
                ) {
                    IcClose(TextSecondary, side = 11.dp)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                App.self.getString(R.string.mdl_sh_hint),
                fontSize = 11.sp,
                color = TextSecondary,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(6.dp))
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    App.self.getString(R.string.mdl_ds_mode),
                    fontSize = 12.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.width(8.dp))
                PolicyChip(
                    App.self.getString(R.string.mdl_ds_mode_all),
                    pickMode.not(),
                    Modifier.weight(1f),
                ) {
                    if (!busy) {
                        pickMode = false
                        entries = null
                    }
                }
                Spacer(Modifier.width(6.dp))
                PolicyChip(
                    App.self.getString(R.string.mdl_ds_mode_pick),
                    pickMode,
                    Modifier.weight(1f),
                ) {
                    if (!busy) pickMode = true
                }
            }
            Spacer(Modifier.height(6.dp))
            Field(
                label = "",
                value = raw,
                onValueChange = { raw = it },
                placeholder = App.self.getString(R.string.mdl_sh_url_ph),
                singleLine = false,
                minLines = 3,
            )
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                App.self.getString(R.string.mdl_ds_csuffix),
                if (Cfg.importSuffix) App.self.getString(R.string.mdl_sh_suffix_on)
                else App.self.getString(R.string.mdl_ds_suffix_off),
                Cfg.importSuffix,
            ) { v ->
                Cfg.importSuffix = v
                if (!v) suffixTip = true
            }
            if (suffixTip) {
                Spacer(Modifier.height(6.dp))
                Text(
                    App.self.getString(R.string.mdl_ds_suffix_warn),
                    fontSize = 10.sp,
                    color = DangerRed,
                    modifier =
                        Modifier.fillMaxWidth()
                            .liquidBg(RoundedCornerShape(9.dp), tint = DangerRedSoft)
                            .padding(8.dp),
                )
            }
            val list = entries
            if (list != null) {
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        App.self.getString(R.string.mdl_ds_picked, picked.size, list.size),
                        fontSize = 11.sp,
                        color = TextSecondary,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (picked.size == list.size) App.self.getString(R.string.mdl_ds_sel_none)
                        else App.self.getString(R.string.mdl_ds_sel_all),
                        fontSize = 11.sp,
                        color = AccentBlue,
                        modifier =
                            Modifier.tap {
                                    picked =
                                        if (picked.size == list.size) emptySet()
                                        else list.map { it.link }.toSet()
                                }
                                .padding(4.dp),
                    )
                }
                Column(
                    Modifier.fillMaxWidth()
                        .heightIn(max = 220.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    list.forEach { e ->
                        val on = e.link in picked
                        Row(
                            Modifier.fillMaxWidth()
                                .tap { picked = if (on) picked - e.link else picked + e.link }
                                .padding(vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                e.title,
                                fontSize = 12.sp,
                                color = if (on) AccentBlue else TextPrimary,
                                maxLines = 1,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                e.platform.tag,
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                App.self.getString(R.string.mdl_ds_msgs, e.lines.size),
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                            Spacer(Modifier.width(8.dp))
                            if (on)
                                Icon(
                                    Icons.Filled.Check,
                                    null,
                                    tint = AccentBlue,
                                    modifier = Modifier.size(15.dp),
                                )
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
            }
            if (errors.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    errors.joinToString("\n"),
                    fontSize = 10.sp,
                    color = DangerRed,
                    lineHeight = 15.sp,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            if (step.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    step,
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier = Modifier.padding(bottom = 6.dp),
                )
            }
            if (result.isNotBlank()) {
                Spacer(Modifier.height(4.dp))
                Text(
                    result,
                    fontSize = 11.sp,
                    color = if (ok) OkGreen else TextSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(6.dp))
            GhostButton(
                when {
                    busy -> App.self.getString(R.string.mdl_busy)
                    list != null -> App.self.getString(R.string.mdl_ds_import_picked, picked.size)
                    else -> App.self.getString(R.string.mdl_sh_start)
                },
                modifier = Modifier.height(38.dp),
            ) {
                if (busy) return@GhostButton
                if (list != null) {
                    if (picked.isNotEmpty()) applyWrite(list, picked)
                } else {
                    startScan()
                }
            }
        }
    }
}
