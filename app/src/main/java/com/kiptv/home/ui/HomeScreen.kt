package com.kiptv.home.ui

import com.kiptv.designsystem.icon.KipGlyphs
import com.kiptv.home.design.LocalKhStyle
import androidx.compose.ui.draw.drawWithCache
import com.kiptv.home.design.drawGlassPlate
import com.kiptv.home.design.GlassPlate
import com.kiptv.home.design.Lab
import androidx.compose.ui.graphics.CompositingStrategy
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.text.format.DateFormat
import android.util.Log
import android.view.KeyEvent
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.BringIntoViewSpec
import androidx.compose.foundation.gestures.LocalBringIntoViewSpec
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kiptv.designsystem.component.KipLoader
import com.kiptv.designsystem.icon.KipGlyphIcon
import com.kiptv.designsystem.theme.KipPrimary
import com.kiptv.home.BuildConfig
import com.kiptv.home.HomeModel
import com.kiptv.home.HomeState
import com.kiptv.home.KHomeApp
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.Backdrop
import com.kiptv.home.design.Glass
import com.kiptv.home.design.KhGlyphs
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.PageMesh
import com.kiptv.home.design.glass
import com.kiptv.home.design.pageTint
import com.kiptv.home.design.softShadow
import com.kiptv.home.shelf.ShelfCard
import com.kiptv.home.shelf.ShelfSection
import com.kiptv.home.shelf.TvProviderReader
import com.kiptv.home.system.NetworkKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Date
import kotlin.math.roundToInt

// Apple TV's Home, measured on tvOS 27 (APPLETV-REFERENCE.md). A 1080p TV is 960 x 540 dp and every size
// here is fixed, so where things are is known without measuring: the Home places its three parts (shelf,
// dock, grid) itself and moves them itself; nothing "scrolls into view" on its own.
private val SideMargin = 45.dp
val TileWidth = 125.dp
val TileHeight = 70.dp
private val TileGap = 24.dp
private const val GRID_COLUMNS = 6

/** The dock: one pane of glass around the first row. */
private val DockMargin = 26.dp
private val DockInset = SideMargin - DockMargin
private val DockHeight = TileHeight + DockInset * 2
private val DockRadius = TileRadius + DockInset

/** Where the dock's top edge is with the focus on the dock or the shelf, and where with the focus in the grid. */
private val DockRest = 396.dp
private val DockRaised = 30.dp
/** The same for the top of the first row of the grid: at rest it only peeks from under the dock. */
private val GridRest = 527.dp
private val GridRaised = 180.dp
private val RowPitch = 126.dp
/** The focused row is never lower than this: beyond it the whole page moves up, as little as needed. */
private val RowLowest = 376.dp

/** How the page moves between its positions: quick to start, slow to settle, never bouncing (about half a second). */
private val PageSpring = spring<Float>(dampingRatio = 1f, stiffness = 210f)

/** Frames to keep asking for the focus before giving up (about a second and a half at full speed). */
private const val FOCUS_TRIES = 90

/** Rows whose pictures are kept loaded, above and below the focused one. */
private const val PICTURE_ROWS_AROUND = 3
/** How long the cursor rests on an app before the page takes its colours. */
private const val PAGE_SETTLE_MS = 380L

/** Nothing scrolls by itself on this screen. */
@OptIn(ExperimentalFoundationApi::class)
private val NoAutoScroll = object : BringIntoViewSpec {
    override fun calculateScrollDistance(offset: Float, size: Float, containerSize: Float): Float = 0f
}

/** What the Home can ask to change. */
class HomeActions(
    /** The second argument is where the app's tile is on screen: the app opens out of it. */
    val open: (AppEntry, Rect?) -> Unit,
    val openCard: (ShelfCard) -> Unit,
    /** The control centre: inputs, notifications, settings, recent apps. */
    val openControl: () -> Unit,
    val addToDock: (String) -> Unit,
    val removeFromDock: (String) -> Unit,
    val hide: (String) -> Unit,
    val setOrder: (dock: List<String>, others: List<String>) -> Unit,
    val listingsAnswered: () -> Unit,
    /** A new folder with this app in it, named so; it returns the folder's key ("folder:<id>"). */
    val newFolder: (packageName: String, name: String) -> String,
    val moveToFolder: (packageName: String, folderKey: String) -> Unit,
    val moveOutOfFolder: (packageName: String) -> Unit,
    val renameFolder: (folderKey: String, name: String) -> Unit,
    val deleteFolder: (folderKey: String) -> Unit,
    /** A name of the user's own for an app or an input; null = its own name again. */
    val renameApp: (key: String, name: String?) -> Unit,
)

