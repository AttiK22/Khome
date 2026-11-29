package com.kiptv.home.shelf

import android.content.Context
import android.content.Intent

/** Opens what a shelf card points to. */
object ShelfLauncher {
    private const val GRANTS = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
        Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION or Intent.FLAG_GRANT_PREFIX_URI_PERMISSION

    /**
     * The card's intent was written by another app, so it is treated as untrusted text:
     * it may open only the app that published it (or the one a TV's own app published it for: [ShelfCard.opens]),
     * and can never carry access to KHome's data.
     * False when there was nothing safe to open.
     */
    fun open(context: Context, card: ShelfCard): Boolean {
        try {
            val intent = Intent.parseUri(card.intentUri, Intent.URI_INTENT_SCHEME)
            intent.flags = intent.flags and GRANTS.inv()
            intent.selector = null
            intent.clipData = null
            val target = intent.component?.packageName ?: intent.`package`
            if (target == null) intent.setPackage(card.opens) else if (target != card.opens) return false
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            return true
        } catch (_: Exception) {
            return false
        }
    }
}
