package com.movie.app.best.data.model

import com.google.gson.annotations.SerializedName

data class ImdbVideosResponse(
    val videos: List<ImdbVideo> = emptyList(),
    val totalCount: Int = 0
)

data class ImdbVideo(
    val id: String = "",
    val type: String = "",
    val name: String = "",
    @SerializedName("primaryImage") val primaryImage: ImdbVideoImage? = null,
    val description: String = "",
    val width: Int = 0,
    val height: Int = 0,
    @SerializedName("runtimeSeconds") val runtimeSeconds: Int = 0
)

data class ImdbVideoImage(
    val url: String = "",
    val width: Int = 0,
    val height: Int = 0
)
