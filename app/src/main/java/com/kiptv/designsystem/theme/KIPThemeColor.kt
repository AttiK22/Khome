// COPY of KIPTV designsystem/theme/KIPThemeColor.kt — do not edit: run scripts/copy_kiptv_design.py
package com.kiptv.designsystem.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Premium theme palette — Android port of iOS `KIPThemeColor` (ThemeService.swift).
 *
 * A single picked color drives BOTH the primary accent ([Color] → `KipPrimary`)
 * AND the in-app KIPTV logo (resolved per-color in the app module). One enum,
 * one user choice — they always move together, exactly like iOS/tvOS.
 *
 * The [id] is the identifier persisted in `user_settings.theme_primary_color`
 * (shared with the Apple clients) and cached locally in DataStore. The order of
 * [entries] is the swatch-carousel order (matches iOS `allCases`).
 *
 * Note: unlike iOS/tvOS there are no alternate launcher icons on Android, so the
 * choice only affects the accent color and the in-app logo — same net effect as
 * tvOS, where alternate icons are dormant.
 */
enum class KIPThemeColor(
    val id: String,
    /** Primary hex used as `KipPrimary` when this option is active. */
    private val hex: Long,
    /** Darker variant for `KipPrimaryDark` (gradients, pressed states). */
    private val darkHex: Long,
) {
    RED("red", 0xFFAD0009, 0xFF7D040A),
    GOLD("gold", 0xFFD4A017, 0xFF9A7012),
    SILVER("silver", 0xFF9CA3AF, 0xFF6B7280),
    WHITE("white", 0xFFFFFFFF, 0xFFD4D4D4),
    BROWN("brown", 0xFF6B3F1F, 0xFF4A2912),
    FUCHSIA("fuchsia", 0xFFC026D3, 0xFF86198F),
    GREEN("green", 0xFF15803D, 0xFF0D5128),
    INDIGO("indigo", 0xFF4338CA, 0xFF312E81),
    LIME("lime", 0xFF65A30D, 0xFF4D7C0F),
    ORANGE("orange", 0xFFEA580C, 0xFFA03A06),
    PURPLE("purple", 0xFF7E22CE, 0xFF581C87),
    TEAL("teal", 0xFF0D9488, 0xFF0F766E);

    val color: Color get() = Color(hex)
    val darkColor: Color get() = Color(darkHex)

    /** True when this is the free/default brand color (red). */
    val isDefault: Boolean get() = this == default

    /** i18n key for the display name (e.g. "appearance.color.gold"). */
    val localizationKey: String get() = "appearance.color.$id"

    /**
     * Base drawable resource name for the matching KIPTV logo. Red uses the
     * base brand asset (`kiptv_logo`); every other color has a `kiptv_logo_<id>`
     * variant. Resolved to an `R.drawable` id in the app module.
     */
    val logoResName: String get() = if (this == RED) "kiptv_logo" else "kiptv_logo_$id"

    // region On-primary content color (iOS parity)

    /**
     * Perceived luminance (0 = black … 1 = white) of the primary color. Used to
     * decide whether content placed ON a primary-colored fill should be light
     * or dark.
     */
    private val luminance: Double
        get() {
            val r = ((hex shr 16) and 0xFF) / 255.0
            val g = ((hex shr 8) and 0xFF) / 255.0
            val b = (hex and 0xFF) / 255.0
            return 0.299 * r + 0.587 * g + 0.114 * b
        }

    /**
     * True when the primary is light enough (e.g. White) that white content on
     * top of a primary-colored FILL would be illegible → use dark content.
     * Threshold 0.7: today only White (lum 1.0) flips.
     */
    private val prefersDarkContent: Boolean get() = luminance > 0.7

    /**
     * True when the primary color is light (today only White). Public twin of
     * [prefersDarkContent] for callers that draw an accent-tinted icon/glyph on
     * top of a WHITE fill (e.g. the tvOS-style focused settings row): a light
     * primary on white is illegible, so they flip the tint to [onColor].
     */
    val isLightPrimary: Boolean get() = prefersDarkContent

    /**
     * Content color for anything drawn ON a primary-colored fill: filled button
     * labels, filled badges, selected-chip text, etc. White for dark themes,
     * near-black for the White theme.
     */
    val onColor: Color get() = if (prefersDarkContent) Color(0xFF0A0A0A) else Color.White

    /**
     * Tint for switch-style controls whose ON track is filled with the theme
     * color but whose knob is a system-drawn white circle. On a light theme
     * (White) a pure-white track makes the knob vanish — for light themes we
     * darken the track to a smoke/silver white; other themes keep the primary.
     */
    val controlTintColor: Color get() = if (prefersDarkContent) Color(0xFFD4D4D4) else color

    // endregion

    companion object {
        /** The free / default brand color. Free users keep this without an upsell. */
        val default: KIPThemeColor = RED

        /** Resolve an id ("red", "gold", …) back to the enum, falling back to [default]. */
        fun from(id: String?): KIPThemeColor =
            entries.firstOrNull { it.id == id } ?: default
    }
}

/**
 * Global, Compose-observable holder for the active theme color — the Android
 * twin of iOS's `ThemeService.shared.currentColor`.
 *
 * `Color.kt`'s `KipPrimary` / `KipPrimaryDark` / `KipOnPrimary` / `KipControlTint`
 * are computed getters that read [current]; any composable that reads them
 * subscribes to this state and recomposes when the theme changes — no call-site
 * changes needed. The value is pushed here from the app root, which bridges
 * `ThemeRepository.themeColorId` (DataStore cache + Supabase sync) into it.
 */
object KipThemeState {
    var current: KIPThemeColor by mutableStateOf(KIPThemeColor.default)
}
