import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// One number everywhere, like KIPTV: versionName "X.Y", versionCode a plain counter. The site APK and (later) the
// Play app carry the same numbers; the versionCode only goes up (scripts/site/publish.py refuses one already out).
val khomeVersionName = "1.1"
val khomeVersionCode = 4

// The official logos (logos/drawables), inside the site APK only: their version redraws the input tiles.
val logosVersion = (project.findProperty("khome.logosVersion") as String).toInt()

// KIPTV's upload key, the one that signs KIPTV's APKs outside the Play (local.properties, never in git): the site APK
// is signed with it. Missing on another machine: the site build is refused (signingConfig below).
val signing = Properties().apply {
    rootProject.file("local.properties").takeIf { it.exists() }?.inputStream()?.use { load(it) }
}

android {
    namespace = "com.kiptv.home"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kiptv.home"
        // Android 8: the first release with the home-screen rows of other apps (preview programs).
        minSdk = 26
        targetSdk = 35
        versionCode = (project.findProperty("khome.versionCode") as String?)?.toInt() ?: khomeVersionCode
        versionName = khomeVersionName
        // Site APK only (build type "site"): its own updates from kiptv.app, and the official logos inside.
        buildConfigField("boolean", "SITE", "false")
        buildConfigField("boolean", "LOGOS_BUNDLED", "false")
        buildConfigField("int", "LOGOS_VERSION", "0")
        buildConfigField("String", "UPDATE_MANIFEST_URL", "\"https://kiptv.app/khome/latest.json\"")
        buildConfigField("boolean", "UPDATE_ALLOW_HTTP", "false")
        // The Home-button service (also standby and the sleep timer) and the notifications panel. Off in the site APK:
        // Play Protect blocks a downloaded APK that declares an accessibility service or a notification listener.
        buildConfigField("boolean", "HOME_SERVICE", "true")
        buildConfigField("boolean", "NOTIFICATIONS", "true")
    }

    signingConfigs {
        create("upload") {
            val path = signing.getProperty("KHOME_SIGN_KEYSTORE_PATH")
            if (path != null && file(path).exists()) {
                storeFile = file(path)
                storePassword = signing.getProperty("KHOME_SIGN_KEYSTORE_PASSWORD")
                keyAlias = signing.getProperty("KHOME_SIGN_KEY_ALIAS")
                keyPassword = signing.getProperty("KHOME_SIGN_KEY_PASSWORD")
            }
        }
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
        // The APK on kiptv.app (Downloader), never on the Play: the release, optimised the same, with the official
        // logos of the devices inside (CLAUDE.md, "Loghi dei dispositivi") and its own updates (update/). Same package
        // as the Play app; signed with KIPTV's upload key. Its own manifest (src/site) adds what only it needs.
        create("site") {
            initWith(getByName("release"))
            matchingFallbacks += listOf("release")
            // `-Pkhome.siteSignDebug=true`: the debug key, to install over a development Khome on an emulator. Never
            // for a published APK (scripts/site/publish.py checks the key).
            signingConfig = signingConfigs.getByName(if (project.hasProperty("khome.siteSignDebug")) "debug" else "upload")
            buildConfigField("boolean", "LAB", "false")
            buildConfigField("boolean", "SITE", "true")
            buildConfigField("boolean", "LOGOS_BUNDLED", "true")
            buildConfigField("int", "LOGOS_VERSION", logosVersion.toString())
            // Play Protect ("enhanced fraud protection") refuses to install a downloaded APK that declares an
            // accessibility service or a notification listener (seen on the Philips, 29/11/2026): the site APK has
            // neither (src/site removes them); the Play app keeps both.
            buildConfigField("boolean", "HOME_SERVICE", "false")
            buildConfigField("boolean", "NOTIFICATIONS", "false")
            // Trying the update on an emulator, never for a published APK (scripts/site/publish.py refuses it):
            // `-Pkhome.updateTest=http://10.0.2.2:8765/latest.json` reads the manifest from the Mac, over plain http,
            // and `-Pkhome.versionCode=N` makes the "newer" APK to offer.
            val updateTest = project.findProperty("khome.updateTest") as String?
            if (updateTest != null) {
                buildConfigField("String", "UPDATE_MANIFEST_URL", "\"$updateTest\"")
                buildConfigField("boolean", "UPDATE_ALLOW_HTTP", "true")
            }
            manifestPlaceholders["updateCleartext"] = (updateTest != null).toString()
        }
    }
    sourceSets.getByName("site").res.srcDirs("src/site/res", "../logos/drawables")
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
