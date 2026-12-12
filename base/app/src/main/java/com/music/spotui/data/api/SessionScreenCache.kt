package com.music.spotui.data.api

import android.content.Context
import app.myspoti.api.Album
import app.myspoti.api.Category
import app.myspoti.api.Credits
import app.myspoti.api.LibraryItem
import app.myspoti.api.MediaKind
import app.myspoti.api.Page
import app.myspoti.api.RecentEntry
import app.myspoti.api.WhatsNewContent
import app.myspoti.api.WhatsNewItem
import app.myspoti.host.android.MyspotiRuntime
import com.bumptech.glide.Glide
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.Graph
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory session cache for browse categories, discover releases/episodes,
 * recent plays, what's new feeds, library folders, track/artist option states,
 * similar albums, and track credits so switching tabs or reopening sheets/pages
 * does not flash a loading state and re-fetch unchanged data. Cleared on
 * sign-out or account switch via [clear].
 */
object SessionScreenCache {

    private class Slot<T>(
        private val cacheEmpty: Boolean = true,
        private val loader: suspend () -> T,
    ) {
        private val mutex = Mutex()

        @Volatile
        var cached: T? = null
            private set

        suspend fun get(): T {
            cached?.let { return it }
            return mutex.withLock {
                cached?.let { return@withLock it }
                val loaded = loader()
                val shouldCache = cacheEmpty || (loaded as? Collection<*>)?.isNotEmpty() != false
                if (shouldCache) cached = loaded
                loaded
            }
        }

        fun clear() {
            cached = null
        }
    }

    private class Lru<K, V>(private val maxEntries: Int) {
        private val lock = Any()
        private val map = object : LinkedHashMap<K, V>(maxEntries.coerceAtMost(32), 0.75f, true) {
            override fun removeEldestEntry(eldest: MutableMap.MutableEntry<K, V>) = size > maxEntries
        }

        fun get(key: K): V? = synchronized(lock) { map[key] }
        fun put(key: K, value: V) { synchronized(lock) { map[key] = value } }
        fun remove(key: K) { synchronized(lock) { map.remove(key) } }
        fun clear() { synchronized(lock) { map.clear() } }
    }

    private val categoriesSlot = Slot<List<Category>>(cacheEmpty = false) {
        runCatching { MyspotiRuntime.api.home.categories() }.getOrDefault(emptyList())
    }

    private val followedReleasesSlot = Slot<List<Album>> {
        runCatching { MyspotiRuntime.api.home.whatsNew(0, 50).items }.getOrDefault(emptyList())
    }

    private val latestReleasesSlot = Slot<List<AlbumsModel>> {
        runCatching { Graph.api.newReleases() }.getOrDefault(emptyList())
    }

    private val savedEpisodesSlot = Slot<List<SongsModel>> {
        Graph.api.getSavedEpisodes()
    }

    private val newEpisodesSlot = Slot<List<SongsModel>> {
        Graph.api.getNewEpisodes()
    }

    private val libraryFoldersSlot = Slot<List<LibraryItem>> {
        runCatching {
            MyspotiRuntime.api.library.items(folderUri = null, limit = 200).items
                .filter { it.kind == MediaKind.FOLDER }
        }.getOrDefault(emptyList())
    }

    private val creditsCache = Lru<String, Credits>(64)
    private val similarAlbumsCache = Lru<String, List<Album>>(32)
    private val trackExcludedCache = Lru<String, Boolean>(128)
    private val trackArtistUriCache = Lru<String, String>(128)
    private val artistBannedCache = Lru<String, Boolean>(128)
    private val episodeSavedCache = Lru<String, Boolean>(128)
    private val whatsNewCache = Lru<WhatsNewContent, List<WhatsNewItem>>(4)

    @Volatile
    var cachedRecents: Page<RecentEntry>? = null
        private set

    @Volatile
    private var cachedLikedGenresKey: String? = null

    @Volatile
    private var cachedLikedGenresMap: Map<String, Set<LikedGenre>>? = null

    val cachedCategories: List<Category>? get() = categoriesSlot.cached
    val cachedFollowedReleases: List<Album>? get() = followedReleasesSlot.cached
    val cachedLatestReleases: List<AlbumsModel>? get() = latestReleasesSlot.cached
    val cachedSavedEpisodes: List<SongsModel>? get() = savedEpisodesSlot.cached
    val cachedNewEpisodes: List<SongsModel>? get() = newEpisodesSlot.cached
    val cachedLibraryFolders: List<LibraryItem>? get() = libraryFoldersSlot.cached

    @Volatile
    var searchScrollPosition: Pair<Int, Int> = 0 to 0

    @Volatile
    var homeScrollPosition: Pair<Int, Int> = 0 to 0

    suspend fun categories(): List<Category> = categoriesSlot.get()
    suspend fun followedReleases(): List<Album> = followedReleasesSlot.get()
    suspend fun latestReleases(): List<AlbumsModel> = latestReleasesSlot.get()
    suspend fun savedEpisodes(): List<SongsModel> = savedEpisodesSlot.get()
    suspend fun newEpisodes(): List<SongsModel> = newEpisodesSlot.get()
    suspend fun libraryFolders(): List<LibraryItem> = libraryFoldersSlot.get()

    suspend fun recentsFirstPage(pageSize: Int, forceRefresh: Boolean = false): Result<Page<RecentEntry>> {
        if (!forceRefresh) cachedRecents?.let { return Result.success(it) }
        return runCatching { MyspotiRuntime.api.recents.recentEntries(0, pageSize) }
            .onSuccess { cachedRecents = it }
    }

