/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-24
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Pins the routing rules of the chat terminal prompt line.
 *
 * The chat entry only has one input row, so whether a submitted line starts a command or
 * feeds the running one is the only decision the page makes on its own.
 */

package b.ai.ui.screen.settings.ia

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import b.ai.ui.screen.settings.ia.term.ChatTerm

@RunWith(AndroidJUnit4::class)
class ChatTermTest {

    @Test
    fun promptMatchesTheEchoInsideTheSessionLog() {
        assertEquals("root@bai:~# ", ChatTerm.PROMPT)
        assertTrue(ChatTerm.PROMPT.endsWith(" "))
    }

    @Test
    fun emptyLineRunsNothing() {
        assertEquals(ChatTerm.Route.None, ChatTerm.route("", running = false))
        assertEquals(ChatTerm.Route.None, ChatTerm.route("   ", running = true))
    }

    @Test
    fun idleLineStartsANewCommand() {
        assertEquals(ChatTerm.Route.Submit, ChatTerm.route("ls -al", running = false))
    }

    // While a command runs the same line answers its stdin, for instance the y of an apt prompt
    @Test
    fun runningLineFeedsStdin() {
        assertEquals(ChatTerm.Route.Feed, ChatTerm.route("y", running = true))
        assertEquals(ChatTerm.Route.Feed, ChatTerm.route("ls -al", running = true))
    }
}