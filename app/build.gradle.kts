plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// One number everywhere, like KIPTV: versionName "X.Y", versionCode a plain counter.
val khomeVersionName = "0.1"
val khomeVersionCode = 1

android {
    namespace = "com.kiptv.home"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kiptv.home"
        // Android 8: the first release with the home-screen rows of other apps (preview programs).
        minSdk = 26
        targetSdk = 35
        versionCode = khomeVersionCode
        versionName = khomeVersionName
    }

    buildTypes {
        debug { applicationIdSuffix = ".dev"; versionNameSuffix = "-dev"; buildConfigField("boolean", "LAB", "false") }
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Until the real signing is wired (same keys as KIPTV): the debug key, for measuring on TVs.
            signingConfig = signingConfigs.getByName("debug")
            buildConfigField("boolean", "LAB", "false")
        }
        // Lab only: the release, optimised the same, beside it on a TV (its own package), with switches that turn
        // one effect off at a time (`am start ... --es lab "shadow,page"`): to measure what each costs on a real TV.
        create("lab") {
            initWith(getByName("release"))
            applicationIdSuffix = ".lab"
            versionNameSuffix = "-lab"
            matchingFallbacks += listOf("release")
            buildConfigField("boolean", "LAB", "true")
        }
    }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
    lint { checkReleaseBuilds = false; abortOnError = false }
}

dependencies {
    // Compose foundations only: no Material, no TV component library (see CLAUDE.md, performance rules).
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.activity:activity-compose:1.10.1")
    // Installs the baseline profile (src/main/baseline-prof.txt) on TVs that did not get the app from Play:
    // measured on the Philips, a precompiled KHome starts in 0.8-1.1 s instead of 1.1-1.5 s and uses 47 MB instead of 66.
    implementation("androidx.profileinstaller:profileinstaller:1.4.1")
}
