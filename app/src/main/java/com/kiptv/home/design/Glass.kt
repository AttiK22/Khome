package com.kiptv.home.design

import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.toArgb
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Handler
import android.os.Looper
import android.view.PixelCopy
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.remember
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/*
 * Apple TV's glass, the way a 1 GB television can afford it.
 *
 * Real glass blurs what is behind it at every frame. KHome never does: what sits behind a panel does not
 * move while the panel is open, so it is photographed ONCE when the panel opens (a small copy of the
 * screen), blurred once on that small copy, and every glass surface then shows its own piece of that
 * picture, stretched by the graphics chip. On top go a faint tint and the bright rim that makes it read
 * as glass. Nothing is computed while the screen is still.
 *
 * The dock needs no picture at all: behind it there is only the page's soft colours, already smooth.
 */

/**
 * The screen as it was when a panel opened: small, blurred, a little richer in colour ([image]). From Android 13
 * also a sharper copy ([lens]) for the liquid glass (LiquidGlass.kt): the lens shows what is behind it bent,
 * which needs detail a frosted copy no longer has.
 */
@Immutable
class Backdrop(val image: ImageBitmap, val screenWidth: Int, val screenHeight: Int, val lens: android.graphics.Bitmap? = null)

/** Set by whoever opens a panel over the Home; null = no picture, glass falls back to a darker flat tint. */
val LocalBackdrop = staticCompositionLocalOf<Backdrop?> { null }

object Glass {
    /** The light film every glass surface carries. */
    val Tint = Color(0x1AFFFFFF)
    /** The dock: nothing to blur behind it, only this film over the page. */
    val DockTint = Color(0x14FFFFFF)
    /** Under the film when there is a picture behind: keeps white text readable over a bright poster. */
    val Shade = Color(0x52101014)
    /** Instead of the picture, when the screen could not be photographed. */
    val Fallback = Color(0xE61F1F23)

    /** A sixth of the screen each way: 320 x 180 on a 1080p TV, blurred in a few milliseconds even on a slow one. */
    private const val SCALE = 6
    private const val BLUR_RADIUS = 6
    private const val BLUR_PASSES = 3

