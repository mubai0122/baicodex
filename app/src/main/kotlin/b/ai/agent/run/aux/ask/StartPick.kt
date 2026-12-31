/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 */

package b.ai.agent.run.aux.ask

object StartPick {
    const val REMEMBER = 0
    const val LATEST = 1
    const val NEW = 2

    val ALL: List<Int> = listOf(REMEMBER, LATEST, NEW)

    fun mode(raw: Int): Int = if (raw == REMEMBER || raw == LATEST || raw == NEW) raw else REMEMBER

    // Launch never lands on an archived or private chat, those always wait for an explicit entry
    fun startable(archived: Boolean, priv: String): Boolean = !archived && priv.isEmpty()

    fun remembered(mode: Int, lastId: String, alive: (String) -> Boolean): String? {
        if (mode(mode) != REMEMBER) return null
        val id = lastId.trim()
        if (id.isEmpty()) return null
        return if (alive(id)) id else null
    }
}