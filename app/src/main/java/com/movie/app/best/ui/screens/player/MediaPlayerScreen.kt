package com.movie.app.best.ui.screens.player

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutoutPadding
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Forward30
import androidx.compose.material.icons.filled.Replay30
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.VolumeOff
import com.movie.app.best.ui.screens.player.ui.icons.BrightnessMediumOutlined
import androidx.compose.material.icons.filled.Brightness6
import androidx.compose.material3.CircularProgressIndicator
import com.movie.app.best.ui.components.BlazeBufferingIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.media3.common.C
import androidx.media3.common.Player
import com.movie.app.best.ui.screens.player.extensions.switchTrack
import com.movie.app.best.ui.screens.player.state.rememberTracksState
import com.movie.app.best.ui.screens.player.engines.EngineVideoSurface
import com.movie.app.best.ui.screens.player.buttons.PlayerButton
import com.movie.app.best.ui.screens.player.model.DoubleTapGesture
import com.movie.app.best.ui.screens.player.model.VideoContentScale
import com.movie.app.best.ui.screens.player.state.ControlsVisibilityState
import com.movie.app.best.ui.screens.player.state.VerticalGesture
import com.movie.app.best.ui.screens.player.extensions.resetScreenBrightness
import com.movie.app.best.ui.screens.player.state.rememberBrightnessState
import com.movie.app.best.ui.screens.player.state.rememberControlsVisibilityState
import com.movie.app.best.ui.screens.player.state.rememberMediaPresentationState
import com.movie.app.best.ui.screens.player.state.rememberSeekGestureState
import com.movie.app.best.ui.screens.player.state.rememberTapGestureState
import com.movie.app.best.ui.screens.player.state.rememberVideoZoomAndContentScaleState
import com.movie.app.best.ui.screens.player.state.rememberVolumeAndBrightnessGestureState
import com.movie.app.best.ui.screens.player.state.rememberVolumeState
import com.movie.app.best.ui.screens.player.state.seekAmountFormatted
import com.movie.app.best.ui.screens.player.state.seekToPositionFormated
import com.movie.app.best.ui.screens.player.ui.AudioTrackSelectorView
import com.movie.app.best.ui.screens.player.ui.CustomAudioTrackSelectorView
import com.movie.app.best.ui.screens.player.ui.SubtitleSelectorView
import com.movie.app.best.ui.screens.player.ui.DoubleTapIndicator
import com.movie.app.best.ui.screens.player.ui.OverlayShowView
import com.movie.app.best.ui.screens.player.ui.OverlayViewType
import com.movie.app.best.ui.screens.player.ui.PlaybackSpeedSelectorView
import com.movie.app.best.ui.screens.player.ui.PlayerGestures
import com.movie.app.best.ui.screens.player.ui.QualitySelectorView
import com.movie.app.best.ui.screens.player.ui.DecoderSelectorView
import com.movie.app.best.ui.screens.player.ui.icon
import com.movie.app.best.data.settings.LocalPlaybackSettings
import com.movie.app.best.ui.screens.player.ui.ServerSourceSelectorView
import com.movie.app.best.ui.screens.player.ui.ShutterView
import com.movie.app.best.data.settings.PlayerRotationSettings
import com.movie.app.best.ui.screens.player.ui.PlayerVignette
import com.movie.app.best.ui.screens.player.ui.VerticalGestureIndicator
import com.movie.app.best.ui.screens.player.ui.VideoContentScaleSelectorView
import com.movie.app.best.ui.screens.player.ui.controls.ControlsBottomView
import com.movie.app.best.ui.screens.player.ui.controls.ControlsTopView
import com.movie.app.best.ui.screens.player.extensions.nameRes
import com.movie.app.best.ui.screens.player.extensions.getName
import com.movie.app.best.ui.screens.player.ui.PlayerSettingsItem
import com.movie.app.best.ui.screens.player.ui.PlayerSettingsSheet
import com.movie.app.best.ui.screens.player.ui.qualityLabel
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Audiotrack
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Storage
import androidx.compose.material.icons.filled.AspectRatio
import kotlin.time.Duration.Companion.seconds

