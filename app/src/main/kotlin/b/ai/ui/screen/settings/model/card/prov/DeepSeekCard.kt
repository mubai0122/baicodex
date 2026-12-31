/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.card.prov

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.filled.List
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.import.DeepSeekImport
import b.ai.device.fs.Workspace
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
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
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
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.dsImportEntry(onOpen: () -> Unit) {
    item {
        Spacer(Modifier.height(14.dp))
        SeCard {
            Row(
                Modifier.fillMaxWidth().tap { onOpen() },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(Icons.Filled.List, null, tint = AccentBlue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        App.self.getString(R.string.mdl_ds_import),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                    )
                    Text(
                        App.self.getString(R.string.mdl_ds_import_sub),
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
fun DeepSeekImportDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var suffixTip by remember { mutableStateOf(false) }
    var entries by remember { mutableStateOf<List<DeepSeekImport.Entry>?>(null) }
    var picked by remember { mutableStateOf<Set<String>>(emptySet()) }
    var readyZip by remember { mutableStateOf<File?>(null) }
    LaunchedEffect(suffixTip) {
        if (suffixTip) {
            delay(2000)
            suffixTip = false
        }
    }

    fun startZip(f: File, only: Set<String>? = null) {
        busy = true
        result = ""
        entries = null
        scope.launch {
            val r =
                withContext(Dispatchers.IO) {
                    DeepSeekImport.importZip(
                        f,
                        Workspace.path(),
                        only,
                        onStep = { s ->
                            scope.launch { step = s }
                        },
                    )
                }
            busy = false
            step = ""
            result =
                if (r.err != null) {
                    App.self.getString(R.string.mdl_ds_fail) + r.err
                } else if (r.skipped > 0) {
                    App.self.getString(
                        R.string.mdl_ds_count_skip,
                        r.sessions,
                        r.msgs,
                        r.files,
                        r.skipped,
                    )
                } else {
                    App.self.getString(R.string.mdl_ds_count, r.sessions, r.msgs, r.files)
                }
            if (r.err == null) Agent.refreshSessions()
        }
    }

    fun startPick(f: File) {
        busy = true
        result = ""
        scope.launch {
            val list = withContext(Dispatchers.IO) { DeepSeekImport.scan(f) }
            busy = false
            if (list.isEmpty()) {
                result = App.self.getString(R.string.mdl_ds_scan_empty)
                return@launch
            }
            readyZip = f
            entries = list
            picked = setOf(list.first().path)
        }
    }

    fun startUrl(pick: Boolean) {
        if (url.isBlank()) {
            result = App.self.getString(R.string.mdl_ds_need_url)
            return
        }
        busy = true
        result = ""
        entries = null
        scope.launch {
            val f = File(ctx.cacheDir, "ds_export.zip")
            val err =
                withContext(Dispatchers.IO) {
                    DeepSeekImport.download(url, f) { got, total ->
                        val pct = if (total > 0) " ${got * 100 / total}%" else ""
                        val mb = String.format("%.1f", got / 1048576.0)
                        scope.launch {
                            step = App.self.getString(R.string.mdl_ds_progress, mb, pct)
                        }
                    }
                }
            if (err != null) {
                busy = false
                step = ""
                result = App.self.getString(R.string.mdl_dl_fail) + err
                return@launch
            }
            step = App.self.getString(R.string.mdl_ds_parsing)
            if (pick) startPick(f) else startZip(f)
        }
    }

    var localPick by remember { mutableStateOf(false) }

    val pickZip =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri == null) return@rememberLauncherForActivityResult
            val f = File(ctx.cacheDir, "ds_export_local.zip")
            val ok = runCatching {
                ctx.contentResolver.openInputStream(uri)?.use { ins ->
                    f.outputStream().use { ins.copyTo(it) }
                } != null
            }
                .getOrDefault(false)
            if (!ok) {
                result = App.self.getString(R.string.mdl_ds_no_file)
                return@rememberLauncherForActivityResult
            }
            if (localPick) startPick(f) else startZip(f)
        }

    ScrimCard(onDismiss = { if (!busy) onClose() }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.List, null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    App.self.getString(R.string.mdl_ds_title),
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
                App.self.getString(R.string.mdl_ds_step1) +
                    App.self.getString(R.string.mdl_ds_step2) +
                    App.self.getString(R.string.mdl_ds_step3) +
                    App.self.getString(R.string.mdl_ds_step4) +
                    App.self.getString(R.string.mdl_ds_step5),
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
                    localPick.not(),
                    Modifier.weight(1f),
                ) {
                    if (!busy) {
                        localPick = false
                        entries = null
                    }
                }
                Spacer(Modifier.width(6.dp))
                PolicyChip(
                    App.self.getString(R.string.mdl_ds_mode_pick),
                    localPick,
                    Modifier.weight(1f),
                ) {
                    if (!busy) localPick = true
                }
            }
            Spacer(Modifier.height(6.dp))
            Field(
                label = "",
                value = url,
                onValueChange = { url = it },
                placeholder = App.self.getString(R.string.mdl_ds_url_ph),
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(8.dp))
            CapSwitch(
                App.self.getString(R.string.mdl_ds_csuffix),
                if (Cfg.importSuffix) App.self.getString(R.string.mdl_ds_suffix_on)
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
            Spacer(Modifier.height(10.dp))
            val list = entries
            if (list != null) {
                Spacer(Modifier.height(4.dp))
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
                                        else list.map { it.path }.toSet()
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
                        val on = e.path in picked
                        Row(
                            Modifier.fillMaxWidth()
                                .tap {
                                    picked = if (on) picked - e.path else picked + e.path
                                }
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
                                App.self.getString(R.string.mdl_ds_msgs, e.msgs),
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
            if (step.isNotBlank()) {
                Text(
                    step,
                    fontSize = 11.sp,
                    color = AccentBlue,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            if (result.isNotBlank()) {
                Text(
                    result,
                    fontSize = 11.sp,
                    color =
                        if (result.startsWith(App.self.getString(R.string.mdl_ds_done))) OkGreen
                        else TextSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Row {
                val picking = entries != null
                val label =
                    when {
                        busy -> App.self.getString(R.string.mdl_busy)
                        picking -> App.self.getString(R.string.mdl_ds_import_picked, picked.size)
                        else -> App.self.getString(R.string.mdl_ds_start)
                    }
                GhostButton(label, modifier = Modifier.height(38.dp)) {
                    if (busy) return@GhostButton
                    if (picking) {
                        if (picked.isNotEmpty()) readyZip?.let { startZip(it, picked) }
                    } else {
                        startUrl(localPick)
                    }
                }
                Spacer(Modifier.width(8.dp))
                GhostButton(
                    App.self.getString(R.string.mdl_ds_pick_zip),
                    modifier = Modifier.height(38.dp),
                ) {
                    if (!busy) runCatching { pickZip.launch(arrayOf("*" + "/" + "*")) }
                }
            }
        }
    }
}
