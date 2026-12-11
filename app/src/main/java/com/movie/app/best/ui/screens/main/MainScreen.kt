package com.movie.app.best.ui.screens.main

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.Intent
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.NetworkRequest
import android.net.Uri
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.nestedscroll.nestedScroll
import com.movie.app.best.ui.util.CollapsibleBarsState
import com.movie.app.best.ui.util.LocalCollapsibleBarsState
import com.movie.app.best.ui.util.rememberCollapsibleBarsState
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SystemUpdate
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.activity.compose.BackHandler
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.movie.app.best.ui.components.promo.PromoAdOverlay
import com.movie.app.best.ui.components.promo.PromoViewModel
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.movie.app.best.FcmService
import com.movie.app.best.data.debug.NetworkMonitor
import com.movie.app.best.data.model.UpdateResponse
import com.movie.app.best.ui.components.AppDrawerContent
import com.movie.app.best.ui.components.DrawerLinkRouter
import com.movie.app.best.ui.components.MovieActionSheetHost
import com.movie.app.best.ui.components.MovieReportHost
import com.movie.app.best.ui.components.WhatsNewContent
import android.widget.Toast
import com.movie.app.best.ui.navigation.AppDeepLinkRouter
import com.movie.app.best.ui.navigation.AppNavigation
import com.movie.app.best.ui.navigation.BottomNavigationBar
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.movie.app.best.ui.navigation.Screen
import com.movie.app.best.ui.navigation.navigateToBottomTab
import com.movie.app.best.ui.screens.auth.AuthViewModel
import com.movie.app.best.ui.screens.notification.NotificationRefreshBus
import com.movie.app.best.ui.screens.splash.SplashScreen
import com.movie.app.best.ui.screens.settings.UpdateViewModel
import com.movie.app.best.ui.screens.settings.UpdateUiState
import com.movie.app.best.data.update.UpdateState
import com.movie.app.best.util.ShareLinks
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainScreen() {
    var splashScreenFinished by remember { mutableStateOf(false) }
    var storagePermissionGranted by remember { mutableStateOf(false) }
    var notificationPermissionGranted by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val updateViewModel: UpdateViewModel = hiltViewModel()

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        storagePermissionGranted = granted
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notificationPermissionGranted = granted
    }

    if (!splashScreenFinished) {
        SplashScreen(onSplashScreenFinish = { splashScreenFinished = true })
    } else {
        if (!storagePermissionGranted && Build.VERSION.SDK_INT <= Build.VERSION_CODES.Q) {
            LaunchedEffect(Unit) {
                permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
            }
        } else {
            storagePermissionGranted = true
        }

        if (!notificationPermissionGranted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            LaunchedEffect(Unit) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        } else {
            notificationPermissionGranted = true
        }

        // Single source of truth: boot check (splash) + resume check + manual sab yahin aate hain.
        val availability by updateViewModel.availability.collectAsState()
        val updateResp = (availability as? UpdateState.Ready)?.data
        var showUpdateDialog by remember { mutableStateOf(false) }

        // Long sessions: resume pe 6h+ ho gaye to chup-chaap refresh (force/maintenance
        // bhi tab hi pakde jate hain).
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        DisposableEffect(lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                    updateViewModel.checkIfStale()
                }
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
        }

        if (updateResp != null && updateResp.maintenance) {
            MaintenanceScreen(
                message = updateResp.maintenanceMessage.ifBlank { "Server under maintenance. Please try again later." },
                onRetry = {
                    splashScreenFinished = false
                    updateViewModel.resetAvailability()
                }
            )
        } else if (updateResp != null && updateResp.forceUpdate) {
            ForceUpdateScreen(
                data = updateResp,
                updateViewModel = updateViewModel,
                context = context
            )
        } else if (updateResp != null && updateResp.updateAvailable) {
            // 24h throttle manager ke andar (per versionCode) — UI me prefs nahi.
            LaunchedEffect(updateResp.versionCode, availability) {
                val ready = availability as? UpdateState.Ready
                if (ready?.promptNow == true) {
                    updateViewModel.markPrompted(updateResp.versionCode)
                    showUpdateDialog = true
                }
            }

            if (showUpdateDialog) {
                NormalUpdateDialog(
                    data = updateResp,
                    onDismiss = { showUpdateDialog = false },
                    onUpdate = {
                        showUpdateDialog = false
                        updateViewModel.startDownload(context, updateResp.downloadUrl)
                    }
                )
            }

            val normalUpdateState by updateViewModel.state.collectAsState()
            when (val s = normalUpdateState) {
                is UpdateUiState.Downloading -> {
                    DownloadProgressDialog(
                        progress = s.progress,
                        onDismiss = { updateViewModel.resetState() }
                    )
                }
                is UpdateUiState.DownloadComplete -> {
                    InstallDialog(
                        onInstall = { updateViewModel.installApk(context, s.file) },
                        onDismiss = { updateViewModel.resetState() }
                    )
                }
                is UpdateUiState.Error -> {
                    InfoDialog(
                        title = "Update Error",
                        message = s.message,
                        onDismiss = { updateViewModel.resetState() }
                    )
                }
                else -> {}
            }

            MainContent(onUpdateClick = { showUpdateDialog = true })
        } else {
            MainContent(onUpdateClick = { showUpdateDialog = true })
        }
    }
}

