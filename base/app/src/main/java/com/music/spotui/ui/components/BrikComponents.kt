package com.music.spotui.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.myspoti.engine.R
import com.music.spotui.ui.theme.AppAccent
import com.music.spotui.ui.theme.AppMuted
import com.music.spotui.ui.theme.AppText
import com.music.spotui.ui.theme.tone

fun brikSegmentedShape(index: Int, total: Int): RoundedCornerShape {
    val cornerLarge = 22.dp
    val cornerSmall = 4.dp
    return when {
        total <= 1 -> RoundedCornerShape(cornerLarge)
        index == 0 -> RoundedCornerShape(
            topStart = cornerLarge,
            topEnd = cornerLarge,
            bottomStart = cornerSmall,
            bottomEnd = cornerSmall,
        )
        index == total - 1 -> RoundedCornerShape(
            topStart = cornerSmall,
            topEnd = cornerSmall,
            bottomStart = cornerLarge,
            bottomEnd = cornerLarge,
        )
        else -> RoundedCornerShape(cornerSmall)
    }
}

@Composable
fun BrikSectionHeader(title: String, modifier: Modifier = Modifier) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelMedium.copy(
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.2.sp,
        ),
        color = AppAccent,
        modifier = modifier.padding(start = 6.dp, bottom = 4.dp),
    )
}

@Composable
fun BrikSettingsItem(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    leadingIcon: ImageVector? = null,
    iconTint: Color = AppAccent,
    iconContainerColor: Color = tone(0xFF141418),
    iconSize: Dp = 20.dp,
    trailingContent: @Composable (() -> Unit)? = null,
    shape: RoundedCornerShape = RoundedCornerShape(20.dp),
    containerColor: Color = tone(0xFF1E1E24),
    onClick: (() -> Unit)? = null,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val morphProgress by animateFloatAsState(
        targetValue = if (isPressed && onClick != null) 1f else 0f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium,
        ),
        label = "brikCardCornerMorph",
    )

    val morphedShape = remember(shape, morphProgress) {
        object : Shape {
            override fun createOutline(
                size: Size,
                layoutDirection: LayoutDirection,
                density: Density,
            ): Outline {
                val pillRadius = size.height / 2f
                val baseTopStart = shape.topStart.toPx(size, density)
                val baseTopEnd = shape.topEnd.toPx(size, density)
                val baseBottomEnd = shape.bottomEnd.toPx(size, density)
                val baseBottomStart = shape.bottomStart.toPx(size, density)

                val ts = baseTopStart + (pillRadius - baseTopStart) * morphProgress
                val te = baseTopEnd + (pillRadius - baseTopEnd) * morphProgress
                val be = baseBottomEnd + (pillRadius - baseBottomEnd) * morphProgress
                val bs = baseBottomStart + (pillRadius - baseBottomStart) * morphProgress

                return Outline.Rounded(
                    RoundRect(
                        rect = Rect(Offset.Zero, size),
                        topLeft = CornerRadius(ts),
                        topRight = CornerRadius(te),
                        bottomRight = CornerRadius(be),
                        bottomLeft = CornerRadius(bs),
                    )
                )
            }
        }
    }

    Surface(
        onClick = onClick ?: {},
        enabled = onClick != null,
        shape = morphedShape,
        color = containerColor,
        interactionSource = interactionSource,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(color = iconContainerColor, shape = RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = leadingIcon,
                        contentDescription = null,
                        tint = iconTint,
                        modifier = Modifier.size(iconSize),
                    )
                }
                Spacer(Modifier.width(14.dp))
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = AppText,
                )
                if (!subtitle.isNullOrBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = AppMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (trailingContent != null) {
                Spacer(Modifier.width(12.dp))
                trailingContent()
            }
        }
    }
}

@Composable
fun BrikDeveloperCard(context: Context, modifier: Modifier = Modifier) {
    val accent = AppAccent
    val openUrl: (String) -> Unit = { url ->
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.onFailure {
            Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
        }
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        BrikSectionHeader(title = "DEVELOPER")

        Surface(
            shape = RoundedCornerShape(28.dp),
            color = tone(0xFF1E1E24),
            modifier = Modifier
                .fillMaxWidth()
                .border(
                    width = 1.5.dp,
                    color = accent.copy(alpha = 0.35f),
                    shape = RoundedCornerShape(28.dp),
                ),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = tone(0xFF141418),
                        shadowElevation = 4.dp,
                        modifier = Modifier.size(64.dp),
                    ) {
                        Image(
                            painter = painterResource(R.drawable.avatar_hotaro),
                            contentDescription = "Hotaro Avatar",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape),
                        )
                    }

                    Spacer(Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "Hotaro",
                                style = MaterialTheme.typography.titleLarge.copy(
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = (-0.3).sp,
                                ),
                                color = AppText,
                            )
                            Surface(
                                shape = CircleShape,
                                color = accent,
                            ) {
                                Text(
                                    text = "CREATOR",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold,
                                    ),
                                    color = Color.Black,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = "@Hotaro26",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = accent,
                        )

                        Spacer(Modifier.height(2.dp))

                        Text(
                            text = "Cadence · GPL-3.0",
                            style = MaterialTheme.typography.bodySmall,
                            color = AppMuted,
                        )
                    }
                }

                Spacer(Modifier.height(14.dp))

                Text(
                    text = "Crafting minimalist, high-performance privacy utilities and system controllers for Android.",
                    style = MaterialTheme.typography.bodySmall,
                    color = AppMuted,
                    lineHeight = 18.sp,
                )

                Spacer(Modifier.height(16.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    FilledTonalIconButton(
                        onClick = { openUrl("https://aki101.in") },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = tone(0xFF2B2B34),
                            contentColor = AppText,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_globe),
                            contentDescription = "Website (aki101.in)",
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { openUrl("https://www.pinterest.com/hotaro26/") },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = tone(0xFF2B2B34),
                            contentColor = AppText,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_pinterest),
                            contentDescription = "Pinterest (hotaro26)",
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    FilledTonalIconButton(
                        onClick = { openUrl("https://github.com/Hotaro26/Cadence") },
                        shape = CircleShape,
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = accent.copy(alpha = 0.22f),
                            contentColor = accent,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(46.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_github),
                            contentDescription = "GitHub (Hotaro26)",
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }
        }
    }
}
