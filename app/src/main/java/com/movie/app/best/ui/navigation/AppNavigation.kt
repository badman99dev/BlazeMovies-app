package com.movie.app.best.ui.navigation

import android.net.Uri
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import androidx.navigation.navDeepLink
import androidx.navigation.navOptions
import com.movie.app.best.FcmService
import com.movie.app.best.ui.screens.categories.CategoriesScreen
import com.movie.app.best.ui.screens.categories.CategoryPageScreen
import com.movie.app.best.ui.screens.downloads.DownloadsScreen
import com.movie.app.best.ui.screens.downloads.ExtractedSeriesScreen
import com.movie.app.best.ui.screens.downloads.LocalVideoScreen
import com.movie.app.best.ui.screens.home.HomeScreen
import com.movie.app.best.ui.screens.library.LibraryScreen
import com.movie.app.best.ui.screens.library.HistoryScreen
import com.movie.app.best.ui.screens.library.PlaylistDetailScreen
import com.movie.app.best.ui.screens.moviedetail.MovieDetailScreen
import com.movie.app.best.ui.screens.search.SearchScreen
import com.movie.app.best.ui.screens.request.RequestScreen
import com.movie.app.best.ui.screens.tvshowdetail.TVShowDetailScreen
import com.movie.app.best.ui.screens.livetv.LiveTvScreen
import com.movie.app.best.ui.screens.livetv.LiveTvWatchScreen
import com.movie.app.best.ui.screens.serieswatch.SeriesWatchScreen
import com.movie.app.best.ui.screens.moviewatch.MovieWatchScreen
import java.net.URLEncoder
import com.movie.app.best.ui.screens.player.VideoPlayerScreen
import com.movie.app.best.util.ExternalVideoOpen
import com.movie.app.best.util.isRealImdbId
import com.movie.app.best.ui.screens.latestupload.LatestUploadScreen
import com.movie.app.best.ui.screens.settings.SettingsScreen
import com.movie.app.best.ui.screens.browser.InAppBrowserScreen
import com.movie.app.best.ui.screens.trending.TrendingScreen
import com.movie.app.best.ui.screens.newreleases.NewReleaseScreen
import com.movie.app.best.ui.screens.celebs.CelebBioScreen
import com.movie.app.best.ui.screens.celebs.CelebsScreen
import com.movie.app.best.ui.screens.interests.InterestScreen
import com.movie.app.best.ui.screens.myfeed.MyFeedScreen
import com.movie.app.best.ui.screens.auth.LoginScreen
import com.movie.app.best.ui.screens.profile.ProfileScreen
import com.movie.app.best.ui.screens.notification.MessageScreen
import com.movie.app.best.ui.screens.notification.NotificationScreen

