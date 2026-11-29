package com.kiptv.home

import kotlinx.coroutines.flow.MutableStateFlow
import com.kiptv.home.system.TvSource
import com.kiptv.home.apps.AppEntry
import com.kiptv.home.apps.AppsRepository
import com.kiptv.home.apps.KIPTV_PACKAGE
import com.kiptv.home.data.FolderData
import com.kiptv.home.data.Prefs
import com.kiptv.home.data.PrefsData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn

/** What the Home shows: the dock, and every other app below it. */
data class HomeState(
    val loaded: Boolean = false,
    val dock: List<AppEntry> = emptyList(),
    val others: List<AppEntry> = emptyList(),
    /** Apps the user hid: out of the Home, listed in the settings to bring back. */
    val hidden: List<AppEntry> = emptyList(),
    /** The apps opened last from KHome, latest first. */
    val recent: List<AppEntry> = emptyList(),
)

class HomeModel(apps: AppsRepository, private val prefs: Prefs) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    /** The TV's inputs, read when the Home comes on screen (TvInputs): only those put on the Home are shown. */
    private val inputs = MutableStateFlow<List<TvSource>>(emptyList())

    val state: StateFlow<HomeState> = combine(apps.installed, prefs.data, inputs) { installed, data, sources ->
        if (installed == null) HomeState() else arrange(installed.apps, data, installed.kiptv, sources, installed.logos)
    }.stateIn(scope, SharingStarted.Eagerly, HomeState())

    fun inputsChanged(sources: List<TvSource>) { inputs.value = sources }

    /** A name of the user's own for an app or an input; null or blank = its own name again. */
    fun rename(key: String, name: String?) = prefs.update { data ->
        val clean = name?.trim().orEmpty()
        data.copy(names = if (clean.isEmpty()) data.names - key else data.names + (key to clean.take(40)))
    }

    /** An input goes on the Home (at the end of the grid) or comes off it. */
    fun toggleInput(inputId: String) = prefs.update { data ->
        if (inputId in shownInputs(data, inputs.value)) takeInputOff(data, inputId)
        else data.copy(inputs = data.inputs + inputId, inputsOff = data.inputsOff - inputId)
    }

    /** Off the Home; a device the TV recognised is remembered as "not wanted", or it would come back by itself. */
    private fun takeInputOff(data: PrefsData, inputId: String): PrefsData {
        val key = INPUT_PREFIX + inputId
        val recognised = inputs.value.any { it.inputId == inputId && it.recognised }
        return data.copy(
            inputs = data.inputs - inputId,
            inputsOff = if (recognised) data.inputsOff + inputId else data.inputsOff,
            dock = data.dock?.minus(key),
            order = data.order - key,
            folders = data.folders.map { it.copy(apps = it.apps - key) },
        )
    }

    // region What the user changes. Every edit first writes down the dock as it is now: from the first
    // change on, the dock is the user's, no longer the default worked out from what is installed.

    fun addToDock(packageName: String) = prefs.update { data ->
        val dock = currentDock(data)
        if (packageName in dock || state.value.dock.size >= MAX_DOCK) data else data.copy(dock = dock + packageName)
    }

    fun removeFromDock(packageName: String) = prefs.update { data ->
        val dock = currentDock(data)
        if (packageName !in dock) data else data.copy(dock = dock - packageName)
    }

    fun hide(packageName: String) = prefs.update { data ->
        // The invitation to install KIPTV is not an app: sending it away hides IT, and KIPTV, once
        // installed, is neither hidden nor out of its place in the dock.
        if (state.value.dock.any { it.promo && it.packageName == packageName }) data.copy(promoHidden = true)
        // An input is not hidden: it comes off the Home (and is offered again in the inputs panel).
        else if (packageName.startsWith(INPUT_PREFIX)) takeInputOff(data, packageName.removePrefix(INPUT_PREFIX))
        else data.copy(hidden = data.hidden + packageName, dock = currentDock(data) - packageName).withoutInFolders(packageName)
    }

    // region Folders (Apple TV's). A folder takes the place of the app it was made from; an app moved into a
    // folder leaves its place; a folder left empty is gone.

    /** A new folder named [name] with [packageName] in it, where that app was. Its key ("folder:<id>"). */
    fun newFolder(packageName: String, name: String): String {
        val folder = FolderData(System.currentTimeMillis().toString(36), name, listOf(packageName))
        prefs.update { data ->
            val inside = data.withoutInFolders(packageName)
            val dock = currentDock(data)
            if (packageName in dock) inside.copy(dock = dock.map { if (it == packageName) folder.key else it }, folders = inside.folders + folder)
            else inside.copy(order = currentOrder(data).map { if (it == packageName) folder.key else it }, folders = inside.folders + folder)
        }
        return folder.key
    }

    /** [packageName] goes to the end of the folder [key], from wherever it was. */
    fun moveToFolder(packageName: String, key: String) = prefs.update { data ->
        val target = data.folders.firstOrNull { it.key == key } ?: return@update data
        if (packageName in target.apps) return@update data
        val out = data.withoutInFolders(packageName)
        out.copy(
            dock = currentDock(data) - packageName,
            order = currentOrder(data) - packageName,
            folders = out.folders.map { if (it.id == target.id) it.copy(apps = it.apps + packageName) else it },
        ).prunedFolders()
    }

    /** [packageName] leaves its folder and sits right after it, on the Home. */
    fun moveOutOfFolder(packageName: String) = prefs.update { data ->
        val from = data.folders.firstOrNull { packageName in it.apps } ?: return@update data
        val out = data.withoutInFolders(packageName)
        val dock = currentDock(data)
        if (from.key in dock && dock.size < MAX_DOCK) {
            out.copy(dock = dock.flatMap { if (it == from.key) listOf(it, packageName) else listOf(it) }).prunedFolders()
        } else {
            val order = currentOrder(data)
            out.copy(order = if (from.key in order) order.flatMap { if (it == from.key) listOf(it, packageName) else listOf(it) } else order + packageName).prunedFolders()
        }
    }

    fun renameFolder(key: String, name: String) = prefs.update { data ->
        val clean = name.trim()
        if (clean.isEmpty()) data else data.copy(folders = data.folders.map { if (it.key == key) it.copy(name = clean) else it })
    }

    /** The folder goes; its apps stay on the Home, where it was, in its order. */
    fun deleteFolder(key: String) = prefs.update { data ->
        val folder = data.folders.firstOrNull { it.key == key } ?: return@update data
        val dock = currentDock(data)
        val order = currentOrder(data)
        val apps = folder.apps
        data.copy(
            dock = dock - key,
            order = if (key in order) order.flatMap { if (it == key) apps else listOf(it) } else apps + order,
            folders = data.folders - folder,
        )
    }

    /** The order of the grid as it is shown now (apps and folders), written down. */
    private fun currentOrder(data: PrefsData): List<String> =
        data.order.takeIf { it.isNotEmpty() && state.value.others.all { e -> e.packageName in it } } ?: state.value.others.map { it.packageName }

    private fun PrefsData.withoutInFolders(packageName: String) =
        if (folders.none { packageName in it.apps }) this else copy(folders = folders.map { it.copy(apps = it.apps - packageName) })

    private fun PrefsData.prunedFolders(): PrefsData {
        val empty = folders.filter { it.apps.isEmpty() }.map { it.key }.toSet()
        return if (empty.isEmpty()) this else copy(folders = folders.filter { it.apps.isNotEmpty() }, dock = dock?.minus(empty), order = order - empty)
    }

    // endregion

    fun unhide(packageName: String) = prefs.update {
        it.copy(hidden = it.hidden - packageName, promoHidden = it.promoHidden && packageName != KIPTV_PACKAGE)
    }

    /** The order the user settled on in "Move": the whole dock and the whole grid, as shown. */
    fun setOrder(dock: List<String>, others: List<String>) = prefs.update { data ->
        // KIPTV keeps its place in the dock while it is not on screen (not installed and the invitation
        // sent away): it has it back the day it is installed.
        val unseen = KIPTV_PACKAGE !in dock && KIPTV_PACKAGE !in others && KIPTV_PACKAGE !in data.hidden
        data.copy(dock = if (unseen && KIPTV_PACKAGE in currentDock(data)) listOf(KIPTV_PACKAGE) + dock else dock, order = others)
    }

    /** An app was opened from KHome: it goes to the front of the recent ones. */
    fun opened(packageName: String) = prefs.update { data ->
        data.copy(recent = (listOf(packageName) + data.recent.filter { it != packageName }).take(MAX_RECENT))
    }

    /** The dock as a list to save. The first time, KIPTV is in it even when it is not on screen: see [setOrder]. */
    private fun currentDock(data: PrefsData): List<String> = data.dock
        ?: state.value.dock.map { it.packageName }.let { if (KIPTV_PACKAGE in it) it else listOf(KIPTV_PACKAGE) + it }

    // endregion

    companion object {
        /** The dock is the first row of the Home: as many apps as a row holds (Apple TV's own rule). */
        const val DOCK_SIZE = 6
        const val MAX_DOCK = 6
        const val MAX_RECENT = 8
        /** How many apps a folder's tile shows (3 x 3, Apple TV's). */
        const val FOLDER_PREVIEW = 9
        const val INPUT_PREFIX = "input:"

        /**
         * The inputs that are tiles of the Home: those the user put there, then every device the TV recognised
         * (by itself, unless the user took it off).
         */
        fun shownInputs(prefs: PrefsData, sources: List<TvSource>): List<String> =
            (prefs.inputs + sources.filter { it.recognised && it.inputId !in prefs.inputsOff }.map { it.inputId }).distinct()

        /** KIPTV first; then the apps most people open, when they are there. */
        private val DEFAULT_DOCK = listOf(
            KIPTV_PACKAGE,
            "com.google.android.youtube.tv",
            "com.netflix.ninja",
            "com.amazon.amazonvideo.livingroom",
            "com.disney.disneyplus",
            "com.spotify.tv.android",
        )

        /** The tile shown in KIPTV's place while KIPTV is not on the TV: OK opens its page on Google Play. */
        val KIPTV_PROMO = AppEntry(KIPTV_PACKAGE, activityName = "", label = "KIPTV", leanback = true, versionKey = "promo", promo = true)

        fun arrange(apps: List<AppEntry>, prefs: PrefsData, kiptvInstalled: Boolean = true, sources: List<TvSource> = emptyList(), logos: Long = 0): HomeState {
            // The inputs put on the Home, as tiles: in the same lists as the apps, after them by default.
            // The names the user gave (only in KHome): the tiles, menus and lists all show them. Their place in
            // the list follows the new name.
            fun named(e: AppEntry) = prefs.names[e.packageName]?.let { e.copy(label = it, renamed = true) } ?: e
            val inputTiles = shownInputs(prefs, sources).mapNotNull { id -> sources.firstOrNull { it.inputId == id } }.map { source ->
                val key = INPUT_PREFIX + source.inputId
                val name = prefs.names[key] ?: source.label
                // Its picture shows the device (worked out from the TV's name for it) and the name shown: its
                // official logo when the "KHome Loghi" add-on is there (drawn again when the add-on changes).
                val logo = if (logos > 0 && prefs.deviceLogos) com.kiptv.home.system.Devices.brand(source.label) else null
                val art = name + "|" + source.label + "|" + source.port.orEmpty() + (logo?.let { "|$it@$logos" } ?: "")
                AppEntry(key, "", name, leanback = true, versionKey = "in2-" + art.hashCode().toUInt().toString(36), input = source, renamed = key in prefs.names, logo = logo)
            }
            val shown = apps.filter { it.packageName !in prefs.hidden }.map(::named).sortedBy { it.label.lowercase() } + inputTiles
            val byApp = shown.associateBy { it.packageName }
            // Folders: those with at least one app still on the TV. Their apps are inside, not on the Home.
            val inFolders = HashSet<String>()
            val folders = prefs.folders.mapNotNull { f ->
                val inside = f.apps.mapNotNull { byApp[it] }
                if (inside.isEmpty()) return@mapNotNull null
                inside.forEach { inFolders += it.packageName }
                AppEntry(
                    packageName = f.key,
                    activityName = "",
                    label = f.name,
                    leanback = true,
                    // Its picture shows the first apps inside: drawn again when they change.
                    versionKey = inside.take(FOLDER_PREVIEW).joinToString("|") { "${it.packageName}-${it.versionKey}" }.hashCode().toUInt().toString(36),
                    folder = inside,
                )
            }
            val visible = shown.filter { it.packageName !in inFolders } + folders
            val byPackage = visible.associateBy { it.packageName }
            val promo = KIPTV_PROMO.takeIf { !kiptvInstalled && !prefs.promoHidden && KIPTV_PACKAGE !in byPackage }
            // The invitation sits where KIPTV would: where the user moved it, or first.
            val dock = (prefs.dock ?: defaultDock(visible)).mapNotNull { if (it == KIPTV_PACKAGE && promo != null) promo else byPackage[it] }
                .let { if (promo != null && promo !in it) listOf(promo) + it else it }
            val row = dock.take(MAX_DOCK)
            // A dock saved when it was longer: what no longer fits opens the grid, in the same order.
            val overflow = dock.drop(MAX_DOCK)
            val inDock = dock.mapTo(HashSet()) { it.packageName }
            val rank = prefs.order.withIndex().associate { it.value to it.index }
            // Stable: the apps the user placed keep their place, the rest follow by name (already sorted).
            // Settings, until the user moves it, opens the grid: right under the dock, where it is found.
            val others = overflow + visible.filter { it.packageName !in inDock }
                .sortedBy { rank[it.packageName] ?: if (it.settings) -1 else Int.MAX_VALUE }
            return HomeState(
                loaded = true,
                dock = row,
                others = others,
                hidden = apps.filter { it.packageName in prefs.hidden }.map(::named) +
                    listOfNotNull(KIPTV_PROMO.takeIf { !kiptvInstalled && prefs.promoHidden }),
                recent = prefs.recent.mapNotNull { byApp[it] },
            )
        }

        private fun defaultDock(apps: List<AppEntry>): List<String> {
            val installed = apps.mapTo(LinkedHashSet()) { it.packageName }
            val picked = DEFAULT_DOCK.filter { it in installed }.toMutableList()
            // Fill the row with TV apps, so a new Home is never a row of one.
            for (app in apps) {
                if (picked.size >= DOCK_SIZE) break
                if (app.leanback && !app.settings && !app.isFolder && !app.isInput && app.packageName !in picked && !app.packageName.startsWith("com.android.")) picked += app.packageName
            }
            return picked
        }
    }
}
