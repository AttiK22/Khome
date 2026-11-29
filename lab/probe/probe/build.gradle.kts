plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "lab.khome.probe"
    compileSdk = 36
    defaultConfig { applicationId = "lab.khome.probe"; minSdk = 23; targetSdk = 35; versionCode = 1; versionName = "0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    // "safe" = no HOME activity: installing it on a real TV can never change or ask about the Home app.
    flavorDimensions += "kind"
    productFlavors { create("full") { dimension = "kind" }; create("safe") { dimension = "kind"; applicationIdSuffix = ".safe" } }
    lint { checkReleaseBuilds = false; abortOnError = false }
}
