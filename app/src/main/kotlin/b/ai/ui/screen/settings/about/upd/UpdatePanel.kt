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

package b.ai.ui.screen.settings.about.upd

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.data.io.store.Layout
import b.ai.core.misc.apk.ApkInstall
import b.ai.net.api.update.Update
import b.ai.net.api.update.Update.pickAbi
import b.ai.net.api.update.UpdateMirror
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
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
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

object UpdateUi {
    var prompt by mutableStateOf<Update.Info?>(null)

    var history by mutableStateOf<List<Update.His>?>(null)

    var tip by mutableStateOf<String?>(null)

    fun close() {
        prompt = null
        history = null
        tip = null
    }
}

internal fun lines(s: String): List<String> =
    s.split("\n").map { it.trimEnd() }.filter { it.isNotBlank() }

@Composable
fun UpdateDialog(info: Update.Info, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val force = info.forceUpdateRequired
    val picked = remember(info) { info.pickAbi() }
    val direct = picked?.url?.takeIf { it.isNotBlank() } ?: info.downloadDirectUrl
    val jump = info.downloadJumpUrl
    val pkgSha = picked?.sha256?.ifBlank { null } ?: info.sha256
    val pkgName = remember(info, picked) { "bai-${info.latestCode}-${picked?.abi ?: "any"}.apk" }
    var stage by remember { mutableStateOf(0) }
    var probePct by remember { mutableStateOf(0) }
    var probeMsg by remember { mutableStateOf("") }
    var dlDone by remember { mutableStateOf(0L) }
    var dlTotal by remember { mutableStateOf(0L) }
    var dlSpeed by remember { mutableStateOf(0L) }
    var msg by remember { mutableStateOf("") }
    val main = remember { Handler(Looper.getMainLooper()) }
    val busy = stage in 1..3

    fun cachedCopy(): File? {
        val f = File(Layout.dir(ctx, Layout.APK), pkgName)
        if (!f.isFile || f.length() <= 0) return null
        val want =
            pkgSha
                .ifBlank {
                    runCatching { File(f.absolutePath + ".sha").readText().trim() }.getOrDefault("")
                }
                .lowercase()
        if (want.length != 64) return null
        return if (Update.sha256(f) == want) f else null
    }

    suspend fun installNow(f: File) {
        stage = 3
        msg = ctx.getString(R.string.up_installer)
        val r = withContext(Dispatchers.IO) { ApkInstall.install(ctx, f) }
        msg = r.msg
        if (!r.ok) stage = 0
    }

    fun startDownload() {
        if (busy) return
        stage = 1
        probePct = 0
        probeMsg = ctx.getString(R.string.up_probe_fetch)
        msg = ctx.getString(R.string.up_startdl)
        scope.launch {
            val ready = withContext(Dispatchers.IO) { runCatching { cachedCopy() }.getOrNull() }
            if (ready != null) {
                msg = ctx.getString(R.string.up_reuse, ready.length() / 1024 / 1024)
                installNow(ready)
                return@launch
            }
            val dest = File(Layout.dir(ctx, Layout.APK), pkgName)
            val manifest =
                withContext(Dispatchers.IO) { UpdateMirror.fetchManifest(abi = picked?.abi) }
            val nodes =
                manifest?.nodes
                    ?: direct
                        .takeIf { it.isNotBlank() }
                        ?.let {
                            listOf(
                                UpdateMirror.Node(
                                    "direct",
                                    App.self.getString(R.string.b4_official_link),
                                    it,
                                ),
                            )
                        }
                        .orEmpty()
            if (nodes.isEmpty()) {
                stage = 0
                msg =
                    ctx.getString(
                        R.string.up_no_mirror,
                        UpdateMirror.lastError.ifBlank {
                            App.self.getString(R.string.b4_manifest_empty)
                        },
                    )
                return@launch
            }
            if (manifest == null)
                msg = ctx.getString(R.string.up_probe_fallback, UpdateMirror.lastError)
            probeMsg = ctx.getString(R.string.up_probe_start, nodes.size)

            val probes =
                withContext(Dispatchers.IO) {
                    UpdateMirror.probeAll(nodes) { p, done, total ->
                        main.post {
                            probePct = (done * 100 / total.coerceAtLeast(1)).coerceIn(0, 100)
                            probeMsg =
                                ctx.getString(
                                    R.string.up_probe_one,
                                    done,
                                    total,
                                    p.node.name,
                                    if (p.ok) "TTFB ${p.ttfbMs}ms / ${p.speedText()}"
                                    else b.ai.App.self.getString(R.string.tx_d1e4a7e9),
                                )
                        }
                    }
                }
            probePct = 100
            val best = UpdateMirror.pick(probes)
            if (best == null && manifest != null) msg = ctx.getString(R.string.up_probe_none)

            val queue =
                UpdateMirror.order(probes)
                    .filter { it.ok }
                    .map { it.node }
                    .ifEmpty { nodes }
                    .take(3)
            stage = 2
            dlDone = 0L
            dlTotal = manifest?.meta?.size?.takeIf { it > 0 } ?: picked?.size ?: 0L
            var pkg: File? = null
            for ((i, node) in queue.withIndex()) {
                msg = ctx.getString(R.string.up_node, node.name, i + 1, queue.size)
                dlDone = 0L
                dlSpeed = 0L
                val r =
                    withContext(Dispatchers.IO) {
                        runCatching {
                            var lastT = 0L
                            var lastD = 0L
                            UpdateMirror.download(node.url, dest) { done, total ->
                                val now = System.currentTimeMillis()
                                if (now - lastT >= 400) {
                                    val spd =
                                        if (lastT > 0) (done - lastD) * 1000 / (now - lastT) else 0L
                                    lastT = now
                                    lastD = done
                                    main.post {
                                        dlDone = done
                                        if (total > 0) dlTotal = total
                                        dlSpeed = spd
                                    }
                                }
                            }
                        }
                    }
                val f = r.getOrNull()
                if (f != null) {
                    pkg = f
                    break
                }
                msg =
                    ctx.getString(
                        R.string.up_node_fail,
                        node.name,
                        r.exceptionOrNull()?.message?.take(60) ?: "",
                    )
            }
            val file = pkg
            if (file == null) {
                stage = 0
                return@launch
            }
            if (dlTotal > 0) dlDone = dlTotal

            val want = manifest?.meta?.sha256.orEmpty().ifBlank { pkgSha }
            val sum =
                withContext(Dispatchers.IO) { runCatching { Update.sha256(file) }.getOrDefault("") }
            if (want.isNotBlank() && !sum.equals(want, ignoreCase = true)) {
                runCatching { file.delete() }
                msg = ctx.getString(R.string.up_bad_pkg)
                stage = 0
                return@launch
            }
            if (sum.isNotBlank())
                withContext(Dispatchers.IO) {
                    runCatching { File(file.absolutePath + ".sha").writeText(sum) }
                }
            msg = ctx.getString(R.string.up_done, file.length() / 1024 / 1024)
            installNow(file)
        }
    }

    BackHandler(enabled = force) {}
    ScrimCard(onDismiss = if (force) null else onClose) {
        Text(
            info.title.ifBlank { stringResource(R.string.up_new) },
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            listOf(
                    info.subtitle,
                    ctx.getString(R.string.up_ver, info.latestVersion),
                    info.updateDate,
                    picked?.abi?.let { App.self.getString(R.string.b6_pkg_suffix, it) } ?: "",
                )
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth()
                .heightIn(max = 320.dp)
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Column {
                val ls = lines(info.content)
                if (ls.isEmpty())
                    Text(
                        stringResource(R.string.up_no_content),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                ls.forEach {
                    Text(it, fontSize = 12.sp, color = TextPrimary)
                    Spacer(Modifier.height(3.dp))
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        if (stage >= 1) {
            UpBar(
                title = probeMsg.ifBlank { ctx.getString(R.string.up_probe_fetch) },
                pct = probePct,
            )
        }
        if (stage >= 2) {
            val pct = if (dlTotal > 0) (dlDone * 100 / dlTotal).toInt().coerceIn(0, 100) else -1
            UpBar(
                title =
                    ctx.getString(
                        R.string.up_dl_title,
                        sizeText(dlDone),
                        if (dlTotal > 0) sizeText(dlTotal) else "?",
                        if (dlSpeed > 0) speedText(dlSpeed) else "…",
                    ),
                pct = pct,
            )
        }
        if (msg.isNotBlank()) {
            Text(msg, fontSize = 11.sp, color = TextSecondary)
            Spacer(Modifier.height(6.dp))
        }
        if (direct.isBlank() && jump.isBlank()) {
            Text(
                if (force) stringResource(R.string.up_no_url_force)
                else stringResource(R.string.up_no_url),
                fontSize = 11.sp,
                color = if (force) DangerRed else TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
        }
        Spacer(Modifier.height(6.dp))
        val running = stage in 1..3
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            when {
                direct.isNotBlank() -> {
                    Text(
                        when (stage) {
                            1 -> ctx.getString(R.string.up_btn_probe, probePct)
                            2 ->
                                if (dlTotal > 0)
                                    ctx.getString(
                                        R.string.up_downloading,
                                        (dlDone * 100 / dlTotal).toInt().coerceIn(0, 100),
                                    )
                                else ctx.getString(R.string.up_prep)
                            3 -> ctx.getString(R.string.up_installer)
                            else -> ctx.getString(R.string.up_dl_install)
                        },
                        fontSize = 12.sp,
                        color = OnAccent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.fillMaxWidth()
                                .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                                .tap { startDownload() }
                                .padding(vertical = 11.dp),
                    )
                }
                jump.isNotBlank() ->
                    Text(
                        ctx.getString(R.string.up_open_page),
                        fontSize = 12.sp,
                        color = OnAccent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.fillMaxWidth()
                                .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                                .tap { openBrowser(ctx, jump) }
                                .padding(vertical = 11.dp),
                    )
                force ->
                    Text(
                        ctx.getString(R.string.up_exit),
                        fontSize = 12.sp,
                        color = OnAccent,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Ellipsis,
                        modifier =
                            Modifier.fillMaxWidth()
                                .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                                .tap { (ctx as? Activity)?.finishAffinity() }
                                .padding(vertical = 11.dp),
                    )
            }
            val showPage = direct.isNotBlank() && jump.isNotBlank() && !running
            if (showPage || !force) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (showPage) {
                        Text(
                            ctx.getString(R.string.up_page),
                            fontSize = 12.sp,
                            color = AccentBlue,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier.weight(1f)
                                    .background(
                                        AccentBlue.copy(alpha = 0.12f),
                                        RoundedCornerShape(10.dp),
                                    )
                                    .tap { openBrowser(ctx, jump) }
                                    .padding(vertical = 11.dp),
                        )
                    }
                    if (!force) {
                        Text(
                            ctx.getString(R.string.up_later),
                            fontSize = 12.sp,
                            color = TextSecondary,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis,
                            modifier =
                                Modifier.weight(1f)
                                    .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                                    .tap { onClose() }
                                    .padding(vertical = 11.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
internal fun UpBar(title: String, pct: Int) {
    Text(title, fontSize = 11.sp, color = TextSecondary)
    Spacer(Modifier.height(4.dp))
    Box(
        Modifier.fillMaxWidth()
            .height(6.dp)
            .liquidBg(RoundedCornerShape(3.dp), tint = SurfaceMuted),
    ) {
        val f = if (pct < 0) 0.12f else (pct.coerceIn(0, 100).coerceAtLeast(2)) / 100f
        Box(
            Modifier.fillMaxWidth(f)
                .height(6.dp)
                .liquidBg(RoundedCornerShape(3.dp), tint = AccentBlue),
        )
    }
    Spacer(Modifier.height(6.dp))
}

internal fun sizeText(b: Long): String =
    when {
        b <= 0 -> "0 KB"
        b < 1024 * 1024 -> "${b / 1024} KB"
        else -> String.format("%.1f MB", b / 1024.0 / 1024.0)
    }

internal fun speedText(bps: Long): String =
    when {
        bps <= 0 -> "0 KB/s"
        bps < 1024 * 1024 -> "${bps / 1024} KB/s"
        else -> String.format("%.1f MB/s", bps / 1024.0 / 1024.0)
    }

internal fun openBrowser(ctx: Context, url: String) {
    runCatching {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@Composable
fun UpdateHistoryDialog(list: List<Update.His>, onClose: () -> Unit) {
    val ctx = LocalContext.current
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.up_hist),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(4.dp))
        Text(
            ctx.getString(R.string.up_hist_sub, list.size),
            fontSize = 11.sp,
            color = TextSecondary,
        )
        Spacer(Modifier.height(10.dp))
        Box(
            Modifier.fillMaxWidth()
                .heightIn(max = 380.dp)
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(10.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Column {
                if (list.isEmpty()) {
                    Text(
                        stringResource(R.string.up_hist_empty),
                        fontSize = 12.sp,
                        color = TextSecondary,
                    )
                }
                list.forEachIndexed { i, h ->
                    if (i > 0) Spacer(Modifier.height(12.dp))
                    Text(
                        h.title.ifBlank { ctx.getString(R.string.up_ver2, h.version) },
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = TextPrimary,
                    )
                    Text(
                        listOf(h.subtitle, ctx.getString(R.string.up_ver2, h.version), h.date)
                            .filter { it.isNotBlank() }
                            .joinToString(" · "),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                    Spacer(Modifier.height(4.dp))
                    lines(h.content).forEach {
                        Text(it, fontSize = 11.sp, color = TextPrimary)
                        Spacer(Modifier.height(2.dp))
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                stringResource(R.string.up_close),
                fontSize = 13.sp,
                color = TextPrimary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}

@Composable
fun UpdateTipDialog(body: String, onClose: () -> Unit) {
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.se_054),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(8.dp))
        Text(body, fontSize = 13.sp, color = TextPrimary)
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            Text(
                stringResource(R.string.up_close),
                fontSize = 13.sp,
                color = TextPrimary,
                modifier =
                    Modifier.liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose() }
                        .padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
    }
}