/** "Move" in progress: the lists as they would become, shown live; nothing is saved until OK. */
private class MoveState(val packageName: String, val dock: List<AppEntry>, val others: List<AppEntry>) {
    /**
     * [dx]/[dy] in list terms: +1 = towards the end of the row, +1 = one row down. Up from the grid's first row
     * goes into the dock and down from the dock into the grid (Apple TV's way: the first row is just a row).
     */
    fun shifted(dx: Int, dy: Int): MoveState {
        val inDock = dock.indexOfFirst { it.packageName == packageName }
        if (inDock >= 0) {
            if (dy > 0) {
                // Into the grid, under where it was. (The invitation to install KIPTV lives in the dock; the dock is
                // never left empty.)
                if (dock[inDock].promo || dock.size <= 1) return this
                val column = (inDock + dockShift(dock.size)).roundToInt().coerceIn(0, others.size)
                return MoveState(packageName, dock - dock[inDock], others.toMutableList().apply { add(column, dock[inDock]) })
            }
            val to = inDock + dx
            return if (dy != 0 || to !in dock.indices) this else MoveState(packageName, dock.moved(inDock, to), others)
        }
        val from = others.indexOfFirst { it.packageName == packageName }
        if (from < 0) return this
        if (dy < 0 && from < GRID_COLUMNS) {
            // Up from the grid's first row: into the dock, over where it was. A full dock lets its last app
            // go down to the start of the grid, the way a row of Apple TV flows into the next.
            val app = others[from]
            val at = (from - dockShift(dock.size + 1)).roundToInt().coerceIn(0, dock.size)
            val newDock = dock.toMutableList().apply { add(at, app) }
            val newOthers = (others - app).toMutableList()
            if (newDock.size > HomeModel.MAX_DOCK) {
                val out = newDock.last { it.packageName != packageName && !it.promo }
                newDock.remove(out)
                newOthers.add(0, out)
            }
            return MoveState(packageName, newDock, newOthers)
        }
        val to = from + dx + dy * GRID_COLUMNS
        return if (to !in others.indices) this else MoveState(packageName, dock, others.moved(from, to))
    }

    private fun List<AppEntry>.moved(from: Int, to: Int): List<AppEntry> = toMutableList().apply { add(to, removeAt(from)) }
}

/** A dock with fewer apps than a row holds is centred: how many columns its first tile is in from the grid's. */
private fun dockShift(size: Int): Float = (GRID_COLUMNS - size).coerceAtLeast(0) / 2f

