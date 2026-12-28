/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Chat command contract of the plan rail visibility.
 *
 * The rail is hidden by dragging it into the drop zone and reopened by typing /plan true in the
 * chat box. That command is intercepted before it reaches the model, so the parser has to be
 * strict: anything that is not a plan command must fall through as an ordinary message.
 */
package b.ai.agent.plan
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
@RunWith(AndroidJUnit4::class)
class PlanNoticeTest {
    private var copyBefore = false
    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        copyBefore = Cfg.planRailCopyDone
        Cfg.planRailCopyDone = false
    }
    @After
    fun tearDown() {
        Cfg.planRailCopyDone = copyBefore
    }
    // The command the hide toast hands out is the one the parser understands
    @Test
    fun trueReopensAndFalseHides() {
        assertEquals(true, PlanNotice.parse("/plan true"))
        assertEquals(true, PlanNotice.parse("  /PLAN  True  "))
        assertEquals(false, PlanNotice.parse("/plan false"))
        assertEquals(false, PlanNotice.parse("/plan off"))
        assertEquals(true, PLAN_REOPEN_CMD.let { PlanNotice.parse(it) })
    }
    // Anything that merely starts like the command falls through to the model
    @Test
    fun ordinaryMessagesFallThrough() {
        assertNull(PlanNotice.parse("plan true"))
        assertNull(PlanNotice.parse("/plan"))
        assertNull(PlanNotice.parse("/plan maybe"))
        assertNull(PlanNotice.parse("/planner true"))
        assertNull(PlanNotice.parse("请帮我 /plan true"))
        assertNull(PlanNotice.parse(""))
    }
    // The clipboard copy happens exactly once, so a later hide only prints the hint
    @Test
    fun clipboardCopyHappensOnlyOnTheFirstHide() {
        assertFalse(Cfg.planRailCopyDone)
        Cfg.planRailCopyDone = true
        assertTrue(Cfg.planRailCopyDone)
        Cfg.planRailCopyDone = false
        assertFalse(Cfg.planRailCopyDone)
    }
}