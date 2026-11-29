package com.kiptv.home.design

import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.designsystem.icon.KipGlyph.Part
import com.kiptv.designsystem.icon.KipGlyph.Role

/**
 * The icons a Home needs and KIPTV's set does not have (network, inputs, recent apps), drawn in the
 * same language: 24x24 grid, "line and fill", one colour, the same part roles — so they sit next to
 * KIPTV's without looking like guests. Path codes as in the generated set: 0 move, 1 line, 2 curve, 3 close.
 *
 * Written by hand here because they are KHome's alone. If one of them is ever wanted in KIPTV too,
 * it moves to KIPTV's `scripts/icons/glyphs_source.py` and comes back through the copy script.
 */
object KhGlyphs {
    val Wifi = KipGlyph(
        name = "wifi",
        parts = listOf(
            Part(Role.Line, -1, floatArrayOf(0f, 2.1f, 9.1f, 2f, 7.57f, 3.63f, 16.43f, 3.63f, 21.9f, 9.1f)),
            Part(Role.Line, -1, floatArrayOf(0f, 5.28f, 12.28f, 2f, 8.99f, 8.57f, 15.01f, 8.57f, 18.72f, 12.28f)),
            Part(Role.Line, -1, floatArrayOf(0f, 8.46f, 15.46f, 2f, 10.42f, 13.51f, 13.58f, 13.51f, 15.54f, 15.46f)),
            Part(Role.Dot, -1, floatArrayOf(0f, 10.65f, 19f, 2f, 10.65f, 19.75f, 11.25f, 20.35f, 12f, 20.35f, 2f, 12.75f, 20.35f, 13.35f, 19.75f, 13.35f, 19f, 2f, 13.35f, 18.25f, 12.75f, 17.65f, 12f, 17.65f, 2f, 11.25f, 17.65f, 10.65f, 18.25f, 10.65f, 19f, 3f)),
        ),
    )

    val Offline = KipGlyph(
        name = "offline",
        parts = listOf(
            Part(Role.ThinLine, -1, floatArrayOf(0f, 2.1f, 9.1f, 2f, 7.57f, 3.63f, 16.43f, 3.63f, 21.9f, 9.1f)),
            Part(Role.ThinLine, -1, floatArrayOf(0f, 5.28f, 12.28f, 2f, 8.99f, 8.57f, 15.01f, 8.57f, 18.72f, 12.28f)),
            Part(Role.ThinLine, -1, floatArrayOf(0f, 8.46f, 15.46f, 2f, 10.42f, 13.51f, 13.58f, 13.51f, 15.54f, 15.46f)),
            Part(Role.Dot, -1, floatArrayOf(0f, 10.65f, 19f, 2f, 10.65f, 19.75f, 11.25f, 20.35f, 12f, 20.35f, 2f, 12.75f, 20.35f, 13.35f, 19.75f, 13.35f, 19f, 2f, 13.35f, 18.25f, 12.75f, 17.65f, 12f, 17.65f, 2f, 11.25f, 17.65f, 10.65f, 18.25f, 10.65f, 19f, 3f)),
            Part(Role.Line, -1, floatArrayOf(0f, 4.2f, 3.6f, 1f, 19.8f, 20.4f)),
        ),
    )

