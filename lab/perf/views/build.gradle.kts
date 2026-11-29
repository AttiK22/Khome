plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "lab.khome.perf.views"
    compileSdk = 36
    defaultConfig { applicationId = "lab.khome.perf.views"; minSdk = 23; targetSdk = 35; versionCode = 1; versionName = "0" }
    buildTypes { release { isMinifyEnabled = true; isShrinkResources = true; signingConfig = signingConfigs.getByName("debug")
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "../proguard.pro") } }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false; abortOnError = false }
    
}

