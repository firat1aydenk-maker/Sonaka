package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.PromoConfig

@Composable
fun AdminPromoSettingsCard(
    promoConfig: PromoConfig?,
    isBusy: Boolean,
    onSave: (Boolean, String, String, String, String, Long, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    var expanded by remember { mutableStateOf(false) }
    var enabled by remember { mutableStateOf(promoConfig?.enabled ?: false) }
    var title by remember { mutableStateOf(promoConfig?.title ?: "Yeni Parça Yayında") }
    var message by remember { mutableStateOf(promoConfig?.message ?: "Stüdyodan en yeni kayıtları keşfetmeyi unutma.") }
    var actionLabel by remember { mutableStateOf(promoConfig?.actionLabel ?: "") }
    var actionUrl by remember { mutableStateOf(promoConfig?.actionUrl ?: "") }
    var intervalTracks by remember { mutableLongStateOf(promoConfig?.intervalTracks ?: 3L) }
    var cooldownMinutes by remember { mutableLongStateOf(promoConfig?.cooldownMinutes ?: 5L) }
    var validationError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(promoConfig) {
        if (promoConfig != null) {
            enabled = promoConfig.enabled
            title = promoConfig.title
            message = promoConfig.message
            actionLabel = promoConfig.actionLabel
            actionUrl = promoConfig.actionUrl
            intervalTracks = promoConfig.intervalTracks
            cooldownMinutes = promoConfig.cooldownMinutes
        }
    }

    val intervalOptions = listOf(0L to "Sadece Ana Sayfa", 3L to "Her 3 Parça", 5L to "Her 5 Parça", 7L to "Her 7 Parça", 10L to "Her 10 Parça")
    val cooldownOptions = listOf(0L to "0 dk", 5L to "5 dk", 15L to "15 dk", 30L to "30 dk")

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (enabled) MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outline.copy(alpha = 0.45f)
        ),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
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
                        imageVector = Icons.Rounded.Campaign,
                        contentDescription = null,
                        tint = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Stüdyo Duyurusu & Sıklık",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (!enabled) "Kapalı" else if (intervalTracks == 0L) "Aktif • Sadece Ana Sayfa" else "Aktif • Her $intervalTracks parça değişiminde",
                            style = MaterialTheme.typography.bodySmall,
                            color = if (enabled) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                TextButton(
                    onClick = { expanded = !expanded },
                    modifier = Modifier.testTag("admin_promo_expand_btn")
                ) {
                    Text(
                        text = if (expanded) "Gizle" else "Ayarla",
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            if (expanded) {
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Üçüncü taraf reklam ağı içermez; yalnızca kendi stüdyo duyuru ve tanıtım kartınızı yönetir.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(8.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Duyuru Kartını Etkinleştir", style = MaterialTheme.typography.titleSmall)
                    Switch(
                        checked = enabled,
                        onCheckedChange = { enabled = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                            checkedTrackColor = MaterialTheme.colorScheme.secondary
                        ),
                        modifier = Modifier.testTag("admin_promo_switch")
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 80) title = it },
                    label = { Text("Duyuru Başlığı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedTextField(
                    value = message,
                    onValueChange = { if (it.length <= 300) message = it },
                    label = { Text("Mesaj") },
                    minLines = 2,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = actionLabel,
                        onValueChange = { if (it.length <= 40) actionLabel = it },
                        label = { Text("Buton Yazısı") },
                        singleLine = true,
                        modifier = Modifier.weight(0.45f)
                    )
                    OutlinedTextField(
                        value = actionUrl,
                        onValueChange = { if (it.length <= 500) actionUrl = it },
                        label = { Text("HTTPS Bağlantı") },
                        placeholder = { Text("https://...") },
                        singleLine = true,
                        modifier = Modifier.weight(0.55f)
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Gösterim Sıklığı",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(intervalOptions, key = { it.first }) { (count, label) ->
                        val selected = intervalTracks == count
                        FilterChip(
                            selected = selected,
                            onClick = { intervalTracks = count },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.secondary,
                                selectedLabelColor = MaterialTheme.colorScheme.onSecondary
                            )
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = "Tekrar Gösterim Bekleme Süresi",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(6.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(cooldownOptions, key = { it.first }) { (mins, label) ->
                        val selected = cooldownMinutes == mins
                        FilterChip(
                            selected = selected,
                            onClick = { cooldownMinutes = mins },
                            label = { Text(label) },
                            shape = RoundedCornerShape(50),
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primary,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                            )
                        )
                    }
                }

                if (!validationError.isNullOrBlank()) {
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = validationError.orEmpty(),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                Spacer(modifier = Modifier.height(10.dp))
                Button(
                    onClick = {
                        val u = actionUrl.trim()
                        if (u.isNotEmpty() && !u.startsWith("https://")) {
                            validationError = "Bağlantı boş olmalı veya https:// ile başlamalıdır."
                        } else {
                            validationError = null
                            onSave(enabled, title, message, actionLabel, u, intervalTracks, cooldownMinutes)
                            expanded = false
                        }
                    },
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = MaterialTheme.colorScheme.onSecondary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("admin_promo_save_btn")
                ) {
                    Text("Duyuru Ayarlarını Kaydet")
                }
            }
        }
    }
}
