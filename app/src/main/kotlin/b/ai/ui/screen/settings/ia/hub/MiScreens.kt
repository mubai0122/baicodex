/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:23
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.ia.hub

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.native.security.MiCrypto
import b.ai.net.mi.MiAuth
import b.ai.net.mi.MiConf
import b.ai.net.mi.cloud.MiHome
import b.ai.net.mi.cloud.MiStore
import b.ai.ui.glass.fx.GlassPerf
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
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.ChoiceRow
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.SelectField
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.miHubSec() {
    item {
        SeLinkCard(seChildren("ext_mi")) {
            GlassPerf.switched()
            SeNav.push(it)
        }
    }
    miStatusSec()
}

internal fun LazyListScope.miStatusSec() {
    item {
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_6f1c8d30), stringResource(R.string.tx_b736eacc), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_6f1c8d30))
        SeCard {
            val cryptoOk = remember { MiCrypto.selfTest() }
            val clientId = remember { runCatching { MiConf.load().clientId }.getOrDefault("") }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.tx_f182d08f),
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        if (cryptoOk) stringResource(R.string.tx_c15c91c7)
                        else stringResource(R.string.tx_2b822c64),
                        fontSize = 11.sp,
                        color = if (cryptoOk) OkGreen else DangerRed,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        stringResource(R.string.tx_473954cb),
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        if (clientId.isBlank()) stringResource(R.string.tx_07fa5f00)
                        else
                            stringResource(R.string.tx_59e9353c) +
                                clientId.take(4) +
                                stringResource(R.string.tx_a1451e0f) +
                                clientId.length +
                                App.self.getString(R.string.ia_mi_places),
                        fontSize = 11.sp,
                        color = if (clientId.isBlank()) DangerRed else OkGreen,
                    )
                }
            }
        }
    }
}

fun LazyListScope.miLoginSec() {
    item {
        SectionTitle(stringResource(R.string.tx_31ddf4f1), stringResource(R.string.tx_99bdc9ec), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_31ddf4f1))
        val ctx = LocalContext.current
        val scope = rememberCoroutineScope()
        var logged by remember { mutableStateOf(MiAuth.logged()) }
        var code by remember { mutableStateOf("") }
        var busy by remember { mutableStateOf(false) }
        var msg by remember { mutableStateOf("") }
        val cid = remember { MiConf.clientId() }
        val redirect = remember { MiConf.redirect() }
        SeCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        if (logged) stringResource(R.string.tx_0b5961c7)
                        else stringResource(R.string.tx_63e85df1),
                        fontSize = 14.sp,
                        color = TextPrimary,
                    )
                    Text(
                        if (cid.isEmpty()) stringResource(R.string.tx_5ee6e604)
                        else stringResource(R.string.tx_69dcc11d) + redirect,
                        fontSize = 11.sp,
                        color = if (cid.isEmpty()) DangerRed else TextSecondary,
                    )
                }
            }
            Spacer(Modifier.height(10.dp))

            GhostButton(stringResource(R.string.tx_f7552158), modifier = Modifier.height(38.dp)) {
                val url = MiAuth.authUrl()
                if (url.isEmpty()) {
                    msg = App.self.getString(R.string.ia_mi_no_client)
                } else {
                    val ok = runCatching {
                        ctx.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    }
                        .isSuccess
                    msg =
                        if (ok) b.ai.App.self.getString(R.string.tx_8c8c9140)
                        else b.ai.App.self.getString(R.string.tx_20c5f916)
                }
            }
            Spacer(Modifier.height(8.dp))
            Field(
                label = stringResource(R.string.tx_479c40df),
                value = code,
                onValueChange = { code = it },
                placeholder = stringResource(R.string.tx_2e3dda27),
                secret = false,
            )
            Spacer(Modifier.height(8.dp))
            GhostButton(
                if (busy) stringResource(R.string.tx_0f7d8564)
                else stringResource(R.string.tx_e2df88e7),
                modifier = Modifier.height(38.dp),
            ) {
                if (busy) return@GhostButton
                val c = code.trim()
                if (c.isEmpty()) {
                    msg = App.self.getString(R.string.ia_mi_need_code)
                    return@GhostButton
                }
                busy = true
                scope.launch {
                    val t = withContext(Dispatchers.IO) { MiAuth.login(c) }
                    busy = false
                    logged = MiAuth.logged()
                    msg =
                        if (t != null) b.ai.App.self.getString(R.string.tx_792b0724)
                        else b.ai.App.self.getString(R.string.tx_9aaf0ba9)
                    if (t != null) code = ""
                }
            }
            if (logged) {
                Spacer(Modifier.height(8.dp))
                GhostButton(
                    stringResource(R.string.tx_44efd179),
                    modifier = Modifier.height(38.dp),
                ) {
                    MiAuth.logout()
                    logged = false
                    msg = App.self.getString(R.string.ia_mi_signed_out)
                }
            }
            if (msg.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    msg,
                    fontSize = 11.sp,
                    color =
                        if (logged || msg.startsWith(App.self.getString(R.string.ia_mi_signed_in)))
                            OkGreen
                        else TextSecondary,
                )
            }
        }
    }
}

