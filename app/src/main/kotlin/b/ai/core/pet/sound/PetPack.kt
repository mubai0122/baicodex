/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 09:00:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

package b.ai.core.pet.sound

data class PetSoundSet(val key: String, val press: String, val release: String)

enum class PetEvent(val key: String, val sample: String) {
    COST("cost", "pet_cost"),
    ASK("ask", "pet_ask"),
    APPROVE("approve", "pet_approve"),
    EXP_ORB("exp", "pet_exp_orb"),
    TASK_END("task_end", "pet_task_end"),
}

object PetPack {
    const val DEFAULT_SET = "duck"

    val SETS: List<PetSoundSet> =
        listOf(
            PetSoundSet("duck", "pet_press_duck", "pet_release_duck"),
            PetSoundSet("fx1", "pet_press_fx1", "pet_release_fx1"),
        )

    const val RUA_WEIGHT = 10
    const val RUA_TOTAL = 28

    fun setOf(key: String?): PetSoundSet = SETS.firstOrNull { it.key == key } ?: SETS[0]

    fun samples(): List<String> =
        SETS.flatMap { listOf(it.press, it.release) } + PetEvent.values().map { it.sample }

    fun defaultOff(ev: PetEvent): Boolean = ev == PetEvent.ASK || ev == PetEvent.APPROVE

    fun shouldRua(roll: Double): Boolean = roll.coerceIn(0.0, 0.999999) * RUA_TOTAL < RUA_WEIGHT
}
