package com.music.spotui.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VisibilityThreshold
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import com.music.spotui.data.api.Api
import com.music.spotui.data.entity.HomeItem
import com.music.spotui.data.preferences.CardOpenAnimationPref
import com.music.spotui.ui.look.rememberReduceMotion

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalCardVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

internal const val CARD_TRANSFORM_MS = 260

/**
 * Scope prefix of the current root tab ("home", "search", "library") so matching items on
 * different tabs (like Liked Songs on Home vs Library) never match keys across a tab switch,
 * while keeping [sharedCardBounds] permanently attached (never tearing down click modifiers).
 */
val LocalCardTabScope = compositionLocalOf { "home" }

@OptIn(ExperimentalSharedTransitionApi::class)
private val CardBoundsTransform = BoundsTransform { _, _ ->
    spring(
        dampingRatio = 0.88f,
        stiffness = 420f,
        visibilityThreshold = Rect.VisibilityThreshold,
    )
}

@OptIn(ExperimentalSharedTransitionApi::class)
private class SmoothCardOverlayClip(private val startCorner: Dp) : SharedTransitionScope.OverlayClip {
    private val path = Path()
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState,
        bounds: Rect,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Path {
        val minSideDp = minOf(bounds.width, bounds.height) / density.density
        val t = ((minSideDp - 48f) / 300f).coerceIn(0f, 1f)
        val rPx = with(density) { lerp(startCorner, 24.dp, t).toPx() }
        path.rewind()
        path.addRoundRect(RoundRect(bounds, CornerRadius(rPx, rPx)))
        return path
    }
}

@OptIn(ExperimentalSharedTransitionApi::class)
private val OverlayClips = java.util.concurrent.ConcurrentHashMap<Float, SmoothCardOverlayClip>()

@OptIn(ExperimentalSharedTransitionApi::class)
private fun overlayClipFor(cornerRadius: Dp): SmoothCardOverlayClip =
    OverlayClips.getOrPut(cornerRadius.value) { SmoothCardOverlayClip(cornerRadius) }

/**
 * Attaches Material-style shared bounds (container transform) between a tapped card and its
 * destination page when [CardOpenAnimationPref] is enabled and Reduce Motion is off.
 * Uses [SharedTransitionScope.ResizeMode.scaleToBounds] so the destination is measured once at
 * its full-screen size and GPU-scaled during the morph instead of re-measuring on every frame.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedCardBounds(
    key: String?,
    cornerRadius: Dp = 8.dp,
): Modifier {
    if (key.isNullOrBlank() || !CardOpenAnimationPref.on || rememberReduceMotion()) return this
    val sharedScope = LocalSharedTransitionScope.current ?: return this
    val visibilityScope = LocalCardVisibilityScope.current ?: return this
    val scopedKey = "${LocalCardTabScope.current}:$key"
    return with(sharedScope) {
        this@sharedCardBounds.sharedBounds(
            sharedContentState = rememberSharedContentState(key = scopedKey),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = CardBoundsTransform,
            resizeMode = SharedTransitionScope.ResizeMode.scaleToBounds(ContentScale.Crop, Alignment.Center),
            zIndexInOverlay = 1f,
            clipInOverlayDuringTransition = overlayClipFor(cornerRadius),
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
