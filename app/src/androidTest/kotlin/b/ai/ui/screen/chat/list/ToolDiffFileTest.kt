/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the file heading of the diff panel.
 *
 * The panel prints the file a hunk belongs to right above the original hunk head, so the heading is
 * read from the tool arguments. The reader below covers a plain path, a relative path, a missing
 * argument and malformed json, because the panel must silently skip the heading in all those cases.
 */

package b.ai.ui.screen.chat.list

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.chat.list.diff.diffFileOf

@RunWith(AndroidJUnit4::class)
class ToolDiffFileTest {

    // The path of the edit tool becomes the heading of the panel
    @Test
    fun pathIsReadFromTheToolArguments() {
        val args = """{"path":"/sdcard/app/Main.kt","content":"x"}"""
        assertEquals("/sdcard/app/Main.kt", diffFileOf(args))
    }

    // A relative path and surrounding blanks are kept tidy
    @Test
    fun relativePathIsTrimmed() {
        assertEquals("src/Main.kt", diffFileOf("""{"path":"  src/Main.kt  "}"""))
    }

    // A tool without a path, an empty path and a missing argument print no heading at all
    @Test
    fun missingPathPrintsNoHeading() {
        assertNull(diffFileOf(null))
        assertNull(diffFileOf(""))
        assertNull(diffFileOf("   "))
        assertNull(diffFileOf("""{"file_a":"a.kt","file_b":"b.kt"}"""))
        assertNull(diffFileOf("""{"path":"   "}"""))
    }

    // Malformed json must never crash the transcript, the heading is simply skipped
    @Test
    fun malformedJsonPrintsNoHeading() {
        assertNull(diffFileOf("{not json"))
        assertNull(diffFileOf("[]"))
    }
}
