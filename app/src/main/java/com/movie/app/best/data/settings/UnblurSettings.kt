package com.movie.app.best.data.settings

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.setValue

/**
 * "Enable Unblur" preference. When ON, a long-press on any blurred surface
 * reveals an Unblur affordance (and list cards open the action sheet).
 */
object UnblurSettings {
    private const val PREFS_NAME = "app_unblur"
    private const val KEY_ENABLED = "unblur_enabled"

    var cachedEnabled: Boolean = false

    var changeVersion by mutableIntStateOf(0)
        private set

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean =
        prefs(context).getBoolean(KEY_ENABLED, false)

    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        cachedEnabled = enabled
        changeVersion++
    }

    fun initCache(context: Context) {
        cachedEnabled = isEnabled(context)
    }
}

/**
 * Session-scoped reveal state: which blur groups the user has unblurred. Backed by
 * a snapshot map, so revealing a key recomposes every surface using it. Memory only
 * — a fresh app launch starts fully blurred again.
 *
 * Keys:
 *  - posters / list cards : "poster:<slug>"
 *  - a media group        : "media:<titleId>" (all screenshots + images together)
 */
object UnblurState {
    private val revealedKeys = mutableStateMapOf<String, Boolean>()

    fun isRevealed(key: String?): Boolean = key != null && revealedKeys.containsKey(key)

    fun reveal(key: String) {
        revealedKeys[key] = true
    }

    fun hide(key: String) {
        revealedKeys.remove(key)
    }

    fun clear() {
        revealedKeys.clear()
    }
}
