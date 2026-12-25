package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.AppSettings

@Composable
fun AdminGlobalSettingsCard(
    appSettings: AppSettings?,
    isBusy: Boolean,
    onSave: (AppSettings) -> Unit
) {
    val base = appSettings ?: AppSettings()
    var maintenanceMode by remember { mutableStateOf(base.maintenanceMode) }
    var maintenanceMessage by remember { mutableStateOf(base.maintenanceMessage) }
    var allowGuestMode by remember { mutableStateOf(base.allowGuestMode) }
    var allowDownloads by remember { mutableStateOf(base.allowDownloads) }
    var minAppVersion by remember { mutableStateOf(base.minAppVersion) }
    var welcomeBanner by remember { mutableStateOf(base.welcomeBanner) }

    LaunchedEffect(appSettings) {
        if (appSettings != null) {
            maintenanceMode = appSettings.maintenanceMode
            maintenanceMessage = appSettings.maintenanceMessage
            allowGuestMode = appSettings.allowGuestMode
            allowDownloads = appSettings.allowDownloads
            minAppVersion = appSettings.minAppVersion
            welcomeBanner = appSettings.welcomeBanner
        }
    }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(
                text = "Genel Uygulama Ayarları",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Bakım Modu", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = maintenanceMode,
                    onCheckedChange = { maintenanceMode = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onError,
                        checkedTrackColor = MaterialTheme.colorScheme.error
                    )
                )
            }

            OutlinedTextField(
                value = maintenanceMessage,
                onValueChange = { if (it.length <= 300) maintenanceMessage = it },
                label = { Text("Bakım Mesajı") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Misafir Girişine İzin Ver", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = allowGuestMode,
                    onCheckedChange = { allowGuestMode = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                        checkedTrackColor = MaterialTheme.colorScheme.primary
                    )
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("İndirme Özelliği Açık", style = MaterialTheme.typography.titleSmall)
                Switch(
                    checked = allowDownloads,
                    onCheckedChange = { allowDownloads = it },
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = MaterialTheme.colorScheme.onSecondary,
                        checkedTrackColor = MaterialTheme.colorScheme.secondary
                    )
                )
            }

            OutlinedTextField(
                value = welcomeBanner,
                onValueChange = { if (it.length <= 200) welcomeBanner = it },
                label = { Text("Karşılama Notu (Ana Sayfa)") },
                maxLines = 2,
                modifier = Modifier.fillMaxWidth()
            )

            OutlinedTextField(
                value = minAppVersion,
                onValueChange = { if (it.length <= 32) minAppVersion = it },
                label = { Text("Hedef / Minimum Sürüm") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(2.dp))
            Button(
                onClick = {
                    onSave(
                        base.copy(
                            maintenanceMode = maintenanceMode,
                            maintenanceMessage = maintenanceMessage,
                            allowGuestMode = allowGuestMode,
                            allowDownloads = allowDownloads,
                            minAppVersion = minAppVersion,
                            welcomeBanner = welcomeBanner
                        )
                    )
                },
                enabled = !isBusy,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Uygulama Ayarlarını Kaydet")
            }
        }
    }
}
