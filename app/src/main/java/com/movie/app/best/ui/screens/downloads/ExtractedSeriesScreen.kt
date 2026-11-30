package com.movie.app.best.ui.screens.downloads

import android.content.pm.ActivityInfo
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import com.movie.app.best.data.settings.LocalPlaybackSettings
import coil.compose.AsyncImage
import com.movie.app.best.data.settings.PlayerRotationSettings
import com.movie.app.best.ui.screens.player.extensions.resetScreenBrightness
import com.movie.app.best.ui.screens.player.MediaPlayerScreen
import com.movie.app.best.ui.screens.player.engines.vlc.VlcEngineFactory
import com.movie.app.best.ui.theme.AppBlack
import com.movie.app.best.ui.theme.CardDark
import com.movie.app.best.ui.theme.AppRed
import com.movie.app.best.ui.theme.SecondaryText
import com.movie.app.best.util.FullscreenPlayerState
import com.movie.app.best.util.ImmersiveMode
import java.io.File

data class ExtractedEpisode(
    val fileName: String,
    val filePath: String,
    val size: Long
)

/** Human-friendly title: drop the extension, turn `_`/`.` into spaces, collapse gaps. */
fun ExtractedEpisode.beautifiedTitle(): String =
    fileName.substringBeforeLast('.', fileName)
        .replace('_', ' ')
        .replace('.', ' ')
        .replace(Regex("\\s+"), " ")
        .trim()

private fun ExtractedEpisode.titleTokens(): List<String> =
    beautifiedTitle().split(' ').filter { it.isNotBlank() }

/**
 * Longest common token prefix across every episode title — compared from the start
 * only and stopping at the first mismatch. Returns empty when nothing meaningful is
 * shared (single episode, first token already differs, or all titles identical).
 */
private fun commonTitlePrefix(episodes: List<ExtractedEpisode>): List<String> {
    val lists = episodes.map { it.titleTokens() }
    val first = lists.firstOrNull() ?: return emptyList()
    val prefix = mutableListOf<String>()
    for (i in first.indices) {
        val token = first[i]
        if (lists.all { it.size > i && it[i].equals(token, true) }) prefix += token else break
    }
    // All titles are the same → the whole title would become the heading and leave
    // empty rows, so treat it as "no separate heading".
    return if (lists.all { it.size == prefix.size }) emptyList() else prefix
}

/** Episode title with the shared heading (common prefix) stripped from the start. */
private fun ExtractedEpisode.displayTitle(prefix: List<String>): String {
    val tokens = titleTokens()
    val remainder = if (prefix.isEmpty()) tokens else tokens.drop(prefix.size.coerceAtMost(tokens.size))
    val out = remainder.joinToString(" ")
    return out.ifBlank { tokens.joinToString(" ") }
}

fun scanExtractedVideos(extractPath: String): List<ExtractedEpisode> {
    val dir = File(extractPath)
    if (!dir.exists() || !dir.isDirectory) return emptyList()

    val videoExts = setOf("mp4", "mkv", "avi", "webm", "mov", "flv", "3gp", "ts", "m4v")
    return dir.walkTopDown()
        .filter { it.isFile && it.extension.lowercase() in videoExts }
        .sortedBy { it.name }
        .map { file ->
            ExtractedEpisode(
                fileName = file.name,
                filePath = file.absolutePath,
                size = file.length()
            )
        }.toList()
}

