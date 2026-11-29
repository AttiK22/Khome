package com.kiptv.home

import androidx.lifecycle.repeatOnLifecycle
import com.kiptv.home.design.Lab
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.app.ActivityOptions
import androidx.compose.ui.geometry.Rect
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import com.kiptv.home.system.BootApp
import com.kiptv.home.design.Backdrop
import com.kiptv.home.design.Glass
import com.kiptv.home.design.KhStyle
import com.kiptv.home.design.LocalKhStyle
import com.kiptv.home.design.Look
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.setValue
import com.kiptv.designsystem.theme.KIPThemeColor
import com.kiptv.designsystem.theme.KipThemeState
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.shelf.ShelfLauncher
import com.kiptv.home.system.HomeKeyService
import com.kiptv.home.system.HomeMode
import com.kiptv.home.system.HomeStatus
import com.kiptv.home.system.KHomeNotifications
import com.kiptv.home.system.KiptvInstall
import com.kiptv.home.system.RecentApps
import com.kiptv.home.system.TvInputs
import com.kiptv.home.ui.InputsPanel
import com.kiptv.home.ui.NoStorePanel
import com.kiptv.home.ui.NotificationsPanel
import com.kiptv.home.ui.QuickPanel
import com.kiptv.home.ui.PowerServicePage
import com.kiptv.home.ui.HomeActions
import com.kiptv.home.ui.HomeScreen
import com.kiptv.home.ui.HomeSetup
import com.kiptv.home.ui.SettingsScreen

/** The Home: the one screen of the app. Its pages (settings, the setup guide) are windows above it. */
class HomeActivity : ComponentActivity() {
    private enum class Page { SETUP, SETTINGS, INPUTS, NOTIFICATIONS, QUICK, NO_STORE, POWER_SERVICE, UPDATE }

