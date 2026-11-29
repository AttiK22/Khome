package com.kiptv.designsystem.theme

import androidx.compose.ui.graphics.Color

// KHome's own file (not a copy): the two colour getters the copied KIPTV files read.
// In KIPTV they live in Color.kt, together with much that KHome does not need.

/** The theme colour the user picked. */
val KipPrimary: Color get() = KipThemeState.current.color

/** Content on a theme-coloured fill. */
val KipOnPrimary: Color get() = KipThemeState.current.onColor

/** LIVE is this red with every theme (KIPTV rule). */
val KipLive = Color(0xFFAD0009)
