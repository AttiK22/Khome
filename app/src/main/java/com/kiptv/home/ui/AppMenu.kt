package com.kiptv.home.ui

import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.foundation.layout.Row
import com.kiptv.home.design.KhGlyphs
import androidx.compose.animation.core.tween
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.CompositingStrategy
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupPositionProvider
import androidx.compose.ui.window.PopupProperties
import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.designsystem.icon.KipGlyphs
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.Backdrop
import com.kiptv.home.design.glass
import com.kiptv.home.design.softShadow
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import com.kiptv.home.design.KhRow

/** The one shape of KHome's menus. */
val PanelShape = RoundedCornerShape(20.dp)
private val MenuRadius = 20.dp
/** A menu's pane with the room around it for the focused line and the shadow. */
private val PaneWidth = 276.dp

/**
 * Beside the tile it belongs to (Apple TV's menu): after it where there is room, before it otherwise,
 * starting level with the tile's top and kept inside the screen. In a right-to-left language "after" is on
 * the left. It also says which way the menu opened, so it can grow out of the tile's side.
 */
private class BesideTile(private val y: (height: Int, window: IntSize) -> Int, private val x: () -> Int) : PopupPositionProvider {
    override fun calculatePosition(anchorBounds: IntRect, windowSize: IntSize, layoutDirection: LayoutDirection, popupContentSize: IntSize): IntOffset =
        IntOffset(x(), y(popupContentSize.height, windowSize))
}

/**
 * Where a menu goes beside its tile, worked out once from the fixed width of a pane: after the tile where there is
 * room, before it otherwise (in a right-to-left language "after" is on the left). The side list of "Move to… ›"
 * goes on the far side of the menu when it fits there, on the near side (over the tile) when it does not: the menu
 * itself never moves.
 */
private class MenuPlace(tile: Rect, screenWidth: Int, pane: Int, gap: Int, val margin: Int, rtl: Boolean) {
    val mainX: Int
    val opensLeft: Boolean
    val sideBefore: Boolean
    init {
        val toRight = tile.right.toInt() + gap
        val toLeft = tile.left.toInt() - gap - pane
        val fitsRight = toRight + pane <= screenWidth - margin
        val fitsLeft = toLeft >= margin
        mainX = when {
            rtl && fitsLeft -> toLeft
            fitsRight -> toRight
            fitsLeft -> toLeft
            else -> (screenWidth - pane) / 2
        }
        opensLeft = mainX < tile.left
        sideBefore = if (opensLeft) mainX - pane >= margin else mainX + pane * 2 > screenWidth - margin
    }
}

/** One line of a menu. */
private class MenuItem(
    val label: String,
    val glyph: KipGlyph,
    val action: () -> Unit,
    val destructive: Boolean = false,
    /** Opens the side list ("Move to… ›") instead of acting. */
    val opens: Boolean = false,
)

/** What "Move to… ›" can do with an app. */
class FolderChoices(
    /** The folders it can go into (not the one it is in). */
    val folders: List<AppEntry>,
    /** It is in a folder: it can go back to the Home. */
    val inFolder: Boolean,
    val onNewFolder: () -> Unit,
    val onMoveToFolder: (String) -> Unit,
    val onMoveOut: () -> Unit,
)

/**
 * What can be done with an app, on a held OK: a short list on a pane of glass beside its tile (the focused
 * line is a white capsule; the rest are words on the glass). A window of its own: the tile keeps the focus
 * underneath and has it back when the menu closes. "Move to… ›" opens a second pane beside the first, as on
 * Apple TV (lab/ref/appletv/f/q2.png): a new folder, the folders there are, the Home.
 */
