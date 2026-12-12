package com.music.spotui.data.api

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import app.myspoti.api.best
import app.myspoti.host.android.MyspotiRuntime
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/** The signed-in profile (name, avatar, user id), fetched once per session. Compose state. */
object ProfileCache {
    private const val PREFS = "myspoti_prefs"
    private const val KEY_NAME = "cached_profile_name"
    private const val KEY_AVATAR = "cached_profile_avatar"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    var name by mutableStateOf<String?>(prefs(com.music.spotui.di.Graph.app).getString(KEY_NAME, null))
        private set
    var imageUrl by mutableStateOf<String?>(prefs(com.music.spotui.di.Graph.app).getString(KEY_AVATAR, null))
        private set
    /** Spotify user id (owner of the playlists the user can edit). */
    @Volatile var id: String? = null
        private set

    private val fetching = AtomicBoolean(false)
    @Volatile private var refreshedThisSession = false
    private val generation = java.util.concurrent.atomic.AtomicLong()

    fun clearSession() {
        generation.incrementAndGet()
        refreshedThisSession = false
        name = null
        imageUrl = null
        id = null
        prefs(com.music.spotui.di.Graph.app).edit().remove(KEY_NAME).remove(KEY_AVATAR).apply()
        BadgeClient.clearSession()
    }

    fun ensure(context: Context) {
        if (refreshedThisSession) return
        if (!fetching.compareAndSet(false, true)) return
        MyspotiRuntime.scope.launch {
            try {
                while (true) {
                    val requestGeneration = generation.get()
                    MyspotiRuntime.api.ready.first { it }
                    val me = runCatching { MyspotiRuntime.api.users.me() }.getOrNull()
                    // The session was lost meanwhile: this profile may be the account before, the next one's is read.
                    if (generation.get() != requestGeneration) continue
                    // No account (an anonymous token): nothing is kept, the next session's is read.
                    if (me == null || me.username.isBlank()) return@launch
                    name = me.name
                    imageUrl = me.images.best(160)?.url
                    id = me.username
                    refreshedThisSession = true
                    prefs(context).edit()
                        .putString(KEY_NAME, name)
                        .putString(KEY_AVATAR, imageUrl)
                        .apply()
                    BadgeClient.onAccountLoaded(context.applicationContext, me.username)
                    // The accounts kept on the phone: this profile's name and picture, under the opaque key
                    // of its downloads (no id, no e-mail). The same account in another profile is one account.
                    val key = com.music.spotui.data.offline.OfflineAccounts.keyOf(me.username)
                    val host = MyspotiRuntime.host
                    val profile = host.profile
                    var duplicates = emptyList<String>()
                    host.accounts.update { list ->
                        list.signedIn(profile, key, me.name, imageUrl, System.currentTimeMillis()).also { duplicates = it.second }.first
                    }
                    duplicates.forEach { host.removeProfile(it) }
                    // Its listen history and its downloads are the ones shown (see OfflineAccounts).
                    com.music.spotui.data.local.ListenHistory.claim(key)
                    com.music.spotui.data.offline.OfflineAccounts.claim(context.applicationContext, me.username)
                    return@launch
                }
            } finally {
                fetching.set(false)
            }
        }
    }

    /**
     * The signed-in account's id, read first when it is not known yet ([ensure]): waited for at most
     * [timeoutMs] (offline, Spotify not answering), null then.
     */
    suspend fun awaitId(context: Context, timeoutMs: Long): String? {
        id?.let { return it }
        ensure(context)
        return kotlinx.coroutines.withTimeoutOrNull(timeoutMs) {
            while (id == null) kotlinx.coroutines.delay(100)
            id
        }
    }
}
