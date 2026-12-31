/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 12:22:09
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about.cfg

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.data.io.backup.CfgShare
import b.ai.core.data.io.store.Opener
import b.ai.ui.dialog.HostInOverlay
import b.ai.ui.dialog.PickCard
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.model.setup.DialogHead
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Default tick state of every share group, the three visual groups are on and the rest off
internal fun cfgShareDefaults(): Set<CfgShare.Grp> =
    CfgShare.Grp.entries.filter { it.on }.toSet()

// Row of five switches, the label key follows the group order of the enum
internal fun cfgShareLabelRes(g: CfgShare.Grp): Int =
    when (g) {
        CfgShare.Grp.LOOK -> R.string.bk_sh_g1
        CfgShare.Grp.GESTURE -> R.string.bk_sh_g2
        CfgShare.Grp.TYPE -> R.string.bk_sh_g3
        CfgShare.Grp.ROLES -> R.string.bk_sh_g4
        CfgShare.Grp.PROMPT -> R.string.bk_sh_g5
    }

/**
 * Share settings row: one line entry in the about tab right below the configuration
 * manager. The sheet picks the groups, shows the export progress and ends with the
 * three follow up actions: copy path, open with another app, share the archive.
 */
@Composable
internal fun CfgShareRow() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var open by remember { mutableStateOf(false) }
    var picked by remember { mutableStateOf(cfgShareDefaults()) }
    var busy by remember { mutableStateOf(false) }
    var done by remember { mutableStateOf<java.io.File?>(null) }
    var tip by remember { mutableStateOf("") }

    // Canvas row in the same visual language as every other settings entry
    Row(
        Modifier.fillMaxWidth()
            .tap {
                picked = cfgShareDefaults()
                done = null
                tip = ""
                open = true
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.bk_sh_row),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Text(stringResource(R.string.bk_sh_row_d), fontSize = 11.sp, color = TextSecondary)
        }
        Text("›", fontSize = 18.sp, color = TextSecondary)
    }

    HostInOverlay(open) {
        PickCard(onDismiss = { if (!busy) open = false }) {
            DialogHead(stringResource(R.string.bk_sh_t), { if (!busy) open = false })
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.bk_sh_d), fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(4.dp))
            // Target folder is spelled out so the archive can be found in any file manager
            val dirPath = remember { CfgShare.dir().absolutePath }
            Text(dirPath, fontSize = 10.sp, color = TextSecondary)
            Spacer(Modifier.height(10.dp))
            CfgShare.Grp.entries.forEach { g ->
                CapSwitch(
                    stringResource(cfgShareLabelRes(g)),
                    "",
                    g in picked,
                    enabled = !busy,
                ) { on ->
                    picked = if (on) picked + g else picked - g
                }
                Spacer(Modifier.height(6.dp))
            }
            if (busy) {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(R.string.bk_sh_busy), fontSize = 11.sp, color = TextSecondary)
            }
            val file = done
            if (file != null) {
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(R.string.bk_sh_ok) + " " + file.absolutePath,
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
                Spacer(Modifier.height(8.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GhostButton(stringResource(R.string.bk_sh_copy), Modifier.height(36.dp)) {
                        copyPath(ctx, file.absolutePath)
                        tip = ctx.getString(R.string.bk_sh_copied)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GhostButton(stringResource(R.string.bk_sh_open), Modifier.height(36.dp)) {
                        Opener.open(ctx, file.absolutePath)
                    }
                    Spacer(Modifier.height(6.dp))
                }
                Spacer(Modifier.height(6.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    GhostButton(stringResource(R.string.bk_sh_send), Modifier.height(36.dp)) {
                        Opener.share(ctx, file.absolutePath)
                    }
                }
            }
            if (tip.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(tip, fontSize = 10.sp, color = TextSecondary)
            }
            if (file == null) {
                Spacer(Modifier.height(10.dp))
                GhostButton(
                    stringResource(R.string.bk_sh_go),
                    modifier = Modifier.height(38.dp),
                ) {
                    if (busy || picked.isEmpty()) return@GhostButton
                    busy = true
                    tip = ""
                    scope.launch {
                        val f =
                            withContext(Dispatchers.IO) {
                                runCatching { CfgShare.export(ctx, picked) }.getOrNull()
                            }
                        busy = false
                        done = f
                        // A null result means the archive never reached the disk
                        if (f == null) tip = ctx.getString(R.string.bk_sh_fail)
                    }
                }
            }
        }
    }
}

/**
 * Import row: takes the archive a share export produced and writes its settings back into
 * the store. Only the groups inside the archive are touched, nothing else on the device is
 * wiped, so a shared look can land on top of an existing configuration.
 */
@Composable
internal fun CfgShareImportRow() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var tip by remember { mutableStateOf("") }

    val pick =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            // A cancelled pick releases the row so the import can be started again
            if (uri == null) {
                busy = false
                return@rememberLauncherForActivityResult
            }
            tip = ""
            scope.launch {
                val ok =
                    withContext(Dispatchers.IO) {
                        runCatching {
                                ctx.contentResolver.openInputStream(uri)?.use { ins ->
                                    CfgShare.import(ctx, ins)
                                } ?: false
                            }
                            .getOrDefault(false)
                    }
                busy = false
                tip =
                    ctx.getString(
                        if (ok) R.string.bk_im_ok else R.string.bk_im_bad,
                    )
            }
        }

    Row(
        Modifier.fillMaxWidth()
            .tap {
                if (busy) return@tap
                busy = true
                pick.launch(arrayOf("application/zip", "application/octet-stream", "*/*"))
            }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                stringResource(R.string.bk_im_row),
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
            Text(
                if (tip.isNotBlank()) tip else stringResource(R.string.bk_im_row_d),
                fontSize = 11.sp,
                color = TextSecondary,
            )
        }
        Text("›", fontSize = 18.sp, color = TextSecondary)
    }
}

// Copies the archive path so it can be pasted into any file manager
internal fun copyPath(ctx: Context, path: String) {
    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
    runCatching { cm?.setPrimaryClip(ClipData.newPlainText("baicodex", path)) }
}