import java.io.FileInputStream
import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
}

val generatedAssetsDir = layout.buildDirectory.dir("generated/bitkitAssets")
val generatedResDir = layout.buildDirectory.dir("generated/bitkitRes")

val syncBitKitLocales by tasks.registering(Copy::class) {
    from(rootProject.file("../src/locales")) {
        include("*.json")
    }
    into(generatedAssetsDir.map { it.dir("locales") })
}

val syncBitKitLogo by tasks.registering(Copy::class) {
    from(rootProject.file("../src/assets/icons/icon.png"))
    into(generatedResDir.map { it.dir("drawable-nodpi") })
    rename { "bitkit_logo.png" }
}

android {
    namespace = "com.bitkit.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.bitkit.app"
        minSdk = 24
        targetSdk = 35
        versionCode = 20003
        versionName = "2.0.3"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val universal = project.findProperty("universalApk")?.toString()?.toBoolean() == true
        ndk {
            if (universal) {
                abiFilters += listOf("arm64-v8a", "armeabi-v7a")
            } else {
                abiFilters += listOf("arm64-v8a")
            }
        }
    }

    sourceSets {
        getByName("main") {
            assets.srcDir(generatedAssetsDir)
            res.srcDir(generatedResDir)
        }
    }

    val localSigningPropsFile = file("${System.getProperty("user.home")}/.bitkit-sdk/bitkit-signing.properties")
    val localSigningProps = Properties().apply {
        if (localSigningPropsFile.exists()) {
            FileInputStream(localSigningPropsFile).use { load(it) }
        }
    }
    val releaseStorePath = System.getenv("BITKIT_KEYSTORE_PATH")
        ?.takeIf { it.isNotBlank() }
        ?: localSigningProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
    val releaseStorePassword = System.getenv("BITKIT_KEYSTORE_PASSWORD")
        ?.takeIf { it.isNotBlank() }
        ?: localSigningProps.getProperty("storePassword").orEmpty()
    val releaseKeyAlias = System.getenv("BITKIT_KEY_ALIAS")
        ?.takeIf { it.isNotBlank() }
        ?: localSigningProps.getProperty("keyAlias")?.takeIf { it.isNotBlank() }
        ?: "bitkit"
    val releaseKeyPassword = System.getenv("BITKIT_KEY_PASSWORD")
        ?.takeIf { it.isNotBlank() }
        ?: localSigningProps.getProperty("keyPassword").orEmpty()
    val hasReleaseKeystore = !releaseStorePath.isNullOrBlank() && file(releaseStorePath).exists()

    signingConfigs {
        create("releaseOptional") {
            if (hasReleaseKeystore) {
                storeFile = file(releaseStorePath!!)
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            isShrinkResources = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            signingConfig = if (hasReleaseKeystore) {
                signingConfigs.getByName("releaseOptional")
            } else {
                signingConfigs.getByName("debug")
            }
        }
        debug {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    packaging {
        jniLibs {
            useLegacyPackaging = true
        }
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

tasks.named("preBuild") {
    dependsOn(syncBitKitLocales, syncBitKitLogo)
}

dependencies {
    // Core Android & Lifecycle (100% Native — Zero WebView)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Jetpack Compose Material 3 (120Hz Native Rendering)
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.animation:animation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")

    // Native GPU-accelerated image thumbnails
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Coroutines & JSON Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")

    // Native ARM64 yt-dlp + FFmpeg + FFprobe + Aria2c engine
    val ytdlVersion = "0.18.1"
    implementation("io.github.junkfood02.youtubedl-android:library:$ytdlVersion")
    implementation("io.github.junkfood02.youtubedl-android:ffmpeg:$ytdlVersion")
    implementation("io.github.junkfood02.youtubedl-android:aria2c:$ytdlVersion")

    // Unit Tests
    testImplementation("junit:junit:4.13.2")
}
