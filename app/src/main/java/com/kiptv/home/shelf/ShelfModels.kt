package com.kiptv.home.shelf

import androidx.compose.runtime.Immutable

/** One thing an app offers on the Home: a film to resume, an episode, a channel, a video. */
@Immutable
data class ShelfCard(
    val id: String,
    val packageName: String,
    val title: String,
    /** "S2 E5", or nothing. */
    val detail: String?,
    /** An http(s) or content:// picture, as the app published it. */
    val image: String?,
    /** Width / height of the picture. */
    val ratio: Float,
    /** How far into it the user is, 0..1; null when it does not apply. */
    val progress: Float?,
    val live: Boolean,
    /** What opens it, in the system's own text form. */
    val intentUri: String,
    /**
     * The one app it may open ([ShelfLauncher]): the app that published it, or — for a row a TV's own app publishes for
     * another app (TvProviderReader.adopt) — that other app.
     */
    val opens: String = packageName,
)

@Immutable
data class ShelfSection(
    val key: String,
    /** The row's own name ("Trending", "Recently watched channels"). Null for the system's "continue watching" row, named by KHome. */
    val title: String?,
    val cards: List<ShelfCard>,
)
