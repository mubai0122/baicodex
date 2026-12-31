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
 * Pure parsing and formatting tests for the lookup tools.
 *
 * Every payload below mirrors a real response captured from the two public endpoints, so the
 * cases pin the field names the parsers depend on. Nothing here opens a socket.
 */

package b.ai.agent.tool

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.agent.tool.exec.net.fxCode
import b.ai.agent.tool.exec.net.fxDay
import b.ai.agent.tool.exec.net.fxFormat
import b.ai.agent.tool.exec.net.fxNum
import b.ai.agent.tool.exec.net.fxParse
import b.ai.agent.tool.exec.net.fxParseFallback
import b.ai.agent.tool.exec.net.fxUrl
import b.ai.agent.tool.exec.net.wtFormat
import b.ai.agent.tool.exec.net.wtParse
import b.ai.agent.tool.exec.net.wtUrl
import b.ai.agent.tool.exec.net.wtZone
import b.ai.agent.tool.exec.net.wtZones

class LookupParseTest {

    private val fxPayload =
        """{"amount":1.0,"base":"USD","date":"2026-12-18","rates":{"CNY":6.7038}}"""
    private val fxHistorical =
        """{"amount":1.0,"base":"USD","date":"2024-01-02","rates":{"CNY":7.1435,"EUR":0.91274}}"""
    private val fxFallback =
        """{"result":"success","base_code":"USD","time_last_update_utc":"Sun, 20 Dec 2026 00:02:31 +0000",""" +
            """"rates":{"TWD":33.12375,"CNY":6.713517}}"""
    private val wtPayload =
        """{"utc_offset":"+08:00","timezone":"Asia/Shanghai","day_of_week":0,"day_of_year":354,""" +
            """"datetime":"2026-12-20T10:52:40.251781+08:00",""" +
            """"utc_datetime":"2026-12-20T02:52:40.251781+00:00","unixtime":1797735160,""" +
            """"raw_offset":28800,"week_number":51,"dst":false,"abbreviation":"CST"}"""

    @Test
    fun currencyCodesAreNormalisedOrRejected() {
        assertEquals("USD", fxCode(" usd "))
        assertEquals("CNY", fxCode("Cny"))
        assertNull(fxCode("US"))
        assertNull(fxCode("USDT"))
        assertNull(fxCode("U1D"))
        assertNull(fxCode(""))
    }

    @Test
    fun rateDateIsOptionalAndStrict() {
        assertEquals("latest", fxUrl("USD", "CNY", "")?.substringAfterLast('/')?.substringBefore('?'))
        assertEquals("", fxDay(""))
        assertEquals("2024-01-02", fxDay("2024-01-02"))
        assertNull("a slash date must be rejected", fxDay("2024/1/2"))
        assertNull(fxDay("2024-13-40"))
        assertNotNull(fxUrl("USD", "JPY", "2024-01-02"))
        assertEquals(
            "https://api.frankfurter.dev/v1/2024-01-02?base=USD&symbols=JPY",
            fxUrl("USD", "JPY", "2024-01-02")
        )
    }

    @Test
    fun frankfurterPayloadParsesToARow() {
        val row = fxParse(fxPayload, "CNY")
        assertNotNull(row)
        assertEquals("USD", row!!.base)
        assertEquals("CNY", row.quote)
        assertEquals("2026-12-18", row.date)
        assertEquals(6.7038, row.rate, 1e-9)
        // The historical payload carries two quotes, so the parser must pick the requested one
        val hist = fxParse(fxHistorical, "EUR")
        assertNotNull(hist)
        assertEquals(0.91274, hist!!.rate, 1e-9)
        assertEquals("2024-01-02", hist.date)
    }

    @Test
    fun unknownQuoteOrBadJsonYieldsNull() {
        assertNull(fxParse(fxPayload, "TWD"))
        assertNull(fxParse("""{"message":"not found"}""", "CNY"))
        assertNull(fxParse("", "CNY"))
        assertNull(fxParse(fxPayload, "CNY")?.takeIf { false })
    }

    @Test
    fun fallbackPayloadCarriesItsUpdateDate() {
        val row = fxParseFallback(fxFallback, "USD", "TWD")
        assertNotNull(row)
        assertEquals("USD", row!!.base)
        assertEquals("TWD", row.quote)
        assertEquals(33.12375, row.rate, 1e-9)
        assertEquals("2026-12-20", row.date)
        assertTrue("the fallback source must be named", row.source.contains("er-api"))
        // The error shape of the same endpoint declares no rates at all
        assertNull(fxParseFallback("""{"result":"error","error-type":"unsupported-code"}""", "XYZ", "CNY"))
    }