    /** Photographs the window of [context]'s activity and blurs it. Null when the system refuses (it happens: then glass is flat). */
    suspend fun capture(context: Context): Backdrop? {
        val activity = context.findActivity() ?: return null
        val window = activity.window ?: return null
        val decor = window.decorView
        val w = decor.width; val h = decor.height
        if (w <= 0 || h <= 0) return null
        if (LiquidGlass.supported) captureLiquid(window, w, h)?.let { return it }
        val small = Bitmap.createBitmap(w / SCALE, h / SCALE, Bitmap.Config.ARGB_8888)
        val ok = withTimeoutOrNull(400) {
            suspendCancellableCoroutine { next ->
                try {
                    PixelCopy.request(window, small, { result -> if (next.isActive) next.resume(result == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
                } catch (_: Exception) {
                    if (next.isActive) next.resume(false)
                }
            }
        } ?: false
        if (!ok) { small.recycle(); return null }
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            blur(small)
            Backdrop(small.asImageBitmap(), w, h)
        }
    }

    /**
     * One copy at a third of the screen: lightly blurred, it is what the liquid glass bends; scaled down to a
     * sixth and blurred as ever, it is the frosted fallback (and what an Android 12 or older TV shows).
     */
    private suspend fun captureLiquid(window: android.view.Window, w: Int, h: Int): Backdrop? {
        val third = Bitmap.createBitmap(w / LENS_SCALE, h / LENS_SCALE, Bitmap.Config.ARGB_8888)
        val ok = withTimeoutOrNull(400) {
            suspendCancellableCoroutine { next ->
                try {
                    PixelCopy.request(window, third, { result -> if (next.isActive) next.resume(result == PixelCopy.SUCCESS) }, Handler(Looper.getMainLooper()))
                } catch (_: Exception) {
                    if (next.isActive) next.resume(false)
                }
            }
        } ?: false
        if (!ok) { third.recycle(); return null }
        return kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) {
            val small = Bitmap.createScaledBitmap(third, w / SCALE, h / SCALE, true)
            blur(small)
            blur(third, radius = LENS_BLUR_RADIUS, passes = 2, vibrancy = true)
            Backdrop(small.asImageBitmap(), w, h, lens = third)
        }
    }

    /** A third of the screen each way, blurred by a few pixels: still sharp enough to show the bend of a lens. */
    private const val LENS_SCALE = 3
    private const val LENS_BLUR_RADIUS = 2

    /** Passes of a sliding box blur (three are as good as a gaussian one), then a touch more colour. In place. */
    private fun blur(bitmap: Bitmap, radius: Int = BLUR_RADIUS, passes: Int = BLUR_PASSES, vibrancy: Boolean = true) {
        val w = bitmap.width; val h = bitmap.height
        val pixels = IntArray(w * h)
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        var r = IntArray(w * h) { (pixels[it] shr 16) and 0xFF }
        var g = IntArray(w * h) { (pixels[it] shr 8) and 0xFF }
        var b = IntArray(w * h) { pixels[it] and 0xFF }
        val scratch = IntArray(w * h)
        repeat(passes) {
            boxBlur(r, scratch, w, h, radius); boxBlur(g, scratch, w, h, radius); boxBlur(b, scratch, w, h, radius)
        }
        if (vibrancy) for (i in pixels.indices) {
            // Glass drinks colour: pull each channel away from the grey of the pixel by a third.
            val grey = (r[i] * 30 + g[i] * 59 + b[i] * 11) / 100
            val rr = (grey + (r[i] - grey) * 4 / 3).coerceIn(0, 255)
            val gg = (grey + (g[i] - grey) * 4 / 3).coerceIn(0, 255)
            val bb = (grey + (b[i] - grey) * 4 / 3).coerceIn(0, 255)
            pixels[i] = (0xFF shl 24) or (rr shl 16) or (gg shl 8) or bb
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun boxBlur(channel: IntArray, scratch: IntArray, w: Int, h: Int, radius: Int) {
        val span = radius * 2 + 1
        // Along the rows into scratch, then down the columns back into the channel. Edges repeat the border pixel.
        for (y in 0 until h) {
            val row = y * w
            var sum = 0
            for (k in -radius..radius) sum += channel[row + k.coerceIn(0, w - 1)]
            for (x in 0 until w) {
                scratch[row + x] = sum / span
                sum += channel[row + (x + radius + 1).coerceAtMost(w - 1)] - channel[row + (x - radius).coerceAtLeast(0)]
            }
        }
        for (x in 0 until w) {
            var sum = 0
            for (k in -radius..radius) sum += scratch[k.coerceIn(0, h - 1) * w + x]
            for (y in 0 until h) {
                channel[y * w + x] = sum / span
                sum += scratch[(y + radius + 1).coerceAtMost(h - 1) * w + x] - scratch[(y - radius).coerceAtLeast(0) * w + x]
            }
        }
    }
}

fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}

/**
 * A glass surface with rounded corners of [radius]. With a [backdrop] it shows the blurred piece of the
 * screen it covers; without, a flat tint ([flat]: the dock, which sits on the page's own soft colours,
 * passes its light film; a panel that got no picture gets a dark one).
 * [bright] = how strong the rim's highlights are (a small capsule wants less than a big panel).
 */
fun Modifier.glass(
    radius: Dp,
    backdrop: Backdrop?,
    flat: Color = Glass.Fallback,
    tint: Color = Glass.Tint,
    bright: Float = 1f,
    /** With the Paper look: the solid colour this surface takes instead of glass (default: its surface). */
    paper: Color? = null,
): Modifier = composed {
    val style = LocalKhStyle.current
    if (style.paper) {
        // Google's surfaces: solid, tonal, no rim, no picture behind. One rounded rectangle.
        val fill = paper ?: style.surface
        return@composed drawBehind { drawRoundRect(fill, cornerRadius = CornerRadius(radius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f))) }
    }
    val where = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val liquid = remember { LiquidGlass.Surface() }
    onGloballyPositioned { where[0] = it }.drawWithCache {
        val r = radius.toPx().coerceAtMost(minOf(size.width, size.height) / 2f)
        val shape = Path().apply { addRoundRect(RoundRect(0f, 0f, size.width, size.height, CornerRadius(r))) }
        val stroke = 1.dp.toPx()
        // The rim: light caught on the top-left edge, a fainter echo on the bottom-right one.
        val rim = Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.42f * bright),
            0.32f to Color.White.copy(alpha = 0.10f * bright),
            0.68f to Color.White.copy(alpha = 0.05f * bright),
            1f to Color.White.copy(alpha = 0.24f * bright),
            start = Offset(0f, 0f),
            end = Offset(size.width * 0.35f + size.height * 0.2f, size.height),
        )
        // The film is a little thicker at the top: the surface looks lit from above.
        val film = Brush.verticalGradient(listOf(tint.copy(alpha = tint.alpha * 1.25f), tint.copy(alpha = tint.alpha * 0.7f)))
        onDrawWithContent {
            if (backdrop == null) {
                // No picture behind: two rounded rectangles, no clipping at all (the dock, at every frame it moves).
                if (flat.alpha > 0f) drawRoundRect(flat, cornerRadius = CornerRadius(r))
                drawRoundRect(film, cornerRadius = CornerRadius(r))
            } else if (backdrop.lens != null && LiquidGlass.supported && Lab.on("liquid") && drawLiquid(this, liquid, backdrop, where[0], r, tint, bright)) {
                // Liquid glass (Android 13+): one shader drew the whole surface, its edge and its light.
                drawContent()
                return@onDrawWithContent
            } else clipPath(shape) {
                val at = where[0]?.takeIf { it.isAttached }
                if (at != null) {
                    // Where this surface is on the screen NOW (asked while drawing: a panel that is still
                    // growing into place shows the right piece at every frame, not the one of its first layout).
                    val a = runCatching { at.localToScreen(Offset.Zero) }.getOrDefault(Offset.Zero)
                    val b = runCatching { at.localToScreen(Offset(size.width, size.height)) }.getOrDefault(Offset(size.width, size.height))
                    drawBackdropPiece(backdrop, minOf(a.x, b.x), minOf(a.y, b.y), maxOf(a.x, b.x), maxOf(a.y, b.y))
                    drawRect(Glass.Shade)
                } else {
                    drawRect(flat)
                }
                drawRect(film)
            }
            drawRoundRect(rim, topLeft = Offset(stroke / 2, stroke / 2), size = Size(size.width - stroke, size.height - stroke), cornerRadius = CornerRadius(r - stroke / 2), style = Stroke(stroke))
            drawContent()
        }
    }
}

