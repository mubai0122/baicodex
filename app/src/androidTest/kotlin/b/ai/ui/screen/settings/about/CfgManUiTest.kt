/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 15:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.about.cfg.CfgPanel
import b.ai.ui.screen.settings.about.cfg.cfgActionEnabled
import b.ai.ui.screen.settings.about.cfg.cfgBoxOpts
import b.ai.ui.screen.settings.about.cfg.cfgExportBlocked
import b.ai.ui.screen.settings.about.cfg.cfgExportName
import b.ai.ui.screen.settings.about.cfg.cfgImportBlocked
import b.ai.ui.screen.settings.about.cfg.cfgTogglePanel

/**
 * Pins the configuration manager state rules: only one inline panel can be open, a password
 * gate never exports empty and restore never runs without a password, while the busy flag is
 * the only thing blocking a second launch.
 */
@RunWith(AndroidJUnit4::class)
class CfgManUiTest {

    // The export panel and the import password panel are exclusive, one tap opens one of them
    @Test
    fun panelTogglesBetweenNoneAndTheTarget() {
        assertEquals(CfgPanel.Export, cfgTogglePanel(CfgPanel.None, CfgPanel.Export))
        assertEquals(CfgPanel.None, cfgTogglePanel(CfgPanel.Export, CfgPanel.Export))
        assertEquals(CfgPanel.ImportPass, cfgTogglePanel(CfgPanel.Export, CfgPanel.ImportPass))
        assertEquals(CfgPanel.None, cfgTogglePanel(CfgPanel.ImportPass, CfgPanel.ImportPass))
    }

    // The password gate only blocks the export while it is on and the field is still blank
    @Test
    fun exportGateBlocksOnlyAnEmptyPassword() {
        assertTrue(cfgExportBlocked(passOn = true, pass = ""))
        assertTrue(cfgExportBlocked(passOn = true, pass = "   "))
        assertFalse(cfgExportBlocked(passOn = true, pass = "secret"))
        assertFalse(cfgExportBlocked(passOn = false, pass = ""))
    }

    // A locked archive always needs the typed password before the restore starts
    @Test
    fun importGateBlocksEveryBlankPassword() {
        assertTrue(cfgImportBlocked(""))
        assertTrue(cfgImportBlocked(" "))
        assertFalse(cfgImportBlocked("secret"))
    }

    // The busy flag is the only guard in front of both action cards
    @Test
    fun busyFlagDisablesTheActions() {
        assertTrue(cfgActionEnabled(busy = false))
        assertFalse(cfgActionEnabled(busy = true))
    }

    // The export file name keeps the stamp so several exports never collide
    @Test
    fun exportNameCarriesTheStamp() {
        assertEquals("Baicodex-backup-1234.baicodex", cfgExportName(1234L))
    }

    // The password gate has to reach the container header even while the field is still empty
    @Test
    fun thePasswordGateRidesInTheOptsOnceTheSwitchIsOn() {
        assertTrue(cfgBoxOpts(passOn = true, pass = "", dev = false).any)
        assertEquals("secret", cfgBoxOpts(passOn = true, pass = "secret", dev = false).pass)
    }

    // A typed password never stays in the header after the gate is turned back off
    @Test
    fun aDroppedGateLeavesNoPasswordInTheOpts() {
        val off = cfgBoxOpts(passOn = false, pass = "secret", dev = false)
        assertEquals("", off.pass)
        assertFalse(off.any)
    }

    // The device binding is independent of the password switch
    @Test
    fun theDeviceBindingSurvivesWithoutAPassword() {
        val devOnly = cfgBoxOpts(passOn = false, pass = "", dev = true)
        assertTrue(devOnly.any)
        assertTrue(devOnly.device)
    }
}