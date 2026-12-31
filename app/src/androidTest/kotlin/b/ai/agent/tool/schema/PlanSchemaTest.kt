/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-26
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Instrumented tests for the plan tool surface.
 *
 * A model only knows a tool through its schema, so the four plan tools have to be verified from
 * the outside: every one registered, every required argument named, and the id shapes spelled out
 * in the description because the whole surface is addressed by P1 / P1-2.
 */
package b.ai.agent.tool
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.exec.net.rail
import b.ai.agent.tool.schema.flow.planSchema
@RunWith(AndroidJUnit4::class)
class PlanSchemaTest {
    private val all = listOf(Tools.PLAN_CREATE, Tools.PLAN_FIND, Tools.PLAN_STATUS, Tools.PLAN_CLOSE)
    /** Pull the function object of one tool out of the whole surface. */
    private fun def(name: String): JSONObject? {
        val arr = Tools.allDefinitions()
        for (i in 0 until arr.length()) {
            val f = arr.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == name) return f
        }
        return null
    }
    /** Property table of one tool. */
    private fun props(name: String): JSONObject? =
        def(name)?.optJSONObject("parameters")?.optJSONObject("properties")
    /** Required argument names of one tool. */
    private fun required(name: String): List<String> {
        val arr = def(name)?.optJSONObject("parameters")?.optJSONArray("required") ?: JSONArray()
        return (0 until arr.length()).map { arr.optString(it) }
    }
    @Test
    fun allFourPlanToolsAreRegistered() {
        all.forEach { assertNotNull("$it must appear in the tool surface", def(it)) }
        assertTrue(Tools.all.containsAll(all))
    }
    @Test
    fun requiredArgumentsAreNamed() {
        assertEquals(listOf("title", "steps"), required(Tools.PLAN_CREATE))
        assertEquals(listOf("keyword"), required(Tools.PLAN_FIND))
        assertEquals(listOf("id", "status"), required(Tools.PLAN_STATUS))
        assertEquals(listOf("id"), required(Tools.PLAN_CLOSE))
    }
    @Test
    fun everyDocumentedParameterExists() {
        assertTrue(props(Tools.PLAN_CREATE)!!.has("title"))
        assertEquals("array", props(Tools.PLAN_CREATE)!!.optJSONObject("steps")?.optString("type"))
        assertTrue(props(Tools.PLAN_FIND)!!.has("keyword"))
        assertEquals("boolean", props(Tools.PLAN_FIND)!!.optJSONObject("json")?.optString("type"))
        assertTrue(props(Tools.PLAN_STATUS)!!.has("status"))
        assertTrue(props(Tools.PLAN_CLOSE)!!.has("id"))
        assertEquals("boolean", props(Tools.PLAN_CLOSE)!!.optJSONObject("reopen")?.optString("type"))
    }
    // Both id shapes have to be documented, otherwise the model sends the wrong level
    @Test
    fun descriptionExplainsBothIdShapes() {
        val create = def(Tools.PLAN_CREATE)?.optString("description").orEmpty()
        assertTrue(create.contains("P1"))
        assertTrue(create.contains("P1-1"))
        assertTrue("must mention the rail", create.contains("Plan"))
        val status = def(Tools.PLAN_STATUS)?.optString("description").orEmpty()
        assertTrue(status.contains("P1-2"))
        assertTrue("must list the three tokens", status.contains("待完成"))
        assertTrue(status.contains("进行中"))
        assertTrue(status.contains("已完成"))
        val close = def(Tools.PLAN_CLOSE)?.optString("description").orEmpty()
        assertTrue(close.contains("reopen"))
    }
    // The plan tools stay usable in plan mode: planning is not a side effect
    @Test
    fun planToolsStayEnabledInPlanMode() {
        all.forEach { assertFalse("$it must not be blocked in plan mode", Tools.PLAN_OFF.contains(it)) }
    }
    // Every plan tool is high risk, and none of them is the root module flash
    @Test
    fun everyPlanToolIsPlainHighRisk() {
        all.forEach { name ->
            assertEquals("$name must be high risk", ToolRisk.HIGH, Tools.risk(name))
            assertFalse("$name must not be extreme", Tools.alwaysConfirm(name))
        }
    }
    @Test
    fun everyPlanToolHasAHumanLabel() {
        all.forEach { name ->
            val label = Tools.label(name)
            assertTrue("label must not fall back to the raw name", label.isNotBlank())
            assertFalse(label == name)
        }
    }
    // Guards the schema helper itself: an empty array in must produce four entries out
    @Test
    fun planSchemaIsAlsoUsableDirectly() {
        val arr = JSONArray()
        planSchema(arr)
        assertEquals(4, arr.length())
        val names =
            (0 until arr.length()).map {
                arr.optJSONObject(it)?.optJSONObject("function")?.optString("name").orEmpty()
            }
        assertEquals(all, names)
    }
}