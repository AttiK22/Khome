package com.kiptv.home.design

import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.CompositingStrategy
import android.util.Log
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import androidx.compose.ui.platform.LocalView
import androidx.compose.runtime.SideEffect
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.spring
import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.home.BuildConfig
import com.kiptv.designsystem.icon.KipGlyphIcon
import com.kiptv.home.ui.dpadClick

private val Resting = Color(0x24FFFFFF)
private val OnFocus = Color(0xFF0A0A0A)

/**
 * THE button: always a pill (KIPTV rule), of glass at rest. With the focus it turns solid white with
 * black text; that is the whole focus signal — no frame, no glow.
 */
@Composable
fun KhButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    glyph: KipGlyph? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val style = LocalKhStyle.current
    val scale by animateFloatAsState(if (focused) 1.04f else 1f, tween(120), label = "button")
    val ink = if (focused) style.onFocus else Color.White
    Row(
        modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            // At rest a capsule of glass (a faint film and a lit rim); with the focus, solid white.
            // (Paper: a solid tonal pill at rest, the light one with the focus.)
            .then(if (focused) Modifier.background(style.focusFill, CircleShape) else Modifier.glass(40.dp, backdrop = null, flat = Color.Transparent, tint = Resting, bright = 0.55f, paper = style.surfaceHigh))
            .semantics(mergeDescendants = true) { role = Role.Button; onClick { onClick(); true } }
            .onFocusChanged {
                if (it.isFocused && !focused && BuildConfig.DEBUG) Log.d("KHOME", "focus button $text")
                focused = it.isFocused
            }
            .focusable()
            .dpadClick(onClick)
            .padding(horizontal = 22.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (glyph != null) {
            KipGlyphIcon(glyph, contentDescription = null, modifier = Modifier.size(20.dp), tint = ink, filled = focused)
            Spacer(Modifier.width(9.dp))
        }
        KhText(text, KhType.button, color = ink)
    }
}

/** The colour under the page's picture (seen only for an instant, before the first frame). */
val PageColor = Color(0xFF1E2022)

val RowShape = RoundedCornerShape(12.dp)
private val RowResting = Color(0x17FFFFFF)
private val Destructive = Color(0xFFFF5B55)
private val RowHeight = 36.dp
private val RowSpring = spring<Float>(dampingRatio = 0.8f, stiffness = 600f)

/**
 * A row of a list: settings, panels. Its name at the start; at the end its value, an icon, or the mark of
 * the chosen one. Apple TV's list: a faint band at rest; with the focus it turns solid white with black
 * text, comes a little forward and casts a shadow. [bare] rows have no band at rest (a menu's rows: the
 * glass behind them is their ground).
 */
