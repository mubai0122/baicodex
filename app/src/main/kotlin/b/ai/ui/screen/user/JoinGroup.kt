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

package b.ai.ui.screen.user

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcCopy
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.tap

object JoinGroup {
    const val QUN = "533083707"

    const val SHARE =
        "https://qun.qq.com/universal-share/share?ac=1&authKey=QgKIa5pwhHm133yodkl4ft3N7tqCtdCXHyAlgnWyxOtJX93oRNFUEDaVMMvrTge5&busi_data=eyJncm91cENvZGUiOiI1MzMwODM3MDciLCJ0b2tlbiI6IkhKNWZEMEQ0RHZrQkRpZUQ1MlBoRWJuaG5MMC80WjZySmdhTDRNMGJvQzlTZnozelAyU3I1SklKMUpsYW41TjIiLCJ1aW4iOiIyNzkxNTI1NTU3In0%3D&data=fN4L-dzbE6jraV4eys89hcUGEzuQzo--DOShtUZMn3ccTz1WmCoJljshclHlnGk5W-ATTA7ia9Hxe9f9IgfkcQ&svctype=4&tempid=h5_group_info"

    private const val QQ_PKG = "com.tencent.mobileqq"

    fun open(ctx: Context): Boolean {
        val share = Uri.parse(SHARE)
        val tries =
            listOf(
                Intent(Intent.ACTION_VIEW, share).setPackage(QQ_PKG),
                Intent(
                        Intent.ACTION_VIEW,
                        Uri.parse(
                            "mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$QUN&card_type=group&source=qrcode",
                        ),
                    )
                    .setPackage(QQ_PKG),
                Intent(
                    Intent.ACTION_VIEW,
                    Uri.parse(
                        "mqqapi://card/show_pslcard?src_type=internal&version=1&uin=$QUN&card_type=group&source=qrcode",
                    ),
                ),
                Intent(Intent.ACTION_VIEW, share),
            )
        for (i in tries) {
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            val ok = runCatching {
                ctx.packageManager.queryIntentActivities(i, 0).isNotEmpty()
            }
                .getOrDefault(false)
            if (!ok) continue
            if (runCatching { ctx.startActivity(i) }.isSuccess) return true
        }
        return false
    }

    fun copy(ctx: Context) {
        val cm = ctx.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
        cm.setPrimaryClip(ClipData.newPlainText("bai", QUN))
    }
}

@Composable
fun JoinGroupDialog(onClose: (never: Boolean) -> Unit) {
    val ctx = LocalContext.current

    var never by remember { mutableStateOf(Cfg.joinJoined) }
    var tip by remember { mutableStateOf("") }

    BackHandler { onClose(never) }
    ScrimCard(onDismiss = { onClose(never) }) {
        Text(
            stringResource(R.string.qq_title),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary,
        )
        Spacer(Modifier.height(6.dp))
        Text(
            stringResource(R.string.qq_sub),
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(14.dp))
        Row(
            Modifier.fillMaxWidth()
                .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                .padding(start = 12.dp, end = 8.dp, top = 9.dp, bottom = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.qq_label), fontSize = 12.sp, color = TextSecondary)
            Spacer(Modifier.width(8.dp))
            Text(
                JoinGroup.QUN,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                fontFamily = FontFamily.Monospace,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier.liquidBg(RoundedCornerShape(8.dp), tint = AccentBlueSoft)
                    .tap {
                        JoinGroup.copy(ctx)
                        tip = ctx.getString(R.string.qq_copied)
                    }
                    .padding(6.dp),
            ) {
                IcCopy(AccentBlue, 13.dp)
            }
        }

        Spacer(Modifier.height(5.dp))
        Text(
            stringResource(R.string.qq_hint),
            fontSize = 8.sp,
            color = DangerRed,
            textAlign = TextAlign.End,
            modifier = Modifier.fillMaxWidth(),
        )
        if (tip.isNotBlank()) {
            Spacer(Modifier.height(6.dp))
            Text(tip, fontSize = 10.sp, color = TextSecondary)
        }
        Spacer(Modifier.height(12.dp))
        Row(
            Modifier.fillMaxWidth().tap { never = !never },
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                Modifier.size(16.dp)
                    .liquidBg(
                        RoundedCornerShape(5.dp),
                        tint = if (never) AccentBlue else SurfaceMuted,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (never) IcTick(OnAccent, 10.dp)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                stringResource(if (Cfg.joinJoined) R.string.qq_joined else R.string.qq_noremind),
                fontSize = 11.sp,
                color = TextSecondary,
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(if (never) R.string.qq_never else R.string.qq_later),
                fontSize = 12.sp,
                color = TextSecondary,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = SurfaceMuted)
                        .tap { onClose(never) }
                        .padding(vertical = 11.dp),
            )
            Text(
                stringResource(R.string.qq_join),
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                        .tap {
                            if (JoinGroup.open(ctx)) {

                                Cfg.joinJoined = true
                                onClose(never)
                            } else {
                                JoinGroup.copy(ctx)
                                tip = ctx.getString(R.string.qq_fail)
                            }
                        }
                        .padding(vertical = 11.dp),
            )
        }
    }
}
