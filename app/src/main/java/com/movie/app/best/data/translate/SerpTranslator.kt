package com.movie.app.best.data.translate

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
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
 * Single source of truth for text translation. To swap providers later, change
 * ONLY this file — every caller goes through [translate].
 *
 * Provider chain (all keyless, all tried in order until one returns text):
 *   1) Google translate_a  client=gtx  — translate.google.com web engine, best
 *      of the keyless options where the ISP/IP allows it.
 *   2) Google translate_a  client=at   — Android app client, very reliable.
 *   3) MyMemory                        — independent fallback, always keyless.
 *
 * Google's SERP "/async/translate" card is intentionally NOT used: it only
 * answers real browser engines (TLS/HTTP2 fingerprint gate), so it can't be
 * called from OkHttp/WebView reliably.
 */
@Singleton
class SerpTranslator @Inject constructor() {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    suspend fun translate(text: String, targetLang: String = "hi"): TranslationResult? =
        withContext(Dispatchers.IO) {
            val source = text.trim()
            if (source.isEmpty()) return@withContext null

            val providers = listOf(
                { googleTranslate(source, targetLang, "gtx") },
                { googleTranslate(source, targetLang, "at") },
                { myMemory(source, targetLang) }
            )
            for (provider in providers) {
                val result = runCatching { provider() }.getOrNull()
                if (!result.isNullOrBlank()) return@withContext TranslationResult(targetText = result)
            }
            null
        }

    /**
     * Google's keyless translate JSON endpoint. `client` selects the engine
     * variant ("gtx" = web, "at" = Android). Returns the joined translated
     * segments, or null if the endpoint is blocked / returns a skeleton.
     */
    private fun googleTranslate(source: String, targetLang: String, client: String): String? {
        val url = "https://translate.googleapis.com/translate_a/single" +
            "?client=$client&sl=auto&tl=$targetLang&dt=t&q=${encode(source)}"
        val body = httpGet(url) ?: return null

        val segments = JSONArray(body).optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until segments.length()) {
            val seg = segments.optJSONArray(i) ?: continue
            val part = seg.optString(0)
            if (part.isNotEmpty()) sb.append(part)
        }
        return sb.toString().trim().ifEmpty { null }
    }

    /** MyMemory free API — independent fallback, no key. */
    private fun myMemory(source: String, targetLang: String): String? {
        val pair = "en|$targetLang"
        val url = "https://api.mymemory.translated.net/get?q=${encode(source)}&langpair=${encode(pair)}"
        val body = httpGet(url) ?: return null

        val obj = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val text = obj.optJSONObject("responseData")?.optString("translatedText").orEmpty().trim()
        if (text.isEmpty()) return null
        if (text.contains("MYMEMORY WARNING", true) || text.contains("INVALID", true)) return null
        return text
    }

    private fun httpGet(url: String): String? {
        val request = Request.Builder()
            .url(url)
            .header("User-Agent", userAgent)
            .build()
        return client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            response.body?.string().orEmpty().ifBlank { null }
        }
    }

    private fun encode(source: String): String =
        URLEncoder.encode(source, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")

    /** Kept for API compatibility with the sheet lifecycle. */
    fun release() = Unit
}