@Composable
fun AppMenu(
    entry: AppEntry,
    /** Where the tile is, in the window. */
    anchor: Rect,
    /** The Home as it was when the menu was asked for, blurred: what the glass shows. */
    backdrop: Backdrop?,
    inDock: Boolean,
    dockHasRoom: Boolean,
    onOpen: () -> Unit,
    /** Null inside a folder: there the apps keep the order they were put in. */
    onMove: (() -> Unit)?,
    onToggleDock: () -> Unit,
    onHide: () -> Unit,
    onDismiss: () -> Unit,
    /** Null for what cannot go into a folder (a folder, the invitation to install KIPTV). */
    folderChoices: FolderChoices? = null,
    onRename: () -> Unit = {},
    onDeleteFolder: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val removable = remember(entry.packageName, entry.promo) { !entry.promo && !entry.settings && !entry.isFolder && !entry.isInput && isUserApp(context, entry.packageName) }
    var leave by remember { mutableStateOf(false) }
    var side by remember { mutableStateOf(false) }
    val rtlLayout = androidx.compose.ui.platform.LocalLayoutDirection.current == LayoutDirection.Rtl
    val screenWidth = with(density) { androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.dp.roundToPx() }
    val menu = remember(anchor, screenWidth) { with(density) { MenuPlace(anchor, screenWidth, PaneWidth.roundToPx(), 12.dp.roundToPx(), 20.dp.roundToPx(), rtlLayout) } }
    val opensLeft = booleanArrayOf(menu.opensLeft)
    val sideState = rememberUpdatedState(side)
    val place = remember(menu) {
        with(density) {
            val lift = 6.dp.roundToPx()
            BesideTile(
                // Level with the tile's top, kept inside the screen.
                y = { height, window -> (anchor.top.toInt() - lift).coerceIn(menu.margin, maxOf(menu.margin, window.height - height - menu.margin)) },
                x = { if (sideState.value && menu.sideBefore) menu.mainX - PaneWidth.roundToPx() else menu.mainX },
            )
        }
    }

    val items = buildList {
        add(MenuItem(stringResource(if (entry.promo) R.string.promo_install else R.string.menu_open), if (entry.promo) KipGlyphs.Downloads else KipGlyphs.Play, { onDismiss(); onOpen() }))
        if (onMove != null) add(MenuItem(stringResource(R.string.menu_move), KipGlyphs.Switch, { onDismiss(); onMove() }))
        if (folderChoices != null) add(MenuItem(stringResource(R.string.menu_move_to), KhGlyphs.Folder, { side = true }, opens = true))
        // Folders, apps and devices can be given a name of the user's own (only on the Home).
        if (!entry.promo && !entry.settings) add(MenuItem(stringResource(R.string.folder_rename), KhGlyphs.Rename, { onDismiss(); onRename() }))
        val inFolder = folderChoices?.inFolder == true
        if (!entry.promo && !inFolder && (inDock || dockHasRoom)) {
            add(MenuItem(stringResource(if (inDock) R.string.menu_remove_dock else R.string.menu_add_dock), KipGlyphs.Home, { onDismiss(); onToggleDock() }))
        }
        if (entry.isFolder) add(MenuItem(stringResource(R.string.folder_delete), KipGlyphs.Delete, { onDismiss(); onDeleteFolder() }))
        // Settings is not an app: it can be moved, nothing else. An input comes off the Home instead of hiding.
        if (entry.isInput) add(MenuItem(stringResource(R.string.input_remove), KipGlyphs.Hide, { onDismiss(); onHide() }))
        else if (!entry.settings && !entry.isFolder) add(MenuItem(stringResource(R.string.menu_hide), KipGlyphs.Hide, { onDismiss(); onHide() }))
        if (!entry.promo && !entry.settings && !entry.isFolder && !entry.isInput) add(MenuItem(stringResource(R.string.menu_info), KipGlyphs.Info, { onDismiss(); openAppInfo(context, entry.packageName) }))
        if (removable) add(MenuItem(stringResource(R.string.menu_uninstall), KipGlyphs.Delete, { onDismiss(); uninstall(context, entry.packageName) }, destructive = true))
    }
    val sideItems = folderChoices?.let { choices ->
        buildList {
            add(MenuItem(stringResource(R.string.folder_new), KhGlyphs.Add, { onDismiss(); choices.onNewFolder() }))
            choices.folders.forEach { folder -> add(MenuItem(folder.label, KhGlyphs.Folder, { onDismiss(); choices.onMoveToFolder(folder.packageName) })) }
            if (choices.inFolder) add(MenuItem(stringResource(R.string.settings_home_section), KipGlyphs.Home, { onDismiss(); choices.onMoveOut() }))
        }
    }.orEmpty()

    Popup(popupPositionProvider = place, onDismissRequest = { leave = true }, properties = PopupProperties(focusable = true)) {
        val first = remember { FocusRequester() }
        val opener = remember { FocusRequester() }
        val sideFirst = remember { FocusRequester() }
        var shown by remember { mutableStateOf(false) }
        // Back closes it the way it came, quickly; choosing something closes it at once. With the side list
        // open, Back closes only that.
        BackHandler(enabled = side) { side = false }
        LaunchedEffect(leave) { if (leave) { shown = false; delay(130); onDismiss() } }
        val enter = animateFloatAsState(if (shown) 1f else 0f, if (shown) spring(dampingRatio = 0.8f, stiffness = 520f) else tween(130), label = "menu")
        LaunchedEffect(Unit) {
            shown = true
            repeat(30) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        // The side list opened or closed: the focus goes into it, or back to the line that opened it.
        // (Not when the menu first appears: then the first line has it.)
        var sideVisited by remember { mutableStateOf(false) }
        LaunchedEffect(side) {
            if (!side && !sideVisited) return@LaunchedEffect
            sideVisited = true
            val target = if (side) sideFirst else opener
            repeat(30) {
                withFrameNanos { }
                if (runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        // The two panes are placed on screen left to right whatever the language (the menu worked out where
        // each goes); inside, each pane keeps the language's own direction.
        val direction = androidx.compose.ui.platform.LocalLayoutDirection.current
        androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides LayoutDirection.Ltr) {
        Row(
            Modifier.graphicsLayer {
                val t = enter.value
                alpha = (t * 1.7f).coerceIn(0f, 1f)
                compositingStrategy = CompositingStrategy.ModulateAlpha
                val s = 0.88f + 0.12f * t
                scaleX = s; scaleY = s
                transformOrigin = TransformOrigin(if (opensLeft[0]) 1f else 0f, 0.15f)
            },
            verticalAlignment = Alignment.Top,
        ) {
            // The side list starts level with the line that opened it.
            val offset = 37.dp * items.indexOfFirst { it.opens }.coerceAtLeast(0)
            if (side && menu.sideBefore) androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) { SidePane(sideItems, backdrop, sideFirst, offset) { side = false } }
            androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) {
            Pane(backdrop) {
                items.forEachIndexed { i, item ->
                    var mod: Modifier = Modifier.focusProperties {
                        // While the side list is open, it alone takes the arrows.
                        canFocus = !side
                        start = FocusRequester.Cancel
                        end = FocusRequester.Cancel
                        if (i == 0) up = FocusRequester.Cancel
                        if (i == items.lastIndex) down = FocusRequester.Cancel
                    }
                    if (i == 0) mod = mod.focusRequester(first)
                    if (item.opens) mod = mod.focusRequester(opener)
                    KhRow(
                        item.label,
                        leading = item.glyph,
                        bare = true,
                        chevron = item.opens,
                        destructive = item.destructive,
                        modifier = mod,
                        onClick = item.action,
                    )
                }
            }
            }
            if (side && !menu.sideBefore) androidx.compose.runtime.CompositionLocalProvider(androidx.compose.ui.platform.LocalLayoutDirection provides direction) { SidePane(sideItems, backdrop, sideFirst, offset) { side = false } }
        }
        }
    }
}

/** A pane of glass with the lines of a menu. */
@Composable
private fun Pane(backdrop: Backdrop?, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Column(
        modifier
            // Room for the focused line, which comes forward and is a little wider than the pane, and for the shadow.
            .padding(14.dp)
            .width(PaneWidth - 28.dp)
            .drawBehind { softShadow(MenuRadius.toPx(), 22.dp.toPx(), 10.dp.toPx(), 0.5f) }
            .glass(MenuRadius, backdrop)
            .padding(7.dp),
        verticalArrangement = Arrangement.spacedBy(1.dp),
    ) { content() }
}

/** The second pane of "Move to… ›": arrows stay in it, Back (or the arrow towards the first pane) closes it. */
@Composable
private fun SidePane(items: List<MenuItem>, backdrop: Backdrop?, first: FocusRequester, top: androidx.compose.ui.unit.Dp, onClose: () -> Unit) {
    val rtl = androidx.compose.ui.platform.LocalLayoutDirection.current == LayoutDirection.Rtl
    Pane(backdrop, Modifier.padding(top = top).onPreviewKeyEvent { event ->
        // The arrow back towards the first pane closes this one (on its left, or on its right in Arabic).
        val toward = if (rtl) android.view.KeyEvent.KEYCODE_DPAD_RIGHT else android.view.KeyEvent.KEYCODE_DPAD_LEFT
        if (event.nativeKeyEvent.keyCode == toward && event.nativeKeyEvent.action == android.view.KeyEvent.ACTION_DOWN) { onClose(); true } else false
    }) {
        items.forEachIndexed { i, item ->
            var mod: Modifier = Modifier.focusProperties {
                start = FocusRequester.Cancel; end = FocusRequester.Cancel
                if (i == 0) up = FocusRequester.Cancel
                if (i == items.lastIndex) down = FocusRequester.Cancel
            }
            if (i == 0) mod = mod.focusRequester(first)
            KhRow(item.label, leading = item.glyph, bare = true, modifier = mod, onClick = item.action)
        }
    }
}

/** Apps that came with the TV cannot be uninstalled: the entry is not offered for them. */
private fun isUserApp(context: Context, packageName: String): Boolean = try {
    val flags = context.packageManager.getApplicationInfo(packageName, 0).flags
    flags and ApplicationInfo.FLAG_SYSTEM == 0
} catch (_: Exception) {
    false
}

fun openAppInfo(context: Context, packageName: String) {
    runCatching {
        context.startActivity(
            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}

/** The system asks for confirmation and does the uninstall: KHome only opens its dialog. */
fun uninstall(context: Context, packageName: String) {
    runCatching {
        context.startActivity(
            Intent(Intent.ACTION_DELETE, Uri.fromParts("package", packageName, null)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    }
}
