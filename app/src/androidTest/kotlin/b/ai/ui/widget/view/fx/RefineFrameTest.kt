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
// Instrumented tests for the pure logic of the image generation frame ported from React Bits
package b.ai.ui.widget.view.fx

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/** Pins the stage table, the reveal walk and the mist maths of the refine frame. */
@RunWith(AndroidJUnit4::class)
class RefineFrameTest {

    // Every stage of the reference resolves to its own blur, saturation, scale and opacity
    @Test
    fun stagesMatchTheReferenceTable() {
        val queued = refineStage(RefineQueued)
        assertEquals(24f, queued.blur, 0f)
        assertEquals(0.6f, queued.sat, 0f)
        assertEquals(1.04f, queued.scale, 0f)
        assertEquals(0.55f, queued.opacity, 0f)
        val done = refineStage(RefineComplete)
        assertEquals(0f, done.blur, 0f)
        assertEquals(1f, done.sat, 0f)
        assertEquals(1f, done.scale, 0f)
        assertEquals(1f, done.opacity, 0f)
        // An unknown status reads like a generating job instead of throwing
        assertEquals(refineStage(RefineGenerating), refineStage("nope"))
    }

    // Every stage walks the reveal towards its own target
    @Test
    fun targetsFollowTheStages() {
        assertEquals(0f, refineTarget(RefineQueued), 0f)
        assertEquals(0.47f, refineTarget(RefineGenerating), 0f)
        assertEquals(0.75f, refineTarget(RefineRefining), 0f)
        assertEquals(1f, refineTarget(RefineComplete), 0f)
        assertEquals(0f, refineTarget(RefineError), 0f)
        assertEquals(0f, refineTarget("nope"), 0f)
    }

    // The three live stages keep the frame clock running, the settled ones stop it
    @Test
    fun onlyLiveStagesTick() {
        assertTrue(refineActive(RefineQueued))
        assertTrue(refineActive(RefineGenerating))
        assertTrue(refineActive(RefineRefining))
        assertFalse(refineActive(RefineComplete))
        assertFalse(refineActive(RefineError))
    }

    // A picture that has not finished developing still counts as refining
    @Test
    fun aDevelopingPictureReadsAsRefining() {
        assertEquals(RefineRefining, refineDisplayStatus(RefineComplete, developing = true))
        assertEquals(RefineComplete, refineDisplayStatus(RefineComplete, developing = false))
        assertEquals(RefineGenerating, refineDisplayStatus(RefineGenerating, developing = true))
        assertTrue(refineDeveloping(RefineComplete, 0.5f, hasPicture = true))
        assertFalse("no picture means nothing to develop", refineDeveloping(RefineComplete, 0.5f, false))
        assertFalse(refineDeveloping(RefineComplete, 1f, true))
        assertFalse("a failed job never develops", refineDeveloping(RefineError, 0.2f, true))
    }

    // The reveal walks towards the stage target and never overshoots it
    @Test
    fun revealWalksTowardsTheTargetAndStops() {
        val span = RefineStageMs * RefineRevealUnits
        val one = refineAmount(0f, RefineGenerating, 64, RefineStageMs)
        assertEquals(64f / span, one, 1e-4f)
        // A long stall is clamped to the reference step of sixty four milliseconds
        assertEquals(one, refineAmount(0f, RefineGenerating, 5000, RefineStageMs), 1e-4f)
        // The generating stage parks at its target instead of reaching full reveal
        assertEquals(0.47f, refineAmount(0.46f, RefineGenerating, 400, RefineStageMs), 1e-4f)
        assertEquals(0f, refineAmount(0f, RefineQueued, 64, RefineStageMs), 0f)
    }

