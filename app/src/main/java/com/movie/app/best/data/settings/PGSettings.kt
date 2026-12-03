package com.movie.app.best.data.settings

import android.content.Context
import android.content.SharedPreferences

/**
 * PG Info sheet preferences. Global across all titles.
 * "Hide Spoiler" defaults to false and is persisted immediately.
 */
object PGSettings {
    private const val PREFS_NAME = "app_pg"
    private const val KEY_HIDE_SPOILERS = "hide_spoilers"

    private fun prefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun isHideSpoilers(context: Context): Boolean =
        prefs(context).getBoolean(KEY_HIDE_SPOILERS, false)

    fun setHideSpoilers(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_HIDE_SPOILERS, enabled).apply()
    }
}