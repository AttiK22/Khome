package com.kiptv.home.system

import android.app.AppOpsManager
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Process
import android.provider.Settings
import com.kiptv.home.HomeModel
import com.kiptv.home.apps.AppEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * The apps used last on the whole TV, however they were opened (by voice, from another app, from the
 * original Home) — when the user gave KHome "usage access". Without it the quick panel shows the apps
 * opened from KHome, which it knows by itself.
 *
 * Asked only when the quick panel opens: nothing is watched, nothing is kept.
 */
object RecentApps {
    private const val LOOK_BACK_MS = 7L * 24 * 60 * 60 * 1000

    fun isAllowed(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val mode = if (Build.VERSION.SDK_INT >= 29) {
            ops.unsafeCheckOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        } else {
            @Suppress("DEPRECATION") ops.checkOpNoThrow(AppOpsManager.OPSTR_GET_USAGE_STATS, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    /** The system screen where usage access is given and taken back; null on a TV that has none. */
    fun settingsIntent(context: Context): Intent? =
        Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            .takeIf { it.resolveActivity(context.packageManager) != null }

    /** Latest first, only apps the Home shows. Null = not allowed (the caller keeps its own list). */
    suspend fun list(context: Context, apps: List<AppEntry>): List<AppEntry>? {
        if (!isAllowed(context)) return null
        return withContext(Dispatchers.IO) {
            runCatching {
                val manager = context.getSystemService(UsageStatsManager::class.java) ?: return@runCatching null
                val now = System.currentTimeMillis()
                val begin = now - LOOK_BACK_MS
                // One row per app per day: the latest use of each.
                val lastUsed = HashMap<String, Long>()
                for (stat in manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, begin, now).orEmpty()) {
                    if (stat.lastTimeUsed < begin || stat.totalTimeInForeground <= 0) continue
                    val known = lastUsed[stat.packageName]
                    if (known == null || stat.lastTimeUsed > known) lastUsed[stat.packageName] = stat.lastTimeUsed
                }
                apps.filter { !it.promo && !it.settings && it.packageName in lastUsed }
                    .sortedByDescending { lastUsed[it.packageName] }
                    .take(HomeModel.MAX_RECENT)
            }.getOrNull()
        }
    }
}
