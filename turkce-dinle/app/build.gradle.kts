import com.android.build.api.dsl.VariantDimension
import java.util.Properties
import java.util.zip.ZipFile

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// İmza anahtarı depoya konmaz. keystore.properties yoksa debug imzası kullanılır.
val signing = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}

/** Telefona inecek konuşma tanıma dosyaları. [files]: "ad|boyut|sha256" satırları. */
fun VariantDimension.speechModel(url: String, files: String) {
    buildConfigField("String", "MODEL_BASE", "\"$url\"")
    buildConfigField("String", "MODEL_PARTS", "\"${files.trimIndent().replace("\n", "\\n")}\"")
}

android {
    namespace = "com.turkcedinle"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.turkcedinle"
        minSdk = 29 // Başka uygulamanın sesini almak Android 10 ile geldi.
        targetSdk = 36
        versionCode = 2
        versionName = "2.0"
    }

    signingConfigs {
        if (signing.containsKey("storeFile")) {
            create("release") {
                storeFile = file(signing.getProperty("storeFile"))
                storePassword = signing.getProperty("storePassword")
                keyAlias = signing.getProperty("keyAlias")
                keyPassword = signing.getProperty("keyPassword")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
            ndk.abiFilters += "arm64-v8a"
            // Nemotron 3.5 ASR (NVIDIA, OpenMDW-1.1): 35 dil, sesi 0,56 saniyelik adımlarla yazıya çevirir.
            speechModel(
                "https://huggingface.co/csukuangfj2/sherpa-onnx-nemotron-3.5-asr-streaming-0.6b-560ms-int8-2026-06-11" +
                    "/resolve/ab43d895f5985b1bbab8b6eac8607fcdc05343f3",
                """
                tokens.txt|131440|729cc103155bafa785f9cd45746cd41cabe97eab7182fc04d594129587958f8a
                joiner.int8.onnx|9504438|4101c7c679a0bc30483794b27a059e34e79232aa2068d78d51231a22c8b0d7ce
                decoder.int8.onnx|14978075|19f9c98fc6d0a2c33a65a43b36fdb2e914c26c0aa9764be3aebc502a1e982fb0
                encoder.int8.onnx|657601403|012e9321373af99021415e0b0eb3ec827b4be3153be6f30d9b448fe65e896e68
                """,
            )
        }
        // Emülatörde uçtan uca deneme için: küçük bir İngilizce model bilgisayardan iner
        // (adb reverse tcp:8766 tcp:8766). Dağıtılan sürümle aynı küçültmeden geçer.
        create("mock") {
            initWith(getByName("release"))
            applicationIdSuffix = ".mock"
            signingConfig = signingConfigs.getByName("debug")
            matchingFallbacks += "release"
            ndk.abiFilters.clear()
            ndk.abiFilters += "x86_64"
            speechModel(
                "http://127.0.0.1:8766",
                """
                tokens.txt|6310|396dbeb5f4858875690716084f54e90d339679d0ba3e6b5b584f3d7589254d2d
                joiner.int8.onnx|336817|d406f616736350e2a7df3e39398b78eb2fc1a2ca6973a19d3853fa3227e25b52
                decoder.int8.onnx|617488|455ba38466fce8d5a57e7db68a323b684079ca4d9e1dd93a740d9b2429aae3b1
                encoder.int8.onnx|70092599|d4881c57449d581e0770fd53fa66c2fdc6cd167d92ece7c715e603defc96d9d4
                """,
            )
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions.unitTests {
        isReturnDefaultValues = true
        // LagTest için: sherpa-onnx'in bilgisayarda çalışan kitaplığının klasörü.
        all { test -> System.getenv("SHERPA")?.let { test.jvmArgs("-Djava.library.path=$it") } }
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
        // Uygulama yalnızca Kotlin arayüzünü kullanıyor.
        jniLibs.excludes += listOf("**/libsherpa-onnx-c-api.so", "**/libsherpa-onnx-cxx-api.so")
        jniLibs.useLegacyPackaging = true // Dağıtılan dosya yarı yarıya küçülür.
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
    }
}

/**
 * Çeviri modelini çalıştıran motor (ONNX Runtime) sherpa-onnx ile birlikte zaten geliyor,
 * ama Java'dan kullanılmasını sağlayan küçük köprü gelmiyor. Bu görev köprüyü Microsoft'un
 * paketinden alır. İki tarafın sürümü 1.28.2 ve 1.28.0; arayüzleri aynıdır fakat Android,
 * köprüde yazan sürüm adı motorunkiyle birebir aynı olmazsa yüklemez. O ad burada eşitlenir.
 */
abstract class EngineBridge : DefaultTask() {
    @get:InputFiles
    abstract val archive: ConfigurableFileCollection

    @get:OutputFile
    abstract val classes: RegularFileProperty

    @get:OutputDirectory
    abstract val libraries: DirectoryProperty

    @TaskAction
    fun extract() = ZipFile(archive.singleFile).use { zip ->
        fun read(name: String) = zip.getInputStream(zip.getEntry(name)).use { it.readBytes() }
        classes.get().asFile.writeBytes(read("classes.jar"))
        for (abi in listOf("arm64-v8a", "x86_64")) {
            val target = libraries.get().file("$abi/$BRIDGE").asFile
            target.parentFile.mkdirs()
            target.writeBytes(
                read("jni/$abi/$BRIDGE")
                    .replaced("$FROM\u0000".toByteArray(), "$TO\u0000".toByteArray())
                    .replaced(elfHash(FROM), elfHash(TO)),
            )
        }
    }

    private fun ByteArray.replaced(old: ByteArray, new: ByteArray): ByteArray {
        val places = (0..size - old.size).filter { at -> old.indices.all { this[at + it] == old[it] } }
        check(places.size == 1) { "köprüde beklenen yer bulunamadı: $places" }
        return copyOf().also { new.copyInto(it, places.single()) }
    }

    /** Kitaplıkların sürüm adları için kullandığı özet. */
    private fun elfHash(name: String): ByteArray {
        var hash = 0L
        for (c in name) {
            hash = (hash shl 4) + c.code
            val high = hash and 0xF0000000
            hash = (hash xor (high shr 24)) and high.inv() and 0xFFFFFFFF
        }
        return ByteArray(4) { (hash shr (8 * it)).toByte() }
    }

    private companion object {
        const val BRIDGE = "libonnxruntime4j_jni.so"
        const val FROM = "VERS_1.28.0"
        const val TO = "VERS_1.28.2"
    }
}

val engineArchive: Configuration by configurations.creating
val engineBridge = tasks.register<EngineBridge>("engineBridge") {
    archive.from(engineArchive)
    classes = layout.buildDirectory.file("engineBridge/classes.jar")
    libraries = layout.buildDirectory.dir("engineBridge/jni")
}
androidComponents.onVariants { it.sources.jniLibs?.addGeneratedSourceDirectory(engineBridge, EngineBridge::libraries) }

dependencies {
    implementation(platform("androidx.compose:compose-bom:2025.12.01"))
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.12.2")
    implementation("androidx.core:core-ktx:1.17.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.10.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.google.mlkit:language-id:17.0.6")
    implementation("com.k2fsa:sherpa-onnx:2.0.4@aar")
    implementation(files(engineBridge.flatMap { it.classes }))
    engineArchive("com.microsoft.onnxruntime:onnxruntime-android:1.28.0@aar")

    testImplementation("junit:junit:4.13.2")
    testImplementation("com.microsoft.onnxruntime:onnxruntime:1.28.0")
    testImplementation("org.json:json:20240303")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
}
