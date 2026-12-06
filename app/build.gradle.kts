import java.util.Properties
import com.android.build.api.instrumentation.FramesComputationMode
import com.android.build.api.instrumentation.InstrumentationScope

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}

// Встроенные ключи Telegram API: вход начинается сразу, без запроса api_id/api_hash.
// local.properties может переопределить их своими значениями (0 и пустая строка = использовать встроенные).
val builtInTgApiId = 39064697
val builtInTgApiHash = "d0e40a4d238397c49009df23bdb8bba0"
val configuredTgApiId = localProps.getProperty("TG_API_ID")?.trim()?.toIntOrNull()?.takeIf { it > 0 } ?: builtInTgApiId
val configuredTgApiHash = localProps.getProperty("TG_API_HASH")?.trim()?.takeIf { it.isNotEmpty() } ?: builtInTgApiHash

/** Подпись release: значения берутся из окружения или keystore.properties, не из git. */
val keystoreProps = Properties().apply {
    val f = rootProject.file("keystore.properties")
    if (f.exists()) {
        f.inputStream().use { load(it) }
    }
}

/** Release-подпись: значения только из окружения или keystore.properties (не из git). */
fun secret(env: String, key: String): String? =
    System.getenv(env)?.trim()?.takeIf { it.isNotEmpty() }
        ?: keystoreProps.getProperty(key)?.trim()?.takeIf { it.isNotEmpty() }

// KS_* — старые ключи из local.properties; поддержаны, чтобы существующие сборки не сломались.
val releaseStorePass = secret("MATERIALGRAM_KEYSTORE_PASSWORD", "storePassword")
    ?: localProps.getProperty("KS_PASS")?.trim()?.takeIf { it.isNotEmpty() }
val releaseKeyPass = secret("MATERIALGRAM_KEY_PASSWORD", "keyPassword")
    ?: localProps.getProperty("KS_PASS")?.trim()?.takeIf { it.isNotEmpty() }
    ?: releaseStorePass
val releaseAlias = secret("MATERIALGRAM_KEY_ALIAS", "keyAlias")
    ?: localProps.getProperty("KS_ALIAS")?.trim()?.takeIf { it.isNotEmpty() }
    ?: "materialgram"
val releaseStoreName = secret("MATERIALGRAM_KEYSTORE_FILE", "storeFile")
    ?: localProps.getProperty("KS_FILE")?.trim()?.takeIf { it.isNotEmpty() }
val releaseStoreFile = releaseStoreName?.let { rootProject.file(it) }?.takeIf { it.exists() }
val releaseSigningReady = releaseStorePass != null && releaseKeyPass != null && releaseStoreFile != null

androidComponents {
    onVariants { variant ->
        // Правим байткод tdl-coroutines (см. buildSrc/TdJsonPatchFactory.kt и TdJsonFix.kt).
        variant.instrumentation.transformClassesWith(TdJsonPatchFactory::class.java, InstrumentationScope.ALL) { }
        variant.instrumentation.setAsmFramesComputationMode(FramesComputationMode.COPY_FRAMES)
    }
}

