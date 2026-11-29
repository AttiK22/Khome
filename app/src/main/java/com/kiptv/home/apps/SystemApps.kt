package com.kiptv.home.apps

import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.media.tv.TvContract
import android.net.Uri
import android.os.Build

/**
 * The TV's own apps that do a job any TV has (the aerial, the USB player, photos, the manual, the browser,
 * files). They carry no brand worth keeping — a white "TV" banner of the chip maker, a square icon cut to 16:9 —
 * so the Home draws them itself ([SystemArt]), like its Settings tile.
 *
 * Told by the job they do, not by brand: the system is asked which of its apps opens the TV channels, the
 * gallery, the browser, the files. A few makers' apps do their job through intents of their own (Philips'
 * MediaTek player, its manual): those are named here. Only apps that came with the TV count — VLC opens videos
 * too, and keeps its banner — and never one with a brand of its own (YouTube, Play…), even when preinstalled.
 */
object SystemApps {
    enum class Role(val id: String) { TV("tv"), MEDIA("media"), PHOTOS("photos"), HELP("help"), BROWSER("browser"), FILES("files") }

    /** Makers' apps whose job no standard intent tells. Seen on the Philips (2026-11-29) and in Projectivy's own list. */
    private val KNOWN = mapOf(
        "com.mediatek.wwtv.tvcenter" to Role.TV,
        "com.mitv.livetv" to Role.TV,
        "com.heytap.tv.livetv" to Role.TV,
        "com.mediatek.wwtv.mediaplayer" to Role.MEDIA,
        "com.xiaomi.mitv.mediaexplorer" to Role.MEDIA,
        "org.droidtv.eum" to Role.HELP,
    )

    /** Apps with a brand of their own: they keep their banner even when the TV came with them. */
    private val BRANDED = listOf(
        "com.google.android.youtube", "com.google.android.apps.youtube", "com.google.android.play", "com.android.vending",
        "com.google.android.videos", "com.google.android.apps.tv", "com.netflix.", "com.amazon.", "com.disney.",
        "com.spotify.", "com.apple.", "tv.twitch.", "com.plexapp.", "org.videolan.", "org.xbmc.",
    )

    /** Development builds: made-up apps treated as if the TV came with them (`--es fakeSystem`). */
    @Volatile
    var labSystem: Set<String> = emptySet()

    /** The job of each of the TV's own apps that has one. Read with the list of apps (a few queries, no I/O). */
    fun roles(pm: PackageManager): Map<String, Role> {
        val out = HashMap<String, Role>()
        fun claim(pkg: String, role: Role) {
            if (pkg in out || BRANDED.any { pkg.startsWith(it) } || !isSystem(pm, pkg)) return
            out[pkg] = role
        }
        KNOWN.forEach { (pkg, role) -> claim(pkg, role) }
        // The order is the priority: the TV app also shows pictures on some sets, it stays "TV".
        query(pm, Intent(Intent.ACTION_VIEW).setDataAndType(TvContract.Channels.CONTENT_URI, TvContract.Channels.CONTENT_TYPE)).forEach { claim(it, Role.TV) }
        query(pm, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_GALLERY)).forEach { claim(it, Role.PHOTOS) }
        query(pm, Intent(Intent.ACTION_VIEW).setDataAndType(Uri.parse("content://media/external/video/media/1"), "video/mp4")).forEach { claim(it, Role.MEDIA) }
        query(pm, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_BROWSER)).forEach { claim(it, Role.BROWSER) }
        if (Build.VERSION.SDK_INT >= 29) query(pm, Intent.makeMainSelectorActivity(Intent.ACTION_MAIN, Intent.CATEGORY_APP_FILES)).forEach { claim(it, Role.FILES) }
        return out
    }

    private fun query(pm: PackageManager, intent: Intent): List<String> =
        runCatching { pm.queryIntentActivities(intent, 0).mapNotNull { it.activityInfo?.packageName } }.getOrDefault(emptyList())

    private fun isSystem(pm: PackageManager, pkg: String): Boolean {
        if (pkg in labSystem) return true
        val flags = runCatching { pm.getApplicationInfo(pkg, 0).flags }.getOrNull() ?: return false
        return flags and (ApplicationInfo.FLAG_SYSTEM or ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
    }
}
