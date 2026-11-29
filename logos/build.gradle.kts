plugins {
    id("com.android.application")
}

// "KHome Loghi": the official logos of the devices plugged into a TV, for KHome's input tiles (DeviceLogos in
// the app). Never on Google Play: the logos are their owners' trademarks (KHome's CLAUDE.md, "Loghi dei
// dispositivi"). No code, only pictures: logos/art/ → scripts/logos/make_logo_pack.py → logos/drawables/drawable/.
android {
    namespace = "com.kiptv.home.logos"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kiptv.home.logos"
        minSdk = 26
        targetSdk = 35
        // khome.logosVersion (gradle.properties), raised with every new or changed logo: Khome draws its input tiles
        // again when it changes. The site APK carries the same pictures inside (app, build type "site").
        val logosVersion = (project.findProperty("khome.logosVersion") as String).toInt()
        versionCode = logosVersion
        versionName = "1.$logosVersion"
    }

    buildTypes {
        release {
            // Pictures only: nothing to shrink, and KHome asks for them by name (nothing here refers to them).
            isMinifyEnabled = false
            isShrinkResources = false
            // KHome accepts it only signed like itself or by KIPTV's upload key (DeviceLogos.TRUSTED_SIGNERS).
            // Until KHome's real signing is wired: the debug key, as KHome's own release.
            signingConfig = signingConfigs.getByName("debug")
        }
    }
    // The pictures live beside, shared with the site APK (app/build.gradle.kts, build type "site").
    sourceSets.getByName("main").res.srcDirs("src/main/res", "drawables")
    lint { checkReleaseBuilds = false; abortOnError = false }
}
