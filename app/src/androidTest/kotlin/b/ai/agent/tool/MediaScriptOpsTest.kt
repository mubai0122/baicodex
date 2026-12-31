/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-18
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * A script that builds an op array and leaves it as the completion value must actually draw.
 *
 * The regression this guards against shipped a fully transparent PNG while the tool reported
 * success: the QuickJS bridge only stringifies the completion value, so `const ops = [...]; ops;`
 * ran no op at all and the canvas stayed empty. The executor now applies that array, so both the
 * `ops;` form and a trailing array literal have to reach the pixels.
 */

package b.ai.agent.tool

import android.graphics.BitmapFactory
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.native.media.MediaKernel
import org.json.JSONObject
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assume.assumeTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import b.ai.agent.tool.exec.renderMedia

@RunWith(AndroidJUnit4::class)
class MediaScriptOpsTest {

    private val ctx = InstrumentationRegistry.getInstrumentation().targetContext
    private val made = ArrayList<File>()

    /** Skip where the Rust kernel is not linked instead of failing the whole suite. */
    private fun needKernel() = assumeTrue("Rust media kernel not linked for this ABI", MediaKernel.available)

    /** A fresh path inside the app cache, registered for cleanup. */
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

    /** Arguments for a small square render, so a decode stays cheap. */
    private fun args(out: String): JSONObject =
        JSONObject().put("format", "png").put("out", out).put("width", 32).put("height", 32)

    /** True when at least one pixel of [f] is visible, which is what a user means by "not blank". */
    private fun hasVisiblePixel(f: File): Boolean {
        val bmp = BitmapFactory.decodeFile(f.absolutePath) ?: return false
        // Sample the four corners plus the centre: a fill op covers all of them, and a decode that
        // produced a transparent bitmap has alpha 0 everywhere.
        val xs = intArrayOf(0, bmp.width / 2, bmp.width - 1)
        val ys = intArrayOf(0, bmp.height / 2, bmp.height - 1)
        for (x in xs) for (y in ys) {
            if (bmp.getPixel(x, y) ushr 24 != 0) return true
        }
        return false
    }

    @Test
    fun returnedOpArrayIsExecuted() {
        needKernel()
        val out = tmp("script-ops-return.png")
        // Exactly the shape the model wrote when the blank PNG was produced: build the array,
        // leave it as the last expression.
        val script = "const ops = [];" +
            "ops.push({op:'clear',color:'#0b1020'});" +
            "ops.push({op:'rect',x:0,y:0,w:16,h:16,color:'#ffcc00'});" +
            "ops;"
        val r = renderMedia(args(out).put("script", script))
        assertTrue("render must succeed: ${r.text}", r.ok)
        assertTrue("a returned op array must produce a file", File(out).isFile)
        assertTrue("the canvas must not stay transparent", hasVisiblePixel(File(out)))
        assertFalse("a drawn canvas must not be reported as blank", r.text.contains("全透明"))
    }

    @Test
    fun trailingArrayLiteralIsExecuted() {
        needKernel()
        val out = tmp("script-array-literal.png")
        val script = "var c = '#ffffff'; [{op:'clear',color:c},{op:'circle',cx:16,cy:16,r:8,color:'#336699'}]"
        val r = renderMedia(args(out).put("script", script))
        assertTrue("render must succeed: ${r.text}", r.ok)
        assertTrue("the canvas must not stay transparent", hasVisiblePixel(File(out)))
    }

    @Test
    fun nonOpReturnValueIsIgnored() {
        needKernel()
        val out = tmp("script-plain-return.png")
        // The script draws through the media global and returns a number, which must not be
        // mistaken for an op list.
        val r = renderMedia(
            args(out).put("script", "media.op({op:'clear',color:'#101820'}); 42;")
        )
        assertTrue("render must succeed: ${r.text}", r.ok)
        assertTrue("drawing through the media global still has to reach the file", hasVisiblePixel(File(out)))
    }

    @Test
    fun arrayWithoutOpKeysIsNotApplied() {
        needKernel()
        val out = tmp("script-bad-array.png")
        // Every element lacks `op`, so this is not an op list and the render stays blank. The
        // call still succeeds, and the reply has to say the picture is transparent.
        val r = renderMedia(args(out).put("script", "[1,2,3];"))
        assertTrue("a non-op array is not a failure: ${r.text}", r.ok)
        assertTrue("the reply must warn about the blank canvas", r.text.contains("全透明"))
    }
}