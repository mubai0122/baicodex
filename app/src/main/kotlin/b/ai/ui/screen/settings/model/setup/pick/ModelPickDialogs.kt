/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.setup.pick

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.data.profile.ModelProfile
import b.ai.core.data.profile.Profiles
import b.ai.core.model.chat.Provider
import b.ai.core.plugin.skill.Providers
import b.ai.ui.dialog.PickCard
import b.ai.ui.glass.fx.glassScrollState
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.kit.BrandIcon
import b.ai.ui.widget.base.tap
import b.ai.ui.screen.settings.model.setup.DialogHead

/**
 * Two separate pickers behind the model config page. The capsule lists the configs the user
 * already saved, one row per config with its name and its base url. The plus button lists the
 * preset vendors instead, so picking a vendor always creates a new config named after it.
 */

// Capsule picker: every saved config in its saved order, never a vendor without a config
@Composable
internal fun ConfigPickDialog(
    currentId: String?,
    onPick: (ModelProfile) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    val rows = configRows(Profiles.list, stringResource(R.string.ms_no_model))

    PickCard(onDismiss = onClose) {
        DialogHead(stringResource(R.string.ms_pick_config), onClose)
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 400.dp)
                .verticalScroll(glassScrollState()),
        ) {
            rows.forEach { r ->
                val hit = r.profile.id == currentId
                PickLine(hit, { onPick(r.profile) }) {
                    BrandIcon(
                        id = r.profile.providerId,
                        baseUrl = r.profile.baseUrl,
                        name = r.title,
                        side = 20.dp,
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            r.title,
                            fontSize = 13.sp,
                            color = if (hit) AccentBlue else TextPrimary,
                            maxLines = 1,
                        )
                        if (r.base.isNotBlank()) {
                            Text(
                                r.base,
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    if (hit) Text("✓", fontSize = 13.sp, color = AccentBlue)
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.ms_pick_config_sub),
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}

// Plus picker: the preset vendors, grouped the same way the editor offers them
@Composable
internal fun VendorPickDialog(
    onNew: (Provider) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler { onClose() }

    PickCard(onDismiss = onClose) {
        DialogHead(stringResource(R.string.ms_pick_provider), onClose)
        Spacer(Modifier.height(8.dp))
        Column(
            Modifier.fillMaxWidth()
                .weight(1f, fill = false)
                .heightIn(max = 400.dp)
                .verticalScroll(glassScrollState()),
        ) {
            Providers.groups.forEach { (title, list) ->
                if (list.isEmpty()) return@forEach
                Text(
                    title,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Medium,
                    color = TextSecondary,
                    modifier = Modifier.padding(start = 4.dp, top = 8.dp, bottom = 3.dp),
                )
                list.forEach { p ->
                    PickLine(false, { onNew(p) }) {
                        BrandIcon(
                            id = p.id,
                            baseUrl = p.baseUrl,
                            name = p.name,
                            side = 20.dp,
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(Modifier.weight(1f)) {
                            Text(p.name, fontSize = 13.sp, color = TextPrimary, maxLines = 1)
                            Text(
                                p.baseUrl.ifBlank {
                                    if (p.id == Providers.LOCAL)
                                        stringResource(R.string.tx_d2406fdf)
                                    else stringResource(R.string.ms_need_base)
                                },
                                fontSize = 10.sp,
                                color = TextSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(R.string.ms_pick_provider_sub),
            fontSize = 10.sp,
            color = TextSecondary,
        )
    }
}

// Shared row shell so both pickers read the same way
@Composable
private fun PickLine(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit,
) {
    Row(
        Modifier.fillMaxWidth()
            .padding(vertical = 3.dp)
            .liquidBg(
                RoundedCornerShape(10.dp),
                tint = if (selected) AccentBlueSoft else SurfaceMuted,
                gate = 0.dp,
            )
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}