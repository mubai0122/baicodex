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
 * Step table of the first run flow.
 *
 * The flow gained a personalization step, so every index moved and the old stored progress can
 * point past the end. All the decisions stay here as pure functions so the flow and its test
 * read the same source of truth.
 */

package b.ai.ui.screen.misc

import b.ai.R

object ObFlow {

    const val LANG = 0
    const val LOOK = 1
    const val MODE = 2
    const val PERM = 3
    const val GRANT = 4
    const val FLOW = 5
    const val ENV = 6
    const val MODEL = 7
    const val TOS = 8
    const val DONE = 9

    // Steps that own a progress segment, the finish screen sits outside the bar
    const val STEPS = 9

    // Saved progress from an older build must never land outside the table
    fun clamp(saved: Int): Int = saved.coerceIn(0, DONE)

    // Header title of every step in the bar
    fun titleRes(step: Int): Int =
        when (step) {
            LANG -> R.string.ob_t_lang
            LOOK -> R.string.ob_t_look
            MODE -> R.string.ob_t_mode
            PERM -> R.string.ob_t_perm
            GRANT -> R.string.ob_t_grant
            FLOW -> R.string.ob_t_flow
            ENV -> R.string.ob_t_env
            MODEL -> R.string.ob_t_model
            else -> R.string.ob_t_tos
        }

    // Progress bar and its counter only show while a step is still left
    fun inFlow(step: Int): Boolean = step in 0..TOS

    // Filled share of the progress bar
    fun percent(step: Int): Float = (step.coerceIn(0, TOS) + 1).toFloat() / STEPS

    // The model step is skippable: a user without an API key can finish onboarding and set it
    // up later from settings, so the next arrow never waits for a working model
    fun canNext(step: Int, ready: Boolean): Boolean = true

    // True while the model step would still be waiting for a working model, kept for the header
    // hint that tells the user the step can be finished later
    fun modelPending(step: Int, ready: Boolean): Boolean = step == MODEL && !ready

    // The preference wizard only interrupts after the model step was filled in
    fun opensPref(step: Int, ready: Boolean, prefDone: Boolean, prefNever: Boolean): Boolean =
        step == MODEL && ready && !prefDone && !prefNever
}