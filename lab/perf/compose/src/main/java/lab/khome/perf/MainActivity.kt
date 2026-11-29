package lab.khome.perf

import android.graphics.Bitmap
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Compose foundation only (no Material, no TV library): the lightest Compose can be. */
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent { Screen() }
        window.decorView.post { reportFullyDrawn() }
    }
}

@Composable
private fun Tile(bmp: Bitmap, w: Int, h: Int) {
    var focused by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (focused) 1.12f else 1f, tween(150), label = "s")
    val image = remember(bmp) { bmp.asImageBitmap() }
    Image(image, null, contentScale = ContentScale.Crop, modifier = Modifier
        .padding(horizontal = 8.dp, vertical = 12.dp).size(w.dp, h.dp)
        .graphicsLayer { scaleX = scale; scaleY = scale }
        .onFocusChanged { focused = it.isFocused }.focusable())
}

@Composable
private fun Screen() {
    val style = TextStyle(color = Color.White, fontSize = 20.sp)
    Column(Modifier.verticalScroll(rememberScrollState())) {
        BasicText("Top Shelf", Modifier.padding(start = 48.dp, top = 24.dp), style)
        LazyRow(contentPadding = PaddingValues(horizontal = 40.dp)) { items(Art.shelf) { Tile(it, 300, 169) } }
        LazyRow(contentPadding = PaddingValues(horizontal = 40.dp)) { items(Art.dock) { Tile(it, 160, 90) } }
        BasicText("Apps", Modifier.padding(start = 48.dp, top = 8.dp), style)
        Column(Modifier.padding(horizontal = 40.dp)) {
            Art.grid.chunked(5).forEach { line -> Row(horizontalArrangement = Arrangement.Start) { line.forEach { Tile(it, 160, 90) } } }
        }
    }
}
