package com.example.ui.screens

import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Dashboard
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Preview
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarBorder
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ADMIN_EMAIL
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.CatalogConfig
import com.example.data.LocalGuestSession
import com.example.data.PromoConfig
import com.example.data.Track
import com.example.data.UiState
import com.example.data.UserProfile
import androidx.compose.material.icons.rounded.NotificationsActive
import com.example.data.AdminNotification
import com.example.data.PluginConfig
import com.example.ui.components.AdminPluginDef
import com.example.ui.components.PluginConfigEditorDialog
import com.example.ui.components.adminNotificationsItems
import com.example.ui.components.AdminPromoSettingsCard
import com.example.ui.components.AdminUserEntry
import com.example.ui.components.AdminUserModerationDialog
import com.example.ui.components.CoverArtwork
import com.example.ui.components.SonoraEmptyState
import com.example.ui.components.StudioAnnouncementDialog
import com.example.ui.components.ThemeBuilderSheet
import com.example.ui.components.TrackEditorSheet
import com.example.ui.components.adminDashboardItems
import com.example.ui.components.adminLogsItems
import com.example.ui.components.adminPluginsItems
import com.example.ui.components.adminSystemItems
import com.example.ui.components.adminThemesItems
import com.example.ui.components.adminUsersItems
import com.example.ui.components.formatDurationSec
import com.example.ui.theme.SonoraThemeConfig
import com.example.ui.theme.SonoraThemePresets

private enum class AdminSection(val label: String, val icon: ImageVector, val tag: String) {
    DASHBOARD("Genel", Icons.Rounded.Dashboard, "admin_tab_dashboard"),
    USERS("Kullanıcılar", Icons.Rounded.Group, "admin_tab_users"),
    NOTIFICATIONS("Bildirimler", Icons.Rounded.NotificationsActive, "admin_tab_notifications"),
    PLUGINS("Eklentiler", Icons.Rounded.Extension, "admin_tab_plugins"),
    THEMES("Temalar", Icons.Rounded.Palette, "admin_tab_themes"),
    CATALOG("Katalog", Icons.Rounded.LibraryMusic, "admin_tab_catalog"),
    MARKETING("Vitrin", Icons.Rounded.Campaign, "admin_tab_marketing"),
    SYSTEM("Sistem", Icons.Rounded.Settings, "admin_tab_system"),
    LOGS("Kayıtlar", Icons.Rounded.History, "admin_tab_logs")
}

private val CATALOG_FILTERS = listOf("Tümü", "Yayında", "Taslak", "Vitrin")

