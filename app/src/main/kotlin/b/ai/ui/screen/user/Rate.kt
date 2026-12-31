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

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.GITHUB_URL
import b.ai.ui.screen.settings.about.openUrl
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.IcTick
import b.ai.ui.widget.base.tap

object Rate {

    const val NEED_SEC = 7200

    var ask by mutableStateOf(false)

    var manual by mutableStateOf(false)

    fun check() {
        if (ask || Cfg.noRate || Cfg.starShown) return
        if (Cfg.usedSec >= NEED_SEC) ask = true
    }

    fun askManual() {
        manual = true
        ask = true
    }
}

@Composable
fun StarDialog(manual: Boolean = false, onClose: (never: Boolean) -> Unit) {
    val ctx = LocalContext.current
    var never by remember { mutableStateOf(false) }
    BackHandler { onClose(never) }
    ScrimCard(onDismiss = { onClose(never) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(40.dp).liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted),
                contentAlignment = Alignment.Center,
            ) {
                Image(
                    painterResource(R.drawable.ic_github),
                    contentDescription = "GitHub",
                    modifier = Modifier.size(24.dp),
                    colorFilter = ColorFilter.tint(TextPrimary),
                )
            }
            Spacer(Modifier.width(10.dp))
            Text(
                stringResource(if (manual) R.string.rate_star_title else R.string.rate_star_auto),
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
            )
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (manual) stringResource(R.string.rate_star_body)
            else stringResource(R.string.star_body, Cfg.usedSec / 3600),
            fontSize = 12.sp,
            color = TextSecondary,
            lineHeight = 18.sp,
        )
        Spacer(Modifier.height(12.dp))
        if (!manual)
            Row(
                Modifier.fillMaxWidth().tap { never = !never },
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    Modifier.size(16.dp)
                        .liquidBg(
                            RoundedCornerShape(5.dp),
                            tint = if (never) DangerRed else SurfaceMuted,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    if (never) IcTick(OnAccent, 10.dp)
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.star_off), fontSize = 11.sp, color = TextSecondary)
            }
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                stringResource(R.string.star_later),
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
                stringResource(R.string.star_go),
                fontSize = 12.sp,
                color = OnAccent,
                textAlign = TextAlign.Center,
                modifier =
                    Modifier.weight(1f)
                        .liquidBg(RoundedCornerShape(10.dp), tint = AccentBlue)
                        .tap {
                            openUrl(ctx, GITHUB_URL)
                            onClose(never)
                        }
                        .padding(vertical = 11.dp),
            )
        }
    }
}
