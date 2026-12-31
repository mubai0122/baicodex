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

package b.ai.ui.screen.settings.core.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.App
import b.ai.R
import b.ai.core.cfg.app.Cfg
import b.ai.ui.glass.fx.GlassPerf
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.screen.settings.about.*
import b.ai.ui.screen.settings.about.cfg.*
import b.ai.ui.screen.settings.about.upd.*
import b.ai.ui.screen.settings.agent.*
import b.ai.ui.screen.settings.agent.dev.*
import b.ai.ui.screen.settings.agent.dsh.*
import b.ai.ui.screen.settings.agent.sec.*
import b.ai.ui.screen.settings.chat.*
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
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.widget.base.set.SeCard
import b.ai.ui.widget.base.SectionTitle
import b.ai.ui.widget.base.set.seSecIconOn
import b.ai.ui.widget.base.tap
import top.yukonga.miuix.kmp.preference.ArrowPreference
import b.ai.ui.screen.settings.core.SePage

fun LazyListScope.seCatHome(
    catLabel: Int,
    sub: String,
    pages: List<SePage>,
    onOpen: (SePage) -> Unit,
) {
    item {
        SectionTitle(stringResource(catLabel), sub.ifBlank { null }, icon = seSecIconOn(Cfg.seNewPrefix, catLabel))
        SeLinkCard(pages) { p ->
            GlassPerf.switched()
            onOpen(p)
        }
    }
}

@Composable
fun SeLinkCard(pages: List<SePage>, onOpen: (SePage) -> Unit) {
    Column {
        pages.forEachIndexed { i, p ->
            if (i > 0) Spacer(Modifier.height(8.dp))
            SeCard(insideMargin = PaddingValues(0.dp)) { SeRow(p) { onOpen(p) } }
        }
    }
}

@Composable
fun SeRow(p: SePage, onClick: () -> Unit) {
    ArrowPreference(
        title = stringResource(p.titleRes),
        summary = if (p.subRes != 0) stringResource(p.subRes) else null,
        onClick = onClick,
    )
}

@Composable
fun LocatePill(label: String, onClose: () -> Unit) {
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 4.dp)
            .liquidBg(RoundedCornerShape(50), tint = AccentBlueSoft, gate = 0.dp)
            .tap { onClose() }
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Search,
            contentDescription = null,
            tint = AccentBlue,
            modifier = Modifier.size(13.dp),
        )
        Spacer(Modifier.width(6.dp))
        Text(
            App.self.getString(R.string.b4_locating) + label,
            fontSize = 11.sp,
            color = AccentBlue,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        Icon(
            Icons.Filled.Close,
            contentDescription = stringResource(R.string.se_061),
            tint = AccentBlue,
            modifier = Modifier.size(13.dp),
        )
    }
}

@Composable
fun SeBackBar(title: String, onBack: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 2.dp).tap { onBack() },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.KeyboardArrowLeft,
            contentDescription = stringResource(R.string.se_059),
            tint = AccentBlue,
            modifier = Modifier.size(18.dp),
        )
        Text(title, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = AccentBlue)
    }
}
