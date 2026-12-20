/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the settings navigation stack.
 *
 * Settings pages are now hosted by miuix NavDisplay, which requires a non-empty back stack and
 * routes entries by runtime type. These tests pin the invariants that make that work: SeHome
 * always stays at the bottom, push never stacks the same page twice, pop refuses to go below the
 * sentinel, and clear leaves the sentinel in place while depth tracks the number of sub pages.
 */

package b.ai.ui.screen.settings.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class SeNavTest {

    // Every test starts from a clean stack: only the persistent sentinel remains
    @Before
    fun resetStack() {
        SeNav.clear()
    }

    // The stack must never be empty because NavDisplay requires at least one key to render
    @Test
    fun stackAlwaysKeepsSentinelAtBottom() {
        assertEquals(1, SeNav.stack.size)
        assertSame(SeHome, SeNav.stack[0])
        assertNull(SeNav.top)
        assertEquals(0, SeNav.depth)
    }

    // Pushing a page raises depth and exposes it as the top entry
    @Test
    fun pushUpdatesTopAndDepth() {
        val cfg = sePage("model_cfg")!!
        SeNav.push(cfg)
        assertSame(cfg, SeNav.top)
        assertEquals(1, SeNav.depth)
        assertEquals(2, SeNav.stack.size)
    }

    // Pushing the page that already sits on top must not stack a duplicate
    @Test
    fun pushSameTopTwiceDoesNotDuplicate() {
        val cfg = sePage("model_cfg")!!
        SeNav.push(cfg)
        SeNav.push(cfg)
        assertEquals(1, SeNav.depth)
        assertEquals(2, SeNav.stack.size)
    }

    // A different page after the first one is pushed normally, giving a two level sub stack
    @Test
    fun pushDifferentPageStacksDeeper() {
        val cfg = sePage("model_cfg")!!
        val param = sePage("model_param")!!
        SeNav.push(cfg)
        SeNav.push(param)
        assertSame(param, SeNav.top)
        assertEquals(2, SeNav.depth)
        assertEquals(3, SeNav.stack.size)
    }

    // Pop removes the top page and returns true; reaching the sentinel stops and returns false
    @Test
    fun popStopsAtSentinel() {
        SeNav.push(sePage("model_cfg")!!)
        assertTrue(SeNav.pop())
        assertEquals(0, SeNav.depth)
        assertNull(SeNav.top)
        assertFalse(SeNav.pop())
        assertEquals(1, SeNav.stack.size)
        assertSame(SeHome, SeNav.stack[0])
    }

    // Clear removes every sub page but preserves the sentinel at index zero
    @Test
    fun clearKeepsOnlySentinel() {
        SeNav.push(sePage("model_cfg")!!)
        SeNav.push(sePage("model_param")!!)
        SeNav.clear()
        assertEquals(1, SeNav.stack.size)
        assertSame(SeHome, SeNav.stack[0])
        assertEquals(0, SeNav.depth)
        assertNull(SeNav.top)
    }

    // Clearing an already clean stack is a no-op
    @Test
    fun clearOnCleanStackIsNoOp() {
        SeNav.clear()
        assertEquals(1, SeNav.stack.size)
        assertSame(SeHome, SeNav.stack[0])
    }
}
