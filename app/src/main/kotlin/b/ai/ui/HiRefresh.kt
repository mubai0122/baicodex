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
 * Short lived request for the fastest refresh mode of the panel.
 *
 * A frame clock animation can only run as fast as the display refreshes, so the animations that
 * ask for one hundred and twenty frames hold this object while they run. Holds are reference
 * counted by tag, the previous mode is restored once the last one is released, and only modes
 * with the current resolution are considered so a request can never resize the window.
 */

package b.ai.ui

import android.app.Activity
import android.os.Build
import android.view.Display
import b.ai.App

// Tags of the two hold owners, the chat screen keeps the busy wave and the idle return apart
internal const val HiRefreshTag = "chat-live"
internal const val HiRefreshIdleTag = "think-idle"

object HiRefresh {

    // Counter behind the unique tags, a loader needs its own so two never release each other
    private val seq = java.util.concurrent.atomic.AtomicInteger(0)

    // Fresh tag for one animation instance
    fun tag(prefix: String): String = prefix + "-" + seq.incrementAndGet()

    // Tags of the animations that currently want the fastest panel mode
    private val holds = mutableSetOf<String>()

    // Mode the window had before the first hold, zero stays the system pick
    private var savedMode = 0

    // True while this object owns the window refresh mode
    private var applied = false

    // Hold or release the high refresh mode for one animation
    fun hold(tag: String, on: Boolean) {
        val changed = if (on) holds.add(tag) else holds.remove(tag)
        if (changed) apply()
    }

    // Push the wanted mode to the window, all window calls stay on the main thread
    private fun apply() {
        val act = App.act ?: return
        act.runOnUiThread { runCatching { applyNow(act) } }
    }

    private fun applyNow(act: Activity) {
        val win = act.window ?: return
        if (holds.isEmpty()) {
            if (!applied) return
            // Restore whatever mode the window came with once the animations are done
            val a = win.attributes
            a.preferredDisplayModeId = savedMode
            win.attributes = a
            applied = false
            savedMode = -1
            return
        }
        val display = displayOf(act) ?: return
        val best = fastestSameSize(display) ?: return
        val current = win.attributes.preferredDisplayModeId
        if (!applied) {
            savedMode = current
            applied = true
        }
        if (best.modeId == current) return
        val a = win.attributes
        a.preferredDisplayModeId = best.modeId
        win.attributes = a
    }

    // Display that hosts the activity window, the getter moved on Android eleven
    @Suppress("DEPRECATION")
    private fun displayOf(act: Activity): Display? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) act.display
        else act.windowManager.defaultDisplay

    // Fastest mode that keeps the pixel size of the mode in use right now
    @Suppress("DEPRECATION")
    internal fun fastestSameSize(display: Display): Display.Mode? {
        val modes = runCatching { display.supportedModes.toList() }.getOrNull() ?: return null
        val cur = display.mode ?: return null
        return modes
            .filter {
                it.physicalWidth == cur.physicalWidth && it.physicalHeight == cur.physicalHeight
            }
            .maxByOrNull { it.refreshRate }
    }
}