    private var homePresses by mutableIntStateOf(0)
    private var homeMode by mutableStateOf(HomeMode.NONE)
    private var page by mutableStateOf<Page?>(null)
    private var hasInputs by mutableStateOf(false)
    private var serviceLost by mutableStateOf(false)
    /** The Home as it was when the open panel was asked for, blurred: what its glass shows. */
    private var backdrop by mutableStateOf<Backdrop?>(null)
    /** The service was turned on to power the TV off: back in KHome, the control centre opens again. */
    private var reopenControl = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Coming back to the Home (where the system leaves the choice to the app: Android 14 and later).
        if (Build.VERSION.SDK_INT >= 34) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, R.anim.home_return_enter, R.anim.home_return_exit)
        }
        val app = application as KHomeApp
        Lab.set(intent?.getStringExtra("lab"))
        homeMode = HomeStatus.mode(this)
        // The guide offers itself once, the first time KHome is opened; afterwards it is in the settings.
        if (!app.prefs.data.value.setupSeen) {
            app.prefs.update { it.copy(setupSeen = true) }
            if (homeMode == HomeMode.NONE && !BuildConfig.LAB) page = Page.SETUP
        }
        val actions = HomeActions(
            open = ::open,
            openCard = { card -> ShelfLauncher.open(this, card) },
            openControl = { openPanel(Page.QUICK) },
            addToDock = { app.home.addToDock(it) },
            removeFromDock = { app.home.removeFromDock(it) },
            hide = { app.home.hide(it) },
            setOrder = { dock, others -> app.home.setOrder(dock, others) },
            listingsAnswered = { app.shelf.permissionChanged() },
            newFolder = { pkg, name -> app.home.newFolder(pkg, name) },
            moveToFolder = { pkg, key -> app.home.moveToFolder(pkg, key) },
            moveOutOfFolder = { pkg -> app.home.moveOutOfFolder(pkg) },
            renameFolder = { key, name -> app.home.renameFolder(key, name) },
            deleteFolder = { key -> app.home.deleteFolder(key) },
            renameApp = { key, name -> app.home.rename(key, name) },
        )
        debugPage(intent)
        // A new version of the site APK: its notice comes over the Home by itself, never over another page.
        if (app.updates.enabled) lifecycleScope.launch {
            lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
                app.updates.state.collect { s -> if (app.updates.needsUser(s) && page == null) openPanel(Page.UPDATE) }
            }
        }
        setContent {
            val state by app.home.state.collectAsState()
            val prefs by app.prefs.data.collectAsState()
            // The "KHome Loghi" add-on's version (0 = not there): the devices' official logos (DeviceLogos).
            val logos = app.apps.installed.collectAsState().value?.logos ?: 0L
            // KIPTV's red, for everything that reads KipPrimary (the colour is no longer a choice: the look is).
            SideEffect { KipThemeState.current = KIPThemeColor.RED }
            androidx.compose.runtime.CompositionLocalProvider(LocalKhStyle provides KhStyle.of(Look.of(prefs.look))) {
            val shelves by app.shelf.sections.collectAsState()
            val canReadListings by app.shelf.permission.collectAsState()
            val network by app.network.kind.collectAsState()
            val notifications by KHomeNotifications.items.collectAsState()
            // A Home has nothing behind it: Back goes to its start (the first dock app), as on Apple TV.
            // Opened as an ordinary app, Back leaves as usual. Declared BEFORE the Home: what the Home itself
            // does with Back (cancelling a "Move") comes first.
            BackHandler(enabled = homeMode != HomeMode.NONE) { homePresses++ }
            HomeScreen(
                state = state,
                homePresses = homePresses,
                shelves = shelves,
                canReadListings = canReadListings,
                background = prefs.background,
                labels = prefs.labels,
                network = network,
                notificationCount = notifications.size,
                covered = page == Page.QUICK || page == Page.INPUTS || page == Page.NOTIFICATIONS || page == Page.NO_STORE || page == Page.POWER_SERVICE,
                actions = actions,
            )
            when (page) {
                Page.SETUP -> HomeSetup(
                    serviceLost = serviceLost,
                    canReadListings = canReadListings,
                    onListingsAnswered = { app.shelf.permissionChanged() },
                    onFinished = { page = null; serviceLost = false; homeMode = HomeStatus.mode(this) },
                )
                Page.SETTINGS -> SettingsScreen(
                    mode = homeMode,
                    hidden = state.hidden,
                    look = Look.of(prefs.look),
                    background = prefs.background,
                    onLook = { look ->
                        app.prefs.update { it.copy(look = look.id) }
                        app.banners.lookChanged()
                    },
                    labels = prefs.labels,
                    onLabels = { value -> app.prefs.update { it.copy(labels = value) } },
                    bootApp = prefs.bootApp,
                    apps = (state.dock + state.others).flatMap { it.folder ?: listOf(it) }.filter { !it.promo && !it.settings }.sortedBy { it.label.lowercase() },
                    onBootApp = { pkg -> app.prefs.update { it.copy(bootApp = pkg) } },
                    onBackground = { id -> app.prefs.update { it.copy(background = id) } },
                    hasInputs = hasInputs,
                    logosInstalled = logos > 0,
                    deviceLogos = prefs.deviceLogos,
                    onDeviceLogos = { on -> app.prefs.update { it.copy(deviceLogos = on) } },
                    updates = app.updates.takeIf { it.enabled },
                    // Through openPanel: the glass needs the picture of the Home taken now (a stale one showed, 29/11).
                    onOpenUpdate = { app.updates.offer(); openPanel(Page.UPDATE) },
                    onUnhide = { app.home.unhide(it) },
                    onMakeHome = { page = Page.SETUP },
                    onRestoring = { app.prefs.update { it.copy(homeByService = false) } },
                    onDismiss = { page = null; homeMode = HomeStatus.mode(this) },
                )
                Page.INPUTS -> InputsPanel(backdrop, onHome = (state.dock + state.others).flatMap { it.folder ?: listOf(it) }.mapNotNull { it.input?.inputId }.toSet(), names = prefs.names, onToggleHome = { app.home.toggleInput(it) }, logos = logos > 0 && prefs.deviceLogos, onDismiss = { page = null })
                Page.NOTIFICATIONS -> NotificationsPanel(backdrop, onDismiss = { page = null })
                Page.UPDATE -> {
                    val update by app.updates.state.collectAsState()
                    // Closed by Back or its button: "Later" for a version only offered, a stop for the rest.
                    val close = { if (update is com.kiptv.home.update.UpdateManager.State.Available) app.updates.later() else app.updates.close(); page = null }
                    if (update is com.kiptv.home.update.UpdateManager.State.Hidden) androidx.compose.runtime.SideEffect { page = null }
                    else com.kiptv.home.ui.UpdateSheet(update, app.updates, backdrop, onDismiss = close)
                }
                Page.NO_STORE -> NoStorePanel(onDismiss = { page = null })
                Page.POWER_SERVICE -> PowerServicePage(backdrop, onDismiss = { page = null; reopenControl = HomeKeyService.returnToGuide })
                Page.QUICK -> QuickPanel(
                    // With usage access: the apps used last on the whole TV. Without: the ones opened from KHome.
                    recent = produceState(state.recent, state.recent, state.dock, state.others) {
                        RecentApps.list(this@HomeActivity, state.dock + state.others)?.let { value = it }
                    }.value,
                    hasInputs = hasInputs,
                    notificationCount = notifications.size,
                    network = network,
                    backdrop = backdrop,
                    onOpen = ::open,
                    onInputs = { page = Page.INPUTS },
                    onNotifications = { page = Page.NOTIFICATIONS },
                    onSettings = { page = Page.SETTINGS },
                    onNeedService = { openPanel(Page.POWER_SERVICE) },
                    onDismiss = { page = null },
                )
                null -> Unit
            }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // The shelf follows the apps' rows only while the Home is on screen.
        val app = application as KHomeApp
        app.shelf.onShown()
        app.network.onShown()
        val sources = TvInputs.list(this)
        hasInputs = sources.isNotEmpty()
        app.home.inputsChanged(sources)
    }

    override fun onStop() {
        val app = application as KHomeApp
        app.shelf.onHidden()
        app.network.onHidden()
        super.onStop()
    }

    override fun onResume() {
        super.onResume()
        homeMode = HomeStatus.mode(this)
        val app = application as KHomeApp
        // The site APK looks for a new version of itself (every 6 hours at most), and goes on with an install once
        // the TV allows it. On resume, not on start: Android TV's settings open as a side panel and the Home behind
        // is never stopped, so coming back from them is only a resume. The Play app does nothing here.
        app.updates.onForeground()
        // The TV was just switched on and the user wants an app rather than the Home: open it (once).
        BootApp.onWake = { runOnUiThread { if (lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)) openBootApp() } }
        openBootApp()
        val wasByService = app.prefs.data.value.homeByService
        when {
            homeMode == HomeMode.SERVICE && !wasByService -> app.prefs.update { it.copy(homeByService = true) }
            homeMode != HomeMode.SERVICE && wasByService -> {
                app.prefs.update { it.copy(homeByService = false) }
                // The service was on and now is not, and not by the user's own "go back" (that clears the note
                // first): a TV update or a forced stop switched it off. Say so, once, with the way back.
                // Not in the site APK: it has no service to turn back on.
                if (homeMode == HomeMode.NONE && page == null && BuildConfig.HOME_SERVICE) { serviceLost = true; page = Page.SETUP }
            }
        }
    }

    override fun onPause() {
        BootApp.onWake = null
        super.onPause()
    }

    /** "At power on": the chosen app, if the TV has just been switched on (BootApp decides, once per start or wake). */
    private fun openBootApp() {
        val app = application as KHomeApp
        val bootApp = app.prefs.data.value.bootApp ?: return
        if (page != null || !BootApp.shouldOpen(this)) return
        lifecycleScope.launch {
            val loaded = app.home.state.first { it.loaded }
            (loaded.dock + loaded.others).flatMap { it.folder ?: listOf(it) }
                .firstOrNull { it.packageName == bootApp && !it.promo && !it.settings }
                ?.let { open(it) }
        }
    }

    /** Development builds only: `am start … --es page settings` opens a page directly, so tests need no key sequences. */
    private fun debugPage(intent: Intent?) {
        if (!BuildConfig.DEBUG) return
        // `--es fakeInputs "PlayStation 5,Amazon Fire T,Apple TV"`: made-up HDMI devices, put on the Home.
        intent?.getStringExtra("fakeInputs")?.let { list ->
            val fakes = list.split(',').map { it.trim() }.filter { it.isNotEmpty() }.mapIndexed { i, name ->
                val clean = com.kiptv.home.system.Devices.clean(name)
                // A bare port ("HDMI 3") is not a device the TV recognised; the others are, as over HDMI-CEC.
                com.kiptv.home.system.TvSource("lab/hdmi$i", clean, connected = true, passthrough = true,
                    recognised = com.kiptv.home.system.Devices.kind(clean) != com.kiptv.home.system.Devices.Kind.PORT,
                    port = "HDMI ${i + 1}")
            }
            TvInputs.labFake = fakes
            (application as KHomeApp).home.inputsChanged(TvInputs.list(this))
        }
        // `--es fakeSystem "com.mediatek.wwtv.tvcenter,…"`: made-up apps counted as if the TV came with them, so the
        // emulator shows the tiles of the TV's own apps (lab/realart).
        intent?.getStringExtra("fakeSystem")?.let { list ->
            com.kiptv.home.apps.SystemApps.labSystem = list.split(',').map { it.trim() }.filter { it.isNotEmpty() }.toSet()
            (application as KHomeApp).apps.reload()
        }
        val name = intent?.getStringExtra("page") ?: return
        val target = Page.entries.firstOrNull { it.name.equals(name, ignoreCase = true) }
        // A glass panel needs the Home drawn behind it first.
        if (target == Page.QUICK || target == Page.INPUTS || target == Page.NOTIFICATIONS) window.decorView.postDelayed({ openPanel(target) }, 900)
        else page = target
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        Lab.set(intent.getStringExtra("lab"))
        debugPage(intent)
        val reason = intent.getStringExtra(HomeKeyService.EXTRA_REASON)
        val homePressed = intent.hasCategory(Intent.CATEGORY_HOME) ||
            reason == HomeKeyService.REASON_HOME_KEY || reason == HomeKeyService.REASON_HOME_HELD
        if (homePressed) {
            // Home always means "the start": whatever page is open closes, the focus returns to the first
            // dock app. (The setup guide stays: the user is in the middle of it.)
            if (page != Page.SETUP) page = null
            homePresses++
            // Held: the quick panel, over the Home.
            if (reason == HomeKeyService.REASON_HOME_HELD && page == null) openPanel(Page.QUICK)
        }
        // The service was just turned on for "Power Off": the control centre again, where the user was.
        if (reason == HomeKeyService.REASON_SETUP && reopenControl) { reopenControl = false; if (page == null) openPanel(Page.QUICK) }
        // Brought forward because the stock Home appeared (Back out of an app): everything stays where it was.
    }

    /** A glass panel over the Home: first the picture of the Home (the glass shows it, blurred), then the panel. */
    private fun openPanel(target: Page) {
        lifecycleScope.launch {
            backdrop = Glass.capture(this@HomeActivity)
            page = target
        }
    }

    /** [from] is where the app's tile is on screen (kept for the day the system lets a window grow out of it). */
    private fun open(entry: AppEntry, from: Rect? = null) {
        val app = application as KHomeApp
        // The Settings tile is KHome's own page; an input tile switches the TV to that input.
        if (entry.settings) { page = Page.SETTINGS; return }
        entry.input?.let { source -> if (TvInputs.open(this, source)) app.home.opened(entry.packageName); return }
        if (entry.promo) {
            // KIPTV is not on this TV: its page on Google Play, or where else to get it.
            if (!KiptvInstall.openStore(this)) page = Page.NO_STORE
            return
        }
        // The app comes forward as the Home lets go (res/anim): KHome's own way in and out, the same on every TV.
        val options = ActivityOptions.makeCustomAnimation(this, R.anim.app_open_enter, R.anim.app_open_exit).toBundle()
        // The TV's own TV app, opened from its launcher entry, goes back to the last source (the Philips' does: an
        // HDMI device, measured 29/11/2026); its tile is the aerial, so it opens on the TV channels, Android's own
        // "watch live TV" request. Not every TV app answers it: then its usual entry.
        if (entry.role == com.kiptv.home.apps.SystemApps.Role.TV) {
            val channels = Intent(Intent.ACTION_VIEW)
                .setDataAndType(android.media.tv.TvContract.Channels.CONTENT_URI, android.media.tv.TvContract.Channels.CONTENT_TYPE)
                .setPackage(entry.packageName)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            if (runCatching { startActivity(channels, options) }.isSuccess) { app.home.opened(entry.packageName); return }
        }
        try {
            startActivity(app.apps.launchIntent(entry), options)
            app.home.opened(entry.packageName)
        } catch (_: Exception) {
            // Removed or disabled a moment ago: nothing to open, the list catches up by itself.
        }
    }
}
