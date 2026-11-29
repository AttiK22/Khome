package com.kiptv.home.apps

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.drawable.Drawable
import android.util.LruCache
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import com.kiptv.home.R
import com.kiptv.home.design.PageMesh
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

/**
 * The picture of each app tile, at the one size the Home draws it.
 *
 * Asking an app for its banner means opening that app's resources: slow on a TV, and the
 * result is larger than needed. So each banner is drawn once at tile size, kept as a file,
 * and from then on read back as a ready-made bitmap that lives in graphics memory.
 * An app with no TV banner (a phone app installed by hand) gets its icon, large, on its own colour; a banner
 * written edge to edge gets margins; the TV's own apps (the aerial, the USB player…) get KHome's drawing
 * ([SystemArt]). Nothing of another brand is shipped in KHome: every picture comes from the app itself (a device's
 * logo on an input's tile, from the "KHome Loghi" add-on when it is installed: DeviceLogos).
 */
class BannerStore(private val context: Context) {
    private val dir = File(context.cacheDir, "banners").apply { mkdirs() }
    private val gate = Semaphore(2)
    private val memory = object : LruCache<String, ImageBitmap>(MEMORY_KB) {
        override fun sizeOf(key: String, value: ImageBitmap): Int = value.width * value.height * 4 / 1024
    }

    /** Each app's picture as a tiny blurred field of its colours (48 x 27): all that is kept per app. */
    private val fields = mutableStateMapOf<String, IntArray>()
    private val ambients = LruCache<String, ImageBitmap>(4)

    /** Observable: true once the colours of this app are known (its tile picture has been loaded). */
    fun hasAmbient(entry: AppEntry): Boolean = key(entry) in fields

    /**
     * The page behind the Home when this app is under the cursor: Apple TV's dark field (PageMesh) with a
     * little of the app's own colours in it. Made here, small, the first time the app takes the focus, then
     * stretched over the screen by the graphics chip (one quad, nothing computed while it is shown). Only
     * the last few are kept. Null until the tile picture has been loaded.
     */
    suspend fun ambient(entry: AppEntry): ImageBitmap? {
        val key = key(entry)
        ambients.get(key)?.let { return it }
        val field = fields[key] ?: return null
        return withContext(Dispatchers.Default) {
            PageMesh.render(field, AMBIENT_W, AMBIENT_H).asImageBitmap().also { ambients.put(key, it) }
        }
    }

    /**
     * How a tile's picture is cut: its size in pixels (at the focus zoom, so the focused tile is sharp), its
     * corners and the hair of light along its edge. Both are part of the picture: a TV's graphics chip pays for
     * a rounded cut and an outline at every frame, for every tile (measured on the Philips: 3-4 ms a frame).
     */
    data class Plate(val width: Int, val height: Int, val radius: Float, val edge: Float, val look: String = "glass") {
        /** The look is part of the name only when it changes the picture (Paper draws folders and Settings its own way). */
        val tag: String get() = "${width}x$height-r${radius.roundToInt()}" + if (look == "glass") "" else "-$look"
    }

    /** KHome's face, for the words drawn into a picture (an input's name). */
    private val font: android.graphics.Typeface? by lazy { runCatching { context.resources.getFont(R.font.google_sans_flex_medium) }.getOrNull() }

    private val tones = HashMap<String, androidx.compose.ui.graphics.Color>()

