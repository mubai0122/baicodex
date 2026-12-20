/*
 * Project:    Baicodex
 * Author:     by 沐白/Baix
 * License:    AGPL-3.0 (GNU Affero General Public License v3.0)
 * Date:       2026-12-15 13:10:00
 * Repository: https://github.com/mubai0122/Baicodex
 * Website:    https://agent.ai.baiccb.cn/
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 */

// Android project scaffolding: renders a buildable project tree for the three UI modes.
package b.ai.core.dev.proj

import b.ai.App
import b.ai.device.fs.FileOps
import b.ai.device.fs.Workspace
import java.io.File

/**
 * Default toolchain versions used when the caller does not override them.
 *
 * Every value here is the newest one known to this build. The agent can override any field
 * through the `versions` argument (`kotlin=2.5.0,agp=9.1.0`), so bumping a dependency never
 * requires touching this object again.
 */
data class ProjVersions(
    val agp: String = "9.1.0",
    val kotlin: String = "2.5.0",
    val gradle: String = "9.3.1",
    val composeBom: String = "2025.10.01",
    val coreKtx: String = "1.18.0",
    val appcompat: String = "1.7.1",
    val material: String = "1.13.0",
    val constraintLayout: String = "2.2.1",
    val activityCompose: String = "1.11.0",
    val lifecycle: String = "2.9.4",
    val junit: String = "4.13.2",
    val testJunit: String = "1.3.0",
    val espresso: String = "3.7.0",
    val ndk: String = "28.2.13676358",
    val rustAndroid: String = "0.9.6",
    val compileSdk: Int = 37,
    val minSdk: Int = 24,
    val targetSdk: Int = 37
) {
    /** Apply `key=value` overrides; unknown keys are ignored so a typo never breaks the build. */
    fun withOverrides(raw: String): ProjVersions {
        var v = this
        raw.split(',', '\n').forEach { line ->
            val k = line.substringBefore('=').trim().lowercase()
            val value = line.substringAfter('=', "").trim()
            if (k.isEmpty() || value.isEmpty()) return@forEach
            v = when (k) {
                "agp" -> v.copy(agp = value)
                "kotlin" -> v.copy(kotlin = value)
                "gradle" -> v.copy(gradle = value)
                "compose", "composebom", "compose_bom" -> v.copy(composeBom = value)
                "core", "corektx", "core_ktx" -> v.copy(coreKtx = value)
                "appcompat" -> v.copy(appcompat = value)
                "material" -> v.copy(material = value)
                "constraintlayout", "constraint_layout" -> v.copy(constraintLayout = value)
                "activitycompose", "activity_compose" -> v.copy(activityCompose = value)
                "lifecycle" -> v.copy(lifecycle = value)
                "junit" -> v.copy(junit = value)
                "testjunit", "test_junit" -> v.copy(testJunit = value)
                "espresso" -> v.copy(espresso = value)
                "ndk", "ndkversion", "ndk_version" -> v.copy(ndk = value)
                "rustandroid", "rust_android", "cargoandroid" -> v.copy(rustAndroid = value)
                "sdk", "compilesdk", "compile_sdk" -> v.copy(
                    compileSdk = value.toIntOrNull() ?: v.compileSdk,
                    targetSdk = value.toIntOrNull() ?: v.targetSdk
                )
                "minsdk", "min_sdk" -> v.copy(minSdk = value.toIntOrNull() ?: v.minSdk)
                "targetsdk", "target_sdk" -> v.copy(targetSdk = value.toIntOrNull() ?: v.targetSdk)
                else -> v
            }
        }
        return v
    }
}

/** UI mode of the generated app. */
enum class ProjMode(val id: String) {
    /** Plain Java sources with XML layouts and ViewBinding. */
    JAVA("java"),

    /** Kotlin sources with XML layouts and ViewBinding. */
    KOTLIN("kotlin"),

    /** Kotlin with Jetpack Compose and no layout XML. */
    COMPOSE("compose"),

    /** Kotlin sources with XML layouts plus an NDK C++ module wired through CMake. */
    CPP("cpp"),

    /** Kotlin sources with XML layouts plus a Rust cdylib module built by cargo-ndk. */
    RUST("rust");

    companion object {
        fun of(raw: String): ProjMode? = entries.firstOrNull { it.id == raw.trim().lowercase() }

        /** Native modes compile an extra shared library, everything else is pure managed code. */
        fun isNative(mode: ProjMode): Boolean = mode == CPP || mode == RUST
    }
}

/** One file of the generated project, addressed by its path relative to the project root. */
data class ProjFile(val rel: String, val content: String)

/** Asset path to project relative path of the Gradle wrapper trio shipped inside the app. */
internal val WRAPPER_ASSETS = listOf(
    "android/gradlew" to "gradlew",
    "android/gradlew.bat" to "gradlew.bat",
    "android/gradle-wrapper.jar" to "gradle/wrapper/gradle-wrapper.jar"
)

/** Result of a scaffolding run. */
data class ProjResult(val ok: Boolean, val text: String, val root: String, val files: List<String>)

/**
 * Renders and writes a standard Android project.
 *
 * Rendering is a pure function ([render]) so the templates can be asserted from instrumented tests
 * without touching the file system; [create] only adds the disk write through [FileOps], which keeps
 * the sandbox / root / Shizuku routing of every other file tool.
 */
