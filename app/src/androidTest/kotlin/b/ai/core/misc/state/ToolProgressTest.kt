/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.misc.state

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The progress channel is a thread local binding, so the only thing that makes it correct is that
 * a worker thread sees what the tool thread captured and that the binding is always restored.
 *
 * Every assertion here checks the binding itself, no tool code is involved.
 */
class ToolProgressTest {

    // A sample reaching the bound receiver is the whole point of the channel
    @Test
    fun emitReachesTheBoundReceiver() {
        val got = ArrayList<ToolProgress.Snap>()
        ToolProgress.bind { s -> got.add(s) }
        try {
            ToolProgress.emit(ToolProgress.Snap(42, 1024L))
        } finally {
            ToolProgress.unbind()
        }
        assertEquals(1, got.size)
        assertEquals(42, got[0].percent)
        assertEquals(1024L, got[0].speed)
    }

    // An unbound thread must swallow the sample instead of throwing into a download loop
    @Test
    fun emitWithoutReceiverIsSilent() {
        ToolProgress.unbind()
        assertNull(ToolProgress.current())
        ToolProgress.emit(ToolProgress.Snap(10))
    }

    // The scoped block puts the binding back the way it was, including the no binding case
    @Test
    fun scopedRestoresThePreviousBinding() {
        assertNull(ToolProgress.current())
        var inner = 0
        ToolProgress.scoped({ inner++ }) { ToolProgress.emit(ToolProgress.Snap(1)) }
        assertEquals(1, inner)
        assertNull("the binding must be cleared after the block", ToolProgress.current())

        val outer = ArrayList<ToolProgress.Snap>()
        ToolProgress.bind { s -> outer.add(s) }
        try {
            ToolProgress.scoped({ inner++ }) { ToolProgress.emit(ToolProgress.Snap(2)) }
            // The outer receiver is live again after the inner scope closed
            ToolProgress.emit(ToolProgress.Snap(3))
        } finally {
            ToolProgress.unbind()
        }
        assertEquals("the inner receiver got both samples", 2, inner)
        assertEquals("the outer receiver only got the one emitted after the scope", 1, outer.size)
        assertEquals(3, outer[0].percent)
    }

    // A worker thread has no binding of its own, it must publish through the receiver it captured
    @Test
    fun capturedReceiverWorksOnAWorkerThread() {
        val seen = AtomicReference<ToolProgress.Snap?>(null)
        val latch = CountDownLatch(1)
        val sink = { s: ToolProgress.Snap -> seen.set(s) }
        ToolProgress.bind(sink)
        try {
            // This is how Downloader hands the channel to its range threads
            val captured = ToolProgress.current()
            val t =
                Thread {
                    assertNull("a worker thread has no binding of its own", ToolProgress.current())
                    captured?.invoke(ToolProgress.Snap(77, 2048L))
                    latch.countDown()
                }
            t.start()
            assertTrue("the worker must finish", latch.await(5, TimeUnit.SECONDS))
        } finally {
            ToolProgress.unbind()
        }
        assertEquals(77, seen.get()?.percent)
        assertEquals(2048L, seen.get()?.speed)
    }

    // The default fields keep the existing call sites compiling with a percent only sample
    @Test
    fun defaultsAreNeutral() {
        val s = ToolProgress.Snap(0)
        assertEquals(0L, s.speed)
        assertEquals("", s.note)
    }

    // The threshold and percent carry the same number a completed download settles on
    @Test
    fun percentIsKeptAsGiven() {
        val got = ArrayList<Int>()
        ToolProgress.scoped({ s -> got.add(s.percent) }) {
            ToolProgress.emit(ToolProgress.Snap(0))
            ToolProgress.emit(ToolProgress.Snap(50))
            ToolProgress.emit(ToolProgress.Snap(100))
        }
        assertEquals(listOf(0, 50, 100), got)
    }
}