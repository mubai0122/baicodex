/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 14:20:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Instrumented tests for the Android project scaffolding templates. They only touch the pure
// render path, so no file is ever written and the device file system stays clean.
package b.ai.core.dev.proj

import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class AndroidProjectTest {

    /** Render one project and return the map of relative path to content for easy lookup. */
    private fun tree(mode: ProjMode, versions: ProjVersions = ProjVersions()): Map<String, String> =
        AndroidProject.render("demo-app", "com.demo.app", mode, versions).associate { it.rel to it.content }

    @Test
    fun everyModeShipsTheSameGradleSkeleton() {
        ProjMode.entries.forEach { mode ->
            val files = tree(mode)
            listOf(
                "settings.gradle.kts",
                "build.gradle.kts",
                "gradle.properties",
                "gradle/libs.versions.toml",
                "gradle/wrapper/gradle-wrapper.properties",
                ".gitignore",
                "README.md",
                "app/build.gradle.kts",
                "app/proguard-rules.pro",
                "app/src/main/AndroidManifest.xml",
                "app/src/main/res/values/strings.xml",
                "app/src/main/res/values/themes.xml",
                "app/src/main/res/values/colors.xml",
                "app/src/main/res/drawable/ic_launcher.xml"
            ).forEach { rel ->
                assertTrue("$mode missing $rel", files.containsKey(rel))
            }
            // The launcher activity is the only entry point every template must provide
            assertTrue("$mode manifest has no launcher", files.getValue("app/src/main/AndroidManifest.xml")
                .contains("android.intent.category.LAUNCHER"))
        }
    }

    @Test
    fun cppModeWiresCMakeAndExportsTheJniSymbol() {
        val files = tree(ProjMode.CPP)
        assertTrue(files.containsKey("app/src/main/cpp/CMakeLists.txt"))
        assertTrue(files.containsKey("app/src/main/cpp/hello.cpp"))
        // The native modes keep the XML UI, so the layout must still be there
        assertTrue(files.containsKey("app/src/main/res/layout/activity_main.xml"))
        val app = files.getValue("app/build.gradle.kts")
        assertTrue(app.contains("ndkVersion = \"28.2.13676358\""))
        assertTrue(app.contains("externalNativeBuild"))
        assertTrue(app.contains("src/main/cpp/CMakeLists.txt"))
        // The exported symbol must match the declaration in the generated activity
        val cpp = files.getValue("app/src/main/cpp/hello.cpp")
        assertTrue(cpp.contains(AndroidProject.jniSymbol("com.demo.app")))
        assertTrue(files.getValue("app/src/main/java/com/demo/app/MainActivity.kt")
            .contains("System.loadLibrary(\"hello\")"))
    }

    @Test
    fun rustModeWiresCargoNdkAndExportsTheJniSymbol() {
        val files = tree(ProjMode.RUST)
        assertTrue(files.containsKey("app/src/main/rust/Cargo.toml"))
        assertTrue(files.containsKey("app/src/main/rust/src/lib.rs"))
        val cargo = files.getValue("app/src/main/rust/Cargo.toml")
        assertTrue(cargo.contains("crate-type = [\"cdylib\"]"))
        assertTrue(cargo.contains("jni = \""))
        val app = files.getValue("app/build.gradle.kts")
        assertTrue(app.contains("cargoBuild"))
        assertTrue(app.contains("jniLibs"))
        val rs = files.getValue("app/src/main/rust/src/lib.rs")
        assertTrue(rs.contains(AndroidProject.jniSymbol("com.demo.app")))
    }

    @Test
    fun jniSymbolMatchesTheJvmManglingRule() {
        assertEquals("Java_com_demo_app_MainActivity_stringFromJNI", AndroidProject.jniSymbol("com.demo.app"))
    }

    @Test
    fun composeModeUsesComposeInsteadOfLayouts() {
        val files = tree(ProjMode.COMPOSE)
        val app = files.getValue("app/build.gradle.kts")
        assertTrue(app.contains("compose = true"))
        assertTrue(app.contains("libs.plugins.kotlin.compose"))
        assertTrue("compose mode must expose a theme wrapper",
            files.containsKey("app/src/main/java/com/demo/app/ui/theme/Theme.kt"))
        // No layout XML in compose mode, the UI lives in composables
        assertTrue(files.keys.none { it.endsWith("activity_main.xml") })
        // And the launch theme cannot reference Material Components, which is not a dependency
        assertTrue(files.getValue("app/src/main/res/values/themes.xml").contains("android:Theme.Material"))
    }

    @Test
    fun javaModeWritesJavaSourcesAndJavaTests() {
        val files = tree(ProjMode.JAVA)
        assertTrue(files.containsKey("app/src/main/java/com/demo/app/MainActivity.java"))
        assertTrue(files.containsKey("app/src/main/res/layout/activity_main.xml"))
        assertTrue(files.containsKey("app/src/test/java/com/demo/app/ExampleUnitTest.java"))
        assertTrue(files.containsKey("app/src/androidTest/java/com/demo/app/ExampleInstrumentedTest.java"))
        // The java module must not apply the kotlin plugin, otherwise the build has a dead dependency
        val app = files.getValue("app/build.gradle.kts")
        assertTrue(app.contains("viewBinding = true"))
        assertTrue(!app.contains("libs.plugins.kotlin.android"))
    }

    @Test
    fun kotlinModeKeepsKotlinSourcesAndKnowsKotlinPlugin() {
        val files = tree(ProjMode.KOTLIN)
        assertTrue(files.containsKey("app/src/main/java/com/demo/app/MainActivity.kt"))
        assertTrue(files.containsKey("app/src/test/java/com/demo/app/ExampleUnitTest.kt"))
        val app = files.getValue("app/build.gradle.kts")
        assertTrue(app.contains("libs.plugins.kotlin.android"))
        assertTrue(app.contains("viewBinding = true"))
        assertTrue(!app.contains("compose = true"))
    }

    @Test
    fun defaultVersionsAreTheNewestKnownOnes() {
        val v = ProjVersions()
        assertEquals("2.5.0", v.kotlin)
        assertEquals(37, v.compileSdk)
        assertEquals(37, v.targetSdk)
        assertEquals("28.2.13676358", v.ndk)
        val catalog = tree(ProjMode.KOTLIN).getValue("gradle/libs.versions.toml")
        assertTrue(catalog.contains("kotlin = \"2.5.0\""))
        assertTrue(catalog.contains("agp = \"9.1.0\""))
    }

    @Test
    fun overridesApplyAndUnknownKeysAreIgnored() {
        val v = ProjVersions().withOverrides("kotlin=2.9.9, agp=9.4.0, typoKey=1, sdk=36")
        assertEquals("2.9.9", v.kotlin)
        assertEquals("9.4.0", v.agp)
        assertEquals(36, v.compileSdk)
        assertEquals(36, v.targetSdk)
        // A non numeric sdk override must keep the previous value instead of crashing
        assertEquals(37, ProjVersions().withOverrides("sdk=abc").compileSdk)
    }

    @Test
    fun packageSanitizerProducesALegalNamespace() {
        assertEquals("com.demo.app", AndroidProject.sanitizePackage("com.demo.app", "com.example.x"))
        // Dashes are dropped, a leading digit gets an `a` prefix, empty segments vanish
        assertEquals("com.demoapp.app2", AndroidProject.sanitizePackage("com.demo-app..app2", "com.example.x"))
        assertEquals("a1com.b2", AndroidProject.sanitizePackage("1com.b2", "com.example.x"))
        assertEquals("com.example.x", AndroidProject.sanitizePackage("...", "com.example.x"))
    }

    @Test
    fun resourceNameIsStrippedToXmlSafeCharacters() {
        assertEquals("DemoApp", AndroidProject.resName("Demo App"))
        assertEquals("demoapp", AndroidProject.resName("demo-app"))
        assertEquals("app1demo", AndroidProject.resName("1demo"))
        assertEquals("MyApp", AndroidProject.resName("---"))
    }
}