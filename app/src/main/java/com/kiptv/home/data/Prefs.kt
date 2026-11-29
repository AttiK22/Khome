package com.kiptv.home.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.util.concurrent.Executors

/**
 * A folder of the Home (Apple TV's): its apps in order. It sits in the dock or the grid as "folder:<id>"
 * ([key]), in the same lists as the apps.
 */
data class FolderData(val id: String, val name: String, val apps: List<String>) {
    val key: String get() = FOLDER_PREFIX + id

    companion object {
        const val FOLDER_PREFIX = "folder:"
    }
}

/** Everything the user chose. Small on purpose: one JSON file, no database. */
data class PrefsData(
    /** Packages in the dock, in order. Null = never touched: the default dock is worked out from what is installed. */
    val dock: List<String>? = null,
    /** The user's order of the other apps; apps not listed come after, by name. */
    val order: List<String> = emptyList(),
    val hidden: Set<String> = emptySet(),
    /** A KIPThemeColor id. */
    val theme: String = "red",
    /** "dynamic" (a little of the focused app's colours), "plain" (the look's own page) or "black". */
    val background: String = "dynamic",
    /** The look: "glass" (Apple TV's, the default) or "paper" (Google's). See design/Look.kt. */
    val look: String = "glass",
    /** The names of the apps in the grid: "focused" (only the focused one, Apple TV's) or "always". */
    val labels: String = "focused",
    /** The app opened when the TV is switched on (or started); null = the Home. */
    val bootApp: String? = null,
    /** The "make KHome your Home" guide was shown once: after that it is only offered from the settings. */
    val setupSeen: Boolean = false,
    /** KHome was the Home through its service the last time it looked: if the service is found off, it says so once. */
    val homeByService: Boolean = false,
    /** The apps opened from KHome, latest first: the "recent apps" of the quick panel. */
    val recent: List<String> = emptyList(),
    /** The user sent away the "Install KIPTV" tile (it can be brought back from the hidden apps). */
    val promoHidden: Boolean = false,
    val folders: List<FolderData> = emptyList(),
    /** The TV inputs put on the Home (their ids), each a tile like an app. */
    val inputs: List<String> = emptyList(),
    /** Devices the TV recognised that the user took off the Home: they do not come back by themselves. */
    val inputsOff: Set<String> = emptySet(),
    /** Names the user gave to apps and inputs on the Home (by package, or "input:<id>"). Only in KHome. */
    val names: Map<String, String> = emptyMap(),
    /** The devices' official logos, when the "KHome Loghi" add-on is installed (DeviceLogos). */
    val deviceLogos: Boolean = true,
)

class Prefs(context: Context) {
    private val file = File(context.filesDir, "prefs.json")
    private val writer = Executors.newSingleThreadExecutor()
    private val state = MutableStateFlow(read())
    val data: StateFlow<PrefsData> = state

    fun update(change: (PrefsData) -> PrefsData) {
        val next = change(state.value)
        if (next == state.value) return
        state.value = next
        writer.execute { write(next) }
    }

    private fun read(): PrefsData = try {
        if (!file.exists()) PrefsData() else JSONObject(file.readText()).let { o ->
            PrefsData(
                dock = o.optJSONArray("dock")?.strings(),
                order = o.optJSONArray("order")?.strings().orEmpty(),
                hidden = o.optJSONArray("hidden")?.strings().orEmpty().toSet(),
                theme = o.optString("theme", "red"),
                // The look of 27/11/2026 (Apple-TV style) is made for "dynamic": files written before it start there, once.
                background = if (o.optInt("look", 1) < LOOK) "dynamic" else o.optString("background", "dynamic").let { if (it == "theme") "plain" else it },
                look = o.optString("appLook", "glass"),
                labels = o.optString("labels", "focused"),
                bootApp = o.optString("bootApp").takeIf { it.isNotEmpty() },
                setupSeen = o.optBoolean("setupSeen", false),
                homeByService = o.optBoolean("homeByService", false),
                recent = o.optJSONArray("recent")?.strings().orEmpty(),
                promoHidden = o.optBoolean("promoHidden", false),
                folders = o.optJSONArray("folders")?.let { list ->
                    List(list.length()) { list.optJSONObject(it) }.mapNotNull { f ->
                        f ?: return@mapNotNull null
                        val id = f.optString("id").takeIf { it.isNotEmpty() } ?: return@mapNotNull null
                        FolderData(id, f.optString("name"), f.optJSONArray("apps")?.strings().orEmpty())
                    }
                }.orEmpty(),
                inputs = o.optJSONArray("inputs")?.strings().orEmpty(),
                inputsOff = o.optJSONArray("inputsOff")?.strings().orEmpty().toSet(),
                names = o.optJSONObject("names")?.let { n -> n.keys().asSequence().associateWith { n.optString(it) }.filterValues { it.isNotBlank() } }.orEmpty(),
                deviceLogos = o.optBoolean("deviceLogos", true),
            )
        }
    } catch (_: Exception) {
        // A damaged file must never keep the Home from starting: back to the defaults.
        PrefsData()
    }

    private fun write(data: PrefsData) {
        try {
            val o = JSONObject()
            data.dock?.let { o.put("dock", JSONArray(it)) }
            o.put("order", JSONArray(data.order))
            o.put("hidden", JSONArray(data.hidden.toList()))
            o.put("theme", data.theme)
            o.put("background", data.background)
            o.put("appLook", data.look)
            o.put("labels", data.labels)
            data.bootApp?.let { o.put("bootApp", it) }
            o.put("look", LOOK)
            o.put("setupSeen", data.setupSeen)
            o.put("homeByService", data.homeByService)
            o.put("recent", JSONArray(data.recent))
            o.put("promoHidden", data.promoHidden)
            o.put("inputs", JSONArray(data.inputs))
            o.put("inputsOff", JSONArray(data.inputsOff.toList()))
            o.put("names", JSONObject(data.names as Map<*, *>))
            o.put("deviceLogos", data.deviceLogos)
            o.put("folders", JSONArray(data.folders.map { f -> JSONObject().put("id", f.id).put("name", f.name).put("apps", JSONArray(f.apps)) }))
            // Written beside and renamed: a power cut mid-write leaves the old file, not half of the new one.
            val tmp = File(file.parentFile, file.name + ".tmp")
            tmp.writeText(o.toString())
            if (!tmp.renameTo(file)) { file.delete(); tmp.renameTo(file) }
        } catch (_: Exception) {
        }
    }

    private companion object {
        const val LOOK = 2
    }

    private fun JSONArray.strings(): List<String> = List(length()) { optString(it) }.filter { it.isNotEmpty() }
}
