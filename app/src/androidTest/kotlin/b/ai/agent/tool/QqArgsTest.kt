/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-21
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * File: QqArgsTest.kt
 * Purpose: Pins the argument normalisation of the qq_bot tool and the registration invariants
 * that the tool loop relies on: the tool is listed, labelled, blocked in plan mode and marked
 * high risk because sending a message cannot be undone.
 */

package b.ai.agent.tool

import b.ai.core.cfg.app.AgentMode
import b.ai.net.qq.QqConf
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.agent.tool.exec.net.qqBool
import b.ai.agent.tool.exec.net.qqKind
import b.ai.agent.tool.exec.net.qqTarget
import b.ai.agent.tool.schema.net.qqSchema

class QqArgsTest {

    // Channel names are case and whitespace insensitive, anything else is rejected
    @Test
    fun kindNormalisationIsCaseInsensitive() {
        assertEquals("c2c", qqKind(" C2C "))
        assertEquals("group", qqKind("Group"))
        assertEquals("channel", qqKind("channel"))
        assertEquals("dms", qqKind("dms"))
        assertNull(qqKind(""))
        assertNull(qqKind("private"))
    }

    // Target ids must be plain tokens so a slash cannot be smuggled into the request path
    @Test
    fun targetRejectsPathSeparatorsAndBlanks() {
        assertEquals("E7A4B0C2", qqTarget(" E7A4B0C2 "))
        assertEquals("group_openid-1", qqTarget("group_openid-1"))
        assertNull(qqTarget(""))
        assertNull(qqTarget("ab"))
        assertNull(qqTarget("../users/x"))
        assertNull(qqTarget("has space"))
        assertNull(qqTarget("x".repeat(129)))
    }

    // The markdown flag may arrive as a JSON boolean, a number or a string
    @Test
    fun booleanArgumentAcceptsThreeShapes() {
        assertEquals(true, qqBool(JSONObject().put("markdown", true), "markdown", false))
        assertEquals(false, qqBool(JSONObject().put("markdown", "false"), "markdown", true))
        assertEquals(true, qqBool(JSONObject().put("markdown", 1), "markdown", false))
        assertEquals(true, qqBool(JSONObject().put("markdown", "YES"), "markdown", false))
        assertEquals(false, qqBool(JSONObject(), "markdown", false))
        assertEquals(true, qqBool(JSONObject(), "markdown", true))
    }

    // The schema emits the tool once with an action field and a required list
    @Test
    fun schemaDeclaresTheTool() {
        val arr = org.json.JSONArray()
        qqSchema(arr)
        assertEquals(1, arr.length())
        val f = arr.getJSONObject(0).getJSONObject("function")
        assertEquals(Tools.QQ_BOT, f.getString("name"))
        val props = f.getJSONObject("parameters").getJSONObject("properties")
        assertTrue(props.has("action"))
        assertTrue(props.has("kind"))
        assertTrue(props.has("target"))
        assertTrue(props.has("content"))
        assertTrue(props.has("msg_id"))
        assertTrue(props.has("msg_seq"))
    }

    // Registration: listed, labelled, blocked in plan mode and high risk
    @Test
    fun toolIsRegisteredAndGuarded() {
        assertTrue(Tools.all.contains(Tools.QQ_BOT))
        assertEquals("QQ 机器人", Tools.label(Tools.QQ_BOT))
        // High risk, but not the extreme root module flash: a stored allow still applies
        assertEquals(ToolRisk.HIGH, Tools.risk(Tools.QQ_BOT))
        assertFalse(Tools.alwaysConfirm(Tools.QQ_BOT))
        val before = Tools.modeSrc
        try {
            Tools.modeSrc = { AgentMode.PLAN }
            assertTrue(!Tools.allowed(Tools.QQ_BOT))
            Tools.modeSrc = { AgentMode.STANDARD }
            assertTrue(Tools.allowed(Tools.QQ_BOT))
        } finally {
            Tools.modeSrc = before
        }
    }

    // Config validation catches a bad appId and a bad secret before anything is written
    @Test
    fun configCheckRejectsBadCredentials() {
        assertNotNull(QqConf.check("", "abcdefghijklmnop"))
        assertNotNull(QqConf.check("abc", "abcdefghijklmnop"))
        assertNotNull(QqConf.check("102030405", ""))
        assertNotNull(QqConf.check("102030405", "short"))
        assertNotNull(QqConf.check("102030405", "has space in secret value"))
        assertEquals("", QqConf.check("102030405", "abcdefghijklmnopqrstuv"))
    }
}