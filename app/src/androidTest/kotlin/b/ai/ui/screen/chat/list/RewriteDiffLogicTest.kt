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

/**
 * Pins the pure logic behind the read only rewrite style diff panel.
 *
 * The panel lists the hunk line by line with a file head, the original hunk head and a two column
 * gutter of line numbers. Every changed line wraps its own removed or inserted run in a capsule and
 * the panel keeps a light corner without any shadow. There is no accept or reject any more, so the
 * anchors below cover tokenising, segmentation, the row listing and the run flattening only.
 */

package b.ai.ui.screen.chat.list

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.list.diff.RewriteBodyFontSp
import b.ai.ui.screen.chat.list.diff.RewriteBodyLineSp
import b.ai.ui.screen.chat.list.diff.RewriteChipPadX
import b.ai.ui.screen.chat.list.diff.RewriteChipPadY
import b.ai.ui.screen.chat.list.diff.RewriteMaxParts
import b.ai.ui.screen.chat.list.diff.RewritePanelPadding
import b.ai.ui.screen.chat.list.diff.RewritePanelRadius
import b.ai.ui.screen.chat.list.diff.RewritePart
import b.ai.ui.screen.chat.list.diff.RewriteRange
import b.ai.ui.screen.chat.list.diff.RewriteRun
import b.ai.ui.screen.chat.list.diff.RewriteRunKind
import b.ai.ui.screen.chat.list.diff.RewriteSeg
import b.ai.ui.screen.chat.list.diff.diffHunkHeader
import b.ai.ui.screen.chat.list.diff.diffHunkStart
import b.ai.ui.screen.chat.list.diff.diffPairFromLines
import b.ai.ui.screen.chat.list.diff.diffRowDigits
import b.ai.ui.screen.chat.list.diff.diffRows
import b.ai.ui.screen.chat.list.diff.rewriteChangedCount
import b.ai.ui.screen.chat.list.diff.rewriteGutterWidth
import b.ai.ui.screen.chat.list.diff.rewriteInnerRadius
import b.ai.ui.screen.chat.list.diff.rewriteParts
import b.ai.ui.screen.chat.list.diff.rewriteRangeFragments
import b.ai.ui.screen.chat.list.diff.rewriteRunRanges
import b.ai.ui.screen.chat.list.diff.rewriteRuns
import b.ai.ui.screen.chat.list.diff.rewriteRunsLength
import b.ai.ui.screen.chat.list.diff.rewriteRunsText
import b.ai.ui.screen.chat.list.diff.rewriteSegments
import b.ai.ui.screen.chat.list.diff.rewriteTokens

@RunWith(AndroidJUnit4::class)
class RewriteDiffLogicTest {

    // Tokens keep whitespace runs, word runs and standalone punctuation apart
    @Test
    fun tokensSplitWordsWhitespaceAndPunctuation() {
        assertEquals(listOf("cat", " ", "sat"), rewriteTokens("cat sat"))
        assertEquals(listOf("don't", " ", "stop"), rewriteTokens("don't stop"))
        assertEquals(listOf("a", ",", "b"), rewriteTokens("a,b"))
        assertTrue(rewriteTokens("").isEmpty())
    }

    // An identical pair produces one untouched segment and no change to report
    @Test
    fun identicalTextHasNoParts() {
        val segs = rewriteSegments("same text", "same text")
        assertEquals(1, segs.size)
        assertTrue(segs.single() is RewriteSeg.Same)
        assertTrue(rewriteParts("same text", "same text").isEmpty())
        assertEquals(0, rewriteChangedCount(segs))
    }

    // A pure insertion yields one change with an empty before side
    @Test
    fun pureInsertionKeepsAnEmptyBeforeSide() {
        val parts = rewriteParts("alpha", "alpha beta")
        assertEquals(1, parts.size)
        assertEquals(0, parts.single().id)
        assertEquals("", parts.single().before)
        assertEquals(" beta", parts.single().after)
    }

