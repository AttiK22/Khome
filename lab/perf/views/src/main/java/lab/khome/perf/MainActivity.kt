package lab.khome.perf

import android.app.Activity
import android.graphics.Bitmap
import android.os.Bundle
import android.view.View
import android.view.ViewGroup
import android.widget.GridLayout
import android.widget.HorizontalScrollView
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

/** Plain platform views, no library at all. */
class MainActivity : Activity() {
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()

    private fun tile(bmp: Bitmap, w: Int, h: Int): View = ImageView(this).apply {
        setImageBitmap(bmp); scaleType = ImageView.ScaleType.CENTER_CROP
        isFocusable = true; clipToOutline = true
        layoutParams = ViewGroup.MarginLayoutParams(dp(w), dp(h)).apply { setMargins(dp(8), dp(12), dp(8), dp(12)) }
        setOnFocusChangeListener { v, has ->
            v.animate().scaleX(if (has) 1.12f else 1f).scaleY(if (has) 1.12f else 1f).setDuration(150).start()
        }
    }

    private fun row(items: List<Bitmap>, w: Int, h: Int): View = HorizontalScrollView(this).apply {
        isHorizontalScrollBarEnabled = false; clipChildren = false; clipToPadding = false
        addView(LinearLayout(this@MainActivity).apply {
            clipChildren = false; setPadding(dp(40), 0, dp(40), 0)
            items.forEach { addView(tile(it, w, h)) }
        })
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; clipChildren = false }
        col.addView(TextView(this).apply { text = "Top Shelf"; textSize = 20f; setPadding(dp(48), dp(24), 0, 0) })
        col.addView(row(Art.shelf, 300, 169))
        col.addView(row(Art.dock, 160, 90))
        col.addView(TextView(this).apply { text = "Apps"; textSize = 20f; setPadding(dp(48), dp(8), 0, 0) })
        col.addView(GridLayout(this).apply {
            columnCount = 5; clipChildren = false; setPadding(dp(40), 0, dp(40), dp(40))
            Art.grid.forEach { addView(tile(it, 160, 90)) }
        })
        setContentView(ScrollView(this).apply { clipChildren = false; addView(col) })
        window.decorView.post { reportFullyDrawn() }
    }
}
