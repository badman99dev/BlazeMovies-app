package com.movie.app.best.ui.screens.moviedetail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.data.model.ImdbInterest
import com.movie.app.best.data.model.MovieDetails

private val NeonChipColors = listOf(
    Color(0xFFE50914) to Color(0xFFFF7A83),
    Color(0xFF7C4DFF) to Color(0xFFB388FF),
    Color(0xFF00BFA5) to Color(0xFF4DE0C8),
    Color(0xFFFF6D00) to Color(0xFFFFB74D),
    Color(0xFF2979FF) to Color(0xFF82B1FF),
    Color(0xFFC2185B) to Color(0xFFF48FB1)
)

private data class InterestChipItem(
    val text: String,
    val interestId: String = "",
    val interestName: String = ""
)

/**
 * Horizontally scrollable row of interest capsules (neon-outline style).
 * Falls back to the classic quality / audio / language / country chips when
 * no interest data is available. No section label is shown.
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
        itemsIndexed(items) { index, item ->
            val (border, text) = NeonChipColors[index % NeonChipColors.size]
            InterestChip(
                text        = item.text,
                borderColor = border,
                textColor   = text,
                onClick     = if (item.interestId.isNotBlank()) {
                    { onInterestClick(item.interestId, item.interestName) }
                } else null
            )
        }
    }
}

@Composable
private fun InterestChip(
    text: String,
    borderColor: Color,
    textColor: Color,
    onClick: (() -> Unit)?
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(20.dp))
            .background(borderColor.copy(alpha = 0.14f))
            .border(width = 1.5.dp, color = borderColor, shape = RoundedCornerShape(20.dp))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 14.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .clip(CircleShape)
                .background(borderColor)
        )
        Spacer(Modifier.width(6.dp))
        Text(
            text       = text,
            color      = textColor,
            fontSize   = 12.5.sp,
            fontWeight = FontWeight.Bold,
            maxLines   = 1
        )
    }
}