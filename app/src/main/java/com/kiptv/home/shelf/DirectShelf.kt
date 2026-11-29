package com.kiptv.home.shelf

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.database.Cursor
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONObject
import java.io.File
import java.security.MessageDigest

/**
 * The direct channel: an app of ours (KIPTV) hands KHome its shelf, instead of KHome reading it from the
 * system's TV provider. KIPTV pushes when its shelf changes — it works that out anyway while it is open —
 * and KHome keeps the last copy on disk: neither app wakes the other, nothing runs in the background.
 *
 * The contract (JSON, version 1):
 *   { "v": 1, "state": "ok" | "signed_out" | "locked" | "no_playlist",
 *     "sections": [ { "key": "...", "title": "..." | null,
 *                     "cards": [ { "id", "title", "detail"?, "image"?, "ratio", "progress"?, "live"?, "intent" } ] } ] }
 * "intent" is the same text form the TV provider rows use (Intent.toUri), opened with the same care.
 *
 * ⚠️ A playlist locked with the account PIN sends state "locked" and no sections: KHome then DELETES its
 * copy and shows nothing of that playlist. Outside KIPTV a locked playlist is empty — KIPTV's rule.
 */
class DirectShelf private constructor(private val context: Context) {
    class Snapshot(val state: String, val sections: List<ShelfSection>)

    private val dir = File(context.filesDir, "direct").apply { mkdirs() }
    private val state = MutableStateFlow(load())

    /** By package. An app present here speaks for itself: its TV-provider rows are not shown beside it. */
    val snapshots: StateFlow<Map<String, Snapshot>> = state

    /** False when the text is not a shelf this version understands (nothing changes then). */
    fun accept(packageName: String, json: String): Boolean {
        val snapshot = parse(packageName, json) ?: return false
        val file = File(dir, "$packageName.json")
        if (snapshot.state == STATE_OK) {
            runCatching { file.writeText(json) }
        } else {
            // Locked, signed out, no playlist: no copy of anything stays on disk.
            file.delete()
        }
        state.value = state.value + (packageName to snapshot)
        return true
    }

    /** The app was uninstalled: its shelf goes with it. */
    fun forget(packageName: String) {
        File(dir, "$packageName.json").delete()
        state.value = state.value - packageName
    }

    private fun load(): Map<String, Snapshot> = try {
        dir.listFiles().orEmpty().mapNotNull { file ->
            val pkg = file.name.removeSuffix(".json")
            parse(pkg, file.readText())?.let { pkg to it }
        }.toMap()
    } catch (_: Exception) {
        emptyMap()
    }

    private fun parse(packageName: String, json: String): Snapshot? = try {
        if (json.length > MAX_CHARS) null else JSONObject(json).let { root ->
            if (root.optInt("v") != 1) return null
            val shelfState = root.optString("state", STATE_OK)
            val sections = ArrayList<ShelfSection>()
            val array = root.optJSONArray("sections")
            if (shelfState == STATE_OK && array != null) {
                for (i in 0 until minOf(array.length(), MAX_SECTIONS)) {
                    val section = array.optJSONObject(i) ?: continue
                    val cards = ArrayList<ShelfCard>()
                    val list = section.optJSONArray("cards") ?: continue
                    for (j in 0 until minOf(list.length(), MAX_CARDS)) {
                        val card = list.optJSONObject(j) ?: continue
                        val intent = card.optString("intent").takeIf { it.isNotBlank() } ?: continue
                        val image = card.optString("image").takeIf { it.startsWith("content://") || it.startsWith("https://") || it.startsWith("http://") }
                        cards += ShelfCard(
                            id = "direct:$packageName:${card.optString("id", "$i-$j")}",
                            packageName = packageName,
                            title = card.optString("title").take(200),
                            detail = card.optString("detail").takeIf { it.isNotBlank() }?.take(60),
                            image = image,
                            ratio = card.optDouble("ratio", 16.0 / 9.0).toFloat().coerceIn(0.4f, 3f),
                            progress = if (card.has("progress") && !card.isNull("progress")) card.optDouble("progress", 0.0).toFloat().coerceIn(0f, 1f) else null,
                            live = card.optBoolean("live", false),
                            intentUri = intent,
                        )
                    }
                    if (cards.isNotEmpty()) {
                        val title = if (section.isNull("title")) null else section.optString("title").takeIf { it.isNotBlank() }?.take(80)
                        sections += ShelfSection("direct:${section.optString("key", i.toString())}", title, cards)
                    }
                }
            }
            Snapshot(shelfState, sections)
        }
    } catch (_: Exception) {
        null
    }

