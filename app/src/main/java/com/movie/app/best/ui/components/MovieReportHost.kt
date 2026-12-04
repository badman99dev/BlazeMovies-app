package com.movie.app.best.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.app.best.data.model.ContentModerationResponse
import com.movie.app.best.data.model.Movie
import com.movie.app.best.data.remote.ContentModerationApiResponse
import com.movie.app.best.data.repository.FirebaseRepository
import com.movie.app.best.data.repository.MovieRepository
import com.movie.app.best.ui.screens.moviedetail.components.ReportDrawer
import com.movie.app.best.ui.screens.moviedetail.components.ReportResultModal
import com.movie.app.best.ui.screens.moviedetail.components.ReportSuccessModal
import com.movie.app.best.ui.screens.moviedetail.components.ReportWaitingPopup
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import javax.inject.Inject

/** Global holder for the shared report bottom sheet (grid long-press + detail). */
object MovieReportState {
    var current by mutableStateOf<Movie?>(null)
        private set

    fun show(movie: Movie) {
        current = movie
    }

    fun dismiss() {
        current = null
    }
}

@HiltViewModel
class MovieReportViewModel @Inject constructor(
    private val repository: MovieRepository,
    private val firebaseRepository: FirebaseRepository
) : ViewModel() {

    var isModerator by mutableStateOf(false)
        private set

    var isSubmittingReport by mutableStateOf(false)
        private set

    var showReportWaiting by mutableStateOf(false)
        private set

    var isObjectionReport by mutableStateOf(false)
        private set

    var reportModerationResult by mutableStateOf<ContentModerationResponse?>(null)
        private set

    var previousModerationResult by mutableStateOf<ContentModerationResponse?>(null)
        private set

    var reportSuccessMessage by mutableStateOf<String?>(null)
        private set

    var moderationError by mutableStateOf<String?>(null)
        private set

    init {
        viewModelScope.launch {
            try {
                val profile = firebaseRepository.getOrCreateUserProfile()
                isModerator = profile?.tier == "moderator"
            } catch (_: Exception) {}
        }
    }

    fun submitUserReport(movieId: Int, reportType: String, reason: String) {
        viewModelScope.launch {
            isSubmittingReport = true
            try {
                val response = repository.submitContentModeration(authHeader(), movieId, reportType, reason)
                isSubmittingReport = false
                reportSuccessMessage = response.message
                MovieReportState.dismiss()
            } catch (e: Exception) {
                isSubmittingReport = false
                moderationError = e.message
            }
        }
    }

    fun submitContentModeration(movieId: Int, reportType: String, reason: String) {
        val isObjection = reportType == "objection"
        viewModelScope.launch {
            isObjectionReport = isObjection
            showReportWaiting = true
            MovieReportState.dismiss()
            try {
                val response = repository.submitContentModeration(authHeader(), movieId, reportType, reason)
                handleModerationResponse(response)
            } catch (e: Exception) {
                showReportWaiting = false
                moderationError = e.message
            }
        }
    }

    fun submitModeratorVerdict(movieId: Int, poster: String, screenshots: String, storyline: String, reasoning: String) {
        viewModelScope.launch {
            MovieReportState.dismiss()
            try {
                val verdict = mapOf<String, @JvmSuppressWildcards Any>(
                    "poster" to poster,
                    "screenshots" to screenshots,
                    "storyline" to storyline,
                    "confidence" to "high",
                    "reasoning" to reasoning
                )
                val response = repository.submitModeratorVerdict(authHeader(), movieId, "manual", reasoning, verdict)
                handleModerationResponse(response)
            } catch (e: Exception) {
                moderationError = e.message
            }
        }
    }

    fun dismissReportSuccess() {
        reportSuccessMessage = null
    }

    fun dismissReportResult() {
        reportModerationResult = null
    }

    fun dismissModerationError() {
        moderationError = null
    }

    private suspend fun authHeader(): String {
        val user = FirebaseAuth.getInstance().currentUser
        val tokenResult = user?.getIdToken(false)?.await()
        return "Bearer ${tokenResult?.token ?: ""}"
    }

    private fun handleModerationResponse(response: ContentModerationApiResponse) {
        showReportWaiting = false
        reportModerationResult = response.moderation
        previousModerationResult = response.previous_moderation
    }
}

/** Shared report bottom-sheet shell: AMOLED black, rounded top, no bottom gap. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportSheetScaffold(
    onDismiss: () -> Unit,
    content: @Composable () -> Unit
) {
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
                .background(Color.Black)
                .navigationBarsPadding()
        ) {
            content()
        }
    }
}

@Composable
fun MovieReportHost(viewModel: MovieReportViewModel = hiltViewModel()) {
    val movie = MovieReportState.current
    if (movie != null) {
        ReportSheetScaffold(onDismiss = { MovieReportState.dismiss() }) {
            ReportDrawer(
                movieId = movie.id,
                currentModeration = movie.contentModeration,
                isModerator = viewModel.isModerator,
                onSubmit = { movieId, reportType, reason ->
                    viewModel.submitUserReport(movieId, reportType, reason)
                },
                onInstantCheck = { movieId, reportType, reason ->
                    viewModel.submitContentModeration(movieId, reportType, reason)
                },
                onModeratorVerdict = { movieId, poster, screenshots, storyline, reasoning ->
                    viewModel.submitModeratorVerdict(movieId, poster, screenshots, storyline, reasoning)
                },
                onDismiss = { MovieReportState.dismiss() },
                isSubmitting = viewModel.isSubmittingReport
            )
        }
    }

    if (viewModel.showReportWaiting) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.8f)),
            contentAlignment = Alignment.Center
        ) {
            ReportWaitingPopup(isObjection = viewModel.isObjectionReport)
        }
    }

    val successMessage = viewModel.reportSuccessMessage
    if (successMessage != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            ReportSuccessModal(
                message = successMessage,
                onDismiss = viewModel::dismissReportSuccess
            )
        }
    }

    val moderation = viewModel.reportModerationResult
    if (moderation != null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.85f)),
            contentAlignment = Alignment.Center
        ) {
            ReportResultModal(
                moderation = moderation,
                previousModeration = viewModel.previousModerationResult,
                isObjection = viewModel.isObjectionReport,
                onDismiss = viewModel::dismissReportResult
            )
        }
    }

    val errorMessage = viewModel.moderationError
    if (errorMessage != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissModerationError,
            confirmButton = {
                TextButton(onClick = viewModel::dismissModerationError) {
                    Text("OK")
                }
            },
            text = { Text(errorMessage) }
        )
    }
}