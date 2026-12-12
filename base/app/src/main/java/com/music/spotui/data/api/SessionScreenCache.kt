package com.music.spotui.data.api

import app.myspoti.api.Album
import app.myspoti.api.Category
import app.myspoti.api.Credits
import app.myspoti.api.LibraryItem
import app.myspoti.api.MediaKind
import app.myspoti.host.android.MyspotiRuntime
import com.music.spotui.data.entity.AlbumsModel
import com.music.spotui.data.entity.SongsModel
import com.music.spotui.di.Graph
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * In-memory session cache for browse categories, discover releases/episodes,
 * library folders, and track credits so switching tabs or reopening sheets does
 * not flash a loading state and re-fetch unchanged data. Cleared on sign-out or
 * account switch via [clear].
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

    private val creditsLock = Any()
    private val creditsCache = object : LinkedHashMap<String, Credits>(32, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, Credits>) = size > 64
    }

    val cachedCategories: List<Category>? get() = categoriesSlot.cached
    val cachedFollowedReleases: List<Album>? get() = followedReleasesSlot.cached
    val cachedLatestReleases: List<AlbumsModel>? get() = latestReleasesSlot.cached
    val cachedSavedEpisodes: List<SongsModel>? get() = savedEpisodesSlot.cached
    val cachedNewEpisodes: List<SongsModel>? get() = newEpisodesSlot.cached
    val cachedLibraryFolders: List<LibraryItem>? get() = libraryFoldersSlot.cached

    @Volatile
    var searchScrollPosition: Pair<Int, Int> = 0 to 0

    suspend fun categories(): List<Category> = categoriesSlot.get()
    suspend fun followedReleases(): List<Album> = followedReleasesSlot.get()
    suspend fun latestReleases(): List<AlbumsModel> = latestReleasesSlot.get()
    suspend fun savedEpisodes(): List<SongsModel> = savedEpisodesSlot.get()
    suspend fun newEpisodes(): List<SongsModel> = newEpisodesSlot.get()
    suspend fun libraryFolders(): List<LibraryItem> = libraryFoldersSlot.get()

    fun cachedCredits(trackId: String): Credits? =
        synchronized(creditsLock) { creditsCache[trackId] }

    suspend fun credits(trackId: String): Credits {
        if (trackId.isBlank()) return Credits(emptyList())
        cachedCredits(trackId)?.let { return it }
        val loaded = runCatching { MyspotiRuntime.api.extras.credits("spotify:track:$trackId") }
            .getOrDefault(Credits(emptyList()))
        synchronized(creditsLock) { creditsCache[trackId] = loaded }
        return loaded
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
        searchScrollPosition = 0 to 0
        synchronized(creditsLock) { creditsCache.clear() }
    }
}