    /**
     * The page of the Paper look when this app is under the cursor: one very dark tone of the app's own colour
     * (Google's "dynamic colour"). Null until the app's colours are known (read in composition: it then shows).
     */
    fun tone(entry: AppEntry): androidx.compose.ui.graphics.Color? {
        val key = key(entry)
        tones[key]?.let { return it }
        val field = fields[key] ?: return null
        var r = 0L; var g = 0L; var b = 0L
        for (p in field) { r += Color.red(p); g += Color.green(p); b += Color.blue(p) }
        val n = field.size.coerceAtLeast(1)
        val hsv = FloatArray(3)
        Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (b / n).toInt(), hsv)
        // Google's dark surfaces keep the colour faint: little saturation, very dark.
        hsv[1] = minOf(hsv[1] * 0.6f, 0.35f)
        hsv[2] = 0.13f
        return androidx.compose.ui.graphics.Color(Color.HSVToColor(hsv)).also { tones[key] = it }
    }

    /** The look changed: the pictures cut for the other one are not needed any more (they would double the cache). */
    fun lookChanged() {
        memory.evictAll()
        heroes.evictAll()
    }

    /** Already in memory: lets a tile show its picture in the very first frame. */
    fun cached(entry: AppEntry, plate: Plate): ImageBitmap? = memory.get(plateKey(entry, plate))

    suspend fun load(entry: AppEntry, plate: Plate): ImageBitmap? {
        val key = key(entry)
        val name = plateKey(entry, plate)
        memory.get(name)?.let { return it }
        return withContext(Dispatchers.IO) {
            gate.withPermit {
                memory.get(name) ?: runCatching {
                    val file = File(dir, "$name.png")
                    if (!file.exists()) {
                        val drawn = render(entry, plate) ?: return@runCatching null
                        file.outputStream().use { drawn.compress(Bitmap.CompressFormat.PNG, 100, it) }
                        drawn.recycle()
                        prune(fileSafe(entry.packageName), keep = key)
                    }
                    if (key !in fields) {
                        BitmapFactory.decodeFile(file.path, BitmapFactory.Options().apply { inSampleSize = 4 })?.let { small ->
                            fields[key] = colourField(small)
                            small.recycle()
                        }
                    }
                    val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.HARDWARE }
                    BitmapFactory.decodeFile(file.path, options)?.asImageBitmap()?.also { memory.put(name, it) }
                }.getOrNull()
            }
        }
    }

    private val heroes = LruCache<String, ImageBitmap>(3)

    fun cachedHero(entry: AppEntry, look: String = "glass"): ImageBitmap? = heroes.get(key(entry) + look)

    /**
     * The app's icon, large, for the Top Shelf of an app that offers nothing (Apple TV shows the app's own
     * mark there). Asked from the app at the highest density it has; a modern (adaptive) icon is cut as a
     * rounded square, like the tiles. Not kept on disk: three in memory, drawn again when needed.
     */
    suspend fun hero(entry: AppEntry, look: String = "glass"): ImageBitmap? {
        val key = key(entry) + look
        heroes.get(key)?.let { return it }
        if (entry.promo || entry.isFolder) return null
        return withContext(Dispatchers.IO) {
            gate.withPermit {
                heroes.get(key) ?: runCatching { renderHero(entry, look)?.asImageBitmap()?.also { heroes.put(key, it) } }.getOrNull()
            }
        }
    }

    private fun renderHero(entry: AppEntry, look: String = "glass"): Bitmap? {
        if (entry.settings) return SettingsArt.hero(HERO, HERO_PAD, paper = look == "paper").let { it.copy(Bitmap.Config.HARDWARE, false).also { _ -> it.recycle() } }
        entry.role?.let { role -> return SystemArt.hero(role, HERO, HERO_PAD, paper = look == "paper").let { it.copy(Bitmap.Config.HARDWARE, false).also { _ -> it.recycle() } } }
        entry.input?.let { source ->
            // An input: its device's logo (or the drawing of its kind) on its own tone (SettingsArt.inputHero).
            val logo = entry.logo?.let { com.kiptv.home.system.DeviceLogos.drawable(context, it) }
            return SettingsArt.inputHero(HERO, HERO_PAD, source.label, logo, paper = look == "paper").let { it.copy(Bitmap.Config.HARDWARE, false).also { _ -> it.recycle() } }
        }
        val pm = context.packageManager
        val info = try { pm.getActivityInfo(entry.component, 0) } catch (_: PackageManager.NameNotFoundException) { return null }
        val resource = info.iconResource
        val icon: Drawable = runCatching {
            if (resource != 0) pm.getResourcesForApplication(info.applicationInfo).getDrawableForDensity(resource, android.util.DisplayMetrics.DENSITY_XXXHIGH, null) else null
        }.getOrNull() ?: info.loadIcon(pm) ?: return null
        // The icon, with room around it for its own soft shadow (drawn here, once).
        val size = HERO
        val pad = HERO_PAD
        val full = size + pad * 2
        val bitmap = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val square = android.graphics.RectF(pad.toFloat(), pad.toFloat(), (pad + size).toFloat(), (pad + size).toFloat())
        val corner = size * 0.225f
        val adaptive = icon as? android.graphics.drawable.AdaptiveIconDrawable
        // A plain picture that fills its square (an old-style TV icon) gets the same rounded corners; one with
        // a shape of its own (transparent around it) is left as it is, and so is its shadow's shape.
        val probe = Bitmap.createBitmap(24, 24, Bitmap.Config.ARGB_8888)
        if (adaptive == null) { icon.setBounds(0, 0, 24, 24); icon.draw(Canvas(probe)) }
        val fillsSquare = adaptive != null || (Color.alpha(probe.getPixel(0, 0)) > 200 && Color.alpha(probe.getPixel(23, 23)) > 200)
        probe.recycle()
        if (fillsSquare) {
            val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x8C000000.toInt()
                maskFilter = android.graphics.BlurMaskFilter(pad * 0.42f, android.graphics.BlurMaskFilter.Blur.NORMAL)
            }
            canvas.drawRoundRect(android.graphics.RectF(square.left, square.top + pad * 0.3f, square.right, square.bottom + pad * 0.3f), corner, corner, shadow)
            canvas.save()
            canvas.clipPath(android.graphics.Path().apply { addRoundRect(square, corner, corner, android.graphics.Path.Direction.CW) })
            if (adaptive != null) {
                // The two layers are half as large again as what shows of them.
                val extra = size / 4
                adaptive.background?.let { it.setBounds(pad - extra, pad - extra, pad + size + extra, pad + size + extra); it.draw(canvas) }
                adaptive.foreground?.let { it.setBounds(pad - extra, pad - extra, pad + size + extra, pad + size + extra); it.draw(canvas) }
            } else {
                icon.setBounds(pad, pad, pad + size, pad + size)
                icon.draw(canvas)
            }
            canvas.restore()
        } else {
            icon.setBounds(pad, pad, pad + size, pad + size)
            icon.draw(canvas)
        }
        return bitmap.copy(Bitmap.Config.HARDWARE, false).also { bitmap.recycle() }
    }

    /** Also a file name: an input's id has a "/" in it ("pkg/.Service"), which a file name cannot. */
    private fun key(entry: AppEntry) = "${fileSafe(entry.packageName)}-${entry.versionKey}-$ART_REV"
    private fun fileSafe(name: String) = name.replace('/', '_')
    private fun plateKey(entry: AppEntry, plate: Plate) = "${key(entry)}-${plate.tag}"

    /** The app's picture filling the plate, then cut to its rounded shape with its edge of light. */
    private fun render(entry: AppEntry, plate: Plate): Bitmap? {
        val square = renderSquare(entry, plate.width, plate.height, plate.look) ?: return null
        val out = Bitmap.createBitmap(plate.width, plate.height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(out)
        val fill = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = BitmapShader(square, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawRoundRect(RectF(0f, 0f, plate.width.toFloat(), plate.height.toFloat()), plate.radius, plate.radius, fill)
        // Always a hair of an edge: a black tile must not melt into a dark page.
        val half = plate.edge / 2f
        val edge = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = plate.edge; color = EDGE }
        canvas.drawRoundRect(RectF(half, half, plate.width - half, plate.height - half), plate.radius - half, plate.radius - half, edge)
        square.recycle()
        return out
    }

    private fun renderSquare(entry: AppEntry, width: Int, height: Int, look: String = "glass"): Bitmap? {
        if (entry.settings) return SettingsArt.tile(width, height, paper = look == "paper")
        entry.input?.let {
            val logo = entry.logo?.let { brand -> com.kiptv.home.system.DeviceLogos.drawable(context, brand) }
            return SettingsArt.input(width, height, entry.label, it.label, font, paper = look == "paper", logo = logo, port = it.port)
        }
        entry.folder?.let { return renderFolder(it, width, height, paper = look == "paper") }
        if (entry.promo) {
            // KIPTV is not installed: its banner comes from KHome's own resources (a copy, scripts/make_kiptv_promo.py).
            val banner = BitmapFactory.decodeResource(context.resources, R.drawable.kiptv_banner) ?: return null
            return Bitmap.createScaledBitmap(banner, width, height, true).also { if (it !== banner) banner.recycle() }
        }
        entry.role?.let { return SystemArt.tile(it, width, height, paper = look == "paper") }
        val pm = context.packageManager
        val info = try { pm.getActivityInfo(entry.component, 0) } catch (_: PackageManager.NameNotFoundException) { return null }
        val banner: Drawable? = info.loadBanner(pm) ?: info.applicationInfo.loadBanner(pm)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val bw = banner?.intrinsicWidth?.takeIf { it > 0 } ?: width
        val bh = banner?.intrinsicHeight?.takeIf { it > 0 } ?: height
        // Some makers give a square icon as the "banner": cut to 16:9 it lost its top and bottom. It is an icon.
        if (banner != null && bw >= bh * SQUARE_BANNER) {
            canvas.drawColor(Color.BLACK)
            // Fill the tile, keeping the banner's proportions (they are 16:9 by rule, not always in fact).
            val scale = maxOf(width / bw.toFloat(), height / bh.toFloat())
            val w = (bw * scale).toInt()
            val h = (bh * scale).toInt()
            // KIPTV's and KHome's banners are drawn for this tile already.
            val frame = if (entry.packageName.startsWith("com.kiptv.")) null else frame(banner, w, h, width, height)
            if (frame == null) {
                banner.setBounds((width - w) / 2, (height - h) / 2, (width + w) / 2, (height + h) / 2)
                banner.draw(canvas)
            } else {
                // A name written edge to edge on a plain ground: the same banner, smaller, on its own ground,
                // so the name has the margins a tile needs (its colours and drawing untouched).
                canvas.drawColor(frame.ground)
                val sw = w * frame.scale
                val sh = h * frame.scale
                val left = width / 2f - frame.centerX * sw
                val top = height / 2f - frame.centerY * sh
                banner.setBounds(left.roundToInt(), top.roundToInt(), (left + sw).roundToInt(), (top + sh).roundToInt())
                banner.draw(canvas)
            }
        } else {
            iconTile(canvas, banner ?: info.loadIcon(pm) ?: return null, width, height)
        }
        return bitmap
    }

    /** How a banner is drawn again: on [ground], [scale] times as large, its content's centre at the tile's. */
    private class Frame(val ground: Int, val scale: Float, val centerX: Float, val centerY: Float)

    /**
     * A banner whose writing runs to its edges (TiviMate's, YouTube Music's) on a plain ground: how to give it
     * room. Null for every other banner — a picture, a ground that changes, writing that already has room — which
     * is drawn as it is. Looked at once, small, when the tile picture is made (then the picture is kept).
     */
    private fun frame(banner: Drawable, w: Int, h: Int, width: Int, height: Int): Frame? {
        val pw = PROBE_W
        val ph = (PROBE_W * height / width.toFloat()).roundToInt().coerceAtLeast(8)
        val probe = Bitmap.createBitmap(pw, ph, Bitmap.Config.ARGB_8888)
        val sx = pw / width.toFloat()
        banner.setBounds(((width - w) / 2 * sx).roundToInt(), ((height - h) / 2 * sx).roundToInt(), ((width + w) / 2 * sx).roundToInt(), ((height + h) / 2 * sx).roundToInt())
        // On black, as the tile draws it: a transparent ground reads as the black it is shown on.
        probe.eraseColor(Color.BLACK)
        banner.draw(Canvas(probe))
        val pixels = IntArray(pw * ph)
        probe.getPixels(pixels, 0, pw, 0, 0, pw, ph)
        probe.recycle()
        // The ground: the top and bottom bands, if they are all one colour (not the sides: writing that runs to
        // the edges crosses them — that is exactly the banner looked for).
        var r = 0L; var g = 0L; var b = 0L; var n = 0
        fun ring(x: Int, y: Int) = y < 2 || y >= ph - 2
        for (y in 0 until ph) for (x in 0 until pw) if (ring(x, y)) { val p = pixels[y * pw + x]; r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++ }
        val ground = Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
        var even = 0
        for (y in 0 until ph) for (x in 0 until pw) if (ring(x, y) && distance(pixels[y * pw + x], ground) <= GROUND_TOLERANCE) even++
        if (even < n * 0.92f) return null
        // What stands out of the ground, and where.
        var x0 = pw; var y0 = ph; var x1 = -1; var y1 = -1
        for (y in 0 until ph) for (x in 0 until pw) if (distance(pixels[y * pw + x], ground) > CONTENT_THRESHOLD) {
            if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
        }
        if (x1 < 0) return null
        val cw = (x1 - x0 + 1) / pw.toFloat()
        val ch = (y1 - y0 + 1) / ph.toFloat()
        // A picture that fills the banner is not writing to give room to.
        if (cw * ch > 0.6f) return null
        // Measured on the real banners (2026-11-29): TiviMate leaves 7% at the sides, YouTube Music 9%, Netflix 10%
        // (fine to the eye), IPTVX 12%, YouTube 14%. Under 10% the writing crowds the tile's round corners.
        val tight = minOf(x0, pw - 1 - x1) < pw * 0.10f || minOf(y0, ph - 1 - y1) < ph * 0.10f
        if (!tight) return null
        val scale = minOf(FRAME_W / cw, FRAME_H / ch, 1f)
        if (scale > 0.97f) return null
        // The content's centre, in the banner's own measure (the banner is drawn [w] x [h], centred on the tile).
        val cx = ((x0 + x1 + 1) / 2f / sx - (width - w) / 2f) / w
        val cy = ((y0 + y1 + 1) / 2f / sx - (height - h) / 2f) / h
        return Frame(ground, scale, cx, cy)
    }

    private fun distance(a: Int, b: Int): Int =
        maxOf(kotlin.math.abs(Color.red(a) - Color.red(b)), kotlin.math.abs(Color.green(a) - Color.green(b)), kotlin.math.abs(Color.blue(a) - Color.blue(b)))

    /**
     * An app without a TV banner (a phone app, or a maker's square "banner"): its icon, large, on its own colour.
     * A modern icon gives its two layers: the ground fills the tile, the drawing stands in the middle. An old one
     * that fills its square, or a shape that is mostly one colour, gets that colour as the tile, so its edge melts
     * away. Anything else: on its colour darkened, as before.
     */
    private fun iconTile(canvas: Canvas, icon: Drawable, width: Int, height: Int) {
        val adaptive = icon as? android.graphics.drawable.AdaptiveIconDrawable
        if (adaptive != null && adaptive.background != null) {
            // The ground layer as a square as wide as the tile (it is a colour or a soft picture), centred.
            adaptive.background?.let { it.setBounds(0, (height - width) / 2, width, (height + width) / 2); it.draw(canvas) }
            // The drawing layer: its visible middle (72 of 108) takes three quarters of the tile's height.
            val fg = (height * 1.125f).roundToInt()
            adaptive.foreground?.let { it.setBounds((width - fg) / 2, (height - fg) / 2, (width + fg) / 2, (height + fg) / 2); it.draw(canvas) }
            return
        }
        val side = ICON_PROBE
        val probe = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        icon.setBounds(0, 0, side, side)
        icon.draw(Canvas(probe))
        val pixels = IntArray(side * side)
        probe.getPixels(pixels, 0, side, 0, 0, side, side)
        val dark = tileColor(probe)
        probe.recycle()
        val own = ownColour(pixels, side)
        val size = (height * if (own != null) 0.74f else 0.56f).roundToInt()
        canvas.drawColor(own ?: dark)
        icon.setBounds((width - size) / 2, (height - size) / 2, (width + size) / 2, (height + size) / 2)
        icon.draw(canvas)
    }

    /**
     * The one colour an icon is made on, if it has one: the colour of its ground when it fills its square, or the
     * colour that covers most of its shape (a coloured disc with a white mark). Null for a picture.
     */
    private fun ownColour(pixels: IntArray, side: Int): Int? {
        val counts = HashMap<Int, Int>()
        var opaque = 0
        for (p in pixels) {
            if (Color.alpha(p) < 200) continue
            opaque++
            // Colours counted in steps of 16, so the soft edges of a drawing do not split one colour into many.
            val bucket = (Color.red(p) shr 4 shl 8) or (Color.green(p) shr 4 shl 4) or (Color.blue(p) shr 4)
            counts[bucket] = (counts[bucket] ?: 0) + 1
        }
        if (opaque < side * side / 5) return null
        val top = counts.maxByOrNull { it.value } ?: return null
        if (top.value < opaque * 0.45f) return null
        var r = 0L; var g = 0L; var b = 0L; var n = 0
        for (p in pixels) {
            if (Color.alpha(p) < 200) continue
            val bucket = (Color.red(p) shr 4 shl 8) or (Color.green(p) shr 4 shl 4) or (Color.blue(p) shr 4)
            if (bucket != top.key) continue
            r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++
        }
        return Color.rgb((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    /**
     * A folder's tile, Apple TV's (lab/ref/appletv/f/t0.png): light grey glass you can see the page through, and
     * in it its first apps, small, three by three from the top left.
     */
    private fun renderFolder(apps: List<AppEntry>, width: Int, height: Int, paper: Boolean = false): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // Glass: light grey glass the page shows through. Paper: Google's solid tonal surface.
        canvas.drawColor(if (paper) FOLDER_PAPER else FOLDER_GLASS)
        val padX = width * 0.08f; val padY = height * 0.11f
        val w = width * 0.235f; val h = height * 0.233f
        val gapX = (width - padX * 2 - w * 3) / 2f; val gapY = (height - padY * 2 - h * 3) / 2f
        val corner = h * 0.2f
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        apps.take(com.kiptv.home.HomeModel.FOLDER_PREVIEW).forEachIndexed { i, app ->
            val mini = renderSquare(app, (w * 2).roundToInt(), (h * 2).roundToInt(), if (paper) "paper" else "glass") ?: return@forEachIndexed
            val left = padX + (i % 3) * (w + gapX); val top = padY + (i / 3) * (h + gapY)
            paint.shader = BitmapShader(mini, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(android.graphics.Matrix().apply { setScale(0.5f, 0.5f); postTranslate(left, top) })
            }
            canvas.drawRoundRect(RectF(left, top, left + w, top + h), corner, corner, paint)
            mini.recycle()
        }
        return bitmap
    }

    /** The icon's average colour, darkened: a quiet tile that still belongs to the app. */
    private fun tileColor(icon: Bitmap): Int {
        var r = 0L; var g = 0L; var b = 0L; var n = 0L
        val pixels = IntArray(icon.width * icon.height)
        icon.getPixels(pixels, 0, icon.width, 0, 0, icon.width, icon.height)
        for (p in pixels) {
            val a = Color.alpha(p)
            if (a < 128) continue
            r += Color.red(p); g += Color.green(p); b += Color.blue(p); n++
        }
        if (n == 0L) return Color.rgb(28, 28, 30)
        val hsv = FloatArray(3)
        Color.RGBToHSV((r / n).toInt(), (g / n).toInt(), (b / n).toInt(), hsv)
        hsv[1] = minOf(hsv[1], 0.55f)
        hsv[2] = 0.22f
        return Color.HSVToColor(hsv)
    }

    /** The picture as 48 x 27 soft colours, dark enough to sit behind the Home. */
    private fun colourField(source: Bitmap): IntArray {
        val w = AMBIENT_W; val h = AMBIENT_H
        val scaled = Bitmap.createScaledBitmap(source, w, h, true)
        val pixels = IntArray(w * h)
        scaled.getPixels(pixels, 0, w, 0, 0, w, h)
        if (scaled !== source) scaled.recycle()
        var r = FloatArray(w * h) { Color.red(pixels[it]).toFloat() }
        var g = FloatArray(w * h) { Color.green(pixels[it]).toFloat() }
        var b = FloatArray(w * h) { Color.blue(pixels[it]).toFloat() }
        // Three passes of a box blur are as good as a gaussian one, on 1300 pixels.
        repeat(3) { r = boxBlur(r, w, h); g = boxBlur(g, w, h); b = boxBlur(b, w, h) }
        val hsv = FloatArray(3)
        for (i in pixels.indices) {
            Color.RGBToHSV(r[i].toInt(), g[i].toInt(), b[i].toInt(), hsv)
            // A colour keeps some light; white and grey (a banner on a white ground) go dark, or they would
            // only wash the page out.
            hsv[1] = minOf(1f, hsv[1] * 1.2f)
            hsv[2] = minOf(hsv[2] * 0.6f, 0.12f + 0.38f * hsv[1])
            pixels[i] = Color.HSVToColor(hsv)
        }
        return pixels
    }

    private fun boxBlur(source: FloatArray, w: Int, h: Int): FloatArray {
        val radius = 5
        val across = FloatArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var sum = 0f; var n = 0
            for (k in -radius..radius) { val xx = x + k; if (xx in 0 until w) { sum += source[y * w + xx]; n++ } }
            across[y * w + x] = sum / n
        }
        val out = FloatArray(w * h)
        for (y in 0 until h) for (x in 0 until w) {
            var sum = 0f; var n = 0
            for (k in -radius..radius) { val yy = y + k; if (yy in 0 until h) { sum += across[yy * w + x]; n++ } }
            out[y * w + x] = sum / n
        }
        return out
    }

    /** An updated app leaves its old pictures behind: only this version's are kept (one per tile size). */
    private fun prune(packageName: String, keep: String) {
        dir.listFiles { f -> f.name.startsWith("$packageName-") && !f.name.startsWith("$keep-") }?.forEach { it.delete() }
    }

    private companion object {
        /** The edge of light of every tile: white at 7%. */
        const val EDGE = 0x12FFFFFF
        /** A folder's glass: white at 22%, the page shows through. */
        const val FOLDER_GLASS = 0x38FFFFFF
        /** A folder with the Paper look: the tonal surface of the control centre's tiles. */
        const val FOLDER_PAPER = 0xFF1D272E.toInt()
        const val MEMORY_KB = 24 * 1024
        /** Raised when tiles are drawn differently (framing, icons): every kept picture is drawn again once. */
        const val ART_REV = "a3"
        /** Wider than this (width / height) a banner is a banner; narrower, a square icon given as one. */
        const val SQUARE_BANNER = 1.4f
        /** Width of the small copy a banner is looked at in. */
        const val PROBE_W = 192
        /** How far (0-255 per channel) the ring of a banner may wander and still be one plain ground. */
        const val GROUND_TOLERANCE = 18
        /** How far from the ground a pixel must be to be part of the writing. */
        const val CONTENT_THRESHOLD = 48
        /** The room writing may take in a tile, width and height: Apple TV's app tiles leave about this. */
        const val FRAME_W = 0.76f
        const val FRAME_H = 0.62f
        const val ICON_PROBE = 48
        const val AMBIENT_W = 48
        const val AMBIENT_H = 27
        /** The large icon of the Top Shelf: 150 dp on a 1080p screen, plus room for its shadow on every side. */
        const val HERO = 300
        const val HERO_PAD = 60
    }
}
