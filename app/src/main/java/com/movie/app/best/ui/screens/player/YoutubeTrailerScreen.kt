package com.movie.app.best.ui.screens.player

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.ActivityInfo
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.Message
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.windowInsetsTopHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import coil.compose.AsyncImage
import com.movie.app.best.data.model.ImdbCredit
import com.movie.app.best.data.model.ImdbTitleDetails
import com.movie.app.best.ui.components.BlazeBufferingIndicator
import com.movie.app.best.ui.components.CastFrameYellow
import com.movie.app.best.ui.theme.AppBlack
import com.movie.app.best.util.FullscreenPlayerState
import com.movie.app.best.util.ImmersiveMode
import com.movie.app.best.util.truncateForDisplay
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

@Composable
fun YoutubeTrailerScreen(
    youtubeId: String,
    title: String,
    imdbId: String = "",
    isSeries: Boolean = false,
    onBackClick: () -> Unit,
    onCelebClick: (String, String) -> Unit = { _, _ -> },
    trailerViewModel: TrailerViewModel = hiltViewModel()
) {
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    var isFullscreen by remember { mutableStateOf(false) }

    LaunchedEffect(isFullscreen) {
        FullscreenPlayerState.isActive = isFullscreen
        activity?.let {
            if (isFullscreen) ImmersiveMode.enter(it) else ImmersiveMode.exit(it)
        }
    }

    LaunchedEffect(imdbId) {
        if (imdbId.isNotBlank()) trailerViewModel.loadData(imdbId)
    }

    DisposableEffect(Unit) {
        onDispose { FullscreenPlayerState.isActive = false }
    }

    val exitFullscreen = {
        isFullscreen = false
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        activity?.let { ImmersiveMode.exit(it) }
    }

    val enterFullscreen = {
        isFullscreen = true
        activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
        activity?.let { ImmersiveMode.enter(it) }
    }

    BackHandler {
        if (isFullscreen) {
            exitFullscreen()
        } else {
            activity?.let { ImmersiveMode.exit(it) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            onBackClick()
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            activity?.let { ImmersiveMode.exit(it) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        }
    }

    val trailerState by trailerViewModel.state.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBlack)
    ) {
        if (!isFullscreen) {
            Spacer(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsTopHeight(WindowInsets.statusBars)
                    .background(Color.Black)
            )
        }
        Box(
            modifier = if (isFullscreen)
                Modifier.fillMaxSize()
            else
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(16f / 9f)
                    .background(Color.Black)
        ) {
            TrailerPlayer(
                youtubeId = youtubeId,
                imdbId = imdbId,
                isSeries = isSeries,
                title = title,
                isFullscreen = isFullscreen,
                viewModel = trailerViewModel,
                onBack = {
                    activity?.let { ImmersiveMode.exit(it) }
                    activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                    onBackClick()
                },
                onToggleFullscreen = { if (isFullscreen) exitFullscreen() else enterFullscreen() },
                modifier = Modifier.fillMaxSize()
            )
        }

        if (!isFullscreen) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .background(AppBlack),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(bottom = 32.dp)
            ) {
                when (val s = trailerState) {
                    is TrailerUiState.Loading -> {
                        item { TrailerLoadingShimmer() }
                    }
                    is TrailerUiState.Success -> {
                        item { TrailerInfoHeader(s.title, s.certificate?.rating ?: "") }
                        item { Spacer(modifier = Modifier.height(12.dp)) }
                        item { RatingRow(s.title) }
                        item { Spacer(modifier = Modifier.height(12.dp)) }
                        if (s.title.genres.isNotEmpty()) {
                            item { GenreChips(s.title.genres) }
                            item { Spacer(modifier = Modifier.height(12.dp)) }
                        }
                        if (s.title.plot.isNotBlank()) {
                            item { SynopsisSection(s.title.plot) }
                            item { Spacer(modifier = Modifier.height(12.dp)) }
                        }
                        if (s.cast.isNotEmpty()) {
                            item { CastRow(s.cast, onCelebClick) }
                            item { Spacer(modifier = Modifier.height(12.dp)) }
                        }
                        item { CrewSection(s.title) }
                        item { Spacer(modifier = Modifier.height(12.dp)) }
                        item { MoreDetailsSection(s.title) }
                    }
                    is TrailerUiState.Error -> {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(32.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "Details unavailable",
                                    color = Color.White.copy(alpha = 0.4f),
                                    fontSize = 14.sp
                                )
                            }
                        }
                    }
                    is TrailerUiState.Idle -> {}
                }
            }
        }
    }
}