object AndroidProject {

    /** Package segment sanitizer: keeps `[a-zA-Z0-9_]`, drops everything else, never starts with a digit. */
    internal fun sanitizePackage(raw: String, fallback: String): String {
        val cleaned = raw.trim().lowercase()
            .split('.')
            .map { seg -> seg.filter { it.isLetterOrDigit() || it == '_' } }
            .filter { it.isNotEmpty() }
            .map { seg -> if (seg.first().isDigit()) "a$seg" else seg }
            .joinToString(".")
        return cleaned.ifEmpty { fallback }
    } //包名净化

    /** App label fallback: directory name with dashes turned into spaces. */
    internal fun appLabel(name: String): String =
        name.trim().replace('-', ' ').replace('_', ' ').ifEmpty { "My Application" }

    /** Namespace-safe module name: used for the root project name only. */
    internal fun projectName(name: String): String {
        val cleaned = name.trim().filter { it.isLetterOrDigit() || it == '_' || it == '-' }
        return cleaned.ifEmpty { "MyApp" }
    }

    /**
     * Resource-safe name: XML style names may only contain letters, digits and underscores, so a
     * directory such as `my-app` must become `myapp` before it is used inside `@style/...`.
     */
    internal fun resName(raw: String): String {
        val cleaned = raw.trim().filter { it.isLetterOrDigit() || it == '_' }
        if (cleaned.isEmpty()) return "MyApp"
        return if (cleaned.first().isDigit()) "app$cleaned" else cleaned
    }

    /** Package path form used under `src/main/java`. */
    internal fun pkgPath(pkg: String): String = pkg.replace('.', '/')

    /**
     * JNI symbol of `MainActivity.stringFromJNI` for [pkg].
     *
     * The JVM mangles a fully qualified class name by replacing every dot with an underscore, so
     * `com.demo.app` becomes `Java_com_demo_app_MainActivity_stringFromJNI`. Keeping it in one place
     * guarantees the C++ and the Rust template export the exact same symbol the activity calls.
     */
    internal fun jniSymbol(pkg: String): String =
        "Java_" + pkg.replace('.', '_') + "_MainActivity_stringFromJNI"

    /**
     * Build the whole project tree in memory.
     *
     * @param rootName project directory name, also the default rootProject.name
     * @param pkg application id and namespace
     * @param mode which UI stack to generate
     * @param versions resolved toolchain versions
     */
    internal fun render(rootName: String, pkg: String, mode: ProjMode, versions: ProjVersions): List<ProjFile> {
        val name = projectName(rootName)
        val label = appLabel(rootName)
        val dir = pkgPath(pkg)
        val out = ArrayList<ProjFile>(24)

        out += ProjFile("settings.gradle.kts", settingsGradle(name))
        out += ProjFile("build.gradle.kts", rootBuildGradle(versions))
        out += ProjFile("gradle.properties", gradleProperties())
        out += ProjFile("gradle/libs.versions.toml", versionCatalog(versions, mode))
        out += ProjFile("gradle/wrapper/gradle-wrapper.properties", wrapperProps(versions))
        out += ProjFile(".gitignore", gitignore())
        out += ProjFile("README.md", readme(name, pkg, mode, versions))
        out += ProjFile("app/build.gradle.kts", appBuildGradle(pkg, mode, versions))
        out += ProjFile("app/proguard-rules.pro", proguard())
        out += ProjFile("app/src/main/AndroidManifest.xml", manifest(pkg, label, mode))
        out += ProjFile(
            "app/src/main/res/values/strings.xml",
            stringsXml(label)
        )
        out += ProjFile("app/src/main/res/values/themes.xml", themesXml(resName(name), mode))
        out += ProjFile("app/src/main/res/values/colors.xml", colorsXml())
        out += ProjFile("app/src/main/res/drawable/ic_launcher.xml", launcherIcon())
        // Unit and device tests follow the source language: the Java mode has no Kotlin plugin, so
        // writing .kt test files there would not compile.
        if (mode == ProjMode.JAVA) {
            out += ProjFile("app/src/test/java/$dir/ExampleUnitTest.java", javaUnitTest(pkg))
            out += ProjFile("app/src/androidTest/java/$dir/ExampleInstrumentedTest.java", javaInstrumentedTest(pkg))
        } else {
            out += ProjFile("app/src/test/java/$dir/ExampleUnitTest.kt", unitTest(pkg))
            out += ProjFile("app/src/androidTest/java/$dir/ExampleInstrumentedTest.kt", instrumentedTest(pkg, mode))
        }

        when (mode) {
            ProjMode.JAVA -> {
                out += ProjFile("app/src/main/java/$dir/MainActivity.java", javaActivity(pkg))
                out += ProjFile("app/src/main/res/layout/activity_main.xml", xmlLayout(label))
            }
            ProjMode.KOTLIN -> {
                out += ProjFile("app/src/main/java/$dir/MainActivity.kt", kotlinActivity(pkg))
                out += ProjFile("app/src/main/res/layout/activity_main.xml", xmlLayout(label))
            }
            ProjMode.COMPOSE -> {
                out += ProjFile("app/src/main/java/$dir/MainActivity.kt", composeActivity(pkg))
                out += ProjFile("app/src/main/java/$dir/ui/theme/Theme.kt", composeTheme(pkg))
            }
            ProjMode.CPP -> {
                out += ProjFile("app/src/main/java/$dir/MainActivity.kt", nativeActivity(pkg, "cpp"))
                out += ProjFile("app/src/main/res/layout/activity_main.xml", xmlLayout(label))
                out += ProjFile("app/src/main/cpp/CMakeLists.txt", cppCMake())
                out += ProjFile("app/src/main/cpp/hello.cpp", cppSource(pkg))
            }
            ProjMode.RUST -> {
                out += ProjFile("app/src/main/java/$dir/MainActivity.kt", nativeActivity(pkg, "rust"))
                out += ProjFile("app/src/main/res/layout/activity_main.xml", xmlLayout(label))
                out += ProjFile("app/src/main/rust/Cargo.toml", rustCargo())
                out += ProjFile("app/src/main/rust/src/lib.rs", rustSource(pkg))
            }
        }
        return out.sortedBy { it.rel }
    } //渲染整棵工程

