/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-24 22:12:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.user.gh

import android.annotation.SuppressLint
import android.graphics.Color as AColor
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import b.ai.App
import b.ai.R
import b.ai.net.api.github.GitHubLogin
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OkGreen
import b.ai.ui.theme.SurfaceWhite
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.GhostButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

object GhWeb {
    var open by mutableStateOf(false)
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun GhWebPage(onDone: () -> Unit, onClose: () -> Unit) {
    var msg by remember { mutableStateOf(App.self.getString(R.string.gh_web_auto_return)) }
    var ok by remember { mutableStateOf(false) }
    var finished by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (!finished) {
            delay(1200)
            val ck = runCatching {
                CookieManager.getInstance().getCookie("https://github.com")
            }
                .getOrNull()
                .orEmpty()
            if (ck.contains("user_session=")) {
                msg = App.self.getString(R.string.gh_web_got_cookie)
                val r = withContext(Dispatchers.IO) { GitHubLogin.adopt(ck) }
                r.onSuccess {
                        ok = true
                        finished = true
                        msg = App.self.getString(R.string.b5_signed_in_at, it)
                        delay(600)
                        onDone()
                    }
                    .onFailure {
                        msg = App.self.getString(R.string.gh_web_verify_fail) + it.message.orEmpty()
                        finished = true
                    }
            }
        }
    }

    Column(Modifier.fillMaxSize().background(SurfaceWhite)) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    App.self.getString(R.string.gh_web_title),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = TextPrimary,
                )
                Text(
                    App.self.getString(R.string.gh_web_sub),
                    fontSize = 10.sp,
                    color = TextSecondary,
                )
            }
            GhostButton(App.self.getString(R.string.ia_cancel)) { onClose() }
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { c ->
                    WebView(c).apply {
                        setBackgroundColor(AColor.WHITE)
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.setSupportMultipleWindows(false)
                        settings.userAgentString = settings.userAgentString + " Baicodex"
                        CookieManager.getInstance().setAcceptCookie(true)
                        CookieManager.getInstance().setAcceptThirdPartyCookies(this, true)
                        webChromeClient = WebChromeClient()
                        webViewClient =
                            object : WebViewClient() {
                                override fun onPageFinished(view: WebView?, url: String?) {
                                    super.onPageFinished(view, url)

                                    runCatching { CookieManager.getInstance().flush() }
                                }
                            }
                        loadUrl("https://github.com/login")
                    }
                },
            )
        }
        Text(
            msg,
            fontSize = 11.sp,
            color =
                when {
                    ok -> OkGreen
                    msg.startsWith(App.self.getString(R.string.gh_web_signed_in)) -> OkGreen
                    msg.contains(App.self.getString(R.string.gh_web_not)) ||
                        msg.contains(App.self.getString(R.string.b5_invalid)) ||
                        msg.contains(App.self.getString(R.string.b6_expired)) -> DangerRed
                    else -> TextSecondary
                },
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 8.dp),
        )
        Spacer(Modifier.height(2.dp))
    }
}