    // A zero or negative step leaves the reveal where it was
    @Test
    fun aNonPositiveStepLeavesTheRevealAlone() {
        assertEquals(0.3f, refineAmount(0.3f, RefineRefining, 0, RefineStageMs), 0f)
        assertEquals(0.3f, refineAmount(0.3f, RefineRefining, -20, RefineStageMs), 0f)
        // A junk starting amount is pulled back to zero before the step is added
        assertEquals(
            refineAmount(0f, RefineRefining, 64, RefineStageMs),
            refineAmount(-5f, RefineRefining, 64, RefineStageMs),
            0.0001f,
        )
    }

    // The smooth step clamps and reaches both edges exactly
    @Test
    fun smoothStepReachesBothEdges() {
        assertEquals(0f, refineSmooth(0f, 1f, -1f), 0f)
        assertEquals(1f, refineSmooth(0f, 1f, 2f), 0f)
        assertEquals(0.5f, refineSmooth(0f, 1f, 0.5f), 1e-6f)
        // A zero length edge resolves to a plain threshold instead of dividing by zero
        assertEquals(0f, refineSmooth(1f, 1f, 0.5f), 0f)
        assertEquals(1f, refineSmooth(1f, 1f, 1.5f), 0f)
    }

    // The mist fades out as the reveal closes and is gone at the very end
    @Test
    fun mistFadesOutAtTheEndOfTheReveal() {
        assertTrue("a fresh reveal is fully misted", refineRemaining(0f, true, 0f) > 0.2f)
        assertEquals(0f, refineRemaining(1f, true, 0f), 0f)
        assertEquals(0f, refineRemaining(1f, false, 0f), 0f)
        // The flat branch keeps covering the picture longer than the corner sweep at the start
        assertTrue(refineRemaining(0.5f, false, 0f) > 0f)
        // A hugely positive wave lifts the sweep veil to the top of its range
        assertTrue(refineRemaining(0.3f, true, 5f) >= refineRemaining(0.3f, true, -5f))
    }

    // The wave of the shader drifts with the clock and stays inside its small range
    @Test
    fun waveDriftsWithTheClock() {
        val a = refineWave(0.3f, 0.4f, 0.2f, 0.7f, 0f, 0.5f, 0.2f)
        val b = refineWave(0.3f, 0.4f, 0.2f, 0.7f, 10f, 0.5f, 0.2f)
        assertTrue("the clock must move the wave", a != b)
        assertTrue(a in -1.2f..1.2f)
        assertTrue(b in -1.2f..1.2f)
    }

    // The hash keeps the reference noise inside the unit interval
    @Test
    fun hashStaysInTheUnitInterval() {
        for (i in 0 until 40) {
            val v = refineHash(i * 1.37f, i * 0.71f + 3.1f)
            assertTrue("hash out of range at $i: $v", v in 0f..1f)
        }
        assertEquals(refineHash(1.5f, 2.5f), refineHash(1.5f, 2.5f), 0f)
    }

    // The mist blobs drift around the middle of the box and keep a visible size
    @Test
    fun blobsStayInsideTheBox() {
        for (i in 0 until RefineMistBlobs) {
            val (x, y) = refineBlob(i, 3.5f)
            assertTrue("blob $i x out of range: $x", x in 0f..1f)
            assertTrue("blob $i y out of range: $y", y in 0f..1f)
            assertTrue(refineBlobSize(i) > 0.2f)
            assertTrue(refineBlobSize(i) < 0.6f)
        }
        // Two moments of the clock never park every blob on the same point
        assertTrue(refineBlob(1, 0f) != refineBlob(1, 2f))
    }

    // Blob opacity follows the remaining mist and dies with it
    @Test
    fun blobAlphaFollowsTheRemainingMist() {
        val dense = refineBlobAlpha(2, 1f)
        val thin = refineBlobAlpha(2, 0.2f)
        assertTrue(dense > thin)
        assertEquals(0f, refineBlobAlpha(2, 0f), 0f)
        assertEquals(0f, refineBlobAlpha(0, -3f), 0f)
    }

