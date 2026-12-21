/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Settings page that runs every tool once with the registry in ToolTestKit.
 *
 * Permission self checks come first and are shown before the run buttons, because a missing
 * permission explains most of the red rows. The pass state lives in Compose remember only: it
 * is meant for "did this session work", not as a stored report.
 */

package b.ai.ui.screen.settings.kit

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.LifecycleResumeEffect
import b.ai.R
import b.ai.agent.tool.ToolTestCase
import b.ai.agent.tool.ToolTestGroup
import b.ai.agent.tool.ToolTestKit
import b.ai.agent.tool.ToolTestResult
import b.ai.agent.tool.ToolTestState
import b.ai.agent.tool.Tools
import b.ai.core.perm.Perms
import b.ai.device.shell.root.Root
import b.ai.device.shell.root.Shiz
import b.ai.ui.screen.settings.agent.SelfCheckRow
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.PrimaryButton
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.SeDivider
import b.ai.ui.widget.SectionTitle
import b.ai.ui.widget.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Lazy entry of the tool test page, the body keeps all its state in remember */
fun LazyListScope.toolTestSec() {
    item { ToolTestBody() }
} //工具测试页

@Composable
internal fun ToolTestBody() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val results = remember { mutableStateMapOf<String, ToolTestResult>() }
    var busy by remember { mutableStateOf(false) }
    var cur by remember { mutableStateOf("") }
    var tick by remember { mutableIntStateOf(0) }
    var a11y by remember { mutableStateOf(Perms.a11yOn(ctx)) }
    var files by remember { mutableStateOf(Perms.allFiles()) }
    var rootOk by remember { mutableStateOf(false) }
    var shizOk by remember { mutableStateOf(false) }
    var shizDesc by remember { mutableStateOf("") }

    // Root probe and Shizuku probe both block, keep them on IO and re-read on every tick
    LaunchedEffect(tick) {
        a11y = Perms.a11yOn(ctx)
        files = Perms.allFiles()
        val (r, s) = withContext(Dispatchers.IO) { Root.probe(1500) to Shiz.probe(ctx) }
        rootOk = r.ok
        shizOk = s.ok
        shizDesc = s.desc
    }

    // The Shizuku permission grant happens in another app, so re-probe every time this page
    // becomes visible again, otherwise the row keeps showing the stale "not granted" state
    LifecycleResumeEffect(Unit) {
        tick++
        onPauseOrDispose { }
    }

    val runList: (List<ToolTestCase>) -> Unit = { list ->
        if (!busy) {
            busy = true
            scope.launch {
                for (c in list) {
                    cur = c.id
                    results[c.id] = ToolTestResult(ToolTestState.RUNNING)
                    val r = withContext(Dispatchers.IO) { ToolTestKit.run(c) }
                    results[c.id] = r
                }
                cur = ""
                busy = false
            }
        }
    }

    val pass = results.values.count { it.state == ToolTestState.PASS }
    val fail = results.values.count { it.state == ToolTestState.FAIL }
    val skip = results.values.count { it.state == ToolTestState.SKIP }
    val done = results.values.count { it.state != ToolTestState.RUNNING && it.state != ToolTestState.IDLE }

    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.se_tt_title), stringResource(R.string.se_tt_sub))
        // Progress sits right under the title so it stays visible while the long list scrolls
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.se_tt_sum, pass, fail, skip),
            fontSize = 12.sp,
            color = TextSecondary
        )
        if (busy) {
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.se_tt_running) + " " + Tools.label(cur),
                fontSize = 12.sp,
                color = AccentBlue,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (busy || done > 0) {
            Spacer(Modifier.height(6.dp))
            LinearProgressIndicator(
                progress = { if (ToolTestKit.cases.isEmpty()) 0f else done.toFloat() / ToolTestKit.cases.size },
                modifier = Modifier.fillMaxWidth(),
                color = AccentBlue
            )
        }
        Spacer(Modifier.height(12.dp))
        SeCard {
            Text(stringResource(R.string.se_tt_perm_t), fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.se_tt_perm_a11y),
                stringResource(R.string.se_tt_perm_a11y_d),
                a11y
            ) { Perms.openA11y(ctx); tick++ }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.se_tt_perm_files),
                stringResource(R.string.se_tt_perm_files_d),
                files
            ) { Perms.openAllFiles(ctx); tick++ }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.se_tt_perm_root),
                stringResource(R.string.se_tt_perm_root_d),
                rootOk
            ) { Perms.openAppSettings(ctx); tick++ }
            Spacer(Modifier.height(8.dp))
            SelfCheckRow(
                stringResource(R.string.se_tt_perm_shiz),
                if (shizOk) stringResource(R.string.se_tt_perm_shiz_d) else shizDesc.ifBlank { stringResource(R.string.se_tt_perm_shiz_d) },
                shizOk
            ) { Shiz.openManager(ctx); tick++ }
        }

        Spacer(Modifier.height(12.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            PrimaryButton(
                stringResource(R.string.se_tt_run_all),
                enabled = !busy,
                modifier = Modifier.weight(1f)
            ) { runList(ToolTestKit.cases) }
            Spacer(Modifier.width(10.dp))
            GhostButton(stringResource(R.string.se_tt_reset)) { results.clear() }
        }

        ToolTestGroup.entries.forEach { g ->
            val list = ToolTestKit.casesOf(g)
            if (list.isEmpty()) return@forEach
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(top = 16.dp, bottom = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    stringResource(g.titleRes),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    stringResource(R.string.se_tt_run_group),
                    fontSize = 12.sp,
                    color = if (busy) TextSecondary else AccentBlue,
                    modifier = Modifier.tap(enabled = !busy) { runList(list) }.padding(6.dp)
                )
            }
            SeCard(insideMargin = PaddingValues(horizontal = 12.dp, vertical = 4.dp)) {
                list.forEachIndexed { i, c ->
                    if (i > 0) SeDivider()
                    ToolTestRow(c, results[c.id], busy) { runList(listOf(c)) }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
} //工具测试页正文

@Composable
private fun ToolTestRow(c: ToolTestCase, r: ToolTestResult?, busy: Boolean, onRun: () -> Unit) {
    val st = r?.state ?: ToolTestState.IDLE
    val color = when (st) {
        ToolTestState.PASS -> OkGreen
        ToolTestState.FAIL -> DangerRed
        ToolTestState.RUNNING -> AccentBlue
        ToolTestState.IDLE, ToolTestState.SKIP -> TextSecondary
    }
    val badge = when (st) {
        ToolTestState.PASS -> stringResource(R.string.se_tt_pass)
        ToolTestState.FAIL -> stringResource(R.string.se_tt_fail)
        ToolTestState.RUNNING -> stringResource(R.string.se_tt_running)
        ToolTestState.SKIP -> stringResource(R.string.se_tt_skip)
        ToolTestState.IDLE -> stringResource(R.string.se_tt_idle)
    }
    Row(
        Modifier.fillMaxWidth().padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            badge,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium,
            color = color,
            modifier = Modifier.width(52.dp)
        )
        Column(Modifier.weight(1f).padding(horizontal = 6.dp)) {
            Text(Tools.label(c.tool), fontSize = 13.sp, color = TextPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            if (!r?.text.isNullOrBlank()) {
                Text(
                    r.text,
                    fontSize = 10.sp,
                    color = if (st == ToolTestState.FAIL) DangerRed else TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            stringResource(R.string.se_tt_run_one),
            fontSize = 12.sp,
            color = if (busy) TextSecondary else AccentBlue,
            modifier = Modifier.tap(enabled = !busy) { onRun() }.padding(6.dp)
        )
    }
} //单个工具测试行