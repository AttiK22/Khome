package com.kiptv.home.design

import android.graphics.BitmapShader
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ShaderBrush
import androidx.compose.ui.graphics.drawscope.DrawScope

/**
 * Apple's Liquid Glass, as a shader on the graphics chip (Android 13+, AGSL), drawn over the picture of the screen
 * taken when the panel opened (Glass.capture). What makes glass read as LIQUID rather than frosted:
 *  - little blur: what is behind stays recognisable;
 *  - a lens at the rim: within a band along the edge the surface curves like a drop, and what is just OUTSIDE the
 *    glass is pulled into that band, bent (the height profile is a circular arc, Prismal's and Kyant's model:
 *    displacement = strength · (1 − √(1 − x²)), x = 1 at the edge, 0 where the band ends);
 *  - a faint split of colours where the bend is strongest (chromatic dispersion);
 *  - light on the curve: a bright line on the upper-left edge, a fainter one on the lower-right, a soft glow down
 *    the bevel, and a touch of darkening in the middle so white text stays readable.
 * The shape is a rounded rectangle as a signed distance field: the shader also draws its anti-aliased outline,
 * so nothing is clipped. It runs only while a panel is being drawn: a still panel draws no frames.
 */
object LiquidGlass {
    /** False also once the shader failed on this TV (an odd graphics driver): the frosted glass of before takes over. */
    @Volatile private var broken = false
    val supported: Boolean get() = Build.VERSION.SDK_INT >= 33 && !broken

    private const val SHADER = """
uniform shader backdrop;
uniform float2 size;
uniform float2 origin;
uniform float2 toScreen;
uniform float2 imageScale;
uniform float radius;
uniform float bevel;
uniform float strength;
uniform float4 film;
uniform float shade;
uniform float light;

float sdRoundRect(float2 p, float2 halfSize, float r) {
    float2 q = abs(p) - halfSize + r;
    return length(max(q, 0.0)) + min(max(q.x, q.y), 0.0) - r;
}

float3 pick(float2 screen) {
    return float3(backdrop.eval(screen * imageScale).rgb);
}

half4 main(float2 coord) {
    float2 halfSize = size * 0.5;
    float2 p = coord - halfSize;
    float d = sdRoundRect(p, halfSize, radius);
    float coverage = clamp(0.5 - d, 0.0, 1.0);
    if (coverage <= 0.0) return half4(0.0);

    // The outward direction of the edge, from the field itself.
    float2 n = float2(
        sdRoundRect(p + float2(1.0, 0.0), halfSize, radius) - sdRoundRect(p - float2(1.0, 0.0), halfSize, radius),
        sdRoundRect(p + float2(0.0, 1.0), halfSize, radius) - sdRoundRect(p - float2(0.0, 1.0), halfSize, radius));
    n = n / max(length(n), 0.0001);

    // 1 at the edge, 0 where the bevel ends; the drop's circular profile turns it into the bend.
    float x = clamp(1.0 + d / bevel, 0.0, 1.0);
    float bend = strength * (1.0 - sqrt(max(0.0, 1.0 - x * x)));

    float2 screen = origin + coord * toScreen;
    float2 pull = n * bend;
    // Red bends a little more than blue: a hint of a prism where the bend is strongest.
    float3 c = float3(
        pick(screen + pull * 1.12).r,
        pick(screen + pull).g,
        pick(screen + pull * 0.88).b);

    // Darker in the middle for readable text, a light film over all.
    c = mix(c, float3(0.0), shade);
    c = mix(c, film.rgb, film.a);

    // Light caught by the curve: strongest at the very rim, from the upper left; an echo on the lower right.
    float2 l = normalize(float2(-1.0, -1.25));
    float facing = dot(n, l);
    float rim = 1.0 - smoothstep(0.0, 2.2, -d);
    float glow = x * x;
    float lit = max(facing, 0.0);
    float echo = max(-facing, 0.0) * 0.45;
    c += float3(light * (rim * (0.75 * lit + 0.40 * echo + 0.12) + glow * (0.14 * lit + 0.05 * echo)));

    return half4(half3(clamp(c, 0.0, 1.0) * coverage), half(coverage));
}
"""

    /** One glass surface: its shader, kept while the surface lives (the backdrop changes with each panel). */
    class Surface {
        private var shader: Any? = null
        private var source: android.graphics.Bitmap? = null

        /**
         * Draws the glass over this whole scope. [a] and [b] are where the scope's corners are on the screen now
         * (a panel growing into place moves them at every frame), [radius] its corners in pixels, [tint] the film,
         * [bright] how strong its light is.
         */
        fun draw(scope: DrawScope, backdrop: Backdrop, a: Offset, b: Offset, radius: Float, tint: Color, bright: Float): Boolean {
            if (Build.VERSION.SDK_INT < 33 || broken) return false
            return try {
                drawApi33(scope, backdrop, a, b, radius, tint, bright)
                true
            } catch (_: Throwable) {
                // Never a crash of the Home for a look: this TV gets the frosted glass from now on.
                broken = true
                false
            }
        }

        @RequiresApi(33)
        private fun drawApi33(scope: DrawScope, backdrop: Backdrop, a: Offset, b: Offset, radius: Float, tint: Color, bright: Float) {
            val lens = backdrop.lens ?: return
            val runtime = (shader as? RuntimeShader) ?: RuntimeShader(SHADER).also { shader = it }
            if (source !== lens) {
                // Smoothly between the pixels of the small picture: it is stretched three times.
                runtime.setInputShader("backdrop", BitmapShader(lens, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply { filterMode = BitmapShader.FILTER_MODE_LINEAR })
                source = lens
            }
            val w = scope.size.width; val h = scope.size.height
            if (w <= 0f || h <= 0f) return
            val minHalf = minOf(w, h) / 2f
            val r = radius.coerceAtMost(minHalf)
            // The band of the lens: most of the corner, never more than a third of the surface's short side.
            val bevel = minOf(r * 0.9f, minHalf * 0.66f).coerceAtLeast(4f)
            runtime.setFloatUniform("size", w, h)
            runtime.setFloatUniform("origin", a.x, a.y)
            runtime.setFloatUniform("toScreen", (b.x - a.x) / w, (b.y - a.y) / h)
            runtime.setFloatUniform("imageScale", lens.width / backdrop.screenWidth.toFloat(), lens.height / backdrop.screenHeight.toFloat())
            runtime.setFloatUniform("radius", r)
            runtime.setFloatUniform("bevel", bevel)
            runtime.setFloatUniform("strength", bevel * 0.75f)
            runtime.setFloatUniform("film", tint.red, tint.green, tint.blue, (tint.alpha * 1.4f).coerceAtMost(1f))
            runtime.setFloatUniform("shade", 0.30f)
            runtime.setFloatUniform("light", 0.8f * bright)
            scope.drawRect(ShaderBrush(runtime))
        }
    }
}
