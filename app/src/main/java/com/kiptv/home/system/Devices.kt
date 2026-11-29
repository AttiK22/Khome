package com.kiptv.home.system

import com.kiptv.designsystem.icon.KipGlyph
import com.kiptv.home.design.KhGlyphs

/**
 * What is plugged into a TV input, worked out from the name the TV gives it.
 *
 * The name comes from the device itself: over HDMI-CEC a console, a box or a stick tells the TV what it is
 * called ("PlayStation 5", "Apple TV"), at most 14 characters ("Amazon Fire T" on the Philips, measured 27/11).
 * The TV lists it as an input with that name; KHome only reads it. From the name: a cleaner name when the
 * device's own was cut, the kind of device (its drawing on the tile) and a dark tone for the tile.
 *
 * No brand's logo is drawn, on purpose: logos are their owners' (Play rejects apps that use them), and a
 * drawing of the kind of device with its name says the same.
 */
object Devices {
    enum class Kind(val glyph: KipGlyph) {
        CONSOLE(KhGlyphs.Gamepad),
        BOX(KhGlyphs.Box),
        STICK(KhGlyphs.Stick),
        DECODER(KhGlyphs.Decoder),
        DISC(KhGlyphs.Disc),
        COMPUTER(KhGlyphs.Monitor),
        AUDIO(KhGlyphs.Speaker),
        /** A port with nothing recognised behind it ("HDMI 2"), the tuner. */
        PORT(KhGlyphs.Input),
    }

    private class Known(val words: List<String>, val kind: Kind, val tone: Int?)

    /** Checked in order, on the name in lower case: the first that matches. */
    private val KNOWN = listOf(
        Known(listOf("playstation", "ps5", "ps4", "ps3"), Kind.CONSOLE, 0xFF0B2A5E.toInt()),
        Known(listOf("xbox"), Kind.CONSOLE, 0xFF0E3F14.toInt()),
        Known(listOf("nintendo", "switch"), Kind.CONSOLE, 0xFF5E0E12.toInt()),
        Known(listOf("steam deck", "steam"), Kind.COMPUTER, 0xFF15233A.toInt()),
        Known(listOf("apple tv"), Kind.BOX, 0xFF2A2A2E.toInt()),
        Known(listOf("fire tv", "fire t", "firetv", "amazon"), Kind.STICK, 0xFF4A3008.toInt()),
        Known(listOf("chromecast", "google tv"), Kind.STICK, 0xFF1A2A44.toInt()),
        Known(listOf("roku"), Kind.STICK, 0xFF34174F.toInt()),
        Known(listOf("shield"), Kind.BOX, 0xFF1C3410.toInt()),
        Known(listOf("mi box", "xiaomi", "tv box", "android tv", "onn"), Kind.BOX, null),
        Known(listOf("sky", "tivù", "tivu", "decoder", "tim box", "timvision", "vodafone", "dvb", "sat", "set top", "stb", "mediaset", "rai"), Kind.DECODER, null),
        Known(listOf("blu-ray", "bluray", "blu ray", "bd player", "dvd"), Kind.DISC, null),
        Known(listOf("pc", "computer", "laptop", "notebook", "macbook", "mac mini", "nuc"), Kind.COMPUTER, null),
        Known(listOf("soundbar", "sonos", "receiver", "avr", "denon", "yamaha", "marantz", "onkyo", "bose", "audio"), Kind.AUDIO, null),
    )

    /** Full names that HDMI-CEC cuts at 14 characters: a cut name that starts one of these gets it back. */
    private val FULL_NAMES = mapOf(
        "Amazon Fire TV" to "Fire TV",
        "Nintendo Switch" to "Nintendo Switch",
        "Nintendo Switch 2" to "Nintendo Switch 2",
        "Google TV Streamer" to "Google TV Streamer",
        "Chromecast with Google TV" to "Chromecast",
        "Xbox Series X" to "Xbox Series X",
        "Xbox Series S" to "Xbox Series S",
    )

    /** The device's name, made whole if CEC cut it ("Amazon Fire T" → "Fire TV"). Anything else as it is. */
    fun clean(name: String): String {
        val trimmed = name.trim()
        if (trimmed.length >= 10) {
            FULL_NAMES.entries.firstOrNull { (full, _) -> full.startsWith(trimmed, ignoreCase = true) }?.let { return it.value }
        }
        return trimmed
    }

    fun kind(name: String): Kind = match(name)?.kind ?: Kind.PORT

    /** A dark tone of the device's own colours, for its tile; null = the look's neutral surface. */
    fun tone(name: String): Int? = match(name)?.tone

    private fun match(name: String): Known? {
        val lower = name.lowercase()
        // Whole words for the short ones ("pc", "sat", "onn"), anywhere for the rest.
        return KNOWN.firstOrNull { known ->
            known.words.any { w -> if (w.length <= 3) Regex("(^|[^a-z0-9])" + Regex.escape(w) + "([^a-z0-9]|$)").containsMatchIn(lower) else w in lower }
        }
    }
}