@Composable
private fun TrailerInfoHeader(title: ImdbTitleDetails, certificate: String) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 8.dp)
    ) {
        Text(
            text = title.primaryTitle,
            color = Color.White,
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 28.sp
        )
        if (title.originalTitle != null && title.originalTitle != title.primaryTitle) {
            Text(
                text = title.originalTitle,
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 14.sp,
                fontWeight = FontWeight.Normal
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (title.startYear > 0) {
                InfoBadge(text = title.startYear.toString())
            }
            if (title.runtimeMinutes > 0) {
                val hrs = title.runtimeMinutes / 60
                val mins = title.runtimeMinutes % 60
                val runtime = if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"
                InfoBadge(text = runtime)
            }
            if (certificate.isNotBlank()) {
                InfoBadge(text = certificate, color = Color(0xFFE50914))
            }
            if (title.type.isNotBlank() && title.type != "movie") {
                InfoBadge(text = title.type.replaceFirstChar { it.uppercase() })
            }
        }
    }
}

@Composable
private fun InfoBadge(text: String, color: Color = Color.White.copy(alpha = 0.7f)) {
    Text(
        text = text,
        color = color,
        fontSize = 12.sp,
        fontWeight = FontWeight.Medium,
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color.White.copy(alpha = 0.08f))
            .padding(horizontal = 10.dp, vertical = 4.dp)
    )
}

