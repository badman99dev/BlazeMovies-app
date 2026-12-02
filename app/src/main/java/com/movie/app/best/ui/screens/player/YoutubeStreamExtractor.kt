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
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.io.IOException
import java.util.concurrent.TimeUnit

/**
 * Direct googlevideo URLs for one YouTube video, resolved on-device with
 * NewPipeExtractor.
 *
 * [mpdXml] is a synthesized DASH manifest containing every video-only rendition
 * plus a single ORIGINAL audio rendition. Feeding it to ExoPlayer as one source
 * lets the app's normal Quality picker list/switch all heights natively (the
 * same trick the source-hub uses for movie/series playback).
 *
 * [progressiveUrl] is a single muxed MP4 fallback, and
 * [videoOnlyUrl]/[audioOnlyUrl] is a single DASH pair fallback for the rare
 * video where the full manifest could not be built.
 */
data class YoutubeStreams(
    val mpdXml: String?,
    val progressiveUrl: String?,
    val videoOnlyUrl: String?,
    val audioOnlyUrl: String?,
    val qualities: List<Int> = emptyList(),
    val title: String? = null,
) {
    val playable: Boolean
        get() = mpdXml != null || progressiveUrl != null ||
            (videoOnlyUrl != null && audioOnlyUrl != null)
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

        // All video-only MPEG_4 renditions, best bitrate picked per height.
        val videoStreams = info.videoOnlyStreams
            .asSequence()
            .filter { it.isUrl }
            .filter { it.getFormat() == MediaFormat.MPEG_4 }
            .filter {
                it.height > 0 &&
                    it.initStart >= 0 && it.initEnd >= 0 &&
                    it.indexStart >= 0 && it.indexEnd >= 0
            }
            .groupBy { it.height }
            .mapNotNull { (_, list) -> list.maxByOrNull { it.bitrate } }
            .sortedByDescending { it.height }

        // Prefer the ORIGINAL audio track so YouTube's auto-dubbing / AI tracks
        // are never selected; fall back to the best available M4A otherwise.
        val audioStreams = info.audioStreams
            .asSequence()
            .filter { it.isUrl }
            .filter { it.getFormat() == MediaFormat.M4A }
            .filter {
                it.initStart >= 0 && it.initEnd >= 0 &&
                    it.indexStart >= 0 && it.indexEnd >= 0
            }
            .toList()
        val audioOnly = audioStreams
            .filter { it.audioTrackType == AudioTrackType.ORIGINAL }
            .ifEmpty { audioStreams }
            .maxByOrNull { it.averageBitrate }

        val mpdXml = if (videoStreams.isNotEmpty() && audioOnly != null) {
            runCatching {
                YoutubeDashMpdBuilder.build(
                    videoStreams = videoStreams,
                    audioStream = audioOnly,
                    durationSeconds = info.duration,
                )
            }.getOrNull()
        } else {
            null
        }

        // Fallbacks when the full manifest could not be built.
        val singleVideo = videoStreams.maxByOrNull { it.height }
        val progressive = info.videoStreams
            .asSequence()
            .filter { it.isUrl && !it.isVideoOnly }
            .filter { it.getFormat() == MediaFormat.MPEG_4 }
            .maxByOrNull { resolutionHeight(it.resolution) }

        return YoutubeStreams(
            mpdXml = mpdXml,
            progressiveUrl = progressive?.url,
            videoOnlyUrl = singleVideo?.url,
            audioOnlyUrl = audioOnly?.url,
            qualities = videoStreams.map { it.height },
            title = info.name,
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