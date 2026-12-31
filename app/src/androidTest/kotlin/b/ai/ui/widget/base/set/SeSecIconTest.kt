/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-29 20:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.widget.base.set

import androidx.test.ext.junit.runners.AndroidJUnit4
import b.ai.R
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Pins the section prefix table: the prefix switch is the only gate, an unknown heading degrades to
 * a plain text title, and all three lookup tables stay populated.
 */
@RunWith(AndroidJUnit4::class)
class SeSecIconTest {

    // The switch off keeps every heading on the plain text path
    @Test
    fun switchOffReturnsNoIcon() {
        assertNull(seSecIconOn(switchOn = false, textRes = R.string.se_001))
        assertNull(seSecIconOfText(switchOn = false, text = "A2A"))
        assertNull(seSecIconOfKind(switchOn = false, kind = "tool"))
    }

    // A heading listed in the table gets its icon once the switch is on
    @Test
    fun switchOnResolvesKnownHeading() {
        assertNotNull(seSecIconOn(switchOn = true, textRes = R.string.se_001))
        assertNotNull(seSecIconOn(switchOn = true, textRes = R.string.se_006))
        assertNotNull(seSecIconOn(switchOn = true, textRes = R.string.se_new_style_t))
    }

    // A heading without a table entry stays text only instead of borrowing a random icon
    @Test
    fun unknownHeadingHasNoIcon() {
        assertNull(seSecIconOn(switchOn = true, textRes = R.string.se_new_prefix_t))
        assertNull(seSecIconOfText(switchOn = true, text = "NotAHeading"))
        assertNull(seSecIconOfKind(switchOn = true, kind = "unknown_kind"))
    }

    // The resource table covers the whole settings tree and stays large enough to be useful
    @Test
    fun resourceTableIsPopulated() {
        assertTrue(SeSecIcons.size >= 130)
        assertNotNull(SeSecIcons[R.string.se_001])
        assertNotNull(SeSecIcons[R.string.se_167])
    }

    // Brand headings typed as literals keep their own table
    @Test
    fun literalHeadingsKeepTheirOwnTable() {
        assertNotNull(SeSecIconsText["A2A"])
        assertNotNull(SeSecIconsText["Shizuku"])
        assertTrue(SeSecIconsText.size == 2)
    }

    // Every plugin group kind id resolves to an icon
    @Test
    fun pluginKindTableCoversEveryGroup() {
        val kinds = listOf("tool", "skill", "web", "mcp", "cmd", "office", "agent", "core")
        for (kind in kinds) {
            assertNotNull(seSecIconOfKind(switchOn = true, kind = kind))
        }
        assertTrue(SeSecIconsKind.size == kinds.size)
    }
}