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
 * Pins the app_setting tool contract.
 *
 * Two properties matter more than any other. Credentials must never be readable: no list, search
 * or get output may carry a secret key, and the only way to write one is replace_key, whose
 * answer may not echo the value. And the catalog must stay honest: every entry has to answer its
 * own read, publish a parseable default and keep its own key type.
 *
 * Every key touched here is written back to its original value in tearDown so the test never
 * leaves the device with a changed setting.
 */

package b.ai.agent.tool

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.AgentMode
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.app.CfgEntries
import b.ai.core.cfg.app.CfgEntryOf
import b.ai.core.cfg.app.CfgKind
import b.ai.core.cfg.app.CfgPages
import b.ai.core.cfg.app.CfgSecretOf
import b.ai.core.cfg.app.CfgSecrets
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.agent.tool.exec.device.SET_ACT_GET
import b.ai.agent.tool.exec.device.SET_ACT_LIST
import b.ai.agent.tool.exec.device.SET_ACT_REPLACE_KEY
import b.ai.agent.tool.exec.device.SET_ACT_RESET
import b.ai.agent.tool.exec.device.SET_ACT_SEARCH
import b.ai.agent.tool.exec.device.SET_ACT_SET
import b.ai.agent.tool.exec.device.appSettingKindLabel
import b.ai.agent.tool.exec.device.appSettingPageEntries
import b.ai.agent.tool.exec.device.appSettingPageTitle
import b.ai.agent.tool.exec.device.appSettingShow

@RunWith(AndroidJUnit4::class)
class AppSettingTest {

    private var modeBefore = AgentMode.STANDARD

