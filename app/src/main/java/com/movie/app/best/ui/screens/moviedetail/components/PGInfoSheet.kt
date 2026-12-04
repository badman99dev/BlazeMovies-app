package com.movie.app.best.ui.screens.moviedetail.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Translate
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.movie.app.best.data.model.ParentsGuideCategory
import com.movie.app.best.data.settings.AiSettings
import com.movie.app.best.data.settings.PGSettings
import com.movie.app.best.ui.screens.settings.MakkhanSwitch

private val SheetBg = Color(0xFF000000)
private val SheetSurface = Color(0xFF0A0A0A)
private val Hair = Color(0xFF26262B)
private val Txt = Color(0xFFF4F4F5)
private val Body01 = Color(0xFFD8D8DE)
private val Muted = Color(0xFF71717A)
private val Accent = Color(0xFFE50914)
private val Severe = Color(0xFFE50914)
private val Moderate = Color(0xFFF59E0B)
private val Mild = Color(0xFF22C55E)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PGInfoSheet(
    imdbId: String,
    onDismiss: () -> Unit,
    viewModel: PGInfoViewModel
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    var hideSpoilers by remember { mutableStateOf(PGSettings.isHideSpoilers(context)) }
    val translateEnabled = AiSettings.isConfigured(context) && AiSettings.isShowPgTranslate(context)

    LaunchedEffect(imdbId) { viewModel.open(imdbId) }

    DisposableEffect(Unit) {
        onDispose { viewModel.release() }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(SheetBg)
                .navigationBarsPadding()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 9.dp, bottom = 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF3A3A42))
                )
            }

            Header(
                rating = state.rating,
                ratingCountry = state.ratingCountry,
                hideSpoilers = hideSpoilers,
                onHideSpoilersChange = {
                    hideSpoilers = it
                    PGSettings.setHideSpoilers(context, it)
                },
                translateEnabled = translateEnabled && state.categories.isNotEmpty(),
                translatingAll = state.translatingAll,
                onTranslateAll = viewModel::translateAll
            )

            Box(
                modifier = Modifier
                    .padding(horizontal = 18.dp)
                    .fillMaxWidth()
                    .height(1.dp)
                    .background(Hair)
            )

            when {
                state.isLoading -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(220.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(color = Accent, strokeWidth = 3.dp, modifier = Modifier.size(34.dp))
                    }
                }

                state.error != null && state.categories.isEmpty() -> {
                    Column(
                        modifier = Modifier.fillMaxWidth().height(220.dp).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Text(state.error ?: "Couldn't load", color = Color(0xFFA1A1AA), fontSize = 13.sp)
                        TextButton(onClick = viewModel::retry) {
                            Text("Try again", color = Accent, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                state.categories.isEmpty() -> {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(200.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("No parents guide data available", color = Muted, fontSize = 13.sp)
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 540.dp)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                    ) {
                        state.categories.forEach { category ->
                            TimelineNode(
                                category = category,
                                hideSpoilers = hideSpoilers,
                                translateEnabled = translateEnabled,
                                translations = state.translations,
                                revealed = state.revealed,
                                onTranslate = viewModel::translate
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                }
            }

            Spacer(Modifier.height(10.dp))
        }
    }
}

@Composable
private fun Header(
    rating: String?,
    ratingCountry: String?,
    hideSpoilers: Boolean,
    onHideSpoilersChange: (Boolean) -> Unit,
    translateEnabled: Boolean,
    translatingAll: Boolean,
    onTranslateAll: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("PG Info", color = Txt, fontSize = 17.sp, fontWeight = FontWeight.ExtraBold)
            if (rating != null) {
                Spacer(Modifier.width(7.dp))
                RatingPill(country = ratingCountry ?: "IN", rating = rating)
            }
        }

        if (translateEnabled) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(99.dp))
                    .background(Accent.copy(alpha = 0.12f))
                    .border(1.dp, Accent.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
                    .clickable(enabled = !translatingAll) { onTranslateAll() }
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (translatingAll) {
                    CircularProgressIndicator(
                        color = Accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(12.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Translate all",
                        tint = Color(0xFFFF5252),
                        modifier = Modifier.size(13.dp)
                    )
                }
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Translate all",
                    color = Color(0xFFFF5252),
                    fontSize = 10.5.sp,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(Modifier.width(10.dp))
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            MakkhanSwitch(checked = hideSpoilers, onCheckedChange = onHideSpoilersChange)
            Spacer(Modifier.height(3.dp))
            Text("Hide Spoiler", color = Muted, fontSize = 8.5.sp, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun RatingPill(country: String, rating: String) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(Accent.copy(alpha = 0.12f))
            .border(1.dp, Accent.copy(alpha = 0.4f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = country,
            color = Accent,
            fontSize = 8.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 0.5.sp
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 5.dp)
                .width(1.dp)
                .height(9.dp)
                .background(Accent.copy(alpha = 0.35f))
        )
        Text(
            text = rating,
            color = Color(0xFFFF6B72),
            fontSize = 10.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
private fun TimelineNode(
    category: ParentsGuideCategory,
    hideSpoilers: Boolean,
    translateEnabled: Boolean,
    translations: Map<String, PGInfoViewModel.TranslateState>,
    revealed: Set<String>,
    onTranslate: (String) -> Unit
) {
    val severity = overallSeverity(category)
    val color = sevColor(severity)

    Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
        Box(modifier = Modifier.width(9.dp).fillMaxHeight()) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .width(1.5.dp)
                    .fillMaxHeight()
                    .background(Hair)
            )
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 4.dp)
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }

        Spacer(Modifier.width(10.dp))

        Column(modifier = Modifier.weight(1f).padding(bottom = 16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = prettyCategory(category.category),
                    color = Txt,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.weight(1f)
                )
                SeverityPill(severity)
            }
            Spacer(Modifier.height(2.dp))
            category.reviews.forEach { review ->
                ReviewRow(
                    text = review.text,
                    isSpoiler = review.isSpoiler,
                    hideSpoilers = hideSpoilers,
                    translateEnabled = translateEnabled,
                    translateState = translations[review.text],
                    revealed = review.text in revealed,
                    onTranslate = { onTranslate(review.text) }
                )
            }
        }
    }
}

