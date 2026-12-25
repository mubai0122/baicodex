/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-20 21:47:14
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.device.sys.island

enum class Stage {
    RUN,
    DONE,
}

data class IslandSpec(
    val title: String,
    val text: String,
    val progress: Int = -1,
    val stage: Stage = Stage.RUN,
    val pinned: Boolean = true,
) {
    companion object {
        const val K_TITLE = "island_title"
        const val K_TEXT = "island_text"
        const val K_PROGRESS = "island_progress"
        const val K_RUN = "island_run"
        const val K_PINNED = "island_pinned"

        fun from(
            title: String?,
            text: String?,
            progress: Int,
            run: Boolean,
            pinned: Boolean,
        ): IslandSpec =
            IslandSpec(
                title = title.orEmpty(),
                text = text.orEmpty(),
                progress = progress,
                stage = if (run) Stage.RUN else Stage.DONE,
                pinned = pinned,
            )
    }
}