@Composable
private fun RatingRow(title: ImdbTitleDetails) {
    if (title.ratingValue <= 0 && title.metacriticScore <= 0) return
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (title.ratingValue > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A1A))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Star,
                    contentDescription = null,
                    tint = Color(0xFFF5C518),
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = String.format("%.1f", title.ratingValue),
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "(${formatVoteCount(title.voteCount)})",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 12.sp
                )
            }
        }
        if (title.metacriticScore > 0) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFF1A1A1A))
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            when {
                                title.metacriticScore >= 75 -> Color(0xFF4CAF50)
                                title.metacriticScore >= 50 -> Color(0xFFFFA726)
                                else -> Color(0xFFEF4444)
                            }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = title.metacriticScore.toString(),
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(
                    text = "Metacritic",
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

private fun formatVoteCount(count: Int): String {
    return when {
        count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
        count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
        else -> count.toString()
    }
}

@Composable
private fun GenreChips(genres: List<String>) {
    LazyRow(
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        items(genres) { genre ->
            Text(
                text = genre,
                color = Color(0xFFE50914),
                fontSize = 12.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(20.dp))
                    .background(Color(0xFFE50914).copy(alpha = 0.12f))
                    .padding(horizontal = 14.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun SynopsisSection(plot: String) {
    var expanded by remember { mutableStateOf(false) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        Text(
            text = "Synopsis",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = plot,
            color = Color.White.copy(alpha = 0.65f),
            fontSize = 14.sp,
            lineHeight = 21.sp,
            maxLines = if (expanded) Int.MAX_VALUE else 4,
            overflow = if (expanded) TextOverflow.Visible else TextOverflow.Ellipsis
        )
        if (plot.length > 200) {
            Text(
                text = if (expanded) "Show less" else "Read more",
                color = Color(0xFFE50914),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .padding(top = 4.dp)
                    .clickable { expanded = !expanded }
            )
        }
    }
}

@Composable
private fun CastRow(cast: List<ImdbCredit>, onCelebClick: (String, String) -> Unit = { _, _ -> }) {
    Column(
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = "Cast",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 18.dp)
        )
        Spacer(modifier = Modifier.height(10.dp))
        LazyRow(
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 18.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(cast) { credit ->
                CastCard(credit, onCelebClick)
            }
        }
    }
}

@Composable
private fun CastCard(credit: ImdbCredit, onCelebClick: (String, String) -> Unit = { _, _ -> }) {
    val nameId = credit.name.id
    val clickable = nameId.isNotBlank()
    Column(
        modifier = Modifier.width(80.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(Color(0xFF1A1A1A))
                .then(
                    if (clickable) {
                        Modifier
                            .border(2.5.dp, CastFrameYellow, CircleShape)
                            .clickable { onCelebClick(nameId, credit.displayName) }
                    } else {
                        Modifier
                    }
                ),
            contentAlignment = Alignment.Center
        ) {
            if (credit.photoUrl.isNotBlank()) {
                AsyncImage(
                    model = credit.photoUrl,
                    contentDescription = credit.displayName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(if (clickable) 64.dp else 72.dp)
                        .clip(CircleShape)
                )
            } else {
                Icon(
                    imageVector = Icons.Filled.Person,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.3f),
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = credit.displayName,
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        if (credit.characterText.isNotBlank()) {
            Text(
                text = credit.characterText,
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 10.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}

@Composable
private fun CrewSection(title: ImdbTitleDetails) {
    if (title.directors.isEmpty()) return
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        CrewItem(label = "Director", value = title.directorsText)
    }
}

@Composable
private fun CrewItem(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = label,
            color = Color.White.copy(alpha = 0.4f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Medium,
            modifier = Modifier.width(70.dp)
        )
        Text(
            text = value,
            color = Color.White.copy(alpha = 0.8f),
            fontSize = 13.sp,
            fontWeight = FontWeight.Normal
        )
    }
}

@Composable
private fun MoreDetailsSection(title: ImdbTitleDetails) {
    val details = mutableListOf<Pair<String, String>>()
    if (title.countriesText.isNotBlank()) details.add("Country" to title.countriesText)
    if (title.languagesText.isNotBlank()) details.add("Language" to title.languagesText)
    if (title.runtimeMinutes > 0) {
        val hrs = title.runtimeMinutes / 60
        val mins = title.runtimeMinutes % 60
        details.add("Runtime" to (if (hrs > 0) "${hrs}h ${mins}m" else "${mins}m"))
    }
    if (title.type.isNotBlank()) details.add("Type" to title.type.replaceFirstChar { it.uppercase() })
    if (details.isEmpty()) return

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp)
    ) {
        Text(
            text = "Details",
            color = Color.White,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(10.dp))
        details.forEach { (label, value) ->
            CrewItem(label = label, value = value)
            Spacer(modifier = Modifier.height(6.dp))
        }
    }
}

@Composable
private fun TrailerLoadingShimmer() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(18.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.7f)
                .height(28.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(Color.White.copy(alpha = 0.08f))
        )
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            repeat(3) {
                Box(
                    modifier = Modifier
                        .height(24.dp)
                        .width(60.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        repeat(3) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color.White.copy(alpha = 0.05f))
            )
            Spacer(modifier = Modifier.height(8.dp))
        }
        Spacer(modifier = Modifier.height(20.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            repeat(4) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.06f))
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(10.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White.copy(alpha = 0.05f))
                    )
                }
            }
        }
    }
}

private class TrailerPlayerUiState {
    var isPlaying by mutableStateOf(true)
    var currentSec by mutableStateOf(0f)
    var durationSec by mutableStateOf(0f)
    var showControls by mutableStateOf(true)
    var dragging by mutableStateOf(false)
    var dragValue by mutableStateOf(0f)
}

