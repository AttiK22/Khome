package com.kiptv.home.system

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Build
import java.security.MessageDigest

/**
 * The official logos of the devices plugged into the TV (PlayStation, Xbox, Fire TV…), from the "KHome Loghi"
 * add-on.
 *
 * The logos are their owners' trademarks, so KHome itself (the app on Google Play) carries none: they live in a
 * separate little app, [PACKAGE], downloaded from kiptv.app and never put on the Play (the way Projectivy's icon
 * packs work). When it is installed, KHome shows a device's logo on its tile and in the inputs panel; without it,
 * KHome's own drawing of the kind of device (Devices.Kind). The add-on has no code: KHome only reads its pictures
 * (logos/ in this repo, scripts/logos/).
 *
 * Only an add-on signed by us is used: by the same key as this KHome (development builds, the APK from the site),
 * or by one of [TRUSTED_SIGNERS] (KHome from Google Play is signed by Google's key, the add-on by ours).
 */
object DeviceLogos {
    const val PACKAGE = "com.kiptv.home.logos"

    /**
     * SHA-256 of the certificates the add-on may be signed with, besides this KHome's own: KIPTV's upload key,
     * the one that signs the APKs outside the Play. Empty until KHome's real signing is wired (KHOME-PLAN.md § 10):
     * until then the add-on is signed by the same key as KHome, which [version] accepts by itself.
     */
    private val TRUSTED_SIGNERS: Set<String> = emptySet()

    /** The add-on's version when it is installed and ours; 0 when it is not (or not ours). Asked of the system. */
    fun version(context: Context): Long {
        val pm = context.packageManager
        val info = try {
            if (Build.VERSION.SDK_INT >= 28) pm.getPackageInfo(PACKAGE, PackageManager.GET_SIGNING_CERTIFICATES)
            else @Suppress("DEPRECATION") pm.getPackageInfo(PACKAGE, PackageManager.GET_SIGNATURES)
        } catch (_: Exception) {
            return 0
        }
        val ours = pm.checkSignatures(context.packageName, PACKAGE) == PackageManager.SIGNATURE_MATCH || run {
            val signers = if (Build.VERSION.SDK_INT >= 28) info.signingInfo?.apkContentsSigners else @Suppress("DEPRECATION") info.signatures
            signers.orEmpty().isNotEmpty() && signers.orEmpty().all { sha256(it.toByteArray()) in TRUSTED_SIGNERS }
        }
        if (!ours) return 0
        return if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
    }

    /** The logo of [brand] (Devices.brand) as the add-on draws it, white; null when it has none. */
    fun drawable(context: Context, brand: String): Drawable? = runCatching {
        val res = context.packageManager.getResourcesForApplication(PACKAGE)
        @Suppress("DiscouragedApi")
        val id = res.getIdentifier("logo_$brand", "drawable", PACKAGE)
        if (id == 0) null else res.getDrawable(id, null)
    }.getOrNull()

    /**
     * The logo fitted in a [width] x [height] picture (its proportions kept, centred), white on transparent: for a
     * row of a list, tinted there. Null when the add-on has no logo for [brand].
     */
    fun mark(context: Context, brand: String, width: Int, height: Int): Bitmap? {
        val logo = drawable(context, brand) ?: return null
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        drawFitted(logo, Canvas(bitmap), 0f, 0f, width.toFloat(), height.toFloat())
        return bitmap
    }

    /** Draws [logo] as large as it fits in the box, its proportions kept, centred in it. */
    fun drawFitted(logo: Drawable, canvas: Canvas, left: Float, top: Float, width: Float, height: Float) {
        val lw = logo.intrinsicWidth.takeIf { it > 0 } ?: 1
        val lh = logo.intrinsicHeight.takeIf { it > 0 } ?: 1
        val scale = minOf(width / lw, height / lh)
        val w = lw * scale
        val h = lh * scale
        val x = left + (width - w) / 2f
        val y = top + (height - h) / 2f
        logo.setBounds(x.toInt(), y.toInt(), (x + w).toInt(), (y + h).toInt())
        logo.draw(canvas)
    }

    private fun sha256(bytes: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02X".format(it) }
}
