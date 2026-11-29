package com.kiptv.home.system

import android.content.Context
import android.content.Intent
import android.net.Uri
import com.kiptv.home.apps.KIPTV_PACKAGE

/** Where KIPTV is installed from, for a TV that does not have it. */
object KiptvInstall {
    /** The one address given to people without Google Play (KIPTV's own page for the APK). */
    const val WEB_ADDRESS = "kiptv.app/android"

    /** Opens KIPTV's page on Google Play. False = this TV has no Google Play: the caller says where else to get it. */
    fun openStore(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$KIPTV_PACKAGE"))
                // Google Play only: another store answering "market://" could show another app.
                .setPackage("com.android.vending")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)
}