private class TrailerBridge(
    private val ui: TrailerPlayerUiState,
    private val main: Handler
) {
    @JavascriptInterface
    fun onState(state: String) {
        val s = state.toIntOrNull() ?: -1
        main.post {
            ui.isPlaying = s == 1
            if (s == 0) ui.currentSec = 0f
        }
    }

    @JavascriptInterface
    fun onTick(json: String) {
        try {
            val o = org.json.JSONObject(json)
            val c = o.optDouble("c", 0.0).toFloat()
            val d = o.optDouble("d", 0.0).toFloat()
            val s = o.optInt("s", -1)
            main.post {
                if (d > 0f) ui.durationSec = d
                if (!ui.dragging) ui.currentSec = c
                ui.isPlaying = s == 1
            }
        } catch (_: Exception) {
        }
    }
}

private sealed interface TrailerLoadState {
    data object Loading : TrailerLoadState
    data class Ready(val source: ResolvedTrailer) : TrailerLoadState
    data class Failed(val youtubeId: String?, val imdbVideoId: String?) : TrailerLoadState
}

/** A trailer source the native (advanced) player can play directly. */
private sealed interface ResolvedTrailer {
    val displayTitle: String?
    data class YouTube(
        val streams: YoutubeStreams,
        val mpdUri: String?,
        val youtubeId: String,
        override val displayTitle: String?,
    ) : ResolvedTrailer
    data class Hls(
        val url: String,
        override val displayTitle: String?,
    ) : ResolvedTrailer
}

private data class PreparedTrailer(val streams: YoutubeStreams, val mpdUri: String?)

private const val TRAILER_USER_AGENT =
    "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"

/**
 * Trailer entry point with a source priority chain:
 *  1. the backend YouTube id (extracted on-device via NewPipeExtractor -> native DASH),
 *  2. else a YouTube key fetched from TMDB for the IMDb id (same native path),
 *  3. else the IMDb video (imdxapi `/titles/{id}/videos`) played natively from its
 *     signed HLS master playlist.
 * If playback extraction fails it falls back to the official YouTube embed (when a
 * YouTube id exists) or the IMDb embed, so the trailer always plays.
 */