    // A pure deletion yields one change with an empty after side
    @Test
    fun pureDeletionKeepsAnEmptyAfterSide() {
        val parts = rewriteParts("alpha beta", "alpha")
        assertEquals(1, parts.size)
        assertEquals(" beta", parts.single().before)
        assertEquals("", parts.single().after)
    }

    // A changed word is offered once, both sides carry the single token
    @Test
    fun wordSwapIsOnePart() {
        val parts = rewriteParts("alpha beta", "alpha gamma")
        assertEquals(1, parts.size)
        assertEquals("beta", parts.single().before)
        assertEquals("gamma", parts.single().after)
    }

    // Whitespace picked up by a word swap rides along with that change instead of opening a new one
    @Test
    fun spacingRidesAlongWithTheWordSwap() {
        val parts = rewriteParts("a b", "a  c")
        assertEquals(1, parts.size)
        assertEquals("b", parts.single().before)
        assertEquals(" c", parts.single().after)
    }

    // A spacing only edit never shows up as a change, it stays untouched text
    @Test
    fun spacingOnlyEditIsNotAChange() {
        assertTrue(rewriteParts("a b", "a  b").isEmpty())
        assertEquals(0, rewriteChangedCount(rewriteSegments("a b", "a  b")))
    }

    // Untouched text stays in front of the change that follows it so the paragraph keeps file order
    @Test
    fun untouchedTextKeepsItsPlaceInTheStream() {
        val segs = rewriteSegments("one two three", "ONE two THREE")
        assertEquals(3, segs.size)
        assertTrue(segs[0] is RewriteSeg.Change)
        assertEquals(" two ", (segs[1] as RewriteSeg.Same).text)
        assertTrue(segs[2] is RewriteSeg.Change)
    }

    // Changes are numbered densely in file order
    @Test
    fun partsAreNumberedDenselyInFileOrder() {
        val parts = rewriteParts("one two three", "ONE two THREE")
        assertEquals(2, parts.size)
        assertEquals(listOf(0, 1), parts.map { it.id })
        assertEquals("one", parts[0].before)
        assertEquals("three", parts[1].before)
    }

    // The header counter reports one entry per change and nothing for a clean hunk
    @Test
    fun changeCounterCountsEveryPart() {
        assertEquals(2, rewriteChangedCount(rewriteSegments("one two three", "ONE two THREE")))
        assertEquals(1, rewriteChangedCount(rewriteSegments("alpha", "alpha beta")))
        assertEquals(0, rewriteChangedCount(rewriteSegments("alpha", "alpha")))
    }

    // The whole hunk flattens into one inline stream, untouched text included in place
    @Test
    fun runsCoverTheWholeHunkInOrder() {
        val runs = rewriteRuns(rewriteSegments("one two three", "ONE two THREE"))
        assertEquals(
            listOf(
                RewriteRunKind.Removed,
                RewriteRunKind.Inserted,
                RewriteRunKind.Same,
                RewriteRunKind.Removed,
                RewriteRunKind.Inserted,
            ),
            runs.map { it.kind },
        )
        assertEquals(" two ", rewriteRunsText(runs, RewriteRunKind.Same))
        assertEquals("onethree", rewriteRunsText(runs, RewriteRunKind.Removed))
        assertEquals("ONETHREE", rewriteRunsText(runs, RewriteRunKind.Inserted))
    }

    // An empty side never produces a zero length run, a pure insertion only emits the added text
    @Test
    fun emptySideDoesNotEmitARun() {
        val runs = rewriteRuns(rewriteSegments("alpha", "alpha beta"))
        assertEquals(2, runs.size)
        assertEquals(RewriteRunKind.Same, runs[0].kind)
        assertEquals(RewriteRunKind.Inserted, runs[1].kind)
        assertEquals(" beta", runs[1].text)
        assertTrue(runs.none { it.text.isEmpty() })
    }

