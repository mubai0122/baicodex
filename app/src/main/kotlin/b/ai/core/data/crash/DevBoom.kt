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

package b.ai.core.data.crash

import android.util.Log

object DevBoom {

    private const val TAG = "DevBoom"

    const val DELAY_MS = 800L

    internal fun crash(): Throwable {
        val e =
            IllegalStateException(
                "Developer triggered crash from the dev panel",
                RuntimeException(
                    "Nested cause so the report shows a flattened chain",
                    ArithmeticException("sample divide by zero"),
                ),
            )

        e.stackTrace =
            arrayOf(
                StackTraceElement("b.ai.core.data.crash.DevBoom", "crash", "DevBoom.kt", 42),
                StackTraceElement(
                    "b.ai.ui.screen.settings.agent.dev.DevToolsPage",
                    "onClick",
                    "DevPanel.kt",
                    1,
                ),
            )
        return e
    }

    fun trigger() {
        Log.w(TAG, "deliberate crash scheduled in " + DELAY_MS + "ms")
        Thread {
            runCatching { Thread.sleep(DELAY_MS) }
            throw crash()
        }
            .apply { name = "dev-boom" }
            .start()
    }
}
