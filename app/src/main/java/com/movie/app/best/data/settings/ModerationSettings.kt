package com.movie.app.best.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

object ModerationSettings {
    private const val PREFS_NAME = "app_moderation"
    private const val KEY_ENABLED = "moderation_enabled"
    private const val KEY_MODE = "moderation_mode"

    const val MODE_BLUR = "blur"
    const val MODE_HIDE = "hide"

    var cachedEnabled: Boolean = true
    var cachedMode: String = MODE_BLUR

    var changeVersion by mutableIntStateOf(0)
        private set

    private fun prefs(context: Context): SharedPreferences {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }

    fun isEnabled(context: Context): Boolean {
        return prefs(context).getBoolean(KEY_ENABLED, true)
    }

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        cachedEnabled = enabled
        changeVersion++
    }

    fun getMode(context: Context): String {
        return prefs(context).getString(KEY_MODE, MODE_BLUR) ?: MODE_BLUR
    }

    fun setMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_MODE, mode).apply()
        cachedMode = mode
        changeVersion++
    }

    fun initCache(context: Context) {
        cachedEnabled = isEnabled(context)
        cachedMode = getMode(context)
    }

    fun effectiveShouldBlur(movie: com.movie.app.best.data.model.Movie): Boolean {
        if (!cachedEnabled) return false
        if (cachedMode != MODE_BLUR) return false
        return movie.shouldBlurPoster
    }

    fun shouldHide(context: Context, movie: com.movie.app.best.data.model.Movie): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_HIDE) return false
        return movie.shouldBlurPoster
    }

    fun shouldBlur(context: Context, movie: com.movie.app.best.data.model.Movie): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        return movie.shouldBlurPoster
    }

    fun shouldBlurDetail(context: Context, contentModeration: com.movie.app.best.data.model.ContentModeration?): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        return contentModeration?.isPosterSexual == true
    }

    fun shouldHideDetail(context: Context, contentModeration: com.movie.app.best.data.model.ContentModeration?): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_HIDE) return false
        return contentModeration?.hasAnyFlag == true
    }

    fun shouldBlurScreenshots(context: Context, contentModeration: com.movie.app.best.data.model.ContentModeration?): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        return contentModeration?.isScreenshotsSexual == true
    }

    /**
     * Union of every blur signal — backend (screenshots/storyline), TMDB adult,
     * IMDb parents-guide sexual above mild, and IMDb adult age rating. No source
     * can remove another's signal: any one true value blurs. The only self-limit
     * is that an adult age rating is cancelled when the parents guide explicitly
     * reports sexual content as mild or lower (it never affects other sources).
     */
    fun shouldBlurMedia(
        context: Context,
        contentModeration: com.movie.app.best.data.model.ContentModeration?,
        tmdbAdult: Boolean,
        adultRating: Boolean,
        pgSexualAboveMild: Boolean,
        pgSexualMildOrLess: Boolean
    ): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        val backend = contentModeration?.isScreenshotsSexual == true || contentModeration?.isStorylineSexual == true
        val imdbRating = adultRating && !pgSexualMildOrLess
        return backend || tmdbAdult || pgSexualAboveMild || imdbRating
    }

    /**
     * "Mature Theme" storyline badge: backend storyline flag, parents-guide
     * sexual above mild, or an adult age rating (with the same mild-or-lower
     * self-limit as [shouldBlurMedia]).
     */
    fun shouldShowMatureBadge(
        context: Context,
        contentModeration: com.movie.app.best.data.model.ContentModeration?,
        adultRating: Boolean,
        pgSexualAboveMild: Boolean,
        pgSexualMildOrLess: Boolean
    ): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        val imdbRating = adultRating && !pgSexualMildOrLess
        return contentModeration?.isStorylineSexual == true || pgSexualAboveMild || imdbRating
    }

    fun shouldBlurStoryline(context: Context, contentModeration: com.movie.app.best.data.model.ContentModeration?): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        return contentModeration?.isStorylineSexual == true
    }

    fun shouldBlur(context: Context, contentModeration: Map<String, String>?): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_BLUR) return false
        return contentModeration?.get("poster") == "sexual"
    }

    fun shouldHide(context: Context, contentModeration: Map<String, String>?): Boolean {
        if (!isEnabled(context)) return false
        if (getMode(context) != MODE_HIDE) return false
        return contentModeration?.get("poster") == "sexual" || contentModeration?.get("screenshots") == "sexual" || contentModeration?.get("storyline") == "sexual"
    }

    fun filterMovies(context: Context, movies: List<com.movie.app.best.data.model.Movie>): List<com.movie.app.best.data.model.Movie> {
        if (!isEnabled(context) || getMode(context) != MODE_HIDE) return movies
        return movies.filter { !it.hasAnyModerationFlag }
    }

    fun filterCategories(context: Context, categories: List<com.movie.app.best.data.model.Category>): List<com.movie.app.best.data.model.Category> {
        if (!isEnabled(context) || getMode(context) != MODE_HIDE) return categories
        return categories.filter { !it.isAdult }
    }
}
