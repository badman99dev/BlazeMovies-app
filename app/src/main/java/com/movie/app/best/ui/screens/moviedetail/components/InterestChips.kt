package com.movie.app.best.ui.screens.moviedetail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.data.model.ImdbInterest
import com.movie.app.best.data.model.MovieDetails

private val ChipRed = Color(0xFFE50914)
private val ChipTextRed = Color(0xFFFF5252)

private data class InterestChipItem(
    val text: String,
    val interestId: String = "",
    val interestName: String = ""
)

/**
 * Horizontally scrollable row of interest capsules (grey gradient, red text).
 * Clickable chips (valid interest id) get a red border; the rest a subtle grey
 * border. Falls back to the classic quality / audio / language / country chips
 * when no interest data is available. No section label is shown.
 */
@Composable
fun InterestChipsRow(
    interests: List<ImdbInterest> = emptyList(),
    fallbackMovie: MovieDetails? = null,
    onInterestClick: (String, String) -> Unit = { _, _ -> },
    modifier: Modifier = Modifier
) {
    val visible = interests
        .filter { it.name.isNotBlank() }
        .distinctBy { it.id.ifBlank { it.name } }

    val items = if (visible.isNotEmpty()) {
        visible.map { InterestChipItem(text = it.name, interestId = it.id, interestName = it.name) }
    } else {
        buildList {
            val m = fallbackMovie ?: return@buildList
            if (m.qualityLabel.isNotEmpty()) add(InterestChipItem(m.qualityLabel))
            if (m.audioLabel.isNotEmpty())   add(InterestChipItem(m.audioLabel))
            if (m.language.isNotEmpty())     add(InterestChipItem(m.language))
            if (m.country.isNotEmpty())      add(InterestChipItem(m.country))
        }
    }

    if (items.isEmpty()) return

    LazyRow(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        itemsIndexed(items) { _, item ->
            InterestChip(
                text    = item.text,
                onClick = if (item.interestId.isNotBlank()) {
                    { onInterestClick(item.interestId, item.interestName) }
                } else null
            )
        }
    }
}

@Composable
private fun InterestChip(
    text: String,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(
                Brush.linearGradient(
                    colorStops = arrayOf(
                        0f    to Color(0xFF2B2B2B),
                        0.82f to Color(0xFF6B6B6B),
                        1f    to Color(0xFFFFFFFF)
                    )
                )
            )
            .then(
                if (onClick != null)
                    Modifier.border(1.5.dp, ChipRed, RoundedCornerShape(20.dp))
                else
                    Modifier.border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(20.dp))
            )
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text       = text,
            color      = ChipTextRed,
            fontSize   = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines   = 1
        )
    }
}