package com.kiptv.home.ui

import com.kiptv.home.design.LocalKhStyle
import com.kiptv.home.design.Lab
import androidx.compose.ui.graphics.CompositingStrategy
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Log
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import com.kiptv.home.BuildConfig
import com.kiptv.home.KHomeApp
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.KhButton
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.LocalKhColors
import com.kiptv.home.shelf.ShelfCard
import com.kiptv.home.shelf.ShelfSection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import kotlinx.coroutines.withContext

// Apple TV's Top Shelf, measured on tvOS 27 (APPLETV-REFERENCE.md), in dp of a 960 x 540 screen.

/** From the top of the screen down to the dock at rest: the shelf's whole area. */
val ShelfArea = 392.dp
private val ShelfMargin = 45.dp
private val TitleTop = 58.dp
private val CardTop = 90.dp
private val CardHeight = 236.dp
private val WideWidth = 420.dp
private val CardGap = 30.dp
private val CardRadius = 13.dp
private const val CARD_FOCUS_SCALE = 1.05f

/** How long the focus must rest on a dock app before its pictures are loaded: crossing the dock loads nothing. */
private const val SETTLE_MS = 130L

/** A shelf is a glance, not a catalogue: the cards of an app beyond these are left to the app itself. */
private const val MAX_CARDS = 12

/** Cards whose pictures are kept loaded, on each side of the focused one. */
private const val PICTURES_AROUND = 2

/** One card of the shelf, and what the row around it needs to know to draw it. */
@Immutable
class ShelfItem(
    val card: ShelfCard,
    /** The name of its section, on the first card of each section only: it is written above that card. */
    val heading: String?,
    /** How much room that name may take: the width of the whole section. */
    val headingWidth: Dp,
    val width: Dp,
    /** Where the card starts, from the start of the row. */
    val x: Dp,
)

/** The sections of an app laid out as one row of cards (Apple TV's "sectioned" shelf). */
fun shelfItems(sections: List<ShelfSection>, untitled: String): List<ShelfItem> {
    val out = ArrayList<ShelfItem>()
    var x = 0.dp
    for (section in sections) {
        if (out.size >= MAX_CARDS) break
        val cards = section.cards.take(MAX_CARDS - out.size)
        val widths = cards.map { cardWidth(it) }
        val total = widths.fold(0.dp) { sum, w -> sum + w } + CardGap * (cards.size - 1).coerceAtLeast(0)
        cards.forEachIndexed { index, card ->
            out += ShelfItem(card, if (index == 0) section.title ?: untitled else null, maxOf(total, 260.dp), widths[index], x)
            x += widths[index] + CardGap
        }
    }
    return out
}

/** Wide pictures are 16:9 cards, posters stay posters, the rest are squares: all the same height. */
private fun cardWidth(card: ShelfCard): Dp = when {
    card.image == null || card.ratio >= 1.3f -> WideWidth
    card.ratio < 0.85f -> CardHeight * (2f / 3f)
    else -> CardHeight
}

/**
 * The Top Shelf: what the focused dock app offers, as a row of large cards under the name of their
 * section. "Up" from the dock lands on a card; left and right go along the row, which slides only as much
 * as it must. An app that offers nothing shows its own icon, large. When the focused app changes, what was
 * there fades and the new content comes in from the side.
 */
