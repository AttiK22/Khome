package lab.khome.perf

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader

/** Same pictures for both variants: 8 dock banners, 10 shelf cards, 30 grid banners. */
object Art {
    fun make(w: Int, h: Int, seed: Int, label: String): Bitmap {
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(b)
        val p = Paint(Paint.ANTI_ALIAS_FLAG)
        val hue = (seed * 47 % 360).toFloat()
        p.shader = LinearGradient(0f, 0f, w.toFloat(), h.toFloat(),
            Color.HSVToColor(floatArrayOf(hue, 0.7f, 0.8f)), Color.HSVToColor(floatArrayOf((hue + 60) % 360, 0.8f, 0.3f)), Shader.TileMode.CLAMP)
        c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), p)
        p.shader = null; p.color = Color.WHITE; p.textSize = h / 5f
        c.drawText(label, w * 0.08f, h * 0.6f, p)
        return b
    }
    val dock by lazy { List(8) { make(320, 180, it, "Dock $it") } }
    val shelf by lazy { List(10) { make(640, 360, it + 20, "Shelf $it") } }
    val grid by lazy { List(30) { make(320, 180, it + 40, "App $it") } }
}
