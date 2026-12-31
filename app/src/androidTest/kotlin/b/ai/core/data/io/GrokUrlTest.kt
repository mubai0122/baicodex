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
 * Instrumented tests for share link extraction.
 *
 * The id sits at the end of two different routes, one of them on a second host, and a user pasting
 * from a browser often drags a query string or a trailing slash along. Getting this wrong is
 * invisible until the request comes back 400, so every shape is pinned here.
 */

package b.ai.core.data.io

import org.junit.Assert.assertEquals
import org.junit.Test
import b.ai.core.data.io.import.GrokImport

class GrokUrlTest {

    /** Canonical grok.com share link */
    @Test
    fun grokHostLinkYieldsId() {
        assertEquals(
            "0f1e2d3c-4b5a-6978-8a9b-0c1d2e3f4a5b",
            GrokImport.shareId("https://grok.com/share/0f1e2d3c-4b5a-6978-8a9b-0c1d2e3f4a5b")
        )
    }

    /** The x.com route wraps the same id behind two extra path segments */
    @Test
    fun xHostLinkYieldsId() {
        assertEquals("abc123", GrokImport.shareId("https://x.com/i/grok/share/abc123"))
    }

    /** A trailing slash is normal after copying from a browser */
    @Test
    fun trailingSlashIsTolerated() {
        assertEquals("abc123", GrokImport.shareId("https://grok.com/share/abc123/"))
    }

    /** Query strings belong to the share page, not to the id */
    @Test
    fun queryStringIsDropped() {
        assertEquals("abc123", GrokImport.shareId("https://grok.com/share/abc123?utm_source=copy"))
    }

    /** A fragment is dropped the same way a query is */
    @Test
    fun fragmentIsDropped() {
        assertEquals("abc123", GrokImport.shareId("https://grok.com/share/abc123#top"))
    }

    /** Links pasted without a scheme still work, people copy the bare address */
    @Test
    fun missingSchemeStillParses() {
        assertEquals("abc123", GrokImport.shareId("grok.com/share/abc123"))
    }

    /** Surrounding whitespace from a share sheet must not become part of the id */
    @Test
    fun surroundingWhitespaceIsTrimmed() {
        assertEquals("abc123", GrokImport.shareId("  https://grok.com/share/abc123  "))
    }

    /** A host that is not Grok or X is refused before any request is made */
    @Test
    fun foreignHostIsRejected() {
        assertEquals("", GrokImport.shareId("https://example.com/share/abc123"))
    }

    /** An empty field is not a link */
    @Test
    fun blankInputYieldsEmpty() {
        assertEquals("", GrokImport.shareId(""))
        assertEquals("", GrokImport.shareId("   "))
    }

    /** A share page with no id at all has nothing to request */
    @Test
    fun routeWithoutIdYieldsEmpty() {
        assertEquals("", GrokImport.shareId("https://grok.com/share/"))
        assertEquals("", GrokImport.shareId("https://x.com/i/grok/share"))
    }

    /** Page routes end in a file name, which is never an id */
    @Test
    fun fileSegmentIsRejected() {
        assertEquals("", GrokImport.shareId("https://grok.com/index.html"))
    }
} //share link extraction