    /** Render then write every file under [rawPath]; returns the relative paths that landed. */
    fun create(
        rawPath: String,
        rawName: String,
        rawPkg: String,
        mode: ProjMode,
        versions: ProjVersions
    ): ProjResult {
        val path = Workspace.resolve(rawPath)
        if (path.isBlank()) return ProjResult(false, "需要 path：项目建在哪个目录", path, emptyList())
        val rootName = rawName.ifBlank { path.trimEnd('/').substringAfterLast('/') }
        val pkg = sanitizePackage(rawPkg, "com.example." + projectName(rootName).lowercase())
        val files = render(rootName, pkg, mode, versions)
        val written = ArrayList<String>(files.size + WRAPPER_ASSETS.size)
        // Every file goes through FileOps so the write honours the current route
        for (f in files) {
            val target = path.trimEnd('/') + "/" + f.rel
            val res = FileOps.write(target, f.content)
            if (!res.ok) {
                return ProjResult(
                    false,
                    "写入失败：" + f.rel + "\n" + res.text,
                    path,
                    written
                )
            }
            written += f.rel
        }
        // The wrapper trio is binary, so it is copied out of the app assets instead of rendered
        var warn = ""
        for ((asset, rel) in WRAPPER_ASSETS) {
            val bytes = readAsset(asset)
            if (bytes == null) {
                warn += "\n警告：内置资源缺失 run " + asset + "，请重装本 App"
                continue
            }
            val res = FileOps.writeBytes(path.trimEnd('/') + "/" + rel, bytes)
            if (!res.ok) {
                return ProjResult(false, "写入失败：" + rel + "\n" + res.text, path, written)
            }
            written += rel
        }
        // Make the launcher script executable where the file system supports it; on a FAT
        // sdcard this silently does nothing, which is fine because builds happen in proot
        runCatching { File(path.trimEnd('/') + "/gradlew").setExecutable(true) }
        val head = "已创建 Android 项目：" + path + "\n" +
            "模式：" + mode.id + "  包名：" + pkg + "\n" +
            "version catalog 版本：AGP " + versions.agp + " / Kotlin " + versions.kotlin +
            " / Compose BOM " + versions.composeBom + " / compileSdk " + versions.compileSdk + "\n" +
            "文件 " + written.size + " 个：\n" + written.joinToString("\n") { "  " + it } + "\n" +
            buildHint(mode) + warn
        return ProjResult(true, head, path, written)
    } //落盘

    /** Read one bundled asset as bytes; null when the asset is missing from the APK. */
    private fun readAsset(name: String): ByteArray? = runCatching {
        App.self.assets.open(name).use { it.readBytes() }
    }.getOrNull()

    /**
     * Build hint appended to the tool result.
     *
     * Every build must run inside the bundled Ubuntu proot (`linux_shell`), because the app ships
     * the JDK, Gradle and the NDK there; Termux is not the supported toolchain.
     */
    private fun buildHint(mode: ProjMode): String {
        val sb = StringBuilder()
        sb.append("构建：用 linux_shell（内置 Ubuntu proot，已装 openjdk-17 / gradle / cmake）执行：\n")
        if (mode == ProjMode.RUST) {
            sb.append("  cargo install cargo-ndk   # 只需一次\n")
            sb.append("  ./gradlew cargoBuild assembleDebug\n")
        } else {
            sb.append("  ./gradlew assembleDebug\n")
        }
        if (ProjMode.isNative(mode)) {
            sb.append("原生模块需要 NDK ").append(ProjVersions().ndk).append("，在 proot 里用 sdkmanager 安装一次。\n")
        }
        sb.append("不要在 Termux 里另装工具链。")
        return sb.toString()
    }

    /** Detect an existing Android project so a scaffold never overwrites real sources. */
    fun occupied(rawPath: String): Boolean {
        val path = Workspace.resolve(rawPath)
        if (path.isBlank()) return false
        val probe = FileOps.info(path.trimEnd('/') + "/app/build.gradle.kts")
        return probe.ok
    } //是否已有工程

    // templates

