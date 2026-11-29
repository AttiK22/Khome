package com.kiptv.home.ui

import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.kiptv.home.design.LocalKhStyle
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.Backdrop
import com.kiptv.home.design.KhButton
import com.kiptv.home.design.KhSheet
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.NoWindowDim
import com.kiptv.home.design.glass
import com.kiptv.home.design.GlassPlate
import com.kiptv.home.design.drawGlassPlate
import androidx.compose.ui.draw.drawWithCache
import kotlinx.coroutines.delay

/** Apple TV's open folder (lab/ref/appletv/f/t1.png): the panel and the capsule of its name. */
private val PanelLeft = 178.dp
private val PanelTop = 75.dp
private val PanelWidth = 604.dp
private val PanelHeight = 385.dp
private val PanelRadius = 30.dp
private const val FOLDER_COLUMNS = 4
private val Inner = 28.dp
private val FolderTileWidth = 125.dp
private val FolderTileHeight = 70.dp
private val FolderGap = (PanelWidth - Inner * 2 - FolderTileWidth * FOLDER_COLUMNS) / (FOLDER_COLUMNS - 1)
private val FolderRowPitch = 126.dp

/**
 * A folder, open (Apple TV's): the Home behind it blurred and lighter, a large pane of glass with the apps in
 * rows of four (as in the grid: larger with the focus, the name under the focused one), and the folder's name
 * in a capsule above it: up reaches it, OK on it renames the folder. Back closes it.
 *
 * [overlay] is drawn inside this window: the menu of an app of the folder must open over it, not behind.
 */