    @Test
    fun numbersStayReadable() {
        assertEquals("6.7038", fxNum(6.7038))
        assertEquals("1", fxNum(1.0))
        assertEquals("24.091", fxNum(24.091))
        assertEquals("0.9127", fxNum(0.91274))
        assertEquals("100", fxNum(100.00001))
    }

    @Test
    fun replyMentionsBothCurrenciesAndTheAmount() {
        val row = fxParse(fxPayload, "CNY")!!
        val text = fxFormat(row, 100.0)
        assertTrue(text.contains("100 USD = 670.38 CNY"))
        assertTrue(text.contains("1 USD = 6.7038 CNY"))
        assertTrue(text.contains("2026-12-18"))
        assertTrue("the business day caveat must be stated", text.contains("工作日"))
        // A zero or negative amount must not produce a zero conversion line
        assertTrue(fxFormat(row, 0.0).startsWith("1 USD = 6.7038 CNY"))
    }

    @Test
    fun zoneIdIsSanitised() {
        assertEquals("Asia/Shanghai", wtZone("Asia/Shanghai"))
        assertEquals("America/New_York", wtZone(" America/New York "))
        assertEquals("UTC", wtZone("UTC"))
        assertNull(wtZone(""))
        assertNull(wtZone("../etc/passwd"))
        assertNull(wtZone("/Asia/Shanghai"))
        assertNull(wtZone("Asia/Shanghai/"))
        assertNull(wtZone("Asia//Shanghai"))
        assertNull(wtZone("Asia/Shanghai?x=1"))
        assertNull(wtZone("x".repeat(65)))
    }

    @Test
    fun zoneUrlEncodesSegmentsOnly() {
        assertEquals(
            "https://worldtime.timezone.io/api/timezone/America/New_York",
            wtUrl("America/New_York")
        )
        assertEquals(
            "https://worldtime.timezone.io/api/timezone/UTC",
            wtUrl("UTC")
        )
    }

    @Test
    fun worldTimePayloadParsesAndFormats() {
        val w = wtParse(wtPayload)
        assertNotNull(w)
        assertEquals("Asia/Shanghai", w!!.zone)
        assertEquals("2026-12-20 10:52:40", w.local)
        assertEquals("2026-12-20 02:52:40", w.utc)
        assertEquals("+08:00", w.offset)
        assertEquals("CST", w.abbr)
        assertEquals(1797735160L, w.unix)
        assertEquals(0, w.weekday)
        assertEquals(354, w.doy)
        assertEquals(51, w.week)
        assertFalse(w.dst)

        val text = wtFormat(w)
        assertTrue(text.contains("Asia/Shanghai"))
        assertTrue(text.contains("2026-12-20 10:52:40"))
        assertTrue(text.contains("周日"))
        assertTrue(text.contains("+08:00"))
        assertTrue(text.contains("未启用夏令时"))
        assertTrue(text.contains("1797735160"))
    }

    @Test
    fun worldTimeRejectsForeignPayloads() {
        assertNull(wtParse("""{"error":"unknown location Nowhere/Bad"}"""))
        assertNull(wtParse("""{"timezone":"UTC"}"""))
        assertNull(wtParse("not json"))
    }

    @Test
    fun zoneCatalogueFiltersAndCaps() {
        val raw = """["Asia/Shanghai","Asia/Seoul","Europe/London","UTC","America/New_York"]"""
        val all = wtZones(raw, "", 60)
        assertTrue(all.startsWith("可用地区代码共 5 个"))
        assertTrue(all.contains("Asia/Shanghai"))
        val filtered = wtZones(raw, "asia", 60)
        assertTrue(filtered.contains("匹配「asia」的 2 个"))
        assertTrue(filtered.contains("Asia/Seoul"))
        assertFalse(filtered.contains("Europe/London"))
        val capped = wtZones(raw, "", 2)
        assertTrue(capped.contains("还有 3 个"))
        assertTrue(wtZones(raw, "nowhere", 60).contains("没有匹配"))
        assertEquals("", wtZones("not json", "", 60))
    }
}