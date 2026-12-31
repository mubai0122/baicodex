/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 14:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Glyph plate shared by the about tab entry rows.
 *
 * The two rows used to differ: the reward row drew its glyph bare while the feedback row painted
 * a tinted plate behind it. The plate is now a plain size and radius, the tint is transparent by
 * default so an entry can show the glyph straight on the card face.
 */
package b.ai.ui.screen.settings.about

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

// Geometry and tint of the square that hosts an entry glyph
internal data class GlyphPlate(val size: Dp, val radius: Dp, val tint: Color)

// Feedback entry: bare glyph, no tinted background behind the envelope
internal val FeedbackGlyphPlate = GlyphPlate(34.dp, 10.dp, Color.Transparent)
