package com.kiptv.home.ui

import com.kiptv.home.design.LocalKhStyle
import com.kiptv.home.apps.BannerStore
import androidx.compose.ui.platform.LocalDensity
import com.kiptv.home.design.Lab
import androidx.compose.ui.graphics.CompositingStrategy
import android.util.Log
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.MarqueeSpacing
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kiptv.designsystem.icon.KipGlyphIcon
import com.kiptv.designsystem.icon.KipGlyphs
import com.kiptv.designsystem.theme.KipOnPrimary
import com.kiptv.designsystem.theme.KipPrimary
import com.kiptv.home.BuildConfig
import com.kiptv.home.KHomeApp
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.LocalKhColors
import com.kiptv.home.design.softShadow

val TileRadius = 14.dp
val TileShape = RoundedCornerShape(TileRadius)

/** Apple TV's own: the focused app is a little more than a fifth larger. */
const val FOCUS_SCALE = 1.2f
private const val PRESSED_SCALE = 0.94f
private const val MOVING_SCALE = 1.06f

/** How a tile comes forward and settles back: quick, with the faintest overshoot (about 200 ms). */
val FocusSpring = spring<Float>(dampingRatio = 0.74f, stiffness = 560f)

/** What makes a picture read as "in front": its lift (0..1) as a soft shadow under it. */
fun Modifier.liftShadow(lift: State<Float>, radius: Dp, resting: Float = 0f, strength: Float = 0.85f): Modifier = drawBehind {
    val f = lift.value
    val r = radius.toPx()
    if (resting > 0f && f < 0.98f && Lab.on("rest")) softShadow(r, 5.dp.toPx(), 2.dp.toPx(), resting * (1f - f))
    if (Lab.on("lift")) softShadow(r, 22.dp.toPx(), 15.dp.toPx(), strength * f)
}

/**
 * The light on a picture: always a hair of an edge (a black tile must not melt into a dark page), and with
 * the focus a brighter rim at the top and a soft sheen coming down from it. Goes INSIDE the clipped shape.
 */
fun Modifier.sheen(lift: State<Float>, radius: Dp, edge: Boolean = true, border: Color? = null): Modifier = drawWithCache {
    val r = radius.toPx()
    val stroke = 1.dp.toPx()
    val gloss = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.15f), 0.55f to Color.Transparent)
    val rim = Brush.verticalGradient(0f to Color.White.copy(alpha = 0.55f), 0.5f to Color.White.copy(alpha = 0.12f), 1f to Color.White.copy(alpha = 0.2f))
    val hair = Color.White.copy(alpha = 0.07f)
    onDrawWithContent {
        drawContent()
        if (!Lab.on("sheen")) return@onDrawWithContent
        val f = lift.value
        if (border != null) {
            // Google's focus (Paper): a light line around the card, no light on its surface.
            val line = 2.5.dp.toPx()
            if (f > 0.01f) drawRoundRect(border, Offset(line / 2, line / 2), Size(size.width - line, size.height - line), CornerRadius(r - line / 2), alpha = f, style = Stroke(line))
            else if (edge) drawRoundRect(hair, Offset(stroke / 2, stroke / 2), Size(size.width - stroke, size.height - stroke), CornerRadius(r - stroke / 2), style = Stroke(stroke))
            return@onDrawWithContent
        }
        val inset = Offset(stroke / 2, stroke / 2)
        val inner = Size(size.width - stroke, size.height - stroke)
        if (f > 0.01f) {
            drawRoundRect(gloss, cornerRadius = CornerRadius(r), alpha = f)
            drawRoundRect(rim, inset, inner, CornerRadius(r - stroke / 2), alpha = f, style = Stroke(stroke))
        }
        if (f < 0.99f && edge) drawRoundRect(hair, inset, inner, CornerRadius(r - stroke / 2), alpha = 1f - f, style = Stroke(stroke))
    }
}

