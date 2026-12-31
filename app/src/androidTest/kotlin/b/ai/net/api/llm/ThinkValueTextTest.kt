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
 * Instrumented tests for the plain text shape of the thinking rule values.
 *
 * Every value the editor shows and stores used to be wrapped in JSON quotes, which made the
 * settings sheet display "enabled" instead of enabled. These cases lock down the bare text of
 * the builtin table, the unquoting of rules written by an older build, and the JSON type each
 * value still lands on inside the request body.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.think.ThinkAuto
import b.ai.net.api.llm.think.ThinkRules

@RunWith(AndroidJUnit4::class)
class ThinkValueTextTest {

    private var before = ""

    @Before
    fun setUp() {
        before = Cfg.thinkRules
        Cfg.thinkRules = ""
    }

    @After
    fun tearDown() {
        Cfg.thinkRules = before
    }

    @Test
    fun builtinRulesCarryBareValues() {
        val rule = ThinkAuto.rule("deepseek-chat")
        assertEquals("enabled", rule?.onValue)
        assertEquals("disabled", rule?.offValue)
        val levels = rule?.levelList().orEmpty()
        assertTrue(levels.isNotEmpty())
        levels.forEach { lv ->
            assertFalse("quoted level value: " + lv.value, lv.value.startsWith("\""))
            assertEquals(lv.label, lv.value)
        }
    }

    @Test
    fun everyBuiltinValueIsFreeOfQuotes() {
        ThinkAuto.rules().forEach { rule ->
            assertFalse(rule.onValue.startsWith("\""))
            assertFalse(rule.offValue.startsWith("\""))
            rule.levelList().forEach { assertFalse(it.value.startsWith("\"")) }
        }
    }

    @Test
    fun unquoteStripsOnlyAPairedWrapper() {
        assertEquals("enabled", ThinkRules.unquote("\"enabled\""))
        assertEquals("enabled", ThinkRules.unquote("enabled"))
        assertEquals("enabled", ThinkRules.unquote(" enabled "))
        assertEquals("\"partial", ThinkRules.unquote("\"partial"))
        assertEquals("", ThinkRules.unquote(""))
    }

    @Test
    fun aRuleSavedWithQuotedValuesLoadsUnquoted() {
        val rules = JSONArray().put(
            JSONObject()
                .put("id", "old")
                .put("on", true)
                .put("match", "contains")
                .put("pattern", "old-model")
                .put("path", "thinking.type")
                .put("onValue", "\"enabled\"")
                .put("offValue", "\"disabled\"")
                .put(
                    "lv",
                    JSONArray().put(
                        JSONObject()
                            .put("label", "high")
                            .put("path", "reasoning_effort")
                            .put("value", "\"high\"")
                    )
                )
        )
        Cfg.thinkRules = rules.toString()
        val loaded = ThinkRules.list().firstOrNull { it.id == "old" }
        assertEquals("enabled", loaded?.onValue)
        assertEquals("disabled", loaded?.offValue)
        assertEquals("high", loaded?.levelList()?.firstOrNull()?.value)
    }

    @Test
    fun legacyCsvLevelsLoadUnquoted() {
        val rules = JSONArray().put(
            JSONObject()
                .put("id", "csv")
                .put("on", true)
                .put("match", "contains")
                .put("pattern", "csv-model")
                .put("path", "reasoning_effort")
                .put("onValue", "\"medium\"")
                .put("offValue", "\"low\"")
                .put("levels", "\"low\",\"high\"")
        )
        Cfg.thinkRules = rules.toString()
        val loaded = ThinkRules.list().firstOrNull { it.id == "csv" }
        assertEquals(listOf("low", "high"), loaded?.levelList()?.map { it.value })
    }

    @Test
    fun aBareTextValueIsWrittenAsAString() {
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "deepseek-chat", false, 0))
        assertEquals("disabled", body.optJSONObject("thinking")?.opt("type"))
    }

    @Test
    fun aBareBooleanValueStillBecomesABoolean() {
        val body = JSONObject()
        assertTrue(ThinkRules.apply(body, "qwen-max", true, 0))
        assertEquals(true, body.opt("enable_thinking"))
    }

    @Test
    fun aLiveTierAddedToTheLadderCarriesItsBareLabel() {
        val levels =
            listOf(
                ThinkRules.Level("low", "reasoning_effort", "low"),
                ThinkRules.Level("high", "reasoning_effort", "high"),
            )
        val ladder = ThinkRules.ladderFor("totally-unknown-model", levels)
        assertEquals(listOf("low", "high"), ladder.map { it.value })
    }
}
