/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-22 16:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

/**
 * ModelHubResolveTest.kt — guards the model file resolver used by both the chat and settings side.
 *
 * The bug behind this: a local model profile stores only the bare file name, and the chat side
 * stats it as if it were an absolute path, so a loaded model was reported as missing.
 */

package b.ai.core.llm

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import b.ai.core.cfg.io.Paths
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class ModelHubResolveTest {

    private lateinit var root: File

    @Before
    fun setUp() {
        val ctx = InstrumentationRegistry.getInstrumentation().targetContext
        root = File(ctx.cacheDir, "model-hub-test").apply { deleteRecursively(); mkdirs() }
        Paths.baseOverride = root
    }

    @After
    fun tearDown() {
        Paths.baseOverride = null
        root.deleteRecursively()
    }

    private fun writeModel(name: String): File {
        val f = File(ModelHub.dir(), name)
        f.parentFile?.mkdirs()
        f.writeText("gguf")
        return f
    }

    @Test
    fun bareFileNameResolvesAgainstTheModelDir() {
        val f = writeModel("qwen2.5-1.5b-instruct-q4_k_m.gguf")
        // A profile holds f.name only; this used to be statted as an absolute path and failed
        val got = ModelHub.resolve(f.name)
        assertEquals(f.absolutePath, got?.absolutePath)
    }

    @Test
    fun absolutePathStillWins() {
        val f = writeModel("a.gguf")
        assertEquals(f.absolutePath, ModelHub.resolve(f.absolutePath)?.absolutePath)
    }

    @Test
    fun missingOrEmptyEntriesDoNotResolve() {
        assertNull(ModelHub.resolve(""))
        assertNull(ModelHub.resolve("nope.gguf"))
        // A zero byte placeholder is a half written download, not a usable model
        val f = File(ModelHub.dir(), "empty.gguf").apply { parentFile?.mkdirs(); writeText("") }
        assertNull(ModelHub.resolve(f.name))
    }
}
