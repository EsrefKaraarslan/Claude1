import java.net.URI
import java.security.MessageDigest

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.elfali.cekim"
    compileSdk {
        version = release(37) { minorApiLevel = 2 }
    }

    defaultConfig {
        applicationId = "com.elfali.cekim"
        minSdk = 28 // MediaPipe Tasks 1.x needs Android 9+
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    signingConfigs {
        // A fixed debug key kept in the repo, so a newer APK installs over an older one
        // (keeping saved sessions). It is only for sideloading this personal build.
        getByName("debug") {
            storeFile = file("debug-imza.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        getByName("debug") {
            signingConfig = signingConfigs.getByName("debug")
        }
        getByName("release") {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures { compose = true }

    androidResources { noCompress += listOf("task", "tflite") }

    // Compress code and native libraries inside the APK: the file to send and sideload is about half the size.
    packaging {
        dex { useLegacyPackaging = true }
        jniLibs { useLegacyPackaging = true }
    }

    testOptions { unitTests.isReturnDefaultValues = true }
}

dependencies {
    val camerax = "1.7.0"
    implementation("androidx.camera:camera-core:$camerax")
    implementation("androidx.camera:camera-camera2:$camerax")
    implementation("androidx.camera:camera-lifecycle:$camerax")
    implementation("androidx.camera:camera-view:$camerax")

    // Hand landmarks. LiteRT-LM is only used by MediaPipe's image embedder; leaving it out saves ~20 MB.
    implementation("com.google.mediapipe:tasks-vision:1.3.0") {
        exclude(group = "com.google.ai.edge.litertlm")
    }

    implementation(platform("androidx.compose:compose-bom:2026.12.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.13.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.11.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.11.1")
    implementation("androidx.core:core-ktx:1.19.1")
    implementation("androidx.exifinterface:exifinterface:1.4.2")
    // Avuç çizgisi ağı (assets/cizgi_modeli.tflite) için LiteRT; yalnızca klasik Interpreter API'si kullanılır.
    implementation("com.google.ai.edge.litert:litert:2.4.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.11.0")

    testImplementation("junit:junit:4.13.2")
}

// The hand landmark model (Apache 2.0, ~7.8 MB) is fetched once instead of being kept in git.
val modelFile = layout.projectDirectory.file("src/main/assets/hand_landmarker.task")
val indirElModeli = tasks.register("indirElModeli") {
    val out = modelFile.asFile
    outputs.file(out)
    onlyIf { !out.exists() }
    doLast {
        val url = "https://storage.googleapis.com/mediapipe-models/hand_landmarker/hand_landmarker/float16/1/hand_landmarker.task"
        val expected = "fbc2a30080c3c557093b5ddfc334698132eb341044ccee322ccf8bcf3607cde1"
        val bytes = URI(url).toURL().openStream().use { it.readBytes() }
        val sha = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        check(sha == expected) { "hand_landmarker.task checksum mismatch: $sha" }
        out.parentFile.mkdirs()
        out.writeBytes(bytes)
    }
}
tasks.named("preBuild") { dependsOn(indirElModeli) }
