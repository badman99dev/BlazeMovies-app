package com.movie.app.best.ui.screens.moviedetail.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.data.remote.StreamRequestApiResponse
import com.movie.app.best.util.AppSoundHelper
import kotlinx.coroutines.launch

/**
 * YouTube-style curved "share" arrow (points right, sweeping tail).
 */
private val YoutubeShareIcon: ImageVector by lazy {
    val nodes = PathParser().parsePathString(
        "M13 5.5v-2a1 1 0 0 1 1.7-.7l6.5 6.5a1 1 0 0 1 0 1.4l-6.5 6.5a1 1 0 0 1-1.7-.7v-2.2" +
            "c-4.6.1-7.4 1.4-9.3 4.1-.5.7-1.6.4-1.6-.5C2.1 11.8 5.6 6 13 5.5z"
    ).toNodes()
    ImageVector.Builder(
        name = "YoutubeShare",
        defaultWidth = 24.dp,
        defaultHeight = 24.dp,
        viewportWidth = 24f,
        viewportHeight = 24f
    ).apply {
        addPath(pathData = nodes, fill = SolidColor(Color.White))
    }.build()
}

@Composable
fun DetailActionButtons(
    hasStream: Boolean,
    streamRequested: Boolean,
    isInMyList: Boolean,
    isLiked: Boolean,
    hasDownloadLinks: Boolean = true,
    isSeries: Boolean = false,
    alwaysShowWatch: Boolean = false,
    youtubeId: String = "",
    modifier: Modifier = Modifier,
    onPlayClick: () -> Unit,
    onDownloadClick: () -> Unit,
    onMyListClick: () -> Unit,
    onLikeClick: () -> Unit,
    onRequestStream: () -> Unit,
    onCommentClick: () -> Unit = {},
    onShareClick: () -> Unit = {},
    onTrailerClick: () -> Unit = {}
) {
    val screenWidth = LocalConfiguration.current.screenWidthDp.dp
    val compact = screenWidth < 380.dp
    val iconSize = if (compact) 21.dp else 23.dp
    val labelSize = if (compact) 8.5.sp else 9.sp
    val watchLabel = if (screenWidth < 340.dp) "Watch" else "Watch Now"

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
    ) {
        // ── Row A: Watch + Download (big pill buttons) ─────────
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (hasStream || isSeries || alwaysShowWatch) {
                val playBg = Brush.linearGradient(colors = listOf(Color(0xFFE50914), Color(0xFFB71C1C)))
                val playBorder = Brush.linearGradient(colors = listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFFFF5252)))

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(playBg)
                        .border(width = 1.dp, brush = playBorder, shape = RoundedCornerShape(24.dp))
                        .clickable { onPlayClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.PlayArrow, null, modifier = Modifier.size(22.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text(watchLabel, fontWeight = FontWeight.Bold, fontSize = if (compact) 13.5.sp else 15.sp, color = Color.White, maxLines = 1)
                    }
                }
            } else {
                val capsuleBg = if (streamRequested) {
                    Brush.linearGradient(colors = listOf(Color(0xFF1B5E20).copy(alpha = 0.5f), Color(0xFF2E7D32).copy(alpha = 0.3f)))
                } else {
                    Brush.linearGradient(colors = listOf(Color(0xFFE50914), Color(0xFFB71C1C)))
                }
                val borderBrush = if (streamRequested) {
                    Brush.linearGradient(colors = listOf(Color(0xFF4CAF50).copy(alpha = 0.6f), Color(0xFF81C784).copy(alpha = 0.3f)))
                } else {
                    Brush.linearGradient(colors = listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFFFF5252)))
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(capsuleBg)
                        .border(
                            width = if (!streamRequested) 1.dp else 0.5.dp,
                            brush = borderBrush,
                            shape = RoundedCornerShape(24.dp)
                        )
                        .clickable(enabled = !streamRequested) { onRequestStream() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (streamRequested) {
                            Icon(Icons.Default.CheckCircle, null, modifier = Modifier.size(18.dp), tint = Color(0xFF81C784))
                        } else {
                            Icon(Icons.Default.SmartDisplay, null, modifier = Modifier.size(20.dp), tint = Color.White)
                        }
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (streamRequested) "Requested ✓" else "Request Stream",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = if (streamRequested) Color(0xFFA5D6A7) else Color.White
                        )
                    }
                }
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(Color(0xFF17171D))
                    .border(width = 1.dp, color = Color.White.copy(alpha = 0.14f), shape = RoundedCornerShape(24.dp))
                    .clickable(enabled = hasDownloadLinks) { if (hasDownloadLinks) onDownloadClick() },
                contentAlignment = Alignment.Center
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Download,
                        null,
                        modifier = Modifier.size(20.dp),
                        tint = if (hasDownloadLinks) Color(0xFFE9ECF1) else Color.Gray.copy(alpha = 0.5f)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Download",
                        fontWeight = FontWeight.Bold,
                        fontSize = if (compact) 13.5.sp else 15.sp,
                        color = if (hasDownloadLinks) Color(0xFFE9ECF1) else Color.Gray.copy(alpha = 0.5f),
                        maxLines = 1
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        // ── Row B: Like · My List · Comment · Share · Trailer ──
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalAlignment = Alignment.Top
        ) {
            AnimatedActionIconButton(
                modifier = Modifier.weight(1f),
                icon = if (isLiked) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                label = if (isLiked) "Liked" else "Like",
                isActive = isLiked,
                activeTint = Color(0xFFFF1744),
                iconSize = iconSize,
                labelSize = labelSize,
                onClick = onLikeClick
            )

            AnimatedActionIconButton(
                modifier = Modifier.weight(1f),
                icon = if (isInMyList) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                label = if (isInMyList) "Saved" else "My List",
                isActive = isInMyList,
                activeTint = Color(0xFFE50914),
                iconSize = iconSize,
                labelSize = labelSize,
                onClick = onMyListClick
            )

            ActionIconButton(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.ChatBubbleOutline,
                label = "Comment",
                tint = Color.White.copy(alpha = 0.85f),
                iconSize = iconSize,
                labelSize = labelSize,
                onClick = onCommentClick
            )

            ShareActionButton(
                modifier = Modifier.weight(1f),
                iconSize = iconSize,
                labelSize = labelSize,
                onClick = onShareClick
            )

            if (youtubeId.isNotBlank()) {
                ActionIconButton(
                    modifier = Modifier.weight(1f),
                    icon = Icons.Outlined.PlayCircleOutline,
                    label = "Trailer",
                    tint = Color(0xFFFF4B53),
                    iconSize = iconSize,
                    labelSize = labelSize,
                    onClick = onTrailerClick
                )
            }
        }
    }
}