@Composable
private fun ReviewRow(
    text: String,
    isSpoiler: Boolean,
    hideSpoilers: Boolean,
    translateEnabled: Boolean,
    translateState: PGInfoViewModel.TranslateState?,
    revealed: Boolean,
    onTranslate: () -> Unit
) {
    var spoilerRevealed by remember(text) { mutableStateOf(false) }
    var showTranslation by remember(text) { mutableStateOf(false) }

    LaunchedEffect(translateState?.text, revealed) {
        if (translateState?.text != null && revealed) showTranslation = true
    }

    val hidden = isSpoiler && hideSpoilers && !spoilerRevealed

    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 5.dp)) {
        Column(modifier = Modifier.weight(1f)) {
            if (isSpoiler) {
                Text(
                    text = "SPOILER",
                    color = Moderate,
                    fontSize = 8.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 0.6.sp,
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Moderate.copy(alpha = 0.12f))
                        .border(1.dp, Moderate.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                )
                Spacer(Modifier.height(4.dp))
            }

            Box(modifier = Modifier.fillMaxWidth()) {
                Text(text = text, color = Body01, fontSize = 12.sp, lineHeight = 17.sp)
                if (hidden) {
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clip(RoundedCornerShape(6.dp))
                            .background(SheetSurface)
                            .clickable { spoilerRevealed = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Spoiler · tap to reveal",
                            color = Moderate,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            if (showTranslation && translateState?.text != null) {
                Spacer(Modifier.height(6.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Accent.copy(alpha = 0.08f))
                        .padding(8.dp)
                ) {
                    Text(
                        text = translateState.text,
                        color = Color(0xFFF0C9CB),
                        fontSize = 12.sp,
                        lineHeight = 17.sp
                    )
                }
            }

            if (translateState?.error == true) {
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Translation failed — tap the icon to retry",
                    color = Muted,
                    fontSize = 10.5.sp
                )
            }
        }

        Spacer(Modifier.width(8.dp))

        val hasText = translateState?.text != null
        if (translateEnabled) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (hasText && showTranslation) Accent.copy(alpha = 0.16f) else Color(0xFF1B1B22))
                    .border(
                        width = 1.dp,
                        color = if (hasText && showTranslation) Accent.copy(alpha = 0.5f) else Color(0xFF2B2B33),
                        shape = RoundedCornerShape(8.dp)
                    )
                    .clickable(enabled = translateState?.isLoading != true) {
                        if (hasText || translateState?.error == true) showTranslation = !showTranslation
                        else if (translateState?.isLoading != true) onTranslate()
                    },
                contentAlignment = Alignment.Center
            ) {
                if (translateState?.isLoading == true) {
                    CircularProgressIndicator(
                        color = Accent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(14.dp)
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Translate,
                        contentDescription = "Translate",
                        tint = if (hasText && showTranslation) Color(0xFFFF5252) else Color(0xFF8B8B95),
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeverityPill(level: String) {
    val color = sevTextColor(level)
    Text(
        text = level.uppercase(),
        color = color,
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.5.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(99.dp))
            .background(sevColor(level).copy(alpha = 0.14f))
            .border(1.dp, sevColor(level).copy(alpha = 0.35f), RoundedCornerShape(99.dp))
            .padding(horizontal = 8.dp, vertical = 3.dp)
    )
}

private fun sevRank(level: String): Int = when (level.lowercase()) {
    "severe" -> 3
    "moderate" -> 2
    else -> 1
}

private fun overallSeverity(category: ParentsGuideCategory): String =
    category.severityBreakdowns.maxByOrNull { sevRank(it.severityLevel) }?.severityLevel
        ?: "Mild"

private fun sevColor(level: String): Color = when (level.lowercase()) {
    "severe" -> Severe
    "moderate" -> Moderate
    else -> Mild
}

private fun sevTextColor(level: String): Color = when (level.lowercase()) {
    "severe" -> Color(0xFFFF6B72)
    "moderate" -> Color(0xFFFFC46B)
    else -> Color(0xFF7BE09C)
}

private fun prettyCategory(raw: String): String = when (raw.uppercase()) {
    "SEXUAL_CONTENT" -> "Sexual Content"
    "VIOLENCE" -> "Violence"
    "PROFANITY" -> "Profanity"
    "ALCOHOL_DRUGS" -> "Alcohol & Drugs"
    "FRIGHTENING_INTENSE_SCENES" -> "Frightening & Intense Scenes"
    else -> raw.split("_").joinToString(" ") { word ->
        word.lowercase().replaceFirstChar { it.uppercase() }
    }
}