    fun cachedWhatsNew(content: WhatsNewContent): List<WhatsNewItem>? = whatsNewCache.get(content)
    fun putWhatsNew(content: WhatsNewContent, items: List<WhatsNewItem>) = whatsNewCache.put(content, items)

    fun cachedCredits(trackId: String): Credits? = creditsCache.get(trackId)

    suspend fun credits(trackId: String): Credits {
        if (trackId.isBlank()) return Credits(emptyList())
        creditsCache.get(trackId)?.let { return it }
        val loaded = runCatching { MyspotiRuntime.api.extras.credits("spotify:track:$trackId") }
            .getOrDefault(Credits(emptyList()))
        creditsCache.put(trackId, loaded)
        return loaded
    }

    fun cachedSimilarAlbums(firstTrackId: String): List<Album>? = similarAlbumsCache.get(firstTrackId)

    suspend fun similarAlbums(firstTrackId: String): List<Album> {
        if (firstTrackId.isBlank()) return emptyList()
        similarAlbumsCache.get(firstTrackId)?.let { return it }
        val loaded = runCatching {
            MyspotiRuntime.api.catalog.similarAlbums("spotify:track:$firstTrackId", 12)
        }.getOrDefault(emptyList())
        if (loaded.isNotEmpty()) similarAlbumsCache.put(firstTrackId, loaded)
        return loaded
    }

    fun cachedTrackExcluded(trackUri: String): Boolean? = trackExcludedCache.get(trackUri)
    fun setTrackExcluded(trackUri: String, excluded: Boolean) = trackExcludedCache.put(trackUri, excluded)

    suspend fun trackExcluded(trackUri: String): Boolean? {
        trackExcludedCache.get(trackUri)?.let { return it }
        val loaded = runCatching {
            MyspotiRuntime.api.extras.isExcludedFromTaste(listOf(trackUri)).single()
        }.getOrNull()
        if (loaded != null) trackExcludedCache.put(trackUri, loaded)
        return loaded
    }

    fun cachedArtistBanned(artistUri: String): Boolean? = artistBannedCache.get(artistUri)
    fun setArtistBanned(artistUri: String, banned: Boolean) = artistBannedCache.put(artistUri, banned)

    suspend fun artistBanned(artistUri: String): Boolean? {
        artistBannedCache.get(artistUri)?.let { return it }
        val loaded = runCatching {
            MyspotiRuntime.api.extras.isArtistBanned(listOf(artistUri)).single()
        }.getOrNull()
        if (loaded != null) artistBannedCache.put(artistUri, loaded)
        return loaded
    }

    fun cachedTrackArtistBan(trackUri: String): Pair<String, Boolean>? {
        val artist = trackArtistUriCache.get(trackUri) ?: return null
        val banned = artistBannedCache.get(artist) ?: return null
        return artist to banned
    }

    suspend fun trackArtistBan(trackUri: String): Pair<String, Boolean>? {
        cachedTrackArtistBan(trackUri)?.let { return it }
        val api = MyspotiRuntime.api
        val artist = trackArtistUriCache.get(trackUri)
            ?: runCatching { api.catalog.track(trackUri).artists.first().uri }.getOrNull()
            ?: return null
        trackArtistUriCache.put(trackUri, artist)
        val banned = artistBanned(artist) ?: return null
        return artist to banned
    }

    fun cachedEpisodeSaved(episodeUri: String): Boolean? = episodeSavedCache.get(episodeUri)
    fun setEpisodeSaved(episodeUri: String, saved: Boolean) = episodeSavedCache.put(episodeUri, saved)

    suspend fun episodeSaved(episodeUri: String): Boolean? {
        episodeSavedCache.get(episodeUri)?.let { return it }
        val loaded = runCatching {
            MyspotiRuntime.api.library.contains(listOf(episodeUri)).single()
        }.getOrNull()
        if (loaded != null) episodeSavedCache.put(episodeUri, loaded)
        return loaded
    }

    fun cachedLikedGenres(key: String): Map<String, Set<LikedGenre>>? =
        if (cachedLikedGenresKey == key) cachedLikedGenresMap else null

    fun putLikedGenres(key: String, genres: Map<String, Set<LikedGenre>>) {
        cachedLikedGenresKey = key
        cachedLikedGenresMap = genres
    }

    fun preloadImages(context: Context, urls: List<String>, maxCount: Int = 12) {
        val app = context.applicationContext
        val glide = Glide.with(app)
        var count = 0
        for (url in urls) {
            if (url.isBlank()) continue
            glide.load(url).preload()
            count++
            if (count >= maxCount) break
        }
    }

    fun invalidateFolders() {
        libraryFoldersSlot.clear()
    }

    fun clear() {
        categoriesSlot.clear()
        followedReleasesSlot.clear()
        latestReleasesSlot.clear()
        savedEpisodesSlot.clear()
        newEpisodesSlot.clear()
        libraryFoldersSlot.clear()
        creditsCache.clear()
        similarAlbumsCache.clear()
        trackExcludedCache.clear()
        trackArtistUriCache.clear()
        artistBannedCache.clear()
        episodeSavedCache.clear()
        whatsNewCache.clear()
        cachedRecents = null
        cachedLikedGenresKey = null
        cachedLikedGenresMap = null
        searchScrollPosition = 0 to 0
        homeScrollPosition = 0 to 0
    }
}
