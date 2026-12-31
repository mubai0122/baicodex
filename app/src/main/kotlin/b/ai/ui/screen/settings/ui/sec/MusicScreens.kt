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

package b.ai.ui.screen.settings.ui.sec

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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.media.music.MusicCfg
import b.ai.net.music.NeteaseLogin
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
import b.ai.ui.screen.settings.model.card.prov.*
import b.ai.ui.screen.settings.model.card.sec.*
import b.ai.ui.screen.settings.model.local.*
import b.ai.ui.screen.settings.model.local.dlg.*
import b.ai.ui.screen.settings.model.setup.*
import b.ai.ui.screen.settings.model.setup.pick.*
import b.ai.ui.screen.settings.perm.*
import b.ai.ui.screen.settings.perm.a11y.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.ChoiceRow
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.set.SeSwitch
import b.ai.ui.widget.base.set.SeSwitchDefaults
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

fun LazyListScope.musicSec() {
    item { MusicBody() }
}

@Composable
internal fun MusicBody() {
    var tick by remember { mutableStateOf(0) }
    var msg by remember { mutableStateOf("") }
    var drafts by remember { mutableStateOf(mapOf<String, String>()) }
    val scope = rememberCoroutineScope()
    val c = remember(tick) { MusicCfg.load() }
    val size = remember(tick) { MusicCfg.cacheSize() }
    Column(Modifier.fillMaxWidth()) {
        SectionTitle(stringResource(R.string.tx_f98a8254), stringResource(R.string.tx_f7ba9c52), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_f98a8254))
        SeCard {
            c.order.forEachIndexed { i, id ->
                if (i > 0) Spacer(Modifier.height(2.dp))
                val name = MusicCfg.PLATS[id] ?: id
                val hasCookie = MusicCfg.cookie(id).isNotEmpty()
                Row(
                    Modifier.fillMaxWidth().padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val haptic = switchHaptic()
                    Column(Modifier.weight(1f)) {
                        Text("$i. $name", fontSize = 14.sp, color = TextPrimary)
                        Text(
                            (if (c.on[id] == true) stringResource(R.string.tx_53ace430)
                            else stringResource(R.string.tx_69b0f684)) +
                                " · " +
                                if (hasCookie) stringResource(R.string.tx_0b5961c7)
                                else stringResource(R.string.tx_63e85df1),
                            fontSize = 10.sp,
                            color = if (hasCookie) OkGreen else TextSecondary,
                        )
                    }
                    if (i > 0) {
                        GhostButton(
                            stringResource(R.string.tx_315eacd1),
                            modifier = Modifier.height(32.dp).width(64.dp),
                        ) {
                            val err = MusicCfg.moveUp(id)
                            msg =
                                if (err.isEmpty()) App.self.getString(R.string.b5_moved_up, name)
                                else err
                            tick++
                        }
                        Spacer(Modifier.width(8.dp))
                    }
                    SeSwitch(
                        checked = c.on[id] == true,
                        onCheckedChange = { on ->
                            haptic()
                            val next = LinkedHashMap(c.on)
                            next[id] = on
                            val err = MusicCfg.save(MusicCfg.Cfg(c.order, next, c.quality))
                            msg =
                                if (err.isEmpty())
                                    App.self.getString(
                                        if (on) R.string.b6_enabled_named
                                        else R.string.b6_disabled_named,
                                        name,
                                    )
                                else err
                            tick++
                        },
                        colors = SeSwitchDefaults.colors(checkedTrackColor = AccentBlue),
                    )
                }
            }
            if (msg.isNotEmpty()) {
                Spacer(Modifier.height(6.dp))
                Text(
                    msg,
                    fontSize = 11.sp,
                    color =
                        if (
                            msg.startsWith(App.self.getString(R.string.b6_done_prefix)) ||
                                msg.contains(stringResource(R.string.tx_330363df))
                        )
                            OkGreen
                        else DangerRed,
                )
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_5d92b9b7), stringResource(R.string.tx_db28b874), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_5d92b9b7))
        SeCard {
            MusicCfg.QUALITIES.forEachIndexed { i, q ->
                if (i > 0) Spacer(Modifier.height(4.dp))
                ChoiceRow(q, null, c.quality == q) {
                    val err = MusicCfg.save(MusicCfg.Cfg(c.order, c.on, q))
                    msg =
                        if (err.isEmpty()) App.self.getString(R.string.b5_quality_switched, q)
                        else err
                    tick++
                }
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_e80c310e), stringResource(R.string.tx_56417f31), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_e80c310e))
        SeCard {
            Text(MusicCfg.cacheDir().absolutePath, fontSize = 11.sp, color = TextPrimary)
            Spacer(Modifier.height(4.dp))
            Text(
                stringResource(R.string.tx_bc64a057) + MusicCfg.sizeText(size),
                fontSize = 11.sp,
                color = TextSecondary,
            )
            Spacer(Modifier.height(8.dp))
            GhostButton(stringResource(R.string.tx_79e1bb3f), modifier = Modifier.height(38.dp)) {
                val freed = MusicCfg.clearCache()
                msg = App.self.getString(R.string.b5_cleared) + MusicCfg.sizeText(freed)
                tick++
            }
        }
        Spacer(Modifier.height(14.dp))
        SectionTitle(stringResource(R.string.tx_12eb255e), stringResource(R.string.tx_f4c9c9c5), icon = seSecIconOn(Cfg.seNewPrefix, R.string.tx_12eb255e))
        MusicCfg.PLATS.forEach { (id, name) ->
            run {
                Spacer(Modifier.height(10.dp))
                SeCard {
                    Text(name, fontSize = 14.sp, color = TextPrimary)
                    val has = MusicCfg.cookie(id).isNotEmpty()
                    Text(
                        if (has)
                            stringResource(R.string.tx_b26eb8c0) +
                                MusicCfg.cookie(id).length +
                                App.self.getString(R.string.b5_chars_close)
                        else stringResource(R.string.tx_c46e3a43),
                        fontSize = 10.sp,
                        color = if (has) OkGreen else TextSecondary,
                    )
                    if (id == "netease") {

                        Field(
                            label = stringResource(R.string.tx_8098e2b4),
                            value = drafts["${id}_phone"].orEmpty(),
                            onValueChange = { drafts = drafts + ("${id}_phone" to it) },
                            placeholder = "13xxxxxxxxx",
                        )
                        Field(
                            label = stringResource(R.string.tx_eb76c062),
                            value = drafts["${id}_code"].orEmpty(),
                            onValueChange = { drafts = drafts + ("${id}_code" to it) },
                            placeholder = stringResource(R.string.tx_a87595f9),
                        )
                        Spacer(Modifier.height(8.dp))
                        Row {
                            GhostButton(
                                stringResource(R.string.tx_d5bd674d),
                                modifier = Modifier.height(38.dp),
                            ) {
                                val ph = drafts["${id}_phone"].orEmpty()
                                msg = App.self.getString(R.string.b5_sending_code)
                                scope.launch {
                                    val r =
                                        withContext(Dispatchers.IO) { NeteaseLogin.sendCaptcha(ph) }
                                    msg =
                                        if (r.isEmpty())
                                            b.ai.App.self.getString(R.string.tx_a1122f98)
                                        else r
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            GhostButton(
                                stringResource(R.string.tx_402d19e5),
                                modifier = Modifier.height(38.dp),
                            ) {
                                val ph = drafts["${id}_phone"].orEmpty()
                                val cd = drafts["${id}_code"].orEmpty()
                                msg = App.self.getString(R.string.b5_logging_in)
                                scope.launch {
                                    val r =
                                        withContext(Dispatchers.IO) {
                                            NeteaseLogin.loginByCaptcha(ph, cd)
                                        }
                                    if (r.startsWith(App.self.getString(R.string.b5_login_ok)))
                                        drafts = drafts + ("${id}_code" to "")
                                    msg = r
                                    tick++
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            GhostButton(
                                stringResource(R.string.tx_c46cea79),
                                modifier = Modifier.height(38.dp),
                            ) {
                                msg = App.self.getString(R.string.b5_checking_account)
                                scope.launch {
                                    msg = withContext(Dispatchers.IO) { NeteaseLogin.me() }
                                }
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                    }
                    Spacer(Modifier.height(6.dp))
                    Field(
                        label = "$name cookie",
                        value = drafts[id].orEmpty(),
                        onValueChange = { drafts = drafts + (id to it) },
                        placeholder = "MUSIC_U=…; __csrf=…",
                        secret = true,
                    )
                    Spacer(Modifier.height(8.dp))
                    Row {
                        GhostButton(
                            stringResource(R.string.tx_be5fbbe3),
                            modifier = Modifier.height(38.dp),
                        ) {
                            val err = MusicCfg.setCookie(id, drafts[id].orEmpty())
                            msg =
                                if (err.isEmpty())
                                    App.self.getString(R.string.b5_cookie_saved, name)
                                else err
                            if (err.isEmpty()) drafts = drafts + (id to "")
                            tick++
                        }
                        Spacer(Modifier.width(10.dp))
                        GhostButton(
                            stringResource(R.string.tx_4403fca0),
                            modifier = Modifier.height(38.dp),
                        ) {
                            MusicCfg.clearCookie(id)
                            msg = App.self.getString(R.string.b5_cookie_cleared, name)
                            tick++
                        }
                    }
                }
            }
        }
    }
}
