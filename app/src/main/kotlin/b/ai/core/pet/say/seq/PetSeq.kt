/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 10:30:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.say.seq

enum class PetSeqKind(val key: String) {
    COST("cost"),
    LINE("line"),
    RUA("rua"),
    BALANCE("balance"),
}

data class PetSeqAct(
    val kind: PetSeqKind? = null,
    val resetTtl: Boolean = false,
    val hide: Boolean = false,
)

class PetSeq(val steps: List<PetSeqKind> = listOf(PetSeqKind.LINE, PetSeqKind.LINE)) {

    var idx: Int = 0
        private set

    var round: Boolean = false
        private set

    var kind: PetSeqKind? = null
        private set

    fun charTap(advance: Boolean): PetSeqAct {
        val cur = kind

        if (cur == PetSeqKind.COST) return PetSeqAct(cur)

        if (cur == null) return start()

        if (advance) return bubbleTap()

        if (idx <= 1) return PetSeqAct(cur, resetTtl = true)

        idx = 0
        return next()
    }

    fun bubbleTap(): PetSeqAct {
        val cur = kind
        if (cur == null) return PetSeqAct(hide = true)
        if (cur == PetSeqKind.COST) {
            closed()
            return PetSeqAct(hide = true)
        }
        if (round && idx < steps.size) return next()
        closed()
        return PetSeqAct(hide = true)
    }

    fun start(): PetSeqAct {
        round = true
        idx = 0
        return next()
    }

    fun mark(k: PetSeqKind) {
        round = true
        kind = k
        idx = 1
    }

    fun note(k: PetSeqKind) {
        kind = k
    }

    fun closed() {
        idx = 0
        round = false
        kind = null
    }

    private fun next(): PetSeqAct {
        if (idx >= steps.size) {
            closed()
            return PetSeqAct(hide = true)
        }
        val k = steps[idx]
        idx++
        kind = k
        return PetSeqAct(k)
    }
}
