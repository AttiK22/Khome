package com.kiptv.home.ui

import android.content.Context
import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.imageResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.kiptv.home.design.Look
import com.kiptv.home.BuildConfig
import com.kiptv.home.R
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.design.KhButton
import com.kiptv.home.design.KhPage
import com.kiptv.home.design.KhRow
import com.kiptv.home.design.KhRowsHeader
import com.kiptv.home.design.KhSplitPage
import com.kiptv.home.design.KhText
import com.kiptv.home.design.KhType
import com.kiptv.home.design.LocalKhColors
import com.kiptv.home.system.HomeKeyService
import com.kiptv.home.system.HomeMode
import com.kiptv.home.system.HomeStatus
import com.kiptv.home.system.RecentApps

private enum class SettingsPage { MAIN, HOME, HIDDEN, RECENTS, EXPERT, SCREENSAVER, BOOT, LOGOS }

/** Where the "KHome Loghi" add-on is downloaded from (DeviceLogos): the site page is made at KHome's launch. */
private const val LOGOS_ADDRESS = "kiptv.app/khome-logos"

/**
 * KHome's own settings, laid out like Apple TV's: on one half what the page is about, on the other
 * the list. Each list is its own page; Back goes up one.
 */
@Composable
fun SettingsScreen(
    mode: HomeMode,
    hidden: List<AppEntry>,
    look: Look,
    background: String,
    onLook: (Look) -> Unit,
    /** "focused" (Apple TV's: only under the focused app) or "always". */
    labels: String,
    onLabels: (String) -> Unit,
    /** The app opened when the TV is switched on; null = the Home. */
    bootApp: String?,
    /** The apps it can be, by name. */
    apps: List<AppEntry>,
    onBootApp: (String?) -> Unit,
    onBackground: (String) -> Unit,
    /** The TV has inputs: the devices' logos are worth a row. */
    hasInputs: Boolean = false,
    /** The "KHome Loghi" add-on is installed (and ours): the row turns the logos on and off. */
    logosInstalled: Boolean = false,
    deviceLogos: Boolean = true,
    onDeviceLogos: (Boolean) -> Unit = {},
    /** The site APK's own updates (null in the Play app and the development builds: no row). */
    updates: com.kiptv.home.update.UpdateManager? = null,
    /** A newer version was found: its notice, over the Home. */
    onOpenUpdate: () -> Unit = {},
    onUnhide: (String) -> Unit,
    onMakeHome: () -> Unit,
    /** "Go back to the original Home" was chosen: the service going off is wanted, not a loss to report. */
    onRestoring: () -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    var page by remember { mutableStateOf(SettingsPage.MAIN) }
    val back = { page = SettingsPage.MAIN }

    // "Recent apps": from the whole TV (usage access given) or only the ones opened from KHome.
    val usageSettings = remember { RecentApps.settingsIntent(context) }
    var usageAllowed by remember { mutableStateOf(RecentApps.isAllowed(context)) }
    val owner = LocalLifecycleOwner.current
    DisposableEffect(owner) {
        // Back from the system's screen: what the user chose there shows at once.
        val observer = LifecycleEventObserver { _, event -> if (event == Lifecycle.Event.ON_RESUME) usageAllowed = RecentApps.isAllowed(context) }
        owner.lifecycle.addObserver(observer)
        onDispose { owner.lifecycle.removeObserver(observer) }
    }

    // Is KHome's screensaver the TV's? Read from the TV's setting when it lets us (null when it does not).
    val screensaverValue = remember(page) {
        runCatching {
            android.provider.Settings.Secure.getString(context.contentResolver, "screensaver_components")
                ?.contains(context.packageName + "/")
        }.getOrNull()
    }

    val homeStatus = stringResource(
        when (mode) {
            HomeMode.SYSTEM -> R.string.settings_home_is_system
            HomeMode.SERVICE -> R.string.settings_home_is_service
            HomeMode.NONE -> R.string.settings_home_is_none
        },
    )

    when (page) {
        SettingsPage.MAIN -> KhSplitPage(
            // The one Settings of the Home (Apple TV's): KHome's, and the TV's first of all.
            title = stringResource(R.string.settings_tile),
            onDismiss = onDismiss,
            caption = homeStatus + "\n" + stringResource(R.string.settings_version, BuildConfig.VERSION_NAME),
            art = { Wordmark() },
        ) { first ->
            KhRow(stringResource(R.string.settings_tv), chevron = true, modifier = Modifier.focusRequester(first), onClick = { openTvSettings(context) })
            KhRow(stringResource(R.string.settings_home_section), chevron = true, onClick = { page = SettingsPage.HOME })
            if (updates != null) {
                // The site APK: its version, and a new one when there is one (KIPTV's APKs have the same row).
                val latest by updates.latest.collectAsState()
                val checking by updates.checking.collectAsState()
                val checked by updates.checked.collectAsState()
                KhRow(
                    stringResource(R.string.update_row),
                    value = when {
                        checking -> stringResource(R.string.update_checking)
                        latest != null -> stringResource(R.string.update_status_available, latest!!.versionName)
                        checked -> stringResource(R.string.update_up_to_date)
                        else -> stringResource(R.string.update_check_now)
                    },
                    onClick = { if (latest != null) onOpenUpdate() else updates.checkNow() },
                )
            }
            KhRowsHeader(stringResource(R.string.appearance_title))
            // Two looks: OK goes to the other one, and the Home behind takes it at once.
            KhRow(stringResource(R.string.theme_title), value = stringResource(if (look == Look.PAPER) R.string.theme_paper else R.string.theme_glass), onClick = { onLook(if (look == Look.PAPER) Look.GLASS else Look.PAPER) })
            // Three choices: OK goes to the next one, and the Home behind takes it at once.
            KhRow(stringResource(R.string.appearance_background), value = stringResource(backgroundNameRes(background)), onClick = { onBackground(nextBackground(background)) })
            KhRow(
                stringResource(R.string.labels_title),
                value = stringResource(if (labels == "always") R.string.labels_always else R.string.labels_focused),
                onClick = { onLabels(if (labels == "always") "focused" else "always") },
            )
            // The official logos of PlayStation, Xbox, Fire TV… on the inputs: on and off with the add-on, else
            // where to get it (DeviceLogos: they are never inside KHome itself).
            if (hasInputs) KhRow(
                stringResource(R.string.logos_title),
                value = stringResource(if (!logosInstalled) R.string.logos_add else if (deviceLogos) R.string.common_on else R.string.common_off),
                chevron = !logosInstalled,
                onClick = { if (logosInstalled) onDeviceLogos(!deviceLogos) else page = SettingsPage.LOGOS },
            )
            KhRowsHeader(stringResource(R.string.settings_apps_section))
            KhRow(
                stringResource(R.string.boot_title),
                value = apps.firstOrNull { it.packageName == bootApp }?.label ?: stringResource(R.string.boot_home),
                chevron = true,
                onClick = { page = SettingsPage.BOOT },
            )
            KhRow(stringResource(R.string.settings_hidden_title), value = hidden.size.toString(), chevron = true, onClick = { page = SettingsPage.HIDDEN })
            if (usageSettings != null) {
                KhRow(
                    stringResource(R.string.quick_recent),
                    value = stringResource(if (usageAllowed) R.string.recents_value_all else R.string.recents_value_khome),
                    chevron = !usageAllowed,
                    // Given already: the same system screen is where it is taken back.
                    onClick = { if (usageAllowed) runCatching { context.startActivity(usageSettings) } else page = SettingsPage.RECENTS },
                )
            }
            KhRow(
                stringResource(R.string.screensaver_title),
                value = screensaverValue?.let { stringResource(if (it) R.string.screensaver_value_khome else R.string.screensaver_value_tv) },
                chevron = true,
                onClick = { page = SettingsPage.SCREENSAVER },
            )
        }
        SettingsPage.SCREENSAVER -> TextPage(
            title = stringResource(R.string.screensaver_title),
            onDismiss = back,
            body = { Paragraph(stringResource(R.string.screensaver_text)) },
        ) { first ->
            KhButton(stringResource(R.string.screensaver_preview), modifier = Modifier.focusRequester(first), onClick = {
                runCatching { context.startActivity(android.content.Intent(context, com.kiptv.home.system.ScreensaverPreview::class.java)) }
            })
            KhButton(stringResource(R.string.settings_tv), onClick = { openTvSettings(context) })
        }

        SettingsPage.HOME -> KhSplitPage(
            title = stringResource(R.string.settings_home_section),
            onDismiss = back,
            caption = if (mode == HomeMode.SYSTEM) homeStatus + "\n" + stringResource(R.string.settings_restore_system_hint) else homeStatus,
            art = { Wordmark() },
        ) { first ->
            if (mode == HomeMode.NONE) {
                KhRow(stringResource(R.string.settings_make_home), chevron = true, modifier = Modifier.focusRequester(first), onClick = onMakeHome)
            } else {
                KhRow(stringResource(R.string.settings_restore_home), modifier = Modifier.focusRequester(first), onClick = {
                    onRestoring()
                    restoreOriginalHome(context, mode)
                    onDismiss()
                })
            }
            if (mode != HomeMode.SYSTEM) KhRow(stringResource(R.string.expert_button), chevron = true, onClick = { page = SettingsPage.EXPERT })
        }

        SettingsPage.BOOT -> KhSplitPage(
            title = stringResource(R.string.boot_title),
            onDismiss = back,
            caption = stringResource(R.string.boot_text),
            art = { Wordmark() },
        ) { first ->
            // Projectivy's "start into an app": for a TV that is used for one thing (KIPTV, a box on HDMI).
            KhRow(
                stringResource(R.string.boot_home),
                selected = bootApp == null,
                modifier = if (bootApp == null || apps.none { it.packageName == bootApp }) Modifier.focusRequester(first) else Modifier,
                onClick = { onBootApp(null); back() },
            )
            apps.forEach { app ->
                key(app.packageName) {
                    KhRow(
                        app.label,
                        selected = app.packageName == bootApp,
                        modifier = if (app.packageName == bootApp) Modifier.focusRequester(first) else Modifier,
                        onClick = { onBootApp(app.packageName); back() },
                    )
                }
            }
        }

        SettingsPage.HIDDEN -> KhSplitPage(
            title = stringResource(R.string.settings_hidden_title),
            onDismiss = back,
            caption = if (hidden.isEmpty()) stringResource(R.string.settings_hidden_empty) else null,
            art = { Wordmark() },
            // One press brings one back: the list gets shorter and the first row takes the focus again.
            focusKey = hidden.size,
        ) { first ->
            if (hidden.isEmpty()) {
                KhRow(stringResource(R.string.common_close), modifier = Modifier.focusRequester(first), onClick = back)
            } else {
                hidden.forEachIndexed { index, app ->
                    key(app.packageName) {
                        KhRow(
                            stringResource(R.string.settings_hidden_show, app.label),
                            modifier = if (index == 0) Modifier.focusRequester(first) else Modifier,
                            onClick = { onUnhide(app.packageName) },
                        )
                    }
                }
            }
        }

        SettingsPage.RECENTS -> TextPage(
            title = stringResource(R.string.quick_recent),
            onDismiss = back,
            body = { Paragraph(stringResource(R.string.recents_allow_text)) },
        ) { first ->
            KhButton(stringResource(R.string.notifications_allow_button), modifier = Modifier.focusRequester(first), onClick = {
                back()
                usageSettings?.let { runCatching { context.startActivity(it) } }
            })
            KhButton(stringResource(R.string.common_cancel), onClick = back)
        }

        SettingsPage.EXPERT -> ExpertPage(onDismiss = { page = SettingsPage.HOME })

        SettingsPage.LOGOS -> TextPage(
            title = stringResource(R.string.logos_title),
            onDismiss = back,
            body = { Paragraph(stringResource(R.string.logos_text, LOGOS_ADDRESS)) },
        ) { first ->
            KhButton(stringResource(R.string.common_close), modifier = Modifier.focusRequester(first), onClick = back)
        }
    }
}