    // A pure deletion only emits the removed run, the paragraph has nothing to tint green
    @Test
    fun pureDeletionOnlyEmitsTheRemovedRun() {
        val runs = rewriteRuns(rewriteSegments("alpha beta", "alpha"))
        assertEquals(2, runs.size)
        assertEquals(RewriteRunKind.Same, runs[0].kind)
        assertEquals(RewriteRunKind.Removed, runs[1].kind)
        assertEquals("", rewriteRunsText(runs, RewriteRunKind.Inserted))
    }

    // Neighbouring runs of the same kind merge so the paragraph carries fewer spans
    @Test
    fun adjacentRunsOfTheSameKindMerge() {
        val segs =
            listOf(
                RewriteSeg.Same("a "),
                RewriteSeg.Same("b "),
                RewriteSeg.Change(RewritePart(0, "old", "new")),
            )
        val runs = rewriteRuns(segs)
        assertEquals(3, runs.size)
        assertEquals("a b ", runs[0].text)
        assertEquals(RewriteRunKind.Removed, runs[1].kind)
        assertEquals(RewriteRunKind.Inserted, runs[2].kind)
    }

    // Both sides of every change survive the flattening, nothing is silently dropped
    @Test
    fun runsKeepBothSidesOfEveryChange() {
        val segs = rewriteSegments("alpha beta gamma", "alpha BETA gamma")
        val runs = rewriteRuns(segs)
        assertEquals("beta", rewriteRunsText(runs, RewriteRunKind.Removed))
        assertEquals("BETA", rewriteRunsText(runs, RewriteRunKind.Inserted))
        assertEquals("alpha  gamma", rewriteRunsText(runs, RewriteRunKind.Same))
    }

    // A clean hunk flattens into one untouched run and no tinted span at all
    @Test
    fun cleanHunkFlattensIntoOneUntouchedRun() {
        val runs = rewriteRuns(rewriteSegments("same text", "same text"))
        assertEquals(1, runs.size)
        assertEquals(RewriteRunKind.Same, runs[0].kind)
        assertEquals("same text", runs[0].text)
    }

    // Unified hunk lines split into the old and the new side, markers and elisions are skipped
    @Test
    fun hunkLinesBecomeTheBeforeAfterPair() {
        val (before, after) = diffPairFromLines(
            listOf(
                "@@ -1,2 +1,2 @@",
                " keep",
                "-old",
                "+new",
                "\u2026 12 more lines",
            ),
        )
        assertEquals("keep\nold\n", before)
        assertEquals("keep\nnew\n", after)
    }

    // Huge hunks skip the table walk and fall back to one whole replacement
    @Test
    fun hugeHunksFallBackToWholeReplacement() {
        val before = (1..1200).joinToString(" ") { "a$it" }
        val after = (1..1200).joinToString(" ") { "b$it" }
        val parts = rewriteParts(before, after)
        assertTrue("too many parts: ${parts.size}", parts.size <= RewriteMaxParts)
        assertTrue("the fallback must keep a change", parts.isNotEmpty())
        assertEquals(parts.size, rewriteChangedCount(rewriteSegments(before, after)))
    }

    // The panel keeps a light corner and the well shrinks it by the padding
    @Test
    fun panelRadiusShrinksForTheInnerWell() {
        assertEquals(10, RewritePanelRadius)
        assertEquals(6, RewritePanelPadding)
        assertEquals(4, rewriteInnerRadius(RewritePanelRadius))
        // The inner radius never drops under the reference floor of four
        assertEquals(4, rewriteInnerRadius(6))
        assertEquals(4, rewriteInnerRadius(4))
        assertEquals(16, rewriteInnerRadius(22))
    }

    // The body text runs at about sixty percent of the old size with a much airier pitch
    @Test
    fun bodyTextShrinksAndThePitchGrows() {
        assertEquals(8.5f, RewriteBodyFontSp, 1e-6f)
        assertEquals(20f, RewriteBodyLineSp, 1e-6f)
        // The line box is well past twice the glyph size, which is the airy listing look
        assertTrue(RewriteBodyLineSp > RewriteBodyFontSp * 2f)
        // The chip hugs the glyph so the capsule wraps the run instead of floating around it
        assertEquals(2f, RewriteChipPadX, 1e-6f)
        assertEquals(0.5f, RewriteChipPadY, 1e-6f)
        assertTrue(RewriteChipPadX <= 2f)
    }

