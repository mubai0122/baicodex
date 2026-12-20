/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16 06:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * An answer whose original turn is gone.
 *
 * ask_user parks a turn on a deferred, so an answer normally resumes that turn in place. When the
 * process died, or the user stopped the turn, nobody is waiting any more: the panel was restored
 * from disk and the answer has to travel as a fresh user message instead of being swallowed.
 *
 * This type is that hand-off. The caller decides how to deliver it (send, or only prefill the
 * input box), the text itself is produced by [AskText] so both paths stay byte identical.
 */
package b.ai.agent.run

/**
 * @param id nonce of the panel that produced this answer, kept for logging and for the caller to
 * ignore an answer that belongs to a panel it no longer shows
 * @param questions the questions in display order, needed to render the answer text
 * @param answers one answer per question, index aligned, blank means the question was skipped
 */
data class AskDrop(
    val id: String,
    val questions: List<AskQuestion>,
    val answers: List<String>
)

/**
 * Renders an answer list into the message the model reads.
 *
 * ask_user writes this text into the tool result when the turn is still alive; a resumed answer
 * has to say exactly the same thing, otherwise the model would be looking at two different
 * formats depending on whether a process death happened in between.
 */
internal object AskText {

    /**
     * @param questions the questions in display order
     * @param answers one answer per question, missing entries render as "not answered"
     */
    fun of(questions: List<AskQuestion>, answers: List<String>): String = buildString {
        append("用户的选择：\n")
        questions.forEachIndexed { i, q ->
            append(i + 1).append(". ").append(q.title).append(" → ")
                .append(answers.getOrElse(i) { "" }.ifBlank { "（未选）" }).append("\n")
        }
    } //组装作答文本
} //作答交接
