/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24
 * Repository: https://github.com/mubai0122/baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * DeepSeek 历史导入的入口卡与弹窗：贴链接自动下载 → 解析 → 入库并绑定当前工作区。
 * 也支持直接选本地已下好的导出包。
 */

package b.ai.ui.screen.settings.model
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.core.*
import b.ai.ui.screen.settings.ia.*
import b.ai.ui.screen.settings.model.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.chat.*
import b.ai.ui.screen.settings.kit.*
import b.ai.App
import b.ai.R

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import b.ai.agent.run.Agent
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.io.DeepSeekImport
import b.ai.device.fs.Workspace
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.DangerRedSoft
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.SeCard
import b.ai.ui.widget.Field
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

/** 对话分类里的一行入口：从 DeepSeek 导入历史 */
fun LazyListScope.dsImportEntry(onOpen: () -> Unit) {
    item {
        Spacer(Modifier.height(14.dp))
        SeCard {
            Row(
                Modifier.fillMaxWidth().tap { onOpen() },
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Filled.List, null, tint = AccentBlue, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(App.self.getString(R.string.mdl_ds_import), fontSize = 14.sp, fontWeight = FontWeight.Medium, color = TextPrimary)
                    Text(App.self.getString(R.string.mdl_ds_import_sub), fontSize = 11.sp, color = TextSecondary)
                }
                Text("›", fontSize = 18.sp, color = TextSecondary)
            }
        }
    }
} //DeepSeek 导入入口

/** 导入弹窗：教程三步 + 链接输入 + 本地文件兜底 */
@Composable
fun DeepSeekImportDialog(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var url by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var step by remember { mutableStateOf("") }
    var result by remember { mutableStateOf("") }
    //关掉「C 端」后缀时的提示：2 秒后自动收起
    var suffixTip by remember { mutableStateOf(false) }
    LaunchedEffect(suffixTip) {
        if (suffixTip) {
            delay(2000)
            suffixTip = false
        }
    } //提示倒计时

    /** 导入一个已落地的 zip（下载完或用户自己选的） */
    fun startZip(f: File) {
        busy = true
        result = ""
        scope.launch {
            val r = withContext(Dispatchers.IO) {
                DeepSeekImport.importZip(f, Workspace.path()) { s ->
                    //回调在 IO 线程，写状态要切回主线程
                    scope.launch { step = s }
                }
            }
            busy = false
            step = ""
            result = if (r.err != null) {
                App.self.getString(R.string.mdl_ds_fail) + r.err
            } else {
                App.self.getString(R.string.mdl_ds_count, r.sessions, r.msgs, r.files)
            }
            if (r.err == null) Agent.refreshSessions()
        }
    } //导入本地 zip

    /** 下载后导入；链接带签名，过期就只能重新从 DeepSeek 导出 */
    fun startUrl() {
        if (url.isBlank()) {
            result = App.self.getString(R.string.mdl_ds_need_url)
            return
        }
        busy = true
        result = ""
        scope.launch {
            val f = File(ctx.cacheDir, "ds_export.zip")
            val err = withContext(Dispatchers.IO) {
                DeepSeekImport.download(url, f) { got, total ->
                    val pct = if (total > 0) " ${got * 100 / total}%" else ""
                    val mb = String.format("%.1f", got / 1048576.0)
                    scope.launch { step = App.self.getString(R.string.mdl_ds_progress, mb, pct) }
                }
            }
            if (err != null) {
                busy = false
                step = ""
                result = App.self.getString(R.string.mdl_dl_fail) + err
                return@launch
            }
            step = App.self.getString(R.string.mdl_ds_parsing)
            startZip(f)
        }
    } //下载并导入

    val pickZip = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri == null) return@rememberLauncherForActivityResult
        val f = File(ctx.cacheDir, "ds_export_local.zip")
        val ok = runCatching {
            ctx.contentResolver.openInputStream(uri)?.use { ins -> f.outputStream().use { ins.copyTo(it) } } != null
        }.getOrDefault(false)
        if (ok) startZip(f) else result = App.self.getString(R.string.mdl_ds_no_file)
    }

    ScrimCard(onDismiss = { if (!busy) onClose() }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState())) {
            //标题行：右边挂矢量关闭图标，关掉弹窗不必滚到底部找文字
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Filled.List, null, tint = AccentBlue, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    App.self.getString(R.string.mdl_ds_title),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    Modifier
                        .size(26.dp)
                        .liquidBg(CircleShape, tint = SurfaceMuted)
                        .tap { if (!busy) onClose() },
                    contentAlignment = Alignment.Center
                ) { IcClose(TextSecondary, side = 11.dp) }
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
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(6.dp))
            Field(
                label = "",
                value = url,
                onValueChange = { url = it },
                placeholder = App.self.getString(R.string.mdl_ds_url_ph),
                singleLine = false,
                minLines = 2
            )
            Spacer(Modifier.height(8.dp))
            //C 端后缀开关：默认开；关掉时提示来源会混在一起，2 秒后自动收起
            CapSwitch(
                App.self.getString(R.string.mdl_ds_csuffix),
                if (Cfg.importSuffix) App.self.getString(R.string.mdl_ds_suffix_on)
                else App.self.getString(R.string.mdl_ds_suffix_off),
                Cfg.importSuffix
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .liquidBg(RoundedCornerShape(9.dp), tint = DangerRedSoft)
                        .padding(8.dp)
                )
            }
            Spacer(Modifier.height(10.dp))
            if (step.isNotBlank()) {
                Text(step, fontSize = 11.sp, color = AccentBlue, modifier = Modifier.padding(bottom = 8.dp))
            }
            if (result.isNotBlank()) {
                Text(
                    result,
                    fontSize = 11.sp,
                    color = if (result.startsWith(App.self.getString(R.string.mdl_ds_done))) OkGreen else TextSecondary,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Row {
                GhostButton(if (busy) App.self.getString(R.string.mdl_busy) else App.self.getString(R.string.mdl_ds_start), modifier = Modifier.height(38.dp)) {
                    if (!busy) startUrl()
                }
                Spacer(Modifier.width(8.dp))
                GhostButton(App.self.getString(R.string.mdl_ds_pick_zip), modifier = Modifier.height(38.dp)) {
                    if (!busy) runCatching { pickZip.launch(arrayOf("*" + "/" + "*")) }
                }
            }
        }
    }
} //导入弹窗