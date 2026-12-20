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
 * Guards the quiet operation decision logic.
 *
 * The three quiet levels degrade rather than fail, and the degradation must be predictable:
 * a user who picked isolation on a device without Shizuku has to land on the window guard,
 * never on silent nothing. This suite pins the degradation chain, the fingerprint equality
 * rule the guard depends on, and the stored value parser, so a refactor can not turn an
 * abort into a silent wrong-screen tap.
 */

package b.ai.device.sys.a11y

import android.view.accessibility.AccessibilityNodeInfo
import androidx.test.core.app.ApplicationProvider
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class QuietGuardTest {

    private var saved = "off"

    @Before
    fun setUp() {
        Cfg.init(ApplicationProvider.getApplicationContext())
        saved = Cfg.a11yQuiet
        Cfg.a11yQuiet = "off"
    }

    @After
    fun tearDown() {
        Cfg.a11yQuiet = saved
    }

    // A fingerprint with every field distinct from the next one built by sig(), so any single
    // field that stops participating in equals() is caught instead of masked by a shared value
    private fun sig(
        pkg: String = "com.example.app",
        cls: String = "com.example.app.MainActivity",
        wid: Int = 12,
        left: Int = 0,
        top: Int = 0,
        right: Int = 1080,
        bottom: Int = 2400,
        displayId: Int = 0
    ) = WinSig(pkg, cls, wid, left, top, right, bottom, displayId)

    @Test
    fun sameWindowIsEqual() {
        assertTrue(sig().same(sig()))
    }

    @Test
    fun packageChangeIsNotEqual() {
        assertFalse(sig().same(sig(pkg = "com.example.other")))
    }

    @Test
    fun activityChangeIsNotEqual() {
        assertFalse(sig().same(sig(cls = "com.example.app.DetailActivity")))
    }

    @Test
    fun windowIdChangeIsNotEqual() {
        assertFalse(sig().same(sig(wid = 13)))
    }

    @Test
    fun boundsChangeIsNotEqual() {
        // Split screen keeps the package and the activity but invalidates every old coordinate
        assertFalse(sig().same(sig(bottom = 1200)))
    }

    @Test
    fun displayChangeIsNotEqual() {
        assertFalse(sig().same(sig(displayId = 2)))
    }

    @Test
    fun nullIsNeverEqual() {
        assertFalse(sig().same(null))
    }

    @Test
    fun briefCarriesNoCoordinates() {
        val text = sig().brief
        assertTrue(text.startsWith("com.example.app/MainActivity#w12@d0"))
        assertFalse(text.contains("1080"))
    }

    @Test
    fun isolationDegradesToGuardWithoutShell() {
        val (lv, note) = Quiet.effective("isolate", QuietSupport(canGuard = true, canIsolate = false))
        assertEquals("guard", lv)
        assertTrue(note.isNotBlank())
    }

    @Test
    fun guardDegradesToOffWhenWindowIsUnreadable() {
        val (lv, note) = Quiet.effective("guard", QuietSupport(canGuard = false, canIsolate = false))
        assertEquals("off", lv)
        assertTrue(note.isNotBlank())
    }

    @Test
    fun isolationGoesStraightToOffWhenNothingWorks() {
        val (lv, _) = Quiet.effective("isolate", QuietSupport(canGuard = false, canIsolate = false))
        assertEquals("off", lv)
    }

    @Test
    fun fullSupportKeepsRequestedLevel() {
        val sup = QuietSupport(canGuard = true, canIsolate = true)
        assertEquals("isolate" to "", Quiet.effective("isolate", sup))
        assertEquals("guard" to "", Quiet.effective("guard", sup))
        assertEquals("off" to "", Quiet.effective("off", sup))
    }

    @Test
    fun effectiveLevelNamesMatchStoredVocabulary() {
        assertEquals("off", QuietLevel.OFF.id)
        assertEquals("guard", QuietLevel.GUARD.id)
        assertEquals("isolate", QuietLevel.ISOLATE.id)
    }

    @Test
    fun unknownStoredValueFallsBackToOff() {
        Cfg.a11yQuiet = "isolate"
        assertEquals("isolate", Cfg.a11yQuiet)
        Cfg.a11yQuiet = "nonsense"
        assertEquals("off", Cfg.a11yQuiet)
        assertFalse(Cfg.a11yQuietOn)
        assertFalse(Cfg.a11yQuietIso)
    }

    @Test
    fun levelFlagsFollowStoredValue() {
        Cfg.a11yQuiet = "guard"
        assertTrue(Cfg.a11yQuietOn)
        assertFalse(Cfg.a11yQuietIso)
        Cfg.a11yQuiet = "isolate"
        assertTrue(Cfg.a11yQuietOn)
        assertTrue(Cfg.a11yQuietIso)
        Cfg.a11yQuiet = "off"
        assertFalse(Cfg.a11yQuietOn)
    }

    @Test
    fun unreadableWindowAbortsInsteadOfPassing() {
        // null means "can not verify" and must never be treated as "unchanged"
        val reason = Quiet.guardBefore(sig(), null)
        assertNotNull(reason)
        assertTrue(reason!!.isNotBlank())
    }

    @Test
    fun firstActionOfSequenceIsAllowed() {
        assertNull(Quiet.guardBefore(null, sig()))
    }

    @Test
    fun changedWindowBetweenActionsIsReported() {
        val reason = Quiet.guardBefore(sig(), sig(pkg = "com.example.other"))
        assertNotNull(reason)
        assertTrue(reason!!.contains("com.example.other"))
    }

    @Test
    fun unchangedWindowBetweenActionsPasses() {
        assertNull(Quiet.guardBefore(sig(), sig()))
    }

    @Test
    fun postGestureChangeIsWarnedNotSilent() {
        val warn = Quiet.guardAfter(sig(), sig(wid = 99))
        assertNotNull(warn)
        assertTrue(warn!!.contains("99"))
    }

    @Test
    fun postGestureWithUnknownStateStaysQuiet() {
        assertNull(Quiet.guardAfter(sig(), null))
        assertNull(Quiet.guardAfter(null, sig()))
    }

    @Test
    fun isolateRejectsBlankPackage() {
        // A blank package can not name a stack, so it must be rejected before any shell call:
        // the check happening first is what keeps this from touching Root during a test
        val note = Quiet.moveToDisplay("", 2)
        assertNotNull(note)
        assertTrue(note!!.isNotBlank())
    }

    @Test
    fun isolateRejectsInvalidDisplayId() {
        val note = Quiet.moveToDisplay("com.example.app", 0)
        assertNotNull(note)
        assertTrue(note!!.contains("0"))
    }

    @Test
    fun focusFlagConstantIsTheOneTheServiceUses() {
        // The service looks up the focused input node with this exact flag; a typo here would
        // silently disable text input rather than fail to compile
        assertEquals(1 shl 2, AccessibilityNodeInfo.FOCUS_INPUT)
    }
}