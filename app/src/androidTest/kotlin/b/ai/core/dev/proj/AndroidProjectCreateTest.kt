/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 14:40:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// End to end test of the scaffolding write path: every rendered file must land on disk under the
// app sandbox, and an already occupied directory must be refused instead of overwritten.
package b.ai.core.dev.proj

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class AndroidProjectCreateTest {

    private lateinit var root: File

    @Before
    fun setUp() {
        // A dedicated directory under the app sandbox keeps the device file system untouched.
        // Each run gets its own leaf, because on a root work mode the scaffolded files are owned
        // by uid 0 and the sandbox cannot delete them again, so a reused name would collide.
        val base = File(InstrumentationRegistry.getInstrumentation().targetContext.filesDir, "proj_test")
        root = File(base, "run_" + System.currentTimeMillis())
        root.mkdirs()
    }

    @After
    fun tearDown() {
        // Best effort only: leftovers owned by root cannot be removed from the sandbox
        runCatching { root.deleteRecursively() }
    }

    @Test
    fun createWritesEveryRenderedFile() {
        val target = File(root, "demo").absolutePath
        val r = AndroidProject.create(target, "demo", "com.demo.app", ProjMode.KOTLIN, ProjVersions())
        assertTrue(r.text, r.ok)
        // The rendered tree plus the three bundled wrapper files must all land on disk
        assertEquals(
            AndroidProject.render("demo", "com.demo.app", ProjMode.KOTLIN, ProjVersions()).size + WRAPPER_ASSETS.size,
            r.files.size
        )
        // Spot check on both ends of the tree: the build script and the launcher activity
        assertTrue(File(target, "app/build.gradle.kts").isFile)
        assertTrue(File(target, "app/src/main/java/com/demo/app/MainActivity.kt").isFile)
        assertTrue(File(target, "gradle/libs.versions.toml").readText().contains("kotlin = \"2.5.0\""))
    }

    @Test
    fun wrapperTrioLandsByteExactFromAssets() {
        val target = File(root, "wrapped").absolutePath
        assertTrue(AndroidProject.create(target, "wrapped", "com.demo.w", ProjMode.KOTLIN, ProjVersions()).ok)
        // The jar is 45 KB of real binary, so a byte exact compare proves the binary route works
        val jar = File(target, "gradle/wrapper/gradle-wrapper.jar")
        assertTrue(jar.isFile)
        val expected = InstrumentationRegistry.getInstrumentation().targetContext.assets
            .open("android/gradle-wrapper.jar").use { it.readBytes() }
        assertArrayEquals(expected, jar.readBytes())
        assertTrue(File(target, "gradlew").isFile)
        assertTrue(File(target, "gradlew.bat").isFile)
    }

    @Test
    fun cppModeLandsNativeSources() {
        val target = File(root, "cppdemo").absolutePath
        assertTrue(AndroidProject.create(target, "cppdemo", "com.demo.n", ProjMode.CPP, ProjVersions()).ok)
        assertTrue(File(target, "app/src/main/cpp/CMakeLists.txt").isFile)
        assertTrue(File(target, "app/src/main/cpp/hello.cpp").isFile)
        assertTrue(File(target, "app/build.gradle.kts").readText().contains("externalNativeBuild"))
    }

    @Test
    fun rustModeLandsCargoCrate() {
        val target = File(root, "rustdemo").absolutePath
        assertTrue(AndroidProject.create(target, "rustdemo", "com.demo.r", ProjMode.RUST, ProjVersions()).ok)
        assertTrue(File(target, "app/src/main/rust/Cargo.toml").isFile)
        assertTrue(File(target, "app/src/main/rust/src/lib.rs").isFile)
    }

    @Test
    fun occupiedDetectsARealProject() {
        val target = File(root, "demo").absolutePath
        assertFalse(AndroidProject.occupied(target))
        assertTrue(AndroidProject.create(target, "demo", "com.demo.app", ProjMode.JAVA, ProjVersions()).ok)
        assertTrue(AndroidProject.occupied(target))
    }

    @Test
    fun javaModeLandsJavaSourcesOnly() {
        val target = File(root, "javademo").absolutePath
        assertTrue(AndroidProject.create(target, "javademo", "com.demo.j", ProjMode.JAVA, ProjVersions()).ok)
        assertTrue(File(target, "app/src/main/java/com/demo/j/MainActivity.java").isFile)
        assertFalse(File(target, "app/src/main/java/com/demo/j/MainActivity.kt").exists())
        // The Java module has no Kotlin plugin, so its tests must be Java as well
        assertTrue(File(target, "app/src/test/java/com/demo/j/ExampleUnitTest.java").isFile)
        assertFalse(File(target, "app/src/test/java/com/demo/j/ExampleUnitTest.kt").exists())
    }

    @Test
    fun composeModeLandsThemeWrapperAndNoLayout() {
        val target = File(root, "composedemo").absolutePath
        assertTrue(AndroidProject.create(target, "composedemo", "com.demo.c", ProjMode.COMPOSE, ProjVersions()).ok)
        assertTrue(File(target, "app/src/main/java/com/demo/c/ui/theme/Theme.kt").isFile)
        assertFalse(File(target, "app/src/main/res/layout/activity_main.xml").exists())
    }
}