@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun MainContent(
    onUpdateClick: () -> Unit = {}
) {
    val context = LocalContext.current
    val authViewModel: AuthViewModel = hiltViewModel()
    val authState by authViewModel.uiState.collectAsStateWithLifecycle()
    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route
    val collapsibleBarsState = rememberCollapsibleBarsState()

    val promoViewModel: PromoViewModel = hiltViewModel()
    val promoAd by promoViewModel.current.collectAsState()

    // App open → ask the server whether an ad should be on screen (also re-checks a
    // cached creative whose display_after window has opened since the last launch).
    LaunchedEffect(Unit) { promoViewModel.sync() }

    LaunchedEffect(currentRoute) {
        collapsibleBarsState.show()
        if (currentRoute != Screen.Sports.route && currentRoute != Screen.Zee5.route) {
            collapsibleBarsState.resetToDefaultHeaderHeight()
        }
    }

    var prevLoggedIn by remember { mutableStateOf(authState.isLoggedIn) }
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val hazeState = rememberHazeState()

    // Deep-link handling (FCM notification tap -> notifications panel).
    // Two sources:
    //  1. Foreground: FcmService posts notification with ACTION_VIEW deep link.
    //  2. Background/killed: system tray notification tap -> launcher intent,
    //     FCM data payload lands in intent extras (deep_link key).
    // Navigation runs in LaunchedEffect (post-frame) to avoid the material3
    // ModalNavigationDrawer "offset read before initialized" crash when a
    // destination swap races the drawer's first layout pass.
    var pendingDeepLink by remember { mutableStateOf<String?>(null) }

    fun extractDeepLink(intent: Intent?): String? {
        if (intent?.action == Intent.ACTION_VIEW && intent.data != null) return intent.data.toString()
        return intent?.getStringExtra("deep_link")
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val activity = context as? ComponentActivity

        // Cold start / already running: splash may have outlived the first
        // ON_RESUME, so also check the current intent at registration time.
        pendingDeepLink = extractDeepLink(activity?.intent)

        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                pendingDeepLink = extractDeepLink(activity?.intent)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val busLink = com.movie.app.best.util.DeepLinkBus.pending
    LaunchedEffect(busLink) {
        if (busLink != null) {
            pendingDeepLink = busLink
            com.movie.app.best.util.DeepLinkBus.consume()
        }
    }

    LaunchedEffect(pendingDeepLink) {
        val uri = pendingDeepLink
        if (uri != null) {
            // Deep-link routing (FCM tap / system tray):
            //  app://*        -> registered destinations (content, screens, category)
            //  firestore://message -> Mail-style markdown page (extras: ref + message)
            //  unknown        -> notifications panel fallback
            withFrameNanos { }
            withFrameNanos { }
            val isNotifDeepLink = uri == FcmService.DEEP_LINK_URI || uri == FcmService.LEGACY_INBOX_URI
            if (isNotifDeepLink) {
                NotificationRefreshBus.trigger()
            }
            if (navController.currentDestination?.route != Screen.Notifications.route) {
                // Keep home in the back stack (handleDeepLink would create a
                // root-only stack, breaking the back button: [notifications]
                // instead of [home, notifications]).
                val appUri = (context as? ComponentActivity)?.intent
                when {
                    uri == FcmService.MESSAGE_DEEP_LINK -> {
                        val ref = appUri?.getStringExtra("ref")
                        val md = appUri?.getStringExtra("message")
                        navController.navigate(
                            Screen.Message.createRoute(
                                docId = ref?.removePrefix("notif/"),
                                md = md,
                                t = null
                            )
                        ) {
                            popUpTo(navController.graph.startDestinationId)
                        }
                    }
                    isNotifDeepLink -> {
                        navController.navigate(Screen.Notifications.route) {
                            popUpTo(navController.graph.startDestinationId)
                            launchSingleTop = true
                        }
                    }
                    else -> {
                        val cleanUri = uri.trim().trimEnd('/')
                        val bottomTabRoute = when (cleanUri) {
                            "app://home" -> Screen.Home.route
                            "app://sports", "app://sport" -> Screen.Sports.route
                            "app://zee5", "app://ott" -> Screen.Zee5.route
                            "app://downloads" -> Screen.Downloads.route
                            "app://library", "app://profile", "app://my-list" -> Screen.Library.route
                            else -> null
                        }
                        val shareDeepLink = ShareLinks.toAppDeepLink(uri)
                        if (bottomTabRoute != null) {
                            navController.navigateToBottomTab(bottomTabRoute)
                        } else if (AppDeepLinkRouter.navigateInternal(navController, uri)) {
                            // app://internal/<link> -> in-app browser
                        } else if (shareDeepLink != null) {
                            // https share link -> app deep link (app://movie/<slug> etc.)
                            when {
                                shareDeepLink == "app://home" ->
                                    navController.navigateToBottomTab(Screen.Home.route)
                                AppDeepLinkRouter.navigateInternal(navController, shareDeepLink) -> Unit
                                else -> navController.navigate(Uri.parse(shareDeepLink))
                            }
                        } else {
                            val ok = runCatching { navController.navigate(Uri.parse(uri)) }.isSuccess
                            if (!ok) {
                                navController.navigate(Screen.Notifications.route) {
                                    popUpTo(navController.graph.findStartDestination().id)
                                    launchSingleTop = true
                                }
                            }
                        }
                    }
                }
            }
            (context as? ComponentActivity)?.setIntent(Intent())
            pendingDeepLink = null
        }
    }

    val connectivityManager = remember {
        context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    }
    var isConnected by remember { mutableStateOf(isCurrentlyConnected(connectivityManager)) }
    var wasOffline by remember { mutableStateOf(!isConnected) }
    var showBackOnlineBanner by remember { mutableStateOf(false) }
    var showConnectionLostBanner by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) { isConnected = true }
            override fun onLost(network: Network) { isConnected = false }
            override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) {
                isConnected = caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
                    caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
            }
        }
        val request = NetworkRequest.Builder()
            .addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
            .build()
        connectivityManager.registerNetworkCallback(request, callback)
        onDispose { connectivityManager.unregisterNetworkCallback(callback) }
    }

    LaunchedEffect(isConnected) {
        if (isConnected && wasOffline) {
            showConnectionLostBanner = false
            showBackOnlineBanner = true
            wasOffline = false
            delay(3000)
            NetworkMonitor.onBackOnline()
            showBackOnlineBanner = false
        } else if (!isConnected) {
            wasOffline = true
            showConnectionLostBanner = true
            delay(3000)
            showConnectionLostBanner = false
        }
    }

    LaunchedEffect(authState.isLoggedIn) {
        if (prevLoggedIn != authState.isLoggedIn) {
            prevLoggedIn = authState.isLoggedIn
            navController.navigate(Screen.Home.route) {
                popUpTo(navController.graph.startDestinationId) { inclusive = true }
                launchSingleTop = true
            }
        }
    }

    val shouldShowBottomBar = currentRoute in listOf(
        Screen.Home.route,
        Screen.Sports.route,
        Screen.Library.route,
        Screen.Downloads.route,
        Screen.Profile.route
    )

    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = currentRoute in listOf(
            Screen.Home.route,
            Screen.Sports.route,
            Screen.Zee5.route,
            Screen.Library.route,
            Screen.Downloads.route,
            Screen.Profile.route
        ) && isConnected,
        drawerContent = {
            AppDrawerContent(
                onItemClick = { item ->
                    scope.launch { drawerState.close() }
                    val opened = DrawerLinkRouter.open(context, navController, item.deepLink)
                    if (!opened) {
                        Toast.makeText(context, "Unable to open link", Toast.LENGTH_SHORT).show()
                    }
                },
                onUpdateClick = {
                    scope.launch { drawerState.close() }
                    onUpdateClick()
                }
            )
        }
    ) {
    CompositionLocalProvider(LocalCollapsibleBarsState provides collapsibleBarsState) {
        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            containerColor = Color.Black
        ) { _ ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .nestedScroll(collapsibleBarsState.nestedScrollConnection)
            ) {
                AppNavigation(
                    navController = navController,
                    isOnline = isConnected,
                    onMenuClick = { scope.launch { drawerState.open() } },
                    modifier = Modifier.hazeSource(hazeState)
                )

                // Overlay Floating BottomNavigationBar (YouTube / Netflix style edge-to-edge overlay)
                AnimatedVisibility(
                    visible = shouldShowBottomBar && collapsibleBarsState.isBottomBarVisible.value,
                    enter = slideInVertically(
                        initialOffsetY = { it },
                        animationSpec = tween(200, easing = FastOutSlowInEasing)
                    ),
                    exit = slideOutVertically(
                        targetOffsetY = { it },
                        animationSpec = tween(160, easing = FastOutLinearInEasing)
                    ),
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    BottomNavigationBar(
                        navController = navController,
                        hazeState = hazeState
                    )
                }

                AnimatedVisibility(
                    visible = showConnectionLostBanner,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(300)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(200)),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    NetworkErrorBanner()
                }

                AnimatedVisibility(
                    visible = showBackOnlineBanner,
                    enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(tween(300)),
                    exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(tween(200)),
                    modifier = Modifier.align(Alignment.TopCenter)
                ) {
                    BackOnlineBanner()
                }

                // Home promo popup — top-most layer, home tab only.
                val ad = promoAd
                if (ad != null && currentRoute == Screen.Home.route) {
                    PromoAdOverlay(
                        ad = ad,
                        onDismiss = { promoViewModel.dismiss(ad) },
                        onDeeplink = { uri -> runCatching { navController.navigate(Uri.parse(uri)) } }
                    )
                }

                // Long-press quick actions (unblur / save in my list) — global host.
                MovieActionSheetHost(
                    onLoginClick = {
                        navController.navigate(Screen.Login.route) { launchSingleTop = true }
                    }
                )

                // Shared report bottom sheet (opened from the grid action sheet).
                MovieReportHost()
            }
        }
    }
    }
}

