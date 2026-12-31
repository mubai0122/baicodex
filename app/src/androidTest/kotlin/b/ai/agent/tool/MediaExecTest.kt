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

// Instrumented tests for the render_media executor.
// Every case points `out` at the app cache so the device file system stays clean; the
// files are deleted at the end of each test.
package b.ai.agent.tool

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.native.media.MediaKernel
import org.json.JSONArray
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
class MediaExecTest {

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

    /** Build an argument object with the mandatory format plus whatever else the case needs. */
    private fun args(format: String, out: String): JSONObject =
        JSONObject().put("format", format).put("out", out).put("width", 64).put("height", 64)

    @Test
    fun pngFromOpsArrayWritesAFile() {
        needKernel()
        val out = tmp("exec-png.png")
        val a = args("png", out).put(
            "ops",
            JSONArray()
                .put(JSONObject().put("op", "clear").put("color", "#1f6feb"))
                .put(
                    JSONObject().put("op", "rect")
                        .put("x", 0).put("y", 0).put("w", 32).put("h", 32)
                        .put("color", "#ffffff")
                )
        )
        val r = renderMedia(a)
        assertTrue("render must succeed: ${r.text}", r.ok)
        assertTrue("file must exist", File(out).isFile)
        assertTrue("file must not be empty", File(out).length() > 0)
        assertTrue("result text must carry the absolute path", r.text.contains(out))
    }

    @Test
    fun opsWithoutAnyOpListIsRejected() {
        needKernel()
        val r = renderMedia(args("png", tmp("exec-empty.png")))
        assertFalse("no script and no ops must be refused", r.ok)
        assertTrue("reason should say what is missing", r.text.contains("script"))
    }

    @Test
    fun unsupportedFormatIsRefusedBeforeAnyWork() {
        needKernel()
        val r = renderMedia(args("avi", tmp("exec-bad.avi")))
        assertFalse(r.ok)
        assertTrue("message should list the usable formats", r.text.contains("png"))
    }

    @Test
    fun jsonArrayScriptRunsWithoutTheJsEngine() {
        needKernel()
        val out = tmp("exec-array.png")
        val script = """[{"op":"clear","color":"#000000"},{"op":"rect","x":0,"y":0,"w":64,"h":64,"color":"#00ff00"}]"""
        val r = renderMedia(args("png", out).put("script", script))
        assertTrue("a JSON array string must run as ops: ${r.text}", r.ok)
        assertTrue(File(out).isFile)
    }

    @Test
    fun brokenJsonArrayScriptIsReported() {
        needKernel()
        val r = renderMedia(args("png", tmp("exec-broken.png")).put("script", "[{\"op\":"))
        assertFalse("a malformed array must be refused", r.ok)
        assertTrue("message should mention parsing", r.text.contains("JSON"))
    }

    @Test
    fun gifNeedsAFrame() {
        needKernel()
        val out = tmp("exec-gif.gif")
        val noFrame = renderMedia(args("gif", out).put("ops", JSONArray().put(JSONObject().put("op", "clear"))))
        assertFalse("gif without a frame must be refused", noFrame.ok)

        val withFrame = renderMedia(
            args("gif", out).put(
                "ops",
                JSONArray()
                    .put(JSONObject().put("op", "clear").put("color", "#101820"))
                    .put(JSONObject().put("op", "frame"))
            ).put("fps", 8)
        )
        assertTrue("one frame is enough: ${withFrame.text}", withFrame.ok)
        assertTrue(File(out).isFile)
    }

    @Test
    fun wavExportsAPlayableRiffHeader() {
        needKernel()
        val out = tmp("exec-audio.wav")
        val r = renderMedia(
            args("wav", out).put(
                "ops",
                JSONArray()
                    .put(JSONObject().put("op", "audio").put("rate", 22050).put("seconds", 0.2))
                    .put(JSONObject().put("op", "tone").put("hz", "A4").put("dur", 0.2))
                    .put(JSONObject().put("op", "master").put("peak", 0.9))
            )
        )
        assertTrue("wav render must succeed: ${r.text}", r.ok)
        val head = File(out).readBytes().take(4).toByteArray()
        assertTrue("payload must start with RIFF", String(head, Charsets.US_ASCII) == "RIFF")
    }

    @Test
    fun mp4NeedsCapturedFrames() {
        needKernel()
        val out = tmp("exec-video.mp4")
        val r = renderMedia(args("mp4", out).put("ops", JSONArray().put(JSONObject().put("op", "clear"))))
        assertFalse("mp4 without frames must be refused", r.ok)
        assertTrue("message should tell the caller to call frame()", r.text.contains("frame"))
    }

    @Test
    fun jsScriptDrawsThroughTheMediaGlobal() {
        needKernel()
        val out = tmp("exec-js.png")
        // Proves the QuickJS media global is bound and unbound around the call
        val script = "media.op({op:'clear',color:'#123456'}); media.op({op:'circle',cx:32,cy:32,r:16,color:'#ffffff'});"
        val r = renderMedia(args("png", out).put("script", script))
        assertTrue("JS render must succeed: ${r.text}", r.ok)
        assertTrue(File(out).isFile)
    }

    @Test
    fun jsSyntaxErrorIsReportedNotSwallowed() {
        needKernel()
        val r = renderMedia(args("png", tmp("exec-js-bad.png")).put("script", "media.op({op:'clear'"))
        assertFalse("a syntax error must fail the call", r.ok)
        assertTrue("message should carry the script error", r.text.contains("脚本"))
    }

    @Test
    fun outAsDirectoryGetsTheDefaultName() {
        needKernel()
        val dir = File(ctx.cacheDir, "exec-dir").apply { mkdirs() }
        made.add(dir)
        val r = renderMedia(
            JSONObject().put("format", "png").put("out", dir.absolutePath + "/")
                .put("width", 32).put("height", 32)
                .put("ops", JSONArray().put(JSONObject().put("op", "clear").put("color", "#ffffff")))
        )
        assertTrue("render into a directory must succeed: ${r.text}", r.ok)
        val produced = dir.listFiles()?.firstOrNull { it.extension == "png" }
        assertTrue("a default file name must be generated inside the directory", produced != null)
        made.add(produced!!)
    }
}