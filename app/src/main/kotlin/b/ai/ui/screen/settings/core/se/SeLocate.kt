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

package b.ai.ui.screen.settings.core.se

import android.graphics.Rect
import android.view.View
import android.view.accessibility.AccessibilityNodeInfo
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.withFrameNanos

internal object SeLocate {
    private const val MAX_DEPTH = 40
    private const val MAX_CHILDREN = 400
    private const val MAX_STEPS = 24
    private const val TOLERANCE = 6f

    suspend fun scroll(
        view: View,
        state: LazyListState,
        key: String,
        top: Float,
        height: Float,
    ): Boolean {
        if (key.isBlank() || height <= 0f) return false
        repeat(MAX_STEPS) {
            val r = find(view, key, true) ?: find(view, key, false)
            if (r == null) {
                state.scrollBy(height * 0.7f)
                withFrameNanos {}
                return@repeat
            }
            val delta = r.top - top
            if (kotlin.math.abs(delta) <= TOLERANCE) return true
            state.scrollBy(delta)
            withFrameNanos {}
        }
        return false
    }

    private fun find(view: View, key: String, exact: Boolean): Rect? {
        val provider = view.accessibilityNodeProvider ?: return null
        val root =
            runCatching { provider.createAccessibilityNodeInfo(View.NO_ID) }.getOrNull()
                ?: return null
        val out = Rect()
        return if (walk(root, key, 0, exact, out)) out else null
    }

    private fun walk(
        n: AccessibilityNodeInfo,
        key: String,
        depth: Int,
        exact: Boolean,
        out: Rect,
    ): Boolean {
        if (depth > MAX_DEPTH) return false
        if (hit(n, key, exact)) {
            n.getBoundsInScreen(out)
            return out.width() > 0 && out.height() > 0
        }
        val count = minOf(n.childCount, MAX_CHILDREN)
        for (i in 0 until count) {
            val c = runCatching { n.getChild(i) }.getOrNull() ?: continue
            if (walk(c, key, depth + 1, exact, out)) return true
        }
        return false
    }

    private fun hit(n: AccessibilityNodeInfo, key: String, exact: Boolean): Boolean {
        val lines = n.getText()
        if (lines != null && same(lines, key, exact)) return true
        val desc = n.contentDescription
        return desc != null && same(desc, key, exact)
    }

    private fun same(raw: CharSequence, key: String, exact: Boolean): Boolean {
        val s = raw.toString().trim()
        if (s.isEmpty()) return false
        return if (exact) s == key else s.contains(key, true)
    }
}
