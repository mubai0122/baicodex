/*
 * Project: Baicodex
 * Author: by 沐白/Baix
 * License: AGPL-3.0 (GNU Affero General Public License v3.0)
 * Copyright (C) 2026 沐白/Baix
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as
 * published by the Free Software Foundation, either version 3 of the
 * License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the
 * GNU Affero General Public License for more details.
 */

package b.ai.ui.screen.settings.model.local

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

// Row action of the model list: loaded file shows Unload, everything else shows Load
class LocalRowStateTest {

    @Test
    fun loadedFileRowShowsUnload() {
        val f = File("/models/a.gguf")
        assertTrue(rowShowsUnload(42L, "/models/a.gguf", f))
    }

    @Test
    fun otherFileRowStillShowsLoad() {
        val f = File("/models/a.gguf")
        assertFalse(rowShowsUnload(42L, "/models/b.gguf", f))
    }

    @Test
    fun noHandleRowShowsLoadEvenForSameFile() {
        val f = File("/models/a.gguf")
        assertFalse(rowShowsUnload(0L, "/models/a.gguf", f))
    }

    @Test
    fun missingLoadedPathRowShowsLoad() {
        val f = File("/models/a.gguf")
        assertFalse(rowShowsUnload(42L, null, f))
    }
}