@Composable
private fun TrailerPlayer(
    youtubeId: String,
    imdbId: String,
    isSeries: Boolean,
    title: String,
    isFullscreen: Boolean,
    viewModel: TrailerViewModel,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var loadState by remember(youtubeId, imdbId, isSeries) {
        mutableStateOf<TrailerLoadState>(TrailerLoadState.Loading)
    }

    LaunchedEffect(youtubeId, imdbId, isSeries) {
        loadState = TrailerLoadState.Loading

        // 1) backend YouTube id, else 2) a YouTube key from TMDB.
        val resolvedYtId = withContext(Dispatchers.IO) {
            runCatching { viewModel.resolveYoutubeId(youtubeId, imdbId, isSeries) }.getOrNull()
        }

        var ready: ResolvedTrailer? = null

        if (!resolvedYtId.isNullOrBlank()) {
            ready = withContext(Dispatchers.IO) {
                runCatching {
                    val streams = YoutubeStreamExtractor.extract(resolvedYtId)
                    val mpdUri = streams.mpdXml?.let { xml ->
                        runCatching {
                            val dir = File(context.cacheDir, "trailer_mpd").apply { mkdirs() }
                            val file = File(dir, "$resolvedYtId.mpd")
                            file.writeText(xml)
                            Uri.fromFile(file).toString()
                        }.getOrNull()
                    }
                    PreparedTrailer(streams, mpdUri)
                }.getOrNull()
                    ?.takeIf { it.streams.playable }
                    ?.let {
                        ResolvedTrailer.YouTube(
                            streams = it.streams,
                            mpdUri = it.mpdUri,
                            youtubeId = resolvedYtId,
                            displayTitle = it.streams.title,
                        )
                    }
            }
        }

        // 3) IMDb direct HLS (imdxapi videos -> embed page -> signed master.m3u8).
        var imdbVideoId: String? = null
        if (ready == null && imdbId.isNotBlank()) {
            ready = withContext(Dispatchers.IO) {
                runCatching {
                    val video = viewModel.firstImdbVideo(imdbId) ?: return@runCatching null
                    imdbVideoId = video.id
                    val hls = ImdbVideoExtractor.resolveHls(video.id) ?: return@runCatching null
                    ResolvedTrailer.Hls(
                        url = hls,
                        displayTitle = video.name.takeIf { it.isNotBlank() } ?: title,
                    )
                }.getOrNull()
            }
        }

        val resolved = ready
        loadState = when {
            resolved != null -> TrailerLoadState.Ready(resolved)
            else -> TrailerLoadState.Failed(resolvedYtId, imdbVideoId)
        }
    }

    when (val s = loadState) {
        is TrailerLoadState.Loading -> TrailerLoadingOverlay(modifier)
        is TrailerLoadState.Ready -> NativeTrailerPlayer(
            source = s.source,
            title = (s.source.displayTitle ?: title).truncateForDisplay(45),
            isFullscreen = isFullscreen,
            onBack = onBack,
            onToggleFullscreen = onToggleFullscreen,
            modifier = modifier
        )
        is TrailerLoadState.Failed -> {
            val ytFallback = s.youtubeId
            val imdbFallback = s.imdbVideoId
            when {
                !ytFallback.isNullOrBlank() -> YoutubeEmbedPlayer(
                    youtubeId = ytFallback,
                    isFullscreen = isFullscreen,
                    onBack = onBack,
                    onToggleFullscreen = onToggleFullscreen,
                    modifier = modifier
                )
                !imdbFallback.isNullOrBlank() -> ImdbEmbedPlayer(
                    videoId = imdbFallback,
                    isFullscreen = isFullscreen,
                    onBack = onBack,
                    onToggleFullscreen = onToggleFullscreen,
                    modifier = modifier
                )
                else -> TrailerUnavailable(modifier)
            }
        }
    }
}

@Composable
private fun TrailerUnavailable(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "Trailer unavailable",
            color = Color.White.copy(alpha = 0.7f),
            fontSize = 15.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun TrailerLoadingOverlay(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier.background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            BlazeBufferingIndicator(size = 52.dp)
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Finding trailer.....",
                color = Color.White.copy(alpha = 0.85f),
                fontSize = 15.sp,
                fontWeight = FontWeight.Medium
            )
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun NativeTrailerPlayer(
    source: ResolvedTrailer,
    title: String,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val exoPlayer = remember { mutableStateOf<ExoPlayer?>(null) }

    DisposableEffect(source) {
        val okFactory = OkHttpDataSource.Factory(okhttp3.OkHttpClient.Builder().build())
            .setUserAgent(TRAILER_USER_AGENT)
        val dsFactory = DefaultDataSource.Factory(context, okFactory)

        val mediaSource: MediaSource = when (source) {
            is ResolvedTrailer.YouTube -> buildYouTubeSource(source, dsFactory)
            is ResolvedTrailer.Hls ->
                HlsMediaSource.Factory(dsFactory).createMediaSource(MediaItem.fromUri(source.url))
        }

        val player = PlayerFactory.build(
            context = context,
            mediaSourceFactory = DefaultMediaSourceFactory(dsFactory),
            playWhenReady = true,
            disableSubtitles = false
        )
        player.repeatMode = Player.REPEAT_MODE_OFF
        player.setMediaSource(mediaSource)
        player.prepare()
        player.play()

        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_ENDED) {
                    player.seekTo(0)
                    player.pause()
                }
            }
        }
        player.addListener(listener)
        exoPlayer.value = player

        onDispose {
            player.removeListener(listener)
            player.release()
            exoPlayer.value = null
        }
    }

    MediaPlayerScreen(
        player = exoPlayer.value,
        modifier = modifier.background(Color.Black),
        onBackClick = { if (isFullscreen) onToggleFullscreen() else onBack() },
        onPlayInBackgroundClick = {},
        onFullscreenClick = onToggleFullscreen,
        isInline = !isFullscreen,
        title = title,
    )
}