@Composable
fun TopShelfContent(
    app: AppEntry?,
    sections: List<ShelfSection>,
    canReadListings: Boolean,
    /** Where "up" from the dock lands. Attached only while [onHeroReady] says true. */
    heroFocus: FocusRequester,
    /** Where "down" goes from the shelf: the dock tile of the app it belongs to. */
    dockTile: FocusRequester?,
    /** Where "up" goes: the clock. */
    statusFocus: FocusRequester,
    onHeroReady: (Boolean) -> Unit,
    onAskListings: () -> Unit,
    onFocused: () -> Unit,
    onOpenCard: (ShelfCard) -> Unit,
    modifier: Modifier = Modifier,
) {
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val density = LocalDensity.current
    // What is on screen follows the focused app a moment late: the old content leaves first.
    var shownApp by remember { mutableStateOf(app) }
    var shownSections by remember { mutableStateOf(sections) }
    val appear = remember { Animatable(1f) }
    LaunchedEffect(app?.packageName, app?.promo, sections) {
        if (shownApp?.packageName == app?.packageName && shownApp?.promo == app?.promo) {
            // The same app: its cards arrived or changed. No ceremony.
            shownApp = app; shownSections = sections
            if (appear.value < 1f) appear.animateTo(1f, tween(300, easing = LinearOutSlowInEasing))
            return@LaunchedEffect
        }
        appear.animateTo(0f, tween(110))
        shownApp = app; shownSections = sections
        appear.animateTo(1f, tween(460, easing = LinearOutSlowInEasing))
    }
    val shown = shownApp ?: return
    val slide = with(density) { 30.dp.toPx() } * if (rtl) -1 else 1

    Box(
        modifier.graphicsLayer {
            val t = appear.value
            alpha = (t * 1.5f).coerceAtMost(1f)
            compositingStrategy = CompositingStrategy.ModulateAlpha
            translationX = (1f - t) * slide
        },
    ) {
        key(shown.packageName, shown.promo) {
            if (shown.promo) {
                KiptvPromo(Modifier.fillMaxSize())
            } else if (shown.isFolder) {
                // A folder: nothing of its own to show above the dock.
            } else if (shown.settings || shown.isInput) {
                // Settings: the gear alone, large (Apple TV's); an input: its device's logo. Nothing to ask for here.
                EmptyShelf(shown, canReadListings = true, heroFocus, dockTile, statusFocus, onHeroReady, onAskListings, onFocused)
            } else {
                val untitled = stringResource(R.string.shelf_continue)
                val items = remember(shownSections, untitled) { shelfItems(shownSections, untitled) }
                if (items.isEmpty()) {
                    EmptyShelf(shown, canReadListings, heroFocus, dockTile, statusFocus, onHeroReady, onAskListings, onFocused)
                } else {
                    CardRow(shown, items, heroFocus, dockTile, statusFocus, onHeroReady, onFocused, onOpenCard)
                }
            }
        }
    }
}

@Composable
private fun CardRow(
    app: AppEntry,
    items: List<ShelfItem>,
    heroFocus: FocusRequester,
    dockTile: FocusRequester?,
    statusFocus: FocusRequester,
    onHeroReady: (Boolean) -> Unit,
    onFocused: () -> Unit,
    onOpenCard: (ShelfCard) -> Unit,
) {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    /** The card that takes the focus when "up" comes from the dock: the one that had it last. */
    var entry by remember { mutableIntStateOf(0) }
    var focusedIndex by remember { mutableIntStateOf(-1) }
    val scroll = remember { Animatable(0f) }
    var settled by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { delay(SETTLE_MS); settled = true }
    DisposableEffect(Unit) {
        onHeroReady(true)
        onDispose { onHeroReady(false) }
    }
    val around = if (focusedIndex >= 0) focusedIndex else entry.coerceIn(0, items.lastIndex)

    fun bringIntoView(index: Int) {
        val item = items[index]
        with(density) {
            val view = screenWidth.toPx() - ShelfMargin.toPx() * 2
            val start = item.x.toPx(); val end = start + item.width.toPx()
            val now = scroll.targetValue
            // Only as far as needed: a card already inside the margins moves nothing.
            val target = when {
                start < now -> start
                end > now + view -> end - view
                else -> now
            }
            if (target != now) scope.launch { scroll.animateTo(target, spring(dampingRatio = 1f, stiffness = 260f)) }
        }
    }

    Box(Modifier.fillMaxSize()) {
        Row(
            Modifier
                .fillMaxHeight()
                .padding(start = ShelfMargin)
                .wrapContentWidth(align = Alignment.Start, unbounded = true)
                .offset { IntOffset(-scroll.value.roundToInt(), 0) },
            horizontalArrangement = Arrangement.spacedBy(CardGap),
        ) {
            items.forEachIndexed { index, item ->
                key(item.card.id) {
                    ShelfCardView(
                        item = item,
                        showPicture = settled && kotlin.math.abs(index - around) <= PICTURES_AROUND,
                        modifier = Modifier
                            .then(if (index == entry.coerceIn(0, items.lastIndex)) Modifier.focusRequester(heroFocus) else Modifier)
                            .rowEnds(first = index == 0, last = index == items.lastIndex)
                            .focusProperties {
                                up = statusFocus
                                if (dockTile != null) down = dockTile
                            },
                        onFocused = {
                            focusedIndex = index
                            entry = index
                            if (BuildConfig.DEBUG) Log.d("KHOME", "focus card ${item.card.title}")
                            bringIntoView(index)
                            onFocused()
                        },
                        onBlurred = { if (focusedIndex == index) focusedIndex = -1 },
                        onClick = { onOpenCard(item.card) },
                    )
                }
            }
        }
    }
}

