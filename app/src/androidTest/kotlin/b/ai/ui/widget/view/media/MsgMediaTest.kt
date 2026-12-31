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

// Instrumented tests for the chat stream media cards.
// The scanner decides whether a bubble shows a player at all, so its two rules are pinned
// here: only files that exist count, and image suffixes belong to MsgPics, not to us.
package b.ai.ui.widget.view.media

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class MsgMediaTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val made = ArrayList<File>()

    @After
    fun clean() {
        made.forEach { runCatching { it.delete() } }
        made.clear()
    }

    /** Create a small file inside the app cache and return its absolute path. */
    private fun touch(name: String, bytes: Int = 16): String {
        val f = File(ctx.cacheDir, name)
        f.writeBytes(ByteArray(bytes))
        made.add(f)
        return f.absolutePath
    }

    @Test
    fun videoSuffixIsRecognised() {
        assertTrue(MsgMedia.isVideo("/x/a.mp4"))
        assertTrue(MsgMedia.isVideo("/x/a.MKV"))
        assertFalse(MsgMedia.isVideo("/x/a.wav"))
        assertFalse(MsgMedia.isVideo("/x/a.png"))
        assertFalse(MsgMedia.isVideo("/x/a"))
    }

    @Test
    fun existingVideoPathIsScanned() {
        val p = touch("card-a.mp4")
        assertEquals(listOf(p), MsgMedia.scan("已生成视频\n$p\n可直接预览"))
    }

    @Test
    fun existingAudioPathIsScanned() {
        val p = touch("card-a.wav")
        assertEquals(listOf(p), MsgMedia.scan(p))
    }

    @Test
    fun missingFileIsNotScanned() {
        val gone = File(ctx.cacheDir, "card-missing.mp4").absolutePath
        assertTrue("path must not exist for this case", MsgMedia.scan(gone).isEmpty())
    }

    @Test
    fun emptyFileIsNotScanned() {
        // A zero byte artifact is a failed render; showing a player for it would be a lie
        val p = touch("card-empty.mp4", bytes = 0)
        assertTrue(MsgMedia.scan(p).isEmpty())
    }

    @Test
    fun imageSuffixesAreLeftToMsgPics() {
        val p = touch("card-a.png")
        assertTrue("png belongs to the image scanner", MsgMedia.scan(p).isEmpty())
        // And the image scanner actually claims it
        assertEquals(listOf(p), MsgPics.scan(p))
    }

    @Test
    fun markdownImageSyntaxIsNotAmediaPath() {
        val p = touch("card-md.mp4")
        assertTrue("we only claim bare paths", MsgMedia.scan("![alt]($p)").isEmpty())
    }

    @Test
    fun limitCapsHowManyCardsOneBubbleShows() {
        val list = (1..5).map { touch("card-limit-$it.mp4") }
        val found = MsgMedia.scan(list.joinToString("\n"), limit = 2)
        assertEquals(2, found.size)
    }

    @Test
    fun duplicatePathAppearsOnce() {
        val p = touch("card-dup.mp4")
        assertEquals(1, MsgMedia.scan("$p\n$p").size)
    }

    @Test
    fun fileUriPrefixIsStripped() {
        val p = touch("card-uri.mp4")
        assertEquals(listOf(p), MsgMedia.scan("file://$p"))
    }

    @Test
    fun timeTextFormatsMinutesAndSeconds() {
        assertEquals("--:--", MsgMedia.timeText(0L))
        assertEquals("0:00", MsgMedia.timeText(400L))
        assertEquals("0:07", MsgMedia.timeText(7_000L))
        assertEquals("1:05", MsgMedia.timeText(65_000L))
        assertEquals("12:00", MsgMedia.timeText(720_000L))
    }

    @Test
    fun attachHandoffCarriesOnePathAtATime() {
        MediaAttach.want.value = null
        MediaAttach.send("/tmp/x.mp4")
        assertEquals("/tmp/x.mp4", MediaAttach.want.value)
        // The consumer clears it so the same file is not attached twice by one recomposition
        MediaAttach.want.value = null
        assertEquals(null, MediaAttach.want.value)
    }

    @Test
    fun playerSwitchOpensAndCloses() {
        MediaView.open("/tmp/y.wav")
        assertEquals("/tmp/y.wav", MediaView.path.value)
        MediaView.close()
        assertEquals(null, MediaView.path.value)
    }
}