@Composable
private fun AnimatedActionIconButton(
    icon: ImageVector,
    label: String,
    isActive: Boolean,
    activeTint: Color,
    modifier: Modifier = Modifier,
    inactiveTint: Color = Color.White.copy(alpha = 0.85f),
    hasBurstEffect: Boolean = true,
    iconSize: Dp = 26.dp,
    labelSize: TextUnit = 10.sp,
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
        label = "tintColor"
    )

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier.size(44.dp),
            contentAlignment = Alignment.Center
        ) {
            // Radial halo burst ring on active transition
            if (burstAlpha.value > 0.01f) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .graphicsLayer {
                            scaleX = burstScale.value
                            scaleY = burstScale.value
                            alpha = burstAlpha.value
                        }
                        .border(
                            width = 2.dp,
                            color = activeTint,
                            shape = CircleShape
                        )
                )
            }

            IconButton(
                onClick = {
                    val willBeActive = !isActive
                    // 1. Instantaneous low-latency Facebook pop sound
                    AppSoundHelper.playPopSound(context, willBeActive)
                    // 2. Tactile haptic feedback
                    AppSoundHelper.triggerHapticFeedback(context, willBeActive)
                    // 3. Crisp Spring Pop animation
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
                            launch {
                                burstScale.animateTo(1.75f, tween(320, easing = FastOutSlowInEasing))
                            }
                            launch {
                                burstAlpha.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
                            }
                        }
                    }
                    onClick()
                },
                modifier = Modifier
                    .size(44.dp)
                    .graphicsLayer {
                        scaleX = scale.value
                        scaleY = scale.value
                    }
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = tint,
                    modifier = Modifier.size(iconSize)
                )
            }
        }

        Text(
            text = label,
            color = tint.copy(alpha = 0.85f),
            fontSize = labelSize,
            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium
        )
    }
}

@Composable
private fun ActionIconButton(
    icon: ImageVector,
    label: String,
    tint: Color = Color.White,
    modifier: Modifier = Modifier,
    iconSize: Dp = 26.dp,
    labelSize: TextUnit = 10.sp,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        IconButton(
            onClick = onClick,
            modifier = Modifier.size(44.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(iconSize))
        }
        Text(
            text = label,
            color = tint.copy(alpha = 0.75f),
            fontSize = labelSize,
            fontWeight = FontWeight.Medium
        )
    }
}

/**
 * YouTube-style Share button: soft rounded capsule behind a curved share arrow.
 */
