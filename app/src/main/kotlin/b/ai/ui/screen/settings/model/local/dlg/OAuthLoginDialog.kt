/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Login sheet for the subscription vendors.
 *
 * Android cannot accept the loopback callback the desktop CLIs register, so the flow is the copy
 * paste one: the sheet hands out the authorize url, the user signs in inside the system browser
 * and pastes the address the browser ends up on. The code exchange runs off the main thread and
 * the resulting tokens go straight into the secret vault.
 */

package b.ai.ui.screen.settings.model.local.dlg

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.model.oauth.OAuthSession
import b.ai.core.model.oauth.OAuthVendors
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.TextPrimary
import b.ai.ui.widget.base.Field
import b.ai.ui.widget.base.GhostButton
import b.ai.ui.widget.base.PrimaryButton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import b.ai.ui.screen.settings.model.setup.DialogHead

@Composable
internal fun OAuthLoginDialog(
    vendorId: String,
    onDone: (String) -> Unit,
    onClose: () -> Unit,
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val vendor = remember(vendorId) { OAuthVendors.byId(vendorId) }
        ?: return
    // One attempt per dialog, so the verifier and state stay stable across recompositions
    val attempt = remember(vendorId) { OAuthSession.start(vendor) }
    var pasted by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var err by remember { mutableStateOf<String?>(null) }
    var logged by remember(vendorId) { mutableStateOf(OAuthSession.load(vendorId) != null) }

    ScrimCard(onDismiss = onClose) {
        DialogHead(vendor.label, onClose)
        Spacer(Modifier.height(10.dp))
        Text(
            stringResource(R.string.oa_step1, vendor.label),
            fontSize = 12.sp,
            color = TextPrimary,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            PrimaryButton(
                stringResource(R.string.oa_open),
                modifier = Modifier.weight(1f),
            ) {
                openBrowser(ctx, attempt.url)
            }
            GhostButton(stringResource(R.string.oa_copy), Modifier.weight(1f)) {
                copyText(ctx, attempt.url)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.oa_step2),
            fontSize = 12.sp,
            color = TextPrimary,
            lineHeight = 18.sp,
        )
        Field(
            stringResource(R.string.oa_paste),
            pasted,
            {
                pasted = it
                err = null
            },
            placeholder = stringResource(R.string.oa_paste_hint),
            singleLine = false,
            minLines = 2,
        )
        if (err != null) {
            Spacer(Modifier.height(6.dp))
            Text(err!!, fontSize = 11.sp, color = DangerRed)
        }
        if (logged) {
            Spacer(Modifier.height(6.dp))
            Text(stringResource(R.string.oa_logged), fontSize = 11.sp, color = AccentBlue)
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GhostButton(
                stringResource(if (logged) R.string.oa_logout else R.string.ms_multi_cancel),
                Modifier.weight(1f),
            ) {
                if (logged) {
                    OAuthSession.clear(vendorId)
                    logged = false
                    pasted = ""
                    onDone("")
                } else {
                    onClose()
                }
            }
            PrimaryButton(
                if (busy) stringResource(R.string.oa_busy) else stringResource(R.string.oa_submit),
                enabled = !busy && pasted.isNotBlank(),
                modifier = Modifier.weight(1f),
            ) {
                busy = true
                err = null
                scope.launch {
                    val res = runCatching {
                        withContext(Dispatchers.IO) { OAuthSession.finish(attempt, pasted) }
                    }
                    busy = false
                    res.onSuccess { logged = true; onDone(it.accountId) }
                        .onFailure { err = it.message ?: ctx.getString(R.string.oa_failed) }
                }
            }
        }
    }
}

// Opens the authorize url in whatever browser the user has
internal fun openBrowser(ctx: Context, url: String) {
    val i = Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { ctx.startActivity(i) }
}

// Puts the authorize url on the clipboard so the user can finish on another device
internal fun copyText(ctx: Context, text: String) {
    val cm = ctx.getSystemService(ClipboardManager::class.java)
    cm?.setPrimaryClip(ClipData.newPlainText("baicodex", text))
}