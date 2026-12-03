package com.movie.app.best.ui.screens.player

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.app.best.data.model.ImdbCertificate
import com.movie.app.best.data.model.ImdbCredit
import com.movie.app.best.data.model.ImdbTitleDetails
import com.movie.app.best.data.model.ImdbVideo
import com.movie.app.best.data.model.TmdbDetails
import com.movie.app.best.data.remote.ImdbApiService
import com.movie.app.best.data.remote.ImdxApiService
import com.movie.app.best.data.repository.TmdbRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class TrailerViewModel @Inject constructor(
    private val imdbApi: ImdbApiService,
    private val imdxApi: ImdxApiService,
    private val tmdbRepository: TmdbRepository
) : ViewModel() {

    private val _state = MutableStateFlow<TrailerUiState>(TrailerUiState.Idle)
    val state: StateFlow<TrailerUiState> = _state.asStateFlow()

    private val _tmdb = MutableStateFlow<TmdbDetails?>(null)
    val tmdb: StateFlow<TmdbDetails?> = _tmdb.asStateFlow()

    fun loadData(imdbId: String, isSeries: Boolean = false) {
        if (imdbId.isBlank()) {
            _state.value = TrailerUiState.Error("No IMDb ID")
            return
        }
        _state.value = TrailerUiState.Loading
        viewModelScope.launch {
            try {
                val title = safeApiCall { imdbApi.getTitleDetails(imdbId) }
                val credits = safeApiCall { imdbApi.getCredits(imdbId) }
                val certs = safeApiCall { imdbApi.getCertificates(imdbId) }

                if (title == null) {
                    _state.value = TrailerUiState.Error("Failed to load details")
                    return@launch
                }

                val usCert = certs?.certificates?.firstOrNull { it.country?.code == "US" }
                    ?: certs?.certificates?.firstOrNull()
                val cast = credits?.credits?.filter { it.isActor }?.take(15) ?: emptyList()

                _state.value = TrailerUiState.Success(
                    title = title,
                    cast = cast,
                    certificate = usCert
                )
            } catch (e: Exception) {
                _state.value = TrailerUiState.Error(e.message ?: "Failed to load")
            }
        }
        viewModelScope.launch {
            _tmdb.value = runCatching { tmdbRepository.details(imdbId, isSeries) }.getOrNull()
        }
    }

    private suspend inline fun <T> safeApiCall(block: suspend () -> T): T? {
        return try { block() } catch (e: Exception) { null }
    }

    /**
     * Trailer resolution priority: the backend YouTube id, else a YouTube key
     * fetched from TMDB for the IMDb id. Null when neither is available.
     */
    suspend fun resolveYoutubeId(youtubeId: String, imdbId: String, isSeries: Boolean): String? {
        if (youtubeId.isNotBlank()) return youtubeId
        if (imdbId.isBlank()) return null
        return runCatching { tmdbRepository.trailerKey(imdbId, isSeries) }.getOrNull()
    }

    /** First IMDb video (viXXXX) for a title, used for the direct-HLS path. */
    suspend fun firstImdbVideo(imdbId: String): ImdbVideo? {
        if (imdbId.isBlank()) return null
        return runCatching { imdxApi.getVideos(imdbId).videos.firstOrNull() }.getOrNull()
    }
}

sealed class TrailerUiState {
    data object Idle : TrailerUiState()
    data object Loading : TrailerUiState()
    data class Success(
        val title: ImdbTitleDetails,
        val cast: List<ImdbCredit>,
        val certificate: ImdbCertificate?
    ) : TrailerUiState()
    data class Error(val message: String) : TrailerUiState()
}