/** Builds the single synthesized-DASH source (or progressive fallbacks) from YouTube streams. */
@OptIn(UnstableApi::class)
private fun buildYouTubeSource(
    source: ResolvedTrailer.YouTube,
    dsFactory: androidx.media3.datasource.DataSource.Factory,
): MediaSource {
    val streams = source.streams
    val subtitleConfigurations = streams.subtitles.map { sub ->
        MediaItem.SubtitleConfiguration.Builder(Uri.parse(sub.url))
            .setMimeType(sub.mimeType)
            .setLanguage(sub.language)
            .setLabel(sub.label)
            .build()
    }
    fun mediaItem(uri: String): MediaItem = MediaItem.Builder()
        .setUri(uri)
        .setSubtitleConfigurations(subtitleConfigurations)
        .build()

    // The synthesized MPD is a single source holding every video rendition +
    // the original audio only, so the advanced player's own Quality picker
    // lists all heights and switches between them natively.
    return when {
        source.mpdUri != null ->
            DashMediaSource.Factory(dsFactory).createMediaSource(mediaItem(source.mpdUri))

        streams.videoOnlyUrl != null && streams.audioOnlyUrl != null -> {
            val video = ProgressiveMediaSource.Factory(dsFactory)
                .createMediaSource(mediaItem(streams.videoOnlyUrl))
            val audio = ProgressiveMediaSource.Factory(dsFactory)
                .createMediaSource(MediaItem.fromUri(streams.audioOnlyUrl))
            MergingMediaSource(video, audio)
        }

        else -> {
            val url = streams.progressiveUrl ?: streams.videoOnlyUrl ?: streams.audioOnlyUrl ?: ""
            ProgressiveMediaSource.Factory(dsFactory).createMediaSource(mediaItem(url))
        }
    }
}

@Composable
private fun BoxScope.TrailerOverlayButtons(
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit
) {
    if (!isFullscreen) {
        IconButton(
            onClick = onBack,
            modifier = Modifier
                .align(Alignment.TopStart)
                .padding(8.dp)
                .size(40.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                contentDescription = "Back",
                tint = Color.White
            )
        }
    }
    IconButton(
        onClick = onToggleFullscreen,
        modifier = Modifier
            .align(Alignment.TopEnd)
            .padding(8.dp)
            .size(36.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.5f))
    ) {
        Icon(
            imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
            contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun ImdbEmbedPlayer(
    videoId: String,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.domStorageEnabled = true
                    settings.setSupportMultipleWindows(false)
                    settings.setSupportZoom(false)
                    settings.builtInZoomControls = false
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    setBackgroundColor(android.graphics.Color.BLACK)
                    loadUrl("https://www.imdb.com/video/imdb/$videoId/imdb/embed?autoplay=true")
                }
            },
            onRelease = { it.destroy() }
        )

        TrailerOverlayButtons(
            isFullscreen = isFullscreen,
            onBack = onBack,
            onToggleFullscreen = onToggleFullscreen
        )
    }
}

