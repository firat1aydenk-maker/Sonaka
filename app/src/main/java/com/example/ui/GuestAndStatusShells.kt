package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Build
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.DeviceInfoCollector
import com.example.data.DeviceTelemetry
import com.example.data.GuestSessionStore
import com.example.data.LocalGuestSession
import com.example.data.MusicSearchRepository
import com.example.data.OfflineDownloadManager
import com.example.data.OnlineSearchResult
import com.example.data.ThemeStore
import com.example.data.Track
import com.example.data.YouTubeMusicProvider
import com.example.data.UiState
import com.example.ui.screens.ThemeStudioScreen
import com.example.ui.theme.SonoraThemeConfig
import com.example.player.AudioPlayerController
import com.example.ui.components.AddToPlaylistDialog
import com.example.ui.components.MiniPlayerBar
import com.example.ui.screens.DiscoverScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SearchDownloadScreen
import kotlinx.coroutines.launch

@Composable
internal fun MaintenanceModeScreen(
    message: String,
    onSignOut: () -> Unit
) {
    StatusGateScreen(
        icon = {
            Icon(
                imageVector = Icons.Rounded.Build,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(52.dp)
            )
        },
        title = "Bakım Çalışması",
        subtitle = message.ifBlank { "Sonora kısa bir bakım çalışması nedeniyle geçici olarak kullanılamıyor." },
        detail = null,
        actionLabel = "Çıkış Yap",
        isDestructive = false,
        onAction = onSignOut
    )
}

@Composable
internal fun BlockedUserScreen(
    adminNote: String,
    onSignOut: () -> Unit
) {
    StatusGateScreen(
        icon = {
            Icon(
                imageVector = Icons.Rounded.Block,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
                modifier = Modifier.size(52.dp)
            )
        },
        title = "Hesabınız Kapatıldı",
        subtitle = "Hesabınız yönetici tarafından kapatıldığı için uygulamaya tekrar giriş yapamazsınız.",
        detail = adminNote.takeIf { it.isNotBlank() } ?: "Belirtilen bir kapatma nedeni bulunmuyor.",
        actionLabel = "Çıkış Yap",
        isDestructive = true,
        onAction = onSignOut
    )
}

@Composable
private fun StatusGateScreen(
    icon: @Composable () -> Unit,
    title: String,
    subtitle: String,
    detail: String?,
    actionLabel: String,
    isDestructive: Boolean,
    onAction: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (isDestructive) MaterialTheme.colorScheme.error.copy(alpha = 0.45f)
                else MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
            ),
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 460.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                icon()
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (!detail.isNullOrBlank()) {
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Yönetici notu: $detail",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(6.dp))
                if (isDestructive) {
                    OutlinedButton(
                        onClick = onAction,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("status_gate_sign_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(actionLabel, color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Button(
                        onClick = onAction,
                        shape = RoundedCornerShape(16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("status_gate_sign_out_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(actionLabel)
                    }
                }
            }
        }
    }
}

