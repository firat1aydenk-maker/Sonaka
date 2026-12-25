package com.example.ui.components

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.NetworkCheck
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Wifi
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LocalGuestSession
import com.example.data.UserProfile
import com.example.data.formatPresenceLabel
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AdminUserEntry(
    val id: String,
    val displayName: String,
    val email: String,
    val phone: String = "",
    val isGuest: Boolean,
    val deviceModel: String,
    val androidVersion: String,
    val appVersion: String,
    val networkType: String,
    val locale: String,
    val ipAddress: String,
    val sessionCount: Long,
    val totalPlays: Long,
    val lastSeenMs: Long,
    val lastActiveAtMs: Long,
    val currentTrackTitle: String,
    val blocked: Boolean,
    val adminNote: String,
    val cloudUser: UserProfile? = null,
    val guestRecord: LocalGuestSession? = null
)

private val USER_FILTERS = listOf("Tümü", "Çevrimiçi", "Google", "Misafir", "Engelli")

fun LazyListScope.adminUsersItems(
    cloudUsers: List<UserProfile>,
    guestUsers: List<LocalGuestSession>,
    searchQuery: String,
    selectedFilter: String,
    onSearchChange: (String) -> Unit,
    onSelectFilter: (String) -> Unit,
    onSelectUser: (AdminUserEntry) -> Unit,
    onQuickNotifyUser: (UserProfile) -> Unit = {}
) {
    val combined = buildList {
        cloudUsers.forEach { u ->
            add(
                AdminUserEntry(
                    id = "g_${u.userId}",
                    displayName = u.displayName.ifBlank { "Dinleyici" },
                    email = u.email,
                    phone = u.phone,
                    isGuest = false,
                    deviceModel = u.deviceModel.ifBlank { "Bilinmiyor" },
                    androidVersion = u.androidVersion.ifBlank { "Bilinmiyor" },
                    appVersion = u.appVersion.ifBlank { "1.0" },
                    networkType = u.networkType.ifBlank { "Bilinmiyor" },
                    locale = u.locale.ifBlank { "-" },
                    ipAddress = u.ipAddress.ifBlank { "Bilinmiyor" },
                    sessionCount = u.sessionCount,
                    totalPlays = u.totalPlays,
                    lastSeenMs = u.updatedAt?.toDate()?.time ?: u.createdAt?.toDate()?.time ?: 0L,
                    lastActiveAtMs = u.lastActiveAtMs,
                    currentTrackTitle = u.currentTrackTitle,
                    blocked = u.blocked,
                    adminNote = u.adminNote,
                    cloudUser = u
                )
            )
        }
        guestUsers.forEach { g ->
            add(
                AdminUserEntry(
                    id = "l_${g.guestId}",
                    displayName = g.displayName.ifBlank { "Misafir" },
                    email = "Yerel cihaz misafiri",
                    phone = g.phone,
                    isGuest = true,
                    deviceModel = g.deviceModel.ifBlank { "Bilinmiyor" },
                    androidVersion = g.androidVersion.ifBlank { "Bilinmiyor" },
                    appVersion = g.appVersion.ifBlank { "1.0" },
                    networkType = g.networkType.ifBlank { "Bilinmiyor" },
                    locale = g.locale.ifBlank { "-" },
                    ipAddress = g.ipAddress.ifBlank { "Bilinmiyor" },
                    sessionCount = g.sessionCount.toLong(),
                    totalPlays = g.totalPlays.toLong(),
                    lastSeenMs = g.lastSeenMs,
                    lastActiveAtMs = g.lastSeenMs,
                    currentTrackTitle = "",
                    blocked = false,
                    adminNote = "",
                    guestRecord = g
                )
            )
        }
    }.sortedByDescending { maxOf(it.lastActiveAtMs, it.lastSeenMs) }

    val nowCutoff = System.currentTimeMillis() - 15L * 60L * 1000L
    val q = searchQuery.trim().lowercase()
    val filtered = combined.filter { entry ->
        val matchesFilter = when (selectedFilter) {
            "Çevrimiçi" -> maxOf(entry.lastActiveAtMs, entry.lastSeenMs) >= nowCutoff
            "Google" -> !entry.isGuest
            "Misafir" -> entry.isGuest
            "Engelli" -> entry.blocked
            else -> true
        }
        val matchesQuery = q.isEmpty() ||
            entry.displayName.lowercase().contains(q) ||
            entry.email.lowercase().contains(q) ||
            entry.phone.lowercase().contains(q) ||
            entry.deviceModel.lowercase().contains(q) ||
            entry.ipAddress.lowercase().contains(q) ||
            entry.networkType.lowercase().contains(q)
        matchesFilter && matchesQuery
    }

    item {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            placeholder = { Text("İsim, e-posta, telefon veya IP ara...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_users_search")
        )
    }

    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(USER_FILTERS, key = { it }) { filter ->
                val selected = filter == selectedFilter
                FilterChip(
                    selected = selected,
                    onClick = { onSelectFilter(filter) },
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
        Text(
            text = "Bulunan Kullanıcılar (${filtered.size})",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    if (filtered.isEmpty()) {
        item {
            SonoraEmptyState(
                title = "Kullanıcı Bulunamadı",
                description = "Google veya Misafir girişi yapan cihazlar burada IP, telefon modeli ve ağ bilgileriyle listelenir."
            )
        }
    } else {
        items(filtered, key = { it.id }) { entry ->
            AdminUserCard(
                entry = entry,
                onClick = { onSelectUser(entry) },
                onQuickNotify = entry.cloudUser?.let { u -> { onQuickNotifyUser(u) } }
            )
        }
    }
}

@Composable
private fun AdminUserCard(
    entry: AdminUserEntry,
    onClick: () -> Unit,
    onQuickNotify: (() -> Unit)? = null
) {
    val context = LocalContext.current
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_user_card_${entry.id}")
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            when {
                entry.blocked -> MaterialTheme.colorScheme.error.copy(alpha = 0.65f)
                entry.isGuest -> MaterialTheme.colorScheme.tertiary.copy(alpha = 0.4f)
                else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
            }
        )
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (entry.blocked) Icons.Rounded.Block else Icons.Rounded.Person,
                        contentDescription = null,
                        tint = when {
                            entry.blocked -> MaterialTheme.colorScheme.error
                            entry.isGuest -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = entry.displayName,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = entry.email.ifBlank { "-" },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = when {
                        entry.blocked -> MaterialTheme.colorScheme.error.copy(alpha = 0.16f)
                        entry.isGuest -> MaterialTheme.colorScheme.tertiaryContainer
                        else -> MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = when {
                            entry.blocked -> "ENGELLİ"
                            entry.isGuest -> "MİSAFİR"
                            else -> "GOOGLE"
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = when {
                            entry.blocked -> MaterialTheme.colorScheme.error
                            entry.isGuest -> MaterialTheme.colorScheme.tertiary
                            else -> MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            // Device + Phone + IP grid
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                if (entry.phone.isNotBlank()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        TelemetryChipRow(
                            icon = Icons.Rounded.Phone,
                            text = "Tel: ${entry.phone}",
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { copyToClipboard(context, "Telefon Numarası", entry.phone) },
                            modifier = Modifier.testTag("copy_phone_${entry.id}")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Telefonu kopyala",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                TelemetryChipRow(Icons.Rounded.PhoneAndroid, "${entry.deviceModel} • ${entry.androidVersion}")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    TelemetryChipRow(
                        icon = Icons.Rounded.NetworkCheck,
                        text = "IP: ${entry.ipAddress}",
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onQuickNotify != null) {
                            IconButton(
                                onClick = onQuickNotify,
                                modifier = Modifier.testTag("quick_notify_${entry.id}")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.NotificationsActive,
                                    contentDescription = "Bildirim gönder",
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { copyToClipboard(context, "IP Adresi", entry.ipAddress) }
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "IP kopyala",
                                tint = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TelemetryChipRow(Icons.Rounded.Wifi, entry.networkType)
                    TelemetryChipRow(Icons.Rounded.Language, "${entry.locale} • v${entry.appVersion}")
                }
            }

            val (presenceText, isOnline) = formatPresenceLabel(entry.lastActiveAtMs, entry.lastSeenMs)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (isOnline) MaterialTheme.colorScheme.secondary.copy(alpha = 0.16f)
                    else MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Text(
                        text = if (isOnline) "● $presenceText" else "○ $presenceText",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (isOnline) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                Text(
                    text = "Oturum: ${entry.sessionCount} • Dinleme: ${entry.totalPlays}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            if (entry.currentTrackTitle.isNotBlank()) {
                Text(
                    text = "Dinliyor: ${entry.currentTrackTitle}",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (entry.adminNote.isNotBlank()) {
                Text(
                    text = if (entry.blocked) "Kapatma Nedeni: ${entry.adminNote}" else "Not: ${entry.adminNote}",
                    style = MaterialTheme.typography.bodySmall,
                    color = if (entry.blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
                )
            }
        }
    }
}

@Composable
fun AdminUserModerationDialog(
    entry: AdminUserEntry,
    onDismiss: () -> Unit,
    onSaveModeration: (UserProfile, Boolean, String) -> Unit,
    onSendDirectNotification: (UserProfile) -> Unit = {},
    onDeleteCloudUser: (UserProfile) -> Unit,
    onDeleteGuest: (String) -> Unit
) {
    var blocked by remember(entry.id) { mutableStateOf(entry.blocked) }
    var note by remember(entry.id) { mutableStateOf(entry.adminNote) }
    val quickReasons = listOf(
        "Kural ihlali nedeniyle hesabınız kapatıldı.",
        "Yetkisiz kullanım tespit edildi.",
        "Güvenlik gerekçesiyle erişim durduruldu.",
        "Eksik veya hatalı kayıt bilgisi."
    )
    val (presenceText, _) = formatPresenceLabel(entry.lastActiveAtMs, entry.lastSeenMs)

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(entry.displayName, style = MaterialTheme.typography.headlineMedium) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                if (entry.phone.isNotBlank()) {
                    Text("Telefon No: ${entry.phone}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                }
                Text("Cihaz: ${entry.deviceModel}", style = MaterialTheme.typography.bodySmall)
                Text("Sistem: ${entry.androidVersion}", style = MaterialTheme.typography.bodySmall)
                Text("IP: ${entry.ipAddress} (${entry.networkType})", style = MaterialTheme.typography.bodySmall)
                Text("Durum: $presenceText", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)

                if (entry.cloudUser != null) {
                    Spacer(modifier = Modifier.height(4.dp))
                    TextButton(
                        onClick = {
                            onDismiss()
                            onSendDirectNotification(entry.cloudUser)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Bu Kullanıcıya Bildirim / Popup Gönder", color = MaterialTheme.colorScheme.primary)
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Hesabı Kapat (Tekrar Giremesin)", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.error)
                            Text("Kullanıcı kapatma nedeninizi anında görür.", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = blocked,
                            onCheckedChange = { blocked = it },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onError,
                                checkedTrackColor = MaterialTheme.colorScheme.error
                            )
                        )
                    }

                    if (blocked) {
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(quickReasons, key = { it }) { presetReason ->
                                FilterChip(
                                    selected = note == presetReason,
                                    onClick = { note = presetReason },
                                    label = { Text(presetReason.take(18) + "…", maxLines = 1) }
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = note,
                        onValueChange = { if (it.length <= 400) note = it },
                        label = { Text(if (blocked) "Kapatma Nedeni Mesajı (Kullanıcıya Gider)" else "Yönetici Notu") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                } else {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "Bu kayıt bu cihazda oluşturulan yerel bir misafir oturumudur.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                TextButton(
                    onClick = {
                        entry.cloudUser?.let(onDeleteCloudUser)
                        entry.guestRecord?.let { onDeleteGuest(it.guestId) }
                        onDismiss()
                    }
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Kullanıcı Kaydını Sil", color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            if (entry.cloudUser != null) {
                Button(
                    onClick = {
                        onSaveModeration(entry.cloudUser, blocked, note)
                        onDismiss()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (blocked) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                        contentColor = if (blocked) MaterialTheme.colorScheme.onError else MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Text(if (blocked) "Hesabı Kapat" else "Kaydet")
                }
            } else {
                TextButton(onClick = onDismiss) { Text("Tamam") }
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Kapat", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    )
}

@Composable
private fun TelemetryChipRow(
    icon: ImageVector,
    text: String,
    modifier: Modifier = Modifier
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(14.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

private fun copyToClipboard(context: Context, label: String, value: String) {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return
    cm.setPrimaryClip(ClipData.newPlainText(label, value))
}

internal fun formatTimestampShort(timeMs: Long): String {
    if (timeMs <= 0L) return "-"
    val sdf = SimpleDateFormat("dd.MM.yyyy HH:mm", Locale.getDefault())
    return sdf.format(Date(timeMs))
}