/**
 * Every row is always composed, on or off screen: a quick double press of "down" must always find
 * the next row (with a lazy list the row two below did not exist yet while the screen was still
 * sliding, and presses were lost). Moving the page is then only a matter of where the picture sits;
 * what would cost memory, the tile pictures, is loaded only around the focus.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeScreen(
    state: HomeState,
    /** Grows each time Home is pressed while the Home is showing: back to the first dock app. */
    homePresses: Int,
    /** What each app publishes for the home screen, by package. */
    shelves: Map<String, List<ShelfSection>>,
    canReadListings: Boolean,
    /** "dynamic", "plain" or "black". */
    background: String,
    /** "focused" or "always": the names under the apps of the grid. */
    labels: String = "focused",
    network: NetworkKind,
    notificationCount: Int,
    /** A panel is open over the Home (control centre, a page): the Home steps back. */
    covered: Boolean,
    actions: HomeActions,
) {
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val context = LocalContext.current
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    /** One per app tile, dock or grid: to hand the focus to a tile by name. */
    val tiles = remember { HashMap<String, FocusRequester>() }
    var shelfApp by remember { mutableStateOf<AppEntry?>(null) }
    /** -1 = the dock (or the shelf), otherwise the grid row that has the focus. */
    var focusedRow by remember { mutableIntStateOf(-1) }
    /** The app tile that last had the focus (it stays set while the focus visits the shelf or the clock). */
    var lastTile by remember { mutableStateOf<String?>(null) }
    /** The app whose colours the page takes a little of: the one under the cursor, dock or grid. */
    var ambientApp by remember { mutableStateOf<AppEntry?>(null) }
    var menuFor by remember { mutableStateOf<AppEntry?>(null) }
    /** The lists as they were shown last: to know where a tile that just went was. */
    var shownBefore by remember { mutableStateOf<Pair<List<AppEntry>, List<AppEntry>>?>(null) }
    /** The menu is for an app inside the open folder (it opens over the folder, with the folder's choices). */
    var menuInFolder by remember { mutableStateOf(false) }
    /** The folder open over the Home ("folder:<id>"), the picture of the Home behind it, and one to open next. */
    var openFolder by remember { mutableStateOf<String?>(null) }
    var folderBackdrop by remember { mutableStateOf<Backdrop?>(null) }
    var folderToOpen by remember { mutableStateOf<String?>(null) }
    var renaming by remember { mutableStateOf<String?>(null) }
    var menuAnchor by remember { mutableStateOf(Rect.Zero) }
    var menuBackdrop by remember { mutableStateOf<Backdrop?>(null) }
    val heroFocus = remember { FocusRequester() }
    val statusFocus = remember { FocusRequester() }
    val downloaderFocus = remember { FocusRequester() }
    /** The small field of a Downloader code is open. */
    var downloaderOpen by remember { mutableStateOf(false) }
    /** The shelf has something that can take the focus, and it is on screen. */
    var heroReady by remember { mutableStateOf(false) }
    var move by remember { mutableStateOf<MoveState?>(null) }
    /** The app that was just opened: its tile comes forward while the system brings the app in. */
    var launching by remember { mutableStateOf<String?>(null) }
    /** 0 as the Home comes back on screen, then 1: it settles into place from slightly larger. */
    val arrive = remember { Animatable(1f) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        var seen = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    launching = null
                    if (seen) scope.launch { arrive.snapTo(0f); arrive.animateTo(1f, tween(380, easing = LinearOutSlowInEasing)) }
                    seen = true
                }
                Lifecycle.Event.ON_STOP -> launching = null
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }
    // The first time too: when the apps have been read, the Home comes in instead of popping up.
    LaunchedEffect(state.loaded) {
        if (state.loaded) { arrive.snapTo(0f); arrive.animateTo(1f, tween(420, easing = LinearOutSlowInEasing)) }
    }
    // An app that never came up (it crashed at once, or asked something first) must not leave its tile enlarged.
    LaunchedEffect(launching) { if (launching != null) { delay(1600); launching = null } }

    // A move just confirmed stays on screen until the saved order comes back (an instant later): showing the
    // old order in between would send the tile back and forth, and the focus with it.
    var settling by remember { mutableStateOf<MoveState?>(null) }
    val dock = move?.dock ?: settling?.dock ?: state.dock
    val others = move?.others ?: settling?.others ?: state.others
    val rows = remember(others) { others.chunked(GRID_COLUMNS) }

    // Where the dock and the grid are, in pixels from the top. Read only while placing and drawing: moving
    // the page recomposes nothing.
    val px = remember(density) {
        with(density) { floatArrayOf(DockRest.toPx(), DockRaised.toPx(), GridRest.toPx(), GridRaised.toPx(), RowPitch.toPx(), RowLowest.toPx()) }
    }
    val dockY = remember { Animatable(px[0]) }
    val gridY = remember { Animatable(px[2]) }
    /** 1 with the page at rest (shelf in sight), 0 with the dock raised. For what fades as the page rises. */
    fun rest(): Float = ((dockY.value - px[1]) / (px[0] - px[1])).coerceIn(0f, 1f)

    fun tile(packageName: String) = tiles.getOrPut(packageName) { FocusRequester() }

    /** Hands the focus to a tile once it is on screen (a tile that just changed row is a new element). */
    fun focusTile(packageName: String?) {
        if (packageName == null) return
        scope.launch {
            // Patient on purpose: after a menu closes, this window takes a few frames (many, on a slow
            // TV) to have the input focus again, and until then a tile cannot take it.
            repeat(FOCUS_TRIES) {
                withFrameNanos { }
                if (runCatching { tile(packageName).requestFocus() }.getOrDefault(false)) return@launch
            }
        }
    }

    /** The focus is on [row] now (-1 = dock or shelf): the page goes where that row is best seen. */
    fun focusLanded(row: Int, jump: Boolean = false) {
        focusedRow = row
        val dockTo: Float
        val gridTo: Float
        if (row < 0) {
            dockTo = px[0]; gridTo = px[2]
        } else {
            // Coming up from rest the dock rises to the top; after that the page moves only when it must.
            var grid = if (gridY.targetValue > px[3]) px[3] else gridY.targetValue
            val top = grid + row * px[4]
            if (row <= 1) grid = px[3]
            else if (top > px[5]) grid -= top - px[5]
            else if (top < px[3]) grid += px[3] - top
            gridTo = grid
            dockTo = px[1] + (grid - px[3])
        }
        scope.launch { if (jump) dockY.snapTo(dockTo) else dockY.animateTo(dockTo, PageSpring) }
        scope.launch { if (jump) gridY.snapTo(gridTo) else gridY.animateTo(gridTo, PageSpring) }
    }

    val askListings = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        actions.listingsAnswered()
        // The button that asked may be gone now (cards took its place): the focus goes back to the app's tile.
        focusTile(shelfApp?.packageName)
    }

    // The start: the first dock app. Also on every Home press.
    LaunchedEffect(state.loaded, homePresses) {
        if (!state.loaded || state.dock.isEmpty()) return@LaunchedEffect
        // Home closes everything that is open over the Home (a menu, a folder, its renaming), as on Apple TV.
        if (homePresses > 0) { menuFor = null; openFolder = null; folderToOpen = null; renaming = null }
        move = null
        focusLanded(-1, jump = homePresses == 0)
        focusTile(state.dock.first().packageName)
    }

    // The app whose tile had the focus is gone (hidden, uninstalled). Compose then drops the focus on
    // whatever it finds first; the Home puts it back at the start instead.
    LaunchedEffect(state.dock, state.others) {
        if (!state.loaded) return@LaunchedEffect
        fun exists(packageName: String) = state.dock.any { it.packageName == packageName } || state.others.any { it.packageName == packageName }
        // Same package, maybe another entry: the invitation to install KIPTV becomes KIPTV once it is installed.
        shelfApp = shelfApp?.let { app -> state.dock.firstOrNull { it.packageName == app.packageName } }
        ambientApp = ambientApp?.let { app -> (state.dock + state.others).firstOrNull { it.packageName == app.packageName } }
        val last = lastTile
        val before = shownBefore
        shownBefore = state.dock to state.others
        if (last == null || exists(last)) return@LaunchedEffect
        lastTile = null
        // The neighbour takes the focus (Apple TV's way): the tile now in its place, or the one before it.
        val (oldDock, oldOthers) = before ?: (emptyList<AppEntry>() to emptyList())
        val inDock = oldDock.indexOfFirst { it.packageName == last }
        val list = if (inDock >= 0) state.dock else state.others
        val index = if (inDock >= 0) inDock else oldOthers.indexOfFirst { it.packageName == last }
        val next = list.getOrNull(index)?.packageName ?: list.getOrNull(index - 1)?.packageName
        focusTile(next ?: state.dock.firstOrNull()?.packageName ?: state.others.firstOrNull()?.packageName)
    }

    fun endMove(save: Boolean) {
        val current = move ?: return
        if (save) {
            settling = current
            actions.setOrder(current.dock.map { it.packageName }, current.others.map { it.packageName })
        }
        move = null
        focusTile(current.packageName)
    }
    // The saved order has arrived (or it is taking too long): the Home shows its own lists again.
    LaunchedEffect(settling, state.dock, state.others) {
        val pending = settling ?: return@LaunchedEffect
        val arrived = state.dock.map { it.packageName } == pending.dock.map { it.packageName } &&
            state.others.map { it.packageName } == pending.others.map { it.packageName }
        if (!arrived) delay(1500)
        settling = null
        focusTile(pending.packageName)
    }
    BackHandler(enabled = move != null) { endMove(save = false) }

    /** The tile of [column] in a row, or the row's last one when the row is shorter. */
    fun inColumn(row: List<AppEntry>?, column: Int): FocusRequester? =
        row?.takeIf { it.isNotEmpty() }?.let { tile(it[column.coerceAtMost(it.lastIndex)].packageName) }

    @Composable
    fun Tile(app: AppEntry, row: Int, column: Int, count: Int, showPicture: Boolean) {
        // Up and down are said outright, tile by tile: all the rows exist at once and the shelf sits over
        // them when the page is raised, so a search by position could land anywhere.
        // A dock with fewer apps than a row holds is centred: its tiles sit between the grid's columns.
        val shift = (GRID_COLUMNS - dock.size).coerceAtLeast(0) / 2f
        val above = if (row < 0) null else if (row == 0) inColumn(dock, (column - shift).roundToInt().coerceAtLeast(0)) else inColumn(rows[row - 1], column)
        val below = if (row < 0) inColumn(rows.firstOrNull(), (column + shift).roundToInt()) else inColumn(rows.getOrNull(row + 1), column)
        AppTile(
            entry = app,
            width = TileWidth,
            height = TileHeight,
            showPicture = showPicture,
            moving = move?.packageName == app.packageName,
            label = row >= 0,
            alwaysLabel = row >= 0 && labels == "always",
            resting = row < 0,
            // The Home steps back behind a menu (all but the app it is about), an opening app, or a glass panel.
            dimmed = covered || (menuFor != null && menuFor?.packageName != app.packageName) || (launching != null && launching != app.packageName),
            launching = launching == app.packageName,
            modifier = Modifier.slideToPlace().focusRequester(tile(app.packageName)).rowEnds(first = column == 0, last = column == count - 1)
                .focusProperties {
                    up = if (row < 0) (if (heroReady) heroFocus else statusFocus) else above ?: FocusRequester.Cancel
                    down = below ?: FocusRequester.Cancel
                },
            onFocused = onFocused@{
                // During a move the focus can pass over another tile for an instant (the moved one changes row and
                // is a new element): only the moved one counts, or the Top Shelf would flicker to that app.
                val moving = move?.packageName
                if (moving != null && moving != app.packageName) return@onFocused
                lastTile = app.packageName
                ambientApp = app
                if (row < 0) shelfApp = app
                focusLanded(row)
            },
            onClick = { bounds ->
                if (app.isFolder) {
                    folderToOpen = app.packageName
                } else {
                    if (!app.promo && !app.settings) launching = app.packageName
                    actions.open(app, bounds)
                }
            },
            onLongClick = { bounds ->
                menuAnchor = bounds
                // The menu is glass: it needs the picture of what is behind it, taken now.
                scope.launch {
                    menuBackdrop = Glass.capture(context)
                    menuInFolder = false
                    menuFor = app
                }
            },
        )
    }

    // A folder asked to open (OK on its tile, or just made): the picture of the Home first (its glass and its
    // blurred ground show it), then the folder, once it is in the lists.
    val allEntries = state.dock + state.others
    val folderReady = folderToOpen?.let { key -> allEntries.any { it.packageName == key } } == true
    LaunchedEffect(folderReady) {
        if (!folderReady) return@LaunchedEffect
        val key = folderToOpen ?: return@LaunchedEffect
        // Taken before anything changes: clearing the request first would restart this effect and cancel the picture.
        val picture = Glass.capture(context)
        folderBackdrop = picture
        openFolder = key
        folderToOpen = null
    }
    val folderShown = openFolder?.let { key -> allEntries.firstOrNull { it.packageName == key } }
    // Its last app moved out: the folder is gone, and so is its window. The focus goes back to the Home.
    LaunchedEffect(openFolder, folderShown == null) {
        val key = openFolder ?: return@LaunchedEffect
        if (folderShown == null && state.loaded) { openFolder = null; menuFor = null; focusTile(lastTile?.takeIf { it != key } ?: state.dock.firstOrNull()?.packageName) }
    }

    // Behind everything: Apple TV's dark, soft page with a little of the colours of the app under the
    // cursor in it ("dynamic"), a dark tone of the theme, or plain black. One small picture stretched over
    // the screen, made once per app: nothing is computed while it is shown.
    val banners = (context.applicationContext as KHomeApp).banners
    val style = LocalKhStyle.current
    val focusedTint = (ambientApp ?: state.dock.firstOrNull())?.takeIf { background == "dynamic" }
    // The page follows the cursor once it stops: while the arrows run through the apps the page keeps still (a
    // page changing colour is two whole-screen pictures at every frame of the fade: measured, 2 ms a frame on
    // the Philips, at the very moment the tiles are moving).
    val tinted by produceState(focusedTint, focusedTint) {
        if (value?.packageName != focusedTint?.packageName) delay(PAGE_SETTLE_MS)
        value = focusedTint
    }
    // Glass: Apple TV's field of colours (with a little of the app's in it, or plain). Paper: one solid colour —
    // Google's page, or a very dark tone of the app's colour (its "dynamic colour"), changing with a fade of the
    // colour alone (one fill: nothing to fade between).
    val glassPage = style.glass && background != "black"
    val page by produceState(if (glassPage) PageMesh.image else null, background, glassPage, tinted?.packageName, tinted?.let { banners.hasAmbient(it) }) {
        value = when {
            !glassPage -> null
            background == "plain" -> PageMesh.image
            else -> tinted?.let { banners.ambient(it) } ?: PageMesh.image
        }
    }
    val pageColor = when {
        background == "black" || style.glass -> Color.Black
        background == "dynamic" -> tinted?.let { banners.tone(it) } ?: style.page
        else -> style.page
    }
    val shownColor by animateColorAsState(pageColor, tween(560), label = "page")

    if (!state.loaded) {
        // The apps are being read (the first moments after the TV starts): KIPTV's K, never a spinner.
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) { KipLoader(Modifier.size(56.dp)) }
        return
    }

    // With a panel over it the Home steps back a little (Apple TV dims what is behind its glass).
    val away by animateFloatAsState(if (covered || menuFor != null) 1f else 0f, tween(220), label = "away")

    CompositionLocalProvider(LocalBringIntoViewSpec provides NoAutoScroll) {
        Box(
            Modifier
                .fillMaxSize()
                .drawBehind { if (shownColor != Color.Black) drawRect(shownColor) }
                .graphicsLayer {
                    val t = arrive.value
                    if (t < 1f) {
                        val s = 1.05f - 0.05f * t
                        scaleX = s; scaleY = s
                        alpha = 0.35f + 0.65f * t
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                    }
                }
                // While an app is being moved every arrow moves IT, and OK settles it. (Back cancels: BackHandler above.)
                .onPreviewKeyEvent { event ->
                    val current = move ?: return@onPreviewKeyEvent false
                    val key = event.nativeKeyEvent
                    if (key.keyCode == KeyEvent.KEYCODE_BACK) return@onPreviewKeyEvent false
                    if (key.action == KeyEvent.ACTION_DOWN) {
                        // Arrows follow what is seen: in a right-to-left language "left" goes forward.
                        val along = if (rtl) -1 else 1
                        val next = when (key.keyCode) {
                            KeyEvent.KEYCODE_DPAD_RIGHT -> current.shifted(along, 0)
                            KeyEvent.KEYCODE_DPAD_LEFT -> current.shifted(-along, 0)
                            KeyEvent.KEYCODE_DPAD_DOWN -> current.shifted(0, 1)
                            KeyEvent.KEYCODE_DPAD_UP -> current.shifted(0, -1)
                            else -> current
                        }
                        if (next !== current) {
                            move = next
                            focusTile(next.packageName)
                        }
                    } else if (key.action == KeyEvent.ACTION_UP) {
                        when (key.keyCode) {
                            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_ENTER, KeyEvent.KEYCODE_NUMPAD_ENTER -> endMove(save = true)
                        }
                    }
                    true
                },
        ) {
            PagePicture(page)

            // The shelf. As the dock rises it goes up ahead of it, shrinks a touch and fades: it is gone
            // before the dock is half way (the dock never passes over it), and then nothing of it is drawn.
            Box(
                Modifier.fillMaxWidth().height(ShelfArea).graphicsLayer {
                    val t = rest()
                    val seen = ((t - 0.5f) / 0.5f).coerceIn(0f, 1f)
                    alpha = (seen * seen * (3f - 2f * seen)) * (1f - 0.45f * away) * (if (Lab.on("shelf")) 1f else 0f)
                    compositingStrategy = CompositingStrategy.ModulateAlpha
                    translationY = (dockY.value - px[0]) * 0.85f
                    val s = 0.95f + 0.05f * t
                    scaleX = s; scaleY = s
                },
            ) {
                TopShelfContent(
                    app = shelfApp,
                    sections = shelfApp?.let { shelves[it.packageName] }.orEmpty(),
                    canReadListings = canReadListings,
                    heroFocus = heroFocus,
                    dockTile = shelfApp?.let { tile(it.packageName) },
                    statusFocus = statusFocus,
                    onHeroReady = { heroReady = it },
                    onAskListings = { askListings.launch(TvProviderReader.PERMISSION) },
                    onFocused = { focusLanded(-1) },
                    onOpenCard = actions.openCard,
                    modifier = Modifier.fillMaxSize(),
                )
            }

            // Top right: the Downloader code (a small round button) and the capsule of the clock.
            Row(
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 25.dp, end = DockMargin)
                    .graphicsLayer { alpha = rest() * (1f - away); compositingStrategy = CompositingStrategy.ModulateAlpha },
                horizontalArrangement = Arrangement.spacedBy(9.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val downFromTop = if (heroReady) heroFocus else shelfApp?.let { tile(it.packageName) }
                CornerButton(
                    KipGlyphs.Downloads,
                    stringResource(R.string.downloader_title),
                    onClick = {
                        scope.launch {
                            menuBackdrop = Glass.capture(context)
                            downloaderOpen = true
                        }
                    },
                    modifier = Modifier
                        .focusRequester(downloaderFocus)
                        .onFocusChanged { if (it.isFocused) focusLanded(-1) }
                        .focusProperties {
                            up = FocusRequester.Cancel
                            start = FocusRequester.Cancel
                            end = statusFocus
                            down = downFromTop ?: FocusRequester.Default
                        },
                )
                StatusPill(
                    network = network,
                    notificationCount = notificationCount,
                    onClick = actions.openControl,
                    modifier = Modifier
                        .focusRequester(statusFocus)
                        .onFocusChanged { if (it.isFocused) focusLanded(-1) }
                        .focusProperties {
                            up = FocusRequester.Cancel
                            start = downloaderFocus
                            end = FocusRequester.Cancel
                            down = downFromTop ?: FocusRequester.Default
                        },
                )
            }

            // The rest of the apps: rows that simply go on under the dock.
            Column(
                Modifier
                    .offset { IntOffset(0, gridY.value.roundToInt()) }
                    .padding(horizontal = SideMargin)
                    .wrapContentHeight(align = Alignment.Top, unbounded = true),
            ) {
                rows.forEachIndexed { rowIndex, row ->
                    val pictures = kotlin.math.abs(rowIndex - maxOf(focusedRow, 0)) <= PICTURE_ROWS_AROUND
                    Row(Modifier.height(RowPitch), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                        row.forEachIndexed { index, app ->
                            key(app.packageName) { Tile(app, rowIndex, index, row.size, pictures) }
                        }
                    }
                }
            }

            // The dock: the first row, in its pane of glass. Not lazy: six tiles, and an app just added must exist to
            // take the focus. A full dock spans the screen; with fewer apps the glass is only as wide as they need,
            // centred (the dock of an iPad or a Mac), never a bar with a hole in it.
            Box(Modifier.offset { IntOffset(0, dockY.value.roundToInt()) }.fillMaxWidth().height(DockHeight), contentAlignment = Alignment.Center) {
                Box(
                    Modifier
                        .fillMaxHeight()
                        // The pane of glass with its shadow: one prepared picture (GlassPlate), nothing shaded at every frame.
                        .drawWithCache {
                            // Paper: Google's tonal surface, solid, no rim and no shadow: one rounded rectangle.
                            if (style.paper) return@drawWithCache onDrawBehind {
                                drawRoundRect(style.surface, cornerRadius = androidx.compose.ui.geometry.CornerRadius((style.tileRadius + DockInset).toPx()))
                            }
                            val plate = GlassPlate.get(size.height.roundToInt(), DockRadius.toPx(), 1.dp.toPx(), Glass.DockTint, 0.75f, 18.dp.toPx(), 8.dp.toPx(), 0.4f)
                            onDrawBehind { drawGlassPlate(plate) }
                        },
                ) {
                    Row(Modifier.padding(DockInset), horizontalArrangement = Arrangement.spacedBy(TileGap)) {
                        dock.forEachIndexed { index, app ->
                            key(app.packageName) { Tile(app, -1, index, dock.size, showPicture = true) }
                        }
                    }
                }
            }

            if (move != null) {
                // Where it covers nothing: at the top while the app is in the dock (the page is at rest, the dock
                // low), at the bottom while it is in the grid (the dock is raised to the top).
                val inDock = move?.dock?.any { it.packageName == move?.packageName } == true
                KhText(
                    stringResource(R.string.move_hint),
                    KhType.body,
                    Modifier.align(if (inDock) Alignment.TopCenter else Alignment.BottomCenter).padding(top = 25.dp, bottom = 20.dp).glass(20.dp, backdrop = null, flat = Glass.Fallback).padding(horizontal = 22.dp, vertical = 10.dp),
                )
            }
        }
    }

    fun closeFolder() {
        val key = openFolder ?: return
        openFolder = null
        menuFor = null
        focusTile(key)
    }

    /** The menu of [app], with everything it can do; inside the open folder when [inFolder]. */
    @Composable
    fun Menu(app: AppEntry, inFolder: Boolean) {
        val inDock = state.dock.any { it.packageName == app.packageName }
        val folders = allEntries.filter { it.isFolder && it.packageName != openFolder }
        val defaultName = folderName(context, app)
        AppMenu(
            entry = app,
            anchor = menuAnchor,
            backdrop = menuBackdrop,
            inDock = inDock,
            dockHasRoom = state.dock.size < HomeModel.MAX_DOCK,
            onOpen = {
                if (app.isFolder) folderToOpen = app.packageName
                else {
                    if (inFolder) closeFolder()
                    actions.open(app, menuAnchor)
                }
            },
            onMove = if (inFolder) null else ({
                move = MoveState(app.packageName, state.dock, state.others)
                focusTile(app.packageName)
            }),
            onToggleDock = {
                if (inDock) actions.removeFromDock(app.packageName) else actions.addToDock(app.packageName)
                // It changes row, so its tile is a new element: give it the focus again.
                focusTile(app.packageName)
            },
            onHide = {
                // The neighbour takes the focus (Apple TV's way): worked out now, while the tile is still there.
                val list = if (inDock) state.dock else state.others
                val i = list.indexOfFirst { it.packageName == app.packageName }
                val next = (list.getOrNull(i + 1) ?: list.getOrNull(i - 1))?.packageName
                actions.hide(app.packageName)
                focusTile(next ?: state.dock.firstOrNull()?.packageName)
            },
            onDismiss = { menuFor = null },
            folderChoices = if (app.promo || app.isFolder) null else FolderChoices(
                folders = folders,
                inFolder = inFolder,
                onNewFolder = {
                    if (inFolder) closeFolder()
                    // Apple TV's way: the folder takes the app's place and opens, with the app in it.
                    folderToOpen = actions.newFolder(app.packageName, defaultName)
                },
                onMoveToFolder = { key ->
                    if (inFolder) closeFolder()
                    actions.moveToFolder(app.packageName, key)
                    focusTile(key)
                },
                onMoveOut = { actions.moveOutOfFolder(app.packageName) },
            ),
            onRename = { renaming = app.packageName },
            onDeleteFolder = {
                val first = app.folder?.firstOrNull()?.packageName
                actions.deleteFolder(app.packageName)
                focusTile(first)
            },
        )
    }

    menuFor?.takeIf { !menuInFolder }?.let { app -> Menu(app, inFolder = false) }

    folderShown?.let { folder ->
        FolderPanel(
            folder = folder,
            backdrop = folderBackdrop,
            menuFor = menuFor?.takeIf { menuInFolder }?.packageName,
            onOpenApp = { app, bounds ->
                closeFolder()
                actions.open(app, bounds)
            },
            onAppMenu = { app, bounds ->
                menuAnchor = bounds
                // Over the folder there is no picture of what is right behind the menu (the folder's own window):
                // its glass is the plain dark one rather than a piece of the Home that is not there.
                menuBackdrop = null
                menuInFolder = true
                menuFor = app
            },
            onRename = { renaming = folder.packageName },
            onDismiss = { closeFolder() },
            overlay = { menuFor?.takeIf { menuInFolder }?.let { app -> Menu(app, inFolder = true) } },
        )
    }

    if (downloaderOpen) DownloaderSheet(menuBackdrop, onDismiss = { downloaderOpen = false })

    renaming?.let { key ->
        // Anywhere on the Home, or inside a folder.
        val entry = allEntries.firstOrNull { it.packageName == key } ?: allEntries.firstNotNullOfOrNull { f -> f.folder?.firstOrNull { it.packageName == key } }
        when {
            entry == null -> renaming = null
            entry.isFolder -> RenameSheet(stringResource(R.string.folder_name), entry.label, folderBackdrop ?: menuBackdrop, onDone = { actions.renameFolder(key, it) }, onDismiss = { renaming = null })
            else -> RenameSheet(
                stringResource(if (entry.isInput) R.string.rename_device else R.string.rename_app),
                entry.label,
                if (menuInFolder) null else menuBackdrop,
                // A new name can move it (the grid is in order of name): the focus goes with it.
                onDone = { actions.renameApp(key, it); if (!menuInFolder) focusTile(key) },
                onDismiss = { renaming = null },
                onReset = if (entry.renamed) ({ actions.renameApp(key, null); if (!menuInFolder) focusTile(key) }) else null,
            )
        }
    }
}

