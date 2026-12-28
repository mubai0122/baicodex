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
 * Pins the plan store contract.
 *
 * The four plan tools and the chat rail read one store, so the ids it hands out are the only
 * handle the model has: P1 for the plan, P1-2 for one secondary entry. The persistence assertion
 * is the important one, because a plan that vanishes on restart would silently break a long run.
 * Every case snapshots the live store first and restores it afterwards.
 */
package b.ai.agent.plan
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import b.ai.core.cfg.io.Prefs
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class PlansTest {
    private val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
    private var beforePlans = ""
    private var beforeSeq = ""
    private var beforeHidden = ""
    private var beforeSid: (() -> String?)? = null
    @Before
    fun setUp() {
        Cfg.init(ctx)
        val p = Prefs.get(ctx)
        beforePlans = p.getString("plans", "").orEmpty()
        beforeSeq = p.getString("plan_seq", "").orEmpty()
        beforeHidden = p.getString("plan_hidden_sids", "").orEmpty()
        beforeSid = Plans.sidSrc
        // The store reads the owning chat through sidSrc, so the contract pins one session
        Plans.sidSrc = { "s-main" }
        Plans.reload(ctx)
        Plans.clear()
        Cfg.planHiddenSids = ""
    }
    @After
    fun tearDown() {
        val p = Prefs.get(ctx)
        p.edit()
            .putString("plans", beforePlans)
            .putString("plan_seq", beforeSeq)
            .putString("plan_hidden_sids", beforeHidden)
            .apply()
        Cfg.planHiddenSids = beforeHidden
        beforeSid?.let { Plans.sidSrc = it }
        Plans.reload(ctx)
    }
    // Create hands out P1 for the plan and P1-1, P1-2 for its entries
    @Test
    fun createAssignsBothIdLevels() {
        val p = Plans.create("发布 4.5.0", listOf("写代码", "跑测试"))
        assertEquals("P1", p.id)
        assertEquals(listOf("P1-1", "P1-2"), p.steps.map { it.id })
        assertEquals(2, p.total)
        assertEquals(0, p.doneCount)
        assertEquals(PlanStatus.PENDING, p.status)
        assertFalse(p.closed)
    }
    // A blank title falls back to the sequence number instead of an empty row on the rail
    @Test
    fun blankTitleFallsBackToTheSequence() {
        val p = Plans.create("   ", listOf("一条"))
        assertEquals("计划1", p.title)
    }
    // Sequence numbers keep climbing across plans, so an old id is never reused
    @Test
    fun sequenceNeverReusesAnId() {
        val a = Plans.create("A", listOf("a"))
        val b = Plans.create("B", listOf("b"))
        assertEquals("P1", a.id)
        assertEquals("P2", b.id)
    }
    // The plan row aggregates its entries: all done means done, any movement means doing
    @Test
    fun aggregateStatusFollowsTheEntries() {
        val p = Plans.create("聚合", listOf("一", "二"))
        Plans.setStatus("P1-1", PlanStatus.DOING)
        assertEquals(PlanStatus.DOING, Plans.byId(p.id)?.status)
        Plans.setStatus("P1-1", PlanStatus.DONE)
        assertEquals(PlanStatus.DOING, Plans.byId(p.id)?.status)
        Plans.setStatus("P1-2", PlanStatus.DONE)
        assertEquals(PlanStatus.DONE, Plans.byId(p.id)?.status)
        assertEquals(2, Plans.byId(p.id)?.doneCount)
    }
    // A first level id is the batch form of setStatus, and it reports how many rows moved
    @Test
    fun firstLevelIdUpdatesEveryEntry() {
        Plans.create("批量", listOf("一", "二", "三"))
        assertEquals(3, Plans.setStatus("P1", PlanStatus.DONE))
        assertEquals(3, Plans.byId("P1")?.doneCount)
        // A second level id touches exactly one row
        assertEquals(1, Plans.setStatus("P1-2", PlanStatus.PENDING))
        assertEquals(2, Plans.byId("P1")?.doneCount)
    }
    // An unknown id answers minus one so the tool layer can print its own failure line
    @Test
    fun unknownIdAnswersMinusOne() {
        Plans.create("存在", listOf("一"))
        assertEquals(-1, Plans.setStatus("P99", PlanStatus.DONE))
        assertEquals(-1, Plans.setStatus("P1-9", PlanStatus.DONE))
        assertNull(Plans.byId("P99"))
        assertNull(Plans.stepOf("P1-9"))
    }
    // A plan without entries reports zero moved rows instead of a fake success
    @Test
    fun planWithoutEntriesAnswersZero() {
        Plans.create("空", emptyList())
        assertEquals(0, Plans.setStatus("P1", PlanStatus.DONE))
    }
    // Closing hides a plan from the rail but keeps it in storage, reopen brings it back
    @Test
    fun closeKeepsDataAndReopenRestoresIt() {
        Plans.create("关闭", listOf("一"))
        assertTrue(Plans.close("P1"))
        assertTrue(Plans.active().isEmpty())
        assertEquals(1, Plans.list.size)
        assertTrue(Plans.close("P1", false))
        assertEquals(1, Plans.active().size)
        assertFalse(Plans.close("P99"))
    }
    // Keyword search covers both levels, and an empty keyword lists everything
    @Test
    fun findMatchesBothLevels() {
        Plans.create("发布流程", listOf("写代码", "跑测试"))
        Plans.create("重构任务", listOf("拆文件"))
        assertEquals(2, Plans.find("").size)
        assertEquals(1, Plans.find("发布").size)
        assertEquals(1, Plans.find("P1-2").size)
        assertEquals(1, Plans.find("拆文件").size)
        assertTrue(Plans.find("不存在的词").isEmpty())
    }
    // The acceptance point: a restart reads the very same store back from prefs
    @Test
    fun restartReadsThePlanBackFromPrefs() {
        Plans.create("重启保留", listOf("一", "二"))
        Plans.setStatus("P1", PlanStatus.DOING)
        Plans.create("第二个", listOf("三"))
        Plans.reload(ctx)
        val back = Plans.byId("P1")
        assertNotNull("plan must survive a restart", back)
        assertEquals("重启保留", back!!.title)
        assertEquals(2, back.total)
        assertEquals(PlanStatus.DOING, back.status)
        assertEquals("P2", Plans.list.last().id)
        // The sequence was persisted too, so the next plan keeps climbing
        assertEquals("P3", Plans.create("第三个", listOf("四")).id)
    }
    // The entry ceiling is enforced at create time, so one call cannot flood the rail
    @Test
    fun stepsAreCappedAtTheCeiling() {
        val many = (1..Plans.MAX_STEPS + 10).map { "条目$it" }
        val p = Plans.create("上限", many)
        assertEquals(Plans.MAX_STEPS, p.total)
    }
    // The status parser tolerates the words a model actually sends
    @Test
    fun statusParserAcceptsCommonWords() {
        assertEquals(PlanStatus.PENDING, PlanStatus.parse("待完成"))
        assertEquals(PlanStatus.PENDING, PlanStatus.parse("todo"))
        assertEquals(PlanStatus.DOING, PlanStatus.parse("进行中"))
        assertEquals(PlanStatus.DOING, PlanStatus.parse("in progress"))
        assertEquals(PlanStatus.DONE, PlanStatus.parse("已完成"))
        assertEquals(PlanStatus.DONE, PlanStatus.parse("completed"))
        assertEquals("", PlanStatus.parse("随便"))
    }
    // A status token written by hand into prefs still lands on one of the three known values
    @Test
    fun unknownStoredStatusFallsBackToPending() {
        Plans.create("脏数据", listOf("一"))
        val p = Prefs.get(ctx)
        p.edit()
            .putString(
                "plans",
                "[{\"id\":\"P1\",\"title\":\"脏数据\",\"closed\":false,\"at\":0," +
                    "\"steps\":[{\"id\":\"P1-1\",\"title\":\"一\",\"status\":\"???\",\"at\":0}]}]",
            )
            .apply()
        Plans.reload(ctx)
        assertEquals(PlanStatus.PENDING, Plans.stepOf("P1-1")?.status)
    }
    // A plan belongs to the chat that created it, so another chat sees an empty rail
    @Test
    fun plansStayInsideTheirOwnSession() {
        Plans.create("本会话", listOf("一"))
        assertEquals(1, Plans.active().size)
        assertEquals("s-main", Plans.byId("P1")?.sessionId)
        Plans.sidSrc = { "s-other" }
        assertTrue(Plans.active().isEmpty())
        assertTrue(Plans.find("").isEmpty())
        assertEquals(-1, Plans.setStatus("P1-1", PlanStatus.DONE))
        assertFalse(Plans.close("P1"))
        // The owning chat still sees and edits the same plan
        Plans.sidSrc = { "s-main" }
        assertEquals(1, Plans.setStatus("P1-1", PlanStatus.DONE))
        assertEquals(PlanStatus.DONE, Plans.stepOf("P1-1")?.status)
    }
    // A plan written before the session binding is claimed by the first chat that looks at it,
// so an upgraded install never opens on an empty rail while the plan stays single owner
    @Test
    fun legacyPlanWithoutSessionIsClaimedByTheFirstChat() {
        val p = Prefs.get(ctx)
        p.edit()
            .putString(
                "plans",
                "[{\"id\":\"P7\",\"title\":\"旧计划\",\"closed\":false,\"at\":0," +
                    "\"steps\":[{\"id\":\"P7-1\",\"title\":\"一\",\"status\":\"pending\",\"at\":0}]}]",
            )
            .apply()
        Plans.reload(ctx)
        assertEquals(1, Plans.list.size)
        assertEquals("", Plans.byId("P7")?.sessionId)
        // The first chat that asks for its list takes the orphan over
        Plans.sidSrc = { "s-main" }
        assertEquals(listOf("P7"), Plans.active().map { it.id })
        assertEquals("s-main", Plans.byId("P7")?.sessionId)
        // Another chat still sees nothing, and a restart keeps the binding
        Plans.sidSrc = { "s-other" }
        assertTrue(Plans.active().isEmpty())
        Plans.reload(ctx)
        assertEquals("s-main", Plans.byId("P7")?.sessionId)
        assertTrue(Plans.active().isEmpty())
    }
    // The hidden flag is per session and survives a restart through prefs
    @Test
    fun hiddenFlagIsPerSessionAndPersisted() {
        Plans.create("本会话", listOf("一"))
        Plans.hide()
        assertTrue(Plans.hidden())
        assertTrue(Plans.hidden("s-main"))
        assertFalse(Plans.hidden("s-other"))
        assertFalse(Plans.hidden(""))
        Plans.reload(ctx)
        assertTrue(Plans.hidden("s-main"))
        Plans.show()
        assertFalse(Plans.hidden())
        Plans.reload(ctx)
        assertFalse(Plans.hidden("s-main"))
    }
    // Hiding the same session twice leaves exactly one entry, showing another session is a no-op
    @Test
    fun hiddenListNeverDuplicatesAnEntry() {
        Plans.hide("s-a")
        Plans.hide("s-a")
        Plans.hide("s-b")
        assertTrue(Plans.hidden("s-a"))
        assertTrue(Plans.hidden("s-b"))
        Plans.show("s-z")
        assertTrue(Plans.hidden("s-a"))
        assertTrue(Plans.hidden("s-b"))
        Plans.show("s-a")
        assertFalse(Plans.hidden("s-a"))
        assertTrue(Plans.hidden("s-b"))
    }
}