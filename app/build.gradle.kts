plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// When built on GitHub Actions, the app automatically reads online themes
// from this same repository (catalog/catalog.json). The repo must be public.
val githubRepo: String = System.getenv("GITHUB_REPOSITORY") ?: ""
val githubBranch: String = System.getenv("GITHUB_REF_NAME") ?: "main"
val catalogUrl: String =
    if (githubRepo.isNotBlank()) "https://raw.githubusercontent.com/$githubRepo/$githubBranch/catalog/catalog.json"
    else ""

android {
    namespace = "com.lumivo.themes"
    compileSdk = 35

    defaultConfig {
        // The permanent ID on the Play Store. Change it BEFORE your first Play Store upload if you rename the app.
        applicationId = "com.lumivo.themes"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        buildConfigField("String", "CATALOG_URL", "\"$catalogUrl\"")
    }

    signingConfigs {
        // Fixed debug key so each new test APK installs over the previous one.
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
}
