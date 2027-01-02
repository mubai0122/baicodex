/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.chat.list

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.core.cfg.app.Cfg
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The thinking wave has to stop the moment body text exists, and the header has to report how long
 * the thought took instead of the generic working label.
 *
 * The duration text goes through secText, so the formatting rule is asserted here as well: one
 * decimal under ten seconds, whole seconds above.
 */
@RunWith(AndroidJUnit4::class)
class ThinkDoneTitleTest {

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
    }

    // Only the newest block of a live run with an empty body keeps the wave running
    @Test
    fun waveStopsAsSoonAsBodyTextArrives() {
        assertTrue("a live run with no body text is still thinking", thinkWorking(true, true, true))
        assertFalse("body text must stop the wave", thinkWorking(true, true, false))
        assertFalse("a finished run must not spin", thinkWorking(true, false, true))
        assertFalse("an older block must never spin", thinkWorking(false, true, true))
    }

    // The finished header uses the shared second formatter, one decimal below ten seconds
    @Test
    fun shortDurationKeepsOneDecimal() {
        assertEquals("0.4", secText(420L))
        assertEquals("1.5", secText(1500L))
        assertEquals("9.9", secText(9999L))
    }

    // Above ten seconds the header only shows whole seconds
    @Test
    fun longDurationDropsTheDecimal() {
        assertEquals("10", secText(10_000L))
        assertEquals("42", secText(42_600L))
    }

    // The finished title resource must insert the measured duration whatever locale is active
    @Test
    fun doneTitleCarriesTheNumber() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        // The resource is resolved with an explicit zh locale so the case never depends on the
        // language the test device happens to run in
        val conf = android.content.res.Configuration(ctx.resources.configuration)
        conf.setLocale(java.util.Locale.SIMPLIFIED_CHINESE)
        val res = ctx.createConfigurationContext(conf).resources
        val zh = res.getString(b.ai.R.string.cs_think_done_fmt, "3.2")
        assertTrue("the zh title must carry the number", zh.contains("3.2"))
        assertTrue("the zh title must mention the finished thought", zh.contains("思考"))
    }
}