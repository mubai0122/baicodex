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
 * Pins the tool test registry contract.
 *
 * The settings tool test page trusts the registry blindly: it renders whatever cases the
 * registry exposes and shows PASS only when the executor said ok. A registry that drifts from
 * the real tool table (unknown tool name, duplicate id, a write case pointing outside the
 * sandbox) would paint misleading rows, so the assertions here check the invariants against the
 * live [Tools] object and against file system state, not against hard coded case lists.
 */

package b.ai.agent.tool

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ToolTestKitTest {

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        ToolTestKit.prepare()
    }

    // Every group rendered by the page must have at least one case, otherwise its header would
    // show up empty and "test group" would be a no-op button
    @Test
    fun registryCoversAllNineGroups() {
        ToolTestGroup.entries.forEach { g ->
            assertTrue("group ${g.name} has no cases", ToolTestKit.casesOf(g).isNotEmpty())
        }
        assertEquals(ToolTestKit.cases.size, ToolTestGroup.entries.sumOf { ToolTestKit.casesOf(it).size })
    }

    // Row keys are the case id, so duplicates would make two rows share one result slot
    @Test
    fun caseIdsAreUniqueAndNonBlank() {
        val ids = ToolTestKit.cases.map { it.id }
        assertTrue("case ids must not be blank", ids.none { it.isBlank() })
        assertEquals("duplicate case id", ids.size, ids.toSet().size)
    }

    // Tools.all is dynamic (linux, search, media engines, module flash are added at run time),
    // so the known set here is the union of the live table and the conditional entries
    @Test
    fun everyCaseNamesAKnownTool() {
        val known = buildSet {
            addAll(Tools.all)
            addAll(Tools.SSH_ALL)
            addAll(listOf(Tools.LINUX, Tools.WEB_SEARCH, Tools.GEN_IMAGE, Tools.GEN_VIDEO, Tools.GEN_SPEECH, Tools.MOD))
        }
        ToolTestKit.cases.forEach { c ->
            assertTrue("unknown tool in registry: ${c.tool}", c.tool in known)
        }
    }

    // Static skip rows must not carry a precondition or custom arguments: they are never run,
    // and a stale args lambda would silently become live the day the skip reason is dropped
    @Test
    fun skipCasesCarryNoPreconditionOrArgs() {
        val skips = ToolTestKit.cases.filter { it.skipRes != 0 }
        assertTrue("registry should keep some rows on static skip", skips.isNotEmpty())
        skips.forEach { c ->
            assertEquals("skip case ${c.id} must not declare pre", null, c.pre)
            assertEquals("skip case ${c.id} must not declare args", 0, c.args().length())
        }
    }

    // Write class cases may only ever touch the sandbox: every absolute path argument they build
    // has to live under ToolTestKit.sandbox()
    @Test
    fun fileGroupCasePathsStayInsideSandbox() {
        val root = ToolTestKit.sandbox().absolutePath
        val pathKeys = listOf("path", "ws", "file", "out", "from", "to")
        ToolTestKit.casesOf(ToolTestGroup.FILE).filter { it.skipRes == 0 }.forEach { c ->
            val o = c.args()
            pathKeys.forEach { k ->
                if (o.has(k)) {
                    val v = o.optString(k, "")
                    if (v.startsWith("/")) {
                        assertTrue("${c.id} path $k escapes sandbox: $v", v.startsWith(root))
                    }
                }
            }
        }
    }

    // The read cases depend on these fixtures; losing one would turn read rows red for no reason
    @Test
    fun prepareSeedsTheFixtures() {
        val d = ToolTestKit.sandbox()
        assertTrue(d.isDirectory)
        listOf("seed.txt", "edit.txt", "del.txt", "move.txt", "Sample.kt", "Other.kt").forEach { n ->
            assertNotNull("missing fixture $n", File(d, n).takeIf { it.isFile })
        }
        assertTrue(File(d, "edit.txt").readText().contains("beta"))
        assertTrue(File(d, "Other.kt").readText().contains("import demo.Sample"))
    }

    // A rerun must start from the same state, so any leftover from a previous run is wiped
    @Test
    fun prepareWipesStaleFiles() {
        val d = ToolTestKit.sandbox()
        val stale = File(d, "stale-from-last-run.txt")
        stale.writeText("junk")
        assertTrue(stale.isFile)
        ToolTestKit.prepare()
        assertTrue("stale file must be gone after prepare", !stale.exists())
        assertTrue(File(d, "seed.txt").isFile)
    }

    // Unknown tools skip instead of failing: the row must not blink red just because a tool is
    // unavailable in this build
    @Test
    fun unknownToolSkipsWithoutExecuting() {
        val c = ToolTestCase("no_such_tool_xyz", ToolTestGroup.BASE)
        val r = ToolTestKit.run(c)
        assertEquals(ToolTestState.SKIP, r.state)
        assertTrue(r.text.isNotEmpty())
    }

    // Static skip rows answer straight from the reason text and never reach the executor
    @Test
    fun staticSkipRowReturnsReasonText() {
        val c = ToolTestCase(Tools.MEMORY, ToolTestGroup.BASE, skipRes = b.ai.R.string.se_tt_skip_danger)
        val r = ToolTestKit.run(c)
        assertEquals(ToolTestState.SKIP, r.state)
        assertEquals(ApplicationProvider.getApplicationContext<android.content.Context>().getString(b.ai.R.string.se_tt_skip_danger), r.text)
    }

    // Per group lookup must only return that group's cases and preserve registry order
    @Test
    fun casesOfFiltersByGroup() {
        ToolTestGroup.entries.forEach { g ->
            assertTrue(ToolTestKit.casesOf(g).all { it.group == g })
        }
        val ids = ToolTestKit.casesOf(ToolTestGroup.FILE).map { it.id }
        assertEquals(ids, ToolTestKit.cases.filter { it.group == ToolTestGroup.FILE }.map { it.id })
    }

    // Args are lazily built so a sandbox path rebound between runs is always respected
    @Test
    fun fileCaseArgsResolveInsideCurrentSandbox() {
        val c = ToolTestKit.casesOf(ToolTestGroup.FILE).first { it.tool == Tools.READ }
        val path = c.args().getString("path")
        assertEquals(File(ToolTestKit.sandbox(), "seed.txt").absolutePath, path)
        val o: JSONObject = c.args()
        assertTrue(o.has("path"))
    }
}