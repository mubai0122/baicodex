/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 04:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Deliberate crash for the developer panel.
 *
 * The crash card can only be verified end to end by really dying: the snapshot is written
 * by the uncaught exception handler, and the card appears on the next launch. A synthetic
 * preview proves the layout, not the pipeline. This helper throws on a freshly started
 * thread, which is the cheapest way to reach the default handler from a click callback
 * without any coroutine machinery swallowing the exception.
 *
 * The throw is delayed on purpose so the result area can print "will crash" first and the
 * user sees the button did something before the window disappears.
 */

package b.ai.core.data.crash

import android.util.Log

object DevBoom {
    /** Tag used for the two log lines around the crash. */
    private const val TAG = "DevBoom"

    /** Delay in milliseconds before the process goes down. */
    const val DELAY_MS = 800L

    /**
     * The throwable used by the deliberate crash.
     * Built separately from the trigger so tests can inspect it without killing the process.
     */
    internal fun crash(): Throwable {
        val e = IllegalStateException(
            "Developer triggered crash from the dev panel",
            RuntimeException("Nested cause so the report shows a flattened chain", ArithmeticException("sample divide by zero"))
        )
        // Replace the synthetic frames with readable ones: the report is inspected by hand.
        e.stackTrace = arrayOf(
            StackTraceElement("b.ai.core.data.crash.DevBoom", "crash", "DevBoom.kt", 42),
            StackTraceElement("b.ai.ui.screen.settings.agent.DevToolsPage", "onClick", "DevPanel.kt", 1)
        )
        return e
    } // Build the demo throwable

    /**
     * Kill the process after [DELAY_MS].
     * Runs on its own thread: the default uncaught handler writes the snapshot and then
     * hands over to the platform one, so the app really does die and the card shows up on
     * the next start. Never returns.
     */
    fun trigger() {
        Log.w(TAG, "deliberate crash scheduled in " + DELAY_MS + "ms")
        Thread {
            runCatching { Thread.sleep(DELAY_MS) }
            throw crash()
        }.apply { name = "dev-boom" }.start()
    } // Trigger the crash
}