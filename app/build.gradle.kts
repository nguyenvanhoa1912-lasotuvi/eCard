plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "vn.ecard.app"
    compileSdk = 36

    defaultConfig {
        // Mã định danh riêng – không trùng với các app khác đã cài
        applicationId = "vn.nguyenvanhoa.ecard"
        minSdk = 29
        targetSdk = 36  // Google Play bắt buộc API 36 từ 31/8/2026
        versionCode = (System.getenv("GITHUB_RUN_NUMBER") ?: "1").toInt()
        versionName = "1.0." + (System.getenv("GITHUB_RUN_NUMBER") ?: "0")

        // AdMob – App ID thật; đơn vị quảng cáo mặc định là ID THỬ NGHIỆM của Google
        manifestPlaceholders["admobAppId"] = "ca-app-pub-6775844569216671~2646507228"
        buildConfigField("String", "AD_BANNER", "\"ca-app-pub-3940256099942544/9214589741\"")
        buildConfigField("String", "AD_INTERSTITIAL", "\"ca-app-pub-3940256099942544/1033173712\"")
    }

    // Khoá ký cố định: mọi bản build cùng chữ ký -> cài đè được, không mất dữ liệu
    signingConfigs {
        create("fixed") {
            storeFile = file("signing/ecard.jks")
            storePassword = "ecard2b33b0d4319f"
            keyAlias = "ecard"
            keyPassword = "ecard2b33b0d4319f"
        }
        // Khoá TẢI LÊN Google Play: lấy từ GitHub Secrets, không lưu trong repo
        val uploadPath = System.getenv("ANDROID_KEYSTORE_PATH")
        if (System.getenv("SIGN_WITH_UPLOAD") == "1" && uploadPath != null) {
            create("upload") {
                storeFile = file(uploadPath)
                storePassword = System.getenv("ANDROID_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("ANDROID_KEY_ALIAS")
                keyPassword = System.getenv("ANDROID_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        debug {
            manifestPlaceholders["appLabel"] = "@string/app_name"
            signingConfig = signingConfigs.getByName("fixed")
        }
        // Bản cài tay từ GitHub: app riêng, cài song song với bản Google Play
        create("github") {
            initWith(getByName("release"))
            applicationIdSuffix = ".github"
            versionNameSuffix = "-github"
            signingConfig = signingConfigs.getByName("fixed")
            manifestPlaceholders["appLabel"] = "eCard (GitHub)"
            // Bản cài tay luôn dùng quảng cáo thử nghiệm
            buildConfigField("String", "AD_BANNER", "\"ca-app-pub-3940256099942544/9214589741\"")
            buildConfigField("String", "AD_INTERSTITIAL", "\"ca-app-pub-3940256099942544/1033173712\"")
            matchingFallbacks += listOf("release")
        }
        release {
            manifestPlaceholders["appLabel"] = "@string/app_name"
            // Đơn vị quảng cáo THẬT cho bản Google Play
            buildConfigField("String", "AD_BANNER", "\"ca-app-pub-6775844569216671/9691648915\"")
            buildConfigField("String", "AD_INTERSTITIAL", "\"ca-app-pub-6775844569216671/5234684109\"")
            // APK cài tay: khoá cố định; AAB cho Google Play: khoá tải lên
            signingConfig = signingConfigs.findByName("upload") ?: signingConfigs.getByName("fixed")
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
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")

    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    debugImplementation("androidx.compose.ui:ui-tooling")

    implementation("androidx.work:work-runtime-ktx:2.10.0")
    implementation("com.google.android.gms:play-services-ads:23.6.0")
    // SDK quảng cáo kéo theo androidx.fragment 1.1.0 (lỗi thời) — ép dùng bản mới
    implementation("androidx.fragment:fragment-ktx:1.8.5")
    implementation("com.google.android.ump:user-messaging-platform:3.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.robolectric:robolectric:4.14.1")
    testImplementation("androidx.test:core:1.6.1")
}
