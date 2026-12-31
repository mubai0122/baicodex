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

package b.ai.ui.screen.user

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.core.data.profile.Profiles
import b.ai.net.vbai.VbaiAuth
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.IcClose
import b.ai.ui.widget.base.PrimaryButton
import b.ai.ui.widget.base.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private fun tx(id: Int, vararg args: Any): String =
    try {
        b.ai.App.self.getString(id, *args)
    } catch (e: Exception) {
        ""
    }

object VbaiUi {
    var open by mutableStateOf(false)

    fun show() {
        VbaiAuth.sync()
        open = true
    }

    fun close() {

        VbaiAuth.cancel()
        open = false
    }
}

@Composable
fun VbaiDialogs() {
    if (VbaiUi.open) VbaiCard()
}

@Composable
private fun VbaiCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tip by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    var copied by remember { mutableStateOf(false) }
    val on = VbaiAuth.logged
    val busy = VbaiAuth.busy

    ScrimCard(onDismiss = { if (!busy) VbaiUi.close() }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tx(R.string.vb_title), fontSize = 15.sp, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(26.dp)
                    .liquidBg(CircleShape, tint = SurfaceWhite, veil = 0.3f, gate = 0.dp)
                    .tap { VbaiUi.close() },
                contentAlignment = Alignment.Center,
            ) {
                IcClose(TextSecondary, side = 12.dp)
            }
        }
        Text(
            tx(R.string.vb_sub),
            fontSize = 10.sp,
            color = TextSecondary,
            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
        )
        Spacer(Modifier.height(10.dp))

        if (on) {

            Text(
                VbaiAuth.user.ifBlank { tx(R.string.vb_logged) },
                fontSize = 14.sp,
                color = TextPrimary,
            )
            Text(
                buildString {
                    append(tx(R.string.vb_authorized))
                    if (VbaiAuth.plan.isNotBlank())
                        append(" · ").append(tx(R.string.vb_plan, VbaiAuth.plan))
                    if (VbaiAuth.balance.isNotBlank())
                        append(" · ").append(tx(R.string.vb_balance, VbaiAuth.balance))
                },
                fontSize = 10.sp,
                color = OkGreen,
                modifier = Modifier.padding(top = 2.dp),
            )
            if (VbaiAuth.masked.isNotBlank()) {
                Text(
                    tx(R.string.vb_key, VbaiAuth.masked),
                    fontSize = 10.sp,
                    color = TextSecondary,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            GhostButton(tx(R.string.vb_fill_model), modifier = Modifier.height(38.dp)) {
                ok = VbaiAuth.fillModel()
                tip = if (ok) tx(R.string.vb_filled, VbaiAuth.base()) else tx(R.string.vb_no_key)
            }
            Spacer(Modifier.height(8.dp))
            Row {
                GhostButton(tx(R.string.vb_relogin), modifier = Modifier.height(38.dp)) {
                    scope.launch { withContext(Dispatchers.IO) { startLogin() } }
                }
                Spacer(Modifier.width(10.dp))
                GhostButton(tx(R.string.vb_logout), modifier = Modifier.height(38.dp)) {
                    VbaiAuth.logout()
                    ok = true
                    tip = tx(R.string.vb_logout_done)
                }
            }
        } else if (busy || VbaiAuth.stage == "wait") {

            Text(
                VbaiAuth.msg,
                fontSize = 11.sp,
                color = TextPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                tx(R.string.vb_code_left, VbaiAuth.left),
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.padding(top = 4.dp),
            )
            Spacer(Modifier.height(10.dp))
            Row {
                GhostButton(tx(R.string.vb_reopen), modifier = Modifier.height(38.dp)) {
                    reopen(ctx)
                }
                Spacer(Modifier.width(10.dp))
                GhostButton(tx(R.string.vb_copy_code), modifier = Modifier.height(38.dp)) {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    cm?.setPrimaryClip(
                        android.content.ClipData.newPlainText("vbai", VbaiAuth.verify),
                    )
                    copied = true
                }
            }
            Spacer(Modifier.height(8.dp))
            GhostButton(tx(R.string.vb_cancel), modifier = Modifier.height(38.dp)) {
                VbaiUi.close()
            }
            if (copied) {
                Text(
                    tx(R.string.vb_copied),
                    fontSize = 10.sp,
                    color = OkGreen,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
        } else {

            Text(tx(R.string.vb_step1), fontSize = 11.sp, color = TextPrimary)
            Text(tx(R.string.vb_step2), fontSize = 11.sp, color = TextPrimary)
            Text(tx(R.string.vb_step3), fontSize = 11.sp, color = TextPrimary)
            Spacer(Modifier.height(10.dp))
            GhostButton(tx(R.string.vb_start), modifier = Modifier.height(38.dp)) {
                scope.launch { withContext(Dispatchers.IO) { startLogin() } }
            }
            Text(
                tx(R.string.vb_note),
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }

        if (tip.isNotBlank()) {
            Text(
                tip,
                fontSize = 11.sp,
                color = if (ok) OkGreen else DangerRed,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

private suspend fun startLogin() {
    val got = VbaiAuth.login()
    if (!got && VbaiAuth.stage == "expired") {}
}

private fun reopen(ctx: Context) {
    val u = VbaiAuth.verify
    if (u.isBlank()) return
    runCatching {
        ctx.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse(u)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

@Composable
fun VbaiInlineFill(onFill: (key: String, base: String) -> Unit) {
    val scope = rememberCoroutineScope()
    var tip by remember { mutableStateOf("") }
    val on = VbaiAuth.logged
    val busy = VbaiAuth.busy

    Column(
        Modifier.fillMaxWidth()
            .padding(top = 12.dp)
            .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted, veil = 0.3f, gate = 0.dp)
            .padding(horizontal = 12.dp, vertical = 10.dp),
    ) {
        Text(
            if (on) tx(R.string.vb_inline_on) else tx(R.string.vb_inline_login),
            fontSize = 13.sp,
            color = TextPrimary,
        )
        Text(
            when {
                busy -> VbaiAuth.msg.ifBlank { tx(R.string.vb_logging) }
                on ->
                    buildString {
                        append(VbaiAuth.user.ifBlank { tx(R.string.vb_authorized) })
                        if (VbaiAuth.plan.isNotBlank()) append(" · ").append(VbaiAuth.plan)
                        if (VbaiAuth.masked.isNotBlank()) append(" · ").append(VbaiAuth.masked)
                    }
                else -> tx(R.string.vb_inline_hint)
            },
            fontSize = 10.sp,
            color = if (on && !busy) OkGreen else TextSecondary,
            modifier = Modifier.fillMaxWidth().padding(top = 2.dp),
        )
        Spacer(Modifier.height(8.dp))
        Row {
            if (on) {
                GhostButton(tx(R.string.vb_fill_key), modifier = Modifier.height(34.dp)) {
                    val k = VbaiAuth.key()
                    if (k.isBlank()) {
                        tip = tx(R.string.vb_no_key)
                    } else {
                        onFill(k, VbaiAuth.base())
                        tip = tx(R.string.vb_filled_key)
                    }
                }
                Spacer(Modifier.width(10.dp))
            }
            GhostButton(
                if (busy) tx(R.string.vb_cancel_login)
                else if (on) tx(R.string.vb_relogin) else tx(R.string.vb_oneclick),
                modifier = Modifier.height(34.dp),
            ) {
                if (busy) {
                    VbaiAuth.cancel()
                } else {
                    scope.launch {
                        tip = ""

                        withContext(Dispatchers.IO) { VbaiAuth.login() }
                        tip = if (VbaiAuth.logged) tx(R.string.vb_login_ok) else VbaiAuth.msg
                    }
                }
            }
        }
        if (tip.isNotBlank()) {
            Text(
                tip,
                fontSize = 10.sp,
                color = if (VbaiAuth.logged) OkGreen else DangerRed,
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
            )
        }
    }
}

object VbaiIntro {
    var ask by mutableStateOf(false)
}

@Composable
fun VbaiAskCard(onYes: () -> Unit, onNo: () -> Unit) {
    ScrimCard(onDismiss = onNo) {
        Text(tx(R.string.vb_ask_title), fontSize = 15.sp, color = TextPrimary)
        Text(
            tx(R.string.vb_ask_body),
            fontSize = 11.sp,
            color = TextSecondary,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
        )
        Spacer(Modifier.height(14.dp))
        Row(Modifier.fillMaxWidth()) {
            GhostButton(tx(R.string.vb_ask_no), modifier = Modifier.weight(1f).height(40.dp)) {
                onNo()
            }
            Spacer(Modifier.width(10.dp))
            PrimaryButton(tx(R.string.vb_ask_yes), modifier = Modifier.weight(1f).height(40.dp)) {
                onYes()
            }
        }
    }
}

@Composable
fun VbaiIntroCard(onDone: ((String, String) -> Unit)? = null, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var tip by remember { mutableStateOf("") }
    var got by remember { mutableStateOf(false) }
    val busy = VbaiAuth.busy
    val on = VbaiAuth.logged || got

    ScrimCard(onDismiss = { if (!busy) onClose() }) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(tx(R.string.vb_name), fontSize = 16.sp, color = TextPrimary)
            Spacer(Modifier.weight(1f))
            Box(
                Modifier.size(26.dp)
                    .liquidBg(CircleShape, tint = SurfaceWhite, veil = 0.3f, gate = 0.dp)
                    .tap { if (!busy) onClose() },
                contentAlignment = Alignment.Center,
            ) {
                IcClose(TextSecondary, side = 12.dp)
            }
        }
        Spacer(Modifier.height(8.dp))

        Text(
            tx(R.string.vb_intro_1),
            fontSize = 11.sp,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Text(
            tx(R.string.vb_intro_2),
            fontSize = 11.sp,
            color = TextPrimary,
            modifier = Modifier.padding(bottom = 4.dp),
        )
        Text(tx(R.string.vb_intro_3), fontSize = 11.sp, color = TextPrimary)
        Spacer(Modifier.height(10.dp))
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted, veil = 0.3f, gate = 0.dp)
                .padding(horizontal = 10.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(tx(R.string.vb_cur_key), fontSize = 10.sp, color = TextSecondary)
                Text(
                    if (on) VbaiAuth.masked.ifBlank { tx(R.string.vb_logged) }
                    else tx(R.string.vb_not_login),
                    fontSize = 11.sp,
                    color = if (on) OkGreen else TextSecondary,
                )
            }
            Text(
                VbaiAuth.base(),
                fontSize = 9.sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        Spacer(Modifier.height(12.dp))
        PrimaryButton(
            if (busy) tx(R.string.vb_cancel_login)
            else if (on) tx(R.string.vb_go) else tx(R.string.vb_login_btn),
            modifier = Modifier.fillMaxWidth().height(42.dp),
        ) {
            when {
                busy -> VbaiAuth.cancel()

                on -> {
                    val k = VbaiAuth.key()
                    if (k.isBlank()) {
                        tip = tx(R.string.vb_no_key)
                    } else {
                        onDone?.invoke(k, VbaiAuth.base())
                    }
                }
                else ->
                    scope.launch {
                        tip = ""
                        withContext(Dispatchers.IO) { VbaiAuth.login() }
                        if (VbaiAuth.logged) {
                            got = true
                            tip = tx(R.string.vb_ok)
                            onDone?.invoke(VbaiAuth.key(), VbaiAuth.base())
                        } else {
                            tip = VbaiAuth.msg
                        }
                    }
            }
        }
        Spacer(Modifier.height(8.dp))
        GhostButton(tx(R.string.vb_open_site), modifier = Modifier.fillMaxWidth().height(40.dp)) {
            runCatching {
                ctx.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(VbaiAuth.SITE))
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
                .onFailure { tip = tx(R.string.vb_no_browser) }
        }
        if (tip.isNotBlank() || busy) {
            Text(
                tip.ifBlank { VbaiAuth.msg },
                fontSize = 10.sp,
                color = if (got) OkGreen else TextSecondary,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        }
    }
}

fun vbaiWriteProfile(): String {
    val k = VbaiAuth.key()
    if (k.isBlank()) return ""
    val base = VbaiAuth.base()
    val cur = Profiles.selected
    val blank = cur != null && cur.apiKey.isBlank() && cur.model.isBlank() && cur.baseUrl.isBlank()
    Profiles.capture()
    val id = if (blank) cur!!.id else Profiles.add()
    val p = Profiles.byId(id) ?: return ""
    val name = App.self.getString(R.string.b4_vbai_official)
    Profiles.upsert(p.copy(providerId = "vbai", name = name, custom = true, baseUrl = base))
    Cfg.setProfileKey(id, k)
    Profiles.select(id)
    return name
}
