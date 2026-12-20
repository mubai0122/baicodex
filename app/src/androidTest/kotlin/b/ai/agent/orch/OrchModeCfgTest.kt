/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the orchestration mode layer.
 *
 * The comprehensive planning mode stacks the step chain and the DAG, while the
 * classic mode keeps the old exclusive form. Everything asserted here is the
 * wiring that decides which fragments reach the system prompt, so a regression
 * shows up as a planning block silently missing from the prompt.
 */

package b.ai.agent.orch

import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OrchModeCfgTest {

    private lateinit var saved: Map<String, Any>

    // Snapshot of every key this suite touches, restored after each case so the
    // remaining instrumentation run starts from the user's own settings
    private val keys = listOf(
        "orch_mode", "plan_first", "orch_form",
        "orch_full_chain", "orch_full_dag",
        "orch_plan_mode", "orch_dual_plan", "orch_backup_plan", "orch_auto_priority"
    )

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = keys.associateWith { readKey(it) }
    }

    @After
    fun tearDown() {
        saved.forEach { (k, v) -> writeKey(k, v) }
    }

    private fun readKey(key: String): Any = when (key) {
        "orch_mode" -> Cfg.orchMode
        "plan_first" -> Cfg.planFirst
        "orch_form" -> Cfg.orchForm
        "orch_full_chain" -> Cfg.orchFullChain
        "orch_full_dag" -> Cfg.orchFullDag
        "orch_plan_mode" -> Cfg.orchPlanMode
        "orch_dual_plan" -> Cfg.orchDualPlan
        "orch_backup_plan" -> Cfg.orchBackupPlan
        "orch_auto_priority" -> Cfg.orchAutoPriority
        else -> error("unknown key $key")
    }

    private fun writeKey(key: String, v: Any) {
        when (key) {
            "orch_mode" -> Cfg.orchMode = v as String
            "plan_first" -> Cfg.planFirst = v as Boolean
            "orch_form" -> Cfg.orchForm = v as String
            "orch_full_chain" -> Cfg.orchFullChain = v as Boolean
            "orch_full_dag" -> Cfg.orchFullDag = v as Boolean
            "orch_plan_mode" -> Cfg.orchPlanMode = v as Boolean
            "orch_dual_plan" -> Cfg.orchDualPlan = v as Boolean
            "orch_backup_plan" -> Cfg.orchBackupPlan = v as Boolean
            "orch_auto_priority" -> Cfg.orchAutoPriority = v as Boolean
        }
    }

    @Test
    fun comprehensiveModeIsTheDefault() {
        assertEquals("default orchestration mode", "full", Cfg.orchMode)
        assertTrue("comprehensive mode must report itself", Cfg.orchFull)
    }

    @Test
    fun unknownModeFallsBackToComprehensive() {
        Cfg.orchMode = "nonsense"
        assertEquals("garbage must not disable orchestration", "full", Cfg.orchMode)
    }

    @Test
    fun classicModeKeepsTheExclusiveForm() {
        Cfg.orchMode = "classic"
        Cfg.orchForm = "chain"
        assertTrue("chain on in classic", Cfg.orchChainOn)
        assertFalse("dag off while chain selected", Cfg.orchDagOn)

        Cfg.orchForm = "dag"
        assertFalse("chain off while dag selected", Cfg.orchChainOn)
        assertTrue("dag on in classic", Cfg.orchDagOn)

        Cfg.orchForm = "off"
        assertFalse("both off when form is off", Cfg.orchChainOn || Cfg.orchDagOn)
    }

    @Test
    fun comprehensiveModeStacksChainAndDag() {
        Cfg.orchMode = "full"
        Cfg.orchFullChain = true
        Cfg.orchFullDag = true
        assertTrue("chain on in comprehensive", Cfg.orchChainOn)
        assertTrue("dag on in comprehensive", Cfg.orchDagOn)

        Cfg.orchFullDag = false
        assertTrue("chain survives dag off", Cfg.orchChainOn)
        assertFalse("dag follows its own switch", Cfg.orchDagOn)
    }

    @Test
    fun comprehensiveSwitchesDefaultToOn() {
        // The user asked for every switch of the mode to ship enabled
        Cfg.orchMode = "full"
        assertTrue("plan mode default", Cfg.orchPlanMode)
        assertTrue("dual plan default", Cfg.orchDualPlan)
        assertTrue("backup plan default", Cfg.orchBackupPlan)
        assertTrue("auto priority default", Cfg.orchAutoPriority)
    }

    @Test
    fun classicModeIgnoresTheComprehensiveSwitches() {
        Cfg.orchMode = "classic"
        Cfg.orchForm = "chain"
        Cfg.orchFullDag = true
        // The classic form owns the choice, so the comprehensive DAG switch must
        // not leak a second planning block into the prompt
        assertFalse("classic must not read the comprehensive dag switch", Cfg.orchDagOn)
    }
}