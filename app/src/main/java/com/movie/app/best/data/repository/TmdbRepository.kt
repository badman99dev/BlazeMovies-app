package com.movie.app.best.data.repository

import com.movie.app.best.data.config.RemoteConfig
import com.movie.app.best.data.model.TmdbDetails
import com.movie.app.best.data.model.TmdbVideo
import com.movie.app.best.data.remote.TmdbApiService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves TMDB backdrops for an IMDb id.
 *
 * Flow: imdbId -> /3/find -> tmdbId -> /3/{movie|tv}/{id}/images -> backdrop urls.
 * The list is returned in reverse order (last backdrop first) and cached for 15 min.
 */
data class TmdbMediaInfo(
    val adult: Boolean = false,
    val urls: List<String> = emptyList()
)

@Singleton
class TmdbRepository @Inject constructor(
    private val api: TmdbApiService
) {
    private data class Entry(val at: Long, val urls: List<String>, val adult: Boolean)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val trailerCache = ConcurrentHashMap<String, LongAndKey>()
    private val detailsCache = ConcurrentHashMap<String, DetailsEntry>()
    private data class LongAndKey(val at: Long, val key: String?)
    private data class DetailsEntry(val at: Long, val details: TmdbDetails?)
    private val ttlMs = 15L * 60L * 1000L
    private val imageBase = "https://image.tmdb.org/t/p/w780"
    private val maxImages = 60

    suspend fun backdrops(imdbId: String, isSeries: Boolean): List<String> =
        mediaData(imdbId, isSeries).urls

    /**
     * TMDB media for an IMDb id: the backdrops plus the `adult` flag from the
     * same /3/find lookup (no extra network call). Cached for 15 min.
     */
    suspend fun mediaData(imdbId: String, isSeries: Boolean): TmdbMediaInfo = withContext(Dispatchers.IO) {
        val id = imdbId.trim()
        if (!id.startsWith("tt")) return@withContext TmdbMediaInfo()

        val key = "$id|$isSeries"
        val now = System.currentTimeMillis()
        cache[key]?.let { if (now - it.at < ttlMs) return@withContext TmdbMediaInfo(it.adult, it.urls) }

        if (RemoteConfig.tmdbApiKey().isBlank()) {
            runCatching { RemoteConfig.awaitReady(1500) }
        }
        val apiKey = RemoteConfig.tmdbApiKey()
        if (apiKey.isBlank()) return@withContext TmdbMediaInfo()

        val result = runCatching {
            val found = api.find(id, "imdb_id", apiKey)
            val item = if (isSeries) found.tvResults.firstOrNull() else found.movieResults.firstOrNull()
            val tmdbId = item?.id
            val adult = item?.adult == true
            if (tmdbId == null || tmdbId == 0) return@runCatching TmdbMediaInfo(adult, emptyList())

            val images = if (isSeries) api.tvImages(tmdbId, apiKey) else api.movieImages(tmdbId, apiKey)
            val urls = images.backdrops
                .asSequence()
                .map { it.filePath }
                .filter { it.isNotBlank() }
                .map { imageBase + it }
                .toList()
                .asReversed()
                .take(maxImages)
            TmdbMediaInfo(adult, urls)
        }.getOrDefault(TmdbMediaInfo())

        cache[key] = Entry(System.currentTimeMillis(), result.urls, result.adult)
        result
    }

    /**
     * Resolves a YouTube trailer key for an IMDb id via TMDB
     * (imdbId -> /3/find -> tmdbId -> /3/{movie|tv}/{id}/videos). Prefers an
     * official YouTube trailer, then English/Hindi, else the first YouTube clip.
     * Returns null when nothing suitable is found. Cached for 15 min.
     */
    suspend fun trailerKey(imdbId: String, isSeries: Boolean): String? = withContext(Dispatchers.IO) {
        val id = imdbId.trim()
        if (!id.startsWith("tt")) return@withContext null

        val key = "$id|$isSeries"
        val now = System.currentTimeMillis()
        trailerCache[key]?.let { if (now - it.at < ttlMs) return@withContext it.key }

        if (RemoteConfig.tmdbApiKey().isBlank()) {
            runCatching { RemoteConfig.awaitReady(1500) }
        }
        val apiKey = RemoteConfig.tmdbApiKey()
        if (apiKey.isBlank()) return@withContext null

        val result = runCatching {
            val found = api.find(id, "imdb_id", apiKey)
            val tmdbId = if (isSeries) {
                found.tvResults.firstOrNull()?.id
            } else {
                found.movieResults.firstOrNull()?.id
            }
            if (tmdbId == null || tmdbId == 0) return@runCatching null

            val results = if (isSeries) api.tvVideos(tmdbId, apiKey) else api.movieVideos(tmdbId, apiKey)
            pickTrailerKey(results.results)
        }.getOrNull()

        trailerCache[key] = LongAndKey(System.currentTimeMillis(), result)
        result
    }

    private fun pickTrailerKey(videos: List<TmdbVideo>): String? {
        val youtube = videos.filter { it.site.equals("YouTube", ignoreCase = true) && it.key.isNotBlank() }
        if (youtube.isEmpty()) return null
        return youtube.sortedWith(
            compareByDescending<TmdbVideo> { it.type.equals("Trailer", ignoreCase = true) }
                .thenByDescending { it.official }
                .thenByDescending { it.iso6391 == "en" || it.iso6391 == "hi" || it.iso6391.isBlank() }
        ).firstOrNull()?.key
    }

    /**
     * Premium extras for an IMDb id that IMDb itself does not expose
     * (imdbId -> /3/find -> tmdbId -> /3/{movie|tv}/{id}): tagline, status,
     * popularity, budget, revenue, collection, studios and TV seasons.
     * Core display fields (title, rating, runtime, cast, ...) stay IMDb-only.
     * Cached for 15 min. Returns null when unavailable.
     */
    suspend fun details(imdbId: String, isSeries: Boolean): TmdbDetails? = withContext(Dispatchers.IO) {
        val id = imdbId.trim()
        if (!id.startsWith("tt")) return@withContext null

        val key = "$id|$isSeries"
        val now = System.currentTimeMillis()
        detailsCache[key]?.let { if (now - it.at < ttlMs) return@withContext it.details }

        if (RemoteConfig.tmdbApiKey().isBlank()) {
            runCatching { RemoteConfig.awaitReady(1500) }
        }
        val apiKey = RemoteConfig.tmdbApiKey()
        if (apiKey.isBlank()) return@withContext null

        val result = runCatching {
            val found = api.find(id, "imdb_id", apiKey)
            val tmdbId = if (isSeries) {
                found.tvResults.firstOrNull()?.id
            } else {
                found.movieResults.firstOrNull()?.id
            }
            if (tmdbId == null || tmdbId == 0) return@runCatching null
            if (isSeries) api.tvDetails(tmdbId, apiKey) else api.movieDetails(tmdbId, apiKey)
        }.getOrNull()

        detailsCache[key] = DetailsEntry(System.currentTimeMillis(), result)
        result
    }
}