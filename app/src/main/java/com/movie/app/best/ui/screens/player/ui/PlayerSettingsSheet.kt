package com.movie.app.best.ui.screens.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.Tracks
import com.movie.app.best.data.model.PlaybackOption
import com.movie.app.best.data.settings.LocalPlaybackSettings
import com.movie.app.best.ui.screens.player.extensions.getName
import com.movie.app.best.ui.screens.player.extensions.noRippleClickable
import com.movie.app.best.ui.screens.player.state.rememberPlaybackParametersState
import com.movie.app.best.ui.screens.player.state.rememberTracksState

/** One row in the player settings hub — icon + label + current value + chevron. */
data class PlayerSettingsItem(
    val type: OverlayViewType,
    val icon: ImageVector,
    val label: String,
    val value: String? = null,
)

/**
 * YouTube-style player settings hub. Tapping a row opens the matching selector
 * sheet (quality / speed / audio / subtitles / server / zoom / decoder).
 */
@Composable
fun BoxScope.PlayerSettingsSheet(
    modifier: Modifier = Modifier,
    show: Boolean,
    items: List<PlayerSettingsItem>,
    onItemClick: (OverlayViewType) -> Unit,
    onDismiss: () -> Unit,
) {
    OverlayView(modifier = modifier, show = show, title = "Settings", wrapContent = true) {
        Column(
            modifier = Modifier
                .verticalScroll(rememberScrollState())
                .sheetBottomInset()
                .padding(horizontal = 16.dp),
        ) {
            items.forEach { item ->
                SettingsRow(item = item, onClick = { onItemClick(item.type) })
            }
        }
    }
}

@Composable
fun BoxScope.PlayerSettingsHub(
    show: Boolean,
    player: Player,
    isInline: Boolean,
    decoderMode: LocalPlaybackSettings.Mode?,
    onDecoderModeSelected: ((LocalPlaybackSettings.Mode) -> Unit)?,
    customAudioTracks: List<String>?,
    selectedAudioTrack: String?,
    serverOptions: List<PlaybackOption>?,
    selectedServerOptionId: String?,
    onItemClick: (OverlayViewType) -> Unit,
    onDismiss: () -> Unit,
) {
    val playbackParamsState = rememberPlaybackParametersState(player)
    val audioTracksState = rememberTracksState(player, C.TRACK_TYPE_AUDIO)
    val textTracksState = rememberTracksState(player, C.TRACK_TYPE_TEXT)

    var tracksTick by remember { mutableStateOf(0) }
    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onTracksChanged(tracks: Tracks) {
                tracksTick++
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    val speedValue = run {
        val s = playbackParamsState.speed
        val rounded = (s * 100).toInt() / 100f
        if (rounded == rounded.toInt().toFloat()) "${rounded.toInt()}x" else "${rounded}x"
    }
    val audioValue = if (customAudioTracks != null) {
        selectedAudioTrack ?: "Default"
    } else {
        audioTracksState.tracks.withIndex().firstOrNull { it.value.isSelected }
            ?.let { it.value.mediaTrackGroup.getName(C.TRACK_TYPE_AUDIO, it.index) }
            ?: "Default"
    }
    val subtitleValue = textTracksState.tracks.withIndex().firstOrNull { it.value.isSelected }
        ?.let { it.value.mediaTrackGroup.getName(C.TRACK_TYPE_TEXT, it.index) }
        ?: "Off"
    val serverValue = serverOptions?.firstOrNull { it.id == selectedServerOptionId }?.label
        ?: serverOptions?.firstOrNull()?.label
    val qualityValue = remember(tracksTick, player) { qualityLabel(player) }

    val items = buildList {
        if (decoderMode == null) {
            add(PlayerSettingsItem(OverlayViewType.QUALITY_SELECTOR, Icons.Default.HighQuality, "Quality", qualityValue))
        }
        add(PlayerSettingsItem(OverlayViewType.PLAYBACK_SPEED, Icons.Default.Speed, "Playback speed", speedValue))
        add(PlayerSettingsItem(OverlayViewType.AUDIO_SELECTOR, Icons.Default.Audiotrack, "Audio track", audioValue))
        add(PlayerSettingsItem(OverlayViewType.SUBTITLE_SELECTOR, Icons.Default.ClosedCaption, "Subtitles", subtitleValue))
        if (isInline && !serverOptions.isNullOrEmpty()) {
            add(PlayerSettingsItem(OverlayViewType.SERVER_SELECTOR, Icons.Default.Storage, "Server source", serverValue))
        }
        if (decoderMode != null && onDecoderModeSelected != null) {
            add(PlayerSettingsItem(OverlayViewType.DECODER_SELECTOR, decoderMode.icon(), "Decoder", decoderMode.label))
        }
    }

    PlayerSettingsSheet(
        show = show,
        items = items,
        onItemClick = onItemClick,
        onDismiss = onDismiss,
    )
}

@Composable
private fun SettingsRow(item: PlayerSettingsItem, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .noRippleClickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Icon(
            imageVector = item.icon,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.9f),
            modifier = Modifier.size(24.dp),
        )
        Text(
            text = item.label,
            style = MaterialTheme.typography.bodyLarge,
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (!item.value.isNullOrBlank()) {
            Text(
                text = item.value,
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.55f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.End,
                modifier = Modifier.weight(1f),
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
            contentDescription = null,
            tint = Color.White.copy(alpha = 0.4f),
            modifier = Modifier.size(20.dp),
        )
    }
}