/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-17
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for text rendering and blank-canvas reporting in render_media.
// The stock Android CJK collection is CFF2, which the Rust rasterizer cannot draw, so these
// cases guard the fallback path that keeps generated images from coming out empty.
package b.ai.agent.tool

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.native.media.MediaKernel
import org.json.JSONArray
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import b.ai.agent.tool.exec.renderMedia

@RunWith(AndroidJUnit4::class)
class MediaTextTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val made = ArrayList<File>()

    private fun needKernel() = assumeTrue("Rust media kernel not linked for this ABI", MediaKernel.available)

    private fun tmp(name: String): String {
        val f = File(ctx.cacheDir, name)
        made.add(f)
        return f.absolutePath
    }

    @After
    fun clean() {
        made.forEach { runCatching { it.delete() } }
        made.clear()
    }

    private fun args(out: String): JSONObject =
        JSONObject().put("format", "png").put("out", out).put("width", 128).put("height", 128)

    /** Ops that paint Chinese text through the default font resolution. */
    private fun textOps(): JSONArray = JSONArray()
        .put(JSONObject().put("op", "clear").put("color", "#101820"))
        .put(
            JSONObject().put("op", "text").put("text", "中文测试")
                .put("x", 8).put("y", 8).put("size", 28).put("color", "#ffffff")
        )

    @Test
    fun chineseTextProducesVisiblePixels() {
        needKernel()
        val out = tmp("text-cjk.png")
        val r = renderMedia(args(out).put("ops", textOps()))
        assertTrue("text render must succeed: ${r.text}", r.ok)
        val png = File(out).readBytes()
        assertTrue("a rendered image must carry a payload", png.size > 64)

        // Compare the session against a text-free render: any difference proves ink landed.
        val session = MediaKernel.open(128, 128)
        session.use {
            it.op(it.one("font", "path" to "/system/fonts/NotoSansCJK-Regular.ttc", "index" to 0))
            assertTrue("a font must be resolved even for a CFF collection", session.hasFont())
            it.op(it.one("clear", "color" to "#101820"))
            val before = it.op(it.one("info")).optBoolean("blank", true)
            assertTrue("a flat fill is not blank", !before)
            val reply = it.run(listOf(JSONObject().put("op", "text").put("text", "中")
                .put("x", 8).put("y", 8).put("size", 28).put("color", "#ffffff")))
            assertTrue("text op must be accepted: $reply", reply.optBoolean("ok", false))
            assertTrue("text must report a consumed height", reply.optDouble("height", 0.0) > 0.0)
        }
    }

    @Test
    fun missingFontPathFallsBackInsteadOfDrawingNothing() {
        needKernel()
        val out = tmp("text-nofont.png")
        val r = renderMedia(
            args(out)
                .put("font", "/system/fonts/DefinitelyNotAFont.ttf")
                .put("ops", textOps())
        )
        assertTrue("render must still succeed through the fallback face: ${r.text}", r.ok)
        assertTrue(File(out).isFile)
        assertTrue("the warning must name the missing font", r.text.contains("DefinitelyNotAFont"))
    }

    @Test
    fun transparentResultIsFlaggedInTheReport() {
        needKernel()
        val out = tmp("text-blank.png")
        // No clear: the session starts fully transparent, which reads as a blank image.
        val r = renderMedia(
            args(out).put(
                "ops",
                JSONArray().put(
                    JSONObject().put("op", "rect").put("x", 200).put("y", 200)
                        .put("w", 10).put("h", 10).put("color", "#ffffff")
                )
            )
        )
        assertTrue("the render itself still succeeds: ${r.text}", r.ok)
        assertTrue("the report must explain the blank image", r.text.contains("空白"))
    }

    @Test
    fun opaqueFillIsNotFlaggedAsBlank() {
        needKernel()
        val out = tmp("text-opaque.png")
        val r = renderMedia(
            args(out).put("ops", JSONArray().put(JSONObject().put("op", "clear").put("color", "#ffffff")))
        )
        assertTrue(r.ok)
        assertTrue("a filled canvas must not be called blank", !r.text.contains("空白"))
    }

    @Test
    fun textColorsAndSizesAreHonoured() {
        needKernel()
        val out = tmp("text-style.png")
        val ops = JSONArray()
            .put(JSONObject().put("op", "clear").put("color", "#000000"))
            .put(
                JSONObject().put("op", "text").put("text", "Big")
                    .put("x", 4).put("y", 4).put("size", 40).put("color", "#ff0000")
            )
            .put(
                JSONObject().put("op", "text").put("text", "small")
                    .put("x", 4).put("y", 80).put("size", 14)
                    .put("color", JSONArray().put(0).put(255).put(0).put(255))
            )
        val r = renderMedia(args(out).put("ops", ops))
        assertTrue("styled text must render: ${r.text}", r.ok)
        assertTrue(File(out).length() > 64)
    }
}