    private fun settingsGradle(name: String): String = """
        pluginManagement {
            repositories {
                google()
                mavenCentral()
                gradlePluginPortal()
            }
        }
        dependencyResolutionManagement {
            repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
            repositories {
                google()
                mavenCentral()
            }
        }
        rootProject.name = "$name"
        include(":app")
    """.trimIndent() + "\n"

    private fun rootBuildGradle(v: ProjVersions): String = """
        // Root build file: plugins are declared here so sub projects can just apply them by alias.
        plugins {
            alias(libs.plugins.android.application) apply false
            alias(libs.plugins.kotlin.android) apply false
            alias(libs.plugins.kotlin.compose) apply false
        }
    """.trimIndent() + "\n"

    private fun gradleProperties(): String = """
        # JVM heap for the Gradle daemon
        org.gradle.jvmargs=-Xmx2048m -Dfile.encoding=UTF-8
        # Build only what changed
        org.gradle.parallel=true
        org.gradle.caching=true
        # AndroidX is the default for every new module
        android.useAndroidX=true
        android.nonTransitiveRClass=true
    """.trimIndent() + "\n"

    /** Compose based modes share the same dependency block and the same launch theme rules. */
    private fun uiCompose(mode: ProjMode): Boolean = mode == ProjMode.COMPOSE

    private fun versionCatalog(v: ProjVersions, mode: ProjMode): String {
        val sb = StringBuilder()
        sb.append("[versions]\n")
        sb.append("agp = \"").append(v.agp).append("\"\n")
        sb.append("kotlin = \"").append(v.kotlin).append("\"\n")
        sb.append("composeBom = \"").append(v.composeBom).append("\"\n")
        sb.append("coreKtx = \"").append(v.coreKtx).append("\"\n")
        sb.append("appcompat = \"").append(v.appcompat).append("\"\n")
        sb.append("material = \"").append(v.material).append("\"\n")
        sb.append("constraintLayout = \"").append(v.constraintLayout).append("\"\n")
        sb.append("activityCompose = \"").append(v.activityCompose).append("\"\n")
        sb.append("lifecycle = \"").append(v.lifecycle).append("\"\n")
        sb.append("junit = \"").append(v.junit).append("\"\n")
        sb.append("testJunit = \"").append(v.testJunit).append("\"\n")
        sb.append("espresso = \"").append(v.espresso).append("\"\n")
        sb.append("\n[libraries]\n")
        sb.append("core-ktx = { group = \"androidx.core\", name = \"core-ktx\", version.ref = \"coreKtx\" }\n")
        sb.append("appcompat = { group = \"androidx.appcompat\", name = \"appcompat\", version.ref = \"appcompat\" }\n")
        sb.append("material = { group = \"com.google.android.material\", name = \"material\", version.ref = \"material\" }\n")
        sb.append("constraintlayout = { group = \"androidx.constraintlayout\", name = \"constraintlayout\", version.ref = \"constraintLayout\" }\n")
        sb.append("junit = { group = \"junit\", name = \"junit\", version.ref = \"junit\" }\n")
        sb.append("androidx-junit = { group = \"androidx.test.ext\", name = \"junit\", version.ref = \"testJunit\" }\n")
        sb.append("espresso-core = { group = \"androidx.test.espresso\", name = \"espresso-core\", version.ref = \"espresso\" }\n")
        if (uiCompose(mode)) {
            sb.append("androidx-compose-bom = { group = \"androidx.compose\", name = \"compose-bom\", version.ref = \"composeBom\" }\n")
            sb.append("androidx-compose-ui = { group = \"androidx.compose.ui\", name = \"ui\" }\n")
            sb.append("androidx-compose-ui-graphics = { group = \"androidx.compose.ui\", name = \"ui-graphics\" }\n")
            sb.append("androidx-compose-ui-tooling = { group = \"androidx.compose.ui\", name = \"ui-tooling\" }\n")
            sb.append("androidx-compose-ui-tooling-preview = { group = \"androidx.compose.ui\", name = \"ui-tooling-preview\" }\n")
            sb.append("androidx-compose-material3 = { group = \"androidx.compose.material3\", name = \"material3\" }\n")
            sb.append("androidx-activity-compose = { group = \"androidx.activity\", name = \"activity-compose\", version.ref = \"activityCompose\" }\n")
            sb.append("androidx-lifecycle-runtime-ktx = { group = \"androidx.lifecycle\", name = \"lifecycle-runtime-ktx\", version.ref = \"lifecycle\" }\n")
        }
        sb.append("\n[plugins]\n")
        sb.append("android-application = { id = \"com.android.application\", version.ref = \"agp\" }\n")
        sb.append("kotlin-android = { id = \"org.jetbrains.kotlin.android\", version.ref = \"kotlin\" }\n")
        // The kotlin compose plugin ships with the Kotlin version, so it shares the same alias ref
        sb.append("kotlin-compose = { id = \"org.jetbrains.kotlin.plugin.compose\", version.ref = \"kotlin\" }\n")
        return sb.toString()
    } //version catalog

    private fun wrapperProps(v: ProjVersions): String = """
        distributionBase=GRADLE_USER_HOME
        distributionPath=wrapper/dists
        distributionUrl=https\://services.gradle.org/distributions/gradle-${v.gradle}-bin.zip
        networkTimeout=10000
        validateDistributionUrl=true
        zipStoreBase=GRADLE_USER_HOME
        zipStorePath=wrapper/dists
    """.trimIndent() + "\n"

