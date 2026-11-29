package com.kiptv.home.update

import org.json.JSONObject

/**
 * `kiptv.app/khome/latest.json`, written by `scripts/site/publish.py` for every site APK: the newest version out.
 * The same contract as KIPTV's APKs outside the Play (KIPTV's `SideloadUpdatePolicy`), read without a JSON library.
 */
data class UpdateManifest(
    val versionCode: Int,
    val versionName: String,
    /** The APK's full address, with the version in its name (never reused between builds). */
    val url: String,
    /** The APK's SHA-256 in hex: a download is installed only if it matches. */
    val sha256: String,
    val sizeBytes: Long = 0,
    /** Lowest Android API level; null = the app's own minSdk. */
    val minSdk: Int? = null,
)

/** The rules of the site APK's updates, with no Android inside: what is newer, when to look again, what installs. */
object UpdatePolicy {
    /** One look every 6 hours: a Home is opened all day long, and a new version is not urgent. */
    const val CHECK_INTERVAL_MS: Long = 6L * 60 * 60 * 1000

    /** Throws on a broken or incomplete manifest: the caller takes it as "nothing to do". */
    fun parse(text: String, allowHttp: Boolean = false): UpdateManifest {
        val o = JSONObject(text)
        val manifest = UpdateManifest(
            versionCode = o.getInt("versionCode"),
            versionName = o.getString("versionName"),
            url = o.getString("url"),
            sha256 = o.getString("sha256"),
            sizeBytes = o.optLong("size", 0),
            minSdk = if (o.has("minSdk") && !o.isNull("minSdk")) o.getInt("minSdk") else null,
        )
        require(manifest.versionCode > 0) { "versionCode must be positive" }
        require(manifest.url.startsWith("https://") || (allowHttp && manifest.url.startsWith("http://"))) { "apk url must be https" }
        require(manifest.sha256.length == 64 && manifest.sha256.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) {
            "sha256 must be 64 hex chars"
        }
        return manifest
    }

    /** Only the versionCode decides: the one order Android itself keeps when installing over an app. */
    fun isNewer(manifest: UpdateManifest, installedVersionCode: Int): Boolean = manifest.versionCode > installedVersionCode

    fun isDue(lastCheckAtMs: Long, nowMs: Long): Boolean =
        lastCheckAtMs <= 0 || nowMs - lastCheckAtMs >= CHECK_INTERVAL_MS || nowMs < lastCheckAtMs

    fun isInstallable(manifest: UpdateManifest, deviceSdkInt: Int): Boolean = manifest.minSdk == null || deviceSdkInt >= manifest.minSdk

    /** "Later" holds for THAT version: the next one is offered again. */
    fun isSnoozed(manifest: UpdateManifest, snoozedVersionCode: Int): Boolean = manifest.versionCode == snoozedVersionCode

    /** One local file per version: an interrupted download is never mistaken for another version. */
    fun localFileName(manifest: UpdateManifest): String = "Khome-${manifest.versionCode}.apk"
}
