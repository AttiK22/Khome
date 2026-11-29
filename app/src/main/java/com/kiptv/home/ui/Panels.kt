package com.kiptv.home.ui

import androidx.compose.ui.input.key.onPreviewKeyEvent
import com.kiptv.home.design.LocalKhStyle
import com.kiptv.home.system.TvPower
import kotlinx.coroutines.delay
import androidx.compose.ui.graphics.CompositingStrategy
import android.content.Context
import android.content.Intent
import android.provider.Settings
import android.text.format.DateFormat
import android.util.Log
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.designsystem.icon.KipGlyphIcon
import com.kiptv.designsystem.icon.KipGlyphs
import com.kiptv.designsystem.theme.KipPrimary
import com.kiptv.home.BuildConfig
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.Backdrop
import com.kiptv.home.design.LocalBackdrop
import com.kiptv.home.design.NoWindowDim
import com.kiptv.home.design.glass
import com.kiptv.home.design.softShadow
import com.kiptv.home.system.NetworkKind
import androidx.compose.animation.core.spring
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.zIndex
import com.kiptv.home.design.KhButton
import com.kiptv.home.design.KhGlyphs
import com.kiptv.home.design.KhRow
import com.kiptv.home.design.KhSheet
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.LocalKhColors
import com.kiptv.home.system.KHomeNotifications
import com.kiptv.home.system.KiptvInstall
import com.kiptv.home.system.NotificationItem
import com.kiptv.home.system.TvInputs
import com.kiptv.home.system.TvSource
import java.util.Date
import java.util.Locale

private val OnWhite = Color(0xFF0A0A0A)
private val TileGapC = 8.dp
private val CapsuleHeight = 48.dp
private val BigTile = CapsuleHeight * 2 + TileGapC
/** The capsules beside the large tile are wider than it: their words must fit in every language. */
private val SideCapsule = 142.dp
private val ControlWidth = BigTile + TileGapC + SideCapsule
private val HalfWidth = (ControlWidth - TileGapC) / 2

/**
 * The control centre (OK on the clock, or Home held down), Apple TV's: not a page but a handful of glass
 * tiles that open out of the corner where the clock is — one large, the others capsules — and under them
 * the apps used last. The Home stays in sight behind, dimmed; the glass shows it, blurred.
 */
