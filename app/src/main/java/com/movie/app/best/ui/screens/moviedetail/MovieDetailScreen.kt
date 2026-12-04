package com.movie.app.best.ui.screens.moviedetail

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.movie.app.best.data.model.MovieDetails
import com.movie.app.best.data.settings.ModerationSettings
import com.movie.app.best.ui.components.CelebrationOverlay
import com.movie.app.best.ui.components.ErrorView
import com.movie.app.best.ui.components.LoginRequiredDialog
import com.movie.app.best.ui.components.QualityConfirmDialog
import com.movie.app.best.ui.components.SkeletonDetailPage
import com.movie.app.best.ui.components.StorylineWarningBadge
import com.movie.app.best.ui.components.CollapsibleCrewRow
import com.movie.app.best.ui.screens.auth.AuthViewModel
import com.movie.app.best.ui.screens.moviedetail.components.*
import com.movie.app.best.data.model.DownloadPhase
import com.movie.app.best.ui.util.CfBypassHost
import com.movie.app.best.util.ShareLinks

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun MovieDetailScreen(
    slug: String,
    onBackClick: () -> Unit,
    onPlayClick: (playerUrl: String, streamUrl: String, title: String, youtubeId: String, movieId: String, slug: String) -> Unit,
    onTrailerClick: (youtubeId: String, title: String, imdbId: String, isSeries: Boolean) -> Unit = { _, _, _, _ -> },
    onWatchClick: (imdbId: String, title: String, movieId: String, slug: String, hasStream: Boolean, playerUrl: String, posterUrl: String, cast: String, director: String, description: String, genres: String) -> Unit = { _, _, _, _, _, _, _, _, _, _, _ -> },
    onSeriesClick: (slug: String, imdbId: String) -> Unit,
    onMovieClick: (slug: String, imdbId: String) -> Unit = { _, _ -> },
    onDownloadClick: (linkUrl: String) -> Unit = { },
    onGoToDownloads: () -> Unit = {},
    onOpenExtractedSeries: (String, String, String) -> Unit = { _, _, _ -> },
    onCelebClick: (String, String) -> Unit = { _, _ -> },
    onInterestClick: (String, String) -> Unit = { _, _ -> },
    onLoginRequired: () -> Unit = {},
    viewModel: MovieDetailViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.uiState.collectAsState()
    var showLoginDialog by remember { mutableStateOf(false) }
    var showComments by remember { mutableStateOf(false) }
    var showPGInfo by remember { mutableStateOf(false) }
    val commentsViewModel: CommentsViewModel = hiltViewModel()
    val pgInfoViewModel: PGInfoViewModel = hiltViewModel()
    var lastTap by remember { mutableStateOf(Offset.Unspecified) }
    var rootCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    val gate: (() -> Unit) -> Unit = { action ->
        if (authState.isLoggedIn) action() else showLoginDialog = true
    }

    var hasStoragePermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q)
                context.checkSelfPermission(Manifest.permission.WRITE_EXTERNAL_STORAGE) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
            else true
        )
    }
    var hasNotifPermission by remember {
        mutableStateOf(
            if (Build.VERSION.SDK_INT >= 33)
                context.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                        android.content.pm.PackageManager.PERMISSION_GRANTED
            else true
        )
    }
    var showDownloadSheet by remember { mutableStateOf(false) }
    var pendingDownload by remember { mutableStateOf<Pair<String, Int?>?>(null) }

    LaunchedEffect(uiState.downloadPhase) {
        if (uiState.downloadPhase != DownloadPhase.NONE && !showDownloadSheet && uiState.movie != null) {
            showDownloadSheet = true
        }
    }

    val storageLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasStoragePermission = granted
        if (granted) pendingDownload?.let { viewModel.resolveDownloadLink(it.first, it.second); pendingDownload = null }
    }
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasNotifPermission = granted
        pendingDownload?.let { viewModel.resolveDownloadLink(it.first, it.second); pendingDownload = null }
    }

    fun requestDownload(linkUrl: String, linkId: Int? = null) {
        when {
            Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q && !hasStoragePermission -> {
                pendingDownload = Pair(linkUrl, linkId)
                storageLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
            Build.VERSION.SDK_INT >= 33 && !hasNotifPermission -> {
                pendingDownload = Pair(linkUrl, linkId)
                notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
            else -> viewModel.resolveDownloadLink(linkUrl, linkId)
        }
    }

    // ── Render ─────────────────────────────────────────────
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .onGloballyPositioned { rootCoords = it }
            .pointerInput(Unit) {
                awaitEachGesture {
                    val down = awaitFirstDown()
                    val coords = rootCoords ?: return@awaitEachGesture
                    lastTap = coords.localToWindow(down.position)
                }
            },
        contentAlignment = Alignment.Center
    ) {
        when {
            !uiState.isReady && uiState.error == null -> SkeletonDetailPage()
            uiState.error != null && uiState.movie == null -> {
                ErrorView(
                    error   = uiState.error ?: "Failed to load details",
                    onRetry = viewModel::loadMovieDetails
                )
            }
            uiState.isReady -> {
                MovieDetailContent(
                    movie              = uiState.movie!!,
                    uiState            = uiState,
                    onBackClick        = onBackClick,
                    onPlayClick        = onPlayClick,
                    onTrailerClick     = onTrailerClick,
                    onWatchClick       = onWatchClick,
                    onDownloadClick    = { showDownloadSheet = true },
                    onCommentClick     = { showComments = true },
                    onPGInfoClick      = { showPGInfo = true },
                    onRequestStream    = { gate { viewModel.requestStream() } },
                    onSeriesClick      = onSeriesClick,
                    onToggleBookmark   = { gate { viewModel.toggleBookmark() } },
                    onToggleLike       = { gate { viewModel.toggleLike() } },
                    onReportClick      = { gate { viewModel.openReportDrawer() } },
                    onContentClick     = { slug, isSeries, imdbId ->
                        if (isSeries) onSeriesClick(slug, imdbId)
                        else onMovieClick(slug, imdbId)
                    },
                    onGoToDownloads    = onGoToDownloads,
                    onOpenExtractedSeries = onOpenExtractedSeries,
                    onCelebClick       = onCelebClick,
                    onInterestClick    = onInterestClick
                )
            }
        }

        CelebrationOverlay(
            play = uiState.showCelebration,
            onFinished = viewModel::dismissCelebration
        )

        if (showDownloadSheet && uiState.movie != null) {
            androidx.compose.material3.ModalBottomSheet(
                onDismissRequest = { showDownloadSheet = false },
                sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                containerColor = Color.Transparent,
                dragHandle = null,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
            ) {
                DownloadBottomSheetContent(
                    downloadLinks = uiState.downloadLinks,
                    downloadLoadingLinkId = uiState.downloadLoadingLinkId,
                    downloadLogs = uiState.downloadLogs,
                    downloadPhase = uiState.downloadPhase,
                    downloadProgress = uiState.downloadProgress,
                    downloadError = uiState.downloadError,
                    downloadFailureReason = uiState.downloadFailureReason,
                    onStartDownload = { linkUrl, linkId -> requestDownload(linkUrl, linkId) },
                    onDismiss = { showDownloadSheet = false },
                    onGoToDownloads = {
                        showDownloadSheet = false
                        onGoToDownloads()
                    },
                    isZip = uiState.downloadIsZip,
                    extractionProgress = uiState.downloadExtractionProgress,
                    bypassLogs = uiState.downloadBypassLogs,
                    downloadFallbackInfo = uiState.downloadFallbackInfo
                )
            }
        }

        CfBypassHost(
            bypassUrl = uiState.downloadBypassUrl,
            onLog = { line -> viewModel.appendBypassLog(line) },
            onSolved = { result -> viewModel.onBypassSolved(result) },
            onFailed = { viewModel.onBypassFailed() }
        )

        if (uiState.showReportDrawer) {
            androidx.compose.material3.ModalBottomSheet(
                onDismissRequest = viewModel::closeReportDrawer,
                containerColor = Color.Transparent,
                dragHandle = null,
                tonalElevation = 0.dp,
                shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            ) {
                ReportDrawer(
                    movieId = uiState.movie?.id ?: 0,
                    currentModeration = uiState.movie?.contentModeration,
                    isModerator = uiState.isModerator,
                    onSubmit = { movieId, reportType, reason ->
                        viewModel.submitUserReport(movieId, reportType, reason)
                    },
                    onInstantCheck = { movieId, reportType, reason ->
                        viewModel.submitContentModeration(movieId, reportType, reason)
                    },
                    onModeratorVerdict = { movieId, poster, screenshots, storyline, reasoning ->
                        viewModel.submitModeratorVerdict(movieId, poster, screenshots, storyline, reasoning)
                    },
                    onDismiss = viewModel::closeReportDrawer,
                    isSubmitting = uiState.isSubmittingReport
                )
            }
        }

        if (showComments && uiState.movie != null) {
            CommentsSheet(
                target = com.movie.app.best.data.model.CommentTarget(
                    movieId = uiState.movie!!.id,
                    slug = uiState.movie!!.slug
                ),
                isLoggedIn = authState.isLoggedIn,
                onLoginRequired = onLoginRequired,
                onDismiss = { showComments = false },
                viewModel = commentsViewModel
            )
        }

        if (showPGInfo && uiState.movie != null) {
            PGInfoSheet(
                imdbId = uiState.movie!!.imdbId,
                onDismiss = { showPGInfo = false },
                viewModel = pgInfoViewModel
            )
        }

        if (uiState.showReportWaiting) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.8f)),
                contentAlignment = Alignment.Center
            ) {
                ReportWaitingPopup(isObjection = uiState.isObjectionReport)
            }
        }

        if (uiState.reportSuccessMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                ReportSuccessModal(
                    message = uiState.reportSuccessMessage!!,
                    onDismiss = viewModel::dismissReportSuccess
                )
            }
        }

        if (uiState.reportModerationResult != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center
            ) {
                ReportResultModal(
                    moderation = uiState.reportModerationResult!!,
                    previousModeration = uiState.previousModerationResult,
                    isObjection = uiState.isObjectionReport,
                    onDismiss = viewModel::dismissReportResult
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

        uiState.qualityConfirm?.let { req ->
            QualityConfirmDialog(
                request = req,
                onChoose = { id -> viewModel.chooseQuality(id) }
            )
        }
    }
}