@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun YoutubeEmbedPlayer(
    youtubeId: String,
    isFullscreen: Boolean,
    onBack: () -> Unit,
    onToggleFullscreen: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ui = remember { TrailerPlayerUiState() }
    val webViewRef = remember { mutableStateOf<WebView?>(null) }
    val revealTick = remember { mutableStateOf(0) }
    val apiOrigin = remember { com.movie.app.best.data.config.RemoteConfig.apiOrigin() }
    val pinnedPrefix = "https://www.youtube.com/embed/$youtubeId"

    val js: (String) -> Unit = { code -> webViewRef.value?.evaluateJavascript(code, null) }
    val reveal: () -> Unit = {
        ui.showControls = true
        revealTick.value++
    }

    LaunchedEffect(ui.showControls, revealTick.value) {
        if (ui.showControls) {
            delay(3000)
            ui.showControls = false
        }
    }

    Box(modifier = modifier.background(Color.Black)) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                WebView(ctx).apply {
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                    )
                    settings.javaScriptEnabled = true
                    settings.mediaPlaybackRequiresUserGesture = false
                    settings.domStorageEnabled = true
                    settings.javaScriptCanOpenWindowsAutomatically = false
                    settings.setSupportMultipleWindows(false)
                    settings.setSupportZoom(false)
                    settings.builtInZoomControls = false
                    settings.userAgentString =
                        "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Mobile Safari/537.36"
                    isVerticalScrollBarEnabled = false
                    isHorizontalScrollBarEnabled = false
                    setBackgroundColor(android.graphics.Color.BLACK)
                    addJavascriptInterface(
                        TrailerBridge(ui, Handler(Looper.getMainLooper())),
                        "AndroidBridge"
                    )
                    webViewClient = object : WebViewClient() {
                        override fun shouldOverrideUrlLoading(
                            view: WebView?,
                            request: WebResourceRequest?
                        ): Boolean {
                            val url = request?.url?.toString() ?: return true
                            return !isPinnedTarget(url, pinnedPrefix)
                        }

                        @Deprecated("Deprecated in Java")
                        override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                            return url == null || !isPinnedTarget(url, pinnedPrefix)
                        }
                    }
                    webChromeClient = object : WebChromeClient() {
                        override fun onCreateWindow(
                            view: WebView?,
                            isDialog: Boolean,
                            isUserGesture: Boolean,
                            resultMsg: Message?
                        ): Boolean = false
                    }
                    loadDataWithBaseURL(
                        apiOrigin + "/",
                        buildTrailerHtml(youtubeId, apiOrigin),
                        "text/html",
                        "UTF-8",
                        null
                    )
                    webViewRef.value = this
                }
            },
            onRelease = {
                webViewRef.value = null
                it.destroy()
            }
        )

        // Gesture layer: invisible, consumes every touch so the YouTube iframe
        // never sees a tap and can never show its own controls. Left/right halves
        // detect double-tap to seek; a single tap toggles play/pause.
        Row(modifier = Modifier.fillMaxSize()) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                js("ytToggle()")
                                reveal()
                            },
                            onDoubleTap = {
                                js("ytSeekBy(-10)")
                                reveal()
                            }
                        )
                    }
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                js("ytToggle()")
                                reveal()
                            },
                            onDoubleTap = {
                                js("ytSeekBy(10)")
                                reveal()
                            }
                        )
                    }
            )
        }

        if (!isFullscreen) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(8.dp)
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.5f))
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = Color.White
                )
            }
        }
        IconButton(
            onClick = onToggleFullscreen,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(8.dp)
                .size(36.dp)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.5f))
        ) {
            Icon(
                imageVector = if (isFullscreen) Icons.Filled.FullscreenExit else Icons.Filled.Fullscreen,
                contentDescription = if (isFullscreen) "Exit Fullscreen" else "Fullscreen",
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }

        AnimatedVisibility(
            visible = ui.showControls,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            TrailerControls(
                ui = ui,
                onTogglePlay = {
                    js("ytToggle()")
                    reveal()
                },
                onSeek = { sec -> js("ytSeekTo($sec)") },
                onInteract = { reveal() }
            )
        }
    }
}

