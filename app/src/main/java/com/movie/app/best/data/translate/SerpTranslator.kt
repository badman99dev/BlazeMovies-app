package com.movie.app.best.data.translate

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class TranslationResult(
    val targetText: String,
    val romanization: String? = null,
    val detectedSource: String? = null
)

/**
 * Single source of truth for text translation.
 *
 * Current engine: Google Search "translate card" async endpoint
 * (https://www.google.com/async/translate). No API key; works from
 * residential/mobile IPs (native apps, no CORS).
 *
 * To switch providers in the future, change ONLY this file — every caller
 * goes through [translate].
 */
@Singleton
class SerpTranslator @Inject constructor() {

    // Dedicated client: no app interceptors (we must NOT leak auth/app headers
    // to google.com), and a tighter timeout for the UI.
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    suspend fun translate(text: String, targetLang: String = "hi"): TranslationResult? =
        withContext(Dispatchers.IO) {
            val source = text.trim()
            if (source.isEmpty()) return@withContext null
            runCatching {
                val ts = System.currentTimeMillis()
                val st = URLEncoder.encode(source, "UTF-8")
                    .replace("+", "%20")
                    .replace("*", "%2A")
                    .replace("%7E", "~")
                val asyncParam =
                    "sl:auto,tl:$targetLang,st:$st,id:$ts,qc:true,ac:false,_id:tw-async-translate,_pms:qs,_fmt:pc"
                val url = "https://www.google.com/async/translate?async=$asyncParam"

                val request = Request.Builder()
                    .url(url)
                    .header(
                        "User-Agent",
                        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 " +
                            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"
                    )
                    .build()

                val html = client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@runCatching null
                    response.body?.string().orEmpty()
                }

                val target = extract(html, "target-text")
                if (target.isNullOrBlank()) return@runCatching null

                TranslationResult(
                    targetText = unescape(target),
                    romanization = extract(html, "romanization")?.let { unescape(it) },
                    detectedSource = extract(html, "detected-sl")?.let { unescape(it) }
                )
            }.getOrNull()
        }

    private fun extract(html: String, field: String): String? =
        Regex("id=\"tw-answ-$field\">([\\s\\S]*?)</span>").find(html)
            ?.groupValues?.getOrNull(1)

    private fun unescape(html: String): String =
        runCatching { Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString() }
            .getOrDefault(html)
            .trim()
}