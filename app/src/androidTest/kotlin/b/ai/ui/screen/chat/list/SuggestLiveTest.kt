/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Chip rows must expire exactly once, and never come back.
 *
 * The rule is easy to get wrong in a way that only shows up on screen: a row keyed by list index
 * reappears after scrolling, and a row that reads the turn counter during composition instead of
 * remembering its own birth turn flickers. These cases pin the state machine down without needing
 * a rendered UI, because every decision is taken in plain Kotlin.
 */

package b.ai.ui.screen.chat.list

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.agent.run.turn.TurnSeq
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.list.fold.SuggestLive

@RunWith(AndroidJUnit4::class)
class SuggestLiveTest {

    /** Every case takes its own fresh key, so the shared object needs no reset between tests. */
    private fun newRow(): Long = SuggestLive.freshKey().also { SuggestLive.note(it) }

    @Test
    fun freshRowIsAlive() {
        val row = newRow()
        assertTrue("a row born in the live turn must be visible", SuggestLive.alive(row))
    }

    @Test
    fun sendExpiresEveryRowBornBefore() {
        val row = newRow()
        TurnSeq.bump()
        assertFalse("a send must expire the rows written for the previous turn", SuggestLive.alive(row))
    }

    @Test
    fun rowBornAfterTheSendStaysAlive() {
        TurnSeq.bump()
        val row = newRow()
        assertTrue("a row written by the new turn must be visible", SuggestLive.alive(row))
    }

    @Test
    fun tappedRowIsGoneEvenWithoutASend() {
        val row = newRow()
        SuggestLive.use(row)
        assertFalse("a tapped row must be hidden immediately", SuggestLive.alive(row))
    }

    @Test
    fun noteIsIdempotentAcrossRecomposition() {
        val row = newRow()
        TurnSeq.bump()
        // Recomposition calls note again while the row is briefly still in the tree, and that must
        // not move its birth turn forward and resurrect it.
        SuggestLive.note(row)
        assertFalse("re-noting a row must not revive it", SuggestLive.alive(row))
    }

    @Test
    fun unknownRowIsTreatedAsLive() {
        // A row whose note has not run yet must render, otherwise the first frame is empty.
        assertTrue("an unnoted key defaults to alive", SuggestLive.alive(SuggestLive.freshKey()))
    }
}