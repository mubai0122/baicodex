/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 13:15:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the aboutme-pets shop parser and path helpers.
 */

package b.ai.core.pet.store

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class PetShopTest {

    private val shopJson = """
        {"schemaVersion":1,"pets":[
          {"id":"a-pet","name":"A","description":"d","cover":"pets/a/avatar.webp",
           "manifest":"pets/a/manifest.json","actions":"pets/a/actions.json"},
          {"id":"b-pet","name":"B","description":"d2","cover":"pets/b/avatar.webp",
           "manifest":"pets/b/manifest.json","actions":"pets/b/actions.json"},
          {"id":"","name":"skip","description":"","cover":"","manifest":"","actions":""}
        ]}
    """.trimIndent()

    private val manifestJson = """
        {"animations":[
          {"id":"待机呼吸休闲","name":"待机呼吸休闲","category":"待机",
           "sources":{"webp":"spritesheet/待机呼吸休闲.webp"},
           "spritesheet":{"frameWidth":640,"frameHeight":360,"columns":8,"rows":15,
             "frameCount":120,"fps":12}},
          {"id":"move","name":"move","category":"移动","sources":{"webp":"spritesheet/move.webp"},
           "spritesheet":{"frameWidth":320,"frameHeight":180,"columns":4,"rows":3,
             "frameCount":12,"fps":10}}
        ]}
    """.trimIndent()

    @Test
    fun parseShopReadsValidEntriesAndSkipsBlankIds() {
        val list = PetShop.parseShop(shopJson)
        assertEquals(2, list.size)
        assertEquals("a-pet", list[0].id)
        assertEquals("pets/a/manifest.json", list[0].manifest)
        assertEquals("b-pet", list[1].id)
    }

    @Test
    fun parseShopToleratesGarbage() {
        assertTrue(PetShop.parseShop("not json").isEmpty())
        assertTrue(PetShop.parseShop("{\"pets\":[]}").isEmpty())
    }

    @Test
    fun parseAnimsReadsSpriteSheetShape() {
        val anims = PetShop.parseAnims(manifestJson)
        assertEquals(2, anims.size)
        val first = anims[0]
        assertEquals("待机", first.category)
        assertEquals("spritesheet/待机呼吸休闲.webp", first.webp)
        assertEquals(640, first.fw)
        assertEquals(360, first.fh)
        assertEquals(8, first.cols)
        assertEquals(120, first.frameCount)
        assertEquals(12, first.fps)
        assertEquals(320, anims[1].fw)
    }

    @Test
    fun parseAnimsDropsEntriesWithoutSheet() {
        val bad = "{\"animations\":[{\"id\":\"x\",\"sources\":{\"webp\":\"a.webp\"}}]}"
        assertTrue(PetShop.parseAnims(bad).isEmpty())
    }

    @Test
    fun encodesCjkPathSegments() {
        val p = PetShop.encPath("pets/dsh/spritesheet/待机呼吸休闲.webp")
        assertFalse(p.contains("待机"))
        assertTrue(p.startsWith("pets/dsh/spritesheet/"))
        assertTrue(p.endsWith(".webp"))
    }

    @Test
    fun unknownPackIsNotInstalled() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        assertFalse(PetShop.installed(ctx, "no-such-pack-xyz"))
        assertFalse(PetShop.installed(ctx, ""))
    }
}