/** A new folder's name: what kind of app it was made from (Apple TV names folders by category), else "Folder". */
private fun folderName(context: android.content.Context, app: AppEntry): String {
    val category = if (app.settings || app.promo) -1 else runCatching { context.packageManager.getApplicationInfo(app.packageName, 0).category }.getOrDefault(-1)
    return context.getString(
        when (category) {
            android.content.pm.ApplicationInfo.CATEGORY_GAME -> R.string.folder_games
            android.content.pm.ApplicationInfo.CATEGORY_AUDIO -> R.string.folder_music
            android.content.pm.ApplicationInfo.CATEGORY_VIDEO -> R.string.folder_video
            android.content.pm.ApplicationInfo.CATEGORY_NEWS -> R.string.folder_news
            android.content.pm.ApplicationInfo.CATEGORY_IMAGE -> R.string.folder_photos
            else -> R.string.folder_default
        },
    )
}

/** A small round button at the top of the Home, beside the clock: glass at rest, the focus colour with the focus. */
@Composable
private fun CornerButton(glyph: com.kiptv.designsystem.icon.KipGlyph, spoken: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val style = LocalKhStyle.current
    val lift = animateFloatAsState(if (focused) 1f else 0f, FocusSpring, label = "corner")
    Box(
        modifier
            .graphicsLayer { val s = 1f + 0.12f * lift.value; scaleX = s; scaleY = s }
            .size(27.dp)
            .then(if (focused) Modifier.background(style.focusFill, CircleShape) else Modifier.glass(14.dp, backdrop = null, flat = Color.Transparent, tint = Glass.DockTint, bright = 0.6f))
            .semantics(mergeDescendants = true) { contentDescription = spoken; role = Role.Button; onClick { onClick(); true } }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .dpadClick(onClick),
        contentAlignment = Alignment.Center,
    ) {
        KipGlyphIcon(glyph, contentDescription = null, modifier = Modifier.size(14.dp), tint = if (focused) style.onFocus else Color(0xD9FFFFFF), filled = focused)
    }
}

