package com.kiptv.home.system

import android.accessibilityservice.AccessibilityService
import android.content.Intent
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.kiptv.home.HomeActivity

/**
 * Makes KHome the Home on TVs where the system keeps the Home button for its own launcher
 * (the stock Home declares a higher priority, so the user's choice of default Home is not enough).
 *
 * It does four things and nothing else:
 *  1. Home pressed            → KHome;
 *  2. Home held               → KHome's quick panel;
 *  3. the stock Home appears  → KHome in front (Back out of an app, the TV just started);
 *  4. the user asks for it    → the TV goes to sleep ("Power Off" and the sleep timer, see TvPower).
 *
 * The stock Home stays installed and enabled underneath: it is the way back, always.
 *
 * ⚠️ `onKeyEvent` must return AT ONCE. The system waits about half a second for the answer and
 * then handles the key itself: on a real TV, opening the activity inside this method took 0.7 s
 * and the stock Home opened on top of KHome. Everything is posted, nothing is done inline.
 */
class HomeKeyService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())

    /** "package/class" of the Home activities that are not ours. */
    @Volatile private var stockHomes: Set<String> = emptySet()

    /** True when the system already sends Home to KHome: then this service keeps out of the way. */
    @Volatile private var systemHome = false
    private var factsAt = 0L
    private var downAt = 0L
    private val recentBounces = ArrayDeque<Long>()

    /** The TV went to sleep some other way (the remote's power button): the timer is over. */
    private val screenOff = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context, intent: Intent) {
            if (TvPower.endsAt.value != null) TvPower.cancel(context)
        }
    }

    override fun onServiceConnected() {
        instance = this
        refreshFacts()
        runCatching {
            val filter = android.content.IntentFilter(Intent.ACTION_SCREEN_OFF)
            if (android.os.Build.VERSION.SDK_INT >= 33) registerReceiver(screenOff, filter, RECEIVER_NOT_EXPORTED) else registerReceiver(screenOff, filter)
        }
        TvPower.restore(this)
        arm()
        when {
            // Switched on from the setup guide: the user is left in the system's settings. Bring them back.
            returnToGuide -> { returnToGuide = false; handler.post { open(REASON_SETUP) } }
            // The TV has just started and is showing its own Home (it came up before this service).
            SystemClock.elapsedRealtime() < BOOT_WINDOW_MS -> handler.post { if (!systemHome) open(REASON_STOCK_HOME) }
        }
    }

    override fun onUnbind(intent: Intent?): Boolean {
        if (instance === this) instance = null
        handler.removeCallbacks(warn); handler.removeCallbacks(sleep)
        runCatching { unregisterReceiver(screenOff) }
        return super.onUnbind(intent)
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        handler.removeCallbacks(warn); handler.removeCallbacks(sleep)
        super.onDestroy()
    }

    private val warn = Runnable {
        runCatching { android.widget.Toast.makeText(this, com.kiptv.home.R.string.sleep_soon, android.widget.Toast.LENGTH_LONG).show() }
    }
    private val sleep = Runnable {
        TvPower.cancel(this)
        goToSleep()
    }

    /** The sleep timer, as TvPower has it now: a warning a minute before, then standby. */
    private fun arm() {
        handler.removeCallbacks(warn); handler.removeCallbacks(sleep)
        val ends = TvPower.endsAt.value ?: return
        val now = SystemClock.elapsedRealtime()
        if (ends - now > WARN_BEFORE_MS) handler.postDelayed(warn, ends - now - WARN_BEFORE_MS)
        handler.postDelayed(sleep, (ends - now).coerceAtLeast(0L))
    }

    private fun goToSleep(): Boolean =
        android.os.Build.VERSION.SDK_INT >= 28 && performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)

    override fun onInterrupt() {}

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME) return false
        staleFactsCheck()
        if (systemHome) return false
        when (event.action) {
            KeyEvent.ACTION_DOWN -> if (event.repeatCount == 0) {
                downAt = event.eventTime
                // Home pressed again: a "show me the original Home" asked earlier is over.
                allowStockUntil = 0L
            }
            KeyEvent.ACTION_UP -> {
                val held = event.eventTime - downAt
                val reason = if (downAt != 0L && held >= LONG_PRESS_MS) REASON_HOME_HELD else REASON_HOME_KEY
                downAt = 0L
                handler.post { open(reason) }
            }
        }
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        // Only the stock Home's own screen: its other windows (inputs panel, notifications, "all apps")
        // are system panels the user asked for, and stay.
        // Where the system already sends Home to KHome, another Home on screen is one the user chose to open.
        if (systemHome) return
        if ("${event.packageName}/${event.className}" !in stockHomes) return
        val now = SystemClock.uptimeMillis()
        if (now < allowStockUntil) return
        // If KHome cannot stay in front (it keeps failing), stop insisting: the stock Home is the safety net.
        while (recentBounces.isNotEmpty() && now - recentBounces.first() > BOUNCE_WINDOW_MS) recentBounces.removeFirst()
        if (recentBounces.size >= MAX_BOUNCES) return
        recentBounces.addLast(now)
        handler.post { open(REASON_STOCK_HOME) }
    }

    private fun open(reason: String) {
        try {
            startActivity(
                Intent(this, HomeActivity::class.java)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
                    .putExtra(EXTRA_REASON, reason),
                // The Home settles into place as the app goes back into the depth (res/anim).
                android.app.ActivityOptions.makeCustomAnimation(this, com.kiptv.home.R.anim.home_return_enter, com.kiptv.home.R.anim.home_return_exit).toBundle(),
            )
        } catch (_: Exception) {
        }
    }

    private fun staleFactsCheck() {
        if (SystemClock.uptimeMillis() - factsAt > FACTS_MAX_AGE_MS) {
            factsAt = SystemClock.uptimeMillis()
            handler.post { refreshFacts() }
        }
    }

    /** Which Home screens exist and who gets the Home button: re-read now and then, never inside a key event. */
    private fun refreshFacts() {
        factsAt = SystemClock.uptimeMillis()
        try {
            systemHome = HomeStatus.isSystemHome(this)
            val homes = HomeStatus.otherHomes(this)
            stockHomes = homes.mapTo(HashSet()) { "${it.packageName}/${it.className}" }
            // Narrow the service to those packages: it hears nothing from any other app.
            serviceInfo = serviceInfo?.apply {
                packageNames = homes.map { it.packageName }.distinct().ifEmpty { listOf(packageName) }.toTypedArray()
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        const val EXTRA_REASON = "com.kiptv.home.reason"
        const val REASON_HOME_KEY = "home"
        const val REASON_HOME_HELD = "home_held"
        const val REASON_STOCK_HOME = "stock_home"
        const val REASON_SETUP = "setup"

        /** Set by the setup guide as it sends the user to the accessibility screen. */
        @Volatile var returnToGuide = false

        private const val LONG_PRESS_MS = 600L
        private const val BOOT_WINDOW_MS = 120_000L
        private const val FACTS_MAX_AGE_MS = 30_000L
        private const val BOUNCE_WINDOW_MS = 10_000L
        private const val MAX_BOUNCES = 4
        private const val WARN_BEFORE_MS = 60_000L

        @Volatile private var instance: HomeKeyService? = null
        @Volatile private var allowStockUntil = 0L

        val isRunning: Boolean get() = instance != null

        /** Standby now. False when the service is not there to do it. */
        fun sleepNow(): Boolean {
            val service = instance ?: return false
            service.handler.post { service.goToSleep() }
            return true
        }

        /** The sleep timer changed (TvPower): set it up again. */
        fun armSleepTimer() {
            val service = instance ?: return
            service.handler.post { service.arm() }
        }

        /** The user asked for the original Home from inside KHome: let it show, for a while. */
        fun allowStockHome(forMs: Long = 60_000L) {
            allowStockUntil = SystemClock.uptimeMillis() + forMs
        }

        /** "Go back to the original Home": the service switches itself off (the system setting follows). */
        fun turnOff(): Boolean {
            val service = instance ?: return false
            service.disableSelf()
            return true
        }
    }
}