sealed class Screen(val route: String) {
    object Home : Screen("home")
    object Sports : Screen("sports")
    object SportsWatch : Screen("sport/{slug}") {
        fun createRoute(slug: String) = "sport/${Uri.encode(slug)}"
    }
    object Movies : Screen("movies")
    object Trending : Screen("trending")
    object Zee5 : Screen("zee5")
    object LatestUploads : Screen("latest-uploads")
    object SeriesList : Screen("series-list")
    object NewRelease : Screen("new-release/{country}") {
        fun createRoute(country: String) = "new-release/${Uri.encode(country)}"
    }
    object Celebs : Screen("celebs/{nameId}?name={name}") {
        fun createRoute(nameId: String, name: String = "") = "celebs/${Uri.encode(nameId)}?name=${Uri.encode(name)}"
    }
    object CelebBio : Screen("celebs/{nameId}/bio?name={name}") {
        fun createRoute(nameId: String, name: String = "") = "celebs/${Uri.encode(nameId)}/bio?name=${Uri.encode(name)}"
    }
    object Interests : Screen("interests/{interestId}?name={name}") {
        fun createRoute(interestId: String, name: String = "") = "interests/${Uri.encode(interestId)}?name=${Uri.encode(name)}"
    }
    object MyFeed : Screen("my-feed")
    object Categories : Screen("categories")
    object CategoryPage : Screen("category/{categorySlug}/{categoryName}") {
        fun createRoute(slug: String, name: String): String {
            return "category/${Uri.encode(slug)}/${Uri.encode(name)}"
        }
    }
    object MovieDetail : Screen("movie/{slug}?imdbId={imdbId}") {
        fun createRoute(slug: String, imdbId: String = "") = "movie/${Uri.encode(slug)}?imdbId=${Uri.encode(imdbId)}"
    }
    object Search : Screen("search")
    object Request : Screen("request")
    object LiveTv : Screen("live-tv")
    object Downloads : Screen("downloads")
    object Library : Screen("library")
    object History : Screen("history")
    object PlaylistDetail : Screen("playlist/{type}") {
        fun createRoute(type: String) = "playlist/${Uri.encode(type)}"
    }
    object Settings : Screen("settings")
    object SettingsCheckUpdate : Screen("settings/check-for-update")
    object VisualCustomization : Screen("visual-customization")
    object AiFeatures : Screen("ai-features")
    object SafetyOptions : Screen("safety-options")
    object Profile : Screen("profile")
    object Login : Screen("login")
    object LocalVideos : Screen("localVideos")
    object Notifications : Screen("notifications")
    object Message : Screen("message?docId={docId}&md={md}&t={t}") {
        fun createRoute(docId: String?, md: String?, t: String?): String =
            "message?docId=${docId?.let { Uri.encode(it) } ?: ""}&md=${md?.let { Uri.encode(it) } ?: ""}&t=${Uri.encode(t ?: "Message")}"
    }
    object InAppBrowser : Screen("inAppBrowser?url={url}&heading={heading}") {
        fun createRoute(url: String, heading: String = ""): String =
            "inAppBrowser?url=${URLEncoder.encode(url, "UTF-8")}&heading=${Uri.encode(heading)}"
    }
    object ExtractedSeries : Screen("extractedSeries/{extractPath}/{slug}/{posterPath}") {
        fun createRoute(extractPath: String, slug: String, posterPath: String): String {
            return "extractedSeries/${Uri.encode(extractPath)}/${Uri.encode(slug)}/${Uri.encode(posterPath)}"
        }
    }
    object SeriesDetail : Screen("series/{slug}?imdbId={imdbId}") {
        fun createRoute(slug: String, imdbId: String = "") = "series/${Uri.encode(slug)}?imdbId=${Uri.encode(imdbId)}"
    }
    object SeriesWatch : Screen("seriesWatch/{imdbId}/{title}/{movieId}/{slug}/{targetSeason}?cast={cast}&director={director}&description={description}&genres={genres}") {
        fun createRoute(imdbId: String, title: String, movieId: String, slug: String, targetSeason: Int = -1, cast: String = "", director: String = "", description: String = "", genres: String = ""): String {
            return "seriesWatch/${Uri.encode(imdbId)}/${Uri.encode(title)}/${Uri.encode(movieId)}/${Uri.encode(slug)}/${targetSeason}?cast=${Uri.encode(cast)}&director=${Uri.encode(director)}&description=${Uri.encode(description)}&genres=${Uri.encode(genres)}"
        }
    }
    object MovieWatch : Screen("movieWatch/{slug}?imdbId={imdbId}&title={title}&movieId={movieId}&hasStream={hasStream}&playerUrl={playerUrl}&posterUrl={posterUrl}&cast={cast}&director={director}&description={description}&genres={genres}") {
        fun createRoute(slug: String, imdbId: String, title: String, movieId: String, hasStream: Boolean, playerUrl: String, posterUrl: String, cast: String = "", director: String = "", description: String = "", genres: String = ""): String {
            return "movieWatch/${Uri.encode(slug)}?imdbId=${URLEncoder.encode(imdbId, "UTF-8")}&title=${Uri.encode(title)}&movieId=${URLEncoder.encode(movieId, "UTF-8")}&hasStream=$hasStream&playerUrl=${URLEncoder.encode(playerUrl, "UTF-8")}&posterUrl=${URLEncoder.encode(posterUrl, "UTF-8")}&cast=${Uri.encode(cast)}&director=${Uri.encode(director)}&description=${Uri.encode(description)}&genres=${Uri.encode(genres)}"
        }
    }
    object LiveTvWatch : Screen("liveTvWatch/{slug}?name={name}&logo={logo}") {
        fun createRoute(slug: String, name: String, logo: String = ""): String {
            return "liveTvWatch/${Uri.encode(slug.ifBlank { name })}?name=${Uri.encode(name)}&logo=${URLEncoder.encode(logo, "UTF-8")}"
        }
    }
    object VideoPlayer : Screen("videoPlayer?playerUrl={playerUrl}&streamUrl={streamUrl}&title={title}&youtubeId={youtubeId}&movieId={movieId}&slug={slug}&isLive={isLive}&contentSource={contentSource}") {
        fun createRoute(playerUrl: String, streamUrl: String, title: String, youtubeId: String, movieId: String = "", slug: String = "", isLive: Boolean = false, contentSource: String = "api"): String {
            return "videoPlayer?playerUrl=${URLEncoder.encode(playerUrl, "UTF-8")}&streamUrl=${URLEncoder.encode(streamUrl, "UTF-8")}&title=${Uri.encode(title)}&youtubeId=${URLEncoder.encode(youtubeId, "UTF-8")}&movieId=${URLEncoder.encode(movieId, "UTF-8")}&slug=${URLEncoder.encode(slug, "UTF-8")}&isLive=$isLive&contentSource=${URLEncoder.encode(contentSource, "UTF-8")}"
        }
    }
    object YoutubeTrailer : Screen("youtubeTrailer/{youtubeId}?title={title}&imdbId={imdbId}&isSeries={isSeries}") {
        fun createRoute(youtubeId: String, title: String, imdbId: String = "", isSeries: Boolean = false): String {
            val ytPath = youtubeId.ifBlank { "_" }
            return "youtubeTrailer/${Uri.encode(ytPath)}?title=${Uri.encode(title)}&imdbId=${URLEncoder.encode(imdbId, "UTF-8")}&isSeries=$isSeries"
        }
    }
}

// Deep-link registry helper: app:// and related URI patterns for a destination
private fun refLinks(vararg patterns: String) = patterns.map { navDeepLink { uriPattern = it } }

private fun String.encodeNav(): String = Uri.encode(this)

