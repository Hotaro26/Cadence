package com.music.spotui.data.entity

/**
 * The selected music account's personalized home feed: a greeting plus an
 * ordered list of titled sections ("Your top mixes", "Jump back in", "Your
 * favorite artists", …), each holding albums / artists / playlists.
 */
@kotlinx.serialization.Serializable
data class HomeFeedModel(
    val greeting: String = "",
    val sections: List<HomeSection> = emptyList(),
    val provider: String = "spotify",
    val facets: List<HomeFacet> = emptyList(),
    val continuation: String? = null,
    val accountName: String = "",
    val accountImage: String = "",
)

/**
 * The chips Spotify opens beside a home chip once it is picked (Music > Following, Podcasts >
 * Following), by the parent's facet, as the last feeds told: (facet, label). Compose state.
 */
object HomeSubChips {
    val byParent = androidx.compose.runtime.mutableStateMapOf<String, List<Pair<String, String>>>()

    /** The chip [facet] opens under, itself when it has sub-chips; null for "All" and a chip with none. */
    fun parentOf(facet: String): String? =
        if (facet in byParent) facet else byParent.entries.firstOrNull { e -> e.value.any { it.first == facet } }?.key

    fun learn(chips: List<app.myspoti.api.HomeChip>) {
        val found = chips.filter { it.subChips.isNotEmpty() }.associate { c -> c.id to c.subChips.map { it.id to it.label } }
        if (found.isEmpty()) return
        android.os.Handler(android.os.Looper.getMainLooper()).post { found.forEach { (k, v) -> if (byParent[k] != v) byParent[k] = v } }
    }
}

@kotlinx.serialization.Serializable
data class HomeSection(
    val title: String,
    val items: List<HomeItem>,
    val speedDial: Boolean = false,
    val pinnedUris: Set<String> = emptySet(),
    val browseId: String? = null,
    val browseParams: String? = null,
    val subtitle: String = "",
)

/**
 * The shelves as the feed shows them: with podcasts off, their shows and episodes leave
 * (and a shelf left empty goes).
 */
fun List<HomeSection>.withoutPodcastShows(): List<HomeSection> =
    filterHomeShows(
        hidePodcasts = !com.music.spotui.data.api.Features.PODCASTS,
        hideAudiobooks = com.music.spotui.data.preferences.HideAudiobooksPref.on,
    )

/** Spotify books and chapters have distinct URIs even though Home uses one show model. */
fun List<HomeSection>.filterHomeShows(hidePodcasts: Boolean, hideAudiobooks: Boolean): List<HomeSection> =
    if (!hidePodcasts && !hideAudiobooks) this
    else map { section ->
        section.copy(items = section.items.filterNot { item ->
            item is HomeItem.Show && if (item.uri.startsWith("spotify:audiobook:") || item.uri.startsWith("spotify:chapter:")) hideAudiobooks else hidePodcasts
        })
    }.filter { it.items.isNotEmpty() }

/** The shelves without Spotify's DJ (a playlist card named "DJ"); a shelf left empty goes. */
fun List<HomeSection>.withoutDj(): List<HomeSection> =
    map { s -> s.copy(items = s.items.filterNot { it is HomeItem.Playlist && (it.id == DJ_PLAYLIST_ID || it.name.trim().equals("DJ", ignoreCase = true)) }) }
        .filter { it.items.isNotEmpty() }

private val UPCOMING_WORDS = listOf("pre-save", "prerelease", "countdown", "upcoming release")

private fun HomeItem.isUpcoming(): Boolean {
    val uri = providerUri().lowercase()
    if (uri.startsWith("spotify:prerelease:") || uri.contains(":prerelease:")) return true
    val text = buildString {
        append(name)
        when (this@isUpcoming) {
            is HomeItem.Album -> { append(' '); append(subtitle) }
            is HomeItem.Playlist -> { append(' '); append(subtitle) }
            is HomeItem.Show -> { append(' '); append(subtitle) }
            else -> {}
        }
    }.lowercase()
    return UPCOMING_WORDS.any { it in text }
}

/** Removes pre-save / countdown / upcoming-release shelves and cards. */
fun List<HomeSection>.withoutUpcomingReleases(): List<HomeSection> =
    filterNot { s -> UPCOMING_WORDS.any { it in s.title.lowercase() } }
        .map { s -> s.copy(items = s.items.filterNot { it.isUpcoming() }) }
        .filter { it.items.isNotEmpty() }

/**
 * Keeps the top shortcut/speed-dial section pinned and deterministically shuffles the remaining
 * carousels using [seed] when [autoArrange] is enabled.
 */
fun List<HomeSection>.arrangedForHome(autoArrange: Boolean, seed: Long): List<HomeSection> {
    if (!autoArrange || size <= 2) return this
    val firstPinned = firstOrNull()?.takeIf { it.title.isBlank() || it.speedDial }
    val rest = if (firstPinned != null) drop(1) else this
    if (rest.size <= 1) return this
    val shuffled = rest.toMutableList().apply { java.util.Collections.shuffle(this, java.util.Random(seed)) }
    return if (firstPinned != null) listOf(firstPinned) + shuffled else shuffled
}