@Composable
private fun ShareActionButton(
    modifier: Modifier = Modifier,
    iconSize: Dp = 23.dp,
    labelSize: TextUnit = 9.sp,
    onClick: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = modifier
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.05f))
                    )
                )
                .border(width = 1.dp, color = Color.White.copy(alpha = 0.16f), shape = RoundedCornerShape(14.dp))
                .clickable { onClick() },
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = YoutubeShareIcon,
                contentDescription = "Share",
                tint = Color.White,
                modifier = Modifier.size(iconSize)
            )
        }
        Text(
            text = "Share",
            color = Color.White.copy(alpha = 0.85f),
            fontSize = labelSize,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
fun StreamRequestWaitingPopup() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A).copy(alpha = 0.95f), RoundedCornerShape(20.dp))
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = Icons.Default.SmartDisplay,
                contentDescription = null,
                tint = Color(0xFFE50914),
                modifier = Modifier.size(48.dp)
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Submitting request...",
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Please wait a moment...",
                color = Color.White.copy(alpha = 0.6f),
                fontSize = 13.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 18.sp
            )
            Spacer(Modifier.height(16.dp))
            CircularProgressIndicator(
                color = Color(0xFFE50914),
                modifier = Modifier.size(32.dp)
            )
        }
    }
}

@Composable
fun StreamRequestResultModal(
    result: StreamRequestApiResponse,
    isModerator: Boolean = false,
    onDismiss: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF1A1A1A).copy(alpha = 0.97f), RoundedCornerShape(20.dp))
            .padding(24.dp)
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            if (result.already_requested) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFFFF9800),
                    modifier = Modifier.size(40.dp)
                )
            } else if (result.has_stream) {
                Icon(
                    imageVector = Icons.Default.PlayCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(40.dp)
                )
            } else {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = Color(0xFF4CAF50),
                    modifier = Modifier.size(40.dp)
                )
            }

            Spacer(Modifier.height(12.dp))

            Text(
                text = when {
                    result.already_requested -> "Already Requested"
                    result.has_stream -> "Stream Available!"
                    else -> "Request Submitted!"
                },
                color = Color.White,
                fontSize = 20.sp,
                fontWeight = FontWeight.Bold
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = when {
                    result.already_requested -> "You have already submitted a stream request for this content."
                    result.has_stream -> "This content already has a stream available. Hit Play Now!"
                    result.tier == "vip_user" && result.skynet?.get("triggered") == true -> "VIP request submitted! Processing has been triggered. 🚀"
                    result.tier == "vip_user" -> "VIP request submitted! Processing trigger failed — vote registered."
                    result.tier == "moderator" && result.skynet?.get("triggered") == true -> "Moderator request submitted! Force processing triggered. 🛡️"
                    result.tier == "moderator" -> "Moderator request submitted! Force trigger encountered an issue."
                    else -> "Stream request submitted! We will notify you when ready."
                },
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                lineHeight = 19.sp
            )

            if (!result.already_requested && !result.has_stream) {
                Spacer(Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.HowToVote, null, modifier = Modifier.size(16.dp), tint = Color(0xFFFF9800))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${result.request_count} requests so far",
                        color = Color(0xFFFF9800),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            if (isModerator && result.skynet != null) {
                Spacer(Modifier.height(16.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(Modifier.height(12.dp))

                Text(
                    text = "Skynet Response",
                    color = Color(0xFF7C4DFF),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.align(Alignment.Start)
                )

                Spacer(Modifier.height(6.dp))

                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF0D0D0D))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        val httpCode = result.skynet["http_code"]
                        val triggered = result.skynet["triggered"]
                        val error = result.skynet["error"]

                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("Triggered:", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                            Text(
                                if (triggered == true) "✅ Yes" else "❌ No",
                                color = if (triggered == true) Color(0xFF4CAF50) else Color(0xFFFF5252),
                                fontSize = 11.sp, fontWeight = FontWeight.Bold
                            )
                        }
                        if (httpCode != null) {
                            Spacer(Modifier.height(4.dp))
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("HTTP:", color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp)
                                Text("$httpCode", color = Color.White.copy(alpha = 0.8f), fontSize = 11.sp)
                            }
                        }
                        if (error != null) {
                            Spacer(Modifier.height(4.dp))
                            Text("Error: $error", color = Color(0xFFFF8A80), fontSize = 11.sp)
                        }

                        val response = result.skynet["response"]
                        if (response is Map<*, *>) {
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = com.google.gson.Gson().toJson(response),
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 10.sp,
                                lineHeight = 14.sp,
                                maxLines = 10
                            )
                        }
                    }
                }

                if (result.skynet_debug.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    result.skynet_debug.forEach { dbg ->
                        Text(
                            text = "→ $dbg",
                            color = Color.White.copy(alpha = 0.4f),
                            fontSize = 10.sp
                        )
                    }
                }
            }

            Spacer(Modifier.height(16.dp))

            Button(
                onClick = onDismiss,
                modifier = Modifier.fillMaxWidth().height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))
            ) {
                Text("Done", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}