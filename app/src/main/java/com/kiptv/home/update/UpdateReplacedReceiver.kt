package com.kiptv.home.update

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.kiptv.home.HomeActivity

/**
 * `MY_PACKAGE_REPLACED`, received by the NEW version as soon as the system has installed it (site APK only: declared
 * in src/site's manifest). When the update was started from Khome a few minutes ago, Khome opens again: without
 * this the TV goes back to whatever app was under it. Android lets it when the Home-button service is on (an
 * accessibility service may start its app); where Khome is the system's Home the TV brings it back by itself, and
 * where neither holds nothing happens (the next Home press opens it). An update made by hand leaves no mark: nothing.
 */
class UpdateReplacedReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_MY_PACKAGE_REPLACED) return
        if (!UpdateManager.takePending(context)) return
        runCatching {
            context.startActivity(Intent(context, HomeActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED))
        }.onFailure { Log.i("KhomeUpdate", "updated; not reopened (${it.javaClass.simpleName})") }
    }
}
