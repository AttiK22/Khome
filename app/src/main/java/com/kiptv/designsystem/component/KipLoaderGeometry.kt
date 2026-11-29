// COPY of KIPTV designsystem/component/KipLoaderGeometry.kt — do not edit: run scripts/copy_kiptv_design.py
// GENERATO da scripts/icons/generate_loader_geometry.py dagli SVG di shared/assets/logos/kiptv/mark/.
// Non modificare a mano: rilanciare lo script.

package com.kiptv.designsystem.component

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import com.kiptv.designsystem.theme.KIPThemeColor

/**
 * La K del logo divisa nei tre tratti che `KipLoader` accende a turno. Coordinate degli SVG
 * del logo (lato 1024, prima della loro `scale(2)`); ogni contorno e' una lista piatta
 * x0, y0, x1, y1, …
 */
internal object KipLoaderGeometry {
    /** Riquadro quadrato dell'animazione attorno alla K, in coordinate SVG. */
    const val BOX_X = 190f
    const val BOX_Y = 153.5f
    const val BOX_SIZE = 700f

    /** Tratto davanti (`#al`). */
    val stem = floatArrayOf(
        316.1f, 206f, 311.2f, 206.6f, 305.8f, 209.1f, 301.4f, 213.3f, 298.9f, 218f,
        207f, 488.1f, 206f, 492.8f, 206.9f, 499.9f, 301f, 787.8f, 303f, 791.9f,
        305.2f, 794.6f, 310.9f, 798.5f, 317.8f, 800f, 486.3f, 800f, 491.8f, 799.1f,
        497.2f, 796.1f, 501.4f, 791.4f, 503.7f, 785.6f, 503.5f, 777.6f, 413.9f, 507.8f,
        413f, 501.2f, 414f, 496.2f, 507.1f, 228.6f, 507.7f, 224.2f, 506.9f, 218.8f,
        504.1f, 213.2f, 500.2f, 209.4f, 494.6f, 206.7f, 489.9f, 206f,
    )

    /** Braccio alto: braccia (`#bl`) meno il tratto davanti, sopra la punta. */
    val upper = floatArrayOf(
        649.5f, 206.1f, 643.1f, 207.7f, 638.7f, 210.6f, 454f, 381.3f, 416.2f, 490f,
        600.9f, 490f, 600.3f, 484.4f, 601.4f, 479.3f, 603.9f, 474.7f, 606.3f, 472.1f,
        868.1f, 237.6f, 872.2f, 232.3f, 874.2f, 225.7f, 873.5f, 218.8f, 870.3f, 212.7f,
        865f, 208.3f, 858.4f, 206.1f,
    )

    /** Braccio basso: braccia meno il tratto davanti, sotto la punta. */
    val lower = floatArrayOf(
        414f, 496.2f, 413f, 501.2f, 413.9f, 507.8f, 446.7f, 606.6f, 641.6f, 797.3f,
        646.3f, 799.4f, 649.8f, 800f, 831.1f, 800.9f, 835.8f, 800.2f, 839.9f, 798.5f,
        845.8f, 793.1f, 848.4f, 787.4f, 848.9f, 781.1f, 847.6f, 775.9f, 844.3f, 770.8f,
        604.7f, 497.4f, 601.9f, 493f, 600.9f, 490f, 416.2f, 490f,
    )

    /** Ombra del tratto davanti sul braccio alto. */
    val upperShadow = floatArrayOf(
        586.6f, 310.1f, 587.6f, 306f, 587.6f, 302.4f, 585.1f, 294.7f, 567.5f, 276.5f,
        454f, 381.3f, 416.2f, 490f, 524f, 490f,
    )

    /** Ombra del tratto davanti sul braccio basso. */
    val lowerShadow = floatArrayOf(
        493.5f, 586.2f, 493f, 581.2f, 494f, 576.2f, 524f, 490f, 416.2f, 490f,
        413.2f, 499.5f, 413f, 502.8f, 413.9f, 507.8f, 446.7f, 606.6f, 526f, 684.4f,
    )

    /** Baricentri dei tre tratti: centro della loro piccola crescita quando si accendono. */
    val stemCenter = Offset(358.3f, 501f)
    val upperCenter = Offset(630.5f, 341.4f)
    val lowerCenter = Offset(618.6f, 647.2f)

