package com.kiptv.home.system

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * Downloader codes (the AFTVnews app "Downloader", com.esaba.downloader): a short number stands for a web address
 * (aftv.news/<code> → the address its owner registered; KIPTV's is 6562468 → kiptv.app/fire). KHome only hands
 * the code to Downloader, which opens the address and downloads: KHome itself downloads and installs nothing.
 *
 * Downloader declares the "downloader:" address for this (its manifest, seen on the Philips, 29/11/2026), and
 * ChillHub uses exactly `downloader://<code>`. Its web addresses are the second way in.
 */
object DownloaderCodes {
    const val PACKAGE = "com.esaba.downloader"

    fun isInstalled(context: Context): Boolean =
        runCatching { context.packageManager.getPackageInfo(PACKAGE, 0); true }.getOrDefault(false)

    /** A code is digits only (the field takes nothing else), 4 to 7 long today: a little room either way. */
    fun isValid(code: String): Boolean = code.length in 3..10 && code.all { it.isDigit() }

    /** Hands [code] to Downloader. False = it could not be opened (not installed, or it refused both ways in). */
    fun open(context: Context, code: String): Boolean {
        for (address in listOf("downloader://$code", "https://aftv.news/$code")) {
            val opened = runCatching {
                context.startActivity(
                    Intent(Intent.ACTION_VIEW, Uri.parse(address)).setPackage(PACKAGE).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
                true
            }.getOrDefault(false)
            if (opened) return true
        }
        return false
    }

    /** Downloader's page on Google Play. False = no Google Play on this TV. */
    fun openStore(context: Context): Boolean = runCatching {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PACKAGE"))
                .setPackage("com.android.vending")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    }.getOrDefault(false)
}