/** One card: its picture, the progress inside it, and with the focus its title below. Above the first of a section, the section's name. */
@Composable
private fun ShelfCardView(
    item: ShelfItem,
    showPicture: Boolean,
    modifier: Modifier,
    onFocused: () -> Unit,
    onBlurred: () -> Unit,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val images = (context.applicationContext as KHomeApp).shelfImages
    val density = LocalDensity.current
    val colors = LocalKhColors.current
    val card = item.card
    var focused by remember { mutableStateOf(false) }
    var pressed by remember { mutableStateOf(false) }
    val lift = animateFloatAsState(if (focused) 1f else 0f, FocusSpring, label = "card")
    val press = animateFloatAsState(if (pressed && focused) 1f else 0f, tween(90), label = "press")
    val w = with(density) { item.width.roundToPx() }
    val h = with(density) { CardHeight.roundToPx() }
    val image = card.image
    val picture by produceState<ImageBitmap?>(if (image != null) images.cached(image, w, h) else null, image, showPicture) {
        if (image != null && value == null && showPicture) value = images.load(image, w, h)
    }
    val appear by animateFloatAsState(if (picture != null) 1f else 0f, tween(220), label = "picture")
    val title = listOfNotNull(card.title.takeIf { it.isNotEmpty() }, card.detail).joinToString(" — ")
    val spoken = listOfNotNull(item.heading, card.title.takeIf { it.isNotEmpty() }, card.detail).joinToString(", ")

    Box(Modifier.width(item.width).fillMaxHeight().zIndex(if (focused) 1f else 0f)) {
        if (item.heading != null) {
            KhText(
                item.heading,
                KhType.shelfHeading,
                Modifier.padding(top = TitleTop).wrapContentWidth(align = Alignment.Start, unbounded = true).widthIn(max = item.headingWidth).clearAndSetSemantics { },
                color = Color(0x85FFFFFF),
            )
        }
        Box(
            modifier
                .padding(top = CardTop)
                .size(item.width, CardHeight)
                .graphicsLayer {
                    val s = (1f + (CARD_FOCUS_SCALE - 1f) * lift.value) * (1f - 0.03f * press.value)
                    scaleX = s
                    scaleY = s
                }
                .liftShadow(lift, CardRadius, resting = if (Lab.on("cardshadow")) 0.3f else 0f, strength = LocalKhStyle.current.liftShadow)
                .semantics(mergeDescendants = true) {
                    contentDescription = spoken
                    role = Role.Button
                    onClick { onClick(); true }
                }
                .onFocusChanged {
                    if (it.isFocused != focused) {
                        focused = it.isFocused
                        if (focused) onFocused() else { pressed = false; onBlurred() }
                    }
                }
                .focusable()
                .dpadClick(onClick, onPressed = { pressed = it }),
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer { shape = RoundedCornerShape(CardRadius); clip = true }
                    .background(Color(0x14FFFFFF))
                    .sheen(lift, CardRadius, border = LocalKhStyle.current.focusBorder),
            ) {
                if (picture == null) {
                    // Waiting for its picture: Apple TV's three quiet dots.
                    Row(Modifier.align(Alignment.Center), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                        repeat(3) { Box(Modifier.size(7.dp).background(Color(0x24FFFFFF), CircleShape)) }
                    }
                    if (image == null && card.title.isNotEmpty()) {
                        KhText(card.title, KhType.title, Modifier.align(Alignment.Center).padding(horizontal = 20.dp), maxLines = 3, textAlign = TextAlign.Center)
                    }
                }
                picture?.let {
                    Image(it, contentDescription = null, contentScale = ContentScale.Crop, alpha = appear, modifier = Modifier.fillMaxSize())
                }
                card.progress?.let { done ->
                    // Inside the picture, like Apple TV's: a thin line near the bottom edge.
                    Row(
                        Modifier.align(Alignment.BottomCenter).padding(start = 20.dp, end = 20.dp, bottom = 9.dp).fillMaxWidth().height(2.5.dp)
                            .background(Color(0x66FFFFFF), CircleShape),
                    ) {
                        Box(Modifier.fillMaxHeight().fillMaxWidth(done.coerceIn(0.02f, 1f)).background(Color.White, CircleShape))
                    }
                }
            }
        }
        if (focused && title.isNotEmpty()) {
            // Not for the screen reader: the card says it.
            Box(
                Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = CardTop + CardHeight + 13.dp)
                    .wrapContentWidth(unbounded = true)
                    .requiredWidth(maxOf(item.width, 320.dp))
                    .graphicsLayer { alpha = lift.value; compositingStrategy = CompositingStrategy.ModulateAlpha }
                    .clearAndSetSemantics { },
                contentAlignment = Alignment.TopCenter,
            ) {
                KhText(title, KhType.label, textAlign = TextAlign.Center)
            }
        }
    }
}