/**
 * The page's picture, cross-fading when it changes. Drawn straight onto the screen with its own alpha: a
 * fade through a layer would keep a screen-sized buffer in graphics memory (measured: 8 MB each).
 */
@Composable
private fun PagePicture(image: ImageBitmap?) {
    var shown by remember { mutableStateOf(image) }
    var old by remember { mutableStateOf<ImageBitmap?>(null) }
    val fade = remember { Animatable(1f) }
    LaunchedEffect(image) {
        if (image === shown) return@LaunchedEffect
        old = shown
        shown = image
        fade.snapTo(0f)
        fade.animateTo(1f, tween(560))
        old = null
    }
    Box(
        Modifier.fillMaxSize().drawBehind {
            val whole = IntSize(size.width.roundToInt(), size.height.roundToInt())
            val t = fade.value
            if (!Lab.on("page")) return@drawBehind
            if (Lab.on("fade")) old?.let { drawImage(it, dstSize = whole, alpha = if (shown == null) 1f - t else 1f, filterQuality = FilterQuality.Low) }
            shown?.let { drawImage(it, dstSize = whole, alpha = if (Lab.on("fade")) t else 1f, filterQuality = FilterQuality.Low) }
        },
    )
}

/**
 * Where a row stops: no "previous" before its first element, no "next" after its last (start and end,
 * so it holds in right-to-left languages too), and nothing below the last row.
 */
