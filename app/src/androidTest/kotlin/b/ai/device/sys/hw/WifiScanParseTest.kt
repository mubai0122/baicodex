/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 10:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/** Tests for the wi-fi scan table parser and the security mapping. */

package b.ai.device.sys.hw

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.device.sys.hw.wifi.WifiAp
import b.ai.device.sys.hw.wifi.bandOf
import b.ai.device.sys.hw.wifi.foldAps
import b.ai.device.sys.hw.wifi.parseScanTable
import b.ai.device.sys.hw.wifi.secOfFlags
import b.ai.device.sys.hw.wifi.shq
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class WifiScanParseTest {
    private val sample = """
            BSSID              Frequency      RSSI           Age(sec)     SSID                                 Flags
      44:a3:c7:60:71:3a       2427    -80(0:-88/1:-81)     3.645    DALIAN ANNIE                      [WPA-PSK-CCMP-128][WPA2-PSK-CCMP-128][RSN-PSK-CCMP-128][ESS]
      58:69:6c:2c:d3:e4       2462    -77(0:-81/1:-80)     2.986    一方国际商场                            [ESS]
      50:92:6a:3b:b3:b7       5180    -82(0:-89/1:-83)     3.947    Ziyunxuan                         [WPA2-PSK-CCMP-128][RSN-PSK-CCMP-128][ESS][WPS]
      de:ad:be:ef:00:01       2412    -90                  1.000                                          [ESS]
    """.trimIndent()

    @Test
    fun headerLineIsIgnored() {
        val rows = parseScanTable(sample)
        assertEquals(3, rows.size)
        assertTrue(rows.none { it.ssid.startsWith("BSSID") })
    } //header skipped

    @Test
    fun ssidWithSpacesSurvives() {
        val first = parseScanTable(sample).first()
        assertEquals("DALIAN ANNIE", first.ssid)
    } //spaces kept

    @Test
    fun rssiDetailInParensIsStripped() {
        val first = parseScanTable(sample).first()
        assertEquals(-80, first.rssi)
    } //rssi number only

    @Test
    fun emptySsidRowsAreDropped() {
        val rows = parseScanTable(sample)
        assertTrue(rows.none { it.ssid.isEmpty() })
    } //hidden network dropped

    @Test
    fun bssidAndFrequencyAreParsed() {
        val rows = parseScanTable(sample)
        val zy = rows.first { it.ssid == "Ziyunxuan" }
        assertEquals("50:92:6a:3b:b3:b7", zy.bssid)
        assertEquals(5180, zy.freq)
        assertEquals("5G", bandOf(zy.freq))
        assertEquals("2.4G", bandOf(2427))
    } //row fields

    @Test
    fun flagsMapToConnectSecurity() {
        assertEquals("wpa2", secOfFlags("[WPA2-PSK-CCMP-128][RSN-PSK-CCMP-128][ESS]"))
        assertEquals("wpa3", secOfFlags("[RSN-SAE-CCMP-128][ESS]"))
        assertEquals("open", secOfFlags("[ESS]"))
        assertEquals("wep", secOfFlags("[WEP-104]"))
        assertEquals("owe", secOfFlags("[OWE]"))
    } //security mapping

    @Test
    fun strongestRowPerSsidWins() {
        val rows = listOf(
            WifiAp("A", "00:00:00:00:00:01", -80, 2412, "wpa2"),
            WifiAp("A", "00:00:00:00:00:02", -60, 2437, "wpa2"),
            WifiAp("B", "00:00:00:00:00:03", -70, 2412, "open")
        )
        val folded = foldAps(rows)
        assertEquals(2, folded.size)
        assertEquals("A", folded.first().ssid)
        assertEquals(-60, folded.first().rssi)
        assertEquals("00:00:00:00:00:02", folded.first().bssid)
    } //fold by ssid

    @Test
    fun shellQuoteEscapesSingleQuote() {
        assertEquals("'a'\\''b'", shq("a'b"))
        assertEquals("'abc'", shq("abc"))
    } //quote escape

    @Test
    fun wifiScanActionIsRegisteredAndSafeOnBadLimit() {
        // limit is clamped so an absurd value never reaches the shell
        val r = Hw.run("wifi_scan", org.json.JSONObject().put("limit", 9999))
        assertTrue(r.text.isNotBlank())
    } //action registered

    @Test
    fun wifiConnectRejectsEmptySsidBeforeTheShell() {
        val r = Hw.run("wifi_connect", org.json.JSONObject().put("ssid", ""))
        assertTrue(!r.ok)
        assertTrue(r.text.contains("ssid"))
    } //ssid validation

    @Test
    fun wifiConnectRejectsShortPassphrase() {
        val r = Hw.run(
            "wifi_connect",
            org.json.JSONObject().put("ssid", "X").put("password", "short").put("security", "wpa2")
        )
        assertTrue(!r.ok)
        assertTrue(r.text.contains("密码"))
    } //passphrase validation

    @Test
    fun wifiConnectRejectsUnknownSecurity() {
        val r = Hw.run(
            "wifi_connect",
            org.json.JSONObject().put("ssid", "X").put("password", "12345678").put("security", "wpa9")
        )
        assertTrue(!r.ok)
        assertTrue(r.text.contains("wpa9"))
    } //security validation
} //wifi scan tests