package com.movie.app.best.data.remote

import com.movie.app.best.data.model.ApiResponse
import com.movie.app.best.data.model.CelebsResult
import com.movie.app.best.data.model.NewReleaseResult
import com.movie.app.best.data.model.SearchResult
import com.movie.app.best.data.model.SliderResponse
import com.movie.app.best.data.model.OffsetResult
import com.movie.app.best.data.model.CategoryOffsetResult
import com.movie.app.best.data.model.HomeFeedResponse
import com.movie.app.best.data.model.ContentModerationResponse
import com.movie.app.best.data.model.TvStreamResponse
import com.movie.app.best.data.model.LiveChannelDetail
import com.movie.app.best.data.model.TvStreamCategoriesResponse
import com.movie.app.best.data.model.TvStreamCategory
import com.movie.app.best.data.model.UpdateResponse
import com.google.gson.annotations.SerializedName
import retrofit2.http.Body
import retrofit2.http.Field
import retrofit2.http.FormUrlEncoded
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

interface MovieApiService {

    @GET("notification")
    suspend fun getNotification(): ApiResponse<com.movie.app.best.data.model.AppNotification?>

    @GET("slider")
    suspend fun getSlider(): ApiResponse<SliderResponse>

    @GET("content/{slug}")
    suspend fun getContentDetails(@Path("slug") slug: String): ApiResponse<com.movie.app.best.data.model.ContentDetailResponse>

    @GET("search")
    suspend fun searchMovies(
        @Query("query") query: String,
        @Query("page") page: Int = 1
    ): ApiResponse<SearchResult>

    @GET("category/{slug}")
    suspend fun getCategoryMovies(
        @Path("slug") slug: String,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 45
    ): ApiResponse<CategoryOffsetResult>

    @GET("categories")
    suspend fun getCategories(): ApiResponse<List<com.movie.app.best.data.model.Category>>

    /**
     * Home promo / popup ad. The app version + device identity travel in the X-App-*
     * headers (AppInfoInterceptor); these query params mirror /v1/register so the
     * backend can target an ad at a version / ABI / SDK level as well.
     * Never cached server-side.
     */
    @GET("promo")
    suspend fun getHomePromo(
        @Query("ver") ver: String? = null,
        @Query("vcode") vcode: Int? = null,
        @Query("soc") soc: String? = null,
        @Query("cores") cores: Int? = null,
        @Query("ram") ram: Int? = null,
        @Query("abi") abi: String? = null,
        @Query("sdk") sdk: Int? = null,
        @Query("device") device: String? = null
    ): com.movie.app.best.data.model.PromoAdResponse

    @GET("drawer")
    suspend fun getDrawerMenu(): ApiResponse<com.movie.app.best.data.model.DrawerMenuResponse>

    @GET("comment")
    suspend fun getComments(
        @Query("movie_id") movieId: Int = 0,
        @Query("slug") slug: String? = null,
        @Query("imdb_id") imdbId: String? = null,
        @Query("is_series") isSeries: Boolean? = null,
        @Query("season") season: Int? = null,
        @Query("episode") episode: Int? = null,
        @Query("episode_imdb") episodeImdb: String? = null,
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 20
    ): ApiResponse<com.movie.app.best.data.model.CommentsPage>

    @POST("comment")
    @FormUrlEncoded
    suspend fun postComment(
        @Header("X-Auth-Token") authHeader: String,
        @Field("msg") msg: String,
        @Field("movie_id") movieId: Int = 0,
        @Field("slug") slug: String = "",
        @Field("imdb_id") imdbId: String = "",
        @Field("season") season: Int = 0,
        @Field("episode") episode: Int = 0,
        @Field("episode_imdb") episodeImdb: String = ""
    ): ApiResponse<com.movie.app.best.data.model.CommentApi>

    @POST("stream-request")
    suspend fun postStreamRequest(
        @Header("X-Auth-Token") authHeader: String,
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): ApiResponse<StreamRequestApiResponse>

