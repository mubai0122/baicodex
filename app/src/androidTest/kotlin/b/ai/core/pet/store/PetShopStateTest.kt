/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 14:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the installed state check and the animation picker of PetShop.
 */

package b.ai.core.pet.store

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.app.Cfg
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class PetShopStateTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val packId = "ut-state-pack"

    private val manifest = """
        {"animations":[
          {"id":"idle","name":"idle","category":"待机",
           "sources":{"webp":"spritesheet/idle.webp"},
           "spritesheet":{"frameWidth":10,"frameHeight":10,"columns":1,"rows":1,
             "frameCount":1,"fps":8}},
          {"id":"move","name":"move","category":"移动",
           "sources":{"webp":"spritesheet/move.webp"},
           "spritesheet":{"frameWidth":10,"frameHeight":10,"columns":1,"rows":1,
             "frameCount":1,"fps":8}}
        ]}
    """.trimIndent()

    @Before
    fun setUp() {
        PetShop.dir(ctx, packId).deleteRecursively()
        val dir = PetShop.dir(ctx, packId)
        dir.mkdirs()
        File(dir, "manifest.json").writeText(manifest)
        Cfg.petRoleId = packId
        Cfg.petAnimId = ""
        Cfg.petAnimRandom = false
    }

    @After
    fun tearDown() {
        PetShop.dir(ctx, packId).deleteRecursively()
        Cfg.petRoleId = ""
        Cfg.petAnimId = ""
        Cfg.petAnimRandom = false
    }

    // Create a fake sprite sheet so only the file presence logic is exercised
    private fun touchSheet(path: String) {
        val f = File(PetShop.dir(ctx, packId), path)
        f.parentFile?.mkdirs()
        f.writeBytes(byteArrayOf(1, 2, 3))
    }

    @Test
    fun installedNeedsTheIdleSheetNotOnlyTheManifest() {
        assertFalse(PetShop.installed(ctx, packId))
        touchSheet("spritesheet/idle.webp")
        assertTrue(PetShop.installed(ctx, packId))
    }

    @Test
    fun animReadyTracksEachSheetSeparately() {
        val anims = PetShop.allAnims(ctx, packId)
        assertEquals(2, anims.size)
        val move = anims.first { it.id == "move" }
        assertFalse(PetShop.animReady(ctx, packId, move))
        touchSheet("spritesheet/move.webp")
        assertTrue(PetShop.animReady(ctx, packId, move))
    }

    @Test
    fun fixedModeUsesConfiguredAnimationWhenReady() {
        touchSheet("spritesheet/idle.webp")
        touchSheet("spritesheet/move.webp")
        Cfg.petAnimId = "move"
        assertEquals("move", PetShop.pickAnim(ctx)?.id)
    }

    @Test
    fun fixedModeFallsBackToIdleWhenSheetIsMissing() {
        touchSheet("spritesheet/idle.webp")
        Cfg.petAnimId = "move"
        assertEquals("idle", PetShop.pickAnim(ctx)?.id)
    }

    @Test
    fun randomModeOnlyPicksSheetsAlreadyOnDisk() {
        touchSheet("spritesheet/idle.webp")
        Cfg.petAnimRandom = true
        repeat(5) { assertEquals("idle", PetShop.pickAnim(ctx)?.id) }
    }

    @Test
    fun randomModeAvoidsTheAnimationThatIsPlaying() {
        touchSheet("spritesheet/idle.webp")
        touchSheet("spritesheet/move.webp")
        Cfg.petAnimRandom = true
        assertEquals("move", PetShop.pickAnim(ctx, avoid = "idle")?.id)
    }

    @Test
    fun blankPackIdReturnsNoAnimation() {
        Cfg.petRoleId = ""
        assertNull(PetShop.pickAnim(ctx))
    }
}