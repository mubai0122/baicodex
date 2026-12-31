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
 * Character threshold of the model pill in the bottom composer.
 *
 * The pill used to ellipsis on its own pixel width alone, about fifteen characters, because a
 * weighted spacer next to it took half of the row. Both the raised threshold and its parity with
 * the top bar model slot are pinned here.
 */

package b.ai.ui.screen.chat.main

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.ui.screen.chat.main.bar.ModelNameMaxChars
import b.ai.ui.screen.chat.main.input.ModelPillMaxChars
import b.ai.ui.screen.chat.main.input.clipModelPill

class ModelPillLabelTest {

    // The pill and the top bar slot must cut at the same character count
    @Test
    fun pillThresholdMatchesTheTopBarThreshold() {
        assertEquals(ModelNameMaxChars, ModelPillMaxChars)
    }

    // A name at the threshold survives whole, no ellipsis glyph is added
    @Test
    fun nameAtTheThresholdStaysWhole() {
        val name = "a".repeat(ModelPillMaxChars)
        assertEquals(name, clipModelPill(name))
    }

    // One character past the threshold is cut and marked
    @Test
    fun namePastTheThresholdIsCut() {
        val name = "b".repeat(ModelPillMaxChars + 6)
        val out = clipModelPill(name)
        assertEquals(ModelPillMaxChars + 1, out.length)
        assertTrue(out.endsWith("…"))
        assertEquals("b".repeat(ModelPillMaxChars), out.dropLast(1))
    }

    // Surrounding spaces never count towards the character budget
    @Test
    fun nameIsTrimmedBeforeMeasuring() {
        val name = "  " + "c".repeat(ModelPillMaxChars) + "  "
        assertEquals("c".repeat(ModelPillMaxChars), clipModelPill(name))
    }
}