@Composable
fun QuickPanel(
    recent: List<AppEntry>,
    hasInputs: Boolean,
    notificationCount: Int,
    network: NetworkKind,
    backdrop: Backdrop?,
    onOpen: (AppEntry, Rect?) -> Unit,
    onInputs: () -> Unit,
    onNotifications: () -> Unit,
    onSettings: () -> Unit,
    /** "Power Off" or the timer were asked for but the service that does them is off: explain and offer it. */
    onNeedService: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var leave by remember { mutableStateOf(false) }
    // The sleep timer's choices take the place of the tiles (Apple TV's, lab/ref/appletv/f/s1.png).
    var timerList by remember { mutableStateOf(false) }
    val sleepEnds by TvPower.endsAt.collectAsState()
    // Minutes left, read again now and then while the panel is open (nothing ticks when it is closed).
    val minutesLeft by androidx.compose.runtime.produceState(TvPower.minutesLeft(), sleepEnds) {
        while (true) { value = TvPower.minutesLeft(); delay(15_000) }
    }
    Dialog(onDismissRequest = { leave = true }, properties = DialogProperties(usePlatformDefaultWidth = false)) {
        NoWindowDim()
        val first = remember { FocusRequester() }
        val timerTile = remember { FocusRequester() }
        val firstChoice = remember { FocusRequester() }
        var shown by remember { mutableStateOf(false) }
        // Back closes it the way it came, quickly; choosing something closes it at once. With the timer's
        // choices open, Back goes back to the tiles.
        androidx.activity.compose.BackHandler(enabled = timerList) { timerList = false }
        LaunchedEffect(leave) { if (leave) { shown = false; delay(130); onDismiss() } }
        val enter = animateFloatAsState(if (shown) 1f else 0f, if (shown) spring(dampingRatio = 0.8f, stiffness = 380f) else tween(130), label = "control")
        val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
        LaunchedEffect(Unit) {
            shown = true
            repeat(30) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        var timerVisited by remember { mutableStateOf(false) }
        LaunchedEffect(timerList) {
            if (!timerList && !timerVisited) return@LaunchedEffect
            timerVisited = true
            val target = if (timerList) firstChoice else timerTile
            repeat(30) {
                withFrameNanos { }
                if (runCatching { target.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        // Standby and the timer go through the Home-button service, which the site APK does not have.
        val power = TvPower.supported && com.kiptv.home.BuildConfig.HOME_SERVICE
        val notifications = com.kiptv.home.BuildConfig.NOTIFICATIONS
        fun needing(action: () -> Unit): () -> Unit = { if (TvPower.ready) action() else { onDismiss(); onNeedService() } }
        CompositionLocalProvider(LocalBackdrop provides backdrop) {
            Box(Modifier.fillMaxSize()) {
                Column(
                    Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 25.dp, end = 26.dp)
                        .width(ControlWidth)
                        .graphicsLayer {
                            val t = enter.value
                            alpha = (t * 1.8f).coerceIn(0f, 1f)
                            compositingStrategy = CompositingStrategy.ModulateAlpha
                            val s = 0.8f + 0.2f * t
                            scaleX = s; scaleY = s
                            // Everything grows out of the clock's corner.
                            transformOrigin = TransformOrigin(if (rtl) 0f else 1f, 0f)
                        },
                    verticalArrangement = Arrangement.spacedBy(TileGapC),
                ) {
                    // Where the capsule was: the time, and the mark of what is open.
                    Row(Modifier.fillMaxWidth().height(27.dp).padding(start = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                        Clock(Modifier.weight(1f), color = Color(0xD9FFFFFF), style = KhType.title)
                        Box(Modifier.size(27.dp).background(LocalKhStyle.current.focusFill, CircleShape), contentAlignment = Alignment.Center) {
                            KipGlyphIcon(KhGlyphs.Controls, contentDescription = null, modifier = Modifier.size(16.dp), tint = LocalKhStyle.current.onFocus, filled = true)
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    if (timerList) {
                        // The timer's choices, longest first, then "cancel" when one is running.
                        TvPower.CHOICES.forEachIndexed { i, minutes ->
                            ControlTile(
                                durationLabel(minutes), KhGlyphs.Timer,
                                modifier = Modifier.size(ControlWidth, CapsuleHeight).then(if (i == 0) Modifier.focusRequester(firstChoice) else Modifier),
                                onClick = { TvPower.start(context, minutes); timerList = false },
                            )
                        }
                        if (sleepEnds != null) {
                            ControlTile(
                                stringResource(R.string.sleep_cancel), KhGlyphs.Timer,
                                modifier = Modifier.size(ControlWidth, CapsuleHeight),
                                onClick = { TvPower.cancel(context); timerList = false },
                            )
                        }
                        return@Column
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(TileGapC)) {
                        // Apple TV's large tile turns the TV off. On a TV too old for that (Android 8), the settings.
                        if (power) ControlTile(
                            stringResource(R.string.power_off), KhGlyphs.Power, big = true,
                            modifier = Modifier.size(BigTile).focusRequester(first),
                            onClick = needing { onDismiss(); TvPower.sleepNow() },
                        ) else ControlTile(
                            stringResource(R.string.settings_tile), KipGlyphs.Settings, big = true,
                            modifier = Modifier.size(BigTile).focusRequester(first),
                            onClick = onSettings,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(TileGapC)) {
                            ControlTile(
                                stringResource(
                                    when (network) {
                                        NetworkKind.WIFI -> R.string.network_wifi
                                        NetworkKind.WIRED -> R.string.network_wired
                                        NetworkKind.OFFLINE -> R.string.network_offline
                                    },
                                ),
                                when (network) {
                                    NetworkKind.WIFI -> KhGlyphs.Wifi
                                    NetworkKind.WIRED -> KhGlyphs.Wired
                                    NetworkKind.OFFLINE -> KhGlyphs.Offline
                                },
                                accent = network != NetworkKind.OFFLINE,
                                modifier = Modifier.size(SideCapsule, CapsuleHeight),
                                onClick = { onDismiss(); openNetworkSettings(context) },
                            )
                            if (notifications) ControlTile(
                                stringResource(R.string.notifications_title), KipGlyphs.Reminders,
                                modifier = Modifier.size(SideCapsule, CapsuleHeight),
                                dot = notificationCount > 0,
                                onClick = onNotifications,
                            ) else if (hasInputs) ControlTile(
                                // No notifications (the site APK): the inputs take their place, under the network.
                                stringResource(R.string.inputs_title), KhGlyphs.Input,
                                modifier = Modifier.size(SideCapsule, CapsuleHeight),
                                onClick = onInputs,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(TileGapC)) {
                        if (power) ControlTile(
                            minutesLeft?.let { stringResource(R.string.sleep_left, it) } ?: stringResource(R.string.sleep_title),
                            KhGlyphs.Timer,
                            accent = minutesLeft != null,
                            modifier = Modifier.size(HalfWidth, CapsuleHeight).focusRequester(timerTile),
                            onClick = needing { timerList = true },
                        )
                        if (power) ControlTile(stringResource(R.string.settings_tile), KipGlyphs.Settings, modifier = Modifier.size(HalfWidth, CapsuleHeight), onClick = onSettings)
                        else if (hasInputs && notifications) ControlTile(stringResource(R.string.inputs_title), KhGlyphs.Input, modifier = Modifier.size(HalfWidth, CapsuleHeight), onClick = onInputs)
                    }
                    if (power && hasInputs) {
                        ControlTile(stringResource(R.string.inputs_title), KhGlyphs.Input, modifier = Modifier.size(HalfWidth, CapsuleHeight), onClick = onInputs)
                    }
                    if (recent.isNotEmpty()) {
                        KhText(stringResource(R.string.quick_recent), KhType.sectionTitle.copy(fontSize = 12.sp), Modifier.padding(start = 6.dp, top = 8.dp), color = Color(0x99FFFFFF))
                        recent.take(4).chunked(2).forEach { pair ->
                            Row(horizontalArrangement = Arrangement.spacedBy(TileGapC)) {
                                pair.forEach { app ->
                                    key(app.packageName) {
                                        AppTile(app, width = HalfWidth, height = HalfWidth * 9 / 16, label = false, resting = true, onClick = { bounds -> onDismiss(); onOpen(app, bounds) })
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * One tile of the control centre: clear glass with an icon in a small disc and what it opens. With the
 * focus the glass fills with light, the tile comes forward and its words turn dark.
 */
@Composable
private fun ControlTile(
    label: String,
    glyph: KipGlyph,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    big: Boolean = false,
    dot: Boolean = false,
    /** The icon takes the theme's colour (something that is on: the network). */
    accent: Boolean = false,
    spoken: String = label,
) {
    var focused by remember { mutableStateOf(false) }
    val style = LocalKhStyle.current
    val lift = animateFloatAsState(if (focused) 1f else 0f, FocusSpring, label = "control")
    val ink = if (focused) style.onFocus else Color.White
    val radius = if (big) 28.dp else CapsuleHeight / 2
    val backdrop = LocalBackdrop.current
    Box(
        modifier
            .graphicsLayer { val s = 1f + 0.07f * lift.value; scaleX = s; scaleY = s }
            .zIndex(if (focused) 1f else 0f)
            .drawBehind { softShadow(radius.toPx(), 16.dp.toPx(), 9.dp.toPx(), (if (style.paper) 0.12f else 0.25f) + 0.3f * lift.value) }
            .glass(radius, backdrop, paper = style.surfaceHigh)
            .drawBehind { if (lift.value > 0.01f) drawRoundRect(style.focusFill, cornerRadius = androidx.compose.ui.geometry.CornerRadius(radius.toPx()), alpha = (if (style.paper) 1f else 0.92f) * lift.value) }
            .semantics(mergeDescendants = true) { contentDescription = spoken; role = Role.Button; onClick { onClick(); true } }
            .onFocusChanged {
                if (it.isFocused && !focused && BuildConfig.DEBUG) Log.d("KHOME", "focus button $spoken")
                focused = it.isFocused
            }
            .focusable()
            .dpadClick(onClick),
    ) {
        val iconTint = if (focused) style.onFocus else if (accent) Color(0xFF4DA3FF) else Color.White
        if (big) {
            Column(Modifier.fillMaxSize().padding(horizontal = 8.dp, vertical = 12.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                KipGlyphIcon(glyph, contentDescription = null, modifier = Modifier.size(40.dp), tint = iconTint, filled = focused)
                Spacer(Modifier.height(8.dp))
                FittedText(label, ink, Modifier.fillMaxWidth(), TextAlign.Center)
            }
        } else {
            Row(Modifier.fillMaxSize().padding(start = 8.dp, end = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(31.dp).background(if (focused) Color(0x14000000) else Color(0x29FFFFFF), CircleShape), contentAlignment = Alignment.Center) {
                    KipGlyphIcon(glyph, contentDescription = null, modifier = Modifier.size(18.dp), tint = iconTint, filled = focused)
                    if (dot) Box(Modifier.align(Alignment.TopEnd).size(8.dp).background(KipPrimary, CircleShape))
                }
                Spacer(Modifier.width(8.dp))
                FittedText(label, ink, Modifier.weight(1f), TextAlign.Start)
            }
        }
    }
}

/**
 * The words on a tile: on two lines when they are several words, and made smaller when they still do not
 * fit — never cut in the middle of a word ("Benachrichtigungen", "Spegnimento" are one word and must stay one):
 * the size is the largest at which the longest word fits on a line.
 */
@Composable
private fun FittedText(text: String, color: Color, modifier: Modifier, align: TextAlign) {
    val words = text.trim().contains(' ')
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    androidx.compose.foundation.layout.BoxWithConstraints(modifier) {
        val width = constraints.maxWidth
        val longest = remember(text) { text.split(' ').maxByOrNull { it.length }.orEmpty() }
        val size = remember(text, width) {
            val full = measurer.measure(longest, KhType.control.copy(fontSize = 12.5.sp), softWrap = false).size.width
            (12.5f * if (full > width && full > 0) width.toFloat() / full else 1f).coerceAtLeast(8.5f)
        }
        BasicText(
            text = text,
            modifier = Modifier.fillMaxWidth(),
            style = KhType.control.merge(TextStyle(color = color, textAlign = align, fontSize = size.sp)),
            maxLines = if (words) 2 else 1,
            softWrap = words,
            overflow = TextOverflow.Ellipsis,
            autoSize = TextAutoSize.StepBased(minFontSize = 8.5.sp, maxFontSize = size.sp, stepSize = 0.5.sp),
        )
    }
}

/** "15 minutes", "1 hour", "2 hours": the timer's choices in the TV's language. */
@Composable
private fun durationLabel(minutes: Int): String = when {
    minutes < 60 -> stringResource(R.string.sleep_minutes, minutes)
    minutes == 60 -> stringResource(R.string.sleep_hour)
    else -> stringResource(R.string.sleep_hours, minutes / 60)
}

/**
 * Before "Power Off" or the timer can work, on a TV where KHome is the Home without its service: what the service
 * is for, and the way to turn it on (the same screen as in the setup guide).
 */
@Composable
fun PowerServicePage(backdrop: Backdrop?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    KhSheet(onDismiss = onDismiss, backdrop = backdrop, width = 360.dp) { first ->
        SheetTitle(stringResource(R.string.power_service_title))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState())) {
            KhText(stringResource(R.string.power_service_text), KhType.paragraph, Modifier.padding(horizontal = 6.dp), maxLines = 20)
            Spacer(Modifier.height(10.dp))
            KhText(stringResource(R.string.setup_service_how), KhType.paragraph, Modifier.padding(horizontal = 6.dp), color = LocalKhColors.current.textDim, maxLines = 8)
        }
        Spacer(Modifier.height(14.dp))
        KhButton(stringResource(R.string.setup_service_accept), modifier = Modifier.focusRequester(first), onClick = {
            com.kiptv.home.system.HomeKeyService.returnToGuide = true
            onDismiss()
            openAccessibilitySettings(context)
        })
        Spacer(Modifier.height(8.dp))
        KhButton(stringResource(R.string.common_cancel), onClick = onDismiss)
    }
}

/**
 * A Downloader code, Projectivy's and ChillHub's shortcut done KHome's way: no page, one small field under the
 * clock. OK hands the code to Downloader. Without Downloader the field gives way to the way to install it.
 */
@Composable
fun DownloaderSheet(backdrop: Backdrop?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val installed = remember { com.kiptv.home.system.DownloaderCodes.isInstalled(context) }
    var code by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf(false) }
    var noStore by remember { mutableStateOf(false) }
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    KhSheet(onDismiss = onDismiss, backdrop = backdrop, width = 300.dp) { first ->
        val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
        val style = LocalKhStyle.current
        SheetTitle(stringResource(R.string.downloader_title))
        if (!installed) {
            KhText(
                stringResource(if (noStore) R.string.downloader_no_store else R.string.downloader_missing),
                KhType.body.copy(lineHeight = 20.sp), Modifier.padding(horizontal = 6.dp), maxLines = 6,
            )
            Spacer(Modifier.height(14.dp))
            if (noStore) KhButton(stringResource(R.string.common_close), modifier = Modifier.focusRequester(first), onClick = onDismiss)
            else KhButton(stringResource(R.string.downloader_install), glyph = KipGlyphs.Downloads, modifier = Modifier.focusRequester(first), onClick = {
                if (com.kiptv.home.system.DownloaderCodes.openStore(context)) onDismiss() else noStore = true
            })
            return@KhSheet
        }
        fun go() {
            if (!com.kiptv.home.system.DownloaderCodes.isValid(code)) { wrong = true; return }
            keyboard?.hide()
            onDismiss()
            com.kiptv.home.system.DownloaderCodes.open(context, code)
        }
        var focused by remember { mutableStateOf(false) }
        androidx.compose.foundation.text.BasicTextField(
            value = code,
            onValueChange = { v -> code = v.filter { it.isDigit() }.take(10); wrong = false },
            singleLine = true,
            textStyle = KhType.body.merge(TextStyle(color = if (focused) style.onFocus else Color.White, fontSize = 20.sp, letterSpacing = 1.5.sp)),
            cursorBrush = androidx.compose.ui.graphics.SolidColor(if (focused) style.onFocus else Color.White),
            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                imeAction = androidx.compose.ui.text.input.ImeAction.Go,
            ),
            keyboardActions = androidx.compose.foundation.text.KeyboardActions(onGo = { go() }, onDone = { go() }),
            decorationBox = { field ->
                Box {
                    // The example is KIPTV's own code.
                    if (code.isEmpty()) KhText(stringResource(R.string.downloader_example), KhType.body.copy(fontSize = 17.sp), color = if (focused) Color(0x99000000) else Color(0x80FFFFFF))
                    field()
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .focusRequester(first)
                // With the remote, "down" leads from the field to the button (a text field keeps it for itself).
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
                .drawBehind { drawRoundRect(if (focused) style.focusFill else Color(0x33FFFFFF), cornerRadius = androidx.compose.ui.geometry.CornerRadius(22.dp.toPx())) }
                .padding(horizontal = 18.dp, vertical = 11.dp),
        )
        if (wrong) {
            Spacer(Modifier.height(8.dp))
            KhText(stringResource(R.string.downloader_invalid), KhType.body.copy(fontSize = 13.sp), Modifier.padding(horizontal = 6.dp), color = Color(0xFFFF8A80), maxLines = 2)
        }
        Spacer(Modifier.height(12.dp))
        KhButton(stringResource(R.string.downloader_open), onClick = { go() })
    }
}

/** The title of a glass panel. */
@Composable
private fun SheetTitle(text: String) {
    KhText(text, KhType.title.copy(fontSize = 19.sp), Modifier.padding(start = 6.dp))
    Spacer(Modifier.height(12.dp))
}

/** The TV's sources. What is plugged in comes first; OK switches to it. */
@Composable
fun InputsPanel(
    backdrop: Backdrop?,
    /** The inputs that are on the Home (their ids). */
    onHome: Set<String> = emptySet(),
    /** The names the user gave on the Home ("input:<id>" → name). */
    names: Map<String, String> = emptyMap(),
    /** Held OK on an input: it goes on the Home as a tile, or comes off it (Projectivy's input shortcuts). */
    onToggleHome: (String) -> Unit = {},
    /** The devices' official logos are shown (the "KHome Loghi" add-on is there and the user wants them). */
    logos: Boolean = false,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val sources = remember { TvInputs.list(context) }
    // Each device's logo, small, for its row: read from the add-on off the main thread, while the panel comes in.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val markW = with(density) { MARK_WIDTH.roundToPx() }
    val markH = with(density) { 18.dp.roundToPx() }
    val marks by androidx.compose.runtime.produceState(emptyMap<String, androidx.compose.ui.graphics.ImageBitmap>(), logos) {
        if (!logos) return@produceState
        value = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            sources.mapNotNull { source ->
                val brand = com.kiptv.home.system.Devices.brand(source.label) ?: return@mapNotNull null
                com.kiptv.home.system.DeviceLogos.mark(context, brand, markW, markH)?.let { source.inputId to it.asImageBitmap() }
            }.toMap()
        }
    }
    KhSheet(onDismiss, backdrop) { first ->
        SheetTitle(stringResource(R.string.inputs_title))
        Column(Modifier.weight(1f, fill = false).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            sources.forEachIndexed { index, source ->
                key(source.inputId) {
                    val name = names["input:" + source.inputId] ?: source.label
                    KhRow(
                        if (source.connected) name else stringResource(R.string.inputs_not_connected, name),
                        // The kind of device plugged in (console, box, stick…), from the TV's name for it; its
                        // official logo instead, with the "KHome Loghi" add-on (the rows then line up on the logos).
                        leading = com.kiptv.home.system.Devices.kind(source.label).glyph,
                        leadingMark = marks[source.inputId],
                        leadingWidth = if (logos) MARK_WIDTH else null,
                        // The mark of an input that is on the Home.
                        glyph = if (source.inputId in onHome) KipGlyphs.Home else null,
                        bare = true,
                        modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                        onClick = { onDismiss(); TvInputs.open(context, source) },
                        onLongClick = { onToggleHome(source.inputId) },
                    )
                }
            }
        }
        if (sources.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            KhText(stringResource(R.string.inputs_hold_hint), KhType.body.copy(fontSize = 12.5.sp, lineHeight = 17.sp), Modifier.padding(horizontal = 6.dp), color = Color(0x99FFFFFF), maxLines = 4)
        }
    }
}

/** The room for a device's logo before its name, in the inputs panel (a written name is wider than an icon). */
private val MARK_WIDTH = 30.dp

/** The TV's notifications — or, before the user allows it, why and how to allow it. */
@Composable
fun NotificationsPanel(backdrop: Backdrop?, onDismiss: () -> Unit) {
    val context = LocalContext.current
    val allowed = remember { KHomeNotifications.isAllowed(context) }
    val items by KHomeNotifications.items.collectAsState()
    KhSheet(onDismiss, backdrop, width = 330.dp) { first ->
        SheetTitle(stringResource(R.string.notifications_title))
        when {
            !allowed -> {
                KhText(stringResource(R.string.notifications_allow_text), KhType.body.copy(lineHeight = 20.sp), Modifier.padding(horizontal = 6.dp), maxLines = 12)
                Spacer(Modifier.height(16.dp))
                KhButton(stringResource(R.string.notifications_allow_button), modifier = Modifier.focusRequester(first), onClick = {
                    onDismiss()
                    openNotificationAccess(context)
                })
            }
            items.isEmpty() -> {
                KhText(stringResource(R.string.notifications_empty), KhType.paragraph, Modifier.padding(horizontal = 6.dp), color = Color(0xB3FFFFFF))
                Spacer(Modifier.height(16.dp))
                KhButton(stringResource(R.string.common_close), modifier = Modifier.focusRequester(first), onClick = onDismiss)
            }
            else -> {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    items.forEachIndexed { index, item ->
                        key(item.key) {
                            NotificationRow(item, if (index == 0) Modifier.focusRequester(first) else Modifier) {
                                // Opening a notification is what dismisses it on a phone too.
                                runCatching { item.open?.send() }
                                if (item.clearable) KHomeNotifications.dismiss(item.key)
                                onDismiss()
                            }
                        }
                    }
                    KhRow(stringResource(R.string.notifications_clear_all), leading = KipGlyphs.Delete, bare = true, destructive = true, onClick = { KHomeNotifications.dismissAll() })
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(item: NotificationItem, modifier: Modifier, onClick: () -> Unit) {
    var focused by remember { mutableStateOf(false) }
    val ink = if (focused) OnWhite else Color.White
    Column(
        modifier
            .fillMaxWidth()
            .background(if (focused) Color.White else Color(0x14FFFFFF), RoundedCornerShape(16.dp))
            .semantics(mergeDescendants = true) { role = Role.Button; onClick { onClick(); true } }
            .onFocusChanged { focused = it.isFocused }
            .focusable()
            .dpadClick(onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
    ) {
        if (item.title.isNotEmpty()) KhText(item.title, KhType.label, color = ink)
        if (item.text.isNotEmpty()) KhText(item.text, KhType.body, color = if (focused) Color(0xFF3A3A3C) else Color(0xB3FFFFFF), maxLines = 2)
    }
}

/** A short message in the middle of the screen, with its buttons under it (Apple TV's alert): a pane of glass. */
@Composable
fun KhAlert(title: String, text: String, onDismiss: () -> Unit, buttons: @Composable ColumnScope.(first: FocusRequester) -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            repeat(30) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        Column(
            Modifier.width(430.dp).glass(30.dp, backdrop = null).padding(horizontal = 28.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            KhText(title, KhType.title, textAlign = TextAlign.Center)
            Spacer(Modifier.height(10.dp))
            KhText(text, KhType.paragraph, maxLines = 8, textAlign = TextAlign.Center, color = Color(0xB3FFFFFF))
            Spacer(Modifier.height(20.dp))
            buttons(first)
        }
    }
}

/** "Install KIPTV" on a TV without Google Play: where to get it instead. */
@Composable
fun NoStorePanel(onDismiss: () -> Unit) {
    KhAlert("KIPTV", stringResource(R.string.promo_no_store, KiptvInstall.WEB_ADDRESS), onDismiss) { first ->
        KhButton(stringResource(R.string.common_close), modifier = Modifier.focusRequester(first), onClick = onDismiss)
    }
}

/** The TV's own network screen (where there is one; else its settings). */
fun openNetworkSettings(context: Context) {
    val flags = Intent.FLAG_ACTIVITY_NEW_TASK
    try {
        context.startActivity(Intent(Settings.ACTION_WIFI_SETTINGS).addFlags(flags))
    } catch (_: Exception) {
        openTvSettings(context)
    }
}

fun openNotificationAccess(context: Context) {
    val flags = Intent.FLAG_ACTIVITY_NEW_TASK
    try {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(flags))
    } catch (_: Exception) {
        openTvSettings(context)
    }
}
