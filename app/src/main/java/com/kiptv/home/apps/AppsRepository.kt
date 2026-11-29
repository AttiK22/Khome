package com.kiptv.home.apps

import com.kiptv.home.R
import com.kiptv.home.HomeActivity
import android.provider.Settings
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/** KIPTV on a TV, from Google Play or from its APK: one package either way. */
const val KIPTV_PACKAGE = "com.kiptv.tv"

/** Changes when the drawing of the Settings tile changes: its cached picture is drawn again. */
private const val SETTINGS_ART_VERSION = "settings-2"

/** Raised when [SystemArt] draws its tiles differently: they are drawn again. */
private const val SYSTEM_ART_VERSION = "s2"

/** One launchable app. */
data class AppEntry(
    val packageName: String,
    val activityName: String,
    val label: String,
    /** Has a TV entry point (and usually a 16:9 banner); false = an app made for phones, installed by hand. */
    val leanback: Boolean,
    /** Changes when the app is updated: the cached banner is redrawn. */
    val versionKey: String,
    /** Not an app on this TV: the invitation to install KIPTV, shown in its place in the dock. */
    val promo: Boolean = false,
    /**
     * The one "Settings" of the Home (Apple TV's grey tile): KHome's own settings, with the TV's at their top.
     * It takes the place of the TV's settings app, which is not listed (one gear, not two).
     */
    val settings: Boolean = false,
    /** A folder of the Home (Apple TV's): its apps, in order. Its [packageName] is "folder:<id>", its [label] its name. */
    val folder: List<AppEntry>? = null,
    /** A TV input put on the Home (an HDMI port, the tuner): OK switches to it. Its [packageName] is "input:<id>". */
    val input: com.kiptv.home.system.TvSource? = null,
    /** An input whose tile shows its device's official logo, from the "KHome Loghi" add-on (DeviceLogos): its brand. */
    val logo: String? = null,
    /** The user gave it a name of their own on the Home ([label] is that name). */
    val renamed: Boolean = false,
    /** One of the TV's own apps with a job any TV has (the aerial, photos…): the Home draws its tile ([SystemArt]). */
    val role: SystemApps.Role? = null,
) {
    val isFolder: Boolean get() = folder != null
    val isInput: Boolean get() = input != null

    val component: ComponentName get() = ComponentName(packageName, activityName)
}

/**
 * What is on the TV, read in one go: the two facts always change together (KIPTV being installed turns
 * its invitation into its tile — told apart for an instant, the tile would vanish and take the focus with it).
 */
class Installed(
    val apps: List<AppEntry>,
    /**
     * KIPTV is on this TV — asked of the system by package, so it holds however it was installed (Play,
     * the APK from kiptv.app) and even if it shows no tile.
     */
    val kiptv: Boolean,
    /** The "KHome Loghi" add-on's version when it is installed (and ours), else 0: see DeviceLogos. */
    val logos: Long = 0,
)

/**
 * The apps a person can open: every TV app, plus the phone apps that have no TV entry point
 * (installed by hand). Read once, then again only when the system says a package changed —
 * the receiver lives with the process, there is no polling.
 */
class AppsRepository(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val reloads = Channel<Unit>(Channel.CONFLATED)
    private val state = MutableStateFlow<Installed?>(null)

    /** Null until the first read finishes. */
    val installed: StateFlow<Installed?> = state

    fun start() {
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        val receiver = object : BroadcastReceiver() {
            override fun onReceive(c: Context, intent: Intent) { reloads.trySend(Unit) }
        }
        if (Build.VERSION.SDK_INT >= 33) {
            context.registerReceiver(receiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            context.registerReceiver(receiver, filter)
        }
        scope.launch {
            for (unused in reloads) {
                // Only "the system says it is not there" counts as missing: never an invitation to install what may be there.
                val kiptv = runCatching { context.packageManager.getPackageInfo(KIPTV_PACKAGE, 0); true }
                    .getOrElse { it !is PackageManager.NameNotFoundException }
                state.value = Installed(
                    runCatching { query() }.getOrElse { state.value?.apps ?: emptyList() },
                    kiptv,
                    logos = com.kiptv.home.system.DeviceLogos.version(context),
                )
            }
        }
        reloads.trySend(Unit)
    }

    /** Read the apps again (development builds: after `--es fakeSystem` changed which apps count as the TV's). */
    fun reload() { reloads.trySend(Unit) }

    fun launchIntent(entry: AppEntry): Intent =
        Intent(Intent.ACTION_MAIN)
            .addCategory(if (entry.leanback) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER)
            .setComponent(entry.component)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)

    private fun query(): List<AppEntry> {
        val pm = context.packageManager
        val own = context.packageName
        // The TV's own settings app: reached from KHome's Settings (its first row) and from the control centre.
        val tvSettings = runCatching { pm.resolveActivity(Intent(Settings.ACTION_SETTINGS), 0)?.activityInfo?.packageName }.getOrNull()
        val roles = runCatching { SystemApps.roles(pm) }.getOrDefault(emptyMap())
        val byPackage = LinkedHashMap<String, AppEntry>()
        byPackage[own] = AppEntry(
            packageName = own,
            activityName = HomeActivity::class.java.name,
            label = context.getString(R.string.settings_tile),
            leanback = true,
            versionKey = SETTINGS_ART_VERSION,
            settings = true,
        )
        fun add(info: ResolveInfo, leanback: Boolean) {
            val activity = info.activityInfo ?: return
            val pkg = activity.packageName
            if (pkg == own || pkg == tvSettings || byPackage.containsKey(pkg)) return
            val role = roles[pkg]
            // A system app with no TV entry point is a maker's helper the TV's own Home never shows: on the Philips
            // "LiveTV" (MediaTek's Netflix-button launcher: it opens Netflix), its terms of use, a disclaimer. The TV's
            // apps that matter have a TV entry, or a job we recognise (files, browser…). Phone apps installed by hand stay.
            if (!leanback && role == null && isSystem(activity.applicationInfo)) return
            byPackage[pkg] = AppEntry(
                packageName = pkg,
                activityName = activity.name,
                label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg },
                leanback = leanback,
                // Our drawing of a system app changes with KHome, not with the app: its version is in the key.
                versionKey = versionKey(pm, pkg) + (role?.let { "-${it.id}-$SYSTEM_ART_VERSION" } ?: ""),
                role = role,
            )
        }
        // TV entry points first: an app with both keeps its TV one.
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER), 0)
            .forEach { add(it, leanback = true) }
        pm.queryIntentActivities(Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
            .forEach { add(it, leanback = false) }
        return byPackage.values.sortedBy { it.label.lowercase() }
    }

    private fun isSystem(info: android.content.pm.ApplicationInfo?): Boolean =
        info != null && info.flags and (android.content.pm.ApplicationInfo.FLAG_SYSTEM or android.content.pm.ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0

    private fun versionKey(pm: PackageManager, pkg: String): String = try {
        val info = pm.getPackageInfo(pkg, 0)
        val code = if (Build.VERSION.SDK_INT >= 28) info.longVersionCode else @Suppress("DEPRECATION") info.versionCode.toLong()
        "$code-${info.lastUpdateTime}"
    } catch (_: Exception) {
        "0"
    }
}