    @POST("content-moderation")
    suspend fun postContentModeration(
        @Header("X-Auth-Token") authHeader: String,
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): ApiResponse<ContentModerationApiResponse>

    @GET("latest-uploads")
    suspend fun getLatestUploads(
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 45,
        @Query("type") type: String? = null
    ): ApiResponse<OffsetResult>

    @GET("new-release/{country}")
    suspend fun getNewRelease(
        @Path("country") country: String,
        @Query("page") page: Int = 1,
        @Query("max") max: Int? = null
    ): ApiResponse<NewReleaseResult>

    @GET("celebs/{nameId}")
    suspend fun getCelebs(
        @Path("nameId") nameId: String,
        @Query("page") page: Int = 1,
        @Query("max") max: Int? = null
    ): ApiResponse<CelebsResult>

    @GET("interests/{interestId}")
    suspend fun getInterestMovies(
        @Path("interestId") interestId: String,
        @Query("page") page: Int = 1,
        @Query("max") max: Int? = null
    ): ApiResponse<CelebsResult>

    @GET("watchable-content")
    suspend fun getWatchableContent(
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 45
    ): ApiResponse<OffsetResult>

    @GET("trending")
    suspend fun getTrending(
        @Query("page") page: Int = 1,
        @Query("max") max: Int? = null
    ): ApiResponse<NewReleaseResult>

    @GET("home")
    suspend fun getHomeFeed(): ApiResponse<HomeFeedResponse>

    @GET("my-feed")
    suspend fun getMyFeed(
        @Query("offset") offset: Int = 0,
        @Query("limit") limit: Int = 45
    ): ApiResponse<OffsetResult>

    @GET("my-feed")
    suspend fun recreateMyFeed(
        @Query("action") action: String = "recreate"
    ): ApiResponse<Any?>

    @GET("similar")
    suspend fun getSimilar(
        @Query("imdb_id") imdbId: String
    ): ApiResponse<OffsetResult>

    // ── Live TV streams (served by v1 API; auto-refreshed every 6h) ──
    @GET("tv-stream")
    suspend fun getTvStreams(
        @Query("category") category: String? = null,
        @Query("limit") limit: Int = 70,
        @Query("offset") offset: Int = 0
    ): ApiResponse<TvStreamResponse>

    @GET("tv-stream/detail")
    suspend fun getTvStreamDetail(
        @Query("slug") slug: String
    ): ApiResponse<LiveChannelDetail>

    @GET("tv-stream/categories")
    suspend fun getTvStreamCategories(): ApiResponse<TvStreamCategoriesResponse>

    @GET("tv-stream")
    suspend fun searchTvStreams(
        @Query("q") query: String,
        @Query("limit") limit: Int = 50
    ): ApiResponse<TvStreamResponse>

    @GET("app-update")
    suspend fun checkForUpdate(@Query("currentCode") currentCode: Int): ApiResponse<UpdateResponse>

    @POST("request")
    suspend fun postMovieRequest(
        @Header("X-Auth-Token") authHeader: String,
        @Body request: Map<String, @JvmSuppressWildcards Any>
    ): ApiResponse<MovieRequestApiResponse>
}

data class MovieRequestApiResponse(
    val id: Int = 0,
    @SerializedName("media_type") val mediaType: String = "",
    @SerializedName("report_type") val reportType: String = ""
)

data class ContentModerationApiResponse(
    val verdict: String? = null,
    val moderation: ContentModerationResponse? = null,
    val previous_moderation: ContentModerationResponse? = null,
    val images_analyzed: Int = 0,
    val debug: List<String> = emptyList(),
    val report_id: Int = 0,
    val report_status: String? = null,
    val message: String? = null,
    val status: String? = null
)

data class StreamRequestApiResponse(
    val already_requested: Boolean = false,
    val movie_id: Int = 0,
    val slug: String = "",
    val request_count: Int = 0,
    val has_stream: Boolean = false,
    val tier: String = "normal_user",
    val skynet: Map<String, @JvmSuppressWildcards Any>? = null,
    val skynet_debug: List<String> = emptyList(),
    val fallback: Boolean = false
)
