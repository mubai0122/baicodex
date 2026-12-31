/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 11:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.main.menu

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.ui.theme.DangerRed
import b.ai.ui.widget.base.tap

// Duration of the morph from the delete label to the confirm label
internal const val MenuDeleteArmMs = 180

// Sideways travel of the label while it cross fades into the confirm label
private const val MenuDeleteMorphDp = 12f

/**
 * Delete entry of the overflow menu. The first tap morphs the red label into the confirm label,
 * the second tap deletes; there is no dialog and no swiping.
 */
@Composable
internal fun MenuDeleteRow(glass: Boolean, onConfirmDelete: () -> Unit) {
    var armed by remember { mutableStateOf(false) }
    // Hold the latest callback so the gesture never restarts when the parent recomposes
    val confirmDelete by rememberUpdatedState(onConfirmDelete)
    val morph by
        animateFloatAsState(
            targetValue = if (armed) 1f else 0f,
            animationSpec = tween(MenuDeleteArmMs),
            label = "menuDeleteArm",
        )
    val label = stringResource(R.string.top_menu_delete)
    val confirm = stringResource(R.string.dw_del_confirm)

    fun onTap() {
        // First tap only arms the row; the second one really deletes
        if (!armed) {
            armed = true
            return
        }
        armed = false
        confirmDelete()
    }

    Row(
        modifier =
            Modifier.fillMaxWidth()
                .heightIn(min = if (glass) 44.dp else 40.dp)
                // Same tap path as the other rows; clickable tolerates the consumed down that
                // the glass popup emits on the initial pass
                .tap { onTap() }
                .padding(
                    horizontal = 20.dp,
                    vertical = if (glass) 10.dp else 12.dp,
                ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(
            Icons.Filled.Delete,
            contentDescription = null,
            modifier = Modifier.size(if (glass) 24.dp else 20.dp),
            tint = DangerRed,
        )
        Spacer(Modifier.width(if (glass) 8.dp else 12.dp))
        Box(Modifier.weight(1f).clipToBounds()) {
            Text(
                label,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = DangerRed,
                maxLines = 1,
                modifier =
                    Modifier.graphicsLayer {
                        translationX = -morph * MenuDeleteMorphDp.dp.toPx()
                        alpha = 1f - morph
                    },
            )
            Text(
                confirm,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                color = DangerRed,
                maxLines = 1,
                modifier =
                    Modifier.graphicsLayer {
                        translationX = (1f - morph) * MenuDeleteMorphDp.dp.toPx()
                        alpha = morph
                    },
            )
        }
    }
}