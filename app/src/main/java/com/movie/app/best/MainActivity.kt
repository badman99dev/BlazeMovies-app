package com.movie.app.best

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.movie.app.best.ui.screens.main.MainScreen
import com.movie.app.best.ui.theme.MovieAppTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        com.movie.app.best.data.settings.VisualSettings.initCache(this)
        enableEdgeToEdge()
        // "Open with" / share se aaya video.
        com.movie.app.best.util.ExternalVideoOpen.handle(this, intent)
        setContent {
            MovieAppTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen()
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        com.movie.app.best.util.ExternalVideoOpen.handle(this, intent)
        com.movie.app.best.util.DeepLinkBus.offer(intent)
    }
}
