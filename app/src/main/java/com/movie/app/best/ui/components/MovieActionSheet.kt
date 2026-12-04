package com.movie.app.best.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.BookmarkAdded
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.movie.app.best.data.model.BookmarkItem
import com.movie.app.best.data.model.Movie
import com.movie.app.best.data.repository.FirebaseRepository
import com.movie.app.best.data.repository.MyListRefreshState
import com.movie.app.best.data.settings.ModerationSettings
import com.movie.app.best.data.settings.UnblurState
import com.movie.app.best.util.ShareLinks
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Global holder for the long-press movie action sheet. */
object MovieActionsState {
    var current by mutableStateOf<Movie?>(null)
        private set

    var loginPrompt by mutableStateOf(false)
        private set

    fun show(movie: Movie) {
        current = movie
    }

    fun dismiss() {
        current = null
    }

    fun promptLogin() {
        loginPrompt = true
    }

    fun hideLogin() {
        loginPrompt = false
    }
}

@HiltViewModel
class MovieActionsViewModel @Inject constructor(
    private val firebaseRepository: FirebaseRepository
) : ViewModel() {

    var bookmarked by mutableStateOf(false)
        private set

    private var slug: String? = null

    init {
        viewModelScope.launch {
            MyListRefreshState.isMyListRefreshed.collect { refreshed ->
                if (!refreshed) {
                    slug?.let { s ->
                        bookmarked = runCatching { firebaseRepository.isBookmarked(s) }.getOrDefault(false)
                    }
                }
            }
        }
    }

    fun isLoggedIn(): Boolean = firebaseRepository.isLoggedIn()

    fun sync(slug: String) {
        this.slug = slug
        viewModelScope.launch {
            bookmarked = runCatching { firebaseRepository.isBookmarked(slug) }.getOrDefault(false)
        }
    }

    fun toggleBookmark(movie: Movie) {
        val s = movie.slug.ifBlank { return@toggleBookmark }
        val wasSaved = bookmarked
        bookmarked = !wasSaved
        viewModelScope.launch {
            runCatching {
                if (wasSaved) {
                    firebaseRepository.removeBookmark(s)
                } else {
                    firebaseRepository.addBookmark(
                        BookmarkItem(
                            slug = s,
                            title = movie.title,
                            posterUrl = movie.posterUrl,
                            isSeries = movie.isSeries,
                            contentModeration = movie.contentModeration?.toModerationMap()
                        )
                    )
                }
            }
            MyListRefreshState.markStale()
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MovieActionSheetHost(
    onLoginClick: () -> Unit = {},
    viewModel: MovieActionsViewModel = hiltViewModel()
) {
    if (MovieActionsState.loginPrompt) {
        LoginRequiredDialog(
            onLoginClick = {
                MovieActionsState.hideLogin()
                onLoginClick()
            },
            onDismiss = { MovieActionsState.hideLogin() }
        )
    }

    val movie = MovieActionsState.current ?: return

    val context = LocalContext.current
    val key = "poster:${movie.slug}"
    val isBlurCandidate = ModerationSettings.effectiveShouldBlur(movie)
    val revealed = UnblurState.isRevealed(key)

    LaunchedEffect(movie.slug) { viewModel.sync(movie.slug) }

    ModalBottomSheet(
        onDismissRequest = { MovieActionsState.dismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = Color.Transparent,
        dragHandle = null,
        tonalElevation = 0.dp,
        contentWindowInsets = { WindowInsets(0, 0, 0, 0) },
        shape = RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(topStart = 22.dp, topEnd = 22.dp))
                .background(Color(0xFF000000))
                .navigationBarsPadding()
                .padding(bottom = 14.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 9.dp, bottom = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .width(38.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(2.dp))
                        .background(Color(0xFF3A3A42))
                )
            }

            Text(
                text = movie.title,
                color = Color(0xFFF4F4F5),
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 4.dp)
            )

            Spacer(Modifier.height(6.dp))

            if (isBlurCandidate) {
                SheetActionRow(
                    icon = if (revealed) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    label = if (revealed) "Blur" else "Unblur"
                ) {
                    if (revealed) UnblurState.hide(key) else UnblurState.reveal(key)
                    MovieActionsState.dismiss()
                }
            }

            SheetActionRow(
                icon = if (viewModel.bookmarked) Icons.Default.BookmarkAdded else Icons.Default.BookmarkAdd,
                label = if (viewModel.bookmarked) "Remove from my list" else "Save in my list"
            ) {
                if (!viewModel.isLoggedIn()) {
                    MovieActionsState.promptLogin()
                    MovieActionsState.dismiss()
                } else {
                    viewModel.toggleBookmark(movie)
                    MovieActionsState.dismiss()
                }
            }

            SheetActionRow(
                icon = Icons.Default.Share,
                label = "Share"
            ) {
                val link = if (movie.isSeries) {
                    ShareLinks.series(movie.slug)
                } else {
                    ShareLinks.movie(movie.slug)
                }
                ShareLinks.share(context, link, movie.title)
                MovieActionsState.dismiss()
            }

            SheetActionRow(
                icon = Icons.Default.Flag,
                label = "Report"
            ) {
                if (!viewModel.isLoggedIn()) {
                    MovieActionsState.promptLogin()
                    MovieActionsState.dismiss()
                } else {
                    MovieReportState.show(movie)
                    MovieActionsState.dismiss()
                }
            }
        }
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(Color.White.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = label,
            color = Color.White,
            fontSize = 15.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}