/**
 * An app that offers nothing for the Home: its own icon, large and alone (Apple TV shows the app's mark
 * there). If KHome may not read what apps publish yet, the button that asks sits under it.
 */
@Composable
private fun EmptyShelf(
    app: AppEntry,
    canReadListings: Boolean,
    heroFocus: FocusRequester,
    dockTile: FocusRequester?,
    statusFocus: FocusRequester,
    onHeroReady: (Boolean) -> Unit,
    onAskListings: () -> Unit,
    onFocused: () -> Unit,
) {
    val banners = (LocalContext.current.applicationContext as KHomeApp).banners
    // One small picture: asked for at once (a card row waits for the focus to rest; this need not).
    val look = LocalKhStyle.current.look.id
    val icon by produceState(banners.cachedHero(app, look), look) {
        value = banners.cachedHero(app, look) ?: banners.hero(app, look)
    }
    val appear by animateFloatAsState(if (icon != null) 1f else 0f, tween(260), label = "hero")
    Column(
        Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Box(Modifier.size(HeroIcon).graphicsLayer { alpha = appear; compositingStrategy = CompositingStrategy.ModulateAlpha; val s = 0.94f + 0.06f * appear; scaleX = s; scaleY = s }) {
            icon?.let { Image(it, contentDescription = null, modifier = Modifier.fillMaxSize()) }
        }
        if (!canReadListings) {
            DisposableEffect(Unit) {
                onHeroReady(true)
                onDispose { onHeroReady(false) }
            }
            Spacer(Modifier.height(26.dp))
            KhButton(
                stringResource(R.string.shelf_allow),
                onClick = onAskListings,
                modifier = Modifier.focusRequester(heroFocus).onFocusChanged { if (it.isFocused) onFocused() }.focusProperties {
                    up = statusFocus
                    if (dockTile != null) down = dockTile
                    start = FocusRequester.Cancel
                    end = FocusRequester.Cancel
                },
            )
        }
    }
}

/** 150 dp of icon and 30 dp of room for its shadow on every side (BannerStore.HERO / HERO_PAD). */
private val HeroIcon = 210.dp

/** KIPTV's screens, decoded once and kept (1.5 MB of graphics memory, only on a TV without KIPTV). */
private object PromoPicture {
    @Volatile var ready: ImageBitmap? = null

    suspend fun load(context: Context): ImageBitmap? = ready ?: withContext(Dispatchers.IO) {
        runCatching {
            val options = BitmapFactory.Options().apply { inPreferredConfig = Bitmap.Config.HARDWARE }
            BitmapFactory.decodeResource(context.resources, R.drawable.kiptv_promo, options)?.asImageBitmap()
        }.getOrNull()?.also { ready = it }
    }
}

/**
 * The shelf of the "Install KIPTV" tile: what KIPTV is, in its own words (the lines of its store page),
 * beside its real screens. One finished picture (scripts/make_kiptv_promo.py): nothing is composed or
 * blurred here, and nothing moves once it is shown.
 */
@Composable
private fun KiptvPromo(modifier: Modifier) {
    val context = LocalContext.current
    val picture by produceState(PromoPicture.ready) { value = PromoPicture.load(context) }
    val appear by animateFloatAsState(if (picture != null) 1f else 0f, tween(200), label = "promo")
    val colors = LocalKhColors.current
    Box(modifier) {
        picture?.let {
            // The picture is made for a 1080p screen, pixel for pixel: 1100 x 418 px = 550 x 209 dp.
            Image(
                it,
                contentDescription = null,
                modifier = Modifier.align(Alignment.BottomEnd).padding(end = 30.dp, bottom = 44.dp).size(550.dp, 209.dp).graphicsLayer { alpha = appear; compositingStrategy = CompositingStrategy.ModulateAlpha },
            )
        }
        // One element for the screen reader: it reads the three lines in one stop.
        Column(Modifier.align(Alignment.BottomStart).padding(start = ShelfMargin, bottom = 78.dp).widthIn(max = 330.dp).semantics(mergeDescendants = true) { }) {
            KhText(stringResource(R.string.promo_eyebrow), KhType.sectionTitle, color = Color(0x99FFFFFF))
            Spacer(Modifier.height(6.dp))
            KhText(stringResource(R.string.promo_headline), KhType.promo, maxLines = 3)
            Spacer(Modifier.height(8.dp))
            KhText(stringResource(R.string.promo_sub), KhType.paragraph, color = colors.textDim, maxLines = 2)
        }
    }
}
