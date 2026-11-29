package lab.khome.feeder

import android.app.Activity
import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.database.Cursor
import android.database.MatrixCursor
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.util.Log
import android.widget.TextView
import androidx.tvprovider.media.tv.PreviewChannel
import androidx.tvprovider.media.tv.PreviewChannelHelper
import androidx.tvprovider.media.tv.PreviewProgram
import androidx.tvprovider.media.tv.TvContractCompat
import androidx.tvprovider.media.tv.WatchNextProgram
import java.io.File
import java.security.MessageDigest

const val TAG = "KHFEED"
fun log(s: String) { Log.i(TAG, s) }

fun Context.certDigests(pkg: String): List<String> = runCatching {
    val sigs = if (Build.VERSION.SDK_INT >= 28) {
        val info = packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNING_CERTIFICATES).signingInfo!!
        if (info.hasMultipleSigners()) info.apkContentsSigners else info.signingCertificateHistory
    } else {
        @Suppress("DEPRECATION") packageManager.getPackageInfo(pkg, PackageManager.GET_SIGNATURES).signatures
    }
    sigs!!.map { s -> MessageDigest.getInstance("SHA-256").digest(s.toByteArray()).joinToString("") { "%02x".format(it) } }
}.getOrElse { listOf("ERR $it") }

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply { text = "KH feeder"; textSize = 30f })
        run(intent)
    }
    override fun onNewIntent(intent: Intent) { super.onNewIntent(intent); run(intent) }

    private fun run(intent: Intent) {
        log("OPENED action=${intent.action} data=${intent.data} cmd=${intent.getStringExtra("cmd")}")
        runCatching {
            when (intent.getStringExtra("cmd")) {
                "publish" -> publish()
                // A row whose cards all open ANOTHER app, like the Philips TV service's "Live TV" (it opens the TV app):
                // `--es cmd foreign --es component pkg/.Activity`. Run Khome with `--es fakeSystem lab.khome.feeder`.
                "foreign" -> foreign(android.content.ComponentName.unflattenFromString(intent.getStringExtra("component") ?: return@runCatching)!!)
                "clear" -> clear()
                // The real contract of KHome's direct channel (KHOME-PLAN.md § 5), as KIPTV will speak it.
                "direct" -> {
                    val authority = intent.getStringExtra("to") ?: "com.kiptv.home.dev.shelf"
                    val shelfState = intent.getStringExtra("state") ?: "ok"
                    fun card(id: String, title: String, image: String, ratio: Double, progress: Double?, path: String) =
                        org.json.JSONObject().put("id", id).put("title", title).put("image", image).put("ratio", ratio)
                            .put("progress", progress ?: org.json.JSONObject.NULL).put("intent", link(path).toUri(Intent.URI_INTENT_SCHEME))
                    val json = org.json.JSONObject().put("v", 1).put("state", shelfState)
                    if (shelfState == "ok") {
                        // Pictures: files dropped into this app's cache by lab/feed-art.sh (real-looking art for judging the look).
                        val resume = listOf("Dune: Part Two" to 0.42, "Interstellar" to 0.8, "Oppenheimer" to 0.15, "The Batman" to 0.6)
                        val trending = listOf("Blade Runner 2049", "Inception", "Joker", "Furiosa", "Gladiator II", "John Wick 4")
                        val first = org.json.JSONArray()
                        resume.forEachIndexed { i, (title, done) -> first.put(card("cw${i + 1}", title, "content://lab.khome.feeder.art/wideD${i + 1}.jpg", 16.0 / 9, done, "play/movie/1${i + 1}")) }
                        val second = org.json.JSONArray()
                        trending.forEachIndexed { i, title -> second.put(card("t${i + 1}", title, "content://lab.khome.feeder.art/posterD${i + 1}.jpg", 2.0 / 3, null, "detail/movie/2${i + 1}")) }
                        json.put("sections", org.json.JSONArray()
                            .put(org.json.JSONObject().put("key", "continue").put("title", org.json.JSONObject.NULL).put("cards", first))
                            .put(org.json.JSONObject().put("key", "trending").put("title", "Trending").put("cards", second)))
                    }
                    val r = contentResolver.call(Uri.parse("content://$authority"), "shelf", json.toString(), null)
                    log("DIRECT state=$shelfState accepted=${r?.getBoolean("accepted")}")
                }
                "push" -> {
                    val r = contentResolver.call(Uri.parse("content://lab.khome.probe.inbox"), "push", "{\"cards\":3,\"t\":${System.currentTimeMillis()}}", null)
                    log("PUSH accepted=${r?.getBoolean("accepted")}")
                }
            }
        }.onFailure { log("CMD FAILED $it") }
    }

    private fun link(path: String) = Intent(this, MainActivity::class.java).setAction(Intent.ACTION_VIEW).setData(Uri.parse("khfeed://$path"))
    private fun art(name: String) = Uri.parse("content://lab.khome.feeder.art/$name")

    private fun publish() {
        val helper = PreviewChannelHelper(this)
        var channelId = helper.allChannels.firstOrNull { it.internalProviderId == "lab:row" }?.id
        if (channelId == null) {
            val logo = Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.BLUE) }
            channelId = helper.publishDefaultChannel(
                PreviewChannel.Builder().setDisplayName("Feeder row").setAppLinkIntent(link("open"))
                    .setInternalProviderId("lab:row").setLogo(logo).build())
        }
        log("PUBLISH channel=$channelId")
        for (i in 1..3) {
            helper.publishPreviewProgram(PreviewProgram.Builder().setChannelId(channelId).setWeight(10 - i)
                .setType(TvContractCompat.PreviewProgramColumns.TYPE_MOVIE).setTitle("Feeder film $i")
                .setPosterArtUri(art("poster$i.jpg")).setPosterArtAspectRatio(TvContractCompat.PreviewProgramColumns.ASPECT_RATIO_2_3)
                .setIntent(link("detail/movie/$i")).setInternalProviderId("lab:tr:$i").build())
        }
        for (i in 1..2) {
            helper.publishWatchNextProgram(WatchNextProgram.Builder()
                .setType(TvContractCompat.PreviewProgramColumns.TYPE_MOVIE)
                .setWatchNextType(TvContractCompat.WatchNextPrograms.WATCH_NEXT_TYPE_CONTINUE)
                .setTitle("Feeder resume $i").setPosterArtUri(art("wide$i.jpg"))
                .setPosterArtAspectRatio(TvContractCompat.PreviewProgramColumns.ASPECT_RATIO_16_9)
                .setIntent(link("play/movie/$i")).setInternalProviderId("lab:cw:$i")
                .setLastEngagementTimeUtcMillis(System.currentTimeMillis())
                .setLastPlaybackPositionMillis(600_000).setDurationMillis(5_400_000).build())
        }
        log("PUBLISH done")
    }

    private fun foreign(target: android.content.ComponentName) {
        val helper = PreviewChannelHelper(this)
        val channelId = helper.allChannels.firstOrNull { it.internalProviderId == "lab:foreign" }?.id
            ?: helper.publishChannel(PreviewChannel.Builder().setDisplayName("Lab live").setAppLinkIntent(link("open"))
                .setInternalProviderId("lab:foreign").setLogo(Bitmap.createBitmap(128, 128, Bitmap.Config.ARGB_8888).apply { eraseColor(Color.RED) }).build())
        for (i in 1..4) {
            val open = Intent(Intent.ACTION_VIEW, Uri.parse("content://android.media.tv/channel/$i")).setComponent(target)
            helper.publishPreviewProgram(PreviewProgram.Builder().setChannelId(channelId).setWeight(10 - i)
                .setType(TvContractCompat.PreviewProgramColumns.TYPE_CHANNEL).setTitle("Lab channel $i").setLive(true)
                .setPosterArtUri(art("wide$i.jpg")).setPosterArtAspectRatio(TvContractCompat.PreviewProgramColumns.ASPECT_RATIO_16_9)
                .setIntent(open).setInternalProviderId("lab:fx:$i").build())
        }
        helper.allChannels.firstOrNull { it.id == channelId }?.let { if (!it.isBrowsable) runCatching { TvContractCompat.requestChannelBrowsable(this, channelId) } }
        log("FOREIGN channel=$channelId for $target")
    }

    private fun clear() {
        val a = contentResolver.delete(TvContractCompat.WatchNextPrograms.CONTENT_URI, null, null)
        val b = contentResolver.delete(TvContractCompat.PreviewPrograms.CONTENT_URI, null, null)
        log("CLEAR watchNext=$a preview=$b")
    }
}

