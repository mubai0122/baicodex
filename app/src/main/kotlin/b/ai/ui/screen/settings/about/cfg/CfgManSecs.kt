/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 10:31:40
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about.cfg

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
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
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.backup.Backup
import b.ai.core.data.io.backup.CfgBox
import b.ai.ui.screen.settings.kit.CapSwitch
import b.ai.ui.screen.settings.ui.sec.FoldEnterExpandMs
import b.ai.ui.screen.settings.ui.sec.FoldEnterFadeMs
import b.ai.ui.screen.settings.ui.sec.FoldExitFadeMs
import b.ai.ui.screen.settings.ui.sec.FoldExitShrinkMs
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Backup file name, the stamp keeps several exports apart inside the download folder
internal fun cfgExportName(stamp: Long): String = "Baicodex-backup-$stamp.baicodex"

// The export gate state lives in the sheet, the container opts are built by cfgBoxOpts in CfgManUi

/**
 * Configuration manager card: the payload switch, the two flat categories and every
 * dialog behind them. The export category walks the safety sheet first, the restore
 * category asks for the import password only when the header of the file demands one.
 */
internal fun LazyListScope.cfgManItem() {
    item {
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.se_bk), stringResource(R.string.se_bk_d), icon = seSecIconOn(Cfg.seNewPrefix, R.string.se_bk))
        SeCard {
            var bkTip by remember { mutableStateOf("") }
            var bkBusy by remember { mutableStateOf(false) }
            var panel by remember { mutableStateOf(CfgPanel.None) }
            var passIn by remember { mutableStateOf("") }
            // The export gate keeps its own switch and its own field, import has a separate one
            var expPassOn by remember { mutableStateOf(false) }
            var expPass by remember { mutableStateOf("") }
            var passDev by remember { mutableStateOf(false) }
            var pend by remember { mutableStateOf(CfgBox.Opts()) }
            var rawFile by remember { mutableStateOf<java.io.File?>(null) }
            var passTip by remember { mutableStateOf("") }

            // Runs the whole restore against an already staged file so a retry skips the copy
            fun runImport(file: java.io.File, pass: String) {
                bkBusy = true
                bkTip = ctx.getString(R.string.se_bk_doing)
                scope.launch {
                    val logs = java.util.Collections.synchronizedList(ArrayList<String>())
                    val ok =
                        withContext(Dispatchers.IO) {
                            // The staged file already holds the bytes, the empty stream is never read
                            runCatching {
                                    Backup.stageImport(
                                        ctx,
                                        ByteArray(0).inputStream(),
                                        { logs.add(it) },
                                        pass,
                                        file,
                                    )
                                }
                                .getOrDefault(false)
                        }
                    bkBusy = false
                    bkTip =
                        if (ok) ctx.getString(R.string.se_bk_imported)
                        else
                            logs.lastOrNull()?.let { ctx.getString(R.string.se_bk_bad_x, it) }
                                ?: ctx.getString(R.string.se_bk_bad)
                }
            }

            val bkSave =
                rememberLauncherForActivityResult(
                    ActivityResultContracts.CreateDocument("application/octet-stream"),
                ) { uri ->
                    // The launcher always calls back, a cancelled pick has to release the busy flag
                    if (uri == null) {
                        bkBusy = false
                    } else {
                        bkTip = ctx.getString(R.string.se_bk_doing)
                        scope.launch {
                            val logs = java.util.Collections.synchronizedList(ArrayList<String>())
                            val ok =
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                            ctx.contentResolver.openOutputStream(uri)?.use { out ->
                                                Backup.export(ctx, out, Cfg.bkSecrets, { logs.add(it) }, pend)
                                            } ?: false
                                        }
                                        .getOrDefault(false)
                                }
                            bkBusy = false
                            bkTip =
                                if (ok) ctx.getString(R.string.se_bk_ok)
                                else
                                    logs.lastOrNull()?.let { ctx.getString(R.string.se_bk_fail_x, it) }
                                        ?: ctx.getString(R.string.se_bk_fail)
                        }
                    }
                }
            val bkOpen =
                rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
                    // A cancelled pick releases the busy flag, only a real pick starts the restore
                    if (uri == null) {
                        bkBusy = false
                    } else {
                        bkTip = ctx.getString(R.string.se_bk_doing)
                        scope.launch {
                            // The pick is staged first, only then the header can be read
                            val file =
                                withContext(Dispatchers.IO) {
                                    runCatching {
                                            ctx.contentResolver.openInputStream(uri)?.use { ins ->
                                                Backup.stageRaw(ctx, ins)
                                            }
                                        }
                                        .getOrNull()
                                }
                            bkBusy = false
                            if (file == null) {
                                bkTip = ctx.getString(R.string.se_bk_bad)
                            } else if (CfgBox.needsPass(file)) {
                                rawFile = file
                                passIn = ""
                                passTip = ""
                                panel = CfgPanel.ImportPass
                            } else {
                                runImport(file, "")
                            }
                        }
                    }
                }

            // Payload switch stays untouched, the two action cards share one row underneath
            CapSwitch(
                stringResource(R.string.se_bk_secrets),
                stringResource(R.string.se_bk_secrets_d),
                Cfg.bkSecrets,
            ) {
                Cfg.bkSecrets = it
            }
            Spacer(Modifier.height(12.dp))
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.Top,
            ) {
                // Backing the whole configuration up, the safety gates open inline below the row
                CfgActionCard(
                    title = stringResource(R.string.se_bk_export),
                    desc = stringResource(R.string.bk_exp_d),
                    active = panel == CfgPanel.Export,
                    modifier = Modifier.weight(1f),
                ) {
                    if (!cfgActionEnabled(bkBusy)) return@CfgActionCard
                    passTip = ""
                    panel = cfgTogglePanel(panel, CfgPanel.Export)
                }
                // Restoring a configuration, the picker runs at once and only a locked archive asks
                CfgActionCard(
                    title = stringResource(R.string.se_bk_import),
                    desc = stringResource(R.string.bk_imp_d),
                    active = panel == CfgPanel.ImportPass,
                    modifier = Modifier.weight(1f),
                ) {
                    if (!cfgActionEnabled(bkBusy)) return@CfgActionCard
                    passTip = ""
                    panel = CfgPanel.None
                    rawFile = null
                    // Busy is raised before the picker opens, the callback lowers it again
                    bkBusy = true
                    bkOpen.launch(arrayOf("*/*"))
                }
            }

            // Inline export panel: the two optional gates plus the password field they unlock
            AnimatedVisibility(
                visible = panel == CfgPanel.Export,
                enter =
                    fadeIn(tween(FoldEnterFadeMs)) +
                        expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                exit =
                    fadeOut(tween(FoldExitFadeMs)) +
                        shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    CfgPanelHead(stringResource(R.string.bk_safe_t))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.bk_safe_b1),
                        fontSize = 12.sp,
                        color = TextPrimary,
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        stringResource(R.string.bk_safe_b2),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(10.dp))
                    CapSwitch(
                        stringResource(R.string.bk_safe_p),
                        stringResource(R.string.bk_safe_pd),
                        expPassOn,
                    ) { on ->
                        // Turning the gate off drops the typed password so it never rides along
                        expPassOn = on
                        if (!on) expPass = ""
                        passTip = ""
                    }
                    // The password box unfolds right under its own switch, no second window
                    AnimatedVisibility(
                        visible = expPassOn,
                        enter =
                            fadeIn(tween(FoldEnterFadeMs)) +
                                expandVertically(
                                    tween(FoldEnterExpandMs),
                                    expandFrom = Alignment.Top,
                                ),
                        exit =
                            fadeOut(tween(FoldExitFadeMs)) +
                                shrinkVertically(
                                    tween(FoldExitShrinkMs),
                                    shrinkTowards = Alignment.Top,
                                ),
                    ) {
                        Column(Modifier.fillMaxWidth()) {
                            Field(
                                label = "",
                                value = expPass,
                                onValueChange = {
                                    expPass = it
                                    passTip = ""
                                },
                                placeholder = stringResource(R.string.bk_pass_set),
                                secret = true,
                            )
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    CapSwitch(
                        stringResource(R.string.bk_safe_d),
                        stringResource(R.string.bk_safe_dd),
                        passDev,
                    ) { passDev = it }
                    Spacer(Modifier.height(10.dp))
                    Text(
                        stringResource(R.string.bk_safe_n),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                    if (passTip.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(passTip, fontSize = 11.sp, color = TextSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        GhostButton(
                            stringResource(R.string.bk_safe_go),
                            modifier = Modifier.height(38.dp),
                        ) {
                            if (!cfgActionEnabled(bkBusy)) return@GhostButton
                            if (cfgExportBlocked(expPassOn, expPass)) {
                                passTip = ctx.getString(R.string.bk_pass_need)
                                return@GhostButton
                            }
                            // The gates ride along into the container header
                            pend = cfgBoxOpts(expPassOn, expPass, passDev)
                            panel = CfgPanel.None
                            // Busy is raised before the picker opens, the callback lowers it again
                            bkBusy = true
                            bkSave.launch(cfgExportName(System.currentTimeMillis()))
                        }
                    }
                }
            }

            // Inline import password panel, only a locked archive ever reaches it
            AnimatedVisibility(
                visible = panel == CfgPanel.ImportPass,
                enter =
                    fadeIn(tween(FoldEnterFadeMs)) +
                        expandVertically(tween(FoldEnterExpandMs), expandFrom = Alignment.Top),
                exit =
                    fadeOut(tween(FoldExitFadeMs)) +
                        shrinkVertically(tween(FoldExitShrinkMs), shrinkTowards = Alignment.Top),
            ) {
                Column(Modifier.fillMaxWidth().padding(top = 12.dp)) {
                    CfgPanelHead(stringResource(R.string.bk_pass_t))
                    Spacer(Modifier.height(8.dp))
                    Text(
                        rawFile?.name.orEmpty(),
                        fontSize = 11.sp,
                        color = TextSecondary,
                    )
                    Field(
                        label = "",
                        value = passIn,
                        onValueChange = {
                            passIn = it
                            passTip = ""
                        },
                        placeholder = stringResource(R.string.bk_pass_ph),
                        secret = true,
                    )
                    if (passTip.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(passTip, fontSize = 11.sp, color = TextSecondary)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        GhostButton(
                            stringResource(R.string.bk_safe_go),
                            modifier = Modifier.height(38.dp),
                        ) {
                            val f = rawFile
                            if (!cfgActionEnabled(bkBusy)) return@GhostButton
                            if (cfgImportBlocked(passIn)) {
                                passTip = ctx.getString(R.string.bk_pass_need)
                                return@GhostButton
                            }
                            if (f != null) {
                                panel = CfgPanel.None
                                runImport(f, passIn)
                            }
                        }
                    }
                }
            }

            if (bkTip.isNotBlank()) {
                Spacer(Modifier.height(6.dp))
                Text(bkTip, fontSize = 11.sp, color = TextSecondary)
            }
        }
    }
}