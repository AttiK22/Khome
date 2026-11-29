package com.kiptv.home.lab

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.kiptv.home.shelf.TvProviderReader

/**
 * Development builds only: writes every app's Top Shelf rows to the log, with nothing on screen.
 * `adb shell am broadcast -n com.kiptv.home.dev/com.kiptv.home.lab.ShelfDumpReceiver` (after granting READ_TV_LISTINGS).
 */
class ShelfDumpReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        Thread {
            try {
                val shelves = TvProviderReader(context).read()
                Log.i(TAG, "packages: ${shelves.keys}")
                for ((pkg, sections) in shelves) for (s in sections) {
                    Log.i(TAG, "$pkg | ${s.key} | ${s.title} | ${s.cards.size} cards")
                    s.cards.take(3).forEach { c -> Log.i(TAG, "    ${c.title} live=${c.live} intent=${c.intentUri.take(220)}") }
                }
            } catch (e: Exception) {
                Log.w(TAG, "dump failed: $e")
            } finally {
                pending.finish()
            }
        }.start()
    }

    private companion object { const val TAG = "KHOME_SHELF" }
}
