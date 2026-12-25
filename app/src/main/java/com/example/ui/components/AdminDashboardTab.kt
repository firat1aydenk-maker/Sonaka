package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Construction
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Group
import androidx.compose.material.icons.rounded.LibraryMusic
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.foundation.shape.CircleShape
import com.example.ui.theme.SonoraThemePresets
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.LocalGuestSession
import com.example.data.Track
import com.example.data.UserProfile

fun LazyListScope.adminDashboardItems(
    tracks: List<Track>,
    users: List<UserProfile>,
    guests: List<LocalGuestSession>,
    logs: List<AuditLog>,
    appSettings: AppSettings?,
    activeThemeName: String,
    adminPresetCount: Int,
    isBusy: Boolean,
    onAddTrackClick: () -> Unit,
    onSeedStarterCatalog: () -> Unit,
    onQuickToggleMaintenance: (Boolean) -> Unit,
    onQuickToggleGuest: (Boolean) -> Unit,
    onQuickToggleDownloads: (Boolean) -> Unit,
    onJumpToUsers: () -> Unit,
    onJumpToNotifications: () -> Unit,
    onJumpToThemes: () -> Unit,
    onJumpToPlugins: () -> Unit,
    onJumpToCatalog: () -> Unit
) {
    val publishedCount = tracks.count { it.published }
    val draftCount = tracks.count { !it.published }
    val blockedCount = users.count { it.blocked }
    val totalPlays = users.sumOf { it.totalPlays } + guests.sumOf { it.totalPlays.toLong() }
    val totalUsersCount = users.size + guests.size
    val activePluginsCount = countActivePlugins(appSettings)
    val isMaintenance = appSettings?.maintenanceMode == true

    val nowMs = System.currentTimeMillis()
    val onlineCutoffMs = nowMs - 15L * 60L * 1000L
    val activeOnline = users.count { maxOf(it.lastActiveAtMs, it.updatedAt?.toDate()?.time ?: 0L) >= onlineCutoffMs } +
        guests.count { it.lastSeenMs >= onlineCutoffMs }

    val deviceCounts = buildMap<String, Int> {
        users.forEach { u ->
            val key = u.deviceModel.ifBlank { "Bilinmeyen Cihaz" }
            put(key, (get(key) ?: 0) + 1)
        }
        guests.forEach { g ->
            val key = g.deviceModel.ifBlank { "Bilinmeyen Cihaz" }
            put(key, (get(key) ?: 0) + 1)
        }
    }.entries.sortedByDescending { it.value }.take(4)

    val networkCounts = buildMap<String, Int> {
        users.forEach { u ->
            val key = u.networkType.ifBlank { "Bilinmiyor" }
            put(key, (get(key) ?: 0) + 1)
        }
        guests.forEach { g ->
            val key = g.networkType.ifBlank { "Bilinmiyor" }
            put(key, (get(key) ?: 0) + 1)
        }
    }.entries.sortedByDescending { it.value }

    // Live System Status Hero Card
    item {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(
                1.dp,
                if (isMaintenance) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                else MaterialTheme.colorScheme.secondary.copy(alpha = 0.45f)
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isMaintenance) MaterialTheme.colorScheme.error
                                    else MaterialTheme.colorScheme.secondary
                                )
                        )
                        Text(
                            text = if (isMaintenance) "BAKIMDA" else "CANLI YAYIN",
                            style = MaterialTheme.typography.labelLarge,
                            color = if (isMaintenance) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.secondary
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = activeThemeName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
                Text(
                    text = "$activeOnline dinleyici çevrimiçi • $activePluginsCount/${ADMIN_PLUGINS.size} eklenti aktif • $publishedCount yayında parça",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    // KPI Row 1
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardKpiCard("Kullanıcı", "$totalUsersCount", Icons.Rounded.Group, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            DashboardKpiCard("Çevrimiçi", "$activeOnline", Icons.Rounded.PersonOutline, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            DashboardKpiCard("Misafir", "${guests.size}", Icons.Rounded.PhoneAndroid, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
        }
    }

    // KPI Row 2
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardKpiCard("Parça", "${tracks.size}", Icons.Rounded.LibraryMusic, MaterialTheme.colorScheme.onBackground, Modifier.weight(1f))
            DashboardKpiCard("Yayında", "$publishedCount / $draftCount", Icons.Rounded.GraphicEq, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            DashboardKpiCard("Dinleme", "$totalPlays", Icons.Rounded.GraphicEq, MaterialTheme.colorScheme.tertiary, Modifier.weight(1f))
        }
    }

    // KPI Row 3 (Themes, Plugins, Blocked)
    item {
        val activePlugins = countActivePlugins(appSettings)
        val totalThemes = SonoraThemePresets.ALL.size + adminPresetCount
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            DashboardKpiCard("Temalar", "$totalThemes", Icons.Rounded.Palette, MaterialTheme.colorScheme.primary, Modifier.weight(1f))
            DashboardKpiCard("Eklenti", "$activePlugins/${ADMIN_PLUGINS.size}", Icons.Rounded.Extension, MaterialTheme.colorScheme.secondary, Modifier.weight(1f))
            DashboardKpiCard("Kapalı", "$blockedCount", Icons.Rounded.Block, MaterialTheme.colorScheme.error, Modifier.weight(1f))
        }
    }

    // Quick Action Buttons
    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Button(
                onClick = onAddTrackClick,
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_add_track_btn")
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Parça Ekle", maxLines = 1)
            }

            OutlinedButton(
                onClick = onSeedStarterCatalog,
                enabled = !isBusy,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.6f)),
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_seed_catalog_btn")
            ) {
                Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("Örnek Yükle", color = MaterialTheme.colorScheme.secondary, maxLines = 1)
            }
        }
    }

    // Studio Quick Jump Shortcuts
    item {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onJumpToNotifications,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Bildirimler", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onJumpToCatalog,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.LibraryMusic, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Katalog", maxLines = 1)
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onJumpToThemes,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Tema Merkezi", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onJumpToPlugins,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Icon(Icons.Rounded.Extension, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Eklentiler", maxLines = 1)
                }
            }
        }
    }

    // Live System Switches
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Anlık Sistem Kontrolleri",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                QuickToggleRow(
                    icon = Icons.Rounded.Construction,
                    title = "Bakım Modu",
                    subtitle = "Açıkken normal kullanıcılar bakım ekranını görür.",
                    checked = appSettings?.maintenanceMode == true,
                    accent = MaterialTheme.colorScheme.error,
                    onCheckedChange = onQuickToggleMaintenance
                )
                QuickToggleRow(
                    icon = Icons.Rounded.PersonOutline,
                    title = "Misafir Girişi",
                    subtitle = "Kullanıcılar isim ve telefon numarası girerek katılabilir.",
                    checked = appSettings?.allowGuestMode ?: true,
                    accent = MaterialTheme.colorScheme.primary,
                    onCheckedChange = onQuickToggleGuest
                )
                QuickToggleRow(
                    icon = Icons.Rounded.Download,
                    title = "İndirme Özelliği",
                    subtitle = "Tüm indirme/içe aktarma düğmelerini kontrol eder.",
                    checked = appSettings?.allowDownloads ?: true,
                    accent = MaterialTheme.colorScheme.secondary,
                    onCheckedChange = onQuickToggleDownloads
                )
            }
        }
    }

    // Device & Network Distribution
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Cihaz Dağılımı", style = MaterialTheme.typography.titleMedium)
                    }
                    Text(
                        text = "${logs.size} kayıt",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                if (deviceCounts.isEmpty()) {
                    Text(
                        text = "Henüz cihaz verisi yok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val maxVal = deviceCounts.maxOf { it.value }.coerceAtLeast(1)
                    deviceCounts.forEach { (model, count) ->
                        DistributionBarRow(
                            label = model,
                            count = count,
                            fraction = count.toFloat() / maxVal.toFloat(),
                            barColor = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Wifi, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text("Bağlantı Türleri", style = MaterialTheme.typography.titleSmall)
                }
                if (networkCounts.isEmpty()) {
                    Text(
                        text = "Henüz ağ verisi yok.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val maxNet = networkCounts.maxOf { it.value }.coerceAtLeast(1)
                    networkCounts.forEach { (net, count) ->
                        DistributionBarRow(
                            label = net,
                            count = count,
                            fraction = count.toFloat() / maxNet.toFloat(),
                            barColor = MaterialTheme.colorScheme.secondary
                        )
                    }
                }

                OutlinedButton(
                    onClick = onJumpToUsers,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Tüm Kullanıcı ve IP Detaylarını Gör", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    // Genre Distribution & Top Listeners Leaderboard
    item {
        val genreCounts = tracks.groupingBy { it.genre.ifBlank { "Diğer" } }
            .eachCount()
            .entries.sortedByDescending { it.value }
            .take(5)
        val topListeners = (
            users.map { Triple(it.displayName, "Google", it.totalPlays) } +
                guests.map { Triple(it.displayName, "Misafir", it.totalPlays.toLong()) }
            ).sortedByDescending { it.third }.take(4)

        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Tür Dağılımı", style = MaterialTheme.typography.titleMedium)
                if (genreCounts.isEmpty()) {
                    Text("Henüz parça yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    val maxG = genreCounts.maxOf { it.value }.coerceAtLeast(1)
                    genreCounts.forEach { (genre, cnt) ->
                        DistributionBarRow(genre, cnt, cnt.toFloat() / maxG.toFloat(), MaterialTheme.colorScheme.tertiary)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))
                Text("En Aktif Dinleyiciler", style = MaterialTheme.typography.titleSmall)
                if (topListeners.isEmpty()) {
                    Text("Henüz dinleme verisi yok.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    topListeners.forEachIndexed { idx, (name, kind, plays) ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${idx + 1}. $name ($kind)",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$plays dinleme",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 10.dp),
            horizontalAlignment = Alignment.Start,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(18.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun QuickToggleRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    accent: Color,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Icon(icon, contentDescription = null, tint = if (checked) accent else MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = accent
            )
        )
    }
}

@Composable
private fun DistributionBarRow(
    label: String,
    count: Int,
    fraction: Float,
    barColor: Color
) {
    Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = "$count",
                style = MaterialTheme.typography.labelMedium,
                color = barColor
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(50))
                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction.coerceIn(0.05f, 1f))
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(barColor)
            )
        }
    }
}
