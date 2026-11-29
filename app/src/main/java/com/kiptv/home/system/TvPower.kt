package com.kiptv.home.system

import android.content.Context
import android.os.Build
import android.os.SystemClock
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Turning the TV off ("Power Off" in the control centre) and the sleep timer, Apple TV's.
 *
 * An app cannot put a TV to sleep; an accessibility service can (the system's "lock screen" action, which on a
 * TV is standby: the same as the power button). KHome's service is the one that already answers the Home
 * button: nothing new is switched on for this. Where KHome is the Home by the system's own choice the service
 * may be off, and then these two ask for it first (PowerServicePage).
 *
 * The timer itself runs inside the service (it lives as long as the service does, whatever app is on screen);
 * here only when it ends, remembered so that a restarted service picks it up again.
 */
object TvPower {
    /** The system's "lock screen" action exists from Android 9. */
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 28

    /** Can it be done right now (the service is on and connected)? */
    val ready: Boolean get() = supported && HomeKeyService.isRunning

    fun sleepNow(): Boolean = ready && HomeKeyService.sleepNow()

    private const val PREFS = "sleep_timer"
    private const val KEY_ENDS = "ends_wall"

    private val _endsAt = MutableStateFlow<Long?>(null)

    /** When the TV will go to sleep, in [SystemClock.elapsedRealtime] time; null = no timer. */
    val endsAt: StateFlow<Long?> = _endsAt.asStateFlow()

    /** The choices of the timer, in minutes, longest first (Apple TV's order). */
    val CHOICES = intArrayOf(120, 60, 30, 15)

    fun start(context: Context, minutes: Int) {
        val ends = SystemClock.elapsedRealtime() + minutes * 60_000L
        _endsAt.value = ends
        // Kept as a wall-clock time: elapsedRealtime does not survive a restart of the TV (and then the
        // timer is over anyway, see restore()).
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putLong(KEY_ENDS, System.currentTimeMillis() + minutes * 60_000L).apply()
        HomeKeyService.armSleepTimer()
    }

    fun cancel(context: Context) {
        _endsAt.value = null
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY_ENDS).apply()
        HomeKeyService.armSleepTimer()
    }

    /** The service (re)connected: a timer set before is still running, unless its time has gone. */
    fun restore(context: Context) {
        if (_endsAt.value != null) return
        val wall = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getLong(KEY_ENDS, 0L)
        val left = wall - System.currentTimeMillis()
        if (wall == 0L) return
        if (left <= 0L) cancel(context) else _endsAt.value = SystemClock.elapsedRealtime() + left
    }

    /** Minutes left (rounded up), or null. */
    fun minutesLeft(now: Long = SystemClock.elapsedRealtime()): Int? =
        _endsAt.value?.let { ((it - now).coerceAtLeast(0L) + 59_999L).toInt() / 60_000 }
}
