package com.movie.app.best.ui.screens.moviewatch

import android.content.Context
import android.content.pm.ActivityInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import com.movie.app.best.data.settings.PlayerRotationSettings
import com.movie.app.best.ui.screens.player.extensions.resetScreenBrightness
import com.movie.app.best.util.NetworkUtils
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.SmartDisplay
import androidx.compose.material3.CircularProgressIndicator
import com.movie.app.best.ui.components.BlazeBufferingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import coil.compose.AsyncImage
import com.movie.app.best.BuildConfig
import com.movie.app.best.data.debug.DebugInterceptor
import com.movie.app.best.data.debug.Zee5False404Interceptor
import com.movie.app.best.data.repository.FirebaseRepository
import com.movie.app.best.data.model.CrewPerson
import com.movie.app.best.data.model.CommentTarget
import com.movie.app.best.ui.components.GlassBadge
import com.movie.app.best.ui.components.CollapsibleCrewRow
import com.movie.app.best.ui.components.InterestsGenreSection
import com.movie.app.best.ui.components.LoginRequiredDialog
import com.movie.app.best.ui.components.WatchActionRow
import com.movie.app.best.ui.screens.auth.AuthViewModel
import com.movie.app.best.ui.screens.moviedetail.components.CommentsSheet
import com.movie.app.best.ui.screens.moviedetail.components.CommentsViewModel
import com.movie.app.best.ui.screens.moviedetail.components.FindingSimilarSection
import com.movie.app.best.ui.screens.moviedetail.components.MoreLikeThisSection
import com.movie.app.best.ui.screens.moviedetail.components.StreamRequestResultModal
import com.movie.app.best.ui.screens.moviedetail.components.StreamRequestWaitingPopup
import com.movie.app.best.ui.screens.player.MediaPlayerScreen
import com.movie.app.best.ui.screens.player.PlayerFactory
import com.movie.app.best.ui.screens.player.ServerScanOverlay
import com.movie.app.best.ui.theme.AppBlack
import com.movie.app.best.ui.theme.AppRed
import com.movie.app.best.ui.theme.SecondaryText
import com.movie.app.best.util.FullscreenPlayerState
import com.movie.app.best.util.ImmersiveMode
import com.movie.app.best.util.ShareLinks
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import okhttp3.OkHttpClient

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieWatchScreen(
    onBackClick: () -> Unit,
    onMovieClick: (String, String) -> Unit = { _, _ -> },
    onCelebClick: (String, String) -> Unit = { _, _ -> },
    onInterestClick: (String, String) -> Unit = { _, _ -> },
    onLoginRequired: () -> Unit = {},
    viewModel: MovieWatchViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsState()
    val context = LocalContext.current
    val activity = context as? android.app.Activity
    val lifecycleOwner = LocalLifecycleOwner.current
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.uiState.collectAsState()
    val commentsViewModel: CommentsViewModel = hiltViewModel()
    var showLoginDialog by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var lastTap by remember { mutableStateOf(Offset.Unspecified) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val gate: (() -> Unit) -> Unit = { action ->
        if (authState.isLoggedIn) action() else showLoginDialog = true
    }

    val firebaseRepository = remember {
        dagger.hilt.android.EntryPointAccessors.fromApplication(
            context.applicationContext,
            com.movie.app.best.data.repository.FirebaseRepositoryEntryPoint::class.java
        ).firebaseRepository()
    }
    val slug = viewModel.contentSlug
    val title = viewModel.title
    val playerTitle = state.titleDetails?.primaryTitle?.takeIf { it.isNotBlank() } ?: title

    // Write to History once playback actually starts (retried when title details arrive later).
    LaunchedEffect(state.currentM3u8, state.titleDetails) {
        if (!state.currentM3u8.isNullOrBlank()) viewModel.recordHistory()
    }

    var exoPlayer by remember { mutableStateOf<ExoPlayer?>(null) }
    var isFullscreen by remember { mutableStateOf(false) }
    var langSwitchSeek by remember { mutableStateOf(0L) }
    var videoAspect by remember { mutableFloatStateOf(16f / 9f) }

    LaunchedEffect(state.currentM3u8) {
        videoAspect = 16f / 9f
    }

    val animatedAspect by animateFloatAsState(
        targetValue = videoAspect,
        animationSpec = tween(durationMillis = 350, easing = FastOutSlowInEasing),
        label = "inline_player_aspect"
    )

    LaunchedEffect(isFullscreen) {
        FullscreenPlayerState.isActive = isFullscreen
        activity?.let {
            if (isFullscreen) ImmersiveMode.enter(it) else ImmersiveMode.exit(it)
        }
    }
    DisposableEffect(Unit) {
        onDispose { FullscreenPlayerState.isActive = false }
    }

    // Resume position
    var resumePos by remember { mutableStateOf(0L) }
    var serverFailoverSeek by remember { mutableStateOf(0L) }
    var consecutiveErrors by remember { mutableStateOf(0) }
    var hasResumed by remember { mutableStateOf(false) }

    val mainHandler = remember { android.os.Handler(android.os.Looper.getMainLooper()) }
    val connectivityManager = remember {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
    }
    DisposableEffect(connectivityManager) {
        val cm = connectivityManager ?: return@DisposableEffect onDispose {}
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                mainHandler.post {
                    exoPlayer?.let { player ->
                        if (player.playbackState == Player.STATE_IDLE) {
                            try {
                                if (serverFailoverSeek > 0L) player.seekTo(serverFailoverSeek)
                                player.prepare()
                                player.play()
                            } catch (_: Exception) {}
                        }
                    }
                }
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        try {
            cm.registerNetworkCallback(request, callback)
        } catch (_: Exception) {}
        onDispose {
            try { cm.unregisterNetworkCallback(callback) } catch (_: Exception) {}
        }
    }

    LaunchedEffect(state.playToken, state.currentM3u8, state.selectedOptionId) {
        val m3u8 = state.currentM3u8
        hasResumed = false
        resumePos = 0L
        if (m3u8 == null) {
            exoPlayer?.release()
            exoPlayer = null
            return@LaunchedEffect
        }

        exoPlayer?.release()

        // Priority 1: Server failover seek; Priority 2: Language switch seek; Priority 3: Saved progress
        if (serverFailoverSeek > 0) {
            resumePos = serverFailoverSeek
            serverFailoverSeek = 0L
        } else if (langSwitchSeek > 0) {
            resumePos = langSwitchSeek
            langSwitchSeek = 0L
        } else if (slug.isNotEmpty()) {
            val saved = firebaseRepository.getLocalProgress(slug)
            resumePos = saved?.progressMs ?: 0L
        }

        val isSourceHub = state.activeSource == "sourcehub"
        val referer = com.movie.app.best.data.config.RemoteConfig.playerReferer()

        val okClient = OkHttpClient.Builder()
            .followRedirects(true).followSslRedirects(true)
            .addInterceptor(Zee5False404Interceptor())
            .addInterceptor(DebugInterceptor())
            .addInterceptor(com.movie.app.best.data.telemetry.NetTraceInterceptor()).build()

        // SourceHub sources are strict about headers: some origins 403 on ANY Referer/Origin
        // (anti-hotlink), so send ONLY the headers the source itself declares — no defaults.
        val requestProps = mutableMapOf<String, String>()
        if (!isSourceHub) {
            requestProps["Referer"] = referer
            requestProps["Accept"] = "*/*"
        }
        state.currentHeaders.forEach { (k, v) ->
            if (k.isNotBlank() && v.isNotBlank()) requestProps[k] = v
        }

        val okFactory = OkHttpDataSource.Factory(okClient)
        if (!isSourceHub) {
            okFactory.setUserAgent("Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/125.0.0.0 Mobile Safari/537.36")
        }
        okFactory.setDefaultRequestProperties(requestProps)

        val dsFactory = DefaultDataSource.Factory(context, okFactory)
        // hls → HLS playlist source; mp4/mkv → sniffing default factory (progressive with Range-based seeking)
        val mediaFactory: MediaSource.Factory =
            if (state.currentPlaybackType.equals("hls", ignoreCase = true))
                HlsMediaSource.Factory(dsFactory)
            else
                DefaultMediaSourceFactory(dsFactory)

        val player = PlayerFactory.build(
            context = context,
            mediaSourceFactory = mediaFactory
        )

        player.setMediaItem(MediaItem.fromUri(m3u8))
        player.prepare()
        player.playWhenReady = true
        exoPlayer = player
    }

    // Resume seek once ready
    LaunchedEffect(resumePos) {
        if (resumePos > 0 && !hasResumed && exoPlayer != null) {
            if (exoPlayer?.playbackState == Player.STATE_READY) {
                hasResumed = true
                val seekTo = resumePos
                resumePos = 0L
                exoPlayer?.seekTo(seekTo)
            }
        }
    }

    DisposableEffect(exoPlayer) {
        val player = exoPlayer ?: return@DisposableEffect onDispose {}
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    consecutiveErrors = 0
                    if (resumePos > 0 && !hasResumed) {
                        hasResumed = true
                        val duration = exoPlayer?.duration ?: 0L
                        val seekTo = if (duration > 2000L) resumePos.coerceIn(0L, duration - 2000L) else resumePos
                        resumePos = 0L
                        exoPlayer?.seekTo(seekTo)
                    }
                }
                activity?.let {
                    val playing = player.isPlaying
                    ImmersiveMode.keepScreenOn(it, playing || playbackState == Player.STATE_BUFFERING)
                }
            }
            override fun onIsPlayingChanged(isPlaying: Boolean) {
                if (isPlaying) {
                    consecutiveErrors = 0
                }
                activity?.let {
                    val pState = player.playbackState
                    ImmersiveMode.keepScreenOn(it, isPlaying || pState == Player.STATE_BUFFERING)
                }
            }
            override fun onPlayerError(error: PlaybackException) {
                val currentPos = player.currentPosition
                runCatching {
                    com.movie.app.best.data.debug.NetworkLogger.logAction(
                        "PLAYER_ERR",
                        "code=${error.errorCodeName} msg=${error.message} cause=${error.cause?.javaClass?.simpleName}: ${error.cause?.message} " +
                            "state=${player.playbackState} pos=$currentPos url=${state.currentM3u8}"
                    )
                }
                if (currentPos > 0L) {
                    serverFailoverSeek = currentPos
                }

                // 0. Check if user's device lost internet connection (Wi-Fi off / no data):
                if (NetworkUtils.isDeviceOffline(context, error)) {
                    // 🚫 Device is offline -> DO NOT count strikes, DO NOT switch servers!
                    return
                }

                val isDeadOnArrival = player.currentPosition == 0L && player.playbackState == Player.STATE_IDLE
                if (isDeadOnArrival) {
                    consecutiveErrors = 0
                    viewModel.reportPlayerFailure(error, player)
                    viewModel.onPlaybackError()
                    return
                }

                consecutiveErrors++
                if (consecutiveErrors < 3) {
                    // Strike 1 or 2: Attempt re-prepare with preserved position
                    if (currentPos > 0L) player.seekTo(currentPos)
                    player.prepare()
                    player.play()
                } else {
                    // Strike 3: Dead server confirmed -> Switch to next server with preserved position!
                    consecutiveErrors = 0
                    viewModel.reportPlayerFailure(error, player)
                    viewModel.onPlaybackError()
                }
            }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    val ratio = videoSize.width.toFloat() / videoSize.height.toFloat()
                    videoAspect = ratio.coerceIn(1.33f, 2.45f)
                }
            }
        }
        player.addListener(listener)
        if (player.videoSize.width > 0 && player.videoSize.height > 0) {
            val ratio = player.videoSize.width.toFloat() / player.videoSize.height.toFloat()
            videoAspect = ratio.coerceIn(1.33f, 2.45f)
        }
        onDispose {
            player.removeListener(listener)
            activity?.let { ImmersiveMode.keepScreenOn(it, false) }
        }
    }

    // Progress save loop
    LaunchedEffect(exoPlayer) {
        if (exoPlayer == null) return@LaunchedEffect
        if (slug.isEmpty()) return@LaunchedEffect
        while (true) {
            delay(10_000)
            val pos = exoPlayer?.currentPosition ?: 0
            val dur = exoPlayer?.duration ?: 0
            if (pos > 0 && dur > 0) {
                firebaseRepository.updateProgressLocal(slug, pos, dur)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_PAUSE -> exoPlayer?.pause()
                Lifecycle.Event.ON_RESUME -> { if (exoPlayer?.playbackState == Player.STATE_READY) exoPlayer?.play() }
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            val pos = exoPlayer?.currentPosition ?: 0
            val dur = exoPlayer?.duration ?: 0
            if (pos > 0 && dur > 0 && slug.isNotEmpty()) {
                firebaseRepository.updateProgressLocal(slug, pos, dur)
                val repo = firebaseRepository
                val s = slug
                Thread {
                    try { runBlocking { repo.updateProgress(s, pos, dur) } } catch (_: Exception) {}
                }.start()
            }
            exoPlayer?.release()
            exoPlayer = null
            activity?.resetScreenBrightness()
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

    val onLangSelect: (String) -> Unit = { lang ->
        exoPlayer?.let { p ->
            if (p.duration > 0) langSwitchSeek = p.currentPosition.coerceIn(0L, p.duration)
        }
        viewModel.selectLanguage(lang)
    }

    val onServerSelect: (String) -> Unit = { id ->
        exoPlayer?.let { p ->
            if (p.duration > 0) langSwitchSeek = p.currentPosition.coerceIn(0L, p.duration)
        }
        viewModel.selectOption(id)
    }

    // Server picker shows exactly what the hub composed — one row per server, with its full
    // language list in red (server-sent, never the playing track's language).
    val serverOptions = state.options.takeIf { it.isNotEmpty() }

    val customAudioTracks = state.availableLanguages.takeIf { it.size > 1 }

    BackHandler {
        if (isFullscreen) {
            exitFullscreen()
        } else {
            activity?.let { ImmersiveMode.exit(it) }
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            onBackClick()
        }
    }

    if (!state.imdbReady) {
        // Full-screen gate: page needs IMDb title/cast details (interest, cast & crew...)
        // before it can be built — max 4s. Stream/scan keep running behind this.
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                BlazeBufferingIndicator(size = 52.dp)
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Loading...",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
        return
    }

    if (isFullscreen) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            if (exoPlayer != null) {
                key(exoPlayer) {
                    MediaPlayerScreen(
                        player = exoPlayer,
                        modifier = Modifier.fillMaxSize(),
                        onBackClick = { exitFullscreen() },
                        onPlayInBackgroundClick = {},
                        onFullscreenClick = { exitFullscreen() },
                        isInline = false,
                        title = playerTitle,
                        customAudioTracks = customAudioTracks,
                        selectedAudioTrack = state.selectedLanguage,
                        onAudioTrackSelected = onLangSelect,
                        serverOptions = serverOptions,
                        selectedServerOptionId = state.selectedOptionId,
                        onServerOptionSelected = onServerSelect,
                    )
                }
            } else {
                ServerScanOverlay(
                    modifier = Modifier.fillMaxSize(),
                    title = playerTitle,
                    rows = state.serverScan,
                    posterUrl = viewModel.posterUrl.takeIf { it.isNotEmpty() }
                )
            }
        }
        return
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AppBlack)
            .onGloballyPositioned { rootCoords = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val coords = rootCoords ?: return@awaitEachGesture
                    lastTap = coords.localToWindow(down.position)
                }
            }
    ) {
    Column(
        modifier = Modifier
            .fillMaxSize()
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsTopHeight(WindowInsets.statusBars)
                .background(Color.Black)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(animatedAspect)
                .background(Color.Black)
                .zIndex(1f)
        ) {
            if (exoPlayer != null) {
                key(exoPlayer) {
                    MediaPlayerScreen(
                        player = exoPlayer,
                        modifier = Modifier.fillMaxSize(),
                        onBackClick = {
                            activity?.let { ImmersiveMode.exit(it) }
                            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
                            onBackClick()
                        },
                        onPlayInBackgroundClick = {},
                        onFullscreenClick = { enterFullscreen() },
                        isInline = true,
                        title = playerTitle,
                        customAudioTracks = customAudioTracks,
                        selectedAudioTrack = state.selectedLanguage,
                        onAudioTrackSelected = onLangSelect,
                        serverOptions = serverOptions,
                        selectedServerOptionId = state.selectedOptionId,
                        onServerOptionSelected = onServerSelect,
                    )
                }
            } else if (state.error != null) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        val thumbUrl = viewModel.posterUrl.takeIf { it.isNotEmpty() }
                        if (thumbUrl != null) {
                            AsyncImage(
                                model = thumbUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.5f))
                            )
                        }
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.SmartDisplay,
                                contentDescription = "Source not found",
                                tint = Color.White,
                                modifier = Modifier.size(40.dp)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Source not found",
                                color = Color.White.copy(alpha = 0.9f),
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "Stream isn't available yet",
                                color = Color.White.copy(alpha = 0.6f),
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(14.dp))
                            val capsuleBg = if (state.streamRequested) {
                                Brush.linearGradient(colors = listOf(Color(0xFF1B5E20).copy(alpha = 0.5f), Color(0xFF2E7D32).copy(alpha = 0.3f)))
                            } else {
                                Brush.linearGradient(colors = listOf(Color(0xFFE50914), Color(0xFFB71C1C)))
                            }
                            val borderBrush = if (state.streamRequested) {
                                Brush.linearGradient(colors = listOf(Color(0xFF4CAF50).copy(alpha = 0.6f), Color(0xFF81C784).copy(alpha = 0.3f)))
                            } else {
                                Brush.linearGradient(colors = listOf(Color(0xFFFF5252), Color(0xFFFFD700), Color(0xFFFF5252)))
                            }
                            Box(
                                modifier = Modifier
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(22.dp))
                                    .background(capsuleBg)
                                    .border(
                                        width = if (!state.streamRequested) 1.dp else 0.5.dp,
                                        brush = borderBrush,
                                        shape = RoundedCornerShape(22.dp)
                                    )
                                    .clickable(enabled = !state.streamRequested) { gate { viewModel.requestStream() } }
                                    .padding(horizontal = 20.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    if (state.streamRequested) {
                                        Icon(
                                            imageVector = Icons.Default.Star,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = Color(0xFF81C784)
                                        )
                                    } else {
                                        Icon(
                                            imageVector = Icons.Default.SmartDisplay,
                                            contentDescription = null,
                                            modifier = Modifier.size(18.dp),
                                            tint = Color.White
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (state.streamRequested) "Requested ✓" else "Request Stream",
                                        color = if (state.streamRequested) Color(0xFFA5D6A7) else Color.White,
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                } else {
                    ServerScanOverlay(
                        modifier = Modifier.fillMaxSize(),
                        title = playerTitle,
                        rows = state.serverScan,
                        posterUrl = viewModel.posterUrl.takeIf { it.isNotEmpty() }
                    )
                }
            }

        LazyColumn(
            modifier = Modifier.fillMaxSize()
        ) {
            item(key = "movie_meta") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(AppBlack)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    val headerTitle = state.titleDetails?.primaryTitle?.takeIf { it.isNotBlank() } ?: title
                    Text(
                        text = headerTitle,
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        val year = state.titleDetails?.startYear?.takeIf { it > 0 }?.toString()
                        year?.let {
                            Text(
                                text = it,
                                color = SecondaryText,
                                fontSize = 12.sp
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        state.ageRating.takeIf { it.isNotBlank() }?.let {
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(4.dp))
                                    .border(0.5.dp, SecondaryText, RoundedCornerShape(4.dp))
                                    .padding(horizontal = 6.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = it,
                                    color = Color.White,
                                    fontSize = 11.sp
                                )
                            }
                            Spacer(modifier = Modifier.width(6.dp))
                        }
                        GlassBadge(text = "HD", tint = Color.White)
                    }

                    WatchActionRow(
                        isLiked = state.isLiked,
                        isInMyList = state.isBookmarked,
                        onLikeClick = { gate { viewModel.toggleLike() } },
                        onMyListClick = { gate { viewModel.toggleBookmark() } },
                        onShareClick = { ShareLinks.share(context, ShareLinks.movie(slug), title) },
                        onCommentClick = { gate { showComments = true } }
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val description = state.titleDetails?.plot?.takeIf { it.isNotBlank() }
                        ?: state.backendDescription?.takeIf { it.isNotBlank() }
                    description?.let { desc ->
                        Text(
                            text = desc,
                            color = Color.White.copy(alpha = 0.75f),
                            fontSize = 13.sp,
                            maxLines = 3,
                            overflow = TextOverflow.Ellipsis,
                            lineHeight = 19.sp
                        )
                    }

                    val titleDetails = state.titleDetails
                    val crew = when {
                        state.crewCredits.isNotEmpty() -> state.crewCredits
                        titleDetails != null -> {
                            val directors = titleDetails.directors.map { CrewPerson.fromName(it, CrewPerson.CAT_DIRECTOR) }
                            val stars = titleDetails.stars.map { CrewPerson.fromName(it, CrewPerson.CAT_ACTOR) }
                            CrewPerson.sortCrew(directors + stars)
                        }
                        state.backendCast.isNotBlank() -> {
                            state.backendCast.split(",").mapNotNull { name ->
                                val trimmed = name.trim()
                                if (trimmed.isNotBlank()) CrewPerson(displayName = trimmed) else null
                            }
                        }
                        else -> emptyList()
                    }
                    if (crew.isNotEmpty()) {
                        CollapsibleCrewRow(crew, onNameClick = onCelebClick)
                    }

                    val watchInterests = titleDetails?.interests ?: emptyList()
                    if (watchInterests.isNotEmpty()) {
                        InterestsGenreSection(
                            interests = watchInterests,
                            onInterestClick = onInterestClick
                        )
                    }
                }
            }

            item(key = "movie_divider") {
                Spacer(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.07f))
                )
            }

            item(key = "movie_similar") {
                if (state.isSimilarLoading) {
                    FindingSimilarSection()
                } else if (state.similarMovies.isNotEmpty()) {
                    MoreLikeThisSection(
                        movies = state.similarMovies,
                        onMovieClick = { movieSlug, isSeries, imdbId ->
                            if (!isSeries) onMovieClick(movieSlug, imdbId)
                        }
                    )
                }
                Spacer(modifier = Modifier.height(80.dp))
            }
        }
    }

    if (showComments) {
        CommentsSheet(
            target = CommentTarget(
                slug = viewModel.contentSlug,
                imdbId = viewModel.contentImdbId,
                isSeries = false
            ),
            isLoggedIn = authState.isLoggedIn,
            onLoginRequired = onLoginRequired,
            onDismiss = { showComments = false },
            viewModel = commentsViewModel
        )
    }

    // Stream request overlays
    if (state.isStreamRequesting) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center
        ) {
            StreamRequestWaitingPopup()
        }
    }

    if (state.showStreamRequestResult && state.streamRequestResult != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            StreamRequestResultModal(
                result = state.streamRequestResult!!,
                onDismiss = { viewModel.dismissStreamRequestResult() }
            )
        }
    }

    if (showLoginDialog) {
        LoginRequiredDialog(
            onLoginClick = {
                showLoginDialog = false
                onLoginRequired()
            },
            onDismiss = { showLoginDialog = false },
            anchorCenter = lastTap.takeIf { it != Offset.Unspecified }
        )
    }
    }
}
