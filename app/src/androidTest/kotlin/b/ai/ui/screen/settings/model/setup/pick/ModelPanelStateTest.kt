/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.setup.pick

import b.ai.R
import b.ai.core.data.profile.ModelProfile
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the on-demand model editor: the page opens with the list alone, the editor mounts only
 * after an explicit request, and list rows describe themselves through capability tags.
 */
class ModelPanelStateTest {

    @After
    fun tearDown() {
        ModelEditUi.close()
    }

    private fun profile(vision: Boolean, tool: Boolean, reason: Boolean) =
        ModelProfile(
            id = "t",
            name = "",
            providerId = "custom",
            baseUrl = "",
            apiKey = "",
            model = "m",
            vision = vision,
            toolCall = tool,
            reasoning = reason,
        )

    // Nothing is expanded until the user asks for it
    @Test
    fun theEditorStartsClosed() {
        ModelEditUi.close()
        assertFalse(ModelEditUi.open)
        assertFalse(ModelEditUi.fresh)
    }

    // Tapping a row switches the editor to that profile and keeps it expanded
    @Test
    fun tappingARowOpensTheEditorOnIt() {
        ModelEditUi.edit("missing-id")
        assertTrue(ModelEditUi.open)
        assertFalse(ModelEditUi.fresh)
    }

    // Collapsing resets both the visibility and the fresh flag
    @Test
    fun closingClearsBothFlags() {
        ModelEditUi.edit("missing-id")
        ModelEditUi.close()
        assertFalse(ModelEditUi.open)
        assertFalse(ModelEditUi.fresh)
    }

    // Every supported capability shows up as a tag, in the fixed order
    @Test
    fun allCapabilitiesProduceThreeTags() {
        val tags = profileCapTags(profile(true, true, true))
        assertEquals(
            listOf(R.string.mdl_cap_vision, R.string.mdl_cap_tool, R.string.mdl_cap_reason),
            tags,
        )
    }

    // A text only model carries no tags at all
    @Test
    fun aTextOnlyModelHasNoTags() {
        assertTrue(profileCapTags(profile(false, false, false)).isEmpty())
    }

    // Only the flags that are on show up, keeping the relative order
    @Test
    fun partialCapabilitiesKeepTheOrder() {
        assertEquals(
            listOf(R.string.mdl_cap_tool, R.string.mdl_cap_reason),
            profileCapTags(profile(false, true, true)),
        )
    }

    // A fresh draft is titled 新配置, an existing profile 当前配置
    @Test
    fun thePanelTitleFollowsTheMode() {
        assertEquals(R.string.ms_new_cfg, panelTitleRes(true))
        assertEquals(R.string.se_009, panelTitleRes(false))
    }
} //model panel state tests