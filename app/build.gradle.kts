plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.billiards"
    compileSdk = 34
    buildFeatures { aidl = true }

    defaultConfig {
        applicationId = "com.billiards.game"
        minSdk = 26
        ndk { abiFilters += listOf("arm64-v8a", "armeabi-v7a") }
        targetSdk = 34
        versionCode = 81
        versionName = "1.62.0"
    }

    // کلید ثابت: باعث می‌شود نسخه‌های جدید روی نسخه قبلی نصب شوند (بدون حذف برنامه)
    signingConfigs {
        getByName("debug") {
            // در GitHub Actions کلید خصوصی از Secrets خوانده می‌شود
            val pass = System.getenv("KS_PASSWORD")
            val private = !pass.isNullOrEmpty() && file("private.keystore").exists()
            storeFile = file(if (private) "private.keystore" else "debug.keystore")
            storePassword = if (private) pass else "android"
            keyAlias = if (private) "billiards" else "androiddebugkey"
            keyPassword = if (private) pass else "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("debug")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("io.github.webrtc-sdk:android:125.6422.06.1")
    implementation("com.github.cafebazaar.Poolakey:poolakey:2.2.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("androidx.credentials:credentials:1.3.0")
    implementation("androidx.credentials:credentials-play-services-auth:1.3.0")
    implementation("com.google.android.libraries.identity.googleid:googleid:1.1.1")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.journeyapps:zxing-android-embedded:4.3.0")
    implementation("com.google.zxing:core:3.5.3")
}
