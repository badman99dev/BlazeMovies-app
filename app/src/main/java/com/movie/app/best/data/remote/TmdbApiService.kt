package com.movie.app.best.data.remote

import com.movie.app.best.data.model.TmdbDetails
import com.movie.app.best.data.model.TmdbFindResponse
import com.movie.app.best.data.model.TmdbImagesResponse
import com.movie.app.best.data.model.TmdbVideosResponse
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface TmdbApiService {

    @GET("3/find/{imdbId}")
    suspend fun find(
        @Path("imdbId") imdbId: String,
        @Query("external_source") externalSource: String,
        @Query("api_key") apiKey: String
    ): TmdbFindResponse

    @GET("3/movie/{id}/images")
    suspend fun movieImages(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbImagesResponse

    @GET("3/tv/{id}/images")
    suspend fun tvImages(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbImagesResponse

    @GET("3/movie/{id}/videos")
    suspend fun movieVideos(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbVideosResponse

    @GET("3/tv/{id}/videos")
    suspend fun tvVideos(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbVideosResponse

    @GET("3/movie/{id}")
    suspend fun movieDetails(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbDetails

    @GET("3/tv/{id}")
    suspend fun tvDetails(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String
    ): TmdbDetails
}