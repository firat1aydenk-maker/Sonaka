package com.example.ui

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.core.content.ContextCompat
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Explore
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.BuildConfig
import com.example.auth.isVerifiedAdmin
import com.example.auth.signOutUser
import com.example.data.AdminNotification
import com.example.data.DeviceInfoCollector
import com.example.data.GuestSessionStore
import com.example.data.LocalNotificationHelper
import com.example.data.MusicRepository
import com.example.data.MusicSearchRepository
import com.example.data.OfflineDownloadManager
import com.example.data.PluginConfig
import com.example.data.ThemeStore
import com.example.data.Track
import com.example.data.YouTubeMusicProvider
import com.example.player.AudioPlayerController
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.NotificationPopupDialog
import com.example.ui.components.NotificationsInboxDialog
import com.example.ui.components.StudioAnnouncementDialog
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchDownloadScreen
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.SonoraThemePresets
import com.example.viewmodel.MusicViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

internal enum class AppTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    DISCOVER(R.string.nav_discover, Icons.Rounded.Explore, Icons.Outlined.Explore, "nav_discover"),
    SEARCH(R.string.nav_search, Icons.Rounded.Search, Icons.Outlined.Search, "nav_search"),
    LIBRARY(R.string.nav_library, Icons.Rounded.LibraryMusic, Icons.Outlined.LibraryMusic, "nav_library"),
    ADMIN(R.string.nav_admin, Icons.Rounded.AdminPanelSettings, Icons.Outlined.AdminPanelSettings, "nav_admin"),
    PROFILE(R.string.nav_profile, Icons.Rounded.Person, Icons.Outlined.Person, "nav_profile")
}

@Composable
fun AppNavigation(
    themeStore: ThemeStore,
    activeTheme: SonoraThemeConfig,
    onRemoteThemePolicyChanged: (String, Boolean, List<SonoraThemeConfig>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val guestStore = remember(context) { GuestSessionStore(context.applicationContext) }
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    val activeGuest by guestStore.activeSession.collectAsStateWithLifecycle()

    LaunchedEffect(guestStore) {
        guestStore.loadAsync()
    }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose {
            Firebase.auth.removeAuthStateListener(listener)
        }
    }

    val user = currentUser
    when {
        user != null -> {
            val uid = user.uid
            val isAdmin = isVerifiedAdmin(user)
            val displayName = user.displayName?.takeIf { it.isNotBlank() }
                ?: user.email?.substringBefore("@")
                ?: "Dinleyici"
            val email = user.email.orEmpty()

            key(uid) {
                AuthenticatedShell(
                    currentUserId = uid,
                    displayName = displayName,
                    email = email,
                    isAdmin = isAdmin,
                    guestStore = guestStore,
                    themeStore = themeStore,
                    activeTheme = activeTheme,
                    onRemoteThemePolicyChanged = onRemoteThemePolicyChanged
                )
            }
        }
        activeGuest != null -> {
            key(activeGuest!!.guestId) {
                GuestShell(
                    guest = activeGuest!!,
                    guestStore = guestStore,
                    themeStore = themeStore,
                    activeTheme = activeTheme,
                    onExitToAuth = { currentUser = Firebase.auth.currentUser }
                )
            }
        }
        else -> {
            AuthScreen(
                onAuthSuccess = {
                    currentUser = Firebase.auth.currentUser
                },
                onGuestSignIn = { name, phone ->
                    scope.launch {
                        val instantTelemetry = DeviceInfoCollector.collectSync(context)
                        guestStore.startGuestSession(name, phone, instantTelemetry)
                        val enriched = DeviceInfoCollector.collectWithPublicIp(context)
                        guestStore.updateActiveTelemetry(enriched)
                    }
                }
            )
        }
    }
}

