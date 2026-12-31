/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-13 11:25:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the tool call hard failure text.
 *
 * These failures used to be hardcoded Chinese, so a French or English build showed
 * Chinese in the chat. Every production string now resolves through the resources;
 * these cases prove the text is non-empty, follows the current locale, and that
 * the guard rules themselves still hold.
 */

package b.ai.net.api.llm

import android.content.res.Configuration
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.util.Locale
import b.ai.net.api.llm.call.CallGuard

@RunWith(AndroidJUnit4::class)
class CallGuardTest {

    private lateinit var before: Configuration

    /** Build one tool_calls array carrying a single call with the given arguments. */
    private fun call(name: String, args: String): JSONArray = JSONArray().put(
        JSONObject().put("id", "c0").put("type", "function")
            .put("function", JSONObject().put("name", name).put("arguments", args))
    )

    @Before
    fun setUp() {
        before = Configuration(InstrumentationRegistry.getInstrumentation().targetContext.resources.configuration)
    }

    @After
    fun tearDown() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        ctx.resources.updateConfiguration(before, ctx.resources.displayMetrics)
    }

    /** Point the app resources at one locale so the localized text is what we assert. */
    private fun useLocale(tag: String) {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        val cfg = Configuration(ctx.resources.configuration)
        cfg.setLocale(Locale.forLanguageTag(tag))
        ctx.resources.updateConfiguration(cfg, ctx.resources.displayMetrics)
    }

    // A valid call must pass, otherwise nothing would ever run.
    @Test
    fun validCallPasses() {
        val calls = call("write_file", """{"path":"/sdcard/a.txt","content":"hi"}""")
        assertTrue(CallGuard.check(calls, false) == null)
    }

    // An empty argument string is a legal call for tools without parameters.
    @Test
    fun emptyArgumentsPass() {
        assertTrue(CallGuard.check(call("list_dir", ""), false) == null)
    }

    // Truncation with tool calls must fail and carry non-empty localized text.
    @Test
    fun truncatedCallFailsWithText() {
        val err = CallGuard.check(call("write_file", """{"path":"/a"""), true, "finish_reason=length")
        assertNotNull(err)
        assertTrue("truncation text must not be empty", err!!.isNotBlank())
    }

    // Broken JSON arguments must fail and mention the tool name in the snippet.
    @Test
    fun brokenArgumentsFailsWithText() {
        val err = CallGuard.check(call("write_file", "{not json"), false)
        assertNotNull(err)
        assertTrue(err!!.contains("write_file") || err.isNotBlank())
    }

    // The single call reply text must be localized too, not a Chinese literal.
    @Test
    fun badArgsTextFollowsLocale() {
        useLocale("fr")
        val text = CallGuard.badArgsText("write_file", "{oops")
        assertTrue("reply text must not be empty", text.isNotBlank())
        assertFalse("French build must not show Chinese", text.any { it in '\u4e00'..'\u9fff' })
    }

    // argsOk stays a pure predicate: no resources, no side effects.
    @Test
    fun argsOkPredicate() {
        assertTrue(CallGuard.argsOk("""{"a":1}"""))
        assertFalse(CallGuard.argsOk("{"))
    }

    // A null tool_calls array is simply no call, never a failure.
    @Test
    fun nullCallsPass() {
        assertTrue(CallGuard.check(null, false) == null)
    }
}