val LocalControlsVisibilityState = compositionLocalOf<ControlsVisibilityState?> { null }

@Composable
fun MediaPlayerScreen(
    player: Player?,
    modifier: Modifier = Modifier,
    onBackClick: () -> Unit,
    onPlayInBackgroundClick: () -> Unit,
    onFullscreenClick: (() -> Unit)? = null,
    isInline: Boolean = false,
    isLive: Boolean = false,
    title: String = "",
    customAudioTracks: List<String>? = null,
    selectedAudioTrack: String? = null,
    onAudioTrackSelected: ((String) -> Unit)? = null,
    serverOptions: List<com.movie.app.best.data.model.PlaybackOption>? = null,
    selectedServerOptionId: String? = null,
    onServerOptionSelected: ((String) -> Unit)? = null,
    // Local (libVLC) playback: quality button ki jagah decoder button + sheet.
    decoderMode: LocalPlaybackSettings.Mode? = null,
    onDecoderModeSelected: ((LocalPlaybackSettings.Mode) -> Unit)? = null,
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var isAutoRotate by remember { mutableStateOf(PlayerRotationSettings.isAutoRotate(context)) }

    // Restore the saved rotation mode when the expanded (fullscreen) player opens.
    // Fullscreen is always landscape: auto mode follows the device between both
    // landscape sides, locked mode freezes the current side.
    LaunchedEffect(Unit) {
        if (!isInline && isAutoRotate) {
            activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    // Never leak the brightness override outside the fullscreen player.
    DisposableEffect(Unit) {
        onDispose { activity?.resetScreenBrightness() }
    }

    val volumeState = rememberVolumeState(player = player)
    player ?: return
    val mediaPresentationState = rememberMediaPresentationState(player = player, isLive = isLive)

    // Captions: outlined icon when off/unavailable, filled when a text track is rendering.
    val textTracksState = rememberTracksState(player, C.TRACK_TYPE_TEXT)
    val isCaptionOn = textTracksState.tracks.any { it.isSelected }
    val audioTracksState = rememberTracksState(player, C.TRACK_TYPE_AUDIO)
    val controlsVisibilityState = rememberControlsVisibilityState(
        player = player,
        hideAfter = 4.seconds,
        autoToggleSystemBars = false,
    )
    val tapGestureState = rememberTapGestureState(
        player = player,
        doubleTapGesture = DoubleTapGesture.BOTH,
        seekIncrementMillis = 10000L,
        useLongPressGesture = true,
        longPressSpeed = 2.0f,
        isLive = isLive,
    )
    val seekGestureState = rememberSeekGestureState(
        player = player,
        sensitivity = 0.5f,
        enableSeekGesture = !isInline,
        isLive = isLive,
    )
    val videoZoomAndContentScaleState = rememberVideoZoomAndContentScaleState(
        player = player,
        initialContentScale = VideoContentScale.BEST_FIT,
        enableZoomGesture = !isInline,
        enablePanGesture = !isInline,
    )
    val brightnessState = rememberBrightnessState(enabled = !isInline)
    val volumeAndBrightnessGestureState = rememberVolumeAndBrightnessGestureState(
        volumeState = volumeState,
        brightnessState = brightnessState,
        enableVolumeGesture = !isInline,
        enableBrightnessGesture = !isInline,
        volumeGestureSensitivity = 1.25f,
        brightnessGestureSensitivity = 1.25f,
    )

    LaunchedEffect(tapGestureState.isLongPressGestureInAction) {
        if (tapGestureState.isLongPressGestureInAction) controlsVisibilityState.hideControls()
    }

    var overlayView by remember { mutableStateOf<OverlayViewType?>(null) }
    var overlayParent by remember { mutableStateOf<OverlayViewType?>(null) }

    // Second-level sheets (opened from the settings hub) slide back to the hub on dismiss.
    val closeOverlay: () -> Unit = {
        val parent = overlayParent
        if (parent != null) {
            overlayParent = null
            overlayView = parent
        } else {
            overlayView = null
        }
    }

    // Tap = toggle captions, long press = subtitle track sheet.
    val toggleCaptions = {
        when {
            textTracksState.tracks.any { it.isSelected } -> textTracksState.switchTrack(-1)
            textTracksState.tracks.isNotEmpty() -> textTracksState.switchTrack(0)
            else -> {
                controlsVisibilityState.hideControls()
                overlayView = OverlayViewType.SUBTITLE_SELECTOR
            }
        }
    }

    // Values for the settings hub sheet (computed at open time; the sheet recomposes when opened).
    val speedValue = run {
        val s = player.playbackParameters.speed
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
    val zoomValue = videoZoomAndContentScaleState.videoContentScale.nameRes()

    val settingsItems = buildList {
        if (decoderMode == null) {
            add(PlayerSettingsItem(OverlayViewType.QUALITY_SELECTOR, Icons.Default.HighQuality, "Quality", qualityLabel(player)))
        }
        add(PlayerSettingsItem(OverlayViewType.PLAYBACK_SPEED, Icons.Default.Speed, "Playback speed", speedValue))
        add(PlayerSettingsItem(OverlayViewType.AUDIO_SELECTOR, Icons.Default.Audiotrack, "Audio track", audioValue))
        add(PlayerSettingsItem(OverlayViewType.SUBTITLE_SELECTOR, Icons.Default.ClosedCaption, "Subtitles", subtitleValue))
        if (!serverOptions.isNullOrEmpty()) {
            add(PlayerSettingsItem(OverlayViewType.SERVER_SELECTOR, Icons.Default.Storage, "Server source", serverValue))
        }
        add(PlayerSettingsItem(OverlayViewType.VIDEO_CONTENT_SCALE, Icons.Default.AspectRatio, "Video zoom", zoomValue))
        if (decoderMode != null && onDecoderModeSelected != null) {
            add(PlayerSettingsItem(OverlayViewType.DECODER_SELECTOR, decoderMode.icon(), "Decoder", decoderMode.label))
        }
    }

    // Shared fullscreen toggle for the portrait top-right button and the bottom bar.
    val isEffectivelyFullscreen = !isInline ||
        context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE ||
        com.movie.app.best.util.FullscreenPlayerState.isActive
    val goFullscreen: () -> Unit = {
        val customFullscreen = onFullscreenClick
        if (customFullscreen != null) {
            customFullscreen()
        } else {
            val isLandscape = context.resources.configuration.orientation == android.content.res.Configuration.ORIENTATION_LANDSCAPE
            if (isLandscape) {
                activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            } else {
                activity?.requestedOrientation = android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            }
        }
    }

    CompositionLocalProvider(LocalControlsVisibilityState provides controlsVisibilityState) {
        Box {
            Box(
                modifier = modifier.fillMaxSize().background(Color.Black),
            ) {
                EngineVideoSurface(
                    player = player,
                    contentScale = videoZoomAndContentScaleState.videoContentScale,
                    zoom = videoZoomAndContentScaleState.zoom,
                    offset = videoZoomAndContentScaleState.offset,
                    modifier = Modifier.fillMaxSize(),
                )

                PlayerGestures(
                    controlsVisibilityState = controlsVisibilityState,
                    tapGestureState = tapGestureState,
                    seekGestureState = seekGestureState,
                    videoZoomAndContentScaleState = videoZoomAndContentScaleState,
                    volumeAndBrightnessGestureState = volumeAndBrightnessGestureState,
                )

                AnimatedVisibility(
                    visible = controlsVisibilityState.controlsVisible && !controlsVisibilityState.controlsLocked,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    PlayerVignette()
                }

                if (mediaPresentationState.isBuffering) {
                    BlazeBufferingIndicator(
                        modifier = Modifier.align(Alignment.Center),
                        size = 72.dp,
                    )
                }

                DoubleTapIndicator(tapGestureState = tapGestureState)

                AnimatedVisibility(
                    modifier = Modifier.padding(top = 24.dp).align(Alignment.TopCenter),
                    visible = tapGestureState.isLongPressGestureInAction,
                    enter = fadeIn(),
                    exit = fadeOut(),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = Color(0xFF141416).copy(alpha = 0.5f),
                        contentColor = Color.White,
                    ) {
                        Row(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                            Text(
                                text = "${tapGestureState.longPressSpeed}x speed",
                                style = MaterialTheme.typography.labelLarge,
                                color = Color.White,
                            )
                        }
                    }
                }

                if (controlsVisibilityState.controlsVisible && controlsVisibilityState.controlsLocked) {
                    Column(
                        modifier = Modifier.fillMaxSize().safeDrawingPadding().padding(top = 24.dp),
                    ) {
                        PlayerButton(
                            containerColor = Color.Black.copy(0.5f),
                            onClick = { controlsVisibilityState.unlockControls() },
                        ) {
                            Icon(imageVector = Icons.Default.Lock, contentDescription = "Unlock")
                        }
                    }
                } else {
                    PlayerControlsView(
                        topView = {
                            AnimatedVisibility(
                                visible = controlsVisibilityState.controlsVisible,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                ControlsTopView(
                                    title = title,
                                    isInline = isInline,
                                    onAudioClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.AUDIO_SELECTOR
                                    },
                                    onQualityClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.QUALITY_SELECTOR
                                    },
                                    showDecoderButton = decoderMode != null && onDecoderModeSelected != null,
                                    decoderIcon = decoderMode?.icon(),
                                    decoderContentDescription = decoderMode?.label ?: "Decoder",
                                    onDecoderClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.DECODER_SELECTOR
                                    },
                                    onPlaybackSpeedClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.PLAYBACK_SPEED
                                    },
                                    onSubtitleClick = toggleCaptions,
                                    onSubtitleLongClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.SUBTITLE_SELECTOR
                                    },
                                    isCaptionOn = isCaptionOn,
                                    onServerClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.SERVER_SELECTOR
                                    },
                                    showServerButton = !serverOptions.isNullOrEmpty(),
                                    onSettingsClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayParent = null
                                        overlayView = OverlayViewType.SETTINGS
                                    },
                                    onFullscreenClick = goFullscreen,
                                    isFullscreen = isEffectivelyFullscreen,
                                    onBackClick = onBackClick,
                                )
                            }
                        },
                        middleView = {
                            when {
                                seekGestureState.seekAmount != null -> InfoView(info = "${seekGestureState.seekAmountFormatted}\n[${seekGestureState.seekToPositionFormated}]")
                                videoZoomAndContentScaleState.isZooming -> InfoView(info = "${(videoZoomAndContentScaleState.zoom * 100).toInt()}%")
                                videoZoomAndContentScaleState.showContentScaleIndicator -> InfoView(info = videoZoomAndContentScaleState.videoContentScale.nameRes())
                                controlsVisibilityState.controlsVisible -> ControlsMiddleView(player = player, isPlaying = mediaPresentationState.isPlaying, isBuffering = mediaPresentationState.isBuffering)
                                else -> Unit
                            }
                        },
                        bottomView = {
                            AnimatedVisibility(
                                visible = controlsVisibilityState.controlsVisible && !controlsVisibilityState.controlsLocked,
                                enter = fadeIn(),
                                exit = fadeOut(),
                            ) {
                                val context = LocalContext.current
                                ControlsBottomView(
                                    player = player,
                                    mediaPresentationState = mediaPresentationState,
                                    controlsAlignment = Alignment.Start,
                                    videoContentScale = videoZoomAndContentScaleState.videoContentScale,
                                    isPipSupported = true,
                                    isInline = isInline,
                                    isLive = isLive,
                                    onSeek = seekGestureState::onSeek,
                                    onSeekEnd = seekGestureState::onSeekEnd,
                                    isAutoRotate = isAutoRotate,
                                    onRotateClick = {
                                        isAutoRotate = !isAutoRotate
                                        PlayerRotationSettings.setAutoRotate(context, isAutoRotate)
                                        activity?.requestedOrientation = if (isAutoRotate) {
                                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                                        } else {
                                            android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
                                        }
                                    },
                                    onFullscreenClick = goFullscreen,
                                    onPlayInBackgroundClick = onPlayInBackgroundClick,
                                    onLockControlsClick = {
                                        controlsVisibilityState.showControls()
                                        controlsVisibilityState.lockControls()
                                    },
                                    onVideoContentScaleClick = {
                                        controlsVisibilityState.showControls()
                                        videoZoomAndContentScaleState.switchToNextVideoContentScale()
                                    },
                                    onVideoContentScaleLongClick = {
                                        controlsVisibilityState.hideControls()
                                        overlayView = OverlayViewType.VIDEO_CONTENT_SCALE
                                    },
                                    onPictureInPictureClick = { },
                                )
                            }
                        },
                    )
                }

                val systemBarsPadding = WindowInsets.systemBars.asPaddingValues()
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .displayCutoutPadding()
                        .padding(start = systemBarsPadding.calculateLeftPadding(androidx.compose.ui.platform.LocalLayoutDirection.current), end = systemBarsPadding.calculateRightPadding(androidx.compose.ui.platform.LocalLayoutDirection.current), top = 0.dp, bottom = 0.dp)
                        .padding(horizontal = 22.dp),
                ) {
                    val gestureBarHeight = minOf(170.dp, maxHeight * 0.42f)
                    AnimatedVisibility(
                        modifier = Modifier.align(Alignment.CenterStart),
                        visible = volumeAndBrightnessGestureState.activeGesture == VerticalGesture.VOLUME,
                        enter = fadeIn() + slideInHorizontally { -it / 4 },
                        exit = fadeOut() + slideOutHorizontally { -it / 4 },
                    ) {
                        VerticalGestureIndicator(
                            percent = volumeState.volumePercentage.toFloat(),
                            label = "Volume",
                            icon = if (volumeState.currentVolume <= 0) Icons.Default.VolumeOff else Icons.Default.VolumeUp,
                            barHeight = gestureBarHeight,
                            labelOnRight = true,
                        )
                    }

                    AnimatedVisibility(
                        modifier = Modifier.align(Alignment.CenterEnd),
                        visible = volumeAndBrightnessGestureState.activeGesture == VerticalGesture.BRIGHTNESS,
                        enter = fadeIn() + slideInHorizontally { it / 4 },
                        exit = fadeOut() + slideOutHorizontally { it / 4 },
                    ) {
                        VerticalGestureIndicator(
                            percent = brightnessState.brightnessPercentage.toFloat(),
                            label = "Brightness",
                            icon = BrightnessMediumOutlined,
                            barHeight = gestureBarHeight,
                        )
                    }
                }
            }

            if (isInline && overlayView != null) {
                Dialog(
                    onDismissRequest = { closeOverlay() },
                    properties = DialogProperties(usePlatformDefaultWidth = false)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.7f))
                                .clickable { closeOverlay() }
                        )
                        when (overlayView) {
                            OverlayViewType.SETTINGS -> PlayerSettingsSheet(
                                show = true,
                                items = settingsItems,
                                onItemClick = {
                                    overlayParent = OverlayViewType.SETTINGS
                                    overlayView = it
                                },
                                onDismiss = { closeOverlay() }
                            )
                            OverlayViewType.AUDIO_SELECTOR -> if (customAudioTracks != null) {
                                CustomAudioTrackSelectorView(
                                    show = true,
                                    tracks = customAudioTracks,
                                    selected = selectedAudioTrack,
                                    onSelect = { onAudioTrackSelected?.invoke(it) },
                                    onDismiss = { closeOverlay() }
                                )
                            } else {
                                AudioTrackSelectorView(
                                    show = true,
                                    player = player,
                                    onDismiss = { closeOverlay() }
                                )
                            }
                            OverlayViewType.SUBTITLE_SELECTOR -> SubtitleSelectorView(
                                show = true,
                                player = player,
                                onDismiss = { closeOverlay() }
                            )
                            OverlayViewType.DECODER_SELECTOR -> {
                                val mode = decoderMode
                                val onSelect = onDecoderModeSelected
                                if (mode != null && onSelect != null) {
                                    DecoderSelectorView(
                                        show = true,
                                        selected = mode,
                                        onSelect = { onSelect(it) },
                                        onDismiss = { closeOverlay() }
                                    )
                                }
                            }
                            OverlayViewType.QUALITY_SELECTOR -> QualitySelectorView(
                                show = true,
                                player = player,
                                onDismiss = { closeOverlay() }
                            )
                            OverlayViewType.SERVER_SELECTOR -> if (!serverOptions.isNullOrEmpty()) {
                                ServerSourceSelectorView(
                                    show = true,
                                    options = serverOptions,
                                    selectedId = selectedServerOptionId,
                                    onSelect = { onServerOptionSelected?.invoke(it) },
                                    onDismiss = { closeOverlay() }
                                )
                            }
                            OverlayViewType.PLAYBACK_SPEED -> PlaybackSpeedSelectorView(
                                show = true,
                                player = player
                            )
                            OverlayViewType.VIDEO_CONTENT_SCALE -> VideoContentScaleSelectorView(
                                show = true,
                                videoContentScale = videoZoomAndContentScaleState.videoContentScale,
                                onVideoContentScaleChanged = { videoZoomAndContentScaleState.onVideoContentScaleChanged(it) },
                                onDismiss = { closeOverlay() }
                            )
                            else -> {}
                        }
                    }
                }
            } else {
                OverlayShowView(
                    player = player,
                    overlayView = overlayView,
                    videoContentScale = videoZoomAndContentScaleState.videoContentScale,
                    onDismiss = { overlayView = null },
                    onVideoContentScaleChanged = { videoZoomAndContentScaleState.onVideoContentScaleChanged(it) },
                    customAudioTracks = customAudioTracks,
                    selectedAudioTrack = selectedAudioTrack,
                    onAudioTrackSelected = onAudioTrackSelected,
                    serverOptions = serverOptions,
                    selectedServerOptionId = selectedServerOptionId,
                    onServerOptionSelected = onServerOptionSelected,
                    decoderMode = decoderMode,
                    onDecoderModeSelected = onDecoderModeSelected,
                )
            }
        }
    }
}

