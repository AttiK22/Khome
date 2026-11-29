plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "lab.khome.feeder"
    compileSdk = 36
    defaultConfig { applicationId = "lab.khome.feeder"; minSdk = 23; targetSdk = 35; versionCode = 1; versionName = "0" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false; abortOnError = false }
}
dependencies { implementation("androidx.tvprovider:tvprovider:1.1.0") }
