/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-19
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the persistent background grant command tables.
 *
 * The shell commands are the whole feature: a wrong appops name, a missing idle whitelist step
 * or a typo in the standby bucket only shows up as a silent no-op on a device, so the tables
 * are asserted here as plain data.
 */

package b.ai.device.sys.keep

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class BgKeepTest {

    private val pkg = "b.ai.demo"

    @Test
    fun grantTouchesBothBackgroundAppOps() {
        val cmds = BgKeep.grantOps(pkg).map { it.second }
        assertTrue(cmds.any { it == "cmd appops set $pkg RUN_IN_BACKGROUND allow" })
        assertTrue(cmds.any { it == "cmd appops set $pkg RUN_ANY_IN_BACKGROUND allow" })
    }

    @Test
    fun grantWhitelistsDeviceIdleWithPlusForm() {
        val cmds = BgKeep.grantOps(pkg).map { it.second }
        assertTrue("the + form is what makes it idempotent", cmds.contains("dumpsys deviceidle whitelist +$pkg"))
    }

    @Test
    fun grantRaisesBucketToWorkingSet() {
        val cmds = BgKeep.grantOps(pkg).map { it.second }
        assertTrue(cmds.contains("am set-standby-bucket $pkg working_set"))
    }

    @Test
    fun grantRunsAppOpsBeforeIdleAndBucket() {
        val names = BgKeep.grantOps(pkg).map { it.first }
        assertEquals(listOf("appops:RUN_IN_BACKGROUND", "appops:RUN_ANY_IN_BACKGROUND", "deviceidle", "bucket"), names)
    }

    @Test
    fun revokeRestoresIgnoreNotDeny() {
        val cmds = BgKeep.revokeOps(pkg).map { it.second }
        assertTrue(cmds.contains("cmd appops set $pkg RUN_IN_BACKGROUND ignore"))
        assertTrue(cmds.contains("cmd appops set $pkg RUN_ANY_IN_BACKGROUND ignore"))
        assertFalse("deny is not the platform default", cmds.any { it.endsWith(" deny") })
    }

    @Test
    fun revokeDropsIdleWhitelistAndBucket() {
        val cmds = BgKeep.revokeOps(pkg).map { it.second }
        assertTrue(cmds.contains("dumpsys deviceidle whitelist -$pkg"))
        assertTrue(cmds.contains("am set-standby-bucket $pkg frequent"))
    }

    @Test
    fun everyStepNamesItsPkg() {
        val all = BgKeep.grantOps(pkg) + BgKeep.revokeOps(pkg)
        assertTrue("no command may target an unnamed package", all.all { it.second.contains(pkg) })
        assertTrue("a step name is what the card shows on failure", all.all { it.first.isNotBlank() })
    }

    @Test
    fun recentsHidingRequiresTheMainGrant() {
        assertTrue(recentsWanted(keepOn = true, hideRecents = true))
        assertFalse("main grant off: hiding would lock the user out", recentsWanted(keepOn = false, hideRecents = true))
        assertFalse(recentsWanted(keepOn = true, hideRecents = false))
        assertFalse(recentsWanted(keepOn = false, hideRecents = false))
    }
}
