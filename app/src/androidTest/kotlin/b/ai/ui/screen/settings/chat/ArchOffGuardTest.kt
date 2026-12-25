/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-25
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Dialog state of the archive password section.
 *
 * Turning the archive switch off must pass through the verification dialog first, so the off
 * flag has to open the shared overlay like the other two flags do, and closing the section has
 * to clear every flag at once.
 */

package b.ai.ui.screen.settings.chat

import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ArchOffGuardTest {

    // Every test starts from a clean dialog state
    @After
    fun resetDialogs() {
        ArchUi.close()
    }

    // The off flag alone opens the overlay so the verify dialog gets rendered
    @Test
    fun offFlagOpensTheOverlay() {
        ArchUi.off = true
        assertTrue(ArchUi.open)
    }

    // Closing the section clears the off flag together with the other dialogs
    @Test
    fun closeClearsTheOffFlag() {
        ArchUi.off = true
        ArchUi.close()
        assertFalse(ArchUi.open)
        assertFalse(ArchUi.off)
    }

    // Cancelling the verify dialog keeps the switch on, only the dialog state is dropped
    @Test
    fun cancellingTheOffDialogKeepsTheSwitchAlone() {
        ArchUi.off = true
        ArchUi.off = false
        assertFalse(ArchUi.open)
    }
}