    private fun gitignore(): String = """
        *.iml
        .gradle
        /local.properties
        /.idea
        .DS_Store
        /build
        /captures
        .externalNativeBuild
        .cxx
        local.properties
    """.trimIndent() + "\n"

    private fun proguard(): String = """
        # Add project specific ProGuard rules here. Everything below is the default kept surface
        # for a debug friendly release build.
        -keepattributes SourceFile,LineNumberTable
    """.trimIndent() + "\n"

    private fun appBuildGradle(pkg: String, mode: ProjMode, v: ProjVersions): String {
        val sb = StringBuilder()
        sb.append("plugins {\n")
        sb.append("    alias(libs.plugins.android.application)\n")
        if (mode != ProjMode.JAVA) sb.append("    alias(libs.plugins.kotlin.android)\n")
        if (mode == ProjMode.COMPOSE) sb.append("    alias(libs.plugins.kotlin.compose)\n")
        sb.append("}\n\n")
        sb.append("android {\n")
        sb.append("    namespace = \"").append(pkg).append("\"\n")
        sb.append("    compileSdk = ").append(v.compileSdk).append("\n")
        // Native modes need a pinned NDK so the generated project does not depend on whatever
        // version the machine happens to have installed.
        if (ProjMode.isNative(mode)) sb.append("    ndkVersion = \"").append(v.ndk).append("\"\n")
        sb.append("\n")
        sb.append("    defaultConfig {\n")
        sb.append("        applicationId = \"").append(pkg).append("\"\n")
        sb.append("        minSdk = ").append(v.minSdk).append("\n")
        sb.append("        targetSdk = ").append(v.targetSdk).append("\n")
        sb.append("        versionCode = 1\n")
        sb.append("        versionName = \"1.0\"\n\n")
        sb.append("        testInstrumentationRunner = \"androidx.test.runner.AndroidJUnitRunner\"\n")
        if (mode == ProjMode.CPP) {
            sb.append("\n        externalNativeBuild {\n")
            sb.append("            cmake {\n")
            sb.append("                arguments += \"-DANDROID_STL=c++_shared\"\n")
            sb.append("            }\n")
            sb.append("        }\n")
        }
        sb.append("    }\n\n")
        sb.append("    buildTypes {\n")
        sb.append("        release {\n")
        sb.append("            isMinifyEnabled = false\n")
        sb.append("            proguardFiles(getDefaultProguardFile(\"proguard-android-optimize.txt\"), \"proguard-rules.pro\")\n")
        sb.append("        }\n")
        sb.append("    }\n\n")
        sb.append("    compileOptions {\n")
        sb.append("        sourceCompatibility = JavaVersion.VERSION_17\n")
        sb.append("        targetCompatibility = JavaVersion.VERSION_17\n")
        sb.append("    }\n\n")
        sb.append("    buildFeatures {\n")
        if (mode == ProjMode.COMPOSE) {
            sb.append("        compose = true\n")
        } else {
            sb.append("        viewBinding = true\n")
        }
        sb.append("    }\n")
        // C++ mode points Gradle at the CMake file; Rust mode reads the .so files that
        // cargo-ndk drops into src/main/jniLibs.
        if (mode == ProjMode.CPP) {
            sb.append("\n    externalNativeBuild {\n")
            sb.append("        cmake {\n")
            sb.append("            path = file(\"src/main/cpp/CMakeLists.txt\")\n")
            sb.append("        }\n")
            sb.append("    }\n")
        }
        if (mode == ProjMode.RUST) {
            sb.append("\n    sourceSets[\"main\"].jniLibs.srcDirs(\"src/main/jniLibs\")\n")
        }
        if (mode != ProjMode.JAVA) {
            sb.append("\n    kotlin {\n")
            sb.append("        jvmToolchain(17)\n")
            sb.append("    }\n")
        }
        sb.append("}\n\n")
        if (mode == ProjMode.RUST) {
            sb.append(rustBuildScript()).append("\n")
        }
        sb.append("dependencies {\n")
        if (mode == ProjMode.COMPOSE) {
            sb.append("    val composeBom = platform(libs.androidx.compose.bom)\n")
            sb.append("    implementation(composeBom)\n")
            sb.append("    androidTestImplementation(composeBom)\n\n")
            sb.append("    implementation(libs.androidx.core.ktx)\n")
            sb.append("    implementation(libs.androidx.lifecycle.runtime.ktx)\n")
            sb.append("    implementation(libs.androidx.activity.compose)\n")
            sb.append("    implementation(libs.androidx.compose.ui)\n")
            sb.append("    implementation(libs.androidx.compose.ui.graphics)\n")
            sb.append("    implementation(libs.androidx.compose.ui.tooling.preview)\n")
            sb.append("    implementation(libs.androidx.compose.material3)\n")
            sb.append("    debugImplementation(libs.androidx.compose.ui.tooling)\n\n")
            sb.append("    testImplementation(libs.junit)\n")
            sb.append("    androidTestImplementation(libs.androidx.junit)\n")
            sb.append("    androidTestImplementation(libs.espresso.core)\n")
        } else {
            sb.append("    implementation(libs.androidx.core.ktx)\n")
            sb.append("    implementation(libs.appcompat)\n")
            sb.append("    implementation(libs.material)\n")
            sb.append("    implementation(libs.constraintlayout)\n\n")
            sb.append("    testImplementation(libs.junit)\n")
            sb.append("    androidTestImplementation(libs.androidx.junit)\n")
            sb.append("    androidTestImplementation(libs.espresso.core)\n")
        }
        sb.append("}\n")
        return sb.toString()
    } //模块构建脚本

