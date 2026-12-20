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
 * The ask panel as the sheet needs it, unified across the two lives a panel can have.
 *
 * A panel is either live (the raising turn is still parked on its deferred about to resume) or
 * restored (the turn died and only the disk copy survived). The sheet must not care which one it
 * is looking at: it renders questions, keeps the ticks the user already made, and reports every
 * edit back. Whether the answer resumes a turn or starts a new one is decided on submit.
 */
package b.ai.agent.run

import androidx.compose.runtime.getValue
import b.ai.core.misc.state.MainState
import androidx.compose.runtime.setValue
import b.ai.core.cfg.io.AskDrafts

/**
 * @param id nonce of the raising turn, used to key the sheet state and to match the live request
 * @param questions the questions in display order
 * @param picked selected option indexes per question
 * @param custom custom answer text per question
 * @param customOn whether the custom row is expanded per question
 * @param page the page the sheet should open on
 */
data class AskView(
    val id: String,
    val questions: List<AskQuestion>,
    val picked: List<List<Int>> = emptyList(),
    val custom: List<String> = emptyList(),
    val customOn: List<Boolean> = emptyList(),
    val page: Int = 0
) //提问视图

/**
 * Rebuild a persisted panel into the render model.
 *
 * Whether the answer resumes a turn or starts a new one is not part of the view: the store decides
 * it on submit by matching the panel nonce against the live request, so the sheet never needs to
 * know which of the two lives it is looking at.
 */
internal fun AskDrafts.Panel.toView(): AskView = AskView(
    id = id,
    questions = questions.map { AskQuestion(it.title, it.options, it.multi, it.other, it.must) },
    picked = questions.map { it.picked },
    custom = questions.map { it.custom },
    customOn = questions.map { it.customOn },
    page = page
) //落盘面板 → 视图

/**
 * Hand-off for an answer that must be typed into the input box instead of sent.
 *
 * Used when the user turned automatic delivery off: the answer is not thrown away, it is placed
 * where they can review and edit it before sending. ChatScreen consumes it once.
 */
object AskInbox {
    /** Text waiting to be placed into the chat input, null when there is nothing to fill */
    var fill by MainState<String?>(null)

    /** Consume the pending text; the caller owns it from here on */
    fun take(): String? {
        val v = fill ?: return null
        fill = null
        return v
    } //取走待填文本
} //作答回填入口