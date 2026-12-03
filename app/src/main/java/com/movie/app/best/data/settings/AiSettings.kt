package com.movie.app.best.data.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * AI features preferences. The user's own Google AI Studio (Gemini) API key is
 * stored ONLY here, in the app's private SharedPreferences on this device. It is
 * never uploaded to any server owned by us — it is sent directly to Google's
 * generativelanguage endpoint when translating.
 */
object AiSettings {
    private const val PREFS_NAME = "app_ai"
    private const val KEY_AI_ENABLED = "ai_enabled"
    private const val KEY_GEMINI_API_KEY = "gemini_api_key"
    private const val KEY_SHOW_PG_TRANSLATE = "show_pg_translate"
    private const val KEY_SHOW_PLOT_TRANSLATE = "show_plot_translate"
    private const val KEY_TONE = "tone"
    private const val KEY_TARGET_LANG = "target_lang"

    const val TONE_NATURAL = "natural"
    const val TONE_FORMAL = "formal"
    const val TONE_LITERAL = "literal"
    const val TONE_CONCISE = "concise"

    /** code -> display name (code is the Google/Bhashini 2-letter base code). */
    val LANGUAGES: List<Pair<String, String>> = listOf(
        "hi" to "Hindi",
        "bn" to "Bengali",
        "mr" to "Marathi",
        "ta" to "Tamil",
        "te" to "Telugu",
        "gu" to "Gujarati",
        "kn" to "Kannada",
        "ml" to "Malayalam",
        "pa" to "Punjabi",
        "or" to "Odia"
    )

    val TONES: List<Pair<String, String>> = listOf(
        TONE_NATURAL to "Natural",
        TONE_FORMAL to "Formal",
        TONE_LITERAL to "Literal",
        TONE_CONCISE to "Concise"
    )

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isAiEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_AI_ENABLED, false)

    fun setAiEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_AI_ENABLED, enabled).apply()
    }

    fun getApiKey(context: Context): String =
        prefs(context).getString(KEY_GEMINI_API_KEY, "").orEmpty()

    fun setApiKey(context: Context, key: String) {
        prefs(context).edit().putString(KEY_GEMINI_API_KEY, key.trim()).apply()
    }

    fun isShowPgTranslate(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_PG_TRANSLATE, false)

    fun setShowPgTranslate(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_PG_TRANSLATE, enabled).apply()
    }

    fun isShowPlotTranslate(context: Context): Boolean =
        prefs(context).getBoolean(KEY_SHOW_PLOT_TRANSLATE, false)

    fun setShowPlotTranslate(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_SHOW_PLOT_TRANSLATE, enabled).apply()
    }

    fun getTone(context: Context): String =
        prefs(context).getString(KEY_TONE, TONE_NATURAL) ?: TONE_NATURAL

    fun setTone(context: Context, tone: String) {
        prefs(context).edit().putString(KEY_TONE, tone).apply()
    }

    fun getTargetLang(context: Context): String =
        prefs(context).getString(KEY_TARGET_LANG, "hi") ?: "hi"

    fun setTargetLang(context: Context, code: String) {
        prefs(context).edit().putString(KEY_TARGET_LANG, code).apply()
    }

    fun languageName(code: String): String =
        LANGUAGES.firstOrNull { it.first == code }?.second ?: "Hindi"

    /** True when the feature is on AND a key has been saved. */
    fun isConfigured(context: Context): Boolean =
        isAiEnabled(context) && getApiKey(context).isNotBlank()
}
