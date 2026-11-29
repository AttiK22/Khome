package com.kiptv.home.system

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings

/** How KHome is the Home of this TV right now. Asked from the facts every time, never remembered. */
enum class HomeMode {
    /** The system itself sends the Home button to KHome (no stock Home outranks it). */
    SYSTEM,

    /** The stock Home keeps the button; KHome's accessibility service catches it. */
    SERVICE,

    /** KHome is an app like the others. */
    NONE,
}

object HomeStatus {
    private val HOME_INTENT get() = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)

    fun mode(context: Context): HomeMode = when {
        isSystemHome(context) -> HomeMode.SYSTEM
        isServiceEnabled(context) -> HomeMode.SERVICE
        else -> HomeMode.NONE
    }

    fun isSystemHome(context: Context): Boolean {
        val resolved = context.packageManager.resolveActivity(HOME_INTENT, PackageManager.MATCH_DEFAULT_ONLY)
        return resolved?.activityInfo?.packageName == context.packageName
    }

    /** The user turned the accessibility service on (the system list, not our own memory of it). */
    fun isServiceEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES) ?: return false
        val mine = ComponentName(context, HomeKeyService::class.java)
        return enabled.split(':').any { ComponentName.unflattenFromString(it) == mine }
    }

    /**
     * The other Home screens installed: the one that came with the TV, or another launcher.
     * The system's own placeholder ("FallbackHome", shown while the TV starts) is not a Home.
     */
    fun otherHomes(context: Context): List<ComponentName> =
        context.packageManager.queryIntentActivities(HOME_INTENT, PackageManager.MATCH_DEFAULT_ONLY)
            .mapNotNull { it.activityInfo }
            .filter { it.packageName != context.packageName && !it.name.endsWith("FallbackHome") }
            .map { ComponentName(it.packageName, it.name) }

    /**
     * Would the system's "default Home" choice really give KHome the Home button?
     * Not where another Home declares a higher priority (Google's does: 2 against the 0 every
     * ordinary app gets) — there the choice is saved and then ignored, and asking for it only
     * throws the user out to the stock Home in the middle of the setup guide.
     */
    fun systemChoiceCanWork(context: Context): Boolean =
        context.packageManager.queryIntentActivities(HOME_INTENT, PackageManager.MATCH_DEFAULT_ONLY)
            .none { it.activityInfo?.packageName != context.packageName && it.priority > 0 }

    /** The packages of the Home screens that outrank KHome (what the "experts" road would switch off). */
    fun outrankingHomes(context: Context): List<String> =
        context.packageManager.queryIntentActivities(HOME_INTENT, PackageManager.MATCH_DEFAULT_ONLY)
            .filter { it.activityInfo?.packageName != context.packageName && it.priority > 0 }
            .mapNotNull { it.activityInfo?.packageName }
            .distinct()

    /** The Home the system would open if KHome stepped aside. */
    fun originalHome(context: Context): ComponentName? {
        val resolved = context.packageManager.resolveActivity(HOME_INTENT, PackageManager.MATCH_DEFAULT_ONLY)?.activityInfo
        val others = otherHomes(context)
        return others.firstOrNull { it.packageName == resolved?.packageName } ?: others.firstOrNull()
    }
}
