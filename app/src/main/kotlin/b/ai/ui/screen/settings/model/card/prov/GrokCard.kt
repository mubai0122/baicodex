/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import b.ai.core.data.io.import.GrokImport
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.grokImportEntry(onOpen: () -> Unit) {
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
                        App.self.getString(R.string.mdl_grok_import),
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextPrimary,
                    )
                    Text(
                        App.self.getString(R.string.mdl_grok_import_sub),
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
fun GrokImportDialog(onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var link by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(false) }
    var suffixTip by remember { mutableStateOf(false) }
    LaunchedEffect(suffixTip) {
        if (suffixTip) {
            delay(2000)
            suffixTip = false
        }
    }

    fun start() {
        if (link.isBlank()) {
            result = App.self.getString(R.string.mdl_grok_need_url)
            return
        }
        busy = true
        result = ""
        done = false
        scope.launch {
            val r =
                withContext(Dispatchers.IO) {
                    GrokImport.import(
                        link,
                        Workspace.path(),
                        onStep = { s -> scope.launch { step = s } },
                    )
                }
            busy = false
            step = ""
            if (r.err != null) {
                result = App.self.getString(R.string.mdl_grok_fail) + r.err
            } else {
                done = true
                result = App.self.getString(R.string.mdl_grok_count, r.msgs, r.thinks, r.images)
                Agent.refreshSessions()
            }
        }
    }

    ScrimCard(onDismiss = { if (!busy) onClose() }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.Share, null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    App.self.getString(R.string.mdl_grok_title),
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
                App.self.getString(R.string.mdl_grok_hint),
                fontSize = 11.sp,
                color = TextSecondary,
                lineHeight = 18.sp,
            )
            Spacer(Modifier.height(10.dp))
            Field(
                label = "",
                value = link,
                onValueChange = { link = it },
                placeholder = App.self.getString(R.string.mdl_grok_url_ph),
                singleLine = false,
                minLines = 2,
            )
            Spacer(Modifier.height(8.dp))

            CapSwitch(
                App.self.getString(R.string.mdl_ds_csuffix),
                if (Cfg.importSuffix) App.self.getString(R.string.mdl_grok_suffix_on)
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
            if (step.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(step, fontSize = 11.sp, color = AccentBlue)
            }
            if (result.isNotBlank()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    result,
                    fontSize = 11.sp,
                    color = if (done) OkGreen else TextSecondary,
                    modifier = Modifier.padding(bottom = 8.dp),
                )
            }
            Spacer(Modifier.height(10.dp))
            GhostButton(
                if (busy) App.self.getString(R.string.mdl_busy)
                else App.self.getString(R.string.mdl_grok_start),
                modifier = Modifier.height(38.dp),
            ) {
                if (!busy) start()
            }
        }
    }
}
