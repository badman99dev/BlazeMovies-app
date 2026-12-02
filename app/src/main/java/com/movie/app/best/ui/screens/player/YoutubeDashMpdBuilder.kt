package com.movie.app.best.ui.screens.player

import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.VideoStream
import java.util.Locale

/**
 * Builds a single, self-contained DASH manifest (MPD) out of YouTube's direct
 * googlevideo URLs, mirroring NewPipeExtractor's own
 * `YoutubeProgressiveDashManifestCreator` element layout.
 *
 * One source, many qualities: every video-only rendition becomes a
 * `<Representation>` in the video `<AdaptationSet>`, so ExoPlayer exposes each
 * height as a normal video track and the app's existing Quality picker switches
 * between them natively — exactly like the synthetic HLS master the source-hub
 * feeds the movie/series player.
 *
 * Audio is a single `<Representation>`: the caller passes the ORIGINAL audio
 * track only, which keeps YouTube's auto-generated / dubbed tracks out of the
 * player entirely.
 */
object YoutubeDashMpdBuilder {

    private const val SCHEMA = "urn:mpeg:dash:schema:mpd:2011"

    fun build(
        videoStreams: List<VideoStream>,
        audioStream: AudioStream,
        durationSeconds: Long,
    ): String? {
        if (videoStreams.isEmpty()) return null
        val audioUrl = audioStream.url ?: return null
        if (audioStream.initStart < 0 || audioStream.initEnd < 0 ||
            audioStream.indexStart < 0 || audioStream.indexEnd < 0
        ) return null

        val sb = StringBuilder(2048)
        sb.append("<?xml version=\"1.0\" encoding=\"UTF-8\"?>\n")
        sb.append("<MPD xmlns=\"").append(SCHEMA).append("\"")
        sb.append(" xmlns:xsi=\"http://www.w3.org/2001/XMLSchema-instance\"")
        sb.append(" xsi:schemaLocation=\"").append(SCHEMA).append(" DASH-MPD.xsd\"")
        sb.append(" profiles=\"urn:mpeg:dash:profile:isoff-main:2011\"")
        sb.append(" type=\"static\"")
        sb.append(" minBufferTime=\"PT1.500S\"")
        if (durationSeconds > 0) {
            sb.append(" mediaPresentationDuration=\"")
                .append(String.format(Locale.ENGLISH, "PT%.3fS", durationSeconds.toDouble()))
                .append("\"")
        }
        sb.append(">\n")
        sb.append("  <Period>\n")

        sb.append("    <AdaptationSet mimeType=\"video/mp4\" subsegmentAlignment=\"true\" subsegmentStartsWithSAP=\"1\">\n")
        videoStreams.forEachIndexed { index, video ->
            val url = video.url ?: return@forEachIndexed
            if (video.initStart < 0 || video.initEnd < 0 ||
                video.indexStart < 0 || video.indexEnd < 0
            ) return@forEachIndexed

            val codecs = video.codec?.takeIf { it.isNotBlank() } ?: "avc1"
            sb.append("      <Representation")
                .append(" id=\"video-").append(video.itag).append('-').append(index).append('"')
                .append(" codecs=\"").append(xmlEscape(codecs)).append('"')
                .append(" bandwidth=\"").append(video.bitrate.coerceAtLeast(1)).append('"')
            if (video.width > 0) sb.append(" width=\"").append(video.width).append('"')
            if (video.height > 0) sb.append(" height=\"").append(video.height).append('"')
            if (video.fps > 0) sb.append(" frameRate=\"").append(video.fps).append('"')
            sb.append(" startWithSAP=\"1\" maxPlayoutRate=\"1\">\n")
            sb.append("        <BaseURL>").append(xmlEscape(url)).append("</BaseURL>\n")
            sb.append("        <SegmentBase indexRange=\"")
                .append(video.indexStart).append('-').append(video.indexEnd).append("\">\n")
            sb.append("          <Initialization range=\"")
                .append(video.initStart).append('-').append(video.initEnd).append("\"/>\n")
            sb.append("        </SegmentBase>\n")
            sb.append("      </Representation>\n")
        }
        sb.append("    </AdaptationSet>\n")

        val audioCodec = audioStream.codec?.takeIf { it.isNotBlank() } ?: "mp4a.40.2"
        sb.append("    <AdaptationSet mimeType=\"audio/mp4\" subsegmentAlignment=\"true\" subsegmentStartsWithSAP=\"1\">\n")
        sb.append("      <Representation")
            .append(" id=\"audio-").append(audioStream.itag).append('"')
            .append(" codecs=\"").append(xmlEscape(audioCodec)).append('"')
            .append(" bandwidth=\"").append(audioStream.averageBitrate.coerceAtLeast(1)).append('"')
            .append(" startWithSAP=\"1\" maxPlayoutRate=\"1\">\n")
        sb.append("        <BaseURL>").append(xmlEscape(audioUrl)).append("</BaseURL>\n")
        sb.append("        <SegmentBase indexRange=\"")
            .append(audioStream.indexStart).append('-').append(audioStream.indexEnd).append("\">\n")
        sb.append("          <Initialization range=\"")
            .append(audioStream.initStart).append('-').append(audioStream.initEnd).append("\"/>\n")
        sb.append("        </SegmentBase>\n")
        sb.append("      </Representation>\n")
        sb.append("    </AdaptationSet>\n")

        sb.append("  </Period>\n")
        sb.append("</MPD>\n")
        return sb.toString()
    }

    private fun xmlEscape(value: String): String =
        value
            .replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
}