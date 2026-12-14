/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the exclusive orchestration form. Chain and DAG used
 * to be two independent booleans, so one system prompt could carry both planning
 * blocks. They are now a single tri-state value; these cases pin down the
 * normalisation rules and prove the two derived reads can never be true at once.
 */

package b.ai.core.cfg.app

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class OrchFormTest {

    private var original = ""

    @Before
    fun setUp() {
        original = Cfg.orchForm
    }

    @After
    fun tearDown() {
        // Restore the user value so running the suite never changes behaviour
        Cfg.orchForm = original
    }

    // Chain must switch the derived chain flag on and the DAG flag off
    @Test
    fun chainIsExclusive() {
        Cfg.orchForm = "chain"
        assertTrue(Cfg.orchChainOn)
        assertFalse(Cfg.orchDagOn)
        assertEquals("chain", Cfg.orchForm)
    }

    // DAG must switch the derived DAG flag on and the chain flag off
    @Test
    fun dagIsExclusive() {
        Cfg.orchForm = "dag"
        assertTrue(Cfg.orchDagOn)
        assertFalse(Cfg.orchChainOn)
        assertEquals("dag", Cfg.orchForm)
    }

    // Turning both planning blocks off is a legal third state
    @Test
    fun offTurnsBothOff() {
        Cfg.orchForm = "off"
        assertFalse(Cfg.orchChainOn)
        assertFalse(Cfg.orchDagOn)
        assertEquals("off", Cfg.orchForm)
    }

    // The two derived flags must never be true together, whatever was written last
    @Test
    fun derivedFlagsNeverOverlap() {
        listOf("chain", "dag", "off", "chain", "dag").forEach { f ->
            Cfg.orchForm = f
            assertFalse("chain and dag both on after writing $f", Cfg.orchChainOn && Cfg.orchDagOn)
        }
    }

    // Unknown values are normalised to "off" instead of leaking a fourth state
    @Test
    fun unknownValueFallsBackToOff() {
        Cfg.orchForm = "bogus"
        assertEquals("off", Cfg.orchForm)
        assertFalse(Cfg.orchChainOn)
        assertFalse(Cfg.orchDagOn)
    }

    // An empty write must not resurrect the previous form: it clears to off
    @Test
    fun blankValueFallsBackToOff() {
        Cfg.orchForm = "chain"
        Cfg.orchForm = ""
        assertEquals("off", Cfg.orchForm)
        assertFalse(Cfg.orchChainOn)
        assertFalse(Cfg.orchDagOn)
    }
}
