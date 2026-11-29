// COPY of KIPTV designsystem/icon/KipGlyph.kt — do not edit: run scripts/copy_kiptv_design.py
package com.kiptv.designsystem.icon

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import com.kiptv.home.design.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role as SemanticsRole
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/**
 * One of OUR icons — the tabs and the settings entries, the same drawing on every app instead of
 * Material / SF Symbols (user's choice of 2026-11-02). Drawn with [KipGlyphIcon]; the set is
 * [KipGlyphs], generated from `scripts/icons/glyphs_source.py` by `generate_glyphs.py`.
 *
 * "Line and fill": outlined when idle, filled when chosen (the selected tab, the row under the TV
 * cursor, the page open in a sidebar), in one colour. Each icon has a motion of its own that plays
 * as it fills (the clapperboard claps, the padlock opens…). iOS twin: `KIPGlyph.swift`; Windows has
 * a copy of this file.
 */
@Immutable
class KipGlyph internal constructor(
    val name: String,
    internal val parts: List<Part>,
    internal val motions: List<Motion> = emptyList(),
) {
    /** How a part is drawn — the roles of `glyphs_source.py`. */
    enum class Role {
        /** Closed shape: stroked, filled and stroked when filled. */
        Shape,
        /** Line: always stroked, bolder when filled. */
        Line,
        /** Line that stays thin when filled. */
        ThinLine,
        /** Dot: always filled. */
        Dot,
        /** Only in the outlined drawing. */
        OutlineOnly,
        /** Only in the filled drawing: a hole. */
        Knock,
        /** Only in the filled drawing: a cut. */
        KnockLine,
        /** Line inside a shape: stroked, a cut when filled. */
        InnerLine,
        /** Dot inside a shape: filled, a hole when filled. */
        InnerDot,
        /** Slider knob: hollow (hole + outline), filled when filled. */
        Knob,
    }

    enum class Property { TranslateX, TranslateY, Rotate, ScaleX, ScaleY, Alpha }

    /** A path of the 24×24 grid, its [role] and the group a motion moves (-1 = none, only the whole icon). */
    class Part internal constructor(internal val role: Role, internal val group: Int, ops: FloatArray) {
        internal val path: Path = ops.toPath()
    }

    /** The motion of one group (-1 = the whole icon) around ([originX], [originY]). */
    class Motion internal constructor(
        internal val group: Int,
        internal val originX: Float,
        internal val originY: Float,
        internal val delayMs: Int,
        internal val durationMs: Int,
        internal val channels: List<Channel>,
    ) {
        /** Where the motion is (0…1) at [timeMs] from the start: held at its ends, like CSS `both`. */
        internal fun progress(timeMs: Float): Float =
            if (durationMs <= 0) 1f else ((timeMs - delayMs) / durationMs).coerceIn(0f, 1f)
    }

    /** One property over time: keyframes at [offsets] (0…1) and a cubic Bézier per span. */
    class Channel internal constructor(
        internal val property: Property,
        private val offsets: FloatArray,
        private val values: FloatArray,
        bezier: FloatArray,
    ) {
        private val easings: Array<Easing> = Array(offsets.size - 1) { i ->
            CubicBezierEasing(bezier[i * 4], bezier[i * 4 + 1], bezier[i * 4 + 2], bezier[i * 4 + 3])
        }

        internal fun valueAt(p: Float): Float {
            if (p <= offsets[0]) return values[0]
            for (i in 0 until offsets.size - 1) {
                val end = offsets[i + 1]
                if (p <= end) {
                    val span = end - offsets[i]
                    val f = if (span <= 0f) 1f else (p - offsets[i]) / span
                    val e = easings[i].transform(f)
                    return values[i] + (values[i + 1] - values[i]) * e
                }
            }
            return values[values.size - 1]
        }
    }

    internal val durationMs: Int = motions.maxOfOrNull { it.delayMs + it.durationMs } ?: 0
    internal val wholeMotion: Motion? = motions.firstOrNull { it.group == -1 }
    private val groupMotions: Map<Int, Motion> = motions.filter { it.group >= 0 }.associateBy { it.group }
    internal fun motionOf(group: Int): Motion? = groupMotions[group]
}

/**
 * Draws [glyph] in [tint]: outlined, or [filled]. It plays its motion when [filled] turns true, and
 * again each time [replay] changes (a tap on a tab that is already chosen) — never on the first
 * frame, never with the system animations off ("Remove animations").
 */
