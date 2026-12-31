/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.plugins

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Create
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.dsh.pack.DshInstall
import b.ai.core.dsh.pack.DshMarket
import b.ai.core.dsh.pack.MarketItem
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.ProvideCardBackdrop
import b.ai.ui.glass.panel.backdropPageInset
import b.ai.ui.glass.panel.drawPageBg
import b.ai.ui.glass.fx.glassPageLayer
import b.ai.ui.glass.panel.pageBg
import b.ai.ui.screen.settings.agent.dsh.DshInstalledContent
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.BgGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.CardBox
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.kit.FloatTab
import b.ai.ui.widget.kit.FloatTabBar
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private val PluginTabs =
    listOf(
        FloatTab(R.string.plg_tab_installed) { c ->
            Icon(Icons.Filled.CheckCircle, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.plg_tab_market) { c ->
            Icon(Icons.Filled.ShoppingCart, null, tint = c, modifier = Modifier.size(18.dp))
        },
        FloatTab(R.string.plg_tab_create) { c ->
            Icon(Icons.Filled.Create, null, tint = c, modifier = Modifier.size(18.dp))
        },
    )

@Composable
fun PluginsScreen(onBack: () -> Unit, backProgress: Float = 0f) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = rememberCoroutineScope()

    val sp = remember { ctx.getSharedPreferences(DshMarket.PREF, Context.MODE_PRIVATE) }

    var tab by remember { mutableIntStateOf(0) }
    var installToken by remember { mutableStateOf(0) }
    var needRestart by remember { mutableStateOf(false) }
    var log by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf("") }
    var pendingTitle by remember { mutableStateOf("") }

    var pStep by remember { mutableIntStateOf(0) }
    var pTotal by remember { mutableIntStateOf(0) }
    var pLabel by remember { mutableStateOf("") }
    var pFail by remember { mutableStateOf(false) }

    var pPct by remember { mutableIntStateOf(-1) }

    var query by remember { mutableStateOf(DshMarket.DEFAULT_QUERY) }
    var results by remember { mutableStateOf<List<MarketItem>>(emptyList()) }
    var marketErr by remember { mutableStateOf("") }
    var searching by remember { mutableStateOf(false) }
    var indexUrl by remember { mutableStateOf(sp.getString(DshMarket.KEY_INDEXES, "").orEmpty()) }

    var pageNo by remember { mutableIntStateOf(0) }

    var cId by remember { mutableStateOf("") }
    var cTitle by remember { mutableStateOf("") }
    var cPkg by remember { mutableStateOf("") }

    fun resetProgress() {
        pStep = 0
        pTotal = 0
        pLabel = ""
        pFail = false
        pPct = -1
    }

    fun runInstall(spec: String) {
        if (busy) return
        busy = true
        log = ""
        resetProgress()
        pTotal = 3
        scope.launch {
            val r =
                withContext(Dispatchers.IO) {
                    DshInstall.add(
                        spec,
                        onLog = { line -> log = (log + line + "\n").takeLast(4000) },
                        onStep = { s, t, label ->
                            pStep = s
                            pTotal = t
                            pLabel = label
                        },
                        onPct = { p -> pPct = p },
                    )
                }
            log = (log + "—— ${r.message}\n").takeLast(4000)
            pFail = !r.ok
            if (!r.ok) pLabel = r.message
            busy = false
            if (r.ok) {
                installToken++
                needRestart = true
            }
        }
    }

    fun runCreate() {
        if (busy) return
        busy = true
        log = ""
        resetProgress()
        pTotal = 4
        val id = cId.trim()
        val title = cTitle.trim()
        val pkg = cPkg.trim()
        scope.launch {
            val r =
                withContext(Dispatchers.IO) {
                    DshInstall.create(
                        id,
                        title,
                        pkg,
                        onLog = { line -> log = (log + line + "\n").takeLast(4000) },
                        onStep = { s, t, label ->
                            pStep = s
                            pTotal = t
                            pLabel = label
                        },
                        onPct = { p -> pPct = p },
                    )
                }
            val msg =
                r.fold(
                    { App.self.getString(R.string.b6_created_ok, it) },
                    { App.self.getString(R.string.b6_create_failed, it.message.orEmpty()) },
                )
            log = (log + msg + "\n").takeLast(4000)
            pFail = r.isFailure
            if (r.isFailure)
                pLabel =
                    r.exceptionOrNull()?.message ?: App.self.getString(R.string.b4_create_failed)
            busy = false
            if (r.isSuccess) {
                installToken++
                needRestart = true
            }
        }
    }

    val (pageTop, pageBottom) = backdropPageInset()

    val bgDensity = LocalDensity.current
    val pageBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawPageBg(bgDensity, offsetY = -pageTop, fullHeight = size.height + pageTop + pageBottom)
        drawContent()
    }

    val cardBackdrop = rememberLayerBackdrop {
        drawRect(BgGray)
        drawContent()
    }

    ProvideCardBackdrop(cardBackdrop) {
        Box(
            Modifier.fillMaxSize().graphicsLayer {
                translationX = size.width * 0.22f * backProgress
                scaleX = 1f - 0.05f * backProgress
                scaleY = 1f - 0.05f * backProgress
                alpha = (1f - 0.55f * backProgress).coerceIn(0f, 1f)
            },
        ) {
            Box(Modifier.fillMaxSize().layerBackdrop(cardBackdrop).pageBg())
            Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.safeDrawing)) {
                Column(
                    Modifier.fillMaxSize().glassPageLayer(pageBackdrop),
                ) {
                    Row(
                        Modifier.fillMaxWidth()
                            .padding(start = 18.dp, end = 12.dp, top = 10.dp, bottom = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.dh_plug_title),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextPrimary,
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.dh_plug_sub),
                            fontSize = 11.sp,
                            color = TextSecondary,
                        )
                        Spacer(Modifier.weight(1f))
                        GhostButton(stringResource(R.string.dh_back), Modifier.height(32.dp)) {
                            if (!busy) onBack()
                        }
                    }

                    if (tab == 0 && needRestart) {
                        Text(
                            stringResource(R.string.dh_need_restart),
                            fontSize = 10.sp,
                            color = AccentBlue,
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp),
                        )
                    }

                    Column(
                        Modifier.weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp),
                    ) {
                        if (pTotal > 0) {
                            InstallProgress(
                                label = pLabel,
                                step = pStep,
                                total = pTotal,
                                failed = pFail,
                                running = busy,
                                pct = pPct,
                            )
                            Spacer(Modifier.height(10.dp))
                        }

                        when (tab) {
                            0 -> DshInstalledContent(installToken) { needRestart = it }

                            1 -> {

                                if (pending.isNotBlank()) {
                                    ConfirmBox(
                                        title =
                                            ctx.getString(
                                                R.string.dh_confirm_install_title,
                                                pendingTitle.ifBlank { pending },
                                            ),
                                        body =
                                            ctx.getString(
                                                R.string.dh_confirm_install_body,
                                                pending,
                                            ),
                                        okText = ctx.getString(R.string.dh_confirm_install_ok),
                                        onOk = {
                                            val s = pending
                                            pending = ""
                                            runInstall(s)
                                        },
                                        onCancel = { pending = "" },
                                    )
                                }
                                Spacer(Modifier.height(10.dp))

                                Field(stringResource(R.string.dh_search_npm), query, { query = it })
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    PrimaryButton(
                                        stringResource(R.string.dh_search),
                                        enabled = !searching && !busy,
                                    ) {
                                        searching = true
                                        marketErr = ""
                                        scope.launch {
                                            val r =
                                                withContext(Dispatchers.IO) {
                                                    DshMarket.searchNpm(query)
                                                }
                                            r.onSuccess {
                                                    results = it
                                                    marketErr = ""
                                                }
                                                .onFailure {
                                                    marketErr =
                                                        it.message
                                                            ?: ctx.getString(
                                                                R.string.dh_search_failed,
                                                            )
                                                }
                                            searching = false
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        if (searching) ctx.getString(R.string.dh_searching)
                                        else if (marketErr.isBlank())
                                            ctx.getString(R.string.dh_results_count, results.size)
                                        else marketErr,
                                        fontSize = 10.sp,
                                        color =
                                            if (marketErr.isBlank()) TextSecondary else DangerRed,
                                    )
                                }

                                Spacer(Modifier.height(14.dp))
                                Field(
                                    stringResource(R.string.dh_market_url),
                                    indexUrl,
                                    { indexUrl = it },
                                    placeholder = "https://example.com/index.json",
                                    singleLine = false,
                                    minLines = 2,
                                )
                                Row(
                                    Modifier.fillMaxWidth().padding(top = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    GhostButton(
                                        stringResource(R.string.dh_read_index),
                                        Modifier.height(34.dp),
                                    ) {
                                        val urls =
                                            indexUrl
                                                .split('\n')
                                                .map { it.trim() }
                                                .filter { it.isNotBlank() }
                                        if (urls.isEmpty()) {
                                            marketErr = ctx.getString(R.string.dh_index_required)
                                        } else {
                                            sp.edit()
                                                .putString(DshMarket.KEY_INDEXES, indexUrl)
                                                .apply()
                                            searching = true
                                            marketErr = ""
                                            pageNo = 0
                                            scope.launch {
                                                val merged = LinkedHashMap<String, MarketItem>()
                                                withContext(Dispatchers.IO) {
                                                    urls.forEach { u ->
                                                        DshMarket.fetchIndexCached(u)
                                                            .onSuccess { list ->
                                                                list.forEach {
                                                                    merged.putIfAbsent(it.name, it)
                                                                }
                                                            }
                                                            .onFailure {
                                                                marketErr = "$u：${it.message}"
                                                            }
                                                    }
                                                }
                                                results = merged.values.toList()
                                                searching = false
                                            }
                                        }
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        stringResource(R.string.dh_index_hint),
                                        fontSize = 9.sp,
                                        color = TextSecondary,
                                    )
                                }

                                if (results.isNotEmpty()) {
                                    Spacer(Modifier.height(12.dp))
                                    val pages = (results.size + 19) / 20
                                    DshMarket.page(results, pageNo).forEach { item ->
                                        CardBox(Modifier.padding(bottom = 6.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Column(Modifier.weight(1f)) {
                                                    Text(
                                                        item.name,
                                                        fontSize = 13.sp,
                                                        color = TextPrimary,
                                                        fontWeight = FontWeight.Medium,
                                                    )
                                                    if (item.desc.isNotBlank()) {
                                                        Text(
                                                            item.desc,
                                                            fontSize = 10.sp,
                                                            color = TextSecondary,
                                                        )
                                                    }
                                                    Text(
                                                        buildString {
                                                            if (item.version.isNotBlank())
                                                                append("v${item.version}  ·  ")
                                                            if (item.author.isNotBlank())
                                                                append(item.author).append("  ·  ")
                                                            append(item.source)
                                                        },
                                                        fontSize = 9.sp,
                                                        color = TextSecondary,
                                                    )
                                                }
                                                Spacer(Modifier.width(8.dp))
                                                GhostButton(
                                                    if (item.version.isBlank())
                                                        stringResource(R.string.dh_install)
                                                    else
                                                        stringResource(
                                                            R.string.dh_install_with_ver,
                                                            item.version,
                                                        ),
                                                    Modifier.height(32.dp),
                                                ) {
                                                    if (!busy) {
                                                        pending =
                                                            if (item.version.isBlank()) item.name
                                                            else "${item.name}@${item.version}"
                                                        pendingTitle = item.title
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    if (pages > 1) {
                                        Row(
                                            Modifier.fillMaxWidth().padding(top = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Text(
                                                App.self.getString(
                                                    R.string.b6_page_of,
                                                    pageNo + 1,
                                                    pages,
                                                    results.size,
                                                ),
                                                fontSize = 10.sp,
                                                color = TextSecondary,
                                                modifier = Modifier.weight(1f),
                                            )
                                            GhostButton(
                                                stringResource(R.string.dh_prev),
                                                Modifier.height(30.dp),
                                            ) {
                                                if (pageNo > 0) pageNo--
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            GhostButton(
                                                stringResource(R.string.dh_next),
                                                Modifier.height(30.dp),
                                            ) {
                                                if (pageNo + 1 < pages) pageNo++
                                            }
                                        }
                                    }
                                }
                            }

                            else -> {

                                Spacer(Modifier.height(4.dp))
                                Text(
                                    stringResource(R.string.dh_create_desc),
                                    fontSize = 10.sp,
                                    color = TextSecondary,
                                )
                                Field(
                                    stringResource(R.string.dh_create_id),
                                    cId,
                                    { cId = it },
                                    placeholder = "my-tool",
                                )
                                Field(
                                    stringResource(R.string.dh_create_title),
                                    cTitle,
                                    { cTitle = it },
                                    placeholder = stringResource(R.string.dh_create_title_ph),
                                )
                                Field(
                                    stringResource(R.string.dh_create_pkg),
                                    cPkg,
                                    { cPkg = it },
                                    placeholder = "bxl-plugin-my-tool",
                                )
                                Spacer(Modifier.height(10.dp))
                                if (pending == "__create__") {
                                    ConfirmBox(
                                        title = ctx.getString(R.string.dh_create_confirm_title),
                                        body =
                                            ctx.getString(
                                                R.string.dh_create_confirm_body,
                                                cId.trim(),
                                            ),
                                        okText = ctx.getString(R.string.dh_create_confirm_ok),
                                        onOk = {
                                            pending = ""
                                            runCreate()
                                        },
                                        onCancel = { pending = "" },
                                    )
                                } else {
                                    PrimaryButton(
                                        if (busy) stringResource(R.string.dh_busy)
                                        else stringResource(R.string.dh_create_btn),
                                        enabled = !busy && cId.isNotBlank(),
                                    ) {
                                        pending = "__create__"
                                    }
                                }
                            }
                        }

                        if (log.isNotBlank()) {
                            Spacer(Modifier.height(12.dp))
                            CardBox {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        stringResource(R.string.dh_log),
                                        fontSize = 11.sp,
                                        color = TextSecondary,
                                    )
                                    Spacer(Modifier.weight(1f))
                                    GhostButton(
                                        stringResource(R.string.dh_clear),
                                        Modifier.height(28.dp),
                                    ) {
                                        log = ""
                                        resetProgress()
                                    }
                                }
                                Text(log, fontSize = 9.sp, color = TextPrimary)
                            }
                        }

                        Spacer(Modifier.height(96.dp))
                    }
                }

                FloatTabBar(
                    tabs = PluginTabs,
                    selected = tab,
                    onSelect = {
                        GlassPerf.switched()
                        tab = it
                    },
                    modifier = Modifier.align(Alignment.BottomCenter),
                    backdrop = pageBackdrop,
                )
            }
        }
    }
}

@Composable
private fun InstallProgress(
    label: String,
    step: Int,
    total: Int,
    failed: Boolean,
    running: Boolean,
    pct: Int = -1,
) {
    val frac = if (total <= 0) 0f else (step.toFloat() / total).coerceIn(0f, 1f)

    val bar = if (pct in 0..100) pct / 100f else frac
    CardBox {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                when {
                    failed -> stringResource(R.string.dh_install_failed)
                    frac >= 1f -> stringResource(R.string.dh_done)
                    running -> stringResource(R.string.dh_installing)
                    else -> stringResource(R.string.dh_ended)
                },
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                color = if (failed) DangerRed else TextPrimary,
            )
            Spacer(Modifier.weight(1f))
            Text(
                if (pct in 0..100) "$pct%" else "$step/$total",
                fontSize = 10.sp,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.height(8.dp))
        LinearProgressIndicator(
            progress = { bar },
            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)),
            color = if (failed) DangerRed else AccentBlue,
            trackColor = AccentBlueSoft,
        )
        if (label.isNotBlank()) {
            Spacer(Modifier.height(8.dp))
            Text(label, fontSize = 10.sp, color = if (failed) DangerRed else TextSecondary)
        }
    }
}

@Composable
private fun ConfirmBox(
    title: String,
    body: String,
    okText: String,
    onOk: () -> Unit,
    onCancel: () -> Unit,
) {
    CardBox {
        Text(title, fontSize = 13.sp, color = TextPrimary, fontWeight = FontWeight.Medium)
        Spacer(Modifier.height(6.dp))
        Text(body, fontSize = 10.sp, color = TextSecondary)
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            GhostButton(
                stringResource(R.string.dh_cancel),
                Modifier.weight(1f).height(34.dp),
                onClick = onCancel,
            )
            Spacer(Modifier.width(8.dp))
            PrimaryButton(okText, modifier = Modifier.weight(1f).height(34.dp), onClick = onOk)
        }
    }
}
