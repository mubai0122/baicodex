/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-11-27
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.ui.screen.settings.model.setup.pick

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object ModelDraft {

    var dirty by mutableStateOf(false)

    var asking by mutableStateOf(false)

    private var then: (() -> Unit)? = null

    fun guard(proceed: () -> Unit): Boolean {
        if (!dirty) {
            proceed()
            return true
        }
        then = proceed
        asking = true
        return false
    }

    fun discard() {
        dirty = false
        asking = false
        val act = then
        then = null
        act?.invoke()
    }

    fun cancel() {
        asking = false
        then = null
    }

    fun reset() {
        dirty = false
        asking = false
        then = null
    }
}
