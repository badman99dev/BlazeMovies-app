package com.movie.app.best.data.translate

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.text.Html
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellableContinuation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONTokener
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

data class TranslationResult(
    val targetText: String,
    val romanization: String? = null,
    val detectedSource: String? = null
)

/**
 * Single source of truth for text translation. To swap providers later, change
 * ONLY this file — every caller goes through [translate].
 *
 * Why a WebView: Google's SERP translate-card endpoint ("/async/translate")
 * only returns the translation to a real Chromium engine (it gates on the
 * client's TLS/HTTP2 fingerprint). OkHttp/curl get an empty skeleton no matter
 * what headers/cookies we send. So the primary provider drives a single reused,
 * headless WebView (the device's own Chromium) which yields the exact same
 * high-quality output the browser shows.
 *
 * Battery: the WebView is created lazily once, kept warm across snippets, loads
 * a ~1 KB text/plain fragment with images/JS-render disabled, and is destroyed
 * by [release] when the sheet closes. Nothing runs in the background while idle.
 */
@Singleton
class SerpTranslator @Inject constructor(
    @ApplicationContext private val appContext: Context
) {

    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(20, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    private val mainHandler = Handler(Looper.getMainLooper())
    private val mutex = Mutex()

    private var webView: WebView? = null
    private var pendingResume: CancellableContinuation<String?>? = null
    private var pendingTimeout: Runnable? = null

    private val mobileUa =
        "Mozilla/5.0 (Linux; Android 13; Mobile) AppleWebKit/537.36 " +
            "(KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    // ── Public API ──────────────────────────────────────────────────────

    suspend fun translate(text: String, targetLang: String = "hi"): TranslationResult? {
        val source = text.trim()
        if (source.isEmpty()) return null

        // 1) Real Chromium engine via reused headless WebView (SERP quality).
        val web = runCatching {
            val body = withContext(Dispatchers.Main) { mutex.withLock { loadPageHtml(source, targetLang) } }
            parseTargetText(body)
        }.getOrNull()
        if (!web.isNullOrBlank()) return TranslationResult(targetText = web)

        // 2) Keyless JSON endpoint — reliable fallback (slightly lower quality).
        val api = runCatching { apiTranslate(source, targetLang) }.getOrNull()
        if (!api.isNullOrBlank()) return TranslationResult(targetText = api)

        return null
    }

    /** Destroy the headless WebView (call when the sheet closes). */
    fun release() {
        mainHandler.post {
            pendingTimeout?.let { mainHandler.removeCallbacks(it) }
            pendingTimeout = null
            pendingResume?.let { if (it.isActive) it.resume(null) }
            pendingResume = null
            webView?.let { runCatching { it.stopLoading(); it.destroy() } }
            webView = null
        }
    }

    // ── WebView provider (SERP quality) ─────────────────────────────────

    private suspend fun loadPageHtml(source: String, targetLang: String): String? =
        suspendCancellableCoroutine { cont ->
            val wv = ensureWebView()
            val url = buildAsyncUrl(source, targetLang)

            pendingResume = cont
            val timeout = Runnable { if (pendingResume === cont) deliver(null) }
            pendingTimeout = timeout
            mainHandler.postDelayed(timeout, 15_000)

            cont.invokeOnCancellation {
                mainHandler.removeCallbacks(timeout)
                if (pendingResume === cont) pendingResume = null
            }

            wv.loadUrl(url)
        }

    /** Must be called on the main thread. */
    private fun ensureWebView(): WebView {
        webView?.let { return it }

        val wv = WebView(appContext)
        with(wv.settings) {
            javaScriptEnabled = true
            domStorageEnabled = true
            loadsImagesAutomatically = false
            blockNetworkImage = true
            cacheMode = WebSettings.LOAD_DEFAULT
            userAgentString = mobileUa
        }
        wv.setBackgroundColor(0)
        wv.webViewClient = object : WebViewClient() {
            override fun onPageFinished(view: WebView?, url: String?) {
                view?.evaluateJavascript(
                    "(function(){var b=document.body;return b?b.textContent:'';})()"
                ) { raw -> deliver(jsToString(raw)) }
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                if (request?.isForMainFrame == true) deliver(null)
            }
        }
        webView = wv
        return wv
    }

    /** Resumes the waiting request. Runs on the main thread. */
    private fun deliver(result: String?) {
        pendingTimeout?.let { mainHandler.removeCallbacks(it) }
        pendingTimeout = null
        val c = pendingResume
        pendingResume = null
        if (c != null && c.isActive) c.resume(result)
    }

    private fun buildAsyncUrl(source: String, targetLang: String): String {
        val ts = System.currentTimeMillis()
        val asyncParam =
            "sl:auto,tl:$targetLang,st:${encode(source)},id:$ts,qc:true,ac:false,_id:tw-async-translate,_pms:qs,_fmt:pc"
        return "https://www.google.com/async/translate?async=$asyncParam"
    }

    private fun parseTargetText(body: String?): String? {
        if (body.isNullOrBlank()) return null
        val match = Regex("tw-answ-target-text\">([\\s\\S]*?)</span>").find(body) ?: return null
        return unescape(match.groupValues[1]).takeIf { it.isNotBlank() }
    }

    private fun jsToString(raw: String?): String? {
        if (raw.isNullOrBlank() || raw == "null") return null
        return runCatching { JSONTokener(raw).nextValue() as? String }.getOrNull()
    }

    // ── Fallback provider (OkHttp) ──────────────────────────────────────

    private fun apiTranslate(source: String, targetLang: String): String? {
        val url = "https://translate.googleapis.com/translate_a/single" +
            "?client=at&sl=auto&tl=$targetLang&dt=t&q=${encode(source)}"

        val request = Request.Builder()
            .url(url)
            .header("User-Agent", mobileUa)
            .build()

        val body = client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) return null
            response.body?.string().orEmpty()
        }

        val segments = JSONArray(body).optJSONArray(0) ?: return null
        val sb = StringBuilder()
        for (i in 0 until segments.length()) {
            val seg = segments.optJSONArray(i) ?: continue
            val part = seg.optString(0)
            if (part.isNotEmpty()) sb.append(part)
        }
        return sb.toString().trim().ifEmpty { null }
    }

    private fun encode(source: String): String =
        URLEncoder.encode(source, "UTF-8")
            .replace("+", "%20")
            .replace("*", "%2A")
            .replace("%7E", "~")

    private fun unescape(html: String): String =
        runCatching { Html.fromHtml(html, Html.FROM_HTML_MODE_LEGACY).toString() }
            .getOrDefault(html)
            .trim()
}