    // A hunk head keeps the original range visible above the listing
    @Test
    fun hunkHeadIsPrintedVerbatim() {
        val lines = listOf("@@ -12,4 +12,5 @@", " keep", "-old", "+new")
        assertEquals("@@ -12,4 +12,5 @@", diffHunkHeader(lines))
        assertEquals(12, diffHunkStart(lines))
        // A diff without any hunk head has nothing to print and starts counting at one
        assertNull(diffHunkHeader(listOf("+only add")))
        assertEquals(1, diffHunkStart(listOf("+only add")))
    }

    // Rows of the listing carry both line numbers, the changed pair shares one starting row
    @Test
    fun rowsCarryTheirLineNumbersAndRuns() {
        val rows = diffRows(listOf("@@ -5,3 +5,3 @@", " keep", "-old", "+new", " tail"))
        assertEquals(3, rows.size)
        // The head itself is not a row, the first body row starts at line five
        assertEquals(5, rows[0].oldNo)
        assertEquals(5, rows[0].newNo)
        assertEquals(RewriteRunKind.Same, rows[0].runs.single().kind)
        // The change sits on one row, the removal in front and the insertion behind it
        assertEquals(6, rows[1].oldNo)
        assertEquals(6, rows[1].newNo)
        assertEquals(listOf(RewriteRunKind.Removed, RewriteRunKind.Inserted), rows[1].runs.map { it.kind })
        assertEquals("old", rows[1].runs[0].text)
        assertEquals("new", rows[1].runs[1].text)
        assertEquals(7, rows[2].oldNo)
        assertEquals(7, rows[2].newNo)
    }

    // The elision marker of the unified writer keeps no line number and reads as plain text
    @Test
    fun elisionMarkerStaysNumberless() {
        val rows = diffRows(listOf("@@ -1,2 +1,2 @@", " a", " \u2026省略 20 行", "+b"))
        assertEquals(3, rows.size)
        assertNull(rows[1].oldNo)
        assertNull(rows[1].newNo)
        assertTrue(rows[1].elided)
        assertEquals(RewriteRunKind.Same, rows[1].runs.single().kind)
    }

    // An empty line of either side still occupies a row so the listing never collapses
    @Test
    fun emptyLinesStillOccupyARow() {
        val rows = diffRows(listOf("@@ -1,1 +1,1 @@", "-", "+"))
        assertEquals(1, rows.size)
        assertEquals(" ", rows.single().runs[0].text)
        assertEquals(" ", rows.single().runs[1].text)
    }

    // A removal block longer than its insertion block leaves the surplus removals on their own rows
    @Test
    fun surplusRemovalsKeepTheirOwnRows() {
        val rows = diffRows(listOf("@@ -1,3 +1,1 @@", "-a", "-b", "-c", "+z"))
        assertEquals(3, rows.size)
        assertEquals(listOf(RewriteRunKind.Removed, RewriteRunKind.Inserted), rows[0].runs.map { it.kind })
        assertEquals(1, rows[0].oldNo)
        assertEquals(1, rows[0].newNo)
        // The two leftovers stay old side only and keep counting the old file
        assertEquals(2, rows[1].oldNo)
        assertNull(rows[1].newNo)
        assertEquals(RewriteRunKind.Removed, rows[1].runs.single().kind)
        assertEquals(3, rows[2].oldNo)
        assertNull(rows[2].newNo)
    }

    // A pure insertion block without any removal is never touched by the pairing pass
    @Test
    fun pureInsertionKeepsOneRowPerLine() {
        val rows = diffRows(listOf("@@ -1,1 +1,3 @@", "+a", "+b"))
        assertEquals(2, rows.size)
        assertNull(rows[0].oldNo)
        assertEquals(1, rows[0].newNo)
        assertEquals(2, rows[1].newNo)
        assertEquals(RewriteRunKind.Inserted, rows[1].runs.single().kind)
    }

