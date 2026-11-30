package com.movie.app.best.data.repository

import com.movie.app.best.data.model.Resource
import com.movie.app.best.data.model.ApiResponse
import com.movie.app.best.data.model.ContentDetailResponse
import com.movie.app.best.data.model.AppNotification
import com.movie.app.best.data.model.Category
import com.movie.app.best.data.model.CategoryOffsetResult
import com.movie.app.best.data.model.OffsetResult
import com.movie.app.best.data.model.NewReleaseResult
import com.movie.app.best.data.model.CelebsResult
import com.movie.app.best.data.model.HomeFeedResponse
import com.movie.app.best.data.model.SearchResult
import com.movie.app.best.data.model.SliderResponse
import com.movie.app.best.data.model.LiveChannelDetail
import com.movie.app.best.data.model.TvStreamResponse
import com.movie.app.best.data.model.TvStreamCategoriesResponse
import com.movie.app.best.data.model.UnifiedChannel
import com.movie.app.best.data.model.UpdateResponse
import com.movie.app.best.data.model.toUnified
import com.movie.app.best.data.remote.MovieApiService
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MovieRepository @Inject constructor(
    private val apiService: MovieApiService
) {
    private suspend fun <T> safeApiCall(call: suspend () -> ApiResponse<T>): Resource<T> {
        return try {
            val response = call()
            if (response.status == "success" && response.data != null) {
                Resource.Success(response.data)
            } else {
                Resource.Error(response.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Network error")
        }
    }

    fun getNotification(): Flow<Resource<AppNotification?>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getNotification() })
    }

    fun getSlider(): Flow<Resource<SliderResponse>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getSlider() })
    }

    fun getContentDetails(slug: String): Flow<Resource<ContentDetailResponse>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getContentDetails(slug) })
    }

    fun searchMovies(query: String, page: Int = 1): Flow<Resource<SearchResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.searchMovies(query, page) })
    }

    fun getLatestUploads(offset: Int = 0, limit: Int = 45, type: String? = null): Flow<Resource<OffsetResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getLatestUploads(offset, limit, type) })
    }

    fun getNewRelease(country: String, page: Int = 1, max: Int? = null): Flow<Resource<NewReleaseResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getNewRelease(country, page, max) })
    }

    fun getCelebs(nameId: String, page: Int = 1, max: Int? = null): Flow<Resource<CelebsResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getCelebs(nameId, page, max) })
    }

    fun getInterestMovies(interestId: String, page: Int = 1, max: Int? = null): Flow<Resource<CelebsResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getInterestMovies(interestId, page, max) })
    }

    fun getWatchableContent(offset: Int = 0, limit: Int = 45): Flow<Resource<OffsetResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getWatchableContent(offset, limit) })
    }

    fun getTrending(page: Int = 1, max: Int? = null): Flow<Resource<NewReleaseResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getTrending(page, max) })
    }

    fun getHomeFeed(): Flow<Resource<HomeFeedResponse>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getHomeFeed() })
    }

    fun getMyFeed(offset: Int = 0, limit: Int = 45): Flow<Resource<OffsetResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getMyFeed(offset, limit) })
    }

    suspend fun recreateMyFeed() {
        try { apiService.recreateMyFeed() } catch (_: Exception) {}
    }

    fun getSimilar(imdbId: String): Flow<Resource<OffsetResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getSimilar(imdbId) })
    }

    fun getCategoryMovies(slug: String, offset: Int = 0, limit: Int = 45): Flow<Resource<CategoryOffsetResult>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getCategoryMovies(slug, offset, limit) })
    }

    fun getCategories(): Flow<Resource<List<Category>>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getCategories() })
    }

    /** Live TV channels — paginated, category-filtered (v1 API) */
    fun getTvStreams(
        category: String? = null,
        offset: Int = 0,
        limit: Int = 70
    ): Flow<Resource<TvStreamResponse>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getTvStreams(category, limit, offset) })
    }

    /** IPTV Indian channels normalized to UnifiedChannel (paginated) — keys are globally unique */
    fun getTvStreamsUnified(
        category: String? = null,
        offset: Int = 0,
        limit: Int = 70
    ): Flow<Resource<List<UnifiedChannel>>> = flow {
        emit(Resource.Loading())
        try {
            val response = apiService.getTvStreams(category, limit, offset)
            if (response.status == "success" && response.data != null) {
                Resource.Success(
                    response.data.channels.mapIndexed { idx, ch -> ch.toUnified(idx, offset) }
                )
            } else {
                Resource.Error(response.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Network error")
        }.also { emit(it) }
    }

    /** One channel + every alternate server, looked up by slug */
    fun getLiveChannelDetail(slug: String): Flow<Resource<LiveChannelDetail>> = flow {
        emit(Resource.Loading())
        try {
            val response = apiService.getTvStreamDetail(slug)
            if (response.status == "success" && response.data != null) {
                Resource.Success(response.data)
            } else {
                Resource.Error(response.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Network error")
        }.also { emit(it) }
    }

    /** Categories for IPTV channels (News/Entertainment/Movies etc.) */
    fun getTvStreamCategories(): Flow<Resource<TvStreamCategoriesResponse>> = flow {
        emit(Resource.Loading())
        emit(safeApiCall { apiService.getTvStreamCategories() })
    }

    /** Search IPTV channels by name/category — single-shot (no pagination) */
    fun searchTvStreams(query: String, limit: Int = 50): Flow<Resource<List<UnifiedChannel>>> = flow {
        emit(Resource.Loading())
        try {
            val response = apiService.searchTvStreams(query, limit)
            if (response.status == "success" && response.data != null) {
                Resource.Success(
                    response.data.channels.mapIndexed { idx, ch -> ch.toUnified(idx) }
                )
            } else {
                Resource.Error(response.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Network error")
        }.also { emit(it) }
    }

    suspend fun checkForUpdate(currentCode: Int): Resource<UpdateResponse> {
        return try {
            val response = apiService.checkForUpdate(currentCode)
            if (response.status == "success" && response.data != null) {
                Resource.Success(response.data)
            } else {
                Resource.Error(response.message ?: "Unknown error")
            }
        } catch (e: Exception) {
            Resource.Error(e.message ?: "Network error")
        }
    }

    suspend fun postComment(
        authHeader: String,
        target: com.movie.app.best.data.model.CommentTarget,
        msg: String
    ): Resource<com.movie.app.best.data.model.CommentApi> =
        safeApiCall {
            apiService.postComment(
                authHeader = authHeader,
                msg = msg,
                movieId = target.movieId,
                slug = target.slug,
                imdbId = target.imdbId,
                season = target.season,
                episode = target.episode,
                episodeImdb = target.episodeImdb
            )
        }

    suspend fun getComments(
        target: com.movie.app.best.data.model.CommentTarget,
        offset: Int = 0,
        limit: Int = 20
    ): Resource<com.movie.app.best.data.model.CommentsPage> =
        safeApiCall {
            apiService.getComments(
                movieId = target.movieId,
                slug = target.slug.ifBlank { null },
                imdbId = target.imdbId.ifBlank { null },
                isSeries = target.isSeries.takeIf { it },
                season = target.season.takeIf { it > 0 },
                episode = target.episode.takeIf { it > 0 },
                episodeImdb = target.episodeImdb.ifBlank { null },
                offset = offset,
                limit = limit
            )
        }

    suspend fun submitStreamRequest(authHeader: String, slug: String): com.movie.app.best.data.remote.StreamRequestApiResponse {
        val response = apiService.postStreamRequest(authHeader, mapOf("slug" to slug))
        return response.data ?: com.movie.app.best.data.remote.StreamRequestApiResponse()
    }

    suspend fun submitMovieRequest(
        authHeader: String,
        body: Map<String, @JvmSuppressWildcards Any>
    ): Resource<com.movie.app.best.data.remote.MovieRequestApiResponse> =
        safeApiCall { apiService.postMovieRequest(authHeader, body) }

    suspend fun submitContentModeration(authHeader: String, movieId: Int, reportType: String, reason: String): com.movie.app.best.data.remote.ContentModerationApiResponse {
        val response = apiService.postContentModeration(authHeader, mapOf(
            "movie_id" to movieId,
            "report_type" to reportType,
            "reason" to reason
        ))
        return response.data ?: com.movie.app.best.data.remote.ContentModerationApiResponse()
    }

    suspend fun submitModeratorVerdict(authHeader: String, movieId: Int, reportType: String, reason: String, verdict: Map<String, @JvmSuppressWildcards Any>): com.movie.app.best.data.remote.ContentModerationApiResponse {
        val response = apiService.postContentModeration(authHeader, mapOf(
            "movie_id" to movieId,
            "report_type" to reportType,
            "reason" to reason,
            "verdict" to verdict
        ))
        return response.data ?: com.movie.app.best.data.remote.ContentModerationApiResponse()
    }
}