@Composable
private fun AuthenticatedShell(
    currentUserId: String,
    displayName: String,
    email: String,
    isAdmin: Boolean,
    guestStore: GuestSessionStore,
    themeStore: ThemeStore,
    activeTheme: SonoraThemeConfig,
    onRemoteThemePolicyChanged: (String, Boolean, List<SonoraThemeConfig>) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: MusicViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                MusicViewModel(
                    app = app,
                    repository = MusicRepository(db),
                    downloadManager = OfflineDownloadManager(app),
                    searchRepository = MusicSearchRepository(
                        YouTubeMusicProvider(BuildConfig.MUSIC_API_BASE_URL)
                    ),
                    guestStore = guestStore,
                    currentUserId = currentUserId,
                    isAdmin = isAdmin
                )
            }
        }
    )

    val playerController = remember(context) { AudioPlayerController(context) }
    DisposableEffect(playerController) {
        onDispose {
            playerController.release()
        }
    }

    val tracksState by viewModel.tracksState.collectAsStateWithLifecycle()
    val heroConfig by viewModel.heroConfig.collectAsStateWithLifecycle()
    val promoConfig by viewModel.promoConfig.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val ownProfile by viewModel.ownProfile.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsers.collectAsStateWithLifecycle()
    val auditLogs by viewModel.auditLogs.collectAsStateWithLifecycle()
    val userNotifications by viewModel.userNotifications.collectAsStateWithLifecycle()
    val allNotifications by viewModel.allNotifications.collectAsStateWithLifecycle()
    val guestHistory by viewModel.guestHistory.collectAsStateWithLifecycle()
    val currentTelemetry by viewModel.currentTelemetry.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val offlineTracks by viewModel.offlineTracks.collectAsStateWithLifecycle()
    val downloadProgress by viewModel.downloadProgress.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val onlineQuery by viewModel.onlineQuery.collectAsStateWithLifecycle()
    val onlineResults by viewModel.onlineResults.collectAsStateWithLifecycle()
    val isSearchingOnline by viewModel.isSearchingOnline.collectAsStateWithLifecycle()
    val onlineSearchError by viewModel.onlineSearchError.collectAsStateWithLifecycle()
    val feedbackMessage by viewModel.feedbackMessage.collectAsStateWithLifecycle()
    val isBusy by viewModel.isBusy.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()
    val customThemes by themeStore.customThemes.collectAsStateWithLifecycle()

    val pluginConfig = remember(appSettings?.pluginConfigJson) {
        PluginConfig.fromJsonString(appSettings?.pluginConfigJson.orEmpty())
    }

    val adminPresets = remember(appSettings?.customPresetsJson) {
        SonoraThemeConfig.listFromJsonString(appSettings?.customPresetsJson.orEmpty())
    }

    // Request POST_NOTIFICATIONS gracefully on Android 13+
    val notifPermLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { _ -> }

    LaunchedEffect(Unit) {
        LocalNotificationHelper.ensureChannel(context)
        delay(350L)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notifPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    // Sync Admin Theme Policy & Presets globally into SonoraTheme
    LaunchedEffect(appSettings?.defaultThemeId, appSettings?.forceDefaultTheme, adminPresets) {
        onRemoteThemePolicyChanged(
            appSettings?.defaultThemeId ?: SonoraThemePresets.DEFAULT_ID,
            (appSettings?.forceDefaultTheme == true) && !isAdmin,
            adminPresets
        )
    }

    // Sync Autoplay & Player Plugin Defaults
    LaunchedEffect(appSettings?.enableAutoplay, pluginConfig) {
        playerController.setAutoplayEnabled(appSettings?.enableAutoplay ?: true)
        playerController.updatePluginDefaults(
            bassBoostMb = pluginConfig.eqBassBoostMb,
            loudGainMb = pluginConfig.eqLoudGainMb,
            backgroundPlaybackEnabled = pluginConfig.enableBackgroundPlayback,
            stopOnTaskRemoved = pluginConfig.bgStopOnTaskRemoved
        )
    }

    // Live presence heartbeat (updates "Şu an aktif" in Admin Panel every 50s)
    LaunchedEffect(currentUserId, playerState.currentTrack?.title) {
        while (true) {
            viewModel.sendPresenceHeartbeat(playerState.currentTrack?.title.orEmpty())
            delay(50_000L)
        }
    }

    val performSignOut: () -> Unit = {
        playerController.stopAndClear()
        signOutUser(CredentialManager.create(context), scope)
    }

    if (appSettings?.maintenanceMode == true && !isAdmin) {
        MaintenanceModeScreen(
            message = appSettings?.maintenanceMessage.orEmpty(),
            onSignOut = performSignOut
        )
        return
    }

    if (ownProfile?.blocked == true && !isAdmin) {
        BlockedUserScreen(
            adminNote = ownProfile?.adminNote.orEmpty(),
            onSignOut = performSignOut
        )
        return
    }

    // Live Notifications & Popup State
    var seenIds by remember { mutableStateOf(LocalNotificationHelper.getSeenIds(context)) }
    var activePopupNotification by remember { mutableStateOf<AdminNotification?>(null) }
    var showNotificationsInbox by remember { mutableStateOf(false) }
    val unreadCount = userNotifications.count { !seenIds.contains(it.id) }

    LaunchedEffect(userNotifications, pluginConfig.enableNotifications, pluginConfig.popupAutoShow) {
        if (!pluginConfig.enableNotifications) return@LaunchedEffect
        val latestUnseen = userNotifications.firstOrNull { !seenIds.contains(it.id) } ?: return@LaunchedEffect
        // Fire Android system notification
        LocalNotificationHelper.showSystemNotification(context, latestUnseen)
        // Auto-open in-app image popup/big card
        if (pluginConfig.popupAutoShow && (latestUnseen.type == "POPUP" || latestUnseen.type == "BIG")) {
            activePopupNotification = latestUnseen
        }
        LocalNotificationHelper.markSeen(context, latestUnseen.id)
        seenIds = seenIds + latestUnseen.id
    }

    activePopupNotification?.let { popup ->
        NotificationPopupDialog(
            notification = popup,
            onDismiss = { activePopupNotification = null }
        )
    }

    if (showNotificationsInbox) {
        NotificationsInboxDialog(
            notifications = userNotifications,
            onOpenNotification = { selected ->
                showNotificationsInbox = false
                activePopupNotification = selected
                LocalNotificationHelper.markSeen(context, selected.id)
                seenIds = seenIds + selected.id
            },
            onDismiss = { showNotificationsInbox = false }
        )
    }

    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(feedbackMessage) {
        val msg = feedbackMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.clearFeedback()
    }

    fun playWithTracking(track: Track, queue: List<Track>) {
        val isNewTrack = playerState.currentTrack?.id != track.id
        playerController.playTrack(track, queue)
        if (isNewTrack) {
            viewModel.recordTrackPlay(track.title)
        }
    }

    val promoAllowed = appSettings?.enablePromoBanner ?: true

    // Track-switch cadence trigger for first-party studio announcement (NO ad SDKs)
    var showAnnouncementDialog by remember { mutableStateOf(false) }
    var lastAnnouncementShownMs by remember { mutableLongStateOf(0L) }
    var lastProcessedSwitch by remember { mutableIntStateOf(0) }

    LaunchedEffect(playerState.trackSwitchCount, promoConfig, promoAllowed) {
        val count = playerState.trackSwitchCount
        val promo = promoConfig
        if (!promoAllowed || count <= 0 || count == lastProcessedSwitch) return@LaunchedEffect
        lastProcessedSwitch = count
        if (promo == null || !promo.enabled || promo.intervalTracks <= 0L || promo.title.isBlank()) {
            return@LaunchedEffect
        }
        val cooldownMs = promo.cooldownMinutes * 60_000L
        val elapsed = System.currentTimeMillis() - lastAnnouncementShownMs
        if (count % promo.intervalTracks.toInt() == 0 && elapsed >= cooldownMs) {
            lastAnnouncementShownMs = System.currentTimeMillis()
            showAnnouncementDialog = true
        }
    }

    val tabs = remember(isAdmin) {
        if (isAdmin) listOf(AppTab.DISCOVER, AppTab.SEARCH, AppTab.LIBRARY, AppTab.ADMIN, AppTab.PROFILE)
        else listOf(AppTab.DISCOVER, AppTab.SEARCH, AppTab.LIBRARY, AppTab.PROFILE)
    }

    var currentTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var triggerCreatePlaylist by remember { mutableStateOf(false) }

    LaunchedEffect(currentTab, isAdmin) {
        if (currentTab == AppTab.ADMIN && !isAdmin) {
            currentTab = AppTab.DISCOVER
        }
    }

    if (showThemeStudio) {
        BackHandler { showThemeStudio = false }
    } else if (currentTab != AppTab.DISCOVER) {
        BackHandler { currentTab = AppTab.DISCOVER }
    }

    if (showAnnouncementDialog && promoConfig != null) {
        StudioAnnouncementDialog(
            promo = promoConfig!!,
            onDismiss = { showAnnouncementDialog = false }
        )
    }

    if (showNowPlaying && playerState.currentTrack != null) {
        NowPlayingSheet(
            playerState = playerState,
            isFavorite = favoriteIds.contains(playerState.currentTrack!!.id),
            onDismiss = { showNowPlaying = false },
            onPlayPause = { playerController.togglePlayPause() },
            onNext = { playerController.skipNext() },
            onPrevious = { playerController.skipPrevious() },
            onSeek = { playerController.seekTo(it) },
            onToggleShuffle = { playerController.toggleShuffle() },
            onCycleRepeat = { playerController.cycleRepeatMode() },
            onToggleFavorite = { viewModel.toggleFavorite(playerState.currentTrack!!.id) },
            onAddToPlaylist = { trackForPlaylist = it },
            onPlayFromQueue = { playWithTracking(it, playerState.queue) },
            enableSleepTimer = appSettings?.enableSleepTimer ?: true,
            enablePlaybackSpeed = appSettings?.enablePlaybackSpeed ?: true,
            enableEqualizer = appSettings?.enableEqualizer ?: true,
            enableLyrics = pluginConfig.enableLyrics,
            lyricsFontSizeSp = pluginConfig.lyricsFontSizeSp,
            lyricsCentered = pluginConfig.lyricsCentered,
            sleepOptions = pluginConfig.parsedSleepOptions(),
            onSetSleepTimer = playerController::setSleepTimerMinutes,
            onSetPlaybackSpeed = playerController::setPlaybackSpeed,
            onSetSoundPreset = playerController::setSoundPreset
        )
    }

    trackForPlaylist?.let { t ->
        AddToPlaylistDialog(
            track = t,
            playlists = playlists,
            onDismiss = { trackForPlaylist = null },
            onSelectPlaylist = { pl -> viewModel.addTrackToPlaylist(pl, t.id) },
            onCreateNewPlaylist = {
                showNowPlaying = false
                showThemeStudio = false
                currentTab = AppTab.LIBRARY
                triggerCreatePlaylist = true
            }
        )
    }

    val allowDownloads = appSettings?.allowDownloads ?: true
    val miniPlayerHeight = if (playerState.currentTrack != null) 78.dp else 0.dp
    val scaffoldBg = if (activeTheme.hasPhoto) Color.Transparent else MaterialTheme.colorScheme.background

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(scaffoldBg)
    ) {
        val isWideScreen = maxWidth >= 840.dp

        Scaffold(
            containerColor = scaffoldBg,
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        contentColor = MaterialTheme.colorScheme.onSurface
                    )
                }
            },
            bottomBar = {
                if (!isWideScreen) {
                    Column(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.94f))
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        if (playerState.currentTrack != null) {
                            MiniPlayerBar(
                                playerState = playerState,
                                onExpandClick = { showNowPlaying = true },
                                onPlayPauseClick = { playerController.togglePlayPause() },
                                onNextClick = { playerController.skipNext() }
                            )
                        }
                        NavigationBar(
                            containerColor = Color.Transparent,
                            tonalElevation = 0.dp
                        ) {
                            tabs.forEach { tab ->
                                val selected = !showThemeStudio && currentTab == tab
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        showThemeStudio = false
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = stringResource(tab.labelRes),
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag(tab.testTag)
                                )
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isWideScreen) {
                    NavigationRail(
                        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f)
                    ) {
                        tabs.forEach { tab ->
                            val selected = !showThemeStudio && currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    showThemeStudio = false
                                    currentTab = tab
                                },
                                icon = {
                                    Icon(
                                        imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                        contentDescription = stringResource(tab.labelRes)
                                    )
                                },
                                label = { Text(stringResource(tab.labelRes)) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.primary,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer
                                ),
                                modifier = Modifier.testTag(tab.testTag)
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f)) {
                    val contentBottomPad = if (isWideScreen) miniPlayerHeight else 0.dp
                    if (showThemeStudio) {
                        ThemeStudioScreen(
                            activeTheme = activeTheme,
                            customThemes = customThemes,
                            adminPresets = adminPresets,
                            allowCustomThemes = appSettings?.allowCustomThemes ?: true,
                            allowPhotoBackgrounds = appSettings?.allowPhotoBackgrounds ?: true,
                            forceDefaultTheme = appSettings?.forceDefaultTheme ?: false,
                            isAdmin = isAdmin,
                            bottomContentPadding = contentBottomPad,
                            onBack = { showThemeStudio = false },
                            onSelectTheme = { preset ->
                                scope.launch {
                                    themeStore.selectTheme(preset.id)
                                    snackbarHostState.showSnackbar("\"${preset.name}\" teması uygulandı.")
                                }
                            },
                            onSaveCustomTheme = { theme ->
                                scope.launch {
                                    themeStore.saveCustomTheme(theme, applyNow = true)
                                    snackbarHostState.showSnackbar("\"${theme.name}\" kaydedildi ve uygulandı.")
                                }
                            },
                            onDeleteCustomTheme = { id ->
                                scope.launch {
                                    themeStore.deleteCustomTheme(id)
                                    snackbarHostState.showSnackbar("Özel tema silindi.")
                                }
                            },
                            onImportPhoto = themeStore::importThemePhoto
                        )
                    } else {
                        when (currentTab) {
                            AppTab.DISCOVER -> DiscoverScreen(
                                displayName = displayName,
                                isAdmin = isAdmin,
                                tracksState = tracksState,
                                heroConfig = heroConfig,
                                promoConfig = if (promoAllowed) promoConfig else null,
                                favoriteIds = favoriteIds,
                                selectedGenre = selectedGenre,
                                playerState = playerState,
                                bottomContentPadding = contentBottomPad,
                                onSelectGenre = viewModel::selectGenre,
                                onPlayTrack = { track, queue -> playWithTracking(track, queue) },
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddToPlaylist = { trackForPlaylist = it },
                                onOpenAdminPanel = { if (isAdmin) currentTab = AppTab.ADMIN },
                                onSeedStarterCatalog = viewModel::seedStarterCatalog
                            )
                            AppTab.SEARCH -> SearchDownloadScreen(
                                onlineQuery = onlineQuery,
                                onlineResults = onlineResults,
                                isSearchingOnline = isSearchingOnline,
                                isExternalProviderConfigured = viewModel.isExternalProviderConfigured,
                                allowDownloads = allowDownloads || isAdmin,
                                onlineSearchError = onlineSearchError,
                                tracksState = tracksState,
                                isAdmin = isAdmin,
                                offlineTracks = offlineTracks,
                                downloadProgress = downloadProgress,
                                bottomContentPadding = contentBottomPad,
                                onQueryChange = viewModel::updateOnlineQuery,
                                onSubmitSearch = viewModel::performOnlineSearch,
                                onPlayResult = { item, allResults ->
                                    viewModel.resolveForPlayback(item) { resolved ->
                                        val playableQueue = allResults.map { r ->
                                            val chosen = if (r.id == resolved.id) resolved else r
                                            Track(
                                                id = chosen.id,
                                                title = chosen.title,
                                                artist = chosen.artist,
                                                album = chosen.album,
                                                genre = chosen.genre,
                                                audioUrl = chosen.audioUrl,
                                                coverUrl = chosen.coverUrl,
                                                durationSec = chosen.durationSec,
                                                published = true
                                            )
                                        }
                                        val target = playableQueue.firstOrNull { it.id == resolved.id }
                                            ?: return@resolveForPlayback
                                        playWithTracking(target, playableQueue)
                                    }
                                },
                                onDownloadResult = viewModel::downloadTrack,
                                onImportLocalAudio = viewModel::importLocalAudio,
                                onPlayOfflineTrack = { off ->
                                    playWithTracking(off.toTrack(), offlineTracks.map { it.toTrack() })
                                }
                            )
                            AppTab.LIBRARY -> LibraryScreen(
                                isAdmin = isAdmin,
                                tracksState = tracksState,
                                offlineTracks = offlineTracks,
                                favoriteIds = favoriteIds,
                                playlists = playlists,
                                searchQuery = searchQuery,
                                playerState = playerState,
                                bottomContentPadding = contentBottomPad,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                onPlayTrack = { track, queue -> playWithTracking(track, queue) },
                                onPlayOfflineTrack = { off, list ->
                                    playWithTracking(off.toTrack(), list.map { it.toTrack() })
                                },
                                onDeleteOfflineTrack = viewModel::deleteOfflineTrack,
                                onToggleFavorite = viewModel::toggleFavorite,
                                onAddToPlaylist = { trackForPlaylist = it },
                                onCreatePlaylist = viewModel::createPlaylist,
                                onRemoveTrackFromPlaylist = viewModel::removeTrackFromPlaylist,
                                onDeletePlaylist = viewModel::deletePlaylist,
                                onGoToOnlineSearch = { currentTab = AppTab.SEARCH },
                                showCreatePlaylistTrigger = triggerCreatePlaylist,
                                onCreatePlaylistTriggerConsumed = { triggerCreatePlaylist = false }
                            )
                            AppTab.ADMIN -> AdminPanelScreen(
                                isAdmin = isAdmin,
                                tracksState = tracksState,
                                heroConfig = heroConfig,
                                promoConfig = promoConfig,
                                appSettings = appSettings,
                                activeTheme = activeTheme,
                                adminPresets = adminPresets,
                                allUsers = allUsers,
                                guestUsers = guestHistory,
                                sentNotifications = allNotifications,
                                auditLogs = auditLogs,
                                isBusy = isBusy,
                                bottomContentPadding = contentBottomPad,
                                onSaveTrack = viewModel::saveTrack,
                                onDuplicateTrack = viewModel::duplicateTrack,
                                onTogglePublished = viewModel::toggleTrackPublished,
                                onToggleFeatured = viewModel::toggleTrackFeatured,
                                onBulkSetPublished = viewModel::bulkSetPublished,
                                onDeleteTrack = viewModel::deleteTrack,
                                onSaveHeroConfig = viewModel::saveHeroConfig,
                                onSavePromoConfig = viewModel::savePromoConfig,
                                onSaveAppSettings = viewModel::saveAppSettings,
                                onPreviewThemeLocally = { preset ->
                                    scope.launch { themeStore.selectTheme(preset.id) }
                                },
                                onImportThemePhoto = themeStore::importThemePhoto,
                                onOpenUserThemeStudio = { showThemeStudio = true },
                                onModerateUser = viewModel::moderateUser,
                                onSendNotification = viewModel::sendNotification,
                                onDeleteNotification = viewModel::deleteNotification,
                                onDeleteUserRecord = viewModel::deleteUserRecord,
                                onDeleteGuestRecord = viewModel::deleteGuestRecord,
                                onClearAuditLogs = viewModel::clearAuditLogs,
                                onSeedStarterCatalog = viewModel::seedStarterCatalog
                            )
                            AppTab.PROFILE -> ProfileScreen(
                                displayName = displayName,
                                email = email,
                                isAdmin = isAdmin,
                                isGuest = false,
                                favoritesCount = favoriteIds.size,
                                playlistsCount = playlists.size,
                                telemetry = currentTelemetry,
                                activeThemeName = activeTheme.name,
                                showProfileStats = false,
                                unreadNotificationsCount = unreadCount,
                                bottomContentPadding = contentBottomPad,
                                onOpenNotifications = { showNotificationsInbox = true },
                                onOpenThemeStudio = { showThemeStudio = true },
                                onOpenAdminPanel = { if (isAdmin) currentTab = AppTab.ADMIN },
                                onSignOut = performSignOut
                            )
                        }
                    }

                    if (isWideScreen && playerState.currentTrack != null) {
                        MiniPlayerBar(
                            playerState = playerState,
                            onExpandClick = { showNowPlaying = true },
                            onPlayPauseClick = { playerController.togglePlayPause() },
                            onNextClick = { playerController.skipNext() },
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }
}
