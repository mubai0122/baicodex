/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the shatter and reassemble timeline: one piece per glyph, the burst spread stays inside
 * the reference bounds, and every glyph lands exactly on its own slot with full opacity.
 */

package b.ai.ui.widget.view.fx

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class TextShatterTest {

    private fun pieces(text: String = "abcd"): List<ShatterPiece> =
        shatterPieces(text, Random(7))

    // Every glyph becomes its own piece, in the original order
    @Test
    fun onePiecePerGlyphKeepsTheOrder() {
        val out = pieces("配置成功")
        assertEquals(4, out.size)
        assertEquals("配置成功", out.joinToString("") { it.ch.toString() })
    }

    // The burst offsets stay inside the reference spread so a glyph never leaves the card
    @Test
    fun burstStaysInsideTheReferenceSpread() {
        val all = shatterPieces("a".repeat(200), Random(11))
        assertTrue(all.all { kotlin.math.abs(it.tx) <= 120f })
        assertTrue(all.all { kotlin.math.abs(it.ty) <= 100f })
        assertTrue(all.all { kotlin.math.abs(it.rot) <= 25f })
        assertTrue(all.all { it.scale in 0.4f..1.6f })
        assertTrue(all.all { it.delayMs in 0..ShatterMaxDelayMs })
    }

    // Random poses differ per glyph, otherwise the burst would look like a plain move
    @Test
    fun burstIsRandomPerGlyph() {
        val all = pieces("aaaa")
        assertTrue(all.map { it.tx }.distinct().size > 1)
    }

    // A glyph stays untouched until its own delay passes, then its slide starts
    @Test
    fun glyphWaitsForItsOwnDelay() {
        val p = ShatterPiece('a', 10f, 0f, 0f, 1f, delayMs = 200)
        assertEquals(0f, shatterProgress(120L, p))
        assertEquals(0f, shatterProgress(200L, p))
        assertTrue(shatterProgress(400L, p) > 0f)
    }

    // Once the slide is over the glyph is fully landed and fully opaque
    @Test
    fun glyphLandsFullyAtTheEnd() {
        val p = ShatterPiece('a', 120f, -100f, 25f, 1.6f, delayMs = 100)
        val end = shatterPose(1f, p, blurStart = 6f)
        assertEquals(1f, end.alpha)
        assertEquals(0f, end.tx)
        assertEquals(0f, end.ty)
        assertEquals(0f, end.rot)
        assertEquals(1f, end.scale)
        assertEquals(0f, end.blur)
    }

    // At progress zero the glyph sits at its random offset, transparent and blurred
    @Test
    fun glyphStartsScatteredAndInvisible() {
        val p = ShatterPiece('a', 120f, 100f, -25f, 0.4f, delayMs = 0)
        val start = shatterPose(0f, p, blurStart = 6f)
        assertEquals(0f, start.alpha)
        assertEquals(120f, start.tx)
        assertEquals(100f, start.ty)
        assertEquals(-25f, start.rot)
        assertEquals(0.4f, start.scale)
        assertEquals(6f, start.blur)
    }

    // Blur is gone by the fade cut, so the last moments of the slide are sharp
    @Test
    fun blurIsGoneAtTheFadeCut() {
        val p = ShatterPiece('a', 50f, 0f, 0f, 1f, delayMs = 0)
        val cut = shatterPose(ShatterFadeCut, p, blurStart = 6f)
        assertEquals(0f, cut.blur)
        assertTrue(cut.alpha >= 0.9f)
    }
}