fun Modifier.rowEnds(first: Boolean, last: Boolean, bottom: Boolean = false): Modifier =
    if (!first && !last && !bottom) this else focusProperties {
        if (first) start = FocusRequester.Cancel
        if (last) end = FocusRequester.Cancel
        if (bottom) down = FocusRequester.Cancel
    }

/**
 * The corner of the Home, Apple TV's way: one small capsule of glass with the time (a dot when there are
 * notifications, a mark when the TV is offline). OK on it opens the control centre.
 */
@Composable
private fun StatusPill(network: NetworkKind, notificationCount: Int, onClick: () -> Unit, modifier: Modifier = Modifier) {
    var focused by remember { mutableStateOf(false) }
    val style = LocalKhStyle.current
    val lift = animateFloatAsState(if (focused) 1f else 0f, FocusSpring, label = "status")
    val ink = if (focused) style.onFocus else Color(0xD9FFFFFF)
    val name = stringResource(R.string.app_name)
    val networkName = stringResource(
        when (network) {
            NetworkKind.WIFI -> R.string.network_wifi
            NetworkKind.WIRED -> R.string.network_wired
            NetworkKind.OFFLINE -> R.string.network_offline
        },
    )
    Row(
        modifier
            .graphicsLayer { val s = 1f + 0.1f * lift.value; scaleX = s; scaleY = s }
            .height(27.dp)
            .then(if (focused) Modifier.background(style.focusFill, CircleShape) else Modifier.glass(14.dp, backdrop = null, flat = Color.Transparent, tint = Glass.DockTint, bright = 0.6f))
            .semantics(mergeDescendants = true) { contentDescription = "$name, $networkName"; role = Role.Button; onClick { onClick(); true } }
            .onFocusChanged {
                if (it.isFocused && !focused && BuildConfig.DEBUG) Log.d("KHOME", "focus button status")
                focused = it.isFocused
            }
            .focusable()
            .dpadClick(onClick)
            .padding(start = 12.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        if (notificationCount > 0) Box(Modifier.size(6.dp).background(KipPrimary, CircleShape))
        Clock(color = ink, style = KhType.capsule)
        // Where Apple TV shows who is watching, KHome shows what the capsule opens (and, offline, that the TV is).
        Box(Modifier.size(19.dp).background(if (focused) Color(0x1F000000) else Color(0x33FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
            KipGlyphIcon(
                glyph = if (network == NetworkKind.OFFLINE) KhGlyphs.Offline else KhGlyphs.Controls,
                contentDescription = null,
                modifier = Modifier.size(12.dp),
                tint = ink,
            )
        }
    }
}

/** The time, redrawn when the minute changes and only while the Home is on screen. */
@Composable
fun Clock(modifier: Modifier = Modifier, color: Color = Color.Unspecified, style: androidx.compose.ui.text.TextStyle = KhType.clock) {
    val context = LocalContext.current
    val owner = LocalLifecycleOwner.current
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    DisposableEffect(owner) {
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { now = System.currentTimeMillis() }
        }
        var registered = false
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> if (!registered) {
                    now = System.currentTimeMillis()
                    context.registerReceiver(receiver, IntentFilter().apply {
                        addAction(Intent.ACTION_TIME_TICK); addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED)
                    })
                    registered = true
                }
                Lifecycle.Event.ON_STOP -> if (registered) { context.unregisterReceiver(receiver); registered = false }
                else -> Unit
            }
        }
        owner.lifecycle.addObserver(observer)
        onDispose {
            owner.lifecycle.removeObserver(observer)
            if (registered) context.unregisterReceiver(receiver)
        }
    }
    val text = remember(now) { DateFormat.getTimeFormat(context).format(Date(now)) }
    KhText(text, style, modifier, color = color)
}