/**
 * An app, as its 16:9 picture, Apple TV's way: with the focus it comes forward (larger, a deep soft
 * shadow under it, light on its upper edge); no frame. Under a focused tile of the grid, its name.
 * Nothing is drawn while the screen is still.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppTile(
    entry: AppEntry,
    width: Dp,
    height: Dp,
    modifier: Modifier = Modifier,
    /** False for tiles far from the focus: they keep their place but let go of their picture. */
    showPicture: Boolean = true,
    /** Being moved ("Move" in its menu): it stands out and trembles, like an app being moved on Apple TV. */
    moving: Boolean = false,
    /** The name under the tile while it has the focus (the grid; the dock shows none, like Apple TV's). */
    label: Boolean = true,
    /** The name under the tile always, not only with the focus (a setting: for who reads names better than logos). */
    alwaysLabel: Boolean = false,
    /** A faint shadow at rest too: the dock's tiles sit ON the glass. */
    resting: Boolean = false,
    /** A menu is open for another app, or another app is opening: this one steps back. */
    dimmed: Boolean = false,
    /** This app is opening: its tile comes towards the viewer as the Home lets go (Apple TV's way in). */
    launching: Boolean = false,
    onFocused: () -> Unit = {},
    /** It gets where the tile is in the window: the app opens out of its tile. */
    onClick: (Rect) -> Unit,
    /** Held OK; it gets where the tile is in the window, for a menu to open beside it. */
    onLongClick: ((Rect) -> Unit)? = null,
) {
    val banners = (LocalContext.current.applicationContext as KHomeApp).banners
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val lift = animateFloatAsState(if (focused || moving) 1f else 0f, FocusSpring, label = "lift")
    val press = animateFloatAsState(if (pressed && focused) 1f else 0f, tween(90), label = "press")
    val extra = animateFloatAsState(if (moving) 1f else 0f, FocusSpring, label = "moving")
    val dim = animateFloatAsState(if (dimmed) 1f else 0f, tween(220), label = "dim")
    val launch = animateFloatAsState(if (launching) 1f else 0f, if (launching) tween(320, easing = FastOutSlowInEasing) else snap(), label = "launch")
    // The tremble exists only while an app is being moved: no animation runs on a still Home.
    val tremble: State<Float>? = if (moving) {
        rememberInfiniteTransition(label = "tremble").animateFloat(-1f, 1f, infiniteRepeatable(tween(130), RepeatMode.Reverse), label = "tremble")
    } else null
    // The picture comes already cut to the tile's shape, at the size of the focused tile (BannerStore.Plate).
    val density = LocalDensity.current
    val style = LocalKhStyle.current
    val focusScale = style.tileFocusScale
    val radius = style.tileRadius
    val plate = remember(width, height, density, style) {
        with(density) {
            BannerStore.Plate(
                (width * focusScale).roundToPx(),
                (height * focusScale).roundToPx(),
                (radius * focusScale).toPx(),
                (1.dp * focusScale).toPx(),
                look = style.look.id,
            )
        }
    }
    // Keyed on the app: a tile that is handed another app never keeps showing the previous picture.
    val picture by produceState(if (showPicture) banners.cached(entry, plate) else null, entry.packageName, entry.versionKey, showPicture, plate) {
        value = if (showPicture) banners.cached(entry, plate) ?: banners.load(entry, plate) else null
    }
    val colors = LocalKhColors.current
    val place = remember { arrayOfNulls<LayoutCoordinates>(1) }
    fun bounds() = place[0]?.takeIf { it.isAttached }?.boundsInWindow() ?: Rect.Zero
    val held: (() -> Unit)? = onLongClick?.let { ask -> { ask(bounds()) } }
    val name = when {
        entry.promo -> stringResource(R.string.promo_install)
        entry.settings -> stringResource(R.string.settings_tile)
        else -> entry.label
    }
    // A folder says what it is to the screen reader (its name alone would sound like an app).
    val spoken = if (entry.isFolder) stringResource(R.string.folder_spoken, entry.label) else name

    Box(modifier.size(width, height).zIndex(if (moving || launching) 2f else if (focused) 1f else 0f)) {
        Box(
            Modifier
                .fillMaxSize()
                .onGloballyPositioned { place[0] = it }
                .graphicsLayer {
                    val s = (1f + (focusScale - 1f) * lift.value) * (1f + (MOVING_SCALE - 1f) * extra.value) *
                        (1f + (PRESSED_SCALE - 1f) * press.value) * (1f + 0.32f * launch.value)
                    scaleX = s
                    scaleY = s
                    rotationZ = tremble?.value?.times(1.1f) ?: 0f
                }
                .liftShadow(lift, radius, resting = if (resting) 0.34f else 0f, strength = style.liftShadow)
                // Before focusable(): the screen reader then meets ONE element, focusable and named.
                .semantics(mergeDescendants = true) {
                    contentDescription = spoken
                    role = Role.Button
                    onClick { onClick(bounds()); true }
                    if (held != null) onLongClick { held(); true }
                }
                .onFocusChanged {
                    if (it.isFocused != focused) {
                        focused = it.isFocused
                        if (!focused) pressed = false
                        if (focused) {
                            if (BuildConfig.DEBUG) Log.d("KHOME", "focus ${entry.label}")
                            onFocused()
                        }
                    }
                }
                .focusable()
                .dpadClick({ onClick(bounds()) }, held, onPressed = { pressed = it }),
        ) {
            // No clipping: the picture has its rounded corners and its edge already (one image, nothing cut at
            // every frame). Only a tile still without its picture draws its shape.
            val hasPicture = picture != null
            Box(
                Modifier
                    .fillMaxSize()
                    .drawBehind { if (!hasPicture) drawRoundRect(colors.tile, cornerRadius = CornerRadius(radius.toPx())) }
                    .sheen(lift, radius, edge = !hasPicture, border = style.focusBorder)
                    .drawWithContent {
                        drawContent()
                        if (dim.value > 0.01f) drawRoundRect(Color.Black, cornerRadius = CornerRadius(radius.toPx()), alpha = 0.45f * dim.value)
                    },
            ) {
                picture?.let {
                    Image(it, contentDescription = null, contentScale = ContentScale.FillBounds, modifier = Modifier.fillMaxSize())
                }
                if (entry.promo) {
                    // Not an app yet: the mark says so before the tile is even focused.
                    Box(Modifier.align(Alignment.TopEnd).padding(6.dp).size(19.dp).background(KipPrimary, CircleShape), contentAlignment = Alignment.Center) {
                        KipGlyphIcon(KipGlyphs.Downloads, contentDescription = null, modifier = Modifier.size(11.dp), tint = KipOnPrimary)
                    }
                }
            }
        }
        // Drawn only for the focused tile, and it takes no room: the rows never move. Not for the screen
        // reader: the tile already says its name, and a second element under it cost a second press of "down".
        // An input's tile has its name written on it already.
        if (label && !entry.isInput && (focused || moving || alwaysLabel)) {
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .offset(y = height + LabelGap)
                    .wrapContentWidth(unbounded = true)
                    .requiredWidth(width * focusScale + 8.dp)
                    .graphicsLayer { alpha = if (alwaysLabel) 0.72f + 0.28f * lift.value else lift.value; compositingStrategy = CompositingStrategy.ModulateAlpha }
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.TopCenter,
            ) {
                // A long name slides along instead of being cut: twice, then it rests (nothing moves on a still Home).
                // Only the focused one slides: a row of names all moving at once would never let the screen rest.
                KhText(name, KhType.label, if (focused || moving) Modifier.basicMarquee(iterations = 2, initialDelayMillis = 1400, spacing = MarqueeSpacing(28.dp)) else Modifier, textAlign = TextAlign.Center)
            }
        }
    }
}

/** From the bottom of a tile at rest to the top of its name (the focused tile reaches 7 dp lower than at rest). */
private val LabelGap = 15.dp
