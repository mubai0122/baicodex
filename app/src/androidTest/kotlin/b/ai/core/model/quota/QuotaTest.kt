/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the parsing of the three undocumented quota payloads and the label helpers.
 *
 * The payloads are copied from real captures of the cli endpoints, so a vendor field rename
 * shows up here instead of silently blanking the quota bars on the settings page.
 */

package b.ai.core.model.quota

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class QuotaTest {

    private val now = 1_767_000_000_000L

    // The codex payload carries a five hour and a seven day window plus the banked resets
    @Test
    fun codexPayloadYieldsBothWindows() {
        val raw =
            """
            {"plan_type":"plus",
             "rate_limit":{
               "primary_window":{"used_percent":42,"limit_window_seconds":18000,
                 "reset_after_seconds":3600,"reset_at":1767003600},
               "secondary_window":{"used_percent":10,"limit_window_seconds":604800,
                 "reset_after_seconds":86400,"reset_at":1767086400}},
             "rate_limit_reset_credits":{"available_count":2}}
            """
                .trimIndent()
        val snap = Quota.parseCodex(raw, now)
        assertNotNull("codex payload must parse", snap)
        assertEquals(2, snap!!.windows.size)
        assertEquals(QuotaKind.H5, snap.windows[0].kind)
        assertEquals(42, snap.windows[0].usedPercent)
        assertEquals(1_767_003_600_000L, snap.windows[0].resetAt)
        assertEquals(QuotaKind.D7, snap.windows[1].kind)
        assertEquals("plus", snap.plan)
        assertEquals(2, snap.credits)
    }

    // A missing reset stamp falls back to the relative field, both are optional
    @Test
    fun codexWindowFallsBackToTheRelativeReset() {
        val raw =
            """
            {"rate_limit":{"primary_window":{"used_percent":5,"reset_after_seconds":600}}}
            """
                .trimIndent()
        val w = Quota.parseCodex(raw, now)!!.windows.single()
        assertEquals(now + 600_000L, w.resetAt)
        assertEquals(-1, Quota.parseCodex(raw, now)!!.credits)
    }

    // The claude payload reports utilization as a percentage and the resets as iso stamps
    @Test
    fun claudePayloadYieldsAllFourWindows() {
        val raw =
            """
            {"five_hour":{"utilization":35,"resets_at":"2026-12-28T21:00:00+00:00"},
             "seven_day":{"utilization":12.5,"resets_at":"2027-01-04T21:00:00+00:00"},
             "seven_day_opus":{"utilization":0,"resets_at":"2027-01-04T21:00:00+00:00"}}
            """
                .trimIndent()
        val snap = Quota.parseClaude(raw, now)
        assertEquals(3, snap!!.windows.size)
        assertEquals(35, snap.windows[0].usedPercent)
        assertEquals(QuotaKind.H5, snap.windows[0].kind)
        assertEquals(13, snap.windows[1].usedPercent)
        assertEquals("Opus", snap.windows[2].label)
        assertTrue("iso reset must resolve", snap.windows[0].resetAt > 1_700_000_000_000L)
    }

    // Some accounts answer with a zero to one fraction instead of a percentage
    @Test
    fun claudeFractionIsScaledToOneHundred() {
        val raw = """{"five_hour":{"utilization":0.42,"resets_at":"2026-12-28T21:00:00Z"}}"""
        assertEquals(42, Quota.parseClaude(raw, now)!!.windows.single().usedPercent)
    }

    // The opencode go plan publishes rolling, weekly and monthly windows under usage
    @Test
    fun openCodePayloadYieldsThreeWindows() {
        val raw =
            """
            {"usage":{
              "rolling":{"percent":20,"resetsAt":"2026-12-29T00:00:00Z","status":"ok"},
              "weekly":{"percent":55,"resetsAt":"2027-01-04T00:00:00Z","status":"ok"},
              "monthly":{"percent":80,"resetsAt":"2027-01-28T00:00:00Z","status":"ok"}}}
            """
                .trimIndent()
        val snap = Quota.parseOpenCode(raw, now)
        assertEquals(3, snap!!.windows.size)
        assertEquals(QuotaKind.ROLLING, snap.windows[0].kind)
        assertEquals(QuotaKind.WEEKLY, snap.windows[1].kind)
        assertEquals(QuotaKind.MONTHLY, snap.windows[2].kind)
        assertEquals(55, snap.windows[1].usedPercent)
        assertTrue(snap.windows[1].resetAt > 0L)
    }

    // An empty or foreign payload never fabricates a snapshot
    @Test
    fun junkPayloadsStayEmpty() {
        assertNull("non json must not parse", Quota.parseCodex("not json", now))
        assertNull("claude junk must not parse", Quota.parseClaude("<html>", now))
        assertTrue("an empty object carries no window", Quota.parseOpenCode("{}", now)!!.windows.isEmpty())
        assertFalse("unknown vendors are unsupported", Quota.supports("deepseek"))
    }

    // The countdown text covers days, hours and the sub minute edge
    @Test
    fun countdownTextCoversEveryStep() {
        assertEquals("", Quota.leftText(0L))
        assertEquals("", Quota.leftText(-5_000L))
        assertEquals("<1m", Quota.leftText(30_000L))
        assertEquals("5m", Quota.leftText(5 * 60_000L))
        assertEquals("2h 5m", Quota.leftText((2 * 60 + 5) * 60_000L))
        assertEquals("2d", Quota.leftText(2 * 1440 * 60_000L))
        assertEquals("2d 3h", Quota.leftText((2 * 1440 + 3 * 60) * 60_000L))
    }

    // The bar color tier steps at seventy and ninety percent used
    @Test
    fun tierStepsAtSeventyAndNinety() {
        assertEquals(0, Quota.tierOf(69))
        assertEquals(1, Quota.tierOf(70))
        assertEquals(1, Quota.tierOf(89))
        assertEquals(2, Quota.tierOf(90))
        assertEquals(2, Quota.tierOf(100))
    }

    // The probe list starts with the configured origin for the two hosted vendors
    @Test
    fun probeUrlsFollowTheConfiguredBase() {
        assertEquals(
            listOf("https://chatgpt.com/backend-api/wham/usage"),
            Quota.urlCandidates(Quota.CODEX, "https://chatgpt.com/backend-api/codex"),
        )
        assertEquals(
            listOf("https://api.anthropic.com/api/oauth/usage"),
            Quota.urlCandidates(Quota.CLAUDE_CODE, "https://api.anthropic.com/v1"),
        )
        val oc = Quota.urlCandidates(Quota.OPENCODE, "https://opencode.ai/zen/v1")
        assertEquals("https://opencode.ai/zen/go/v1/usage", oc.first())
        assertEquals("https://opencode.ai/inference/go/v1/usage", oc[1])
        assertTrue("candidates stay unique", oc.distinct().size == oc.size)
        assertTrue("unknown vendors have no endpoint", Quota.urlCandidates("deepseek", "").isEmpty())
    }

    // An iso stamp keeps its offset, so a plus eight stamp lands eight hours earlier in utc
    @Test
    fun isoStampHonoursTheOffset() {
        assertEquals(
            "2026-12-28T13:00:00Z".let { Quota.isoMs(it) },
            Quota.isoMs("2026-12-28T21:00:00+08:00"),
        )
        assertEquals(0L, Quota.isoMs(""))
        assertEquals(0L, Quota.isoMs("garbage"))
    }
}