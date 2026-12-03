package com.movie.app.best.data.translate

import android.content.Context
import com.movie.app.best.data.settings.AiSettings
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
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
 * Primary provider: the user's own Google AI Studio (Gemini) key, sent directly
 * to Google's generateContent endpoint with the safety filter disabled. The
 * whole parents-guide is translated in ONE request (a JSON array in, a JSON
 * array out) so quality stays consistent and cost stays minimal.
 *
 * Fallback: keyless Google `translate_a` (client=at) per string.
 *
 * The result map (original -> translated) is cached for 6 hours keyed by
 * `imdbId | targetLang | tone`, both in memory and on disk, so tapping a single
 * snippet translates everything once and reuses it for every later tap.
 */
@Singleton
class SerpTranslator @Inject constructor(
    @ApplicationContext private val appContext: Context
) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()

    private val userAgent =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    private data class CacheEntry(val at: Long, val map: Map<String, String>)

    private val memoryCache = HashMap<String, CacheEntry>()
    private val cacheTtlMs = 6L * 60 * 60 * 1000
    private val diskDir by lazy { File(appContext.cacheDir, "ai_translate").apply { mkdirs() } }

    // ── Public API ──────────────────────────────────────────────────────

    /** Reads the saved key + language + tone from settings. */
    fun isConfigured(): Boolean = AiSettings.isConfigured(appContext)

    /** Cheap health check: is this Gemini key valid? */
    suspend fun validateKey(key: String): Boolean = withContext(Dispatchers.IO) {
        val k = key.trim()
        if (k.isEmpty()) return@withContext false
        runCatching {
            val url = "https://generativelanguage.googleapis.com/v1beta/models?key=" +
                URLEncoder.encode(k, "UTF-8")
            val body = httpGet(url) ?: return@runCatching false
            JSONObject(body).has("models")
        }.getOrDefault(false)
    }

    /**
     * Translates every distinct string in [texts] in a single Gemini call and
     * returns original -> translated. Uses the 6h cache. Null on total failure.
     */
    suspend fun translateAll(imdbId: String, texts: List<String>): Map<String, String>? =
        withContext(Dispatchers.IO) {
            val unique = texts.map { it.trim() }.filter { it.isNotEmpty() }.distinct()
            if (unique.isEmpty()) return@withContext emptyMap()

            val lang = AiSettings.getTargetLang(appContext)
            val tone = AiSettings.getTone(appContext)
            val cacheKey = "$imdbId|$lang|$tone"

            memoryCache[cacheKey]?.let {
                if (System.currentTimeMillis() - it.at < cacheTtlMs) return@withContext it.map
                memoryCache.remove(cacheKey)
            }
            readDisk(cacheKey)?.let {
                memoryCache[cacheKey] = it
                return@withContext it.map
            }

            val key = AiSettings.getApiKey(appContext)

            val map = (if (key.isNotBlank()) geminiTranslateAll(key, unique, lang, tone) else null)
                ?: keylessFallback(unique, lang)
                ?: return@withContext null

            val entry = CacheEntry(System.currentTimeMillis(), map)
            memoryCache[cacheKey] = entry
            writeDisk(cacheKey, entry)
            map
        }

    /** Single string, convenience wrapper (kept for API compatibility). */
    suspend fun translate(text: String, targetLang: String = "hi"): TranslationResult? {
        val t = text.trim()
        if (t.isEmpty()) return null
        val lang = AiSettings.getTargetLang(appContext)
        val tone = AiSettings.getTone(appContext)
        val key = AiSettings.getApiKey(appContext)
        val out = (if (key.isNotBlank()) geminiTranslateAll(key, listOf(t), lang, tone) else null)
            ?.get(t)
            ?: keylessSingle(t, lang)
        return out?.let { TranslationResult(targetText = it) }
    }

    /** Nothing to tear down (kept for the sheet lifecycle). */
    fun release() = Unit

    // ── Gemini provider (safety filter fully disabled) ──────────────────

    private fun geminiTranslateAll(
        key: String,
        texts: List<String>,
        targetLang: String,
        tone: String
    ): Map<String, String>? = runCatching {
        val langName = AiSettings.languageName(targetLang)
        val inputArray = JSONArray().apply { texts.forEach { put(it) } }

        val prompt = buildString {
            append("You are a professional English-to-").append(langName)
            append(" translator for movie parents-guide content (may include mature, ")
            append("violent, sexual or crude descriptions — translate them faithfully and ")
            append("without censoring).\n")
            append("Tone: ").append(toneInstruction(tone, langName)).append("\n")
            append("Translate EVERY string in the JSON array below from English into ")
            append(langName).append(". Keep each string's meaning exact.\n")
            append("Return ONLY a JSON array of the translated strings, with the SAME ")
            append("length and SAME order. No object wrapper, no extra text.\n\n")
            append(inputArray.toString())
        }

        val safety = JSONArray().apply {
            listOf(
                "HARM_CATEGORY_HARASSMENT",
                "HARM_CATEGORY_HATE_SPEECH",
                "HARM_CATEGORY_SEXUALLY_EXPLICIT",
                "HARM_CATEGORY_DANGEROUS_CONTENT",
                "HARM_CATEGORY_CIVIC_INTEGRITY"
            ).forEach { cat ->
                put(JSONObject().put("category", cat).put("threshold", "BLOCK_NONE"))
            }
        }

        val payload = JSONObject().apply {
            put("contents", JSONArray().put(
                JSONObject().put("role", "user")
                    .put("parts", JSONArray().put(JSONObject().put("text", prompt)))
            ))
            put("safetySettings", safety)
            put("generationConfig", JSONObject().apply {
                put("temperature", 0.2)
                put("responseMimeType", "application/json")
            })
        }.toString()

        val model = "gemini-3.5-flash-lite"
        val url = "https://generativelanguage.googleapis.com/v1beta/models/" +
            model + ":generateContent?key=" + URLEncoder.encode(key.trim(), "UTF-8")

        val request = Request.Builder()
            .url(url)
            .header("Content-Type", "application/json")
            .post(payload.toRequestBody("application/json".toMediaType()))
            .build()

        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return@runCatching null
            response.body?.string().orEmpty()
        }
        val text = extractText(body) ?: return@runCatching null
        val arr = parseJsonArray(text) ?: return@runCatching null
        if (arr.length() != texts.size) return@runCatching null

        val map = HashMap<String, String>(texts.size)
        for (i in texts.indices) {
            val translated = arr.optString(i).trim()
            if (translated.isNotEmpty()) map[texts[i]] = translated
        }
        map.ifEmpty { null }
    }.getOrNull()

    private fun extractText(body: String): String? {
        val json = runCatching { JSONObject(body) }.getOrNull() ?: return null
        val parts = json.optJSONArray("candidates")
            ?.optJSONObject(0)
            ?.optJSONObject("content")
            ?.optJSONArray("parts") ?: return null
        val sb = StringBuilder()
        for (i in 0 until parts.length()) {
            sb.append(parts.optJSONObject(i)?.optString("text").orEmpty())
        }
        return sb.toString().trim().ifEmpty { null }
    }

    private fun parseJsonArray(raw: String): JSONArray? {
        val cleaned = raw.trim()
            .removePrefix("```json").removePrefix("```").removeSuffix("```").trim()
        val start = cleaned.indexOf('[')
        val end = cleaned.lastIndexOf(']')
        if (start < 0 || end <= start) return null
        return runCatching { JSONArray(cleaned.substring(start, end + 1)) }.getOrNull()
    }

    private fun toneInstruction(tone: String, lang: String): String = when (tone) {
        AiSettings.TONE_FORMAL -> "use a formal, polished $lang register."
        AiSettings.TONE_LITERAL -> "translate literally, preserving the original structure."
        AiSettings.TONE_CONCISE -> "use a concise, terse parents-guide advisory style."
        else -> "use natural, fluent $lang as a native speaker would say it."
    }

    // ── Keyless fallback (Google translate_a) ───────────────────────────

    private fun keylessFallback(texts: List<String>, targetLang: String): Map<String, String>? {
        val map = LinkedHashMap<String, String>()
        for (t in texts) {
            val out = keylessSingle(t, targetLang) ?: return null
            map[t] = out
        }
        return map.ifEmpty { null }
    }

    private fun keylessSingle(source: String, targetLang: String): String? = runCatching {
        val url = "https://translate.googleapis.com/translate_a/single" +
            "?client=at&sl=auto&tl=$targetLang&dt=t&q=${encode(source)}"
        val body = httpGet(url) ?: return@runCatching null
        val segments = JSONArray(body).optJSONArray(0) ?: return@runCatching null
        val sb = StringBuilder()
        for (i in 0 until segments.length()) {
            val seg = segments.optJSONArray(i) ?: continue
            sb.append(seg.optString(0))
        }
        sb.toString().trim().ifEmpty { null }
    }.getOrNull()

    // ── Disk cache ──────────────────────────────────────────────────────

    private fun diskFile(cacheKey: String) =
        File(diskDir, Integer.toHexString(cacheKey.hashCode()) + ".json")

    private fun readDisk(cacheKey: String): CacheEntry? = runCatching {
        val f = diskFile(cacheKey)
        if (!f.exists()) return@runCatching null
        val obj = JSONObject(f.readText())
        val at = obj.optLong("at")
        if (System.currentTimeMillis() - at >= cacheTtlMs) {
            f.delete()
            return@runCatching null
        }
        val mapObj = obj.optJSONObject("map") ?: return@runCatching null
        val map = HashMap<String, String>()
        mapObj.keys().forEach { k -> map[k] = mapObj.optString(k) }
        CacheEntry(at, map)
    }.getOrNull()

    private fun writeDisk(cacheKey: String, entry: CacheEntry) = runCatching {
        val mapObj = JSONObject()
        entry.map.forEach { (k, v) -> mapObj.put(k, v) }
        val obj = JSONObject().put("at", entry.at).put("map", mapObj)
        diskFile(cacheKey).writeText(obj.toString())
    }

    // ── HTTP ────────────────────────────────────────────────────────────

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
}