    // Original values of the keys this test writes, restored after each case
    private val restore = LinkedHashMap<String, String>()

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        modeBefore = Cfg.agentMode
        restore.clear()
    }

    @After
    fun tearDown() {
        restore.forEach { (key, value) -> CfgEntryOf[key]?.write(value) }
        restore.clear()
        Cfg.agentMode = modeBefore
    }

    // Run one action of the tool, the way the model would call it
    private fun call(action: String, vararg pairs: Pair<String, Any>): ToolOutcome {
        val args = JSONObject().put("action", action)
        pairs.forEach { (k, v) -> args.put(k, v) }
        return Tools.execute(Tools.SETTING, args)
    }

    // Remember a key so tearDown can put it back
    private fun remember(key: String): String {
        val now = CfgEntryOf[key]?.read() ?: ""
        restore.putIfAbsent(key, now)
        return now
    }

    // The tool has to be registered, labelled and reachable from the surface
    @Test
    fun toolIsRegistered() {
        assertTrue("app_setting missing from Tools.all", Tools.SETTING in Tools.all)
        assertEquals("app_setting", Tools.SETTING)
        assertEquals("应用设置", Tools.label(Tools.SETTING))
        val def = Tools.allDefinitions()
        var names = 0
        for (i in 0 until def.length()) {
            val f = def.optJSONObject(i)?.optJSONObject("function") ?: continue
            if (f.optString("name") == Tools.SETTING) names++
        }
        assertEquals("app_setting must be defined exactly once", 1, names)
    }

    // Editing settings is a write, so plan mode has to drop it
    @Test
    fun planModeBlocksTheTool() {
        Cfg.agentMode = AgentMode.PLAN
        assertFalse("plan mode must not offer app_setting", Tools.allowed(Tools.SETTING))
        Cfg.agentMode = AgentMode.STANDARD
        assertTrue(Tools.allowed(Tools.SETTING))
    }

    // The catalog must be internally consistent and free of credential keys
    @Test
    fun catalogIsConsistentAndCarriesNoSecret() {
        assertTrue("catalog looks empty", CfgEntries.size > 100)
        assertEquals("index and list must agree", CfgEntries.size, CfgEntryOf.size)
        assertTrue("credential table looks empty", CfgSecrets.size >= 10)
        CfgEntries.forEach { e ->
            assertEquals("index built the wrong entry for ${e.key}", e, CfgEntryOf[e.key])
            assertFalse("${e.key} is a credential and must stay out of the catalog", e.key in CfgSecretOf)
            assertTrue("${e.key} has no property name", e.prop.isNotBlank())
            assertTrue("${e.key} has no page", e.page.isNotBlank())
            val title = appSettingPageTitle(e.page)
            assertTrue("${e.key} points at an unknown page ${e.page}", CfgPages.any { it.first == e.page })
            assertTrue(title.isNotBlank())
        }
        // Each credential has to point at a replacement lambda
        CfgSecrets.forEach { s ->
            assertEquals(s, CfgSecretOf[s.key])
            assertTrue("${s.key} has no property name", s.prop.isNotBlank())
        }
    }

    // Every entry must answer a read and publish a default the model can compare against
    @Test
    fun everyEntryReadsAndParses() {
        CfgEntries.forEach { e ->
            val now = runCatching { e.read() }.getOrElse { error("${e.key} failed to read: $it") }
            assertNotNull(now)
            when (e.kind) {
                CfgKind.BOOL -> assertTrue("${e.key} default ${e.defText} is not a bool", e.defText == "true" || e.defText == "false")
                CfgKind.INT -> assertTrue("${e.key} default ${e.defText} is not an int", e.defText.toIntOrNull() != null)
                CfgKind.FLOAT -> assertTrue("${e.key} default ${e.defText} is not a float", e.defText.toFloatOrNull() != null)
                CfgKind.STRING -> assertNotNull(e.defText)
            }
            if (e.choices.isNotEmpty()) {
                assertTrue("${e.key} publishes only one choice", e.choices.size > 1)
            }
        }
    }

    // Enum keys must publish their closed choice list, otherwise the model has to guess
    @Test
    fun enumKeysPublishTheirChoices() {
        val mode = CfgEntryOf["agent_mode"] ?: error("agent_mode missing from the catalog")
        assertEquals(CfgKind.STRING, mode.kind)
        assertTrue("agent_mode must publish its choices", mode.choices.contains("plan"))
        assertTrue(mode.choices.contains("standard"))
        remember("agent_mode")
        assertTrue("a published choice must be accepted", mode.write("plan"))
        assertEquals("plan", mode.read())
    }

    // Listing must never carry a credential key as an editable row, and has to point at
    // replace_key for them instead. The single explaining sentence may name them as examples.
    @Test
    fun listNeverShowsCredentialsAndPointsAtReplaceKey() {
        val r = call(SET_ACT_LIST, "limit" to 200)
        assertTrue(r.ok)
        // A catalog row starts with the bullet and prints the key first, so no row may be a secret
        r.text.lines().filter { it.startsWith("· ") }.forEach { row ->
            val key = row.removePrefix("· ").substringBefore("（")
            assertFalse("list emitted a credential row for $key", key in CfgSecretOf)
        }
        assertTrue("list must explain how credentials are handled", r.text.contains(SET_ACT_REPLACE_KEY))
    }

    // Paging: a narrow page filter returns only that page, and the rest is announced
    @Test
    fun listFiltersByPageAndPagesTheRest() {
        val page = CfgPages.first()
        val all = call(SET_ACT_LIST, "page" to page.first, "limit" to 200)
        assertTrue(all.ok)
        assertTrue(all.text.contains(appSettingPageTitle(page.first)))
        val one = call(SET_ACT_LIST, "page" to page.first, "limit" to 1)
        assertTrue(one.ok)
        assertTrue("a truncated page must announce the remaining count", one.text.contains("还有"))
        assertEquals(1, appSettingPageEntries(page.first).size.coerceAtMost(1))
        val second = call(SET_ACT_LIST, "page" to page.first, "limit" to 1, "offset" to 1)
        assertTrue(second.ok)
        assertTrue("offset must move the window", one.text != second.text)
    }

    // An unknown page id is a hard failure that names every legal page id
    @Test
    fun unknownPageFailsAndListsThePages() {
        val r = call(SET_ACT_LIST, "page" to "no_such_page_xyz")
        assertFalse(r.ok)
        assertTrue(r.text.startsWith("失败"))
        CfgPages.forEach { p -> assertTrue("page id ${p.first} missing from the hint", r.text.contains(p.first)) }
    }

    // Search needs a term or a page, and a hit must name the key it matched
    @Test
    fun searchNeedsATermAndFindsKnownKeys() {
        val none = call(SET_ACT_SEARCH)
        assertFalse(none.ok)
        assertTrue(none.text.contains("query"))
        val hit = call(SET_ACT_SEARCH, "query" to "ctx_msg_count")
        assertTrue(hit.ok)
        assertTrue(hit.text.contains("ctx_msg_count"))
        val miss = call(SET_ACT_SEARCH, "query" to "no_such_setting_xyz_${System.nanoTime()}")
        assertTrue("a miss is not an error, it just reports nothing", miss.ok)
        assertTrue(miss.text.contains("没有匹配"))
    }

    // get on a credential must refuse and redirect, never print a value
    @Test
    fun getRefusesCredentials() {
        CfgSecretOf.keys.forEach { key ->
            val r = call(SET_ACT_GET, "key" to key)
            assertFalse("get must refuse the credential $key", r.ok)
            assertTrue("get must point at replace_key for $key", r.text.contains(SET_ACT_REPLACE_KEY))
        }
    }

    // get on a normal key reports value, default, page and property
    @Test
    fun getReportsValueDefaultAndPage() {
        val key = "ctx_msg_count"
        val r = call(SET_ACT_GET, "key" to key)
        assertTrue(r.ok)
        assertTrue(r.text.contains("当前值"))
        assertTrue(r.text.contains("默认值"))
        assertTrue(r.text.contains("所属页"))
        assertTrue(r.text.contains(key))
        val missing = call(SET_ACT_GET, "key" to "no_such_setting_xyz")
        assertFalse(missing.ok)
        assertTrue(missing.text.startsWith("失败"))
        val noKey = call(SET_ACT_GET)
        assertFalse(noKey.ok)
        assertTrue(noKey.text.contains("key"))
    }

    // set writes through the real property, so the next read sees the new value
    @Test
    fun setWritesThroughTheRealProperty() {
        val key = "tts_model"
        val before = remember(key)
        val r = call(SET_ACT_SET, "key" to key, "value" to "probe-model")
        assertTrue(r.ok)
        assertEquals("probe-model", CfgEntryOf[key]?.read())
        assertTrue("the answer must show the new value", r.text.contains("probe-model"))
        assertTrue("the answer must show the old value", r.text.contains(before))
    }

    // A number outside the guard range is clamped, and the answer has to say so
    @Test
    fun setClampsNumbersAndSaysSo() {
        val key = "ctx_msg_count"
        remember(key)
        val r = call(SET_ACT_SET, "key" to key, "value" to 9999)
        assertTrue(r.ok)
        val after = CfgEntryOf[key]?.read()
        assertEquals("the guard must clamp to the upper bound", "150", after)
        assertTrue("a clamped write must be reported: ${r.text}", r.text.contains("被取值范围修正"))
        val low = call(SET_ACT_SET, "key" to key, "value" to -5)
        assertTrue(low.ok)
        assertEquals("the guard must clamp to the lower bound", "10", CfgEntryOf[key]?.read())
    }

    // An enum key must reject a value outside its published choices
    @Test
    fun setRejectsValuesOutsideTheChoices() {
        remember("agent_mode")
        val r = call(SET_ACT_SET, "key" to "agent_mode", "value" to "warp")
        assertFalse(r.ok)
        assertTrue("the refusal must name the legal choices: ${r.text}", r.text.contains("standard"))
        assertEquals(modeBefore.id, CfgEntryOf["agent_mode"]?.read())
    }

    // A value of the wrong type has to fail loudly, not silently do nothing
    @Test
    fun setRejectsWrongTypes() {
        remember("ctx_msg_count")
        val r = call(SET_ACT_SET, "key" to "ctx_msg_count", "value" to "not-a-number")
        assertFalse(r.ok)
        assertTrue(r.text.startsWith("失败"))
    }

    // set on a credential must refuse and redirect to replace_key
    @Test
    fun setRefusesCredentials() {
        CfgSecretOf.keys.forEach { key ->
            val r = call(SET_ACT_SET, "key" to key, "value" to "x")
            assertFalse("set must refuse the credential $key", r.ok)
            assertTrue(r.text.contains(SET_ACT_REPLACE_KEY))
        }
    }

    // A write without a value is a hard failure that reminds the model to read first
    @Test
    fun setWithoutValueFails() {
        val r = call(SET_ACT_SET, "key" to "ctx_msg_count")
        assertFalse(r.ok)
        assertTrue(r.text.contains("value"))
    }

    // reset must return the key to its shipped default
    @Test
    fun resetReturnsToTheShippedDefault() {
        val key = "tts_model"
        remember(key)
        call(SET_ACT_SET, "key" to key, "value" to "probe-model")
        val r = call(SET_ACT_RESET, "key" to key)
        assertTrue(r.ok)
        assertEquals("tts-1", CfgEntryOf[key]?.read())
        assertTrue("the answer must name the default", r.text.contains("tts-1"))
    }

    // reset on a credential must refuse: credentials are not preferences
    @Test
    fun resetRefusesCredentials() {
        val r = call(SET_ACT_RESET, "key" to "api_key")
        assertFalse(r.ok)
        assertTrue(r.text.startsWith("失败"))
    }

    // replace_key without a key has to list what can be replaced, and never a value
    @Test
    fun replaceKeyListsTheCredentialNames() {
        val r = call(SET_ACT_REPLACE_KEY)
        assertFalse(r.ok)
        CfgSecrets.forEach { s -> assertTrue("${s.key} missing from the list", r.text.contains(s.key)) }
    }

    // An empty value is refused: credentials cannot be cleared through the tool
    @Test
    fun replaceKeyRefusesAnEmptyValue() {
        val r = call(SET_ACT_REPLACE_KEY, "key" to "api_key", "value" to "   ")
        assertFalse(r.ok)
        assertTrue(r.text.contains("不能为空"))
    }

    // An unknown credential name must fail and list the legal ones
    @Test
    fun replaceKeyRefusesUnknownNames() {
        val r = call(SET_ACT_REPLACE_KEY, "key" to "not_a_secret_key", "value" to "x")
        assertFalse(r.ok)
        assertTrue(r.text.contains("api_key"))
    }

    // A successful replacement answers with a length only, never with the value itself
    @Test
    fun replaceKeyNeverEchoesTheValue() {
        val marker = "probe-secret-${System.nanoTime()}"
        val before = Cfg.apiKey
        try {
            val r = call(SET_ACT_REPLACE_KEY, "key" to "api_key", "value" to marker)
            assertTrue("replacement must succeed: ${r.text}", r.ok)
            assertFalse("the answer must not carry the new credential", r.text.contains(marker))
            assertTrue("the answer must report the length", r.text.contains("长度 " + marker.length))
        } finally {
            // Put the previous credential back so the device is not left with a probe key
            Cfg.apiKey = before
        }
    }

    // An unknown action has to fail and spell out every legal one
    @Test
    fun unknownActionListsEveryOption() {
        val r = call("teleport")
        assertFalse(r.ok)
        listOf(
            SET_ACT_LIST,
            SET_ACT_SEARCH,
            SET_ACT_GET,
            SET_ACT_SET,
            SET_ACT_RESET,
            SET_ACT_REPLACE_KEY,
        ).forEach { a -> assertTrue("action $a missing from the hint: ${r.text}", r.text.contains(a)) }
    }

    // The pure formatting helpers stay stable: they are what the model reads
    @Test
    fun helpersFormatPredictably() {
        assertEquals("布尔(true/false)", appSettingKindLabel(CfgKind.BOOL))
        assertEquals("整数", appSettingKindLabel(CfgKind.INT))
        assertEquals("小数", appSettingKindLabel(CfgKind.FLOAT))
        assertEquals("字符串", appSettingKindLabel(CfgKind.STRING))
        assertEquals("\"\"", appSettingShow(CfgKind.STRING, ""))
        assertEquals("7", appSettingShow(CfgKind.INT, "7"))
        assertEquals("其它设置", appSettingPageTitle("no_such_page_xyz"))
        assertNull(CfgEntryOf["no_such_setting_xyz"])
    }

    // A page filter accepts the Chinese title as well as the raw page id
    @Test
    fun pageFilterAcceptsTheChineseTitle() {
        val page = CfgPages.first()
        val byId = appSettingPageEntries(page.first)
        val byTitle = appSettingPageEntries(page.second)
        assertTrue(byId.isNotEmpty())
        assertEquals(byId.map { it.key }, byTitle.map { it.key })
        assertTrue("an empty filter lists everything", appSettingPageEntries("").size == CfgEntries.size)
    }
}