/** The liquid glass over this scope, placed where the surface is on the screen now. False = not drawn (fall back). */
private fun drawLiquid(scope: DrawScope, liquid: LiquidGlass.Surface, backdrop: Backdrop, at: LayoutCoordinates?, r: Float, tint: Color, bright: Float): Boolean {
    val here = at?.takeIf { it.isAttached }
    val a = here?.let { runCatching { it.localToScreen(Offset.Zero) }.getOrNull() } ?: Offset.Zero
    val b = here?.let { runCatching { it.localToScreen(Offset(scope.size.width, scope.size.height)) }.getOrNull() } ?: Offset(scope.size.width, scope.size.height)
    return liquid.draw(scope, backdrop, a, b, r, tint, bright)
}

/** Draws the piece of [backdrop] that lies under the screen rectangle given, stretched over this whole scope. */
private fun DrawScope.drawBackdropPiece(backdrop: Backdrop, left: Float, top: Float, right: Float, bottom: Float) {
    val image = backdrop.image
    val sx = image.width / backdrop.screenWidth.toFloat()
    val sy = image.height / backdrop.screenHeight.toFloat()
    val w = (right - left).coerceAtLeast(1f); val h = (bottom - top).coerceAtLeast(1f)
    // Whole source pixels, and the destination stretched to match exactly what was taken: no drift.
    val x0 = (left * sx).toInt().coerceIn(0, image.width - 1)
    val y0 = (top * sy).toInt().coerceIn(0, image.height - 1)
    val x1 = kotlin.math.ceil(right * sx).toInt().coerceIn(x0 + 1, image.width)
    val y1 = kotlin.math.ceil(bottom * sy).toInt().coerceIn(y0 + 1, image.height)
    // From screen pixels back to this surface's own (it may be drawn scaled).
    val dl = (x0 / sx - left) / w * size.width; val dt = (y0 / sy - top) / h * size.height
    val dr = (x1 / sx - left) / w * size.width; val db = (y1 / sy - top) / h * size.height
    drawImage(
        image,
        srcOffset = IntOffset(x0, y0),
        srcSize = IntSize(x1 - x0, y1 - y0),
        dstOffset = IntOffset(dl.roundToInt(), dt.roundToInt()),
        dstSize = IntSize((dr - dl).roundToInt().coerceAtLeast(1), (db - dt).roundToInt().coerceAtLeast(1)),
        filterQuality = FilterQuality.Low,
    )
}

