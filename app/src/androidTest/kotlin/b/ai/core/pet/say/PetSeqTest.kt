/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 10:45:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * PetSeqTest.kt — guards the bubble queue ported from the reference whale widget.
 *
 * Covers the character tap branches of whaleClick, the bubble tap branches of bubbleNext, the
 * tap advance switch and the cost bubble that blocks character taps until it is tapped itself.
 */

package b.ai.core.pet.say

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.core.pet.say.seq.PetSeq
import b.ai.core.pet.say.seq.PetSeqKind

@RunWith(AndroidJUnit4::class)
class PetSeqTest {

    @Test
    fun firstTapOpensANewRoundAtStepZero() {
        val s = PetSeq()
        val act = s.charTap(advance = false)
        assertEquals(PetSeqKind.LINE, act.kind)
        assertFalse(act.hide)
        assertFalse(act.resetTtl)
        assertTrue(s.round)
        assertEquals(1, s.idx)
    }

    @Test
    fun secondTapOnTheFirstStepOnlyExtendsTheBubble() {
        val s = PetSeq()
        s.charTap(advance = false)
        val act = s.charTap(advance = false)
        assertTrue(act.resetTtl)
        assertEquals(PetSeqKind.LINE, act.kind)
        assertFalse(act.hide)
        assertEquals(1, s.idx)
    }

    @Test
    fun bubbleTapAdvancesToTheSecondStep() {
        val s = PetSeq()
        s.charTap(advance = false)
        val act = s.bubbleTap()
        assertEquals(PetSeqKind.LINE, act.kind)
        assertEquals(2, s.idx)
    }

    @Test
    fun bubbleTapOnTheLastStepClosesTheBubble() {
        val s = PetSeq()
        s.charTap(advance = false)
        s.bubbleTap()
        val act = s.bubbleTap()
        assertTrue(act.hide)
        assertNull(act.kind)
        assertNull(s.kind)
        assertFalse(s.round)
        assertEquals(0, s.idx)
    }

    @Test
    fun characterTapAfterTheRoundEndsStartsOver() {
        val s = PetSeq()
        s.charTap(advance = false)
        s.bubbleTap()
        s.bubbleTap()
        val act = s.charTap(advance = false)
        assertEquals(PetSeqKind.LINE, act.kind)
        assertEquals(1, s.idx)
    }

    @Test
    fun characterTapOnALaterStepRestartsTheRound() {
        val s = PetSeq(listOf(PetSeqKind.LINE, PetSeqKind.LINE, PetSeqKind.LINE))
        s.charTap(advance = false)
        s.bubbleTap()
        s.bubbleTap()
        // idx is 3 now, a character tap without advance resets to step 0
        val act = s.charTap(advance = false)
        assertEquals(PetSeqKind.LINE, act.kind)
        assertEquals(1, s.idx)
    }

    @Test
    fun advanceSwitchMakesACharacterTapAdvanceTheQueue() {
        val s = PetSeq()
        s.charTap(advance = true)
        val act = s.charTap(advance = true)
        assertEquals(PetSeqKind.LINE, act.kind)
        assertEquals(2, s.idx)
        // Another tap with advance on behaves like a bubble tap and closes the queue
        val last = s.charTap(advance = true)
        assertTrue(last.hide)
    }

    @Test
    fun advanceSwitchOffKeepsTheFirstBubbleAndExtendsIt() {
        val s = PetSeq()
        s.charTap(advance = false)
        val act = s.charTap(advance = false)
        assertTrue(act.resetTtl)
        assertEquals(1, s.idx)
    }

    @Test
    fun costBubbleIgnoresCharacterTaps() {
        val s = PetSeq()
        s.mark(PetSeqKind.COST)
        val act = s.charTap(advance = true)
        assertEquals(PetSeqKind.COST, act.kind)
        assertFalse(act.hide)
        assertFalse(act.resetTtl)
        assertEquals(PetSeqKind.COST, s.kind)
    }

    @Test
    fun tappingACostBubbleClosesIt() {
        val s = PetSeq()
        s.mark(PetSeqKind.COST)
        val act = s.bubbleTap()
        assertTrue(act.hide)
        assertNull(s.kind)
        assertFalse(s.round)
    }

    @Test
    fun bubbleTapWithNoBubbleHides() {
        val s = PetSeq()
        assertTrue(s.bubbleTap().hide)
    }

    @Test
    fun markedBubbleCountsAsTheFirstStep() {
        val s = PetSeq()
        s.mark(PetSeqKind.BALANCE)
        assertTrue(s.round)
        assertEquals(1, s.idx)
        assertEquals(PetSeqKind.BALANCE, s.kind)
        // Without advance the first character tap only extends the balance bubble
        assertTrue(s.charTap(advance = false).resetTtl)
    }

    @Test
    fun noteRefinesTheKindOnScreen() {
        val s = PetSeq()
        s.charTap(advance = false)
        s.note(PetSeqKind.RUA)
        assertEquals(PetSeqKind.RUA, s.kind)
        // A bubble tap on a rua bubble still walks the queue
        assertEquals(PetSeqKind.LINE, s.bubbleTap().kind)
    }

    @Test
    fun closedResetsEverything() {
        val s = PetSeq()
        s.charTap(advance = false)
        s.closed()
        assertNull(s.kind)
        assertFalse(s.round)
        assertEquals(0, s.idx)
    }

    @Test
    fun stepsAreWalkedInOrder() {
        val s = PetSeq(listOf(PetSeqKind.BALANCE, PetSeqKind.RUA, PetSeqKind.LINE))
        assertEquals(PetSeqKind.BALANCE, s.start().kind)
        assertEquals(PetSeqKind.RUA, s.bubbleTap().kind)
        assertEquals(PetSeqKind.LINE, s.bubbleTap().kind)
        assertTrue(s.bubbleTap().hide)
    }

    @Test
    fun kindKeysMatchTheReferenceNames() {
        assertEquals("cost", PetSeqKind.COST.key)
        assertEquals("line", PetSeqKind.LINE.key)
        assertEquals("rua", PetSeqKind.RUA.key)
        assertEquals("balance", PetSeqKind.BALANCE.key)
    }
}
