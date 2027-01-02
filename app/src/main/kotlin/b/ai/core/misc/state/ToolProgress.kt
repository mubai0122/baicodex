/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2027-01-01
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.misc.state

// Thread scoped channel a long running tool uses to publish live progress without changing the
// Tools.execute signature. The agent binds a receiver on the thread that runs the tool, worker
// threads spawned by the tool capture the same receiver through current()
object ToolProgress {

    // One progress sample, percent is 0..100 and speed is bytes per second when meaningful
    data class Snap(
        val percent: Int,
        val speed: Long = 0L,
        val note: String = "",
    )

    private val local = ThreadLocal<((Snap) -> Unit)?>()

    // Binds the receiver for the current thread, only one receiver is active per thread
    fun bind(receiver: (Snap) -> Unit) {
        local.set(receiver)
    }

    fun unbind() {
        local.remove()
    }

    // Returns the receiver bound on this thread so worker threads can publish through it
    fun current(): ((Snap) -> Unit)? = local.get()

    fun emit(snap: Snap) {
        runCatching { local.get()?.invoke(snap) }
    }

    // Runs the block with the given receiver bound and always restores the previous binding
    fun <T> scoped(receiver: (Snap) -> Unit, block: () -> T): T {
        val prev = current()
        bind(receiver)
        try {
            return block()
        } finally {
            if (prev == null) unbind() else bind(prev)
        }
    }
}