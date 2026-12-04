package com.movie.app.best.data.model

import com.google.gson.annotations.SerializedName

data class TmdbFindResponse(
    @SerializedName("movie_results") val movieResults: List<TmdbFindItem> = emptyList(),
    @SerializedName("tv_results") val tvResults: List<TmdbFindItem> = emptyList()
)

data class TmdbFindItem(
    val id: Int = 0,
    val adult: Boolean = false
)

data class TmdbImagesResponse(
    val backdrops: List<TmdbImage> = emptyList()
)

data class TmdbImage(
    @SerializedName("file_path") val filePath: String = "",
    val width: Int = 0,
    val height: Int = 0
)

data class TmdbVideosResponse(
    val results: List<TmdbVideo> = emptyList()
)

data class TmdbVideo(
    val id: String = "",
    val key: String = "",
    val site: String = "",
    val type: String = "",
    val official: Boolean = false,
    @SerializedName("iso_639_1") val iso6391: String = "",
    val name: String = "",
    @SerializedName("published_at") val publishedAt: String = ""
)

data class TmdbDetails(
    val id: Int = 0,
    val adult: Boolean = false,
    val tagline: String = "",
    val status: String = "",
    val popularity: Double = 0.0,
    val budget: Long = 0,
    val revenue: Long = 0,
    @SerializedName("belongs_to_collection") val collection: TmdbCollection? = null,
    @SerializedName("production_companies") val companies: List<TmdbCompany> = emptyList(),
    val seasons: List<TmdbSeason> = emptyList(),
    @SerializedName("number_of_seasons") val numberOfSeasons: Int = 0,
    @SerializedName("number_of_episodes") val numberOfEpisodes: Int = 0,
    @SerializedName("release_date") val releaseDate: String = "",
    @SerializedName("first_air_date") val firstAirDate: String = ""
)

data class TmdbCollection(
    val id: Int = 0,
    val name: String = "",
    @SerializedName("poster_path") val posterPath: String? = null
)

data class TmdbCompany(
    val id: Int = 0,
    val name: String = "",
    @SerializedName("logo_path") val logoPath: String? = null
)

data class TmdbSeason(
    @SerializedName("season_number") val seasonNumber: Int = 0,
    val name: String = "",
    @SerializedName("episode_count") val episodeCount: Int = 0,
    @SerializedName("air_date") val airDate: String? = null
)