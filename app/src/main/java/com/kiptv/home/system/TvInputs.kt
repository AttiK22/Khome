package com.kiptv.home.system

import android.content.Context
import android.content.Intent
import android.media.tv.TvContract
import android.media.tv.TvInputInfo
import android.media.tv.TvInputManager

/** One source the TV can show: an HDMI port (named after what is plugged in, when the TV knows), the tuner… */
data class TvSource(
    val inputId: String,
    val label: String,
    /** Something is plugged in and answering. */
    val connected: Boolean,
    val passthrough: Boolean,
    /** A device the TV recognised (it told the TV its name over HDMI-CEC): it shows on the Home by itself. */
    val recognised: Boolean = false,
    /** The port it is plugged into, by the TV's own name for it ("HDMI 1"): the badge in the tile's corner. Null for the tuner. */
    val port: String? = null,
)

/**
 * The TV's inputs, read from the system when the inputs panel opens (no permission needed, nothing kept).
 * A box or a stick has none: the Home then does not show the inputs button at all.
 */
object TvInputs {
    /** Development builds only: made-up inputs, to try the device tiles on an emulator (it has no HDMI). */
    @Volatile var labFake: List<TvSource> = emptyList()

    fun list(context: Context): List<TvSource> = real(context) + labFake

    private fun real(context: Context): List<TvSource> {
        val manager = context.getSystemService(Context.TV_INPUT_SERVICE) as? TvInputManager ?: return emptyList()
        val all = try { manager.tvInputList } catch (_: Exception) { return emptyList() }
        // A device that talks to the TV over HDMI (a console, a stick) is listed as a child of its port,
        // with its own name: the port is shown once, under the device's name.
        val children = all.filter { it.parentId != null }.groupBy { it.parentId }
        val sources = ArrayList<TvSource>()
        // Antenna, cable, satellite: one entry (the TV's own "live TV" opens on the last channel). The TV's
        // real tuner if it has one — it lives in the same package as the HDMI ports — rather than an app's
        // streaming channels that also present themselves as a tuner.
        val hardware = all.firstOrNull { it.isPassthroughInput }?.serviceInfo?.packageName
        val tuners = all.filter { it.parentId == null && !it.isPassthroughInput && it.type == TvInputInfo.TYPE_TUNER && !it.isHidden(context) }
        (tuners.firstOrNull { it.serviceInfo?.packageName == hardware } ?: tuners.firstOrNull())?.let {
            sources += TvSource(it.id, it.name(context), connected = true, passthrough = false)
        }
        for (input in all) {
            if (input.parentId != null || input.isHidden(context)) continue
            if (input.isPassthroughInput) {
                val device = children[input.id]?.firstOrNull { !it.isHidden(context) }
                val state = runCatching { manager.getInputState((device ?: input).id) }.getOrDefault(TvInputManager.INPUT_STATE_DISCONNECTED)
                sources += TvSource(
                    inputId = (device ?: input).id,
                    label = (device ?: input).name(context),
                    connected = state != TvInputManager.INPUT_STATE_DISCONNECTED,
                    passthrough = true,
                    recognised = device != null,
                    port = input.portName(context),
                )
            }
        }
        // What is plugged in first, then by name.
        return sources.sortedWith(compareByDescending<TvSource> { it.connected }.thenBy { it.label.lowercase() })
    }

    fun open(context: Context, source: TvSource): Boolean = try {
        val uri = if (source.passthrough) TvContract.buildChannelUriForPassthroughInput(source.inputId) else TvContract.Channels.CONTENT_URI
        context.startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        true
    } catch (_: Exception) {
        false
    }

    /**
     * The TV's name for it: the one the user gave in the TV's own settings when there is one, else the one the
     * device sent over HDMI-CEC (made whole when CEC cut it, see Devices), else the port's.
     */
    /** The port's own name ("HDMI 1"), not one the user gave it: it says where the device is plugged in. */
    private fun TvInputInfo.portName(context: Context): String? =
        runCatching { loadLabel(context)?.toString()?.trim() }.getOrNull()?.takeIf { it.isNotEmpty() }

    private fun TvInputInfo.name(context: Context): String {
        loadCustomLabel(context)?.toString()?.trim()?.takeIf { it.isNotEmpty() }?.let { return it }
        return Devices.clean(loadLabel(context)?.toString().orEmpty()).ifEmpty { id }
    }
}
