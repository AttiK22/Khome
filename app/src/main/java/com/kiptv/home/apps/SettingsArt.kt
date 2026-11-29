package com.kiptv.home.apps

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import androidx.compose.ui.graphics.asAndroidPath
import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.designsystem.icon.KipGlyphs
import com.kiptv.home.design.MaterialGlyphs

/**
 * The pictures of the Settings tile, Apple TV's (photographed in lab/ref/appletv/edit4.png, h0.png): a grey
 * tile, light at the top and darker below, with a silver gear on it; with the focus on it, in the Top Shelf, the
 * gear alone, large. The gear is KIPTV's own (KipGlyphs.Settings), cast in metal: Apple's drawing is never copied.
 * Paper: Google TV's own gear (Material Symbols, Apache 2.0), light on Google's blue.
 */
internal object SettingsArt {
    /** The tile: [width] x [height], gear in the middle. [paper]: Google's flat light gear on its blue. */
    fun tile(width: Int, height: Int, paper: Boolean = false): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        if (paper) {
            // Google TV's own gear (Material Symbols), as Google draws it.
            canvas.drawColor(PAPER_GROUND)
            val side = height * 0.6f
            canvas.drawPath(SystemArt.material(MaterialGlyphs.Settings, side, width / 2f - side / 2f, height / 2f - side / 2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_GEAR })
            return bitmap
        }
        val ground = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, height.toFloat(), 0xFFA9A9AF.toInt(), 0xFF6F6F75.toInt(), Shader.TileMode.CLAMP)
        }
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), ground)
        val side = height * 0.66f
        gear(canvas, width / 2f, height / 2f, side, shadow = side * 0.05f)
        return bitmap
    }

    /** The gear alone, [side] wide, with room around it ([pad]) for its shadow. [paper]: flat, light, no shadow. */
    fun hero(side: Int, pad: Int, paper: Boolean = false): Bitmap {
        val full = side + pad * 2
        val bitmap = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
        if (paper) {
            val g = side * 0.82f
            Canvas(bitmap).drawPath(SystemArt.material(MaterialGlyphs.Settings, g, full / 2f - g / 2f, full / 2f - g / 2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_GEAR })
            return bitmap
        }
        gear(Canvas(bitmap), full / 2f, full / 2f, side.toFloat(), shadow = pad * 0.45f)
        return bitmap
    }

    /**
     * A TV input on the Home: its icon and its name ("HDMI 2", "PlayStation 5") on a dark tile — inputs have no
     * banner of their own. [font] is KHome's face. [logo]: the device's official logo (white, from the "KHome
     * Loghi" add-on), drawn in the icon's place; null = KHome's drawing of the kind of device.
     */
    fun input(width: Int, height: Int, label: String, device: String, font: android.graphics.Typeface?, paper: Boolean, logo: android.graphics.drawable.Drawable? = null, port: String? = null): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        // The device's own dark tone when it is a known one (PlayStation blue, Xbox green…), else neutral.
        val kind = com.kiptv.home.system.Devices.kind(device)
        val tone = com.kiptv.home.system.Devices.tone(device)
        if (paper) canvas.drawColor(tone ?: 0xFF1D272E.toInt())
        else {
            val base = tone ?: 0xFF2E3034.toInt()
            canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, height.toFloat(), lighter(base, 0.10f), darker(base, 0.25f), Shader.TileMode.CLAMP) })
        }
        val ink = 0xFFF2F2F4.toInt()
        if (logo != null) {
            // The logo, as large as its box lets it (a symbol by its height, a written name by its width), in the
            // icon's place above the name. Drawn in KHome's white: the logos come white, the way their owners
            // print them on a dark ground.
            logo.mutate().setTint(ink)
            // Every logo the same weight to the eye: the same surface, whatever its shape (a written name comes
            // wide and low, a symbol square), within the room above the name.
            val aspect = logo.intrinsicWidth / logo.intrinsicHeight.coerceAtLeast(1).toFloat()
            val square = height * 0.42f
            var h = minOf(square / kotlin.math.sqrt(aspect), height * 0.44f)
            var w = h * aspect
            if (w > width * 0.70f) { w = width * 0.70f; h = w / aspect }
            val cy = height * 0.385f
            logo.setBounds(((width - w) / 2f).toInt(), (cy - h / 2f).toInt(), ((width + w) / 2f).toInt(), (cy + h / 2f).toInt())
            logo.draw(canvas)
        } else {
            val side = height * 0.40f
            glyph(canvas, kind.glyph, width / 2f - side / 2f, height * 0.11f, side, ink)
        }
        nameLine(canvas, label, width, height, font, ink)
        // Where it is plugged in ("HDMI 1"), in the top corner: not when the name already says it (a bare port).
        port?.takeIf { p -> !label.equals(p, ignoreCase = true) && !device.equals(p, ignoreCase = true) }?.let { portBadge(canvas, it, width, height, font, ink) }
        return bitmap
    }

    /** A small pill in the tile's top-right corner with the port's name, on a dark veil so it reads on every tone. */
    private fun portBadge(canvas: Canvas, port: String, width: Int, height: Int, font: android.graphics.Typeface?, ink: Int) {
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            typeface = font
            textAlign = Paint.Align.CENTER
            textSize = height * 0.115f
        }
        val shown = android.text.TextUtils.ellipsize(port, android.text.TextPaint(text), width * 0.40f, android.text.TextUtils.TruncateAt.END).toString()
        val padX = height * 0.06f
        val pillH = height * 0.19f
        val pillW = text.measureText(shown) + padX * 2
        val margin = height * 0.07f
        val rect = android.graphics.RectF(width - margin - pillW, margin, width - margin, margin + pillH)
        canvas.drawRoundRect(rect, pillH / 2f, pillH / 2f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x66000000 })
        val fm = text.fontMetrics
        canvas.drawText(shown, rect.centerX(), rect.centerY() - (fm.ascent + fm.descent) / 2f, text)
    }

    /**
     * An input on the Top Shelf, when its tile has the focus (Apple TV shows the app's mark there): the device's logo,
     * white and large, on a rounded square of its own dark tone, standing off the page with a soft shadow; without a
     * logo (a bare port, or no logos in this build) the drawing of its kind. [paper]: the mark alone, flat and light.
     */
    fun inputHero(side: Int, pad: Int, device: String, logo: android.graphics.drawable.Drawable?, paper: Boolean): Bitmap {
        val full = side + pad * 2
        val bitmap = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val ink = if (paper) PAPER_GEAR else 0xFFF2F2F4.toInt()
        if (!paper) {
            val square = android.graphics.RectF(pad.toFloat(), pad.toFloat(), (pad + side).toFloat(), (pad + side).toFloat())
            val corner = side * 0.225f
            canvas.drawRoundRect(android.graphics.RectF(square.left, square.top + pad * 0.3f, square.right, square.bottom + pad * 0.3f), corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x8C000000.toInt()
                maskFilter = BlurMaskFilter(pad * 0.42f, BlurMaskFilter.Blur.NORMAL)
            })
            val base = com.kiptv.home.system.Devices.tone(device) ?: 0xFF2E3034.toInt()
            canvas.drawRoundRect(square, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, square.top, 0f, square.bottom, lighter(base, 0.10f), darker(base, 0.25f), Shader.TileMode.CLAMP)
            })
        }
        val c = full / 2f
        if (logo != null) {
            // The same weight to the eye for every logo, as on the tile: the same surface, within the square.
            logo.mutate().setTint(ink)
            val aspect = logo.intrinsicWidth / logo.intrinsicHeight.coerceAtLeast(1).toFloat()
            val area = side * (if (paper) 0.62f else 0.52f)
            var h = minOf(area / kotlin.math.sqrt(aspect), side * 0.62f)
            var w = h * aspect
            if (w > side * 0.74f) { w = side * 0.74f; h = w / aspect }
            logo.setBounds((c - w / 2f).toInt(), (c - h / 2f).toInt(), (c + w / 2f).toInt(), (c + h / 2f).toInt())
            logo.draw(canvas)
        } else {
            val g = side * (if (paper) 0.62f else 0.50f)
            glyph(canvas, com.kiptv.home.system.Devices.kind(device).glyph, c - g / 2f, c - g / 2f, g, ink)
        }
        return bitmap
    }

    /** A glyph drawn in lines (its dots filled), [side] wide, at [left], [top]. */
    private fun glyph(canvas: Canvas, glyph: KipGlyph, left: Float, top: Float, side: Float, ink: Int) {
        val matrix = Matrix().apply { setScale(side / 24f, side / 24f); postTranslate(left, top) }
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink; style = Paint.Style.STROKE; strokeWidth = side / 24f * 1.7f
            strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = ink }
        for (part in glyph.parts) {
            val path = Path(part.path.asAndroidPath()).apply { transform(matrix) }
            when (part.role) {
                KipGlyph.Role.Dot, KipGlyph.Role.InnerDot -> canvas.drawPath(path, fill)
                KipGlyph.Role.Knock, KipGlyph.Role.KnockLine -> Unit
                else -> canvas.drawPath(path, line)
            }
        }
    }

    /** The input's name along the bottom of its tile: shrunk to fit, never cut (it tells two HDMI tiles apart). */
    private fun nameLine(canvas: Canvas, label: String, width: Int, height: Int, font: android.graphics.Typeface?, ink: Int) {
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ink
            typeface = font
            textAlign = Paint.Align.CENTER
            textSize = height * 0.17f
        }
        // Shrunk to fit, never cut: the name is what tells two HDMI tiles apart.
        while (text.measureText(label) > width * 0.86f && text.textSize > height * 0.09f) text.textSize *= 0.92f
        val shown = if (text.measureText(label) > width * 0.86f) android.text.TextUtils.ellipsize(label, android.text.TextPaint(text), width * 0.86f, android.text.TextUtils.TruncateAt.END).toString() else label
        canvas.drawText(shown, width / 2f, height * 0.84f, text)
    }

    private fun lighter(c: Int, f: Float): Int = android.graphics.Color.rgb(
        (android.graphics.Color.red(c) + (255 - android.graphics.Color.red(c)) * f).toInt(),
        (android.graphics.Color.green(c) + (255 - android.graphics.Color.green(c)) * f).toInt(),
        (android.graphics.Color.blue(c) + (255 - android.graphics.Color.blue(c)) * f).toInt(),
    )

    private fun darker(c: Int, f: Float): Int = android.graphics.Color.rgb(
        (android.graphics.Color.red(c) * (1 - f)).toInt(),
        (android.graphics.Color.green(c) * (1 - f)).toInt(),
        (android.graphics.Color.blue(c) * (1 - f)).toInt(),
    )

    /** Paper: Google TV's accent blue, and the light of its focused rows. */
    private const val PAPER_GROUND = 0xFF004A77.toInt()
    private const val PAPER_GEAR = 0xFFE4F3FF.toInt()

    private fun gear(canvas: Canvas, cx: Float, cy: Float, side: Float, shadow: Float) {
        val shape = shape(KipGlyphs.Settings, side, cx - side / 2f, cy - side / 2f) ?: return
        // A soft shadow under it, a little lower: the metal stands off the ground.
        canvas.drawPath(Path(shape).apply { offset(0f, shadow * 0.5f) }, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x73000000
            maskFilter = BlurMaskFilter(shadow.coerceAtLeast(1f), BlurMaskFilter.Blur.NORMAL)
        })
        val top = cy - side / 2f
        // The metal: bright at the top, greyer at the bottom, and a darker edge that gives it thickness.
        canvas.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, top, 0f, top + side, intArrayOf(0xFFFBFBFC.toInt(), 0xFFDCDCE0.toInt(), 0xFFA9A9B0.toInt()), floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
        })
        canvas.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = side * 0.018f
            color = 0x4D2A2A30
        })
    }

    /** The glyph's filled outline with its hole cut out, scaled from its 24-point grid to [side]. */
    private fun shape(glyph: KipGlyph, side: Float, left: Float, top: Float): Path? {
        val outer = glyph.parts.filter { it.role == KipGlyph.Role.Shape }.map { it.path.asAndroidPath() }
        if (outer.isEmpty()) return null
        val result = Path()
        outer.forEach { result.op(it, Path.Op.UNION) }
        glyph.parts.filter { it.role == KipGlyph.Role.Knock }.forEach { result.op(it.path.asAndroidPath(), Path.Op.DIFFERENCE) }
        result.transform(Matrix().apply { setScale(side / 24f, side / 24f); postTranslate(left, top) })
        return result
    }
}