@Composable
internal fun GuestShell(
    guest: LocalGuestSession,
    guestStore: GuestSessionStore,
    themeStore: ThemeStore,
    activeTheme: SonoraThemeConfig,
    onExitToAuth: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val downloadManager = remember(context) { OfflineDownloadManager(context) }
    val searchRepository = remember {
        MusicSearchRepository(YouTubeMusicProvider(context))
    }
    val playerController = remember(context) { AudioPlayerController(context) }
    DisposableEffect(playerController) {
        onDispose { playerController.release() }
    }

    var telemetry by remember {
        mutableStateOf(
            DeviceTelemetry(
                deviceModel = guest.deviceModel.ifBlank { "Android Cihaz" },
                deviceBrand = guest.deviceBrand,
                androidVersion = guest.androidVersion,
                appVersion = guest.appVersion,
                networkType = guest.networkType.ifBlank { "Bilinmiyor" },
                locale = guest.locale,
                ipAddress = guest.ipAddress.ifBlank { "Alınıyor..." }
            )
        )
    }

    LaunchedEffect(Unit) {
        downloadManager.loadExisting()
        val resolved = DeviceInfoCollector.collectWithPublicIp(context)
        telemetry = resolved
        guestStore.updateActiveTelemetry(resolved)
    }

    val offlineTracks by downloadManager.downloads.collectAsStateWithLifecycle()
    val downloadProgress by downloadManager.progressMap.collectAsStateWithLifecycle()
    val favoriteIds by guestStore.localFavorites.collectAsStateWithLifecycle()
    val playlists by guestStore.localPlaylists.collectAsStateWithLifecycle()
    val playerState by playerController.state.collectAsStateWithLifecycle()
    val customThemes by themeStore.customThemes.collectAsStateWithLifecycle()

    val offlineAsTracksState = remember(offlineTracks) {
        UiState.Success(offlineTracks.map { it.toTrack() })
    }

    var selectedGenre by remember { mutableStateOf("Tümü") }
    var searchQuery by remember { mutableStateOf("") }
    var onlineQuery by remember { mutableStateOf("") }
    var onlineResults by remember { mutableStateOf<List<OnlineSearchResult>>(emptyList()) }
    var isSearchingOnline by remember { mutableStateOf(false) }
    var onlineSearchError by remember { mutableStateOf<String?>(null) }

    val snackbarHostState = remember { SnackbarHostState() }
    fun showToast(message: String) {
        scope.launch { snackbarHostState.showSnackbar(message) }
    }

    fun playWithTracking(track: Track, queue: List<Track>) {
        val isNewTrack = playerState.currentTrack?.id != track.id
        playerController.playTrack(track, queue)
        if (isNewTrack) {
            scope.launch { guestStore.incrementActivePlays() }
        }
    }

    val tabs = remember {
        listOf(AppTab.DISCOVER, AppTab.SEARCH, AppTab.LIBRARY, AppTab.PROFILE)
    }

    var currentTab by remember { mutableStateOf(AppTab.DISCOVER) }
    var showThemeStudio by remember { mutableStateOf(false) }
    var showNowPlaying by remember { mutableStateOf(false) }
    var trackForPlaylist by remember { mutableStateOf<Track?>(null) }
    var triggerCreatePlaylist by remember { mutableStateOf(false) }

    if (showThemeStudio) {
        BackHandler { showThemeStudio = false }
    } else if (currentTab != AppTab.DISCOVER) {
        BackHandler { currentTab = AppTab.DISCOVER }
    }

    if (showNowPlaying && playerState.currentTrack != null) {
        val activeTrack = playerState.currentTrack!!
        NowPlayingSheet(
            playerState = playerState,
            isFavorite = favoriteIds.contains(activeTrack.id),
            onDismiss = { showNowPlaying = false },
            onPlayPause = { playerController.togglePlayPause() },
            onNext = { playerController.skipNext() },
            onPrevious = { playerController.skipPrevious() },
            onSeek = { playerController.seekTo(it) },
            onToggleShuffle = { playerController.toggleShuffle() },
            onCycleRepeat = { playerController.cycleRepeatMode() },
            onToggleFavorite = { scope.launch { guestStore.toggleLocalFavorite(activeTrack.id) } },
            onAddToPlaylist = { trackForPlaylist = it },
            onPlayFromQueue = { playWithTracking(it, playerState.queue) },
            enableSleepTimer = true,
            enablePlaybackSpeed = true,
            enableEqualizer = true,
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
            onSelectPlaylist = { pl ->
                scope.launch {
                    guestStore.addTrackToLocalPlaylist(pl.id, t.id)
                    showToast("\"${pl.name}\" listesine eklendi.")
                }
            },
            onCreateNewPlaylist = {
                showNowPlaying = false
                currentTab = AppTab.LIBRARY
                triggerCreatePlaylist = true
            }
        )
    }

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
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.96f))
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
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        tabs.forEach { tab ->
                            val selected = currentTab == tab
                            NavigationRailItem(
                                selected = selected,
                                onClick = { currentTab = tab },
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
                            adminPresets = emptyList(),
                            allowCustomThemes = true,
                            allowPhotoBackgrounds = true,
                            forceDefaultTheme = false,
                            isAdmin = false,
                            bottomContentPadding = contentBottomPad,
                            onBack = { showThemeStudio = false },
                            onSelectTheme = { preset ->
                                scope.launch {
                                    themeStore.selectTheme(preset.id)
                                    showToast("\"${preset.name}\" teması uygulandı.")
                                }
                            },
                            onSaveCustomTheme = { theme ->
                                scope.launch {
                                    themeStore.saveCustomTheme(theme, applyNow = true)
                                    showToast("\"${theme.name}\" kaydedildi ve uygulandı.")
                                }
                            },
                            onDeleteCustomTheme = { id ->
                                scope.launch {
                                    themeStore.deleteCustomTheme(id)
                                    showToast("Özel tema silindi.")
                                }
                            },
                            onImportPhoto = themeStore::importThemePhoto
                        )
                    } else when (currentTab) {
                        AppTab.DISCOVER -> DiscoverScreen(
                            displayName = guest.displayName,
                            isAdmin = false,
                            tracksState = offlineAsTracksState,
                            heroConfig = null,
                            promoConfig = null,
                            favoriteIds = favoriteIds,
                            selectedGenre = selectedGenre,
                            playerState = playerState,
                            bottomContentPadding = contentBottomPad,
                            onSelectGenre = { selectedGenre = it },
                            onPlayTrack = { track, queue -> playWithTracking(track, queue) },
                            onToggleFavorite = { id -> scope.launch { guestStore.toggleLocalFavorite(id) } },
                            onAddToPlaylist = { trackForPlaylist = it },
                            onOpenAdminPanel = {},
                            onSeedStarterCatalog = {}
                        )
                        AppTab.SEARCH -> SearchDownloadScreen(
                            onlineQuery = onlineQuery,
                            onlineResults = onlineResults,
                            isSearchingOnline = isSearchingOnline,
                            isExternalProviderConfigured = searchRepository.isExternalProviderConfigured,
                            allowDownloads = true,
                            onlineSearchError = onlineSearchError,
                            tracksState = offlineAsTracksState,
                            isAdmin = false,
                            offlineTracks = offlineTracks,
                            downloadProgress = downloadProgress,
                            bottomContentPadding = contentBottomPad,
                            onQueryChange = { onlineQuery = it },
                            onSubmitSearch = { raw ->
                                onlineQuery = raw
                                val q = raw.trim()
                                if (q.isEmpty()) {
                                    onlineResults = emptyList()
                                    onlineSearchError = null
                                } else {
                                    scope.launch {
                                        isSearchingOnline = true
                                        onlineSearchError = null
                                        val res = searchRepository.searchOnline(q)
                                        isSearchingOnline = false
                                        res.onSuccess { onlineResults = it }
                                            .onFailure {
                                                onlineResults = emptyList()
                                                onlineSearchError = it.localizedMessage ?: "Arama başarısız oldu."
                                            }
                                    }
                                }
                            },
                            onPlayResult = { item, allResults ->
                                scope.launch {
                                    searchRepository.resolvePlayable(item).onSuccess { resolved ->
                                        val queue = allResults.map { r ->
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
                                        queue.firstOrNull { it.id == resolved.id }?.let { playWithTracking(it, queue) }
                                    }.onFailure {
                                        showToast(it.localizedMessage ?: "Parça bağlantısı çözümlenemedi.")
                                    }
                                }
                            },
                            onDownloadResult = { item ->
                                scope.launch {
                                    searchRepository.resolvePlayable(item)
                                        .onSuccess { resolved ->
                                            downloadManager.download(resolved)
                                                .onSuccess { showToast("\"${it.title}\" çevrimdışı dinlemeye hazır.") }
                                                .onFailure { showToast(it.localizedMessage ?: "İndirme başarısız.") }
                                        }
                                        .onFailure { showToast(it.localizedMessage ?: "Ses bağlantısı çözümlenemedi.") }
                                }
                            },
                            onImportLocalAudio = { uri ->
                                scope.launch {
                                    downloadManager.importLocalUri(uri)
                                        .onSuccess { showToast("\"${it.title}\" İndirilenler'e eklendi.") }
                                        .onFailure { showToast(it.localizedMessage ?: "Ses dosyası eklenemedi.") }
                                }
                            },
                            onPlayOfflineTrack = { off ->
                                playWithTracking(off.toTrack(), offlineTracks.map { it.toTrack() })
                            }
                        )
                        AppTab.LIBRARY -> LibraryScreen(
                            isAdmin = false,
                            tracksState = offlineAsTracksState,
                            offlineTracks = offlineTracks,
                            favoriteIds = favoriteIds,
                            playlists = playlists,
                            searchQuery = searchQuery,
                            playerState = playerState,
                            bottomContentPadding = contentBottomPad,
                            onSearchQueryChange = { searchQuery = it },
                            onPlayTrack = { track, queue -> playWithTracking(track, queue) },
                            onPlayOfflineTrack = { off, list ->
                                playWithTracking(off.toTrack(), list.map { it.toTrack() })
                            },
                            onDeleteOfflineTrack = { off ->
                                scope.launch {
                                    downloadManager.deleteDownload(off.id)
                                        .onSuccess { showToast("\"${off.title}\" cihazdan silindi.") }
                                        .onFailure { showToast("Dosya silinemedi.") }
                                }
                            },
                            onToggleFavorite = { id -> scope.launch { guestStore.toggleLocalFavorite(id) } },
                            onAddToPlaylist = { trackForPlaylist = it },
                            onCreatePlaylist = { name, desc ->
                                scope.launch {
                                    guestStore.createLocalPlaylist(name, desc)
                                    showToast("Çalma listesi oluşturuldu.")
                                }
                            },
                            onRemoveTrackFromPlaylist = { pl, trackId ->
                                scope.launch { guestStore.removeTrackFromLocalPlaylist(pl.id, trackId) }
                            },
                            onDeletePlaylist = { id ->
                                scope.launch {
                                    guestStore.deleteLocalPlaylist(id)
                                    showToast("Liste silindi.")
                                }
                            },
                            onGoToOnlineSearch = { currentTab = AppTab.SEARCH },
                            showCreatePlaylistTrigger = triggerCreatePlaylist,
                            onCreatePlaylistTriggerConsumed = { triggerCreatePlaylist = false }
                        )
                        AppTab.ADMIN -> Unit
                        AppTab.PROFILE -> ProfileScreen(
                            displayName = guest.displayName,
                            email = guest.phone,
                            isAdmin = false,
                            isGuest = true,
                            favoritesCount = favoriteIds.size,
                            playlistsCount = playlists.size,
                            telemetry = telemetry,
                            activeThemeName = activeTheme.name,
                            showProfileStats = true,
                            bottomContentPadding = contentBottomPad,
                            onOpenThemeStudio = { showThemeStudio = true },
                            onOpenAdminPanel = {},
                            onRenameGuest = { newName ->
                                scope.launch {
                                    guestStore.renameActiveGuest(newName)
                                    showToast("Misafir adı güncellendi.")
                                }
                            },
                            onUpgradeToGoogle = {
                                playerController.stopAndClear()
                                scope.launch {
                                    guestStore.signOutGuest()
                                    onExitToAuth()
                                }
                            },
                            onSignOut = {
                                playerController.stopAndClear()
                                scope.launch {
                                    guestStore.signOutGuest()
                                    onExitToAuth()
                                }
                            }
                        )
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
