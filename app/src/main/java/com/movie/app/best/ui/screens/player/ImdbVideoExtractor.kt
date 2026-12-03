package com.movie.app.best.ui.screens.player

import okhttp3.OkHttpClient
import okhttp3.Request as OkHttpRequest
import java.util.concurrent.TimeUnit

/**
 * Extracts the direct HLS master playlist for an IMDb video id (viXXXX) from the
 * public IMDb embed page. The page embeds a signed `imdb-video.media-imdb.com`
 * master.m3u8, which ExoPlayer can play natively (no WebView chrome, no bot
 * checks). Blocking — call off the main thread.
 */
object ImdbVideoExtractor {

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private val masterPattern =
        Regex("https://imdb-video\\.media-imdb\\.com/[^\"\\\\]+master\\.m3u8[^\"\\\\]*")

    @Throws(Exception::class)
    fun resolveHls(videoId: String): String? {
        if (videoId.isBlank()) return null
        val pageUrl = "https://www.imdb.com/video/embed/$videoId/?autoplay=false"
        val request = OkHttpRequest.Builder()
            .url(pageUrl)
            .header("User-Agent", BROWSER_UA)
            .header("Accept-Language", "en-US,en;q=0.9")
            .build()
        val html = client.newCall(request).execute().use { it.body?.string().orEmpty() }
        val match = masterPattern.find(html) ?: return null
        return match.value
            .replace("\\u0026", "&")
            .replace("\\/", "/")
    }

    private const val BROWSER_UA =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/125.0.0.0 Safari/537.36"
}
