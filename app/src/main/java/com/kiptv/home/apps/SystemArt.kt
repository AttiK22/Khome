package com.kiptv.home.apps

import android.graphics.Bitmap
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Shader
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.designsystem.icon.KipGlyphs
import com.kiptv.home.apps.SystemApps.Role
import com.kiptv.home.design.KhGlyphs
import com.kiptv.home.design.MaterialGlyphs

/**
 * The tiles of the TV's own apps ([SystemApps]), drawn once into the tile picture like [SettingsArt]'s.
 *
 * Glass (Apple TV): each job its colour, light at the top and deeper below, and KHome's own icon for it, filled,
 * white with a soft shadow (Apple's system apps are drawn this way; their drawings are Apple's and are never
 * copied). Paper (Google TV): Google's own icon for the job (Material Symbols, Apache 2.0), light on Google's
 * accent blue — the same as the Paper Settings tile.
 */
internal object SystemArt {
    private class Look(val top: Int, val bottom: Int, val glyph: KipGlyph, val material: String)

    private fun look(role: Role) = when (role) {
        Role.TV -> Look(0xFF4A8DFF.toInt(), 0xFF1F4FC8.toInt(), KhGlyphs.AntennaTv, MaterialGlyphs.LiveTv)
        Role.MEDIA -> Look(0xFFA27BFF.toInt(), 0xFF5A2FCF.toInt(), KipGlyphs.Play, MaterialGlyphs.PlayCircle)
        Role.PHOTOS -> Look(0xFFFFB648.toInt(), 0xFFEE5A3A.toInt(), KhGlyphs.Picture, MaterialGlyphs.PhotoLibrary)
        Role.HELP -> Look(0xFF52D27E.toInt(), 0xFF1F944F.toInt(), KhGlyphs.Help, MaterialGlyphs.Help)
        Role.BROWSER -> Look(0xFF45C8EA.toInt(), 0xFF1675B5.toInt(), KhGlyphs.Globe, MaterialGlyphs.Language)
        Role.FILES -> Look(0xFF35CDBB.toInt(), 0xFF12847D.toInt(), KhGlyphs.Folder, MaterialGlyphs.Folder)
    }

    fun tile(role: Role, width: Int, height: Int, paper: Boolean): Bitmap {
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val look = look(role)
        if (paper) {
            canvas.drawColor(PAPER_GROUND)
            val side = height * 0.6f
            canvas.drawPath(material(look.material, side, width / 2f - side / 2f, height / 2f - side / 2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_INK })
            return bitmap
        }
        canvas.drawPaint(Paint().apply { shader = LinearGradient(0f, 0f, 0f, height.toFloat(), look.top, look.bottom, Shader.TileMode.CLAMP) })
        val side = height * 0.6f
        raised(canvas, look.glyph, width / 2f - side / 2f, height / 2f - side / 2f, side)
        return bitmap
    }

    /**
     * The large picture of the Top Shelf when the app offers nothing. Glass: the tile's colour as an app icon
     * (rounded square) with its shadow, like any app's. Paper: the icon alone, light, like the Paper Settings gear.
     */
    fun hero(role: Role, side: Int, pad: Int, paper: Boolean): Bitmap {
        val full = side + pad * 2
        val bitmap = Bitmap.createBitmap(full, full, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val look = look(role)
        if (paper) {
            val g = side * 0.82f
            canvas.drawPath(material(look.material, g, full / 2f - g / 2f, full / 2f - g / 2f), Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PAPER_INK })
            return bitmap
        }
        val square = RectF(pad.toFloat(), pad.toFloat(), (pad + side).toFloat(), (pad + side).toFloat())
        val corner = side * 0.225f
        canvas.drawRoundRect(RectF(square.left, square.top + pad * 0.3f, square.right, square.bottom + pad * 0.3f), corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x8C000000.toInt()
            maskFilter = BlurMaskFilter(pad * 0.42f, BlurMaskFilter.Blur.NORMAL)
        })
        canvas.drawRoundRect(square, corner, corner, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, square.top, 0f, square.bottom, look.top, look.bottom, Shader.TileMode.CLAMP)
        })
        val g = side * 0.56f
        raised(canvas, look.glyph, full / 2f - g / 2f, full / 2f - g / 2f, g)
        return bitmap
    }

    /** Google's icon [data] (SVG path on its 960 grid), [side] wide, at [left], [top]. */
    fun material(data: String, side: Float, left: Float, top: Float): Path =
        Path(PathParser().parsePathString(data).toPath().asAndroidPath()).apply {
            transform(Matrix().apply {
                setTranslate(0f, -MaterialGlyphs.TOP)
                postScale(side / MaterialGlyphs.GRID, side / MaterialGlyphs.GRID)
                postTranslate(left, top)
            })
        }

    /** The glyph filled, white going slightly grey, standing off the ground with a soft shadow below it. */
    private fun raised(canvas: Canvas, glyph: KipGlyph, left: Float, top: Float, side: Float) {
        val size = side.toInt().coerceAtLeast(1) + 2
        val mask = filledMask(glyph, size, side)
        val blur = (side * 0.05f).coerceAtLeast(1f)
        val offset = IntArray(2)
        val shadow = mask.extractAlpha(Paint().apply { maskFilter = BlurMaskFilter(blur, BlurMaskFilter.Blur.NORMAL) }, offset)
        canvas.drawBitmap(shadow, left - 1 + offset[0], top - 1 + offset[1] + blur * 0.6f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x59000000 })
        shadow.recycle()
        canvas.drawBitmap(mask, left - 1, top - 1, Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply {
            shader = LinearGradient(0f, top, 0f, top + side, 0xFFFFFFFF.toInt(), 0xFFE2E4EA.toInt(), Shader.TileMode.CLAMP)
        })
        mask.recycle()
    }

    /** The glyph as KIPTV draws it "filled" (its active state): shapes filled, holes and cuts taken out. */
    private fun filledMask(glyph: KipGlyph, size: Int, side: Float): Bitmap {
        val mask = Bitmap.createBitmap(size, size, Bitmap.Config.ALPHA_8)
        val canvas = Canvas(mask)
        val unit = side / 24f
        val matrix = Matrix().apply { setScale(unit, unit); postTranslate(1f, 1f) }
        fun stroke(w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE; strokeWidth = w * unit; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND
        }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG)
        val clear = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
        for (part in glyph.parts) {
            val path = Path(part.path.asAndroidPath()).apply { transform(matrix) }
            when (part.role) {
                KipGlyph.Role.Shape, KipGlyph.Role.Knob -> { canvas.drawPath(path, fill); canvas.drawPath(path, stroke(1.75f)) }
                KipGlyph.Role.Line -> canvas.drawPath(path, stroke(2.2f))
                KipGlyph.Role.ThinLine -> canvas.drawPath(path, stroke(1.75f))
                KipGlyph.Role.Dot -> canvas.drawPath(path, fill)
                KipGlyph.Role.OutlineOnly -> Unit
                KipGlyph.Role.Knock, KipGlyph.Role.InnerDot -> canvas.drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = clear })
                KipGlyph.Role.KnockLine, KipGlyph.Role.InnerLine -> canvas.drawPath(path, stroke(1.6f).apply { xfermode = clear })
            }
        }
        return mask
    }

    /** Paper: Google TV's accent blue and the light of its focused rows (the same as [SettingsArt]'s). */
    const val PAPER_GROUND = 0xFF004A77.toInt()
    const val PAPER_INK = 0xFFE4F3FF.toInt()
}
