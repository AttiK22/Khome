plugins { id("com.android.application") }

// Fake apps to fill a Home: 22 "TV" apps with a banner, 8 "phone" apps with only an icon. No code at all.
val tvNames = listOf("Aurora", "Binge", "Cinemax", "Docu", "Eleven", "Flix", "Galaxy", "Horizon", "Indie", "Jukebox", "Kids", "Lumen",
    "Mosaic", "Nova", "Orbit", "Pulse", "Quartz", "Radio", "Sports", "Tempo", "Ultra", "Vista")
val tvColors = listOf("#BF4242", "#BF6442", "#BF8642", "#BFA842", "#B3BF42", "#92BF42", "#70BF42", "#4EBF42", "#42BF59", "#42BF7B", "#42BF9D", "#42BFBF", "#429DBF", "#427BBF", "#4259BF", "#4E42BF", "#7042BF", "#9242BF", "#B342BF", "#BF42A8", "#BF4286", "#BF4264")
val phoneColors = listOf("#E52D2D", "#E5B72D", "#89E52D", "#2DE55B", "#2DE5E5", "#2D5BE5", "#892DE5", "#E52DB7")
val phoneNames = listOf("Files", "Browser", "Notes", "Speedtest", "Remote", "Weather", "Mirror", "Toolbox")
android {
    namespace = "lab.khome.dummy"
    compileSdk = 36
    defaultConfig { applicationId = "lab.khome.dummy"; minSdk = 23; targetSdk = 35; versionCode = 1; versionName = "1" }
    flavorDimensions += "id"
    productFlavors {
        tvNames.forEachIndexed { i, n ->
            create("tv%02d".format(i)) {
                dimension = "id"; applicationIdSuffix = ".tv%02d".format(i)
                resValue("string", "label", n)
                resValue("color", "bg", tvColors[i])
                manifestPlaceholders["category"] = "android.intent.category.LEANBACK_LAUNCHER"
                manifestPlaceholders["banner"] = "@drawable/banner"
            }
        }
        phoneNames.forEachIndexed { i, n ->
            create("ph%02d".format(i)) {
                dimension = "id"; applicationIdSuffix = ".ph%02d".format(i)
                resValue("string", "label", n)
                resValue("color", "bg", phoneColors[i])
                manifestPlaceholders["category"] = "android.intent.category.LAUNCHER"
                manifestPlaceholders["banner"] = "@null"
            }
        }
    }
    lint { checkReleaseBuilds = false; abortOnError = false }
}
