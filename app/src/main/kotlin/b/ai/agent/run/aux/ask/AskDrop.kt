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

package b.ai.agent.run.aux.ask

import b.ai.agent.run.AskQuestion

data class AskDrop(
    val id: String,
    val questions: List<AskQuestion>,
    val answers: List<String>,
)

internal object AskText {

    fun of(questions: List<AskQuestion>, answers: List<String>): String = buildString {
        append("用户的选择：\n")
        questions.forEachIndexed { i, q ->
            append(i + 1)
                .append(". ")
                .append(q.title)
                .append(" → ")
                .append(answers.getOrElse(i) { "" }.ifBlank { "（未选）" })
                .append("\n")
        }
    }
}
