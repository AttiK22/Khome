package com.kiptv.home.shelf

import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/**
 * The Top Shelf's content, per app. It follows the system's TV provider ONLY while the Home is on
 * screen: [onShown] reads once and starts listening for changes, [onHidden] stops listening.
 * Nothing runs while another app is in front.
 */
class ShelfRepository(private val context: Context, direct: DirectShelf) {
    private val reader = TvProviderReader(context)
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val requests = Channel<Unit>(Channel.CONFLATED)
    private val handler = Handler(Looper.getMainLooper())
    private val observer = object : ContentObserver(handler) {
        override fun onChange(selfChange: Boolean) { requests.trySend(Unit) }
    }
    private var listening = false

    private val sectionsState = MutableStateFlow<Map<String, List<ShelfSection>>>(emptyMap())

    /**
     * Every app's shelf, by package. An app that hands KHome its shelf itself (the direct channel) is shown
     * from that and only from that — also when it says "nothing to show" (signed out, a playlist locked with
     * the PIN): its rows in the system's provider, which may be older, are then left out.
     */
    val sections: StateFlow<Map<String, List<ShelfSection>>> =
        combine(sectionsState, direct.snapshots) { fromSystem, fromApps ->
            if (fromApps.isEmpty()) fromSystem else (fromSystem - fromApps.keys) + fromApps.mapValues { it.value.sections }.filterValues { it.isNotEmpty() }
        }.stateIn(scope, SharingStarted.Eagerly, emptyMap())

    private val permissionState = MutableStateFlow(hasPermission())
    /** False until the user allows reading the TV listings: the shelf then offers to ask. */
    val permission: StateFlow<Boolean> = permissionState

    init {
        scope.launch {
            for (unused in requests) {
                // Apps write their rows in bursts (one insert per card): read once things settle.
                delay(400)
                while (requests.tryReceive().isSuccess) { /* drop the burst */ }
                val granted = hasPermission()
                permissionState.value = granted
                sectionsState.value = if (granted) runCatching { reader.read() }.getOrElse { sectionsState.value } else emptyMap()
            }
        }
    }

    fun onShown() {
        permissionState.value = hasPermission()
        if (!listening && permissionState.value) {
            listening = true
            runCatching {
                val resolver = context.contentResolver
                resolver.registerContentObserver(TvProviderReader.WATCH_NEXT, true, observer)
                resolver.registerContentObserver(TvProviderReader.PREVIEW_PROGRAMS, true, observer)
                resolver.registerContentObserver(TvProviderReader.CHANNELS, true, observer)
            }
        }
        requests.trySend(Unit)
    }

    fun onHidden() {
        if (listening) {
            listening = false
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
    }

    /** The user answered the permission dialog. */
    fun permissionChanged() {
        onShown()
    }

    private fun hasPermission(): Boolean =
        context.checkSelfPermission(TvProviderReader.PERMISSION) == PackageManager.PERMISSION_GRANTED
}