private fun isCurrentlyConnected(cm: ConnectivityManager): Boolean {
    val network = cm.activeNetwork ?: return false
    val caps = cm.getNetworkCapabilities(network) ?: return false
    return caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) &&
           caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
}

@Composable
private fun NetworkErrorBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFD32F2F))
            .padding(vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "⚠ Connection lost — some features may be unavailable",
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@Composable
private fun BackOnlineBanner() {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFF4CAF50))
            .padding(vertical = 2.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = "✓ Back Online",
            color = Color.White,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun MaintenanceScreen(message: String, onRetry: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A0A0A)),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(horizontal = 32.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .background(Color(0xFF1A1A1A), androidx.compose.foundation.shape.CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Build,
                    contentDescription = null,
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(40.dp)
                )
            }
            Spacer(modifier = Modifier.height(20.dp))
            Text(
                "Under Maintenance",
                color = Color.White,
                fontSize = 22.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                message,
                color = Color.White.copy(alpha = 0.4f),
                fontSize = 14.sp,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
            Spacer(modifier = Modifier.height(28.dp))
            androidx.compose.material3.OutlinedButton(
                onClick = onRetry,
                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                colors = androidx.compose.material3.ButtonDefaults.outlinedButtonColors(
                    contentColor = Color.White
                ),
                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFF333333))
            ) {
                Text("Try Again", color = Color.White, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
private fun ForceUpdateScreen(
    data: UpdateResponse,
    updateViewModel: UpdateViewModel,
    context: android.content.Context
) {
    val updateState by updateViewModel.state.collectAsState()
    val apkRepo = remember { com.movie.app.best.data.repository.ApkUpdateRepository() }

    androidx.activity.compose.BackHandler(enabled = true) {}

    when (val s = updateState) {
        is UpdateUiState.Downloading -> {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFF1A1A1A), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            tint = Color(0xFFE50914),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Text("Downloading Update", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(16.dp))
                    androidx.compose.material3.LinearProgressIndicator(
                        progress = { s.progress / 100f },
                        color = Color(0xFFE50914),
                        trackColor = Color.White.copy(alpha = 0.1f),
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 32.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("${s.progress}%", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
                }
            }
        }
        is UpdateUiState.DownloadComplete -> {
            LaunchedEffect(Unit) {
                apkRepo.installApk(context, s.file)
            }
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .background(Color(0xFF0D2818), androidx.compose.foundation.shape.CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = Color(0xFF4CAF50),
                            modifier = Modifier.size(32.dp)
                        )
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    Text("Download Complete", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("Installing update...", color = Color.White.copy(alpha = 0.5f), fontSize = 14.sp)
                }
            }
        }
        else -> {
            Box(
                modifier = Modifier.fillMaxSize().background(Color(0xFF0A0A0A))
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.fillMaxSize().padding(horizontal = 32.dp)
                ) {
                    // Scrollable body — the Update button below stays pinned.
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                    ) {
                        Spacer(modifier = Modifier.height(28.dp))
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .background(Color(0xFF1A0A0A), androidx.compose.foundation.shape.CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = Color(0xFFE50914),
                                modifier = Modifier.size(40.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                        Text(
                            "Update Required",
                            color = Color.White,
                            fontSize = 22.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            data.forceUpdateMessage.ifBlank { "This version is no longer supported. Please update to continue." },
                            color = Color.White.copy(alpha = 0.5f),
                            fontSize = 14.sp,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            "v${data.version}${if (data.abi.isBlank()) "" else " · ${data.abi}"}  ${data.downloadSizeMb} MB",
                            color = Color(0xFFE50914),
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        if (data.whatsNew.isNotBlank()) {
                            Spacer(modifier = Modifier.height(16.dp))
                            Card(
                                shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                                colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = Color(0xFF111111)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("What's New", color = Color(0xFFE50914), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                    Spacer(modifier = Modifier.height(8.dp))
                                    WhatsNewContent(
                                        data.whatsNew,
                                        fontSize = 12.5.sp,
                                        itemColor = Color.White.copy(alpha = 0.6f)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(20.dp))
                    }
                    androidx.compose.material3.Button(
                        onClick = { updateViewModel.startDownload(context, data.downloadUrl) },
                        colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914)),
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(12.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Update Now", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    }
                    Spacer(modifier = Modifier.height(18.dp))
                }
            }
        }
    }
}

@Composable
private fun NormalUpdateDialog(
    data: UpdateResponse,
    onDismiss: () -> Unit,
    onUpdate: () -> Unit
) {
    Dialog(onDismissRequest = onDismiss) {
        Card(
            shape = RoundedCornerShape(24.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0E0E0E)),
            border = BorderStroke(1.dp, Color(0xFFE50914).copy(alpha = 0.24f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth().heightIn(max = 560.dp)) {
                // ── Hero header (banner) ──
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.linearGradient(listOf(Color(0xFFE50914), Color(0xFF6E0000))))
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 56.dp, top = 20.dp, bottom = 18.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(RoundedCornerShape(15.dp))
                                .background(Color.White.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.SystemUpdate,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(26.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(13.dp))
                        Column {
                            Text("Update Available", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 17.5.sp)
                            Spacer(modifier = Modifier.height(3.dp))
                            Text(
                                "v${data.version}${if (data.abi.isBlank()) "" else "  ·  ${data.abi}"}  ·  ${data.downloadSizeMb} MB",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 16.dp, end = 16.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White)
                            .padding(horizontal = 9.dp, vertical = 3.dp)
                    ) {
                        Text("NEW", color = Color(0xFFE50914), fontWeight = FontWeight.Bold, fontSize = 10.sp)
                    }
                }

                // ── Scrollable changelog (never pushes the buttons) ──
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f, fill = false)
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    if (data.whatsNew.isNotBlank()) {
                        WhatsNewContent(data.whatsNew)
                    }
                }

                // ── Pinned footer ──
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 17.dp),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = onDismiss) {
                        Text("Later", color = Color.White.copy(alpha = 0.6f))
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onUpdate,
                        shape = RoundedCornerShape(11.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp), tint = Color.White)
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Update Now", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadProgressDialog(progress: Int, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Downloading Update", color = Color.White, fontWeight = FontWeight.Bold) },
        text = {
            Column {
                LinearProgressIndicator(
                    progress = { progress / 100f },
                    color = Color(0xFFE50914),
                    trackColor = Color.White.copy(alpha = 0.1f),
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text("$progress%", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp)
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.5f))
            }
        },
        containerColor = Color(0xFF1A1A1A),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.7f)
    )
}

@Composable
private fun InstallDialog(onInstall: () -> Unit, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            androidx.compose.foundation.layout.Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(8.dp))
                Text("Download Complete", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        text = { Text("APK downloaded. Tap Install to update.", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp) },
        confirmButton = {
            androidx.compose.material3.Button(
                onClick = onInstall,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE50914))
            ) {
                Text("Install", color = Color.White, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel", color = Color.White.copy(alpha = 0.5f))
            }
        },
        containerColor = Color(0xFF1A1A1A),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.7f)
    )
}

@Composable
private fun InfoDialog(title: String, message: String, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title, color = Color.White, fontWeight = FontWeight.Bold) },
        text = { Text(message, color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp) },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("OK", color = Color(0xFFE50914))
            }
        },
        containerColor = Color(0xFF1A1A1A),
        titleContentColor = Color.White,
        textContentColor = Color.White.copy(alpha = 0.7f)
    )
}
