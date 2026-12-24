import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

// Credential ký release đọc từ keystore.properties (BỊ GITIGNORE) hoặc biến môi trường.
// KHÔNG BAO GIỜ đưa keystore hay mật khẩu vào repo.
// Xem hướng dẫn tạo keystore trong CLAUDE.md, mục "Ký release".
val keystorePropsFile = rootProject.file("keystore.properties")
val keystoreProps = Properties().apply {
    if (keystorePropsFile.exists()) keystorePropsFile.inputStream().use { load(it) }
}
fun signingValue(key: String, env: String): String? =
    (keystoreProps.getProperty(key) ?: System.getenv(env))?.takeIf { it.isNotBlank() }

val releaseStorePath = signingValue("storeFile", "SATOWN_STORE_FILE")
val hasReleaseSigning = releaseStorePath != null && rootProject.file(releaseStorePath).exists()

// Mã commit + cờ "-dirty" nhúng vào BuildConfig để biết máy đang chạy bản nào. versionName gắn cứng
// 1.0.0 nên mọi bản debug trông y hệt nhau — không phân biệt được bản vừa cài với bản cũ, hay bản
// build từ nhánh khác. Không có git (CI tải zip) thì rơi về "nogit", không làm hỏng build.
fun gitOutput(vararg args: String): String? = runCatching {
    val p = ProcessBuilder(listOf("git") + args).directory(rootDir).redirectErrorStream(true).start()
    val out = p.inputStream.bufferedReader().readText().trim()
    if (p.waitFor() == 0) out else null
}.getOrNull()

val gitSha: String = gitOutput("rev-parse", "--short", "HEAD") ?: "nogit"
val gitDirty: Boolean = !gitOutput("status", "--porcelain").isNullOrBlank()

android {
    namespace = "io.satown.tv"
    compileSdk = 35

    defaultConfig {
        minSdk = 26
        targetSdk = 35
        versionCode = 106
        versionName = "1.0.6"
        buildConfigField("String", "GIT_SHA", "\"$gitSha\"")
        buildConfigField("boolean", "GIT_DIRTY", gitDirty.toString())
    }

    flavorDimensions += "platform"
    productFlavors {
        create("tv") {
            dimension = "platform"
            applicationId = "io.satown.tv"
        }
        create("mobile") {
            dimension = "platform"
            applicationId = "io.satown.mobile"
        }
    }

    signingConfigs {
        if (hasReleaseSigning) {
            create("release") {
                storeFile = rootProject.file(releaseStorePath!!)
                storePassword = signingValue("storePassword", "SATOWN_STORE_PASSWORD")
                keyAlias = signingValue("keyAlias", "SATOWN_KEY_ALIAS")
                keyPassword = signingValue("keyPassword", "SATOWN_KEY_PASSWORD")
                // v2 + v3. v3 cho phép XOAY KEY sau này (Android 9+) — nếu keystore lộ hoặc
                // cần đổi, vẫn cập nhật được cho người dùng cũ thay vì buộc họ gỡ cài lại.
                // Bật sẵn từ đầu vì không thể thêm hồi tố: bản đã phát hành ký scheme nào thì
                // chuỗi tin cậy neo vào scheme đó.
                // v1 (JAR signing) KHÔNG cần: chỉ dành cho Android < 7.0, mà minSdk ở đây là 26.
                // v4 KHÔNG bật: chỉ phục vụ adb install --incremental, sinh thêm file .idsig.
                enableV2Signing = true
                enableV3Signing = true
            }
        }
    }

    buildTypes {
        release {
            // R8: thu gọn + obfuscate — khó reverse-engineer, loại code chết
            isMinifyEnabled = true
            isShrinkResources = true
            // Thư viện FFmpeg có 4 ABI (~1,4MB mỗi loại); thiết bị thật chỉ cần ARM.
            ndk { abiFilters += listOf("armeabi-v7a", "arm64-v8a") }
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
            // KHÔNG rơi về debug key khi thiếu keystore. Trước đây dòng này là
            // `signingConfigs.getByName("debug")`, nghĩa là mọi bản release đều mang debug key
            // mà không ai nhận ra — APK trông như đã ký hợp lệ nhưng KHÔNG phân phối được và
            // ai cũng ký lại được. Giờ thiếu keystore thì APK ra UNSIGNED: cài vào là báo lỗi
            // ngay, không thể lỡ tay phát hành.
            signingConfig = if (hasReleaseSigning) signingConfigs.getByName("release") else null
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
        buildConfig = true // cần BuildConfig.DEBUG để tắt HTTP logging ở release
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.activity.compose)

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.graphics)
    implementation(libs.compose.foundation)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    "tvImplementation"(libs.androidx.tv.material)
    "mobileImplementation"(libs.compose.material3)
    "mobileImplementation"(libs.compose.material.icons)
    "mobileImplementation"(libs.haze)
    implementation(libs.coil.compose)

    implementation(libs.retrofit.core)
    implementation(libs.okhttp.logging)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.retrofit.kotlinx.serialization)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    implementation(libs.media3.exoplayer)
    // Giải mã AC3/E-AC3/DTS/TrueHD bằng phần mềm (GPL-3.0 → mã nguồn phải công khai kèm APK)
    implementation(libs.media3.ffmpeg.decoder)
    implementation(libs.media3.ui)
    implementation(libs.media3.exoplayer.hls)
    implementation(libs.media3.datasource.okhttp)
    // MediaSession: điều khiển từ màn khoá + notification + nút tai nghe.
    // CHỈ mobile — TV không có màn khoá/notification shade theo nghĩa này.
    "mobileImplementation"(libs.media3.session)

    // Unit test chạy trên JVM (app/src/test) — không cần thiết bị/emulator.
    // Chỉ test các hàm THUẦN: canDirectPlay, defaultSubtitleIndexFor, nextFallbackUrl, parseSrt…
    testImplementation(libs.junit)
}
