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

package b.ai.ui.widget.base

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

internal data class ModelName(val vendor: String, val name: String)

internal fun modelNameOf(id: String): ModelName {
    val i = id.indexOf('/')

    if (i <= 0 || i == id.length - 1) return ModelName("", id)
    return ModelName(id.substring(0, i), id.substring(i + 1))
}

@Composable
internal fun ModelLabel(
    model: String,
    fontSize: TextUnit,
    color: Color,
    modifier: Modifier = Modifier,
    nameLines: Int = 2,
) {
    val parts = remember(model) { modelNameOf(model) }
    Column(modifier) {
        if (parts.vendor.isNotEmpty()) {
            Text(
                parts.vendor,
                fontSize = (fontSize.value * 0.78f).sp,
                color = TextSecondary,
                maxLines = 1,
            )
        }
        Text(
            parts.name,
            fontSize = fontSize,
            color = color,
            maxLines = nameLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}
