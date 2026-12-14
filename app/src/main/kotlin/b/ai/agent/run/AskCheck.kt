/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-14 02:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Validation for ask_user answers. A question the model marks as mandatory must
// carry a real answer before the sheet lets the user submit; everything else may
// stay blank so the user can always skip what does not apply.
package b.ai.agent.run

/** Result of validating one submit attempt against the question list. */
sealed class AskVerdict {
    /** Every mandatory question has an answer; the sheet may close. */
    data object Ok : AskVerdict()

    /** [index] is the first mandatory question still left blank and should be shown. */
    data class Missing(val index: Int) : AskVerdict()
}

/**
 * Decide whether the current answers may be submitted.
 *
 * A question is satisfied when the answer string is not blank: picking any option,
 * filling the custom field, or both all produce a non blank string, so this single
 * check covers every interaction the sheet offers. Questions without `must` are
 * always satisfied, which keeps the previous "skip anything" behaviour for them.
 */
internal object AskCheck {

    /**
     * @param questions the questions in display order
     * @param answers one answer per question, index aligned, blank means unanswered
     */
    fun check(questions: List<AskQuestion>, answers: List<String>): AskVerdict {
        questions.forEachIndexed { i, q ->
            if (!q.must) return@forEachIndexed
            // Blank covers every unanswered shape: no option picked and no custom text typed
            if (answers.getOrElse(i) { "" }.isBlank()) return AskVerdict.Missing(i)
        }
        return AskVerdict.Ok
    } //校验必答题
}
