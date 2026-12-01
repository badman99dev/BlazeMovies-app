package com.movie.app.best.util

import android.content.Context
import android.content.Intent
import com.movie.app.best.MainActivity

/**
 * App-wide "soft restart": clears the current task and relaunches [MainActivity] from the
 * foreground. Unlike killing the process (which Android 16 blocks from relaunching as a
 * background activity launch), this keeps the process alive, rebuilds the whole UI and
 * re-runs [com.movie.app.best.MainActivity.onCreate] so cached settings are re-read once.
 */
object AppRestart {
    fun restart(context: Context) {
        val appContext = context.applicationContext
        val intent = Intent(appContext, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        }
        appContext.startActivity(intent)
    }
}