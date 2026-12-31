/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-31 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Covers the argument rules of the feedback tool without touching the network.
 *
 * The rules here have to match the server side validation, so these cases run against the pure
 * helpers only: a submission that passes them must be rejected by the endpoint for at most the
 * sixty second window.
 */
package b.ai.agent.tool
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import b.ai.net.api.site.Feedback
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.exec.flow.FB_MAX_CHARS
import b.ai.agent.tool.exec.flow.FB_MAX_CONTACT
import b.ai.agent.tool.exec.flow.fbCategory
import b.ai.agent.tool.exec.flow.fbCategoryLabel
import b.ai.agent.tool.exec.flow.fbContactError
import b.ai.agent.tool.exec.flow.fbContentError
import b.ai.agent.tool.exec.flow.fbDoneText
import b.ai.agent.tool.exec.flow.fbFailText
import b.ai.agent.tool.exec.flow.fbResolveContact
import b.ai.agent.tool.exec.flow.feedback
import b.ai.agent.tool.exec.toolHelp
import b.ai.agent.tool.schema.params
@RunWith(AndroidJUnit4::class)
class FeedbackToolTest {
    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
    }
    @Test
    fun categoryFallsBackToOther() {
        assertEquals(Feedback.BUG, fbCategory("bug"))
        assertEquals(Feedback.BUG, fbCategory(" BUG "))
        assertEquals(Feedback.IDEA, fbCategory("idea"))
        assertEquals(Feedback.OTHER, fbCategory("other"))
        assertEquals(Feedback.OTHER, fbCategory("随便写的"))
        assertEquals(Feedback.OTHER, fbCategory(""))
    }
    @Test
    fun everyCategoryHasALabel() {
        assertTrue(fbCategoryLabel(Feedback.BUG).isNotBlank())
        assertTrue(fbCategoryLabel(Feedback.IDEA).isNotBlank())
        assertTrue(fbCategoryLabel(Feedback.OTHER).isNotBlank())
    }
    @Test
    fun contentWindowMatchesTheServer() {
        assertNotNull("empty body must be rejected", fbContentError(""))
        assertNotNull("blank body must be rejected", fbContentError("    "))
        assertNotNull("one char is below the floor", fbContentError("啊"))
        assertNotNull("three chars stay below the floor", fbContentError("abc"))
        assertNull("four chars hit the floor", fbContentError("abcd"))
        assertNull("a normal body passes", fbContentError("打开 glb 就闪退"))
        assertNull("exactly the cap passes", fbContentError("a".repeat(FB_MAX_CHARS)))
        assertNotNull("one char past the cap fails", fbContentError("a".repeat(FB_MAX_CHARS + 1)))
    }
    @Test
    fun contentLengthIsMeasuredAfterTrimming() {
        assertNull("padding must not push the body past the cap", fbContentError("  " + "a".repeat(FB_MAX_CHARS) + "  "))
    }
    @Test
    fun contactMustBeAMailbox() {
        assertNotNull("empty contact must be rejected", fbContactError(""))
        assertNotNull("no at sign", fbContactError("mubai0122"))
        assertNotNull("nothing after the dot", fbContactError("a@b."))
        assertNotNull("spaces are not allowed", fbContactError("a b@c.com"))
        assertNotNull("two at signs", fbContactError("a@b@c.com"))
        assertNull("a plain mailbox passes", fbContactError("mubai0122@example.com"))
        assertNotNull("too long fails", fbContactError("a".repeat(FB_MAX_CONTACT) + "@b.com"))
    }
    @Test
    fun argumentContactWinsOverTheStoredOne() {
        val before = Cfg.fbEmail
        try {
            Cfg.fbEmail = "stored@example.com"
            assertEquals("arg@example.com", fbResolveContact(" arg@example.com "))
            assertEquals("stored@example.com", fbResolveContact(""))
            assertEquals("stored@example.com", fbResolveContact("   "))
        } finally {
            Cfg.fbEmail = before
        }
    }
    @Test
    fun emptyArgumentAndEmptyStoredStayEmpty() {
        val before = Cfg.fbEmail
        try {
            Cfg.fbEmail = ""
            assertEquals("", fbResolveContact(""))
            assertNotNull("no mailbox anywhere must fail the check", fbContactError(fbResolveContact("")))
        } finally {
            Cfg.fbEmail = before
        }
    }
    @Test
    fun doneTextCarriesTheItemNumber() {
        val t = fbDoneText(42, Feedback.BUG)
        assertTrue("item number missing", t.contains("#42"))
        assertTrue("category label missing", t.contains(fbCategoryLabel(Feedback.BUG)))
        assertTrue("the sixty second window must be mentioned", t.contains("60"))
    }
    @Test
    fun rateLimitFailureTellsTheModelToWait() {
        val t = fbFailText("提交太快了，60 秒后再试")
        assertTrue(t.startsWith("提交失败"))
        assertTrue("must explain the window", t.contains("60"))
    }
    @Test
    fun otherFailuresKeepTheServerMessage() {
        assertEquals("提交失败：服务器开小差", fbFailText("服务器开小差"))
        assertEquals("提交失败：未知错误", fbFailText("  "))
    }
    @Test
    fun executorRejectsBadArgumentsBeforeAnyRequest() {
        val empty = feedback(JSONObject().put("content", "  "))
        assertTrue("empty body must fail locally", !empty.ok)
        val short = feedback(JSONObject().put("content", "啊").put("contact", "a@b.com"))
        assertTrue("one char body must fail locally", !short.ok)
        val before = Cfg.fbEmail
        try {
            Cfg.fbEmail = ""
            val noMail = feedback(JSONObject().put("content", "打开 glb 就闪退"))
            assertTrue("missing mailbox must fail locally", !noMail.ok)
            assertTrue("must point the model at ask_user", noMail.text.contains("ask_user"))
        } finally {
            Cfg.fbEmail = before
        }
    }
    @Test
    fun toolIsRegisteredEverywhere() {
        assertTrue("feedback missing from Tools.all", Tools.all.contains(Tools.FEEDBACK))
        assertTrue("label must not fall back to the raw name", Tools.label(Tools.FEEDBACK) != Tools.FEEDBACK)
        assertTrue("feedback must stay blocked in plan mode", Tools.PLAN_OFF.contains(Tools.FEEDBACK))
        assertTrue("feedback reaches the network, never the minimal set", Tools.FEEDBACK !in Tools.MIN_SET)
    }
    @Test
    fun riskStaysHigh() {
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.FEEDBACK))
        assertTrue("feedback is not an extreme tool", !Tools.canBeExtreme(Tools.FEEDBACK))
    }
    @Test
    fun schemaDeclaresTheThreeParameters() {
        val arr = Tools.allDefinitions()
        var found: JSONObject? = null
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i).optJSONObject("function") ?: continue
            if (o.optString("name") == Tools.FEEDBACK) found = o
        }
        assertNotNull("feedback schema missing from the table", found)
        val params = found!!.getJSONObject("parameters")
        val props = params.getJSONObject("properties")
        assertTrue("content is required", props.has("content"))
        assertTrue("category is offered", props.has("category"))
        assertTrue("contact is offered", props.has("contact"))
        assertEquals(Feedback.BUG, props.getJSONObject("category").getJSONArray("enum").getString(0))
        assertTrue("schema must require content", params.getJSONArray("required").length() == 1)
    }
    @Test
    fun helpAliasResolvesToTheTool() {
        val hit = toolHelp(JSONObject().put("name", "反馈"))
        assertTrue("alias must reach the feedback entry", hit.text.contains(Tools.FEEDBACK))
    }
}