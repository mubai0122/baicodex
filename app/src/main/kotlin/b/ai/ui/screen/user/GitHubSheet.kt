/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24 22:15:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * 本文件作用：GitHub 账号卡（替代原来走自有服务器的账号卡）。
 * 两条登录路径：① 应用内 WebView 登录，cookie 自动回写；② 外部浏览器登录，cookie 粘回来回写。
 * 全程不碰任何自有服务器，cookie 只进本机加密库。
 */

package b.ai.ui.screen.user

import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.net.api.github.GitHubLogin
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.BorderGray
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.AvatarView
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.IcInfo
import b.ai.ui.widget.Field
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.tap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.App
import b.ai.R

/** 账号弹窗状态：login 未登录引导 / edit 已登录管理，空串 = 全关；stamp 每次登录态变化 +1 */
object GhUi {
    var mode by mutableStateOf("")
    var stamp by mutableIntStateOf(0)
    // True while a cookie round trip is in flight; shells must not dismiss then
    var busy by mutableStateOf(false)
    fun open(m: String) { mode = m }
    fun close() { mode = "" }
    fun done() { mode = ""; stamp++ }
} //账号弹窗状态

/** 账号卡：由主界面弹窗层统一挂载 */
@Composable
fun GhDialogs() {
    if (GhUi.mode.isNotEmpty()) GhCard()
} //账号卡组

/** GitHub 头像：本地缓存文件，没图退回默认人形；stamp 变化时重取一次 */
@Composable
fun GhFace(side: Dp) {
    var path by remember(GhUi.stamp) { mutableStateOf("") }
    LaunchedEffect(GhUi.stamp) {
        path = withContext(Dispatchers.IO) { GitHubLogin.face() }
    }
    AvatarView(path, side)
} //GitHub 头像

/** Account card shell for the centred dialog host */
@Composable
private fun GhCard() {
    ScrimCard(onDismiss = { if (!GhUi.busy) GhUi.close() }) {
        GhCardBody(onClose = { GhUi.close() })
    }
} //账号卡外壳