/**
 * Soft shadows, drawn once. A live shadow is a blur at every frame; these are small dark pictures of a
 * blurred rounded rectangle, made the first time a size is asked for and then only stretched under the
 * thing that casts them (a quarter of the size is plenty: a shadow has no detail).
 */
object SoftShadows {
    private const val SCALE = 4f
    private val cache = HashMap<Long, ImageBitmap>()

    /** [blurPx] is also how far the picture reaches beyond the shape on every side (times [REACH]). */
    const val REACH = 2f

    fun get(widthPx: Int, heightPx: Int, radiusPx: Float, blurPx: Float): ImageBitmap {
        val key = (widthPx.toLong() shl 40) or (heightPx.toLong() shl 20) or (blurPx.toLong() shl 8) or (radiusPx.toLong() and 0xFF)
        return cache.getOrPut(key) {
            val pad = blurPx * REACH
            val w = ((widthPx + pad * 2) / SCALE).roundToInt().coerceAtLeast(2)
            val h = ((heightPx + pad * 2) / SCALE).roundToInt().coerceAtLeast(2)
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.BLACK
                maskFilter = BlurMaskFilter((blurPx / SCALE).coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
            }
            Canvas(bitmap).drawRoundRect(RectF(pad / SCALE, pad / SCALE, w - pad / SCALE, h - pad / SCALE), radiusPx / SCALE, radiusPx / SCALE, paint)
            bitmap.asImageBitmap()
        }
    }
}

/** Draws the shadow of a rounded rectangle the size of this scope, [dropPx] lower than the shape. */
fun DrawScope.softShadow(radiusPx: Float, blurPx: Float, dropPx: Float, alpha: Float) {
    if (alpha <= 0.01f) return
    val image = SoftShadows.get(size.width.roundToInt(), size.height.roundToInt(), radiusPx, blurPx)
    val pad = blurPx * SoftShadows.REACH
    drawImage(
        image,
        dstOffset = IntOffset((-pad).roundToInt(), (-pad + dropPx).roundToInt()),
        dstSize = IntSize((size.width + pad * 2).roundToInt(), (size.height + pad * 2).roundToInt()),
        alpha = alpha.coerceIn(0f, 1f),
        filterQuality = FilterQuality.Low,
    )
}

/**
 * The dock's pane of glass, its shadow included, drawn once as a picture: a TV's graphics chip pays dearly for a
 * shaded fill, a shaded outline and a blurred shadow at every frame (measured on the Philips: about 6 ms a frame,
 * the picture about 1). Kept narrow (two ends and one column) and laid out in three pieces, the middle column
 * stretched across: a pane of any width from a few hundred kilobytes. The light on its rim comes from above.
 */
object GlassPlate {
    class Plate(val image: ImageBitmap, val pad: Int, val end: Int)

