plugins {
    id("com.android.application")
}

// "KHome Loghi": the official logos of the devices plugged into a TV, for KHome's input tiles (DeviceLogos in
// the app). Never on Google Play: the logos are their owners' trademarks (KHome's CLAUDE.md, "Loghi dei
// dispositivi"). No code, only pictures: logos/art/ → scripts/logos/make_logo_pack.py → res/drawable/logo_<id>.xml.
android {
    namespace = "com.kiptv.home.logos"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.kiptv.home.logos"
        minSdk = 26
        targetSdk = 35
        // Raised with every new or changed logo: KHome draws its input tiles again when it changes.
        versionCode = 1
        versionName = "1.0"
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
    lint { checkReleaseBuilds = false; abortOnError = false }
}
