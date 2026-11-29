package com.kiptv.home.design

import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.kiptv.home.R

/**
 * KIPTV's face on Android (Google Sans Flex, two cuts, no bold: from Medium up everything is Medium).
 * Weights are decided here, never at a call site — same rule as KIPTV's `KipFontFamily`.
 */
val KhFontFamily = FontFamily(
    Font(R.font.google_sans_flex_regular, FontWeight.Normal),
    Font(R.font.google_sans_flex_medium, FontWeight.Medium),
    Font(R.font.google_sans_flex_medium, FontWeight.SemiBold),
    Font(R.font.google_sans_flex_medium, FontWeight.Bold),
)

/** The few text sizes of a 10-foot Home. */
@Immutable
object KhType {
    private val base = TextStyle(fontFamily = KhFontFamily, color = Color.White)
    val hero = base.copy(fontSize = 32.sp, lineHeight = 38.sp, fontWeight = FontWeight.Medium)
    /** The time, large, at the top of the control centre. */
    val time = base.copy(fontSize = 40.sp, fontWeight = FontWeight.Medium)
    val title = base.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium)
    /** A headline that may take three lines (the "Install KIPTV" shelf). */
    val promo = base.copy(fontSize = 25.sp, lineHeight = 31.sp, fontWeight = FontWeight.Medium)
    val body = base.copy(fontSize = 14.sp)
    val label = base.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    /** The name of a section of the Top Shelf (Apple TV: large, bold, grey). */
    val shelfHeading = base.copy(fontSize = 21.sp, fontWeight = FontWeight.Bold)
    /** The time in the capsule at the corner of the Home. */
    val capsule = base.copy(fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    val clock = base.copy(fontSize = 18.sp, fontWeight = FontWeight.Medium)
    val sectionTitle = base.copy(fontSize = 14.sp, fontWeight = FontWeight.Medium)
    /** Commands to type: the system's fixed-width face, on purpose (KIPTV: codes stay monospaced). */
    val code = TextStyle(fontFamily = FontFamily.Monospace, color = Color.White, fontSize = 13.sp)
    val button = base.copy(fontSize = 15.sp, fontWeight = FontWeight.Medium)
    /** The words on a tile of the control centre. */
    val control = base.copy(fontSize = 12.5.sp, lineHeight = 15.sp, fontWeight = FontWeight.Medium)
    /** The words of a row of a list. */
    val row = base.copy(fontSize = 15.5.sp, fontWeight = FontWeight.Medium)
    val pageTitle = base.copy(fontSize = 26.sp, fontWeight = FontWeight.Bold)
    val paragraph = base.copy(fontSize = 16.sp, lineHeight = 24.sp)
}

@Immutable
data class KhColors(
    /** The theme colour the user picked (KIPTV's twelve). */
    val primary: Color = Color(0xFFAD0009),
    val text: Color = Color.White,
    val textDim: Color = Color(0xB3FFFFFF),
    /** A tile waiting for its picture. */
    val tile: Color = Color(0xFF1C1C1E),
)

val LocalKhColors = staticCompositionLocalOf { KhColors() }

/** What icons and text are drawn with when nothing says otherwise (Material's role, without Material). */
val LocalContentColor = compositionLocalOf { Color.White }

/** Text always goes through here, so the font can never be skipped. */
@Composable
fun KhText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    maxLines: Int = 1,
    textAlign: TextAlign = TextAlign.Unspecified,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.merge(TextStyle(color = color, textAlign = textAlign)),
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

/**
 * The colour a whole page can take from [base] without becoming a wall of colour: its hue, half its
 * saturation, almost black. KIPTV's `kipPageTint`, same numbers.
 */
fun pageTint(base: Color): Color {
    val r = base.red; val g = base.green; val b = base.blue
    val max = maxOf(r, g, b); val min = minOf(r, g, b)
    val delta = max - min
    val lightness = (max + min) / 2f
    val saturation = if (delta == 0f) 0f else delta / (1f - kotlin.math.abs(2f * lightness - 1f))
    val hue = when {
        delta == 0f -> 0f
        max == r -> 60f * (((g - b) / delta) % 6f)
        max == g -> 60f * ((b - r) / delta + 2f)
        else -> 60f * ((r - g) / delta + 4f)
    }.let { if (it < 0f) it + 360f else it }
    return Color.hsl(hue, minOf(saturation, 0.7f) * 0.5f, 0.1f)
}
