/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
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
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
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
import b.ai.ui.glass.glassScrollState
import b.ai.ui.glass.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.BrandIcon
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.IcBack
import b.ai.ui.widget.IcClose
import b.ai.ui.widget.tap

/**
 * Two level profile picker shared by the model config page and the parameter page.
 * The first level lists one entry per base url that already owns a config, flat and ungrouped;
 * the second lists every config saved on that url, so two self hosted endpoints never merge.
 */
@Composable
internal fun ProfilePickDialog(
    currentId: String?,
    allowNew: Boolean,
    onPick: (ModelProfile) -> Unit,
    onNew: (Provider) -> Unit,
    onClose: () -> Unit,
    onDelete: ((ModelProfile) -> Unit)? = null,
) {
    // Null shows the url level, an entry shows the configs saved on that url
    var level by remember { mutableStateOf<PickerEntry?>(null) }
    val entry = level

    BackHandler {
        if (entry != null) level = null else onClose()
    }

    PickCard(onDismiss = onClose) {
        if (entry == null) {
            EntryLevel(currentId, onClose) { level = it }
        } else {
            ConfigLevel(
                entry = entry,
                currentId = currentId,
                allowNew = allowNew,
                onBack = { level = null },
                onClose = onClose,
                onPick = onPick,
                onNew = onNew,
                onDelete = onDelete,
            )
        }
    }
}

// First level: one row per base url that already owns a config, no grouping at all
@Composable
private fun ColumnScope.EntryLevel(
    currentId: String?,
    onClose: () -> Unit,
    onOpen: (PickerEntry) -> Unit,
) {
    DialogHead(stringResource(R.string.ms_pick_provider), onClose)
    Spacer(Modifier.height(8.dp))
    val entries = pickerEntries(Profiles.list, Providers.builtin)
    Column(
        Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .heightIn(max = 400.dp)
            .verticalScroll(glassScrollState()),
    ) {
        entries.forEach { e ->
            val hit = e.profiles.any { it.id == currentId }
            PickRow(selected = hit, onClick = { onOpen(e) }) {
                BrandIcon(
                    id = e.provider.id,
                    baseUrl = e.baseUrl,
                    name = e.provider.name,
                    side = 20.dp,
                )
                Spacer(Modifier.width(8.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        e.provider.name,
                        fontSize = 13.sp,
                        color = if (hit) AccentBlue else TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        e.baseUrl.ifBlank {
                            if (e.provider.id == Providers.LOCAL) stringResource(R.string.tx_d2406fdf)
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
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.ms_pick_provider_sub),
        fontSize = 10.sp,
        color = TextSecondary,
    )
}

// Second level: every config saved on the picked base url, plus a create entry when allowed
@Composable
private fun ColumnScope.ConfigLevel(
    entry: PickerEntry,
    currentId: String?,
    allowNew: Boolean,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onPick: (ModelProfile) -> Unit,
    onNew: (Provider) -> Unit,
    onDelete: ((ModelProfile) -> Unit)?,
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap { onBack() },
            contentAlignment = Alignment.Center,
        ) {
            IcBack(TextPrimary, 13.dp)
        }
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                entry.provider.name,
                fontSize = 16.sp,
                fontWeight = FontWeight.SemiBold,
                color = TextPrimary,
                maxLines = 1,
            )
            if (entry.baseUrl.isNotBlank()) {
                Text(
                    entry.baseUrl,
                    fontSize = 10.sp,
                    color = TextSecondary,
                    maxLines = 1,
                )
            }
        }
        Box(
            Modifier.size(28.dp).liquidBg(CircleShape, tint = SurfaceMuted).tap { onClose() },
            contentAlignment = Alignment.Center,
        ) {
            IcClose(TextSecondary, side = 12.dp)
        }
    }
    Spacer(Modifier.height(8.dp))
    Column(
        Modifier.fillMaxWidth()
            .weight(1f, fill = false)
            .heightIn(max = 400.dp)
            .verticalScroll(glassScrollState()),
    ) {
        entry.profiles.forEach { p ->
            PickRow(selected = p.id == currentId, onClick = { onPick(p) }) {
                Column(Modifier.weight(1f)) {
                    Text(
                        p.label,
                        fontSize = 13.sp,
                        color = if (p.id == currentId) AccentBlue else TextPrimary,
                        maxLines = 1,
                    )
                    Text(
                        p.model.ifBlank { stringResource(R.string.ms_no_model) },
                        fontSize = 10.sp,
                        color = TextSecondary,
                        maxLines = 1,
                    )
                }
                // Deleting lives here now that the config page no longer lists every profile
                if (onDelete != null) {
                    Spacer(Modifier.width(8.dp))
                    Box(
                        Modifier.size(24.dp)
                            .liquidBg(CircleShape, tint = androidx.compose.ui.graphics.Color.Transparent)
                            .tap { onDelete(p) },
                        contentAlignment = Alignment.Center,
                    ) {
                        IcClose(TextSecondary, side = 11.dp)
                    }
                }
            }
        }
    }
    if (allowNew) {
        Spacer(Modifier.height(8.dp))
        GhostButton(stringResource(R.string.ms_add)) { onNew(entry.provider) }
    }
    Spacer(Modifier.height(8.dp))
    Text(
        stringResource(R.string.ms_pick_provider_sub),
        fontSize = 10.sp,
        color = TextSecondary,
    )
}

// Shared row shell so both levels read the same way
@Composable
private fun PickRow(
    selected: Boolean,
    onClick: () -> Unit,
    content: @Composable RowScope.() -> Unit,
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