android {
    namespace = "app.materialgram"
    // API 37 — стабильный Android 17; targetSdk 36. Material3 1.5.0-beta01 требует compileSdk 37.
    compileSdk = 37

    defaultConfig {
        applicationId = "app.materialgram"
        minSdk = 29
        targetSdk = 36

        // Суффикс версии: -b — бета, -r — релиз.
        val appVersion = "1.5.13-r"
        versionCode = 58
        versionName = appVersion
        buildConfigField("String", "RELEASE_TYPE", "\"${if (appVersion.endsWith("-r")) "release" else "beta"}\"")

        buildConfigField("int", "TG_API_ID", configuredTgApiId.toString())
        buildConfigField("String", "TG_API_HASH", "\"$configuredTgApiHash\"")

        ndk {
            abiFilters += listOf("arm64-v8a", "armeabi-v7a")
        }

        fun prop(name: String): String? = localProps.getProperty(name)?.trim()?.takeIf { it.isNotEmpty() }

        // Облачная модель NVIDIA (OpenAI-совместимый API). Ключ зашит в код как значение по умолчанию;
        // local.properties или переменная окружения NVIDIA_API_KEY переопределяют его.
        val cloudBase = (prop("AI_CLOUD_BASE_URL") ?: "https://integrate.api.nvidia.com/v1").trimEnd('/')
        val cloudModel = prop("AI_CLOUD_MODEL") ?: "nvidia/nemotron-3-ultra-550b-a55b"
        val cloudKey = prop("NVIDIA_API_KEY")
            ?: System.getenv("NVIDIA_API_KEY")?.trim()?.takeIf { it.isNotEmpty() }
            ?: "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"
        buildConfigField("String", "AI_CLOUD_BASE_URL", "\"$cloudBase\"")
        buildConfigField("String", "AI_CLOUD_MODEL", "\"$cloudModel\"")
        buildConfigField("String", "AI_CLOUD_API_KEY", "\"$cloudKey\"")

        buildConfigField(
            "String",
            "GOOGLE_FONTS_API_KEY",
            "\"${localProps.getProperty("GOOGLE_FONTS_API_KEY") ?: ""}\""
        )
    }

    signingConfigs {
        create("release") {
            // Конфиг заполняется только при полном наборе секретов; иначе release-задачи
            // останавливает проверка taskGraph ниже, а не выпускается неподписанный APK.
            if (releaseSigningReady) {
                storeFile = releaseStoreFile
                storePassword = releaseStorePass
                keyAlias = releaseAlias
                keyPassword = releaseKeyPass
            }
        }
    }

    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")

            isMinifyEnabled = true
            isShrinkResources = true

            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(
            org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17
        )
        optIn.add("androidx.compose.material3.ExperimentalMaterial3ExpressiveApi")
    }
}

dependencies {
    // Нативный код (плагины, tgcalls/libmaterialgram_voip) вынесен в модуль :cpp
    implementation(project(":plugin-host"))
    implementation(project(":voip"))
    implementation(project(":navbar"))
    implementation(project(":ota"))
    implementation("androidx.work:work-runtime-ktx:2.10.0")
    // JNA: вызов libtgwsproxy.so (встроенный обход блокировок)
    implementation("net.java.dev.jna:jna:5.14.0@aar")

    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.process)

    implementation(libs.androidx.navigation.compose)

    implementation(libs.kotlinx.coroutines.android)

    // Compose BOM 2025.09.00 (Compose 1.9.x), версия задаётся в libs.versions.toml
    implementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation("androidx.compose.ui:ui-text-google-fonts")

    implementation(libs.androidx.compose.material3)

    debugImplementation(libs.androidx.compose.ui.tooling)

    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.video)
    implementation(libs.androidx.camera.view)
    implementation(libs.androidx.media3.transformer)
    implementation(libs.androidx.media3.common)
    // Плеер раздела «Музыка»: MP3, AAC/M4A, FLAC, OGG/OPUS, WAV, MKA и др.
    implementation(libs.androidx.media3.exoplayer)
    implementation(libs.zxing.core)
    implementation(libs.androidx.webkit)

    implementation(libs.tdl.coroutines)

    implementation("com.airbnb.android:lottie-compose:6.6.7")

    implementation("androidx.graphics:graphics-shapes:1.1.0")

    // JVM-тесты чистой логики (OTA-версии, сканер плагинов, ключи сообщений).
    testImplementation("junit:junit:4.13.2")
}
// Видео-рендерер из Telegram (org.webrtc.TextureViewRenderer) тянет их UI-классы LiteMode и VoIPService.
// Видеозвонков в MaterialGram нет, поэтому файл не компилируем; сам исходник остаётся на месте и переживает повторное копирование.
tasks.withType<JavaCompile>().configureEach {
    exclude("org/webrtc/TextureViewRenderer.java")
}

// Fail-closed: релизная сборка без keystore не должна тихо выпускать неподписанный APK,
// который потом нельзя установить поверх предыдущей версии.
gradle.taskGraph.whenReady {
    val releaseRequested = allTasks.any { task ->
        task.project == project && (
            task.name == "assembleRelease" ||
                task.name == "bundleRelease" ||
                task.name.startsWith("packageRelease") ||
                task.name.startsWith("signingConfigWriterRelease")
            )
    }
    if (releaseRequested && !releaseSigningReady) {
        throw GradleException(
            "Release-подпись не настроена. Задайте storeFile/storePassword/keyAlias/keyPassword " +
                "в keystore.properties или переменные MATERIALGRAM_KEYSTORE_FILE, MATERIALGRAM_KEYSTORE_PASSWORD, " +
                "MATERIALGRAM_KEY_ALIAS, MATERIALGRAM_KEY_PASSWORD."
        )
    }
}
