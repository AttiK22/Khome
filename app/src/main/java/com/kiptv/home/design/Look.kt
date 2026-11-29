package com.kiptv.home.design

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The two looks of KHome. Only how things are drawn changes between them: what is where, what the arrows and
 * OK do, never. "Glass" is the default (Apple TV's way, measured in APPLETV-REFERENCE.md); "Paper" is Google's
 * (solid tonal surfaces, a light pill for the focus: measured on Google TV, same file, last section).
 */
enum class Look(val id: String) {
    GLASS("glass"),
    PAPER("paper");

    companion object {
        fun of(id: String?): Look = entries.firstOrNull { it.id == id } ?: GLASS
    }
}

/** Everything that differs between the looks, in one place. */
@Immutable
class KhStyle(
    val look: Look,
    /** What a focused row, button or tile of the control centre turns into. */
    val focusFill: Color,
    /** Words and icons on [focusFill]. */
    val onFocus: Color,
    /** Paper: a resting surface (menus, panels, the dock, capsules). Glass draws glass instead. */
    val surface: Color,
    /** Paper: something that can be chosen, at rest (buttons, tiles of the control centre). */
    val surfaceHigh: Color,
    /** The page with nothing on it ("Plain" background). Glass uses Apple TV's field of colours instead. */
    val page: Color,
    /** Paper: the circle of an icon on a focused row. */
    val accent: Color,
    /** Paper: the circle of an icon on a row at rest. */
    val iconCircle: Color,
    /** Small headings between groups of rows. */
    val heading: Color,
    /** How much an app's tile grows with the focus. */
    val tileFocusScale: Float,
    val tileRadius: Dp,
    /** Paper: a line around the focused tile or card (Google's focus); Glass: none, light comes from the sheen. */
    val focusBorder: Color?,
    /** How dark the shadow of a focused tile is (Google's surfaces barely lift). */
    val liftShadow: Float,
) {
    val glass: Boolean get() = look == Look.GLASS
    val paper: Boolean get() = look == Look.PAPER

    companion object {
        val Glass = KhStyle(
            look = Look.GLASS,
            focusFill = Color.White,
            onFocus = Color(0xFF0A0A0A),
            surface = Color(0xE61F1F23),
            surfaceHigh = Color(0x24FFFFFF),
            page = Color(0xFF2F2E2E),
            accent = Color(0xFF0A0A0A),
            iconCircle = Color(0x29FFFFFF),
            heading = Color(0x80FFFFFF),
            tileFocusScale = 1.2f,
            tileRadius = 14.dp,
            focusBorder = null,
            liftShadow = 0.85f,
        )

        val Paper = KhStyle(
            look = Look.PAPER,
            focusFill = Color(0xFFE4F3FF),
            onFocus = Color(0xFF0B1D2A),
            surface = Color(0xFF141D23),
            surfaceHigh = Color(0xFF1D272E),
            page = Color(0xFF0B141A),
            accent = Color(0xFF004A77),
            iconCircle = Color(0xFF1D272E),
            heading = Color(0xFF959EA7),
            tileFocusScale = 1.1f,
            tileRadius = 12.dp,
            focusBorder = Color(0xFFE4F3FF),
            liftShadow = 0.45f,
        )

        fun of(look: Look): KhStyle = if (look == Look.PAPER) Paper else Glass
    }
}

val LocalKhStyle = staticCompositionLocalOf { KhStyle.Glass }
