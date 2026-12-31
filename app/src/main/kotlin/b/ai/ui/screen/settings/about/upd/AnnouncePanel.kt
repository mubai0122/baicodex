/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about.upd

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.net.api.llm.text
import b.ai.net.api.site.Announce
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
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
import b.ai.ui.screen.settings.ui.*
import b.ai.ui.screen.settings.ui.sec.*
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.OnAccent
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap
import b.ai.ui.screen.settings.about.openUrl

object AnnounceUi {
    var cur by mutableStateOf<Announce.Item?>(null)

    fun close() {
        cur = null
    }
}

@Composable
fun AnnounceDialog(item: Announce.Item, onClose: () -> Unit) {
    val ctx = LocalContext.current
    ScrimCard {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                item.title,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap { onClose() },
                contentAlignment = Alignment.Center,
            ) {
                Text("✕", fontSize = 13.sp, color = TextSecondary)
            }
        }
        if (item.date.isNotEmpty()) {
            Spacer(Modifier.height(5.dp))
            Text(item.date, fontSize = 11.sp, color = TextSecondary)
        }
        if (item.subtitle.isNotEmpty()) {
            Spacer(Modifier.height(if (item.date.isEmpty()) 5.dp else 3.dp))
            Text(item.subtitle, fontSize = 12.5.sp, color = TextSecondary)
        }
        if (item.body.isNotBlank() || item.buttons.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
        }
        if (item.body.isNotBlank()) {
            val bodyMax =
                when {
                    item.buttons.size >= 3 -> 150.dp
                    item.buttons.size == 2 -> 200.dp
                    else -> 260.dp
                }
            Column(
                Modifier.fillMaxWidth().heightIn(max = bodyMax).verticalScroll(glassScrollState()),
            ) {
                Column(
                    Modifier.fillMaxWidth()
                        .liquidBg(RoundedCornerShape(12.dp), tint = SurfaceMuted)
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                    item.body.split("\n").forEachIndexed { i, ln ->
                        if (i > 0) Spacer(Modifier.height(if (ln.isBlank()) 6.dp else 4.dp))
                        if (ln.isNotBlank())
                            Text(ln, fontSize = 13.sp, color = TextPrimary, lineHeight = 20.sp)
                    }
                }
            }
        }
        if (item.buttons.isNotEmpty()) {
            Spacer(Modifier.height(14.dp))
            item.buttons.forEachIndexed { i, b ->
                Box(
                    Modifier.fillMaxWidth()
                        .liquidBg(
                            RoundedCornerShape(12.dp),
                            tint = if (i == 0) AccentBlue else SurfaceMuted,
                        )
                        .tap { openUrl(ctx, b.url) }
                        .padding(horizontal = 12.dp, vertical = 11.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        b.text,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        textAlign = TextAlign.Center,
                        maxLines = 2,
                        color = if (i == 0) OnAccent else TextPrimary,
                    )
                }
                Spacer(Modifier.height(8.dp))
            }
        }
    }
}
