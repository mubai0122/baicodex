/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-11 10:35:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material3.Icon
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.agent.sub.ModelRef
import b.ai.ui.dialog.ScrimCard
import b.ai.ui.glass.glassScrollState
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.AccentBlueSoft
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.Field
import b.ai.ui.widget.GhostButton
import b.ai.ui.widget.tap

/**
 * Model picker for a sub-agent preset.
 *
 * Profiles are flattened into one row per (profile, model) pair so the user
 * picks an actual model instead of a vendor bucket, and a live search box keeps
 * the list usable when hundreds of models are configured. The empty reference
 * row on top means "follow the session model".
 */
@Composable
internal fun ModelPickSheet(
    current: String,
    onPick: (String) -> Unit,
    onClose: () -> Unit
) {
    // Candidate set is read once: opening the sheet must not reshuffle mid scroll
    val all = remember { ModelRef.candidates() }
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()
    val shown = remember(q, all) {
        if (q.isEmpty()) all else all.filter {
            it.label.lowercase().contains(q) || it.model.lowercase().contains(q)
        }
    }
    ScrimCard(onDismiss = onClose) {
        Text(
            stringResource(R.string.se_sa_model_t),
            fontSize = 16.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextPrimary
        )
        Text(
            stringResource(R.string.se_sa_model_d),
            fontSize = 10.5.sp,
            color = TextSecondary
        )
        Spacer(Modifier.height(8.dp))
        Field(
            label = stringResource(R.string.se_sa_model_search),
            value = query,
            onValueChange = { query = it },
            placeholder = stringResource(R.string.se_sa_model_search)
        )
        Column(
            Modifier
                .fillMaxWidth()
                .heightIn(max = 360.dp)
                .verticalScroll(glassScrollState())
        ) {
            // Follow-session row: always first so clearing the pin is one tap away
            PickLine(
                label = stringResource(R.string.se_sa_model_follow),
                desc = null,
                selected = current.isEmpty(),
                onClick = { onClose(); onPick(ModelRef.FOLLOW) }
            )
            if (all.isEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.se_sa_model_empty),
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            if (shown.isEmpty() && q.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(R.string.se_sa_model_empty),
                    fontSize = 11.sp,
                    color = TextSecondary
                )
            }
            // Group headers are derived on the fly: profiles keep their add order
            var lastProfile = ""
            shown.forEach { c ->
                if (c.profileLabel != lastProfile) {
                    lastProfile = c.profileLabel
                    Spacer(Modifier.height(10.dp))
                    Text(
                        c.profileLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = TextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                PickLine(
                    label = c.model.ifBlank { stringResource(R.string.se_sa_untitled) },
                    desc = if (c.current) stringResource(R.string.se_sa_model_current) else null,
                    selected = c.ref == current,
                    onClick = { onClose(); onPick(c.ref) }
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            GhostButton(stringResource(R.string.se_sa_cancel), Modifier.height(36.dp), onClose)
        }
    }
}

/** One selectable row inside the model picker */
@Composable
private fun PickLine(
    label: String,
    desc: String?,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .padding(vertical = 2.dp)
            .then(
                if (selected) Modifier
                    .background(AccentBlueSoft, RoundedCornerShape(10.dp))
                else Modifier
                    .background(SurfaceMuted, RoundedCornerShape(10.dp))
            )
            .tap { onClick() }
            .padding(horizontal = 10.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            // Long vendor/model ids wrap to two lines so the model part is not clipped away
            Text(
                label,
                fontSize = 12.5.sp,
                color = if (selected) AccentBlue else TextPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            if (desc != null) {
                Text(desc, fontSize = 10.sp, color = TextSecondary)
            }
        }
        if (selected) {
            Spacer(Modifier.width(6.dp))
            Icon(Icons.Filled.Check, contentDescription = null, tint = AccentBlue)
        }
    }
}