open class ShelfProvider : ContentProvider() {
    override fun onCreate() = true
    protected fun cards(): Cursor = MatrixCursor(arrayOf("id", "kind", "title", "image", "link", "position", "duration")).apply {
        addRow(arrayOf("cw:1", "continue", "Feeder resume 1", "content://lab.khome.feeder.art/wide1.jpg", "khfeed://play/movie/1", 600000, 5400000))
        addRow(arrayOf("tr:1", "trending", "Feeder film 1", "content://lab.khome.feeder.art/poster1.jpg", "khfeed://detail/movie/1", 0, 0))
    }
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? {
        log("SHELF(signature permission) query from ${context!!.packageManager.getPackagesForUid(Binder.getCallingUid())?.toList()}")
        return cards()
    }
    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}

/** No manifest permission: accepts only callers whose certificate is in the allow-list (here: our own). */
class CheckedShelfProvider : ShelfProvider() {
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? {
        val ctx = context!!
        val callers = ctx.packageManager.getPackagesForUid(Binder.getCallingUid()).orEmpty()
        val allowed = ctx.certDigests(ctx.packageName).toSet()
        val ok = callers.any { ctx.certDigests(it).toSet().intersect(allowed).isNotEmpty() }
        log("SHELF(cert check) query from ${callers.toList()} allowed=$ok")
        if (!ok) throw SecurityException("caller not signed by a known certificate")
        return cards()
    }
}

class ArtProvider : ContentProvider() {
    override fun onCreate() = true
    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val name = uri.lastPathSegment ?: "x.jpg"
        val file = File(context!!.cacheDir, name)
        if (!file.exists()) {
            val wide = name.startsWith("wide")
            val bmp = Bitmap.createBitmap(if (wide) 640 else 400, if (wide) 360 else 600, Bitmap.Config.ARGB_8888)
            Canvas(bmp).apply {
                drawColor(Color.rgb(20, 60 + name.hashCode().and(0x7f), 120))
                drawText(name, 30f, 120f, Paint().apply { color = Color.WHITE; textSize = 48f })
            }
            file.outputStream().use { bmp.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        }
        return ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
    }
    override fun getType(uri: Uri) = "image/jpeg"
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(uri: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
