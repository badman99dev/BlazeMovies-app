package com.movie.app.best.data.model

import com.google.gson.annotations.SerializedName

data class TmdbFindResponse(
    @SerializedName("movie_results") val movieResults: List<TmdbFindItem> = emptyList(),
    @SerializedName("tv_results") val tvResults: List<TmdbFindItem> = emptyList()
)

data class TmdbFindItem(
    val id: Int = 0
)

data class TmdbImagesResponse(
    val backdrops: List<TmdbImage> = emptyList()
)

data class TmdbImage(
    @SerializedName("file_path") val filePath: String = "",
    val width: Int = 0,
    val height: Int = 0
)