/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-23 06:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.overlay.drawer

import b.ai.core.model.chat.SessionRow

// Pull distance in dp needed to fully reveal the hint strip above the list
internal const val ArchiveHintPullDp = 24f

// Pull distance in dp that must be reached before the archive group expands
internal const val ArchivePullThresholdDp = 64f

// Resting height in dp of the pinned hint strip shown above the list while pulling
internal const val ArchiveHintHeightDp = 30f

internal fun drawerActive(rows: List<SessionRow>): List<SessionRow> = rows.filter { !it.archived }

internal fun drawerArchived(rows: List<SessionRow>): List<SessionRow> =
    rows.filter { it.archived }.sortedByDescending { it.updatedAt }

internal fun archivePullOf(acc: Float, availableY: Float): Float {
    if (availableY <= 0f || !availableY.isFinite()) return 0f
    if (!acc.isFinite() || acc < 0f) return 0f
    return acc + availableY
}

internal fun archiveShouldOpen(accPx: Float, thresholdPx: Float): Boolean {
    if (!accPx.isFinite() || !thresholdPx.isFinite() || thresholdPx <= 0f) return false
    return accPx >= thresholdPx
}

// Progress of the first pull phase, the hint strip is fully out at hintPullPx and stays there
internal fun archiveHintFraction(pullPx: Float, hintPullPx: Float): Float {
    if (!pullPx.isFinite() || !hintPullPx.isFinite() || hintPullPx <= 0f) return 0f
    if (pullPx <= 0f) return 0f
    return (pullPx / hintPullPx).coerceAtMost(1f)
}

// Height in px of the pinned hint strip, it slides out from the top during the first phase
internal fun archiveHintHeightPx(pullPx: Float, hintPullPx: Float, hintHeightPx: Float): Float {
    if (!hintHeightPx.isFinite() || hintHeightPx <= 0f) return 0f
    return archiveHintFraction(pullPx, hintPullPx) * hintHeightPx
}

// Phase two: fraction of the archive group unfolded after the hint is out, 1f at thresholdPx
internal fun archiveOpenFraction(pullPx: Float, hintPullPx: Float, thresholdPx: Float): Float {
    if (!pullPx.isFinite() || !hintPullPx.isFinite() || !thresholdPx.isFinite()) return 0f
    if (hintPullPx < 0f || thresholdPx <= hintPullPx) return 0f
    if (pullPx <= hintPullPx) return 0f
    return ((pullPx - hintPullPx) / (thresholdPx - hintPullPx)).coerceAtMost(1f)
}