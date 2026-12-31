/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-16
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.agent.tool.exec.flow

import b.ai.agent.run.prompt.PromptStore
import b.ai.device.fs.Workspace
import java.io.File

object Choreo {

    const val DIR = ".baicodex/choreography"

    const val PLAN = "Plan.md"

    const val TASK = "Task.md"

    const val KEY = "Keypoints.md"

    const val DECIDE = "Decisions.md"

    const val OPEN = "Questions.md"

    data class Res(val ok: Boolean, val text: String)

    fun activate(): Res {
        val ws = runCatching { Workspace.path() }.getOrDefault("")
        if (ws.isBlank()) {
            return Res(
                false,
                "编排需要一个绑定的工作区来放计划文件。先在设置 → 工作区里绑定项目目录，再调用这个工具。",
            )
        }
        val root = File(ws, DIR)
        if (!root.isDirectory && !root.mkdirs()) {
            return Res(false, "无法创建计划目录：$ws/$DIR（检查工作区是否有写权限）")
        }
        seed(root, PLAN, "# Plan\n\n")
        seed(root, TASK, "# Task\n\n")
        seed(root, KEY, "# Keypoints\n\n")
        val protocol = PromptStore.choreo("$ws/$DIR")
        return Res(true, protocol)
    }

    private fun seed(dir: File, name: String, head: String) {
        runCatching {
            val f = File(dir, name)
            if (!f.exists()) f.writeText(head)
        }
    }
}
