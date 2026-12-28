/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-28
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Guards the shipped default of the wallpaper tint switch.
 *
 * The theme colour is meant to come from the wallpaper out of the box, so the stored default has
 * to stay on. A profile that already saved an explicit off value keeps it, because the default
 * only applies when the preference has never been written.
 */

package b.ai.core.cfg.app

import org.junit.Assert.assertTrue
import org.junit.Test

class WallTintDefaultTest {

    // Fresh installs must follow the wallpaper without asking
    @Test
    fun wallpaperTintShipsOn() {
        assertTrue("wall_tint must default to on", Cfg.WALL_TINT_DEFAULT)
    }
}