@Composable
fun ExtractedSeriesScreen(
    extractPath: String,
    slug: String,
    posterPath: String,
    onBackClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val episodes = remember(extractPath) { scanExtractedVideos(extractPath) }
    val commonPrefixTokens = remember(episodes) { commonTitlePrefix(episodes) }
    val headingTitle = remember(commonPrefixTokens) {
        if (commonPrefixTokens.isEmpty()) "Extracted Episodes" else commonPrefixTokens.joinToString(" ")
    }

    var currentEpisode by remember { mutableStateOf<ExtractedEpisode?>(null) }
    var engine by remember { mutableStateOf<Player?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }

    val currentFileUrl = currentEpisode?.let { "file://${it.filePath}" } ?: ""

    // Per-file decoder preference (same as the main player screen).
    var decoderMode by remember(currentEpisode) {
        mutableStateOf(
            if (currentFileUrl.isEmpty()) LocalPlaybackSettings.Mode.HW_PLUS
            else LocalPlaybackSettings.modeFor(context, currentFileUrl)
        )
    }
    // Decoder switch pe playback position preserve karne ke liye.
    var pendingSeekMs by remember(currentEpisode) { mutableStateOf(0L) }

    LaunchedEffect(isFullscreen) {
        FullscreenPlayerState.isActive = isFullscreen
        activity?.let {
            if (isFullscreen) ImmersiveMode.enter(it) else ImmersiveMode.exit(it)
        }
    }
    DisposableEffect(Unit) {
        onDispose {
            FullscreenPlayerState.isActive = false
            activity?.resetScreenBrightness()
        }
    }

    // Local extracted episode → libVLC (HW+ / HW / SW). VLC ka demuxer seek bhi
    // sambhalta hai, isliye broken-SeekHead MKV me bhi seekbar chalta hai.
    LaunchedEffect(currentEpisode, decoderMode) {
        val ep = currentEpisode ?: return@LaunchedEffect
        runCatching { engine?.pause() }

        val player = VlcEngineFactory.create(context, decoderMode)
        player.setMediaItem(MediaItem.fromUri("file://${ep.filePath}"))
        player.prepare()
        player.playWhenReady = true

        if (pendingSeekMs > 0) {
            val target = pendingSeekMs
            val listener = object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) {
                        player.seekTo(target)
                        pendingSeekMs = 0L
                        player.removeListener(this)
                    }
                }
            }
            player.addListener(listener)
        }
        engine = player
    }

    // Current engine ka cleanup (decoder switch / screen exit).
    DisposableEffect(engine) {
        val current = engine
        onDispose { runCatching { current?.release() } }
    }

    DisposableEffect(engine) {
        val player = engine ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                activity?.let {
                    val pState = player.playbackState
                    ImmersiveMode.keepScreenOn(it, isPlaying || pState == Player.STATE_BUFFERING)
                }
            }
        }
        player.addListener(listener)
        onDispose {
            player.removeListener(listener)
            activity?.let { ImmersiveMode.keepScreenOn(it, false) }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> engine?.pause()
                Lifecycle.Event.ON_RESUME -> { if (engine?.playbackState == Player.STATE_READY) engine?.play() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            activity?.let { ImmersiveMode.exit(it) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val exitFullscreen = {
        isFullscreen = false
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        activity?.let { ImmersiveMode.exit(it) }
    }

    val enterFullscreen = {
        isFullscreen = true
        activity?.requestedOrientation = if (PlayerRotationSettings.isAutoRotate(context)) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        }
        activity?.let { ImmersiveMode.enter(it) }
    }

    BackHandler {
        if (isFullscreen) {
            exitFullscreen()
        } else {
            runCatching { engine?.pause() }
            runCatching { engine?.stop() }
            activity?.let { ImmersiveMode.exit(it) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            onBackClick()
        }
    }

    if (isFullscreen && engine != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            MediaPlayerScreen(
                player = engine,
                modifier = Modifier.fillMaxSize(),
                onBackClick = { exitFullscreen() },
                onPlayInBackgroundClick = {},
                onFullscreenClick = { exitFullscreen() },
                isInline = false,
                title = currentEpisode?.let { it.displayTitle(commonPrefixTokens) } ?: "",
                decoderMode = decoderMode,
                onDecoderModeSelected = { mode ->
                    if (mode != decoderMode) {
                        pendingSeekMs = runCatching { engine?.currentPosition ?: 0L }.getOrDefault(0L)
                        LocalPlaybackSettings.setMode(context, currentFileUrl, mode)
                        decoderMode = mode
                        android.widget.Toast
                            .makeText(context, "Decoder: ${mode.label}", android.widget.Toast.LENGTH_SHORT)
                            .show()
                    }
                },
            )
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBlack)
    ) {
        // Keep the player below the status bar (same as Series/Movie watch).
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color.Black)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(Color.Black)
                .zIndex(1f)
        ) {
            if (engine != null) {
                MediaPlayerScreen(
                    player = engine,
                    modifier = Modifier.fillMaxSize(),
                    onBackClick = {
                        activity?.let { ImmersiveMode.exit(it) }
                        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                        onBackClick()
                    },
                    onPlayInBackgroundClick = {},
                    onFullscreenClick = { enterFullscreen() },
                    isInline = true,
                    title = currentEpisode?.let { it.displayTitle(commonPrefixTokens) } ?: "",
                    decoderMode = decoderMode,
                    onDecoderModeSelected = { mode ->
                        if (mode != decoderMode) {
                            pendingSeekMs = runCatching { engine?.currentPosition ?: 0L }.getOrDefault(0L)
                            LocalPlaybackSettings.setMode(context, currentFileUrl, mode)
                            decoderMode = mode
                            android.widget.Toast
                                .makeText(context, "Decoder: ${mode.label}", android.widget.Toast.LENGTH_SHORT)
                                .show()
                        }
                    },
                )
            } else {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    if (posterPath.isNotEmpty() && File(posterPath).exists()) {
                        AsyncImage(
                            model = File(posterPath),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(Color.Black.copy(alpha = 0.4f))
                        )
                    }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier.clickable(enabled = episodes.isNotEmpty()) {
                            if (currentEpisode == null && episodes.isNotEmpty()) {
                                currentEpisode = episodes.first()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Default.PlayArrow,
                            contentDescription = "Play",
                            tint = Color.White,
                            modifier = Modifier.size(48.dp)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = if (episodes.isNotEmpty()) "Tap to play" else "No episodes found",
                            color = Color.White.copy(alpha = 0.7f),
                            fontSize = 14.sp
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(AppBlack)
                .padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBackClick) {
                Icon(
                    Icons.Default.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
            Text(
                text = headingTitle,
                color = Color.White,
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (episodes.isNotEmpty()) {
                Text(
                    text = "${episodes.size} videos",
                    color = SecondaryText,
                    fontSize = 13.sp
                )
            }
        }

        if (episodes.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No video files found in extracted folder",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 14.sp,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                items(episodes, key = { it.filePath }) { episode ->
                    ExtractedEpisodeItem(
                        episode = episode,
                        title = episode.displayTitle(commonPrefixTokens),
                        posterPath = posterPath,
                        isPlaying = currentEpisode?.filePath == episode.filePath,
                        onPlay = { currentEpisode = episode }
                    )
                }
                item { Spacer(modifier = Modifier.height(80.dp)) }
            }
        }
    }
}

@Composable
private fun ExtractedEpisodeItem(
    episode: ExtractedEpisode,
    title: String,
    posterPath: String,
    isPlaying: Boolean,
    onPlay: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(if (isPlaying) AppRed.copy(alpha = 0.12f) else Color.Transparent)
            .clickable(onClick = onPlay)
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(120.dp, 68.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.Black.copy(alpha = 0.3f)),
            contentAlignment = Alignment.Center
        ) {
            if (posterPath.isNotEmpty() && File(posterPath).exists()) {
                AsyncImage(
                    model = File(posterPath),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(AppRed.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.PlayArrow,
                    contentDescription = "Play",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
            if (isPlaying) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(4.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(AppRed)
                        .padding(horizontal = 5.dp, vertical = 1.dp)
                ) {
                    Text(
                        "NOW PLAYING",
                        color = Color.White,
                        fontSize = 7.sp,
                        fontWeight = FontWeight.Black
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = Color.White,
                fontSize = 14.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = formatFileSize(episode.size),
                color = SecondaryText,
                fontSize = 12.sp
            )
        }
    }
}
