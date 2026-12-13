package com.music.spotui.ui.components

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.music.spotui.data.api.Api
import com.music.spotui.data.entity.HomeItem
import com.music.spotui.data.preferences.CardOpenAnimationPref
import com.music.spotui.ui.look.rememberReduceMotion

@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = compositionLocalOf<SharedTransitionScope?> { null }

val LocalCardVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

private val TransformEasing = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
internal const val CARD_TRANSFORM_MS = 380

@OptIn(ExperimentalSharedTransitionApi::class)
private val CardBoundsTransform = BoundsTransform { _, _ ->
    tween(durationMillis = CARD_TRANSFORM_MS, easing = TransformEasing)
}

/**
 * Attaches Material-style shared bounds (container transform) between a tapped card and its
 * destination page when [CardOpenAnimationPref] is enabled and Reduce Motion is off.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
fun Modifier.sharedCardBounds(
    key: String?,
    cornerRadius: Dp = 8.dp,
): Modifier = if (key.isNullOrBlank()) this else composed {
    if (!CardOpenAnimationPref.on || rememberReduceMotion()) return@composed this
    val sharedScope = LocalSharedTransitionScope.current ?: return@composed this
    val visibilityScope = LocalCardVisibilityScope.current ?: return@composed this
    with(sharedScope) {
        this@composed.sharedBounds(
            sharedContentState = rememberSharedContentState(key = key),
            animatedVisibilityScope = visibilityScope,
            boundsTransform = CardBoundsTransform,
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