/** Account card body shared by the centred dialog and the drawer popup */
@Composable
fun GhCardBody(onClose: () -> Unit) {
    val ctx = LocalContext.current
    var paste by remember { mutableStateOf("") }
    var tip by remember { mutableStateOf("") }
    var ok by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    // Privacy notice is hidden behind a small info badge instead of living inline
    var note by remember { mutableStateOf(false) }
    val user = GitHubLogin.user()
    val on = GitHubLogin.logged
    // Mirror the in-flight flag outwards so the host shell can refuse to dismiss mid request
    LaunchedEffect(busy) { GhUi.busy = busy }


    val scope = rememberCoroutineScope()

    /** 回写：网络校验放 IO，成功后关卡片并让头像重取 */
    fun adopt(raw: String) {
        val t = raw.trim()
        if (t.isEmpty()) {
            tip = App.self.getString(R.string.gh_need_cookie)
            ok = false
            return
        }
        if (busy) return
        busy = true
        scope.launch {
            //GitHubLogin.adopt 内部会请求一次 github.com 做身份校验，必须离开主线程
            val r = withContext(Dispatchers.IO) { GitHubLogin.adopt(t) }
            busy = false
            r.onSuccess { u ->
                ok = true
                tip = App.self.getString(R.string.gh_signed_in_at)
                paste = ""
                GhUi.done()
            }.onFailure {
                ok = false
                tip = it.message.orEmpty()
            }
        }
    } //回写

    Box {
        Column(Modifier.fillMaxWidth()) {
        // Title row: a small info badge carries the privacy notice, the cross closes the card
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(App.self.getString(R.string.gh_account), fontSize = 15.sp, color = TextPrimary)
            Spacer(Modifier.width(5.dp))
            Box(Modifier.size(16.dp).tap { note = !note }, contentAlignment = Alignment.Center) {
                IcInfo(TextSecondary, side = 14.dp)
            }
            Spacer(Modifier.weight(1f))
            Box(
                Modifier
                    .size(26.dp)
                    .liquidBg(CircleShape, tint = SurfaceWhite, veil = 0.3f, gate = 0.dp)
                    .tap(enabled = !busy) { onClose() },
                contentAlignment = Alignment.Center
            ) { IcClose(TextSecondary, side = 12.dp) }
        }
        Spacer(Modifier.height(10.dp))

        if (on) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                GhFace(44.dp)
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("@$user", fontSize = 14.sp, color = TextPrimary)
                    Text(App.self.getString(R.string.gh_signed_in_saved), fontSize = 10.sp, color = OkGreen)
                }
            }
            Spacer(Modifier.height(12.dp))
            Row {
                GhostButton(App.self.getString(R.string.gh_relogin), modifier = Modifier.height(38.dp)) {
                    GhUi.open("login")
                }
                Spacer(Modifier.width(10.dp))
                GhostButton(App.self.getString(R.string.gh_sign_out), modifier = Modifier.height(38.dp)) {
                    GitHubLogin.logout()
                    tip = App.self.getString(R.string.gh_signed_out)
                    ok = true
                    GhUi.done()
                }
            }
        } else {
            Text(App.self.getString(R.string.gh_step_inapp), fontSize = 11.sp, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            GhostButton(App.self.getString(R.string.gh_login_inapp), modifier = Modifier.height(38.dp)) {
                GhWeb.open = true
            }
            Spacer(Modifier.height(12.dp))
            Text(App.self.getString(R.string.gh_step_browser), fontSize = 11.sp, color = TextPrimary)
            Spacer(Modifier.height(6.dp))
            Row {
                GhostButton(App.self.getString(R.string.gh_open_browser), modifier = Modifier.height(38.dp)) {
                    runCatching {
                        ctx.startActivity(
                            Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/login"))
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                    tip = App.self.getString(R.string.gh_paste_hint)
                    ok = false
                }
                Spacer(Modifier.width(10.dp))
                GhostButton(App.self.getString(R.string.gh_paste), modifier = Modifier.height(38.dp)) {
                    val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    val t = cm?.primaryClip?.let { if (it.itemCount > 0) it.getItemAt(0).text?.toString() else null }
                    if (t.isNullOrBlank()) {
                        tip = App.self.getString(R.string.gh_clip_empty)
                        ok = false
                    } else {
                        paste = t
                        adopt(t)
                    }
                }
            }
            Field(
                label = "github.com cookie",
                value = paste,
                onValueChange = { paste = it },
                placeholder = "user_session=…; _gh_sess=…",
                secret = true,
                singleLine = false,
                minLines = 3,
                //封顶 5 行：整串 cookie 动辄十几行，不封顶会把下面的按钮顶出卡片
                maxLines = 5
            )
            Spacer(Modifier.height(8.dp))
            GhostButton(if (busy) App.self.getString(R.string.gh_verifying) else App.self.getString(R.string.b5_write_cookie), modifier = Modifier.height(38.dp)) {
                adopt(paste)
            }
            Text(
                App.self.getString(R.string.gh_cookie_note),
                fontSize = 10.sp,
                color = TextSecondary,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }

        if (tip.isNotBlank()) {
            Text(
                tip,
                fontSize = 11.sp,
                color = if (ok) OkGreen else DangerRed,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
            )
        }
        } //正文列
        // Notice bubble: a full size tap catcher closes it, the bubble itself swallows taps
        if (note) {
            Box(Modifier.matchParentSize().tap { note = false })
            Column(
                Modifier
                    .align(Alignment.TopStart)
                    .padding(top = 24.dp)
                    .widthIn(max = 260.dp)
                    .shadow(8.dp, RoundedCornerShape(10.dp))
                    .background(SurfaceWhite, RoundedCornerShape(10.dp))
                    .border(1.dp, BorderGray, RoundedCornerShape(10.dp))
                    .tap { }
                    .padding(10.dp)
            ) {
                Text(
                    App.self.getString(R.string.gh_privacy_note),
                    fontSize = 10.sp,
                    color = TextSecondary
                )
            }
        } //说明气泡
    }
} //账号卡正文