@Composable
fun KipGlyphIcon(
    glyph: KipGlyph,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    filled: Boolean = false,
    replay: Int = 0,
) {
    val calm = rememberCalmMotion()
    val clock = remember(glyph) { Animatable(IDLE) }
    var wasFilled by remember(glyph) { mutableStateOf(filled) }
    val firstReplay = remember(glyph) { replay }

    suspend fun play() {
        if (calm || glyph.durationMs == 0) return
        val total = glyph.durationMs.toFloat()
        clock.snapTo(0f)
        clock.animateTo(total, tween(glyph.durationMs, easing = LinearEasing))
        clock.snapTo(IDLE)
    }
    LaunchedEffect(glyph, filled) {
        val becameFilled = filled && !wasFilled
        wasFilled = filled
        if (becameFilled) play() else clock.snapTo(IDLE)
    }
    LaunchedEffect(glyph, replay) {
        if (replay != firstReplay) play()
    }

    val described = if (contentDescription != null) {
        Modifier.semantics {
            this.contentDescription = contentDescription
            role = SemanticsRole.Image
        }
    } else {
        Modifier
    }
    Canvas(
        modifier
            .size(KipGlyphDefaults.Size)
            .then(described)
            // Offscreen: the holes of the filled drawing cut through the icon only, never through
            // what is behind it; the tint's own alpha is applied once to the whole icon so a fill
            // and its stroke do not add up where they overlap.
            .graphicsLayer {
                alpha = tint.alpha
                compositingStrategy = CompositingStrategy.Offscreen
            },
    ) {
        val time = clock.value
        val k = min(size.width, size.height) / GRID
        val ink = tint.copy(alpha = 1f)
        translate((size.width - GRID * k) / 2f, (size.height - GRID * k) / 2f) {
            scale(k, k, pivot = Offset.Zero) {
                val playing = time >= 0f
                withMotion(if (playing) glyph.wholeMotion else null, time) { wholeAlpha ->
                    for (part in glyph.parts) {
                        val motion = if (playing && part.group >= 0) glyph.motionOf(part.group) else null
                        withMotion(motion, time) { alpha -> drawPart(part, filled, ink, wholeAlpha * alpha) }
                    }
                }
            }
        }
    }
}

object KipGlyphDefaults {
    /** The size of a Material icon, which these replace. */
    val Size = 24.dp
}

private const val GRID = 24f
private const val IDLE = -1f
private val STROKE = Stroke(width = 1.75f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val STROKE_BOLD = Stroke(width = 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round)
private val KNOCK = Stroke(width = 1.6f, cap = StrokeCap.Round, join = StrokeJoin.Round)

private inline fun DrawScope.withMotion(motion: KipGlyph.Motion?, timeMs: Float, block: DrawScope.(alpha: Float) -> Unit) {
    if (motion == null) {
        block(1f)
        return
    }
    val p = motion.progress(timeMs)
    var tx = 0f
    var ty = 0f
    var rotation = 0f
    var sx = 1f
    var sy = 1f
    var alpha = 1f
    for (channel in motion.channels) {
        val v = channel.valueAt(p)
        when (channel.property) {
            KipGlyph.Property.TranslateX -> tx = v
            KipGlyph.Property.TranslateY -> ty = v
            KipGlyph.Property.Rotate -> rotation = v
            KipGlyph.Property.ScaleX -> sx = v
            KipGlyph.Property.ScaleY -> sy = v
            KipGlyph.Property.Alpha -> alpha = v.coerceIn(0f, 1f)
        }
    }
    withTransform({
        translate(motion.originX + tx, motion.originY + ty)
        rotate(rotation, pivot = Offset.Zero)
        // A scale of exactly 0 would leave a matrix that cannot be inverted.
        scale(max(sx, 0.001f), max(sy, 0.001f), pivot = Offset.Zero)
        translate(-motion.originX, -motion.originY)
    }) { block(alpha) }
}

private fun DrawScope.drawPart(part: KipGlyph.Part, filled: Boolean, ink: Color, alpha: Float) {
    val path = part.path
    when (part.role) {
        KipGlyph.Role.Shape -> {
            if (filled) drawPath(path, ink, alpha, Fill)
            drawPath(path, ink, alpha, STROKE)
        }
        KipGlyph.Role.Line -> drawPath(path, ink, alpha, if (filled) STROKE_BOLD else STROKE)
        KipGlyph.Role.ThinLine -> drawPath(path, ink, alpha, STROKE)
        KipGlyph.Role.Dot -> drawPath(path, ink, alpha, Fill)
        KipGlyph.Role.OutlineOnly -> if (!filled) drawPath(path, ink, alpha, STROKE)
        KipGlyph.Role.Knock -> if (filled) knock(path, alpha, Fill)
        KipGlyph.Role.KnockLine -> if (filled) knock(path, alpha, KNOCK)
        KipGlyph.Role.InnerLine -> if (filled) knock(path, alpha, KNOCK) else drawPath(path, ink, alpha, STROKE)
        KipGlyph.Role.InnerDot -> if (filled) knock(path, alpha, Fill) else drawPath(path, ink, alpha, Fill)
        KipGlyph.Role.Knob -> {
            if (filled) drawPath(path, ink, alpha, Fill) else knock(path, alpha, Fill)
            drawPath(path, ink, alpha, STROKE)
        }
    }
}

/** Takes the colour away under [path] (scaled by [alpha], so a hole fading in starts invisible). */
private fun DrawScope.knock(path: Path, alpha: Float, style: androidx.compose.ui.graphics.drawscope.DrawStyle) =
    drawPath(path, Color.Black, alpha, style, blendMode = BlendMode.DstOut)

/** 0 x y = move, 1 x y = line, 2 x1 y1 x2 y2 x y = curve, 3 = close. */
private fun FloatArray.toPath(): Path {
    val path = Path()
    var i = 0
    while (i < size) {
        when (this[i].toInt()) {
            0 -> { path.moveTo(this[i + 1], this[i + 2]); i += 3 }
            1 -> { path.lineTo(this[i + 1], this[i + 2]); i += 3 }
            2 -> { path.cubicTo(this[i + 1], this[i + 2], this[i + 3], this[i + 4], this[i + 5], this[i + 6]); i += 7 }
            else -> { path.close(); i += 1 }
        }
    }
    return path
}

/** True when the system animations are off ("Remove animations"): then the icons only switch. */
@Composable
private fun rememberCalmMotion(): Boolean {
    val context = LocalContext.current
    return remember(context) {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}
