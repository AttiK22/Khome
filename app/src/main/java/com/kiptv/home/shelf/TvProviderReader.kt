package com.kiptv.home.shelf

import android.content.Context
import android.database.Cursor
import android.net.Uri

/**
 * Reads what the apps publish for a TV's home screen, from the system's TV provider:
 * the "continue watching" row (Watch Next) and each app's own rows (preview channels and
 * their programs). Needs the ordinary permission READ_TV_LISTINGS, which the user grants
 * in a system dialog; without it the provider simply returns nothing of other apps.
 *
 * ⚠️ Only these three tables, each read whole and filtered here (the provider refuses a
 * selection from apps like ours). NEVER the `program` table: on a real TV it holds the whole
 * TV guide (22,555 rows on the Philips used for testing).
 */
class TvProviderReader(private val context: Context) {

    /** Every app's sections, by package. Runs three provider queries: call it off the main thread. */
    fun read(): Map<String, List<ShelfSection>> {
        val continueByPackage = readWatchNext()
        val channels = readPreviewChannels()
        val programsByChannel = readPreviewPrograms()

        val result = LinkedHashMap<String, MutableList<ShelfSection>>()
        for ((pkg, cards) in continueByPackage) {
            if (cards.isNotEmpty()) result.getOrPut(pkg) { mutableListOf() } += ShelfSection("continue", null, cards)
        }
        for (channel in channels) {
            val cards = programsByChannel[channel.id].orEmpty().filter { it.packageName == channel.packageName }
            if (cards.isNotEmpty()) {
                result.getOrPut(channel.packageName) { mutableListOf() } += ShelfSection("channel:${channel.id}", channel.name, cards)
            }
        }
        return result
    }

    private class Channel(val id: Long, val packageName: String, val name: String?)

    private fun readWatchNext(): Map<String, List<ShelfCard>> {
        class Row(val card: ShelfCard, val engagedAt: Long)
        val rows = ArrayList<Row>()
        query(WATCH_NEXT, WATCH_NEXT_COLUMNS) { c ->
            if (c.int("browsable", 1) == 0) return@query // removed from the row by the user
            val card = c.card(prefix = "wn") ?: return@query
            rows += Row(card, c.long("last_engagement_time_utc_millis"))
        }
        return rows.sortedByDescending { it.engagedAt }
            .groupBy({ it.card.packageName }, { it.card })
            .mapValues { it.value.take(MAX_CARDS) }
    }

    private fun readPreviewChannels(): List<Channel> {
        val channels = ArrayList<Channel>()
        // "preview=true" asks the provider for home-screen rows only (a TV also keeps its tuner
        // channels in this table, hundreds of them); the type is checked here too, in case it is ignored.
        query(CHANNELS_PREVIEW, CHANNEL_COLUMNS) { c ->
            if (c.string("type") != TYPE_PREVIEW) return@query
            val pkg = c.string("package_name") ?: return@query
            channels += Channel(c.long("_id"), pkg, c.string("display_name")?.trim()?.takeIf { it.isNotEmpty() })
        }
        return channels
    }

    private fun readPreviewPrograms(): Map<Long, List<ShelfCard>> {
        class Row(val channelId: Long, val card: ShelfCard, val weight: Int, val id: Long)
        val rows = ArrayList<Row>()
        query(PREVIEW_PROGRAMS, PREVIEW_COLUMNS) { c ->
            if (c.int("browsable", 1) == 0) return@query
            val card = c.card(prefix = "pp") ?: return@query
            rows += Row(c.long("channel_id"), card, c.int("weight", 0), c.long("_id"))
        }
        // The app's own order: heavier first, then as they were added.
        return rows.sortedWith(compareByDescending<Row> { it.weight }.thenBy { it.id })
            .groupBy({ it.channelId }, { it.card })
            .mapValues { it.value.take(MAX_CARDS) }
    }

    private fun Cursor.card(prefix: String): ShelfCard? {
        val pkg = string("package_name") ?: return null
        val intentUri = string("intent_uri")?.takeIf { it.isNotBlank() } ?: return null
        val title = string("title")?.trim().orEmpty()
        val season = string("season_display_number")?.takeIf { it.isNotBlank() && it != "0" }
        val episode = string("episode_display_number")?.takeIf { it.isNotBlank() && it != "0" }
        val position = long("last_playback_position_millis")
        val duration = long("duration_millis")
        return ShelfCard(
            id = "$prefix:${long("_id")}",
            packageName = pkg,
            title = title.ifEmpty { string("episode_title")?.trim().orEmpty() },
            detail = when {
                season != null && episode != null -> "S$season E$episode"
                episode != null -> "E$episode"
                else -> null
            },
            image = string("poster_art_uri")?.takeIf { it.isNotBlank() },
            ratio = when (int("poster_art_aspect_ratio", 0)) {
                1 -> 3f / 2f
                2 -> 4f / 3f
                3 -> 1f
                4 -> 2f / 3f
                5 -> 1f / 1.441f
                else -> 16f / 9f
            },
            progress = if (duration > 0 && position > 0) (position.toFloat() / duration).coerceIn(0f, 1f) else null,
            live = int("live", 0) == 1,
            intentUri = intentUri,
        )
    }

    private inline fun query(uri: Uri, columns: Array<String>, row: (Cursor) -> Unit) {
        val cursor = try {
            context.contentResolver.query(uri, columns, null, null, null)
        } catch (_: Exception) {
            // A TV whose provider lacks one of the columns: ask for everything it has.
            try { context.contentResolver.query(uri, null, null, null, null) } catch (_: Exception) { null }
        } ?: return
        cursor.use { c ->
            try {
                while (c.moveToNext()) row(c)
            } catch (_: Exception) {
            }
        }
    }

    private fun Cursor.string(name: String): String? = getColumnIndex(name).let { if (it < 0 || isNull(it)) null else getString(it) }
    private fun Cursor.long(name: String): Long = getColumnIndex(name).let { if (it < 0 || isNull(it)) 0L else getLong(it) }
    private fun Cursor.int(name: String, default: Int): Int = getColumnIndex(name).let { if (it < 0 || isNull(it)) default else getInt(it) }

    companion object {
        const val PERMISSION = "android.permission.READ_TV_LISTINGS"
        val WATCH_NEXT: Uri = Uri.parse("content://android.media.tv/watch_next_program")
        val PREVIEW_PROGRAMS: Uri = Uri.parse("content://android.media.tv/preview_program")
        val CHANNELS: Uri = Uri.parse("content://android.media.tv/channel")
        private val CHANNELS_PREVIEW: Uri = CHANNELS.buildUpon().appendQueryParameter("preview", "true").build()
        private const val TYPE_PREVIEW = "TYPE_PREVIEW"
        private const val MAX_CARDS = 12

        private val COMMON = arrayOf(
            "_id", "package_name", "title", "episode_title", "season_display_number", "episode_display_number",
            "poster_art_uri", "poster_art_aspect_ratio", "intent_uri", "last_playback_position_millis",
            "duration_millis", "browsable", "live",
        )
        private val WATCH_NEXT_COLUMNS = COMMON + "last_engagement_time_utc_millis"
        private val PREVIEW_COLUMNS = COMMON + arrayOf("channel_id", "weight")
        private val CHANNEL_COLUMNS = arrayOf("_id", "package_name", "type", "display_name")
    }
}
