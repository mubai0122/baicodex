/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 */

package b.ai.agent.run

/**
 * Launch-time session pick: which session the app should land on when it starts.
 * Kept free of Android types so the decision can be unit tested directly.
 */
object StartPick {
    /** Reopen the session the user last picked. */
    const val REMEMBER = 0
    /** Land on the most recently updated session (the historical behaviour). */
    const val LATEST = 1
    /** Open a fresh chat every launch. */
    const val NEW = 2

    // Ordered exactly as they show up in the settings dropdown
    val ALL: List<Int> = listOf(REMEMBER, LATEST, NEW)

    /** Clamp a stored value: anything unknown falls back to remember. */
    fun mode(raw: Int): Int = if (raw == REMEMBER || raw == LATEST || raw == NEW) raw else REMEMBER

    /**
     * Remembered session id to reopen, or null when there is nothing usable
     * (not remember mode, empty id, or the session has been deleted since).
     * @param alive checks whether a session id still exists in the database.
     */
    fun remembered(mode: Int, lastId: String, alive: (String) -> Boolean): String? {
        if (mode(mode) != REMEMBER) return null
        val id = lastId.trim()
        if (id.isEmpty()) return null
        return if (alive(id)) id else null
    }
}
