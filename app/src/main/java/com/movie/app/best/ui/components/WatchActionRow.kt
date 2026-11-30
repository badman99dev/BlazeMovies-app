package com.movie.app.best.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.util.AppSoundHelper
import kotlinx.coroutines.launch

/**
 * Compact quick-action row for the watch screens: Like · My List · Share · Comment.
 * Placed under the title/year row and above the storyline. Mirrors the animated
 * action buttons used on the detail screens (pop sound + haptic + burst ring).
 */
@Composable
fun WatchActionRow(
    isLiked: Boolean,
    isInMyList: Boolean,
    onLikeClick: () -> Unit,
    onMyListClick: () -> Unit,
    onShareClick: () -> Unit,
    onCommentClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WatchActionButton(
            modifier = Modifier.weight(1f),
            icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            label = if (isLiked) "Liked" else "Like",
            isActive = isLiked,
            activeTint = Color(0xFFFF1744),
            onClick = onLikeClick
        )
        WatchActionButton(
            modifier = Modifier.weight(1f),
            icon = if (isInMyList) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
            label = if (isInMyList) "Saved" else "My List",
            isActive = isInMyList,
            activeTint = Color(0xFFE50914),
            onClick = onMyListClick
        )
        WatchActionButton(
            modifier = Modifier.weight(1f),
            icon = Icons.Default.Share,
            label = "Share",
            isActive = false,
            activeTint = Color.White,
            hasBurstEffect = false,
            onClick = onShareClick
        )
        WatchActionButton(
            modifier = Modifier.weight(1f),
            icon = Icons.Outlined.ChatBubbleOutline,
            label = "Comment",
            isActive = false,
            activeTint = Color.White,
            hasBurstEffect = false,
            onClick = onCommentClick
        )
    }
}

@Composable
private fun WatchActionButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    activeTint: Color,
    modifier: Modifier = Modifier,
    inactiveTint: Color = Color.White.copy(alpha = 0.85f),
    hasBurstEffect: Boolean = true,
    onClick: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val scale = remember { Animatable(1f) }
    val burstScale = remember { Animatable(0.4f) }
    val burstAlpha = remember { Animatable(0f) }

    val tint by animateColorAsState(
        targetValue = if (isActive) activeTint else inactiveTint,
        animationSpec = tween(durationMillis = 200),
        label = "watchActionTint"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.size(40.dp),
            contentAlignment = Alignment.Center
        ) {
            if (burstAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .graphicsLayer {
                            scaleX = burstScale.value
                            scaleY = burstScale.value
                            alpha = burstAlpha.value
                        }
                        .border(width = 2.dp, color = activeTint, shape = CircleShape)
                )
            }

            IconButton(
                onClick = {
                    val willBeActive = !isActive
                    AppSoundHelper.playPopSound(context, willBeActive)
                    AppSoundHelper.triggerHapticFeedback(context, willBeActive)
                    scope.launch {
                        scale.animateTo(0.72f, tween(70, easing = FastOutSlowInEasing))
                        launch {
                            scale.animateTo(
                                targetValue = 1f,
                                animationSpec = spring(
                                    dampingRatio = Spring.DampingRatioMediumBouncy,
                                    stiffness = Spring.StiffnessLow
                                )
                            )
                        }
                        if (hasBurstEffect && willBeActive) {
                            burstScale.snapTo(0.4f)
                            burstAlpha.snapTo(0.85f)
                            launch { burstScale.animateTo(1.75f, tween(320, easing = FastOutSlowInEasing)) }
                            launch { burstAlpha.animateTo(0f, tween(320, easing = FastOutSlowInEasing)) }
                        }
                    }
                    onClick()
                },
                modifier = Modifier
                    .size(40.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(21.dp)
                )
            }
        }

        Text(
            text = label,
            color = tint.copy(alpha = 0.85f),
            fontSize = 10.sp,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
        )
    }
}
