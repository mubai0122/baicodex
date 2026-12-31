/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-20
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the platform routing helpers in the unified importer.
 *
 * The user pastes one blob without labelling where each link came from, so link splitting,
 * platform detection and the "import all / pick some" filter are the three things that must never
 * guess wrong. All of them are pure functions and are pinned here.
 */

package b.ai.core.data.io

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.core.data.io.import.ShareImport
import b.ai.core.data.io.store.ShareLine
import b.ai.core.data.io.store.SharePlatform

class ShareImportTest {

    /** One link per line is the normal paste shape */
    @Test
    fun newlineSeparatedLinksAreSplit() {
        val text = "https://chatgpt.com/share/abc123def456\nhttps://www.doubao.com/thread/abcdef123\n"
        assertEquals(
            listOf("https://chatgpt.com/share/abc123def456", "https://www.doubao.com/thread/abcdef123"),
            ShareImport.splitLinks(text)
        )
    }

    /** Chat apps sometimes join links with spaces on one line */
    @Test
    fun spaceSeparatedLinksAreSplit() {
        val text = "https://gemini.google.com/share/abc123def https://chat.deepseek.com/share/abc123def"
        assertEquals(2, ShareImport.splitLinks(text).size)
    }

    /** Trailing and leading whitespace around a link is not part of the link */
    @Test
    fun surroundingWhitespaceIsTrimmed() {
        assertEquals(listOf("https://a.example/x"), ShareImport.splitLinks("  https://a.example/x  "))
    }

    /** The same link pasted twice must not be imported twice */
    @Test
    fun duplicateLinksAreDropped() {
        val text = "https://a.example/x\nhttps://a.example/x"
        assertEquals(1, ShareImport.splitLinks(text).size)
    }

    /** A blank paste yields no links instead of one empty entry */
    @Test
    fun blankTextYieldsNoLinks() {
        assertTrue(ShareImport.splitLinks("   \n  \t ").isEmpty())
    }

    /** Each host routes to its own platform */
    @Test
    fun detectRoutesEachHost() {
        assertEquals(SharePlatform.CHATGPT, ShareImport.detect("https://chatgpt.com/share/abc123def456"))
        assertEquals(SharePlatform.GEMINI, ShareImport.detect("https://gemini.google.com/share/abc123def"))
        assertEquals(SharePlatform.DOUBAO, ShareImport.detect("https://www.doubao.com/thread/abcdef123"))
        assertEquals(SharePlatform.DEEPSEEK, ShareImport.detect("https://chat.deepseek.com/share/abc123def"))
    }

    /** A host no importer claims reports null so the caller can show an error line */
    @Test
    fun detectRejectsUnknownHost() {
        assertNull(ShareImport.detect("https://example.com/share/abc123def"))
    }

    /** The id lookup goes through the platform that detect picked */
    @Test
    fun idOfMatchesTheChosenPlatform() {
        val link = "https://www.doubao.com/thread/abcdef123"
        val platform = ShareImport.detect(link)!!
        assertEquals("abcdef123", ShareImport.idOf(link, platform))
    }

    /** A null set means import everything that was scanned */
    @Test
    fun pickNullMeansAll() {
        val all = entries()
        assertEquals(all, ShareImport.pick(all, null))
    }

    /** A subset keeps only the picked links, in scan order */
    @Test
    fun pickSubsetKeepsScanOrder() {
        val all = entries()
        val out = ShareImport.pick(all, setOf("https://www.doubao.com/thread/abcdef123"))
        assertEquals(1, out.size)
        assertEquals(SharePlatform.DOUBAO, out[0].platform)
    }

    /** An empty set means the user unticked everything, so nothing is imported */
    @Test
    fun pickEmptySetYieldsNothing() {
        assertTrue(ShareImport.pick(entries(), emptySet()).isEmpty())
    }

    /** Three entries used by the picker assertions */
    private fun entries(): List<ShareImport.Entry> = listOf(
        ShareImport.Entry(
            link = "https://chatgpt.com/share/abc123def456",
            platform = SharePlatform.CHATGPT,
            title = "一",
            lines = listOf(ShareLine(user = true, text = "问"))
        ),
        ShareImport.Entry(
            link = "https://www.doubao.com/thread/abcdef123",
            platform = SharePlatform.DOUBAO,
            title = "二",
            lines = listOf(ShareLine(user = true, text = "问"))
        )
    )
} //unified importer routing