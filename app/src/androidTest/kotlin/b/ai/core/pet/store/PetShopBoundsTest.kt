/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 15:05:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * Instrumented tests for the sprite alpha bounding box of PetShop.
 */

package b.ai.core.pet.store

import android.graphics.Bitmap
import android.graphics.Color
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.io.FileOutputStream

@RunWith(AndroidJUnit4::class)
class PetShopBoundsTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val packId = "ut-bounds-pack"
    private val anim = PetShop.Anim(
        id = "sheet", name = "sheet", category = "待机", webp = "sheet.webp",
        fw = 64, fh = 64, cols = 1, rows = 1, frameCount = 1, fps = 8
    )

    @Before
    fun setUp() {
        PetShop.dir(ctx, packId).deleteRecursively()
        PetShop.dir(ctx, packId).mkdirs()
    }

    @After
    fun tearDown() {
        PetShop.dir(ctx, packId).deleteRecursively()
    }

    // Write a 64x64 sheet whose opaque area is x 16..47, y 8..55
    private fun writeSheet() {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        for (y in 8..55) for (x in 16..47) bmp.setPixel(x, y, Color.RED)
        val f = File(PetShop.dir(ctx, packId), "sheet.webp")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
    }

    @Test
    fun missingSheetHasNoBounds() {
        assertNull(PetShop.spriteBounds(ctx, packId, anim))
    }

    @Test
    fun boundsMatchTheOpaqueArea() {
        writeSheet()
        val box = PetShop.spriteBounds(ctx, packId, anim)
        assertNotNull(box)
        assertEquals(0.25f, box!![0], 0.05f)
        assertEquals(0.125f, box[1], 0.05f)
        assertEquals(0.75f, box[2], 0.05f)
        assertEquals(0.875f, box[3], 0.05f)
    }

    @Test
    fun fullyTransparentSheetHasNoBounds() {
        val bmp = Bitmap.createBitmap(64, 64, Bitmap.Config.ARGB_8888)
        val f = File(PetShop.dir(ctx, packId), "sheet.webp")
        FileOutputStream(f).use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bmp.recycle()
        assertNull(PetShop.spriteBounds(ctx, packId, anim))
    }
}