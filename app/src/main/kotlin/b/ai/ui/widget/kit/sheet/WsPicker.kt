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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.io.Paths
import b.ai.device.fs.Workspace
import b.ai.device.sys.probe.Router
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.kit.PolicyChip
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap

object WsPick {
    data class Ent(val name: String, val path: String, val dir: Boolean, val size: Long)

    fun roots(): List<Pair<Int, String>> {
        val ws = Workspace.path().ifBlank { Paths.base().absolutePath }
        return listOf(
            R.string.wp_rt_ws to ws,
            R.string.wp_rt_app to App.self.filesDir.absolutePath,
            R.string.wp_rt_base to Paths.base().absolutePath,
            R.string.wp_rt_dl to Router.normalize("/sdcard/Download"),
            R.string.wp_rt_doc to Router.normalize("/sdcard/Documents"),
            R.string.wp_rt_pic to Router.normalize("/sdcard/Pictures"),
            R.string.wp_rt_sd to Router.normalize("/sdcard"),
        )
    }

    fun list(path: String): List<Ent> {
        val arr = runCatching { File(path).listFiles() }.getOrNull() ?: return emptyList()
        return arr.asSequence()
            .filter { !it.name.startsWith(".") }
            .sortedWith(compareBy({ !it.isDirectory }, { it.name.lowercase() }))
            .take(400)
            .map {
                Ent(
                    it.name,
                    it.absolutePath,
                    it.isDirectory,
                    if (it.isDirectory) 0L else it.length(),
                )
            }
            .toList()
    }

    fun up(path: String): String? {
        val p = path.trimEnd('/')
        if (p.isEmpty() || p == "/" || p == "/sdcard" || p == Router.normalize("/sdcard"))
            return null
        return File(p).parentFile?.absolutePath
    }
}

@Composable
internal fun WsPickerBody(start: String, onCancel: () -> Unit, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    var cur by remember { mutableStateOf(start.ifBlank { WsPick.roots().first().second }) }
    var ents by remember { mutableStateOf<List<WsPick.Ent>>(emptyList()) }
    var err by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(true) }

    LaunchedEffect(cur) {
        loading = true
        val r = withContext(Dispatchers.IO) { runCatching { WsPick.list(cur) } }
        ents = r.getOrDefault(emptyList())
        err = if (r.isFailure) r.exceptionOrNull()?.message.orEmpty() else ""
        loading = false
    }

    Text(
        stringResource(R.string.wp_pick_title),
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        color = TextPrimary,
    )
    Spacer(Modifier.height(8.dp))
    WsPick.roots().chunked(2).forEach { row ->
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            row.forEach { (labelRes, p) ->
                PolicyChip(ctx.getString(labelRes), cur.trimEnd('/') == p.trimEnd('/')) { cur = p }
            }
        }
        Spacer(Modifier.height(6.dp))
    }
    Text(
        cur,
        fontSize = 10.sp,
        color = TextSecondary,
        fontFamily = FontFamily.Monospace,
        maxLines = 2,
    )
    Spacer(Modifier.height(6.dp))
    Box(
        Modifier.fillMaxWidth()
            .heightIn(max = 250.dp)
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
            .padding(4.dp),
    ) {
        LazyColumn(Modifier.fillMaxWidth()) {
            WsPick.up(cur)?.let { up ->
                item {
                    Row(
                        Modifier.fillMaxWidth()
                            .tap { cur = up }
                            .padding(horizontal = 8.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("⌃", fontSize = 13.sp, color = TextSecondary)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            stringResource(R.string.wp_pick_up),
                            fontSize = 12.sp,
                            color = TextPrimary,
                        )
                    }
                }
            }
            items(ents.size) { i ->
                val e = ents[i]
                Row(
                    Modifier.fillMaxWidth()
                        .tap(enabled = e.dir) { cur = e.path }
                        .padding(horizontal = 8.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(if (e.dir) "▸" else "·", fontSize = 13.sp, color = TextSecondary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        e.name,
                        fontSize = 12.sp,
                        color = TextPrimary,
                        maxLines = 1,
                        modifier = Modifier.weight(1f),
                    )
                    Text(
                        if (e.dir) stringResource(R.string.wp_pick_dir)
                        else Workspace.human(e.size),
                        fontSize = 10.sp,
                        color = TextSecondary,
                    )
                }
            }
        }
        if (loading || err.isNotBlank() || ents.isEmpty()) {
            Text(
                when {
                    loading -> stringResource(R.string.wp_scanning)
                    err.isNotBlank() -> ctx.getString(R.string.wp_pick_err, err.take(60))
                    else -> stringResource(R.string.wp_pick_empty)
                },
                fontSize = 11.sp,
                color = TextSecondary,
                modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
            )
        }
    }
    Spacer(Modifier.height(10.dp))
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        GhostButton(stringResource(R.string.wp_pick_cancel), modifier = Modifier.weight(1f)) {
            onCancel()
        }
        PrimaryButton(stringResource(R.string.wp_pick_here), modifier = Modifier.weight(1f)) {
            onPick(Router.normalize(cur).trimEnd('/'))
        }
    }
}