    // The status chip stays while a job runs and fades out after the reveal finishes
    @Test
    fun chipFadesOutAfterTheFinish() {
        assertEquals(1f, refineChipAlpha(RefineGenerating, 0L, 1200), 0f)
        assertEquals(1f, refineChipAlpha(RefineComplete, 0L, 1200), 0f)
        // The last two hundred milliseconds are the fade window of the reference
        assertEquals(0.5f, refineChipAlpha(RefineComplete, 1100L, 1200), 1e-4f)
        assertEquals(0f, refineChipAlpha(RefineComplete, 1200L, 1200), 0f)
        assertEquals(0f, refineChipAlpha(RefineComplete, 5000L, 1200), 0f)
        // A zero hide window keeps the chip at full strength
        assertEquals(1f, refineChipAlpha(RefineComplete, 9999L, 0), 0f)
    }

    // The requested size of a job decides the reserved aspect, junk keeps the fallback
    @Test
    fun aspectFollowsTheRequestedSize() {
        assertEquals(1f, refineAspectOf("1024x1024", 0.5f), 1e-4f)
        assertEquals(0.75f, refineAspectOf("768x1024", 0.5f), 1e-4f)
        assertEquals(1.6f, refineAspectOf("1920*1200", 0.5f), 1e-4f)
        assertEquals(16f / 9f, refineAspectOf("16:9", 0.5f), 1e-4f)
        // Blank, junk and zero sizes fall back instead of collapsing the box
        assertEquals(0.5f, refineAspectOf("", 0.5f), 0f)
        assertEquals(0.5f, refineAspectOf("wide", 0.5f), 0f)
        assertEquals(0.5f, refineAspectOf("0x1024", 0.5f), 0f)
        assertEquals(0.5f, refineAspectOf("1024x", 0.5f), 0f)
    }

    // The tool arguments of a picture job give the prompt and the size, junk gives blanks
    @Test
    fun argumentsOfAPictureJobAreReadSafely() {
        val args = """{"prompt":"a red fox","size":"1024x1536","n":2}"""
        assertEquals("a red fox", refinePromptOf(args))
        assertEquals("1024x1536", refineSizeOf(args))
        assertEquals("", refinePromptOf("""{"n":1}"""))
        assertEquals("", refinePromptOf(null))
        assertEquals("", refinePromptOf("{broken"))
        assertEquals("", refineSizeOf(""))
    }

    // The reserved box keeps the reference aspect and never drops under one pixel
    @Test
    fun reservedBoxFollowsTheAspect() {
        assertEquals(300, refineBoxHeight(300f, 1f))
        assertEquals(400, refineBoxHeight(300f, 0.75f))
        assertTrue(refineBoxHeight(1f, 100f) >= 1)
        assertEquals(1, refineBoxHeight(0f, 1f))
    }

    // The saturation matrix of a stage greys at zero and is the identity at one
    @Test
    fun saturationMatrixCoversBothEnds() {
        val grey = refineSaturation(0f)
        val full = refineSaturation(1f)
        // The third row of the four by five matrix carries the luminance weights
        assertEquals(0.2126f, grey.values[10], 1e-4f)
        assertEquals(0.7152f, grey.values[11], 1e-4f)
        assertEquals(0.0722f, grey.values[12], 1e-4f)
        assertTrue(full.values[0] == 1f && full.values[6] == 1f && full.values[12] == 1f)
        // Out of range values are clamped so the picture never inverts
        assertTrue(refineSaturation(-2f).values.contentEquals(grey.values))
        assertTrue(refineSaturation(4f).values.contentEquals(full.values))
    }

    // The ported constants keep the reference numbers
    @Test
    fun constantsMatchTheReference() {
        assertEquals(400, RefineStageMs)
        assertEquals(64, RefineMaxStepMs)
        assertEquals(9f, RefineRevealUnits, 0f)
        assertEquals(14, RefineMistBlobs)
        assertEquals(10, RefineChipRadius)
        assertEquals(0.5f, RefineBlurShare, 0f)
        assertEquals(16f, RefineRadius.value, 0f)
    }
}