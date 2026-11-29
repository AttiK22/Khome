// COPY of KIPTV designsystem/icon/KipGlyphs.kt — do not edit: run scripts/copy_kiptv_design.py
// GENERATO da scripts/icons/generate_glyphs.py — non modificare a mano: rilanciare lo script.
// Sorgente: scripts/icons/glyphs_source.py.

package com.kiptv.designsystem.icon

import com.kiptv.designsystem.icon.KipGlyph.Channel
import com.kiptv.designsystem.icon.KipGlyph.Motion
import com.kiptv.designsystem.icon.KipGlyph.Part
import com.kiptv.designsystem.icon.KipGlyph.Property
import com.kiptv.designsystem.icon.KipGlyph.Role

/**
 * Le icone KIPTV nostre, uguali su tutte le app: le schede e le voci delle impostazioni.
 * Si disegnano con [KipGlyphIcon]. Tracciati: 0 x y (sposta), 1 x y (linea),
 * 2 x1 y1 x2 y2 x y (curva), 3 (chiudi), su una griglia 24×24. Movimenti: per gruppo
 * (-1 = icona intera) origine, ritardo e durata in ms, canali con tempi (0…1), valori e una
 * curva di Bézier per tratto (4 numeri ciascuna).
 */
object KipGlyphs {
    val Home = KipGlyph(
        name = "home",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 11.23f, 4.23f, 2f, 11.74f, 3.81f, 12.26f, 3.81f, 12.77f, 4.23f, 1f, 19.43f, 9.67f, 2f,
                19.94f, 10.09f, 20.2f, 10.63f, 20.2f, 11.3f, 1f, 20.2f, 18.2f, 2f, 20.2f, 19.67f, 19.47f,
                20.4f, 18f, 20.4f, 1f, 6f, 20.4f, 2f, 4.53f, 20.4f, 3.8f, 19.67f, 3.8f, 18.2f, 1f, 3.8f,
                11.3f, 2f, 3.8f, 10.63f, 4.06f, 10.09f, 4.57f, 9.67f, 3f
            )),
            Part(Role.OutlineOnly, 0, floatArrayOf(
                0f, 10.3f, 20.4f, 1f, 10.3f, 16.6f, 2f, 10.3f, 15.66f, 11.06f, 14.9f, 12f, 14.9f, 2f, 12.94f,
                14.9f, 13.7f, 15.66f, 13.7f, 16.6f, 1f, 13.7f, 20.4f
            )),
            Part(Role.Knock, 0, floatArrayOf(
                0f, 10.3f, 22f, 1f, 10.3f, 16.6f, 2f, 10.3f, 15.66f, 11.06f, 14.9f, 12f, 14.9f, 2f, 12.94f,
                14.9f, 13.7f, 15.66f, 13.7f, 16.6f, 1f, 13.7f, 22f, 3f
            )),
        ),
        motions = listOf(
            // b
            Motion(-1, 12f, 20.4f, delayMs = 0, durationMs = 550, channels = listOf(
                Channel(Property.TranslateY, floatArrayOf(0f, 0.45f, 0.72f, 1f), floatArrayOf(-2.6f, 0f, 0f, 0f), floatArrayOf(0.3f, 0.7f, 0.3f, 1f, 0.3f, 0.7f, 0.3f, 1f, 0.3f, 0.7f, 0.3f, 1f)),
                Channel(Property.ScaleX, floatArrayOf(0f, 0.45f, 0.72f, 1f), floatArrayOf(1f, 1.07f, 0.98f, 1f), floatArrayOf(0.3f, 0.7f, 0.3f, 1f, 0.3f, 0.7f, 0.3f, 1f, 0.3f, 0.7f, 0.3f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 0.45f, 0.72f, 1f), floatArrayOf(1f, 0.9f, 1.03f, 1f), floatArrayOf(0.3f, 0.7f, 0.3f, 1f, 0.3f, 0.7f, 0.3f, 1f, 0.3f, 0.7f, 0.3f, 1f)),
            )),
            // door
            Motion(0, 12f, 22f, delayMs = 220, durationMs = 400, channels = listOf(
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.4f, 0.5f, 1f)),
            )),
        ),
    )

    val Settings = KipGlyph(
        name = "impostazioni",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 10.1f, 5.16f, 1f, 10.47f, 2.83f, 2f, 11.48f, 2.66f, 12.52f, 2.66f, 13.53f, 2.83f, 1f,
                13.9f, 5.16f, 2f, 14.46f, 5.31f, 15f, 5.54f, 15.5f, 5.82f, 1f, 17.4f, 4.43f, 2f, 18.24f,
                5.03f, 18.97f, 5.76f, 19.57f, 6.6f, 1f, 18.18f, 8.5f, 2f, 18.46f, 9f, 18.69f, 9.54f, 18.84f,
                10.1f, 1f, 21.17f, 10.47f, 2f, 21.34f, 11.48f, 21.34f, 12.52f, 21.17f, 13.53f, 1f, 18.84f,
                13.9f, 2f, 18.69f, 14.46f, 18.46f, 15f, 18.18f, 15.5f, 1f, 19.57f, 17.4f, 2f, 18.97f, 18.24f,
                18.24f, 18.97f, 17.4f, 19.57f, 1f, 15.5f, 18.18f, 2f, 15f, 18.46f, 14.46f, 18.69f, 13.9f,
                18.84f, 1f, 13.53f, 21.17f, 2f, 12.52f, 21.34f, 11.48f, 21.34f, 10.47f, 21.17f, 1f, 10.1f,
                18.84f, 2f, 9.54f, 18.69f, 9f, 18.46f, 8.5f, 18.18f, 1f, 6.6f, 19.57f, 2f, 5.76f, 18.97f,
                5.03f, 18.24f, 4.43f, 17.4f, 1f, 5.82f, 15.5f, 2f, 5.54f, 15f, 5.31f, 14.46f, 5.16f, 13.9f,
                1f, 2.83f, 13.53f, 2f, 2.66f, 12.52f, 2.66f, 11.48f, 2.83f, 10.47f, 1f, 5.16f, 10.1f, 2f,
                5.31f, 9.54f, 5.54f, 9f, 5.82f, 8.5f, 1f, 4.43f, 6.6f, 2f, 5.03f, 5.76f, 5.76f, 5.03f, 6.6f,
                4.43f, 1f, 8.5f, 5.82f, 2f, 9f, 5.54f, 9.54f, 5.31f, 10.1f, 5.16f, 3f
            )),
            Part(Role.OutlineOnly, -1, floatArrayOf(
                0f, 9.2f, 12f, 2f, 9.2f, 13.55f, 10.45f, 14.8f, 12f, 14.8f, 2f, 13.55f, 14.8f, 14.8f, 13.55f,
                14.8f, 12f, 2f, 14.8f, 10.45f, 13.55f, 9.2f, 12f, 9.2f, 2f, 10.45f, 9.2f, 9.2f, 10.45f, 9.2f,
                12f, 3f
            )),
            Part(Role.Knock, -1, floatArrayOf(
                0f, 8.8f, 12f, 2f, 8.8f, 13.77f, 10.23f, 15.2f, 12f, 15.2f, 2f, 13.77f, 15.2f, 15.2f, 13.77f,
                15.2f, 12f, 2f, 15.2f, 10.23f, 13.77f, 8.8f, 12f, 8.8f, 2f, 10.23f, 8.8f, 8.8f, 10.23f, 8.8f,
                12f, 3f
            )),
        ),
        motions = listOf(
            // b
            Motion(-1, 12f, 12f, delayMs = 0, durationMs = 700, channels = listOf(
                Channel(Property.Rotate, floatArrayOf(0f, 1f), floatArrayOf(0f, 45f), floatArrayOf(0.35f, 1.5f, 0.5f, 1f)),
            )),
        ),
    )

    val Theme = KipGlyph(
        name = "tema",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 12f, 3.5f, 2f, 7.31f, 3.5f, 3.5f, 7.31f, 3.5f, 12f, 2f, 3.5f, 16.69f, 7.31f, 20.5f, 12f,
                20.5f, 2f, 13f, 20.5f, 13.7f, 19.75f, 13.7f, 18.85f, 2f, 13.7f, 18.4f, 13.53f, 18f, 13.25f,
                17.7f, 2f, 12.97f, 17.4f, 12.8f, 17f, 12.8f, 16.55f, 2f, 12.8f, 15.65f, 13.53f, 14.9f,
                14.45f, 14.9f, 1f, 16.4f, 14.9f, 2f, 18.66f, 14.9f, 20.5f, 13.06f, 20.5f, 10.8f, 2f, 20.5f,
                6.75f, 16.7f, 3.5f, 12f, 3.5f, 3f
            )),
            Part(Role.InnerDot, 0, floatArrayOf(
                0f, 6.1f, 12f, 2f, 6.1f, 12.46f, 6.35f, 12.89f, 6.75f, 13.13f, 2f, 7.15f, 13.36f, 7.65f,
                13.36f, 8.05f, 13.13f, 2f, 8.45f, 12.89f, 8.7f, 12.46f, 8.7f, 12f, 2f, 8.7f, 11.54f, 8.45f,
                11.11f, 8.05f, 10.87f, 2f, 7.65f, 10.64f, 7.15f, 10.64f, 6.75f, 10.87f, 2f, 6.35f, 11.11f,
                6.1f, 11.54f, 6.1f, 12f, 3f
            )),
            Part(Role.InnerDot, 1, floatArrayOf(
                0f, 8f, 7.9f, 2f, 8f, 8.36f, 8.25f, 8.79f, 8.65f, 9.03f, 2f, 9.05f, 9.26f, 9.55f, 9.26f,
                9.95f, 9.03f, 2f, 10.35f, 8.79f, 10.6f, 8.36f, 10.6f, 7.9f, 2f, 10.6f, 7.44f, 10.35f, 7.01f,
                9.95f, 6.77f, 2f, 9.55f, 6.54f, 9.05f, 6.54f, 8.65f, 6.77f, 2f, 8.25f, 7.01f, 8f, 7.44f, 8f,
                7.9f, 3f
            )),
            Part(Role.InnerDot, 2, floatArrayOf(
                0f, 12.6f, 7.3f, 2f, 12.6f, 7.76f, 12.85f, 8.19f, 13.25f, 8.43f, 2f, 13.65f, 8.66f, 14.15f,
                8.66f, 14.55f, 8.43f, 2f, 14.95f, 8.19f, 15.2f, 7.76f, 15.2f, 7.3f, 2f, 15.2f, 6.84f, 14.95f,
                6.41f, 14.55f, 6.17f, 2f, 14.15f, 5.94f, 13.65f, 5.94f, 13.25f, 6.17f, 2f, 12.85f, 6.41f,
                12.6f, 6.84f, 12.6f, 7.3f, 3f
            )),
            Part(Role.InnerDot, 3, floatArrayOf(
                0f, 15.6f, 10.6f, 2f, 15.6f, 11.06f, 15.85f, 11.49f, 16.25f, 11.73f, 2f, 16.65f, 11.96f,
                17.15f, 11.96f, 17.55f, 11.73f, 2f, 17.95f, 11.49f, 18.2f, 11.06f, 18.2f, 10.6f, 2f, 18.2f,
                10.14f, 17.95f, 9.71f, 17.55f, 9.47f, 2f, 17.15f, 9.24f, 16.65f, 9.24f, 16.25f, 9.47f, 2f,
                15.85f, 9.71f, 15.6f, 10.14f, 15.6f, 10.6f, 3f
            )),
        ),
        motions = listOf(
            // b
            Motion(-1, 12f, 20f, delayMs = 0, durationMs = 700, channels = listOf(
                Channel(Property.Rotate, floatArrayOf(0f, 0.6f, 1f), floatArrayOf(-8f, 2f, 0f), floatArrayOf(0f, 0f, 0.58f, 1f, 0f, 0f, 0.58f, 1f)),
            )),
            // d1
            Motion(0, 7.4f, 12f, delayMs = 80, durationMs = 340, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
            )),
            // d2
            Motion(1, 9.3f, 7.9f, delayMs = 160, durationMs = 340, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
            )),
            // d3
            Motion(2, 13.9f, 7.3f, delayMs = 240, durationMs = 340, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
            )),
            // d4
            Motion(3, 16.9f, 10.6f, delayMs = 320, durationMs = 340, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1.6f, 0.5f, 1f)),
            )),
        ),
    )

    val Display = KipGlyph(
        name = "visualizzazione",
        parts = listOf(
            Part(Role.Shape, 0, floatArrayOf(
                0f, 5.8f, 4f, 1f, 9.2f, 4f, 2f, 10.19f, 4f, 11f, 4.81f, 11f, 5.8f, 1f, 11f, 9.2f, 2f, 11f,
                10.19f, 10.19f, 11f, 9.2f, 11f, 1f, 5.8f, 11f, 2f, 4.81f, 11f, 4f, 10.19f, 4f, 9.2f, 1f, 4f,
                5.8f, 2f, 4f, 4.81f, 4.81f, 4f, 5.8f, 4f, 3f
            )),
            Part(Role.Shape, 1, floatArrayOf(
                0f, 14.8f, 4f, 1f, 18.2f, 4f, 2f, 19.19f, 4f, 20f, 4.81f, 20f, 5.8f, 1f, 20f, 9.2f, 2f, 20f,
                10.19f, 19.19f, 11f, 18.2f, 11f, 1f, 14.8f, 11f, 2f, 13.81f, 11f, 13f, 10.19f, 13f, 9.2f, 1f,
                13f, 5.8f, 2f, 13f, 4.81f, 13.81f, 4f, 14.8f, 4f, 3f
            )),
            Part(Role.Shape, 2, floatArrayOf(
                0f, 14.8f, 13f, 1f, 18.2f, 13f, 2f, 19.19f, 13f, 20f, 13.81f, 20f, 14.8f, 1f, 20f, 18.2f, 2f,
                20f, 19.19f, 19.19f, 20f, 18.2f, 20f, 1f, 14.8f, 20f, 2f, 13.81f, 20f, 13f, 19.19f, 13f,
                18.2f, 1f, 13f, 14.8f, 2f, 13f, 13.81f, 13.81f, 13f, 14.8f, 13f, 3f
            )),
            Part(Role.Shape, 3, floatArrayOf(
                0f, 5.8f, 13f, 1f, 9.2f, 13f, 2f, 10.19f, 13f, 11f, 13.81f, 11f, 14.8f, 1f, 11f, 18.2f, 2f,
                11f, 19.19f, 10.19f, 20f, 9.2f, 20f, 1f, 5.8f, 20f, 2f, 4.81f, 20f, 4f, 19.19f, 4f, 18.2f,
                1f, 4f, 14.8f, 2f, 4f, 13.81f, 4.81f, 13f, 5.8f, 13f, 3f
            )),
        ),
        motions = listOf(
            // q1
            Motion(0, 7.5f, 7.5f, delayMs = 0, durationMs = 360, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.Alpha, floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
            )),
            // q2
            Motion(1, 16.5f, 7.5f, delayMs = 70, durationMs = 360, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.Alpha, floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
            )),
            // q3
            Motion(2, 16.5f, 16.5f, delayMs = 140, durationMs = 360, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.Alpha, floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
            )),
            // q4
            Motion(3, 7.5f, 16.5f, delayMs = 210, durationMs = 360, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0.45f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
                Channel(Property.Alpha, floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1f), floatArrayOf(0.3f, 1.5f, 0.5f, 1f)),
            )),
        ),
    )

    val Downloads = KipGlyph(
        name = "download",
        parts = listOf(
            Part(Role.Line, 0, floatArrayOf(
                0f, 12f, 3.8f, 1f, 12f, 14.4f, 0f, 7.8f, 10.2f, 1f, 12f, 14.4f, 1f, 16.2f, 10.2f
            )),
            Part(Role.Line, 1, floatArrayOf(
                0f, 4.4f, 15f, 1f, 4.4f, 18f, 2f, 4.4f, 19.38f, 5.52f, 20.5f, 6.9f, 20.5f, 1f, 17.1f, 20.5f,
                2f, 18.48f, 20.5f, 19.6f, 19.38f, 19.6f, 18f, 1f, 19.6f, 15f
            )),
        ),
        motions = listOf(
            // ar
            Motion(0, 12f, 12f, delayMs = 0, durationMs = 600, channels = listOf(
                Channel(Property.TranslateY, floatArrayOf(0f, 0.45f, 0.7f, 1f), floatArrayOf(-6f, 1.4f, -0.5f, 0f), floatArrayOf(0.5f, 0f, 0.9f, 0.6f, 0f, 0f, 0.58f, 1f, 0.25f, 0.1f, 0.25f, 1f)),
                Channel(Property.Alpha, floatArrayOf(0f, 0.45f, 1f), floatArrayOf(0f, 1f, 1f), floatArrayOf(0.5f, 0f, 0.9f, 0.6f, 0f, 0f, 0.58f, 1f)),
            )),
            // tr
            Motion(1, 12f, 20.5f, delayMs = 0, durationMs = 600, channels = listOf(
                Channel(Property.ScaleX, floatArrayOf(0f, 0.4f, 0.52f, 0.76f, 1f), floatArrayOf(1f, 1f, 1.06f, 0.99f, 1f), floatArrayOf(0.25f, 0.1f, 0.25f, 1f, 0.25f, 0.1f, 0.25f, 1f, 0.25f, 0.1f, 0.25f, 1f, 0.25f, 0.1f, 0.25f, 1f)),
                Channel(Property.ScaleY, floatArrayOf(0f, 0.4f, 0.52f, 0.76f, 1f), floatArrayOf(1f, 1f, 0.82f, 1.03f, 1f), floatArrayOf(0.25f, 0.1f, 0.25f, 1f, 0.25f, 0.1f, 0.25f, 1f, 0.25f, 0.1f, 0.25f, 1f, 0.25f, 0.1f, 0.25f, 1f)),
            )),
        ),
    )

    val Info = KipGlyph(
        name = "info",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 3.4f, 12f, 2f, 3.4f, 16.75f, 7.25f, 20.6f, 12f, 20.6f, 2f, 16.75f, 20.6f, 20.6f, 16.75f,
                20.6f, 12f, 2f, 20.6f, 7.25f, 16.75f, 3.4f, 12f, 3.4f, 2f, 7.25f, 3.4f, 3.4f, 7.25f, 3.4f,
                12f, 3f
            )),
            Part(Role.InnerDot, 0, floatArrayOf(
                0f, 10.75f, 8f, 2f, 10.75f, 8.69f, 11.31f, 9.25f, 12f, 9.25f, 2f, 12.69f, 9.25f, 13.25f,
                8.69f, 13.25f, 8f, 2f, 13.25f, 7.31f, 12.69f, 6.75f, 12f, 6.75f, 2f, 11.31f, 6.75f, 10.75f,
                7.31f, 10.75f, 8f, 3f
            )),
            Part(Role.InnerLine, 1, floatArrayOf(
                0f, 12f, 11.3f, 1f, 12f, 16.6f
            )),
        ),
        motions = listOf(
            // dot
            Motion(0, 12f, 12f, delayMs = 0, durationMs = 550, channels = listOf(
                Channel(Property.TranslateY, floatArrayOf(0f, 0.5f, 0.75f, 1f), floatArrayOf(-5f, 0.7f, -0.6f, 0f), floatArrayOf(0.5f, 0f, 0.9f, 0.6f, 0f, 0f, 0.58f, 1f, 0.25f, 0.1f, 0.25f, 1f)),
                Channel(Property.Alpha, floatArrayOf(0f, 0.5f, 1f), floatArrayOf(0f, 1f, 1f), floatArrayOf(0.5f, 0f, 0.9f, 0.6f, 0f, 0f, 0.58f, 1f)),
            )),
            // ln
            Motion(1, 12f, 16.6f, delayMs = 0, durationMs = 400, channels = listOf(
                Channel(Property.ScaleY, floatArrayOf(0f, 1f), floatArrayOf(0.3f, 1f), floatArrayOf(0.3f, 1.4f, 0.5f, 1f)),
            )),
        ),
    )

    val Switch = KipGlyph(
        name = "cambia",
        parts = listOf(
            Part(Role.Line, -1, floatArrayOf(
                0f, 4.5f, 8f, 1f, 19.1f, 8f, 0f, 15.6f, 4.5f, 1f, 19.1f, 8f, 1f, 15.6f, 11.5f
            )),
            Part(Role.Line, -1, floatArrayOf(
                0f, 19.5f, 16f, 1f, 4.9f, 16f, 0f, 8.4f, 12.5f, 1f, 4.9f, 16f, 1f, 8.4f, 19.5f
            )),
        ),
    )

    val Delete = KipGlyph(
        name = "cestino",
        parts = listOf(
            Part(Role.Line, -1, floatArrayOf(
                0f, 3.8f, 7f, 1f, 20.2f, 7f
            )),
            Part(Role.Line, -1, floatArrayOf(
                0f, 9.3f, 7f, 1f, 9.3f, 5.2f, 2f, 9.3f, 4.48f, 9.88f, 3.9f, 10.6f, 3.9f, 1f, 13.4f, 3.9f, 2f,
                14.12f, 3.9f, 14.7f, 4.48f, 14.7f, 5.2f, 1f, 14.7f, 7f
            )),
            Part(Role.Shape, -1, floatArrayOf(
                0f, 5.81f, 7.2f, 2f, 5.8f, 7.07f, 5.87f, 7f, 6f, 7f, 1f, 18f, 7f, 2f, 18.13f, 7f, 18.2f,
                7.07f, 18.19f, 7.2f, 1f, 17.33f, 18.51f, 2f, 17.24f, 19.7f, 16.6f, 20.3f, 15.4f, 20.3f, 1f,
                8.6f, 20.3f, 2f, 7.4f, 20.3f, 6.76f, 19.7f, 6.67f, 18.51f, 3f
            )),
            Part(Role.InnerLine, -1, floatArrayOf(
                0f, 10.2f, 10.8f, 1f, 10.2f, 16.6f, 0f, 13.8f, 10.8f, 1f, 13.8f, 16.6f
            )),
        ),
    )

    val Show = KipGlyph(
        name = "occhio",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 2.6f, 12f, 2f, 2.6f, 12f, 6f, 5.6f, 12f, 5.6f, 2f, 18f, 5.6f, 21.4f, 12f, 21.4f, 12f, 2f,
                21.4f, 12f, 18f, 18.4f, 12f, 18.4f, 2f, 6f, 18.4f, 2.6f, 12f, 2.6f, 12f, 3f
            )),
            Part(Role.InnerDot, -1, floatArrayOf(
                0f, 9.2f, 12f, 2f, 9.2f, 13.55f, 10.45f, 14.8f, 12f, 14.8f, 2f, 13.55f, 14.8f, 14.8f, 13.55f,
                14.8f, 12f, 2f, 14.8f, 10.45f, 13.55f, 9.2f, 12f, 9.2f, 2f, 10.45f, 9.2f, 9.2f, 10.45f, 9.2f,
                12f, 3f
            )),
        ),
    )

    val Hide = KipGlyph(
        name = "occhio_barrato",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 2.6f, 12f, 2f, 2.6f, 12f, 6f, 5.6f, 12f, 5.6f, 2f, 18f, 5.6f, 21.4f, 12f, 21.4f, 12f, 2f,
                21.4f, 12f, 18f, 18.4f, 12f, 18.4f, 2f, 6f, 18.4f, 2.6f, 12f, 2.6f, 12f, 3f
            )),
            Part(Role.InnerDot, -1, floatArrayOf(
                0f, 9.2f, 12f, 2f, 9.2f, 13.55f, 10.45f, 14.8f, 12f, 14.8f, 2f, 13.55f, 14.8f, 14.8f, 13.55f,
                14.8f, 12f, 2f, 14.8f, 10.45f, 13.55f, 9.2f, 12f, 9.2f, 2f, 10.45f, 9.2f, 9.2f, 10.45f, 9.2f,
                12f, 3f
            )),
            Part(Role.KnockLine, -1, floatArrayOf(
                0f, 5.4f, 2.6f, 1f, 21.6f, 18.8f
            )),
            Part(Role.Line, -1, floatArrayOf(
                0f, 4.2f, 3.8f, 1f, 20.2f, 19.8f
            )),
        ),
    )

    val Play = KipGlyph(
        name = "play",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(
                0f, 7.4f, 6.4f, 2f, 7.4f, 5.6f, 7.74f, 5.41f, 8.42f, 5.83f, 1f, 17.38f, 11.37f, 2f, 18.06f,
                11.79f, 18.06f, 12.21f, 17.38f, 12.63f, 1f, 8.42f, 18.17f, 2f, 7.74f, 18.59f, 7.4f, 18.4f,
                7.4f, 17.6f, 3f
            )),
        ),
    )

    val Reminders = KipGlyph(
        name = "promemoria",
        parts = listOf(
            Part(Role.Line, 0, floatArrayOf(
                0f, 12f, 3.2f, 1f, 12f, 5.6f
            )),
            Part(Role.Shape, 0, floatArrayOf(
                0f, 6.3f, 16.6f, 1f, 6.3f, 11.3f, 2f, 6.3f, 8.15f, 8.85f, 5.6f, 12f, 5.6f, 2f, 15.15f, 5.6f,
                17.7f, 8.15f, 17.7f, 11.3f, 1f, 17.7f, 16.6f, 1f, 19.4f, 18.5f, 1f, 4.6f, 18.5f, 3f
            )),
            Part(Role.Line, 1, floatArrayOf(
                0f, 10.1f, 20.6f, 2f, 10.37f, 21.42f, 11.14f, 21.98f, 12f, 21.98f, 2f, 12.86f, 21.98f,
                13.63f, 21.42f, 13.9f, 20.6f
            )),
        ),
        motions = listOf(
            // bell
            Motion(0, 12f, 4f, delayMs = 0, durationMs = 820, channels = listOf(
                Channel(Property.Rotate, floatArrayOf(0f, 0.18f, 0.42f, 0.64f, 0.83f, 1f), floatArrayOf(0f, 15f, -12f, 7f, -3f, 0f), floatArrayOf(0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f)),
            )),
            // clapper
            Motion(1, 12f, 12f, delayMs = 40, durationMs = 820, channels = listOf(
                Channel(Property.TranslateX, floatArrayOf(0f, 0.22f, 0.46f, 0.68f, 1f), floatArrayOf(0f, -1.4f, 1.2f, -0.6f, 0f), floatArrayOf(0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f, 0.42f, 0f, 0.58f, 1f)),
            )),
        ),
    )
}
