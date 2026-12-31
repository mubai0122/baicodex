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

package b.ai.agent.run.aux.ask

import b.ai.agent.run.AskQuestion

sealed class AskVerdict {
    data object Ok : AskVerdict()

    data class Missing(val index: Int) : AskVerdict()
}

internal object AskCheck {

    fun check(questions: List<AskQuestion>, answers: List<String>): AskVerdict {
        questions.forEachIndexed { i, q ->
            if (!q.must) return@forEachIndexed
            if (answers.getOrElse(i) { "" }.isBlank()) return AskVerdict.Missing(i)
        }
        return AskVerdict.Ok
    }
}