    /** Estremi dei gradienti del logo, tratto davanti (`#al`) e braccia (`#bl`). */
    val stemGradientStart = Offset(206f, 206f)
    val stemGradientEnd = Offset(311.6f, 800f)
    val armsGradientStart = Offset(446.9f, 206f)
    val armsGradientEnd = Offset(553.7f, 800.9f)
}

/** I colori della K del logo in un tema: gradiente del tratto davanti, delle braccia e l'ombra. */
internal data class KipLogoPalette(
    val stem: List<Color>,
    val arms: List<Color>,
    val shadow: Color,
    val shadowAlpha: Float,
)

/** I colori della K del logo in questo tema, presi dal suo SVG. */
internal fun KIPThemeColor.logoPalette(): KipLogoPalette = when (this) {
    KIPThemeColor.RED -> KipLogoPalette(
        stem = listOf(Color(0xFFFF5F55), Color(0xFFE8352B), Color(0xFFCC1F1E)),
        arms = listOf(Color(0xFFEE3C30), Color(0xFFD2231F)),
        shadow = Color(0xFF4A0508),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.GOLD -> KipLogoPalette(
        stem = listOf(Color(0xFFFDD355), Color(0xFFE6B932), Color(0xFFC89F26)),
        arms = listOf(Color(0xFFEABD38), Color(0xFFCAA22C)),
        shadow = Color(0xFF48390E),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.SILVER -> KipLogoPalette(
        stem = listOf(Color(0xFFCDD2D7), Color(0xFFB9BEC3), Color(0xFFA1A5AA)),
        arms = listOf(Color(0xFFBDC1C6), Color(0xFFA2A6AB)),
        shadow = Color(0xFF3A3B3D),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.WHITE -> KipLogoPalette(
        stem = listOf(Color(0xFFFEFEFE), Color(0xFFFAFAFA), Color(0xFFF4F4F4)),
        arms = listOf(Color(0xFFFAFAFA), Color(0xFFD5D5D5)),
        shadow = Color(0xFF000000),
        shadowAlpha = 0.09f,
    )
    KIPThemeColor.BROWN -> KipLogoPalette(
        stem = listOf(Color(0xFF926440), Color(0xFF85532D), Color(0xFF744724)),
        arms = listOf(Color(0xFF875630), Color(0xFF744928)),
        shadow = Color(0xFF2A1A0D),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.FUCHSIA -> KipLogoPalette(
        stem = listOf(Color(0xFFFD47BA), Color(0xFFE6229E), Color(0xFFC81887)),
        arms = listOf(Color(0xFFEA28A3), Color(0xFFCA1E8A)),
        shadow = Color(0xFF480931),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.GREEN -> KipLogoPalette(
        stem = listOf(Color(0xFF30AC6A), Color(0xFF179C55), Color(0xFF108848)),
        arms = listOf(Color(0xFF1B9F59), Color(0xFF14884B)),
        shadow = Color(0xFF06311A),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.INDIGO -> KipLogoPalette(
        stem = listOf(Color(0xFF4792FD), Color(0xFF2274E6), Color(0xFF1861C8)),
        arms = listOf(Color(0xFF2879EA), Color(0xFF1E65CA)),
        shadow = Color(0xFF092348),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.LIME -> KipLogoPalette(
        stem = listOf(Color(0xFFA8FD47), Color(0xFF8AE622), Color(0xFF76C818)),
        arms = listOf(Color(0xFF8FEA28), Color(0xFF79CA1E)),
        shadow = Color(0xFF2A4809),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.ORANGE -> KipLogoPalette(
        stem = listOf(Color(0xFFFD9B47), Color(0xFFE67E22), Color(0xFFC86A18)),
        arms = listOf(Color(0xFFEA8328), Color(0xFFCA6E1E)),
        shadow = Color(0xFF482609),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.PURPLE -> KipLogoPalette(
        stem = listOf(Color(0xFFA247FD), Color(0xFF8422E6), Color(0xFF7018C8)),
        arms = listOf(Color(0xFF8928EA), Color(0xFF731ECA)),
        shadow = Color(0xFF280948),
        shadowAlpha = 0.3f,
    )
    KIPThemeColor.TEAL -> KipLogoPalette(
        stem = listOf(Color(0xFF47FDF0), Color(0xFF22E6D9), Color(0xFF18C8BC)),
        arms = listOf(Color(0xFF28EADD), Color(0xFF1ECABE)),
        shadow = Color(0xFF094844),
        shadowAlpha = 0.3f,
    )
}
