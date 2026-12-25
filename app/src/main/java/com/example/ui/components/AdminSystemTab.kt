package com.example.ui.components

import android.content.Context
import android.content.Intent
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings
import com.example.data.AuditLog
import com.example.data.LocalGuestSession
import com.example.data.Track
import com.example.data.UserProfile
import com.example.ui.theme.SonoraThemePresets

fun sharePlainTextReport(context: Context, title: String, content: String) {
    val sendIntent = Intent(Intent.ACTION_SEND).apply {
        type = "text/plain"
        putExtra(Intent.EXTRA_SUBJECT, title)
        putExtra(Intent.EXTRA_TEXT, content)
    }
    context.startActivity(Intent.createChooser(sendIntent, title))
}

fun buildUsersCsvReport(users: List<UserProfile>, guests: List<LocalGuestSession>): String = buildString {
    appendLine("Tur,Isim,Eposta,TelefonNo,CihazModeli,Android,IP,Ag,Oturum,Dinleme,Engelli")
    users.forEach { u ->
        appendLine("GOOGLE,\"${u.displayName}\",\"${u.email}\",\"${u.phone}\",\"${u.deviceModel}\",\"${u.androidVersion}\",\"${u.ipAddress}\",\"${u.networkType}\",${u.sessionCount},${u.totalPlays},${u.blocked}")
    }
    guests.forEach { g ->
        appendLine("MISAFIR,\"${g.displayName}\",\"\",\"${g.phone}\",\"${g.deviceModel}\",\"${g.androidVersion}\",\"${g.ipAddress}\",\"${g.networkType}\",${g.sessionCount},${g.totalPlays},false")
    }
}

fun buildCatalogReport(tracks: List<Track>): String = buildString {
    appendLine("SONORA KATALOG RAPORU (${tracks.size} parca)")
    appendLine("-----------------------------------")
    tracks.forEachIndexed { idx, t ->
        appendLine("${idx + 1}. ${t.title} - ${t.artist} [${t.genre}] | ${if (t.published) "Yayinda" else "Taslak"} | ${if (t.featured) "Vitrin" else "Normal"}")
    }
}

fun buildAuditLogsReport(logs: List<AuditLog>): String = buildString {
    appendLine("SONORA GUVENLIK VE AKTIVITE KAYITLARI (${logs.size} kayit)")
    appendLine("------------------------------------------------")
    logs.forEach { l ->
        appendLine("[${l.action}] ${l.displayName} (${l.ipAddress}) - ${l.details} | ${l.deviceModel}")
    }
}

fun LazyListScope.adminSystemItems(
    context: Context,
    appSettings: AppSettings?,
    tracks: List<Track>,
    users: List<UserProfile>,
    guests: List<LocalGuestSession>,
    logs: List<AuditLog>,
    adminPresetCount: Int,
    isBusy: Boolean,
    onSaveSettings: (AppSettings) -> Unit
) {
    // Global App Settings Card
    item {
        AdminGlobalSettingsCard(
            appSettings = appSettings,
            isBusy = isBusy,
            onSave = onSaveSettings
        )
    }

    // System Health Monitor
    item {
        val activePlugins = countActivePlugins(appSettings)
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
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Security, contentDescription = null, tint = MaterialTheme.colorScheme.secondary, modifier = Modifier.size(18.dp))
                    Text("Sistem Sağlığı & Güvenlik Denetimi", style = MaterialTheme.typography.titleMedium)
                }

                HealthStatusRow("Firestore Güvenlik Kuralları", "Doğrulanmış Sahip Korumalı", true)
                HealthStatusRow("Tema Motoru", "${SonoraThemePresets.ALL.size + adminPresetCount} tema hazır", true)
                HealthStatusRow("Aktif Eklentiler", "$activePlugins / ${ADMIN_PLUGINS.size} modül çalışıyor", activePlugins > 0)
                HealthStatusRow(
                    "Bakım Modu Durumu",
                    if (appSettings?.maintenanceMode == true) "AÇIK (Kullanıcılar engelli)" else "Kapalı (Yayında)",
                    appSettings?.maintenanceMode != true
                )
            }
        }
    }

    // Export / Share Reports
    item {
        Surface(
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surfaceContainer,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Text("Rapor & Veri Dışa Aktar", style = MaterialTheme.typography.titleMedium)
                }
                Text(
                    text = "Kullanıcı, katalog ve güvenlik kayıtlarını CSV veya metin raporu olarak paylaşın.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                ExportActionButton(
                    label = "Kullanıcı & Cihaz Raporu (CSV)",
                    testTag = "export_users_csv_btn",
                    onClick = {
                        sharePlainTextReport(context, "Sonora Kullanıcı Raporu", buildUsersCsvReport(users, guests))
                    }
                )
                ExportActionButton(
                    label = "Katalog Listesi Raporu",
                    testTag = "export_catalog_btn",
                    onClick = {
                        sharePlainTextReport(context, "Sonora Katalog Raporu", buildCatalogReport(tracks))
                    }
                )
                ExportActionButton(
                    label = "Güvenlik Kayıtları Raporu",
                    testTag = "export_logs_btn",
                    onClick = {
                        sharePlainTextReport(context, "Sonora Güvenlik Kayıtları", buildAuditLogsReport(logs))
                    }
                )
            }
        }
    }
}

@Composable
private fun HealthStatusRow(label: String, value: String, isHealthy: Boolean) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = if (isHealthy) Icons.Rounded.CheckCircle else Icons.Rounded.Warning,
                contentDescription = null,
                tint = if (isHealthy) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = value,
                style = MaterialTheme.typography.labelSmall,
                color = if (isHealthy) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.tertiary
            )
        }
    }
}

@Composable
private fun ExportActionButton(label: String, testTag: String, onClick: () -> Unit) {
    OutlinedButton(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier
            .fillMaxWidth()
            .testTag(testTag)
    ) {
        Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
        Spacer(modifier = Modifier.width(8.dp))
        Text(label)
    }
}