    /** The last few only: a folder's large pane is not kept once the folder is closed and others are asked for. */
    private val cache = object : LinkedHashMap<String, Plate>(4, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Plate>?): Boolean = size > 3
    }

    fun get(heightPx: Int, radiusPx: Float, strokePx: Float, tint: Color, bright: Float, shadowBlurPx: Float, shadowDropPx: Float, shadowAlpha: Float): Plate {
        val key = "$heightPx/$radiusPx/$strokePx/${tint.value}/$bright/$shadowBlurPx/$shadowDropPx/$shadowAlpha"
        return cache.getOrPut(key) {
            val reach = shadowBlurPx * SoftShadows.REACH
            val pad = kotlin.math.ceil(reach + shadowDropPx).toInt()
            // Far enough from the corners that every column past it is the same (the shadow's blur included).
            val cap = kotlin.math.ceil(radiusPx + reach).toInt() + 2
            val end = pad + cap
            val w = end * 2 + 1
            val h = heightPx + pad * 2
            val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            val pane = RectF(pad.toFloat(), pad.toFloat(), (w - pad).toFloat(), (pad + heightPx).toFloat())
            if (shadowAlpha > 0f) {
                val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = android.graphics.Color.argb((shadowAlpha * 255).roundToInt(), 0, 0, 0)
                    maskFilter = BlurMaskFilter(shadowBlurPx.coerceAtLeast(0.5f), BlurMaskFilter.Blur.NORMAL)
                }
                canvas.drawRoundRect(RectF(pane.left, pane.top + shadowDropPx, pane.right, pane.bottom + shadowDropPx), radiusPx, radiusPx, shadow)
            }
            // The film, a little thicker at the top: the surface looks lit from above.
            val film = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = android.graphics.LinearGradient(0f, pane.top, 0f, pane.bottom,
                    tint.copy(alpha = (tint.alpha * 1.25f).coerceAtMost(1f)).toArgb(), tint.copy(alpha = tint.alpha * 0.7f).toArgb(),
                    android.graphics.Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(pane, radiusPx, radiusPx, film)
            // The rim: light caught on the top edge, a fainter echo on the bottom one.
            val half = strokePx / 2f
            val rim = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeWidth = strokePx
                shader = android.graphics.LinearGradient(0f, pane.top, 0f, pane.bottom,
                    intArrayOf(Color.White.copy(alpha = 0.36f * bright).toArgb(), Color.White.copy(alpha = 0.16f * bright).toArgb(), Color.White.copy(alpha = 0.24f * bright).toArgb()),
                    floatArrayOf(0f, 0.5f, 1f), android.graphics.Shader.TileMode.CLAMP)
            }
            canvas.drawRoundRect(RectF(pane.left + half, pane.top + half, pane.right - half, pane.bottom - half), radiusPx - half, radiusPx - half, rim)
            val image = bitmap.copy(Bitmap.Config.HARDWARE, false).also { bitmap.recycle() }
            Plate(image.asImageBitmap(), pad, end)
        }
    }
}

/** Draws [plate] as the pane of glass the size of this scope (its shadow reaches out around it). */
fun DrawScope.drawGlassPlate(plate: GlassPlate.Plate) {
    val image = plate.image
    val h = image.height
    val w = size.width.roundToInt()
    val pad = plate.pad
    val end = plate.end
    val middle = w + pad * 2 - end * 2
    // One to one, so no filtering is needed: crisp, and the cheapest a picture can be drawn.
    drawImage(image, IntOffset(0, 0), IntSize(end, h), IntOffset(-pad, -pad), IntSize(end, h), filterQuality = FilterQuality.None)
    if (middle > 0) drawImage(image, IntOffset(end, 0), IntSize(1, h), IntOffset(end - pad, -pad), IntSize(middle, h), filterQuality = FilterQuality.None)
    drawImage(image, IntOffset(end + 1, 0), IntSize(end, h), IntOffset(w + pad - end, -pad), IntSize(end, h), filterQuality = FilterQuality.None)
}