@Composable
private fun TrailerControls(
    ui: TrailerPlayerUiState,
    onTogglePlay: () -> Unit,
    onSeek: (Float) -> Unit,
    onInteract: () -> Unit
) {
    val dur = ui.durationSec
    val shown = if (ui.dragging) ui.dragValue else ui.currentSec.coerceIn(0f, if (dur > 0f) dur else 0f)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = 0.8f))
                )
            )
            .padding(start = 10.dp, end = 10.dp, top = 28.dp, bottom = 6.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(
                onClick = onTogglePlay,
                modifier = Modifier.size(40.dp)
            ) {
                Icon(
                    imageVector = if (ui.isPlaying) Icons.Filled.Pause else Icons.Filled.PlayArrow,
                    contentDescription = if (ui.isPlaying) "Pause" else "Play",
                    tint = Color.White,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = formatTime(shown),
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
            if (dur > 0.5f) {
                Slider(
                    value = shown.coerceIn(0f, dur),
                    onValueChange = { v ->
                        ui.dragging = true
                        ui.dragValue = v
                        onInteract()
                    },
                    onValueChangeFinished = {
                        val v = ui.dragValue
                        ui.dragging = false
                        onSeek(v)
                    },
                    valueRange = 0f..dur,
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = Color.White,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                )
            } else {
                Spacer(modifier = Modifier.weight(1f))
            }
            Text(
                text = formatTime(dur),
                color = Color.White,
                fontSize = 12.sp,
                modifier = Modifier.padding(horizontal = 6.dp)
            )
        }
    }
}

private fun formatTime(seconds: Float): String {
    val t = seconds.toInt().coerceAtLeast(0)
    return String.format(java.util.Locale.US, "%d:%02d", t / 60, t % 60)
}

private fun buildTrailerHtml(youtubeId: String, origin: String): String {
    val vid = youtubeId.replace("\\", "").replace("'", "").replace("\"", "")
    val org = origin.replace("'", "").replace("\"", "")
    return """
<!DOCTYPE html>
<html>
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1, maximum-scale=1, user-scalable=no">
<meta name="referrer" content="origin">
<style>
*{margin:0;padding:0;box-sizing:border-box}
html,body{width:100%;height:100%;background:#000;overflow:hidden}
#yt{position:absolute;inset:0;width:100%;height:100%}
#yt iframe{width:100%;height:100%;border:0}
</style>
</head>
<body>
<div id="yt"></div>
<script>
var player = null;
function onYouTubeIframeAPIReady() {
  player = new YT.Player('yt', {
    width: '100%', height: '100%',
    videoId: '$vid',
    playerVars: {
      controls: 0, autoplay: 1, loop: 0, playsinline: 1,
      disablekb: 1, rel: 0, modestbranding: 1,
      iv_load_policy: 3, fs: 0, enablejsapi: 1, origin: '$org'
    },
    events: {
      onReady: function (e) { try { e.target.playVideo(); } catch (x) {} },
      onStateChange: function (e) {
        try { AndroidBridge.onState('' + e.data); } catch (x) {}
        if (e.data === 0) { try { e.target.seekTo(0, true); e.target.pauseVideo(); } catch (x) {} }
      }
    }
  });
  setInterval(function () {
    if (!player || !player.getPlayerState) return;
    try {
      AndroidBridge.onTick(JSON.stringify({
        c: player.getCurrentTime(),
        d: player.getDuration(),
        s: player.getPlayerState()
      }));
    } catch (x) {}
  }, 500);
}
function ytToggle() {
  if (!player) return;
  var s = player.getPlayerState();
  if (s === 1) player.pauseVideo(); else player.playVideo();
}
function ytSeekTo(t) { if (player) player.seekTo(t, true); }
function ytSeekBy(d) { if (player) player.seekTo(player.getCurrentTime() + d, true); }
</script>
<script src="https://www.youtube.com/iframe_api"></script>
</body>
</html>
""".trimIndent()
}

/** Allow only the one embed being played (plus inert about:/data: frames); block everything else. */
private fun isPinnedTarget(url: String, pinnedPrefix: String): Boolean {
    if (url.startsWith("about:") || url.startsWith("data:")) return true
    if (!url.startsWith(pinnedPrefix)) return false
    val rest = url.removePrefix(pinnedPrefix)
    return rest.isEmpty() || rest.startsWith("?") || rest.startsWith("/") || rest.startsWith("#")
}
