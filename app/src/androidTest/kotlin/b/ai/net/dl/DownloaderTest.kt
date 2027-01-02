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

/**
 * Pins the url validation of the downloader.
 *
 * Every download goes through check() before any socket opens, so a malformed address, a non
 * http scheme or an address carrying credentials never reaches the network layer.
 */

package b.ai.net.dl

import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloaderTest {

    // A plain https address passes and keeps its host
    @Test
    fun acceptsHttps() {
        val (url, why) = Downloader.check("https://example.com/a/b.zip")
        assertNotNull("https must be accepted", url)
        assertTrue("the error line must be empty", why.isEmpty())
        assertTrue("host must survive", url!!.host == "example.com")
    }

    // Plain http is allowed too, some mirrors have no certificate
    @Test
    fun acceptsHttp() {
        val (url, why) = Downloader.check("http://mirror.local/file.tar.gz")
        assertNotNull("http must be accepted", url)
        assertTrue(why.isEmpty())
    }

    // Surplus spaces are trimmed instead of breaking the parse
    @Test
    fun trimsSurroundingSpaces() {
        val (url, _) = Downloader.check("  https://example.com/x  ")
        assertNotNull("padded addresses must still parse", url)
    }

    // Other schemes are refused with a reason
    @Test
    fun rejectsOtherSchemes() {
        val (url, why) = Downloader.check("ftp://example.com/a.zip")
        assertNull("ftp must be refused", url)
        assertTrue("the reason must name the scheme", why.contains("ftp"))
    }

    // A file url never gets downloaded
    @Test
    fun rejectsFileScheme() {
        val (url, why) = Downloader.check("file:///sdcard/a.txt")
        assertNull("file must be refused", url)
        assertTrue("the reason must explain the scheme", why.contains("http"))
    }

    // Empty input is refused
    @Test
    fun rejectsEmpty() {
        val (url, why) = Downloader.check("   ")
        assertNull("an empty address must be refused", url)
        assertTrue("the reason must mention an empty address", why.isNotBlank())
    }

    // A hostless address is refused
    @Test
    fun rejectsMissingHost() {
        val (url, why) = Downloader.check("https:///path")
        assertNull("an address without a host must be refused", url)
        assertTrue(why.isNotBlank())
    }

    // Embedded credentials are refused so they never leak into a log line
    @Test
    fun rejectsUserInfo() {
        val (url, why) = Downloader.check("https://user:pass@example.com/a.zip")
        assertNull("an address with credentials must be refused", url)
        assertTrue("the reason must mention the credentials", why.contains("账号"))
    }

    // An out of range port is refused
    @Test
    fun rejectsBadPort() {
        val (url, why) = Downloader.check("https://example.com:99999/a")
        assertNull("an invalid port must be refused", url)
        assertTrue(why.isNotBlank())
    }

    // The speed formatter keeps one decimal above a megabyte
    @Test
    fun formatsSpeed() {
        assertTrue(Downloader.speedText(2L * 1024 * 1024).contains("MB/s"))
        assertTrue(Downloader.speedText(2048L).contains("KB/s"))
        assertTrue(Downloader.speedText(512L).contains("B/s"))
    }
}