fun LazyListScope.miDevSec() {
    item { MiDevBody() }
}

@Composable
internal fun MiDevBody() {
    var tick by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf("") }
    var msg by remember { mutableStateOf("") }
    var sel by remember { mutableStateOf("") }
    var siid by remember { mutableStateOf("2") }
    var piid by remember { mutableStateOf("1") }
    var valueText by remember { mutableStateOf("") }
    var readText by remember { mutableStateOf("") }
    var mDid by remember { mutableStateOf("") }
    var mIp by remember { mutableStateOf("") }
    var mTok by remember { mutableStateOf("") }
    var mName by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    val rows = remember(tick) { MiStore.load() }
    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.tx_d8c3355e), stringResource(R.string.tx_d8f4952f), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_d8c3355e))
        SeCard {
            if (rows.isEmpty()) {
                Text(stringResource(R.string.tx_f8f0ec92), fontSize = 12.sp, color = TextPrimary)
            } else {
                rows.forEachIndexed { i, r ->
                    if (i > 0) Spacer(Modifier.height(2.dp))
                    Row(
                        Modifier.fillMaxWidth()
                            .tap { sel = if (sel == r.did) "" else r.did }
                            .padding(vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                r.name.ifBlank {
                                    App.self.getString(R.string.ia_mi_device) + r.did
                                },
                                fontSize = 14.sp,
                                color = TextPrimary,
                            )
                            Text(
                                (r.model.ifBlank {
                                    App.self.getString(R.string.ia_mi_model_unknown)
                                }) +
                                    " · " +
                                    r.ip.ifBlank { App.self.getString(R.string.ia_mi_ip_unknown) } +
                                    " · " +
                                    if (r.online) stringResource(R.string.tx_68905cf3)
                                    else stringResource(R.string.tx_50d4a850),
                                fontSize = 10.sp,
                                color = TextSecondary,
                            )
                        }
                        Text(
                            if (MiStore.token(r.did).isEmpty()) stringResource(R.string.tx_a06cda21)
                            else stringResource(R.string.tx_3c10b78c),
                            fontSize = 10.sp,
                            color = if (MiStore.token(r.did).isEmpty()) DangerRed else OkGreen,
                        )
                    }
                }
            }
            Spacer(Modifier.height(10.dp))
            Row {
                GhostButton(
                    if (busy == "sync") stringResource(R.string.tx_c6a97bb0)
                    else stringResource(R.string.tx_12d11a6b),
                    modifier = Modifier.height(38.dp),
                ) {
                    if (busy.isNotEmpty()) return@GhostButton
                    busy = "sync"
                    scope.launch {
                        msg = withContext(Dispatchers.IO) { MiHome.sync() }
                        busy = ""
                        tick++
                    }
                }
                Spacer(Modifier.width(10.dp))
                GhostButton(
                    if (busy == "scan") stringResource(R.string.tx_68c15533)
                    else stringResource(R.string.tx_f32ae05c),
                    modifier = Modifier.height(38.dp),
                ) {
                    if (busy.isNotEmpty()) return@GhostButton
                    busy = "scan"
                    scope.launch {
                        val n = withContext(Dispatchers.IO) { MiHome.lanScan() }
                        msg = App.self.getString(R.string.ia_mi_lan_found, n)
                        busy = ""
                        tick++
                    }
                }
            }
            if (msg.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(msg, fontSize = 11.sp, color = TextSecondary)
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_63edd678), stringResource(R.string.tx_1cdd6eaf), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_63edd678))
        SeCard {
            Field(
                label = "did",
                value = mDid,
                onValueChange = { mDid = it },
                placeholder = stringResource(R.string.tx_86cd35c6),
            )
            Spacer(Modifier.height(6.dp))
            Field(
                label = "IP",
                value = mIp,
                onValueChange = { mIp = it },
                placeholder = "192.168.1.23",
            )
            Spacer(Modifier.height(6.dp))
            Field(
                label = "token",
                value = mTok,
                onValueChange = { mTok = it },
                placeholder = stringResource(R.string.tx_eeb83a34),
                secret = true,
            )
            Spacer(Modifier.height(6.dp))
            Field(
                label = stringResource(R.string.tx_02c2d3ce),
                value = mName,
                onValueChange = { mName = it },
                placeholder = stringResource(R.string.tx_448f42da),
            )
            Spacer(Modifier.height(8.dp))
            GhostButton(stringResource(R.string.tx_d82daace), modifier = Modifier.height(38.dp)) {
                val err = MiHome.addManual(mDid.trim(), mIp.trim(), mTok.trim(), mName.trim())
                msg = if (err.isEmpty()) b.ai.App.self.getString(R.string.tx_032fe963) else err
                if (err.isEmpty()) {
                    mDid = ""
                    mIp = ""
                    mTok = ""
                    mName = ""
                    tick++
                }
            }
        }

        if (sel.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            SectionTitle(
                stringResource(R.string.tx_50e84fc2),
                stringResource(R.string.tx_1aed6ccf) + sel,
                icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_50e84fc2),
            )
            SeCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Field(
                        label = "siid",
                        value = siid,
                        onValueChange = { siid = it },
                        placeholder = "2",
                    )
                    Spacer(Modifier.width(10.dp))
                    Field(
                        label = "piid",
                        value = piid,
                        onValueChange = { piid = it },
                        placeholder = "1",
                    )
                }
                Spacer(Modifier.height(8.dp))
                GhostButton(
                    stringResource(R.string.tx_a72a9ed7),
                    modifier = Modifier.height(38.dp),
                ) {
                    val s = siid.trim().toIntOrNull()
                    val p = piid.trim().toIntOrNull()
                    if (s == null || p == null) {
                        readText = App.self.getString(R.string.ia_mi_need_number)
                        return@GhostButton
                    }
                    scope.launch {
                        val v = withContext(Dispatchers.IO) { MiHome.read(sel, s, p) }
                        readText =
                            if (v == null) b.ai.App.self.getString(R.string.tx_f18fd725)
                            else App.self.getString(R.string.ia_mi_current_value, v)
                    }
                }
                if (readText.isNotEmpty()) {
                    Spacer(Modifier.height(6.dp))
                    Text(readText, fontSize = 11.sp, color = TextSecondary)
                }
                Spacer(Modifier.height(10.dp))
                Field(
                    label = stringResource(R.string.tx_b9fbdeb2),
                    value = valueText,
                    onValueChange = { valueText = it },
                    placeholder = "true / 30 / \"auto\"",
                )
                Spacer(Modifier.height(8.dp))
                GhostButton(
                    stringResource(R.string.tx_96f68a9d),
                    modifier = Modifier.height(38.dp),
                ) {
                    val s = siid.trim().toIntOrNull()
                    val p = piid.trim().toIntOrNull()
                    if (s == null || p == null) {
                        readText = App.self.getString(R.string.ia_mi_need_number)
                        return@GhostButton
                    }
                    val v: Any =
                        valueText.trim().toBooleanStrictOrNull()
                            ?: valueText.trim().toIntOrNull()
                            ?: valueText.trim()
                    scope.launch {
                        val err = withContext(Dispatchers.IO) { MiHome.write(sel, s, p, v) }
                        readText =
                            if (err == null) b.ai.App.self.getString(R.string.tx_728c67c3) else err
                    }
                }
            }
        }
    }
}

