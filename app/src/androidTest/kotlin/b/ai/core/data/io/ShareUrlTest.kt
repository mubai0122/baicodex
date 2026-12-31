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
 * Instrumented tests for share link extraction across all four importers.
 *
 * Every board exposes the share id at the end of its own route and each one has its own set of
 * route words that must not be mistaken for an id. A wrong id only shows up as a 400 from a
 * remote host, so each host, filler segment, query shape and rejection case is pinned here.
 */

package b.ai.core.data.io

import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.core.data.io.import.ChatGptImport
import b.ai.core.data.io.import.GeminiImport
import b.ai.core.data.io.import.cn.DeepSeekShareImport
import b.ai.core.data.io.import.cn.DoubaoImport

class ShareUrlTest {

    /** Canonical ChatGPT share link */
    @Test
    fun chatGptHostLinkYieldsId() {
        assertEquals("abc123def456", ChatGptImport.shareId("https://chatgpt.com/share/abc123def456"))
    }

    /** Legacy openai host carries the same route */
    @Test
    fun legacyOpenAiHostYieldsId() {
        assertEquals("abc123def456", ChatGptImport.shareId("https://chat.openai.com/share/abc123def456"))
    }

    /** The /c/ route word is a filler and must not be returned as the id */
    @Test
    fun chatGptRouteWordIsSkipped() {
        assertEquals("abc123def456", ChatGptImport.shareId("https://chatgpt.com/c/abc123def456"))
    }

    /** A page route ending in a file name is never a share id */
    @Test
    fun chatGptFileSegmentIsRejected() {
        assertEquals("", ChatGptImport.shareId("https://chatgpt.com/index.html"))
    }

    /** Foreign hosts are refused before any request is made */
    @Test
    fun chatGptForeignHostIsRejected() {
        assertEquals("", ChatGptImport.shareId("https://example.com/share/abc123def456"))
    }

    /** Canonical Gemini share link */
    @Test
    fun geminiHostLinkYieldsId() {
        assertEquals("abc123def", GeminiImport.shareId("https://gemini.google.com/share/abc123def"))
    }

    /** The short g.co link carries two filler words before the id */
    @Test
    fun geminiShortLinkYieldsId() {
        assertEquals("abc123def", GeminiImport.shareId("https://g.co/gemini/share/abc123def"))
    }

    /** Gemini share links often drag a language query along */
    @Test
    fun geminiQueryIsDropped() {
        assertEquals("abc123def", GeminiImport.shareId("https://gemini.google.com/share/abc123def?hl=zh"))
    }

    /** Canonical Doubao link, the thread word is filler */
    @Test
    fun doubaoHostLinkYieldsToken() {
        assertEquals("abcdef123", DoubaoImport.shareId("https://www.doubao.com/thread/abcdef123"))
    }

    /** Doubao links carry tracking parameters that belong to the page, not the token */
    @Test
    fun doubaoQueryIsDropped() {
        assertEquals("abcdef123", DoubaoImport.shareId("https://www.doubao.com/thread/abcdef123?from=share"))
    }

    /** DeepSeek puts the id in the path */
    @Test
    fun deepSeekPathLinkYieldsId() {
        assertEquals("abc123def", DeepSeekShareImport.shareId("https://chat.deepseek.com/share/abc123def"))
    }

    /** DeepSeek share links may carry the id as a query field instead */
    @Test
    fun deepSeekQueryLinkYieldsId() {
        assertEquals("abc123def", DeepSeekShareImport.shareId("https://chat.deepseek.com/share?share_id=abc123def"))
    }

    /** A bare id pasted on its own is still usable */
    @Test
    fun bareIdIsAccepted() {
        assertEquals("abc123def456", ChatGptImport.shareId("abc123def456"))
        assertEquals("abc123def", GeminiImport.shareId("abc123def"))
        assertEquals("abcdef123", DoubaoImport.shareId("abcdef123"))
        assertEquals("abc123def", DeepSeekShareImport.shareId("abc123def"))
    }

    /** Blank input is not a link for any board */
    @Test
    fun blankInputYieldsEmpty() {
        assertEquals("", ChatGptImport.shareId("  "))
        assertEquals("", GeminiImport.shareId(""))
        assertEquals("", DoubaoImport.shareId("   "))
        assertEquals("", DeepSeekShareImport.shareId(""))
    }
} //share link extraction