/**
 * The page behind everything, Apple TV's: a dark, soft field that is blue-grey at the top and warm at the
 * bottom (colours measured on tvOS 27). Drawn once into a small picture (a quarter of a million pixels would
 * be a waste: it has no detail), with a grain of noise so that such a slow, dark gradient shows no bands
 * on a TV panel; the graphics chip stretches it over the screen.
 */
object PageMesh {
    /** Row by row, left to right: top, middle, bottom. */
    private val POINTS = intArrayOf(
        0xFF323A41.toInt(), 0xFF31383F.toInt(), 0xFF30353C.toInt(), 0xFF32373C.toInt(), 0xFF383538.toInt(),
        0xFF31373B.toInt(), 0xFF2F3336.toInt(), 0xFF2F2E2E.toInt(), 0xFF2D2D2C.toInt(), 0xFF343130.toInt(),
        0xFF2A271E.toInt(), 0xFF2B261E.toInt(), 0xFF22211E.toInt(), 0xFF252927.toInt(), 0xFF262A26.toInt(),
    )
    private const val COLUMNS = 5
    private const val ROWS = 3
    const val WIDTH = 240
    const val HEIGHT = 135

    /** The page with nothing added. */
    val image: ImageBitmap by lazy { render(null, 0, 0).asImageBitmap() }

    /**
     * The page taking a little of an app's colours: [field] is that app's picture as a tiny blurred field
     * ([fieldW] x [fieldH] colours). A fifth of it, no more: the page stays the page.
     */
    fun render(field: IntArray?, fieldW: Int, fieldH: Int): Bitmap {
        val out = IntArray(WIDTH * HEIGHT)
        // The same grain every time: a tiny generator with a fixed start.
        var seed = 0x2F6E2B1
        for (y in 0 until HEIGHT) {
            val v = y / (HEIGHT - 1f) * (ROWS - 1)
            val row = v.toInt().coerceAtMost(ROWS - 2)
            val fy = smooth(v - row)
            for (x in 0 until WIDTH) {
                val u = x / (WIDTH - 1f) * (COLUMNS - 1)
                val col = u.toInt().coerceAtMost(COLUMNS - 2)
                val fx = smooth(u - col)
                val a = POINTS[row * COLUMNS + col]; val b = POINTS[row * COLUMNS + col + 1]
                val c = POINTS[(row + 1) * COLUMNS + col]; val d = POINTS[(row + 1) * COLUMNS + col + 1]
                var r = mix(mix(a.red, b.red, fx), mix(c.red, d.red, fx), fy)
                var g = mix(mix(a.green, b.green, fx), mix(c.green, d.green, fx), fy)
                var bl = mix(mix(a.blue, b.blue, fx), mix(c.blue, d.blue, fx), fy)
                if (field != null) {
                    val p = field[(y * fieldH / HEIGHT) * fieldW + x * fieldW / WIDTH]
                    r = mix(r, p.red.toFloat(), TINT); g = mix(g, p.green.toFloat(), TINT); bl = mix(bl, p.blue.toFloat(), TINT)
                }
                seed = seed * 1103515245 + 12345
                val grain = ((seed ushr 16) and 0xFF) / 255f - 0.5f
                out[y * WIDTH + x] = (0xFF shl 24) or
                    ((r + grain).roundToInt().coerceIn(0, 255) shl 16) or
                    ((g + grain).roundToInt().coerceIn(0, 255) shl 8) or
                    (bl + grain).roundToInt().coerceIn(0, 255)
            }
        }
        return Bitmap.createBitmap(out, WIDTH, HEIGHT, Bitmap.Config.ARGB_8888)
    }

    private const val TINT = 0.15f
    private val Int.red get() = (this shr 16) and 0xFF
    private val Int.green get() = (this shr 8) and 0xFF
    private val Int.blue get() = this and 0xFF
    private fun mix(a: Int, b: Int, t: Float) = a + (b - a) * t
    private fun mix(a: Float, b: Float, t: Float) = a + (b - a) * t
    private fun smooth(t: Float) = t * t * (3f - 2f * t)
}
