package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Login
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AuditLog

private val LOG_FILTERS = listOf("Tümü", "Giriş", "Dinleme", "Yönetim")

fun LazyListScope.adminLogsItems(
    logs: List<AuditLog>,
    selectedFilter: String,
    searchQuery: String = "",
    isBusy: Boolean,
    onSelectFilter: (String) -> Unit,
    onSearchChange: (String) -> Unit = {},
    onClearLogsRequest: () -> Unit
) {
    val q = searchQuery.trim().lowercase()
    val filtered = logs.filter { log ->
        val matchesFilter = when (selectedFilter) {
            "Giriş" -> log.action == "LOGIN"
            "Dinleme" -> log.action == "PLAY_TRACK"
            "Yönetim" -> log.action != "LOGIN" && log.action != "PLAY_TRACK"
            else -> true
        }
        val matchesQuery = q.isEmpty() ||
            log.displayName.lowercase().contains(q) ||
            log.details.lowercase().contains(q) ||
            log.ipAddress.lowercase().contains(q) ||
            log.action.lowercase().contains(q) ||
            log.deviceModel.lowercase().contains(q)
        matchesFilter && matchesQuery
    }

    item {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Aktivite Kayıtları (${filtered.size})",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            if (logs.isNotEmpty()) {
                OutlinedButton(
                    onClick = onClearLogsRequest,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                ) {
                    Icon(Icons.Rounded.DeleteSweep, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Temizle", color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }

    item {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchChange,
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = MaterialTheme.colorScheme.primary) },
            placeholder = { Text("İsim, işlem, cihaz veya IP ara...") },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_logs_search")
        )
    }

    item {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(LOG_FILTERS, key = { it }) { filter ->
                FilterChip(
                    selected = filter == selectedFilter,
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

    if (filtered.isEmpty()) {
        item {
            SonoraEmptyState(
                title = "Kayıt Yok",
                description = "Girişler, parça dinlemeleri ve yönetici işlemleri burada gerçek zamanlı görünür."
            )
        }
    } else {
        items(filtered, key = { "log_${it.id}" }) { log ->
            val icon = when (log.action) {
                "LOGIN" -> Icons.Rounded.Login
                "PLAY_TRACK" -> Icons.Rounded.MusicNote
                "NOTIFICATION_SENT" -> Icons.Rounded.NotificationsActive
                "THEME_UPDATED" -> Icons.Rounded.Palette
                "PLUGIN_UPDATED" -> Icons.Rounded.Extension
                "CONFIG_UPDATED" -> Icons.Rounded.Settings
                else -> Icons.Rounded.Shield
            }
            val accent = when (log.action) {
                "LOGIN" -> MaterialTheme.colorScheme.secondary
                "PLAY_TRACK" -> MaterialTheme.colorScheme.primary
                "NOTIFICATION_SENT" -> MaterialTheme.colorScheme.primary
                "THEME_UPDATED" -> MaterialTheme.colorScheme.secondary
                "USER_BLOCKED", "TRACK_DELETED", "USER_DELETED" -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.tertiary
            }
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                            Text(
                                text = log.displayName,
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            text = formatTimestampShort(log.createdAt?.toDate()?.time ?: 0L),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = log.details,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${log.deviceModel.ifBlank { "-" }} • IP: ${log.ipAddress.ifBlank { "-" }} • ${log.networkType.ifBlank { "-" }}",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}
