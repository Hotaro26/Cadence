package com.music.spotui.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.spotui.data.api.Api
import com.music.spotui.data.entity.HomeItem
import com.music.spotui.data.preferences.CardOpenAnimationPref
import com.music.spotui.ui.look.rememberReduceMotion

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalCardVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

internal const val CARD_TRANSFORM_MS = 320

/**
 * Disabled during bottom-tab switches (Home ↔ Search ↔ Library) so matching items like
 * Liked Songs or pinned playlists do not fly across the screen between tabs.
 */
object SharedCardGate {
    var enabled by mutableStateOf(true)
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val CardBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = 520f,
    )
}

/**
 * Attaches Material-style shared bounds (container transform) between a tapped card and its
 * destination page when [CardOpenAnimationPref] is enabled and Reduce Motion is off.
 * Uses [SharedTransitionScope.ResizeMode.scaleToBounds] so the destination is measured once at
 * its full-screen size and GPU-scaled during the morph instead of re-measuring on every frame.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedCardBounds(
    key: String?,
    cornerRadius: Dp = 8.dp,
): Modifier = if (key.isNullOrBlank()) this else composed {
    if (!CardOpenAnimationPref.on || !SharedCardGate.enabled || rememberReduceMotion()) return@composed this
    val sharedScope = LocalSharedTransitionScope.current ?: return@composed this
    val visibilityScope = LocalCardVisibilityScope.current ?: return@composed this
    with(sharedScope) {
        this@composed.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = CardBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.TopCenter),
            zIndexInOverlay = 1f,
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(cornerRadius)),
        )
    }
}

fun homeItemSharedKey(item: HomeItem): String? = when (item) {
    is HomeItem.Playlist ->
        if (item.id == Api.HomeCache.LIKED_SONGS_ID) "liked"
        else item.id.takeIf { it.isNotBlank() }?.let { "playlist:${it.substringAfterLast(':')}" }
    is HomeItem.Album ->
        item.id.takeIf { it.isNotBlank() }?.let { "album:${it.substringAfterLast(':')}" }
    is HomeItem.Artist ->
        item.id.takeIf { it.isNotBlank() }?.let { "artist:${it.substringAfterLast(':')}" }
    is HomeItem.Show ->
        if (!item.isEpisode) item.id.takeIf { it.isNotBlank() }?.let { "show:${it.substringAfterLast(':')}" } else null
    is HomeItem.Song -> null
}

fun libraryEntrySharedKey(entry: com.music.spotui.data.entity.LibraryEntry): String? = when {
    entry.isFolder -> entry.folderUri.takeIf { it.isNotBlank() }?.let { "folder:$it" }
    entry.spotifyId.startsWith("local-playlist:") ->
        "local-playlist:${entry.spotifyId.removePrefix("local-playlist:")}"
    entry.spotifyId.startsWith(Api.HomeCache.SHOW_PREFIX) -> {
        val raw = entry.uri.takeIf { it.startsWith("spotify:audiobook:") || it.startsWith("spotify:show:") }
            ?: entry.spotifyId.removePrefix(Api.HomeCache.SHOW_PREFIX)
        raw.takeIf { it.isNotBlank() }?.let { "show:${it.substringAfterLast(':')}" }
    }
    entry.spotifyId == Api.HomeCache.LIKED_SONGS_ID -> "liked"
    entry.spotifyId == Api.HomeCache.LOCAL_FILES_ID ||
        entry.spotifyId == Api.HomeCache.DOWNLOADS_ID ||
        entry.spotifyId == Api.HomeCache.EPISODES_ID ||
        entry.spotifyId == Api.HomeCache.NEW_EPISODES_ID -> null
    entry.isPlaylist -> entry.spotifyId.takeIf { it.isNotBlank() }?.let { "playlist:${it.substringAfterLast(':')}" }
    else -> entry.spotifyId.takeIf { it.isNotBlank() }?.let { "album:${it.substringAfterLast(':')}" }
}