    val Wired = KipGlyph(
        name = "wired",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 6.8f, 9f, 1f, 17.2f, 9f, 2f, 18.42f, 9f, 19.4f, 9.98f, 19.4f, 11.2f, 1f, 19.4f, 16.8f, 2f, 19.4f, 18.02f, 18.42f, 19f, 17.2f, 19f, 1f, 6.8f, 19f, 2f, 5.58f, 19f, 4.6f, 18.02f, 4.6f, 16.8f, 1f, 4.6f, 11.2f, 2f, 4.6f, 9.98f, 5.58f, 9f, 6.8f, 9f, 3f)),
            Part(Role.Line, -1, floatArrayOf(0f, 9f, 9f, 1f, 9f, 5.6f, 1f, 15f, 5.6f, 1f, 15f, 9f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 8.6f, 13f, 1f, 8.6f, 15.2f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 12f, 13f, 1f, 12f, 15.2f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 15.4f, 13f, 1f, 15.4f, 15.2f)),
        ),
    )

    val Input = KipGlyph(
        name = "input",
        parts = listOf(
            Part(Role.Line, -1, floatArrayOf(0f, 10.5f, 4.6f, 1f, 17f, 4.6f, 2f, 18.4f, 4.6f, 19.5f, 5.7f, 19.5f, 7.1f, 1f, 19.5f, 16.9f, 2f, 19.5f, 18.3f, 18.4f, 19.4f, 17f, 19.4f, 1f, 10.5f, 19.4f)),
            Part(Role.Line, -1, floatArrayOf(0f, 3.6f, 12f, 1f, 14f, 12f)),
            Part(Role.Line, -1, floatArrayOf(0f, 10.4f, 8.4f, 1f, 14f, 12f, 1f, 10.4f, 15.6f)),
        ),
    )

    val Recent = KipGlyph(
        name = "recent",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 3.4f, 12f, 2f, 3.4f, 16.75f, 7.25f, 20.6f, 12f, 20.6f, 2f, 16.75f, 20.6f, 20.6f, 16.75f, 20.6f, 12f, 2f, 20.6f, 7.25f, 16.75f, 3.4f, 12f, 3.4f, 2f, 7.25f, 3.4f, 3.4f, 7.25f, 3.4f, 12f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 12f, 7.4f, 1f, 12f, 12f, 1f, 15.3f, 14.1f)),
        ),
    )

    /** Standby (the round "power" mark). */
    val Power = KipGlyph(
        name = "power",
        parts = listOf(
            Part(Role.Line, -1, floatArrayOf(0f, 12f, 3.4f, 1f, 12f, 11.4f)),
            Part(Role.Line, -1, floatArrayOf(0f, 16.62f, 6.99f, 2f, 19.14f, 8.96f, 20.13f, 12.32f, 19.09f, 15.34f, 2f, 18.05f, 18.37f, 15.2f, 20.4f, 12f, 20.4f, 2f, 8.8f, 20.4f, 5.95f, 18.37f, 4.91f, 15.34f, 2f, 3.87f, 12.32f, 4.86f, 8.96f, 7.38f, 6.99f)),
        ),
    )

    /** Two switches: the control centre (Apple TV's own mark for it). */
    val Controls = KipGlyph(
        name = "controls",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 6.5f, 4.4f, 1f, 17.5f, 4.4f, 2f, 19.32f, 4.4f, 20.8f, 5.88f, 20.8f, 7.7f, 2f, 20.8f, 9.52f, 19.32f, 11f, 17.5f, 11f, 1f, 6.5f, 11f, 2f, 4.68f, 11f, 3.2f, 9.52f, 3.2f, 7.7f, 2f, 3.2f, 5.88f, 4.68f, 4.4f, 6.5f, 4.4f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 16.6f, 6f, 2f, 17.54f, 6f, 18.3f, 6.76f, 18.3f, 7.7f, 2f, 18.3f, 8.64f, 17.54f, 9.4f, 16.6f, 9.4f, 2f, 15.66f, 9.4f, 14.9f, 8.64f, 14.9f, 7.7f, 2f, 14.9f, 6.76f, 15.66f, 6f, 16.6f, 6f, 3f)),
            Part(Role.Shape, -1, floatArrayOf(0f, 6.5f, 13f, 1f, 17.5f, 13f, 2f, 19.32f, 13f, 20.8f, 14.48f, 20.8f, 16.3f, 2f, 20.8f, 18.12f, 19.32f, 19.6f, 17.5f, 19.6f, 1f, 6.5f, 19.6f, 2f, 4.68f, 19.6f, 3.2f, 18.12f, 3.2f, 16.3f, 2f, 3.2f, 14.48f, 4.68f, 13f, 6.5f, 13f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 7.4f, 14.6f, 2f, 8.34f, 14.6f, 9.1f, 15.36f, 9.1f, 16.3f, 2f, 9.1f, 17.24f, 8.34f, 18f, 7.4f, 18f, 2f, 6.46f, 18f, 5.7f, 17.24f, 5.7f, 16.3f, 2f, 5.7f, 15.36f, 6.46f, 14.6f, 7.4f, 14.6f, 3f)),
        ),
    )

    // Added 28/11: the folders, the timer and the screensaver of Apple TV's Home.
    val Folder = KipGlyph(
        name = "folder",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 3.2f, 7.2f, 2f, 3.2f, 5.98f, 4.18f, 5f, 5.4f, 5f, 1f, 9.2f, 5f, 2f, 9.85f, 5f, 10.45f, 5.32f, 10.82f, 5.85f, 1f, 11.6f, 7f, 1f, 18.6f, 7f, 2f, 19.82f, 7f, 20.8f, 7.98f, 20.8f, 9.2f, 1f, 20.8f, 16.8f, 2f, 20.8f, 18.02f, 19.82f, 19f, 18.6f, 19f, 1f, 5.4f, 19f, 2f, 4.18f, 19f, 3.2f, 18.02f, 3.2f, 16.8f, 1f, 3.2f, 7.2f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 3.4f, 10f, 1f, 20.6f, 10f)),
        ),
    )

    val Add = KipGlyph(
        name = "add",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 12f, 3.2f, 2f, 16.86f, 3.2f, 20.8f, 7.14f, 20.8f, 12f, 2f, 20.8f, 16.86f, 16.86f, 20.8f, 12f, 20.8f, 2f, 7.14f, 20.8f, 3.2f, 16.86f, 3.2f, 12f, 2f, 3.2f, 7.14f, 7.14f, 3.2f, 12f, 3.2f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 12f, 7.8f, 1f, 12f, 16.2f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 7.8f, 12f, 1f, 16.2f, 12f)),
        ),
    )

    val Rename = KipGlyph(
        name = "rename",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 15.3f, 4.3f, 2f, 16.1f, 3.5f, 17.4f, 3.5f, 18.2f, 4.3f, 1f, 19.7f, 5.8f, 2f, 20.5f, 6.6f, 20.5f, 7.9f, 19.7f, 8.7f, 1f, 9.1f, 19.3f, 1f, 4.2f, 20.4f, 1f, 5.3f, 15.5f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 13.4f, 6.2f, 1f, 17.8f, 10.6f)),
        ),
    )

    val Timer = KipGlyph(
        name = "timer",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 12f, 4f, 2f, 16.75f, 4f, 20.6f, 7.85f, 20.6f, 12.6f, 2f, 20.6f, 17.35f, 16.75f, 21.2f, 12f, 21.2f, 2f, 7.25f, 21.2f, 3.4f, 17.35f, 3.4f, 12.6f, 2f, 3.4f, 7.85f, 7.25f, 4f, 12f, 4f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 12f, 12.6f, 1f, 8.2f, 8.8f)),
            Part(Role.Line, -1, floatArrayOf(0f, 12f, 2.2f, 1f, 12f, 4f)),
        ),
    )

    val Picture = KipGlyph(
        name = "picture",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 5.6f, 5f, 1f, 18.4f, 5f, 2f, 19.73f, 5f, 20.8f, 6.07f, 20.8f, 7.4f, 1f, 20.8f, 16.6f, 2f, 20.8f, 17.93f, 19.73f, 19f, 18.4f, 19f, 1f, 5.6f, 19f, 2f, 4.27f, 19f, 3.2f, 17.93f, 3.2f, 16.6f, 1f, 3.2f, 7.4f, 2f, 3.2f, 6.07f, 4.27f, 5f, 5.6f, 5f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 3.6f, 17.2f, 1f, 9f, 11.6f, 1f, 13.2f, 15.6f, 1f, 15.6f, 13.4f, 1f, 20.4f, 17.6f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 15.6f, 7.7f, 2f, 16.43f, 7.7f, 17.1f, 8.37f, 17.1f, 9.2f, 2f, 17.1f, 10.03f, 16.43f, 10.7f, 15.6f, 10.7f, 2f, 14.77f, 10.7f, 14.1f, 10.03f, 14.1f, 9.2f, 2f, 14.1f, 8.37f, 14.77f, 7.7f, 15.6f, 7.7f, 3f)),
        ),
    )

    // Added 29/11: the kinds of device that can be plugged into the TV (input tiles).
    val Gamepad = KipGlyph(
        name = "gamepad",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 7.2f, 6.8f, 1f, 16.8f, 6.8f, 2f, 19.2f, 6.8f, 20.6f, 8.6f, 21.2f, 11.2f, 1f, 21.9f, 15.2f, 2f, 22.3f, 17.6f, 20.4f, 19.3f, 18.4f, 17.9f, 1f, 16.2f, 16.2f, 1f, 7.8f, 16.2f, 1f, 5.6f, 17.9f, 2f, 3.6f, 19.3f, 1.7f, 17.6f, 2.1f, 15.2f, 1f, 2.8f, 11.2f, 2f, 3.4f, 8.6f, 4.8f, 6.8f, 7.2f, 6.8f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 6.2f, 11.4f, 1f, 9.8f, 11.4f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 8f, 9.6f, 1f, 8f, 13.2f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 15.6f, 9.15f, 2f, 16.18f, 9.15f, 16.65f, 9.62f, 16.65f, 10.2f, 2f, 16.65f, 10.78f, 16.18f, 11.25f, 15.6f, 11.25f, 2f, 15.02f, 11.25f, 14.55f, 10.78f, 14.55f, 10.2f, 2f, 14.55f, 9.62f, 15.02f, 9.15f, 15.6f, 9.15f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 17.6f, 11.35f, 2f, 18.18f, 11.35f, 18.65f, 11.82f, 18.65f, 12.4f, 2f, 18.65f, 12.98f, 18.18f, 13.45f, 17.6f, 13.45f, 2f, 17.02f, 13.45f, 16.55f, 12.98f, 16.55f, 12.4f, 2f, 16.55f, 11.82f, 17.02f, 11.35f, 17.6f, 11.35f, 3f)),
        ),
    )

    val Box = KipGlyph(
        name = "box",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 6f, 7.6f, 1f, 18f, 7.6f, 2f, 19.44f, 7.6f, 20.6f, 8.76f, 20.6f, 10.2f, 1f, 20.6f, 13.2f, 2f, 20.6f, 14.64f, 19.44f, 15.8f, 18f, 15.8f, 1f, 6f, 15.8f, 2f, 4.56f, 15.8f, 3.4f, 14.64f, 3.4f, 13.2f, 1f, 3.4f, 10.2f, 2f, 3.4f, 8.76f, 4.56f, 7.6f, 6f, 7.6f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 17.2f, 10.8f, 2f, 17.7f, 10.8f, 18.1f, 11.2f, 18.1f, 11.7f, 2f, 18.1f, 12.2f, 17.7f, 12.6f, 17.2f, 12.6f, 2f, 16.7f, 12.6f, 16.3f, 12.2f, 16.3f, 11.7f, 2f, 16.3f, 11.2f, 16.7f, 10.8f, 17.2f, 10.8f, 3f)),
            Part(Role.Line, -1, floatArrayOf(0f, 6.6f, 18.9f, 1f, 17.4f, 18.9f)),
        ),
    )

    val Stick = KipGlyph(
        name = "stick",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 5.2f, 9f, 1f, 13f, 9f, 2f, 14.44f, 9f, 15.6f, 10.16f, 15.6f, 11.6f, 1f, 15.6f, 12.4f, 2f, 15.6f, 13.84f, 14.44f, 15f, 13f, 15f, 1f, 5.2f, 15f, 2f, 3.76f, 15f, 2.6f, 13.84f, 2.6f, 12.4f, 1f, 2.6f, 11.6f, 2f, 2.6f, 10.16f, 3.76f, 9f, 5.2f, 9f, 3f)),
            Part(Role.Shape, -1, floatArrayOf(0f, 16.3f, 10.3f, 1f, 19.7f, 10.3f, 2f, 20.09f, 10.3f, 20.4f, 10.61f, 20.4f, 11f, 1f, 20.4f, 13f, 2f, 20.4f, 13.39f, 20.09f, 13.7f, 19.7f, 13.7f, 1f, 16.3f, 13.7f, 2f, 15.91f, 13.7f, 15.6f, 13.39f, 15.6f, 13f, 1f, 15.6f, 11f, 2f, 15.6f, 10.61f, 15.91f, 10.3f, 16.3f, 10.3f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 6f, 11.1f, 2f, 6.5f, 11.1f, 6.9f, 11.5f, 6.9f, 12f, 2f, 6.9f, 12.5f, 6.5f, 12.9f, 6f, 12.9f, 2f, 5.5f, 12.9f, 5.1f, 12.5f, 5.1f, 12f, 2f, 5.1f, 11.5f, 5.5f, 11.1f, 6f, 11.1f, 3f)),
        ),
    )

    val Decoder = KipGlyph(
        name = "decoder",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 4.6f, 10.4f, 1f, 19.4f, 10.4f, 2f, 20.39f, 10.4f, 21.2f, 11.21f, 21.2f, 12.2f, 1f, 21.2f, 15.8f, 2f, 21.2f, 16.79f, 20.39f, 17.6f, 19.4f, 17.6f, 1f, 4.6f, 17.6f, 2f, 3.61f, 17.6f, 2.8f, 16.79f, 2.8f, 15.8f, 1f, 2.8f, 12.2f, 2f, 2.8f, 11.21f, 3.61f, 10.4f, 4.6f, 10.4f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 6.4f, 13.05f, 2f, 6.92f, 13.05f, 7.35f, 13.48f, 7.35f, 14f, 2f, 7.35f, 14.52f, 6.92f, 14.95f, 6.4f, 14.95f, 2f, 5.88f, 14.95f, 5.45f, 14.52f, 5.45f, 14f, 2f, 5.45f, 13.48f, 5.88f, 13.05f, 6.4f, 13.05f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 10f, 14f, 1f, 17.6f, 14f)),
            Part(Role.Line, -1, floatArrayOf(0f, 8.4f, 5.4f, 1f, 12f, 9.6f, 1f, 15.6f, 5.4f)),
        ),
    )

    val Disc = KipGlyph(
        name = "disc",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 12f, 3.2f, 2f, 16.86f, 3.2f, 20.8f, 7.14f, 20.8f, 12f, 2f, 20.8f, 16.86f, 16.86f, 20.8f, 12f, 20.8f, 2f, 7.14f, 20.8f, 3.2f, 16.86f, 3.2f, 12f, 2f, 3.2f, 7.14f, 7.14f, 3.2f, 12f, 3.2f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 12f, 9.4f, 2f, 13.44f, 9.4f, 14.6f, 10.56f, 14.6f, 12f, 2f, 14.6f, 13.44f, 13.44f, 14.6f, 12f, 14.6f, 2f, 10.56f, 14.6f, 9.4f, 13.44f, 9.4f, 12f, 2f, 9.4f, 10.56f, 10.56f, 9.4f, 12f, 9.4f, 3f)),
        ),
    )

    /** The TV itself (aerial and channels): a screen with rabbit ears. The system tile of the TV's own app. */
    val AntennaTv = KipGlyph(
        name = "antenna_tv",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 4.8f, 8f, 1f, 19.2f, 8f, 2f, 20.19f, 8f, 21f, 8.81f, 21f, 9.8f, 1f, 21f, 17.8f, 2f, 21f, 18.79f, 20.19f, 19.6f, 19.2f, 19.6f, 1f, 4.8f, 19.6f, 2f, 3.81f, 19.6f, 3f, 18.79f, 3f, 17.8f, 1f, 3f, 9.8f, 2f, 3f, 8.81f, 3.81f, 8f, 4.8f, 8f, 3f)),
            Part(Role.Line, -1, floatArrayOf(0f, 12f, 7.6f, 1f, 8.4f, 3.6f)),
            Part(Role.Line, -1, floatArrayOf(0f, 12f, 7.6f, 1f, 15.6f, 3.6f)),
        ),
    )

    /** Help: a question mark in a ring (the maker's manual, the TV's help). */
    val Help = KipGlyph(
        name = "help",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 12f, 3f, 2f, 16.97f, 3f, 21f, 7.03f, 21f, 12f, 2f, 21f, 16.97f, 16.97f, 21f, 12f, 21f, 2f, 7.03f, 21f, 3f, 16.97f, 3f, 12f, 2f, 3f, 7.03f, 7.03f, 3f, 12f, 3f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 9.5f, 9.6f, 2f, 9.5f, 8.2f, 10.62f, 7.1f, 12f, 7.1f, 2f, 13.38f, 7.1f, 14.5f, 8.15f, 14.5f, 9.45f, 2f, 14.5f, 10.75f, 13.5f, 11.3f, 12.7f, 11.85f, 2f, 12.25f, 12.17f, 12f, 12.6f, 12f, 13.2f, 1f, 12f, 13.7f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 12f, 15.55f, 2f, 12.61f, 15.55f, 13.1f, 16.04f, 13.1f, 16.65f, 2f, 13.1f, 17.26f, 12.61f, 17.75f, 12f, 17.75f, 2f, 11.39f, 17.75f, 10.9f, 17.26f, 10.9f, 16.65f, 2f, 10.9f, 16.04f, 11.39f, 15.55f, 12f, 15.55f, 3f)),
        ),
    )

    /** The web: a globe (the TV's browser). */
    val Globe = KipGlyph(
        name = "globe",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 12f, 3f, 2f, 16.97f, 3f, 21f, 7.03f, 21f, 12f, 2f, 21f, 16.97f, 16.97f, 21f, 12f, 21f, 2f, 7.03f, 21f, 3f, 16.97f, 3f, 12f, 2f, 3f, 7.03f, 7.03f, 3f, 12f, 3f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 12f, 3f, 2f, 14.1f, 3f, 15.8f, 7.03f, 15.8f, 12f, 2f, 15.8f, 16.97f, 14.1f, 21f, 12f, 21f, 2f, 9.9f, 21f, 8.2f, 16.97f, 8.2f, 12f, 2f, 8.2f, 7.03f, 9.9f, 3f, 12f, 3f, 3f)),
            Part(Role.InnerLine, -1, floatArrayOf(0f, 3.2f, 12f, 1f, 20.8f, 12f)),
        ),
    )

    val Monitor = KipGlyph(
        name = "monitor",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 4.8f, 4.4f, 1f, 19.2f, 4.4f, 2f, 20.19f, 4.4f, 21f, 5.21f, 21f, 6.2f, 1f, 21f, 13.6f, 2f, 21f, 14.59f, 20.19f, 15.4f, 19.2f, 15.4f, 1f, 4.8f, 15.4f, 2f, 3.81f, 15.4f, 3f, 14.59f, 3f, 13.6f, 1f, 3f, 6.2f, 2f, 3f, 5.21f, 3.81f, 4.4f, 4.8f, 4.4f, 3f)),
            Part(Role.Line, -1, floatArrayOf(0f, 12f, 15.4f, 1f, 12f, 19.2f)),
            Part(Role.Line, -1, floatArrayOf(0f, 8f, 19.6f, 1f, 16f, 19.6f)),
        ),
    )

    val Speaker = KipGlyph(
        name = "speaker",
        parts = listOf(
            Part(Role.Shape, -1, floatArrayOf(0f, 5f, 9.2f, 1f, 19f, 9.2f, 2f, 20.55f, 9.2f, 21.8f, 10.45f, 21.8f, 12f, 1f, 21.8f, 12f, 2f, 21.8f, 13.55f, 20.55f, 14.8f, 19f, 14.8f, 1f, 5f, 14.8f, 2f, 3.45f, 14.8f, 2.2f, 13.55f, 2.2f, 12f, 1f, 2.2f, 12f, 2f, 2.2f, 10.45f, 3.45f, 9.2f, 5f, 9.2f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 7f, 10.95f, 2f, 7.58f, 10.95f, 8.05f, 11.42f, 8.05f, 12f, 2f, 8.05f, 12.58f, 7.58f, 13.05f, 7f, 13.05f, 2f, 6.42f, 13.05f, 5.95f, 12.58f, 5.95f, 12f, 2f, 5.95f, 11.42f, 6.42f, 10.95f, 7f, 10.95f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 12f, 10.95f, 2f, 12.58f, 10.95f, 13.05f, 11.42f, 13.05f, 12f, 2f, 13.05f, 12.58f, 12.58f, 13.05f, 12f, 13.05f, 2f, 11.42f, 13.05f, 10.95f, 12.58f, 10.95f, 12f, 2f, 10.95f, 11.42f, 11.42f, 10.95f, 12f, 10.95f, 3f)),
            Part(Role.InnerDot, -1, floatArrayOf(0f, 17f, 10.95f, 2f, 17.58f, 10.95f, 18.05f, 11.42f, 18.05f, 12f, 2f, 18.05f, 12.58f, 17.58f, 13.05f, 17f, 13.05f, 2f, 16.42f, 13.05f, 15.95f, 12.58f, 15.95f, 12f, 2f, 15.95f, 11.42f, 16.42f, 10.95f, 17f, 10.95f, 3f)),
        ),
    )
}
