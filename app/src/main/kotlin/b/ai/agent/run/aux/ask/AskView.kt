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

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import b.ai.core.cfg.io.AskDrafts
import b.ai.core.misc.state.MainState
import b.ai.agent.run.AskQuestion

data class AskView(
    val id: String,
    val questions: List<AskQuestion>,
    val picked: List<List<Int>> = emptyList(),
    val custom: List<String> = emptyList(),
    val customOn: List<Boolean> = emptyList(),
    val page: Int = 0,
)

internal fun AskDrafts.Panel.toView(): AskView =
    AskView(
        id = id,
        questions =
            questions.map { AskQuestion(it.title, it.options, it.multi, it.other, it.must) },
        picked = questions.map { it.picked },
        custom = questions.map { it.custom },
        customOn = questions.map { it.customOn },
        page = page,
    )

object AskInbox {
    var fill by MainState<String?>(null)

    fun take(): String? {
        val v = fill ?: return null
        fill = null
        return v
    }
}
