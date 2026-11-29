package com.kiptv.home.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.Build
import android.os.SystemClock
import android.provider.Settings

/**
 * "When the TV is switched on, open…" (Projectivy's start-into-an-app): the app the user chose opens instead of the
 * Home the first time the Home comes up after the TV starts, and again when it comes up just after the TV wakes
 * from standby (on a TV "switch on" is usually a wake-up, not a start). Only then: a Home reached later, with the
 * Home button, is the Home.
 *
 * Nothing runs in the background for this: the Home asks [shouldOpen] when it comes on screen. The only listener
 * is the screen-on one below, which notes the time and nothing else.
 */
object BootApp {
    private const val PREFS = "boot_app"
    private const val KEY_BOOT = "handled_boot"
    /** How soon after the start (or the wake) the Home counts as "the TV was just switched on". */
    private const val START_WINDOW_MS = 150_000L
    private const val WAKE_WINDOW_MS = 10_000L

    @Volatile private var wokeAt = 0L
    @Volatile private var wakeHandled = 0L

    /**
     * Set by the Home while it is on screen: told when the screen comes on. (On a wake-up the Home is usually
     * resumed BEFORE the system's "screen on" arrives, so asking only when the Home resumes would miss it.)
     */
    @Volatile var onWake: (() -> Unit)? = null

    /** Registered once by the app: notes when the screen comes on. */
    fun listen(context: Context) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) {
                wokeAt = SystemClock.elapsedRealtime()
                onWake?.invoke()
            }
        }
        val filter = IntentFilter(Intent.ACTION_SCREEN_ON)
        runCatching {
            if (Build.VERSION.SDK_INT >= 33) context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
            else context.registerReceiver(receiver, filter)
        }
    }

    /**
     * True once per start of the TV and once per wake-up, when the Home comes on screen right after it. Calling it
     * uses it up: the next time the Home comes up it is the Home again.
     */
    fun shouldOpen(context: Context): Boolean {
        val now = SystemClock.elapsedRealtime()
        if (wokeAt != 0L && now - wokeAt < WAKE_WINDOW_MS && wakeHandled != wokeAt) {
            wakeHandled = wokeAt
            return true
        }
        if (now > START_WINDOW_MS) return false
        // The TV's own count of starts: once per start, even if KHome itself is restarted meanwhile.
        val boot = runCatching { Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT) }.getOrDefault(-1)
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (boot < 0 || prefs.getInt(KEY_BOOT, -2) == boot) return false
        prefs.edit().putInt(KEY_BOOT, boot).apply()
        return true
    }
}