fun LazyListScope.miChSec() {
    item { MiChBody() }
}

@Composable
internal fun MiChBody() {
    var tick by remember { mutableStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf("") }
    val c = remember(tick) { MiConf.load() }
    var to by remember(tick) { mutableStateOf(c.timeoutMs.toString()) }
    val scope = rememberCoroutineScope()
    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.tx_ca160a43), stringResource(R.string.tx_ecb7e8a2), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_ca160a43))
        SeCard {
            SelectField(
                stringResource(R.string.tx_d3ce40d8),
                c.region,
                listOf("cn", "de", "sg", "us", "i2"),
                optionLabel = { it },
                isSelected = { c.region == it },
                onSelect = { r ->
                    msg =
                        MiConf.save(MiConf.Cfg(c.clientId, c.redirect, r, c.lanFirst, c.timeoutMs))
                    if (msg.isEmpty()) msg = App.self.getString(R.string.ia_mi_region_changed, r)
                    tick++
                },
            )
            Spacer(Modifier.height(8.dp))
            ChoiceRow(
                stringResource(R.string.tx_8190cc38),
                if (c.lanFirst) stringResource(R.string.tx_f745e83a)
                else stringResource(R.string.tx_84d198e1),
                c.lanFirst,
            ) {
                msg =
                    MiConf.save(
                        MiConf.Cfg(c.clientId, c.redirect, c.region, !c.lanFirst, c.timeoutMs),
                    )
                tick++
            }
            Spacer(Modifier.height(8.dp))
            Field(
                label = stringResource(R.string.tx_fbb1d2ab),
                value = to,
                onValueChange = { to = it },
                placeholder = "4000",
                secret = false,
            )
            Spacer(Modifier.height(8.dp))

            GhostButton(stringResource(R.string.tx_86d74002), modifier = Modifier.height(38.dp)) {
                val n = to.trim().toIntOrNull()
                msg =
                    if (n == null || n !in 1000..20000) {
                        App.self.getString(R.string.ia_mi_timeout_range)
                    } else {
                        MiConf.save(MiConf.Cfg(c.clientId, c.redirect, c.region, c.lanFirst, n))
                            .ifEmpty { App.self.getString(R.string.ia_mi_timeout_set, n) }
                    }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_fd4bef54), stringResource(R.string.tx_957dc19a), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_fd4bef54))
        SeCard {
            Text(
                App.self.getString(R.string.ia_mi_login_state) +
                    if (MiAuth.logged()) stringResource(R.string.tx_3c10b78c)
                    else stringResource(R.string.tx_2a2bf781),
                fontSize = 12.sp,
                color = if (MiAuth.logged()) OkGreen else DangerRed,
            )
            Spacer(Modifier.height(4.dp))
            Text(
                App.self.getString(R.string.ia_mi_identity) +
                    if (c.clientId.isEmpty()) stringResource(R.string.tx_cded648b)
                    else stringResource(R.string.tx_59e9353c) + c.clientId.take(4) + "…）",
                fontSize = 12.sp,
                color = if (c.clientId.isEmpty()) DangerRed else OkGreen,
            )
            Spacer(Modifier.height(10.dp))
            GhostButton(
                if (busy) stringResource(R.string.tx_5349b266)
                else stringResource(R.string.tx_a20ab061),
                modifier = Modifier.height(38.dp),
            ) {
                if (busy) return@GhostButton
                busy = true
                scope.launch {
                    msg = withContext(Dispatchers.IO) { MiHome.sync() }
                    busy = false
                }
            }
            if (msg.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(msg, fontSize = 11.sp, color = TextSecondary)
            }
        }
    }
}
