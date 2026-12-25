plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.chaquo.python")
}

android {
    namespace = "app.milleniumcore"
    compileSdk = 35

    defaultConfig {
        applicationId = "app.milleniumcore"
        minSdk = 26            // Android 8.0
        targetSdk = 35
        versionCode = 19
        versionName = "0.8.0"
        ndk { abiFilters += listOf("arm64-v8a") }
    }

    // Ключ подписи в репозитории НЕ хранится: сборка берёт его из секрета GitHub KEYSTORE_PASS (ключ лежит в репозитории только в зашифрованном виде)
    // (см. .github/workflows/build.yml), поэтому репозиторий можно держать публичным.
    signingConfigs {
        create("release") {
            storeFile = rootProject.file("millenium-signing.p12")
            storeType = "pkcs12"
            storePassword = "millenium"
            keyAlias = "millenium"
            keyPassword = "millenium"
        }
    }
    buildTypes {
        release {
            signingConfig = signingConfigs.getByName("release")
            isMinifyEnabled = false
        }
        debug { signingConfig = signingConfigs.getByName("release") }
    }

    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    packaging { resources.excludes += "/META-INF/{AL2.0,LGPL2.1,DEPENDENCIES,LICENSE*,NOTICE*}" }
}

// Только библиотеки для бота. Сам код бота в APK НЕ входит: его загружают из архива или папки.
chaquopy {
    defaultConfig {
        version = "3.12"
        pip {
            install("requests")
            install("aiosqlite")
            install("pillow")
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.6")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("org.apache.commons:commons-compress:1.27.1")
}
