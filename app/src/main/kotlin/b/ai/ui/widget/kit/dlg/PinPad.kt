/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25 01:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.kit.dlg

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import b.ai.R
import b.ai.core.model.chat.PinCode
import b.ai.core.model.chat.PinLength
import b.ai.ui.glass.fx.liquidBg
import b.ai.ui.theme.AccentBlue
import b.ai.ui.theme.DangerRed
import b.ai.ui.theme.SurfaceMuted
import b.ai.ui.theme.TextPrimary
import b.ai.ui.theme.TextSecondary
import b.ai.ui.widget.base.tap

// Key tokens of the keypad grid, digits stay as their own single character
internal object PinPadKeys {
    const val Bio = "bio"
    const val Back = "back"

    val rows: List<List<String>> =
        listOf(
            listOf("1", "2", "3"),
            listOf("4", "5", "6"),
            listOf("7", "8", "9"),
            listOf(Bio, "0", Back),
        )

    // Digit carried by a token, null for the biometric and backspace keys
    fun digit(key: String): Char? =
        if (key.length == 1 && key[0] in '0'..'9') key[0] else null
}

private val KeySize = 60.dp

// Row of dots showing how many digits of the PIN are already typed
@Composable
internal fun PinDots(value: String, wrong: Boolean, modifier: Modifier = Modifier) {
    val filled = PinCode.filled(value)
    Row(
        modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(14.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        repeat(PinLength) { i ->
            val color =
                when {
                    wrong -> DangerRed
                    i < filled -> AccentBlue
                    else -> SurfaceMuted
                }
            Box(Modifier.size(13.dp).background(color, CircleShape))
        }
    }
}

/**
 * Glass PIN keypad shaped after the Android lock screen: digits in a three column grid with the
 * biometric key in the corner and backspace opposite it. Keys are plain boxes with a glass face
 * and no ripple, so the whole pad reads as one surface inside the dialog card.
 */
@Composable
internal fun PinPad(
    value: String,
    onChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    onBio: (() -> Unit)? = null,
    enabled: Boolean = true,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        PinPadKeys.rows.forEach { row ->
            Row(
                Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                row.forEach { key ->
                    Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        when {
                            PinPadKeys.digit(key) != null ->
                                PinKey(label = key) {
                                    if (enabled) onChange(PinCode.append(value, key[0]))
                                }
                            key == PinPadKeys.Back ->
                                PinIconKey(Icons.Filled.Backspace, stringResource(R.string.pin_delete)) {
                                    if (enabled) onChange(PinCode.dropLast(value))
                                }
                            key == PinPadKeys.Bio && onBio != null ->
                                PinIconKey(Icons.Filled.Fingerprint, stringResource(R.string.pin_bio)) {
                                    if (enabled) onBio()
                                }
                            else -> Box(Modifier.size(KeySize))
                        }
                    }
                }
            }
        }
    }
}

// Round glass digit key
@Composable
private fun PinKey(label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(KeySize)
            .liquidBg(CircleShape, tint = SurfaceMuted, gate = 0.dp, force = true)
            .tap(enabled = true) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            label,
            fontSize = 22.sp,
            fontWeight = FontWeight.Medium,
            color = TextPrimary,
        )
    }
}

// Round glass key with an icon, used by the biometric and backspace slots
@Composable
private fun PinIconKey(icon: ImageVector, desc: String, onClick: () -> Unit) {
    Box(
        Modifier.size(KeySize)
            .liquidBg(CircleShape, tint = SurfaceMuted, gate = 0.dp, force = true)
            .tap(enabled = true) { onClick() },
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, contentDescription = desc, tint = TextSecondary, modifier = Modifier.size(24.dp))
    }
}

// Label under the dots, red while the last PIN was refused
@Composable
internal fun PinHint(text: String, wrong: Boolean, modifier: Modifier = Modifier) {
    Text(
        text,
        fontSize = 11.sp,
        color = if (wrong) DangerRed else TextSecondary,
        modifier = modifier.padding(top = 2.dp),
    )
}