    /**
     * Cargo build task for the Rust mode.
     *
     * cargo-ndk is used when it is installed, because it sets the NDK linker and the right target
     * triple for every ABI. The task is registered before the merge, so `cargoBuild` can be chained
     * into `preBuild` without touching the Android DSL.
     */
    private fun rustBuildScript(): String = """
        // Rust module: cargo-ndk compiles src/main/rust and drops the .so into src/main/jniLibs.
        // Run it from a shell that has the Android NDK exported, then build the app normally:
        //   cargo install cargo-ndk
        //   ./gradlew cargoBuild assembleDebug
        tasks.register<Exec>("cargoBuild") {
            workingDir = file("src/main/rust")
            commandLine(
                "cargo", "ndk",
                "-t", "arm64-v8a", "-t", "armeabi-v7a", "-t", "x86_64",
                "-o", file("src/main/jniLibs").absolutePath,
                "build", "--release"
            )
        }
    """.trimIndent()

    private fun manifest(pkg: String, label: String, mode: ProjMode): String {
        val theme = "Theme." + resName(label)
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <manifest xmlns:android="http://schemas.android.com/apk/res/android">

                <application
                    android:allowBackup="true"
                    android:icon="@drawable/ic_launcher"
                    android:label="@string/app_name"
                    android:supportsRtl="true"
                    android:theme="@style/$theme">
                    <activity
                        android:name=".MainActivity"
                        android:exported="true">
                        <intent-filter>
                            <action android:name="android.intent.action.MAIN" />
                            <category android:name="android.intent.category.LAUNCHER" />
                        </intent-filter>
                    </activity>
                </application>

            </manifest>
        """.trimIndent() + "\n"
    } //清单

    private fun stringsXml(label: String): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <string name="app_name">$label</string>
            <string name="hello">Hello from $label</string>
        </resources>
    """.trimIndent() + "\n"

    private fun themesXml(name: String, mode: ProjMode): String {
        // Compose mode does not depend on the Material Components library, so its launch theme must
        // come from the platform instead of Theme.Material3.*; otherwise the resource link fails.
        val parent = if (mode == ProjMode.COMPOSE) "android:Theme.Material.Light.NoActionBar"
        else "Theme.Material3.DayNight.NoActionBar"
        return """
            <?xml version="1.0" encoding="utf-8"?>
            <resources>
                <!-- Launch theme: no action bar because the app draws its own top bar -->
                <style name="Theme.$name" parent="$parent">
                    <item name="colorPrimary">@color/brand_primary</item>
                    <item name="colorOnPrimary">@color/brand_on_primary</item>
                </style>
            </resources>
        """.trimIndent() + "\n"
    }

    private fun colorsXml(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <resources>
            <color name="brand_primary">#2F6BFF</color>
            <color name="brand_on_primary">#FFFFFF</color>
        </resources>
    """.trimIndent() + "\n"

    private fun launcherIcon(): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <vector xmlns:android="http://schemas.android.com/apk/res/android"
            android:width="108dp"
            android:height="108dp"
            android:viewportWidth="108"
            android:viewportHeight="108">
            <path
                android:fillColor="#2F6BFF"
                android:pathData="M0,0h108v108h-108z" />
            <path
                android:fillColor="#FFFFFF"
                android:pathData="M54,26L82,82H26z" />
        </vector>
    """.trimIndent() + "\n"

    private fun xmlLayout(label: String): String = """
        <?xml version="1.0" encoding="utf-8"?>
        <androidx.constraintlayout.widget.ConstraintLayout xmlns:android="http://schemas.android.com/apk/res/android"
            xmlns:app="http://schemas.android.com/apk/res-auto"
            android:layout_width="match_parent"
            android:layout_height="match_parent">

            <TextView
                android:id="@+id/hello"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:text="@string/hello"
                android:textSize="18sp"
                app:layout_constraintBottom_toBottomOf="parent"
                app:layout_constraintEnd_toEndOf="parent"
                app:layout_constraintStart_toStartOf="parent"
                app:layout_constraintTop_toTopOf="parent" />

        </androidx.constraintlayout.widget.ConstraintLayout>
    """.trimIndent() + "\n"

    private fun javaActivity(pkg: String): String = """
        package $pkg;

        import android.os.Bundle;
        import androidx.appcompat.app.AppCompatActivity;
        import ${pkg}.databinding.ActivityMainBinding;

        // Entry activity: ViewBinding keeps the layout ids type safe, no findViewById calls.
        public class MainActivity extends AppCompatActivity {

            private ActivityMainBinding binding;

            @Override
            protected void onCreate(Bundle savedInstanceState) {
                super.onCreate(savedInstanceState);
                binding = ActivityMainBinding.inflate(getLayoutInflater());
                setContentView(binding.getRoot());
                binding.hello.setText(R.string.hello);
            }
        }
    """.trimIndent() + "\n"

    private fun kotlinActivity(pkg: String): String = """
        package $pkg

        import android.os.Bundle
        import androidx.appcompat.app.AppCompatActivity
        import ${pkg}.databinding.ActivityMainBinding

        // Entry activity: ViewBinding keeps the layout ids type safe, no findViewById calls.
        class MainActivity : AppCompatActivity() {

            private lateinit var binding: ActivityMainBinding

            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                binding = ActivityMainBinding.inflate(layoutInflater)
                setContentView(binding.root)
                binding.hello.text = getString(R.string.hello)
            }
        }
    """.trimIndent() + "\n"

    /**
     * Launcher activity shared by the native modes.
     *
     * The library is called `hello` in both the CMake and the Cargo template, so the activity is
     * identical apart from the language name shown in the comment and the JNI symbol below.
     */
    private fun nativeActivity(pkg: String, kind: String): String = """
        package $pkg

        import android.os.Bundle
        import androidx.appcompat.app.AppCompatActivity
        import ${pkg}.databinding.ActivityMainBinding

        // Entry activity: the layout comes from XML, the text from the native library.
        class MainActivity : AppCompatActivity() {

            private lateinit var binding: ActivityMainBinding

            // Implemented by the $kind module, JNI resolves it through the mangled symbol
            // ${jniSymbol(pkg)}.
            private external fun stringFromJNI(): String

            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                binding = ActivityMainBinding.inflate(layoutInflater)
                setContentView(binding.root)
                System.loadLibrary("hello")
                binding.hello.text = stringFromJNI()
            }
        }
    """.trimIndent() + "\n"

    /** CMake entry point for the C++ module, the shared library name matches System.loadLibrary. */
    private fun cppCMake(): String = """
        cmake_minimum_required(VERSION 3.22.1)

        project("hello" LANGUAGES CXX)

        # Shared library named hello so System.loadLibrary("hello") finds it.
        add_library(hello SHARED hello.cpp)

        target_compile_features(hello PRIVATE cxx_std_20)

        # liblog and libandroid are provided by the NDK sysroot.
        find_library(log-lib log)
        target_link_libraries(hello ${'$'}{log-lib} android)
    """.trimIndent() + "\n"

    /** C++ source exporting the JNI entry point the generated activity calls. */
    private fun cppSource(pkg: String): String = """
        #include <jni.h>

        #include <string>

        // JNI entry point: the name is the mangled package plus the activity method.
        extern "C" JNIEXPORT jstring JNICALL
        ${jniSymbol(pkg)}(JNIEnv *env, jobject /* this */) {
            std::string hello = "Hello from C++";
            return env->NewStringUTF(hello.c_str());
        }
    """.trimIndent() + "\n"

    /** Cargo manifest of the Rust module: a cdylib so the Android packaging step can ship it. */
    private fun rustCargo(): String = """
        [package]
        name = "hello"
        version = "0.1.0"
        edition = "2021"

        [lib]
        name = "hello"
        crate-type = ["cdylib"]

        [dependencies]
        jni = "0.21"

        [profile.release]
        lto = true
        opt-level = "z"
        panic = "abort"
        strip = true
    """.trimIndent() + "\n"

    /** Rust source exporting the same JNI entry point as the C++ template. */
    private fun rustSource(pkg: String): String = """
        // JNI bridge of the generated app: the symbol name is mangled from the package name.
        use jni::objects::JObject;
        use jni::sys::jstring;
        use jni::JNIEnv;

        #[no_mangle]
        pub extern "system" fn ${jniSymbol(pkg)}<'local>(
            env: JNIEnv<'local>,
            _this: JObject<'local>,
        ) -> jstring {
            let text = env
                .new_string("Hello from Rust")
                .expect("create the java string");
            text.into_raw()
        }
    """.trimIndent() + "\n"

    private fun composeActivity(pkg: String): String = """
        package $pkg

        import android.os.Bundle
        import androidx.activity.ComponentActivity
        import androidx.activity.compose.setContent
        import androidx.compose.foundation.layout.Arrangement
        import androidx.compose.foundation.layout.Column
        import androidx.compose.foundation.layout.fillMaxSize
        import androidx.compose.foundation.layout.padding
        import androidx.compose.material3.MaterialTheme
        import androidx.compose.material3.Surface
        import androidx.compose.material3.Text
        import androidx.compose.runtime.Composable
        import androidx.compose.ui.Alignment
        import androidx.compose.ui.Modifier
        import androidx.compose.ui.res.stringResource
        import androidx.compose.ui.tooling.preview.Preview
        import androidx.compose.ui.unit.dp
        import ${pkg}.ui.theme.AppTheme

        // Entry activity: Compose only, the whole UI lives in composables.
        class MainActivity : ComponentActivity() {

            override fun onCreate(savedInstanceState: Bundle?) {
                super.onCreate(savedInstanceState)
                setContent {
                    AppTheme {
                        Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
                            HomeScreen()
                        }
                    }
                }
            }
        }

        @Composable
        fun HomeScreen(modifier: Modifier = Modifier) {
            Column(
                modifier = modifier.fillMaxSize().padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterVertically),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(text = stringResource(R.string.hello), style = MaterialTheme.typography.headlineSmall)
            }
        }

        @Preview(showBackground = true)
        @Composable
        private fun HomePreview() {
            AppTheme { HomeScreen() }
        }
    """.trimIndent() + "\n"

    private fun composeTheme(pkg: String): String = """
        package $pkg.ui.theme

        import android.os.Build
        import androidx.compose.foundation.isSystemInDarkTheme
        import androidx.compose.material3.MaterialTheme
        import androidx.compose.material3.darkColorScheme
        import androidx.compose.material3.dynamicDarkColorScheme
        import androidx.compose.material3.dynamicLightColorScheme
        import androidx.compose.material3.lightColorScheme
        import androidx.compose.runtime.Composable
        import androidx.compose.ui.graphics.Color
        import androidx.compose.ui.platform.LocalContext

        private val LightColors = lightColorScheme(
            primary = Color(0xFF2F6BFF),
            onPrimary = Color(0xFFFFFFFF)
        )

        private val DarkColors = darkColorScheme(
            primary = Color(0xFF7AA2FF),
            onPrimary = Color(0xFF0F1115)
        )

        // Theme wrapper: dynamic colour on Android 12+, the brand palette everywhere else.
        @Composable
        fun AppTheme(
            darkTheme: Boolean = isSystemInDarkTheme(),
            dynamicColor: Boolean = true,
            content: @Composable () -> Unit
        ) {
            val colors = when {
                dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
                    val ctx = LocalContext.current
                    if (darkTheme) dynamicDarkColorScheme(ctx) else dynamicLightColorScheme(ctx)
                }
                darkTheme -> DarkColors
                else -> LightColors
            }
            MaterialTheme(colorScheme = colors, content = content)
        }
    """.trimIndent() + "\n"

    private fun unitTest(pkg: String): String = """
        package $pkg

        import org.junit.Assert.assertEquals
        import org.junit.Test

        // Local unit test: runs on the host JVM, no device needed.
        class ExampleUnitTest {

            @Test
            fun additionIsCorrect() {
                assertEquals(4, 2 + 2)
            }
        }
    """.trimIndent() + "\n"

    private fun instrumentedTest(pkg: String, mode: ProjMode): String = """
        package $pkg

        import androidx.test.ext.junit.runners.AndroidJUnit4
        import androidx.test.platform.app.InstrumentationRegistry
        import org.junit.Assert.assertEquals
        import org.junit.Test
        import org.junit.runner.RunWith

        // On device test: checks the target package really is the generated app.
        @RunWith(AndroidJUnit4::class)
        class ExampleInstrumentedTest {

            @Test
            fun useAppContext() {
                val appContext = InstrumentationRegistry.getInstrumentation().targetContext
                assertEquals("$pkg", appContext.packageName)
            }
        }
    """.trimIndent() + "\n"

    private fun javaUnitTest(pkg: String): String = """
        package $pkg;

        import static org.junit.Assert.assertEquals;

        import org.junit.Test;

        // Local unit test: runs on the host JVM, no device needed.
        public class ExampleUnitTest {

            @Test
            public void additionIsCorrect() {
                assertEquals(4, 2 + 2);
            }
        }
    """.trimIndent() + "\n"

    private fun javaInstrumentedTest(pkg: String): String = """
        package $pkg;

        import static org.junit.Assert.assertEquals;

        import androidx.test.ext.junit.runners.AndroidJUnit4;
        import androidx.test.platform.app.InstrumentationRegistry;

        import org.junit.Test;
        import org.junit.runner.RunWith;

        // On device test: checks the target package really is the generated app.
        @RunWith(AndroidJUnit4.class)
        public class ExampleInstrumentedTest {

            @Test
            public void useAppContext() {
                assertEquals("$pkg", InstrumentationRegistry.getInstrumentation().getTargetContext().getPackageName());
            }
        }
    """.trimIndent() + "\n"

    private fun readme(name: String, pkg: String, mode: ProjMode, v: ProjVersions): String = """
        # $name

        Generated by Baicodex `create_android_project`.

        | Item | Value |
        | --- | --- |
        | UI mode | ${mode.id} |
        | package | $pkg |
        | compileSdk / targetSdk | ${v.compileSdk} / ${v.targetSdk} |
        | minSdk | ${v.minSdk} |
        | AGP | ${v.agp} |
        | Kotlin | ${v.kotlin} |
        | Gradle | ${v.gradle} |
        | Compose BOM | ${v.composeBom} |

        ## Build

        The Gradle wrapper is complete: `gradlew`, `gradlew.bat` and
        `gradle/wrapper/gradle-wrapper.jar` are all part of this tree, so no `gradle wrapper`
        step is needed.

        Build inside the bundled Ubuntu proot of Baicodex (`linux_shell`), which already has the
        JDK, Gradle, CMake and the build essentials:

        ```
        ./gradlew assembleDebug
        ```

        Do not install a toolchain in Termux.

        ## Modes

        - `java` : Java sources with XML layouts and ViewBinding
        - `kotlin` : Kotlin sources with XML layouts and ViewBinding
        - `compose` : Kotlin with Jetpack Compose, no layout XML
        - `cpp` : Kotlin UI with an NDK C++ module built through CMake
        - `rust` : Kotlin UI with a Rust cdylib module built through cargo-ndk
    """.trimIndent() + "\n"
}