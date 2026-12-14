/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 21:55:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Debug only host activity used by SnapshotLayerTest.
 *
 * Instrumented tests run inside the app process, so an Activity declared in the test
 * package cannot be launched by ActivityScenario: the intent resolves to a different
 * process. Declaring it in the debug source set puts it in the app package while keeping
 * it out of release builds entirely.
 */

package b.ai.ui.widget

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable

class SnapshotHostActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val body = pending ?: return
        setContent { body() }
    } //onCreate

    internal companion object {
        /** Composition installed by the test right before the activity is launched. */
        internal var pending: (@Composable () -> Unit)? = null
    } //companion
}