/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Shared model id display helpers.
 *
 * Model ids such as `nvidia/nemotron-3.5-super-vl:free` were rendered in one single line text
 * with maxLines = 1 and no overflow. When the row was narrow (large font scale / long id) the
 * line breaker stopped at the slash and everything after it was clipped, so every model of one
 * vendor showed up as just `nvidia/`. The vendor part is now a quiet prefix and the model name
 * wraps with an ellipsis fallback, so rows stay readable and distinguishable.
 */

package b.ai.ui.widget

import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import b.ai.ui.theme.TextSecondary

/** Vendor prefix and model part of a model id, split at the first slash. */
internal data class ModelName(val vendor: String, val name: String)

internal fun modelNameOf(id: String): ModelName {
    val i = id.indexOf('/')
    // No slash, leading slash or trailing slash: keep the whole id as the name
    if (i <= 0 || i == id.length - 1) return ModelName("", id)
    return ModelName(id.substring(0, i), id.substring(i + 1))
}

/** Vendor prefix on a quiet line, model name below with wrap + ellipsis fallback. */
@Composable
internal fun ModelLabel(
    model: String,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    nameLines: Int = 2
) {
    val parts = remember(model) { modelNameOf(model) }
    Column(modifier) {
        if (parts.vendor.isNotEmpty()) {
            Text(
                parts.vendor,
                fontSize = (fontSize.value * 0.78f).sp,
                color = TextSecondary,
                maxLines = 1
            )
        }
        Text(
            parts.name,
            fontSize = fontSize,
            color = color,
            maxLines = nameLines,
            overflow = TextOverflow.Ellipsis
        )
    }
} //model label