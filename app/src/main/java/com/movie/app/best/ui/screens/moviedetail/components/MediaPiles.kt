package com.movie.app.best.ui.screens.moviedetail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import com.movie.app.best.data.settings.UnblurSettings
import com.movie.app.best.data.settings.UnblurState
import com.movie.app.best.ui.components.BlurOverlay
import com.movie.app.best.ui.components.CardDeckViewer
import com.movie.app.best.ui.components.InlineUnblurWrap

private data class DeckTarget(val title: String, val items: List<String>)

/**
 * A "Media" row with two overlapping card piles, half-width each.
 * Left = backend screenshots, right = TMDB images.
 * The piles are static on the page; tapping one opens an interactive deck.
 */
@Composable
fun MediaPiles(
    screenshots: List<String>,
    images: List<String>,
    shouldBlur: Boolean = false,
    unblurKey: String? = null,
    modifier: Modifier = Modifier
) {
    if (screenshots.isEmpty() && images.isEmpty()) return

    val blur = shouldBlur && !UnblurState.isRevealed(unblurKey)

    var target by remember { mutableStateOf<DeckTarget?>(null) }
    target?.let { t ->
        CardDeckViewer(
            title = t.title,
            items = t.items,
            shouldBlur = blur,
            onDismiss = { target = null }
        )
    }

    Column(modifier.fillMaxWidth()) {
        DetailSectionTitle(title = "Media")
        val rowContent: @Composable () -> Unit = {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MediaPile(
                    label = "Screenshots",
                    previews = screenshots,
                    shouldBlur = blur,
                    onClick = { if (screenshots.isNotEmpty()) target = DeckTarget("Screenshots", screenshots) },
                    modifier = Modifier.weight(1f)
                )
                MediaPile(
                    label = "Images",
                    previews = images,
                    shouldBlur = blur,
                    onClick = { if (images.isNotEmpty()) target = DeckTarget("Images", images) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
        if (shouldBlur && unblurKey != null && UnblurSettings.cachedEnabled) {
            InlineUnblurWrap(unblurKey = unblurKey, enabled = true) { rowContent() }
        } else {
            rowContent()
        }
        Spacer(Modifier.height(10.dp))
    }
}

@Composable
private fun MediaPile(
    label: String,
    previews: List<String>,
    shouldBlur: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val count = previews.size
    Box(
        modifier
            .height(178.dp)
            .clip(RoundedCornerShape(16.dp))
            .background(Brush.verticalGradient(listOf(Color(0xFF17171E), Color(0xFF0B0B0F))))
            .border(1.dp, Color(0xFF232329), RoundedCornerShape(16.dp))
            .clickable(enabled = count > 0, onClick = onClick)
    ) {
        Box(
            Modifier
                .fillMaxSize()
                .padding(bottom = 28.dp),
            contentAlignment = Alignment.Center
        ) {
            val n = minOf(3, previews.size)
            for (k in 0 until n) {
                val rot = (k - (n - 1) / 2f) * 7f
                val dxDp = (k - (n - 1) / 2f) * 16f
                MiniStill(
                    url = previews[k],
                    shouldBlur = shouldBlur,
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .aspectRatio(16f / 9f)
                        .zIndex(10f - k)
                        .graphicsLayer {
                            translationX = dxDp.dp.toPx()
                            rotationZ = rot
                        }
                )
            }
            if (n == 0) {
                Box(
                    Modifier
                        .fillMaxWidth(0.78f)
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(11.dp))
                        .background(Color(0xFF111116))
                        .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(11.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        Modifier
                            .size(26.dp)
                            .clip(RoundedCornerShape(50))
                            .background(Color.White.copy(alpha = 0.08f))
                    )
                }
            }
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f))))
                .padding(horizontal = 11.dp, vertical = 9.dp)
        ) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = label,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                CountChip(count)
            }
        }
    }
}

@Composable
private fun MiniStill(
    url: String,
    shouldBlur: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier
            .clip(RoundedCornerShape(11.dp))
            .background(Color(0xFF0C0C10))
            .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(11.dp))
    ) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .blur(14.dp)
        )
        Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.2f)))
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .then(if (shouldBlur) Modifier.blur(12.dp) else Modifier)
        )
        if (shouldBlur) {
            BlurOverlay(shouldBlur = true, modifier = Modifier.fillMaxSize())
        }
    }
}

@Composable
private fun CountChip(count: Int) {
    Box(
        Modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.55f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .padding(horizontal = 8.dp, vertical = 2.dp)
    ) {
        Text(
            text = count.toString(),
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}