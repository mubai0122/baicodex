/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01 20:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the mention scanner that runs on every keystroke of the composer.
package b.ai.ui.screen.chat.at

import androidx.compose.ui.text.AnnotatedString
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The composer reparses the whole draft on every input event, so the scanner has to stay linear
 * and has to keep agreeing with the regex it replaced.
 */
@RunWith(AndroidJUnit4::class)
class MentionPerfTest {

    // The hand written scanner must produce exactly what the regex produces on ordinary text
    @Test
    fun scannerAgreesWithTheRegex() {
        val samples =
            listOf(
                "帮我看下 @猪肉的技能 这个",
                "@a @b@c 文本",
                "no mention here",
                "@",
                "@@",
                "@ spaced",
                "tail @x",
                "@" + "x".repeat(40) + " tail",
                "@" + "x".repeat(39) + " tail",
                "line1\n@tok\nline2",
                "@带着中文名字的工具 ",
            )
        samples.forEach { s ->
            val byRegex = MENTION_RE.findAll(s).map { it.range.first until it.range.last + 1 }.toList()
            assertEquals("mismatch on $s", byRegex, mentionRanges(s))
        }
    }

    // The 40 char payload cap has to be counted from the '@', one char past it ends the token
    @Test
    fun payloadIsCappedAtFortyChars() {
        val long = "@" + "x".repeat(50)
        val hit = mentionRanges(long).single()
        assertEquals(0, hit.first)
        assertEquals(40, hit.last)
    }

    // A lone '@' is never a mention, and a stop char right after it leaves nothing to highlight
    @Test
    fun loneAtIsNotAMention() {
        assertTrue(mentionRanges("@").isEmpty())
        assertTrue(mentionRanges("a @ b").isEmpty())
    }

    // Backing into the token is limited to the payload window, so the middle of a huge single line
    // never walks the whole draft on one delete
    @Test
    fun lookupAroundAnIndexStaysInsideTheWindow() {
        val filler = "z".repeat(2000)
        val text = "$filler@tok $filler"
        val hit = mentionAt(text, text.indexOf("to") + 1)
        assertEquals(text.indexOf('@'), hit?.first)
        assertEquals(text.indexOf(' ') - 1, hit?.last)
        assertNull(mentionAt(text, 500))
    }

    // Deleting inside a mention removes the whole token, deleting next to it removes one char
    @Test
    fun atomicDeleteOnlyTouchesTheToken() {
        val before = "帮我看下 @猪肉的技能 这个"
        val deletingInside = "帮我看下 @猪肉的技 这个"
        assertEquals("帮我看下  这个", atomicMentionDelete(before, deletingInside))

        val deletingElsewhere = "帮我看下 @猪肉的技能 这"
        assertEquals(deletingElsewhere, atomicMentionDelete(before, deletingElsewhere))
    }

    // Deleting the '@' itself takes the token along instead of leaving the payload behind
    @Test
    fun atomicDeleteFromTheAtRemovesTheToken() {
        val before = "看 @tok 完"
        assertEquals("看  完", atomicMentionDelete(before, "看 tok 完"))
    }

    // A multi char change is not a delete, the text passes through untouched
    @Test
    fun atomicDeleteIgnoresMultiCharEdits() {
        assertEquals("abc", atomicMentionDelete("ab", "abc"))
        assertEquals("x", atomicMentionDelete("", "x"))
    }

    // Every mention span has to be styled, the highlighted range matches the token text
    @Test
    fun visualTransformationStylesEachMention() {
        val text = "@a 文本 @bb"
        val out = mentionVisual().filter(AnnotatedString(text))
        val spans = out.text.spanStyles
        assertEquals(2, spans.size)
        assertEquals("@a", text.substring(spans[0].start, spans[0].end))
        assertEquals("@bb", text.substring(spans[1].start, spans[1].end))
        assertEquals(out.text.text, text)
    }

    // The same text filtered twice has to return the very same result, Compose calls it twice
    @Test
    fun visualTransformationMemoizesTheLastText() {
        val text = "@a 文本"
        val first = mentionVisual().filter(AnnotatedString(text))
        val second = mentionVisual().filter(AnnotatedString(text))
        assertTrue(first === second)
    }

    // A slash token only lives at the head of the draft and never spans more than forty chars
    @Test
    fun slashTokenReadsOnlyTheHeadOfTheDraft() {
        assertEquals("/stat", slashToken("  /stat"))
        assertEquals("/stat", slashToken(" /stat"))
        assertNull(slashToken("文本然后 /stat"))
        assertNull(slashToken("/stat 后面有空格"))
        assertNull(slashToken("/" + "x".repeat(40)))
        assertNull(slashToken(""))
        assertNull(slashToken("   "))
    }

    // A huge draft must not be copied or scanned by the per keystroke helpers
    @Test
    fun hugeDraftStaysCheap() {
        val huge = "x".repeat(300_000)
        // No '@' at all: the lookup must return without ever cutting the tail off the draft
        assertNull(mentionOf("$huge\nend"))
        // Slash only looks at the head, the huge tail never gets copied into a trimmed string
        assertNull(slashToken("$huge\n/x"))
        // Only the mentions are styled, the huge body stays untouched inside the same string
        val text = "$huge\n@tail"
        val out = mentionVisual().filter(AnnotatedString(text))
        assertEquals(1, out.text.spanStyles.size)
        assertEquals(300_001, out.text.spanStyles[0].start)
        assertEquals(300_006, out.text.spanStyles[0].end)
        // A short token after a huge line is still resolved, only its text is copied
        assertEquals("tail", mentionOf(text)?.token)
    }
}