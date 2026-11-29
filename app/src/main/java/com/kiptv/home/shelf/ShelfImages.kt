package com.kiptv.home.shelf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

/**
 * The pictures of the shelf cards. KHome's own small loader instead of an image library:
 * what it needs is little (http(s) and content:// pictures, decoded at card size into graphics
 * memory, a bounded memory cache, a bounded file cache for the network ones) and every megabyte
 * of a Home counts. Works only when a card on screen asks: no prefetch, nothing in the background.
 */
class ShelfImages(private val context: Context) {
    private val dir = File(context.cacheDir, "shelf").apply { mkdirs() }
    private val gate = Semaphore(3)
    private val memory = object : LruCache<String, ImageBitmap>(MEMORY_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4 / 1024
    }
    private var writesSincePrune = 0

    fun cached(uri: String, widthPx: Int, heightPx: Int): ImageBitmap? = memory.get(key(uri, widthPx, heightPx))

    suspend fun load(uri: String, widthPx: Int, heightPx: Int): ImageBitmap? {
        val key = key(uri, widthPx, heightPx)
        memory.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            gate.withPermit {
                memory.get(key) ?: runCatching {
                    val bytes = bytesOf(uri) ?: return@runCatching null
                    decode(bytes, widthPx, heightPx)?.asImageBitmap()?.also { memory.put(key, it) }
                }.getOrNull()
            }
        }
    }

    /** Two at most: the one shown and the one it is replacing. */
    private val backdrops = LruCache<String, ImageBitmap>(2)

    fun cachedBackdrop(uri: String, rtl: Boolean): ImageBitmap? = backdrops.get(backdropKey(uri, rtl))

    /**
     * A wide picture as the Top Shelf's backdrop: cut to the shelf's shape, darkened on the side where the
     * text sits and faded to nothing at the bottom — all drawn into the picture ONCE, here. On screen it is
     * then a single image with nothing over it: no gradient layer, nothing computed per frame.
     */
    suspend fun backdrop(uri: String, rtl: Boolean): ImageBitmap? {
        val key = backdropKey(uri, rtl)
        backdrops.get(key)?.let { return it }
        return withContext(Dispatchers.IO) {
            gate.withPermit {
                backdrops.get(key) ?: runCatching {
                    val bytes = bytesOf(uri) ?: return@runCatching null
                    finishBackdrop(bytes, rtl)?.asImageBitmap()?.also { backdrops.put(key, it) }
                }.getOrNull()
            }
        }
    }

    private fun backdropKey(uri: String, rtl: Boolean) = (if (rtl) "rtl " else "ltr ") + uri

    private fun finishBackdrop(bytes: ByteArray, rtl: Boolean): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= BACKDROP_W && bounds.outHeight / (sample * 2) >= BACKDROP_H) sample *= 2
        val source = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val w = BACKDROP_W.toFloat(); val h = BACKDROP_H.toFloat()
        val out = Bitmap.createBitmap(BACKDROP_W, BACKDROP_H, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        // Fill the shape; what does not fit is cut mostly from the bottom (faces and titles sit high).
        val scale = maxOf(w / source.width, h / source.height)
        val dw = source.width * scale; val dh = source.height * scale
        val left = (w - dw) / 2f; val top = (h - dh) * 0.25f
        canvas.drawBitmap(source, null, RectF(left, top, left + dw, top + dh), paint)
        source.recycle()
        // Darker where the title is written (the start side), and a little at the top for the clock.
        val from = if (rtl) w else 0f; val to = if (rtl) w * 0.36f else w * 0.64f
        paint.shader = LinearGradient(from, 0f, to, 0f, 0xD9000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = LinearGradient(0f, 0f, 0f, h * 0.22f, 0x73000000, 0x00000000, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h * 0.22f, paint)
        // Fades out below: the dock and the page colour take over with no edge.
        paint.shader = LinearGradient(0f, h * 0.46f, 0f, h * 0.97f, 0xFF000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN)
        canvas.drawRect(0f, 0f, w, h, paint)
        // Into graphics memory, like every other picture of the Home.
        return out.copy(Bitmap.Config.HARDWARE, false).also { out.recycle() }
    }

    private fun key(uri: String, w: Int, h: Int) = "$w×$h $uri"

    private fun bytesOf(uri: String): ByteArray? {
        val parsed = Uri.parse(uri)
        return when (parsed.scheme) {
            // Another app's own picture (KIPTV serves its cards this way): local, read as it is.
            "content", "android.resource" -> context.contentResolver.openInputStream(parsed)?.use { it.readBytesCapped() }
            "http", "https" -> {
                val file = File(dir, sha(uri))
                if (file.exists()) {
                    file.setLastModified(System.currentTimeMillis())
                    file.readBytes()
                } else {
                    download(uri)?.also { bytes ->
                        runCatching { file.writeBytes(bytes) }
                        if (++writesSincePrune >= PRUNE_EVERY) { writesSincePrune = 0; prune() }
                    }
                }
            }
            else -> null
        }
    }

    private fun download(url: String): ByteArray? {
        val connection = URL(url).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 6_000
            connection.readTimeout = 8_000
            connection.instanceFollowRedirects = true
            if (connection.responseCode !in 200..299) null else connection.inputStream.use { it.readBytesCapped() }
        } finally {
            connection.disconnect()
        }
    }

    /** A card picture is a few hundred kB; anything huge is not one. */
    private fun java.io.InputStream.readBytesCapped(): ByteArray? {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(16 * 1024)
        while (true) {
            val n = read(buffer)
            if (n < 0) break
            out.write(buffer, 0, n)
            if (out.size() > MAX_BYTES) return null
        }
        return out.toByteArray()
    }

    private fun decode(bytes: ByteArray, widthPx: Int, heightPx: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        // The largest power of two that still leaves the picture at least as big as the card.
        while (bounds.outWidth / (sample * 2) >= widthPx && bounds.outHeight / (sample * 2) >= heightPx) sample *= 2
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.HARDWARE
        }
        return BitmapFactory.decodeByteArray(bytes, 0, bytes.size, options)
    }

    /** Keeps the file cache under its limit, oldest use first. */
    private fun prune() {
        val files = dir.listFiles()?.sortedBy { it.lastModified() } ?: return
        var total = files.sumOf { it.length() }
        for (file in files) {
            if (total <= DISK_BYTES) break
            total -= file.length()
            file.delete()
        }
    }

    private fun sha(text: String): String =
        MessageDigest.getInstance("SHA-1").digest(text.toByteArray()).joinToString("") { "%02x".format(it) }

    private companion object {
        const val MEMORY_KB = 16 * 1024
        /** The shelf's backdrop: 960 x 420 dp of screen, kept a little over half its 1080p size (2 MB, and the picture is behind text). */
        const val BACKDROP_W = 1120
        const val BACKDROP_H = 490
        const val DISK_BYTES = 40L * 1024 * 1024
        const val MAX_BYTES = 6 * 1024 * 1024
        const val PRUNE_EVERY = 40
    }
}
