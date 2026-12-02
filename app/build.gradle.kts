import java.util.Properties
import java.io.File

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.stringfog)
    alias(libs.plugins.ksp)
    alias(libs.plugins.kotlin.serialization)
}

apply(from = rootProject.file("gradle/seeds.gradle.kts"))

@Suppress("UNCHECKED_CAST")
val seed = rootProject.extra["seedFn"] as (String, String) -> String

@Suppress("UNCHECKED_CAST")
val SEEDS = rootProject.extra["seedIndex"] as List<List<String>>

@Suppress("UNCHECKED_CAST")
val seedLiteral = rootProject.extra["seedLiteralFn"] as (String, String) -> String

val baiStringFogKey: String = seed("stringfog.key", "bai-stringfog-placeholder-key")

val baiAesSeed: String? = seed("baicodex.aes.key", "").takeIf { s ->
    s.isNotBlank() && s.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
}

val baiHost: String = seed("baicodex.host", "").trimEnd('/').takeIf { it.startsWith("http") } ?: ""

val baiBkKey: String = seed("baicodex.backup.key", "").takeIf { s ->
    s.isNotBlank() && s.all { it.isLetterOrDigit() || it == '.' || it == '_' || it == '-' }
} ?: "baicodex-backup-placeholder"

val miotClientId: String = seed("miot.client.id", "").takeIf { s -> s.length in 6..32 && s.all { it.isDigit() } } ?: ""

val miotRedirect: String = seed("miot.redirect", "").takeIf { s -> s.startsWith("http://") || s.startsWith("https://") } ?: ""

val miotRegion: String = seed("miot.region", "cn").takeIf { s ->
    s.isNotEmpty() && s.length <= 10 && s.all { it.isLowerCase() || it.isDigit() }
} ?: "cn"

val uniPack: Boolean = project.hasProperty("universal")

android {

    androidResources {
        ignoreAssetsPattern = "rootfs.tgz:sherpa"
        localeFilters += listOf("zh", "en", "fr", "ja", "zh-rTW")
    }
    namespace = "b.ai"
    compileSdk = 37
    compileSdkMinor = 0
    ndkVersion = "28.2.13676358"

    defaultConfig {
        applicationId = "b.ai"
        minSdk = 24
        targetSdk = 37
        versionCode = 81
        versionName = "3.0.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "BAI_HOST", "\"$baiHost\"")
        buildConfigField("String", "BAI_BK_KEY", "\"$baiBkKey\"")
        buildConfigField("String", "MIOT_CLIENT_ID", "\"$miotClientId\"")
        buildConfigField("String", "MIOT_REDIRECT", "\"$miotRedirect\"")
        buildConfigField("String", "MIOT_REGION", "\"$miotRegion\"")
        SEEDS.forEach { row -> buildConfigField("String", row[0], seedLiteral(row[1], "")) }
        externalNativeBuild {
            cmake {
                arguments.add("-DCMAKE_SUPPRESS_REGENERATION=ON")
                if (baiAesSeed != null) arguments.add("-DBAI_KEY_HEX=$baiAesSeed")
            }
        } //cmake
        if (uniPack) {
            ndk { abiFilters.addAll(listOf("arm64-v8a", "armeabi-v7a")) }
        }
    }

    splits {
        abi {
            isEnable = !uniPack
            reset()
            include("arm64-v8a", "armeabi-v7a")
            isUniversalApk = !uniPack
        }
    }

    externalNativeBuild {
        cmake {
            path = file("src/main/cpp/CMakeLists.txt")
        }
    }

    sourceSets {
        getByName("main") {
            //Eta 全量源码（包名 b.ai.eta）：放在独立目录，删掉这个 srcDir 即可整体下线
            java.srcDirs("src/main/java", "src/main/kotlin")
        } //main
    } //sourceSets

    buildFeatures {
        compose = true
        buildConfig = true
    }
    lint {
        checkReleaseBuilds = false
        abortOnError = false
    } //关 lintVital

    val signProps: Properties = Properties().also { p ->
        val f = rootProject.file("local.properties")
        if (f.exists()) f.inputStream().use { p.load(it) }
    } //签名
    val signStore: File? = signProps.getProperty("bai.sign.store")?.trim()
        ?.takeIf { it.isNotEmpty() }?.let { file(it) }?.takeIf { it.isFile } //keystore
    signingConfigs {
        if (signStore != null) {
            create("release") {
                storeFile = signStore
                storePassword = signProps.getProperty("bai.sign.storePass")
                keyAlias = signProps.getProperty("bai.sign.alias")
                keyPassword = signProps.getProperty("bai.sign.keyPass")
            }
        }
    } //签名配置
    buildTypes {
        release {
            signingConfig = signingConfigs.findByName("release")
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            isMinifyEnabled = false
            signingConfig = signingConfigs.findByName("release")
        }
    } //releaseR8
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
            excludes += "**/libOpenCL.so"
        }
    }
    kotlin {
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.fromTarget("21"))
        }
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation(libs.androidx.material3)
    implementation(libs.androidx.material.icons.core)
    implementation(libs.shizuku.api)
    implementation(libs.shizuku.provider)
    implementation(libs.kyant.backdrop)
    implementation(libs.pangu.stringfog)
    implementation(libs.jlatexmath.android)
    implementation(libs.miuix.ui)
    implementation(libs.miuix.blur)
    implementation(libs.miuix.glass)
    implementation(libs.miuix.glass.icons)
    implementation(libs.miuix.material)
    implementation(libs.dexkit)
    implementation(libs.androidx.navigationevent)
    implementation(libs.hidden.api.bypass)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.miuix.nav)
    implementation(libs.miuix.preference)
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.intellij.markdown)
    implementation(libs.ratex.android)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)  
    implementation(libs.jsoup)
    implementation(libs.commons.compress)
    implementation(libs.xz)
    implementation(libs.androidsvg)
    implementation(libs.nimbus.jose.jwt)
    implementation(libs.okhttp)
    implementation(libs.okhttp.sse)
    implementation(libs.datastore.preferences)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    ksp(libs.room.compiler)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
stringfog {
    enabled.set(true)
    algorithm.set("aes")
    key.set(baiStringFogKey)
    minLength.set(1)
    randomKeyPerString.set(true)
    randomKeyLength.set(16)
}

val copyAbiApks by tasks.registering(Copy::class) {
    dependsOn("assembleRelease")
    from(layout.buildDirectory.dir("outputs/apk/release")) {
        include("app-arm64-v8a-release.apk", "app-armeabi-v7a-release.apk")
        rename { n ->
            if (n.startsWith("app-arm64-v8a")) "app-release-v8a.apk" else "app-release-v7a.apk"
        }
    }
    into(layout.buildDirectory.dir("outputs/apk/abi"))
} //分包产物改名