    // The gutter pads both columns to the widest number of the hunk, never under two digits
    @Test
    fun gutterFollowsTheWidestNumber() {
        assertEquals(2, diffRowDigits(diffRows(listOf("@@ -1,1 +1,1 @@", " a"))))
        assertEquals(4, diffRowDigits(diffRows(listOf("@@ -1200,1 +1200,1 @@", " a"))))
        assertEquals(2, diffRowDigits(emptyList()))
        assertEquals(16, rewriteGutterWidth(2))
        assertEquals(26, rewriteGutterWidth(4))
    }

    // Changed runs become character ranges over the flattened paragraph, untouched text is skipped
    @Test
    fun changedRunsBecomeCharacterRanges() {
        val runs =
            listOf(
                RewriteRun(RewriteRunKind.Same, "ab"),
                RewriteRun(RewriteRunKind.Removed, "cd"),
                RewriteRun(RewriteRunKind.Inserted, "efg"),
                RewriteRun(RewriteRunKind.Same, "hi"),
            )
        val ranges = rewriteRunRanges(runs)
        assertEquals(2, ranges.size)
        assertEquals(RewriteRange(2, 4, RewriteRunKind.Removed), ranges[0])
        assertEquals(RewriteRange(4, 7, RewriteRunKind.Inserted), ranges[1])
        assertEquals(9, rewriteRunsLength(runs))
        // A clean hunk has nothing to highlight and no length at all when it is empty
        assertTrue(rewriteRunRanges(listOf(RewriteRun(RewriteRunKind.Same, "same"))).isEmpty())
        assertEquals(0, rewriteRunsLength(emptyList()))
    }

    // A run that wraps over two lines is cloned into one fragment per line like the reference chip
    @Test
    fun wrappedRunSplitsIntoOneFragmentPerLine() {
        val range = RewriteRange(2, 12, RewriteRunKind.Inserted)
        val starts = listOf(0, 6, 10)
        val ends = listOf(6, 10, 15)
        val frags = rewriteRangeFragments(range, starts, ends)
        assertEquals(3, frags.size)
        assertEquals(RewriteRange(2, 6, RewriteRunKind.Inserted), frags[0])
        assertEquals(RewriteRange(6, 10, RewriteRunKind.Inserted), frags[1])
        assertEquals(RewriteRange(10, 12, RewriteRunKind.Inserted), frags[2])
    }

    // An empty range and a range outside every line produce no fragment at all
    @Test
    fun emptyAndDetachedRangesProduceNoFragment() {
        assertTrue(rewriteRangeFragments(RewriteRange(3, 3, RewriteRunKind.Removed), listOf(0), listOf(5)).isEmpty())
        assertTrue(rewriteRangeFragments(RewriteRange(9, 4, RewriteRunKind.Removed), listOf(0), listOf(5)).isEmpty())
        assertTrue(rewriteRangeFragments(RewriteRange(8, 12, RewriteRunKind.Removed), listOf(0), listOf(5)).isEmpty())
    }

    // A fragment never reaches past the end of its own line even when a line end is missing
    @Test
    fun fragmentsStayInsideTheirLine() {
        val range = RewriteRange(0, 8, RewriteRunKind.Removed)
        val frags = rewriteRangeFragments(range, listOf(0, 4), listOf(4))
        assertEquals(1, frags.size)
        assertEquals(RewriteRange(0, 4, RewriteRunKind.Removed), frags[0])
    }

    // The rewrite style ships off and can be switched on by hand
    @Test
    fun theRewriteStyleSwitchShipsOffByDefault() {
        assertFalse("the rewrite diff must default to off", Cfg.seNewDiff)
        assertFalse("the shipped constant must stay off", Cfg.SeDefaults.NewDiff)
        Cfg.seNewDiff = false
        assertFalse("turning the switch off must persist", Cfg.seNewDiff)
        Cfg.seNewDiff = true
        assertTrue("the switch can be turned back on", Cfg.seNewDiff)
    }
}