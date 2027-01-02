/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-03
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the client_version query parameter the codex model catalog endpoint requires.
 *
 * The codex backend answers 400 with loc=("query","client_version") unless the catalog request
 * carries the cli version, while every other endpoint must stay on the plain url.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.net.api.llm.wire.VendorAuth
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class CodexClientVersionTest {

    private val codex = "https://chatgpt.com/backend-api/codex"

    // The codex model catalog gains the version query parameter
    @Test
    fun codexCatalogUrlCarriesTheClientVersion() {
        assertEquals(
            "$codex/models?client_version=${VendorAuth.CLIENT_VERSION}",
            VendorAuth.urlFor(codex, "/models"),
        )
    }

    // A url that already carries the parameter must not be appended twice
    @Test
    fun existingClientVersionIsKeptOnce() {
        val url = VendorAuth.urlFor(codex, "/models?client_version=9.9.9")
        assertEquals("$codex/models?client_version=9.9.9", url)
        assertTrue("the parameter must appear exactly once", url.split("client_version=").size == 2)
    }

    // An existing query string switches the separator to an ampersand
    @Test
    fun existingQueryStringUsesAmpersand() {
        assertEquals(
            "$codex/models?limit=50&client_version=${VendorAuth.CLIENT_VERSION}",
            VendorAuth.urlFor(codex, "/models?limit=50"),
        )
    }

    // Every other codex endpoint stays untouched, the responses call must not carry it
    @Test
    fun otherCodexPathsStayPlain() {
        assertEquals("$codex/responses", VendorAuth.urlFor(codex, "/responses"))
        assertEquals("$codex/responses", VendorAuth.urlFor(codex, "/responses?stream=true"))
    }

    // A non codex vendor never learns about the codex specific query parameter
    @Test
    fun otherVendorsStayPlain() {
        val openai = "https://api.openai.com/v1"
        assertEquals("$openai/models", VendorAuth.urlFor(openai, "/models"))
        val anthropic = "https://api.anthropic.com/v1"
        assertEquals("$anthropic/models", VendorAuth.urlFor(anthropic, "/models"))
    }

    // The user agent advertises the same cli version the catalog expects
    @Test
    fun clientVersionIsPinnedAndLooksLikeASemver() {
        assertEquals("0.180.0", VendorAuth.CLIENT_VERSION)
        assertTrue(
            "the version must follow major.minor.patch",
            Regex("""^\d+\.\d+\.\d+$""").matches(VendorAuth.CLIENT_VERSION),
        )
    }
}