@Composable
fun InfoView(
    modifier: Modifier = Modifier,
    info: String,
    textStyle: TextStyle = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(text = info, style = textStyle, color = Color.White, textAlign = TextAlign.Center)
    }
}

@Composable
fun ControlsMiddleView(
    modifier: Modifier = Modifier,
    player: Player,
    isPlaying: Boolean,
    isBuffering: Boolean = false,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(40.dp, alignment = Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PlayerButton(onClick = { player.seekBack() }) {
            Icon(imageVector = Icons.Default.Replay30, contentDescription = "Rewind 30 seconds", modifier = Modifier.size(28.dp))
        }
        Box(
            modifier = Modifier.size(64.dp),
            contentAlignment = Alignment.Center,
        ) {
            AnimatedPlayPause(
                player = player,
                isPlaying = isPlaying,
                isBuffering = isBuffering,
            )
        }
        PlayerButton(onClick = { player.seekForward() }) {
            Icon(imageVector = Icons.Default.Forward30, contentDescription = "Forward 30 seconds", modifier = Modifier.size(28.dp))
        }
    }
}

@Composable
private fun AnimatedPlayPause(player: Player, isPlaying: Boolean, isBuffering: Boolean) {
    AnimatedVisibility(
        visible = !isBuffering,
        enter = fadeIn(),
        exit = fadeOut(),
    ) {
        PlayerButton(
            modifier = Modifier.size(64.dp),
            onClick = {
                try {
                    if (isPlaying) {
                        player.pause()
                    } else {
                        if (player.playbackState == Player.STATE_IDLE) {
                            player.prepare()
                        }
                        player.play()
                    }
                } catch (_: Exception) {}
            },
        ) {
            PlayPauseMorphIcon(
                isPlaying = isPlaying,
                size = 44.dp,
                tint = Color.White,
            )
        }
    }
}

@Composable
fun PlayerControlsView(
    modifier: Modifier = Modifier,
    topView: @Composable () -> Unit,
    middleView: @Composable BoxScope.() -> Unit,
    bottomView: @Composable () -> Unit,
) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Column {
            topView()
            Spacer(modifier = Modifier.weight(1f))
            bottomView()
        }
        middleView()
    }
}
