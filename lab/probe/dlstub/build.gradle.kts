plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
// Lab only: stands in for the Downloader app (same package name) on an emulator where the real one cannot run,
// and shows the address KHome handed it.
android {
    namespace = "lab.dlstub"
    compileSdk = 36
    defaultConfig { applicationId = "com.esaba.downloader"; minSdk = 23; targetSdk = 35; versionCode = 1; versionName = "lab" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false; abortOnError = false }
}
