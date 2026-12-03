package com.movie.app.best.ui.screens.home.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.movie.app.best.data.model.SliderItem
import com.movie.app.best.util.SliderKind
import com.movie.app.best.util.SliderLink
import com.movie.app.best.ui.components.PressGlowBorder
import com.movie.app.best.ui.components.PressGlowRed
import com.movie.app.best.ui.components.rememberPremiumPress
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Big home hero slider — sits between the Live TV row and Trending.
 *
 * Portrait poster drawn with ContentScale.Crop (fixed card, zoom + centre-crop) so any
 * image resolution fits without stretching. Right-side glass actions and the watch
 * control depend on the item's deep link:
 *   movie/series   -> Share + My List + white Play
 *   sports         -> "Watch Live" pill with a red dot
 *   anything else  -> plain tappable card
 * Optional title is overlaid bottom-left on the poster; middle/small text render under
 * the card, then the dot indicator.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomeSliderSection(
    items: List<SliderItem>,
    onItemClick: (SliderItem) -> Unit,
    onShareClick: (SliderItem) -> Unit,
    onAddToListClick: (SliderItem) -> Unit,
    onWatchClick: (SliderItem) -> Unit,
    onPageChanged: (Int) -> Unit,
    onPosterBottom: (Float) -> Unit = {},
    bookmarkedSlugs: Set<String> = emptySet(),
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val count = items.size
    val infinite = count > 1
    // Start near the middle of a huge virtual page range so the user can swipe
    // left/right forever (the first slide's left neighbour is the last slide).
    val initialPage = remember(count) {
        if (count > 1) {
            val mid = Int.MAX_VALUE / 2
            mid - (mid % count)
        } else 0
    }
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { if (infinite) Int.MAX_VALUE else 1 }
    )
    val scope = rememberCoroutineScope()

    LaunchedEffect(pagerState, count) {
        snapshotFlow { pagerState.currentPage }.collect { p ->
            onPageChanged(if (infinite) p % count else 0)
        }
    }

    LaunchedEffect(count) {
        if (count <= 1) return@LaunchedEffect
        while (true) {
            delay(6_000)
            pagerState.animateScrollToPage(
                pagerState.currentPage + 1,
                animationSpec = tween(700, easing = FastOutSlowInEasing)
            )
        }
    }

    Column(modifier = modifier.fillMaxWidth().padding(top = 6.dp, bottom = 10.dp)) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 64.dp),
            pageSpacing = 16.dp,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            val item = items[page % count]
            SliderCard(
                item = item,
                onClick = { onItemClick(item) },
                onShareClick = { onShareClick(item) },
                onAddToListClick = { onAddToListClick(item) },
                onWatchClick = { onWatchClick(item) },
                onPosterBottom = onPosterBottom,
                isBookmarked = bookmarkedSlugs.contains(SliderLink.parse(item.deepLink).slug)
            )
        }

        // Dot indicator sits BELOW the poster (image ke andar sirf text rehta hai).
        val currentReal = if (infinite) pagerState.currentPage % count else 0
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 10.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(count) { index ->
                val selected = currentReal == index
                val w by animateDpAsState(
                    targetValue = if (selected) 18.dp else 6.dp,
                    animationSpec = tween(220),
                    label = "slider_dot_$index"
                )
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .size(width = w, height = 6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(if (selected) Color.White else Color.White.copy(alpha = 0.55f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            scope.launch {
                                val target = pagerState.currentPage + (index - currentReal)
                                pagerState.animateScrollToPage(target, animationSpec = tween(400))
                            }
                        }
                )
            }
        }
    }
}