/** Shared Home section filtering and arrangement pipeline for Classic and Immersive Home. */
fun List<HomeSection>.preparedForHome(
    hideDj: Boolean,
    hidePodcasts: Boolean,
    hideAudiobooks: Boolean,
    hideUpcoming: Boolean,
    autoArrange: Boolean,
    seed: Long,
    isSpotify: Boolean,
): List<HomeSection> {
    var result = filterHomeShows(hidePodcasts = hidePodcasts, hideAudiobooks = hideAudiobooks)
    if (hideDj && isSpotify) result = result.withoutDj()
    if (hideUpcoming) result = result.withoutUpcomingReleases()
    return result.arrangedForHome(autoArrange, seed)
}

/**
 * Home's shortcut grid: Spotify's untitled lead section with Liked Songs first, or Liked Songs alone
 * when the feed leads with a titled section (Liked Songs was then missing from Home, reported). The
 * podcasts and audiobooks chips keep none of it; nothing while the feed has nothing yet.
 */
fun homeShortcuts(
    grid: List<HomeItem>?,
    feedEmpty: Boolean,
    facet: String,
    likedName: String,
    includeLiked: Boolean = true,
    showShortcuts: Boolean = com.music.spotui.data.preferences.ShowHomeShortcutsPref.on,
): List<HomeItem>? = when {
    !showShortcuts -> null
    !includeLiked -> grid?.takeIf { it.isNotEmpty() }
    grid != null -> grid.withLikedFirst(likedName)
    feedEmpty || (facet.isNotEmpty() && !facet.startsWith("music")) -> null
    else -> emptyList<HomeItem>().withLikedFirst(likedName)
}

/**
 * The home shortcuts with Liked Songs first, named [likedName]: Spotify's own grid does not always
 * carry it. Left as it is when the grid already has it (no tile twice), and kept to eight tiles.
 */
fun List<HomeItem>.withLikedFirst(likedName: String): List<HomeItem> {
    if (any { it is HomeItem.Playlist && it.id == com.music.spotui.data.api.Api.HomeCache.LIKED_SONGS_ID }) return take(8)
    val liked = HomeItem.Playlist(
        name = likedName,
        imageUrl = com.music.spotui.data.api.Api.HomeCache.LIKED_COVER,
        subtitle = "",
        id = com.music.spotui.data.api.Api.HomeCache.LIKED_SONGS_ID,
    )
    return (listOf<HomeItem>(liked) + this).take(8)
}

private const val DJ_PLAYLIST_ID = "37i9dQZF1EYkqdzj48dyYq"

@kotlinx.serialization.Serializable
sealed class HomeItem {
    @kotlinx.serialization.Serializable
    data class Song(val song: SongsModel) : HomeItem() {
        override val name: String get() = song.title
        override val imageUrl: String get() = song.coverUri
    }

    abstract val name: String
    abstract val imageUrl: String

    @kotlinx.serialization.Serializable
    data class Album(
        val id: String = "",
        override val name: String,
        override val imageUrl: String,
        val subtitle: String,
        val artists: String = "",
    ) : HomeItem()

    @kotlinx.serialization.Serializable
    data class Artist(
        override val name: String,
        override val imageUrl: String,
        val id: String = "",
    ) : HomeItem()

    /** Podcast show / audiobook, or a single episode ([isEpisode]). */
    @kotlinx.serialization.Serializable
    data class Show(
        val id: String,
        override val name: String,
        override val imageUrl: String,
        val subtitle: String,
        val isEpisode: Boolean,
        val uri: String = "",
    ) : HomeItem()

    @kotlinx.serialization.Serializable
    data class Playlist(
        override val name: String,
        override val imageUrl: String,
        val subtitle: String,
        val id: String = "",
    ) : HomeItem()
}

/** The provider URI behind a Home card, shared by pin badges and card identity. */
fun HomeItem.providerUri(): String = when (this) {
    is HomeItem.Song -> song.url.removePrefix("catalog:")
    is HomeItem.Album -> if (id.contains(':')) id else "spotify:album:$id"
    is HomeItem.Artist -> if (id.contains(':')) id else "spotify:artist:$id"
    is HomeItem.Playlist -> if (id.contains(':')) id else "spotify:playlist:$id"
    is HomeItem.Show -> uri.ifBlank { "spotify:show:$id" }
}

@kotlinx.serialization.Serializable
data class HomeFacet(val id: String, val label: String, val selected: Boolean = false)

/** Append a server page without changing existing shelves or deduplicating across shelves. */
fun HomeFeedModel.appendPage(page: HomeFeedModel, consumed: Set<String> = emptySet()): HomeFeedModel = copy(
    sections = sections + page.sections,
    continuation = page.continuation?.takeUnless { it in consumed },
    facets = page.facets.ifEmpty { facets },
)
