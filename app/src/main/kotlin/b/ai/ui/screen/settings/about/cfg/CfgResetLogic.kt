/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-30 00:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.about.cfg

import b.ai.ui.screen.settings.about.CfgResetGroup

// Pure helpers of the restore defaults page, kept away from the UI so the tests can pin them

// Every key of the ticked groups in one flat list, the order follows the group table so the
// progress of a restore never jumps around
internal fun cfgResetPlan(groups: List<CfgResetGroup>, picked: Set<String>): List<String> =
    groups.filter { it.id in picked }.flatMap { it.keys }.distinct()

// Number of keys the ticked groups would touch, shown on the action button
internal fun cfgResetSelectedCount(groups: List<CfgResetGroup>, picked: Set<String>): Int =
    cfgResetPlan(groups, picked).size

// Progress fraction of the restore bar, clamped so an empty plan never divides by zero
internal fun cfgResetProgress(done: Int, total: Int): Float =
    if (total <= 0) 0f else (done.toFloat() / total.toFloat()).coerceIn(0f, 1f)

// Ids of every group whose keys are all covered by the ticked set, used by the select all switch
internal fun cfgResetAllPicked(groups: List<CfgResetGroup>, picked: Set<String>): Boolean =
    groups.isNotEmpty() && groups.all { it.id in picked }

// Toggles one group id and returns the new ticked set
internal fun cfgResetToggle(picked: Set<String>, id: String): Set<String> =
    if (id in picked) picked - id else picked + id