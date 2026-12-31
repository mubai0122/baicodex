/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25 02:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.kit.dlg

import android.content.Context
import android.os.Build
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.fragment.app.FragmentActivity
import b.ai.R
import b.ai.core.model.chat.PinCode
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import kotlinx.coroutines.launch
import b.ai.ui.widget.base.tap

/**
 * Biometric helper. Weak biometrics are allowed on purpose, since the 2D face unlock most vendor
 * ROMs ship only qualifies for that class; the plain PIN keypad remains the fallback.
 */
internal object BioPrompt {

    // Same authenticator both for the availability probe and for the prompt itself
    private const val Auth = BiometricManager.Authenticators.BIOMETRIC_WEAK

    // True only when a biometric is enrolled and usable right now, the key hides otherwise
    fun available(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return false
        return runCatching {
                BiometricManager.from(ctx).canAuthenticate(Auth) == BiometricManager.BIOMETRIC_SUCCESS
            }
            .getOrDefault(false)
    }

    // Shows the system prompt, the result is reported exactly once on success or any failure
    fun show(act: FragmentActivity?, onResult: (Boolean) -> Unit) {
        if (act == null) {
            onResult(false)
            return
        }
        var done = false
        fun finish(ok: Boolean) {
            if (done) return
            done = true
            onResult(ok)
        }
        val prompt =
            BiometricPrompt(
                act,
                object : BiometricPrompt.AuthenticationCallback() {
                    override fun onAuthenticationSucceeded(
                        result: BiometricPrompt.AuthenticationResult
                    ) {
                        finish(true)
                    }

                    override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                        // Cancel and lockout both land here, the dialog simply stays open
                        finish(false)
                    }
                },
            )
        val info =
            BiometricPrompt.PromptInfo.Builder()
                .setTitle(act.getString(R.string.bio_title))
                .setNegativeButtonText(act.getString(R.string.bio_cancel))
                .setAllowedAuthenticators(Auth)
                .build()
        runCatching { prompt.authenticate(info) }.onFailure { finish(false) }
    }
}

/**
 * Glass PIN verification dialog shared by every password prompt. A complete six digit PIN submits
 * itself, a refused one clears the dots and turns them red, while the biometric key only appears
 * when the caller passed a success action and the device can authenticate right now.
 */
@Composable
internal fun PinVerifyDialog(
    title: String,
    hint: String,
    wrongText: String,
    onClose: () -> Unit,
    onSubmit: suspend (String) -> Boolean,
    onBioOk: (() -> Unit)? = null,
    onSuccess: (() -> Unit)? = null,
) {
    var pw by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val ctx = LocalContext.current
    val bioOn = remember { onBioOk != null && BioPrompt.available(ctx) }

    ScrimCard(onDismiss = onClose) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        PinHint(if (wrong) wrongText else hint, wrong, Modifier.fillMaxWidth())
        Spacer(Modifier.height(12.dp))
        PinDots(pw, wrong)
        Spacer(Modifier.height(16.dp))
        PinPad(
            value = pw,
            onChange = { v ->
                wrong = false
                pw = v
                // The last digit completes the PIN, so the submit needs no extra button
                if (PinCode.accepts(v) && !busy) {
                    busy = true
                    val typed = v
                    scope.launch {
                        val ok = onSubmit(typed)
                        busy = false
                        if (ok) {
                            // A caller that chains to another step passes onSuccess instead of closing
                            if (onSuccess != null) onSuccess() else onClose()
                        } else {
                            wrong = true
                            pw = ""
                        }
                    }
                }
            },
            onBio =
                if (bioOn) {
                    {
                        BioPrompt.show(ctx as? FragmentActivity) { ok ->
                            if (ok) {
                                onBioOk?.invoke()
                                onClose()
                            }
                        }
                    }
                } else null,
        )
        Spacer(Modifier.height(10.dp))
        PinCancel(onClose)
    }
}

/**
 * Glass PIN setup dialog. The PIN is typed twice, a mismatch resets to the first entry and turns
 * the dots red. [above] carries extra controls such as the lock policy selector.
 */
@Composable
internal fun PinSetDialog(
    title: String,
    hint: String,
    confirmText: String,
    mismatchText: String,
    onClose: () -> Unit,
    onConfirm: (String) -> Unit,
    note: String? = null,
    above: @Composable ColumnScope.() -> Unit = {},
) {
    var first by remember { mutableStateOf("") }
    var pw by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    val confirming = first.isNotEmpty()

    ScrimCard(onDismiss = onClose) {
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(4.dp))
        if (note != null) PinHint(note, true, Modifier.fillMaxWidth())
        PinHint(
            if (wrong) mismatchText else if (confirming) confirmText else hint,
            wrong,
            Modifier.fillMaxWidth(),
        )
        Spacer(Modifier.height(6.dp))
        above()
        Spacer(Modifier.height(8.dp))
        PinDots(pw, wrong)
        Spacer(Modifier.height(16.dp))
        PinPad(
            value = pw,
            onChange = { v ->
                wrong = false
                pw = v
                if (PinCode.accepts(v)) {
                    if (!confirming) {
                        // First entry is kept, the pad restarts for the confirmation
                        first = v
                        pw = ""
                    } else if (v == first) {
                        onConfirm(v)
                    } else {
                        wrong = true
                        first = ""
                        pw = ""
                    }
                }
            },
        )
        Spacer(Modifier.height(10.dp))
        PinCancel(onClose)
    }
}

// Plain cancel row under the keypad
@Composable
private fun PinCancel(onClose: () -> Unit) {
    Text(
        stringResource(R.string.lock_cancel),
        fontSize = 12.sp,
        color = TextSecondary,
        textAlign = TextAlign.Center,
        modifier =
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                .tap { onClose() }
                .padding(vertical = 11.dp),
    )
}