@Composable
fun AdminPanelScreen(
    isAdmin: Boolean,
    tracksState: UiState<List<Track>>,
    heroConfig: CatalogConfig?,
    promoConfig: PromoConfig?,
    appSettings: AppSettings?,
    activeTheme: SonoraThemeConfig,
    adminPresets: List<SonoraThemeConfig>,
    allUsers: List<UserProfile>,
    guestUsers: List<LocalGuestSession>,
    sentNotifications: List<AdminNotification>,
    auditLogs: List<AuditLog>,
    isBusy: Boolean,
    bottomContentPadding: Dp,
    onSaveTrack: (Track, () -> Unit) -> Unit,
    onDuplicateTrack: (Track) -> Unit,
    onTogglePublished: (Track) -> Unit,
    onToggleFeatured: (Track) -> Unit,
    onBulkSetPublished: (Boolean) -> Unit,
    onDeleteTrack: (String) -> Unit,
    onSaveHeroConfig: (String, String, String, Boolean) -> Unit,
    onSavePromoConfig: (Boolean, String, String, String, String, Long, Long) -> Unit,
    onSaveAppSettings: (AppSettings, String, String) -> Unit,
    onPreviewThemeLocally: (SonoraThemeConfig) -> Unit,
    onImportThemePhoto: suspend (Uri) -> Result<String>,
    onOpenUserThemeStudio: () -> Unit,
    onModerateUser: (UserProfile, Boolean, String) -> Unit,
    onSendNotification: (AdminNotification, () -> Unit) -> Unit,
    onDeleteNotification: (String) -> Unit,
    onDeleteUserRecord: (UserProfile) -> Unit,
    onDeleteGuestRecord: (String) -> Unit,
    onClearAuditLogs: () -> Unit,
    onSeedStarterCatalog: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (!isAdmin) {
        Column(
            modifier = modifier.fillMaxSize().padding(24.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
            Spacer(modifier = Modifier.height(14.dp))
            Text("Yetkisiz Erişim", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onBackground)
            Spacer(modifier = Modifier.height(6.dp))
            Text(stringResource(R.string.admin_access_denied), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        return
    }

    val context = LocalContext.current
    val tracks = (tracksState as? UiState.Success)?.data.orEmpty()
    val baseSettings = appSettings ?: AppSettings()

    var selectedTab by remember { mutableIntStateOf(0) }
    val activeSection = AdminSection.entries[selectedTab]

    // Track modal state
    var editingTrack by remember { mutableStateOf<Track?>(null) }
    var showEditorSheet by remember { mutableStateOf(false) }
    var trackToDelete by remember { mutableStateOf<Track?>(null) }
    var catalogSearch by remember { mutableStateOf("") }
    var catalogFilter by remember { mutableStateOf("Tümü") }

    // User moderation state
    var userSearch by remember { mutableStateOf("") }
    var userFilter by remember { mutableStateOf("Tümü") }
    var selectedUserEntry by remember { mutableStateOf<AdminUserEntry?>(null) }

    // Admin Theme Preset Builder state
    var showPresetBuilder by remember { mutableStateOf(false) }
    var editingAdminPreset by remember { mutableStateOf<SonoraThemeConfig?>(null) }
    var adminThemeFilter by remember { mutableStateOf("Tümü") }

    // Plugins filter & editor state
    var pluginCategory by remember { mutableStateOf("Tümü") }
    var pluginSearch by remember { mutableStateOf("") }
    var editingPlugin by remember { mutableStateOf<AdminPluginDef?>(null) }

    // Notifications state
    var preselectedNotifUserId by remember { mutableStateOf<String?>(null) }

    // Logs state
    var logFilter by remember { mutableStateOf("Tümü") }
    var logSearch by remember { mutableStateOf("") }
    var showClearLogsConfirm by remember { mutableStateOf(false) }

    // Marketing preview state
    var showPromoPreview by remember { mutableStateOf(false) }

    // Hero banner state
    var heroHeadline by remember { mutableStateOf(heroConfig?.headline ?: "Geceye Özel Seçki") }
    var heroSubtitle by remember { mutableStateOf(heroConfig?.subtitle ?: "Sonora stüdyosundan özenle seçilmiş yüksek kaliteli kayıtlar.") }
    var heroActive by remember { mutableStateOf(heroConfig?.active ?: true) }
    var heroExpanded by remember { mutableStateOf(true) }

    LaunchedEffect(heroConfig) {
        if (heroConfig != null) {
            heroHeadline = heroConfig.headline
            heroSubtitle = heroConfig.subtitle
            heroActive = heroConfig.active
        }
    }

    if (showEditorSheet) {
        TrackEditorSheet(
            initialTrack = editingTrack,
            isBusy = isBusy,
            onDismiss = {
                showEditorSheet = false
                editingTrack = null
            },
            onSave = { updated ->
                onSaveTrack(updated) {
                    showEditorSheet = false
                    editingTrack = null
                }
            }
        )
    }

    if (showPresetBuilder) {
        ThemeBuilderSheet(
            initialTheme = editingAdminPreset,
            allowPhotoBackgrounds = false,
            isAdminPresetMode = true,
            onImportPhoto = onImportThemePhoto,
            onDismiss = {
                showPresetBuilder = false
                editingAdminPreset = null
            },
            onSave = { newPreset ->
                val updatedList = listOf(newPreset) + adminPresets.filterNot { it.id == newPreset.id }
                val json = SonoraThemeConfig.listToJsonString(updatedList)
                onSaveAppSettings(
                    baseSettings.copy(customPresetsJson = json, defaultThemeId = newPreset.id),
                    "Stüdyo teması yayınlandı: ${newPreset.name}",
                    "THEME_UPDATED"
                )
                onPreviewThemeLocally(newPreset)
                showPresetBuilder = false
                editingAdminPreset = null
            }
        )
    }

    if (showPromoPreview && promoConfig != null) {
        StudioAnnouncementDialog(
            promo = promoConfig,
            onDismiss = { showPromoPreview = false }
        )
    }

    selectedUserEntry?.let { entry ->
        AdminUserModerationDialog(
            entry = entry,
            onDismiss = { selectedUserEntry = null },
            onSaveModeration = onModerateUser,
            onSendDirectNotification = { targetUser ->
                preselectedNotifUserId = targetUser.userId
                selectedTab = AdminSection.NOTIFICATIONS.ordinal
            },
            onDeleteCloudUser = onDeleteUserRecord,
            onDeleteGuest = onDeleteGuestRecord
        )
    }

    editingPlugin?.let { pluginDef ->
        val currentPluginConfig = remember(baseSettings.pluginConfigJson) {
            PluginConfig.fromJsonString(baseSettings.pluginConfigJson)
        }
        PluginConfigEditorDialog(
            plugin = pluginDef,
            currentConfig = currentPluginConfig,
            onDismiss = { editingPlugin = null },
            onSave = { updatedCfg ->
                onSaveAppSettings(
                    baseSettings.copy(pluginConfigJson = updatedCfg.toJsonString()),
                    "Eklenti ayarları güncellendi: ${pluginDef.title}",
                    "PLUGIN_UPDATED"
                )
                editingPlugin = null
            }
        )
    }

    trackToDelete?.let { candidate ->
        AlertDialog(
            onDismissRequest = { trackToDelete = null },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Parçayı Sil?") },
            text = { Text("\"${candidate.title}\" kalıcı olarak katalogdan silinecek.") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteTrack(candidate.id)
                        trackToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Sil") }
            },
            dismissButton = {
                TextButton(onClick = { trackToDelete = null }) {
                    Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    if (showClearLogsConfirm) {
        AlertDialog(
            onDismissRequest = { showClearLogsConfirm = false },
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            title = { Text("Tüm Kayıtları Temizle?") },
            text = { Text("Aktivite kayıtları kalıcı olarak silinecek. Bu işlem geri alınamaz.") },
            confirmButton = {
                Button(
                    onClick = {
                        onClearAuditLogs()
                        showClearLogsConfirm = false
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    )
                ) { Text("Temizle") }
            },
            dismissButton = {
                TextButton(onClick = { showClearLogsConfirm = false }) {
                    Text("Vazgeç", color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        )
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding + 20.dp
        ),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Header
        item {
            Column {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.AdminPanelSettings,
                        contentDescription = stringResource(R.string.cd_admin_shield),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "SÜPER KONTROL • $ADMIN_EMAIL",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = stringResource(R.string.admin_panel_title),
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        // 9-Tab Command Center Strip
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(AdminSection.entries.size) { index ->
                    val section = AdminSection.entries[index]
                    val selected = index == selectedTab
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTab = index },
                        leadingIcon = {
                            Icon(section.icon, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(section.label, maxLines = 1) },
                        shape = RoundedCornerShape(50),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary,
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                            labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                        ),
                        modifier = Modifier.testTag(section.tag)
                    )
                }
            }
        }

        when (activeSection) {
            AdminSection.DASHBOARD -> {
                adminDashboardItems(
                    tracks = tracks,
                    users = allUsers,
                    guests = guestUsers,
                    logs = auditLogs,
                    appSettings = appSettings,
                    activeThemeName = activeTheme.name,
                    adminPresetCount = adminPresets.size,
                    isBusy = isBusy,
                    onAddTrackClick = {
                        editingTrack = null
                        showEditorSheet = true
                    },
                    onSeedStarterCatalog = onSeedStarterCatalog,
                    onQuickToggleMaintenance = { next ->
                        onSaveAppSettings(
                            baseSettings.copy(maintenanceMode = next),
                            if (next) "Bakım modu açıldı" else "Bakım modu kapatıldı",
                            "CONFIG_UPDATED"
                        )
                    },
                    onQuickToggleGuest = { next ->
                        onSaveAppSettings(
                            baseSettings.copy(allowGuestMode = next),
                            if (next) "Misafir girişi açıldı" else "Misafir girişi kapatıldı",
                            "CONFIG_UPDATED"
                        )
                    },
                    onQuickToggleDownloads = { next ->
                        onSaveAppSettings(
                            baseSettings.copy(allowDownloads = next),
                            if (next) "İndirme özelliği açıldı" else "İndirme özelliği kapatıldı",
                            "CONFIG_UPDATED"
                        )
                    },
                    onJumpToUsers = { selectedTab = AdminSection.USERS.ordinal },
                    onJumpToNotifications = { selectedTab = AdminSection.NOTIFICATIONS.ordinal },
                    onJumpToThemes = { selectedTab = AdminSection.THEMES.ordinal },
                    onJumpToPlugins = { selectedTab = AdminSection.PLUGINS.ordinal },
                    onJumpToCatalog = { selectedTab = AdminSection.CATALOG.ordinal }
                )
            }

            AdminSection.USERS -> {
                adminUsersItems(
                    cloudUsers = allUsers,
                    guestUsers = guestUsers,
                    searchQuery = userSearch,
                    selectedFilter = userFilter,
                    onSearchChange = { userSearch = it },
                    onSelectFilter = { userFilter = it },
                    onSelectUser = { selectedUserEntry = it },
                    onQuickNotifyUser = { targetUser ->
                        preselectedNotifUserId = targetUser.userId
                        selectedTab = AdminSection.NOTIFICATIONS.ordinal
                    }
                )
            }

            AdminSection.NOTIFICATIONS -> {
                val cfg = PluginConfig.fromJsonString(baseSettings.pluginConfigJson)
                adminNotificationsItems(
                    users = allUsers,
                    sentNotifications = sentNotifications,
                    preselectedUserId = preselectedNotifUserId,
                    defaultAutoEnhance = cfg.enableSmartEnhance,
                    defaultEnhanceStrength = cfg.smartEnhanceStrength,
                    isBusy = isBusy,
                    onSendNotification = onSendNotification,
                    onDeleteNotification = onDeleteNotification,
                    onClearPreselectedUser = { preselectedNotifUserId = null }
                )
            }

            AdminSection.CATALOG -> {
                val q = catalogSearch.trim().lowercase()
                val filteredTracks = tracks.filter { t ->
                    val matchesFilter = when (catalogFilter) {
                        "Yayında" -> t.published
                        "Taslak" -> !t.published
                        "Vitrin" -> t.featured
                        else -> true
                    }
                    val matchesQuery = q.isEmpty() ||
                        t.title.lowercase().contains(q) ||
                        t.artist.lowercase().contains(q) ||
                        t.genre.lowercase().contains(q)
                    matchesFilter && matchesQuery
                }

                item {
                    OutlinedTextField(
                        value = catalogSearch,
                        onValueChange = { catalogSearch = it },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
                        placeholder = { Text("Parça, sanatçı veya tür ara...") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(CATALOG_FILTERS, key = { it }) { filter ->
                            FilterChip(
                                selected = filter == catalogFilter,
                                onClick = { catalogFilter = filter },
                                label = { Text(filter) },
                                shape = RoundedCornerShape(50),
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                                    labelColor = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            )
                        }
                    }
                }

                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                editingTrack = null
                                showEditorSheet = true
                            },
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Parça Ekle", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onBulkSetPublished(true) },
                            enabled = !isBusy && tracks.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Yayınla", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { onBulkSetPublished(false) },
                            enabled = !isBusy && tracks.isNotEmpty(),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Taslağa Al", maxLines = 1)
                        }
                    }
                }

                if (filteredTracks.isEmpty()) {
                    item {
                        SonoraEmptyState(
                            title = "Parça Bulunamadı",
                            description = "Parça Ekle ile yeni müzik yükleyebilir veya filtreyi değiştirebilirsiniz."
                        )
                    }
                } else {
                    items(filteredTracks, key = { "adm_${it.id}" }) { track ->
                        Surface(
                            shape = RoundedCornerShape(16.dp),
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    CoverArtwork(
                                        coverUrl = track.coverUrl,
                                        contentDescription = stringResource(R.string.cd_cover_art),
                                        modifier = Modifier.size(50.dp),
                                        cornerRadius = 11.dp
                                    )
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = track.title,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${track.artist} • ${track.genre} • ${formatDurationSec(track.durationSec)}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = if (track.published) "YAYINDA" else "TASLAK",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (track.published) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.End
                                ) {
                                    IconButton(onClick = { onTogglePublished(track) }, modifier = Modifier.testTag("admin_pub_toggle_${track.id}")) {
                                        Icon(
                                            imageVector = if (track.published) Icons.Rounded.Visibility else Icons.Rounded.VisibilityOff,
                                            contentDescription = if (track.published) "Taslağa al" else "Yayınla",
                                            tint = if (track.published) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onToggleFeatured(track) }, modifier = Modifier.testTag("admin_feat_toggle_${track.id}")) {
                                        Icon(
                                            imageVector = if (track.featured) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                                            contentDescription = "Öne çıkar",
                                            tint = if (track.featured) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { onDuplicateTrack(track) }, modifier = Modifier.testTag("admin_dup_${track.id}")) {
                                        Icon(Icons.Rounded.ContentCopy, contentDescription = "Kopyala", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                    IconButton(
                                        onClick = {
                                            editingTrack = track
                                            showEditorSheet = true
                                        },
                                        modifier = Modifier.testTag("admin_edit_${track.id}")
                                    ) {
                                        Icon(Icons.Rounded.Edit, contentDescription = stringResource(R.string.cd_edit_track), tint = MaterialTheme.colorScheme.onSurface)
                                    }
                                    IconButton(onClick = { trackToDelete = track }, modifier = Modifier.testTag("admin_delete_${track.id}")) {
                                        Icon(Icons.Rounded.DeleteOutline, contentDescription = stringResource(R.string.cd_delete_track), tint = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            AdminSection.THEMES -> {
                adminThemesItems(
                    appSettings = appSettings,
                    activeTheme = activeTheme,
                    adminPresets = adminPresets,
                    selectedFilter = adminThemeFilter,
                    isBusy = isBusy,
                    onSelectFilter = { adminThemeFilter = it },
                    onResetDefaultTheme = {
                        val defaultPreset = SonoraThemePresets.byId(SonoraThemePresets.DEFAULT_ID)
                        onPreviewThemeLocally(defaultPreset)
                        onSaveAppSettings(
                            baseSettings.copy(defaultThemeId = defaultPreset.id, forceDefaultTheme = false),
                            "Varsayılan tema sıfırlandı: ${defaultPreset.name}",
                            "THEME_UPDATED"
                        )
                    },
                    onSetGlobalDefault = { preset ->
                        onSaveAppSettings(
                            baseSettings.copy(defaultThemeId = preset.id),
                            "Küresel varsayılan tema değişti: ${preset.name}",
                            "THEME_UPDATED"
                        )
                    },
                    onPreviewLocally = onPreviewThemeLocally,
                    onToggleForceDefault = { next ->
                        onSaveAppSettings(
                            baseSettings.copy(forceDefaultTheme = next),
                            if (next) "Varsayılan tema tüm kullanıcılara sabitlendi" else "Tema sabitleme kaldırıldı",
                            "THEME_UPDATED"
                        )
                    },
                    onToggleAllowCustomThemes = { next ->
                        onSaveAppSettings(
                            baseSettings.copy(allowCustomThemes = next),
                            if (next) "Kullanıcı özel temaları açıldı" else "Kullanıcı özel temaları kapatıldı",
                            "THEME_UPDATED"
                        )
                    },
                    onToggleAllowPhotoBackgrounds = { next ->
                        onSaveAppSettings(
                            baseSettings.copy(allowPhotoBackgrounds = next),
                            if (next) "Fotoğraflı tema arkaplanı açıldı" else "Fotoğraflı tema arkaplanı kapatıldı",
                            "THEME_UPDATED"
                        )
                    },
                    onOpenNewAdminPreset = {
                        editingAdminPreset = null
                        showPresetBuilder = true
                    },
                    onEditAdminPreset = { preset ->
                        editingAdminPreset = preset
                        showPresetBuilder = true
                    },
                    onDeleteAdminPreset = { id ->
                        val updated = adminPresets.filterNot { it.id == id }
                        onSaveAppSettings(
                            baseSettings.copy(customPresetsJson = SonoraThemeConfig.listToJsonString(updated)),
                            "Yönetici preset teması silindi ($id)",
                            "THEME_UPDATED"
                        )
                    },
                    onOpenUserThemeStudio = onOpenUserThemeStudio
                )
            }

            AdminSection.PLUGINS -> {
                adminPluginsItems(
                    appSettings = appSettings,
                    selectedCategory = pluginCategory,
                    searchQuery = pluginSearch,
                    isBusy = isBusy,
                    onSelectCategory = { pluginCategory = it },
                    onSearchChange = { pluginSearch = it },
                    onUpdateSettings = { updated, details ->
                        onSaveAppSettings(updated, details, "PLUGIN_UPDATED")
                    },
                    onEditPlugin = { editingPlugin = it }
                )
            }

            AdminSection.MARKETING -> {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Ana Sayfa Vitrin Bannerı", style = MaterialTheme.typography.titleMedium)
                                    Text(heroHeadline, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                                TextButton(onClick = { heroExpanded = !heroExpanded }) {
                                    Text(if (heroExpanded) "Gizle" else "Düzenle", color = MaterialTheme.colorScheme.primary)
                                }
                            }

                            if (heroExpanded) {
                                Spacer(modifier = Modifier.height(10.dp))
                                OutlinedTextField(
                                    value = heroHeadline,
                                    onValueChange = { if (it.length <= 80) heroHeadline = it },
                                    label = { Text("Başlık") },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                OutlinedTextField(
                                    value = heroSubtitle,
                                    onValueChange = { if (it.length <= 200) heroSubtitle = it },
                                    label = { Text("Alt Başlık") },
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Vitrini Göster", style = MaterialTheme.typography.titleSmall)
                                    Switch(
                                        checked = heroActive,
                                        onCheckedChange = { heroActive = it },
                                        colors = SwitchDefaults.colors(
                                            checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                            checkedTrackColor = MaterialTheme.colorScheme.primary
                                        )
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Button(
                                    onClick = {
                                        val targetTrack = tracks.firstOrNull { it.featured && it.published }?.id
                                            ?: tracks.firstOrNull { it.published }?.id
                                            ?: ""
                                        onSaveHeroConfig(heroHeadline, heroSubtitle, targetTrack, heroActive)
                                    },
                                    enabled = !isBusy && heroHeadline.trim().isNotEmpty(),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Text("Vitrin Ayarlarını Kaydet")
                                }
                            }
                        }
                    }
                }

                item {
                    AdminPromoSettingsCard(
                        promoConfig = promoConfig,
                        isBusy = isBusy,
                        onSave = onSavePromoConfig
                    )
                }

                if (promoConfig != null) {
                    item {
                        OutlinedButton(
                            onClick = { showPromoPreview = true },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth().height(48.dp)
                        ) {
                            Icon(Icons.Rounded.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Duyuru Penceresini Canlı Önizle")
                        }
                    }
                }
            }

            AdminSection.SYSTEM -> {
                adminSystemItems(
                    context = context,
                    appSettings = appSettings,
                    tracks = tracks,
                    users = allUsers,
                    guests = guestUsers,
                    logs = auditLogs,
                    adminPresetCount = adminPresets.size,
                    isBusy = isBusy,
                    onSaveSettings = { updated ->
                        onSaveAppSettings(updated, "Sistem ve bakım ayarları güncellendi", "CONFIG_UPDATED")
                    }
                )
            }

            AdminSection.LOGS -> {
                adminLogsItems(
                    logs = auditLogs,
                    selectedFilter = logFilter,
                    searchQuery = logSearch,
                    isBusy = isBusy,
                    onSelectFilter = { logFilter = it },
                    onSearchChange = { logSearch = it },
                    onClearLogsRequest = { showClearLogsConfirm = true }
                )
            }
        }
    }
}
