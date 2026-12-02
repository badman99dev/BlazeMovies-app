package com.movie.app.best.ui.screens.player

import okhttp3.OkHttpClient
import okhttp3.Request as OkHttpRequest
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.NewPipe
import org.schabi.newpipe.extractor.StreamingService
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Direct googlevideo URLs for one YouTube video, resolved on-device with
 * NewPipeExtractor. [videoOnlyUrl] + [audioOnlyUrl] are a DASH pair meant to be
 * merged; [progressiveUrl] is a single muxed stream and is the fallback.
 */
data class YoutubeStreams(
    val progressiveUrl: String?,
    val videoOnlyUrl: String?,
    val audioOnlyUrl: String?,
) {
    val playable: Boolean
        get() = progressiveUrl != null || (videoOnlyUrl != null && audioOnlyUrl != null)
}

/**
 * Blocking YouTube extractor. All methods must be called off the main thread.
 * Initialises NewPipeExtractor once with an OkHttp-backed [Downloader] so the
 * fetch runs from the device's own IP (residential/mobile), which minimises
 * YouTube's datacenter-IP bot checks.
 */
object YoutubeStreamExtractor {

    @Volatile
    private var initialized = false

    private val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(20, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .writeTimeout(20, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    private fun ensureInit() {
        if (initialized) return
        synchronized(this) {
            if (!initialized) {
                NewPipe.init(DownloaderImpl(client))
                initialized = true
            }
        }
    }

    @Throws(Exception::class)
    fun extract(videoId: String): YoutubeStreams {
        ensureInit()
        val url = "https://www.youtube.com/watch?v=$videoId"
        val service: StreamingService = NewPipe.getServiceByUrl(url)
        val info = StreamInfo.getInfo(service, url)

        val videoOnly = info.videoOnlyStreams
            .asSequence()
            .filter { it.isUrl }
            .filter { it.getFormat() == MediaFormat.MPEG_4 }
            .maxByOrNull { resolutionHeight(it.resolution) }

        val audioOnly = info.audioStreams
            .asSequence()
            .filter { it.isUrl }
            .filter { it.getFormat() == MediaFormat.M4A }
            .maxByOrNull { it.getAverageBitrate() }

        val progressive = info.videoStreams
            .asSequence()
            .filter { it.isUrl && !it.isVideoOnly }
            .filter { it.getFormat() == MediaFormat.MPEG_4 }
            .maxByOrNull { resolutionHeight(it.resolution) }

        return YoutubeStreams(
            progressiveUrl = progressive?.url,
            videoOnlyUrl = videoOnly?.url,
            audioOnlyUrl = audioOnly?.url,
        )
    }

    private fun resolutionHeight(resolution: String?): Int {
        if (resolution.isNullOrBlank()) return 0
        return resolution.takeWhile { it.isDigit() }.toIntOrNull() ?: 0
    }
}

private class DownloaderImpl(private val client: OkHttpClient) : Downloader() {

    @Throws(IOException::class)
    override fun execute(request: Request): Response {
        val method = request.httpMethod().uppercase()
        val body = request.dataToSend()?.toRequestBody()
        val builder = OkHttpRequest.Builder()
            .url(request.url())
            .method(method, body)
        request.headers().forEach { (name, values) ->
            values.forEach { value -> builder.addHeader(name, value) }
        }
        client.newCall(builder.build()).execute().use { resp ->
            return Response(
                resp.code,
                resp.message,
                resp.headers.toMultimap(),
                resp.body?.string().orEmpty(),
                resp.request.url.toString(),
            )
        }
    }
}