    companion object {
        const val STATE_OK = "ok"

        @Volatile private var instance: DirectShelf? = null

        /**
         * The one shelf store of the process. Asked for here, not taken from the Application object: a shelf
         * can arrive while KHome is still starting (the system creates the provider, and may deliver the
         * call, before `Application.onCreate` has run) and must be accepted all the same.
         */
        fun get(context: Context): DirectShelf =
            instance ?: synchronized(this) { instance ?: DirectShelf(context.applicationContext).also { instance = it } }

        private const val MAX_CHARS = 400_000
        private const val MAX_SECTIONS = 6
        private const val MAX_CARDS = 24
    }
}

/** Who may hand KHome a shelf: apps signed with one of our keys. */
object TrustedApps {
    /** SHA-256 of KIPTV's two signing certificates: as Google Play signs it, and its APKs outside Play. */
    private val KIPTV_CERTIFICATES = setOf(
        "54fd53e897811c2ae449e81a89e24c338ed53b6db72c4e80486be03cecfb0f41",
        "9261f05143427d09076a6e417f04c5c6e04ea91286e5d3b11cd3e5614859ed00",
    )

    /** The trusted package behind [uid], or null. A build of KHome also trusts whoever signed KHome itself (development). */
    fun trustedPackage(context: Context, uid: Int): String? {
        val trusted = KIPTV_CERTIFICATES + certificates(context, context.packageName)
        return context.packageManager.getPackagesForUid(uid).orEmpty()
            .firstOrNull { it != context.packageName && certificates(context, it).any(trusted::contains) }
    }

    private fun certificates(context: Context, packageName: String): Set<String> = try {
        val signatures = if (Build.VERSION.SDK_INT >= 28) {
            val info = context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo
            // An app signed by several keys at once is none of ours; a rotated key counts with its history.
            if (info == null || info.hasMultipleSigners()) emptyArray() else info.signingCertificateHistory
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNATURES).signatures
        }
        signatures.orEmpty().mapTo(HashSet()) { signature ->
            MessageDigest.getInstance("SHA-256").digest(signature.toByteArray()).joinToString("") { "%02x".format(it) }
        }
    } catch (_: Exception) {
        emptySet()
    }
}

/** The door of the direct channel. `call("hello")` says whether the caller is accepted; `call("shelf", json)` hands a shelf. */
class DirectShelfProvider : ContentProvider() {
    override fun onCreate(): Boolean = true

    override fun call(method: String, arg: String?, extras: Bundle?): Bundle {
        val context = context ?: return reply(false)
        val caller = TrustedApps.trustedPackage(context, Binder.getCallingUid()) ?: return reply(false)
        return try {
            when (method) {
                "hello" -> reply(true)
                "shelf" -> reply(arg != null && DirectShelf.get(context).accept(caller, arg))
                else -> reply(false)
            }
        } catch (_: Exception) {
            reply(false)
        }
    }

    private fun reply(accepted: Boolean) = Bundle().apply {
        putInt("v", 1)
        putBoolean("accepted", accepted)
    }

    override fun query(uri: Uri, projection: Array<out String>?, selection: String?, selectionArgs: Array<out String>?, sortOrder: String?): Cursor? = null
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
    override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
}