// ─────────────────────────────────────────────────────────
//  Content (main layout)
// ─────────────────────────────────────────────────────────
@Composable
private fun MovieDetailContent(
    movie: MovieDetails,
    uiState: MovieDetailUiState,
    onBackClick: () -> Unit,
    onPlayClick: (String, String, String, String, String, String) -> Unit,
    onTrailerClick: (String, String, String, Boolean) -> Unit = { _, _, _, _ -> },
    onWatchClick: (String, String, String, String, Boolean, String, String, String, String, String, String) -> Unit,
    onDownloadClick: () -> Unit,
    onCommentClick: () -> Unit,
    onPGInfoClick: () -> Unit,
    onRequestStream: () -> Unit,
    onSeriesClick: (String, String) -> Unit,
    onToggleBookmark: () -> Unit,
    onToggleLike: () -> Unit,
    onReportClick: () -> Unit = {},
    onContentClick: (String, Boolean, String) -> Unit = { _, _, _ -> },
    onGoToDownloads: () -> Unit = {},
    onOpenExtractedSeries: (String, String, String) -> Unit = { _, _, _ -> },
    onCelebClick: (String, String) -> Unit = { _, _ -> },
    onInterestClick: (String, String) -> Unit = { _, _ -> }
) {
    val context = LocalContext.current
    val isContentHidden = ModerationSettings.shouldHideDetail(context, movie.contentModeration)

    val titleDetails = uiState.titleDetails
    val displayRating = titleDetails?.let {
        if (it.ratingValue > 0) String.format("%.1f", it.ratingValue) else null
    } ?: movie.rating
    val displayVotes = titleDetails?.let {
        if (it.voteCount > 0) "  (${formatVoteCount(it.voteCount)})" else null
    }

    val crew = uiState.crewCredits
    val interests = titleDetails?.interests ?: emptyList()

    if (isContentHidden) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            DetailHeroSection(
                movie       = movie,
                onBackClick = onBackClick,
                onReportClick = onReportClick,
                forceBlur   = true,
                minimal     = true
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black)
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Spacer(Modifier.height(32.dp))
                Text(
                    text = "⚠️",
                    fontSize = 40.sp,
                    color = Color.White
                )
                Spacer(Modifier.height(16.dp))
                Text(
                    text = "Content is hidden due to the app's moderation filter",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Medium
                )
                Spacer(Modifier.height(40.dp))
            }
        }
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        // 1. Full-bleed hero
        DetailHeroSection(
            movie       = movie,
            onBackClick = onBackClick,
            onReportClick = onReportClick,
            overrideRating = displayRating,
            overrideVotes = displayVotes
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(Color.Black)
        ) {
            // 2. Play + Download + My List buttons
            DetailActionButtons(
                hasStream       = movie.hasStream || movie.playerUrl.isNotEmpty(),
                streamRequested = uiState.streamRequested,
                isInMyList      = uiState.isBookmarked,
                isLiked         = uiState.isLiked,
                hasDownloadLinks = uiState.downloadLinks.isNotEmpty(),
                alwaysShowWatch = true,
                youtubeId       = movie.youtubeId,
                imdbId          = movie.imdbId,
                onPlayClick     = {
                    onWatchClick(movie.imdbId, movie.title, movie.id.toString(), movie.slug, movie.hasStream, movie.playerUrl, movie.posterUrl, movie.cast, movie.director, movie.description, uiState.fallbackGenres.joinToString(","))
                },
                onDownloadClick = onDownloadClick,
                onMyListClick   = onToggleBookmark,
                onLikeClick     = onToggleLike,
                onRequestStream = onRequestStream,
                onCommentClick  = onCommentClick,
                onPGInfoClick   = onPGInfoClick,
                onShareClick    = { ShareLinks.share(context, ShareLinks.movie(movie.slug), movie.title) },
                onTrailerClick  = { onTrailerClick(movie.youtubeId, movie.title, movie.imdbId, movie.isSeries) }
            )

            // 3. Interest chips (swipeable) — meta chips as fallback
            InterestChipsRow(
                interests       = interests,
                fallbackMovie   = movie,
                onInterestClick = onInterestClick
            )

            Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp))

            // 4. Description
            if (movie.description.isNotEmpty()) {
                ExpandableDescription(text = movie.description)
                if (ModerationSettings.shouldShowMatureBadge(context, movie.contentModeration, uiState.adultRating, uiState.pgSexualAboveMild, uiState.pgSexualMildOrLess)) {
                    StorylineWarningBadge(isSexual = true, modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
                }
            }

            Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp))

            // 5. Cast & Crew — IMDb circular cast (clickable → celebs) ya text fallback
            if (crew.isNotEmpty()) {
                CollapsibleCrewRow(
                    crew = crew,
                    onNameClick = onCelebClick
                )
            } else {
                CastSection(director = movie.director, cast = movie.cast)
            }

            Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp))

            // 6. Episodes row (series only)
            EpisodesRow(
                isSeries       = movie.isSeries,
                onViewEpisodes = { onSeriesClick(movie.slug, movie.imdbId) }
            )

            // 7. Trailers row → moved into DetailActionButtons (Trailer button)

            Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp))

            // 8. Media — backend screenshots + TMDB images (two overlapping piles)
            if (uiState.screenshots.isNotEmpty() || uiState.tmdbImages.isNotEmpty()) {
                Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp))
                MediaPiles(
                    screenshots = uiState.screenshots,
                    images = uiState.tmdbImages,
                    shouldBlur = ModerationSettings.shouldBlurMedia(
                        context,
                        movie.contentModeration,
                        uiState.tmdbAdult,
                        uiState.adultRating,
                        uiState.pgSexualAboveMild,
                        uiState.pgSexualMildOrLess
                    ),
                    unblurKey = "media:" + movie.imdbId.ifBlank { movie.slug }
                )
            }

            // 8b. More Versions (same IMDb ID uploads)
            if (uiState.moreVersions.isNotEmpty()) {
                Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp))
                MoreVersionsSection(
                    versions     = uiState.moreVersions,
                    onMovieClick = onContentClick
                )
            }

            // 9. More Like This (after screenshots)
            if (movie.imdbId.startsWith("tt")) {
                Divider(color = Color.White.copy(alpha = 0.07f), modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp))
                if (uiState.isSimilarLoading) {
                    FindingSimilarSection()
                } else if (uiState.similarMovies.isNotEmpty()) {
                    MoreLikeThisSection(
                        movies       = uiState.similarMovies,
                        onMovieClick = onContentClick
                    )
                }
            }

            // 10. Comments live in the bottom sheet now (Comment button above)
            Spacer(Modifier.height(40.dp))
        }
    }
}

@Composable
private fun Divider(color: Color, modifier: Modifier = Modifier) {
    HorizontalDivider(color = color, modifier = modifier)
}

private fun formatVoteCount(count: Int): String = when {
    count >= 1_000_000 -> String.format("%.1fM", count / 1_000_000.0)
    count >= 1_000 -> String.format("%.1fK", count / 1_000.0)
    else -> count.toString()
}