@Composable
fun KhRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    value: String? = null,
    /** Drawn at the end of the row. */
    glyph: KipGlyph? = null,
    /** Drawn before the name (a menu's icons). */
    leading: KipGlyph? = null,
    /** A picture drawn before the name instead of [leading], in its colour (a device's logo: DeviceLogos.mark). */
    leadingMark: androidx.compose.ui.graphics.ImageBitmap? = null,
    /** The room before the name, when the rows of a list must line up whatever they show there (the inputs). */
    leadingWidth: androidx.compose.ui.unit.Dp? = null,
    /** A dot of this colour before the name (the colour list). */
    swatch: Color? = null,
    /** The chosen one of a list of choices. */
    selected: Boolean? = null,
    /** Leads to another page. */
    chevron: Boolean = false,
    destructive: Boolean = false,
    bare: Boolean = false,
    /** Held OK: a second thing the row does (an input of the inputs panel goes on the Home). */
    onLongClick: (() -> Unit)? = null,
) {
    var focused by remember { mutableStateOf(false) }
    val style = LocalKhStyle.current
    val lift = animateFloatAsState(if (focused) 1f else 0f, RowSpring, label = "row")
    val ink = if (focused) style.onFocus else if (destructive) Destructive else Color.White
    val soft = if (focused) Color(0xFF6A6A70) else Color(0x8CFFFFFF)
    // Paper (Google TV's settings): every row is a pill, with no band at rest.
    val shape = if (bare || style.paper) CircleShape else RowShape
    val restBand = if (bare || style.paper) Color.Transparent else RowResting
    Row(
        modifier
            .fillMaxWidth()
            .height(RowHeight)
            .graphicsLayer { val s = 1f + 0.035f * lift.value; scaleX = s; scaleY = s }
            .drawBehind { softShadow(if (bare || style.paper) size.height / 2 else 12.dp.toPx(), 12.dp.toPx(), 7.dp.toPx(), (if (style.paper) 0.2f else 0.5f) * lift.value) }
            .background(if (focused) style.focusFill else restBand, shape)
            .semantics(mergeDescendants = true) {
                role = Role.Button
                if (selected != null) this.selected = selected
                onClick { onClick(); true }
                if (onLongClick != null) onLongClick { onLongClick(); true }
            }
            .onFocusChanged {
                if (it.isFocused && !focused && BuildConfig.DEBUG) Log.d("KHOME", "focus button $title")
                focused = it.isFocused
            }
            .focusable()
            .dpadClick(onClick, onLongClick)
            .padding(horizontal = 15.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (leading != null || leadingMark != null) {
            if (style.paper) {
                // Google TV's icon in its disc: dark at rest, the accent blue with the focus.
                Box(Modifier.size(26.dp).background(if (focused) style.accent else style.iconCircle, CircleShape), contentAlignment = Alignment.Center) {
                    val tint = if (destructive && !focused) Destructive else if (focused) style.focusFill else Color.White
                    if (leadingMark != null) Image(leadingMark, contentDescription = null, modifier = Modifier.size(18.dp, 13.dp), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(tint))
                    else if (leading != null) KipGlyphIcon(leading, contentDescription = null, modifier = Modifier.size(15.dp), tint = tint, filled = focused)
                }
                Spacer(Modifier.width(10.dp))
            } else {
                Box(Modifier.width(leadingWidth ?: 18.dp).height(18.dp), contentAlignment = Alignment.Center) {
                    if (leadingMark != null) Image(leadingMark, contentDescription = null, modifier = Modifier.fillMaxSize(), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(ink))
                    else if (leading != null) KipGlyphIcon(leading, contentDescription = null, modifier = Modifier.size(18.dp), tint = ink, filled = focused)
                }
                Spacer(Modifier.width(11.dp))
            }
        }
        if (swatch != null) {
            Box(Modifier.size(16.dp).background(swatch, CircleShape))
            Spacer(Modifier.width(11.dp))
        }
        KhText(title, KhType.row, Modifier.weight(1f), color = ink)
        if (value != null) {
            Spacer(Modifier.width(12.dp))
            KhText(value, KhType.row, color = soft)
        }
        if (selected == true) {
            Spacer(Modifier.width(12.dp))
            Box(Modifier.size(8.dp).background(ink, CircleShape))
        }
        if (glyph != null) {
            Spacer(Modifier.width(12.dp))
            KipGlyphIcon(glyph, contentDescription = null, modifier = Modifier.size(18.dp), tint = ink, filled = focused)
        }
        if (chevron) {
            Spacer(Modifier.width(9.dp))
            // Follows the reading direction by itself: the character is mirrored in right-to-left text.
            KhText("\u203A", KhType.title, color = soft)
        }
    }
}

/** Apple TV's page: the dark, soft field of colours, as one small picture stretched over the window. */
@Composable
fun PageGround() {
    val style = LocalKhStyle.current
    // Paper: Google TV's page, one solid colour.
    if (style.paper) Box(Modifier.fillMaxSize().background(style.page))
    else Image(PageMesh.image, contentDescription = null, contentScale = ContentScale.FillBounds, filterQuality = FilterQuality.Low, modifier = Modifier.fillMaxSize())
}

/** A window above the Home keeps the system's hands off what is behind it: the Home dims itself, its own way. */
@Composable
fun NoWindowDim() {
    val view = LocalView.current
    SideEffect { (view.parent as? DialogWindowProvider)?.window?.setDimAmount(0f) }
}

/**
 * A page of words and buttons (the setup guide, an explanation before a system screen): everything
 * centred, like Apple TV's own. It is its own window on purpose: the Home underneath keeps its focused
 * tile and gets it back when the page closes, with no hand-over to write (KIPTV's lesson: an overlay
 * drawn inside the same window orphans the focus when it goes).
 */
@Composable
fun KhPage(onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        Box(Modifier.fillMaxSize().background(PageColor)) {
            PageGround()
            Column(
                Modifier.fillMaxSize().padding(horizontal = 120.dp, vertical = 44.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
                content = content,
            )
        }
    }
}

/**
 * A page of settings, Apple TV's way: the title above, grey; on one half what the page is about (a large
 * tile of glass with a picture, and a few words under it), on the other the list. [rows] gets the
 * requester of the row that takes the focus first.
 */
@Composable
fun KhSplitPage(
    title: String,
    onDismiss: () -> Unit,
    caption: String? = null,
    art: @Composable () -> Unit,
    /** Changes when the list is rebuilt and the first row must take the focus again. */
    focusKey: Any? = Unit,
    rows: @Composable ColumnScope.(first: FocusRequester) -> Unit,
) {
    Dialog(onDismissRequest = onDismiss, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        val first = remember { FocusRequester() }
        LaunchedEffect(focusKey) {
            repeat(30) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        Box(Modifier.fillMaxSize().background(PageColor)) {
            PageGround()
            Column(Modifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally) {
                Spacer(Modifier.height(28.dp))
                // Apple TV's title is grey; Google TV's is white and light.
                val paper = LocalKhStyle.current.paper
                KhText(title, if (paper) KhType.pageTitle.copy(fontWeight = androidx.compose.ui.text.font.FontWeight.Normal) else KhType.pageTitle, color = if (paper) Color.White else Color(0x8CFFFFFF))
                Row(Modifier.fillMaxWidth().weight(1f)) {
                    Column(
                        Modifier.weight(1f).fillMaxHeight().padding(start = 40.dp, end = 20.dp, top = 30.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Box(
                            Modifier.size(232.dp)
                                .drawBehind { softShadow(42.dp.toPx(), 26.dp.toPx(), 14.dp.toPx(), 0.38f) }
                                .glass(42.dp, backdrop = null, flat = Color.Transparent, tint = Color(0x24FFFFFF), bright = 0.8f),
                            contentAlignment = Alignment.Center,
                        ) { art() }
                        if (caption != null) {
                            Spacer(Modifier.height(20.dp))
                            KhText(caption, KhType.body.copy(lineHeight = 19.sp), Modifier.widthIn(max = 330.dp), color = Color(0x8CFFFFFF), maxLines = 10, textAlign = TextAlign.Center)
                        }
                    }
                    Column(
                        Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState()).padding(start = 50.dp, end = 40.dp, top = 30.dp, bottom = 40.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) { rows(first) }
                }
            }
        }
    }
}

/** A small heading between groups of rows. */
@Composable
fun KhRowsHeader(text: String) {
    KhText(text.uppercase(), KhType.sectionTitle.copy(fontSize = 11.5.sp, letterSpacing = 0.6.sp), Modifier.padding(start = 15.dp, top = 12.dp, bottom = 1.dp), color = LocalKhStyle.current.heading)
}

/**
 * A panel of glass that opens out of the corner where the clock is, over whatever is there (Apple TV's
 * Control Centre and what it leads to). A window of its own, like every page. [backdrop] is the picture of
 * the Home taken as the panel was asked for: the glass shows it, blurred.
 */
@Composable
fun KhSheet(onDismiss: () -> Unit, backdrop: Backdrop?, width: androidx.compose.ui.unit.Dp = 300.dp, content: @Composable ColumnScope.(first: FocusRequester) -> Unit) {
    var leave by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { leave = true }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        NoWindowDim()
        val first = remember { FocusRequester() }
        var shown by remember { mutableStateOf(false) }
        // Back closes it the way it came, quickly; choosing something closes it at once.
        LaunchedEffect(leave) { if (leave) { shown = false; delay(130); onDismiss() } }
        val enter = animateFloatAsState(if (shown) 1f else 0f, if (shown) spring(dampingRatio = 0.82f, stiffness = 420f) else tween(130), label = "sheet")
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        LaunchedEffect(Unit) {
            shown = true
            repeat(30) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        Box(Modifier.fillMaxSize()) {
            Column(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 25.dp, end = 26.dp, bottom = 25.dp)
                    .width(width)
                    .heightIn(max = 490.dp)
                    .graphicsLayer {
                        val t = enter.value
                        alpha = (t * 1.6f).coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        val s = 0.86f + 0.14f * t
                        scaleX = s; scaleY = s
                        // It grows out of the corner it belongs to.
                        transformOrigin = TransformOrigin(if (rtl) 0f else 1f, 0f)
                    }
                    .drawBehind { softShadow(30.dp.toPx(), 28.dp.toPx(), 14.dp.toPx(), 0.45f) }
                    .glass(30.dp, backdrop)
                    .padding(horizontal = 16.dp, vertical = 18.dp),
            ) { content(first) }
        }
    }
}