@Composable
private fun SliderCard(
    item: SliderItem,
    onClick: () -> Unit,
    onShareClick: () -> Unit,
    onAddToListClick: () -> Unit,
    onWatchClick: () -> Unit,
    onPosterBottom: (Float) -> Unit,
    isBookmarked: Boolean
) {
    val target = remember(item.deepLink) { SliderLink.parse(item.deepLink) }
    val isContent = target.isContent
    val isSports = target.kind == SliderKind.SPORTS

    Column(modifier = Modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.667f)
                .onGloballyPositioned { onPosterBottom(it.positionInRoot().y + it.size.height) }
                .clip(RoundedCornerShape(22.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onClick
                )
        ) {
            AsyncImage(
                model = item.imageUrl,
                contentDescription = item.title.ifBlank { null },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )

            // Bottom scrim keeps the overlaid title and the action buttons legible.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.45f to Color.Transparent,
                            1.0f to Color.Black.copy(alpha = 0.72f)
                        )
                    )
            )

            if (item.title.isNotBlank() || item.middleText.isNotBlank() || item.smallText.isNotBlank()) {
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = 18.dp, end = 92.dp, bottom = 16.dp)
                ) {
                    if (item.title.isNotBlank()) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.middleText.isNotBlank()) {
                        Spacer(Modifier.height(3.dp))
                        Text(
                            text = item.middleText,
                            color = Color.White.copy(alpha = 0.92f),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (item.smallText.isNotBlank()) {
                        Text(
                            text = item.smallText,
                            color = Color.White.copy(alpha = 0.70f),
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Right-side action stack.
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 18.dp),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (isContent) {
                    GlassActionButton(Icons.Default.Share, "Share", onShareClick)
                    GlassActionButton(
                        if (isBookmarked) Icons.Default.Check else Icons.Default.Add,
                        if (isBookmarked) "In My List" else "Add to My List",
                        onAddToListClick
                    )
                }
                when {
                    isContent -> PlayActionButton(onWatchClick)
                    isSports -> WatchLivePill(onWatchClick)
                }
            }
        }
    }
}

@Composable
private fun GlassActionButton(icon: ImageVector, description: String, onClick: () -> Unit) {
    val shape = RoundedCornerShape(15.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val press = rememberPremiumPress(interactionSource, shape)
    val tint by animateFloatAsState(
        targetValue = if (press.pressed) 1f else 0f,
        animationSpec = tween(140),
        label = "glass_action_tint"
    )
    val borderColor by animateColorAsState(
        targetValue = if (press.pressed) PressGlowBorder else Color.White.copy(alpha = 0.55f),
        animationSpec = tween(140),
        label = "glass_action_border"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .then(press.modifier)
            .clip(shape)
            .background(Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.32f), Color.White.copy(alpha = 0.12f))))
            .border(1.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color.White.copy(alpha = 0.42f), PressGlowRed.copy(alpha = 0.30f))
                    )
                )
                .alpha(tint)
        )
        Icon(icon, contentDescription = description, tint = Color.White, modifier = Modifier.size(22.dp))
    }
}

@Composable
private fun PlayActionButton(onClick: () -> Unit) {
    val shape = RoundedCornerShape(21.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val press = rememberPremiumPress(interactionSource, shape, glowElevation = 22.dp)
    val borderColor by animateColorAsState(
        targetValue = if (press.pressed) PressGlowBorder else Color.Transparent,
        animationSpec = tween(140),
        label = "play_border"
    )
    Box(
        modifier = Modifier
            .size(64.dp)
            .then(press.modifier)
            .clip(shape)
            .background(Color.White)
            .border(1.5.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            ),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            Icons.Default.PlayArrow,
            contentDescription = "Watch",
            tint = Color.Black,
            modifier = Modifier.size(40.dp)
        )
    }
}

@Composable
private fun WatchLivePill(onClick: () -> Unit) {
    val shape = RoundedCornerShape(24.dp)
    val interactionSource = remember { MutableInteractionSource() }
    val press = rememberPremiumPress(interactionSource, shape)
    val borderColor by animateColorAsState(
        targetValue = if (press.pressed) PressGlowBorder else Color.Transparent,
        animationSpec = tween(140),
        label = "watch_live_border"
    )
    Row(
        modifier = Modifier
            .then(press.modifier)
            .clip(shape)
            .background(Color.White)
            .border(1.5.dp, borderColor, shape)
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(9.dp)
                .clip(CircleShape)
                .background(Color(0xFFE50914))
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "Watch Live",
            color = Color.Black,
            fontSize = 14.sp,
            fontWeight = FontWeight.Bold
        )
    }
}
