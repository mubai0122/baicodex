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

/**
 * The choreography activation tool.
 *
 * Orchestration used to be a pure settings switch: the plan fragment reached the
 * system prompt and nothing else happened. The comprehensive planning mode needs
 * a second, on demand layer: once the model decides to actually work a goal, it
 * calls this tool and gets the choreography protocol back as the tool result.
 *
 * The protocol body lives in the prompt store as `choreo.protocol`, never in this
 * source tree. This file only scaffolds the directory and renders {dir}.
 */

package b.ai.agent.tool

import b.ai.agent.run.PromptStore
import b.ai.device.fs.Workspace
import java.io.File

object Choreo {

    /** Directory, relative to the workspace, that holds the plan files */
    const val DIR = ".baicodex/choreography"

    /** Plan file: progress plus the whole plan, ticked off item by item */
    const val PLAN = "Plan.md"

    /** Task file: every request the user ever made, not just the current batch */
    const val TASK = "Task.md"

    /** Key point file: what the user stressed, ordered by weight */
    const val KEY = "Keypoints.md"

    /** Decision log: what was chosen, what was dropped, and why */
    const val DECIDE = "Decisions.md"

    /** Open questions the model still needs the user to answer */
    const val OPEN = "Questions.md"

    data class Res(val ok: Boolean, val text: String)

    /**
     * Scaffold the choreography directory and hand the protocol back.
     *
     * Existing files are never overwritten: a second activation in the same
     * project must continue the plan that is already there, not reset it.
     */
    fun activate(): Res {
        val ws = runCatching { Workspace.path() }.getOrDefault("")
        if (ws.isBlank()) {
            return Res(
                false,
                "编排需要一个绑定的工作区来放计划文件。先在设置 → 工作区里绑定项目目录，再调用这个工具。"
            )
        }
        val root = File(ws, DIR)
        if (!root.isDirectory && !root.mkdirs()) {
            return Res(false, "无法创建计划目录：$ws/$DIR（检查工作区是否有写权限）")
        }
        // Seed the three mandatory files with their headings only, so the model
        // has a stable skeleton to append to instead of inventing a new layout
        seed(root, PLAN, "# Plan\n\n")
        seed(root, TASK, "# Task\n\n")
        seed(root, KEY, "# Keypoints\n\n")
        val protocol = PromptStore.choreo("$ws/$DIR")
        return Res(true, protocol)
    } // activate

    /** Create [name] under [dir] with [head] if it does not exist yet */
    private fun seed(dir: File, name: String, head: String) {
        runCatching {
            val f = File(dir, name)
            if (!f.exists()) f.writeText(head)
        }
    } // seed
}