/** "Khome", the wordmark of its banner (scripts/make_brand_assets.py): what the settings pages are about. */
@Composable
private fun Wordmark() {
    val context = LocalContext.current
    val mark = remember { ImageBitmap.imageResource(context.resources, R.drawable.khome_wordmark) }
    Image(mark, contentDescription = null, modifier = Modifier.width(176.dp))
}

/** A page of words with its buttons under them, centred. */
@Composable
private fun TextPage(
    title: String,
    onDismiss: () -> Unit,
    body: @Composable () -> Unit,
    buttons: @Composable (first: FocusRequester) -> Unit,
) {
    KhPage(onDismiss = onDismiss) {
        val first = remember { FocusRequester() }
        LaunchedEffect(Unit) {
            repeat(30) {
                withFrameNanos { }
                if (runCatching { first.requestFocus() }.getOrDefault(false)) return@LaunchedEffect
            }
        }
        KhText(title, KhType.pageTitle, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        body()
        Spacer(Modifier.height(26.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) { buttons(first) }
    }
}

@Composable
private fun Paragraph(text: String, dim: Boolean = false) {
    KhText(
        text,
        KhType.paragraph,
        Modifier.widthIn(max = 620.dp),
        color = if (dim) LocalKhColors.current.textDim else LocalKhColors.current.text,
        maxLines = 14,
        textAlign = TextAlign.Center,
    )
}

private val BACKGROUNDS = listOf("dynamic", "plain", "black")

private fun nextBackground(current: String): String = BACKGROUNDS[(BACKGROUNDS.indexOf(current).coerceAtLeast(0) + 1) % BACKGROUNDS.size]

private fun backgroundNameRes(id: String): Int = when (id) {
    "plain" -> R.string.appearance_background_plain
    "black" -> R.string.appearance_background_black
    else -> R.string.appearance_background_dynamic
}


/**
 * The road without the service, for people with a computer: said plainly, with its trap, and with the
 * exact commands for THIS TV (the packages come from what is installed here). KHome never does it itself.
 */
@Composable
private fun ExpertPage(onDismiss: () -> Unit) {
    val context = LocalContext.current
    val packages = remember { HomeStatus.outrankingHomes(context) }
    TextPage(
        title = stringResource(R.string.expert_title),
        onDismiss = onDismiss,
        body = {
            Paragraph(stringResource(R.string.expert_text))
            Spacer(Modifier.height(16.dp))
            if (packages.isEmpty()) {
                Paragraph(stringResource(R.string.expert_none), dim = true)
            } else {
                KhText(stringResource(R.string.expert_disable), KhType.body, color = LocalKhColors.current.textDim)
                packages.forEach { KhText("adb shell pm disable-user --user 0 $it", KhType.code) }
                Spacer(Modifier.height(10.dp))
                KhText(stringResource(R.string.expert_enable), KhType.body, color = LocalKhColors.current.textDim)
                packages.forEach { KhText("adb shell pm enable $it", KhType.code) }
            }
        },
    ) { first ->
        KhButton(stringResource(R.string.common_close), modifier = Modifier.focusRequester(first), onClick = onDismiss)
    }
}

/**
 * "Go back to the original Home", one step:
 *  - service mode: the service switches itself off and the original Home is shown — done;
 *  - system mode: only the system can hand the Home button to another app, so its screen is opened.
 */
fun restoreOriginalHome(context: Context, mode: HomeMode) {
    val flags = Intent.FLAG_ACTIVITY_NEW_TASK
    when (mode) {
        HomeMode.SERVICE -> {
            HomeKeyService.allowStockHome()
            val original = HomeStatus.originalHome(context)
            if (!HomeKeyService.turnOff()) openAccessibilitySettings(context)
            else if (original != null) runCatching {
                context.startActivity(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME).setComponent(original).addFlags(flags))
            }
        }
        HomeMode.SYSTEM -> runCatching { context.startActivity(Intent(Settings.ACTION_HOME_SETTINGS).addFlags(flags)) }
            .onFailure { openTvSettings(context) }
        HomeMode.NONE -> Unit
    }
}

fun openTvSettings(context: Context) {
    runCatching { context.startActivity(Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) }
}
