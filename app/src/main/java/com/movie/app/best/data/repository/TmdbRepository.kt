package com.movie.app.best.data.repository

import com.movie.app.best.data.config.RemoteConfig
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
@Singleton
class TmdbRepository @Inject constructor(
    private val api: TmdbApiService
) {
    private data class Entry(val at: Long, val urls: List<String>)

    private val cache = ConcurrentHashMap<String, Entry>()
    private val ttlMs = 15L * 60L * 1000L
    private val imageBase = "https://image.tmdb.org/t/p/w780"
    private val maxImages = 60

    suspend fun backdrops(imdbId: String, isSeries: Boolean): List<String> = withContext(Dispatchers.IO) {
        val id = imdbId.trim()
        if (!id.startsWith("tt")) return@withContext emptyList()

        val key = "$id|$isSeries"
        val now = System.currentTimeMillis()
        cache[key]?.let { if (now - it.at < ttlMs) return@withContext it.urls }

        if (RemoteConfig.tmdbApiKey().isBlank()) {
            runCatching { RemoteConfig.awaitReady(1500) }
        }
        val apiKey = RemoteConfig.tmdbApiKey()
        if (apiKey.isBlank()) return@withContext emptyList()

        val result = runCatching {
            val found = api.find(id, "imdb_id", apiKey)
            val tmdbId = if (isSeries) {
                found.tvResults.firstOrNull()?.id
            } else {
                found.movieResults.firstOrNull()?.id
            }
            if (tmdbId == null || tmdbId == 0) return@runCatching emptyList()

            val images = if (isSeries) api.tvImages(tmdbId, apiKey) else api.movieImages(tmdbId, apiKey)
            images.backdrops
                .asSequence()
                .map { it.filePath }
                .filter { it.isNotBlank() }
                .map { imageBase + it }
                .toList()
                .asReversed()
                .take(maxImages)
        }.getOrDefault(emptyList())

        cache[key] = Entry(System.currentTimeMillis(), result)
        result
    }
}