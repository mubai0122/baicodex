/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * PetVendorTest.kt — guards the 34 vendor templates and their pure parsing rules.
 *
 * Covers template table integrity, base URL auto detection, header templates, JSON path
 * resolution, balance parsing (remaining, total minus used, scale, usage side request) and the
 * subscription quota parser including the zhipu array selector and multi window plans.
 */

package b.ai.core.pet.balance

import org.json.JSONObject
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetVendorTest {

    @Test
    fun tableHas34TemplatesWithUniqueIds() {
        assertEquals(34, PetVendors.size)
        assertEquals(34, PetVendors.map { it.id }.toSet().size)
    }

    @Test
    fun autoDetectMatchesByEndpointHost() {
        assertEquals("deepseek", petVendorFor("https://api.deepseek.com")?.id)
        assertEquals("deepseek", petVendorFor("https://api.deepseek.com/v1/")?.id)
        assertEquals("openrouter", petVendorFor("https://openrouter.ai/api/v1")?.id)
        assertEquals("moonshot", petVendorFor("https://api.moonshot.cn/v1")?.id)
        assertEquals("moonshot_intl", petVendorFor("https://api.moonshot.ai/v1")?.id)
        assertEquals("stepfun", petVendorFor("https://api.stepfun.com/v1")?.id)
        assertEquals("novita", petVendorFor("https://api.novita.ai/v3")?.id)
        assertEquals("siliconflow_cn", petVendorFor("https://api.siliconflow.cn/v1")?.id)
        assertEquals("zhipu_glm_coding", petVendorFor("https://open.bigmodel.cn/api/paas/v4")?.id)
        assertEquals("zhipu_glm_coding_intl", petVendorFor("https://api.z.ai/api/paas/v4")?.id)
        assertEquals("kimi_coding", petVendorFor("https://api.kimi.com/coding/v1")?.id)
        assertEquals("minimax_coding", petVendorFor("https://api.minimaxi.com/v1")?.id)
        assertEquals("opencode_go", petVendorFor("https://opencode.ai/zen/go/v1")?.id)
    }

    @Test
    fun unknownOrBlankBaseFallsBack() {
        assertNull(petVendorFor(""))
        assertNull(petVendorFor("https://ai.baiccb.cn/v1"))
        assertNull(petVendorFor("https://example.com/v1"))
        // A relative {base} template must never claim an arbitrary host
        assertNull(petVendorFor("https://my-relay.example.com/v1"))
    }

    @Test
    fun hostOfReadsTheHostOnly() {
        assertEquals("api.deepseek.com", hostOf("https://api.deepseek.com/v1?x=1"))
        assertEquals("127.0.0.1", hostOf("http://127.0.0.1:11434/v1"))
        assertEquals("", hostOf("not a url"))
        assertEquals("api.x.ai", hostOf("https://user@api.x.ai/v1"))
    }

    @Test
    fun authTemplateBuildsHeaders() {
        val bearer = vendorHeaders("Bearer {key}", "sk-1")
        assertEquals("Bearer sk-1", bearer["Authorization"])
        val raw = vendorHeaders("{key}", "zk-9")
        assertEquals("zk-9", raw["Authorization"])
        val multi = vendorHeaders("x-api-key:{key};anthropic-version:2023-06-01", "ak")
        assertEquals("ak", multi["x-api-key"])
        assertEquals("2023-06-01", multi["anthropic-version"])
        assertTrue(multi["Authorization"] == null)
        // Unsafe header names are dropped
        val bad = vendorHeaders("host:evil;x-ok:{key}", "k")
        assertTrue(bad["host"] == null)
        assertEquals("k", bad["x-ok"])
        // Empty template means no headers at all
        assertTrue(vendorHeaders("", "k").isEmpty())
    }

    @Test
    fun urlTemplateExpandsBaseAndKey() {
        assertEquals(
            "https://my.host/v1/dashboard/billing/subscription",
            vendorUrl("{base}/v1/dashboard/billing/subscription", "https://my.host/", "k")
        )
        assertEquals(
            "https://generativelanguage.googleapis.com/v1beta/models?key=kk",
            vendorUrl("https://generativelanguage.googleapis.com/v1beta/models?key={key}", "https://x", "kk")
        )
    }

    @Test
    fun jsonPathResolvesDotsAndIndexes() {
        val root = JSONObject("""{"data":{"limits":[{"type":"TIME_LIMIT"},{"type":"TOKENS_LIMIT","unit":3}],"n":7}}""")
        assertEquals("TOKENS_LIMIT", (pickJsonPath(root, "data.limits[1].type") as String))
        assertEquals(7, (pickJsonPath(root, "data.n") as Number).toInt())
        assertNull(pickJsonPath(root, "data.missing.deep"))
        assertNull(pickJsonPath(root, "data.limits[9].type"))
        assertNull(pickJsonPath(root, ""))
    }

    @Test
    fun apiNumScalesAndAcceptsStrings() {
        assertEquals(12.5, apiNum("12.5")!!, 1e-9)
        assertEquals(0.025, apiNum(250, 0.0001)!!, 1e-9)
        assertNull(apiNum("abc"))
        assertNull(apiNum(null))
    }

    @Test
    fun deepseekBalanceTakesFirstInfoTotal() {
        val v = petVendorOf("deepseek")!!
        val body = """{"is_available":true,"balance_infos":[{"currency":"CNY","total_balance":"12.34","granted_balance":"0.00","topped_up_balance":"12.34"}]}"""
        val m = vendorParseBalance(v, body)!!
        assertEquals(12.34, m.remaining, 1e-9)
    }

    @Test
    fun openrouterBalanceIsTotalMinusUsed() {
        val v = petVendorOf("openrouter")!!
        val body = """{"data":{"total_credits":50.0,"total_usage":12.5}}"""
        val m = vendorParseBalance(v, body)!!
        assertEquals(37.5, m.remaining, 1e-9)
        assertEquals(50.0, m.total!!, 1e-9)
    }

    @Test
    fun novitaBalanceIsScaled() {
        val v = petVendorOf("novita")!!
        val m = vendorParseBalance(v, """{"availableBalance":"250000"}""")!!
        assertEquals(25.0, m.remaining, 1e-9)
    }

    @Test
    fun relayBalanceSubtractsUsageSideRequest() {
        val v = petVendorOf("openai_compat")!!
        val sub = """{"object":"billing_subscription","hard_limit_usd":100.0}"""
        val usage = """{"object":"list","total_usage":2500}"""
        val m = vendorParseBalance(v, sub, usage)!!
        // 2500 cents with scale 0.01 becomes 25 USD, so remaining is 75
        assertEquals(75.0, m.remaining, 1e-9)
    }

    @Test
    fun balanceReturnsNullOnShapeMismatch() {
        val v = petVendorOf("deepseek")!!
        assertNull(vendorParseBalance(v, """{"foo":1}"""))
        assertNull(vendorParseBalance(v, "not json"))
    }

    @Test
    fun zhipuQuotaSelectsEntriesByTypeAndUnit() {
        val v = petVendorOf("zhipu_glm_coding")!!
        // The 5h window is not at index 0 on purpose: pro accounts put TIME_LIMIT first
        val body = """{"code":200,"msg":"ok","data":{"level":"pro","limits":[
            {"type":"TIME_LIMIT","unit":5,"percentage":10,"nextResetTime":1700000000000},
            {"type":"TOKENS_LIMIT","unit":3,"percentage":32,"nextResetTime":1700000001000},
            {"type":"TOKENS_LIMIT","unit":6,"percentage":12,"nextResetTime":1700000002000}
        ]}}"""
        val q = vendorParseQuota(v, body)!!
        assertEquals(2, q.windows.size)
        assertEquals(32.0, q.windows[0].usedPct!!, 1e-9)
        assertEquals(12.0, q.windows[1].usedPct!!, 1e-9)
        assertEquals(32.0, q.usedPct!!, 1e-9)
        assertEquals(12.0, q.weeklyUsedPct!!, 1e-9)
        assertEquals("pro", q.level)
    }

    @Test
    fun minimaxQuotaDerivesUsedFromRemaining() {
        val v = petVendorOf("minimax_coding")!!
        val body = """{"model_remains":[{"current_interval_remaining_percent":70,"current_weekly_remaining_percent":40,"end_time":1700000000000}]}"""
        val q = vendorParseQuota(v, body)!!
        assertEquals(30.0, q.usedPct!!, 1e-9)
        assertEquals(60.0, q.weeklyUsedPct!!, 1e-9)
        assertEquals("1700000000000", q.resetAt)
    }

    @Test
    fun kimiQuotaUsesRemainOverTotal() {
        val v = petVendorOf("kimi_coding")!!
        val body = """{"usage":{"remaining":25,"limit":100,"resetTime":"2026-12-23T00:00:00Z"}}"""
        val q = vendorParseQuota(v, body)!!
        assertEquals(75.0, q.usedPct!!, 1e-9)
        assertEquals(25.0, q.remainPct!!, 1e-9)
        assertEquals("2026-12-23T00:00:00Z", q.resetAt)
    }

    @Test
    fun opencodeQuotaReadsAllThreeWindows() {
        val v = petVendorOf("opencode_go")!!
        val body = """{"usage":{
            "rolling":{"percent":20,"resetsAt":"2026-12-22T10:00:00Z"},
            "weekly":{"percent":55,"resetsAt":"2026-12-28T00:00:00Z"},
            "monthly":{"percent":90,"resetsAt":"2027-01-01T00:00:00Z"}
        }}"""
        val q = vendorParseQuota(v, body)!!
        assertEquals(3, q.windows.size)
        assertEquals(20.0, q.windows[0].usedPct!!, 1e-9)
        assertEquals(55.0, q.windows[1].usedPct!!, 1e-9)
        assertEquals(90.0, q.windows[2].usedPct!!, 1e-9)
        assertEquals(55.0, q.weeklyUsedPct!!, 1e-9)
    }

    @Test
    fun quotaParserRejectsUnmatchedBody() {
        val v = petVendorOf("kimi_coding")!!
        assertNull(vendorParseQuota(v, """{"foo":1}"""))
        assertNull(vendorParseQuota(v, "not json"))
        // A balance vendor has no quota template at all
        assertNull(vendorParseQuota(petVendorOf("deepseek")!!, """{"usage":{"remaining":1,"limit":2}}"""))
    }

    @Test
    fun quotaTextJoinsWindowsAndFallsBack() {
        val q = VendorQuotaValue(
            usedPct = 32.0, remainPct = null, resetAt = "", level = "", weeklyUsedPct = null,
            windows = listOf(
                QuotaWindow("rolling", "5h", 32.0, ""),
                QuotaWindow("weekly", "周", 12.4, "")
            )
        )
        assertEquals("5h 32% · 周 12%", vendorQuotaText(q))
        val single = VendorQuotaValue(41.6, null, "", "", null, emptyList())
        assertEquals("42%", vendorQuotaText(single))
    }

    @Test
    fun pickQuotaEntrySupportsNumberSelector() {
        val data = JSONObject("""{"list":[{"type":"A","number":1,"pct":5},{"type":"A","number":2,"pct":9}]}""")
        val hit = pickQuotaEntry(data, VendorPick("list", listOf("A"), number = 2))
        assertNotNull(hit)
        assertEquals(9, hit!!.optInt("pct"))
        assertNull(pickQuotaEntry(data, VendorPick("list", listOf("B"))))
    }
}