@Composable
fun FolderPanel(
    folder: AppEntry,
    backdrop: Backdrop?,
    /** The app whose menu is open: the others step back. */
    menuFor: String?,
    onOpenApp: (AppEntry, Rect) -> Unit,
    onAppMenu: (AppEntry, Rect) -> Unit,
    onRename: () -> Unit,
    onDismiss: () -> Unit,
    overlay: @Composable () -> Unit,
) {
    var leave by remember { mutableStateOf(false) }
    Dialog(onDismissRequest = { leave = true }, properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        NoWindowDim()
        var shown by remember { mutableStateOf(false) }
        LaunchedEffect(leave) { if (leave) { shown = false; delay(150); onDismiss() } }
        val enter = animateFloatAsState(if (shown) 1f else 0f, if (shown) spring(dampingRatio = 0.86f, stiffness = 300f) else tween(150), label = "folder")
        val apps = folder.folder.orEmpty()
        val tiles = remember { HashMap<String, FocusRequester>() }
        fun tile(packageName: String) = tiles.getOrPut(packageName) { FocusRequester() }
        val title = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            shown = true
            val first = apps.firstOrNull()?.packageName ?: return@LaunchedEffect
            repeat(30) {
                withFrameNanos { }
                if (runCatching { tile(first).requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        val rows = apps.chunked(FOLDER_COLUMNS)
        val khStyle = LocalKhStyle.current
        val paper = khStyle.paper
        val pageColor = khStyle.page
        val panelColor = khStyle.surface
        Box(
            Modifier
                .fillMaxSize()
                // The Home behind, blurred (the picture taken as the folder opened) and lighter, as on Apple TV.
                .drawBehind {
                    val t = enter.value
                    if (paper) {
                        // Google's way: no blur, the Home behind is covered by the page colour, almost solid.
                        drawRect(pageColor, alpha = 0.9f * t)
                        return@drawBehind
                    }
                    backdrop?.let { drawImage(it.image, dstSize = androidx.compose.ui.unit.IntSize(size.width.toInt(), size.height.toInt()), alpha = t, filterQuality = FilterQuality.Low) }
                    drawRect(Color(0xFF5A5A5E), alpha = 0.55f * t)
                },
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val t = enter.value
                        alpha = (t * 1.6f).coerceIn(0f, 1f)
                        compositingStrategy = CompositingStrategy.ModulateAlpha
                        val s = 0.9f + 0.1f * t
                        scaleX = s; scaleY = s
                    },
            ) {
                NameCapsule(folder.label, Modifier.align(Alignment.TopCenter).padding(top = 15.dp).focusRequester(title).focusProperties {
                    down = apps.firstOrNull()?.let { tile(it.packageName) } ?: FocusRequester.Default
                    up = FocusRequester.Cancel; start = FocusRequester.Cancel; end = FocusRequester.Cancel
                }, onRename)
                Box(
                    Modifier
                        .padding(start = PanelLeft, top = PanelTop)
                        .size(PanelWidth, PanelHeight)
                        // Light glass with its shadow: one prepared picture, like the dock's.
                        .drawWithCache {
                            if (paper) return@drawWithCache onDrawBehind { drawRoundRect(panelColor, cornerRadius = CornerRadius(PanelRadius.toPx())) }
                            val plate = GlassPlate.get(size.height.toInt(), PanelRadius.toPx(), 1.dp.toPx(), Color(0x38FFFFFF), 0.8f, 26.dp.toPx(), 12.dp.toPx(), 0.35f)
                            onDrawBehind { drawGlassPlate(plate) }
                        },
                ) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = Inner, vertical = 26.dp),
                    ) {
                        rows.forEachIndexed { r, row ->
                            Row(Modifier.height(FolderRowPitch), horizontalArrangement = Arrangement.spacedBy(FolderGap)) {
                                row.forEachIndexed { c, app ->
                                    key(app.packageName) {
                                        AppTile(
                                            entry = app,
                                            width = FolderTileWidth,
                                            height = FolderTileHeight,
                                            dimmed = menuFor != null && menuFor != app.packageName,
                                            modifier = Modifier.focusRequester(tile(app.packageName))
                                                .rowEnds(first = c == 0, last = c == row.lastIndex)
                                                .focusProperties {
                                                    up = if (r == 0) title else rows[r - 1].let { above -> tile(above[c.coerceAtMost(above.lastIndex)].packageName) }
                                                    down = rows.getOrNull(r + 1)?.let { below -> tile(below[c.coerceAtMost(below.lastIndex)].packageName) } ?: FocusRequester.Cancel
                                                },
                                            onClick = { bounds -> onOpenApp(app, bounds) },
                                            onLongClick = { bounds -> onAppMenu(app, bounds) },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
            overlay()
        }
    }
}

/** The folder's name above it: grey glass, white with dark words when it has the focus; OK renames. */
@Composable
private fun NameCapsule(name: String, modifier: Modifier, onRename: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val style = LocalKhStyle.current
    val lift = animateFloatAsState(if (focused) 1f else 0f, FocusSpring, label = "name")
    val spoken = stringResource(R.string.folder_rename) + ": " + name
    Box(
        modifier
            .graphicsLayer { val s = 1f + 0.06f * lift.value; scaleX = s; scaleY = s }
            .heightIn(min = 50.dp)
            .glass(25.dp, backdrop = null, flat = Color(0x8C2C2C30), tint = Color(0x0FFFFFFF), bright = 0.5f)
            .drawBehind { if (lift.value > 0.01f) drawRoundRect(style.focusFill, cornerRadius = CornerRadius(25.dp.toPx()), alpha = lift.value) }
            .semantics(mergeDescendants = true) { contentDescription = spoken; role = Role.Button; onClick { onRename(); true } }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .dpadClick(onRename)
            .padding(horizontal = 26.dp, vertical = 9.dp),
        contentAlignment = Alignment.Center,
    ) {
        KhText(name, KhType.title.copy(fontSize = 24.sp, fontWeight = androidx.compose.ui.text.font.FontWeight.Bold), color = if (focused) style.onFocus else Color.White, maxLines = 1)
    }
}

/**
 * A new name (a folder, an app, a device on the Home): the TV's keyboard, Done keeps it, Back leaves the name as
 * it was. [onReset] (an app or a device the user renamed): a second button gives it back its own name.
 */
@Composable
fun RenameSheet(
    title: String,
    current: String,
    backdrop: Backdrop?,
    onDone: (String) -> Unit,
    onDismiss: () -> Unit,
    onReset: (() -> Unit)? = null,
) {
    var text by remember { mutableStateOf(current) }
    val keyboard = LocalSoftwareKeyboardController.current
    KhSheet(onDismiss = onDismiss, backdrop = backdrop, width = 340.dp) { first ->
        // The sheet's own window: read here, not outside it (that one moves the focus on the Home behind).
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        KhText(title, KhType.title.copy(fontSize = 19.sp), Modifier.padding(start = 6.dp))
        Spacer(Modifier.height(12.dp))
        var focused by remember { mutableStateOf(false) }
        val style = LocalKhStyle.current
        BasicTextField(
            value = text,
            onValueChange = { text = it.take(40) },
            singleLine = true,
            textStyle = KhType.body.merge(TextStyle(color = if (focused) style.onFocus else Color.White, fontSize = 18.sp)),
            cursorBrush = SolidColor(if (focused) style.onFocus else Color.White),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(onDone = { keyboard?.hide(); onDismiss(); onDone(text) }),
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(first)
                // A text field keeps "down" for itself: with the remote it must lead to the buttons under it.
                .onPreviewKeyEvent { event ->
                    val key = event.nativeKeyEvent
                    if (key.keyCode == android.view.KeyEvent.KEYCODE_DPAD_DOWN && key.action == android.view.KeyEvent.ACTION_DOWN) {
                        keyboard?.hide()
                        focusManager.moveFocus(androidx.compose.ui.focus.FocusDirection.Down)
                        true
                    } else false
                }
                .onFocusChanged {
                    focused = it.isFocused
                    if (it.isFocused) keyboard?.show()
                }
                .drawBehind { drawRoundRect(if (focused) style.focusFill else Color(0x33FFFFFF), cornerRadius = CornerRadius(22.dp.toPx())) }
                .padding(horizontal = 18.dp, vertical = 12.dp),
        )
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KhButton(stringResource(R.string.setup_done_button), onClick = { keyboard?.hide(); onDismiss(); onDone(text) })
            if (onReset != null) KhButton(stringResource(R.string.rename_reset), onClick = { keyboard?.hide(); onDismiss(); onReset() })
        }
    }
}
