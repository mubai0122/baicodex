/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24 06:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */
/**
 * Ring view summary strings: the cache rate owns its own key so it can ride on the right of the
 * used line, and the secondary line keeps only the input and output figures.
 */
package b.ai.ui.screen.chat.main
import android.content.Context
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import b.ai.R
class CtxLineTextTest {
    private val ctx: Context = InstrumentationRegistry.getInstrumentation().targetContext
    // The cache rate key carries exactly one integer placeholder and prints a percent sign
    @Test
    fun cacheLinePrintsWholePercent() {
        val out = ctx.getString(R.string.ctx_line_cache, 42)
        assertTrue(out.contains("42%"))
        assertTrue(out.indexOf("42") >= 0)
    }
    // The secondary line keeps the two token figures and no longer repeats the cache rate
    @Test
    fun subLineKeepsOnlyInputAndOutput() {
        val out = ctx.getString(R.string.ctx_line_sub, "1.2k", "3.4k")
        assertTrue(out.contains("1.2k"))
        assertTrue(out.contains("3.4k"))
        assertFalse(out.contains("%"))
    }
}
