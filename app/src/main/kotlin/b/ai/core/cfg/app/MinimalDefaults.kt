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
 * Defaults and one time forced enable of the three minimal appearance switches.
 *
 * A fresh install reads the defaults straight from Cfg. Profiles created before this release
 * already stored false, so they are rewritten once and a marker keeps the pass from repeating.
 */

package b.ai.core.cfg.app

object MinimalDefaults {

    const val KEY_BAR = "ui_minimal_bar"
    const val KEY_INPUT = "ui_minimal_input"
    const val KEY_HOME = "ui_minimal_home"
    const val KEY_MARKER = "mig_minimal"

    // All three switches ship on
    const val BAR = true
    const val INPUT = true
    const val HOME = true

    // Pair of stored key and shipped default, written once by [applyOnce]
    val SWITCHES: List<Pair<String, Boolean>> =
        listOf(KEY_BAR to BAR, KEY_INPUT to INPUT, KEY_HOME to HOME)

    // Keys the one time pass touches, marker included
    val ALL_KEYS: List<String> = SWITCHES.map { it.first } + KEY_MARKER

    // True when the forced enable is still owed, the marker alone decides it
    fun pending(marker: Boolean): Boolean = !marker

    // Returns the writes the pass needs, empty when it already ran
    fun writes(marker: Boolean): List<Pair<String, Boolean>> =
        if (!pending(marker)) emptyList() else SWITCHES + (KEY_MARKER to true)

    // Applies the pass through the given writer and reports whether anything was written
    fun applyOnce(marker: Boolean, write: (String, Boolean) -> Unit): Boolean {
        val todo = writes(marker)
        if (todo.isEmpty()) return false
        todo.forEach { (k, v) -> write(k, v) }
        return true
    }
}
