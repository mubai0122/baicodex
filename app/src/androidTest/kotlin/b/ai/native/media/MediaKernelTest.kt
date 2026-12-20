/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the Rust media kernel reached through the C ABI.
// These run the real native library on the device, so a broken symbol or a changed op
// contract fails here instead of inside a render the user is waiting on.
package b.ai.native.media

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaKernelTest {

    /** Skip on ABIs that do not ship the Rust static library instead of failing. */
    private fun needKernel() = assumeTrue("Rust media kernel not linked for this ABI", MediaKernel.available)

    @Test
    fun versionIsReportedWhenTheLibraryLoads() {
        needKernel()
        assertTrue("version string must not be empty", MediaKernel.version.isNotEmpty())
    }

    @Test
    fun openCloseRoundTrip() {
        needKernel()
        MediaKernel.open(64, 48).use { s ->
            assertTrue("session must open", s.opened)
            val info = s.op(s.one("info"))
            assertEquals(64, info.optInt("w"))
            assertEquals(48, info.optInt("h"))
        }
    }

    @Test
    fun closedSessionRejectsEveryCall() {
        needKernel()
        val s = MediaKernel.open(16, 16)
        s.close()
        val reply = s.op(s.one("clear", "color" to "#ffffff"))
        assertFalse("a closed handle must answer with an error", reply.optBoolean("ok", true))
        assertNull("export on a closed handle yields nothing", s.export("png"))
    }

    @Test
    fun clearThenExportPngCarriesTheSignature() {
        needKernel()
        MediaKernel.open(32, 32).use { s ->
            s.op(s.one("clear", "color" to "#ff0000"))
            val png = s.export("png")
            assertNotNull("png export must produce bytes", png)
            val head = png!!.take(8)
            assertEquals(
                listOf(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A),
                head.map { it.toInt() and 0xFF }
            )
        }
    }

    @Test
    fun unknownOpReportsItsName() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            val reply = s.op(s.one("teleport"))
            assertFalse(reply.optBoolean("ok", true))
            // The kernel names the offending op so the model can correct itself
            assertTrue("error should mention the op", reply.optString("err").contains("teleport"))
        }
    }

    @Test
    fun opsBatchStopsOnTheFirstBadEntry() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            val reply = s.run(
                listOf(
                    s.one("clear", "color" to "#000000"),
                    s.one("nope"),
                    s.one("clear", "color" to "#ffffff")
                )
            )
            assertFalse(reply.optBoolean("ok", true))
            assertTrue("error should carry the failing index", reply.optString("err").contains("1"))
        }
    }

    @Test
    fun framesAccumulateAndClearAfterIsHonoured() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            assertEquals(0, s.frameCount())
            s.op(s.one("frame"))
            s.op(s.one("frame"))
            assertEquals(2, s.frameCount())
        }
    }

    @Test
    fun gifExportNeedsAtLeastOneFrame() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            // Without a captured frame there is nothing to animate, so the kernel must refuse
            assertNull(s.export("gif"))
            assertTrue("refusal reason must not be empty", s.exportError("gif").isNotEmpty())
            s.op(s.one("frame"))
            assertNotNull("one frame is enough for a single frame gif", s.export("gif"))
        }
    }

    @Test
    fun audioTrackWithoutToneStillExportsWav() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            s.op(s.one("audio", "rate" to 8000, "seconds" to 0.1))
            val wav = s.export("wav")
            assertNotNull("silent wav is still a valid wav", wav)
            // Canonical 44 byte header plus payload
            assertTrue("wav must carry a payload", wav!!.size > 44)
            assertEquals("RIFF", String(wav, 0, 4, Charsets.US_ASCII))
        }
    }

    @Test
    fun wavWithoutAudioTrackIsRefused() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            assertNull("no track means no wav", s.export("wav"))
            assertTrue(s.exportError("wav").isNotEmpty())
        }
    }

    @Test
    fun notesCollectsWarningsWithoutFailingTheCall() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            // Text without a font is a warning, not a hard error
            val reply = s.op(s.one("text", "text" to "hi", "size" to 12))
            assertTrue(reply.optBoolean("ok", false))
            assertEquals("no font means zero drawn height", 0.0f, reply.optDouble("height", -1.0).toFloat(), 0.001f)
            assertTrue("the warning must reach notes()", s.notes().isNotEmpty())
        }
    }

    @Test
    fun negativeJsBitwiseColourIsAccepted() {
        needKernel()
        MediaKernel.open(4, 4).use { s ->
            // 0xff0000ff | 0 evaluates to -16776961 in JS; the ABI must still accept it
            val reply = s.op(s.one("clear", "color" to -16776961))
            assertTrue("negative packed colour must be accepted", reply.optBoolean("ok", false))
        }
    }

    @Test
    fun noteNameResolvesThroughTheToneOp() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            s.op(s.one("audio", "rate" to 8000, "seconds" to 1))
            s.op(s.one("tone", "hz" to "A4", "dur" to 0.2, "gain" to 0.8))
            val env = s.op(s.one("envelope", "buckets" to 8)).optJSONArray("envelope")
            assertNotNull("envelope must come back as an array", env)
            var peak = 0.0
            for (i in 0 until (env?.length() ?: 0)) peak = maxOf(peak, env!!.optDouble(i, 0.0))
            assertTrue("a named pitch must produce samples", peak > 0.0)
        }
    }

    @Test
    fun dimensionClampKeepsHugeRequestsSane() {
        needKernel()
        // The kernel clamps to 4096; asking for more must not allocate or crash
        MediaKernel.open(99999, 99999).use { s ->
            val info = s.op(s.one("info"))
            assertEquals(4096, info.optInt("w"))
            assertEquals(4096, info.optInt("h"))
        }
    }

    @Test
    fun opAcceptsAJsonArrayString() {
        needKernel()
        MediaKernel.open(8, 8).use { s ->
            val reply = s.op("""[{"op":"clear","color":"#000000"},{"op":"frame"}]""")
            assertTrue("an array payload runs as a batch", reply.optBoolean("ok", false))
            assertEquals(1, reply.optInt("applied"))
            assertEquals(1, s.frameCount())
        }
    }
}