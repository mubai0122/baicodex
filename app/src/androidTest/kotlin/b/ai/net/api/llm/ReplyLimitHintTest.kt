/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins when an empty reply may be blamed on the output budget.
 *
 * A turn that came back with hidden thinking only used to be explained as a spent budget even when
 * the reader never reported a limit at all, which told the user to raise a cap the request never
 * sent. The hint now depends on the state the reader actually collected.
 */

package b.ai.net.api.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.net.api.llm.wire.ReplyDiag

@RunWith(AndroidJUnit4::class)
class ReplyLimitHintTest {

    // The classic spent budget states all name a limit
    @Test
    fun limitStatesAreRecognised() {
        assertTrue(ReplyDiag.limitSignalled("length"))
        assertTrue(ReplyDiag.limitSignalled("status=incomplete reason=max_output_tokens"))
        assertTrue(ReplyDiag.limitSignalled("stop_reason=max_tokens"))
    }

    // A blank or ordinary state says nothing about the budget
    @Test
    fun blankStateIsNoLimit() {
        assertFalse(ReplyDiag.limitSignalled(""))
        assertFalse(ReplyDiag.limitSignalled("?"))
        assertFalse(ReplyDiag.limitSignalled("stop"))
        assertFalse(ReplyDiag.limitSignalled("end_turn"))
    }

    // A blank state keeps the thinking size but drops the claim about a cap
    @Test
    fun blankStateGetsTheSoftHint() {
        val err = ReplyDiag.emptyError("finish_reason", "", "思考很长的内容")
        assertTrue("got: $err", err.contains("finish_reason=?"))
        assertTrue("the thinking size must be named", err.contains("思考很长的内容"))
        assertFalse("no cap claim without a limit state", err.contains("已占满输出"))
    }

    // A reported limit keeps the original hard hint
    @Test
    fun limitStateKeepsTheHardHint() {
        val err = ReplyDiag.emptyError("finish_reason", "length", "思考很长的内容")
        assertTrue("got: $err", err.contains("finish_reason=length"))
        assertTrue("the cap claim must stay", err.contains("已占满输出"))
    }

    // No thinking means no hint at all, whatever the state says
    @Test
    fun noThinkingMeansNoHint() {
        assertTrue(ReplyDiag.emptyError("finish_reason", "length", "").endsWith("finish_reason=length"))
    }
}