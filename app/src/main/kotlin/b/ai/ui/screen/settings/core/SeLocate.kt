/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-12
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * SeLocate.kt — scrolls the settings list to the row a search hit points at.
 * Settings pages are assembled from dozens of independent LazyColumn items and their indexes shift
 * with runtime conditions (a collapsed block, a switch that is off), so mapping resource ids to item
 * indexes is hopeless. Instead this helper walks the semantics tree that Compose publishes through
 * the platform accessibility node provider, finds the node whose text matches the hit label and
 * scrolls the list until that node sits at the top of the viewport.
 * Nothing in the page code has to be instrumented: any row, card title or description that ends up
 * on screen is reachable this way.
 */

package b.ai.ui.screen.settings.core

import android.graphics.Rect
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos

internal object SeLocate {
    // Caps so a pathological tree can never spin forever
    private const val MAX_DEPTH = 40
    private const val MAX_CHILDREN = 400
    // How many screenfuls we are willing to page through before giving up
    private const val MAX_STEPS = 24
    // Landing tolerance in px: closer than this and the row already sits where we want it
    private const val TOLERANCE = 6f

    /**
     * Scroll [state] so the node whose text is [key] lands at [top] (screen y of the viewport top).
     * [height] is the viewport height, used to page down while the target is still off screen.
     * Returns true when the row was found and aligned.
     */
    suspend fun scroll(view: View, state: LazyListState, key: String, top: Float, height: Float): Boolean {
        if (key.isBlank() || height <= 0f) return false
        repeat(MAX_STEPS) {
            // Exact match first; the label may also be embedded in a longer merged node
            val r = find(view, key, true) ?: find(view, key, false)
            if (r == null) {
                // Target not composed yet: page down so the list builds more items
                state.scrollBy(height * 0.7f)
                withFrameNanos { }
                return@repeat
            }
            val delta = r.top - top
            if (kotlin.math.abs(delta) <= TOLERANCE) return true
            // Move the content by exactly the distance the row is away from the target line
            state.scrollBy(delta)
            withFrameNanos { }
        }
        return false
    } //scroll to hit

    /** Finds the on-screen bounds of the node carrying [key]; null means "not composed right now" */
    private fun find(view: View, key: String, exact: Boolean): Rect? {
        val provider = view.accessibilityNodeProvider ?: return null
        val root = runCatching { provider.createAccessibilityNodeInfo(View.NO_ID) }.getOrNull() ?: return null
        val out = Rect()
        return if (walk(root, key, 0, exact, out)) out else null
    } //find bounds

    /** Depth first walk over the accessibility tree, stopping at the first text match */
    private fun walk(n: AccessibilityNodeInfo, key: String, depth: Int, exact: Boolean, out: Rect): Boolean {
        if (depth > MAX_DEPTH) return false
        if (hit(n, key, exact)) {
            n.getBoundsInScreen(out)
            // Ignore zero sized nodes: they are layout helpers, not content
            return out.width() > 0 && out.height() > 0
        }
        val count = minOf(n.childCount, MAX_CHILDREN)
        for (i in 0 until count) {
            val c = runCatching { n.getChild(i) }.getOrNull() ?: continue
            if (walk(c, key, depth + 1, exact, out)) return true
        }
        return false
    } //walk tree

    /** True when the node's text (or its content description) carries the wanted label */
    private fun hit(n: AccessibilityNodeInfo, key: String, exact: Boolean): Boolean {
        val lines = n.getText()
        if (lines != null && same(lines, key, exact)) return true
        val desc = n.contentDescription
        return desc != null && same(desc, key, exact)
    } //node hit

    /** Single text comparison: exact for the first pass, contains for the fallback pass */
    private fun same(raw: CharSequence, key: String, exact: Boolean): Boolean {
        val s = raw.toString().trim()
        if (s.isEmpty()) return false
        return if (exact) s == key else s.contains(key, true)
    } //text compare
} //search locate