@Composable
fun AppNavigation(
    navController: NavHostController,
    isOnline: Boolean = true,
    onMenuClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // Bahar se aaya video ("Open with" / share) → seedha local player me.
    val pendingExternal = ExternalVideoOpen.pending
    LaunchedEffect(pendingExternal) {
        val ext = pendingExternal ?: return@LaunchedEffect
        ExternalVideoOpen.consume()
        // Safety net: the player only accepts local media (content:// / file://).
        // Anything else (e.g. an https App Link that slipped through) must never
        // land in the player.
        val scheme = runCatching { Uri.parse(ext.uri).scheme?.lowercase() }.getOrNull()
        if (scheme != "content" && scheme != "file") return@LaunchedEffect
        navController.navigate(
            Screen.VideoPlayer.createRoute(
                playerUrl = ext.uri,
                streamUrl = "",
                title = ext.title,
                youtubeId = "",
            )
        )
    }

    /**
     * Opens the watch screen straight from an IMDb id (or a slug) via the deep-link
     * route, so missing route args fall back to their defaults. `season`/`episode`
     * apply to series only; -1 means "latest season" / "first episode".
     */
    fun navigateToWatch(slug: String, isSeries: Boolean, imdbId: String = "", season: Int = -1, episode: Int = -1) {
        val id = when {
            isRealImdbId(imdbId) -> imdbId
            isRealImdbId(slug) -> slug
            else -> slug
        }
        val uri = if (isSeries) {
            Uri.parse("app://watch-series/$id?season=$season&episode=$episode")
        } else {
            Uri.parse("app://watch-movie/$id")
        }
        navController.navigate(uri, navOptions { launchSingleTop = true })
    }

    fun navigateToContent(slug: String, isSeries: Boolean, imdbId: String = "") {
        // A slug that is really an IMDb id (from a watch deep link or an IMDb-keyed
        // history/playlist entry) can't be resolved by the detail API — go straight
        // to the watch screen instead.
        if (isRealImdbId(slug) || (slug.isBlank() && isRealImdbId(imdbId))) {
            navigateToWatch(slug, isSeries, imdbId)
            return
        }
        if (isSeries) {
            navController.navigate(Screen.SeriesDetail.createRoute(slug, imdbId))
        } else {
            navController.navigate(Screen.MovieDetail.createRoute(slug, imdbId))
        }
    }

    val tabRoutes = setOf(
        Screen.Home.route,
        Screen.Sports.route,
        Screen.Zee5.route,
        Screen.Downloads.route,
        Screen.Library.route
    )

    fun isTabTransition(from: String?, to: String?): Boolean {
        return from in tabRoutes && to in tabRoutes
    }

    NavHost(
        navController = navController,
        startDestination = Screen.Home.route,
        modifier = modifier,
        enterTransition = {
            if (!isOnline) EnterTransition.None
            else if (isTabTransition(initialState.destination.route, targetState.destination.route)) {
                // Crisp fast crossfade for bottom navigation tabs (zero sideways jerking)
                fadeIn(animationSpec = tween(150, easing = FastOutSlowInEasing))
            } else {
                // Smooth forward push for secondary & detail screens
                slideInHorizontally(
                    initialOffsetX = { w -> (w * 0.22f).toInt() },
                    animationSpec = tween(240, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(200, easing = LinearOutSlowInEasing))
            }
        },
        exitTransition = {
            if (!isOnline) ExitTransition.None
            else if (isTabTransition(initialState.destination.route, targetState.destination.route)) {
                fadeOut(animationSpec = tween(120, easing = FastOutLinearInEasing))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { w -> (-w * 0.10f).toInt() },
                    animationSpec = tween(220, easing = FastOutLinearInEasing)
                ) + fadeOut(animationSpec = tween(180))
            }
        },
        popEnterTransition = {
            if (!isOnline) EnterTransition.None
            else if (isTabTransition(targetState.destination.route, initialState.destination.route)) {
                fadeIn(animationSpec = tween(150, easing = FastOutSlowInEasing))
            } else {
                slideInHorizontally(
                    initialOffsetX = { w -> (-w * 0.10f).toInt() },
                    animationSpec = tween(220, easing = FastOutSlowInEasing)
                ) + fadeIn(animationSpec = tween(180))
            }
        },
        popExitTransition = {
            if (!isOnline) ExitTransition.None
            else if (isTabTransition(targetState.destination.route, initialState.destination.route)) {
                fadeOut(animationSpec = tween(120, easing = FastOutLinearInEasing))
            } else {
                slideOutHorizontally(
                    targetOffsetX = { w -> (w * 0.22f).toInt() },
                    animationSpec = tween(220, easing = FastOutLinearInEasing)
                ) + fadeOut(animationSpec = tween(180))
            }
        }
    ) {
        composable(Screen.Home.route, deepLinks = refLinks("app://home")) {
            HomeScreen(
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                navController = navController,
                onSearchClick = { navController.navigate(Screen.Search.route) },
                onDownloadClick = { navController.navigateToBottomTab(Screen.Downloads.route) },
                onMenuClick = onMenuClick
            )
        }

        composable(
            route = Screen.MovieDetail.route,
            deepLinks = refLinks("app://content/movie/{slug}", "app://movie/{slug}"),
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("imdbId") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            val imdbIdArg = backStackEntry.arguments?.getString("imdbId") ?: ""
            if (isRealImdbId(slug) || (slug.isBlank() && isRealImdbId(imdbIdArg))) {
                // Slug is really an IMDb id → don't try to load a detail page, go straight to watch.
                val imdb = if (isRealImdbId(slug)) slug else imdbIdArg
                LaunchedEffect(imdb) {
                    navController.navigate(
                        Uri.parse("app://watch-movie/$imdb"),
                        navOptions { popUpTo(Screen.MovieDetail.route) { inclusive = true } }
                    )
                }
            } else {
            MovieDetailScreen(
                slug = slug,
                onBackClick = { navController.popBackStack() },
                onPlayClick = { playerUrl, streamUrl, title, youtubeId, movieId, slug ->
                    navController.navigate(Screen.VideoPlayer.createRoute(playerUrl, streamUrl, title, youtubeId, movieId, slug))
                },
                onTrailerClick = { youtubeId, title, imdbId, isSeries ->
                    navController.navigate(Screen.YoutubeTrailer.createRoute(youtubeId, title, imdbId, isSeries))
                },
                onWatchClick = { imdbId, mTitle, mId, mSlug, mHasStream, mPlayerUrl, mPosterUrl, mCast, mDirector, mDescription, mGenres ->
                    navController.navigate(Screen.MovieWatch.createRoute(mSlug, imdbId, mTitle, mId, mHasStream, mPlayerUrl, mPosterUrl, mCast, mDirector, mDescription, mGenres))
                },                onSeriesClick = { seriesSlug, seriesImdbId ->
                    navController.navigate(Screen.SeriesDetail.createRoute(seriesSlug, seriesImdbId))
                },
                onMovieClick = { movieSlug, movieImdbId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieSlug, movieImdbId))
                },
                onDownloadClick = { },
                onGoToDownloads = {
                    navController.navigateToBottomTab(Screen.Downloads.route)
                },
                onOpenExtractedSeries = { extractPath, slug, posterPath ->
                    navController.navigate(Screen.ExtractedSeries.createRoute(extractPath, slug, posterPath))
                },
                onCelebClick = { nameId, name ->
                    navController.navigate(Screen.Celebs.createRoute(nameId, name))
                },
                onInterestClick = { interestId, name ->
                    navController.navigate(Screen.Interests.createRoute(interestId, name))
                },
                onLoginRequired = {
                    navController.navigate(Screen.Login.route) {
                        launchSingleTop = true
                    }
                }
            )
            }
        }

        composable(
            route = Screen.SeriesDetail.route,
            deepLinks = refLinks("app://content/series/{slug}", "app://series/{slug}"),
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("imdbId") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            val imdbIdArg = backStackEntry.arguments?.getString("imdbId") ?: ""
            if (isRealImdbId(slug) || (slug.isBlank() && isRealImdbId(imdbIdArg))) {
                // Slug is really an IMDb id → don't try to load a detail page, go straight to watch.
                val imdb = if (isRealImdbId(slug)) slug else imdbIdArg
                LaunchedEffect(imdb) {
                    navController.navigate(
                        Uri.parse("app://watch-series/$imdb"),
                        navOptions { popUpTo(Screen.SeriesDetail.route) { inclusive = true } }
                    )
                }
            } else {
            TVShowDetailScreen(
                slug = slug,
                onBackClick = { navController.popBackStack() },
                onPlayClick = { playerUrl, streamUrl, title, youtubeId, movieId, slug ->
                    navController.navigate(Screen.VideoPlayer.createRoute(playerUrl, streamUrl, title, youtubeId, movieId, slug))
                },
                onTrailerClick = { youtubeId, title, imdbId, isSeries ->
                    navController.navigate(Screen.YoutubeTrailer.createRoute(youtubeId, title, imdbId, isSeries))
                },
                onWatchNow = { imdbId, title, movieId, slug, targetSeason, cast, director, description, genres ->
                    navController.navigate(Screen.SeriesWatch.createRoute(imdbId, title, movieId, slug, targetSeason, cast, director, description, genres))
                },
                onMovieClick = { movieSlug, movieImdbId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieSlug, movieImdbId))
                },
                onSeriesClick = { seriesSlug, seriesImdbId ->
                    navController.navigate(Screen.SeriesDetail.createRoute(seriesSlug, seriesImdbId))
                },
                onGoToDownloads = {
                    navController.navigateToBottomTab(Screen.Downloads.route)
                },
                onOpenExtractedSeries = { extractPath, slug, posterPath ->
                    navController.navigate(Screen.ExtractedSeries.createRoute(extractPath, slug, posterPath))
                },
                onCelebClick = { nameId, name ->
                    navController.navigate(Screen.Celebs.createRoute(nameId, name))
                },
                onInterestClick = { interestId, name ->
                    navController.navigate(Screen.Interests.createRoute(interestId, name))
                },
                onLoginRequired = {
                    navController.navigate(Screen.Login.route) {
                        launchSingleTop = true
                    }
                }
            )
            }
        }

        composable(
            route = Screen.SeriesWatch.route,
            deepLinks = refLinks(
                "app://watch-series/{imdbId}?season={targetSeason}&episode={episode}"
            ),
            arguments = listOf(
                navArgument("imdbId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("movieId") { type = NavType.StringType; defaultValue = "" },
                navArgument("slug") { type = NavType.StringType; defaultValue = "" },
                navArgument("targetSeason") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("episode") {
                    type = NavType.IntType
                    defaultValue = -1
                },
                navArgument("cast") { type = NavType.StringType; defaultValue = "" },
                navArgument("director") { type = NavType.StringType; defaultValue = "" },
                navArgument("description") { type = NavType.StringType; defaultValue = "" },
                navArgument("genres") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            SeriesWatchScreen(
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) { launchSingleTop = true }
                    }
                },
                onCelebClick = { nameId, name ->
                    navController.navigate(Screen.Celebs.createRoute(nameId, name))
                },
                onInterestClick = { interestId, name ->
                    navController.navigate(Screen.Interests.createRoute(interestId, name))
                },
                onLoginRequired = {
                    navController.navigate(Screen.Login.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(
            route = Screen.MovieWatch.route,
            deepLinks = refLinks("app://watch-movie/{imdbId}"),
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType; defaultValue = "" },
                navArgument("imdbId") { type = NavType.StringType; defaultValue = "" },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("movieId") { type = NavType.StringType; defaultValue = "" },
                navArgument("hasStream") { type = NavType.BoolType; defaultValue = false },
                navArgument("playerUrl") { type = NavType.StringType; defaultValue = "" },
                navArgument("posterUrl") { type = NavType.StringType; defaultValue = "" },
                navArgument("cast") { type = NavType.StringType; defaultValue = "" },
                navArgument("director") { type = NavType.StringType; defaultValue = "" },
                navArgument("description") { type = NavType.StringType; defaultValue = "" },
                navArgument("genres") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            MovieWatchScreen(
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) { launchSingleTop = true }
                    }
                },
                onMovieClick = { movieSlug, movieImdbId ->
                    navController.navigate(Screen.MovieDetail.createRoute(movieSlug, movieImdbId)) {
                        popUpTo(Screen.MovieWatch.route) { inclusive = true }
                    }
                },
                onCelebClick = { nameId, name ->
                    navController.navigate(Screen.Celebs.createRoute(nameId, name))
                },
                onInterestClick = { interestId, name ->
                    navController.navigate(Screen.Interests.createRoute(interestId, name))
                },
                onLoginRequired = {
                    navController.navigate(Screen.Login.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Search.route, deepLinks = refLinks("app://search")) {
            SearchScreen(
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onZee5Click = { id -> navController.navigate("zee5_detail/$id") },
                onTvChannelClick = { channel ->
                    navController.navigate(
                        Screen.LiveTvWatch.createRoute(
                            slug = channel.slug,
                            name = channel.name,
                            logo = channel.logoUrl
                        )
                    )
                }
            )
        }

        composable(Screen.Request.route, deepLinks = refLinks("app://request", "app://new-request")) {
            RequestScreen(
                onBackClick = { navController.popBackStack() },
                onLoginClick = {
                    navController.navigate(Screen.Login.route) { launchSingleTop = true }
                }
            )
        }

        composable(Screen.LiveTv.route, deepLinks = refLinks("app://live-tv")) {
            LiveTvScreen(
                onBackClick = { navController.popBackStack() },
                onChannelClick = { channel ->
                    navController.navigate(
                        Screen.LiveTvWatch.createRoute(
                            slug = channel.slug,
                            name = channel.name,
                            logo = channel.logoUrl
                        )
                    )
                },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = Screen.LiveTvWatch.route,
            deepLinks = refLinks(
                "app://live-tv/{slug}",
                "app://live-tv/{slug}?name={name}&logo={logo}"
            ),
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; defaultValue = "" },
                navArgument("logo") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            // Channel-to-channel hops are pushed on the back stack (not replaced) so
            // Back returns to the previously watched channel instead of quitting.
            val openChannel = { ch: com.movie.app.best.data.model.UnifiedChannel ->
                navController.navigate(
                    Screen.LiveTvWatch.createRoute(
                        slug = ch.slug,
                        name = ch.name,
                        logo = ch.logoUrl
                    )
                )
            }
            LiveTvWatchScreen(
                onBackClick = { navController.popBackStack() },
                onLoginRequired = { navController.navigate(Screen.Login.route) },
                onSimilarChannelClick = openChannel
            )
        }

        composable(Screen.Categories.route, deepLinks = refLinks("app://categories")) {
            CategoriesScreen(
                onCategoryClick = { slug, name ->
                    navController.navigate(Screen.CategoryPage.createRoute(slug, name))
                },
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) {
                            launchSingleTop = true
                        }
                    }
                },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = Screen.CategoryPage.route,
            deepLinks = refLinks("app://category/{categorySlug}"),
            arguments = listOf(
                navArgument("categorySlug") { type = NavType.StringType },
                navArgument("categoryName") { type = NavType.StringType; nullable = true; defaultValue = "" }
            )
        ) { backStackEntry ->
            val slug = backStackEntry.arguments?.getString("categorySlug") ?: ""
            val name = backStackEntry.arguments?.getString("categoryName") ?: ""
            CategoryPageScreen(
                categorySlug = slug,
                categoryName = name,
                onContentClick = { s, isSeries, imdbId -> navigateToContent(s, isSeries, imdbId) },
                onBackClick = { navController.popBackStack() },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = Screen.VideoPlayer.route,
            arguments = listOf(
                navArgument("playerUrl") { type = NavType.StringType; defaultValue = "" },
                navArgument("streamUrl") { type = NavType.StringType; defaultValue = "" },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("youtubeId") { type = NavType.StringType; defaultValue = "" },
                navArgument("movieId") { type = NavType.StringType; defaultValue = "" },
                navArgument("slug") { type = NavType.StringType; defaultValue = "" },
                navArgument("isLive") { type = NavType.BoolType; defaultValue = false },
                navArgument("contentSource") { type = NavType.StringType; defaultValue = "api" }
            )
        ) { backStackEntry ->
            val playerUrl = backStackEntry.arguments?.getString("playerUrl") ?: ""
            val streamUrl = backStackEntry.arguments?.getString("streamUrl") ?: ""
            val title = backStackEntry.arguments?.getString("title") ?: ""
            val youtubeId = backStackEntry.arguments?.getString("youtubeId") ?: ""
            val movieId = backStackEntry.arguments?.getString("movieId") ?: ""
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            val isLive = backStackEntry.arguments?.getBoolean("isLive") ?: false
            val contentSource = backStackEntry.arguments?.getString("contentSource") ?: "api"

            VideoPlayerScreen(
                onBackClick = { navController.popBackStack() },
                playerUrl = playerUrl,
                streamUrl = streamUrl,
                title = title,
                youtubeId = youtubeId,
                movieId = movieId,
                slug = slug,
                isLive = isLive,
                contentSource = contentSource
            )
        }

        composable(
            route = Screen.YoutubeTrailer.route,
            arguments = listOf(
                navArgument("youtubeId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; defaultValue = "" },
                navArgument("imdbId") { type = NavType.StringType; defaultValue = "" },
                navArgument("isSeries") { type = NavType.StringType; defaultValue = "false" }
            )
        ) { backStackEntry ->
            val ytId = (backStackEntry.arguments?.getString("youtubeId") ?: "").let { if (it == "_") "" else it }
            val ytTitle = backStackEntry.arguments?.getString("title") ?: ""
            val imdbId = backStackEntry.arguments?.getString("imdbId") ?: ""
            val isSeries = backStackEntry.arguments?.getString("isSeries")?.toBoolean() ?: false
            com.movie.app.best.ui.screens.player.YoutubeTrailerScreen(
                youtubeId = ytId,
                title = ytTitle,
                imdbId = imdbId,
                isSeries = isSeries,
                onBackClick = { navController.popBackStack() },
                onCelebClick = { nameId, name ->
                    navController.navigate(Screen.Celebs.createRoute(nameId, name))
                }
            )
        }

        composable(Screen.Movies.route, deepLinks = refLinks("app://movies")) {
            LatestUploadScreen(
                title = "Movies",
                type = "movie",
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigate(Screen.Home.route) { launchSingleTop = true }
                    }
                },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(Screen.Trending.route, deepLinks = refLinks("app://trending")) {
            TrendingScreen(
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                navController = navController,
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(Screen.Sports.route, deepLinks = refLinks("app://sports", "app://sport")) {
            com.movie.app.best.ui.screens.sports.SportsScreen(
                navController = navController,
                onMenuClick = onMenuClick,
                onSearchClick = { navController.navigate(Screen.Search.route) },
                onNotificationClick = { navController.navigate(Screen.Notifications.route) }
            )
        }

        composable(
            route = Screen.SportsWatch.route,
            deepLinks = refLinks("app://sport/{slug}", "app://sports/{slug}", "app://watch-sports/{slug}"),
            arguments = listOf(
                navArgument("slug") { type = NavType.StringType }
            )
        ) {
            com.movie.app.best.ui.screens.sports.SportsWatchScreen(
                onBackClick = { navController.popBackStack() },
                onLoginRequired = {
                    navController.navigate(Screen.Login.route) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(Screen.Zee5.route, deepLinks = refLinks("app://zee5", "app://ott")) {
            com.movie.app.best.ui.screens.zee5.Zee5Screen(
                navController = navController,
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = "zee5_detail/{contentId}",
            deepLinks = refLinks("app://zee5_detail/{contentId}"),
            arguments = listOf(navArgument("contentId") { type = NavType.StringType })
        ) { backStackEntry ->
            val contentId = backStackEntry.arguments?.getString("contentId") ?: ""
            com.movie.app.best.ui.screens.zee5.Zee5DetailScreen(
                contentId = contentId,
                navController = navController
            )
        }

        composable(
            route = "zee5_collection/{collectionId}?title={title}",
            deepLinks = refLinks("app://zee5_collection/{collectionId}"),
            arguments = listOf(
                navArgument("collectionId") { type = NavType.StringType },
                navArgument("title") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) { backStackEntry ->
            com.movie.app.best.ui.screens.zee5.Zee5CollectionScreen(
                navController = navController
            )
        }

        composable(
            route = "zee5_watch/{contentId}?epId={epId}&epNum={epNum}",
            deepLinks = refLinks("app://zee5_watch/{contentId}"),
            arguments = listOf(
                navArgument("contentId") { type = NavType.StringType },
                navArgument("epId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("epNum") { type = NavType.IntType; defaultValue = -1 }
            )
        ) { backStackEntry ->
            com.movie.app.best.ui.screens.zee5.Zee5WatchScreen(
                onBackClick = { navController.popBackStack() },
                onRelatedItemClick = { id ->
                    navController.navigate("zee5_detail/$id")
                }
            )
        }

        composable(Screen.LatestUploads.route, deepLinks = refLinks("app://latest-uploads")) {
            LatestUploadScreen(
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            Screen.SeriesList.route,
            deepLinks = refLinks("app://series-list", "app://tv-shows")
        ) {
            LatestUploadScreen(
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onSearchClick = { navController.navigate(Screen.Search.route) },
                title = "Binge-Worthy Series",
                type = "series"
            )
        }

        composable(
            route = Screen.Celebs.route,
            deepLinks = refLinks("app://celebs/{nameId}", "app://celebs/{nameId}?name={name}"),
            arguments = listOf(
                navArgument("nameId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            CelebsScreen(
                nameId = backStackEntry.arguments?.getString("nameId") ?: "",
                name = backStackEntry.arguments?.getString("name") ?: "",
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onBioClick = { nameId, name ->
                    navController.navigate(Screen.CelebBio.createRoute(nameId, name))
                },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = Screen.CelebBio.route,
            deepLinks = refLinks(
                "app://celebs/{nameId}/bio",
                "app://celebs/{nameId}/bio?name={name}"
            ),
            arguments = listOf(
                navArgument("nameId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            CelebBioScreen(
                nameId = backStackEntry.arguments?.getString("nameId") ?: "",
                name = backStackEntry.arguments?.getString("name") ?: "",
                onBackClick = { navController.popBackStack() },
                onCelebClick = { nameId, name ->
                    navController.navigate(Screen.Celebs.createRoute(nameId, name))
                },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = Screen.Interests.route,
            deepLinks = refLinks(
                "app://interests/{interestId}",
                "app://interests/{interestId}?name={name}"
            ),
            arguments = listOf(
                navArgument("interestId") { type = NavType.StringType },
                navArgument("name") { type = NavType.StringType; defaultValue = "" }
            )
        ) { backStackEntry ->
            InterestScreen(
                interestId = backStackEntry.arguments?.getString("interestId") ?: "",
                name = backStackEntry.arguments?.getString("name") ?: "",
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(
            route = Screen.NewRelease.route,
            deepLinks = refLinks("app://new-release/{country}"),
            arguments = listOf(
                navArgument("country") {
                    type = NavType.StringType
                    defaultValue = "in"
                }
            )
        ) { backStackEntry ->
            NewReleaseScreen(
                initialCountry = backStackEntry.arguments?.getString("country") ?: "in",
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(Screen.MyFeed.route, deepLinks = refLinks("app://my-feed")) {
            MyFeedScreen(
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                navController = navController,
                onSearchClick = { navController.navigate(Screen.Search.route) }
            )
        }

        composable(Screen.Downloads.route, deepLinks = refLinks("app://downloads")) {
            DownloadsScreen(
                onLocalVideosClick = { navController.navigate(Screen.LocalVideos.route) },
                onPlayFile = { path, name ->
                    navController.navigate(Screen.VideoPlayer.createRoute("", path, name, "", ""))
                },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onOpenExtractedSeries = { extractPath, slug, posterPath ->
                    navController.navigate(Screen.ExtractedSeries.createRoute(extractPath, slug, posterPath))
                }
            )
        }

        composable(Screen.Library.route, deepLinks = refLinks("app://library")) {
            LibraryScreen(
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) },
                onDownloadsClick = { navController.navigateToBottomTab(Screen.Downloads.route) },
                onSettingsClick = { navController.navigate(Screen.Settings.route) },
                onSearchClick = { navController.navigate(Screen.Search.route) },
                onLoginClick = { navController.navigate(Screen.Login.route) },
                onHistoryClick = { navController.navigate(Screen.History.route) },
                onPlaylistClick = { type -> navController.navigate(Screen.PlaylistDetail.createRoute(type)) }
            )
        }

        composable(Screen.History.route, deepLinks = refLinks("app://history")) {
            HistoryScreen(
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) }
            )
        }

        composable(
            route = Screen.PlaylistDetail.route,
            deepLinks = refLinks("app://playlist/{type}"),
            arguments = listOf(navArgument("type") { type = NavType.StringType })
        ) { backStackEntry ->
            val playlistType = backStackEntry.arguments?.getString("type") ?: "liked"
            PlaylistDetailScreen(
                playlistType = playlistType,
                onBackClick = { navController.popBackStack() },
                onContentClick = { slug, isSeries, imdbId -> navigateToContent(slug, isSeries, imdbId) }
            )
        }

        composable(Screen.Profile.route) {
            androidx.compose.runtime.LaunchedEffect(Unit) {
                navController.navigateToBottomTab(Screen.Library.route)
            }
        }

        composable(Screen.Settings.route, deepLinks = refLinks("app://settings")) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                onOpenUrl = { url, heading ->
                    navController.navigate(Screen.InAppBrowser.createRoute(url, heading))
                },
                onOpenVisualSettings = {
                    navController.navigate(Screen.VisualCustomization.route)
                },
                onOpenAiFeatures = {
                    navController.navigate(Screen.AiFeatures.route)
                },
                onOpenSafetyOptions = {
                    navController.navigate(Screen.SafetyOptions.route)
                }
            )
        }

        // Deep link: app://settings/check-for-update — Settings kholta hai aur
        // seedha "Check for Updates" trigger karke dialog dikhata hai.
        composable(
            route = Screen.SettingsCheckUpdate.route,
            deepLinks = refLinks("app://settings/check-for-update")
        ) {
            SettingsScreen(
                onBackClick = { navController.popBackStack() },
                autoCheckUpdate = true,
                onOpenUrl = { url, heading ->
                    navController.navigate(Screen.InAppBrowser.createRoute(url, heading))
                },
                onOpenVisualSettings = {
                    navController.navigate(Screen.VisualCustomization.route)
                },
                onOpenAiFeatures = {
                    navController.navigate(Screen.AiFeatures.route)
                },
                onOpenSafetyOptions = {
                    navController.navigate(Screen.SafetyOptions.route)
                }
            )
        }

        composable(Screen.VisualCustomization.route) {
            com.movie.app.best.ui.screens.settings.VisualCustomizationScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(Screen.AiFeatures.route) {
            com.movie.app.best.ui.screens.settings.AiFeaturesScreen(
                onBackClick = { navController.popBackStack() },
                onOpenApiKeyPage = {
                    navController.navigate(
                        Screen.InAppBrowser.createRoute("https://aistudio.google.com/app/apikey", "Get API Key")
                    )
                }
            )
        }

        composable(Screen.SafetyOptions.route) {
            com.movie.app.best.ui.screens.settings.SafetyOptionsScreen(
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Login.route,
            deepLinks = refLinks("app://login")
        ) {
            LoginScreen(
                onBackClick = {
                    if (!navController.popBackStack()) {
                        navController.navigateToBottomTab(Screen.Library.route)
                    }
                },
                onLoginSuccess = {
                    if (!navController.popBackStack()) {
                        navController.navigateToBottomTab(Screen.Library.route)
                    }
                },
                onAlreadyLoggedIn = {
                    navController.navigateToBottomTab(Screen.Library.route)
                }
            )
        }

        composable(Screen.LocalVideos.route) {
            LocalVideoScreen(
                onBackClick = { navController.popBackStack() },
                onPlayVideo = { path, title ->
                    navController.navigate(Screen.VideoPlayer.createRoute("", "file://$path", title, "", ""))
                }
            )
        }

        composable(
            route = Screen.ExtractedSeries.route,
            arguments = listOf(
                navArgument("extractPath") { type = NavType.StringType },
                navArgument("slug") { type = NavType.StringType },
                navArgument("posterPath") { type = NavType.StringType }
            )
        ) { backStackEntry ->
            val extractPath = backStackEntry.arguments?.getString("extractPath") ?: ""
            val slug = backStackEntry.arguments?.getString("slug") ?: ""
            val posterPath = backStackEntry.arguments?.getString("posterPath") ?: ""
            ExtractedSeriesScreen(
                extractPath = extractPath,
                slug = slug,
                posterPath = posterPath,
                onBackClick = { navController.popBackStack() }
            )
        }

        composable(
            route = Screen.Notifications.route,
            deepLinks = refLinks(FcmService.DEEP_LINK_URI, FcmService.LEGACY_INBOX_URI)
        ) {
            NotificationScreen(
                onBackClick = { navController.popBackStack() },
                onNotificationClick = { notif ->
                    val refer = notif.refer
                    when {
                        refer == null -> { /* inbox itself */ }
                        refer == FcmService.MESSAGE_DEEP_LINK -> {
                            navController.navigate(
                                Screen.Message.createRoute(notif.id, notif.message, notif.title)
                            )
                        }
                        refer.startsWith("app://content/movie/") -> {
                            navController.navigate("movie/${refer.removePrefix("app://content/movie/").encodeNav()}")
                        }
                        refer.startsWith("app://content/series/") -> {
                            navController.navigate("series/${refer.removePrefix("app://content/series/").encodeNav()}")
                        }
                        else -> {
                            runCatching { navController.navigate(Uri.parse(refer)) }
                        }
                    }
                }
            )
        }

        composable(
            route = Screen.Message.route,
            deepLinks = refLinks(FcmService.MESSAGE_DEEP_LINK),
            arguments = listOf(
                navArgument("docId") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("md") { type = NavType.StringType; nullable = true; defaultValue = null },
                navArgument("t") { type = NavType.StringType; nullable = true; defaultValue = null }
            )
        ) {
            MessageScreen(
                onBackClick = { navController.popBackStack() },
                onNavigateLink = { url ->
                    if (!AppDeepLinkRouter.navigateInternal(navController, url)) {
                        runCatching { navController.navigate(Uri.parse(url)) }
                    }
                }
            )
        }

        composable(
            route = Screen.InAppBrowser.route,
            arguments = listOf(
                navArgument("url") { type = NavType.StringType; defaultValue = "" },
                navArgument("heading") { type = NavType.StringType; defaultValue = "" }
            )
        ) { entry ->
            InAppBrowserScreen(
                url = entry.arguments?.getString("url").orEmpty(),
                heading = entry.arguments?.getString("heading").orEmpty(),
                onBackClick = { navController.popBackStack() },
                onOpenAppLink = { link ->
                    if (!AppDeepLinkRouter.navigateInternal(navController, link)) {
                        runCatching { navController.navigate(Uri.parse(link)) }
                    }
                }
            )
        }
    }
}
